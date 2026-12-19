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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.launch

private data class DpiModeOption(
    val id: String,
    val title: String,
    val subtitle: String
)

private val dpiOptions = listOf(
    DpiModeOption(
        "off",
        "Выкл (всегда напрямую)",
        "Обход отключён даже без VPN"
    ),
    DpiModeOption(
        "tls_split",
        "Встроенный DPI • TLS Split (Быстрый)",
        "Оптимальный режим: высокая скорость видео HD/4K без VPN"
    ),
    DpiModeOption(
        "tls_multi",
        "Агрессивный DPI • Multi-Record",
        "Дробит ClientHello на 4 TLS-записи — для строгого DPI"
    ),
    DpiModeOption(
        "external_byedpi",
        "Мост к ByeDPI (127.0.0.1:1080)",
        "Подключение к внешнему ByeDPI в режиме Proxy"
    )
)

@Composable
fun DpiBypassSettingsDialog(onDismiss: () -> Unit) {
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val autoVpn by AppSettings.dpiAutoVpn.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val effMode by NothingDpiProxy.effectiveMode.collectAsState()
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        NothingDpiProxy.refreshNetworkState()
    }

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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (vpnActive || effMode != "off") Color(0xFF30D158) else NothingColors.Red,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "СЕТЬ И ОБХОД DPI",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = NothingDpiProxy.statusSummary(dpiMode),
                                color = if (vpnActive || effMode != "off") Color(0xFF30D158) else NothingColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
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
                        .border(
                            1.dp,
                            if (autoVpn) Color(0xFF30D158).copy(alpha = 0.55f) else NothingColors.Border,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Автоопределение VPN",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (vpnActive) {
                                "Сейчас VPN включён — DPI автоматически выключен"
                            } else {
                                "Сейчас без VPN — DPI включается сам"
                            },
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = autoVpn,
                        onCheckedChange = { AppSettings.setDpiAutoVpn(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF30D158),
                            uncheckedThumbColor = NothingColors.TextSecondary,
                            uncheckedTrackColor = NothingColors.Surface,
                            uncheckedBorderColor = NothingColors.Border
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dpiOptions.forEach { opt ->
                        val selected = dpiMode == opt.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) NothingColors.Red.copy(alpha = 0.14f) else NothingColors.SurfaceElevated)
                                .border(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) NothingColors.Red else NothingColors.Border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    AppSettings.setDpiBypassMode(opt.id)
                                    testResult = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) NothingColors.Red else NothingColors.Border)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = opt.title,
                                    color = NothingColors.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = opt.subtitle,
                                    color = NothingColors.TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                        .clickable(enabled = !testing) {
                            testing = true
                            testResult = null
                            scope.launch {
                                testResult = NothingDpiProxy.testYouTubeConnection()
                                testing = false
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "ПРОВЕРКА ДОСТУПА К YOUTUBE",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = testResult ?: "Нажми, чтобы проверить пинг и режим",
                            color = when {
                                testResult?.startsWith("YouTube доступен") == true -> Color(0xFF30D158)
                                testResult != null -> NothingColors.Red
                                else -> NothingColors.TextSecondary
                            },
                            fontSize = 11.sp
                        )
                    }
                    if (testing) {
                        CircularProgressIndicator(
                            color = NothingColors.Red,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NothingColors.Red)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "ТЕСТ",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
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
