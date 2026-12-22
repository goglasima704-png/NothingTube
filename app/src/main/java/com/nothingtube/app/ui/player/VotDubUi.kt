package com.nothingtube.app.ui.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.YandexVotManager
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private fun isRussianFormat(lang: String?, label: String?): Boolean {
    val l = lang.orEmpty().lowercase(Locale.US)
    val n = label.orEmpty().lowercase(Locale.US)
    return l == "ru" || l.startsWith("ru-") || l.startsWith("ru_") || l == "rus" ||
        n.contains("рус") || n.contains("russian")
}

private fun isExoPlayingRussianAudio(player: ExoPlayer): Boolean {
    return try {
        player.currentTracks.groups.any { group ->
            group.type == C.TRACK_TYPE_AUDIO && group.isSelected &&
                (0 until group.length).any { idx ->
                    if (!group.isTrackSelected(idx)) return@any false
                    val fmt = group.getTrackFormat(idx)
                    isRussianFormat(fmt.language, fmt.label)
                }
        }
    } catch (_: Throwable) {
        false
    }
}

private fun trySelectExoNativeRussianTrack(player: ExoPlayer): Boolean {
    return try {
        val groups = player.currentTracks.groups
        for (group in groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (idx in 0 until group.length) {
                val fmt = group.getTrackFormat(idx)
                if (isRussianFormat(fmt.language, fmt.label)) {
                    val low = fmt.label.orEmpty().lowercase(Locale.US)
                    if (low.contains("descriptive") || low.contains("описан")) continue
                    val params = player.trackSelectionParameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                        .addOverride(TrackSelectionOverride(group.mediaTrackGroup, idx))
                        .build()
                    player.trackSelectionParameters = params
                    return true
                }
            }
        }
        false
    } catch (_: Throwable) {
        false
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun VotDubPlayerBridge(
    exoPlayer: ExoPlayer,
    isMasterHls: Boolean,
    videoId: String?,
    title: String,
    channel: String = "",
    description: String = "",
    isLocalFile: Boolean,
    isVideoReady: Boolean,
    currentlyPlaying: Boolean,
    isBuffering: Boolean,
    curSec: Float,
    durSec: Float,
    playbackRate: Float,
    isMutedNow: Boolean,
    usingExo: Boolean,
    usingWeb: Boolean,
    onSetExoVolume: (Float) -> Unit,
    onToggleWebMute: () -> Unit
) {
    val context = LocalContext.current
    val vot by YandexVotManager.state.collectAsState()
    val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
    val latestCurSec by rememberUpdatedState(curSec)
    val latestDurSec by rememberUpdatedState(durSec)
    val latestPlaying by rememberUpdatedState(currentlyPlaying)
    val latestBuffering by rememberUpdatedState(isBuffering)
    val latestRate by rememberUpdatedState(playbackRate)
    val latestMuted by rememberUpdatedState(isMutedNow)
    val latestUsingExo by rememberUpdatedState(usingExo)
    val latestUsingWeb by rememberUpdatedState(usingWeb)
    val latestSetExoVol by rememberUpdatedState(onSetExoVolume)
    val latestToggleWebMute by rememberUpdatedState(onToggleWebMute)
    val latestVot by rememberUpdatedState(vot)

    var audioReady by remember(videoId) { mutableStateOf(false) }
    var mutedWebByVot by remember(videoId) { mutableStateOf(false) }
    var webMuteGraceUntilMs by remember(videoId) { mutableStateOf(0L) }

    val isForeignVideo = remember(videoId, title, channel, description) {
        YandexVotManager.shouldShowRuDubButton(title, channel, description, videoId)
    }

    val votActiveForCurrent = !isLocalFile &&
        !videoId.isNullOrBlank() &&
        vot.videoId == videoId &&
        vot.enabled &&
        !vot.isNativeInline &&
        !vot.audioUrl.isNullOrBlank()

    // Сначала пробуем переключить родную дорожку YouTube в ExoPlayer, затем подгружаем официальную RU-дорожку YouTube
    LaunchedEffect(videoId, title, channel, description, isLocalFile, isVideoReady, usingExo, isMasterHls, autoYtRu) {
        if (isLocalFile || videoId.isNullOrBlank()) return@LaunchedEffect
        if (usingExo && isVideoReady && autoYtRu) {
            val nativeRuAlready = isExoPlayingRussianAudio(exoPlayer) ||
                (isMasterHls && trySelectExoNativeRussianTrack(exoPlayer)) ||
                (!isMasterHls && InnerTubeFallback.didSelectRussianAudioFor(videoId))
            if (nativeRuAlready) {
                YandexVotManager.markNativeAlreadyPlaying(videoId)
                return@LaunchedEffect
            }
        }
        if (!isForeignVideo) {
            if (YandexVotManager.state.value.videoId == videoId && !YandexVotManager.state.value.showTrackSheet) {
                YandexVotManager.stop()
            }
            return@LaunchedEffect
        }
        if (autoYtRu && title.isNotBlank() && title != "Видео YouTube") {
            YandexVotManager.maybeAutoStartForVideo(videoId, title, durSec, channel, description)
        }
    }

    val audioPlayer = remember(videoId) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, false)
            .build()
    }

    DisposableEffect(audioPlayer, videoId) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    audioReady = true
                } else if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    audioReady = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                audioReady = false
                val curVot = latestVot
                val reason = error.errorCodeName
                try {
                    audioPlayer.pause()
                    audioPlayer.stop()
                    audioPlayer.clearMediaItems()
                } catch (_: Throwable) {
                }
                if (curVot.videoId == videoId && curVot.enabled) {
                    YandexVotManager.onPlaybackFailed(videoId, latestDurSec, curVot.isOfficialYtDub, reason)
                }
            }
        }
        audioPlayer.addListener(listener)
        onDispose {
            audioPlayer.removeListener(listener)
            try { audioPlayer.release() } catch (_: Throwable) {}
            if (mutedWebByVot && latestUsingWeb && latestMuted) {
                latestToggleWebMute()
            }
            if (latestUsingExo) {
                latestSetExoVol(if (latestMuted) 0f else 1f)
            }
            if (YandexVotManager.state.value.videoId == videoId) {
                YandexVotManager.stop()
            }
        }
    }

    LaunchedEffect(votActiveForCurrent, vot.audioUrl, vot.isHls, vot.audioUserAgent) {
        audioReady = false
        val url = vot.audioUrl
        if (votActiveForCurrent && !url.isNullOrBlank()) {
            try {
                val ua = vot.audioUserAgent.ifBlank { NetworkClient.USER_AGENT }
                val factory = OkHttpDataSource.Factory(NetworkClient.streamingHttpClient).setUserAgent(ua)
                val src = if (vot.isHls) {
                    HlsMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(url))
                } else {
                    ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(url))
                }
                audioPlayer.setMediaSource(src)
                audioPlayer.prepare()
                audioPlayer.seekTo((latestCurSec * 1000f).toLong().coerceAtLeast(0L))
                audioPlayer.setPlaybackSpeed(latestRate)
                audioPlayer.volume = 1f
                audioPlayer.playWhenReady = latestPlaying && !latestBuffering
            } catch (t: Throwable) {
                audioReady = false
                YandexVotManager.onPlaybackFailed(videoId, latestDurSec, vot.isOfficialYtDub, t.message ?: "load_err")
            }
        } else {
            try {
                audioPlayer.pause()
                audioPlayer.stop()
                audioPlayer.clearMediaItems()
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(votActiveForCurrent, vot.audioUrl, audioReady) {
        if (!votActiveForCurrent || audioReady) return@LaunchedEffect
        delay(6_000L)
        if (!audioReady && latestVot.videoId == videoId && latestVot.enabled) {
            YandexVotManager.onPlaybackFailed(videoId, latestDurSec, latestVot.isOfficialYtDub, "timeout")
        }
    }

    LaunchedEffect(votActiveForCurrent, audioReady, vot.audioUrl) {
        if (!votActiveForCurrent || !audioReady) return@LaunchedEffect
        var stalledMs = 0L
        var prevPos = audioPlayer.currentPosition
        while (true) {
            delay(700L)
            if (latestPlaying && !latestBuffering) {
                val curPos = audioPlayer.currentPosition
                if (curPos == prevPos && !audioPlayer.isPlaying) {
                    stalledMs += 700L
                    if (stalledMs >= 3_500L && latestVot.videoId == videoId && latestVot.enabled) {
                        YandexVotManager.onPlaybackFailed(videoId, latestDurSec, latestVot.isOfficialYtDub, "stalled")
                        return@LaunchedEffect
                    }
                } else {
                    stalledMs = 0L
                }
                prevPos = curPos
            } else {
                stalledMs = 0L
            }
        }
    }

    val shouldDuckMain = votActiveForCurrent && audioReady
    LaunchedEffect(shouldDuckMain, vot.isOfficialYtDub, usingExo, usingWeb, isMutedNow, isVideoReady) {
        if (shouldDuckMain) {
            if (usingExo) {
                val bgVol = if (isMutedNow || vot.isOfficialYtDub) 0f else 0.18f
                latestSetExoVol(bgVol)
                audioPlayer.volume = if (isMutedNow) 0f else 1f
            } else if (usingWeb) {
                if (!mutedWebByVot) {
                    if (isVideoReady && !isMutedNow) {
                        mutedWebByVot = true
                        webMuteGraceUntilMs = System.currentTimeMillis() + 1_400L
                        latestToggleWebMute()
                    }
                } else if (!isMutedNow && System.currentTimeMillis() > webMuteGraceUntilMs) {
                    mutedWebByVot = false
                    YandexVotManager.stopAndDisableForVideo(videoId)
                    return@LaunchedEffect
                }
                audioPlayer.volume = 1f
            }
        } else {
            if (usingExo) {
                latestSetExoVol(if (isMutedNow) 0f else 1f)
            }
            if (mutedWebByVot) {
                mutedWebByVot = false
                if (usingWeb && isMutedNow) {
                    latestToggleWebMute()
                }
            }
        }
    }

    LaunchedEffect(shouldDuckMain, vot.audioUrl) {
        if (!shouldDuckMain) return@LaunchedEffect
        while (true) {
            val shouldPlay = latestPlaying && !latestBuffering
            if (audioPlayer.playWhenReady != shouldPlay) {
                audioPlayer.playWhenReady = shouldPlay
            }
            if (abs(audioPlayer.playbackParameters.speed - latestRate) > 0.03f) {
                audioPlayer.setPlaybackSpeed(latestRate)
            }
            val targetMs = (latestCurSec * 1000f).toLong().coerceAtLeast(0L)
            val audioPosMs = audioPlayer.currentPosition.coerceAtLeast(0L)
            val driftMs = abs(targetMs - audioPosMs)
            if (driftMs > 750L && audioPlayer.playbackState == Player.STATE_READY) {
                val audioDur = audioPlayer.duration
                if (audioDur <= 0L || targetMs < audioDur - 250L) {
                    audioPlayer.seekTo(targetMs)
                }
            }
            delay(320L)
        }
    }

    if (!isLocalFile && !videoId.isNullOrBlank() && vot.videoId == videoId && vot.showTrackSheet) {
        YouTubeAudioTrackPickerDialog(
            videoId = videoId,
            durSec = durSec,
            onDismiss = { YandexVotManager.dismissTrackSheet() }
        )
    }
}

@Composable
private fun YouTubeAudioTrackPickerDialog(
    videoId: String,
    durSec: Float,
    onDismiss: () -> Unit
) {
    val vot by YandexVotManager.state.collectAsState()
    val tracks = vot.availableTracks

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xF5111117),
            border = BorderStroke(0.85.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Аудиодорожка",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NothingColors.White, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Оригинальная дорожка видео
                val isOrigSelected = !vot.enabled
                AudioTrackRow(
                    title = "Оригинал (как в видео)",
                    subtitle = "Родной звук ролика",
                    selected = isOrigSelected,
                    onClick = {
                        NothingHaptics.tick()
                        YandexVotManager.stopAndDisableForVideo(videoId)
                    }
                )

                // Официальные дорожки YouTube
                val ytNonOrig = tracks.filter { it.isRussian || !it.isOriginal }
                ytNonOrig.forEach { tr ->
                    val sel = vot.enabled && (vot.selectedTrackId == tr.id || (vot.isNativeInline && tr.isRussian))
                    AudioTrackRow(
                        title = tr.label,
                        subtitle = if (tr.isAutoDub) "Официальный автодубляж YouTube" else "Официальная дорожка YouTube",
                        selected = sel,
                        onClick = {
                            NothingHaptics.confirm()
                            YandexVotManager.selectYouTubeTrack(videoId, tr)
                        }
                    )
                }

                if (ytNonOrig.isEmpty()) {
                    Text(
                        text = "У этого ролика нет встроенных дорожек перевода YouTube",
                        color = NothingColors.TextMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                // Ручной резервный перевод Яндекса
                val isYandexSel = vot.enabled && !vot.isOfficialYtDub
                AudioTrackRow(
                    title = "Нейроперевод Яндекса (резерв)",
                    subtitle = "Включить вручную, если у YouTube нет русского дубляжа",
                    selected = isYandexSel,
                    onClick = {
                        NothingHaptics.tap()
                        YandexVotManager.startYandexManually(videoId, durSec)
                    }
                )
            }
        }
    }
}

