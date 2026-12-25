package com.nothingtube.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun rememberLiquidGlassAccentColor(): Color {
    val accentId by AppSettings.accentColor.collectAsState()
    val customArgb by AppSettings.customAccentArgb.collectAsState()
    val liveAmb by com.nothingtube.app.ui.player.PlayerAmbientBridge.liveAccentColor.collectAsState()
    val target = when (accentId) {
        "ambilight" -> liveAmb
        "custom" -> Color(customArgb)
        else -> Color(AppSettings.accentColorArgb(accentId))
    }
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(if (accentId == "custom") 90 else 280),
        label = "lgAccent"
    )
    return animated
}

fun buildOrderedNavItems(
    order: List<String>,
    hidden: Set<String>
): List<Triple<String, String, ImageVector>> {
    val catalog = mapOf(
        "feed" to Triple("feed", "Лента", Icons.Rounded.Home),
        "chats" to Triple("chats", "Чаты", Icons.Rounded.ChatBubbleOutline),
        "shorts" to Triple("shorts", "Shorts", Icons.Rounded.PlayArrow),
        "downloads" to Triple("downloads", "Файлы", Icons.Rounded.Download),
        "profile" to Triple("profile", "Профиль", Icons.Rounded.Person),
        "system" to Triple("system", "Настройки", Icons.Rounded.Tune)
    )
    val result = order.mapNotNull { id ->
        if (id in hidden && id != "feed" && id != "system") null else catalog[id]
    }
    return if (result.size >= 2) result else catalog.values.toList()
}

