package com.nothingtube.app.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.AppUpdater
import com.nothingtube.app.data.AutoDownloadChannelsManager
import com.nothingtube.app.data.ContentFilterManager
import com.nothingtube.app.data.CrashBugTracker
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.SponsorBlockApi
import com.nothingtube.app.data.UiStyleManager
import com.nothingtube.app.data.UsageStatsManager
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.CrashTrackerDialog
import com.nothingtube.app.ui.components.FullColorPalettePicker
import com.nothingtube.app.ui.components.LiveAppearancePreviewCard
import com.nothingtube.app.ui.components.NothingImageLoader
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.SmoothSegmentedControl
import com.nothingtube.app.ui.components.SnowSettingsPreviewCard
import com.nothingtube.app.ui.components.bounceClickable
import com.nothingtube.app.ui.components.rememberLiquidGlassAccentColor
import com.nothingtube.app.ui.components.saveDownscaledWallpaper
import com.nothingtube.app.ui.player.AntiSpoilerSettingsDialog
import com.nothingtube.app.ui.player.DeviceCodecTestDialog
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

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
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val liveAccent = rememberLiquidGlassAccentColor()

    var page by remember { mutableStateOf("main") }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(true) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var showAntiSpoilerDialog by remember { mutableStateOf(false) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var showCrashTracker by remember { mutableStateOf(false) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    BackHandler(enabled = page != "main") {
        NothingHaptics.tick()
        page = if (page == "mod_ui") "mod" else "main"
        confirmLogout = false
    }

    val pickWallpaper = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { saveDownscaledWallpaper(context, uri) }
            if (saved != null) {
                AppSettings.setWallpaperPath(saved.absolutePath)
                if (UiStyleManager.uiPreset.value == "youtube") UiStyleManager.setUiPreset("custom")
                previewMode = "feed"
                NothingHaptics.confirm()
                statusNote = "Обои установлены"
            } else {
                statusNote = "Не удалось открыть изображение"
            }
        }
    }

    if (showAntiSpoilerDialog) {
        AntiSpoilerSettingsDialog(onDismiss = { showAntiSpoilerDialog = false })
    }
    if (showCodecTestDialog) {
        DeviceCodecTestDialog(onDismiss = { showCodecTestDialog = false })
    }
    if (showCrashTracker) {
        CrashTrackerDialog(onDismiss = { showCrashTracker = false })
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (liteMode) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                val forward = initialState == "main" || (initialState == "mod" && targetState == "mod_ui")
                if (forward) {
                    (slideInHorizontally(tween(220, easing = glide)) { it / 5 } + fadeIn(tween(170)))
                        .togetherWith(slideOutHorizontally(tween(170, easing = glide)) { -it / 10 } + fadeOut(tween(120)))
                } else {
                    (slideInHorizontally(tween(220, easing = glide)) { -it / 5 } + fadeIn(tween(170)))
                        .togetherWith(slideOutHorizontally(tween(170, easing = glide)) { it / 10 } + fadeOut(tween(120)))
                }
            }
        },
        label = "settingsNav",
        modifier = Modifier.fillMaxSize()
    ) { currentPage ->
        when (currentPage) {
            "main" -> YouTubeSettingsMainPage(
                appVersion = appVersion,
                isLoggedIn = isLoggedIn,
                confirmLogout = confirmLogout,
                onOpenPage = { page = it; statusNote = null },
                onOpenBackupDialog = onOpenBackupDialog,
                onOpenCrashTracker = { showCrashTracker = true },
                onAccountClick = {
                    if (!isLoggedIn) {
                        onOpenLogin()
                    } else if (!confirmLogout) {
                        confirmLogout = true
                    } else {
                        confirmLogout = false
                        onLogout()
                    }
                },
                onUpdateClick = {
                    val st = AppUpdater.state.value
                    if (st.availableRelease != null) AppUpdater.openUpdateDialog()
                    else AppUpdater.checkForUpdates(context, manual = true)
                }
            )

            "mod" -> {
                val uiPreset by UiStyleManager.uiPreset.collectAsState()
                val dpiMode by AppSettings.dpiBypassMode.collectAsState()
                val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
                val sbEnabled by AppSettings.sbEnabled.collectAsState()
                val sbCats by AppSettings.sbCategories.collectAsState()
                val autoSkip by AppSettings.autoSkipAds.collectAsState()
                val livePreviewOn by AppSettings.feedLivePreviewEnabled.collectAsState()
                val autoDlFavOn by AppSettings.autoDownloadFavChannels.collectAsState()
                val autoDlFavList by AutoDownloadChannelsManager.channels.collectAsState()
                val spoilerEnabled by ContentFilterManager.enabled.collectAsState()
                val spoilerWords by ContentFilterManager.blockedWords.collectAsState()
                val spoilerChannels by ContentFilterManager.blockedChannels.collectAsState()
                val antiClickbait by AppSettings.antiClickbaitEnabled.collectAsState()
                val targetFps by AppSettings.targetFps.collectAsState()
                val availFps by DisplayRefreshManager.availableTargets.collectAsState()

                SettingsSubPageScaffold(title = "Настройки мода", onBack = { page = "main" }) {
                    item {
                        YtSectionTitle("Интерфейс")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Режим интерфейса", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "Glass", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text(
                                    text = when (uiPreset) {
                                        "youtube" -> "Классический вид оригинального YouTube: чистые карточки, привычная нижняя панель и настройки."
                                        "nothing" -> "Фирменный стиль NothingTube: сетка точек, стеклянная панель и карточки-плитки."
                                        else -> "Свой интерфейс: гибко настраивай карточки, панель, цвет акцента, обои и эффекты."
                                    },
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Palette,
                                title = "Внешний вид",
                                subtitle = "Цвет, обои, карточки, Ambilight и снег",
                                value = when (uiPreset) { "nothing" -> "Glass"; "custom" -> "Свой"; else -> "YouTube" },
                                swatchColor = liveAccent,
                                onClick = { page = "mod_ui" }
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Tune,
                                title = "Панели и вкладки",
                                subtitle = "Порядок вкладок, позиция панели и блоки",
                                onClick = onOpenUiCustomizer
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.VideoLibrary,
                                title = "Плеер и жесты",
                                subtitle = "Кнопки на видео, двойной тап и щипок",
                                onClick = onOpenPlayerOverlayCustomizer
                            )
                        }
                    }

                    item {
                        YtSectionTitle("Обход блокировок и реклама")
                        CleanGroupedCard {
                            CleanNavRow(
                                icon = Icons.Rounded.Public,
                                title = "Автопилот DPI",
                                subtitle = "Обход без VPN для Wi-Fi и 4G/5G",
                                value = if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode),
                                onClick = onOpenDpiDialog
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Автопропуск рекламы",
                                subtitle = "Блокирует рекламу и спонсорские вставки",
                                checked = autoSkip,
                                onCheckedChange = { AppSettings.setAutoSkipAds(it) }
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Block,
                                title = "Категории SponsorBlock",
                                subtitle = "Спонсоры, интро, аутро, самореклама",
                                value = if (sbEnabled) "Активно: ${sbCats.size}" else "Выкл",
                                onClick = onOpenSponsorBlock
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Block,
                                title = "Анти-спойлер",
                                subtitle = "Стоп-слова и чёрный список каналов",
                                value = if (!spoilerEnabled) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}",
                                onClick = { showAntiSpoilerDialog = true }
                            )
                        }
                    }

                    item {
                        YtSectionTitle("Умные функции мода")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Живое превью в ленте (Peek & Play)",
                                subtitle = "Тихий запуск видео внутри обложки при остановке скролла",
                                checked = livePreviewOn,
                                onCheckedChange = { AppSettings.setFeedLivePreviewEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Анти-кликбейт (DeArrow)",
                                subtitle = "Спокойные заголовки и реальные кадры вместо кликбейта",
                                checked = antiClickbait,
                                onCheckedChange = { AppSettings.setAntiClickbaitEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Автозагрузка любимых каналов (Wi-Fi)",
                                subtitle = "Тихо сохраняет новинки каналов с кнопкой «Авто»",
                                checked = autoDlFavOn,
                                onCheckedChange = { AppSettings.setAutoDownloadFavChannels(it) }
                            )
                            if (autoDlFavList.isNotEmpty()) {
                                CleanDivider()
                                CleanActionRow(
                                    title = "Выбрано каналов: ${autoDlFavList.size}",
                                    subtitle = autoDlFavList.take(3).joinToString(", ") { it.name },
                                    actionLabel = "Проверить",
                                    onAction = {
                                        scope.launch {
                                            val n = AutoDownloadChannelsManager.syncNow(context, force = true)
                                            statusNote = if (n > 0) "В очереди: $n рол." else "Новых видео нет (или нет Wi-Fi)"
                                        }
                                    }
                                )
                            }
                        }
                    }

                    item {
                        YtSectionTitle("Производительность и диагностика")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Лёгкий режим (Lite)",
                                subtitle = "Минимум RAM и эффектов для слабых телефонов",
                                checked = liteMode,
                                onCheckedChange = { AppSettings.applyPerformancePreset(it) }
                            )
                            CleanDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Частота кадров экрана", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(availFps) { hz ->
                                        NothingPillTag(text = AppSettings.fpsLabel(hz), accent = targetFps == hz, onClick = { AppSettings.setTargetFps(hz) })
                                    }
                                }
                            }
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Speed,
                                title = "Тест кодеков устройства",
                                subtitle = "Проверка аппаратных декодеров AV1 / VP9 / H.264 / HDR",
                                onClick = { showCodecTestDialog = true }
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Мастер быстрой настройки",
                                subtitle = "Открыть стартовую настройку профилей заново",
                                onClick = { AppSettings.setOnboardingCompleted(false) }
                            )
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item {
                            Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }
                }
            }

            "mod_ui" -> {
                val uiPreset by UiStyleManager.uiPreset.collectAsState()
                val customFeed by UiStyleManager.customFeedStyle.collectAsState()
                val customNav by UiStyleManager.customNavStyle.collectAsState()
                val customDots by UiStyleManager.customDotGrid.collectAsState()
                val customGlow by UiStyleManager.customTopGlow.collectAsState()
                val themeMode by AppSettings.themeMode.collectAsState()
                val accentId by AppSettings.accentColor.collectAsState()
                val customArgb by AppSettings.customAccentArgb.collectAsState()
                val wallpaperPath by AppSettings.wallpaperPath.collectAsState()
                val wallpaperDim by AppSettings.wallpaperDim.collectAsState()
                val ambEnabled by AppSettings.ambilightEnabled.collectAsState()
                val ambIntensity by AppSettings.ambilightIntensity.collectAsState()
                val ambLive by AppSettings.ambilightLiveMode.collectAsState()
                val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
                val compactCards by AppSettings.compactFeedCards.collectAsState()
                val newYearMode by AppSettings.newYearModeEnabled.collectAsState()
                val snowIntensity by AppSettings.snowIntensity.collectAsState()
                val snowSpeed by AppSettings.snowSpeed.collectAsState()
                val snowOverContent by AppSettings.snowOverContent.collectAsState()
                val activeArgb = if (accentId == "custom") customArgb else AppSettings.accentColorArgb(accentId)
                val hasWall = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()

                SettingsSubPageScaffold(
                    title = "Свой интерфейс",
                    onBack = { page = "mod" },
                    pinnedHeader = {
                        LiveAppearancePreviewCard(
                            previewMode = previewMode,
                            onChangeMode = { previewMode = it },
                            expanded = previewExpanded,
                            onToggleExpanded = { previewExpanded = !previewExpanded },
                            liveAccent = liveAccent,
                            isLight = NothingColors.isLightTheme,
                            wallpaperPath = wallpaperPath,
                            wallpaperDim = wallpaperDim,
                            compactCards = compactCards,
                            miniStyle = miniStyle,
                            navStyle = if (customNav == "youtube") "dock" else customNav,
                            ambEnabled = ambEnabled,
                            ambIntensity = ambIntensity,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                ) {
                    item {
                        YtSectionTitle("Стиль и компоновка")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Пресет интерфейса", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "Glass", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text("Карточки в ленте (для «Свой»)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "Как в YouTube", "cards" to "Плитки Glass"),
                                    selectedId = customFeed,
                                    onSelect = {
                                        UiStyleManager.setUiPreset("custom")
                                        UiStyleManager.setCustomFeedStyle(it)
                                    }
                                )
                                Text("Нижняя панель (для «Свой»)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт"),
                                    selectedId = customNav,
                                    onSelect = {
                                        UiStyleManager.setUiPreset("custom")
                                        UiStyleManager.setCustomNavStyle(it)
                                    }
                                )
                                Text("Мини-плеер", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                    selectedId = miniStyle,
                                    onSelect = { AppSettings.setMiniPlayerStyle(it) }
                                )
                                Text("Тема", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                            }
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Компактные карточки ленты",
                                subtitle = "Больше видео помещается на экране",
                                checked = compactCards,
                                onCheckedChange = { AppSettings.setCompactFeedCards(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Точечная сетка на фоне",
                                subtitle = "Фирменный узор Nothing OS",
                                checked = customDots,
                                onCheckedChange = {
                                    UiStyleManager.setUiPreset("custom")
                                    UiStyleManager.setCustomDotGrid(it)
                                }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Верхнее свечение в ленте",
                                subtitle = "Мягкий градиент в цвет акцента",
                                checked = customGlow,
                                onCheckedChange = {
                                    UiStyleManager.setUiPreset("custom")
                                    UiStyleManager.setCustomTopGlow(it)
                                }
                            )
                        }
                    }

                    item {
                        YtSectionTitle("Акцентный цвет")
                        CleanGroupedCard {
                            Box(modifier = Modifier.padding(14.dp)) {
                                FullColorPalettePicker(
                                    selectedAccentId = accentId,
                                    currentArgb = activeArgb,
                                    liveColor = liveAccent,
                                    onPickCustomArgb = { AppSettings.setCustomAccentArgb(it) },
                                    onSelectPreset = { AppSettings.setAccentColor(it) }
                                )
                            }
                        }
                    }

                    item {
                        YtSectionTitle("Подсветка Ambilight")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Подсветка вокруг видео",
                                subtitle = "Мягкое свечение в цвет ролика",
                                checked = ambEnabled,
                                onCheckedChange = {
                                    previewMode = "player"
                                    AppSettings.setAmbilightEnabled(it)
                                }
                            )
                            AnimatedVisibility(visible = ambEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    CleanDivider()
                                    CleanSwitchRow(
                                        title = "Живое переливание по кадрам",
                                        subtitle = "Выключи для экономии заряда",
                                        checked = ambLive,
                                        onCheckedChange = { AppSettings.setAmbilightLiveMode(it) }
                                    )
                                    CleanDivider()
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Яркость подсветки", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text("${(ambIntensity * 100f).roundToInt()}%", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = ambIntensity,
                                            onValueChange = {
                                                previewMode = "player"
                                                AppSettings.setAmbilightIntensity(it)
                                            },
                                            valueRange = 0.15f..1.0f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = liveAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        YtSectionTitle("Новогоднее оформление")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Падающий снег и шапочка",
                                subtitle = "Снегопад, сугробы и шапочка на логотипе",
                                checked = newYearMode,
                                onCheckedChange = { AppSettings.setNewYearModeEnabled(it) }
                            )
                            AnimatedVisibility(visible = newYearMode, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    CleanDivider()
                                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                        SnowSettingsPreviewCard(
                                            intensity = snowIntensity,
                                            speed = snowSpeed,
                                            snowOverContent = snowOverContent,
                                            liteMode = liteMode,
                                            accent = liveAccent
                                        )
                                    }
                                    CleanDivider()
                                    CleanSwitchRow(
                                        title = "Не перекрывать видео и обложки",
                                        subtitle = "Снежинки и сугробы летят только на фоне",
                                        checked = !snowOverContent,
                                        onCheckedChange = { AppSettings.setSnowOverContent(!it) }
                                    )
                                    CleanDivider()
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность снега", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text("${(snowIntensity * 100f).roundToInt()}%", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = snowIntensity,
                                            onValueChange = { AppSettings.setSnowIntensity(it) },
                                            valueRange = 0.2f..1.5f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = liveAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Скорость падения", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text(String.format(Locale.US, "%.1fx", snowSpeed), color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = snowSpeed,
                                            onValueChange = { AppSettings.setSnowSpeed(it) },
                                            valueRange = 0.35f..2.0f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = liveAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        YtSectionTitle("Фоновые обои")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(liveAccent)
                                            .bounceClickable(scaleDown = 0.96f) { pickWallpaper.launch("image/*") }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text("Выбрать из галереи", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                    if (hasWall) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(NothingColors.SurfaceElevated)
                                                .border(0.8.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                                .bounceClickable(scaleDown = 0.92f) {
                                                    try { File(wallpaperPath).delete() } catch (_: Throwable) {}
                                                    AppSettings.setWallpaperPath("")
                                                    statusNote = "Обои сброшены"
                                                }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = NothingColors.Red, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (hasWall) {
                                    Column {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Затемнение обоев", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                            Text("${(wallpaperDim * 100f).roundToInt()}%", color = NothingColors.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(
                                            value = wallpaperDim,
                                            onValueChange = { AppSettings.setWallpaperDim(it) },
                                            valueRange = 0.25f..0.92f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = liveAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(18.dp))
                                        Text("Поставь любую картинку на фон — превью обновится сразу", color = NothingColors.TextSecondary, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "general" -> {
                val themeMode by AppSettings.themeMode.collectAsState()
                val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
                val startupAnim by AppSettings.startupAnimationEnabled.collectAsState()
                val tabTrans by AppSettings.tabTransitionsEnabled.collectAsState()
                SettingsSubPageScaffold(title = "Общие", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Тема оформления", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                            }
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Спрашивать при открытии ссылок",
                                subtitle = "Выбор между NothingTube и обычным YouTube",
                                checked = askLinks,
                                onCheckedChange = { AppSettings.setAskBeforeOpeningLinks(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Анимация запуска",
                                subtitle = "Фирменная заставка при входе в клиент",
                                checked = startupAnim,
                                onCheckedChange = { AppSettings.setStartupAnimationEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Плавные переходы вкладок",
                                subtitle = "Пружинные анимации переключения экранов",
                                checked = tabTrans,
                                onCheckedChange = { AppSettings.setTabTransitionsEnabled(it) }
                            )
                        }
                    }
                    item {
                        YtSectionTitle("Память и сетевые кэши")
                        CleanGroupedCard {
                            CleanActionRow(
                                title = "Кэш обложек",
                                subtitle = String.format(Locale.US, "Занято %.1f МБ", cacheMb),
                                actionLabel = "Очистить",
                                onAction = {
                                    NothingImageLoader.clearAllCaches(context)
                                    cacheMb = 0.0
                                    NothingHaptics.confirm()
                                    statusNote = "Кэш обложек очищен"
                                }
                            )
                            CleanDivider()
                            CleanActionRow(
                                title = "Кэш потоков и DNS",
                                subtitle = "Сбросить при смене сети или зависании",
                                actionLabel = "Сбросить",
                                onAction = {
                                    YouTubeRepository.clearStreamCache()
                                    NothingDpiProxy.clearDnsCache()
                                    SponsorBlockApi.clearCache()
                                    NetworkClient.evictAllConnections(prewarm = true)
                                    NothingHaptics.confirm()
                                    statusNote = "Сетевые кэши обновлены"
                                }
                            )
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp)) }
                    }
                }
            }

            "languages" -> {
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                SettingsSubPageScaffold(title = "Языки", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Русская озвучка YouTube",
                                subtitle = "Автоматически включает официальный русский дубляж",
                                checked = autoYtRu,
                                onCheckedChange = { AppSettings.setAutoYtRuDub(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Перевод голосом Яндекса (VOT)",
                                subtitle = "Резервная русская озвучка для зарубежных видео",
                                checked = allowVot,
                                onCheckedChange = { AppSettings.setAllowYandexVotFallback(it) }
                            )
                        }
                    }
                }
            }

            "timemanagement" -> {
                val stats by UsageStatsManager.stats.collectAsState()
                SettingsSubPageScaffold(title = "Тайм-менеджмент", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            CleanActionRow(
                                title = "Время в приложении",
                                subtitle = UsageStatsManager.formatDurationRu(stats.totalAppSec),
                                actionLabel = "OK",
                                onAction = {}
                            )
                            CleanDivider()
                            CleanActionRow(
                                title = "Время просмотра видео",
                                subtitle = UsageStatsManager.formatDurationRu(stats.totalWatchSec),
                                actionLabel = "OK",
                                onAction = {}
                            )
                            CleanDivider()
                            CleanActionRow(
                                title = "Сэкономлено SponsorBlock",
                                subtitle = UsageStatsManager.formatDurationRu(stats.sponsorSavedSec),
                                actionLabel = "Сбросить",
                                onAction = {
                                    UsageStatsManager.resetStats()
                                    NothingHaptics.confirm()
                                    statusNote = "Статистика сброшена"
                                }
                            )
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp)) }
                    }
                }
            }

            "history" -> {
                val hist by WatchHistoryManager.history.collectAsState()
                val searchHist by WatchHistoryManager.searchHistory.collectAsState()
                SettingsSubPageScaffold(title = "Управление историей", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            CleanActionRow(
                                title = "История просмотров",
                                subtitle = "Сохранено видео: ${hist.size}",
                                actionLabel = "Очистить",
                                onAction = {
                                    WatchHistoryManager.clearHistory()
                                    NothingHaptics.confirm()
                                    statusNote = "История просмотров очищена"
                                }
                            )
                            CleanDivider()
                            CleanActionRow(
                                title = "История поиска",
                                subtitle = "Сохранено запросов: ${searchHist.size}",
                                actionLabel = "Очистить",
                                onAction = {
                                    WatchHistoryManager.clearSearchHistory()
                                    NothingHaptics.confirm()
                                    statusNote = "История поиска очищена"
                                }
                            )
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp)) }
                    }
                }
            }

            "quality" -> {
                val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                SettingsSubPageScaffold(title = "Качество", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Качество видео по Wi-Fi", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = wifiQ == h, onClick = { AppSettings.setWifiQualityHeight(h) })
                                    }
                                }
                                Text("Качество по мобильной сети (4G/5G)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = mobileQ == h, onClick = { AppSettings.setMobileQualityHeight(h) })
                                    }
                                }
                            }
                        }
                    }
                    item {
                        YtSectionTitle("Улучшение картинки (GPU)")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Оригинал", "auto" to "Кино", "sharp" to "Чёткость", "vivid" to "Яркий"),
                                    selectedId = aiMode,
                                    onSelect = { AppSettings.setAiEnhanceMode(it) }
                                )
                                AnimatedVisibility(visible = aiMode != "off", enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column(modifier = Modifier.padding(top = 6.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                            Text("${(aiStrength * 100f).roundToInt()}%", color = NothingColors.White, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = aiStrength,
                                            onValueChange = { AppSettings.setAiEnhanceStrength(it) },
                                            valueRange = 0.2f..1.0f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = liveAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "playback" -> {
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val bgPlayOn by AppSettings.backgroundPlaybackEnabled.collectAsState()
                val screenOffOn by AppSettings.screenOffPlaybackEnabled.collectAsState()
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
                SettingsSubPageScaffold(title = "Воспроизведение", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Фоновое воспроизведение",
                                subtitle = "Звук продолжает играть при выходе из приложения",
                                checked = bgPlayOn,
                                onCheckedChange = { AppSettings.setBackgroundPlaybackEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Играть с выключенным экраном",
                                subtitle = "Продолжать звук при блокировке телефона",
                                checked = screenOffOn,
                                onCheckedChange = { AppSettings.setScreenOffPlaybackEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Картинка в картинке (PiP)",
                                subtitle = "Маленькое окно поверх других приложений",
                                checked = pipOn,
                                onCheckedChange = { AppSettings.setPipEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Мини-плеер в приложении",
                                subtitle = "Сворачивает видео вниз при переходе по вкладкам",
                                checked = miniOn,
                                onCheckedChange = {
                                    AppSettings.setMiniPlayerEnabled(it)
                                    if (!it) onMiniPlayerDisabled()
                                }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Ночной режим звука",
                                subtitle = "Выравнивает тихую речь и приглушает резкие крики",
                                checked = nightAudio,
                                onCheckedChange = { AppSettings.setNightAudioEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Свайпы яркости и громкости",
                                subtitle = "В горизонтальном полном экране",
                                checked = swipeOn,
                                onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) }
                            )
                            if (swipeOn) {
                                CleanDivider()
                                CleanNavRow(
                                    icon = Icons.Rounded.Tune,
                                    title = "Зоны жестов и размер меню",
                                    onClick = onOpenGestureZones
                                )
                            }
                        }
                    }
                }
            }

            "subtitles" -> {
                val subSize by AppSettings.subtitleSizeSp.collectAsState()
                val subAlign by AppSettings.subtitleAlign.collectAsState()
                SettingsSubPageScaffold(title = "Субтитры", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Размер текста", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(12, 16, 20, 24, 28)) { sz ->
                                        NothingPillTag(text = "$sz", accent = subSize == sz, onClick = { AppSettings.setSubtitleSizeSp(sz) })
                                    }
                                }
                                Text("Выравнивание", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("left" to "Слева", "center" to "По центру", "right" to "Справа"),
                                    selectedId = subAlign,
                                    onSelect = { AppSettings.setSubtitleAlign(it) }
                                )
                            }
                        }
                    }
                }
            }

            "datasaver" -> {
                val dlWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
                SettingsSubPageScaffold(title = "Экономия трафика", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Скачивать только по Wi-Fi",
                                subtitle = "Очередь загрузок и автозагрузка ждут Wi-Fi",
                                checked = dlWifiOnly,
                                onCheckedChange = { AppSettings.setDownloadWifiOnly(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Лёгкий режим (Lite)",
                                subtitle = "Экономит трафик, батарею и оперативную память",
                                checked = liteMode,
                                onCheckedChange = { AppSettings.applyPerformancePreset(it) }
                            )
                        }
                    }
                }
            }

            "a11y" -> {
                val haptic by AppSettings.hapticProfile.collectAsState()
                SettingsSubPageScaffold(title = "Специальные возможности", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Тактильный отклик (вибрация)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Выкл", "soft" to "Мягкий", "standard" to "Обычный", "crisp" to "Чёткий"),
                                    selectedId = haptic,
                                    onSelect = {
                                        AppSettings.setHapticProfile(it)
                                        NothingHaptics.preview(it)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                SettingsSubPageScaffold(title = "О приложении", onBack = { page = "main" }) {
                    item {
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                Text("NothingTube", color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                Text("Версия v$appVersion", color = NothingColors.TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Свободный клиент YouTube для Android с встроенным обходом DPI, SponsorBlock, плавной сменой качества, фоновым звуком, офлайн-загрузкой и режимом «Смотреть вместе».",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeSettingsMainPage(
    appVersion: String,
    isLoggedIn: Boolean,
    confirmLogout: Boolean,
    onOpenPage: (String) -> Unit,
    onOpenBackupDialog: () -> Unit,
    onOpenCrashTracker: () -> Unit,
    onAccountClick: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val uiPreset by UiStyleManager.uiPreset.collectAsState()
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    val bugReports by CrashBugTracker.reports.collectAsState()
    val isLight = NothingColors.isLightTheme
    val modBadgeColor = Color(0xFF30D158)

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Настройки",
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp
                )
                Text(
                    text = "v$appVersion",
                    color = NothingColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }

        // Отдельный выделенный блок «Настройки мода»
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isLight) Color(0xFFEFF8F2) else Color(0xFF151C18),
                border = BorderStroke(1.dp, modBadgeColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .bounceClickable(scaleDown = 0.98f) { onOpenPage("mod") }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(modBadgeColor.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = modBadgeColor, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Настройки мода",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        )
                        val dpiTxt = if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode)
                        Text(
                            text = "${UiStyleManager.presetLabel(uiPreset)} • DPI: $dpiTxt • SponsorBlock",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = modBadgeColor, modifier = Modifier.size(20.dp))
                }
            }
        }

        item { YtFlatSectionHeader("Аккаунт") }
        item { YtFlatSettingRow(Icons.Rounded.Settings, "Общие", null) { onOpenPage("general") } }
        item {
            YtFlatSettingRow(
                icon = Icons.Rounded.Person,
                title = "Смена или настройка аккаунта",
                subtitle = when {
                    confirmLogout -> "Нажми ещё раз, чтобы выйти"
                    isLoggedIn -> "Аккаунт Google подключён"
                    else -> "Войти в Google"
                },
                accentSubtitle = confirmLogout || !isLoggedIn,
                onClick = onAccountClick
            )
        }
        item { YtFlatSettingRow(Icons.Rounded.Translate, "Языки", "Русская озвучка YouTube и перевод") { onOpenPage("languages") } }
        item { YtFlatSettingRow(Icons.Rounded.Timer, "Тайм-менеджмент", "Статистика просмотра и экономии") { onOpenPage("timemanagement") } }
        item { YtFlatSettingRow(Icons.Rounded.History, "Управление историей", "История просмотров и поиска") { onOpenPage("history") } }

        item { YtFlatDivider() }
        item { YtFlatSectionHeader("Настройки видео и аудио") }
        item {
            YtFlatSettingRow(
                icon = Icons.Rounded.VideoLibrary,
                title = "Качество",
                subtitle = "Wi-Fi: ${AppSettings.qualityHeightLabel(wifiQ)} • 4G: ${AppSettings.qualityHeightLabel(mobileQ)}"
            ) { onOpenPage("quality") }
        }
        item { YtFlatSettingRow(Icons.Rounded.PlayArrow, "Воспроизведение", "Фон, экран выкл., PiP, мини-плеер") { onOpenPage("playback") } }
        item { YtFlatSettingRow(Icons.Rounded.ClosedCaption, "Субтитры", "Размер и выравнивание") { onOpenPage("subtitles") } }
        item { YtFlatSettingRow(Icons.Rounded.Tune, "Экономия трафика", "Lite-режим и загрузка по Wi-Fi") { onOpenPage("datasaver") } }
        item { YtFlatSettingRow(Icons.Rounded.Headphones, "Специальные возможности", "Тактильный отклик") { onOpenPage("a11y") } }

        item { YtFlatDivider() }
        item { YtFlatSectionHeader("Справка и правила") }
        item {
            YtFlatSettingRow(
                icon = Icons.Rounded.BugReport,
                title = "Отчёты об ошибках",
                subtitle = if (bugReports.isNotEmpty()) "Записей: ${bugReports.size}" else "Ошибок нет",
                accentSubtitle = bugReports.any { it.level == "CRASH" },
                onClick = onOpenCrashTracker
            )
        }
        item { YtFlatSettingRow(Icons.Rounded.Download, "Резервная копия", "Экспорт и импорт настроек JSON", onClick = onOpenBackupDialog) }
        item {
            YtFlatSettingRow(
                icon = Icons.Rounded.Refresh,
                title = "Обновление приложения",
                subtitle = when {
                    updaterState.isChecking -> "Поиск обновлений..."
                    updaterState.availableRelease != null -> "Доступна ${updaterState.availableRelease!!.tagName}"
                    else -> "Проверить обновления"
                },
                accentSubtitle = updaterState.availableRelease != null,
                onClick = onUpdateClick
            )
        }
        item { YtFlatSettingRow(Icons.Rounded.Info, "О приложении", "NothingTube v$appVersion") { onOpenPage("about") } }
    }
}

@Composable
private fun YtFlatSectionHeader(title: String) {
    Text(
        text = title,
        color = NothingColors.White,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun YtFlatDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(0.8.dp)
            .background(if (NothingColors.isLightTheme) Color(0xFFE2E2EA) else Color(0x1CFFFFFF))
    )
}

@Composable
private fun YtFlatSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    accentSubtitle: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                NothingHaptics.tick()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NothingColors.White,
            modifier = Modifier.size(23.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = if (accentSubtitle) Color(0xFF30D158) else NothingColors.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun YtSectionTitle(title: String) {
    Text(
        text = title,
        color = NothingColors.TextMuted,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsSubPageScaffold(
    title: String,
    onBack: () -> Unit,
    pinnedHeader: (@Composable () -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(NothingColors.SurfaceElevated)
                    .border(0.8.dp, NothingColors.Border, CircleShape)
                    .bounceClickable(scaleDown = 0.92f, onClick = onBack)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = NothingColors.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (pinnedHeader != null) pinnedHeader()
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun CleanGroupedCard(content: @Composable ColumnScope.() -> Unit) {
    val isLight = NothingColors.isLightTheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isLight) NothingColors.Surface else Color(0xEB121217),
        border = BorderStroke(0.8.dp, if (isLight) NothingColors.Border else Color(0x1EFFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun CleanDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.6.dp)
            .background(if (NothingColors.isLightTheme) NothingColors.BorderSubtle else Color(0x16FFFFFF))
    )
}

@Composable
private fun CleanNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    swatchColor: Color? = null,
    accentValue: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(scaleDown = 0.985f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (NothingColors.isLightTheme) Color(0xFFEEEEF4) else Color(0x18FFFFFF))
        ) {
            Icon(icon, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.5.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (swatchColor != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            )
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                color = if (accentValue) NothingColors.Red else NothingColors.TextSecondary,
                fontWeight = if (accentValue) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 12.5.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CleanSwitchRow(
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
            .clickable {
                NothingHaptics.tick()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                NothingHaptics.tick()
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (!NothingColors.isLightTheme && NothingColors.Red.luminance() < 0.14f) Color(0xFF3EA6FF) else NothingColors.Red,
                uncheckedThumbColor = NothingColors.TextSecondary,
                uncheckedTrackColor = NothingColors.SurfaceElevated,
                uncheckedBorderColor = NothingColors.Border
            )
        )
    }
}

@Composable
private fun CleanActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.5.sp)
        }
        NothingPillTag(text = actionLabel, accent = false, onClick = onAction)
    }
}
