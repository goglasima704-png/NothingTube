package com.nothingtube.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private object SnowDriftSessionState {
    @Volatile var accumulatedSec: Float = 0f
}

private data class SnowFlakeSeed(
    val xFrac: Float,
    val yStart: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmp: Float,
    val driftFreq: Float,
    val phase: Float,
    val alpha: Float,
    val layer: Int,
    val spinSpeed: Float
)

@Composable
fun NewYearSnowfallOverlay(
    liteMode: Boolean = false,
    intensity: Float = 0.8f,
    speed: Float = 1.0f,
    showDrifts: Boolean = false,
    modifier: Modifier = Modifier
) {
    val maxCount = if (liteMode) 28 else 72
    val flakes = remember(maxCount) {
        val rnd = Random(20261224)
        List(maxCount) { i ->
            val layer = when {
                i % 6 == 0 -> 2
                i % 2 == 0 -> 1
                else -> 0
            }
            SnowFlakeSeed(
                xFrac = rnd.nextFloat(),
                yStart = rnd.nextFloat(),
                speed = when (layer) {
                    0 -> 0.022f + rnd.nextFloat() * 0.020f
                    1 -> 0.040f + rnd.nextFloat() * 0.030f
                    else -> 0.056f + rnd.nextFloat() * 0.032f
                },
                radiusDp = when (layer) {
                    0 -> 0.9f + rnd.nextFloat() * 0.9f
                    1 -> 1.8f + rnd.nextFloat() * 1.3f
                    else -> 2.8f + rnd.nextFloat() * 1.4f
                },
                driftAmp = if (layer == 0) 0.010f + rnd.nextFloat() * 0.012f else 0.018f + rnd.nextFloat() * 0.018f,
                driftFreq = 0.45f + rnd.nextFloat() * 0.70f,
                phase = rnd.nextFloat() * 6.283f,
                alpha = when (layer) {
                    0 -> 0.24f + rnd.nextFloat() * 0.22f
                    1 -> 0.44f + rnd.nextFloat() * 0.28f
                    else -> 0.62f + rnd.nextFloat() * 0.26f
                },
                layer = layer,
                spinSpeed = (if (rnd.nextBoolean()) 1f else -1f) * (18f + rnd.nextFloat() * 32f)
            )
        }
    }
    val curSpeed by rememberUpdatedState(speed.coerceIn(0.35f, 2.0f))
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt * curSpeed
                }
                lastNs = frameNs
            }
        }
    }

    val safeInt = intensity.coerceIn(0.2f, 1.5f)
    val activeCount = ((safeInt / 1.5f) * flakes.size).roundToInt().coerceIn(8, flakes.size)
    val alphaBoost = (0.70f + safeInt * 0.26f).coerceIn(0.65f, 1.15f)
    val softTint = Color(0xFFEAF4FF)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        if (w <= 1f || h <= 1f) return@Canvas
        for (i in 0 until activeCount) {
            val f = flakes[i]
            val yFrac = (f.yStart + t * f.speed) % 1f
            val edgeFade = when {
                yFrac < 0.06f -> yFrac / 0.06f
                yFrac > 0.90f -> ((1f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (f.alpha * edgeFade * alphaBoost).coerceIn(0f, 0.95f)
            if (a < 0.02f) continue
            val sway = sin((t * f.driftFreq + f.phase).toDouble()).toFloat() +
                0.35f * sin((t * 0.42f + f.phase * 1.7f).toDouble()).toFloat()
            val x = ((f.xFrac + sway * f.driftAmp + 1f) % 1f) * w
            val y = yFrac * h
            val rPx = f.radiusDp.dp.toPx()
            val center = Offset(x, y)
            when (f.layer) {
                0 -> drawCircle(color = softTint.copy(alpha = a), radius = rPx, center = center)
                1 -> {
                    drawCircle(color = softTint.copy(alpha = a * 0.22f), radius = rPx * 2.15f, center = center)
                    drawCircle(color = Color.White.copy(alpha = a * 0.85f), radius = rPx * 0.85f, center = center)
                }
                else -> {
                    drawCircle(color = softTint.copy(alpha = a * 0.18f), radius = rPx * 2.0f, center = center)
                    if (liteMode) {
                        drawCircle(color = Color.White.copy(alpha = a), radius = rPx * 0.9f, center = center)
                    } else {
                        val strokePx = (rPx * 0.28f).coerceAtLeast(1.1f)
                        val baseAngleRad = Math.toRadians((t * f.spinSpeed + f.phase * 57f).toDouble())
                        for (arm in 0 until 3) {
                            val ang = baseAngleRad + arm * (Math.PI / 3.0)
                            val dx = (cos(ang) * rPx).toFloat()
                            val dy = (sin(ang) * rPx).toFloat()
                            drawLine(
                                color = Color.White.copy(alpha = a),
                                start = Offset(x - dx, y - dy),
                                end = Offset(x + dx, y + dy),
                                strokeWidth = strokePx,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = Color.White.copy(alpha = a), radius = rPx * 0.24f, center = center)
                    }
                }
            }
        }
        if (showDrifts) {
            val growth = (0.24f + (t / 28f)).coerceIn(0.24f, 1f)
            val peakPx = (14f + safeInt * 32f).dp.toPx()
            drawSnowDrifts(growth = growth, maxPeakPx = peakPx)
        }
    }
}

@Composable
fun NewYearForegroundSnowOverlay(
    liteMode: Boolean = false,
    intensity: Float = 0.8f,
    speed: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val maxCount = if (liteMode) 12 else 28
    val flakes = remember(maxCount) {
        val rnd = Random(20261231)
        List(maxCount) { i ->
            val isStar = i % 3 == 0
            SnowFlakeSeed(
                xFrac = rnd.nextFloat(),
                yStart = rnd.nextFloat(),
                speed = if (isStar) 0.056f + rnd.nextFloat() * 0.032f else 0.044f + rnd.nextFloat() * 0.028f,
                radiusDp = if (isStar) 3.1f + rnd.nextFloat() * 1.5f else 1.7f + rnd.nextFloat() * 1.3f,
                driftAmp = 0.024f + rnd.nextFloat() * 0.024f,
                driftFreq = 0.50f + rnd.nextFloat() * 0.65f,
                phase = rnd.nextFloat() * 6.283f,
                alpha = if (isStar) 0.54f + rnd.nextFloat() * 0.26f else 0.40f + rnd.nextFloat() * 0.24f,
                layer = if (isStar) 2 else 1,
                spinSpeed = (if (rnd.nextBoolean()) 1f else -1f) * (20f + rnd.nextFloat() * 34f)
            )
        }
    }
    val curSpeed by rememberUpdatedState(speed.coerceIn(0.35f, 2.0f))
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt * curSpeed
                }
                lastNs = frameNs
            }
        }
    }

    val safeInt = intensity.coerceIn(0.2f, 1.5f)
    val activeCount = ((safeInt / 1.5f) * flakes.size).roundToInt().coerceIn(4, flakes.size)
    val alphaBoost = (0.68f + safeInt * 0.24f).coerceIn(0.60f, 1.10f)
    val softTint = Color(0xFFEAF4FF)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        if (w <= 1f || h <= 1f) return@Canvas
        for (i in 0 until activeCount) {
            val f = flakes[i]
            val yFrac = (f.yStart + t * f.speed) % 1f
            val edgeFade = when {
                yFrac < 0.05f -> yFrac / 0.05f
                yFrac > 0.90f -> ((1f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (f.alpha * edgeFade * alphaBoost).coerceIn(0f, 0.92f)
            if (a < 0.02f) continue
            val sway = sin((t * f.driftFreq + f.phase).toDouble()).toFloat() +
                0.30f * sin((t * 0.38f + f.phase * 1.9f).toDouble()).toFloat()
            val x = ((f.xFrac + sway * f.driftAmp + 1f) % 1f) * w
            val y = yFrac * h
            val rPx = f.radiusDp.dp.toPx()
            val center = Offset(x, y)
            if (f.layer == 2 && !liteMode) {
                drawCircle(color = softTint.copy(alpha = a * 0.18f), radius = rPx * 2.1f, center = center)
                val strokePx = (rPx * 0.28f).coerceAtLeast(1.1f)
                val baseAngleRad = Math.toRadians((t * f.spinSpeed + f.phase * 57f).toDouble())
                for (arm in 0 until 3) {
                    val ang = baseAngleRad + arm * (Math.PI / 3.0)
                    val dx = (cos(ang) * rPx).toFloat()
                    val dy = (sin(ang) * rPx).toFloat()
                    drawLine(
                        color = Color.White.copy(alpha = a),
                        start = Offset(x - dx, y - dy),
                        end = Offset(x + dx, y + dy),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = Color.White.copy(alpha = a), radius = rPx * 0.25f, center = center)
            } else {
                drawCircle(color = softTint.copy(alpha = a * 0.22f), radius = rPx * 2.0f, center = center)
                drawCircle(color = Color.White.copy(alpha = a * 0.88f), radius = rPx * 0.85f, center = center)
            }
        }
    }
}

@Composable
fun NewYearSnowDriftsOverlay(
    liteMode: Boolean = false,
    intensity: Float = 0.8f,
    speed: Float = 1.0f,
    instantPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val curSpeed by rememberUpdatedState(speed.coerceIn(0.35f, 2.0f))
    val curIntensity by rememberUpdatedState(intensity.coerceIn(0.2f, 1.5f))
    val animIntensity by animateFloatAsState(
        targetValue = intensity.coerceIn(0.2f, 1.5f),
        animationSpec = tween(220),
        label = "snowDriftIntensity"
    )
    var accumSec by remember(instantPreview) {
        mutableFloatStateOf(if (instantPreview) 220f else SnowDriftSessionState.accumulatedSec)
    }
    LaunchedEffect(instantPreview) {
        if (instantPreview) return@LaunchedEffect
        var lastNs = 0L
        while (accumSec < 360f) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val rate = curSpeed * (0.55f + curIntensity * 0.65f)
                    val next = (SnowDriftSessionState.accumulatedSec + dt * rate).coerceAtMost(360f)
                    SnowDriftSessionState.accumulatedSec = next
                    accumSec = next
                }
                lastNs = frameNs
            }
        }
    }
    val norm = (accumSec / 360f).coerceIn(0f, 1f)
    val growth = if (instantPreview) 0.80f else (0.08f + 0.92f * sqrt(norm)).coerceIn(0.08f, 1f)
    val maxBoxDp = if (instantPreview) 54.dp else if (liteMode) 88.dp else 132.dp
    val targetPeakDp = if (instantPreview) {
        (10f + animIntensity * 28f).dp
    } else if (liteMode) {
        (14f + animIntensity * 46f).dp
    } else {
        (20f + animIntensity * 72f).dp
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(maxBoxDp)
    ) {
        drawSnowDrifts(growth = growth, maxPeakPx = targetPeakDp.toPx().coerceAtMost(size.height * 0.95f))
    }
}

