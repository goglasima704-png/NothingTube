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

private data class NativeSearchEntry(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val target: String
)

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
    val isLight = NothingColors.isLightTheme
    val screenBackdrop = if (isLight) Color(0xF5FFFFFF) else Color(0xEC0F0F0F)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color(0xFFF1F1F1)
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFF9E9E9E)
    val dividerCol = if (isLight) Color(0xFFE5E5EA) else Color(0xFF242424)
    val controlAccent = remember(liveAccent, isLight) {
        if (!isLight && liveAccent.luminance() < 0.16f) Color(0xFF3EA6FF)
        else if (isLight && liveAccent.luminance() > 0.78f) Color(0xFF0F0F0F)
        else liveAccent
    }

    var page by remember { mutableStateOf("main") }
    var searchQuery by remember { mutableStateOf("") }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var showAntiSpoilerDialog by remember { mutableStateOf(false) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var showCrashTracker by remember { mutableStateOf(false) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    BackHandler(enabled = page != "main" || searchQuery.isNotEmpty()) {
        NothingHaptics.tick()
        if (page != "main") {
            page = "main"
            confirmLogout = false
            statusNote = null
        } else {
            searchQuery = ""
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

    Box(modifier = Modifier.fillMaxSize().background(screenBackdrop)) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (liteMode) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    if (initialState == "main") {
                        (slideInHorizontally(tween(210, easing = glide)) { it / 6 } + fadeIn(tween(150)))
                            .togetherWith(slideOutHorizontally(tween(160, easing = glide)) { -it / 12 } + fadeOut(tween(110)))
                    } else {
                        (slideInHorizontally(tween(210, easing = glide)) { -it / 6 } + fadeIn(tween(150)))
                            .togetherWith(slideOutHorizontally(tween(160, easing = glide)) { it / 12 } + fadeOut(tween(110)))
                    }
                }
            },
            label = "cleanSettingsNav",
            modifier = Modifier.fillMaxSize()
        ) { currentPage ->
            when (currentPage) {
                "main" -> NativeSettingsMainList(
                    appVersion = appVersion,
                    isLoggedIn = isLoggedIn,
                    confirmLogout = confirmLogout,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    dividerCol = dividerCol,
                    accent = controlAccent,
                    isLight = isLight,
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

                "appearance" -> {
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

                    NativeSubPage(title = "Интерфейс и оформление", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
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
                                ambIntensity = ambIntensity,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        item {
                            NativeGroupTitle("Режим интерфейса", secondaryFg)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "Glass", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text("Тема", color = secondaryFg, fontSize = 13.sp)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                                Text("Мини-плеер", color = secondaryFg, fontSize = 13.sp)
                                SmoothSegmentedControl(
                                    options = listOf("docked" to "Полоса снизу", "floating" to "Окно"),
                                    selectedId = miniStyle,
                                    onSelect = { AppSettings.setMiniPlayerStyle(it) }
                                )
                            }
                        }
                        if (uiPreset == "custom") {
                            item {
                                NativeDivider(dividerCol)
                                NativeGroupTitle("Свой интерфейс", secondaryFg)
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    Text("Карточки в ленте", color = secondaryFg, fontSize = 13.sp)
                                    SmoothSegmentedControl(
                                        options = listOf("youtube" to "YouTube", "cards" to "Плитки"),
                                        selectedId = customFeed,
                                        onSelect = { UiStyleManager.setCustomFeedStyle(it) }
                                    )
                                    Text("Нижняя панель", color = secondaryFg, fontSize = 13.sp)
                                    SmoothSegmentedControl(
                                        options = listOf("youtube" to "YouTube", "liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт"),
                                        selectedId = customNav,
                                        onSelect = { UiStyleManager.setCustomNavStyle(it) }
                                    )
                                }
                                NativeSwitchRow("Точечная сетка", null, customDots, primaryFg, secondaryFg, controlAccent) { UiStyleManager.setCustomDotGrid(it) }
                                NativeSwitchRow("Верхнее свечение", null, customGlow, primaryFg, secondaryFg, controlAccent) { UiStyleManager.setCustomTopGlow(it) }
                            }
                        }
                        item {
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Конструкторы", secondaryFg)
                            NativeRow(Icons.Rounded.Tune, "Панели и вкладки", "Порядок и позиция", primaryFg, secondaryFg, onClick = onOpenUiCustomizer)
                            NativeRow(Icons.Rounded.VideoLibrary, "Кнопки плеера и жесты", "Двойной тап, удержание, щипок", primaryFg, secondaryFg, onClick = onOpenPlayerOverlayCustomizer)
                            NativeSwitchRow("Компактные карточки ленты", null, compactCards, primaryFg, secondaryFg, controlAccent) { AppSettings.setCompactFeedCards(it) }
                        }
                        item {
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Цвет акцента", secondaryFg)
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                FullColorPalettePicker(
                                    selectedAccentId = accentId,
                                    currentArgb = activeArgb,
                                    liveColor = liveAccent,
                                    onPickCustomArgb = { AppSettings.setCustomAccentArgb(it) },
                                    onSelectPreset = { AppSettings.setAccentColor(it) }
                                )
                            }
                        }
                        item {
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Эффекты и обои", secondaryFg)
                            NativeSwitchRow("Подсветка Ambilight", "Свечение вокруг видео", ambEnabled, primaryFg, secondaryFg, controlAccent) {
                                previewMode = "player"
                                AppSettings.setAmbilightEnabled(it)
                            }
                            AnimatedVisibility(visible = ambEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    NativeSwitchRow("Живые кадры Ambilight", null, ambLive, primaryFg, secondaryFg, controlAccent) { AppSettings.setAmbilightLiveMode(it) }
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Яркость подсветки", color = secondaryFg, fontSize = 13.sp)
                                            Text("${(ambIntensity * 100f).roundToInt()}%", color = primaryFg, fontSize = 13.sp)
                                        }
                                        Slider(value = ambIntensity, onValueChange = { AppSettings.setAmbilightIntensity(it) }, valueRange = 0.15f..1.0f, colors = SliderDefaults.colors(thumbColor = primaryFg, activeTrackColor = controlAccent, inactiveTrackColor = dividerCol))
                                    }
                                }
                            }
                            NativeSwitchRow("Новогодний снег", "Работает в режимах Glass и Свой", newYearMode, primaryFg, secondaryFg, controlAccent) { AppSettings.setNewYearModeEnabled(it) }
                            AnimatedVisibility(visible = newYearMode, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        SnowSettingsPreviewCard(snowIntensity, snowSpeed, snowOverContent, liteMode, controlAccent)
                                    }
                                    NativeSwitchRow("Не перекрывать видео", null, !snowOverContent, primaryFg, secondaryFg, controlAccent) { AppSettings.setSnowOverContent(!it) }
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность", color = secondaryFg, fontSize = 13.sp)
                                            Text("${(snowIntensity * 100f).roundToInt()}%", color = primaryFg, fontSize = 13.sp)
                                        }
                                        Slider(value = snowIntensity, onValueChange = { AppSettings.setSnowIntensity(it) }, valueRange = 0.2f..1.5f, colors = SliderDefaults.colors(thumbColor = primaryFg, activeTrackColor = controlAccent, inactiveTrackColor = dividerCol))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Скорость", color = secondaryFg, fontSize = 13.sp)
                                            Text(String.format(Locale.US, "%.1fx", snowSpeed), color = primaryFg, fontSize = 13.sp)
                                        }
                                        Slider(value = snowSpeed, onValueChange = { AppSettings.setSnowSpeed(it) }, valueRange = 0.35f..2.0f, colors = SliderDefaults.colors(thumbColor = primaryFg, activeTrackColor = controlAccent, inactiveTrackColor = dividerCol))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isLight) Color(0xFFEEEEEE) else Color(0xFF242424))
                                        .clickable { pickWallpaper.launch("image/*") }
                                        .padding(vertical = 11.dp)
                                ) {
                                    Text(if (hasWall) "Сменить обои" else "Выбрать обои", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                                }
                                if (hasWall) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isLight) Color(0xFFEEEEEE) else Color(0xFF242424))
                                            .clickable {
                                                try { File(wallpaperPath).delete() } catch (_: Throwable) {}
                                                AppSettings.setWallpaperPath("")
                                                statusNote = "Обои удалены"
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = primaryFg, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (hasWall) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Затемнение обоев", color = secondaryFg, fontSize = 13.sp)
                                        Text("${(wallpaperDim * 100f).roundToInt()}%", color = primaryFg, fontSize = 13.sp)
                                    }
                                    Slider(value = wallpaperDim, onValueChange = { AppSettings.setWallpaperDim(it) }, valueRange = 0.25f..0.92f, colors = SliderDefaults.colors(thumbColor = primaryFg, activeTrackColor = controlAccent, inactiveTrackColor = dividerCol))
                                }
                            }
                        }
                    }
                }

                "ads_feed" -> {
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

                    NativeSubPage(title = "Реклама, фильтры и лента", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
                        item {
                            NativeGroupTitle("Реклама и спонсоры", secondaryFg)
                            NativeSwitchRow("Автопропуск рекламы", "Встроенная реклама и спонсоры", autoSkip, primaryFg, secondaryFg, controlAccent) { AppSettings.setAutoSkipAds(it) }
                            NativeRow(Icons.Rounded.Block, "Категории SponsorBlock", if (sbEnabled) "Активно: ${sbCats.size}" else "Выкл", primaryFg, secondaryFg, onClick = onOpenSponsorBlock)
                            NativeRow(Icons.Rounded.Block, "Анти-спойлер", if (!spoilerOn) "Выкл" else "Слов: ${spoilerWords.size} · Каналов: ${spoilerChannels.size}", primaryFg, secondaryFg, onClick = { showAntiSpoilerDialog = true })
                        }
                        item {
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Лента и офлайн", secondaryFg)
                            NativeSwitchRow("Живое превью в ленте", "Тихий запуск ролика внутри обложки", livePreviewOn, primaryFg, secondaryFg, controlAccent) { AppSettings.setFeedLivePreviewEnabled(it) }
                            NativeSwitchRow("Анти-кликбейт (DeArrow)", "Обычные заголовки и кадры", antiClickbait, primaryFg, secondaryFg, controlAccent) { AppSettings.setAntiClickbaitEnabled(it) }
                            NativeSwitchRow("Автозагрузка любимых каналов", "Новые видео по Wi-Fi", autoDlFavOn, primaryFg, secondaryFg, controlAccent) { AppSettings.setAutoDownloadFavChannels(it) }
                            if (autoDlFavList.isNotEmpty()) {
                                NativeActionRow("Выбрано каналов: ${autoDlFavList.size}", autoDlFavList.take(2).joinToString(", ") { it.name }, "Проверить", primaryFg, secondaryFg, isLight) {
                                    scope.launch {
                                        val n = AutoDownloadChannelsManager.syncNow(context, force = true)
                                        statusNote = if (n > 0) "В очереди: $n" else "Новых видео нет"
                                    }
                                }
                            }
                        }
                        item {
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Производительность", secondaryFg)
                            NativeSwitchRow("Лёгкий режим (Lite)", "Меньше RAM и анимаций", liteMode, primaryFg, secondaryFg, controlAccent) { AppSettings.applyPerformancePreset(it) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("Частота кадров", color = secondaryFg, fontSize = 13.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(availFps) { hz ->
                                        CleanChoiceChip(AppSettings.fpsLabel(hz), targetFps == hz, isLight) { AppSettings.setTargetFps(hz) }
                                    }
                                }
                            }
                        }
                        if (!statusNote.isNullOrBlank()) {
                            item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
                        }
                    }
                }

                "quality" -> {
                    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                    val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                    val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                    NativeSubPage(title = "Качество видео", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("По Wi-Fi", color = secondaryFg, fontSize = 13.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        CleanChoiceChip(lbl, wifiQ == h, isLight) { AppSettings.setWifiQualityHeight(h) }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("По мобильной сети", color = secondaryFg, fontSize = 13.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                        CleanChoiceChip(lbl, mobileQ == h, isLight) { AppSettings.setMobileQualityHeight(h) }
                                    }
                                }
                            }
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Фильтр картинки", secondaryFg)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Оригинал", "auto" to "Кино", "sharp" to "Чёткость", "vivid" to "Яркий"),
                                    selectedId = aiMode,
                                    onSelect = { AppSettings.setAiEnhanceMode(it) }
                                )
                                if (aiMode != "off") {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Интенсивность", color = secondaryFg, fontSize = 13.sp)
                                        Text("${(aiStrength * 100f).roundToInt()}%", color = primaryFg, fontSize = 13.sp)
                                    }
                                    Slider(value = aiStrength, onValueChange = { AppSettings.setAiEnhanceStrength(it) }, valueRange = 0.2f..1.0f, colors = SliderDefaults.colors(thumbColor = primaryFg, activeTrackColor = controlAccent, inactiveTrackColor = dividerCol))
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
                    NativeSubPage(title = "Воспроизведение и фон", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
                        item {
                            NativeSwitchRow("Фоновый звук", "При сворачивании приложения", bgPlay, primaryFg, secondaryFg, controlAccent) { AppSettings.setBackgroundPlaybackEnabled(it) }
                            NativeSwitchRow("С выключенным экраном", "Не ставить на паузу при блокировке", screenOff, primaryFg, secondaryFg, controlAccent) { AppSettings.setScreenOffPlaybackEnabled(it) }
                            NativeSwitchRow("Картинка в картинке (PiP)", "Плавающее системное окно", pipOn, primaryFg, secondaryFg, controlAccent) { AppSettings.setPipEnabled(it) }
                            NativeSwitchRow("Мини-плеер", "Сворачивать видео внутри приложения", miniOn, primaryFg, secondaryFg, controlAccent) {
                                AppSettings.setMiniPlayerEnabled(it)
                                if (!it) onMiniPlayerDisabled()
                            }
                            NativeDivider(dividerCol)
                            NativeSwitchRow("Ночной режим звука", "Сглаживает резкие перепады громкости", nightAudio, primaryFg, secondaryFg, controlAccent) { AppSettings.setNightAudioEnabled(it) }
                            NativeSwitchRow("Свайпы яркости и громкости", "В полном экране", swipeOn, primaryFg, secondaryFg, controlAccent) { AppSettings.setSwipeGesturesEnabled(it) }
                            if (swipeOn) {
                                NativeRow(Icons.Rounded.Tune, "Зоны жестов", "Ширина зон и масштаб", primaryFg, secondaryFg, onClick = onOpenGestureZones)
                            }
                        }
                    }
                }

                "audio_subs" -> {
                    val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                    val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                    val subSize by AppSettings.subtitleSizeSp.collectAsState()
                    val subAlign by AppSettings.subtitleAlign.collectAsState()
                    NativeSubPage(title = "Озвучка и субтитры", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
                        item {
                            NativeGroupTitle("Перевод и дубляж", secondaryFg)
                            NativeSwitchRow("Русская озвучка YouTube", "Автовыбор русской дорожки", autoYtRu, primaryFg, secondaryFg, controlAccent) { AppSettings.setAutoYtRuDub(it) }
                            NativeSwitchRow("Озвучка Яндекса (VOT)", "Для видео без русской дорожки", allowVot, primaryFg, secondaryFg, controlAccent) { AppSettings.setAllowYandexVotFallback(it) }
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Субтитры", secondaryFg)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("Размер текста", color = secondaryFg, fontSize = 13.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(12, 16, 20, 24, 28)) { sz ->
                                        CleanChoiceChip("${sz}sp", subSize == sz, isLight) { AppSettings.setSubtitleSizeSp(sz) }
                                    }
                                }
                                Text("Выравнивание", color = secondaryFg, fontSize = 13.sp)
                                SmoothSegmentedControl(
                                    options = listOf("left" to "Слева", "center" to "По центру", "right" to "Справа"),
                                    selectedId = subAlign,
                                    onSelect = { AppSettings.setSubtitleAlign(it) }
                                )
                            }
                        }
                    }
                }

                "data" -> {
                    val hist by WatchHistoryManager.history.collectAsState()
                    val searchHist by WatchHistoryManager.searchHistory.collectAsState()
                    val stats by UsageStatsManager.stats.collectAsState()
                    val dlWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
                    val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
                    NativeSubPage(title = "История, кэш и трафик", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
                        item {
                            NativeGroupTitle("Статистика просмотра", secondaryFg)
                            NativeActionRow("В приложении: ${UsageStatsManager.formatDurationRu(stats.totalAppSec)}", "Видео: ${UsageStatsManager.formatDurationRu(stats.totalWatchSec)} · SponsorBlock: ${UsageStatsManager.formatDurationRu(stats.sponsorSavedSec)}", "Сбросить", primaryFg, secondaryFg, isLight) {
                                UsageStatsManager.resetStats()
                                NothingHaptics.confirm()
                                statusNote = "Статистика сброшена"
                            }
                            NativeDivider(dividerCol)
                            NativeGroupTitle("История", secondaryFg)
                            NativeActionRow("История просмотров", "Записей: ${hist.size}", "Очистить", primaryFg, secondaryFg, isLight) {
                                WatchHistoryManager.clearHistory()
                                NothingHaptics.confirm()
                                statusNote = "История просмотров очищена"
                            }
                            NativeActionRow("История поиска", "Записей: ${searchHist.size}", "Очистить", primaryFg, secondaryFg, isLight) {
                                WatchHistoryManager.clearSearchHistory()
                                NothingHaptics.confirm()
                                statusNote = "История поиска очищена"
                            }
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Трафик и кэш", secondaryFg)
                            NativeSwitchRow("Скачивать только по Wi-Fi", null, dlWifiOnly, primaryFg, secondaryFg, controlAccent) { AppSettings.setDownloadWifiOnly(it) }
                            NativeSwitchRow("Спрашивать при открытии ссылок", "NothingTube или YouTube", askLinks, primaryFg, secondaryFg, controlAccent) { AppSettings.setAskBeforeOpeningLinks(it) }
                            NativeActionRow("Кэш обложек", String.format(Locale.US, "%.1f МБ", cacheMb), "Очистить", primaryFg, secondaryFg, isLight) {
                                NothingImageLoader.clearAllCaches(context)
                                cacheMb = 0.0
                                NothingHaptics.confirm()
                                statusNote = "Кэш очищен"
                            }
                            NativeActionRow("Кэш потоков и DNS", "Сброс сетевых соединений", "Сбросить", primaryFg, secondaryFg, isLight) {
                                YouTubeRepository.clearStreamCache()
                                NothingDpiProxy.clearDnsCache()
                                SponsorBlockApi.clearCache()
                                NetworkClient.evictAllConnections(prewarm = true)
                                NothingHaptics.confirm()
                                statusNote = "Кэш потоков сброшен"
                            }
                        }
                        if (!statusNote.isNullOrBlank()) {
                            item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
                        }
                    }
                }

                else -> {
                    val startupAnim by AppSettings.startupAnimationEnabled.collectAsState()
                    val tabTrans by AppSettings.tabTransitionsEnabled.collectAsState()
                    val haptic by AppSettings.hapticProfile.collectAsState()
                    val bugReports by CrashBugTracker.reports.collectAsState()
                    NativeSubPage(title = "Система и диагностика", primaryFg = primaryFg, dividerCol = dividerCol, onBack = { page = "main" }) {
                        item {
                            NativeGroupTitle("Инструменты", secondaryFg)
                            NativeRow(Icons.Rounded.Speed, "Тест кодеков устройства", "AV1, VP9, H.264, HDR", primaryFg, secondaryFg, onClick = { showCodecTestDialog = true })
                            NativeRow(Icons.Rounded.BugReport, "Отчёты об ошибках", if (bugReports.isNotEmpty()) "Записей: ${bugReports.size}" else "Ошибок нет", primaryFg, secondaryFg, onClick = { showCrashTracker = true })
                            NativeRow(Icons.Rounded.Download, "Резервная копия JSON", "Экспорт и импорт настроек", primaryFg, secondaryFg, onClick = onOpenBackupDialog)
                            NativeRow(Icons.Rounded.AutoAwesome, "Мастер быстрой настройки", "Пройти стартовую настройку заново", primaryFg, secondaryFg, onClick = { AppSettings.setOnboardingCompleted(false) })
                            NativeDivider(dividerCol)
                            NativeGroupTitle("Анимации и отклик", secondaryFg)
                            NativeSwitchRow("Анимация запуска", null, startupAnim, primaryFg, secondaryFg, controlAccent) { AppSettings.setStartupAnimationEnabled(it) }
                            NativeSwitchRow("Плавные переходы вкладок", null, tabTrans, primaryFg, secondaryFg, controlAccent) { AppSettings.setTabTransitionsEnabled(it) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("Виброотклик", color = secondaryFg, fontSize = 13.sp)
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Выкл", "soft" to "Мягкий", "standard" to "Обычный", "crisp" to "Чёткий"),
                                    selectedId = haptic,
                                    onSelect = {
                                        AppSettings.setHapticProfile(it)
                                        NothingHaptics.preview(it)
                                    }
                                )
                            }
                            NativeDivider(dividerCol)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text("NothingTube v$appVersion", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                                Text("Клиент YouTube с обходом DPI, SponsorBlock, фоновым звуком и докачкой.", color = secondaryFg, fontSize = 12.5.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeSettingsMainList(
    appVersion: String,
    isLoggedIn: Boolean,
    confirmLogout: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    primaryFg: Color,
    secondaryFg: Color,
    dividerCol: Color,
    accent: Color,
    isLight: Boolean,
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
    val uiPreset by UiStyleManager.uiPreset.collectAsState()
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val autoSkip by AppSettings.autoSkipAds.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
    val screenOff by AppSettings.screenOffPlaybackEnabled.collectAsState()
    val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    val bugReports by CrashBugTracker.reports.collectAsState()

    val searchItems = remember {
        listOf(
            NativeSearchEntry("Интерфейс и оформление", "YouTube, Glass, Свой, тема, обои, снег", "стиль тема цвет обои снег ambilight youtube glass", Icons.Rounded.Palette, "appearance"),
            NativeSearchEntry("Обход блокировок (DPI)", "Автопилот и ручной выбор стратегий", "dpi vpn обход byedpi сеть", Icons.Rounded.Public, "act:dpi"),
            NativeSearchEntry("Реклама и фильтры", "SponsorBlock, Анти-спойлер, превью, Lite", "реклама спонсор sponsorblock спойлер кликбейт превью lite fps", Icons.Rounded.Block, "ads_feed"),
            NativeSearchEntry("Панели и вкладки", "Порядок вкладок и позиция панели", "вкладки панель навигация", Icons.Rounded.Tune, "act:ui"),
            NativeSearchEntry("Кнопки плеера и жесты", "Двойной тап, удержание, щипок", "плеер жесты кнопки тап щипок", Icons.Rounded.VideoLibrary, "act:player"),
            NativeSearchEntry("Качество видео", "Wi-Fi, 4G/5G и фильтр картинки", "качество 4k 1080p wifi 4g", Icons.Rounded.PlayArrow, "quality"),
            NativeSearchEntry("Воспроизведение и фон", "Фон, экран выкл., PiP, мини-плеер", "фон экран pip миниплеер ночной", Icons.Rounded.Headphones, "playback"),
            NativeSearchEntry("Озвучка и субтитры", "Русский дубляж и размер субтитров", "озвучка яндекс перевод субтитры", Icons.Rounded.Translate, "audio_subs"),
            NativeSearchEntry("История, кэш и трафик", "Очистка истории, кэш, ссылки", "история кэш трафик статистика ссылки", Icons.Rounded.History, "data"),
            NativeSearchEntry("Тест кодеков устройства", "AV1, VP9, H.264, HDR", "кодек av1 vp9 hdr тест", Icons.Rounded.Speed, "act:codecs"),
            NativeSearchEntry("Резервная копия JSON", "Экспорт и импорт настроек", "бэкап json экспорт импорт", Icons.Rounded.Download, "act:backup"),
            NativeSearchEntry("Обновление приложения", "Проверить релизы на GitHub", "обновление ota версия", Icons.Rounded.Refresh, "act:update"),
            NativeSearchEntry("Система и диагностика", "Ошибки, анимации, вибрация, мастер", "ошибки краш мастер старт анимация вибрация", Icons.Rounded.Settings, "system")
        )
    }
    val q = searchQuery.trim()
    val found = remember(q) {
        if (q.isBlank()) emptyList()
        else searchItems.filter { it.title.contains(q, true) || it.subtitle.contains(q, true) || it.keywords.contains(q, true) }
    }

    fun openTarget(t: String) {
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

    LazyColumn(
        contentPadding = PaddingValues(top = 6.dp, bottom = 140.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Настройки",
                color = primaryFg,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
        item {
            val searchFill = if (isLight) Color(0xFFF1F1F4) else Color(0xFF1F1F1F)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(searchFill)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Поиск настроек", color = secondaryFg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(color = primaryFg, fontSize = 14.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = secondaryFg, modifier = Modifier.size(18.dp).clickable { onSearchChange("") })
                }
            }
        }

        if (q.isNotEmpty()) {
            if (found.isEmpty()) {
                item {
                    Text("Ничего не найдено", color = secondaryFg, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp))
                }
            } else {
                items(found) { entry ->
                    NativeRow(entry.icon, entry.title, entry.subtitle, primaryFg, secondaryFg) { openTarget(entry.target) }
                }
            }
        } else {
            item { NativeGroupTitle("NothingTube", secondaryFg) }
            item {
                NativeRow(
                    icon = Icons.Rounded.Palette,
                    title = "Интерфейс и оформление",
                    subtitle = UiStyleManager.presetLabel(uiPreset),
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("appearance") }
                )
            }
            item {
                val dpiStatus = when {
                    vpnActive -> "Через VPN"
                    dpiMode != "off" -> "Автопилот"
                    else -> "Выкл"
                }
                NativeRow(
                    icon = Icons.Rounded.Public,
                    title = "Обход блокировок (DPI)",
                    subtitle = dpiStatus,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = onOpenDpi
                )
            }
            item {
                val adTxt = if (autoSkip || sbEnabled) "SponsorBlock вкл." else "Выкл"
                NativeRow(
                    icon = Icons.Rounded.Block,
                    title = "Реклама, фильтры и лента",
                    subtitle = adTxt,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("ads_feed") }
                )
            }

            item { NativeDivider(dividerCol) }
            item { NativeGroupTitle("Видео и звук", secondaryFg) }
            item {
                NativeRow(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Качество видео",
                    subtitle = "Wi-Fi: ${AppSettings.qualityHeightLabel(wifiQ)} · 4G: ${AppSettings.qualityHeightLabel(mobileQ)}",
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("quality") }
                )
            }
            item {
                val playSub = when {
                    bgPlay && screenOff -> "Фон и выкл. экран"
                    bgPlay -> "Фоновый звук"
                    screenOff -> "Выкл. экран"
                    else -> "Обычный режим"
                }
                NativeRow(
                    icon = Icons.Rounded.Headphones,
                    title = "Воспроизведение и фон",
                    subtitle = playSub,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("playback") }
                )
            }
            item {
                NativeRow(
                    icon = Icons.Rounded.ClosedCaption,
                    title = "Озвучка и субтитры",
                    subtitle = if (autoYtRu) "Русская озвучка вкл." else "Оригинал",
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("audio_subs") }
                )
            }

            item { NativeDivider(dividerCol) }
            item { NativeGroupTitle("Аккаунт и данные", secondaryFg) }
            item {
                val accSub = when {
                    confirmLogout -> "Нажми ещё раз, чтобы выйти"
                    isLoggedIn -> "Аккаунт Google подключён"
                    else -> "Войти в Google"
                }
                NativeRow(
                    icon = Icons.Rounded.Person,
                    title = "Аккаунт",
                    subtitle = accSub,
                    primaryFg = primaryFg,
                    secondaryFg = if (confirmLogout) Color(0xFFFF453A) else secondaryFg,
                    onClick = onAccountClick
                )
            }
            item {
                NativeRow(
                    icon = Icons.Rounded.History,
                    title = "История, кэш и трафик",
                    subtitle = "Очистка и статистика",
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("data") }
                )
            }

            item { NativeDivider(dividerCol) }
            item { NativeGroupTitle("Приложение", secondaryFg) }
            item {
                val updSub = when {
                    updaterState.isChecking -> "Проверка..."
                    updaterState.availableRelease != null -> "Доступна ${updaterState.availableRelease!!.tagName}"
                    else -> "Версия $appVersion"
                }
                NativeRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Обновления",
                    subtitle = updSub,
                    primaryFg = primaryFg,
                    secondaryFg = if (updaterState.availableRelease != null) Color(0xFF30D158) else secondaryFg,
                    onClick = onUpdateClick
                )
            }
            item {
                NativeRow(
                    icon = Icons.Rounded.Settings,
                    title = "Система и диагностика",
                    subtitle = if (bugReports.isNotEmpty()) "Кодеки · Бэкап · Ошибок: ${bugReports.size}" else "Кодеки · Бэкап · Мастер старта",
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    onClick = { onOpenPage("system") }
                )
            }
        }
    }
}

