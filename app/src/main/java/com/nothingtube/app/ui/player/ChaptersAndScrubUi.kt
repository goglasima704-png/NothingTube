package com.nothingtube.app.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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

@Composable
internal fun ScrubPreviewOverlay(
    dragSec: Float,
    fraction: Float,
    containerWidth: Dp,
    isFullscreen: Boolean,
    storyboardLevel: StoryboardLevel?,
    fallbackThumbnailUrl: String?,
    chapters: List<VideoChapter>,
    modifier: Modifier = Modifier
) {
    val cardWidth = if (isFullscreen) 168.dp else 132.dp
    val bottomPad = if (isFullscreen) 84.dp else 58.dp
    val maxX = (containerWidth - cardWidth - 8.dp).coerceAtLeast(8.dp)
    val xOffset = ((containerWidth * fraction) - (cardWidth / 2f)).coerceIn(8.dp, maxX)
    val activeChapter = remember(chapters, dragSec) { findCurrentChapter(chapters, dragSec) }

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
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
                .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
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
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xD9000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC0A0A0D))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = activeChapter.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    maxLines = 1,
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
    val videoHeightDp = (config.screenWidthDp * 9f / 16f).dp
    val activeChapter = remember(chapters, currentSec) { findCurrentChapter(chapters, currentSec) }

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
            shape = if (!isFullscreen) RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp) else RoundedCornerShape(22.dp),
            color = NothingColors.Surface,
            border = if (!isFullscreen) null else BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Border)
                )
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
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(NothingColors.Border))
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(chapters) { _, chapter ->
                        val isCurrent = activeChapter?.startSec == chapter.startSec
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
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
                            Text(
                                text = chapter.title,
                                color = NothingColors.White,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                    }
                }
            }
        }
    }
}
