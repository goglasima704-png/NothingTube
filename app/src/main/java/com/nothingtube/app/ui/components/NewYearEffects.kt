package com.nothingtube.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
    modifier: Modifier = Modifier
) {
    val count = if (liteMode) 22 else 54
    val flakes = remember(count) {
        val rnd = Random(20261224)
        List(count) { i ->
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
                    1 -> 0.042f + rnd.nextFloat() * 0.032f
                    else -> 0.062f + rnd.nextFloat() * 0.035f
                },
                radiusDp = when (layer) {
                    0 -> 0.9f + rnd.nextFloat() * 0.9f
                    1 -> 1.8f + rnd.nextFloat() * 1.4f
                    else -> 3.0f + rnd.nextFloat() * 1.6f
                },
                driftAmp = when (layer) {
                    0 -> 0.010f + rnd.nextFloat() * 0.012f
                    1 -> 0.020f + rnd.nextFloat() * 0.020f
                    else -> 0.028f + rnd.nextFloat() * 0.024f
                },
                driftFreq = 0.45f + rnd.nextFloat() * 0.75f,
                phase = rnd.nextFloat() * 6.283f,
                alpha = when (layer) {
                    0 -> 0.20f + rnd.nextFloat() * 0.20f
                    1 -> 0.42f + rnd.nextFloat() * 0.28f
                    else -> 0.62f + rnd.nextFloat() * 0.26f
                },
                layer = layer,
                spinSpeed = (if (rnd.nextBoolean()) 1f else -1f) * (18f + rnd.nextFloat() * 34f)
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
                yFrac > 0.88f -> ((1f - yFrac) / 0.12f).coerceIn(0f, 1f)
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
            when (f.layer) {
                0 -> {
                    drawCircle(color = softTint.copy(alpha = a), radius = rPx, center = center)
                }
                1 -> {
                    drawCircle(color = softTint.copy(alpha = a * 0.22f), radius = rPx * 2.15f, center = center)
                    drawCircle(color = Color.White.copy(alpha = a * 0.85f), radius = rPx * 0.85f, center = center)
                }
                else -> {
                    drawCircle(color = softTint.copy(alpha = a * 0.18f), radius = rPx * 2.2f, center = center)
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
                        drawCircle(color = Color.White.copy(alpha = a), radius = rPx * 0.26f, center = center)
                    }
                }
            }
        }
    }
}

@Composable
fun SantaHatBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 20.dp, height = 14.dp)) {
        val w = size.width
        val h = size.height
        rotate(degrees = -12f, pivot = Offset(w * 0.42f, h * 0.78f)) {
            val hatPath = Path().apply {
                moveTo(w * 0.10f, h * 0.78f)
                cubicTo(w * 0.20f, h * 0.14f, w * 0.62f, h * 0.04f, w * 0.88f, h * 0.34f)
                cubicTo(w * 0.72f, h * 0.44f, w * 0.66f, h * 0.58f, w * 0.74f, h * 0.78f)
                close()
            }
            drawPath(path = hatPath, color = Color(0xFFE51924))
            drawCircle(
                color = Color.White,
                radius = w * 0.13f,
                center = Offset(w * 0.89f, h * 0.36f)
            )
            val cuffY = h * 0.80f
            val r = h * 0.17f
            for (i in 0..4) {
                val cx = w * (0.12f + i * 0.155f)
                drawCircle(color = Color.White, radius = r, center = Offset(cx, cuffY))
            }
        }
    }
}
