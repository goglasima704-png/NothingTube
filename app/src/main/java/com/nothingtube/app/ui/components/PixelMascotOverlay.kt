package com.nothingtube.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val MANUL_F0 = arrayOf(
    "................",
    "..OO........OO..",
    ".OggO......OggO.",
    ".OggOOOOOOOOggO.",
    ".OggggggggggggO.",
    ".OgGggggggggGgO.",
    ".OgOYOggggOYOgO.",
    ".OggwwOwwOwwggO.",
    ".OggwwwPPwwwggO.",
    ".OgggwwwwwwgggO.",
    ".OgGGggggggGGgO.",
    "..OggggggggggO..",
    "..OggGGggGGggO..",
    "..OggGggggGggO..",
    "..OOwwOOOOwwOO..",
    "................"
)

private val MANUL_F1 = arrayOf(
    "................",
    "..OO........OO..",
    ".OggO......OggO.",
    ".OggOOOOOOOOggO.",
    ".OggggggggggggO.",
    ".OgGggggggggGgO.",
    ".OgOOOggggOOOgO.",
    ".OggwwOwwOwwggO.",
    ".OggwwwPPwwwggO.",
    ".OgggwwwwwwgggO.",
    ".OgGGggggggGGgO.",
    "..OggggggggggO..",
    "..OggGGggGGggO..",
    "..OggGggggGggO..",
    "..OOwwOOOOwwOO..",
    "................"
)

private val DINO_F0 = arrayOf(
    "......OOOOOO....",
    ".....OggggggO...",
    "....OgGggggggO..",
    "....OgOgWggggO..",
    "....OggggggggO..",
    "....OggggOOOOO..",
    "....OgggggO.....",
    "...OggggggO.....",
    "..OgGgggggOO....",
    ".OggggggllgO....",
    "OggGggggllgO....",
    "OgggggggllO.....",
    ".OOggggggO......",
    "...OggOOggO.....",
    "...OggO.OggO....",
    "...OOO..OOO....."
)

private val DINO_F1 = arrayOf(
    "......OOOOOO....",
    ".....OggggggO...",
    "....OgGggggggO..",
    "....OgOOOggggO..",
    "....OggggggggO..",
    "....OggggOOOOO..",
    "....OgggggO.....",
    "...OggggggO.....",
    "..OgGgggggOO....",
    ".OggggggllgO....",
    "OggGggggllgO....",
    "OgggggggllO.....",
    ".OOggggggO......",
    "...OggOOggO.....",
    "..OggO...OggO...",
    "..OOO....OOO...."
)

private val CAT_F0 = arrayOf(
    "................",
    "..OO........OO..",
    ".OpoO......OopO.",
    ".OoooOOOOOOoooO.",
    ".OooooooooooooO.",
    ".OoooDooooDoooO.",
    ".OooOEooooEOooO.",
    ".OooooowPwooooO.",
    ".OoowwwwwwwwooO.",
    "..OooooooooooO..",
    "..OoooowwooooO..",
    "..OoooowwooooOO.",
    "..OooooooooooOoO",
    "..OoooO..OoooOO.",
    "..OwwwO..OwwwO..",
    "..OOOO....OOOO.."
)

private val CAT_F1 = arrayOf(
    "................",
    "..OO........OO..",
    ".OpoO......OopO.",
    ".OoooOOOOOOoooO.",
    ".OooooooooooooO.",
    ".OoooDooooDoooO.",
    ".OooOOooooOOooO.",
    ".OooooowPwooooO.",
    ".OoowwwwwwwwooO.",
    "..OooooooooooO..",
    "..OoooowwooooO..",
    "..OoooowwooooO..",
    "..OooooooooooOO.",
    "..OoooO..OoooOoO",
    "..OwwwO..OwwwOO.",
    "..OOOO....OOOO.."
)

private val DOG_F0 = arrayOf(
    "................",
    "..OOO......OOO..",
    ".ObbbO....ObbbO.",
    ".ObOObbbbbbOObO.",
    ".ObbOccccccObbO.",
    ".ObOccccccccObO.",
    ".ObOcOccccOcObO.",
    "..OOcccOOcccOO..",
    "...OcccPPcccO...",
    "...OcccPPcccO...",
    "...OccccccccO...",
    "..OcccwwwwcccO..",
    "..OcccwwwwcccOO.",
    "..OcccO..OcccO..",
    "..OwwwO..OwwwO..",
    "..OOOO....OOOO.."
)

