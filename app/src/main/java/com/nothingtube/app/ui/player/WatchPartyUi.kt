package com.nothingtube.app.ui.player

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.nothingtube.app.data.SocialFriendsManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchInvite
import com.nothingtube.app.data.WatchPartyManager
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.nothingtube.app.data.WatchPartyFloatingReaction
import kotlin.math.abs
import kotlin.math.sin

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
    isPlayWhenReady: Boolean = currentlyPlaying,
    getExactPosSec: () -> Float = { curSec },
    onApplyPlayPause: (Boolean) -> Unit,
    onApplySeekTo: (Float) -> Unit,
    onApplyExactSeekTo: (Float) -> Unit = onApplySeekTo,
    onApplyTempSpeed: (Float) -> Unit = {},
    onApplyRate: (Float) -> Unit,
    onSwitchRoomVideo: (VideoCardItem, Float) -> Unit
) {
    val wp by WatchPartyManager.state.collectAsState()
    val latestGetExactPos by rememberUpdatedState(getExactPosSec)
    val latestPlayWhenReady by rememberUpdatedState(isPlayWhenReady)
    val latestOnExactSeekTo by rememberUpdatedState(onApplyExactSeekTo)
    val latestOnTempSpeed by rememberUpdatedState(onApplyTempSpeed)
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
        val actualCurSec = latestGetExactPos()
        val signedDrift = targetSec - actualCurSec
        val drift = abs(signedDrift)
        val isPauseAction = wp.lastAction == "pause" || !wp.isPlaying
        val isSeekAction = wp.lastAction == "seek" || isInitialJoinSync
        val isPlayAction = wp.lastAction == "play"
        val needHardSeek = when {
            isPauseAction -> drift > 0.15f
            isSeekAction -> drift > 0.7f
            isPlayAction -> drift > 2.2f
            else -> drift > 3.2f
        }
        val needPlayChange = wp.isPlaying != latestPlayWhenReady
        val needRateChange = abs(wp.playbackRate - latestRate) > 0.05f

        if (needHardSeek || needPlayChange || needRateChange) {
            WatchPartyManager.markApplyingRemote(if (isPauseAction) 700L else 1_100L)
            if (needRateChange) latestOnRate(wp.playbackRate)
            if (isPauseAction) {
                latestOnTempSpeed(wp.playbackRate)
                if (needPlayChange) latestOnPlayPause(false)
                if (needHardSeek) latestOnExactSeekTo(targetSec)
            } else {
                if (needHardSeek) latestOnSeekTo(targetSec)
                if (needPlayChange) latestOnPlayPause(wp.isPlaying)
            }
        } else if (wp.isPlaying && drift > 0.35f) {
            val factor = if (signedDrift > 0f) 1.06f else 0.94f
            latestOnTempSpeed((wp.playbackRate * factor).coerceIn(0.5f, 2.5f))
        } else {
            latestOnTempSpeed(wp.playbackRate)
        }
    }

    LaunchedEffect(wp.isActive, wp.hostOnly, wp.isHost, wp.isPlaying, isVideoReady, isPlayWhenReady) {
        if (!wp.isActive || !wp.hostOnly || wp.isHost || !isVideoReady) return@LaunchedEffect
        if (videoId != wp.videoId) return@LaunchedEffect
        if (wp.isPlaying != isPlayWhenReady) {
            delay(120L)
            val nowWp = WatchPartyManager.state.value
            if (nowWp.isActive && nowWp.hostOnly && !nowWp.isHost && nowWp.isPlaying != latestPlayWhenReady) {
                WatchPartyManager.markApplyingRemote(700L)
                latestOnPlayPause(nowWp.isPlaying)
                if (!nowWp.isPlaying) {
                    val target = WatchPartyManager.computeSyncedPositionSec(nowWp)
                    if (abs(latestGetExactPos() - target) > 0.15f) latestOnExactSeekTo(target)
                }
            }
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
            delay(90L)
            if (latestBuffering || latestPlaying || WatchPartyManager.isApplyingRemote()) return@LaunchedEffect
        }
        val reason = when {
            rateChanged && !playChanged -> "rate"
            currentlyPlaying -> "play"
            else -> "pause"
        }
        WatchPartyManager.pushPlaybackState(
            isPlaying = latestPlaying,
            positionSec = latestGetExactPos(),
            playbackRate = latestRate,
            reason = reason
        )
    }

    LaunchedEffect(wp.isActive, wp.roomCode, video.url) {
        if (!wp.isActive || isLocalFile) return@LaunchedEffect
        var lastTickSec = latestGetExactPos()
        var lastTickMs = System.currentTimeMillis()
        var lastHostSyncMs = System.currentTimeMillis()
        var lastSpeedNudgeMs = 0L
        var appliedNudge = false
        while (true) {
            delay(400L)
            val nowMs = System.currentTimeMillis()
            val cur = latestGetExactPos()
            val dtSec = ((nowMs - lastTickMs) / 1000f).coerceIn(0.05f, 3f)
            val stNow = WatchPartyManager.state.value
            if (latestReady && !latestBuffering && videoId == stNow.videoId) {
                val expected = lastTickSec + (if (latestPlaying) dtSec * latestRate else 0f)
                val jump = abs(cur - expected)
                if (jump > 1.8f && !WatchPartyManager.isApplyingRemote() && WatchPartyManager.canControl(stNow)) {
                    WatchPartyManager.pushPlaybackState(
                        isPlaying = latestPlaying,
                        positionSec = cur,
                        playbackRate = latestRate,
                        reason = "seek"
                    )
                    lastHostSyncMs = nowMs
                } else if (stNow.isHost && latestPlaying && (nowMs - lastHostSyncMs) >= 8_500L && !WatchPartyManager.isApplyingRemote()) {
                    WatchPartyManager.pushPlaybackState(
                        isPlaying = true,
                        positionSec = cur,
                        playbackRate = latestRate,
                        reason = "sync"
                    )
                    lastHostSyncMs = nowMs
                } else if (!stNow.isHost && stNow.isPlaying && latestPlaying && (nowMs - lastSpeedNudgeMs) >= 1_200L && !WatchPartyManager.isApplyingRemote()) {
                    lastSpeedNudgeMs = nowMs
                    val target = WatchPartyManager.computeSyncedPositionSec(stNow)
                    val signedDrift = target - cur
                    val absDrift = abs(signedDrift)
                    if (absDrift > 3.5f) {
                        WatchPartyManager.markApplyingRemote(1_200L)
                        latestOnTempSpeed(stNow.playbackRate)
                        appliedNudge = false
                        latestOnSeekTo(target)
                    } else if (absDrift > 0.35f) {
                        val factor = if (signedDrift > 0f) 1.06f else 0.94f
                        latestOnTempSpeed((stNow.playbackRate * factor).coerceIn(0.5f, 2.5f))
                        appliedNudge = true
                    } else if (appliedNudge) {
                        latestOnTempSpeed(stNow.playbackRate)
                        appliedNudge = false
                    }
                }
            }
            lastTickSec = cur
            lastTickMs = nowMs
        }
    }
}

