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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.ui.theme.NothingColors

private data class SbCategoryUi(
    val id: String,
    val title: String,
    val desc: String,
    val dotColor: Color
)

private val sbCategoryItems = listOf(
    SbCategoryUi("sponsor", "Спонсоры и интеграции", "Платная реклама внутри ролика", Color(0xFF00D400)),
    SbCategoryUi("selfpromo", "Самореклама", "Мерч, Telegram-каналы, курсы автора", Color(0xFFFFD600)),
    SbCategoryUi("intro", "Интро и заставки", "Начальные титры и паузы без смысла", Color(0xFF00E5FF)),
    SbCategoryUi("outro", "Аутро и концовка", "Финальные титры и экран подписки", Color(0xFF448AFF)),
    SbCategoryUi("interaction", "«Лайк и подписка»", "Просьбы подписаться и нажать колокольчик", Color(0xFFE040FB)),
    SbCategoryUi("preview", "Повторы и тизеры", "Краткий пересказ или анонс далее", Color(0xFF00B0FF)),
    SbCategoryUi("filler", "Вода и оффтоп", "Отвлечения от основной темы ролика", Color(0xFF9C27B0)),
    SbCategoryUi("music_offtopic", "Немузыкальные вставки", "Разговоры в клипах и музыкальных видео", Color(0xFFFF9100))
)

@Composable
fun SponsorBlockSettingsDialog(onDismiss: () -> Unit) {
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val sbCategories by AppSettings.sbCategories.collectAsState()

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
                .staggeredEntrance(true, 0, 28f, 360)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ГИБКИЙ SPONSORBLOCK",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Выбери, какие вставки пропускать автоматически",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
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

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, if (sbEnabled) Color(0xFF00D400).copy(alpha = 0.5f) else NothingColors.Border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Автопропуск сегментов",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (sbEnabled) "Активно категорий: ${sbCategories.size}" else "Выключено",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = sbEnabled,
                        onCheckedChange = { AppSettings.setSbEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF00B800),
                            uncheckedThumbColor = NothingColors.TextSecondary,
                            uncheckedTrackColor = NothingColors.Surface,
                            uncheckedBorderColor = NothingColors.Border
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sbCategoryItems.forEach { item ->
                        val active = sbEnabled && item.id in sbCategories
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(NothingColors.SurfaceElevated.copy(alpha = if (sbEnabled) 1f else 0.45f))
                                .border(
                                    1.dp,
                                    if (active) item.dotColor.copy(alpha = 0.55f) else NothingColors.Border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = sbEnabled) { AppSettings.toggleSbCategory(item.id) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(item.dotColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.title,
                                        color = NothingColors.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = item.desc,
                                        color = NothingColors.TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Switch(
                                checked = item.id in sbCategories,
                                enabled = sbEnabled,
                                onCheckedChange = { AppSettings.toggleSbCategory(item.id) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = NothingColors.Red,
                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                    uncheckedTrackColor = NothingColors.Surface,
                                    uncheckedBorderColor = NothingColors.Border
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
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
                            .clickable { AppSettings.resetSponsorBlockSettings() }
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
