package com.nothingtube.app.ui.player

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchPartyManager
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun WatchPartyPlayerBridge(
    video: VideoCardItem,
    videoId: String?,
    isLocalFile: Boolean,
    isVideoReady: Boolean,
    currentlyPlaying: Boolean,
    isBuffering: Boolean,
    curSec: Float,
    playbackRate: Float,
    onApplyPlayPause: (Boolean) -> Unit,
    onApplySeekTo: (Float) -> Unit,
    onApplyRate: (Float) -> Unit,
    onSwitchRoomVideo: (VideoCardItem, Float) -> Unit
) {
    val wp by WatchPartyManager.state.collectAsState()
    val latestCurSec by rememberUpdatedState(curSec)
    val latestPlaying by rememberUpdatedState(currentlyPlaying)
    val latestBuffering by rememberUpdatedState(isBuffering)
    val latestRate by rememberUpdatedState(playbackRate)
    val latestReady by rememberUpdatedState(isVideoReady)
    val latestOnPlayPause by rememberUpdatedState(onApplyPlayPause)
    val latestOnSeekTo by rememberUpdatedState(onApplySeekTo)
    val latestOnRate by rememberUpdatedState(onApplyRate)
    val latestOnSwitchVideo by rememberUpdatedState(onSwitchRoomVideo)

    var lastAppliedSeq by remember(wp.roomCode) { mutableStateOf(-1L) }
    var lastObservedPlaying by remember(video.url) { mutableStateOf<Boolean?>(null) }
    var lastObservedRate by remember(video.url) { mutableStateOf(playbackRate) }

    LaunchedEffect(wp.isActive, wp.roomCode, wp.videoId) {
        if (!wp.isActive || wp.videoId.length != 11) return@LaunchedEffect
        if (videoId != null && wp.videoId != videoId) {
            val targetSec = WatchPartyManager.computeSyncedPositionSec(wp)
            val card = VideoCardItem(
                id = wp.videoUrl.ifBlank { "https://www.youtube.com/watch?v=${wp.videoId}" },
                url = wp.videoUrl.ifBlank { "https://www.youtube.com/watch?v=${wp.videoId}" },
                title = wp.title.ifBlank { "Совместный просмотр" },
                channel = wp.channel.ifBlank { "YouTube" },
                avatarUrl = null,
                thumbnailUrl = wp.thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/${wp.videoId}/hqdefault.jpg" },
                durationText = "",
                metaText = "СМОТРИМ ВМЕСТЕ • ${wp.roomCode}",
                isLive = false
            )
            WatchPartyManager.markApplyingRemote(1_800L)
            latestOnSwitchVideo(card, targetSec)
        }
    }

    LaunchedEffect(video.url, wp.isActive, wp.roomCode) {
        if (isLocalFile || !wp.isActive || videoId.isNullOrBlank()) return@LaunchedEffect
        if (videoId != wp.videoId && !WatchPartyManager.isJustJoined() && WatchPartyManager.canControl(wp)) {
            delay(350L)
            val now = WatchPartyManager.state.value
            if (now.isActive && now.videoId != videoId && WatchPartyManager.canControl(now)) {
                WatchPartyManager.pushVideoChange(video)
            }
        }
    }

    LaunchedEffect(wp.isActive, wp.roomCode, wp.seq, wp.isPlaying, wp.positionSec, wp.playbackRate, isVideoReady) {
        if (!wp.isActive || !isVideoReady || videoId != wp.videoId) return@LaunchedEffect
        val isFromMe = wp.updatedBy == WatchPartyManager.getClientId()
        val isInitialJoinSync = lastAppliedSeq < 0L
        if (isFromMe && !isInitialJoinSync) {
            lastAppliedSeq = wp.seq
            return@LaunchedEffect
        }
        if (!isInitialJoinSync && wp.seq <= lastAppliedSeq) return@LaunchedEffect
        lastAppliedSeq = wp.seq

        val targetSec = WatchPartyManager.computeSyncedPositionSec(wp)
        val drift = abs(latestCurSec - targetSec)
        val isSeekAction = wp.lastAction == "seek" || isInitialJoinSync
        val needSeek = (isSeekAction && drift > 1.2f) || drift > 2.4f
        val needPlayChange = wp.isPlaying != latestPlaying
        val needRateChange = abs(wp.playbackRate - latestRate) > 0.05f

        if (needSeek || needPlayChange || needRateChange) {
            WatchPartyManager.markApplyingRemote(1_250L)
            if (needRateChange) latestOnRate(wp.playbackRate)
            if (needSeek) latestOnSeekTo(targetSec)
            if (needPlayChange) latestOnPlayPause(wp.isPlaying)
        }
    }

    LaunchedEffect(wp.isActive, wp.roomCode, isVideoReady, currentlyPlaying, isBuffering, playbackRate) {
        if (!wp.isActive || !isVideoReady || isLocalFile || videoId != wp.videoId) return@LaunchedEffect
        if (isBuffering) return@LaunchedEffect
        val prevP = lastObservedPlaying
        val prevR = lastObservedRate
        if (prevP == null) {
            lastObservedPlaying = currentlyPlaying
            lastObservedRate = playbackRate
            return@LaunchedEffect
        }
        val playChanged = currentlyPlaying != prevP
        val rateChanged = abs(playbackRate - prevR) > 0.05f
        lastObservedPlaying = currentlyPlaying
        lastObservedRate = playbackRate

        if (!playChanged && !rateChanged) return@LaunchedEffect
        if (WatchPartyManager.isApplyingRemote() || !WatchPartyManager.canControl()) return@LaunchedEffect

        if (playChanged && !currentlyPlaying) {
            delay(260L)
            if (latestBuffering || latestPlaying || WatchPartyManager.isApplyingRemote()) return@LaunchedEffect
        }
        val reason = when {
            rateChanged && !playChanged -> "rate"
            currentlyPlaying -> "play"
            else -> "pause"
        }
        WatchPartyManager.pushPlaybackState(
            isPlaying = latestPlaying,
            positionSec = latestCurSec,
            playbackRate = latestRate,
            reason = reason
        )
    }

    LaunchedEffect(wp.isActive, wp.roomCode, video.url) {
        if (!wp.isActive || isLocalFile) return@LaunchedEffect
        var lastTickSec = latestCurSec
        var lastTickMs = System.currentTimeMillis()
        var lastHostSyncMs = System.currentTimeMillis()
        while (true) {
            delay(500L)
            val nowMs = System.currentTimeMillis()
            val cur = latestCurSec
            val dtSec = ((nowMs - lastTickMs) / 1000f).coerceIn(0.1f, 3f)
            if (latestReady && !latestBuffering && videoId == WatchPartyManager.state.value.videoId) {
                val expected = lastTickSec + (if (latestPlaying) dtSec * latestRate else 0f)
                val jump = abs(cur - expected)
                if (jump > 2.2f && !WatchPartyManager.isApplyingRemote() && WatchPartyManager.canControl()) {
                    WatchPartyManager.pushPlaybackState(
                        isPlaying = latestPlaying,
                        positionSec = cur,
                        playbackRate = latestRate,
                        reason = "seek"
                    )
                    lastHostSyncMs = nowMs
                } else if (WatchPartyManager.state.value.isHost && latestPlaying && (nowMs - lastHostSyncMs) >= 10_000L && !WatchPartyManager.isApplyingRemote()) {
                    WatchPartyManager.pushPlaybackState(
                        isPlaying = true,
                        positionSec = cur,
                        playbackRate = latestRate,
                        reason = "sync"
                    )
                    lastHostSyncMs = nowMs
                }
            }
            lastTickSec = cur
            lastTickMs = nowMs
        }
    }
}