private val DOG_F1 = arrayOf(
    "................",
    "..OOO......OOO..",
    ".ObbbO....ObbbO.",
    ".ObOObbbbbbOObO.",
    ".ObbOccccccObbO.",
    ".ObOccccccccObO.",
    ".ObOcOccccOcObO.",
    "..OOcccOOcccOO..",
    "...OcccPPcccO...",
    "...OccccccccO...",
    "...OccccccccO...",
    "..OcccwwwwcccO..",
    "..OcccwwwwcccO..",
    "..OcccO..OcccOO.",
    "..OwwwO..OwwwO..",
    "..OOOO....OOOO.."
)

private fun mascotColorFor(type: String, ch: Char): Color? = when (type) {
    "manul" -> when (ch) {
        'O' -> Color(0xFF1D1D24)
        'g' -> Color(0xFF9EA4B0)
        'G' -> Color(0xFF636875)
        'w' -> Color(0xFFF2F3F7)
        'Y' -> Color(0xFFFFCA28)
        'P' -> Color(0xFFF08CA0)
        else -> null
    }
    "dino" -> when (ch) {
        'O' -> Color(0xFF15291E)
        'g' -> Color(0xFF39C46C)
        'G' -> Color(0xFF1E8449)
        'l' -> Color(0xFFA9EEB5)
        'W' -> Color(0xFFFFFFFF)
        else -> null
    }
    "cat" -> when (ch) {
        'O' -> Color(0xFF2B1C14)
        'o' -> Color(0xFFF69E4B)
        'D' -> Color(0xFFD67326)
        'p' -> Color(0xFFFFB2C2)
        'w' -> Color(0xFFFFF6EB)
        'E' -> Color(0xFF4CD964)
        'P' -> Color(0xFFF27D94)
        else -> null
    }
    else -> when (ch) {
        'O' -> Color(0xFF291D14)
        'b' -> Color(0xFF8C5A32)
        'c' -> Color(0xFFE8B474)
        'w' -> Color(0xFFFFF8EE)
        'P' -> Color(0xFFFF7A96)
        else -> null
    }
}

fun mascotTitle(type: String): String = when (type) {
    "dino" -> "Динозавр"
    "cat" -> "Кошечка"
    "dog" -> "Собачка"
    else -> "Манул"
}