@Composable
fun CustomMainNavBar(
    activeTab: String,
    tabOrder: List<String>,
    hiddenTabs: Set<String>,
    style: String,
    isTopBar: Boolean = false,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    chatsBadgeCount: Int = 0
) {
    val items = remember(tabOrder, hiddenTabs, style) {
        val base = buildOrderedNavItems(tabOrder, hiddenTabs)
        if (style == "youtube") base.filter { it.first != "system" } else base
    }
    val isLight = NothingColors.isLightTheme
    val accentColor = rememberLiquidGlassAccentColor()
    when (style) {
        "youtube" -> {
            val bg = if (isLight) Color(0xFFFFFFFF) else Color(0xFF0F0F0F)
            val divCol = if (isLight) Color(0xFFE5E5E5) else Color(0x1EFFFFFF)
            val activeFg = if (isLight) Color(0xFF0F0F0F) else Color.White
            val inactiveFg = if (isLight) Color(0xFF404040) else Color(0xFFD8D8D8)
            val activeAcc by com.nothingtube.app.data.YouTubeAuthManager.activeAccount.collectAsState()
            val avatarUrl = activeAcc?.avatarUrl
            val avatarLetter = remember(activeAcc) {
                activeAcc?.name?.trim()?.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "G"
            }
            Column(modifier = modifier.fillMaxWidth().background(bg)) {
                if (!isTopBar) {
                    Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(divCol))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isTopBar) Modifier.navigationBarsPadding() else Modifier)
                        .height(50.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    items.forEach { (id, rawLabel, icon) ->
                        val selected = id == activeTab
                        val fg by animateColorAsState(
                            targetValue = if (selected) activeFg else inactiveFg,
                            animationSpec = tween(150),
                            label = "ytNavFg"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    if (id != activeTab) NothingHaptics.tick()
                                    onSelectTab(id)
                                }
                        ) {
                            when (id) {
                                "feed" -> {
                                    Canvas(modifier = Modifier.size(23.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val house = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(w * 0.50f, h * 0.12f)
                                            lineTo(w * 0.88f, h * 0.44f)
                                            lineTo(w * 0.88f, h * 0.88f)
                                            lineTo(w * 0.62f, h * 0.88f)
                                            lineTo(w * 0.62f, h * 0.60f)
                                            lineTo(w * 0.38f, h * 0.60f)
                                            lineTo(w * 0.38f, h * 0.88f)
                                            lineTo(w * 0.12f, h * 0.88f)
                                            lineTo(w * 0.12f, h * 0.44f)
                                            close()
                                        }
                                        if (selected) {
                                            drawPath(house, color = fg)
                                        } else {
                                            drawPath(
                                                house,
                                                color = fg,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = 1.9.dp.toPx(),
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                }
                                "shorts" -> {
                                    Canvas(modifier = Modifier.size(23.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val bolt = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(w * 0.68f, h * 0.12f)
                                            lineTo(w * 0.24f, h * 0.36f)
                                            lineTo(w * 0.24f, h * 0.54f)
                                            lineTo(w * 0.36f, h * 0.59f)
                                            lineTo(w * 0.24f, h * 0.66f)
                                            lineTo(w * 0.24f, h * 0.86f)
                                            lineTo(w * 0.76f, h * 0.62f)
                                            lineTo(w * 0.76f, h * 0.44f)
                                            lineTo(w * 0.64f, h * 0.39f)
                                            lineTo(w * 0.76f, h * 0.32f)
                                            close()
                                        }
                                        val play = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(w * 0.44f, h * 0.39f)
                                            lineTo(w * 0.44f, h * 0.61f)
                                            lineTo(w * 0.61f, h * 0.50f)
                                            close()
                                        }
                                        if (selected) {
                                            drawPath(bolt, color = fg)
                                            drawPath(play, color = bg)
                                        } else {
                                            drawPath(
                                                bolt,
                                                color = fg,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = 1.8.dp.toPx(),
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                                )
                                            )
                                            drawPath(play, color = fg)
                                        }
                                    }
                                }
                                "profile" -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .then(if (selected) Modifier.border(1.6.dp, activeFg, CircleShape).padding(2.dp) else Modifier)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1A5A4A))
                                    ) {
                                        if (!avatarUrl.isNullOrBlank()) {
                                            coil.compose.AsyncImage(
                                                model = avatarUrl,
                                                contentDescription = "Профиль",
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.matchParentSize()
                                            )
                                        } else {
                                            Text(
                                                text = avatarLetter,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Box {
                                        Icon(icon, contentDescription = rawLabel, tint = fg, modifier = Modifier.size(23.dp))
                                        if (id == "chats" && chatsBadgeCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFF0033))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (isTopBar) {
                    Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(divCol))
                }
            }
        }
        "dock" -> {
            val bg = if (isLight) Color(0xFAFFFFFF) else Color(0xF50E0E13)
            val border = if (isLight) Color(0xFFE0E0EA) else Color(0x1EFFFFFF)
            Surface(
                shape = if (isTopBar) RoundedCornerShape(18.dp) else RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = bg,
                border = BorderStroke(0.75.dp, border),
                shadowElevation = if (isTopBar) 4.dp else 14.dp,
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isTopBar) Modifier.navigationBarsPadding() else Modifier)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    items.forEach { (id, label, icon) ->
                        val selected = id == activeTab
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) accentColor.copy(alpha = if (isLight) 0.14f else 0.22f) else Color.Transparent,
                            animationSpec = tween(220),
                            label = "dockBg"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) accentColor else NothingColors.TextSecondary.copy(alpha = 0.78f),
                            animationSpec = tween(200),
                            label = "dockTint"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "dockScale"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .clickable {
                                    if (id != activeTab) NothingHaptics.tick()
                                    onSelectTab(id)
                                }
                        ) {
                            Box(modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
                                if (id == "chats" && chatsBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        "compact" -> {
            val bg = if (isLight) Color(0xF8FFFFFF) else Color(0xF2121218)
            val border = if (isLight) Color(0xFFDADAE4) else Color(0x24FFFFFF)
            Surface(
                shape = CircleShape,
                color = bg,
                border = BorderStroke(0.8.dp, border),
                shadowElevation = 14.dp,
                modifier = modifier
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    items.forEach { (id, label, icon) ->
                        val selected = id == activeTab
                        val compBg by animateColorAsState(
                            targetValue = if (selected) accentColor.copy(alpha = if (isLight) 0.16f else 0.24f) else Color.Transparent,
                            animationSpec = tween(220),
                            label = "compBg"
                        )
                        val tint by animateColorAsState(
                            targetValue = if (selected) (if (isLight) accentColor else Color.White) else NothingColors.TextSecondary.copy(alpha = 0.75f),
                            animationSpec = tween(200),
                            label = "compTint"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(compBg)
                                .clickable {
                                    if (id != activeTab) NothingHaptics.tick()
                                    onSelectTab(id)
                                }
                        ) {
                            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                            if (id == "chats" && chatsBadgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        }
                    }
                }
            }
        }
        else -> {
            LiquidGlassFloatingNavBar(
                items = items,
                activeTab = activeTab,
                onSelectTab = onSelectTab,
                modifier = modifier,
                chatsBadgeCount = chatsBadgeCount
            )
        }
    }
}

@Composable
fun LiquidGlassFloatingNavBar(
    items: List<Triple<String, String, ImageVector>>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    chatsBadgeCount: Int = 0
) {
    val density = LocalDensity.current
    val currentOnSelect by rememberUpdatedState(onSelectTab)
    val currentItems by rememberUpdatedState(items)
    val currentActiveTab by rememberUpdatedState(activeTab)
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val isLight = NothingColors.isLightTheme
    val accentColor = rememberLiquidGlassAccentColor()
    val count = items.size.coerceAtLeast(1)
    val selectedIdx = items.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)

    var barWidthPx by remember { mutableStateOf(0f) }
    var isHoldingDrag by remember { mutableStateOf(false) }
    var dragX by remember { mutableStateOf(0f) }
    var hoverIdx by remember { mutableStateOf(-1) }
    val dragSlopPx = with(density) { 7.dp.toPx() }

    val dropletStretch = remember { Animatable(1f) }
    LaunchedEffect(selectedIdx, liteMode) {
        if (!liteMode && !isHoldingDrag) {
            dropletStretch.snapTo(1f)
            dropletStretch.animateTo(1.15f, tween(85))
            dropletStretch.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 420f))
        }
    }

    val activeVisualIdx = if (isHoldingDrag && hoverIdx in items.indices) hoverIdx else selectedIdx
    val slotWidthPx = if (barWidthPx > 0f) barWidthPx / count.toFloat() else 0f
    val pillWidthPx = (slotWidthPx * 1.02f).coerceAtMost(barWidthPx)
    val maxOffsetPx = (barWidthPx - pillWidthPx).coerceAtLeast(0f)
    val targetOffsetPx = if (isHoldingDrag && barWidthPx > 0f) {
        (dragX - pillWidthPx / 2f).coerceIn(0f, maxOffsetPx)
    } else {
        val centerTarget = selectedIdx * slotWidthPx + slotWidthPx / 2f - pillWidthPx / 2f
        centerTarget.coerceIn(0f, maxOffsetPx)
    }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = if (liteMode) {
            tween(0)
        } else if (isHoldingDrag) {
            spring(dampingRatio = 0.94f, stiffness = 980f)
        } else {
            spring(dampingRatio = 0.80f, stiffness = 340f)
        },
        label = "glassPillOffset"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isHoldingDrag) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
        label = "glassPillScale"
    )

    val barBg = if (isLight) Color(0xFCFFFFFF) else Color(0xF5101016)
    val barBorderBrush = Brush.verticalGradient(
        listOf(
            if (isLight) Color(0xFFE4E4EE) else Color(0x36FFFFFF),
            if (isLight) Color(0xFFD2D2DF) else Color(0x14FFFFFF)
        )
    )
    val accentLum = 0.299f * accentColor.red + 0.587f * accentColor.green + 0.114f * accentColor.blue
    val isDarkMutedAccent = !isLight && accentLum < 0.24f
    val glassFillTop = when {
        isLight -> accentColor.copy(alpha = 0.16f)
        isDarkMutedAccent -> Color(0x2EFFFFFF)
        else -> accentColor.copy(alpha = 0.30f)
    }
    val glassFillBottom = when {
        isLight -> accentColor.copy(alpha = 0.08f)
        isDarkMutedAccent -> Color(0x14FFFFFF)
        else -> Color(0x16FFFFFF)
    }
    val glassRim = when {
        isLight -> accentColor.copy(alpha = 0.42f)
        isDarkMutedAccent -> Color(0x52FFFFFF)
        else -> accentColor.copy(alpha = 0.65f)
    }
    val barWidthDp = (count * 58).coerceIn(210, 326).dp

    Surface(
        shape = CircleShape,
        color = barBg,
        border = BorderStroke(0.85.dp, barBorderBrush),
        shadowElevation = 20.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(barWidthDp)
                .height(54.dp)
                .padding(5.dp)
                .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                .pointerInput(count) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = barWidthPx.coerceAtLeast(1f)
                        val startX = down.position.x.coerceIn(0f, w)
                        var lastX = startX
                        var lastIdx = ((startX / w) * count).toInt().coerceIn(0, count - 1)
                        var holdActivated = false
                        var released = false

                        val waitResult = withTimeoutOrNull(145L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                lastX = ch.position.x.coerceIn(0f, w)
                                if (!ch.pressed) {
                                    released = true
                                    ch.consume()
                                    break
                                }
                                if (abs(lastX - startX) > dragSlopPx) {
                                    holdActivated = true
                                    ch.consume()
                                    break
                                }
                            }
                        }

                        if (released) {
                            val tappedIdx = ((lastX / w) * count).toInt().coerceIn(0, count - 1)
                            currentItems.getOrNull(tappedIdx)?.let {
                                if (it.first != currentActiveTab) NothingHaptics.tick()
                                currentOnSelect(it.first)
                            }
                            return@awaitEachGesture
                        }

                        if (waitResult == null) {
                            holdActivated = true
                        }

                        if (holdActivated) {
                            isHoldingDrag = true
                            dragX = lastX
                            lastIdx = ((lastX / w) * count).toInt().coerceIn(0, count - 1)
                            hoverIdx = lastIdx
                            NothingHaptics.tap()
                            currentItems.getOrNull(lastIdx)?.let { item ->
                                if (item.first != currentActiveTab) {
                                    currentOnSelect(item.first)
                                }
                            }

                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                lastX = ch.position.x.coerceIn(0f, w)
                                if (!ch.pressed) {
                                    val finalIdx = ((lastX / w) * count).toInt().coerceIn(0, count - 1)
                                    isHoldingDrag = false
                                    hoverIdx = -1
                                    ch.consume()
                                    currentItems.getOrNull(finalIdx)?.let { item ->
                                        if (item.first != currentActiveTab) {
                                            currentOnSelect(item.first)
                                        }
                                    }
                                    break
                                }
                                dragX = lastX
                                val curIdx = ((lastX / w) * count).toInt().coerceIn(0, count - 1)
                                if (curIdx != lastIdx) {
                                    lastIdx = curIdx
                                    hoverIdx = curIdx
                                    NothingHaptics.tick()
                                    currentItems.getOrNull(curIdx)?.let { item ->
                                        if (item.first != currentActiveTab) {
                                            currentOnSelect(item.first)
                                        }
                                    }
                                }
                                ch.consume()
                            }
                        }
                    }
                }
        ) {
            if (pillWidthPx > 0f) {
                val pillWidthDp = with(density) { pillWidthPx.toDp() }
                val stretch = dropletStretch.value
                Box(
                    modifier = Modifier
                        .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                        .width(pillWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillScale * stretch
                            scaleY = pillScale / (1f + (stretch - 1f) * 0.35f)
                        }
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(glassFillTop, glassFillBottom)))
                        .border(0.9.dp, if (isHoldingDrag) accentColor else glassRim, CircleShape)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                items.forEachIndexed { idx, (id, label, icon) ->
                    val highlighted = idx == activeVisualIdx
                    val itemScale by animateFloatAsState(
                        targetValue = if (highlighted && isHoldingDrag) 1.16f else if (highlighted) 1.09f else 0.94f,
                        animationSpec = if (liteMode) tween(0) else spring(dampingRatio = 0.68f, stiffness = 420f),
                        label = "navItemScale"
                    )
                    val glowAlpha by animateFloatAsState(
                        targetValue = if (highlighted) 1f else 0f,
                        animationSpec = tween(if (liteMode) 0 else 220),
                        label = "navGlow"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (highlighted) (if (isLight) accentColor else Color.White) else NothingColors.TextSecondary.copy(alpha = 0.72f),
                        animationSpec = tween(if (liteMode) 0 else 200),
                        label = "navIconTint"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (glowAlpha > 0.02f && !liteMode) {
                            Canvas(modifier = Modifier.size(34.dp)) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(accentColor.copy(alpha = 0.30f * glowAlpha), Color.Transparent),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.minDimension / 2f
                                    )
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            if (id == "chats" && chatsBadgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
