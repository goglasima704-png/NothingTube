package com.nothingtube.app.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.SponsorBlockApi
import com.nothingtube.app.data.SponsorSegment
import com.nothingtube.app.data.VideoChapter
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.data.findCurrentChapter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun YouTubeNativePlayerHud(
    visible: Boolean,
    swipeGesturesEnabled: Boolean,
    brightnessOnLeft: Boolean,
    brightnessZonePercent: Int,
    volumeZonePercent: Int,
    doubleTapSeekEnabled: Boolean,
    doubleTapSeekSec: Int,
    safeDoubleTapZone: Boolean,
    holdSpeedEnabled: Boolean,
    pinchZoomEnabled: Boolean,
    chapters: List<VideoChapter>,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isMuted: Boolean,
    isFullscreen: Boolean,
    isZoomFill: Boolean,
    isScreenLocked: Boolean,
    isCaptionsActive: Boolean,
    showCaptionsQuickBtn: Boolean,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    videoReaction: Int,
    showFullscreenActions: Boolean,
    title: String,
    channel: String,
    currentSec: Float,
    durationSec: Float,
    getBufferedSec: () -> Float,
    sponsorSegments: List<SponsorSegment>,
    sponsorToast: String?,
    manualSkipSponsor: SponsorSegment?,
    onManualSkipSponsor: (SponsorSegment) -> Unit,
    onUnlockScreen: () -> Unit,
    onQuickToggleCaptions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChapters: () -> Unit,
    onScrubChange: (Boolean, Float, Float) -> Unit,
    onSpeedBoostChange: (Boolean) -> Unit,
    onGestureOverlay: (String?, Float, Boolean) -> Unit,
    onSetZoomFill: (Boolean) -> Unit,
    onToggleHud: () -> Unit,
    onCollapse: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onSeekBy: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleZoomFill: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onSwipeDownProgress: (Float) -> Unit,
    onSwipeDownDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val act = ctx as? Activity
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = LocalDensity.current.density * 115f
    val audioManager = remember(ctx) { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    val curToggleHud by rememberUpdatedState(onToggleHud)
    val curSeekBy by rememberUpdatedState(onSeekBy)
    val curSpeedBoost by rememberUpdatedState(onSpeedBoostChange)
    val curGestureOverlay by rememberUpdatedState(onGestureOverlay)
    val curSwipeProgress by rememberUpdatedState(onSwipeDownProgress)
    val curSwipeDismiss by rememberUpdatedState(onSwipeDownDismiss)
    val curSetZoom by rememberUpdatedState(onSetZoomFill)
    val curGetBuffered by rememberUpdatedState(getBufferedSec)
    val curLocked by rememberUpdatedState(isScreenLocked)
    val curFull by rememberUpdatedState(isFullscreen)
    val curSwipeOn by rememberUpdatedState(swipeGesturesEnabled)
    val curBrLeft by rememberUpdatedState(brightnessOnLeft)
    val curBrPct by rememberUpdatedState(brightnessZonePercent)
    val curVolPct by rememberUpdatedState(volumeZonePercent)
    val curDtapOn by rememberUpdatedState(doubleTapSeekEnabled)
    val curDtapSec by rememberUpdatedState(doubleTapSeekSec)
    val curSafeDtap by rememberUpdatedState(safeDoubleTapZone)
    val curHoldOn by rememberUpdatedState(holdSpeedEnabled)
    val curPinchOn by rememberUpdatedState(pinchZoomEnabled)

    var isDragging by remember { mutableStateOf(false) }
    var dragSec by remember { mutableStateOf(0f) }
    var boxW by remember { mutableStateOf(0) }
    var boxH by remember { mutableStateOf(1) }
    var bufferedSec by remember { mutableStateOf(0f) }
    var seekBadge by remember { mutableStateOf<String?>(null) }
    var showUnlockHint by remember { mutableStateOf(false) }

    val displaySec = if (isDragging) dragSec else currentSec
    val safeMax = durationSec.coerceAtLeast(1f)
    val ytRed = Color(0xFFFF0033)

    LaunchedEffect(visible, isPlaying) {
        if (!visible) return@LaunchedEffect
        while (true) {
            bufferedSec = curGetBuffered().coerceAtLeast(0f)
            delay(700L)
        }
    }
    LaunchedEffect(seekBadge) {
        if (seekBadge != null) {
            delay(650L)
            seekBadge = null
        }
    }
    LaunchedEffect(showUnlockHint) {
        if (showUnlockHint) {
            delay(2_400L)
            showUnlockHint = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                boxW = it.width
                if (it.height > 0) boxH = it.height
            }
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                val dragSlop = touchSlop * 1.45f
                val doubleTapWindowMs = 240L
                val doubleTapSlopPx = touchSlop * 4.2f
                var lastTapTimeMs = 0L
                var lastTapPos = Offset.Zero
                var pendingTapJob: kotlinx.coroutines.Job? = null

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.isConsumed) return@awaitEachGesture
                    val startPos = down.position
                    var mode = 0
                    var curLevel = 0.5f
                    var totalDown = 0f
                    var zoomAccum = 1f
                    var zoomDone = false
                    var childConsumed = false

                    val canHold = !curLocked && curHoldOn && !(boxH > 0 && startPos.y > boxH * 0.78f)
                    val holdJob = if (canHold) {
                        scope.launch {
                            delay(340L)
                            if (mode == 0 && !childConsumed) {
                                mode = 4
                                pendingTapJob?.cancel()
                                pendingTapJob = null
                                NothingHaptics.tick()
                                curSpeedBoost(true)
                            }
                        }
                    } else null

                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val active = ev.changes.filter { it.pressed }
                            if (active.isEmpty()) {
                                if (ev.changes.any { it.isConsumed }) childConsumed = true
                                break
                            }
                            if (active.size >= 2) {
                                holdJob?.cancel()
                                if (mode == 4) curSpeedBoost(false)
                                if (mode == 1 || mode == 2) curGestureOverlay(null, 0f, true)
                                if (mode == 3) curSwipeProgress(0f)
                                mode = 5
                                if (!curLocked && curFull && curPinchOn) {
                                    val z = ev.calculateZoom()
                                    if (z != 1f) {
                                        zoomAccum *= z
                                        ev.changes.forEach { it.consume() }
                                        if (!zoomDone && zoomAccum > 1.15f) {
                                            zoomDone = true
                                            curSetZoom(true)
                                        } else if (!zoomDone && zoomAccum < 0.86f) {
                                            zoomDone = true
                                            curSetZoom(false)
                                        }
                                    }
                                }
                                continue
                            }
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: continue
                            if (mode == 4) {
                                ch.consume()
                                continue
                            }
                            if (mode == 5) continue
                            if (ch.isConsumed && mode == 0) {
                                childConsumed = true
                                holdJob?.cancel()
                                continue
                            }
                            val dx = ch.position.x - startPos.x
                            val dy = ch.position.y - startPos.y
                            if (mode == 0) {
                                val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                if (dist > dragSlop) {
                                    holdJob?.cancel()
                                    if (curLocked || (boxH > 0 && startPos.y > boxH * 0.74f)) {
                                        mode = 6
                                    } else if (kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.15f) {
                                        if (curFull && curSwipeOn && boxW > 0) {
                                            val lFrac = (if (curBrLeft) curBrPct else curVolPct).coerceIn(15, 50) / 100f
                                            val rFrac = (if (curBrLeft) curVolPct else curBrPct).coerceIn(15, 50) / 100f
                                            mode = when {
                                                startPos.x < boxW * lFrac -> if (curBrLeft) 1 else 2
                                                startPos.x > boxW * (1f - rFrac) -> if (curBrLeft) 2 else 1
                                                else -> 3
                                            }
                                            if (mode == 1) {
                                                val a = act?.window?.attributes?.screenBrightness ?: -1f
                                                curLevel = if (a in 0f..1f) a else 0.5f
                                            } else if (mode == 2) {
                                                val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                curLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxV.toFloat()
                                            }
                                        } else {
                                            mode = 3
                                        }
                                    } else {
                                        mode = 6
                                    }
                                }
                            }
                            val dY = ch.position.y - ch.previousPosition.y
                            when (mode) {
                                1 -> {
                                    ch.consume()
                                    curLevel = (curLevel - dY / (boxH.coerceAtLeast(220) * 0.85f)).coerceIn(0.04f, 1f)
                                    act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = curLevel } }
                                    curGestureOverlay("Яркость ${(curLevel * 100).toInt()}%", curLevel, true)
                                }
                                2 -> {
                                    ch.consume()
                                    curLevel = (curLevel - dY / (boxH.coerceAtLeast(220) * 0.85f)).coerceIn(0f, 1f)
                                    val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, kotlin.math.round(curLevel * maxV).toInt().coerceIn(0, maxV), 0)
                                    curGestureOverlay("Громкость ${(curLevel * 100).toInt()}%", curLevel, false)
                                }
                                3 -> {
                                    totalDown = (totalDown + dY).coerceAtLeast(0f)
                                    curSwipeProgress(totalDown)
                                }
                            }
                        }
                    } finally {
                        holdJob?.cancel()
                    }
                    when (mode) {
                        4 -> curSpeedBoost(false)
                        1, 2 -> curGestureOverlay(null, 0f, true)
                        3 -> if (!curLocked && totalDown > dismissThresholdPx) curSwipeDismiss() else curSwipeProgress(0f)
                        0 -> if (!childConsumed) {
                            if (curLocked) {
                                showUnlockHint = true
                            } else {
                                val now = System.currentTimeMillis()
                                val tapDist = kotlin.math.hypot((startPos.x - lastTapPos.x).toDouble(), (startPos.y - lastTapPos.y).toDouble()).toFloat()
                                val inV = boxH <= 0 || (startPos.y > boxH * 0.16f && startPos.y < boxH * 0.78f)
                                val edge = if (curSafeDtap) 0.33f else 0.48f
                                val isL = boxW > 0 && startPos.x < boxW * edge
                                val isR = boxW > 0 && startPos.x > boxW * (1f - edge)
                                val canSeek = curDtapOn && inV && (isL || isR)
                                if (canSeek && (now - lastTapTimeMs) <= doubleTapWindowMs && tapDist <= doubleTapSlopPx) {
                                    pendingTapJob?.cancel()
                                    pendingTapJob = null
                                    lastTapTimeMs = 0L
                                    val sec = curDtapSec.coerceIn(5, 30)
                                    NothingHaptics.tick()
                                    if (isL) {
                                        curSeekBy(-sec.toFloat())
                                        seekBadge = "-$sec сек."
                                    } else {
                                        curSeekBy(sec.toFloat())
                                        seekBadge = "+$sec сек."
                                    }
                                } else {
                                    lastTapTimeMs = now
                                    lastTapPos = startPos
                                    pendingTapJob?.cancel()
                                    if (canSeek) {
                                        pendingTapJob = scope.launch {
                                            delay(doubleTapWindowMs)
                                            curToggleHud()
                                        }
                                    } else {
                                        curToggleHud()
                                    }
                                }
                            }
                        }
                    }
                }
            }
    ) {
        if (isBuffering && !visible && !isScreenLocked) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.Center).size(38.dp)
            )
        }

        if (isScreenLocked && showUnlockHint) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
                    .clip(CircleShape)
                    .background(Color(0xD80F0F0F))
                    .clickable {
                        showUnlockHint = false
                        onUnlockScreen()
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Разблокировать", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }

        AnimatedVisibility(
            visible = visible && !isScreenLocked,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(170)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0x78000000), Color(0x33000000), Color(0xA6000000))))
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = if (isFullscreen) onToggleFullscreen else onCollapse)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.ArrowBack else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Свернуть",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        if (isFullscreen) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(channel, color = Color(0xCCFFFFFF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showCaptionsQuickBtn) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onQuickToggleCaptions)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.ClosedCaption, contentDescription = "Субтитры", tint = Color.White, modifier = Modifier.size(22.dp))
                                    if (isCaptionsActive) {
                                        Box(modifier = Modifier.width(18.dp).height(2.dp).background(ytRed))
                                    }
                                }
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onOpenSettings)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(34.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .alpha(if (canGoPrevious) 1f else 0.35f)
                            .clip(CircleShape)
                            .background(Color(0x55000000))
                            .clickable(enabled = canGoPrevious, onClick = onPrevious)
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущее", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    if (isBuffering) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(42.dp))
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color(0x66000000))
                                .clickable(onClick = onPlayPause)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Пуск",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .alpha(if (canGoNext) 1f else 0.35f)
                            .clip(CircleShape)
                            .background(Color(0x55000000))
                            .clickable(enabled = canGoNext, onClick = onNext)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Следующее", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }

                Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    ) {
                        val activeChapter = remember(chapters, displaySec) { findCurrentChapter(chapters, displaySec) }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(
                                text = YouTubeRepository.formatDuration(displaySec.toLong()),
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                            Text(
                                text = " / ${YouTubeRepository.formatDuration(durationSec.toLong())}",
                                color = Color(0xAAFFFFFF),
                                fontSize = 12.sp
                            )
                            if (activeChapter != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f, fill = false).clickable(onClick = onOpenChapters)
                                ) {
                                    Text(
                                        text = "• ${activeChapter.title}",
                                        color = Color(0xE0FFFFFF),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isFullscreen) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onToggleZoomFill)) {
                                    Icon(Icons.Rounded.AspectRatio, contentDescription = "Масштаб", tint = if (isZoomFill) ytRed else Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onToggleMute)) {
                                Icon(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, contentDescription = "Звук", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onToggleFullscreen)) {
                                Icon(if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, contentDescription = "Полный экран", tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(24.dp)
                    ) {
                        val barH by animateDpAsState(targetValue = if (isDragging) 5.dp else 3.dp, animationSpec = tween(120), label = "ytBarH")
                        Canvas(modifier = Modifier.fillMaxWidth().padding(horizontal = if (isFullscreen) 12.dp else 0.dp).height(barH)) {
                            val w = size.width
                            val h = size.height
                            drawRect(color = Color(0x40FFFFFF))
                            val bufW = ((bufferedSec / safeMax).coerceIn(0f, 1f)) * w
                            if (bufW > 0f) drawRect(color = Color(0x88FFFFFF), size = Size(bufW, h))
                            val playW = ((displaySec / safeMax).coerceIn(0f, 1f)) * w
                            if (playW > 0f) drawRect(color = ytRed, size = Size(playW, h))
                            if (durationSec > 1f) {
                                for (seg in sponsorSegments) {
                                    val sx = ((seg.startSec / safeMax).coerceIn(0f, 1f)) * w
                                    val ex = ((seg.endSec / safeMax).coerceIn(0f, 1f)) * w
                                    val sw = (ex - sx).coerceAtLeast(3.dp.toPx()).coerceAtMost((w - sx).coerceAtLeast(0f))
                                    if (sw > 0f) {
                                        drawRoundRect(
                                            color = Color(SponsorBlockApi.categoryColorArgb(seg.category)),
                                            topLeft = Offset(sx, 0f),
                                            size = Size(sw, h),
                                            cornerRadius = CornerRadius(h / 2f, h / 2f)
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = displaySec.coerceIn(0f, safeMax),
                            onValueChange = {
                                isDragging = true
                                dragSec = it
                                onScrubChange(true, it, (it / safeMax).coerceIn(0f, 1f))
                            },
                            onValueChangeFinished = {
                                onSeekTo(dragSec)
                                isDragging = false
                                onScrubChange(false, dragSec, (dragSec / safeMax).coerceIn(0f, 1f))
                            },
                            valueRange = 0f..safeMax,
                            colors = SliderDefaults.colors(
                                thumbColor = ytRed,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (isFullscreen && showFullscreenActions) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                        ) {
                            Icon(Icons.Rounded.ThumbUp, contentDescription = "Лайк", tint = if (videoReaction == 1) ytRed else Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onLike))
                            Icon(Icons.Rounded.ThumbDown, contentDescription = "Дизлайк", tint = if (videoReaction == -1) ytRed else Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onDislike))
                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Комментарии", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onOpenComments))
                            Icon(Icons.Rounded.Share, contentDescription = "Поделиться", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onShare))
                        }
                    }
                }
            }
        }

        if (seekBadge != null) {
            Box(
                modifier = Modifier
                    .align(if (seekBadge!!.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 28.dp)
                    .clip(CircleShape)
                    .background(Color(0x99000000))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(seekBadge ?: "", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }

        if (sponsorToast != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0F0F0F))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(sponsorToast, color = Color(0xFF4ADE80), fontWeight = FontWeight.Medium, fontSize = 11.5.sp)
            }
        }

        if (manualSkipSponsor != null && !isScreenLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = if (visible) 64.dp else 14.dp)
                    .clip(CircleShape)
                    .background(Color(0xE00F0F0F))
                    .clickable { onManualSkipSponsor(manualSkipSponsor) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Пропустить", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }
    }
}
