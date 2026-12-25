package com.nothingtube.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SmoothGlideOut = CubicBezierEasing(0.14f, 1f, 0.24f, 1f)

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    scaleDown: Float = 0.965f
): Modifier = composed {
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    if (liteMode) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.bounceClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.965f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .pressScale(interactionSource, scaleDown)
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled
        ) {
            if (haptic) NothingHaptics.tick()
            onClick()
        }
}

@Composable
fun SmoothSegmentedControl(
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val selectedIndex = options.indexOfFirst { it.first == selectedId }.coerceAtLeast(0)
    val trackBg = if (NothingColors.isLightTheme) Color(0xFFE6E6EE) else Color(0xFF17171E)
    val rawThumb = NothingColors.Red
    val isDarkLowLum = !NothingColors.isLightTheme && (rawThumb.red * 0.299f + rawThumb.green * 0.587f + rawThumb.blue * 0.114f) < 0.25f
    val thumbBg = if (isDarkLowLum) Color(0xFF3E3E4B) else rawThumb

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(trackBg)
            .border(0.8.dp, NothingColors.Border, RoundedCornerShape(13.dp))
            .padding(3.dp)
    ) {
        val slotWidth = maxWidth / options.size.toFloat()
        val targetOffset = slotWidth * selectedIndex
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (liteMode) tween(0) else spring(dampingRatio = 0.84f, stiffness = 420f),
            label = "segThumb"
        )
        Box(
            modifier = Modifier
                .offset(x = animatedOffset)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(thumbBg)
                .then(if (isDarkLowLum) Modifier.border(0.8.dp, Color(0x45FFFFFF), RoundedCornerShape(10.dp)) else Modifier)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { (id, label) ->
                val selected = id == selectedId
                val textColor by animateColorAsState(
                    targetValue = if (selected) Color.White else NothingColors.TextSecondary,
                    animationSpec = tween(if (liteMode) 0 else 180),
                    label = "segText"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!selected) {
                                NothingHaptics.tick()
                                onSelect(id)
                            }
                        }
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun Modifier.staggeredEntrance(
    enabled: Boolean,
    orderIndex: Int = 0,
    offsetYDp: Float = 36f,
    durationMs: Int = 520,
    replayKey: Int = 0,
    startWhen: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val progress = remember(replayKey) { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { offsetYDp.dp.toPx() }

    LaunchedEffect(replayKey, enabled, startWhen) {
        if (!startWhen) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        if (orderIndex > 0) {
            delay(orderIndex * 60L)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = SmoothGlideOut)
        )
    }

    val p = progress.value
    this.graphicsLayer {
        alpha = p
        translationY = (1f - p) * offsetPx
        val sc = 0.97f + 0.03f * p
        scaleX = sc
        scaleY = sc
    }
}

@Composable
fun YouTubeSplashOverlay(
    onRevealContent: () -> Unit = {},
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(260, easing = SmoothGlideOut))
        }
        launch {
            logoScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(80L)
            barProgress.animateTo(1f, tween(520, easing = SmoothGlideOut))
        }
        delay(620L)
        onRevealContent()
        overlayAlpha.animateTo(0f, tween(280, easing = SmoothGlideOut))
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(200f)
            .graphicsLayer {
                alpha = overlayAlpha.value
            }
            .background(if (NothingColors.isLightTheme) Color(0xFFF5F5F7) else Color(0xFF000000))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                alpha = logoAlpha.value
                scaleX = logoScale.value
                scaleY = logoScale.value
            }
        ) {
            DotMatrixPlayEmblem(modifier = Modifier.size(72.dp))
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "NOTHING // TUBE",
                color = NothingColors.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = 2.6.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(NothingColors.Border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.value.coerceIn(0.05f, 1f))
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                )
            }
        }
    }
}

@Composable
fun SettingsCategoryBanner(
    title: String,
    subtitle: String,
    accentColor: Color = NothingColors.Red
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(NothingColors.Border)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = NothingColors.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            color = NothingColors.TextMuted,
            fontSize = 11.sp
        )
    }
}
