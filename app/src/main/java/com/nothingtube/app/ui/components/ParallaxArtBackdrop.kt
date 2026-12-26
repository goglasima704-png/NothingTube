package com.nothingtube.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.ui.theme.NothingColors
import java.io.File
import java.io.FileOutputStream

private val ParallaxEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

fun saveHighResCoverImage(context: Context, uri: Uri, maxLongEdge: Int = 3840): File? {
    return try {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longEdge = maxOf(bounds.outWidth, bounds.outHeight)
        while (longEdge / (sample * 2) >= maxLongEdge) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val w = decoded.width
        val h = decoded.height
        val finalBmp = if (maxOf(w, h) > maxLongEdge) {
            val scale = maxLongEdge.toFloat() / maxOf(w, h).toFloat()
            val nw = (w * scale).toInt().coerceAtLeast(320)
            val nh = (h * scale).toInt().coerceAtLeast(180)
            Bitmap.createScaledBitmap(decoded, nw, nh, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        val dir = File(context.filesDir, "covers_4k").apply { if (!exists()) mkdirs() }
        dir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        val outFile = File(dir, "cover_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 93, fos)
            fos.flush()
        }
        finalBmp.recycle()
        outFile
    } catch (_: Throwable) {
        null
    }
}

private fun resolveBundledCoverAsset(context: Context, themeId: String): String? {
    return try {
        val files = context.assets.list("covers") ?: return null
        val match = files.firstOrNull { name ->
            val low = name.lowercase()
            low.startsWith(themeId) && (low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png") || low.endsWith(".webp"))
        }
        match?.let { "file:///android_asset/covers/$it" }
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun ParallaxFeedHeroStage(
    themeId: String,
    customCoverPath: String,
    categoryLabel: String,
    accentColor: Color,
    liteMode: Boolean,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier,
    stageHeight: Dp = 158.dp
) {
    val context = LocalContext.current
    val hasCustomFile = remember(customCoverPath) {
        customCoverPath.isNotBlank() && File(customCoverPath).exists()
    }
    val bundledAsset = remember(themeId) { resolveBundledCoverAsset(context, themeId) }
    val imageModel: Any? = remember(themeId, customCoverPath, hasCustomFile, bundledAsset) {
        when {
            themeId == "custom_4k" && hasCustomFile -> File(customCoverPath)
            bundledAsset != null -> bundledAsset
            hasCustomFile -> File(customCoverPath)
            else -> null
        }
    }

    var rawDragX by remember { mutableFloatStateOf(0f) }
    val smoothOffset by animateFloatAsState(
        targetValue = if (liteMode) 0f else rawDragX,
        animationSpec = tween(durationMillis = 220, easing = ParallaxEaseOut),
        label = "parallaxDragX"
    )

    val titleText = remember(categoryLabel) {
        when (categoryLabel.trim().lowercase()) {
            "для вас", "все", "" -> "NothingTube"
            else -> categoryLabel.trim().lowercase().replaceFirstChar { it.uppercase() }
        }
    }
    val subtitleText = remember(themeId, hasCustomFile) {
        when {
            themeId == "custom_4k" && hasCustomFile -> "Личная обложка высокого разрешения"
            themeId == "nocturnal" -> "Ночной залив и тёплый горизонт"
            themeId == "alpine" -> "Серебристый туман и горный хребет"
            else -> "Чистая лента и обход без ограничений"
        }
    }
    val isAlpine = themeId == "alpine" && imageModel == null
    val titleColor = if (isAlpine) Color(0xFF141923) else Color(0xFFF3F4F7)
    val subColor = if (isAlpine) Color(0xCC1E2634) else Color(0xC8D8DCE6)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0B0D12),
        border = BorderStroke(0.7.dp, NothingColors.BorderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (liteMode) Modifier
                else Modifier.pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { rawDragX = 0f },
                        onDragCancel = { rawDragX = 0f }
                    ) { _, dragAmount ->
                        rawDragX = (rawDragX + dragAmount * 0.25f).coerceIn(-36f, 36f)
                    }
                }
            )
            .clickable(onClick = onOpenCustomize)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Слой 1 (z-scene): 4K-обложка или художественный фон с оверсканом 1.12x
            if (imageModel != null) {
                val imgReq = remember(imageModel) {
                    ImageRequest.Builder(context)
                        .data(imageModel)
                        .crossfade(180)
                        .allowHardware(true)
                        .build()
                }
                AsyncImage(
                    model = imgReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.12f
                            scaleY = 1.12f
                            translationX = smoothOffset * 0.32f
                        }
                )
                // Мягкое затемнение для уверенного контраста WCAG AA без грязной рамки
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x6608090C),
                                    Color(0x2808090C),
                                    Color(0xB808090C)
                                )
                            )
                        )
                )
            } else {
                ParallaxProceduralSkyAndFar(
                    themeId = themeId,
                    accentColor = accentColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.10f
                            scaleY = 1.10f
                            translationX = smoothOffset * 0.30f
                        }
                )
            }

            // Слой 2 (Z-sandwiched monumental display title): между z-scene и z-mid
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .graphicsLayer {
                        translationX = smoothOffset * 0.62f
                    }
            ) {
                AnimatedContent(
                    targetState = titleText,
                    transitionSpec = {
                        (fadeIn(tween(190, easing = ParallaxEaseOut)) + slideInVertically(tween(200, easing = ParallaxEaseOut)) { it / 4 })
                            .togetherWith(fadeOut(tween(140, easing = ParallaxEaseOut)) + slideOutVertically(tween(150, easing = ParallaxEaseOut)) { -it / 5 })
                    },
                    label = "heroTitleAnim"
                ) { currentTitle ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = currentTitle,
                            color = titleColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 31.sp,
                            lineHeight = 33.sp,
                            letterSpacing = (-1.1).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            color = subColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Слой 3 (z-mid): передний архитектурный/горный силуэт, мягко перекрывающий низ сцены
            ParallaxMidgroundSilhouette(
                themeId = themeId,
                accentColor = accentColor,
                overPhoto = imageModel != null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.14f
                        translationX = smoothOffset * 0.95f
                    }
            )

            // Слой 4 (z-near): ближнее обрамление краёв со встречным параллаксом
            ParallaxNearEdgeFrame(
                themeId = themeId,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.18f
                        translationX = -smoothOffset * 1.25f
                    }
            )
        }
    }
}

