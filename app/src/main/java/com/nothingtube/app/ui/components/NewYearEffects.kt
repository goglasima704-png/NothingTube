package com.nothingtube.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
    intensity: Float = 1f,
    showDrifts: Boolean = false,
    modifier: Modifier = Modifier
) {
    val count = if (liteMode) 18 else 42
    val flakes = remember(count) {
        val rnd = Random(20261224)
        List(count) { i ->
            val layer = if (i % 3 == 0) 1 else 0
            SnowFlakeSeed(
                xFrac = rnd.nextFloat(),
                yStart = rnd.nextFloat(),
                speed = if (layer == 0) 0.022f + rnd.nextFloat() * 0.020f else 0.040f + rnd.nextFloat() * 0.030f,
                radiusDp = if (layer == 0) 0.9f + rnd.nextFloat() * 0.9f else 1.8f + rnd.nextFloat() * 1.3f,
                driftAmp = if (layer == 0) 0.010f + rnd.nextFloat() * 0.012f else 0.018f + rnd.nextFloat() * 0.018f,
                driftFreq = 0.45f + rnd.nextFloat() * 0.70f,
                phase = rnd.nextFloat() * 6.283f,
                alpha = if (layer == 0) 0.22f + rnd.nextFloat() * 0.20f else 0.40f + rnd.nextFloat() * 0.26f,
                layer = layer,
                spinSpeed = 0f
            )
        }
    }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNs = frameNs
            }
        }
    }

    val softTint = Color(0xFFEAF4FF)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        if (w <= 1f || h <= 1f) return@Canvas
        val baseScale = intensity.coerceIn(0.2f, 1.2f)
        for (i in flakes.indices) {
            val f = flakes[i]
            val yFrac = (f.yStart + t * f.speed) % 1f
            val edgeFade = when {
                yFrac < 0.06f -> yFrac / 0.06f
                yFrac > 0.90f -> ((1f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (f.alpha * edgeFade * baseScale).coerceIn(0f, 0.95f)
            if (a < 0.02f) continue
            val sway = sin((t * f.driftFreq + f.phase).toDouble()).toFloat() +
                0.35f * sin((t * 0.42f + f.phase * 1.7f).toDouble()).toFloat()
            val x = ((f.xFrac + sway * f.driftAmp + 1f) % 1f) * w
            val y = yFrac * h
            val rPx = f.radiusDp.dp.toPx()
            val center = Offset(x, y)
            if (f.layer == 0) {
                drawCircle(color = softTint.copy(alpha = a), radius = rPx, center = center)
            } else {
                drawCircle(color = softTint.copy(alpha = a * 0.22f), radius = rPx * 2.15f, center = center)
                drawCircle(color = Color.White.copy(alpha = a * 0.85f), radius = rPx * 0.85f, center = center)
            }
        }
        if (showDrifts) {
            val growth = (0.20f + (t / 32f)).coerceIn(0.20f, 1f)
            drawSnowDrifts(growth = growth, maxPeakPx = 28.dp.toPx())
        }
    }
}

@Composable
fun NewYearForegroundSnowOverlay(
    liteMode: Boolean = false,
    intensity: Float = 0.82f,
    modifier: Modifier = Modifier
) {
    val count = if (liteMode) 8 else 18
    val flakes = remember(count) {
        val rnd = Random(20261231)
        List(count) { i ->
            val isStar = i % 3 == 0
            SnowFlakeSeed(
                xFrac = rnd.nextFloat(),
                yStart = rnd.nextFloat(),
                speed = if (isStar) 0.056f + rnd.nextFloat() * 0.032f else 0.044f + rnd.nextFloat() * 0.028f,
                radiusDp = if (isStar) 3.1f + rnd.nextFloat() * 1.5f else 1.7f + rnd.nextFloat() * 1.3f,
                driftAmp = 0.024f + rnd.nextFloat() * 0.024f,
                driftFreq = 0.50f + rnd.nextFloat() * 0.65f,
                phase = rnd.nextFloat() * 6.283f,
                alpha = if (isStar) 0.56f + rnd.nextFloat() * 0.26f else 0.42f + rnd.nextFloat() * 0.24f,
                layer = if (isStar) 2 else 1,
                spinSpeed = (if (rnd.nextBoolean()) 1f else -1f) * (20f + rnd.nextFloat() * 34f)
            )
        }
    }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNs = frameNs
            }
        }
    }

    val softTint = Color(0xFFEAF4FF)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        if (w <= 1f || h <= 1f) return@Canvas
        val baseScale = intensity.coerceIn(0.2f, 1.1f)
        for (i in flakes.indices) {
            val f = flakes[i]
            val yFrac = (f.yStart + t * f.speed) % 1f
            val edgeFade = when {
                yFrac < 0.05f -> yFrac / 0.05f
                yFrac > 0.90f -> ((1f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (f.alpha * edgeFade * baseScale).coerceIn(0f, 0.90f)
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
    modifier: Modifier = Modifier
) {
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (elapsedSec < 40f) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNs = frameNs
            }
        }
    }
    val growth = (0.22f + (elapsedSec / 34f)).coerceIn(0.22f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (liteMode) 26.dp else 36.dp)
    ) {
        drawSnowDrifts(growth = growth, maxPeakPx = size.height * 0.88f)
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
