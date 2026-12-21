package com.nothingtube.app.ui.player

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberEffectivePipMode(isInPipMode: Boolean): Boolean {
    val cfg = LocalConfiguration.current
    val act = LocalContext.current as? Activity
    val byActivity = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
        act?.isInPictureInPictureMode == true
    val byTinyWindow = cfg.screenWidthDp in 1..310 && cfg.screenHeightDp in 1..300
    return isInPipMode || byActivity || byTinyWindow
}

private data class AmbientPalette(
    val left: Color = Color(0xFF3A1A22),
    val center: Color = Color(0xFF282032),
    val right: Color = Color(0xFF1A2838)
)

@Composable
internal fun PlayerAmbientGlowBackdrop(
    thumbnailUrl: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var palette by remember(thumbnailUrl) { mutableStateOf(AmbientPalette()) }

    LaunchedEffect(thumbnailUrl) {
        val url = thumbnailUrl?.trim().orEmpty()
        if (url.isBlank()) return@LaunchedEffect
        val extracted = withContext(Dispatchers.IO) {
            try {
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(36, 20)
                    .allowHardware(false)
                    .build()
                val res = Coil.imageLoader(context).execute(req)
                val bmp = ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                if (bmp != null && !bmp.isRecycled && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || bmp.config != Bitmap.Config.HARDWARE)) {
                    extractAmbientPalette(bmp)
                } else {
                    null
                }
            } catch (_: Throwable) {
                null
            }
        }
        if (extracted != null) {
            palette = extracted
        }
    }

    val leftColor by animateColorAsState(palette.left, tween(850), label = "ambLeft")
    val centerColor by animateColorAsState(palette.center, tween(850), label = "ambCenter")
    val rightColor by animateColorAsState(palette.right, tween(850), label = "ambRight")
    val glowAlpha by animateFloatAsState(if (isPlaying) 0.42f else 0.24f, tween(650), label = "ambAlpha")

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val videoBottomY = (w * 9f / 16f).coerceAtMost(h * 0.46f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(leftColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.16f, videoBottomY * 0.88f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.16f, videoBottomY * 0.88f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(centerColor.copy(alpha = glowAlpha * 0.92f), Color.Transparent),
                center = Offset(w * 0.50f, videoBottomY * 1.04f),
                radius = w * 0.82f
            ),
            radius = w * 0.82f,
            center = Offset(w * 0.50f, videoBottomY * 1.04f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(rightColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.84f, videoBottomY * 0.88f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.84f, videoBottomY * 0.88f)
        )
    }
}

private fun extractAmbientPalette(bmp: Bitmap): AmbientPalette {
    val w = bmp.width
    val h = bmp.height
    if (w < 3 || h < 3) return AmbientPalette()
    val t1 = w / 3
    val t2 = (w * 2) / 3
    val yStart = (h * 0.2f).toInt().coerceIn(0, h - 1)

    fun sampleZone(x0: Int, x1: Int): Color {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var cnt = 0L
        var allR = 0L
        var allG = 0L
        var allB = 0L
        var allCnt = 0L
        for (y in yStart until h) {
            for (x in x0 until x1) {
                val px = bmp.getPixel(x, y)
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                allR += r
                allG += g
                allB += b
                allCnt++
                if (r + g + b >= 42) {
                    rSum += r
                    gSum += g
                    bSum += b
                    cnt++
                }
            }
        }
        val useR = if (cnt > 0L) (rSum / cnt).toInt() else if (allCnt > 0L) (allR / allCnt).toInt() else 50
        val useG = if (cnt > 0L) (gSum / cnt).toInt() else if (allCnt > 0L) (allG / allCnt).toInt() else 35
        val useB = if (cnt > 0L) (bSum / cnt).toInt() else if (allCnt > 0L) (allB / allCnt).toInt() else 55
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(useR, useG, useB, hsv)
        hsv[1] = (hsv[1] * 1.35f).coerceIn(0.24f, 0.88f)
        hsv[2] = hsv[2].coerceIn(0.32f, 0.82f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    return AmbientPalette(
        left = sampleZone(0, t1),
        center = sampleZone(t1, t2),
        right = sampleZone(t2, w)
    )
}