@Composable
fun WatchPartyVideoBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wp by WatchPartyManager.state.collectAsState()
    val banner by WatchPartyManager.bannerText.collectAsState()
    if (!wp.isActive && banner == null) return

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (wp.isActive) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xCC0A0A0D))
                    .border(
                        1.dp,
                        if (wp.isConnected) Color(0xFF30D158).copy(alpha = 0.8f) else Color(0xFFFFB300),
                        CircleShape
                    )
                    .clickable(onClick = onClick)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (wp.isConnected) Color(0xFF30D158) else Color(0xFFFFB300))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${wp.roomCode} • ${wp.memberCount}",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }
        AnimatedVisibility(
            visible = banner != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xDD0A0A0D))
                    .border(1.dp, NothingColors.Red.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = banner ?: "",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun WatchPartyDialog(
    currentVideo: VideoCardItem?,
    currentSec: Float = 0f,
    isPlaying: Boolean = false,
    playbackRate: Float = 1f,
    onOpenRoomVideo: ((VideoCardItem, Float) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val wp by WatchPartyManager.state.collectAsState()
    val savedNick by WatchPartyManager.nickname.collectAsState()

    var nickInput by remember(savedNick) { mutableStateOf(savedNick) }
    var codeInput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    val quickReactions = remember { listOf("🔥", "😂", "😱", "❤️", "👍", "💀") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, if (wp.isActive) Color(0xFF30D158).copy(alpha = 0.6f) else NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = if (wp.isActive) Color(0xFF30D158) else NothingColors.Red,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "СМОТРЕТЬ ВМЕСТЕ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = if (wp.isActive) {
                                    "Комната ${wp.roomCode} • зрителей: ${wp.memberCount}"
                                } else {
                                    "Синхронный просмотр с друзьями"
                                },
                                color = if (wp.isActive) Color(0xFF30D158) else NothingColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = nickInput,
                        onValueChange = { nickInput = it.take(20) },
                        label = { Text("Твоё имя в комнате", fontSize = 11.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NothingColors.SurfaceElevated,
                            unfocusedContainerColor = NothingColors.SurfaceElevated,
                            focusedBorderColor = NothingColors.Red,
                            unfocusedBorderColor = NothingColors.Border,
                            focusedTextColor = NothingColors.White,
                            unfocusedTextColor = NothingColors.White,
                            cursorColor = NothingColors.Red
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (nickInput.trim() != savedNick && nickInput.isNotBlank()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.Red)
                                .clickable {
                                    WatchPartyManager.setNickname(nickInput)
                                    NothingHaptics.tick()
                                    note = "Имя сохранено"
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Text("OK", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (wp.isActive) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, Color(0xFF30D158).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "КОД КОМНАТЫ",
                                    color = NothingColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = wp.roomCode,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    letterSpacing = 3.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(NothingColors.Surface)
                                        .border(1.dp, NothingColors.Border, CircleShape)
                                        .clickable {
                                            clipboard.setText(AnnotatedString(WatchPartyManager.buildInviteLink(wp)))
                                            NothingHaptics.confirm()
                                            note = "Ссылка-приглашение скопирована"
                                        }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", tint = NothingColors.White, modifier = Modifier.size(17.dp))
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(NothingColors.Red)
                                        .clickable {
                                            try {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, WatchPartyManager.buildInviteShareText(wp))
                                                }
                                                context.startActivity(Intent.createChooser(send, "Пригласить в комнату"))
                                            } catch (_: Throwable) {
                                            }
                                        }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Поделиться", tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                            }
                        }

                        Text(
                            text = "В комнате (${wp.memberCount}): ${wp.memberNames.joinToString(", ")}",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
                        )

                        if (wp.isHost) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Управляет только создатель", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Text("Гости не смогут ставить паузу и перематывать", color = NothingColors.TextSecondary, fontSize = 10.sp)
                                }
                                Switch(
                                    checked = wp.hostOnly,
                                    onCheckedChange = { WatchPartyManager.setHostOnly(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = NothingColors.Red,
                                        uncheckedThumbColor = NothingColors.TextSecondary,
                                        uncheckedTrackColor = NothingColors.Surface,
                                        uncheckedBorderColor = NothingColors.Border
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "БЫСТРЫЕ РЕАКЦИИ И ЧАТ",
                        color = NothingColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        quickReactions.forEach { emoji ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, CircleShape)
                                    .clickable {
                                        NothingHaptics.tick()
                                        WatchPartyManager.sendChatOrReaction(emoji)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(text = emoji, fontSize = 16.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it.take(80) },
                            placeholder = { Text("Написать сообщение...", color = NothingColors.TextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NothingColors.SurfaceElevated,
                                unfocusedContainerColor = NothingColors.SurfaceElevated,
                                focusedBorderColor = NothingColors.Red,
                                unfocusedBorderColor = NothingColors.Border,
                                focusedTextColor = NothingColors.White,
                                unfocusedTextColor = NothingColors.White,
                                cursorColor = NothingColors.Red
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (chatInput.isNotBlank()) NothingColors.Red else NothingColors.SurfaceElevated)
                                .clickable(enabled = chatInput.isNotBlank()) {
                                    WatchPartyManager.sendChatOrReaction(chatInput)
                                    chatInput = ""
                                    NothingHaptics.tick()
                                }
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = "Отправить", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (currentVideo == null && onOpenRoomVideo != null && wp.videoId.length == 11) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(Color(0xFF30D158))
                                    .clickable {
                                        val card = VideoCardItem(
                                            id = wp.videoUrl,
                                            url = wp.videoUrl,
                                            title = wp.title.ifBlank { "Совместный просмотр" },
                                            channel = wp.channel.ifBlank { "YouTube" },
                                            avatarUrl = null,
                                            thumbnailUrl = wp.thumbnailUrl,
                                            durationText = "",
                                            metaText = "КОМНАТА ${wp.roomCode}",
                                            isLive = false
                                        )
                                        onDismiss()
                                        onOpenRoomVideo(card, WatchPartyManager.computeSyncedPositionSec(wp))
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("К ВИДЕО", color = Color.Black, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Red, CircleShape)
                                .clickable {
                                    WatchPartyManager.leaveRoom()
                                    NothingHaptics.tap()
                                    note = "Вы вышли из комнаты"
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text("ВЫЙТИ", color = NothingColors.Red, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                } else {
                    if (currentVideo != null && !currentVideo.url.startsWith("file://")) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(NothingColors.Red)
                                .clickable(enabled = !busy) {
                                    if (nickInput.isNotBlank()) WatchPartyManager.setNickname(nickInput)
                                    busy = true
                                    err = null
                                    note = null
                                    scope.launch {
                                        val res = WatchPartyManager.createRoom(
                                            video = currentVideo,
                                            positionSec = currentSec,
                                            isPlaying = isPlaying,
                                            playbackRate = playbackRate
                                        )
                                        res.onSuccess {
                                            NothingHaptics.confirm()
                                            note = "Комната $it создана — отправь ссылку другу"
                                        }.onFailure {
                                            err = it.message ?: "Ошибка создания комнаты"
                                        }
                                        busy = false
                                    }
                                }
                                .padding(vertical = 13.dp)
                        ) {
                            if (busy) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Text(
                                    text = "СОЗДАТЬ КОМНАТУ ДЛЯ ЭТОГО ВИДЕО",
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    } else {
                        Text(
                            text = "Чтобы создать новую комнату, открой любое видео и нажми «ВМЕСТЕ». Чтобы присоединиться — введи код ниже:",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it
                            err = null
                        },
                        placeholder = { Text("Код комнаты или ссылка от друга", color = NothingColors.TextMuted, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NothingColors.SurfaceElevated,
                            unfocusedContainerColor = NothingColors.SurfaceElevated,
                            focusedBorderColor = NothingColors.Red,
                            unfocusedBorderColor = NothingColors.Border,
                            focusedTextColor = NothingColors.White,
                            unfocusedTextColor = NothingColors.White,
                            cursorColor = NothingColors.Red
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(if (codeInput.isNotBlank() && !busy) NothingColors.White else NothingColors.SurfaceElevated)
                            .clickable(enabled = codeInput.isNotBlank() && !busy) {
                                if (nickInput.isNotBlank()) WatchPartyManager.setNickname(nickInput)
                                busy = true
                                err = null
                                note = null
                                scope.launch {
                                    val res = WatchPartyManager.joinRoom(codeInput)
                                    res.onSuccess { joined ->
                                        NothingHaptics.confirm()
                                        val curVid = currentVideo?.url?.let { InnerTubeFallback.extractVideoId(it) }
                                        if (joined.videoId.length == 11 && joined.videoId != curVid && onOpenRoomVideo != null) {
                                            val card = VideoCardItem(
                                                id = joined.videoUrl,
                                                url = joined.videoUrl,
                                                title = joined.title.ifBlank { "Совместный просмотр" },
                                                channel = joined.channel.ifBlank { "YouTube" },
                                                avatarUrl = null,
                                                thumbnailUrl = joined.thumbnailUrl,
                                                durationText = "",
                                                metaText = "СМОТРИМ ВМЕСТЕ • ${joined.roomCode}",
                                                isLive = false
                                            )
                                            onDismiss()
                                            onOpenRoomVideo(card, WatchPartyManager.computeSyncedPositionSec(joined))
                                        }
                                    }.onFailure {
                                        err = it.message ?: "Не удалось войти в комнату"
                                    }
                                    busy = false
                                }
                            }
                            .padding(vertical = 11.dp)
                    ) {
                        Text(
                            text = if (busy) "ПОДКЛЮЧЕНИЕ..." else "ВОЙТИ В КОМНАТУ",
                            color = if (codeInput.isNotBlank() && !busy) Color.Black else NothingColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }

                val shownErr = err ?: wp.errorText
                if (!shownErr.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = shownErr,
                        color = NothingColors.Red,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                } else if (!note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = note ?: "",
                        color = Color(0xFF30D158),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
