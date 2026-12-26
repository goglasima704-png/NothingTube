package com.nothingtube.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.ui.theme.NothingColors

private val CalmEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

fun Modifier.nothingDotGrid(spacing: Dp = 20.dp, dotRadius: Dp = 0.85.dp): Modifier = drawWithCache {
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
        if (isLight) Color(0xFFEDEEF2) else Color(0xD8181B24)
    }
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(160, easing = CalmEaseOut),
        label = "pillBg"
    )
    val onAccentFg = if (NothingColors.Red.luminance() > 0.62f) Color(0xFF111318) else Color(0xFFF6F7F9)
    val borderStroke = if (accent || !isLight) null else BorderStroke(0.7.dp, NothingColors.BorderSubtle)
    Surface(
        shape = CircleShape,
        color = bg,
        border = borderStroke,
        modifier = if (onClick != null) Modifier.clip(CircleShape).bounceClickable(scaleDown = 0.96f, haptic = false, onClick = onClick) else Modifier
    ) {
        Text(
            text = text,
            color = if (accent) onAccentFg else NothingColors.TextPrimary,
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.5.dp)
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
    val isLight = NothingColors.isLightTheme
    val turboScroll by com.nothingtube.app.data.DevModeManager.turboScrollEnabled.collectAsState()
    val thumbReq = remember(thumbnailUrl, turboScroll) {
        if (thumbnailUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(thumbnailUrl)
            .size(640, 360)
            .precision(coil.size.Precision.INEXACT)
            .crossfade(if (turboScroll) 0 else 50)
            .allowHardware(true)
            .build()
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isLight) NothingColors.Surface else Color(0xE812151C),
        border = if (isLight) BorderStroke(0.7.dp, NothingColors.BorderSubtle) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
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
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isLive) NothingColors.Red else Color(0xCC0A0B0F))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = duration,
                            color = Color(0xFFF6F7F9),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                ) {
                    Text(
                        text = channel.take(1).uppercase(),
                        color = NothingColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(avatarUrl)
                                .crossfade(false)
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
                        color = NothingColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        letterSpacing = (-0.2).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (meta.isNotBlank()) "$channel · $meta" else channel,
                        color = NothingColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
fun NothingSkeletonCard() {
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val isLight = NothingColors.isLightTheme
    val pulseAlpha = if (liteMode) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "nothing_pulse")
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        ).value
    }
    val baseBlock = if (isLight) Color(0xFFE3E5EC) else Color(0xFF1F232C)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isLight) NothingColors.Surface else Color(0xE812151C),
        border = if (isLight) BorderStroke(0.7.dp, NothingColors.BorderSubtle) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.graphicsLayer { alpha = pulseAlpha }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(baseBlock)
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(baseBlock)
                )
                Spacer(modifier = Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.46f)
                        .height(11.dp)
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
    val isLight = NothingColors.isLightTheme
    Surface(
        shape = CircleShape,
        color = NothingColors.Surface.copy(alpha = 0.96f),
        border = if (isLight) BorderStroke(0.75.dp, NothingColors.BorderSubtle) else null,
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
                        .clickable { onSelect(tab.id) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) NothingColors.Red else NothingColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                color = NothingColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