@Composable
private fun NativeSubPage(
    title: String,
    primaryFg: Color,
    dividerCol: Color,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        NothingHaptics.tick()
                        onBack()
                    }
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                color = primaryFg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(dividerCol))
        LazyColumn(
            contentPadding = PaddingValues(top = 6.dp, bottom = 148.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun NativeGroupTitle(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun NativeDivider(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .height(0.6.dp)
            .background(color)
    )
}

@Composable
private fun NativeRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    primaryFg: Color,
    secondaryFg: Color,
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
        Icon(icon, contentDescription = null, tint = primaryFg.copy(alpha = 0.88f), modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Normal, fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = secondaryFg, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun NativeSwitchRow(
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
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Normal, fontSize = 15.sp)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = secondaryFg, fontSize = 12.sp, lineHeight = 16.sp)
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
                checkedTrackColor = accent,
                uncheckedThumbColor = secondaryFg,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = secondaryFg.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun NativeActionRow(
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = primaryFg, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = secondaryFg, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isLight) Color(0xFFEEEEEE) else Color(0xFF262626))
                .clickable {
                    NothingHaptics.tick()
                    onAction()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(actionLabel, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun CleanChoiceChip(
    label: String,
    selected: Boolean,
    isLight: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        selected && isLight -> Color(0xFF0F0F0F)
        selected -> Color.White
        isLight -> Color(0xFFEEEEEE)
        else -> Color(0xFF262626)
    }
    val fg = when {
        selected && isLight -> Color.White
        selected -> Color(0xFF0F0F0F)
        isLight -> Color(0xFF0F0F0F)
        else -> Color.White
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable {
                NothingHaptics.tick()
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(label, color = fg, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, fontSize = 13.sp, maxLines = 1)
    }
}
