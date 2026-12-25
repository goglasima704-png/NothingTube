package com.nothingtube.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.horizontalScroll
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
import com.nothingtube.app.data.NativeByeDpiEngine
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.launch

@Composable
fun DpiBypassSettingsDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val autopilotOn = dpiMode != "off"
    val wifiPresetId by AppSettings.nativeDpiPresetWifi.collectAsState()
    val mobilePresetId by AppSettings.nativeDpiPresetMobile.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val netType by NothingDpiProxy.networkType.collectAsState()
    val effMode by NothingDpiProxy.effectiveMode.collectAsState()
    val isHealing by NativeByeDpiEngine.isHealing.collectAsState()
    val healStatus by NativeByeDpiEngine.healStatusText.collectAsState()
    val activeTitle by NativeByeDpiEngine.activePresetTitle.collectAsState()
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var showManualPresets by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        NothingDpiProxy.refreshNetworkState()
    }

    val dpiMaxH = (LocalConfiguration.current.screenHeightDp * 0.84f).coerceIn(360f, 760f).dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = dpiMaxH)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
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
                                text = "АВТОПИЛОТ СЕТИ",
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
                            if (autopilotOn) Color(0xFF30D158).copy(alpha = 0.55f) else NothingColors.Border,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Авто-обход без VPN",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (vpnActive) {
                                "Внешний VPN активен — автопилот на паузе и не мешает VPN"
                            } else {
                                "Сам подбирает профиль отдельно для Wi-Fi и 4G/5G и чинит связь на лету"
                            },
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Switch(
                        checked = autopilotOn,
                        onCheckedChange = {
                            AppSettings.setDpiBypassMode(if (it) "native_byedpi" else "off")
                            testResult = null
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF30D158),
                            uncheckedThumbColor = NothingColors.TextSecondary,
                            uncheckedTrackColor = NothingColors.Surface,
                            uncheckedBorderColor = NothingColors.Border
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    val currentNetLabel = if (vpnActive) "VPN" else NothingDpiProxy.networkLabel(netType)
                    val wifiName = NativeByeDpiEngine.findPreset(wifiPresetId).title
                    val mobileName = NativeByeDpiEngine.findPreset(mobilePresetId).title
                    Text(
                        text = "АКТИВНЫЕ ПРОФИЛИ • СЕЙЧАС: $currentNetLabel",
                        color = NothingColors.Red,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Wi-Fi: $wifiName • 4G/5G: $mobileName",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                    Text(
                        text = when {
                            isHealing -> healStatus ?: "Фоновый подбор лучшей стратегии..."
                            vpnActive -> "Трафик идёт напрямую через твой VPN"
                            autopilotOn -> "Работает: $activeTitle (горячая замена без обрыва видео)"
                            else -> "Обход выключен — прямое подключение"
                        },
                        color = if (isHealing) Color(0xFFFFB300) else NothingColors.TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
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
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "СОСТОЯНИЕ СВЯЗИ",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        val tr = if (isHealing) healStatus else testResult
                        Text(
                            text = tr ?: "Всё переключается само при смене сети",
                            color = when {
                                isHealing -> Color(0xFFFFB300)
                                tr == null -> NothingColors.TextSecondary
                                tr.startsWith("YouTube") && tr.contains("Видео OK") -> Color(0xFF30D158)
                                tr.startsWith("YouTube") -> Color(0xFFFFB300)
                                else -> NothingColors.Red
                            },
                            fontSize = 11.sp
                        )
                    }
                    if (testing || isHealing) {
                        CircularProgressIndicator(
                            color = NothingColors.Red,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (autopilotOn && !vpnActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(NothingColors.Surface)
                                        .border(1.dp, NothingColors.Border, CircleShape)
                                        .clickable {
                                            testResult = null
                                            scope.launch {
                                                val res = NativeByeDpiEngine.autoPickBestPreset(
                                                    context = context,
                                                    netType = netType,
                                                    excludePresetId = NativeByeDpiEngine.activePresetId
                                                )
                                                testResult = res.summary
                                            }
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "ОБНОВИТЬ",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NothingColors.Red)
                                    .clickable {
                                        testing = true
                                        testResult = null
                                        scope.launch {
                                            testResult = NothingDpiProxy.testYouTubeConnection()
                                            testing = false
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "ТЕСТ",
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }

                if (autopilotOn && !vpnActive) {
                    val currentPresetId = if (netType == "mobile") mobilePresetId else wifiPresetId
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .clickable { showManualPresets = !showManualPresets }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "СТРАТЕГИЯ ВРУЧНУЮ (${NothingDpiProxy.networkLabel(netType)})",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp
                            )
                            Text(
                                text = "Если автопилот тормозит — выбери профиль вручную",
                                color = NothingColors.TextSecondary,
                                fontSize = 10.5.sp
                            )
                        }
                        Text(
                            text = if (showManualPresets) "СКРЫТЬ" else "ВЫБРАТЬ",
                            color = Color(0xFF30D158),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                    if (showManualPresets) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            NativeByeDpiEngine.presets.forEach { preset ->
                                val isSel = preset.id == currentPresetId
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) Color(0x2230D158) else NothingColors.SurfaceElevated)
                                        .border(1.dp, if (isSel) Color(0xFF30D158) else NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            com.nothingtube.app.data.NothingHaptics.tick()
                                            AppSettings.setPresetForNetwork(netType, preset.id, triggerRestart = true)
                                            testResult = "Применено: ${preset.title} — нажми ТЕСТ"
                                        }
                                        .padding(horizontal = 11.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = preset.title,
                                            color = if (isSel) Color(0xFF30D158) else NothingColors.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                        if (isSel) {
                                            Text(
                                                text = "АКТИВНА",
                                                color = Color(0xFF30D158),
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 8.5.sp
                                            )
                                        }
                                    }
                                    Text(
                                        text = preset.desc,
                                        color = NothingColors.TextSecondary,
                                        fontSize = 10.sp,
                                        lineHeight = 13.5.sp
                                    )
                                }
                            }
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
}

private fun readableDevAccent(accent: Color, isLight: Boolean): Color {
    val lum = accent.luminance()
    return when {
        !isLight && lum < 0.22f -> lerp(accent, Color.White, 0.62f)
        isLight && lum > 0.78f -> lerp(accent, Color(0xFF1A1A22), 0.55f)
        else -> accent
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
                                text = "Введите пароль",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, CircleShape)
                                .clickable {
                                    com.nothingtube.app.data.DevModeManager.lockSession()
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = "ВЫЙТИ",
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.6f)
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
}

@Composable
fun DevLiveOverlayBadge(
    appVersion: String,
    targetFps: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var liveFps by remember { mutableStateOf(0) }
    var ramMb by remember { mutableStateOf(0) }
    val effDpi by NothingDpiProxy.effectiveMode.collectAsState()
    val vpnNow by NothingDpiProxy.isVpnActive.collectAsState()

    LaunchedEffect(Unit) {
        var frames = 0
        var windowStartNs = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { frameNs ->
                if (windowStartNs == 0L) windowStartNs = frameNs
                frames++
                val elapsedNs = frameNs - windowStartNs
                if (elapsedNs >= 500_000_000L) {
                    liveFps = ((frames * 1_000_000_000L) / elapsedNs).toInt().coerceIn(1, 240)
                    val rt = Runtime.getRuntime()
                    ramMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt()
                    frames = 0
                    windowStartNs = frameNs
                }
            }
        }
    }

    val netTag = when {
        vpnNow -> "VPN"
        effDpi != "off" -> effDpi.uppercase()
        else -> "DIRECT"
    }
    val fpsColor = when {
        liveFps >= 55 -> Color(0xFF30D158)
        liveFps >= 35 -> Color(0xFFFFB300)
        liveFps > 0 -> NothingColors.Red
        else -> NothingColors.TextSecondary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xD90A0A0D))
            .border(1.dp, NothingColors.Red.copy(alpha = 0.85f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = if (liveFps > 0) "$liveFps FPS" else "${AppSettings.fpsLabel(targetFps)}",
            color = fpsColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp
        )
        Text(
            text = "• ${ramMb}MB • $netTag • v$appVersion",
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun DevConsoleDialog(
    appVersion: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val unlocked by com.nothingtube.app.data.DevModeManager.isUnlocked.collectAsState()
    val betaChannel by com.nothingtube.app.data.DevModeManager.betaChannelEnabled.collectAsState()
    val cloudPinStatus by com.nothingtube.app.data.DevModeManager.cloudPinStatus.collectAsState()
    val bugReports by com.nothingtube.app.data.CrashBugTracker.reports.collectAsState()
    var passInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var failCount by remember { mutableStateOf(0) }
    var lockSeconds by remember { mutableStateOf(0) }
    var activeTab by remember { mutableStateOf("sys") }
    var logFilter by remember { mutableStateOf("all") }
    var showBugTracker by remember { mutableStateOf(false) }
    var savingCloudPass by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        com.nothingtube.app.data.DevModeManager.syncCloudPasswordAsync()
    }

    val devOverlay by com.nothingtube.app.data.DevModeManager.devOverlayEnabled.collectAsState()
    val forceWeb by com.nothingtube.app.data.DevModeManager.forceWebPlayer.collectAsState()
    val turboScroll by com.nothingtube.app.data.DevModeManager.turboScrollEnabled.collectAsState()
    val skipProbe by com.nothingtube.app.data.DevModeManager.skipStreamProbe.collectAsState()
    val stats by com.nothingtube.app.data.UsageStatsManager.stats.collectAsState()
    val maxHz by com.nothingtube.app.data.DisplayRefreshManager.maxSupportedHz.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val effDpi by NothingDpiProxy.effectiveMode.collectAsState()
    val vpnNow by NothingDpiProxy.isVpnActive.collectAsState()
    val updaterState by com.nothingtube.app.data.AppUpdater.state.collectAsState()

    var diagRunning by remember { mutableStateOf(false) }
    var diagLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var logs by remember { mutableStateOf<List<String>>(emptyList()) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var showPassChange by remember { mutableStateOf(false) }
    var newPassInput by remember { mutableStateOf("") }
    var confirmResetStats by remember { mutableStateOf(false) }
    var confirmCrashTest by remember { mutableStateOf(false) }
    var thumbCacheBytes by remember { mutableStateOf(0L) }
    var apkCacheBytes by remember { mutableStateOf(0L) }
    var memTick by remember { mutableStateOf(0) }
    var audienceStats by remember { mutableStateOf<com.nothingtube.app.data.ClientAudienceStats?>(null) }
    var audienceLoading by remember { mutableStateOf(false) }
    var audienceError by remember { mutableStateOf<String?>(null) }

    fun fmtMb(bytes: Long): String = String.format(java.util.Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))

    fun refreshMetrics() {
        com.nothingtube.app.data.UsageStatsManager.flushActiveSession()
        logs = com.nothingtube.app.data.NetworkClient.getLogs()
        thumbCacheBytes = NothingImageLoader.getDiskCacheSizeBytes(context)
        apkCacheBytes = try {
            val d = java.io.File(context.cacheDir, "updates")
            if (!d.exists()) 0L else d.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        } catch (_: Throwable) { 0L }
        memTick++
    }

    LaunchedEffect(lockSeconds) {
        if (lockSeconds > 0) {
            kotlinx.coroutines.delay(1000L)
            lockSeconds -= 1
        }
    }
    fun loadAudience() {
        if (audienceLoading) return
        audienceLoading = true
        audienceError = null
        scope.launch {
            val res = com.nothingtube.app.data.AppUpdater.fetchAudienceStats()
            res.onSuccess { audienceStats = it }
                .onFailure { audienceError = it.message ?: it.javaClass.simpleName }
            audienceLoading = false
        }
    }

    LaunchedEffect(unlocked, activeTab) {
        if (unlocked) {
            refreshMetrics()
            if (activeTab == "users" && audienceStats == null && !audienceLoading) {
                loadAudience()
            }
        }
    }

    val devMaxH = (LocalConfiguration.current.screenHeightDp * 0.82f).coerceIn(380f, 760f).dp
    val devAccent = readableDevAccent(NothingColors.Red, NothingColors.isLightTheme)
    val devBtnText = if (NothingColors.Red.luminance() > 0.62f) Color.Black else Color.White
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, if (unlocked) devAccent.copy(alpha = 0.65f) else NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = devMaxH)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .staggeredEntrance(true, 0, 24f, 300)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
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
                                text = if (unlocked) "DEV CONSOLE // v$appVersion" else "DEV // ВВЕДИ ПАРОЛЬ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = if (unlocked) {
                                    "Канал: ${if (betaChannel) "BETA" else "STABLE"} • Android ${android.os.Build.VERSION.RELEASE} • ${maxHz} Гц"
                                } else {
                                    "Скрытая консоль разработчика"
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

                Spacer(modifier = Modifier.height(12.dp))

                if (!unlocked) {
                    androidx.compose.material3.OutlinedTextField(
                        value = passInput,
                        onValueChange = {
                            passInput = it
                            authError = null
                        },
                        placeholder = {
                            Text(
                                text = "Введите пароль",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("sys" to "СИСТ.", "users" to "ЮЗЕРЫ", "net" to "СЕТЬ", "logs" to "ЛОГИ").forEach { (id, lbl) ->
                            val sel = activeTab == id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (sel) NothingColors.Red else NothingColors.SurfaceElevated)
                                    .border(1.dp, if (sel) NothingColors.Red else NothingColors.Border, CircleShape)
                                    .clickable {
                                        com.nothingtube.app.data.NothingHaptics.tick()
                                        activeTab = id
                                    }
                                    .padding(vertical = 7.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (sel) Color.White else NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                    when (activeTab) {
                        "sys" -> {
                            val rt = remember(memTick) { Runtime.getRuntime() }
                            val heapUsed = remember(memTick) { rt.totalMemory() - rt.freeMemory() }
                            val heapMax = remember(memTick) { rt.maxMemory() }
                            val nativeUsed = remember(memTick) { android.os.Debug.getNativeHeapAllocatedSize() }
                            val threads = remember(memTick) { Thread.activeCount() }
                            val poolStats = remember(memTick) { com.nothingtube.app.data.NetworkClient.getPoolStats() }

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
                                    text = "ПРОИЗВОДИТЕЛЬНОСТЬ И ПОТОКИ",
                                    color = NothingColors.Red,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Heap: ${fmtMb(heapUsed)} / ${fmtMb(heapMax)} • Native: ${fmtMb(nativeUsed)}",
                                    color = NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Потоков: $threads • OkHttp пул: ${poolStats.first} (idle ${poolStats.second})",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Плеер: ${com.nothingtube.app.data.YouTubeRepository.lastStreamSource} (${com.nothingtube.app.data.YouTubeRepository.lastStreamLoadMs} мс)",
                                    color = Color(0xFF30D158),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                                val wvVer = remember {
                                    try {
                                        androidx.webkit.WebViewCompat.getCurrentWebViewPackage(context)?.versionName ?: "неизвестно"
                                    } catch (_: Throwable) {
                                        "неизвестно"
                                    }
                                }
                                Text(
                                    text = "Устройство: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} • WebView $wvVer",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = "В клиенте: ${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.totalAppSec)} • Экономия: ${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.sponsorSavedSec)}",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DevToggleCard(
                                    title = "Бета-тест обновлений (микрообновления)",
                                    subtitle = if (betaChannel) "Канал BETA: приходят все тестовые сборки и фиксы" else "Канал STABLE: только крупные релизы (как у всех)",
                                    checked = betaChannel,
                                    onCheckedChange = {
                                        com.nothingtube.app.data.DevModeManager.setBetaChannelEnabled(it)
                                        com.nothingtube.app.data.AppUpdater.clearSkippedRelease(context)
                                        statusNote = if (it) "Включён BETA-канал • проверяю сборки..." else "Переключено на STABLE-канал"
                                        if (it) com.nothingtube.app.data.AppUpdater.checkForUpdates(context, manual = true)
                                    }
                                )
                                DevToggleCard(
                                    title = "Dev-оверлей (FPS / RAM / Сеть)",
                                    subtitle = "Живой счётчик кадров и памяти сверху экрана",
                                    checked = devOverlay,
                                    onCheckedChange = { com.nothingtube.app.data.DevModeManager.setDevOverlayEnabled(it) }
                                )
                                DevToggleCard(
                                    title = "Турбо-прокрутка (Lite GPU)",
                                    subtitle = "Отключает сетку точек и кроссфейды обложек для макс. FPS",
                                    checked = turboScroll,
                                    onCheckedChange = { com.nothingtube.app.data.DevModeManager.setTurboScrollEnabled(it) }
                                )
                                DevToggleCard(
                                    title = "Быстрый старт без проверки потоков",
                                    subtitle = "Пропускает HTTP Range-пробу в InnerTube (быстрее на хорошем VPN)",
                                    checked = skipProbe,
                                    onCheckedChange = { com.nothingtube.app.data.DevModeManager.setSkipStreamProbe(it) }
                                )
                                DevToggleCard(
                                    title = "Принудительный WebView-плеер",
                                    subtitle = "Открывать видео сразу через WebView без ExoPlayer",
                                    checked = forceWeb,
                                    onCheckedChange = { com.nothingtube.app.data.DevModeManager.setForceWebPlayer(it) }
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
                                        .clickable {
                                            com.nothingtube.app.data.NothingHaptics.tap()
                                            com.nothingtube.app.data.AppUpdater.checkForUpdates(context, manual = true)
                                            statusNote = "Проверка обновлений на GitHub запущена"
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = if (updaterState.isChecking) "ПРОВЕРКА..." else "ПРОВЕРИТЬ OTA",
                                        color = NothingColors.White,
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable { showPassChange = !showPassChange }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = if (showPassChange) "СКРЫТЬ ПАРОЛЬ" else "СМЕНИТЬ ПАРОЛЬ",
                                        color = NothingColors.Red,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            com.nothingtube.app.data.NothingHaptics.tick()
                                            showBugTracker = true
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "БАГ-ТРЕКЕР (${bugReports.size})",
                                        color = if (bugReports.isNotEmpty()) Color(0xFFFFB300) else NothingColors.White,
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            com.nothingtube.app.data.NothingHaptics.tick()
                                            com.nothingtube.app.data.AppUpdater.clearSkippedRelease(context)
                                            com.nothingtube.app.data.AppUpdater.checkForUpdates(context, manual = true)
                                            statusNote = "Пропуск OTA сброшен • проверяю релизы"
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "СБРОС ПРОПУСКА",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(AppSettings.exportToJson(true)))
                                            com.nothingtube.app.data.NothingHaptics.confirm()
                                            statusNote = "JSON-бэкап настроек скопирован в буфер"
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "БЭКАП В БУФЕР",
                                        color = NothingColors.White,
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            NothingDpiProxy.applyMode(AppSettings.dpiBypassMode.value)
                                            com.nothingtube.app.data.NothingHaptics.confirm()
                                            statusNote = "DPI-прокси перезапущен"
                                            refreshMetrics()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "РЕСТАРТ DPI",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            val report = buildDevDiagnosticReport(context, appVersion, audienceStats)
                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(report))
                                            com.nothingtube.app.data.NothingHaptics.confirm()
                                            statusNote = "Полный отчёт скопирован в буфер"
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "КОПИРОВАТЬ ОТЧЁТ",
                                        color = Color(0xFF30D158),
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            try {
                                                val report = buildDevDiagnosticReport(context, appVersion, audienceStats)
                                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "NothingTube v$appVersion Report")
                                                    putExtra(android.content.Intent.EXTRA_TEXT, report)
                                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Отправить отчёт"))
                                            } catch (_: Throwable) {
                                                statusNote = "Не удалось открыть меню отправки"
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "ПОДЕЛИТЬСЯ",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }

                            if (showPassChange) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Глобальный пароль ($cloudPinStatus) — применится у всех сразу",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 10.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    androidx.compose.material3.OutlinedTextField(
                                        value = newPassInput,
                                        onValueChange = { newPassInput = it },
                                        placeholder = { Text("Новый глобальный пароль (от 4)", color = NothingColors.TextMuted, fontSize = 11.5.sp) },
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
                                            .clickable(enabled = !savingCloudPass) {
                                                savingCloudPass = true
                                                scope.launch {
                                                    val res = com.nothingtube.app.data.DevModeManager.changePasswordGlobal(newPassInput)
                                                    res.onSuccess { msg ->
                                                        newPassInput = ""
                                                        showPassChange = false
                                                        statusNote = msg
                                                        com.nothingtube.app.data.NothingHaptics.confirm()
                                                    }.onFailure { err ->
                                                        statusNote = err.message ?: "Ошибка смены пароля"
                                                    }
                                                    savingCloudPass = false
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 14.dp)
                                    ) {
                                        Text(if (savingCloudPass) "..." else "OK", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        "users" -> {
                            DevAudienceTab(
                                stats = audienceStats,
                                isLoading = audienceLoading,
                                errorText = audienceError,
                                onRefresh = { loadAudience() }
                            )
                        }
                        "net" -> {
                            val netStats = remember(memTick) { com.nothingtube.app.data.NetworkClient.getNetStats() }
                            val cookieCount = remember(memTick) {
                                com.nothingtube.app.data.YouTubeAuthManager.getCookieString()
                                    ?.split(";")?.count { it.contains("=") } ?: 0
                            }
                            val netTransport = when {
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
                                    text = "СЕТЬ И СЕССИЯ",
                                    color = NothingColors.Red,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Транспорт: $netTransport",
                                    color = NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Запросов: ${netStats.first} • Ошибок: ${netStats.second} • Средн. пинг: ${netStats.third} мс",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Google: ${if (com.nothingtube.app.data.YouTubeAuthManager.isLoggedIn()) "АВТОРИЗОВАН ($cookieCount cookies)" else "НЕТ СЕССИИ"}",
                                    color = if (com.nothingtube.app.data.YouTubeAuthManager.isLoggedIn()) Color(0xFF30D158) else NothingColors.Red,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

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
                                    text = "ХРАНИЛИЩЕ И КЭШИ",
                                    color = NothingColors.Red,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Обложки (диск): ${fmtMb(thumbCacheBytes)} • APK-кэш: ${fmtMb(apkCacheBytes)}",
                                    color = NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Потоков в кэше: ${com.nothingtube.app.data.YouTubeRepository.getStreamCacheSize()} • DNS записей: ${NothingDpiProxy.getDnsCacheSize()}",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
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
                                                refreshMetrics()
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
                                        fontSize = 9.sp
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
                                            val ok = com.nothingtube.app.data.YouTubeAuthManager.syncFromCookieManager()
                                            statusNote = if (ok) "Cookies Google синхронизированы" else "Активных cookies входа не найдено"
                                            refreshMetrics()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "СИНК COOKIES",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            NothingImageLoader.clearAllCaches(context)
                                            com.nothingtube.app.data.NothingHaptics.confirm()
                                            statusNote = "Кэш обложек очищен"
                                            refreshMetrics()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "ЧИСТИТЬ ОБЛОЖКИ",
                                        color = NothingColors.White,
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
                                        .border(1.dp, NothingColors.Red.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            NothingImageLoader.clearAllCaches(context)
                                            com.nothingtube.app.data.SponsorBlockApi.clearCache()
                                            com.nothingtube.app.data.YouTubeRepository.clearStreamCache()
                                            NothingDpiProxy.clearDnsCache()
                                            com.nothingtube.app.data.AppUpdater.cleanupOldApks(context)
                                            com.nothingtube.app.data.NothingHaptics.confirm()
                                            statusNote = "Все кэши (обложки, потоки, DNS, SB, APK) очищены"
                                            refreshMetrics()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "СБРОС ВСЕХ КЭШЕЙ",
                                        color = NothingColors.Red,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            try {
                                                android.webkit.WebView(context).apply {
                                                    clearCache(true)
                                                    destroy()
                                                }
                                                com.nothingtube.app.data.NothingHaptics.confirm()
                                                statusNote = "Кэш WebView очищен (вход Google сохранён)"
                                            } catch (t: Throwable) {
                                                statusNote = "Ошибка WebView: ${t.javaClass.simpleName}"
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "КЭШ WEBVIEW",
                                        color = NothingColors.White,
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
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            System.gc()
                                            com.nothingtube.app.data.NothingHaptics.tick()
                                            refreshMetrics()
                                            statusNote = "Сборка мусора (GC) выполнена"
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "ВЫЗВАТЬ GC",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            DevStreamTesterCard(
                                onOpenVideo = { targetUrl ->
                                    val ok = com.nothingtube.app.data.IncomingLinkHandler.handleIntent(
                                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(targetUrl))
                                    )
                                    if (ok) {
                                        onDismiss()
                                    } else {
                                        statusNote = "Не удалось распознать ссылку YouTube"
                                    }
                                },
                                onLogUpdate = { refreshMetrics() }
                            )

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
                                                refreshMetrics()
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
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("all" to "ВСЕ", "err" to "ОШИБКИ", "net" to "СЕТЬ", "player" to "ПЛЕЕР").forEach { (id, lbl) ->
                                    val sel = logFilter == id
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(if (sel) NothingColors.Red else NothingColors.SurfaceElevated)
                                            .border(1.dp, if (sel) NothingColors.Red else NothingColors.Border, CircleShape)
                                            .clickable { logFilter = id }
                                            .padding(vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (sel) Color.White else NothingColors.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 8.sp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val filteredLogs = remember(logs, logFilter) {
                                when (logFilter) {
                                    "err" -> logs.filter { it.contains("ERR", true) || it.contains("ОШИБКА", true) || it.contains("сбой", true) || it.contains("403") }
                                    "net" -> logs.filter { it.contains("HTTP") || it.contains("DPI") || it.contains("VPN") || it.contains("GET") || it.contains("POST") }
                                    "player" -> logs.filter { it.contains("EXO", true) || it.contains("WebView", true) || it.contains("HLS") || it.contains("MP4") || it.contains("Invidious") || it.contains("NewPipe") || it.contains("SponsorBlock") }
                                    else -> logs
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "ЗАПИСЕЙ: ${filteredLogs.size}",
                                    color = NothingColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "ОБНОВИТЬ",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        modifier = Modifier.clickable { refreshMetrics() }
                                    )
                                    Text(
                                        text = "КОПИРОВАТЬ",
                                        color = Color(0xFF30D158),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        modifier = Modifier.clickable {
                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(filteredLogs.joinToString("\n")))
                                            statusNote = "Скопировано строк: ${filteredLogs.size}"
                                        }
                                    )
                                    Text(
                                        text = "ОЧИСТИТЬ",
                                        color = NothingColors.Red,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        modifier = Modifier.clickable {
                                            com.nothingtube.app.data.NetworkClient.clearLogs()
                                            refreshMetrics()
                                            statusNote = "Журнал очищен"
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                    .padding(9.dp)
                            ) {
                                if (filteredLogs.isEmpty()) {
                                    Text("Записей по фильтру нет", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                                } else {
                                    filteredLogs.take(45).forEach { l ->
                                        Text(
                                            text = l,
                                            color = if (l.contains("ERR", true) || l.contains("ОШИБКА", true) || l.contains("сбой", true)) devAccent else NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            lineHeight = 13.sp
                                        )
                                    }
                                }
                            }
                        }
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

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, CircleShape)
                                .clickable {
                                    com.nothingtube.app.data.DevModeManager.lockSession()
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = "ВЫЙТИ",
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.6f)
                                .clip(CircleShape)
                                .background(NothingColors.Red)
                                .clickable(onClick = onDismiss)
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = "ЗАКРЫТЬ",
                                color = devBtnText,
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
    }
    if (showBugTracker) {
        CrashTrackerDialog(onDismiss = { showBugTracker = false })
    }
}

@Composable
private fun DevToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(subtitle, color = NothingColors.TextSecondary, fontSize = 10.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                com.nothingtube.app.data.NothingHaptics.tick()
                onCheckedChange(it)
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
}

@Composable
private fun DevAudienceTab(
    stats: com.nothingtube.app.data.ClientAudienceStats?,
    isLoading: Boolean,
    errorText: String?,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            val audAccent = readableDevAccent(NothingColors.Red, NothingColors.isLightTheme)
            Text(
                text = "АУДИТОРИЯ // GITHUB RELEASES",
                color = audAccent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NothingColors.SurfaceElevated)
                    .border(1.dp, NothingColors.Border, CircleShape)
                    .clickable(enabled = !isLoading, onClick = onRefresh)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isLoading) "..." else "ОБНОВИТЬ",
                    color = NothingColors.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
        }

        when {
            isLoading && stats == null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp)
                ) {
                    CircularProgressIndicator(color = NothingColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
            }
            errorText != null && stats == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Red, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text("Не удалось загрузить статистику GitHub", color = NothingColors.Red, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(errorText, color = NothingColors.TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
            stats != null -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .padding(11.dp)
                    ) {
                        Text("ВСЕГО СКАЧИВАНИЙ", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(stats.totalDownloads.toString(), color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("релизов: ${stats.releasesCount}", color = NothingColors.TextSecondary, fontSize = 10.sp)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .padding(11.dp)
                    ) {
                        Text("НА ПОСЛЕДНЕЙ", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(stats.latestDownloads.toString(), color = NothingColors.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(stats.latestTag.ifBlank { "—" }, color = readableDevAccent(NothingColors.Red, NothingColors.isLightTheme), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Звёзды GitHub: ${stats.stars}", color = NothingColors.White, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Форки: ${stats.forks}", color = NothingColors.White, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }

                if (stats.recentReleases.isNotEmpty()) {
                    val maxDl = (stats.recentReleases.maxOfOrNull { it.downloads } ?: 1L).coerceAtLeast(1L)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text("ПОСЛЕДНИЕ РЕЛИЗЫ", color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        stats.recentReleases.forEach { rel ->
                            val frac = (rel.downloads.toFloat() / maxDl.toFloat()).coerceIn(0.03f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${rel.tagName} (${rel.publishedAt})",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "${rel.downloads} скач.",
                                        color = Color(0xFF30D158),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(NothingColors.Surface)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Статистика берётся из GitHub Releases без сервера. Для точного числа пользователей онлайн прямо сейчас нужен внешний heartbeat-сервер.",
                    color = NothingColors.TextMuted,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun DevStreamTesterCard(
    onOpenVideo: (String) -> Unit,
    onLogUpdate: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }

    fun normalizeInput(raw: String): String {
        val t = raw.trim()
        if (t.isBlank()) return ""
        if (t.startsWith("http://") || t.startsWith("https://")) return t
        val vid = com.nothingtube.app.data.InnerTubeFallback.extractVideoId(t)
        return if (vid != null) "https://www.youtube.com/watch?v=$vid" else "https://www.youtube.com/watch?v=$t"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(
            text = "ТЕСТЕР ПОТОКОВ И ВИДЕО",
            color = NothingColors.Red,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
        androidx.compose.material3.OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text("Вставь URL YouTube или 11-симв. ID", color = NothingColors.TextMuted, fontSize = 11.sp) },
            singleLine = true,
            shape = RoundedCornerShape(11.dp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NothingColors.Surface,
                unfocusedContainerColor = NothingColors.Surface,
                focusedBorderColor = NothingColors.Red,
                unfocusedBorderColor = NothingColors.Border,
                focusedTextColor = NothingColors.White,
                unfocusedTextColor = NothingColors.White,
                cursorColor = NothingColors.Red
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(NothingColors.Surface)
                    .border(1.dp, NothingColors.Border, RoundedCornerShape(11.dp))
                    .clickable(enabled = !testing && input.isNotBlank()) {
                        val target = normalizeInput(input)
                        testing = true
                        output = null
                        isErr = false
                        scope.launch {
                            val st = System.currentTimeMillis()
                            try {
                                val d = com.nothingtube.app.data.YouTubeRepository.loadStreamDetails(target, forceRefresh = true)
                                val ms = System.currentTimeMillis() - st
                                val qs = d.qualities.joinToString(", ") { it.label }.ifBlank { "нет" }
                                output = "OK ($ms мс) • ${d.title.take(40)}\nКачества: $qs\nHLS: ${if (!d.hlsUrl.isNullOrBlank()) "ДА" else "НЕТ"} • Субт.: ${d.subtitles.size}"
                                isErr = false
                            } catch (t: Throwable) {
                                val ms = System.currentTimeMillis() - st
                                output = "ОШИБКА ($ms мс): ${t.message ?: t.javaClass.simpleName}"
                                isErr = true
                            } finally {
                                testing = false
                                onLogUpdate()
                            }
                        }
                    }
                    .padding(vertical = 9.dp)
            ) {
                Text(
                    text = if (testing) "ЗАГРУЗКА..." else "ТЕСТ ПОТОКА",
                    color = NothingColors.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (input.isNotBlank()) NothingColors.Red else NothingColors.Surface)
                    .clickable(enabled = input.isNotBlank()) {
                        val target = normalizeInput(input)
                        if (target.isNotBlank()) onOpenVideo(target)
                    }
                    .padding(vertical = 9.dp)
            ) {
                Text(
                    text = "ОТКРЫТЬ",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
        }
        if (output != null) {
            Text(
                text = output ?: "",
                color = if (isErr) NothingColors.Red else Color(0xFF30D158),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

private fun buildDevDiagnosticReport(
    context: android.content.Context,
    appVersion: String,
    audience: com.nothingtube.app.data.ClientAudienceStats?
): String {
    val rt = Runtime.getRuntime()
    val heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024.0 * 1024.0)
    val heapMaxMb = rt.maxMemory() / (1024.0 * 1024.0)
    val nativeMb = android.os.Debug.getNativeHeapAllocatedSize() / (1024.0 * 1024.0)
    val wvVer = try {
        androidx.webkit.WebViewCompat.getCurrentWebViewPackage(context)?.versionName ?: "unknown"
    } catch (_: Throwable) {
        "unknown"
    }
    val netStats = com.nothingtube.app.data.NetworkClient.getNetStats()
    val pool = com.nothingtube.app.data.NetworkClient.getPoolStats()
    val usage = com.nothingtube.app.data.UsageStatsManager.stats.value
    val logs = com.nothingtube.app.data.NetworkClient.getLogs().take(35)
    return buildString {
        appendLine("=== NothingTube v$appVersion Diagnostic Report ===")
        appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (${android.os.Build.SUPPORTED_ABIS.joinToString(", ")})")
        appendLine("Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) | WebView: $wvVer")
        appendLine("Display: max ${com.nothingtube.app.data.DisplayRefreshManager.maxSupportedHz.value}Hz | target ${AppSettings.fpsLabel(AppSettings.targetFps.value)}")
        appendLine(String.format(java.util.Locale.US, "RAM: Heap %.1f/%.1fMB | Native %.1fMB | Threads: %d", heapUsedMb, heapMaxMb, nativeMb, Thread.activeCount()))
        appendLine("Network: VPN=${NothingDpiProxy.isVpnActive.value}, DPI=${NothingDpiProxy.effectiveMode.value}, Auth=${com.nothingtube.app.data.YouTubeAuthManager.isLoggedIn()}")
        appendLine("HTTP: req=${netStats.first}, err=${netStats.second}, avg=${netStats.third}ms, pool=${pool.first}/${pool.second}")
        appendLine("Stream: ${com.nothingtube.app.data.YouTubeRepository.lastStreamSource} (${com.nothingtube.app.data.YouTubeRepository.lastStreamLoadMs}ms)")
        appendLine("Usage: app=${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(usage.totalAppSec)}, watch=${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(usage.totalWatchSec)}, saved=${com.nothingtube.app.data.UsageStatsManager.formatDurationRu(usage.sponsorSavedSec)}")
        if (audience != null) {
            appendLine("Audience: total=${audience.totalDownloads}, latest(${audience.latestTag})=${audience.latestDownloads}, stars=${audience.stars}")
        }
        appendLine("--- Logs (${logs.size}) ---")
        logs.forEach { appendLine(it) }
    }
}
