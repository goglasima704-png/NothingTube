package com.nothingtube.app.ui.player

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

internal object PlayerAmbientBridge {
    @Volatile
    private var exoSurfaceRef: WeakReference<View>? = null

    private val _liveAccentColor = kotlinx.coroutines.flow.MutableStateFlow(Color(0xFFD71921))
    val liveAccentColor: kotlinx.coroutines.flow.StateFlow<Color> = _liveAccentColor

    fun updateLiveAccent(color: Color) {
        _liveAccentColor.value = color
    }

    private val copyThread: HandlerThread by lazy {
        HandlerThread("AmbientPixelCopy", android.os.Process.THREAD_PRIORITY_BACKGROUND).apply {
            isDaemon = true
            start()
        }
    }

    val copyHandler: Handler by lazy { Handler(copyThread.looper) }

    fun setExoSurface(view: View?) {
        exoSurfaceRef = if (view != null) WeakReference(view) else null
    }

    fun getExoSurface(): View? = exoSurfaceRef?.get()
}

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
    val right: Color = Color(0xFF1A2838),
    val top: Color = Color(0xFF2B1C28)
)

@Composable
internal fun PlayerAmbientGlowBackdrop(
    thumbnailUrl: String?,
    isPlaying: Boolean,
    isVideoReady: Boolean = false,
    usingExo: Boolean = false,
    videoBoundsRect: Rect? = null,
    enabled: Boolean = true,
    intensity: Float = 0.58f,
    liveCapture: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val context = LocalContext.current
    val activity = context as? Activity
    val latestBounds by rememberUpdatedState(videoBoundsRect)
    var palette by remember(thumbnailUrl) { mutableStateOf(AmbientPalette()) }
    val sampleBitmap = remember { Bitmap.createBitmap(24, 14, Bitmap.Config.ARGB_8888) }

    LaunchedEffect(thumbnailUrl) {
        val url = thumbnailUrl?.trim().orEmpty()
        if (url.isBlank()) return@LaunchedEffect
        val extracted = withContext(Dispatchers.IO) {
            try {
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(24, 14)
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
            PlayerAmbientBridge.updateLiveAccent(extracted.center)
        }
    }

    LaunchedEffect(thumbnailUrl, isPlaying, isVideoReady, usingExo, liveCapture) {
        if (!liveCapture || !isPlaying || !isVideoReady || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@LaunchedEffect
        delay(350L)
        while (isActive) {
            val copied = copyLiveVideoFrame(
                usingExo = usingExo,
                activity = activity,
                bounds = latestBounds,
                dest = sampleBitmap
            )
            if (copied) {
                val next = withContext(Dispatchers.Default) {
                    extractAmbientPalette(sampleBitmap)
                }
                if (next != null) {
                    palette = next
                    PlayerAmbientBridge.updateLiveAccent(next.center)
                }
            }
            delay(540L)
        }
    }

    val leftColor by animateColorAsState(palette.left, tween(650), label = "ambLeft")
    val centerColor by animateColorAsState(palette.center, tween(650), label = "ambCenter")
    val rightColor by animateColorAsState(palette.right, tween(650), label = "ambRight")
    val topColor by animateColorAsState(palette.top, tween(650), label = "ambTop")
    val safeIntensity = intensity.coerceIn(0.15f, 1.0f)
    val targetAlpha = if (isPlaying) safeIntensity else (safeIntensity * 0.52f)
    val glowAlpha by animateFloatAsState(targetAlpha, tween(520), label = "ambAlpha")

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val videoBottomY = (w * 9f / 16f).coerceAtMost(h * 0.46f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topColor.copy(alpha = glowAlpha * 0.65f), Color.Transparent),
                center = Offset(w * 0.50f, videoBottomY * 0.14f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.50f, videoBottomY * 0.14f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(leftColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.14f, videoBottomY * 0.96f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.14f, videoBottomY * 0.96f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(centerColor.copy(alpha = glowAlpha * 0.95f), Color.Transparent),
                center = Offset(w * 0.50f, videoBottomY * 1.12f),
                radius = w * 0.88f
            ),
            radius = w * 0.88f,
            center = Offset(w * 0.50f, videoBottomY * 1.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(rightColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.86f, videoBottomY * 0.96f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.86f, videoBottomY * 0.96f)
        )
    }
}

private suspend fun copyLiveVideoFrame(
    usingExo: Boolean,
    activity: Activity?,
    bounds: Rect?,
    dest: Bitmap
): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    if (usingExo) {
        val surfaceView = PlayerAmbientBridge.getExoSurface()
        if (surfaceView is TextureView && surfaceView.isAvailable && surfaceView.width > 0 && surfaceView.height > 0) {
            return try {
                surfaceView.getBitmap(dest)
                true
            } catch (_: Throwable) {
                false
            }
        }
        if (surfaceView is SurfaceView && surfaceView.isAttachedToWindow && surfaceView.width > 0 && surfaceView.height > 0 && surfaceView.holder?.surface?.isValid == true) {
            return suspendCancellableCoroutine { cont ->
                try {
                    PixelCopy.request(
                        surfaceView,
                        dest,
                        { result ->
                            if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS)
                        },
                        PlayerAmbientBridge.copyHandler
                    )
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(false)
                }
            }
        }
    }
    val win = activity?.window ?: return false
    val decor = win.decorView
    if (decor.width <= 16 || decor.height <= 16 || bounds == null) return false
    val left = bounds.left.coerceIn(0, (decor.width - 2).coerceAtLeast(0))
    val top = bounds.top.coerceIn(0, (decor.height - 2).coerceAtLeast(0))
    val right = bounds.right.coerceIn(left + 1, decor.width.coerceAtLeast(left + 1))
    val bottom = bounds.bottom.coerceIn(top + 1, decor.height.coerceAtLeast(top + 1))
    if (right - left < 16 || bottom - top < 16) return false
    val safeRect = Rect(left, top, right, bottom)
    return suspendCancellableCoroutine { cont ->
        try {
            PixelCopy.request(
                win,
                safeRect,
                dest,
                { result ->
                    if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS)
                },
                PlayerAmbientBridge.copyHandler
            )
        } catch (_: Throwable) {
            if (cont.isActive) cont.resume(false)
        }
    }
}

