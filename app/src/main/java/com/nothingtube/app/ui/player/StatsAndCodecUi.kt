package com.nothingtube.app.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.CodecSupportInfo
import com.nothingtube.app.data.DeviceCodecProbe
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.StatsForNerdsSnapshot
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun StatsForNerdsOverlay(
    stats: StatsForNerdsSnapshot,
    onOpenCodecTest: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(2.5.dp),
        modifier = modifier
            .widthIn(min = 210.dp, max = 290.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD80A0A0F))
            .border(0.85.dp, Color(0x40FFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "STATS FOR NERDS",
                color = Color(0xFF30D158),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "КОДЕКИ",
                    color = Color(0xFF64D2FF),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    modifier = Modifier.clickable {
                        NothingHaptics.tick()
                        onOpenCodecTest()
                    }
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Копировать",
                    tint = if (copied) Color(0xFF30D158) else Color(0xCCFFFFFF),
                    modifier = Modifier.size(13.dp).clickable {
                        val txt = buildString {
                            appendLine("Video ID: ${stats.videoId}")
                            appendLine("Engine: ${stats.engineLabel} | ${stats.streamSource}")
                            appendLine("Video: ${stats.videoResFps} | ${stats.videoCodec}")
                            appendLine("Audio: ${stats.audioCodec}")
                            appendLine("Bandwidth: ${stats.bandwidthMbps} | Buffer: ${stats.bufferHealthSec}")
                            appendLine("Dropped: ${stats.droppedFrames} | Net: ${stats.netTransport}")
                        }
                        clipboard.setText(AnnotatedString(txt))
                        copied = true
                        NothingHaptics.confirm()
                    }
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Закрыть",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp).clickable(onClick = onClose)
                )
            }
        }
        StatMonoLine("ID", "${stats.videoId} • ${stats.engineLabel}")
        StatMonoLine("Источник", stats.streamSource)
        StatMonoLine("Видео", stats.videoResFps)
        StatMonoLine("Кодек V", stats.videoCodec)
        StatMonoLine("Кодек A", stats.audioCodec)
        StatMonoLine("Сеть/Буфер", "${stats.bandwidthMbps} • буфер ${stats.bufferHealthSec}")
        StatMonoLine("Пропуски", "${stats.droppedFrames} кадр. • ${stats.netTransport}")
    }
}

@Composable
private fun StatMonoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            color = Color(0x99FFFFFF),
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DeviceCodecTestDialog(onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.82f).coerceIn(360f, 740f).dp
    var codecs by remember { mutableStateOf<List<CodecSupportInfo>>(emptyList()) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        codecs = withContext(Dispatchers.IO) { DeviceCodecProbe.probe() }
    }

    val hwAv1 = codecs.firstOrNull { it.mimeType == "video/av01" }?.hasHardware == true
    val hwVp9 = codecs.firstOrNull { it.mimeType == "video/x-vnd.on2.vp9" }?.hasHardware == true
    val summaryVerdict = when {
        hwAv1 -> "Аппаратный AV1 + VP9: смартфон потянет 4K 60fps HDR без перегрева"
        hwVp9 -> "Аппаратный VP9: 2K/4K 60fps работает плавно (AV1 декодируется CPU)"
        else -> "Рекомендуется H.264 до 1080p для минимального расхода батареи"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x8A000000))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xF5111118),
                border = BorderStroke(1.dp, Brush.verticalGradient(listOf(Color(0xFF30D158).copy(alpha = 0.6f), NothingColors.Border))),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .heightIn(max = maxH)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color(0xFF30D158), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Тест кодеков устройства", color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(NothingColors.SurfaceElevated).clickable(onClick = onDismiss)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NothingColors.White, modifier = Modifier.size(17.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x1E30D158))
                            .border(0.8.dp, Color(0x6630D158), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(summaryVerdict, color = NothingColors.White, fontSize = 12.sp, lineHeight = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        codecs.forEach { c ->
                            val badgeColor = when {
                                c.hasHardware -> Color(0xFF30D158)
                                c.hasSoftware -> Color(0xFFFFB300)
                                else -> Color(0xFFFF3B30)
                            }
                            val badgeText = when {
                                c.hasHardware -> "HW АППАРАТ."
                                c.hasSoftware -> "SW ПРОГР."
                                else -> "НЕТ"
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(0.8.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                    .padding(11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(c.title, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (c.hasHdr) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color(0x2864D2FF))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("HDR", color = Color(0xFF64D2FF), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(badgeColor.copy(alpha = 0.22f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(badgeText, color = badgeColor, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                                        }
                                    }
                                }
                                val meta = if (c.isVideo) {
                                    "Макс: ${c.maxResolution}${if (c.maxFps > 0) " • до ${c.maxFps} fps" else ""}"
                                } else {
                                    c.maxResolution
                                }
                                Text(meta, color = NothingColors.TextSecondary, fontSize = 11.5.sp)
                                Text(
                                    text = c.primaryDecoder,
                                    color = NothingColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .border(0.8.dp, NothingColors.Border, CircleShape)
                                .clickable {
                                    clipboard.setText(AnnotatedString(DeviceCodecProbe.buildSummaryReport(codecs)))
                                    copied = true
                                    NothingHaptics.confirm()
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = if (copied) "СКОПИРОВАНО" else "КОПИРОВАТЬ",
                                color = if (copied) Color(0xFF30D158) else NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(Color(0xFF30D158))
                                .clickable(onClick = onDismiss)
                                .padding(vertical = 10.dp)
                        ) {
                            Text("ГОТОВО", color = Color.Black, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
