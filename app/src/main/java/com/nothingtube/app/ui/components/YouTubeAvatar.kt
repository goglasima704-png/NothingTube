package com.nothingtube.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.abs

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
    val bg = remember(name) { youtubeAvatarColor(name) }
    val letter = remember(name) { youtubeAvatarInitial(name) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape) else Modifier)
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
                    .crossfade(160)
                    .build(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