@Composable
fun GlobalWatchInviteBanner(
    onAcceptInvite: (WatchInvite) -> Unit,
    modifier: Modifier = Modifier
) {
    if (rememberEffectivePipMode(false)) return
    val invites by SocialFriendsManager.incomingInvites.collectAsState()
    val invite = invites.firstOrNull()
    AnimatedVisibility(
        visible = invite != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        if (invite != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF2121216),
                border = BorderStroke(1.dp, Color(0xFF30D158).copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF30D158).copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = Color(0xFF30D158),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${invite.fromName} зовёт смотреть вместе",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = invite.title.ifBlank { "Комната ${invite.roomCode}" },
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF30D158))
                            .clickable {
                                NothingHaptics.confirm()
                                SocialFriendsManager.dismissInvite(invite.id)
                                onAcceptInvite(invite)
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "СМОТРЕТЬ",
                            color = Color.Black,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable {
                                NothingHaptics.tick()
                                SocialFriendsManager.dismissInvite(invite.id)
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Отклонить",
                            tint = NothingColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WatchPartyFloatingReactionsOverlay(
    modifier: Modifier = Modifier
) {
    val reactions by WatchPartyManager.floatingReactions.collectAsState()
    if (reactions.isEmpty()) return
    BoxWithConstraints(modifier = modifier) {
        val maxW = maxWidth
        val maxH = maxHeight
        reactions.forEach { reaction ->
            FloatingReactionBubble(
                reaction = reaction,
                maxWidthDp = maxW,
                maxHeightDp = maxH
            )
        }
    }
}

@Composable
private fun FloatingReactionBubble(
    reaction: WatchPartyFloatingReaction,
    maxWidthDp: androidx.compose.ui.unit.Dp,
    maxHeightDp: androidx.compose.ui.unit.Dp
) {
    val prog = remember(reaction.id) { Animatable(0f) }
    LaunchedEffect(reaction.id) {
        prog.animateTo(1f, animationSpec = tween(durationMillis = 2_600, easing = LinearEasing))
    }
    val p = prog.value
    val riseY = maxHeightDp * (0.78f - p * 0.68f)
    val swayX = (sin(p * 6.28f) * 14f).dp
    val baseX = (maxWidthDp * reaction.laneFrac).coerceIn(12.dp, (maxWidthDp - 72.dp).coerceAtLeast(12.dp))
    val fade = when {
        p < 0.12f -> p / 0.12f
        p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val sc = if (p < 0.16f) 0.65f + (p / 0.16f) * 0.45f else 1.05f - (p * 0.1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset(x = baseX + swayX, y = riseY)
            .alpha(fade)
            .graphicsLayer { scaleX = sc; scaleY = sc }
    ) {
        Text(text = reaction.emoji, fontSize = 26.sp)
        if (reaction.senderName.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xA808080D))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = reaction.senderName.take(12),
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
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
    var showQuickEmojis by remember { mutableStateOf(false) }
    val emojis = remember { listOf("🔥", "😂", "😱", "❤️", "👍") }
    if (!wp.isActive && banner == null) return

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (wp.isActive) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    val unreadTag = if (wp.unreadChatCount > 0) " • +${wp.unreadChatCount}" else ""
                    Text(
                        text = "${wp.roomCode} • ${wp.memberCount}$unreadTag",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xCC0A0A0D))
                        .border(1.dp, if (showQuickEmojis) NothingColors.Red else Color(0x40FFFFFF), CircleShape)
                        .clickable {
                            NothingHaptics.tick()
                            showQuickEmojis = !showQuickEmojis
                        }
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text("🔥", fontSize = 11.sp)
                }
            }
            AnimatedVisibility(visible = showQuickEmojis, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xD80A0A0F))
                        .border(0.8.dp, Color(0x38FFFFFF), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    emojis.forEach { em ->
                        Text(
                            text = em,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .clickable {
                                    NothingHaptics.tick()
                                    WatchPartyManager.sendFloatingReaction(em)
                                    showQuickEmojis = false
                                }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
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
    val myCode by SocialFriendsManager.myFriendCode.collectAsState()
    val friends by SocialFriendsManager.friends.collectAsState()
    val incomingReqs by SocialFriendsManager.incomingRequests.collectAsState()
    val incomingInvites by SocialFriendsManager.incomingInvites.collectAsState()

    var activeTab by remember {
        mutableStateOf(
            when {
                incomingInvites.isNotEmpty() || incomingReqs.isNotEmpty() -> "friends"
                wp.isActive && wp.unreadChatCount > 0 -> "chat"
                else -> "room"
            }
        )
    }
    var nickInput by remember(savedNick) { mutableStateOf(savedNick) }
    var codeInput by remember { mutableStateOf("") }
    var friendCodeInput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var dmFriend by remember { mutableStateOf<com.nothingtube.app.data.FriendEntry?>(null) }
    var dmInput by remember { mutableStateOf("") }
    val allDmMap by SocialFriendsManager.dmMessages.collectAsState()
    val dmListState = rememberLazyListState()

    LaunchedEffect(dmFriend?.code) {
        val target = dmFriend ?: return@LaunchedEffect
        while (true) {
            SocialFriendsManager.fetchDirectMessages(target.code)
            delay(3_500L)
        }
    }

    val activeDmMsgs = dmFriend?.let { allDmMap[it.code].orEmpty() }.orEmpty()
    LaunchedEffect(dmFriend?.code, activeDmMsgs.size) {
        if (dmFriend != null && activeDmMsgs.isNotEmpty()) {
            try { dmListState.animateScrollToItem(activeDmMsgs.lastIndex) } catch (_: Throwable) {}
        }
    }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    val quickReactions = remember { listOf("🔥", "😂", "😱", "❤️", "👍", "💀") }
    val msgTimeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val chatListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        SocialFriendsManager.refreshNow()
    }

    DisposableEffect(activeTab) {
        WatchPartyManager.setChatTabOpen(activeTab == "chat")
        onDispose { WatchPartyManager.setChatTabOpen(false) }
    }

    LaunchedEffect(activeTab, wp.messages.size) {
        if (activeTab == "chat" && wp.messages.isNotEmpty()) {
            try { chatListState.animateScrollToItem(wp.messages.lastIndex) } catch (_: Throwable) {}
        }
    }

    fun openJoinedRoom(joined: com.nothingtube.app.data.WatchPartyRoomState) {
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
    }

    val friendsBadgeCount = incomingReqs.size + incomingInvites.size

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
                .padding(horizontal = 14.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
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
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "СМОТРЕТЬ ВМЕСТЕ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.1.sp
                            )
                            Text(
                                text = if (wp.isActive) "Комната ${wp.roomCode} • зрителей: ${wp.memberCount}" else "Твой код друга: $myCode",
                                color = if (wp.isActive) Color(0xFF30D158) else NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    val tabDefs = listOf(
                        Triple("room", "КОМНАТА", if (wp.isActive) wp.memberCount else 0),
                        Triple("queue", "ОЧЕРЕДЬ", wp.queue.size),
                        Triple("chat", "ЧАТ", wp.unreadChatCount),
                        Triple("friends", "ДРУЗЬЯ", friendsBadgeCount)
                    )
                    tabDefs.forEach { (id, lbl, badge) ->
                        val sel = activeTab == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (sel) NothingColors.Red else NothingColors.SurfaceElevated)
                                .border(1.dp, if (sel) NothingColors.Red else NothingColors.Border, CircleShape)
                                .clickable {
                                    NothingHaptics.tick()
                                    activeTab = id
                                    err = null
                                    note = null
                                }
                                .padding(vertical = 8.dp, horizontal = 3.dp)
                        ) {
                            val textVal = if (badge > 0 && id != "room") "$lbl($badge)" else lbl
                            Text(
                                text = textVal,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (activeTab) {
                    "queue" -> {
                        if (!wp.isActive) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                                    .padding(20.dp)
                            ) {
                                Text("Общая очередь комнаты", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Создай комнату или зайди к другу — все участники смогут накидывать следующие видео в общий список.", color = NothingColors.TextSecondary, fontSize = 11.sp)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (currentVideo != null && !currentVideo.url.startsWith("file://")) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(NothingColors.SurfaceElevated)
                                            .border(1.dp, Color(0xFF30D158).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                            .clickable {
                                                val ok = WatchPartyManager.addToRoomQueue(currentVideo)
                                                note = if (ok) "Текущее видео добавлено в очередь" else "Видео уже в очереди"
                                            }
                                            .padding(vertical = 9.dp)
                                    ) {
                                        Text("+ ДОБАВИТЬ ТЕКУЩЕЕ ВИДЕО В ОЧЕРЕДЬ", color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(270.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(NothingColors.SurfaceElevated)
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                                ) {
                                    if (wp.queue.isEmpty()) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.matchParentSize().padding(16.dp)) {
                                            Text(
                                                text = "Очередь комнаты пуста. Нажми ⋮ на любой карточке в ленте -> «В очередь комнаты».",
                                                color = NothingColors.TextMuted,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    } else {
                                        LazyColumn(
                                            contentPadding = PaddingValues(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(wp.queue, key = { it.id }) { qItem ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(NothingColors.Surface)
                                                        .border(0.8.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(qItem.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${qItem.channel} • от ${qItem.addedBy}", color = NothingColors.TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    if (WatchPartyManager.canControl(wp)) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFF30D158))
                                                                .clickable {
                                                                    NothingHaptics.confirm()
                                                                    WatchPartyManager.playFromRoomQueue(qItem)
                                                                    onDismiss()
                                                                }
                                                        ) {
                                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Включить", tint = Color.Black, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = "Удалить",
                                                        tint = NothingColors.Red,
                                                        modifier = Modifier.size(17.dp).clickable { WatchPartyManager.removeFromRoomQueue(qItem.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "chat" -> {
                        if (!wp.isActive) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                                    .padding(20.dp)
                            ) {
                                Text(
                                    text = "Чат работает внутри комнаты",
                                    color = NothingColors.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Создай комнату или пригласи друга — и сможете переписываться прямо во время просмотра.",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(NothingColors.Red)
                                        .clickable { activeTab = "room" }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text("К КОМНАТЕ", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(270.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                            ) {
                                if (wp.messages.isEmpty()) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.matchParentSize().padding(16.dp)) {
                                        Text(
                                            text = "Сообщений пока нет — напиши первым!",
                                            color = NothingColors.TextMuted,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp
                                        )
                                    }
                                } else {
                                    val myClientId = WatchPartyManager.getClientId()
                                    LazyColumn(
                                        state = chatListState,
                                        contentPadding = PaddingValues(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(wp.messages, key = { it.id }) { msg ->
                                            val isMine = msg.senderId == myClientId
                                            val timeStr = if (msg.timestampMs > 0L) msgTimeFmt.format(Date(msg.timestampMs)) else ""
                                            Column(
                                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (!isMine) {
                                                    Text(
                                                        text = msg.senderName,
                                                        color = Color(0xFF30D158),
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp,
                                                        modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .widthIn(max = 270.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (isMine) NothingColors.Red else NothingColors.Surface)
                                                        .border(1.dp, if (isMine) NothingColors.Red else NothingColors.Border, RoundedCornerShape(14.dp))
                                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                                ) {
                                                    Text(
                                                        text = msg.text,
                                                        color = Color.White,
                                                        fontSize = 13.sp,
                                                        lineHeight = 17.sp
                                                    )
                                                    if (timeStr.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = timeStr,
                                                            color = if (isMine) Color(0xCCFFFFFF) else NothingColors.TextMuted,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontSize = 8.sp,
                                                            modifier = Modifier.align(Alignment.End)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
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
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(text = emoji, fontSize = 15.sp)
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
                                    onValueChange = { chatInput = it.take(240) },
                                    placeholder = { Text("Сообщение в чат...", color = NothingColors.TextMuted, fontSize = 12.sp) },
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
                        }
                    }

                    "friends" -> {
                        val openDm = dmFriend
                        if (openDm != null) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.SurfaceElevated)
                                            .clickable { dmFriend = null }
                                    ) {
                                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(openDm.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (openDm.isOnline) "Онлайн • Личный чат" else "Личный чат • ${openDm.code}", color = if (openDm.isOnline) Color(0xFF30D158) else NothingColors.TextMuted, fontSize = 10.sp)
                                    }
                                    if (currentVideo != null && !currentVideo.url.startsWith("file://")) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(NothingColors.Red)
                                                .clickable(enabled = !busy) {
                                                    busy = true
                                                    scope.launch {
                                                        SocialFriendsManager.sendDirectMessage(openDm.code, "Посмотри это видео!", currentVideo)
                                                        NothingHaptics.confirm()
                                                        busy = false
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ВИДЕО", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(NothingColors.SurfaceElevated)
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                                ) {
                                    if (activeDmMsgs.isEmpty()) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.matchParentSize().padding(16.dp)) {
                                            Text("Напиши ${openDm.name} или отправь видео", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                                        }
                                    } else {
                                        LazyColumn(
                                            state = dmListState,
                                            contentPadding = PaddingValues(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(activeDmMsgs, key = { it.id }) { msg ->
                                                val isMine = msg.senderCode == myCode
                                                val timeStr = if (msg.timestampMs > 0L) msgTimeFmt.format(Date(msg.timestampMs)) else ""
                                                Column(
                                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .widthIn(max = 270.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (isMine) NothingColors.Red else NothingColors.Surface)
                                                            .border(1.dp, if (isMine) NothingColors.Red else NothingColors.Border, RoundedCornerShape(14.dp))
                                                            .padding(horizontal = 11.dp, vertical = 7.dp)
                                                    ) {
                                                        if (msg.text.isNotBlank()) {
                                                            Text(msg.text, color = Color.White, fontSize = 13.sp, lineHeight = 17.sp)
                                                        }
                                                        val vCard = msg.toVideoCard()
                                                        if (vCard != null) {
                                                            Spacer(modifier = Modifier.height(5.dp))
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .background(Color(0x33000000))
                                                                    .clickable {
                                                                        onDismiss()
                                                                        onOpenRoomVideo?.invoke(vCard, 0f)
                                                                    }
                                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF30D158), modifier = Modifier.size(16.dp))
                                                                Text(
                                                                    text = vCard.title,
                                                                    color = Color.White,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontSize = 11.sp,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                        }
                                                        if (timeStr.isNotBlank()) {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(timeStr, color = if (isMine) Color(0xCCFFFFFF) else NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 8.sp, modifier = Modifier.align(Alignment.End))
                                                        }
                                                    }
                                                }
                                            }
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
                                        value = dmInput,
                                        onValueChange = { dmInput = it.take(240) },
                                        placeholder = { Text("Личное сообщение...", color = NothingColors.TextMuted, fontSize = 12.sp) },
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
                                            .background(if (dmInput.isNotBlank()) NothingColors.Red else NothingColors.SurfaceElevated)
                                            .clickable(enabled = dmInput.isNotBlank()) {
                                                val txt = dmInput
                                                dmInput = ""
                                                NothingHaptics.tick()
                                                scope.launch { SocialFriendsManager.sendDirectMessage(openDm.code, txt) }
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = "Отправить", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(370.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Карточка своего кода друга
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column {
                                    Text("ТВОЙ КОД ДРУГА", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                                    Text(myCode, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 2.5.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Surface)
                                            .border(1.dp, NothingColors.Border, CircleShape)
                                            .clickable {
                                                clipboard.setText(AnnotatedString(myCode))
                                                NothingHaptics.confirm()
                                                note = "Код друга $myCode скопирован"
                                            }
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                            .clickable {
                                                try {
                                                    val send = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, "Добавляй меня в друзья в NothingTube! Мой код: $myCode")
                                                    }
                                                    context.startActivity(Intent.createChooser(send, "Поделиться кодом друга"))
                                                } catch (_: Throwable) {
                                                }
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Поделиться", tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }

                            // Добавить друга
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = friendCodeInput,
                                    onValueChange = { friendCodeInput = it.take(12); err = null },
                                    placeholder = { Text("Код друга (6 символов)", color = NothingColors.TextMuted, fontSize = 11.sp) },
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
                                        .background(if (friendCodeInput.isNotBlank() && !busy) NothingColors.Red else NothingColors.SurfaceElevated)
                                        .clickable(enabled = friendCodeInput.isNotBlank() && !busy) {
                                            busy = true
                                            err = null
                                            note = null
                                            scope.launch {
                                                val res = SocialFriendsManager.addFriendByCode(friendCodeInput)
                                                res.onSuccess {
                                                    NothingHaptics.confirm()
                                                    friendCodeInput = ""
                                                    note = "Добавлен: ${it.name} (${it.code})"
                                                }.onFailure {
                                                    err = it.message ?: "Ошибка добавления"
                                                }
                                                busy = false
                                            }
                                        }
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Добавить", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Входящие приглашения посмотреть вместе
                            if (incomingInvites.isNotEmpty()) {
                                Text("ПРИГЛАШЕНИЯ СМОТРЕТЬ (${incomingInvites.size})", color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                incomingInvites.forEach { inv ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF30D158).copy(alpha = 0.12f))
                                            .border(1.dp, Color(0xFF30D158).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inv.fromName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(inv.title, color = NothingColors.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF30D158))
                                                .clickable {
                                                    NothingHaptics.confirm()
                                                    SocialFriendsManager.dismissInvite(inv.id)
                                                    scope.launch {
                                                        val res = WatchPartyManager.joinRoom(inv.roomCode)
                                                        res.onSuccess { openJoinedRoom(it) }
                                                            .onFailure { err = it.message }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("ЗАЙТИ", color = Color.Black, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Отклонить",
                                            tint = NothingColors.TextSecondary,
                                            modifier = Modifier.size(18.dp).clickable { SocialFriendsManager.dismissInvite(inv.id) }
                                        )
                                    }
                                }
                            }

                            // Входящие заявки в друзья
                            if (incomingReqs.isNotEmpty()) {
                                Text("ЗАЯВКИ В ДРУЗЬЯ (${incomingReqs.size})", color = NothingColors.Red, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                incomingReqs.forEach { req ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(NothingColors.SurfaceElevated)
                                            .border(1.dp, NothingColors.Red.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.fromName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                            Text("Код: ${req.fromCode}", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF30D158))
                                                .clickable {
                                                    NothingHaptics.confirm()
                                                    SocialFriendsManager.acceptFriendRequest(req)
                                                    note = "${req.fromName} теперь в друзьях"
                                                }
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Принять", tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(NothingColors.Surface)
                                                .clickable { SocialFriendsManager.declineFriendRequest(req.fromCode) }
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Отклонить", tint = NothingColors.TextSecondary, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }

                            // Список друзей
                            Text("МОИ ДРУЗЬЯ (${friends.size})", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                            if (friends.isEmpty()) {
                                Text(
                                    text = "Список друзей пуст. Обменяйтесь 6-значными кодами, чтобы приглашать друг друга в один тап.",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            } else {
                                friends.forEach { friend ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(NothingColors.SurfaceElevated)
                                            .border(1.dp, if (friend.isOnline) Color(0xFF30D158).copy(alpha = 0.45f) else NothingColors.Border, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 11.dp, vertical = 9.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (friend.isOnline) Color(0xFF30D158) else NothingColors.TextMuted)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = friend.name,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val sub = when {
                                                friend.currentRoomCode.isNotBlank() -> "В комнате ${friend.currentRoomCode} • ${friend.currentVideoTitle}"
                                                friend.isOnline -> "Онлайн • ${friend.code}"
                                                else -> "Не в сети • ${friend.code}"
                                            }
                                            Text(
                                                text = sub,
                                                color = if (friend.currentRoomCode.isNotBlank()) Color(0xFF30D158) else NothingColors.TextMuted,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (friend.currentRoomCode.isNotBlank() && friend.currentRoomCode != wp.roomCode) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF30D158))
                                                    .clickable(enabled = !busy) {
                                                        busy = true
                                                        err = null
                                                        scope.launch {
                                                            val res = WatchPartyManager.joinRoom(friend.currentRoomCode)
                                                            res.onSuccess { openJoinedRoom(it) }
                                                                .onFailure { err = it.message }
                                                            busy = false
                                                        }
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text("ЗАЙТИ", color = Color.Black, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                                            }
                                        } else if (wp.isActive || (currentVideo != null && !currentVideo.url.startsWith("file://"))) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(NothingColors.Red)
                                                    .clickable(enabled = !busy) {
                                                        busy = true
                                                        err = null
                                                        note = null
                                                        scope.launch {
                                                            val res = SocialFriendsManager.sendWatchInvite(
                                                                friend = friend,
                                                                currentVideo = currentVideo,
                                                                currentSec = currentSec,
                                                                isPlaying = isPlaying,
                                                                playbackRate = playbackRate
                                                            )
                                                            res.onSuccess {
                                                                NothingHaptics.confirm()
                                                                note = it
                                                            }.onFailure {
                                                                err = it.message ?: "Не удалось отправить"
                                                            }
                                                            busy = false
                                                        }
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text("ПОЗВАТЬ", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                                            }
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(NothingColors.Surface)
                                                .border(1.dp, NothingColors.Border, CircleShape)
                                                .clickable {
                                                    NothingHaptics.tick()
                                                    dmFriend = friend
                                                }
                                        ) {
                                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Чат", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Удалить",
                                            tint = NothingColors.TextMuted,
                                            modifier = Modifier.size(16.dp).clickable { SocialFriendsManager.removeFriend(friend.code) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = nickInput,
                                    onValueChange = { nickInput = it.take(20) },
                                    label = { Text("Твоё имя", fontSize = 11.sp) },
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
                                            Text("КОД КОМНАТЫ", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                            Text(wp.roomCode, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 3.sp)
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
                                                        note = "Ссылка скопирована"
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
                                    Text("В комнате (${wp.memberCount}): ${wp.memberNames.joinToString(", ")}", color = NothingColors.TextSecondary, fontSize = 11.sp)
                                    if (wp.isHost) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text("Управляет только создатель", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                                Text("Гости не смогут ставить паузу", color = NothingColors.TextSecondary, fontSize = 10.sp)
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

                                if (friends.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("БЫСТРО ПОЗВАТЬ ДРУГА", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    ) {
                                        friends.forEach { f ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(NothingColors.SurfaceElevated)
                                                    .border(1.dp, if (f.isOnline) Color(0xFF30D158).copy(alpha = 0.6f) else NothingColors.Border, CircleShape)
                                                    .clickable(enabled = !busy) {
                                                        busy = true
                                                        err = null
                                                        scope.launch {
                                                            val res = SocialFriendsManager.sendWatchInvite(f, currentVideo, currentSec, isPlaying, playbackRate)
                                                            res.onSuccess { NothingHaptics.confirm(); note = it }
                                                                .onFailure { err = it.message }
                                                            busy = false
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (f.isOnline) Color(0xFF30D158) else NothingColors.TextMuted))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(f.name, color = Color.White, fontSize = 11.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                            .clickable { activeTab = "chat" }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = if (wp.unreadChatCount > 0) "ЧАТ (+${wp.unreadChatCount})" else "ОТКРЫТЬ ЧАТ",
                                            color = Color.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (currentVideo == null && onOpenRoomVideo != null && wp.videoId.length == 11) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF30D158))
                                                .clickable { openJoinedRoom(wp) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "К видео", tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(0.8f)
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
                                                    val res = WatchPartyManager.createRoom(currentVideo, currentSec, isPlaying, playbackRate)
                                                    res.onSuccess {
                                                        NothingHaptics.confirm()
                                                        note = "Комната $it создана — позови друга"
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
                                }

                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = { codeInput = it; err = null },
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
                                                    openJoinedRoom(joined)
                                                }.onFailure {
                                                    err = it.message ?: "Не удалось войти"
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
                        }
                    }
                }

                val shownErr = err ?: wp.errorText
                if (!shownErr.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = shownErr, color = NothingColors.Red, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                } else if (!note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = note ?: "", color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun WatchPartyFullscreenChatDrawer(
    onOpenFullDialog: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wp by WatchPartyManager.state.collectAsState()
    var chatInput by remember { mutableStateOf("") }
    val quickReactions = remember { listOf("🔥", "😂", "😱", "❤️", "👍") }
    val listState = rememberLazyListState()
    val myClientId = remember { WatchPartyManager.getClientId() }

    DisposableEffect(Unit) {
        WatchPartyManager.setChatTabOpen(true)
        onDispose { WatchPartyManager.setChatTabOpen(false) }
    }

    LaunchedEffect(wp.messages.size) {
        if (wp.messages.isNotEmpty()) {
            try { listState.animateScrollToItem(wp.messages.lastIndex) } catch (_: Throwable) {}
        }
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color(0x55000000))
                .clickable(onClick = onDismiss)
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(310.dp)
                .padding(10.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xDC0E0E12))
                .border(1.dp, Color(0x36FFFFFF), RoundedCornerShape(20.dp))
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ЧАТ • ${wp.roomCode}", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("Зрителей: ${wp.memberCount}", color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                        .clickable(onClick = onOpenFullDialog)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("МЕНЮ", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Закрыть",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp).clickable(onClick = onDismiss)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(wp.messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == myClientId
                    Column(
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!isMine) {
                            Text(msg.senderName, color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isMine) NothingColors.Red else Color(0x26FFFFFF))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(msg.text, color = Color.White, fontSize = 12.sp, lineHeight = 15.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                quickReactions.forEach { emoji ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                            .clickable {
                                NothingHaptics.tick()
                                WatchPartyManager.sendChatOrReaction(emoji)
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(emoji, fontSize = 14.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it.take(180) },
                    placeholder = { Text("Сообщение...", color = NothingColors.TextMuted, fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0x22FFFFFF),
                        unfocusedContainerColor = Color(0x18FFFFFF),
                        focusedBorderColor = NothingColors.Red,
                        unfocusedBorderColor = Color(0x30FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = NothingColors.Red
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (chatInput.isNotBlank()) NothingColors.Red else Color(0x22FFFFFF))
                        .clickable(enabled = chatInput.isNotBlank()) {
                            WatchPartyManager.sendChatOrReaction(chatInput)
                            chatInput = ""
                            NothingHaptics.tick()
                        }
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "Отправить", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