@Composable
fun PixelMascotSprite(
    type: String,
    blink: Boolean = false,
    flipX: Boolean = false,
    modifier: Modifier = Modifier
) {
    val grid = remember(type, blink) {
        when (type) {
            "dino" -> if (blink) DINO_F1 else DINO_F0
            "cat" -> if (blink) CAT_F1 else CAT_F0
            "dog" -> if (blink) DOG_F1 else DOG_F0
            else -> if (blink) MANUL_F1 else MANUL_F0
        }
    }
    Canvas(modifier = modifier) {
        val cellW = size.width / 16f
        val cellH = size.height / 16f
        for (row in 0 until minOf(16, grid.size)) {
            val line = grid[row]
            for (col in 0 until minOf(16, line.length)) {
                val c = mascotColorFor(type, line[col]) ?: continue
                val drawCol = if (flipX) 15 - col else col
                drawRect(
                    color = c,
                    topLeft = Offset(drawCol * cellW, row * cellH),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
            }
        }
    }
}

@Composable
fun FloatingPixelMascotOverlay(
    modifier: Modifier = Modifier
) {
    val mascotType by AppSettings.mascotType.collectAsState()
    val mascotScale by AppSettings.mascotScale.collectAsState()
    val savedX by AppSettings.mascotX.collectAsState()
    val savedY by AppSettings.mascotY.collectAsState()
    val savedPeek by AppSettings.mascotPeek.collectAsState()
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var blink by remember { mutableStateOf(false) }
    var idleBob by remember { mutableFloatStateOf(0f) }
    var heartNonce by remember { mutableIntStateOf(0) }
    val jumpY = remember { Animatable(0f) }
    val heartAlpha = remember { Animatable(0f) }
    val heartShiftY = remember { Animatable(0f) }

    LaunchedEffect(liteMode) {
        if (liteMode) return@LaunchedEffect
        var step = 0
        while (true) {
            delay(2_400L)
            blink = true
            delay(160L)
            blink = false
            step++
            idleBob = if (step % 2 == 0) -3f else 0f
        }
    }

    LaunchedEffect(heartNonce) {
        if (heartNonce == 0) return@LaunchedEffect
        launch {
            jumpY.snapTo(0f)
            jumpY.animateTo(-22f, tween(110))
            jumpY.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 420f))
        }
        launch {
            heartAlpha.snapTo(1f)
            heartShiftY.snapTo(0f)
            launch { heartShiftY.animateTo(-34f, tween(650)) }
            delay(280L)
            heartAlpha.animateTo(0f, tween(370))
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val spriteDp = (58f * mascotScale).dp
        val spritePx = with(density) { spriteDp.toPx() }
        val edgeSnapPx = with(density) { 26.dp.toPx() }
        val minY = with(density) { 78.dp.toPx() }
        val maxY = (maxH - spritePx - with(density) { 96.dp.toPx() }).coerceAtLeast(minY + 10f)

        var isDragging by remember { mutableStateOf(false) }
        var peekSide by remember(savedPeek) { mutableStateOf(savedPeek) }
        var rawX by remember(maxW, spritePx) {
            mutableFloatStateOf((savedX * (maxW - spritePx)).coerceIn(0f, (maxW - spritePx).coerceAtLeast(0f)))
        }
        var rawY by remember(maxH, spritePx) {
            mutableFloatStateOf((savedY * maxH).coerceIn(minY, maxY))
        }

        val targetX = when {
            isDragging -> rawX
            peekSide == "left" -> -spritePx * 0.44f
            peekSide == "right" -> maxW - spritePx * 0.56f
            else -> rawX.coerceIn(with(density) { 8.dp.toPx() }, (maxW - spritePx - with(density) { 8.dp.toPx() }).coerceAtLeast(8f))
        }
        val targetRot = when {
            isDragging -> 0f
            peekSide == "left" -> 20f
            peekSide == "right" -> -20f
            else -> 0f
        }

        val animX by animateFloatAsState(
            targetValue = targetX,
            animationSpec = if (isDragging) tween(0) else spring(dampingRatio = 0.68f, stiffness = 340f),
            label = "mascotX"
        )
        val animY by animateFloatAsState(
            targetValue = rawY.coerceIn(minY, maxY),
            animationSpec = if (isDragging) tween(0) else spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "mascotY"
        )
        val animRot by animateFloatAsState(
            targetValue = targetRot,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f),
            label = "mascotRot"
        )
        val animBob by animateFloatAsState(
            targetValue = if (isDragging) 0f else idleBob,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 180f),
            label = "mascotBob"
        )
        val animScale by animateFloatAsState(
            targetValue = if (isDragging) 1.12f else 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
            label = "mascotScale"
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(animX.roundToInt(), (animY + animBob + jumpY.value).roundToInt()) }
                .size(spriteDp)
                .graphicsLayer {
                    rotationZ = animRot
                    scaleX = animScale
                    scaleY = animScale
                }
                .pointerInput(maxW, maxH, spritePx) {
                    detectTapGestures {
                        NothingHaptics.tap()
                        if (peekSide != "none") {
                            val nextX = if (peekSide == "left") with(density) { 14.dp.toPx() } else (maxW - spritePx - with(density) { 14.dp.toPx() })
                            peekSide = "none"
                            rawX = nextX.coerceIn(0f, (maxW - spritePx).coerceAtLeast(0f))
                            AppSettings.setMascotPosition(
                                xFrac = rawX / (maxW - spritePx).coerceAtLeast(1f),
                                yFrac = rawY / maxH,
                                peek = "none"
                            )
                        }
                        heartNonce++
                    }
                }
                .pointerInput(maxW, maxH, spritePx) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            peekSide = "none"
                            NothingHaptics.tick()
                        },
                        onDragEnd = {
                            isDragging = false
                            val nextPeek = when {
                                rawX <= edgeSnapPx -> "left"
                                rawX >= maxW - spritePx - edgeSnapPx -> "right"
                                else -> "none"
                            }
                            peekSide = nextPeek
                            val clampedX = rawX.coerceIn(0f, (maxW - spritePx).coerceAtLeast(0f))
                            val clampedY = rawY.coerceIn(minY, maxY)
                            rawX = clampedX
                            rawY = clampedY
                            NothingHaptics.tick()
                            scope.launch {
                                AppSettings.setMascotPosition(
                                    xFrac = clampedX / (maxW - spritePx).coerceAtLeast(1f),
                                    yFrac = clampedY / maxH,
                                    peek = nextPeek
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        rawX = (rawX + dragAmount.x).coerceIn(-spritePx * 0.45f, maxW - spritePx * 0.55f)
                        rawY = (rawY + dragAmount.y).coerceIn(minY, maxY)
                    }
                }
        ) {
            PixelMascotSprite(
                type = mascotType,
                blink = blink,
                flipX = peekSide == "right",
                modifier = Modifier.fillMaxSize()
            )
            if (heartAlpha.value > 0.02f) {
                Text(
                    text = "❤",
                    color = Color(0xFFFF3B5C).copy(alpha = heartAlpha.value),
                    fontSize = 15.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer { translationY = heartShiftY.value - 12f }
                )
            }
        }
    }
}
