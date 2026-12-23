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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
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
    val alpha: Float
)

@Composable
fun NewYearSnowfallOverlay(
    liteMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val count = if (liteMode) 18 else 42
    val flakes = remember(count) {
        val rnd = Random(20261231)
        List(count) {
            SnowFlakeSeed(
                xFrac = rnd.nextFloat(),
                yStart = rnd.nextFloat(),
                speed = 0.045f + rnd.nextFloat() * 0.075f,
                radiusDp = 1.4f + rnd.nextFloat() * 2.5f,
                driftAmp = 0.015f + rnd.nextFloat() * 0.028f,
                driftFreq = 0.6f + rnd.nextFloat() * 1.1f,
                phase = rnd.nextFloat() * 6.283f,
                alpha = 0.35f + rnd.nextFloat() * 0.55f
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

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        if (w <= 1f || h <= 1f) return@Canvas
        for (i in flakes.indices) {
            val f = flakes[i]
            val yFrac = (f.yStart + t * f.speed) % 1f
            val xShift = sin((t * f.driftFreq + f.phase).toDouble()).toFloat() * f.driftAmp
            val x = ((f.xFrac + xShift + 1f) % 1f) * w
            val y = yFrac * h
            drawCircle(
                color = Color.White.copy(alpha = f.alpha),
                radius = f.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun SantaHatBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 22.dp, height = 16.dp)) {
        val w = size.width
        val h = size.height
        rotate(degrees = -16f, pivot = Offset(w * 0.45f, h * 0.72f)) {
            val hatPath = Path().apply {
                moveTo(w * 0.14f, h * 0.74f)
                cubicTo(w * 0.24f, h * 0.16f, w * 0.62f, h * 0.06f, w * 0.88f, h * 0.34f)
                cubicTo(w * 0.74f, h * 0.42f, w * 0.68f, h * 0.56f, w * 0.74f, h * 0.74f)
                close()
            }
            drawPath(path = hatPath, color = Color(0xFFE51924))
            drawCircle(
                color = Color.White,
                radius = w * 0.13f,
                center = Offset(w * 0.89f, h * 0.36f)
            )
            val cuffY = h * 0.76f
            val r = h * 0.16f
            for (i in 0..4) {
                val cx = w * (0.14f + i * 0.15f)
                drawCircle(color = Color.White, radius = r, center = Offset(cx, cuffY))
            }
        }
    }
}
