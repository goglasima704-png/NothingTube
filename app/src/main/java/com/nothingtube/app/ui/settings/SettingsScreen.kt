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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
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

private data class SettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val tint: Color,
    val target: String
)

private fun formatQualityShort(height: Int): String = when {
    height <= 0 -> "Авто"
    height >= 2160 -> "4K"
    height >= 1440 -> "2K"
    else -> "${height}p"
}

@Composable
fun SettingsScreen(
    appVersion: String,
    isLoggedIn: Boolean,
    onBack: (() -> Unit)? = null,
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
    val uiPreset by UiStyleManager.uiPreset.collectAsState()
    val isYtMode = uiPreset == "youtube"
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val liveAccent = rememberLiquidGlassAccentColor()
    val isLight = NothingColors.isLightTheme
    val primaryFg = if (isYtMode) (if (isLight) Color(0xFF0F0F0F) else Color(0xFFF5F5F7)) else NothingColors.TextPrimary
    val secondaryFg = if (isYtMode) (if (isLight) Color(0xFF606060) else Color(0xFF9A9AA4)) else NothingColors.TextSecondary
    val switchAccent = remember(liveAccent, isYtMode) {
        if (isYtMode) Color(0xFF3EA6FF) else liveAccent
    }

    var page by remember { mutableStateOf("main") }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(true) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var showAntiSpoilerDialog by remember { mutableStateOf(false) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var showCrashTracker by remember { mutableStateOf(false) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    BackHandler(enabled = page != "main" || searchQuery.isNotEmpty() || searchActive) {
        NothingHaptics.tick()
        when {
            page == "appearance" -> {
                page = "mod"
                statusNote = null
            }
            page != "main" -> {
                page = "main"
                confirmLogout = false
                statusNote = null
            }
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> searchActive = false
        }
    }

    val pickWallpaper = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { saveDownscaledWallpaper(context, uri) }
            if (saved != null) {
                AppSettings.setWallpaperPath(saved.absolutePath)
                if (UiStyleManager.uiPreset.value == "youtube") UiStyleManager.setUiPreset("nothing")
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
                val forward = initialState == "main" || (initialState == "mod" && targetState == "appearance")
                if (forward) {
                    (slideInHorizontally(tween(210, easing = glide)) { it / 6 } + fadeIn(tween(150)))
                        .togetherWith(slideOutHorizontally(tween(150, easing = glide)) { -it / 12 } + fadeOut(tween(110)))
                } else {
                    (slideInHorizontally(tween(210, easing = glide)) { -it / 6 } + fadeIn(tween(150)))
                        .togetherWith(slideOutHorizontally(tween(150, easing = glide)) { it / 12 } + fadeOut(tween(110)))
                }
            }
        },
        label = "unifiedSettingsNav",
        modifier = Modifier.fillMaxSize()
    ) { currentPage ->
        when (currentPage) {
            "main" -> UnifiedYouTubeSettingsMainPage(
                appVersion = appVersion,
                isYtMode = isYtMode,
                uiPreset = uiPreset,
                isLoggedIn = isLoggedIn,
                confirmLogout = confirmLogout,
                searchActive = searchActive,
                searchQuery = searchQuery,
                onToggleSearch = {
                    searchActive = !searchActive
                    if (!searchActive) searchQuery = ""
                },
                onSearchChange = { searchQuery = it },
                liveAccent = liveAccent,
                switchAccent = switchAccent,
                primaryFg = primaryFg,
                secondaryFg = secondaryFg,
                isLight = isLight,
                onBack = onBack,
                onOpenPage = { page = it; statusNote = null },
                onOpenDpi = onOpenDpiDialog,
                onOpenSponsorBlock = onOpenSponsorBlock,
                onOpenAntiSpoiler = { showAntiSpoilerDialog = true },
                onOpenUiCustomizer = onOpenUiCustomizer,
                onOpenPlayerCustomizer = onOpenPlayerOverlayCustomizer,
                onOpenBackup = onOpenBackupDialog,
                onOpenCodecs = { showCodecTestDialog = true },
                onOpenBugs = { showCrashTracker = true },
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
                val dpiMode by AppSettings.dpiBypassMode.collectAsState()
                val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
                val autoSkip by AppSettings.autoSkipAds.collectAsState()
                val sbEnabled by AppSettings.sbEnabled.collectAsState()
                val sbCats by AppSettings.sbCategories.collectAsState()
                val spoilerOn by ContentFilterManager.enabled.collectAsState()
                val spoilerWords by ContentFilterManager.blockedWords.collectAsState()
                val spoilerChannels by ContentFilterManager.blockedChannels.collectAsState()
                val livePreviewOn by AppSettings.feedLivePreviewEnabled.collectAsState()
                val antiClickbait by AppSettings.antiClickbaitEnabled.collectAsState()
                val autoDlFavOn by AppSettings.autoDownloadFavChannels.collectAsState()
                val autoDlFavList by AutoDownloadChannelsManager.channels.collectAsState()
                val targetFps by AppSettings.targetFps.collectAsState()
                val availFps by DisplayRefreshManager.availableTargets.collectAsState()

                SettingsSubPage(title = "Настройки мода", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Режим интерфейса", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "NothingTube", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text(
                                    text = when (uiPreset) {
                                        "youtube" -> "Официальный вид YouTube: чистая лента, плеер, профиль, меню и плоские настройки."
                                        "nothing" -> "Фирменный стиль NothingTube со стеклом, обоями, Ambilight и эффектами."
                                        else -> "Отдельная вкладка «Свой» — заготовка под твои будущие параметры."
                                    },
                                    color = secondaryFg,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Palette,
                                tint = Color(0xFF5E5CE6),
                                title = "Оформление и стиль",
                                subtitle = "Цвет акцента, обои, карточки, Ambilight и снег",
                                value = UiStyleManager.presetLabel(uiPreset),
                                swatchColor = liveAccent,
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = { page = "appearance" }
                            )
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Tune,
                                tint = Color(0xFF0A84FF),
                                title = "Панели и вкладки",
                                subtitle = "Порядок вкладок, позиция панели и скрытие",
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = onOpenUiCustomizer
                            )
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.VideoLibrary,
                                tint = Color(0xFFBF5AF2),
                                title = "Кнопки плеера и жесты",
                                subtitle = "Двойной тап, удержание, щипок и HUD",
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = onOpenPlayerOverlayCustomizer
                            )
                        }
                    }

                    item {
                        GroupLabel("Обход блокировок и реклама", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            val dpiLabel = if (vpnActive) "Через VPN" else AppSettings.dpiModeLabel(dpiMode)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Public,
                                tint = Color(0xFF30D158),
                                title = "Автопилот DPI",
                                subtitle = "Встроенный ByeDPI для Wi-Fi и 4G/5G + ручной выбор",
                                value = dpiLabel,
                                valueTint = if (vpnActive || dpiMode != "off") Color(0xFF30D158) else secondaryFg,
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = onOpenDpiDialog
                            )
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Автопропуск рекламы", "Реклама и спонсорские блоки", autoSkip, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoSkipAds(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Block,
                                tint = Color(0xFFFF453A),
                                title = "Категории SponsorBlock",
                                subtitle = "Спонсоры, интро, аутро, самореклама",
                                value = if (sbEnabled) "${sbCats.size} акт." else "Выкл",
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = onOpenSponsorBlock
                            )
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Block,
                                tint = Color(0xFFFF9F0A),
                                title = "Анти-спойлер",
                                subtitle = "Стоп-слова и чёрный список каналов",
                                value = if (!spoilerOn) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}",
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = { showAntiSpoilerDialog = true }
                            )
                        }
                    }

                    item {
                        GroupLabel("Умная лента и офлайн", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Живое превью в ленте", "Тихий запуск ролика внутри обложки", livePreviewOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setFeedLivePreviewEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Анти-кликбейт (DeArrow)", "Обычные заголовки и реальные кадры", antiClickbait, primaryFg, secondaryFg, switchAccent) { AppSettings.setAntiClickbaitEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Автозагрузка любимых каналов", "Новые видео каналов по Wi-Fi", autoDlFavOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoDownloadFavChannels(it) }
                            if (autoDlFavList.isNotEmpty()) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveActionRow("Выбрано каналов: ${autoDlFavList.size}", autoDlFavList.take(2).joinToString(", ") { it.name }, "Проверить", primaryFg, secondaryFg, isLight) {
                                    scope.launch {
                                        val n = AutoDownloadChannelsManager.syncNow(context, force = true)
                                        statusNote = if (n > 0) "В очереди: $n" else "Новых видео нет"
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GroupLabel("Оптимизация и диагностика", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Лёгкий режим (Lite)", "Меньше RAM и анимаций для экономии заряда", liteMode, primaryFg, secondaryFg, switchAccent) { AppSettings.applyPerformancePreset(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Частота кадров экрана", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(availFps) { hz ->
                                        AdaptiveChip(AppSettings.fpsLabel(hz), targetFps == hz, switchAccent, isLight, isYtMode) { AppSettings.setTargetFps(hz) }
                                    }
                                }
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Speed,
                                tint = Color(0xFF30D158),
                                title = "Тест кодеков устройства",
                                subtitle = "Аппаратные декодеры AV1, VP9, H.264, HDR",
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = { showCodecTestDialog = true }
                            )
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(
                                icon = Icons.Rounded.AutoAwesome,
                                tint = Color(0xFFBF5AF2),
                                title = "Мастер быстрой настройки",
                                subtitle = "Выбрать готовый профиль заново",
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = { AppSettings.setOnboardingCompleted(false) }
                            )
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                }
            }

            "appearance" -> {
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

                SettingsSubPage(title = "Оформление и стиль", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "mod" }) {
                    if (!isYtMode) {
                        item {
                            LiveAppearancePreviewCard(
                                previewMode = previewMode,
                                onChangeMode = { previewMode = it },
                                expanded = previewExpanded,
                                onToggleExpanded = { previewExpanded = !previewExpanded },
                                liveAccent = liveAccent,
                                isLight = isLight,
                                wallpaperPath = wallpaperPath,
                                wallpaperDim = wallpaperDim,
                                compactCards = compactCards,
                                miniStyle = miniStyle,
                                navStyle = if (customNav == "youtube") "dock" else customNav,
                                ambEnabled = ambEnabled,
                                ambIntensity = ambIntensity
                            )
                        }
                    }
                    item {
                        GroupLabel("Режим и тема", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "NothingTube", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text("Тема", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                                if (!isYtMode) {
                                    Text("Мини-плеер", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    SmoothSegmentedControl(
                                        options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                        selectedId = miniStyle,
                                        onSelect = { AppSettings.setMiniPlayerStyle(it) }
                                    )
                                }
                            }
                        }
                    }
                    if (uiPreset == "custom") {
                        item {
                            GroupLabel("Свой интерфейс", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                    Text("Вкладка «Свой» готова", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text("Сюда добавим твои собственные настройки отдельно от YouTube и NothingTube.", color = secondaryFg, fontSize = 12.5.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                    if (uiPreset == "nothing") {
                        item {
                            GroupLabel("Детали NothingTube", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                    Text("Карточки в ленте", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    SmoothSegmentedControl(
                                        options = listOf("cards" to "Плитки NothingTube", "youtube" to "Во всю ширину"),
                                        selectedId = customFeed,
                                        onSelect = { UiStyleManager.setCustomFeedStyle(it) }
                                    )
                                    Text("Нижняя панель", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    SmoothSegmentedControl(
                                        options = listOf("liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт", "youtube" to "YouTube"),
                                        selectedId = customNav,
                                        onSelect = { UiStyleManager.setCustomNavStyle(it) }
                                    )
                                }
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow("Компактные карточки ленты", "Больше видео на одном экране", compactCards, primaryFg, secondaryFg, switchAccent) { AppSettings.setCompactFeedCards(it) }
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow("Точечная сетка на фоне", null, customDots, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomDotGrid(it) }
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow("Верхнее свечение в ленте", null, customGlow, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomTopGlow(it) }
                            }
                        }
                        item {
                            GroupLabel("Акцентный цвет", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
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
                            val customTextOn by AppSettings.customTextColorEnabled.collectAsState()
                            val customTextArgb by AppSettings.customTextArgb.collectAsState()
                            GroupLabel("Цвет текста", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                AdaptiveSwitchRow(
                                    title = "Свой цвет текста",
                                    subtitle = "Красит заголовки и подписи в интерфейсе NothingTube",
                                    checked = customTextOn,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg,
                                    accent = switchAccent,
                                    onCheckedChange = { AppSettings.setCustomTextColorEnabled(it) }
                                )
                                AnimatedVisibility(visible = customTextOn, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column {
                                        AdaptiveDivider(isYtMode, isLight, indented = false)
                                        Box(modifier = Modifier.padding(14.dp)) {
                                            FullColorPalettePicker(
                                                selectedAccentId = "custom",
                                                currentArgb = customTextArgb,
                                                liveColor = Color(customTextArgb),
                                                onPickCustomArgb = { AppSettings.setCustomTextArgb(it) },
                                                onSelectPreset = {},
                                                showPresets = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            GroupLabel("Обои и эффекты", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(switchAccent)
                                            .bounceClickable(scaleDown = 0.96f) { pickWallpaper.launch("image/*") }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text(
                                            text = if (hasWall) "Сменить обои" else "Выбрать обои из галереи",
                                            color = if (switchAccent.luminance() > 0.72f) Color(0xFF0F0F0F) else Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    if (hasWall) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isLight) Color(0xFFEEEEF2) else Color(0xFF26262E))
                                                .bounceClickable(scaleDown = 0.92f) {
                                                    try { File(wallpaperPath).delete() } catch (_: Throwable) {}
                                                    AppSettings.setWallpaperPath("")
                                                    statusNote = "Обои удалены"
                                                }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (hasWall) {
                                    Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Затемнение обоев", color = secondaryFg, fontSize = 12.5.sp)
                                            Text("${(wallpaperDim * 100f).roundToInt()}%", color = primaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(value = wallpaperDim, onValueChange = { AppSettings.setWallpaperDim(it) }, valueRange = 0.25f..0.92f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                    }
                                }
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow("Подсветка Ambilight", "Мягкое свечение вокруг видео", ambEnabled, primaryFg, secondaryFg, switchAccent) {
                                    previewMode = "player"
                                    AppSettings.setAmbilightEnabled(it)
                                }
                                AnimatedVisibility(visible = ambEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column {
                                        AdaptiveDivider(isYtMode, isLight, indented = false)
                                        AdaptiveSwitchRow("Живые кадры Ambilight", "Переливание в реальном времени", ambLive, primaryFg, secondaryFg, switchAccent) { AppSettings.setAmbilightLiveMode(it) }
                                        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp)) {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text("Яркость подсветки", color = secondaryFg, fontSize = 12.5.sp)
                                                Text("${(ambIntensity * 100f).roundToInt()}%", color = primaryFg, fontSize = 12.5.sp)
                                            }
                                            Slider(value = ambIntensity, onValueChange = { AppSettings.setAmbilightIntensity(it) }, valueRange = 0.15f..1.0f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                        }
                                    }
                                }
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow("Новогодний снег", "Снегопад и сугробы", newYearMode, primaryFg, secondaryFg, switchAccent) { AppSettings.setNewYearModeEnabled(it) }
                                AnimatedVisibility(visible = newYearMode, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column {
                                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            SnowSettingsPreviewCard(snowIntensity, snowSpeed, snowOverContent, liteMode, switchAccent)
                                        }
                                        AdaptiveSwitchRow("Не перекрывать видео", "Снег остаётся только на фоне", !snowOverContent, primaryFg, secondaryFg, switchAccent) { AppSettings.setSnowOverContent(!it) }
                                        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text("Интенсивность", color = secondaryFg, fontSize = 12.5.sp)
                                                Text("${(snowIntensity * 100f).roundToInt()}%", color = primaryFg, fontSize = 12.5.sp)
                                            }
                                            Slider(value = snowIntensity, onValueChange = { AppSettings.setSnowIntensity(it) }, valueRange = 0.2f..1.5f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text("Скорость", color = secondaryFg, fontSize = 12.5.sp)
                                                Text(String.format(Locale.US, "%.1fx", snowSpeed), color = primaryFg, fontSize = 12.5.sp)
                                            }
                                            Slider(value = snowSpeed, onValueChange = { AppSettings.setSnowSpeed(it) }, valueRange = 0.35f..2.0f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                        }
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
                SettingsSubPage(title = "Общие", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Оформление", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Тема", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                            }
                        }
                    }
                    item {
                        GroupLabel("Поведение", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Спрашивать при открытии ссылок", "Выбор между NothingTube и YouTube", askLinks, primaryFg, secondaryFg, switchAccent) { AppSettings.setAskBeforeOpeningLinks(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Анимация запуска", null, startupAnim, primaryFg, secondaryFg, switchAccent) { AppSettings.setStartupAnimationEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Плавные переходы вкладок", null, tabTrans, primaryFg, secondaryFg, switchAccent) { AppSettings.setTabTransitionsEnabled(it) }
                        }
                    }
                }
            }

            "languages" -> {
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                SettingsSubPage(title = "Языки", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Озвучка и перевод видео", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Русская озвучка YouTube", "Автоматически выбирать русскую дорожку", autoYtRu, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoYtRuDub(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Озвучка Яндекса (VOT)", "Перевод голосом, если у видео нет русского дубляжа", allowVot, primaryFg, secondaryFg, switchAccent) { AppSettings.setAllowYandexVotFallback(it) }
                        }
                    }
                }
            }

            "timemanagement" -> {
                val stats by UsageStatsManager.stats.collectAsState()
                SettingsSubPage(title = "Тайм-менеджмент", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Статистика просмотра", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveActionRow("Время в приложении", UsageStatsManager.formatDurationRu(stats.totalAppSec), "Сброс", primaryFg, secondaryFg, isLight) {
                                UsageStatsManager.resetStats()
                                NothingHaptics.confirm()
                                statusNote = "Статистика сброшена"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("Время просмотра видео", UsageStatsManager.formatDurationRu(stats.totalWatchSec), "OK", primaryFg, secondaryFg, isLight) {}
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("Сэкономлено SponsorBlock", UsageStatsManager.formatDurationRu(stats.sponsorSavedSec), "OK", primaryFg, secondaryFg, isLight) {}
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                }
            }

            "history" -> {
                val hist by WatchHistoryManager.history.collectAsState()
                val searchHist by WatchHistoryManager.searchHistory.collectAsState()
                SettingsSubPage(title = "Управление историей", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("История", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveActionRow("История просмотров", "Видео: ${hist.size}", "Очистить", primaryFg, secondaryFg, isLight) {
                                WatchHistoryManager.clearHistory()
                                NothingHaptics.confirm()
                                statusNote = "История просмотров очищена"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("История поиска", "Запросов: ${searchHist.size}", "Очистить", primaryFg, secondaryFg, isLight) {
                                WatchHistoryManager.clearSearchHistory()
                                NothingHaptics.confirm()
                                statusNote = "История поиска очищена"
                            }
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                }
            }

            "privacy" -> {
                SettingsSubPage(title = "Конфиденциальность и кэш", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Память и сетевые кэши", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveActionRow("Кэш обложек", String.format(Locale.US, "%.1f МБ", cacheMb), "Очистить", primaryFg, secondaryFg, isLight) {
                                NothingImageLoader.clearAllCaches(context)
                                cacheMb = 0.0
                                NothingHaptics.confirm()
                                statusNote = "Кэш обложек очищен"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("Кэш потоков и DNS", "Сброс сетевых соединений и адресов", "Сбросить", primaryFg, secondaryFg, isLight) {
                                YouTubeRepository.clearStreamCache()
                                NothingDpiProxy.clearDnsCache()
                                SponsorBlockApi.clearCache()
                                NetworkClient.evictAllConnections(prewarm = true)
                                NothingHaptics.confirm()
                                statusNote = "Сетевые кэши сброшены"
                            }
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                }
            }

            "quality" -> {
                val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                SettingsSubPage(title = "Качество", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Предпочитаемое разрешение", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("По Wi-Fi", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        AdaptiveChip(lbl, wifiQ == h, switchAccent, isLight, isYtMode) { AppSettings.setWifiQualityHeight(h) }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("По мобильной сети", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                        AdaptiveChip(lbl, mobileQ == h, switchAccent, isLight, isYtMode) { AppSettings.setMobileQualityHeight(h) }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        GroupLabel("Улучшение картинки (GPU)", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Оригинал", "auto" to "Кино", "sharp" to "Чёткость", "vivid" to "Яркий"),
                                    selectedId = aiMode,
                                    onSelect = { AppSettings.setAiEnhanceMode(it) }
                                )
                                if (aiMode != "off") {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Интенсивность", color = secondaryFg, fontSize = 12.5.sp)
                                        Text("${(aiStrength * 100f).roundToInt()}%", color = primaryFg, fontSize = 12.5.sp)
                                    }
                                    Slider(value = aiStrength, onValueChange = { AppSettings.setAiEnhanceStrength(it) }, valueRange = 0.2f..1.0f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                }
                            }
                        }
                    }
                }
            }

            "playback" -> {
                val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
                val screenOff by AppSettings.screenOffPlaybackEnabled.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
                SettingsSubPage(title = "Воспроизведение", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Фон и окна", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Фоновый звук", "Продолжать при сворачивании приложения", bgPlay, primaryFg, secondaryFg, switchAccent) { AppSettings.setBackgroundPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("С выключенным экраном", "Не ставить на паузу при блокировке", screenOff, primaryFg, secondaryFg, switchAccent) { AppSettings.setScreenOffPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Картинка в картинке (PiP)", "Маленькое окно поверх других приложений", pipOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setPipEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Мини-плеер", "Сворачивать видео внутри приложения", miniOn, primaryFg, secondaryFg, switchAccent) {
                                AppSettings.setMiniPlayerEnabled(it)
                                if (!it) onMiniPlayerDisabled()
                            }
                        }
                    }
                    item {
                        GroupLabel("Звук и жесты", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Ночной режим звука", "Сглаживает резкие перепады громкости", nightAudio, primaryFg, secondaryFg, switchAccent) { AppSettings.setNightAudioEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Свайпы яркости и громкости", "В горизонтальном полном экране", swipeOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setSwipeGesturesEnabled(it) }
                            if (swipeOn) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveNavRow(
                                    icon = Icons.Rounded.Tune,
                                    tint = Color(0xFF0A84FF),
                                    title = "Зоны жестов и масштаб",
                                    isYtMode = isYtMode,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg,
                                    isLight = isLight,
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
                SettingsSubPage(title = "Субтитры", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Внешний вид субтитров", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Размер текста", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(12, 16, 20, 24, 28)) { sz ->
                                        AdaptiveChip("${sz}sp", subSize == sz, switchAccent, isLight, isYtMode) { AppSettings.setSubtitleSizeSp(sz) }
                                    }
                                }
                                Text("Выравнивание", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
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
                SettingsSubPage(title = "Экономия трафика", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Скачивать только по Wi-Fi", "Очередь загрузок и автозагрузка ждут Wi-Fi", dlWifiOnly, primaryFg, secondaryFg, switchAccent) { AppSettings.setDownloadWifiOnly(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Лёгкий режим (Lite)", "Экономит трафик, батарею и оперативную память", liteMode, primaryFg, secondaryFg, switchAccent) { AppSettings.applyPerformancePreset(it) }
                        }
                    }
                }
            }

            "a11y" -> {
                val haptic by AppSettings.hapticProfile.collectAsState()
                SettingsSubPage(title = "Специальные возможности", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Отклик", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Тактильный отклик (вибрация)", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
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
                SettingsSubPage(title = "О приложении", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                Text("NothingTube", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                Text("Версия v$appVersion", color = secondaryFg, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Свободный клиент YouTube для Android с обходом DPI, SponsorBlock, плавной сменой качества, фоновым звуком, докачкой и режимом «Смотреть вместе».",
                                    color = secondaryFg,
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
private fun UnifiedYouTubeSettingsMainPage(
    appVersion: String,
    isYtMode: Boolean,
    uiPreset: String,
    isLoggedIn: Boolean,
    confirmLogout: Boolean,
    searchActive: Boolean,
    searchQuery: String,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    liveAccent: Color,
    switchAccent: Color,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onBack: (() -> Unit)?,
    onOpenPage: (String) -> Unit,
    onOpenDpi: () -> Unit,
    onOpenSponsorBlock: () -> Unit,
    onOpenAntiSpoiler: () -> Unit,
    onOpenUiCustomizer: () -> Unit,
    onOpenPlayerCustomizer: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenCodecs: () -> Unit,
    onOpenBugs: () -> Unit,
    onAccountClick: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    val bugReports by CrashBugTracker.reports.collectAsState()

    val ytBg = if (isLight) Color.White else Color(0xFF0F0F0F)
    val ytDiv = if (isLight) Color(0xFFE5E5E5) else Color(0xFF272727)
    val dpiShort = if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode)
    val modBadgeCol = if (isYtMode) Color(0xFF3EA6FF) else (if (liveAccent.luminance() < 0.16f) Color(0xFF30D158) else liveAccent)

    val searchItems = remember {
        listOf(
            SettingsSearchEntry("Настройки мода", "Режим YouTube/NothingTube/Свой, DPI, SponsorBlock, оформление", "мод dpi vpn обход sponsorblock реклама обои цвет снег стиль youtube nothingtube", Icons.Rounded.AutoAwesome, Color(0xFF30D158), "mod"),
            SettingsSearchEntry("Оформление и стиль", "Цвет акцента, обои, Ambilight, снег", "тема цвет обои снег ambilight интерфейс", Icons.Rounded.Palette, Color(0xFF5E5CE6), "appearance"),
            SettingsSearchEntry("Автопилот DPI", "Обход без VPN для Wi-Fi и 4G/5G", "dpi byedpi блокировка сеть", Icons.Rounded.Public, Color(0xFF30D158), "act:dpi"),
            SettingsSearchEntry("Панели и вкладки", "Порядок вкладок и позиция панели", "вкладки панель навигация", Icons.Rounded.Tune, Color(0xFF0A84FF), "act:ui"),
            SettingsSearchEntry("Кнопки плеера и жесты", "Двойной тап, удержание, щипок", "плеер жесты кнопки тап щипок", Icons.Rounded.VideoLibrary, Color(0xFFBF5AF2), "act:player"),
            SettingsSearchEntry("Общие", "Тема, ссылки, анимации", "общие тема ссылки анимация", Icons.Rounded.Settings, Color(0xFF8E8E93), "general"),
            SettingsSearchEntry("Языки", "Русская озвучка YouTube и перевод Яндекса", "язык озвучка перевод яндекс дубляж", Icons.Rounded.Translate, Color(0xFF5AC8FA), "languages"),
            SettingsSearchEntry("Тайм-менеджмент", "Статистика просмотра и экономии", "время статистика тайм", Icons.Rounded.Timer, Color(0xFFFF9F0A), "timemanagement"),
            SettingsSearchEntry("Управление историей", "История просмотров и поиска", "история просмотры поиск очистить", Icons.Rounded.History, Color(0xFF8E8E93), "history"),
            SettingsSearchEntry("Конфиденциальность и кэш", "Очистка кэша обложек, потоков и DNS", "кэш dns конфиденциальность память", Icons.Rounded.Lock, Color(0xFF8E8E93), "privacy"),
            SettingsSearchEntry("Качество", "Wi-Fi, 4G/5G и улучшение картинки", "качество 4k 1080p wifi 4g gpu", Icons.Rounded.PlayArrow, Color(0xFFFF9F0A), "quality"),
            SettingsSearchEntry("Воспроизведение", "Фон, экран выкл., PiP, мини-плеер", "фон экран pip миниплеер ночной свайпы", Icons.Rounded.Headphones, Color(0xFF0A84FF), "playback"),
            SettingsSearchEntry("Субтитры", "Размер и выравнивание", "субтитры титры размер", Icons.Rounded.ClosedCaption, Color(0xFF5AC8FA), "subtitles"),
            SettingsSearchEntry("Экономия трафика", "Загрузка по Wi-Fi и Lite-режим", "трафик wifi lite экономия", Icons.Rounded.Tune, Color(0xFF30D158), "datasaver"),
            SettingsSearchEntry("Специальные возможности", "Тактильный отклик", "вибрация отклик доступность", Icons.Rounded.Headphones, Color(0xFF5E5CE6), "a11y"),
            SettingsSearchEntry("Тест кодеков устройства", "AV1, VP9, H.264, HDR", "кодек av1 vp9 hdr тест", Icons.Rounded.Speed, Color(0xFF30D158), "act:codecs"),
            SettingsSearchEntry("Резервная копия", "Экспорт и импорт настроек JSON", "бэкап json экспорт импорт", Icons.Rounded.Download, Color(0xFF0A84FF), "act:backup"),
            SettingsSearchEntry("Обновление приложения", "Проверить релизы на GitHub", "обновление ota версия", Icons.Rounded.Refresh, Color(0xFF34C759), "act:update")
        )
    }
    val q = searchQuery.trim()
    val found = remember(q) {
        if (q.isBlank()) emptyList()
        else searchItems.filter { it.title.contains(q, true) || it.subtitle.contains(q, true) || it.keywords.contains(q, true) }
    }

    fun openSearchTarget(t: String) {
        when (t) {
            "act:dpi" -> onOpenDpi()
            "act:sb" -> onOpenSponsorBlock()
            "act:spoiler" -> onOpenAntiSpoiler()
            "act:ui" -> onOpenUiCustomizer()
            "act:player" -> onOpenPlayerCustomizer()
            "act:backup" -> onOpenBackup()
            "act:codecs" -> onOpenCodecs()
            "act:bugs" -> onOpenBugs()
            "act:update" -> onUpdateClick()
            else -> onOpenPage(t)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isYtMode) Modifier.background(ytBg).navigationBarsPadding() else Modifier)
    ) {
        // Шапка настроек
        if (isYtMode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                if (onBack != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(42.dp).clip(CircleShape).clickable {
                            NothingHaptics.tick()
                            if (searchActive) onToggleSearch() else onBack()
                        }
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(22.dp))
                    }
                }
                if (searchActive) {
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        if (searchQuery.isEmpty()) Text("Поиск настроек", color = secondaryFg, fontSize = 16.sp)
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = primaryFg, fontSize = 16.sp),
                            cursorBrush = SolidColor(Color(0xFF3EA6FF)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = primaryFg, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Text(
                        text = "Настройки",
                        color = primaryFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f).padding(start = 6.dp)
                    )
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).clickable { NothingHaptics.tick(); onToggleSearch() }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = primaryFg, modifier = Modifier.size(22.dp))
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Настройки",
                        color = primaryFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                    val hasUpd = updaterState.availableRelease != null
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (hasUpd) Color(0x2830D158) else if (isLight) Color(0xFFE8E8EE) else Color(0xFF1C1C24))
                            .clickable(onClick = onUpdateClick)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (hasUpd) "Обновление" else "v$appVersion",
                            color = if (hasUpd) Color(0xFF30D158) else secondaryFg,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val searchFill = if (isLight) Color(0xFFEAEBF0) else Color(0xE01A1A22)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(searchFill)
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) Text("Поиск настроек", color = secondaryFg, fontSize = 14.sp, maxLines = 1)
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = primaryFg, fontSize = 14.sp),
                            cursorBrush = SolidColor(switchAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = secondaryFg, modifier = Modifier.size(18.dp).clickable { onSearchChange("") })
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = if (isYtMode) 0.dp else 16.dp,
                end = if (isYtMode) 0.dp else 16.dp,
                top = 6.dp,
                bottom = if (isYtMode) 36.dp else 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isYtMode) 0.dp else 14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            if (q.isNotEmpty()) {
                item {
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        if (found.isEmpty()) {
                            Text("Ничего не найдено", color = secondaryFg, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                        } else {
                            found.forEachIndexed { idx, entry ->
                                if (idx > 0 && !isYtMode) InsetDivider(isLight)
                                AdaptiveNavRow(
                                    icon = entry.icon,
                                    tint = entry.tint,
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    isYtMode = isYtMode,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg,
                                    isLight = isLight,
                                    onClick = { openSearchTarget(entry.target) }
                                )
                            }
                        }
                    }
                }
            } else {
                // В САМОМ ВЕРХУ — НАСТРОЙКИ МОДА (в стиле TikTok++ / ReVanced)
                item {
                    if (isYtMode) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        NothingHaptics.tick()
                                        onOpenPage("mod")
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF3EA6FF), modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Настройки мода", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "DPI: $dpiShort · ${if (sbEnabled) "SponsorBlock" else "Без SB"} · Стиль",
                                        color = secondaryFg,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(20.dp))
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(ytDiv))
                        }
                    } else Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isLight) Color(0xFAFFFFFF) else Color(0xEB151822),
                        border = BorderStroke(0.9.dp, modBadgeCol.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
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
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(modBadgeCol.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = modBadgeCol, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Настройки мода",
                                    color = primaryFg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${UiStyleManager.presetLabel(uiPreset)} · DPI: $dpiShort · ${if (sbEnabled) "SponsorBlock" else "Без SB"}",
                                    color = secondaryFg,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = modBadgeCol, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // РАЗДЕЛ 1: АККАУНТ (оригинальный YouTube)
                item {
                    GroupLabel("Аккаунт", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        AdaptiveNavRow(Icons.Rounded.Settings, Color(0xFF8E8E93), "Общие", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("general") }
                        if (!isYtMode) InsetDivider(isLight)
                        val accSub = when {
                            confirmLogout -> "Нажмите ещё раз, чтобы выйти"
                            isLoggedIn -> "Аккаунт Google подключён"
                            else -> "Войти в Google"
                        }
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Person,
                            tint = Color(0xFF4285F4),
                            title = "Смена или настройка аккаунта",
                            subtitle = if (isYtMode) accSub else null,
                            value = if (!isYtMode) (if (confirmLogout) "Выйти?" else if (isLoggedIn) "Подключён" else "Войти") else null,
                            valueTint = if (confirmLogout) Color(0xFFFF453A) else if (isLoggedIn) Color(0xFF30D158) else switchAccent,
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = if (isYtMode && confirmLogout) Color(0xFFFF453A) else secondaryFg,
                            isLight = isLight,
                            onClick = onAccountClick
                        )
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Translate, Color(0xFF5AC8FA), "Языки", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("languages") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Timer, Color(0xFFFF9F0A), "Тайм-менеджмент", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("timemanagement") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.History, Color(0xFF8E8E93), "Управление историей", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("history") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Lock, Color(0xFF5E5CE6), "Конфиденциальность и кэш", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("privacy") }
                    }
                }

                if (isYtMode) {
                    item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(ytDiv)) }
                }

                // РАЗДЕЛ 2: НАСТРОЙКИ ВИДЕО И АУДИО (оригинальный YouTube)
                item {
                    GroupLabel("Настройки видео и аудио", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        AdaptiveNavRow(
                            icon = Icons.Rounded.VideoLibrary,
                            tint = Color(0xFFFF9F0A),
                            title = "Качество",
                            value = "${formatQualityShort(wifiQ)} · ${formatQualityShort(mobileQ)}",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight,
                            onClick = { onOpenPage("quality") }
                        )
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.PlayArrow, Color(0xFF0A84FF), "Воспроизведение", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("playback") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.ClosedCaption, Color(0xFF5AC8FA), "Субтитры", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("subtitles") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Tune, Color(0xFF30D158), "Экономия трафика", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("datasaver") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Headphones, Color(0xFFBF5AF2), "Специальные возможности", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("a11y") }
                    }
                }

                if (isYtMode) {
                    item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(ytDiv)) }
                }

                // РАЗДЕЛ 3: СПРАВКА И ПРАВИЛА (оригинальный YouTube)
                item {
                    GroupLabel("Справка и правила", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        AdaptiveNavRow(Icons.Rounded.Download, Color(0xFF0A84FF), "Резервная копия", null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenBackup)
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.BugReport,
                            tint = Color(0xFFFF9F0A),
                            title = "Отчёты об ошибках",
                            value = if (bugReports.isNotEmpty()) "${bugReports.size}" else null,
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight,
                            onClick = onOpenBugs
                        )
                        if (!isYtMode) InsetDivider(isLight)
                        val hasUpd = updaterState.availableRelease != null
                        val updSub = when {
                            updaterState.isChecking -> "Проверка..."
                            hasUpd -> "Доступна ${updaterState.availableRelease!!.tagName}"
                            !updaterState.errorMessage.isNullOrBlank() -> updaterState.errorMessage
                            !updaterState.statusMessage.isNullOrBlank() -> updaterState.statusMessage
                            else -> null
                        }
                        val updTint = when {
                            hasUpd -> Color(0xFF30D158)
                            !updaterState.errorMessage.isNullOrBlank() -> Color(0xFFFF453A)
                            else -> secondaryFg
                        }
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Refresh,
                            tint = Color(0xFF34C759),
                            title = "Обновление приложения",
                            subtitle = updSub,
                            value = if (!isYtMode) (if (hasUpd) "Скачать" else if (updaterState.isChecking) "..." else null) else null,
                            valueTint = updTint,
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = if (isYtMode) updTint else secondaryFg,
                            isLight = isLight,
                            onClick = onUpdateClick
                        )
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Info,
                            tint = Color(0xFF8E8E93),
                            title = "О приложении",
                            subtitle = if (isYtMode) "NothingTube v$appVersion" else null,
                            value = if (!isYtMode) "v$appVersion" else null,
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight,
                            onClick = { onOpenPage("about") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(title: String, color: Color, isYtMode: Boolean, boldYt: Boolean = false) {
    Text(
        text = title,
        color = color,
        fontWeight = if (isYtMode && boldYt) FontWeight.Bold else if (isYtMode) FontWeight.SemiBold else FontWeight.Medium,
        fontSize = if (isYtMode && boldYt) 18.sp else if (isYtMode) 13.5.sp else 12.5.sp,
        modifier = Modifier.padding(
            start = if (isYtMode) 16.dp else 12.dp,
            top = if (isYtMode) 12.dp else 0.dp,
            bottom = 6.dp
        )
    )
}

@Composable
private fun AdaptiveGroupContainer(isYtMode: Boolean, isLight: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (isYtMode) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    } else {
        InsetGroupCard(isLight, content)
    }
}