@Composable
private fun ParallaxProceduralSkyAndFar(
    themeId: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (themeId) {
            "nocturnal" -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF070C1B), Color(0xFF101D38), Color(0xFF1A2842))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x70FFAA44), Color(0x18FF8C2A), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.66f),
                        radius = w * 0.34f
                    ),
                    center = Offset(w * 0.78f, h * 0.66f),
                    radius = w * 0.34f
                )
                val farCoast = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.24f, h * 0.56f, w * 0.52f, h * 0.64f, w * 0.80f, h * 0.58f)
                    lineTo(w, h * 0.66f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(farCoast, color = Color(0xFF0B1325))
                drawRect(
                    color = Color(0xFFFFC168),
                    topLeft = Offset(w * 0.74f, h * 0.61f),
                    size = androidx.compose.ui.geometry.Size(w * 0.065f, 3.dp.toPx())
                )
            }
            "alpine" -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF7D93AC), Color(0xFFB4C3D4), Color(0xFFD8E0E8))
                    )
                )
                val farPeaks = Path().apply {
                    moveTo(0f, h * 0.76f)
                    lineTo(w * 0.22f, h * 0.52f)
                    lineTo(w * 0.38f, h * 0.63f)
                    lineTo(w * 0.62f, h * 0.32f)
                    lineTo(w * 0.79f, h * 0.56f)
                    lineTo(w * 0.92f, h * 0.44f)
                    lineTo(w, h * 0.58f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(farPeaks, color = Color(0xFF47576C))
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xB8DCE3EC), Color.Transparent),
                        startY = h * 0.48f,
                        endY = h * 0.86f
                    )
                )
            }
            else -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF18202E), Color(0xFF232C3C), Color(0xFF0E1118))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.35f),
                        radius = w * 0.42f
                    ),
                    center = Offset(w * 0.82f, h * 0.35f),
                    radius = w * 0.42f
                )
                val monolithLeft = Path().apply {
                    moveTo(w * 0.04f, h)
                    lineTo(w * 0.14f, h * 0.24f)
                    lineTo(w * 0.25f, h * 0.34f)
                    lineTo(w * 0.27f, h)
                    close()
                }
                drawPath(monolithLeft, color = Color(0xFF141821))
                val monolithRight = Path().apply {
                    moveTo(w * 0.70f, h)
                    lineTo(w * 0.81f, h * 0.14f)
                    lineTo(w * 0.94f, h * 0.28f)
                    lineTo(w * 0.98f, h)
                    close()
                }
                drawPath(monolithRight, color = Color(0xFF12151D))
                drawLine(
                    color = accentColor.copy(alpha = 0.88f),
                    start = Offset(w * 0.81f, h * 0.14f),
                    end = Offset(w * 0.855f, h * 0.86f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun ParallaxMidgroundSilhouette(
    themeId: String,
    accentColor: Color,
    overPhoto: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseAlpha = if (overPhoto) 0.58f else 0.94f
        val ridgeColor = when (themeId) {
            "nocturnal" -> Color(0xFF060B16).copy(alpha = baseAlpha)
            "alpine" -> Color(0xFF18202B).copy(alpha = baseAlpha)
            else -> Color(0xFF090B10).copy(alpha = baseAlpha)
        }
        val ridge = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.84f)
            lineTo(w * 0.18f, h * 0.74f)
            lineTo(w * 0.36f, h * 0.82f)
            lineTo(w * 0.64f, h * 0.72f)
            lineTo(w * 0.84f, h * 0.64f)
            lineTo(w, h * 0.78f)
            lineTo(w, h)
            close()
        }
        drawPath(ridge, color = ridgeColor)
        if (!overPhoto && themeId == "obsidian") {
            drawLine(
                color = accentColor.copy(alpha = 0.50f),
                start = Offset(w * 0.64f, h * 0.72f),
                end = Offset(w * 0.84f, h * 0.64f),
                strokeWidth = 1.2.dp.toPx()
            )
        }
    }
}

@Composable
private fun ParallaxNearEdgeFrame(
    themeId: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val nearColor = Color(0xFF06070A).copy(alpha = 0.45f)
        val leftWing = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.66f)
            lineTo(w * 0.08f, h * 0.88f)
            lineTo(w * 0.16f, h)
            close()
        }
        val rightWing = Path().apply {
            moveTo(w, h)
            lineTo(w, h * 0.56f)
            lineTo(w * 0.90f, h * 0.84f)
            lineTo(w * 0.82f, h)
            close()
        }
        drawPath(leftWing, color = nearColor)
        drawPath(rightWing, color = nearColor)
        if (themeId == "nocturnal") {
            drawLine(
                color = Color(0x38FFBB66),
                start = Offset(w * 0.90f, h * 0.84f),
                end = Offset(w, h * 0.56f),
                strokeWidth = 1.dp.toPx()
            )
        } else if (themeId == "obsidian") {
            drawLine(
                color = accentColor.copy(alpha = 0.25f),
                start = Offset(w * 0.90f, h * 0.84f),
                end = Offset(w, h * 0.56f),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}
