package com.nothingtube.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.UiStyleExtras
import com.nothingtube.app.data.UiStyleManager
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val YouTubeAvatarPalette = listOf(
    Color(0xFF2E7D32),
    Color(0xFF7B1FA2),
    Color(0xFF1565C0),
    Color(0xFFC62828),
    Color(0xFFEF6C00),
    Color(0xFF00838F),
    Color(0xFFAD1457),
    Color(0xFF4527A0),
    Color(0xFF00695C),
    Color(0xFF558B2F),
    Color(0xFF6A1B9A),
    Color(0xFF0277BD),
    Color(0xFFD84315),
    Color(0xFF5D4037)
)

private val SquircleAvatarShape = RoundedCornerShape(percent = 30)
private val CookieAvatarShape = scallopAvatarShape(lobes = 6, amp = 0.085f)
private val WaveAvatarShape = scallopAvatarShape(lobes = 10, amp = 0.065f)

private fun scallopAvatarShape(lobes: Int, amp: Float): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = minOf(cx, cy) * (1f - amp)
    val deltaR = minOf(cx, cy) * amp
    val steps = 72
    for (i in 0..steps) {
        val angle = (2.0 * PI * i) / steps
        val r = baseR + deltaR * cos(lobes * angle).toFloat()
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun avatarShapeForId(shapeId: String): Shape = when (shapeId) {
    "squircle" -> SquircleAvatarShape
    "cookie" -> CookieAvatarShape
    "wave" -> WaveAvatarShape
    else -> CircleShape
}

@Composable
fun AvatarShapePreview(
    shapeId: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = remember(shapeId) { avatarShapeForId(shapeId) }
    Box(modifier = modifier.clip(shape).background(color))
}

fun youtubeAvatarColor(name: String): Color {
    val clean = name.trim().removePrefix("@").ifBlank { "Y" }
    val hash = abs(clean.lowercase().hashCode())
    return YouTubeAvatarPalette[hash % YouTubeAvatarPalette.size]
}

fun youtubeAvatarInitial(name: String): String {
    val clean = name.trim().removePrefix("@").trim()
    val first = clean.firstOrNull { it.isLetterOrDigit() } ?: clean.firstOrNull() ?: 'Y'
    return first.uppercaseChar().toString()
}

@Composable
fun YouTubeAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp,
    fontSize: TextUnit = (size.value * 0.42f).sp,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiPreset by UiStyleManager.uiPreset.collectAsState()
    val shapeId by UiStyleExtras.avatarShape.collectAsState()
    val spinOn by UiStyleExtras.avatarSpinEnabled.collectAsState()
    val liteMode by AppSettings.liteModeEnabled.collectAsState()

    val effectiveShapeId = if (uiPreset == "youtube") "circle" else shapeId
    val shape = remember(effectiveShapeId) { avatarShapeForId(effectiveShapeId) }
    val bg = remember(name) { youtubeAvatarColor(name) }
    val letter = remember(name) { youtubeAvatarInitial(name) }
    val shouldSpin = spinOn && effectiveShapeId != "circle" && !liteMode

    val spinAngle = if (shouldSpin) {
        val transition = rememberInfiniteTransition(label = "avatar_spin")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "avatar_angle"
        ).value
    } else {
        0f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(if (shouldSpin) Modifier.graphicsLayer { rotationZ = spinAngle } else Modifier)
            .clip(shape)
            .background(bg)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (shouldSpin) Modifier.graphicsLayer {
                        rotationZ = -spinAngle
                        scaleX = 1.12f
                        scaleY = 1.12f
                    } else Modifier
                )
        ) {
            Text(
                text = letter,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize
            )
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarUrl)
                        .crossfade(120)
                        .build(),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