@Composable
fun SnowSettingsPreviewCard(
    intensity: Float,
    speed: Float,
    snowOverContent: Boolean,
    liteMode: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F1A), Color(0xFF101829), Color(0xFF0C1018))))
            .border(0.85.dp, Color(0x28FFFFFF), RoundedCornerShape(16.dp))
    ) {
        NewYearSnowfallOverlay(
            liteMode = liteMode,
            intensity = intensity,
            speed = speed,
            showDrifts = false,
            modifier = Modifier.fillMaxSize()
        )
        if (!snowOverContent) {
            NewYearSnowDriftsOverlay(
                liteMode = liteMode,
                intensity = intensity,
                speed = speed,
                instantPreview = true,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Мини-карточка видео для наглядного примера (наезжает ли снег на видео и обложки)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 14.dp)
                .width(184.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xF014141C))
                .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(13.dp))
                .padding(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color(0xFF1B2438), Color(0xFF121622))))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xB80A0A10))
                        .border(1.dp, Color(0x55FFFFFF), CircleShape)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xCC08080C))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text("12:34", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(0.45f)
                        .height(2.5.dp)
                        .background(accent)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)) {
                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(accent.copy(alpha = 0.45f)))
                Spacer(modifier = Modifier.width(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(modifier = Modifier.width(108.dp).height(5.dp).clip(CircleShape).background(Color(0xD8FFFFFF)))
                    Box(modifier = Modifier.width(66.dp).height(4.dp).clip(CircleShape).background(Color(0x66FFFFFF)))
                }
            }
        }

        if (snowOverContent) {
            NewYearForegroundSnowOverlay(
                liteMode = liteMode,
                intensity = intensity,
                speed = speed,
                modifier = Modifier.fillMaxSize()
            )
            NewYearSnowDriftsOverlay(
                liteMode = liteMode,
                intensity = intensity,
                speed = speed,
                instantPreview = true,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color(0xB80A0A10))
                .border(0.75.dp, Color(0x33FFFFFF), CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (snowOverContent) "Поверх видео" else "Только на фоне",
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun DrawScope.drawSnowDrifts(growth: Float, maxPeakPx: Float) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    val peak = maxPeakPx * growth
    val backPath = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h - peak * 0.58f)
        cubicTo(w * 0.16f, h - peak * 1.05f, w * 0.34f, h - peak * 0.36f, w * 0.52f, h - peak * 0.72f)
        cubicTo(w * 0.70f, h - peak * 1.08f, w * 0.86f, h - peak * 0.45f, w, h - peak * 0.82f)
        lineTo(w, h)
        close()
    }
    drawPath(
        path = backPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x55DCEBFF), Color(0x88EBF4FF)),
            startY = h - peak,
            endY = h
        )
    )
    val frontTop = Path().apply {
        moveTo(0f, h - peak * 0.42f)
        cubicTo(w * 0.12f, h - peak * 0.78f, w * 0.26f, h - peak * 0.22f, w * 0.44f, h - peak * 0.56f)
        cubicTo(w * 0.60f, h - peak * 0.86f, w * 0.78f, h - peak * 0.28f, w, h - peak * 0.62f)
    }
    val frontFill = Path().apply {
        addPath(frontTop)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = frontFill,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xB8FFFFFF), Color(0xE8F3F8FF)),
            startY = h - peak * 0.88f,
            endY = h
        )
    )
    drawPath(
        path = frontTop,
        color = Color(0xD9FFFFFF),
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    )
}

@Composable
fun SantaHatBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 20.dp, height = 14.dp)) {
        val w = size.width
        val h = size.height
        rotate(degrees = -10f, pivot = Offset(w * 0.42f, h * 0.80f)) {
            val hatPath = Path().apply {
                moveTo(w * 0.10f, h * 0.80f)
                cubicTo(w * 0.20f, h * 0.16f, w * 0.62f, h * 0.06f, w * 0.88f, h * 0.36f)
                cubicTo(w * 0.72f, h * 0.46f, w * 0.66f, h * 0.60f, w * 0.74f, h * 0.80f)
                close()
            }
            drawPath(path = hatPath, color = Color(0xFFE51924))
            drawCircle(
                color = Color.White,
                radius = w * 0.13f,
                center = Offset(w * 0.89f, h * 0.38f)
            )
            val cuffY = h * 0.82f
            val r = h * 0.17f
            for (i in 0..4) {
                val cx = w * (0.12f + i * 0.155f)
                drawCircle(color = Color.White, radius = r, center = Offset(cx, cuffY))
            }
        }
    }
}
