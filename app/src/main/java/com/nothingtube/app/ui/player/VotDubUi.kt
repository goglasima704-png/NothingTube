package com.nothingtube.app.ui.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.YandexVotManager
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private fun isExoPlayingRussianAudio(player: ExoPlayer): Boolean {
    return try {
        player.currentTracks.groups.any { group ->
            group.type == C.TRACK_TYPE_AUDIO && group.isSelected &&
                (0 until group.length).any { idx ->
                    if (!group.isTrackSelected(idx)) return@any false
                    val fmt = group.getTrackFormat(idx)
                    val lang = fmt.language.orEmpty().lowercase(Locale.US)
                    val label = fmt.label.orEmpty().lowercase(Locale.US)
                    lang == "ru" || lang.startsWith("ru-") || lang.startsWith("ru_") || lang == "rus" ||
                        label.contains("рус") || label.contains("russian")
                }
        }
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
    val latestCurSec by rememberUpdatedState(curSec)
    val latestPlaying by rememberUpdatedState(currentlyPlaying)
    val latestBuffering by rememberUpdatedState(isBuffering)
    val latestReady by rememberUpdatedState(isVideoReady)
    val latestRate by rememberUpdatedState(playbackRate)
    val latestMuted by rememberUpdatedState(isMutedNow)
    val latestUsingExo by rememberUpdatedState(usingExo)
    val latestUsingWeb by rememberUpdatedState(usingWeb)
    val latestSetExoVol by rememberUpdatedState(onSetExoVolume)
    val latestToggleWebMute by rememberUpdatedState(onToggleWebMute)

    var mutedWebByVot by remember(videoId) { mutableStateOf(false) }

    val votActiveForCurrent = !isLocalFile &&
        !videoId.isNullOrBlank() &&
        vot.videoId == videoId &&
        vot.enabled &&
        !vot.isNativeInline &&
        !vot.audioUrl.isNullOrBlank()

    // Проверяем, не играет ли ExoPlayer уже родную русскую дорожку YouTube, иначе автозапуск для английских видео
    LaunchedEffect(videoId, title, isLocalFile, isVideoReady, usingExo, isMasterHls) {
        if (isLocalFile || videoId.isNullOrBlank()) return@LaunchedEffect
        if (usingExo && isVideoReady) {
            val nativeRuAlready = isExoPlayingRussianAudio(exoPlayer) ||
                (!isMasterHls && InnerTubeFallback.didSelectRussianAudioFor(videoId))
            if (nativeRuAlready) {
                YandexVotManager.markNativeAlreadyPlaying(videoId)
                return@LaunchedEffect
            }
        }
        if (title.isNotBlank() && title != "Видео YouTube") {
            YandexVotManager.maybeAutoStartForVideo(videoId, title, durSec)
        }
    }

    DisposableEffect(videoId) {
        onDispose {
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

    val audioPlayer = remember(videoId) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, false)
            .build()
    }

    DisposableEffect(audioPlayer) {
        onDispose {
            try { audioPlayer.release() } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(votActiveForCurrent, vot.audioUrl, vot.isHls, vot.audioUserAgent) {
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
                audioPlayer.volume = if (latestMuted && !mutedWebByVot) 0f else 1f
                audioPlayer.playWhenReady = latestPlaying && !latestBuffering
            } catch (t: Throwable) {
                NetworkClient.log("VOT player ERR: ${t.message}")
            }
        } else {
            try {
                audioPlayer.pause()
                audioPlayer.stop()
                audioPlayer.clearMediaItems()
            } catch (_: Throwable) {}
        }
    }

    // Приглушение оригинала: для официального дубляжа YT глушим оригинал в 0, для закадрового Яндекса оставляем 18%
    LaunchedEffect(votActiveForCurrent, vot.isOfficialYtDub, usingExo, usingWeb, isMutedNow, isVideoReady) {
        if (votActiveForCurrent) {
            if (usingExo) {
                val bgVol = if (isMutedNow || vot.isOfficialYtDub) 0f else 0.18f
                latestSetExoVol(bgVol)
                audioPlayer.volume = if (isMutedNow) 0f else 1f
            } else if (usingWeb) {
                if (isVideoReady && !isMutedNow) {
                    mutedWebByVot = true
                    latestToggleWebMute()
                }
                audioPlayer.volume = 1f
            }
        } else {
            if (usingExo) {
                latestSetExoVol(if (isMutedNow) 0f else 1f)
            }
            if (mutedWebByVot && usingWeb && isMutedNow) {
                mutedWebByVot = false
                latestToggleWebMute()
            } else if (!votActiveForCurrent) {
                mutedWebByVot = false
            }
        }
    }

    LaunchedEffect(votActiveForCurrent, vot.audioUrl) {
        if (!votActiveForCurrent) return@LaunchedEffect
        var lastMuteRetryMs = 0L
        while (true) {
            val shouldPlay = latestPlaying && !latestBuffering
            if (audioPlayer.playWhenReady != shouldPlay) {
                audioPlayer.playWhenReady = shouldPlay
            }
            if (latestUsingWeb && latestReady && !latestMuted) {
                val now = System.currentTimeMillis()
                if (now - lastMuteRetryMs > 1_600L) {
                    lastMuteRetryMs = now
                    mutedWebByVot = true
                    latestToggleWebMute()
                }
            }
            if (abs(audioPlayer.playbackParameters.speed - latestRate) > 0.03f) {
                audioPlayer.setPlaybackSpeed(latestRate)
            }
            val targetMs = (latestCurSec * 1000f).toLong().coerceAtLeast(0L)
            val audioPosMs = audioPlayer.currentPosition.coerceAtLeast(0L)
            val driftMs = abs(targetMs - audioPosMs)
            if (driftMs > 650L && audioPlayer.playbackState != androidx.media3.common.Player.STATE_IDLE) {
                val audioDur = audioPlayer.duration
                if (audioDur <= 0L || targetMs < audioDur - 200L) {
                    audioPlayer.seekTo(targetMs)
                }
            }
            delay(280L)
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
                    vot.isLoading -> vot.statusText ?: "ПЕРЕВОД RU..."
                    isReady -> vot.sourceLabel ?: "RU ОЗВУЧКА"
                    shortErr.isNotBlank() -> "RU: $shortErr"
                    else -> "RU ОШИБКА"
                },
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.7.sp
            )
        }
    }
}
