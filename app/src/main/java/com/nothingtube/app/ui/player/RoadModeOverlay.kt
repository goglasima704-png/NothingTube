package com.nothingtube.app.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.nothingDotGrid
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun RoadModeOverlay(
    title: String,
    channel: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    currentSec: Float,
    durationSec: Float,
    playbackRate: Float,
    sleepTimerLabel: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onTogglePlay: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onSeekBy: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onExitRoadMode: () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragSec by remember { mutableStateOf(0f) }
    val displaySec = if (isDragging) dragSec else currentSec
    val safeMax = durationSec.coerceAtLeast(1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .background(NothingColors.Black)
            .nothingDotGrid(spacing = 24.dp, dotRadius = 0.8.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NothingColors.SurfaceElevated)
                    .border(1.dp, NothingColors.Red, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = NothingColors.Red,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "В ДОРОГЕ • ФОН",
                    color = NothingColors.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(NothingColors.SurfaceElevated)
                    .border(1.dp, NothingColors.Border, CircleShape)
                    .clickable(onClick = onExitRoadMode)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Свернуть режим В дороге",
                    tint = NothingColors.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NothingColors.Surface,
                border = BorderStroke(1.dp, NothingColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (!thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = NothingColors.TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = channel,
                color = NothingColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = displaySec.coerceIn(0f, safeMax),
                onValueChange = {
                    isDragging = true
                    dragSec = it
                },
                onValueChangeFinished = {
                    onSeekTo(dragSec)
                    isDragging = false
                },
                valueRange = 0f..safeMax,
                colors = SliderDefaults.colors(
                    thumbColor = NothingColors.Red,
                    activeTrackColor = NothingColors.Red,
                    inactiveTrackColor = NothingColors.Border
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                Text(
                    text = YouTubeRepository.formatDuration(displaySec.toLong()),
                    color = NothingColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Text(
                    text = YouTubeRepository.formatDuration(durationSec.toLong()),
                    color = NothingColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .alpha(if (canGoPrevious) 1f else 0.35f)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .clickable(enabled = canGoPrevious, onClick = onPrevious)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущее", tint = NothingColors.White, modifier = Modifier.size(24.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .clickable { onSeekBy(-15f) }
                ) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "-15 сек", tint = NothingColors.White, modifier = Modifier.size(26.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                        .clickable(enabled = !isBuffering, onClick = onTogglePlay)
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.8.dp, modifier = Modifier.size(30.dp))
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Пауза" else "Пуск",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .clickable { onSeekBy(15f) }
                ) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "+15 сек", tint = NothingColors.White, modifier = Modifier.size(26.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .alpha(if (canGoNext) 1f else 0.35f)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .clickable(enabled = canGoNext, onClick = onNext)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Следующее", tint = NothingColors.White, modifier = Modifier.size(24.dp))
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .clickable(onClick = onCycleSpeed)
                        .padding(vertical = 11.dp)
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (playbackRate == 1f) "1X" else "${playbackRate}X",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1.4f)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(
                            1.dp,
                            if (sleepTimerLabel != "СОН: ВЫКЛ") NothingColors.Red else NothingColors.Border,
                            CircleShape
                        )
                        .clickable(onClick = onCycleSleepTimer)
                        .padding(vertical = 11.dp)
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = sleepTimerLabel,
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
