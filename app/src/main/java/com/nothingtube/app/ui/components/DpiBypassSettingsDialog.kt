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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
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

@Composable
fun DeveloperModeDialog(
    appVersion: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var unlocked by remember { mutableStateOf(false) }
    var passInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var failCount by remember { mutableStateOf(0) }
    var lockSeconds by remember { mutableStateOf(0) }

    val devOverlay by com.nothingtube.app.data.DevModeManager.devOverlayEnabled.collectAsState()
    val forceWeb by com.nothingtube.app.data.DevModeManager.forceWebPlayer.collectAsState()
    val stats by com.nothingtube.app.data.UsageStatsManager.stats.collectAsState()
    val maxHz by com.nothingtube.app.data.DisplayRefreshManager.maxSupportedHz.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val effDpi by NothingDpiProxy.effectiveMode.collectAsState()
    val vpnNow by NothingDpiProxy.isVpnActive.collectAsState()

    var diagRunning by remember { mutableStateOf(false) }
    var diagLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var logs by remember { mutableStateOf<List<String>>(emptyList()) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var showPassChange by remember { mutableStateOf(false) }
    var newPassInput by remember { mutableStateOf("") }
    var confirmResetStats by remember { mutableStateOf(false) }
    var confirmCrashTest by remember { mutableStateOf(false) }

    LaunchedEffect(lockSeconds) {
        if (lockSeconds > 0) {
            kotlinx.coroutines.delay(1000L)
            lockSeconds -= 1
        }
    }
    LaunchedEffect(unlocked) {
        if (unlocked) {
            com.nothingtube.app.data.UsageStatsManager.flushActiveSession()
            logs = com.nothingtube.app.data.NetworkClient.getLogs()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, if (unlocked) NothingColors.Red.copy(alpha = 0.7f) else NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .staggeredEntrance(true, 0, 26f, 320)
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
                            imageVector = if (unlocked) Icons.Rounded.Build else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = NothingColors.Red,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (unlocked) "DEV MODE // NOTHINGTUBE" else "DEV // ВВЕДИ ПАРОЛЬ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = if (unlocked) {
                                    "v$appVersion • Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})"
                                } else {
                                    "Скрытая панель разработчика"
                                },
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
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

                if (!unlocked) {
                    androidx.compose.material3.OutlinedTextField(
                        value = passInput,
                        onValueChange = {
                            passInput = it
                            authError = null
                        },
                        placeholder = {
                            Text(
                                text = "Пароль (по умолчанию 2026)",
                                color = NothingColors.TextMuted,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        enabled = lockSeconds == 0,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NothingColors.SurfaceElevated,
                            unfocusedContainerColor = NothingColors.SurfaceElevated,
                            focusedBorderColor = NothingColors.Red,
                            unfocusedBorderColor = NothingColors.Border,
                            focusedTextColor = NothingColors.White,
                            unfocusedTextColor = NothingColors.White,
                            cursorColor = NothingColors.Red
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (lockSeconds > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Слишком много попыток. Подожди $lockSeconds сек...",
                            color = NothingColors.Red,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    } else if (authError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = authError ?: "",
                            color = NothingColors.Red,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(if (lockSeconds == 0) NothingColors.Red else NothingColors.SurfaceElevated)
                            .clickable(enabled = lockSeconds == 0) {
                                if (com.nothingtube.app.data.DevModeManager.verifyPassword(passInput)) {
                                    com.nothingtube.app.data.NothingHaptics.confirm()
                                    unlocked = true
                                    passInput = ""
                                    authError = null
                                    failCount = 0
                                } else {
                                    com.nothingtube.app.data.NothingHaptics.tap()
                                    failCount += 1
                                    passInput = ""
                                    if (failCount >= 5) {
                                        failCount = 0
                                        lockSeconds = 15
                                        authError = null
                                    } else {
                                        authError = "Неверный пароль (попытка $failCount/5)"
                                    }
                                }
                            }
                            .padding(vertical = 11.dp)
                    ) {
                        Text(
                            text = "РАЗБЛОКИРОВАТЬ",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                } else {
                    val netStatus = when {
                        vpnNow -> "VPN активен"
                        effDpi != "off" -> "DPI: ${AppSettings.dpiModeLabel(effDpi)} (:${NothingDpiProxy.localPort})"
                        else -> "Прямое соединение"
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "ТЕЛЕМЕТРИЯ",
                            color = NothingColors.Red,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "Экран: макс ${maxHz} Гц • цель ${AppSettings.fpsLabel(targetFps)}",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "Сеть: $netStatus • Google: ${if (com.nothingtube.app.data.YouTubeAuthManager.isLoggedIn()) "OK" else "НЕТ"}",
                            color = NothingColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "В клиенте: ${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.totalAppSec)} • Сэкономлено: ${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.sponsorSavedSec)}",
                            color = Color(0xFF30D158),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Dev-оверлей в шапке", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("Бейдж версии, сети и FPS сверху", color = NothingColors.TextSecondary, fontSize = 10.sp)
                        }
                        Switch(
                            checked = devOverlay,
                            onCheckedChange = {
                                com.nothingtube.app.data.NothingHaptics.tick()
                                com.nothingtube.app.data.DevModeManager.setDevOverlayEnabled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NothingColors.Red,
                                uncheckedThumbColor = NothingColors.TextSecondary,
                                uncheckedTrackColor = NothingColors.Surface,
                                uncheckedBorderColor = NothingColors.Border
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Принудительный WebView-плеер", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("Запускать видео сразу через WebView", color = NothingColors.TextSecondary, fontSize = 10.sp)
                        }
                        Switch(
                            checked = forceWeb,
                            onCheckedChange = {
                                com.nothingtube.app.data.NothingHaptics.tick()
                                com.nothingtube.app.data.DevModeManager.setForceWebPlayer(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NothingColors.Red,
                                uncheckedThumbColor = NothingColors.TextSecondary,
                                uncheckedTrackColor = NothingColors.Surface,
                                uncheckedBorderColor = NothingColors.Border
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                .clickable(enabled = !diagRunning) {
                                    diagRunning = true
                                    scope.launch {
                                        diagLines = com.nothingtube.app.data.NetworkClient.runDiagnostics()
                                        logs = com.nothingtube.app.data.NetworkClient.getLogs()
                                        diagRunning = false
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = if (diagRunning) "ПРОВЕРКА..." else "ТЕСТ СЕТИ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                .clickable {
                                    com.nothingtube.app.data.SponsorBlockApi.clearCache()
                                    com.nothingtube.app.data.YouTubeRepository.resetDirectFailureHint()
                                    com.nothingtube.app.data.AppUpdater.cleanupOldApks(context)
                                    com.nothingtube.app.data.NothingHaptics.confirm()
                                    statusNote = "Кэш SponsorBlock, потоков и APK очищен"
                                    logs = com.nothingtube.app.data.NetworkClient.getLogs()
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = "СБРОС КЭША",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }

                    if (diagLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .padding(10.dp)
                        ) {
                            diagLines.forEach { line ->
                                Text(
                                    text = line,
                                    color = if (line.contains("ОШИБКА")) NothingColors.Red else Color(0xFF30D158),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                            .clickable { showPassChange = !showPassChange }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "СМЕНИТЬ ПАРОЛЬ DEV-РЕЖИМА",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = if (showPassChange) "СКРЫТЬ" else "ИЗМЕНИТЬ",
                            color = NothingColors.Red,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                    if (showPassChange) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.OutlinedTextField(
                                value = newPassInput,
                                onValueChange = { newPassInput = it },
                                placeholder = { Text("От 4 символов", color = NothingColors.TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp),
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NothingColors.SurfaceElevated,
                                    unfocusedContainerColor = NothingColors.SurfaceElevated,
                                    focusedBorderColor = NothingColors.Red,
                                    unfocusedBorderColor = NothingColors.Border,
                                    focusedTextColor = NothingColors.White,
                                    unfocusedTextColor = NothingColors.White,
                                    cursorColor = NothingColors.Red
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NothingColors.Red)
                                    .clickable {
                                        if (com.nothingtube.app.data.DevModeManager.changePassword(newPassInput)) {
                                            newPassInput = ""
                                            showPassChange = false
                                            statusNote = "Новый пароль сохранён"
                                            com.nothingtube.app.data.NothingHaptics.confirm()
                                        } else {
                                            statusNote = "Минимум 4 символа"
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                Text("OK", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, if (confirmResetStats) NothingColors.Red else NothingColors.Border, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (!confirmResetStats) {
                                        confirmResetStats = true
                                        statusNote = "Нажми ещё раз для сброса статистики"
                                    } else {
                                        confirmResetStats = false
                                        com.nothingtube.app.data.UsageStatsManager.resetStats()
                                        statusNote = "Статистика сброшена"
                                    }
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = if (confirmResetStats) "ПОДТВЕРДИТЬ?" else "СБРОС СТАТ.",
                                color = if (confirmResetStats) NothingColors.Red else NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, if (confirmCrashTest) NothingColors.Red else NothingColors.Border, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (!confirmCrashTest) {
                                        confirmCrashTest = true
                                        statusNote = "Нажми ещё раз для теста краша"
                                    } else {
                                        throw RuntimeException("DevMode manual test crash")
                                    }
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = if (confirmCrashTest) "УРОНИТЬ APP?" else "ТЕСТ КРАША",
                                color = if (confirmCrashTest) NothingColors.Red else NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }

                    if (statusNote != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusNote ?: "",
                            color = Color(0xFF30D158),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ПОСЛЕДНИЕ ЛОГИ (${logs.size})",
                            color = NothingColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                        Text(
                            text = "КОПИРОВАТЬ",
                            color = NothingColors.Red,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            modifier = Modifier.clickable {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(logs.joinToString("\n")))
                                statusNote = "Логи скопированы в буфер"
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                            .padding(9.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Text("Записей пока нет", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                        } else {
                            logs.take(10).forEach { l ->
                                Text(
                                    text = l,
                                    color = if (l.contains("ERR") || l.contains("ОШИБКА")) NothingColors.Red else NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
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
                            text = "ЗАКРЫТЬ",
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