@Composable
private fun AudioTrackRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) NothingColors.Red.copy(alpha = 0.16f) else NothingColors.SurfaceElevated)
            .border(0.85.dp, if (selected) NothingColors.Red else NothingColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = NothingColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun VotVideoStatusBadge(
    videoId: String?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vot by YandexVotManager.state.collectAsState()
    val match = !videoId.isNullOrBlank() && vot.videoId == videoId
    val isReady = vot.enabled && !vot.isLoading && (vot.isNativeInline || !vot.audioUrl.isNullOrBlank())
    val show = match && (vot.isLoading || isReady || !vot.errorText.isNullOrBlank())
    AnimatedVisibility(
        visible = show,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val borderColor = when {
            !vot.errorText.isNullOrBlank() -> NothingColors.Red
            isReady -> Color(0xFF30D158).copy(alpha = 0.85f)
            else -> Color(0xFFFFB300)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xCC0A0A0D))
                .border(1.dp, borderColor, CircleShape)
                .clickable(onClick = onToggle)
                .padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            if (vot.isLoading) {
                CircularProgressIndicator(
                    color = Color(0xFFFFB300),
                    strokeWidth = 1.6.dp,
                    modifier = Modifier.size(10.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isReady) Color(0xFF30D158) else NothingColors.Red)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            val shortErr = vot.errorText?.take(22).orEmpty()
            Text(
                text = when {
                    vot.isLoading -> vot.statusText ?: "ПЕРЕВОД..."
                    isReady -> vot.sourceLabel ?: "RU (YouTube)"
                    shortErr.isNotBlank() -> shortErr
                    else -> "ОЗВУЧКА"
                },
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.5.sp
            )
        }
    }
}
