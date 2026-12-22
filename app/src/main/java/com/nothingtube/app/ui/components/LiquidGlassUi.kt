package com.nothingtube.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun rememberLiquidGlassAccentColor(): Color {
    val accentId by com.nothingtube.app.data.AppSettings.accentColor.collectAsState()
    val customArgb by com.nothingtube.app.data.AppSettings.customAccentArgb.collectAsState()
    val liveAmb by com.nothingtube.app.ui.player.PlayerAmbientBridge.liveAccentColor.collectAsState()
    val target = when (accentId) {
        "ambilight" -> liveAmb
        "custom" -> Color(customArgb)
        else -> Color(com.nothingtube.app.data.AppSettings.accentColorArgb(accentId))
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
        "system" to Triple("system", "Настр.", Icons.Rounded.Tune)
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
    val items = remember(tabOrder, hiddenTabs) { buildOrderedNavItems(tabOrder, hiddenTabs) }
    val isLight = NothingColors.isLightTheme
    val accentColor = rememberLiquidGlassAccentColor()
    when (style) {
        "dock" -> {
            val bg = if (isLight) Color(0xF7FFFFFF) else Color(0xF2101015)
            val border = if (isLight) Color(0xFFD9D9E3) else Color(0xFF282832)
            Surface(
                shape = if (isTopBar) RoundedCornerShape(16.dp) else RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                shadowElevation = if (isTopBar) 4.dp else 12.dp,
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = if (isTopBar) 6.dp else 7.dp)
                ) {
                    items.forEach { (id, label, icon) ->
                        val selected = id == activeTab
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) accentColor.copy(alpha = if (isLight) 0.14f else 0.22f) else Color.Transparent,
                            animationSpec = tween(220),
                            label = "dockBg"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) accentColor else NothingColors.TextSecondary,
                            animationSpec = tween(200),
                            label = "dockTint"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillBg)
                                .clickable {
                                    if (id != activeTab) NothingHaptics.tick()
                                    onSelectTab(id)
                                }
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                        ) {
                            Box {
                                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(19.dp))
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
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = if (selected) NothingColors.White else NothingColors.TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        "compact" -> {
            val bg = if (isLight) Color(0xF5FFFFFF) else Color(0xEE121218)
            val border = if (isLight) Color(0xFFD6D6E0) else Color(0xFF2B2B34)
            Surface(
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.dp, border),
                shadowElevation = 10.dp,
                modifier = modifier
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    items.forEach { (id, label, icon) ->
                        val selected = id == activeTab
                        val compBg by animateColorAsState(
                            targetValue = if (selected) NothingColors.SurfaceElevated else Color.Transparent,
                            animationSpec = tween(220),
                            label = "compBg"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 320f))
                                .clip(CircleShape)
                                .background(compBg)
                                .border(1.dp, if (selected) NothingColors.Border else Color.Transparent, CircleShape)
                                .clickable {
                                    if (id != activeTab) NothingHaptics.tick()
                                    onSelectTab(id)
                                }
                                .padding(horizontal = if (selected) 10.dp else 8.dp, vertical = 7.dp)
                        ) {
                            Box {
                                Icon(icon, contentDescription = label, tint = if (selected) NothingColors.White else NothingColors.TextSecondary, modifier = Modifier.size(18.dp))
                                if (id == "chats" && chatsBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                }
                            }
                            if (selected) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    color = NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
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
    val isLight = NothingColors.isLightTheme
    val accentColor = rememberLiquidGlassAccentColor()
    val count = items.size.coerceAtLeast(1)
    val selectedIdx = items.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)

    var barWidthPx by remember { mutableStateOf(0f) }
    var isHoldingDrag by remember { mutableStateOf(false) }
    var dragX by remember { mutableStateOf(0f) }
    var hoverIdx by remember { mutableStateOf(-1) }
    val dragSlopPx = with(density) { 10.dp.toPx() }

    val activeVisualIdx = if (isHoldingDrag && hoverIdx in items.indices) hoverIdx else selectedIdx
    val slotWidthPx = if (barWidthPx > 0f) barWidthPx / count.toFloat() else 0f
    val pillWidthPx = (slotWidthPx * 1.06f).coerceAtMost(barWidthPx)
    val maxOffsetPx = (barWidthPx - pillWidthPx).coerceAtLeast(0f)
    val targetOffsetPx = if (isHoldingDrag && barWidthPx > 0f) {
        (dragX - pillWidthPx / 2f).coerceIn(0f, maxOffsetPx)
    } else {
        val centerTarget = selectedIdx * slotWidthPx + slotWidthPx / 2f - pillWidthPx / 2f
        centerTarget.coerceIn(0f, maxOffsetPx)
    }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = if (isHoldingDrag) {
            spring(dampingRatio = 0.92f, stiffness = 700f)
        } else {
            spring(dampingRatio = 0.84f, stiffness = 320f)
        },
        label = "glassPillOffset"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isHoldingDrag) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "glassPillScale"
    )

    val barBg = if (isLight) Color(0xFAFFFFFF) else Color(0xF0101016)
    val barBorderBrush = Brush.verticalGradient(
        listOf(
            if (isLight) Color(0xFFFFFFFF) else Color(0x42FFFFFF),
            if (isLight) accentColor.copy(alpha = 0.30f) else accentColor.copy(alpha = 0.36f)
        )
    )
    val glassFillTop = if (isLight) Color(0xFFFFFFFF) else accentColor.copy(alpha = 0.28f)
    val glassFillBottom = if (isLight) accentColor.copy(alpha = 0.14f) else Color(0x1EFFFFFF)
    val glassRim = if (isLight) accentColor.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.72f)
    val barWidthDp = (count * 65).coerceIn(220, 348).dp

    Surface(
        shape = CircleShape,
        color = barBg,
        border = BorderStroke(1.dp, barBorderBrush),
        shadowElevation = 16.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(barWidthDp)
                .height(60.dp)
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

                        val waitResult = withTimeoutOrNull(210L) {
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

                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                lastX = ch.position.x.coerceIn(0f, w)
                                if (!ch.pressed) {
                                    val finalIdx = ((lastX / w) * count).toInt().coerceIn(0, count - 1)
                                    isHoldingDrag = false
                                    hoverIdx = -1
                                    ch.consume()
                                    currentItems.getOrNull(finalIdx)?.let { currentOnSelect(it.first) }
                                    break
                                }
                                dragX = lastX
                                val curIdx = ((lastX / w) * count).toInt().coerceIn(0, count - 1)
                                if (curIdx != lastIdx) {
                                    lastIdx = curIdx
                                    hoverIdx = curIdx
                                    NothingHaptics.tick()
                                }
                                ch.consume()
                            }
                        }
                    }
                }
        ) {
            if (pillWidthPx > 0f) {
                val pillWidthDp = with(density) { pillWidthPx.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                        .width(pillWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(glassFillTop, glassFillBottom))
                        )
                        .border(1.dp, if (isHoldingDrag) accentColor else glassRim, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(0.55f)
                            .padding(top = 2.dp)
                            .height(1.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (isLight) 0.7f else 0.36f))
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                items.forEachIndexed { idx, (id, label, icon) ->
                    val highlighted = idx == activeVisualIdx
                    val itemScale by animateFloatAsState(
                        targetValue = if (highlighted && isHoldingDrag) 1.1f else if (highlighted) 1.03f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                        label = "navItemScale"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                    ) {
                        Box {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (highlighted) NothingColors.White else NothingColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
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
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = if (highlighted) NothingColors.White else NothingColors.TextSecondary,
                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
