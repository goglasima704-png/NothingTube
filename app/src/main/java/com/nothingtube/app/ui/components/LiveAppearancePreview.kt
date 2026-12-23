package com.nothingtube.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import java.io.File

@Composable
fun LiveAppearancePreviewCard(
    previewMode: String,
    onChangeMode: (String) -> Unit,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    liveAccent: Color,
    isLight: Boolean,
    wallpaperPath: String,
    wallpaperDim: Float,
    compactCards: Boolean,
    miniStyle: String,
    navStyle: String,
    ambEnabled: Boolean,
    ambIntensity: Float,
    modifier: Modifier = Modifier
) {
    val phoneBg by animateColorAsState(if (isLight) Color(0xFFF3F3F8) else Color(0xFF06060A), tween(220), label = "pvBg")
    val cardBg by animateColorAsState(if (isLight) Color.White else Color(0xE813131A), tween(220), label = "pvCard")
    val textMain by animateColorAsState(if (isLight) Color(0xFF111116) else Color.White, tween(220), label = "pvTxt")
    val textSub by animateColorAsState(if (isLight) Color(0xFF666674) else Color(0xFF9898A6), tween(220), label = "pvSub")
    val borderCol = if (isLight) Color(0xFFDADAE5) else Color(0x28FFFFFF)
    val hasWall = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()
    val animAmbAlpha by animateFloatAsState(if (ambEnabled) ambIntensity.coerceIn(0.15f, 1f) else 0f, tween(220), label = "pvAmb")

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isLight) NothingColors.Surface else Color(0xEE101016),
        border = BorderStroke(0.9.dp, Brush.verticalGradient(listOf(liveAccent.copy(alpha = 0.55f), borderCol))),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 360f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("feed" to "Лента", "player" to "Плеер").forEach { (id, lbl) ->
                        val sel = previewMode == id
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (sel) liveAccent else if (isLight) Color(0xFFEAEAF2) else Color(0x1CFFFFFF))
                                .clickable {
                                    NothingHaptics.tick()
                                    onChangeMode(id)
                                    if (!expanded) onToggleExpanded()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) Color.White else NothingColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            NothingHaptics.tick()
                            onToggleExpanded()
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (expanded) "Скрыть" else "Показать превью",
                        color = NothingColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = NothingColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(170)) + fadeOut(tween(120))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(178.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(phoneBg)
                        .border(0.8.dp, borderCol, RoundedCornerShape(16.dp))
                ) {
                    if (hasWall && previewMode == "feed") {
                        AsyncImage(
                            model = File(wallpaperPath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background((if (isLight) Color.White else Color.Black).copy(alpha = wallpaperDim))
                        )
                    }
                    if (previewMode == "feed" && !isLight) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(liveAccent.copy(alpha = 0.22f), Color.Transparent),
                                    center = Offset(size.width * 0.22f, size.height * 0.12f),
                                    radius = size.width * 0.55f
                                ),
                                radius = size.width * 0.55f,
                                center = Offset(size.width * 0.22f, size.height * 0.12f)
                            )
                        }
                    }
                    if (previewMode == "player" && animAmbAlpha > 0.02f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(liveAccent.copy(alpha = animAmbAlpha * 0.72f), Color.Transparent),
                                    center = Offset(size.width * 0.28f, size.height * 0.52f),
                                    radius = size.width * 0.62f
                                ),
                                radius = size.width * 0.62f,
                                center = Offset(size.width * 0.28f, size.height * 0.52f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFF38BDF8).copy(alpha = animAmbAlpha * 0.55f), Color.Transparent),
                                    center = Offset(size.width * 0.76f, size.height * 0.54f),
                                    radius = size.width * 0.58f
                                ),
                                radius = size.width * 0.58f,
                                center = Offset(size.width * 0.76f, size.height * 0.54f)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = previewMode,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "pvContent",
                        modifier = Modifier.fillMaxSize()
                    ) { mode ->
                        if (mode == "feed") {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("NothingTube", color = textMain, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(liveAccent))
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(18.dp).clip(CircleShape).background(cardBg).border(0.6.dp, borderCol, CircleShape)
                                            ) {
                                                Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = textMain, modifier = Modifier.size(10.dp))
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(18.dp).clip(CircleShape).background(cardBg).border(0.6.dp, borderCol, CircleShape)
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = null, tint = textMain, modifier = Modifier.size(10.dp))
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("Для вас", "Техно", "Музыка").forEachIndexed { idx, tag ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (idx == 0) liveAccent else cardBg)
                                                    .border(0.6.dp, if (idx == 0) liveAccent else borderCol, CircleShape)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(tag, color = if (idx == 0) Color.White else textSub, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }

                                    if (compactCards) {
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            repeat(2) { i ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(cardBg)
                                                        .border(0.6.dp, borderCol, RoundedCornerShape(10.dp))
                                                        .padding(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(58.dp)
                                                            .height(30.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(Brush.linearGradient(listOf(liveAccent.copy(alpha = 0.45f), Color(0xFF1D1D28))))
                                                    )
                                                    Spacer(modifier = Modifier.width(7.dp))
                                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Box(modifier = Modifier.width(if (i == 0) 96.dp else 78.dp).height(5.dp).clip(CircleShape).background(textMain.copy(alpha = 0.78f)))
                                                        Box(modifier = Modifier.width(56.dp).height(4.dp).clip(CircleShape).background(textSub.copy(alpha = 0.6f)))
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(cardBg)
                                                .border(0.6.dp, borderCol, RoundedCornerShape(12.dp))
                                                .padding(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(56.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(Brush.linearGradient(listOf(liveAccent.copy(alpha = 0.48f), Color(0xFF1A1A26), Color(0xFF12121A))))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .fillMaxWidth(0.45f)
                                                        .height(2.5.dp)
                                                        .background(liveAccent)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(liveAccent.copy(alpha = 0.35f)))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(modifier = Modifier.width(106.dp).height(5.dp).clip(CircleShape).background(textMain.copy(alpha = 0.8f)))
                                                    Box(modifier = Modifier.width(64.dp).height(4.dp).clip(CircleShape).background(textSub.copy(alpha = 0.6f)))
                                                }
                                            }
                                        }
                                    }
                                }

                                // Превью мини-плеера (полоса снизу или плавающее окно)
                                if (miniStyle == "docked") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xEE121218))
                                            .border(0.75.dp, liveAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(30.dp)
                                                .height(17.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(liveAccent.copy(alpha = 0.55f))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Текущее видео", color = Color.White, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xAAFFFFFF), modifier = Modifier.size(10.dp))
                                    }
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 10.dp, bottom = 36.dp)
                                            .width(74.dp)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Brush.linearGradient(listOf(Color(0xFF1F1F2C), Color(0xFF0E0E14))))
                                            .border(1.dp, liveAccent.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(0.55f).height(2.dp).background(liveAccent))
                                    }
                                }

                                // Превью нижней навигации (Стекло / Док / Компакт)
                                MiniNavBarPreview(
                                    navStyle = navStyle,
                                    accent = liveAccent,
                                    isLight = isLight,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = if (navStyle == "dock") 0.dp else 5.dp)
                                )
                            }
                        } else {
                            // Режим превью Плеера + Ambilight
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize().padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(90.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(liveAccent.copy(alpha = 0.45f), Color(0xFF141824), Color(0xFF1C2C3E))))
                                        .border(0.75.dp, Color(0x30FFFFFF), RoundedCornerShape(12.dp))
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xBB0A0A10))
                                            .border(1.dp, liveAccent, CircleShape)
                                    ) {
                                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 7.dp)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x40FFFFFF))
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth(0.62f).height(3.dp).background(liveAccent))
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isLight) Color(0xEBFFFFFF) else Color(0xB812121A))
                                        .border(0.8.dp, Brush.verticalGradient(listOf(liveAccent.copy(alpha = 0.5f), borderCol)), RoundedCornerShape(14.dp))
                                        .padding(10.dp)
                                ) {
                                    Text("Живая подсветка Ambilight", color = textMain, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.clip(CircleShape).background(liveAccent).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                            Text(if (ambEnabled) "Вкл • ${(ambIntensity * 100).toInt()}%" else "Выкл", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Box(modifier = Modifier.clip(CircleShape).background(Color(0x20FFFFFF)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                            Text("Скачать", color = textSub, fontSize = 8.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniNavBarPreview(
    navStyle: String,
    accent: Color,
    isLight: Boolean,
    modifier: Modifier = Modifier
) {
    val icons = listOf(
        Icons.Rounded.Home,
        Icons.Rounded.ChatBubbleOutline,
        Icons.Rounded.Download,
        Icons.Rounded.Person,
        Icons.Rounded.Tune
    )
    val bg = if (isLight) Color(0xFAFFFFFF) else Color(0xF2101016)
    val border = if (isLight) Color(0xFFDADAE4) else Color(0x28FFFFFF)
    when (navStyle) {
        "dock" -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(bg)
                    .border(0.6.dp, border, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .padding(vertical = 4.dp)
            ) {
                icons.forEachIndexed { i, ic ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (i == 0) accent.copy(alpha = 0.22f) else Color.Transparent)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Icon(ic, contentDescription = null, tint = if (i == 0) accent else Color(0xFF888896), modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
        "compact" -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = modifier
                    .clip(CircleShape)
                    .background(bg)
                    .border(0.7.dp, border, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                icons.forEachIndexed { i, ic ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (i == 0) accent.copy(alpha = 0.24f) else Color.Transparent)
                    ) {
                        Icon(ic, contentDescription = null, tint = if (i == 0) (if (isLight) accent else Color.White) else Color(0xFF888896), modifier = Modifier.size(11.dp))
                    }
                }
            }
        }
        else -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = modifier
                    .clip(CircleShape)
                    .background(bg)
                    .border(0.8.dp, border, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                icons.forEachIndexed { i, ic ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (i == 0) accent.copy(alpha = 0.28f) else Color.Transparent)
                            .border(if (i == 0) 0.7.dp else 0.dp, if (i == 0) accent.copy(alpha = 0.65f) else Color.Transparent, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(ic, contentDescription = null, tint = if (i == 0) (if (isLight) accent else Color.White) else Color(0xFF888896), modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
    }
}
