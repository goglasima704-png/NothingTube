package com.nothingtube.app.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.StoryboardFrameLoader
import com.nothingtube.app.data.StoryboardLevel
import com.nothingtube.app.data.VideoChapter
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.data.findCurrentChapter
import com.nothingtube.app.ui.theme.NothingColors
import kotlin.math.abs

@Composable
internal fun ScrubPreviewOverlay(
    dragSec: Float,
    fraction: Float,
    containerWidth: Dp,
    isFullscreen: Boolean,
    storyboardLevel: StoryboardLevel?,
    fallbackThumbnailUrl: String?,
    chapters: List<VideoChapter>,
    currentSec: Float = -1f,
    modifier: Modifier = Modifier
) {
    val cardWidth = if (isFullscreen) 178.dp else 142.dp
    val bottomPad = if (isFullscreen) 88.dp else 62.dp
    val maxX = (containerWidth - cardWidth - 8.dp).coerceAtLeast(8.dp)
    val xOffset = ((containerWidth * fraction) - (cardWidth / 2f)).coerceIn(8.dp, maxX)
    val activeChapter = remember(chapters, dragSec) { findCurrentChapter(chapters, dragSec) }
    val activeChapterIdx = remember(chapters, activeChapter) {
        if (activeChapter == null) -1 else chapters.indexOfFirst { it.startSec == activeChapter.startSec }
    }
    val deltaSec = if (currentSec >= 0f) (dragSec - currentSec).toLong() else 0L
    val deltaLabel = if (currentSec >= 0f && abs(deltaSec) >= 1L) {
        val sign = if (deltaSec > 0L) "+" else "-"
        "$sign${YouTubeRepository.formatDuration(abs(deltaSec))}"
    } else ""

    var frameBitmap by remember(storyboardLevel) { mutableStateOf<ImageBitmap?>(null) }
    val bucketSec = remember(dragSec, storyboardLevel) {
        val step = ((storyboardLevel?.intervalMs ?: 2000f) / 1000f).coerceIn(1f, 5f)
        ((dragSec / step).toInt() * step)
    }
    LaunchedEffect(storyboardLevel, bucketSec) {
        val lvl = storyboardLevel ?: return@LaunchedEffect
        val loaded = StoryboardFrameLoader.loadFrame(lvl, bucketSec)
        if (loaded != null) frameBitmap = loaded
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .padding(bottom = bottomPad)
            .offset(x = xOffset)
            .width(cardWidth)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(NothingColors.Red, Color(0x88FFFFFF))),
                    RoundedCornerShape(12.dp)
                )
        ) {
            val bmp = frameBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!fallbackThumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = fallbackThumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (deltaLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xD90A0A0D))
                        .border(1.dp, NothingColors.Red.copy(alpha = 0.7f), CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = deltaLabel,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xDC0A0A0D))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = YouTubeRepository.formatDuration(dragSec.toLong()),
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }
        if (activeChapter != null) {
            Spacer(modifier = Modifier.height(4.dp))
            val prefix = if (activeChapterIdx >= 0 && chapters.size > 1) "${activeChapterIdx + 1}/${chapters.size} • " else ""
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xDE0E0E14))
                    .border(1.dp, NothingColors.Red.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$prefix${activeChapter.title}",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    maxLines = 2,
                    lineHeight = 12.sp,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun ChaptersSheetOverlay(
    chapters: List<VideoChapter>,
    currentSec: Float,
    isFullscreen: Boolean,
    onSelectChapter: (VideoChapter) -> Unit,
    onDismiss: () -> Unit
) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val videoHeightDp = (config.screenWidthDp * 9f / 16f).dp
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val activeChapter = remember(chapters, currentSec) { findCurrentChapter(chapters, currentSec) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val animOffsetPx by animateFloatAsState(
        targetValue = dragPx,
        animationSpec = if (dragging) tween(0) else spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "chaptersDragY"
    )

    Box(
        contentAlignment = if (isFullscreen) Alignment.Center else Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!isFullscreen) {
                    Modifier.statusBarsPadding().padding(top = videoHeightDp)
                } else {
                    Modifier
                        .background(Color(0x99000000))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                }
            )
            .navigationBarsPadding()
    ) {
        Surface(
            shape = if (!isFullscreen) RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp) else RoundedCornerShape(22.dp),
            color = if (NothingColors.isLightTheme) Color(0xFAFFFFFF) else Color(0xEE0D0D13),
            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(NothingColors.Red.copy(alpha = 0.55f), NothingColors.Border))),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .graphicsLayer { translationY = animOffsetPx }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(dismissThresholdPx) {
                            detectVerticalDragGestures(
                                onDragStart = { dragging = true },
                                onDragEnd = {
                                    dragging = false
                                    if (dragPx >= dismissThresholdPx) onDismiss() else dragPx = 0f
                                },
                                onDragCancel = {
                                    dragging = false
                                    dragPx = 0f
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                dragPx = (dragPx + dragAmount).coerceAtLeast(0f)
                            }
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            )
                            .padding(top = 10.dp, bottom = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.5.dp)
                                .clip(CircleShape)
                                .background(if (dragging) NothingColors.Red else Color(0x55FFFFFF))
                        )
                    }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Главы",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${chapters.size}",
                            color = NothingColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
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
                }
                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(NothingColors.Border))
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(chapters) { idx, chapter ->
                        val isCurrent = activeChapter?.startSec == chapter.startSec
                        val nextStart = chapters.getOrNull(idx + 1)?.startSec
                        val chapterLenSec = if (nextStart != null && nextStart > chapter.startSec) (nextStart - chapter.startSec) else 0f
                        val chapterProg = if (isCurrent && chapterLenSec > 1f) {
                            ((currentSec - chapter.startSec) / chapterLenSec).coerceIn(0f, 1f)
                        } else 0f
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrent) NothingColors.Red.copy(alpha = 0.14f) else NothingColors.SurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isCurrent) NothingColors.Red else NothingColors.Border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectChapter(chapter) }
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isCurrent) NothingColors.Red else NothingColors.Surface)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = YouTubeRepository.formatDuration(chapter.startSec.toLong()),
                                        color = if (isCurrent) Color.White else Color(0xFF3EA6FF),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chapter.title,
                                        color = NothingColors.White,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (chapterLenSec >= 2f) {
                                        Text(
                                            text = "Глава ${idx + 1} • ${YouTubeRepository.formatDuration(chapterLenSec.toLong())}",
                                            color = NothingColors.TextMuted,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }
                                if (isCurrent) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = NothingColors.Red,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (isCurrent && chapterProg > 0.01f) {
                                Spacer(modifier = Modifier.height(7.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x33FFFFFF))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(chapterProg)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
