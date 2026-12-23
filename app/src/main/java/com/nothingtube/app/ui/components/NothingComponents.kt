package com.nothingtube.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.ui.theme.NothingColors

fun Modifier.nothingDotGrid(spacing: Dp = 18.dp, dotRadius: Dp = 1.dp): Modifier = drawWithCache {
    val step = spacing.toPx().coerceAtLeast(4f)
    val strokeW = (dotRadius.toPx() * 2f).coerceAtLeast(1f)
    val cols = (size.width / step).toInt() + 1
    val rows = (size.height / step).toInt() + 1
    val pts = ArrayList<Offset>((cols * rows).coerceAtLeast(0))
    var y = step / 2f
    while (y < size.height) {
        var x = step / 2f
        while (x < size.width) {
            pts.add(Offset(x, y))
            x += step
        }
        y += step
    }
    onDrawBehind {
        if (pts.isNotEmpty()) {
            drawPoints(
                points = pts,
                pointMode = PointMode.Points,
                color = NothingColors.DotGrid,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun DotMatrixPlayEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 10f
        val r = u * 0.42f
        val cols = listOf(
            Pair(2.2f, listOf(1.5f, 2.7f, 3.9f, 5.0f, 6.1f, 7.3f, 8.5f)),
            Pair(4.1f, listOf(2.7f, 3.9f, 5.0f, 6.1f, 7.3f)),
            Pair(6.0f, listOf(3.9f, 5.0f, 6.1f))
        )
        for ((cx, ys) in cols) {
            for (cy in ys) {
                drawCircle(color = NothingColors.White, radius = r, center = Offset(cx * u, cy * u))
            }
        }
        drawCircle(color = NothingColors.Red, radius = r * 1.15f, center = Offset(7.9f * u, 5.0f * u))
    }
}

@Composable
fun NothingPillTag(
    text: String,
    accent: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val isLight = NothingColors.isLightTheme
    val targetBg = if (accent) {
        NothingColors.Red
    } else {
        if (isLight) Color(0xFFF2F2F7) else Color(0xCC16161D)
    }
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(200),
        label = "pillBg"
    )
    val borderBrush = if (accent) {
        Brush.verticalGradient(listOf(Color(0x52FFFFFF), NothingColors.Red.copy(alpha = 0.7f)))
    } else {
        Brush.verticalGradient(listOf(if (isLight) Color(0xFFDADAE4) else Color(0x28FFFFFF), if (isLight) Color(0xFFE6E6EE) else Color(0x0EFFFFFF)))
    }
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(0.85.dp, borderBrush),
        modifier = if (onClick != null) Modifier.clip(CircleShape).bounceClickable(scaleDown = 0.94f, haptic = false, onClick = onClick) else Modifier
    ) {
        Text(
            text = text,
            color = if (accent) Color.White else NothingColors.White.copy(alpha = 0.9f),
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp,
            letterSpacing = 0.2.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun NothingVideoCard(
    title: String,
    channel: String,
    meta: String,
    duration: String,
    thumbnailUrl: String? = null,
    avatarUrl: String? = null,
    isLive: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val turboScroll by com.nothingtube.app.data.DevModeManager.turboScrollEnabled.collectAsState()
    val thumbReq = remember(thumbnailUrl, turboScroll) {
        if (thumbnailUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(thumbnailUrl)
            .size(720, 405)
            .precision(coil.size.Precision.INEXACT)
            .crossfade(if (turboScroll) 0 else 70)
            .allowHardware(true)
            .build()
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NothingColors.Surface,
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(NothingColors.SurfaceElevated)
            ) {
                if (thumbReq == null) {
                    DotMatrixPlayEmblem(
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.Center)
                    )
                } else {
                    AsyncImage(
                        model = thumbReq,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (duration.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLive) NothingColors.Red else Color(0xD8000000))
                            .border(
                                1.dp,
                                if (isLive) NothingColors.Red else NothingColors.Border,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = duration,
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                ) {
                    Text(
                        text = channel.take(1).uppercase(),
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(avatarUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = channel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = NothingColors.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "$channel  •  $meta",
                        color = NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun NothingSkeletonCard() {
    val transition = rememberInfiniteTransition(label = "nothing_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.68f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val baseBlock = if (NothingColors.isLightTheme) Color(0xFFDADAE4) else Color(0xFF22222A)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NothingColors.Surface,
        border = BorderStroke(0.75.dp, NothingColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.graphicsLayer { alpha = pulseAlpha }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(baseBlock)
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(13.dp)
                        .clip(CircleShape)
                        .background(baseBlock)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.44f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(baseBlock)
                )
            }
        }
    }
}

data class NothingNavTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun NothingBottomBar(
    tabs: List<NothingNavTab>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xEE101013),
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == selectedId
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) NothingColors.SurfaceElevated else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) NothingColors.Border else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onSelect(tab.id) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) NothingColors.White else NothingColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(NothingColors.Red)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                color = NothingColors.White,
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
    }
}
