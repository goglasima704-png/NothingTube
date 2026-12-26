package com.nothingtube.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.ui.theme.NothingColors
import kotlin.math.roundToInt

@Composable
fun GestureZoneSettingsDialog(onDismiss: () -> Unit) {
    val swipeGesturesEnabled by AppSettings.swipeGesturesEnabled.collectAsState()
    val brightnessOnLeft by AppSettings.brightnessOnLeft.collectAsState()
    val brightnessPct by AppSettings.brightnessZonePercent.collectAsState()
    val volumePct by AppSettings.volumeZonePercent.collectAsState()
    val hudScale by AppSettings.gestureHudScale.collectAsState()
    var previewBrightness by remember { mutableStateOf(false) }

    val leftPct = if (brightnessOnLeft) brightnessPct else volumePct
    val rightPct = if (brightnessOnLeft) volumePct else brightnessPct
    val centerPct = (100 - leftPct - rightPct).coerceAtLeast(0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .staggeredEntrance(true, 0, 26f, 340)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ЗОНЫ ЖЕСТОВ И МЕНЮ",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.3.sp
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .clickable { AppSettings.setSwipeGesturesEnabled(!swipeGesturesEnabled) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Свайпы яркости и громкости",
                            color = NothingColors.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "Включает или полностью отключает жесты в полном экране",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = swipeGesturesEnabled,
                        onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NothingColors.Red
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Интерактивное превью экрана плеера 16:9
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0A0A0E))
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Левая зона
                        val leftIsBright = brightnessOnLeft
                        val leftColor = if (leftIsBright) Color(0xFFFFB300) else NothingColors.Red
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(leftPct.toFloat().coerceAtLeast(1f))
                                .fillMaxHeight()
                                .background(leftColor.copy(alpha = 0.22f))
                                .border(1.dp, leftColor.copy(alpha = 0.65f))
                                .clickable { previewBrightness = leftIsBright }
                                .padding(4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (leftIsBright) Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (leftIsBright) "ЯРКОСТЬ" else "ЗВУК",
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$leftPct%",
                                    color = Color(0xFFD8D8E0),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp
                                )
                            }
                        }

                        // Центральная зона
                        if (centerPct > 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(centerPct.toFloat())
                                    .fillMaxHeight()
                                    .padding(2.dp)
                            ) {
                                if (centerPct >= 16) {
                                    Text(
                                        text = "ЦЕНТР\n$centerPct%",
                                        color = Color(0x88FFFFFF),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 11.sp
                                    )
                                }
                            }
                        }

                        // Правая зона
                        val rightIsBright = !brightnessOnLeft
                        val rightColor = if (rightIsBright) Color(0xFFFFB300) else NothingColors.Red
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(rightPct.toFloat().coerceAtLeast(1f))
                                .fillMaxHeight()
                                .background(rightColor.copy(alpha = 0.22f))
                                .border(1.dp, rightColor.copy(alpha = 0.65f))
                                .clickable { previewBrightness = rightIsBright }
                                .padding(4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (rightIsBright) Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (rightIsBright) "ЯРКОСТЬ" else "ЗВУК",
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$rightPct%",
                                    color = Color(0xFFD8D8E0),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    // Живой предпросмотр размера меню яркости/громкости
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .background(Color(0xE60A0A0D))
                            .border(1.dp, Color(0x66FFFFFF), CircleShape)
                            .padding(
                                horizontal = (11f * hudScale).dp,
                                vertical = (6f * hudScale).dp
                            )
                    ) {
                        Icon(
                            imageVector = if (previewBrightness) Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (previewBrightness) Color(0xFFFFB300) else Color.White,
                            modifier = Modifier.size((15f * hudScale).dp)
                        )
                        Spacer(modifier = Modifier.width((7f * hudScale).dp))
                        Box(
                            modifier = Modifier
                                .width((68f * hudScale).dp)
                                .height((4f * hudScale).dp)
                                .clip(CircleShape)
                                .background(Color(0x44FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height((4f * hudScale).dp)
                                    .background(if (previewBrightness) Color(0xFFFFB300) else NothingColors.Red)
                            )
                        }
                        Spacer(modifier = Modifier.width((7f * hudScale).dp))
                        Text(
                            text = "68%",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = (10f * hudScale).sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Кнопка смены сторон местами
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                        .clickable { AppSettings.setBrightnessOnLeft(!brightnessOnLeft) }
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = NothingColors.Red,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (brightnessOnLeft) "ПОМЕНЯТЬ: ЯРКОСТЬ ⇄ ЗВУК" else "ПОМЕНЯТЬ: ЗВУК ⇄ ЯРКОСТЬ",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Ползунок ширины зоны яркости
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ЗОНА ЯРКОСТИ (${if (brightnessOnLeft) "СЛЕВА" else "СПРАВА"})",
                        color = NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "$brightnessPct%",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Slider(
                    value = brightnessPct.toFloat(),
                    onValueChange = {
                        previewBrightness = true
                        AppSettings.setBrightnessZonePercent(it.roundToInt())
                    },
                    valueRange = 15f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFFB300),
                        activeTrackColor = Color(0xFFFFB300),
                        inactiveTrackColor = NothingColors.Border
                    )
                )

                // Ползунок ширины зоны громкости
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ЗОНА ГРОМКОСТИ (${if (brightnessOnLeft) "СПРАВА" else "СЛЕВА"})",
                        color = NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "$volumePct%",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Slider(
                    value = volumePct.toFloat(),
                    onValueChange = {
                        previewBrightness = false
                        AppSettings.setVolumeZonePercent(it.roundToInt())
                    },
                    valueRange = 15f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = NothingColors.Red,
                        activeTrackColor = NothingColors.Red,
                        inactiveTrackColor = NothingColors.Border
                    )
                )

                // Ползунок размера самого меню (индикатора) звука и яркости
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "РАЗМЕР МЕНЮ ЗВУКА И ЯРКОСТИ",
                        color = NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "${(hudScale * 100f).roundToInt()}%",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Slider(
                    value = hudScale,
                    onValueChange = { AppSettings.setGestureHudScale(it) },
                    valueRange = 0.75f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = NothingColors.White,
                        activeTrackColor = NothingColors.Red,
                        inactiveTrackColor = NothingColors.Border
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable { AppSettings.resetGestureSettings() }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = "СБРОСИТЬ",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(NothingColors.Red)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = "ГОТОВО",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}