@Composable
private fun AdaptiveDivider(isYtMode: Boolean, isLight: Boolean, indented: Boolean = true) {
    if (isYtMode) {
        Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(if (isLight) Color(0xFFE5E5E5) else Color(0xFF242424)))
    } else {
        InsetDivider(isLight, indented)
    }
}

@Composable
private fun InsetGroupCard(isLight: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val fill = if (isLight) Color(0xFAFFFFFF) else Color(0xEB15151B)
    val borderBrush = Brush.verticalGradient(
        listOf(
            if (isLight) Color(0xFFE2E2EC) else Color(0x20FFFFFF),
            if (isLight) Color(0xFFEAEAF2) else Color(0x0AFFFFFF)
        )
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = fill,
        border = BorderStroke(0.65.dp, borderBrush),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun InsetDivider(isLight: Boolean, indented: Boolean = true) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 60.dp else 16.dp, end = 16.dp)
            .height(0.55.dp)
            .background(if (isLight) Color(0xFFE8E8F0) else Color(0x16FFFFFF))
    )
}

@Composable
private fun AdaptiveNavRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueTint: Color? = null,
    swatchColor: Color? = null,
    isYtMode: Boolean,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onClick: () -> Unit
) {
    val resolvedValTint = valueTint ?: secondaryFg
    if (isYtMode) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    NothingHaptics.tick()
                    onClick()
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = primaryFg, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = primaryFg, fontWeight = FontWeight.Normal, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, color = secondaryFg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!value.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(value, color = resolvedValTint, fontSize = 13.sp, maxLines = 1, softWrap = false)
            }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    NothingHaptics.tick()
                    onClick()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tint.copy(alpha = if (isLight) 0.14f else 0.18f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(subtitle, color = secondaryFg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (swatchColor != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(swatchColor).border(0.8.dp, Color.White.copy(alpha = 0.6f), CircleShape))
            }
            if (!value.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(value, color = resolvedValTint, fontWeight = FontWeight.Normal, fontSize = 13.sp, maxLines = 1, softWrap = false)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AdaptiveSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    primaryFg: Color,
    secondaryFg: Color,
    accent: Color,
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
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = secondaryFg, fontSize = 12.sp, lineHeight = 15.5.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                NothingHaptics.tick()
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (accent.luminance() > 0.72f) Color(0xFF111116) else Color.White,
                checkedTrackColor = accent,
                checkedBorderColor = if (accent.luminance() < 0.16f) Color(0x70FFFFFF) else Color.Transparent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                uncheckedTrackColor = secondaryFg.copy(alpha = 0.25f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun AdaptiveActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onAction: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = secondaryFg, fontSize = 12.sp, lineHeight = 15.5.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isLight) Color(0xFFECECF2) else Color(0xFF262630))
                .bounceClickable(scaleDown = 0.95f, onClick = onAction)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(actionLabel, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun AdaptiveChip(
    label: String,
    selected: Boolean,
    accent: Color,
    isLight: Boolean,
    isYtMode: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        isYtMode && selected && isLight -> Color(0xFF0F0F0F)
        isYtMode && selected -> Color.White
        isYtMode && isLight -> Color(0xFFEEEEEE)
        isYtMode -> Color(0xFF272727)
        selected -> accent
        isLight -> Color(0xFFECECF2)
        else -> Color(0xFF23232C)
    }
    val fg = when {
        isYtMode && selected && isLight -> Color.White
        isYtMode && selected -> Color(0xFF0F0F0F)
        selected && accent.luminance() > 0.72f -> Color(0xFF111116)
        selected -> Color.White
        isLight -> Color(0xFF111116)
        else -> Color(0xFFEAEAF0)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(if (isYtMode) 8.dp else 10.dp))
            .background(bg)
            .bounceClickable(scaleDown = 0.95f, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(label, color = fg, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SettingsSubPage(
    title: String,
    isYtMode: Boolean,
    primaryFg: Color,
    isLight: Boolean,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    val ytBg = if (isLight) Color.White else Color(0xFF0F0F0F)
    val ytDiv = if (isLight) Color(0xFFE5E5E5) else Color(0xFF242424)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isYtMode) Modifier.background(ytBg).navigationBarsPadding() else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isYtMode) 8.dp else 14.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isYtMode) 40.dp else 36.dp)
                    .clip(CircleShape)
                    .then(
                        if (isYtMode) Modifier
                        else Modifier
                            .background(if (isLight) Color(0xFFECECF2) else Color(0xE01C1C24))
                            .border(0.6.dp, if (isLight) Color(0xFFDDDDE6) else Color(0x20FFFFFF), CircleShape)
                    )
                    .bounceClickable(scaleDown = 0.92f, onClick = onBack)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(if (isYtMode) 22.dp else 18.dp))
            }
            Text(
                text = title,
                color = primaryFg,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isYtMode) {
            Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(ytDiv))
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = if (isYtMode) 0.dp else 16.dp,
                end = if (isYtMode) 0.dp else 16.dp,
                top = 6.dp,
                bottom = if (isYtMode) 36.dp else 152.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isYtMode) 6.dp else 14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = content
        )
    }
}
