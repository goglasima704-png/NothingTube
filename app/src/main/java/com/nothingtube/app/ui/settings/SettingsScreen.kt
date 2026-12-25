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

private data class SettingsSearchItem(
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
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color(0xFFF5F5F7)
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFF9A9AA4)
    val switchAccent = remember(liveAccent, isYtMode) {
        if (isYtMode) Color(0xFF3EA6FF) else liveAccent
    }

    var page by remember { mutableStateOf("main") }
    var searchQuery by remember { mutableStateOf("") }
    var ytSearchActive by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(true) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var showAntiSpoilerDialog by remember { mutableStateOf(false) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var showCrashTracker by remember { mutableStateOf(false) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    BackHandler(enabled = page != "main" || searchQuery.isNotEmpty() || ytSearchActive) {
        NothingHaptics.tick()
        when {
            page != "main" -> {
                page = "main"
                confirmLogout = false
                statusNote = null
            }
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> ytSearchActive = false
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
                UiStyleManager.setUiPreset("custom")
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
                if (initialState == "main") {
                    (slideInHorizontally(tween(220, easing = glide)) { it / 6 } + fadeIn(tween(160)))
                        .togetherWith(slideOutHorizontally(tween(160, easing = glide)) { -it / 12 } + fadeOut(tween(110)))
                } else {
                    (slideInHorizontally(tween(220, easing = glide)) { -it / 6 } + fadeIn(tween(160)))
                        .togetherWith(slideOutHorizontally(tween(160, easing = glide)) { it / 12 } + fadeOut(tween(110)))
                }
            }
        },
        label = "dualSettingsNav",
        modifier = Modifier.fillMaxSize()
    ) { currentPage ->
        when (currentPage) {
            "main" -> if (isYtMode) {
                YouTubeOfficialSettingsMainPage(
                    appVersion = appVersion,
                    isLoggedIn = isLoggedIn,
                    confirmLogout = confirmLogout,
                    searchActive = ytSearchActive,
                    searchQuery = searchQuery,
                    onToggleSearch = {
                        ytSearchActive = !ytSearchActive
                        if (!ytSearchActive) searchQuery = ""
                    },
                    onSearchChange = { searchQuery = it },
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
            } else {
                OfficialNothingSettingsMainPage(
                    appVersion = appVersion,
                    isLoggedIn = isLoggedIn,
                    confirmLogout = confirmLogout,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    liveAccent = liveAccent,
                    switchAccent = switchAccent,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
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

                DualSubPage(title = if (isYtMode) "Интерфейс и тема" else "Оформление и стиль", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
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
                        GroupLabel("Режим интерфейса", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "NothingTube", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text(
                                    text = when (uiPreset) {
                                        "youtube" -> "Включён чистый официальный интерфейс YouTube (свои лента, плеер, профиль и настройки)."
                                        "nothing" -> "Включён официальный интерфейс NothingTube со стеклом, обоями и эффектами."
                                        else -> "Отдельная вкладка «Свой» — заготовка для будущих индивидуальных настроек."
                                    },
                                    color = secondaryFg,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                                Text("Тема", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                                Text("Мини-плеер", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                SmoothSegmentedControl(
                                    options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                    selectedId = miniStyle,
                                    onSelect = { AppSettings.setMiniPlayerStyle(it) }
                                )
                            }
                        }
                    }
                    if (uiPreset == "custom") {
                        item {
                            GroupLabel("Свой интерфейс", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                    Text("Раздел «Свой» подготовлен", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text("Эта вкладка отделена от YouTube и NothingTube — сюда можно будет добавлять собственные параметры интерфейса.", color = secondaryFg, fontSize = 12.5.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                    if (uiPreset == "nothing") {
                        item {
                            GroupLabel("NothingTube (детали)", secondaryFg, isYtMode)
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
                            GroupLabel("Конструкторы", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                PremiumNavRow(Icons.Rounded.Tune, Color(0xFF5E5CE6), "Панели и вкладки", "Порядок", primaryFg, secondaryFg, isLight = isLight, onClick = onOpenUiCustomizer)
                                AdaptiveDivider(isYtMode, isLight)
                                PremiumNavRow(Icons.Rounded.VideoLibrary, Color(0xFF0A84FF), "Кнопки плеера и жесты", "Настроить", primaryFg, secondaryFg, isLight = isLight, onClick = onOpenPlayerOverlayCustomizer)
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
                                        Text(if (hasWall) "Сменить обои" else "Выбрать обои из галереи", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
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

            "ads_feed" -> {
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

                DualSubPage(title = if (isYtMode) "Настройки мода NothingTube" else "Реклама и лента", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    if (isYtMode) {
                        item {
                            GroupLabel("Стиль клиента", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                    SmoothSegmentedControl(
                                        options = listOf("youtube" to "YouTube", "nothing" to "NothingTube", "custom" to "Свой"),
                                        selectedId = uiPreset,
                                        onSelect = { UiStyleManager.setUiPreset(it) }
                                    )
                                    Text("Выбери YouTube, официальный интерфейс NothingTube или отдельную вкладку «Свой».", color = secondaryFg, fontSize = 12.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                        item {
                            GroupLabel("Обход блокировок", secondaryFg, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                val dpiSub = if (vpnActive) "Через VPN" else AppSettings.dpiModeLabel(dpiMode)
                                YtFlatRow(Icons.Rounded.Public, "Автопилот DPI", dpiSub, primaryFg, secondaryFg, onClick = onOpenDpiDialog)
                            }
                        }
                    }
                    item {
                        GroupLabel("Блокировка и фильтры", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Автопропуск рекламы", "Реклама и спонсорские блоки", autoSkip, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoSkipAds(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            if (isYtMode) {
                                YtFlatRow(Icons.Rounded.Block, "Категории SponsorBlock", if (sbEnabled) "Активно: ${sbCats.size}" else "Выкл", primaryFg, secondaryFg, onClick = onOpenSponsorBlock)
                                YtFlatRow(Icons.Rounded.Block, "Анти-спойлер", if (!spoilerOn) "Выкл" else "Слов: ${spoilerWords.size} · Каналов: ${spoilerChannels.size}", primaryFg, secondaryFg, onClick = { showAntiSpoilerDialog = true })
                            } else {
                                PremiumNavRow(Icons.Rounded.Block, Color(0xFFFF453A), "Категории SponsorBlock", if (sbEnabled) "${sbCats.size} акт." else "Выкл", primaryFg, secondaryFg, isLight = isLight, onClick = onOpenSponsorBlock)
                                AdaptiveDivider(isYtMode, isLight)
                                PremiumNavRow(Icons.Rounded.Block, Color(0xFFFF9F0A), "Анти-спойлер", if (!spoilerOn) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}", primaryFg, secondaryFg, isLight = isLight, onClick = { showAntiSpoilerDialog = true })
                            }
                        }
                    }
                    item {
                        GroupLabel("Лента и офлайн", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Живое превью в ленте", "Тихий запуск ролика внутри обложки", livePreviewOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setFeedLivePreviewEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Анти-кликбейт (DeArrow)", "Спокойные заголовки и реальные кадры", antiClickbait, primaryFg, secondaryFg, switchAccent) { AppSettings.setAntiClickbaitEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Автозагрузка любимых каналов", "Сохранять новинки по Wi-Fi", autoDlFavOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoDownloadFavChannels(it) }
                            if (autoDlFavList.isNotEmpty()) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveActionRow("Каналов на автозагрузке: ${autoDlFavList.size}", autoDlFavList.take(2).joinToString(", ") { it.name }, "Проверить", primaryFg, secondaryFg, isLight) {
                                    scope.launch {
                                        val n = AutoDownloadChannelsManager.syncNow(context, force = true)
                                        statusNote = if (n > 0) "В очереди: $n" else "Новых видео нет"
                                    }
                                }
                            }
                        }
                    }
                    item {
                        GroupLabel("Производительность и диагностика", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Лёгкий режим (Lite)", "Меньше RAM и анимаций", liteMode, primaryFg, secondaryFg, switchAccent) { AppSettings.applyPerformancePreset(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Частота кадров экрана", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(availFps) { hz ->
                                        AdaptiveChip(AppSettings.fpsLabel(hz), targetFps == hz, switchAccent, isLight, isYtMode) { AppSettings.setTargetFps(hz) }
                                    }
                                }
                            }
                            if (isYtMode) {
                                YtFlatRow(Icons.Rounded.VideoLibrary, "Кнопки плеера и жесты", "Двойной тап, удержание, щипок", primaryFg, secondaryFg, onClick = onOpenPlayerOverlayCustomizer)
                                YtFlatRow(Icons.Rounded.Speed, "Тест кодеков устройства", "AV1, VP9, H.264, HDR", primaryFg, secondaryFg, onClick = { showCodecTestDialog = true })
                            }
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 14.dp)) }
                    }
                }
            }

            "quality" -> {
                val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                DualSubPage(title = "Качество видео", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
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
                                Text("По 4G / 5G", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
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
                DualSubPage(title = if (isYtMode) "Воспроизведение" else "Воспроизведение и фон", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Фон и окна", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Фоновый звук", "Продолжать при сворачивании", bgPlay, primaryFg, secondaryFg, switchAccent) { AppSettings.setBackgroundPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("С выключенным экраном", "Не ставить на паузу при блокировке", screenOff, primaryFg, secondaryFg, switchAccent) { AppSettings.setScreenOffPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Картинка в картинке (PiP)", "Плавающее системное окно", pipOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setPipEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Мини-плеер", "Сворачивать видео внутри клиента", miniOn, primaryFg, secondaryFg, switchAccent) {
                                AppSettings.setMiniPlayerEnabled(it)
                                if (!it) onMiniPlayerDisabled()
                            }
                        }
                    }
                    item {
                        GroupLabel("Звук и управление", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Ночной режим звука", "Сглаживает резкие перепады громкости", nightAudio, primaryFg, secondaryFg, switchAccent) { AppSettings.setNightAudioEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Свайпы яркости и громкости", "В горизонтальном полном экране", swipeOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setSwipeGesturesEnabled(it) }
                            if (swipeOn) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                if (isYtMode) {
                                    YtFlatRow(Icons.Rounded.Tune, "Зоны жестов и масштаб", null, primaryFg, secondaryFg, onClick = onOpenGestureZones)
                                } else {
                                    PremiumNavRow(Icons.Rounded.Tune, Color(0xFF0A84FF), "Зоны жестов и масштаб", null, primaryFg, secondaryFg, isLight = isLight, onClick = onOpenGestureZones)
                                }
                            }
                        }
                    }
                }
            }

            "audio_subs" -> {
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                val subSize by AppSettings.subtitleSizeSp.collectAsState()
                val subAlign by AppSettings.subtitleAlign.collectAsState()
                DualSubPage(title = if (isYtMode) "Языки и субтитры" else "Озвучка и субтитры", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Перевод видео", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Русская озвучка YouTube", "Автовыбор русской дорожки", autoYtRu, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoYtRuDub(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Озвучка Яндекса (VOT)", "Если у ролика нет русского дубляжа", allowVot, primaryFg, secondaryFg, switchAccent) { AppSettings.setAllowYandexVotFallback(it) }
                        }
                    }
                    item {
                        GroupLabel("Субтитры", secondaryFg, isYtMode)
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

            "data" -> {
                val hist by WatchHistoryManager.history.collectAsState()
                val searchHist by WatchHistoryManager.searchHistory.collectAsState()
                val stats by UsageStatsManager.stats.collectAsState()
                val dlWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
                val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
                DualSubPage(title = if (isYtMode) "История и данные" else "История, трафик и кэш", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Статистика и история", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveActionRow("Время в клиенте", "${UsageStatsManager.formatDurationRu(stats.totalAppSec)} · Сэкономлено: ${UsageStatsManager.formatDurationRu(stats.sponsorSavedSec)}", "Сбросить", primaryFg, secondaryFg, isLight) {
                                UsageStatsManager.resetStats()
                                NothingHaptics.confirm()
                                statusNote = "Статистика сброшена"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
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
                    item {
                        GroupLabel("Трафик и память", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Скачивать только по Wi-Fi", null, dlWifiOnly, primaryFg, secondaryFg, switchAccent) { AppSettings.setDownloadWifiOnly(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Спрашивать при открытии ссылок", "Выбор между NothingTube и YouTube", askLinks, primaryFg, secondaryFg, switchAccent) { AppSettings.setAskBeforeOpeningLinks(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("Кэш обложек", String.format(Locale.US, "%.1f МБ", cacheMb), "Очистить", primaryFg, secondaryFg, isLight) {
                                NothingImageLoader.clearAllCaches(context)
                                cacheMb = 0.0
                                NothingHaptics.confirm()
                                statusNote = "Кэш очищен"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("Кэш потоков и DNS", "Сброс сетевых соединений", "Сбросить", primaryFg, secondaryFg, isLight) {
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
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 14.dp)) }
                    }
                }
            }

            else -> {
                val startupAnim by AppSettings.startupAnimationEnabled.collectAsState()
                val tabTrans by AppSettings.tabTransitionsEnabled.collectAsState()
                val haptic by AppSettings.hapticProfile.collectAsState()
                val bugReports by CrashBugTracker.reports.collectAsState()
                DualSubPage(title = if (isYtMode) "О приложении и система" else "Система и диагностика", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Диагностика и перенос", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            if (isYtMode) {
                                YtFlatRow(Icons.Rounded.Speed, "Тест кодеков устройства", "AV1 / VP9 / H.264", primaryFg, secondaryFg, onClick = { showCodecTestDialog = true })
                                YtFlatRow(Icons.Rounded.BugReport, "Отчёты об ошибках", if (bugReports.isNotEmpty()) "Записей: ${bugReports.size}" else "Ошибок нет", primaryFg, secondaryFg, onClick = { showCrashTracker = true })
                                YtFlatRow(Icons.Rounded.Download, "Резервная копия JSON", "Экспорт и импорт", primaryFg, secondaryFg, onClick = onOpenBackupDialog)
                                YtFlatRow(Icons.Rounded.AutoAwesome, "Мастер быстрой настройки", null, primaryFg, secondaryFg, onClick = { AppSettings.setOnboardingCompleted(false) })
                            } else {
                                PremiumNavRow(Icons.Rounded.Speed, Color(0xFF30D158), "Тест кодеков устройства", "AV1 / VP9", primaryFg, secondaryFg, isLight = isLight, onClick = { showCodecTestDialog = true })
                                AdaptiveDivider(isYtMode, isLight)
                                PremiumNavRow(Icons.Rounded.BugReport, Color(0xFFFF9F0A), "Отчёты об ошибках", if (bugReports.isNotEmpty()) "${bugReports.size}" else "Нет", primaryFg, secondaryFg, isLight = isLight, onClick = { showCrashTracker = true })
                                AdaptiveDivider(isYtMode, isLight)
                                PremiumNavRow(Icons.Rounded.Download, Color(0xFF0A84FF), "Резервная копия JSON", "Экспорт", primaryFg, secondaryFg, isLight = isLight, onClick = onOpenBackupDialog)
                                AdaptiveDivider(isYtMode, isLight)
                                PremiumNavRow(Icons.Rounded.AutoAwesome, Color(0xFFBF5AF2), "Мастер быстрой настройки", "Открыть", primaryFg, secondaryFg, isLight = isLight, onClick = { AppSettings.setOnboardingCompleted(false) })
                            }
                        }
                    }
                    item {
                        GroupLabel("Анимации и отклик", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Анимация запуска", null, startupAnim, primaryFg, secondaryFg, switchAccent) { AppSettings.setStartupAnimationEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Плавные переходы вкладок", null, tabTrans, primaryFg, secondaryFg, switchAccent) { AppSettings.setTabTransitionsEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Виброотклик", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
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
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(15.dp)) {
                                Text("NothingTube v$appVersion", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text("Свободный клиент YouTube с обходом DPI, SponsorBlock, фоновым звуком и докачкой.", color = secondaryFg, fontSize = 12.5.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeOfficialSettingsMainPage(
    appVersion: String,
    isLoggedIn: Boolean,
    confirmLogout: Boolean,
    searchActive: Boolean,
    searchQuery: String,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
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
    val updaterState by AppUpdater.state.collectAsState()
    val bugReports by CrashBugTracker.reports.collectAsState()
    val ytBg = if (isLight) Color.White else Color(0xFF0F0F0F)
    val ytDiv = if (isLight) Color(0xFFE5E5E5) else Color(0xFF272727)

    val searchItems = remember {
        listOf(
            SettingsSearchItem("Общие", "Тема и переключение интерфейса (YouTube / Свой)", "общие тема стиль youtube свой", Icons.Rounded.Settings, Color.White, "appearance"),
            SettingsSearchItem("Настройки мода NothingTube", "Обход DPI, SponsorBlock, Анти-спойлер, Свой интерфейс", "мод dpi vpn sponsorblock реклама спойлер свой", Icons.Rounded.AutoAwesome, Color.White, "ads_feed"),
            SettingsSearchItem("Качество", "Wi-Fi, 4G/5G и фильтр картинки", "качество 4k 1080p wifi 4g", Icons.Rounded.PlayArrow, Color.White, "quality"),
            SettingsSearchItem("Воспроизведение", "Фон, экран выкл., PiP, мини-плеер", "фон экран pip миниплеер", Icons.Rounded.Headphones, Color.White, "playback"),
            SettingsSearchItem("Языки и субтитры", "Русская озвучка и субтитры", "язык озвучка перевод субтитры", Icons.Rounded.Translate, Color.White, "audio_subs"),
            SettingsSearchItem("Управление историей", "История, статистика, кэш, трафик", "история кэш статистика трафик", Icons.Rounded.History, Color.White, "data"),
            SettingsSearchItem("Тест кодеков устройства", "AV1, VP9, H.264", "кодек av1 vp9 hdr", Icons.Rounded.Speed, Color.White, "act:codecs"),
            SettingsSearchItem("Резервная копия", "Экспорт и импорт JSON", "бэкап json", Icons.Rounded.Download, Color.White, "act:backup"),
            SettingsSearchItem("Обновление приложения", "Проверить обновления", "обновление версия", Icons.Rounded.Refresh, Color.White, "act:update")
        )
    }
    val q = searchQuery.trim()
    val found = remember(q) {
        if (q.isBlank()) emptyList()
        else searchItems.filter { it.title.contains(q, true) || it.subtitle.contains(q, true) || it.keywords.contains(q, true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(ytBg).navigationBarsPadding()) {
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
                    if (searchQuery.isEmpty()) {
                        Text("Поиск настроек", color = secondaryFg, fontSize = 16.sp)
                    }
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onSearchChange("") }
                    ) {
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(42.dp).clip(CircleShape).clickable {
                        NothingHaptics.tick()
                        onToggleSearch()
                    }
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = primaryFg, modifier = Modifier.size(22.dp))
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            if (searchActive && q.isNotEmpty()) {
                if (found.isEmpty()) {
                    item { Text("Ничего не найдено", color = secondaryFg, fontSize = 14.sp, modifier = Modifier.padding(16.dp)) }
                } else {
                    items(found) { entry ->
                        YtFlatRow(entry.icon, entry.title, entry.subtitle, primaryFg, secondaryFg) {
                            when (entry.target) {
                                "act:codecs" -> onOpenCodecs()
                                "act:backup" -> onOpenBackup()
                                "act:update" -> onUpdateClick()
                                else -> onOpenPage(entry.target)
                            }
                        }
                    }
                }
            } else {
                item { YtSectionHeader("Аккаунт", primaryFg) }
                item { YtFlatRow(Icons.Rounded.Settings, "Общие", null, primaryFg, secondaryFg) { onOpenPage("appearance") } }
                item {
                    val sub = when {
                        confirmLogout -> "Нажмите ещё раз, чтобы выйти"
                        isLoggedIn -> "Аккаунт Google подключён"
                        else -> "Войти в Google"
                    }
                    YtFlatRow(Icons.Rounded.Person, "Смена или настройка аккаунта", sub, primaryFg, if (confirmLogout) Color(0xFFFF453A) else secondaryFg, onClick = onAccountClick)
                }
                item { YtFlatRow(Icons.Rounded.Translate, "Языки", null, primaryFg, secondaryFg) { onOpenPage("audio_subs") } }
                item { YtFlatRow(Icons.Rounded.Timer, "Тайм-менеджмент", null, primaryFg, secondaryFg) { onOpenPage("data") } }
                item { YtFlatRow(Icons.Rounded.History, "Управление историей", null, primaryFg, secondaryFg) { onOpenPage("data") } }
                item {
                    val modSub = "Режим: YouTube · DPI: ${if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode)}"
                    YtFlatRow(Icons.Rounded.AutoAwesome, "Настройки мода NothingTube", modSub, primaryFg, secondaryFg) { onOpenPage("ads_feed") }
                }

                item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(ytDiv)) }
                item { YtSectionHeader("Настройки видео и аудио", primaryFg) }
                item { YtFlatRow(Icons.Rounded.VideoLibrary, "Качество", null, primaryFg, secondaryFg) { onOpenPage("quality") } }
                item { YtFlatRow(Icons.Rounded.PlayArrow, "Воспроизведение", null, primaryFg, secondaryFg) { onOpenPage("playback") } }
                item { YtFlatRow(Icons.Rounded.ClosedCaption, "Субтитры", null, primaryFg, secondaryFg) { onOpenPage("audio_subs") } }
                item { YtFlatRow(Icons.Rounded.Tune, "Экономия трафика", null, primaryFg, secondaryFg) { onOpenPage("data") } }
                item { YtFlatRow(Icons.Rounded.Headphones, "Специальные возможности", null, primaryFg, secondaryFg) { onOpenPage("system") } }

                item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(ytDiv)) }
                item { YtSectionHeader("Справка и правила", primaryFg) }
                item { YtFlatRow(Icons.Rounded.BugReport, "Отчёты об ошибках", if (bugReports.isNotEmpty()) "Записей: ${bugReports.size}" else null, primaryFg, secondaryFg, onClick = onOpenBugs) }
                item { YtFlatRow(Icons.Rounded.Download, "Резервная копия", null, primaryFg, secondaryFg, onClick = onOpenBackup) }
                item {
                    val updSub = when {
                        updaterState.isChecking -> "Проверка..."
                        updaterState.availableRelease != null -> "Доступна ${updaterState.availableRelease!!.tagName}"
                        !updaterState.errorMessage.isNullOrBlank() -> updaterState.errorMessage
                        !updaterState.statusMessage.isNullOrBlank() -> updaterState.statusMessage
                        else -> null
                    }
                    val updTint = when {
                        updaterState.availableRelease != null -> Color(0xFF30D158)
                        !updaterState.errorMessage.isNullOrBlank() -> Color(0xFFFF453A)
                        else -> secondaryFg
                    }
                    YtFlatRow(Icons.Rounded.Refresh, "Обновление приложения", updSub, primaryFg, updTint, onClick = onUpdateClick)
                }
                item { YtFlatRow(Icons.Rounded.Info, "О приложении", "NothingTube v$appVersion", primaryFg, secondaryFg) { onOpenPage("system") } }
            }
        }
    }
}

@Composable
private fun OfficialNothingSettingsMainPage(
    appVersion: String,
    isLoggedIn: Boolean,
    confirmLogout: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    liveAccent: Color,
    switchAccent: Color,
    primaryFg: Color,
    secondaryFg: Color,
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

    val adBlockOn = autoSkip || sbEnabled
    val bgAnyOn = bgPlay || screenOff
    val dpiOn = vpnActive || dpiMode != "off"
    val dpiLabel = when {
        vpnActive -> "Через VPN"
        dpiMode != "off" -> "Автопилот"
        else -> "Выкл"
    }

    val searchItems = remember {
        listOf(
            SettingsSearchItem("Оформление и стиль", "YouTube, Свой, обои, цвет, снег", "стиль тема цвет обои снег ambilight youtube свой", Icons.Rounded.Palette, Color(0xFF5E5CE6), "appearance"),
            SettingsSearchItem("Обход блокировок (DPI)", "Автопилот и ручной выбор стратегий", "dpi vpn обход byedpi сеть", Icons.Rounded.Public, Color(0xFF30D158), "act:dpi"),
            SettingsSearchItem("Реклама и лента", "SponsorBlock, Анти-спойлер, превью, Lite", "реклама спонсор sponsorblock спойлер кликбейт превью lite fps", Icons.Rounded.Block, Color(0xFFFF453A), "ads_feed"),
            SettingsSearchItem("Панели и вкладки", "Порядок вкладок и позиция панели", "вкладки панель навигация", Icons.Rounded.Tune, Color(0xFF5E5CE6), "act:ui"),
            SettingsSearchItem("Кнопки плеера и жесты", "Двойной тап, удержание, щипок", "плеер жесты кнопки тап щипок", Icons.Rounded.VideoLibrary, Color(0xFF0A84FF), "act:player"),
            SettingsSearchItem("Качество видео", "Wi-Fi, 4G/5G и фильтр картинки", "качество 4k 1080p wifi 4g", Icons.Rounded.PlayArrow, Color(0xFFFF9F0A), "quality"),
            SettingsSearchItem("Воспроизведение и фон", "Фон, экран выкл., PiP, мини-плеер", "фон экран pip миниплеер ночной", Icons.Rounded.Headphones, Color(0xFF0A84FF), "playback"),
            SettingsSearchItem("Озвучка и субтитры", "Русский дубляж и размер субтитров", "озвучка яндекс перевод субтитры", Icons.Rounded.Translate, Color(0xFF5AC8FA), "audio_subs"),
            SettingsSearchItem("История, трафик и кэш", "Очистка истории, кэш, ссылки", "история кэш трафик статистика ссылки", Icons.Rounded.History, Color(0xFF8E8E93), "data"),
            SettingsSearchItem("Тест кодеков устройства", "AV1, VP9, H.264, HDR", "кодек av1 vp9 hdr тест", Icons.Rounded.Speed, Color(0xFF30D158), "act:codecs"),
            SettingsSearchItem("Резервная копия JSON", "Экспорт и импорт настроек", "бэкап json экспорт импорт", Icons.Rounded.Download, Color(0xFF0A84FF), "act:backup"),
            SettingsSearchItem("Обновление приложения", "Проверить релизы на GitHub", "обновление ota версия", Icons.Rounded.Refresh, Color(0xFF34C759), "act:update"),
            SettingsSearchItem("Система и диагностика", "Ошибки, анимации, вибрация, мастер", "ошибки краш мастер старт анимация вибрация", Icons.Rounded.Settings, Color(0xFF8E8E93), "system")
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Настройки",
                    color = primaryFg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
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
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val searchFill = if (isLight) Color(0xFFEAEBF0) else Color(0xE01A1A22)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(searchFill)
                        .padding(horizontal = 13.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(9.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text("Поиск настроек", color = secondaryFg, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = primaryFg, fontSize = 14.5.sp),
                            cursorBrush = SolidColor(switchAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = secondaryFg, modifier = Modifier.size(18.dp).clickable { onSearchChange("") })
                    }
                }

                if (q.isEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val curPreset by UiStyleManager.uiPreset.collectAsState()
                            QuickStatusPill("Режим · ${UiStyleManager.presetLabel(curPreset)}", true, switchAccent, primaryFg, secondaryFg, isLight) {
                                val next = when (curPreset) {
                                    "youtube" -> "nothing"
                                    "nothing" -> "custom"
                                    else -> "youtube"
                                }
                                UiStyleManager.setUiPreset(next)
                            }
                        }
                        item {
                            QuickStatusPill("DPI · $dpiLabel", dpiOn, Color(0xFF30D158), primaryFg, secondaryFg, isLight, onOpenDpi)
                        }
                        item {
                            QuickStatusPill("Без рекламы", adBlockOn, Color(0xFF30D158), primaryFg, secondaryFg, isLight) {
                                val next = !adBlockOn
                                AppSettings.setAutoSkipAds(next)
                                AppSettings.setSbEnabled(next)
                            }
                        }
                        item {
                            QuickStatusPill("Фоновый звук", bgAnyOn, Color(0xFF0A84FF), primaryFg, secondaryFg, isLight) {
                                val next = !bgAnyOn
                                AppSettings.setBackgroundPlaybackEnabled(next)
                                AppSettings.setScreenOffPlaybackEnabled(next)
                            }
                        }
                    }
                }
            }
        }

        if (q.isNotEmpty()) {
            item {
                InsetGroupCard(isLight) {
                    if (found.isEmpty()) {
                        Text("Ничего не найдено", color = secondaryFg, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                    } else {
                        found.forEachIndexed { idx, entry ->
                            if (idx > 0) InsetDivider(isLight)
                            PremiumNavRow(entry.icon, entry.tint, entry.title, null, primaryFg, secondaryFg, subtitle = entry.subtitle, isLight = isLight) { openTarget(entry.target) }
                        }
                    }
                }
            }
        } else {
            item {
                GroupLabel("Клиент и обход", secondaryFg, false)
                InsetGroupCard(isLight) {
                    val curPresetRow by UiStyleManager.uiPreset.collectAsState()
                    PremiumNavRow(Icons.Rounded.Palette, Color(0xFF5E5CE6), "Оформление и стиль", UiStyleManager.presetLabel(curPresetRow), primaryFg, secondaryFg, swatchColor = liveAccent, isLight = isLight) { onOpenPage("appearance") }
                    InsetDivider(isLight)
                    PremiumNavRow(Icons.Rounded.Public, Color(0xFF30D158), "Обход DPI", dpiLabel, primaryFg, secondaryFg, valueTint = if (dpiOn) Color(0xFF30D158) else secondaryFg, isLight = isLight, onClick = onOpenDpi)
                    InsetDivider(isLight)
                    PremiumNavRow(Icons.Rounded.Block, Color(0xFFFF453A), "Реклама и лента", if (adBlockOn) "Вкл" else "Выкл", primaryFg, secondaryFg, isLight = isLight) { onOpenPage("ads_feed") }
                }
            }
            item {
                GroupLabel("Воспроизведение", secondaryFg, false)
                InsetGroupCard(isLight) {
                    PremiumNavRow(Icons.Rounded.PlayArrow, Color(0xFFFF9F0A), "Качество видео", "${formatQualityShort(wifiQ)} · ${formatQualityShort(mobileQ)}", primaryFg, secondaryFg, isLight = isLight) { onOpenPage("quality") }
                    InsetDivider(isLight)
                    val playVal = when {
                        bgPlay && screenOff -> "Фон + экран"
                        bgPlay -> "Фон"
                        screenOff -> "Экран выкл"
                        else -> "Обычный"
                    }
                    PremiumNavRow(Icons.Rounded.Headphones, Color(0xFF0A84FF), "Фон и плеер", playVal, primaryFg, secondaryFg, isLight = isLight) { onOpenPage("playback") }
                    InsetDivider(isLight)
                    PremiumNavRow(Icons.Rounded.ClosedCaption, Color(0xFF5AC8FA), "Озвучка и титры", if (autoYtRu) "RU дубляж" else "Оригинал", primaryFg, secondaryFg, isLight = isLight) { onOpenPage("audio_subs") }
                }
            }
            item {
                GroupLabel("Аккаунт и данные", secondaryFg, false)
                InsetGroupCard(isLight) {
                    val accVal = when {
                        confirmLogout -> "Выйти?"
                        isLoggedIn -> "Подключён"
                        else -> "Войти"
                    }
                    PremiumNavRow(
                        Icons.Rounded.Person,
                        Color(0xFF4285F4),
                        "Аккаунт Google",
                        accVal,
                        primaryFg,
                        secondaryFg,
                        valueTint = when {
                            confirmLogout -> Color(0xFFFF453A)
                            isLoggedIn -> Color(0xFF30D158)
                            else -> switchAccent
                        },
                        isLight = isLight,
                        onClick = onAccountClick
                    )
                    InsetDivider(isLight)
                    PremiumNavRow(Icons.Rounded.History, Color(0xFF8E8E93), "История, трафик и кэш", null, primaryFg, secondaryFg, isLight = isLight) { onOpenPage("data") }
                }
            }
            item {
                GroupLabel("Приложение", secondaryFg, false)
                InsetGroupCard(isLight) {
                    val hasUpd = updaterState.availableRelease != null
                    PremiumNavRow(
                        Icons.Rounded.Refresh,
                        Color(0xFF34C759),
                        "Обновления",
                        when {
                            updaterState.isChecking -> "Поиск..."
                            hasUpd -> updaterState.availableRelease!!.tagName
                            !updaterState.errorMessage.isNullOrBlank() -> "Ошибка"
                            else -> "Актуально"
                        },
                        primaryFg,
                        secondaryFg,
                        valueTint = when {
                            hasUpd -> Color(0xFF30D158)
                            !updaterState.errorMessage.isNullOrBlank() -> Color(0xFFFF453A)
                            else -> secondaryFg
                        },
                        subtitle = updaterState.errorMessage ?: updaterState.statusMessage,
                        isLight = isLight,
                        onClick = onUpdateClick
                    )
                    InsetDivider(isLight)
                    PremiumNavRow(
                        Icons.Rounded.Settings,
                        Color(0xFF8E8E93),
                        "Система и диагностика",
                        if (bugReports.isNotEmpty()) "Ошибок: ${bugReports.size}" else null,
                        primaryFg,
                        secondaryFg,
                        valueTint = if (bugReports.any { it.level == "CRASH" }) Color(0xFFFF9F0A) else secondaryFg,
                        isLight = isLight,
                        onClick = { onOpenPage("system") }
                    )
                }
            }
        }
    }
}

@Composable
private fun YtSectionHeader(title: String, primaryFg: Color) {
    Text(
        text = title,
        color = primaryFg,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun YtFlatRow(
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
    }
}

@Composable
private fun QuickStatusPill(
    label: String,
    active: Boolean,
    dotColor: Color,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        isLight && active -> Color.White
        isLight -> Color(0xFFECECF2)
        active -> Color(0xEB1E1E26)
        else -> Color(0xCC15151C)
    }
    val borderCol = when {
        isLight && active -> Color(0xFFD0D0DC)
        isLight -> Color(0xFFE0E0E8)
        active -> Color(0x28FFFFFF)
        else -> Color(0x14FFFFFF)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.7.dp, borderCol, CircleShape)
            .bounceClickable(scaleDown = 0.95f, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (active) dotColor else secondaryFg.copy(alpha = 0.45f)))
        Text(label, color = if (active) primaryFg else secondaryFg, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun GroupLabel(title: String, color: Color, isYtMode: Boolean) {
    Text(
        text = title,
        color = color,
        fontWeight = if (isYtMode) FontWeight.SemiBold else FontWeight.Medium,
        fontSize = if (isYtMode) 13.5.sp else 12.5.sp,
        modifier = Modifier.padding(start = if (isYtMode) 16.dp else 12.dp, top = if (isYtMode) 10.dp else 0.dp, bottom = 6.dp)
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
private fun PremiumNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String?,
    primaryFg: Color,
    secondaryFg: Color,
    valueTint: Color = secondaryFg,
    swatchColor: Color? = null,
    subtitle: String? = null,
    isLight: Boolean,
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
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconTint.copy(alpha = if (isLight) 0.14f else 0.18f))
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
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
            Text(value, color = valueTint, fontWeight = FontWeight.Normal, fontSize = 13.sp, maxLines = 1, softWrap = false)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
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
private fun DualSubPage(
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
