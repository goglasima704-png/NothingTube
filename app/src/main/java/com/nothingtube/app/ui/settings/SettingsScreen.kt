package com.nothingtube.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.AppUpdater
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.staggeredEntrance
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    appVersion: String,
    isLoggedIn: Boolean,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenUiCustomizer: () -> Unit,
    onOpenSponsorBlock: () -> Unit,
    onOpenDpiDialog: () -> Unit,
    onOpenGestureZones: () -> Unit,
    onOpenPlayerOverlayCustomizer: () -> Unit,
    onOpenBackupDialog: () -> Unit,
    onMiniPlayerDisabled: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var section by remember { mutableStateOf("home") }
    val updaterState by AppUpdater.state.collectAsState()

    val themeMode by AppSettings.themeMode.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val maxSupportedHz by DisplayRefreshManager.maxSupportedHz.collectAsState()
    val availableFpsTargets by DisplayRefreshManager.availableTargets.collectAsState()
    val hapticProfile by AppSettings.hapticProfile.collectAsState()
    val startupAnim by AppSettings.startupAnimationEnabled.collectAsState()
    val tabAnim by AppSettings.tabTransitionsEnabled.collectAsState()
    val wifiQualityHeight by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQualityHeight by AppSettings.mobileQualityHeight.collectAsState()
    val aiEnhanceMode by AppSettings.aiEnhanceMode.collectAsState()
    val subtitleSizeSp by AppSettings.subtitleSizeSp.collectAsState()
    val subtitleAlign by AppSettings.subtitleAlign.collectAsState()
    val nightAudioEnabled by AppSettings.nightAudioEnabled.collectAsState()
    val miniPlayerEnabled by AppSettings.miniPlayerEnabled.collectAsState()
    val pipEnabled by AppSettings.pipEnabled.collectAsState()
    val swipeGesturesEnabled by AppSettings.swipeGesturesEnabled.collectAsState()
    val brightnessOnLeft by AppSettings.brightnessOnLeft.collectAsState()
    val brightnessZonePercent by AppSettings.brightnessZonePercent.collectAsState()
    val volumeZonePercent by AppSettings.volumeZonePercent.collectAsState()
    val gestureHudScale by AppSettings.gestureHudScale.collectAsState()
    val autoSkipAds by AppSettings.autoSkipAds.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val sbCategories by AppSettings.sbCategories.collectAsState()
    val antiClickbaitEnabled by AppSettings.antiClickbaitEnabled.collectAsState()
    val antiClickbaitTitles by AppSettings.antiClickbaitTitles.collectAsState()
    val antiClickbaitThumbs by AppSettings.antiClickbaitThumbs.collectAsState()
    val antiClickbaitApi by AppSettings.antiClickbaitDeArrowApi.collectAsState()
    val dpiBypassMode by AppSettings.dpiBypassMode.collectAsState()
    val dpiAutoVpn by AppSettings.dpiAutoVpn.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()

    var diagResults by remember { mutableStateOf<List<String>>(emptyList()) }
    var diagRunning by remember { mutableStateOf(false) }
    var logLines by remember { mutableStateOf(NetworkClient.getLogs()) }

    BackHandler(enabled = section != "home") {
        section = "home"
    }

    AnimatedContent(
        targetState = section,
        transitionSpec = {
            val glide = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
            val forward = targetState != "home"
            if (forward) {
                (slideInHorizontally(tween(240, easing = glide)) { it / 5 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = glide)) { -it / 7 } + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(tween(240, easing = glide)) { -it / 5 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = glide)) { it / 7 } + fadeOut(tween(140)))
            }
        },
        label = "settingsSectionTransition",
        modifier = Modifier.fillMaxSize()
    ) { currentSection ->
        if (currentSection == "home") {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = "НАСТРОЙКИ // v$appVersion",
                        color = NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }
                item {
                    SettingsHubCard(
                        icon = Icons.Rounded.Palette,
                        accent = Color(0xFF3EA6FF),
                        title = "Внешний вид и интерфейс",
                        subtitle = "Частота кадров (${AppSettings.fpsLabel(DisplayRefreshManager.effectiveTarget(targetFps))}), тема, конструктор и анимации",
                        badge = if (targetFps <= 0) "АВТО" else "${DisplayRefreshManager.effectiveTarget(targetFps)} ГЦ",
                        orderIndex = 0,
                        animEnabled = startupAnim,
                        onClick = {
                            NothingHaptics.tick()
                            section = "appearance"
                        }
                    )
                }
                item {
                    SettingsHubCard(
                        icon = Icons.Rounded.HighQuality,
                        accent = NothingColors.Red,
                        title = "Видео и субтитры",
                        subtitle = "Качество для Wi-Fi и 4G, улучшение видео, шрифт субтитров",
                        badge = "${AppSettings.qualityHeightLabel(wifiQualityHeight)} / ${AppSettings.qualityHeightLabel(mobileQualityHeight)}",
                        orderIndex = 1,
                        animEnabled = startupAnim,
                        onClick = {
                            NothingHaptics.tick()
                            section = "video"
                        }
                    )
                }
                item {
                    SettingsHubCard(
                        icon = Icons.Rounded.PlayCircleOutline,
                        accent = Color(0xFFFF9F0A),
                        title = "Плеер и управление",
                        subtitle = "Ночной звук, мини-плеер, PiP и жесты яркости/громкости",
                        badge = if (pipEnabled) "PiP ВКЛ" else "PiP ВЫКЛ",
                        orderIndex = 2,
                        animEnabled = startupAnim,
                        onClick = {
                            NothingHaptics.tick()
                            section = "player"
                        }
                    )
                }
                item {
                    SettingsHubCard(
                        icon = Icons.Rounded.Shield,
                        accent = Color(0xFF30D158),
                        title = "Антиреклама и антикликбейт",
                        subtitle = "SponsorBlock, пропуск интеграций и очистка обложек/заголовков",
                        badge = if (sbEnabled) "SB: ${sbCategories.size}" else "Выкл",
                        orderIndex = 3,
                        animEnabled = startupAnim,
                        onClick = {
                            NothingHaptics.tick()
                            section = "filters"
                        }
                    )
                }
                item {
                    SettingsHubCard(
                        icon = Icons.Rounded.Public,
                        accent = Color(0xFF30D158),
                        title = "Сеть и обход DPI",
                        subtitle = NothingDpiProxy.statusSummary(dpiBypassMode),
                        badge = if (dpiAutoVpn && vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiBypassMode),
                        orderIndex = 4,
                        animEnabled = startupAnim,
                        onClick = {
                            NothingHaptics.tick()
                            onOpenDpiDialog()
                        }
                    )
                }
                item {
                    SettingsHubCard(
                        icon = Icons.Rounded.Backup,
                        accent = NothingColors.TextSecondary,
                        title = "Аккаунт, обновления и система",
                        subtitle = if (updaterState.availableRelease != null) {
                            "Доступно обновление ${updaterState.availableRelease!!.tagName} • Бэкап и диагностика"
                        } else if (isLoggedIn) {
                            "Google подключён • Обновления, бэкап и диагностика"
                        } else {
                            "Вход в Google • Обновления, бэкап и диагностика"
                        },
                        badge = updaterState.availableRelease?.tagName?.uppercase() ?: if (isLoggedIn) "GOOGLE" else "ГОСТЬ",
                        orderIndex = 5,
                        animEnabled = startupAnim,
                        onClick = {
                            NothingHaptics.tick()
                            logLines = NetworkClient.getLogs()
                            section = "system"
                        }
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable {
                                NothingHaptics.tick()
                                section = "home"
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = when (currentSection) {
                            "appearance" -> "ВНЕШНИЙ ВИД"
                            "video" -> "ВИДЕО И СУБТИТРЫ"
                            "player" -> "ПЛЕЕР И УПРАВЛЕНИЕ"
                            "filters" -> "АНТИРЕКЛАМА И КЛИКБЕЙТ"
                            else -> "АККАУНТ И СИСТЕМА"
                        },
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.4.sp
                    )
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (currentSection) {
                        "appearance" -> {
                            item {
                                SettingsCardBox {
                                    SettingsActionTile(
                                        title = "Конструктор интерфейса",
                                        subtitle = "Живой макет: навигация, карточки, меню ⚙ плеера",
                                        buttonText = "ОТКРЫТЬ",
                                        accent = true,
                                        onClick = {
                                            NothingHaptics.tap()
                                            onOpenUiCustomizer()
                                        }
                                    )
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsSectionLabel("ЦЕЛЕВАЯ ЧАСТОТА КАДРОВ (МАКС. ЭКРАНА: ${maxSupportedHz} ГЦ)")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Удерживает плавность интерфейса и видеоплеера без сброса до 60 Гц",
                                        color = NothingColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val activeFps = DisplayRefreshManager.effectiveTarget(targetFps)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(availableFpsTargets) { hz ->
                                            NothingPillTag(
                                                text = if (hz == 0) "АВТО" else "${hz} FPS",
                                                accent = activeFps == hz,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setTargetFps(hz)
                                                }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    SettingsSectionLabel("ТЕМА ОФОРМЛЕНИЯ")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("system" to "СИСТЕМНАЯ", "dark" to "ТЁМНАЯ", "light" to "СВЕТЛАЯ")) { (id, label) ->
                                            NothingPillTag(
                                                text = label,
                                                accent = themeMode == id,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setThemeMode(id)
                                                }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SettingsSectionLabel("ТАКТИЛЬНЫЙ ОТКЛИК (HAPTICS)")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("off" to "ВЫКЛ", "soft" to "МЯГКАЯ", "standard" to "СТАНДАРТ", "crisp" to "NOTHING")) { (id, label) ->
                                            NothingPillTag(
                                                text = label,
                                                accent = hapticProfile == id,
                                                onClick = {
                                                    AppSettings.setHapticProfile(id)
                                                    NothingHaptics.preview(id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsToggleTile(
                                        title = "Анимация при запуске",
                                        subtitle = "Плавное выдвижение элементов интерфейса",
                                        checked = startupAnim,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setStartupAnimationEnabled(it)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SettingsToggleTile(
                                        title = "Плавные переходы вкладок",
                                        subtitle = "Направленное скольжение при смене разделов",
                                        checked = tabAnim,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setTabTransitionsEnabled(it)
                                        }
                                    )
                                }
                            }
                        }

                        "video" -> {
                            item {
                                SettingsCardBox {
                                    SettingsSectionLabel("КАЧЕСТВО ПО WI-FI")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(0 to "АВТО", 2160 to "4K", 1440 to "2K", 1080 to "1080P", 720 to "720P", 480 to "480P")) { (h, lbl) ->
                                            NothingPillTag(
                                                text = lbl,
                                                accent = wifiQualityHeight == h,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setWifiQualityHeight(h)
                                                }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SettingsSectionLabel("КАЧЕСТВО ПО МОБИЛЬНОЙ СЕТИ (4G/LTE)")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(0 to "АВТО", 1080 to "1080P", 720 to "720P", 480 to "480P", 360 to "360P", 240 to "240P")) { (h, lbl) ->
                                            NothingPillTag(
                                                text = lbl,
                                                accent = mobileQualityHeight == h,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setMobileQualityHeight(h)
                                                }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SettingsSectionLabel("УЛУЧШЕНИЕ КАЧЕСТВА ВИДЕО")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("off" to "СТАНДАРТ", "auto" to "МАКС. HD/4K", "sharp" to "МАКС. + ЗВУК", "vivid" to "МАКС. + HDR")) { (id, label) ->
                                            NothingPillTag(
                                                text = label,
                                                accent = aiEnhanceMode == id,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setAiEnhanceMode(id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsSectionLabel("РАЗМЕР СУБТИТРОВ")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(12, 16, 20, 24, 28)) { sz ->
                                            NothingPillTag(
                                                text = "${sz}SP",
                                                accent = subtitleSizeSp == sz,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setSubtitleSizeSp(sz)
                                                }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SettingsSectionLabel("ПОЗИЦИЯ СУБТИТРОВ")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("left" to "СЛЕВА", "center" to "ПО ЦЕНТРУ", "right" to "СПРАВА")) { (id, label) ->
                                            NothingPillTag(
                                                text = label,
                                                accent = subtitleAlign == id,
                                                onClick = {
                                                    NothingHaptics.tick()
                                                    AppSettings.setSubtitleAlign(id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        "player" -> {
                            item {
                                SettingsCardBox {
                                    SettingsToggleTile(
                                        title = "Ночной режим звука",
                                        subtitle = "Усиливает тихую речь и сглаживает резкие крики и пики",
                                        checked = nightAudioEnabled,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setNightAudioEnabled(it)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingsToggleTile(
                                        title = "Мини-плеер внутри приложения",
                                        subtitle = "Сворачивать видео в компактное окно при переходе в ленту",
                                        checked = miniPlayerEnabled,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setMiniPlayerEnabled(it)
                                            if (!it) onMiniPlayerDisabled()
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingsToggleTile(
                                        title = "Картинка в картинке (PiP)",
                                        subtitle = "Плавающее окно с паузой поверх других приложений",
                                        checked = pipEnabled,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setPipEnabled(it)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingsToggleTile(
                                        title = "Жесты яркости и громкости",
                                        subtitle = "Вертикальные свайпы в полноэкранном режиме",
                                        checked = swipeGesturesEnabled,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setSwipeGesturesEnabled(it)
                                        }
                                    )
                                    if (swipeGesturesEnabled) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        val zoneDesc = if (brightnessOnLeft) {
                                            "Яркость слева $brightnessZonePercent% • Звук справа $volumeZonePercent% • Меню ${(gestureHudScale * 100).toInt()}%"
                                        } else {
                                            "Звук слева $volumeZonePercent% • Яркость справа $brightnessZonePercent% • Меню ${(gestureHudScale * 100).toInt()}%"
                                        }
                                        SettingsActionTile(
                                            title = "Зоны жестов и размер меню",
                                            subtitle = zoneDesc,
                                            buttonText = "ИЗМЕНИТЬ",
                                            accent = false,
                                            onClick = {
                                                NothingHaptics.tap()
                                                onOpenGestureZones()
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingsActionTile(
                                        title = "Конструктор экрана плеера и жестов",
                                        subtitle = "Кнопки плеера, размер, щипок растяжения, двойной тап и ускорение",
                                        buttonText = "НАСТРОИТЬ",
                                        accent = true,
                                        onClick = {
                                            NothingHaptics.tap()
                                            onOpenPlayerOverlayCustomizer()
                                        }
                                    )
                                }
                            }
                        }

                        "filters" -> {
                            item {
                                SettingsCardBox {
                                    SettingsToggleTile(
                                        title = "Автопропуск рекламы",
                                        subtitle = "Пропускает спонсорские интеграции и встроенную рекламу",
                                        checked = autoSkipAds,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setAutoSkipAds(it)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SettingsActionTile(
                                        title = "Гибкий SponsorBlock",
                                        subtitle = if (sbEnabled) "Включено • категорий: ${sbCategories.size}" else "Отключено",
                                        buttonText = "НАСТРОИТЬ",
                                        accent = sbEnabled,
                                        onClick = {
                                            NothingHaptics.tap()
                                            onOpenSponsorBlock()
                                        }
                                    )
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsToggleTile(
                                        title = "Анти-кликбейт (DeArrow)",
                                        subtitle = "Убирает CAPS LOCK, эмодзи и подменяет кликбейтные обложки",
                                        checked = antiClickbaitEnabled,
                                        onCheckedChange = {
                                            NothingHaptics.tap()
                                            AppSettings.setAntiClickbaitEnabled(it)
                                        }
                                    )
                                    if (antiClickbaitEnabled) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item {
                                                NothingPillTag(
                                                    text = "ЗАГОЛОВКИ",
                                                    accent = antiClickbaitTitles,
                                                    onClick = {
                                                        NothingHaptics.tick()
                                                        AppSettings.setAntiClickbaitTitles(!antiClickbaitTitles)
                                                    }
                                                )
                                            }
                                            item {
                                                NothingPillTag(
                                                    text = "КАДР ВМЕСТО ОБЛОЖКИ",
                                                    accent = antiClickbaitThumbs,
                                                    onClick = {
                                                        NothingHaptics.tick()
                                                        AppSettings.setAntiClickbaitThumbs(!antiClickbaitThumbs)
                                                    }
                                                )
                                            }
                                            item {
                                                NothingPillTag(
                                                    text = "DEARROW API",
                                                    accent = antiClickbaitApi,
                                                    onClick = {
                                                        NothingHaptics.tick()
                                                        AppSettings.setAntiClickbaitDeArrowApi(!antiClickbaitApi)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            item {
                                SettingsCardBox(
                                    borderColor = if (updaterState.availableRelease != null) NothingColors.Red else NothingColors.Border
                                ) {
                                    val hasUpd = updaterState.availableRelease != null
                                    val sub = when {
                                        updaterState.isChecking -> "Проверка новой версии на GitHub..."
                                        updaterState.errorMessage != null -> updaterState.errorMessage!!
                                        hasUpd -> "Вышла версия ${updaterState.availableRelease!!.tagName} — нажми для установки"
                                        !updaterState.statusMessage.isNullOrBlank() -> updaterState.statusMessage!!
                                        else -> "Текущая версия v$appVersion • Автообновление через GitHub Releases"
                                    }
                                    SettingsActionTile(
                                        title = "Обновления NothingTube",
                                        subtitle = sub,
                                        buttonText = when {
                                            updaterState.isChecking -> "..."
                                            hasUpd -> "ОБНОВИТЬ"
                                            else -> "ПРОВЕРИТЬ"
                                        },
                                        accent = hasUpd,
                                        onClick = {
                                            NothingHaptics.tap()
                                            if (hasUpd) {
                                                AppUpdater.openUpdateDialog()
                                            } else {
                                                AppUpdater.checkForUpdates(context, manual = true)
                                            }
                                        }
                                    )
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsActionTile(
                                        title = "Бэкап настроек (JSON)",
                                        subtitle = "Сохранить все настройки в файл или восстановить после переустановки",
                                        buttonText = "ОТКРЫТЬ",
                                        accent = true,
                                        onClick = {
                                            NothingHaptics.tap()
                                            onOpenBackupDialog()
                                        }
                                    )
                                }
                            }
                            item {
                                SettingsCardBox(borderColor = if (isLoggedIn) Color(0xFF30D158) else NothingColors.Border) {
                                    SettingsSectionLabel(if (isLoggedIn) "GOOGLE АККАУНТ ПОДКЛЮЧЁН" else "GOOGLE АККАУНТ")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isLoggedIn) {
                                            "Активны личные рекомендации, история просмотров и подписки."
                                        } else {
                                            "Войди в Google, чтобы синхронизировать ленту и историю."
                                        },
                                        color = NothingColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    NothingPillTag(
                                        text = if (isLoggedIn) "ВЫЙТИ" else "ВОЙТИ В GOOGLE",
                                        accent = !isLoggedIn,
                                        onClick = {
                                            NothingHaptics.tap()
                                            if (isLoggedIn) onLogout() else onOpenLogin()
                                        }
                                    )
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsSectionLabel("ДИАГНОСТИКА СЕТИ • v$appVersion")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Проверка доступа к youtube.com, API и обложкам",
                                        color = NothingColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    NothingPillTag(
                                        text = if (diagRunning) "ПРОВЕРКА..." else "ПРОВЕРИТЬ СЕТЬ",
                                        accent = true,
                                        onClick = {
                                            if (!diagRunning) {
                                                NothingHaptics.tap()
                                                scope.launch {
                                                    diagRunning = true
                                                    diagResults = NetworkClient.runDiagnostics()
                                                    logLines = NetworkClient.getLogs()
                                                    diagRunning = false
                                                }
                                            }
                                        }
                                    )
                                    if (diagResults.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        diagResults.forEach { line ->
                                            Text(
                                                text = line,
                                                color = if (line.contains("ОШИБКА")) NothingColors.Red else NothingColors.White,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                SettingsCardBox {
                                    SettingsSectionLabel("ЖУРНАЛ ЗАПРОСОВ")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (logLines.isEmpty()) {
                                        Text(
                                            text = "Записей пока нет",
                                            color = NothingColors.TextMuted,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        )
                                    } else {
                                        logLines.forEach { line ->
                                            Text(
                                                text = line,
                                                color = if (line.contains("ERR") || line.contains("ОШИБКА") || line.contains("сбой")) NothingColors.Red else NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHubCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String,
    orderIndex: Int = 0,
    animEnabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NothingColors.Surface,
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .staggeredEntrance(animEnabled, orderIndex, 24f, 380)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    color = NothingColors.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = NothingColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge,
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = NothingColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsCardBox(
    borderColor: Color = NothingColors.Border,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NothingColors.Surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = NothingColors.TextSecondary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.3.sp
    )
}

@Composable
private fun SettingsToggleTile(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = NothingColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NothingColors.Red,
                uncheckedThumbColor = NothingColors.TextSecondary,
                uncheckedTrackColor = NothingColors.SurfaceElevated,
                uncheckedBorderColor = NothingColors.Border
            )
        )
    }
}

@Composable
private fun SettingsActionTile(
    title: String,
    subtitle: String,
    buttonText: String,
    accent: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, if (accent) NothingColors.Red.copy(alpha = 0.5f) else NothingColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = NothingColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        NothingPillTag(
            text = buttonText,
            accent = accent,
            onClick = onClick
        )
    }
}