private fun extractAmbientPalette(bmp: Bitmap): AmbientPalette? {
    val w = bmp.width
    val h = bmp.height
    if (w < 3 || h < 3) return null
    val t1 = w / 3
    val t2 = (w * 2) / 3
    val midY = (h / 2).coerceIn(1, h - 1)

    var nonBlackPixels = 0
    val hsv = FloatArray(3)
    fun sampleZone(x0: Int, x1: Int, y0: Int, y1: Int): Color {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var cnt = 0L
        var allR = 0L
        var allG = 0L
        var allB = 0L
        var allCnt = 0L
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val px = bmp.getPixel(x, y)
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                if (r + g + b >= 18) nonBlackPixels++
                allR += r
                allG += g
                allB += b
                allCnt++
                if (r + g + b >= 38) {
                    rSum += r
                    gSum += g
                    bSum += b
                    cnt++
                }
            }
        }
        val useR = if (cnt > 0L) (rSum / cnt).toInt() else if (allCnt > 0L) (allR / allCnt).toInt() else 48
        val useG = if (cnt > 0L) (gSum / cnt).toInt() else if (allCnt > 0L) (allG / allCnt).toInt() else 34
        val useB = if (cnt > 0L) (bSum / cnt).toInt() else if (allCnt > 0L) (allB / allCnt).toInt() else 54
        android.graphics.Color.RGBToHSV(useR, useG, useB, hsv)
        hsv[1] = (hsv[1] * 1.45f).coerceIn(0.28f, 0.94f)
        hsv[2] = hsv[2].coerceIn(0.36f, 0.88f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    val topColor = sampleZone(0, w, 0, midY)
    val leftColor = sampleZone(0, t1, midY, h)
    val centerColor = sampleZone(t1, t2, midY, h)
    val rightColor = sampleZone(t2, w, midY, h)
    if (nonBlackPixels < 4) return null
    return AmbientPalette(left = leftColor, center = centerColor, right = rightColor, top = topColor)
}
