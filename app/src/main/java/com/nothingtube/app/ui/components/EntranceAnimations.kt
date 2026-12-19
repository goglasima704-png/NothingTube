package com.nothingtube.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SmoothGlideOut = CubicBezierEasing(0.14f, 1f, 0.24f, 1f)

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
