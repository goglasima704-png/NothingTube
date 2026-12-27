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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.AppUpdater
import com.nothingtube.app.data.AutoDownloadChannelsManager
import com.nothingtube.app.data.ContentFilterManager
import com.nothingtube.app.data.CrashBugTracker
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.SavedGoogleAccount
import com.nothingtube.app.data.SponsorBlockApi
import com.nothingtube.app.data.UiStyleExtras
import com.nothingtube.app.data.UiStyleManager
import com.nothingtube.app.data.UsageStatsManager
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.AvatarShapePreview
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
    val target: String
)

private fun formatQualityShort(height: Int): String = when {
    height <= 0 -> "Авто"
    height >= 2160 -> "4K"
    height >= 1440 -> "2K"
    else -> "${height}p"
}

private val LocalSettingsHasMiniPlayer = androidx.compose.runtime.compositionLocalOf { false }

@Composable
fun SettingsScreen(
    appVersion: String,
    isLoggedIn: Boolean,
    hasMiniPlayer: Boolean = false,
    onBack: (() -> Unit)? = null,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onAddAccount: () -> Unit = onOpenLogin,
    onSwitchAccount: (String?) -> Unit = {},
    onRemoveAccount: (String) -> Unit = {},
    onRegionChanged: () -> Unit = {},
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
    val sectionAccent = when {
        isYtMode -> secondaryFg
        !isLight && switchAccent.luminance() < 0.16f -> Color(0xFFC5CAD6)
        isLight && switchAccent.luminance() > 0.85f -> Color(0xFF1A1D24)
        else -> switchAccent
    }
    val monoIconTint = if (isLight) Color(0xFF3E4350) else Color(0xFFC6CBD6)

    val savedAccounts by YouTubeAuthManager.accounts.collectAsState()
    val activeAccount by YouTubeAuthManager.activeAccount.collectAsState()

    var page by remember { mutableStateOf("main") }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var showAccountsDialog by remember { mutableStateOf(false) }
    var showAntiSpoilerDialog by remember { mutableStateOf(false) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var showCrashTracker by remember { mutableStateOf(false) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }
    var activeRadioDialog by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeRadioDialog != null || showAccountsDialog || page != "main" || searchQuery.isNotEmpty() || searchActive) {
        NothingHaptics.tick()
        when {
            activeRadioDialog != null -> activeRadioDialog = null
            showAccountsDialog -> showAccountsDialog = false
            page == "subtitles" || page == "a11y" -> { page = "player"; statusNote = null }
            page == "timemanagement" -> { page = "account"; statusNote = null }
            page != "main" -> { page = "main"; statusNote = null }
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> searchActive = false
        }
    }

    val pickTakeoutFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val imported = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?.let { WatchHistoryManager.importGoogleTakeout(it) } ?: 0
                } catch (_: Throwable) {
                    -1
                }
            }
            statusNote = when {
                imported > 0 -> {
                    NothingHaptics.confirm()
                    "Импортировано подписок из Google Takeout: $imported"
                }
                imported == 0 -> "В файле не найдено подписок (выбери subscriptions.csv или .json)"
                else -> "Не удалось прочитать выбранный файл"
            }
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

    if (showAntiSpoilerDialog) AntiSpoilerSettingsDialog(onDismiss = { showAntiSpoilerDialog = false })
    if (showCodecTestDialog) DeviceCodecTestDialog(onDismiss = { showCodecTestDialog = false })
    if (showCrashTracker) CrashTrackerDialog(onDismiss = { showCrashTracker = false })

    if (showAccountsDialog) {
        YouTubeAccountsModalDialog(
            accounts = savedAccounts,
            activeAccountId = activeAccount?.id,
            isLight = isLight,
            onSelect = {
                showAccountsDialog = false
                onSwitchAccount(it)
            },
            onAdd = {
                showAccountsDialog = false
                onAddAccount()
            },
            onRemove = onRemoveAccount,
            onDismiss = { showAccountsDialog = false }
        )
    }

    when (activeRadioDialog) {
        "feed_preview" -> {
            val enabled by AppSettings.feedLivePreviewEnabled.collectAsState()
            val wifiOnly by AppSettings.feedPreviewWifiOnly.collectAsState()
            val cur = when {
                !enabled -> "off"
                wifiOnly -> "wifi"
                else -> "always"
            }
            YouTubeChoiceDialog(
                title = "Воспроизведение в фидах",
                options = listOf("always" to "Всегда включено", "wifi" to "Только по Wi-Fi", "off" to "Откл."),
                selectedId = cur,
                isLight = isLight,
                onSelect = {
                    when (it) {
                        "off" -> AppSettings.setFeedLivePreviewEnabled(false)
                        "wifi" -> { AppSettings.setFeedLivePreviewEnabled(true); AppSettings.setFeedPreviewWifiOnly(true) }
                        else -> { AppSettings.setFeedLivePreviewEnabled(true); AppSettings.setFeedPreviewWifiOnly(false) }
                    }
                    activeRadioDialog = null
                },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "region" -> {
            val cur by AppSettings.contentRegion.collectAsState()
            YouTubeChoiceDialog(
                title = "Местоположение",
                options = listOf("RU" to "Россия", "KZ" to "Казахстан", "US" to "США", "DE" to "Германия", "GB" to "Великобритания", "JP" to "Япония"),
                selectedId = cur,
                isLight = isLight,
                onSelect = {
                    AppSettings.setContentRegion(it)
                    onRegionChanged()
                    activeRadioDialog = null
                },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "dtap" -> {
            val dtapOn by AppSettings.doubleTapSeekEnabled.collectAsState()
            val dtapSec by AppSettings.doubleTapSeekSec.collectAsState()
            val cur = if (!dtapOn) "0" else dtapSec.toString()
            YouTubeChoiceDialog(
                title = "Перемотка двойным нажатием",
                options = listOf("0" to "Выкл", "5" to "5 секунд", "10" to "10 секунд", "15" to "15 секунд", "20" to "20 секунд", "30" to "30 секунд"),
                selectedId = cur,
                isLight = isLight,
                onSelect = {
                    val v = it.toIntOrNull() ?: 10
                    if (v <= 0) AppSettings.setDoubleTapSeekEnabled(false)
                    else { AppSettings.setDoubleTapSeekEnabled(true); AppSettings.setDoubleTapSeekSec(v) }
                    activeRadioDialog = null
                },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "sub_size" -> {
            val cur by AppSettings.subtitleSizeSp.collectAsState()
            YouTubeChoiceDialog(
                title = "Размер субтитров",
                options = listOf("12" to "Очень мелкий", "16" to "Мелкий", "20" to "Средний", "24" to "Крупный", "28" to "Очень крупный"),
                selectedId = cur.toString(),
                isLight = isLight,
                onSelect = { AppSettings.setSubtitleSizeSp(it.toIntOrNull() ?: 16); activeRadioDialog = null },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "sub_align" -> {
            val cur by AppSettings.subtitleAlign.collectAsState()
            YouTubeChoiceDialog(
                title = "Позиция субтитров",
                options = listOf("left" to "Слева", "center" to "По центру", "right" to "Справа"),
                selectedId = cur,
                isLight = isLight,
                onSelect = { AppSettings.setSubtitleAlign(it); activeRadioDialog = null },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "a11y_hide" -> {
            val cur by AppSettings.a11yHideDelaySec.collectAsState()
            YouTubeChoiceDialog(
                title = "Скрывать элементы управления",
                options = listOf("0" to "Никогда", "3" to "Через 3 секунды", "5" to "Через 5 секунд", "10" to "Через 10 секунд", "30" to "Через 30 секунд"),
                selectedId = cur.toString(),
                isLight = isLight,
                onSelect = { AppSettings.setA11yHideDelaySec(it.toIntOrNull() ?: 0); activeRadioDialog = null },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "break_min" -> {
            val cur by AppSettings.breakReminderMinutes.collectAsState()
            YouTubeChoiceDialog(
                title = "Напоминать делать перерывы",
                options = listOf("0" to "Отключено", "15" to "Каждые 15 минут", "30" to "Каждые 30 минут", "60" to "Каждый час", "90" to "Каждые 1.5 часа"),
                selectedId = cur.toString(),
                isLight = isLight,
                onSelect = { AppSettings.setBreakReminderMinutes(it.toIntOrNull() ?: 0); activeRadioDialog = null },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "bedtime_hour" -> {
            val cur by AppSettings.bedtimeHour.collectAsState()
            YouTubeChoiceDialog(
                title = "Время сна",
                options = listOf("21" to "21:00", "22" to "22:00", "23" to "23:00", "0" to "00:00", "1" to "01:00"),
                selectedId = cur.toString(),
                isLight = isLight,
                onSelect = {
                    AppSettings.setBedtimeHour(it.toIntOrNull() ?: 23)
                    AppSettings.setBedtimeReminderEnabled(true)
                    activeRadioDialog = null
                },
                onDismiss = { activeRadioDialog = null }
            )
        }
        "shorts_limit" -> {
            val cur by AppSettings.shortsDailyLimitMinutes.collectAsState()
            YouTubeChoiceDialog(
                title = "Ограничение для Shorts",
                options = listOf("0" to "Отключено", "15" to "15 минут", "30" to "30 минут", "45" to "45 минут", "60" to "1 час"),
                selectedId = cur.toString(),
                isLight = isLight,
                onSelect = { AppSettings.setShortsDailyLimitMinutes(it.toIntOrNull() ?: 0); activeRadioDialog = null },
                onDismiss = { activeRadioDialog = null }
            )
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalSettingsHasMiniPlayer provides hasMiniPlayer) {
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (liteMode) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                val forward = initialState == "main" || (initialState == "player" && (targetState == "subtitles" || targetState == "a11y")) || (initialState == "account" && targetState == "timemanagement")
                if (forward) {
                    (slideInHorizontally(tween(200, easing = glide)) { it / 6 } + fadeIn(tween(140)))
                        .togetherWith(slideOutHorizontally(tween(140, easing = glide)) { -it / 12 } + fadeOut(tween(100)))
                } else {
                    (slideInHorizontally(tween(200, easing = glide)) { -it / 6 } + fadeIn(tween(140)))
                        .togetherWith(slideOutHorizontally(tween(140, easing = glide)) { it / 12 } + fadeOut(tween(100)))
                }
            }
        },
        label = "cleanSettingsNav",
        modifier = Modifier.fillMaxSize()
    ) { currentPage ->
        when (currentPage) {
            "main" -> MainSettingsHub(
                appVersion = appVersion,
                isYtMode = isYtMode,
                uiPreset = uiPreset,
                isLoggedIn = isLoggedIn,
                activeAccount = activeAccount,
                savedAccountsCount = savedAccounts.size,
                searchActive = searchActive,
                searchQuery = searchQuery,
                onToggleSearch = {
                    searchActive = !searchActive
                    if (!searchActive) searchQuery = ""
                },
                onSearchChange = { searchQuery = it },
                sectionAccent = sectionAccent,
                monoIconTint = monoIconTint,
                primaryFg = primaryFg,
                secondaryFg = secondaryFg,
                isLight = isLight,
                onBack = onBack,
                onOpenPage = { page = it; statusNote = null },
                onOpenAccounts = { showAccountsDialog = true },
                onOpenDpi = onOpenDpiDialog,
                onOpenSponsorBlock = onOpenSponsorBlock,
                onOpenAntiSpoiler = { showAntiSpoilerDialog = true },
                onOpenUiCustomizer = onOpenUiCustomizer,
                onOpenPlayerCustomizer = onOpenPlayerOverlayCustomizer,
                onOpenGestureZones = onOpenGestureZones,
                onOpenBackup = onOpenBackupDialog,
                onOpenCodecs = { showCodecTestDialog = true },
                onOpenBugs = { showCrashTracker = true },
                onUpdateClick = {
                    val st = AppUpdater.state.value
                    if (st.availableRelease != null) AppUpdater.openUpdateDialog()
                    else AppUpdater.checkForUpdates(context, manual = true)
                }
            )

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
                val dynColors by UiStyleExtras.dynamicColorsEnabled.collectAsState()
                val appFont by UiStyleExtras.appFontStyle.collectAsState()
                val avatarShape by UiStyleExtras.avatarShape.collectAsState()
                val avatarSpin by UiStyleExtras.avatarSpinEnabled.collectAsState()
                val activeArgb = if (accentId == "custom") customArgb else AppSettings.accentColorArgb(accentId)
                val hasWall = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()

                SettingsSubPage(title = "Внешний вид", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Стиль и тема", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Режим интерфейса", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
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
                            }
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow(
                                    title = "Цвета из обоев (Material You)",
                                    subtitle = "Палитра акцента подстраивается под обои системы",
                                    checked = dynColors,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg,
                                    accent = switchAccent,
                                    onCheckedChange = { UiStyleExtras.setDynamicColorsEnabled(context, it) }
                                )
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Tune, monoIconTint, "Панели и вкладки", "Порядок вкладок и позиция нижней панели", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenUiCustomizer)
                        }
                    }
                    item {
                        GroupLabel("Значок приложения", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AppIconPickerRow(
                                isLight = isLight,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = sectionAccent,
                                onIconChanged = { label -> statusNote = "Значок изменён на «$label»" }
                            )
                        }
                    }
                    item {
                        GroupLabel("Шрифт и аватарки", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text("Шрифт интерфейса", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf("default" to "Стандарт", "serif" to "Засечки", "mono" to "Моно").forEach { (id, lbl) ->
                                        val sel = appFont == id
                                        val pillBg = if (sel) sectionAccent.copy(alpha = if (isLight) 0.16f else 0.22f) else if (isLight) Color(0xFFECEEF3) else Color(0xFF21242E)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(pillBg)
                                                .clickable {
                                                    NothingHaptics.tick()
                                                    UiStyleExtras.setAppFontStyle(context, id)
                                                }
                                                .padding(vertical = 10.dp)
                                        ) {
                                            Text(lbl, color = if (sel) primaryFg else secondaryFg, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text("Форма аватарок", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf("circle" to "Круг", "squircle" to "Квадрат", "cookie" to "Печенька", "wave" to "Волны").forEach { (id, lbl) ->
                                        val sel = avatarShape == id
                                        val boxBg = if (sel) sectionAccent.copy(alpha = if (isLight) 0.15f else 0.20f) else if (isLight) Color(0xFFECEEF3) else Color(0xFF1F222C)
                                        val figCol = if (sel) sectionAccent else if (isLight) Color(0xFF9EA4B2) else Color(0xFF7B8090)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(boxBg)
                                                .clickable {
                                                    NothingHaptics.tick()
                                                    UiStyleExtras.setAvatarShape(context, id)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                        ) {
                                            AvatarShapePreview(shapeId = id, color = figCol, modifier = Modifier.size(34.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(lbl, color = if (sel) primaryFg else secondaryFg, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            if (avatarShape != "circle") {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow("Вращение фигурки", "Контур аватарки медленно вращается", avatarSpin, primaryFg, secondaryFg, switchAccent) { UiStyleExtras.setAvatarSpinEnabled(context, it) }
                            }
                        }
                    }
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
                        item {
                            GroupLabel("Карточки и нижняя панель", sectionAccent, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                    Text("Карточки в ленте", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    SmoothSegmentedControl(
                                        options = listOf("cards" to "Плитки", "youtube" to "Во всю ширину"),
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
                        if (uiPreset == "custom") {
                            item {
                                val cardRadius by UiStyleManager.customCardRadius.collectAsState()
                                val thumbRadius by UiStyleManager.customThumbRadius.collectAsState()
                                val cardAlpha by UiStyleManager.customCardAlpha.collectAsState()
                                val fontScale by UiStyleManager.customFontScale.collectAsState()
                                val avatarSize by UiStyleManager.customAvatarSize.collectAsState()
                                val showAvatar by UiStyleManager.customShowAvatar.collectAsState()
                                val showDuration by UiStyleManager.customShowDuration.collectAsState()
                                val showMeta by UiStyleManager.customShowMeta.collectAsState()
                                val showProgress by UiStyleManager.customShowProgress.collectAsState()
                                val showMenu by UiStyleManager.customShowMenuBtn.collectAsState()
                                GroupLabel("Конструктор режима «Свой»", sectionAccent, isYtMode)
                                AdaptiveGroupContainer(isYtMode, isLight) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Скругление карточек", color = secondaryFg, fontSize = 12.5.sp)
                                            Text("${cardRadius}dp", color = primaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(value = cardRadius.toFloat(), onValueChange = { UiStyleManager.setCustomCardRadius(it.roundToInt()) }, valueRange = 0f..28f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Скругление обложки", color = secondaryFg, fontSize = 12.5.sp)
                                            Text("${thumbRadius}dp", color = primaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(value = thumbRadius.toFloat(), onValueChange = { UiStyleManager.setCustomThumbRadius(it.roundToInt()) }, valueRange = 0f..24f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Прозрачность карточек", color = secondaryFg, fontSize = 12.5.sp)
                                            Text("${(cardAlpha * 100f).roundToInt()}%", color = primaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(value = cardAlpha, onValueChange = { UiStyleManager.setCustomCardAlpha(it) }, valueRange = 0.25f..1.0f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Масштаб шрифтов", color = secondaryFg, fontSize = 12.5.sp)
                                            Text("${(fontScale * 100f).roundToInt()}%", color = primaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(value = fontScale, onValueChange = { UiStyleManager.setCustomFontScale(it) }, valueRange = 0.80f..1.30f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Размер аватара канала", color = secondaryFg, fontSize = 12.5.sp)
                                            Text("${avatarSize}dp", color = primaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(value = avatarSize.toFloat(), onValueChange = { UiStyleManager.setCustomAvatarSize(it.roundToInt()) }, valueRange = 24f..48f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = switchAccent, inactiveTrackColor = if (isLight) Color(0xFFE0E0E8) else Color(0xFF2C2C34)))
                                    }
                                    AdaptiveDivider(isYtMode, isLight, indented = false)
                                    AdaptiveSwitchRow("Показывать аватар канала", null, showAvatar, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomShowAvatar(it) }
                                    AdaptiveDivider(isYtMode, isLight, indented = false)
                                    AdaptiveSwitchRow("Показывать длительность", null, showDuration, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomShowDuration(it) }
                                    AdaptiveDivider(isYtMode, isLight, indented = false)
                                    AdaptiveSwitchRow("Показывать просмотры и дату", null, showMeta, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomShowMeta(it) }
                                    AdaptiveDivider(isYtMode, isLight, indented = false)
                                    AdaptiveSwitchRow("Показывать полосу прогресса", null, showProgress, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomShowProgress(it) }
                                    AdaptiveDivider(isYtMode, isLight, indented = false)
                                    AdaptiveSwitchRow("Показывать кнопку меню (⋮)", null, showMenu, primaryFg, secondaryFg, switchAccent) { UiStyleManager.setCustomShowMenuBtn(it) }
                                    AdaptiveDivider(isYtMode, isLight, indented = false)
                                    AdaptiveActionRow("Сбросить режим «Свой»", "Вернуть стандартные размеры и скругления", "Сброс", primaryFg, secondaryFg, isLight) {
                                        UiStyleManager.resetCustomStyle()
                                        NothingHaptics.confirm()
                                        statusNote = "Параметры режима «Свой» сброшены"
                                    }
                                }
                            }
                        }
                        item {
                            GroupLabel("Акцентный цвет", sectionAccent, isYtMode)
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
                            GroupLabel("Цвет текста", sectionAccent, isYtMode)
                            AdaptiveGroupContainer(isYtMode, isLight) {
                                AdaptiveSwitchRow("Свой цвет текста", "Красит заголовки и подписи в интерфейсе", customTextOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setCustomTextColorEnabled(it) }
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
                            GroupLabel("Обои и эффекты", sectionAccent, isYtMode)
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
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                }
            }

            "player" -> {
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                val dtapOn by AppSettings.doubleTapSeekEnabled.collectAsState()
                val dtapSec by AppSettings.doubleTapSeekSec.collectAsState()
                val holdOn by AppSettings.holdSpeedEnabled.collectAsState()
                val pinchOn by AppSettings.pinchZoomEnabled.collectAsState()
                val autoplayNext by AppSettings.autoplayNextEnabled.collectAsState()
                val zoomFill by AppSettings.defaultZoomFill.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
                val screenOff by AppSettings.screenOffPlaybackEnabled.collectAsState()
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
                val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
                val statsDef by AppSettings.statsForNerdsDefault.collectAsState()

                SettingsSubPage(title = "Плеер и жесты", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Жесты управления", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow(
                                title = "Свайпы яркости и громкости",
                                subtitle = "Регулировка яркости и звука свайпами в полном экране",
                                checked = swipeOn,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) }
                            )
                            if (swipeOn) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveNavRow(Icons.Rounded.Tune, monoIconTint, "Зоны и размер меню жестов", "Ширина зон яркости/звука и масштаб индикатора", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenGestureZones)
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Двойной тап (перемотка)", if (!dtapOn) "Выкл" else "$dtapSec сек", primaryFg, secondaryFg) { activeRadioDialog = "dtap" }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Ускорение при удержании", "Зажать палец на видео для быстрой перемотки", holdOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setHoldSpeedEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Растянуть щипком (2 пальца)", "Масштабирование видео в полном экране", pinchOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setPinchZoomEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.VideoLibrary, monoIconTint, "Кнопки плеера (HUD)", "Скрыть лишние кнопки, поменять размер и шаг", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenPlayerOverlayCustomizer)
                        }
                    }
                    item {
                        GroupLabel("Воспроизведение и фон", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Следующее видео", "Автоматический запуск следующего ролика", autoplayNext, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoplayNextEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Растянуть на весь экран", "Всегда заполнять экран в горизонтальном режиме", zoomFill, primaryFg, secondaryFg, switchAccent) { AppSettings.setDefaultZoomFill(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Картинка в картинке (PiP)", "Плавающее окно при сворачивании приложения", pipOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setPipEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Фоновый звук", "Продолжать воспроизведение при сворачивании", bgPlay, primaryFg, secondaryFg, switchAccent) { AppSettings.setBackgroundPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("При выключенном экране", "Не ставить паузу при блокировке телефона", screenOff, primaryFg, secondaryFg, switchAccent) { AppSettings.setScreenOffPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Ночной режим звука", "Сглаживает резкие крики и перепады громкости", nightAudio, primaryFg, secondaryFg, switchAccent) { AppSettings.setNightAudioEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Мини-плеер внутри приложения", "Сворачивать видео при возврате в ленту", miniOn, primaryFg, secondaryFg, switchAccent) {
                                AppSettings.setMiniPlayerEnabled(it)
                                if (!it) onMiniPlayerDisabled()
                            }
                            if (miniOn && !isYtMode) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                                    SmoothSegmentedControl(
                                        options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                        selectedId = miniStyle,
                                        onSelect = { AppSettings.setMiniPlayerStyle(it) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        GroupLabel("Субтитры и прочее", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveNavRow(Icons.Rounded.ClosedCaption, monoIconTint, "Субтитры", "Размер, позиция и авто-включение", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { page = "subtitles" }
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.Headphones, monoIconTint, "Спец. возможности и вибрация", "Задержка скрытия HUD и тактильный отклик", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { page = "a11y" }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Статистика для сисадминов", "Показывать кодек, буфер и битрейт поверх видео", statsDef, primaryFg, secondaryFg, switchAccent) { AppSettings.setStatsForNerdsDefault(it) }
                        }
                    }
                }
            }

            "quality" -> {
                val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val highAudio by AppSettings.highAudioQuality.collectAsState()
                val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                val dlWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
                val prevWifiOnly by AppSettings.feedPreviewWifiOnly.collectAsState()
                val targetFps by AppSettings.targetFps.collectAsState()
                val availFps by DisplayRefreshManager.availableTargets.collectAsState()
                val lowerMobQ = mobileQ in 1..480
                val dataSaverActive = lowerMobQ && dlWifiOnly && prevWifiOnly

                SettingsSubPage(title = "Качество и скорость", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Разрешение видео и аудио", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("По Wi-Fi", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        AdaptiveChip(lbl, wifiQ == h, switchAccent, isLight, isYtMode) { AppSettings.setWifiQualityHeight(h) }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("По мобильной сети (4G/5G)", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                        AdaptiveChip(lbl, mobileQ == h, switchAccent, isLight, isYtMode) { AppSettings.setMobileQualityHeight(h) }
                                    }
                                }
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Максимальное качество аудио", "Выбирать аудиодорожку с самым высоким битрейтом", highAudio, primaryFg, secondaryFg, switchAccent) { AppSettings.setHighAudioQuality(it) }
                        }
                    }
                    item {
                        GroupLabel("Улучшение картинки (GPU)", sectionAccent, isYtMode)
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
                    item {
                        GroupLabel("Экономия трафика и производительность", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow(
                                title = "Режим экономии трафика",
                                subtitle = "480p на мобильной сети, загрузки и превью только по Wi-Fi",
                                checked = dataSaverActive,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { on ->
                                    AppSettings.setMobileQualityHeight(if (on) 480 else 0)
                                    AppSettings.setDownloadWifiOnly(on)
                                    AppSettings.setFeedPreviewWifiOnly(on)
                                    if (on) AppSettings.setHighAudioQuality(false)
                                }
                            )
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Загружать только по Wi-Fi", null, dlWifiOnly, primaryFg, secondaryFg, switchAccent) { AppSettings.setDownloadWifiOnly(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Лёгкий режим (Lite)", "Меньше RAM и тяжёлых анимаций", liteMode, primaryFg, secondaryFg, switchAccent) { AppSettings.applyPerformancePreset(it) }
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
                            AdaptiveNavRow(Icons.Rounded.Speed, monoIconTint, "Тест кодеков устройства", "AV1, VP9, H.264, HDR", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { showCodecTestDialog = true }
                        }
                    }
                }
            }

            "feed" -> {
                val autoSkip by AppSettings.autoSkipAds.collectAsState()
                val sbEnabled by AppSettings.sbEnabled.collectAsState()
                val sbCats by AppSettings.sbCategories.collectAsState()
                val spoilerOn by ContentFilterManager.enabled.collectAsState()
                val spoilerWords by ContentFilterManager.blockedWords.collectAsState()
                val spoilerChannels by ContentFilterManager.blockedChannels.collectAsState()
                val antiClickbait by AppSettings.antiClickbaitEnabled.collectAsState()
                val hideViews by UiStyleExtras.hideFeedViews.collectAsState()
                val hideLive by UiStyleExtras.hideLiveStreams.collectAsState()
                val hideOld by UiStyleExtras.hideOldVideos.collectAsState()
                val restricted by AppSettings.restrictedModeEnabled.collectAsState()
                val feedPrev by AppSettings.feedLivePreviewEnabled.collectAsState()
                val feedPrevWifi by AppSettings.feedPreviewWifiOnly.collectAsState()
                val feedLbl = when {
                    !feedPrev -> "Откл."
                    feedPrevWifi -> "Только по Wi-Fi"
                    else -> "Всегда"
                }

                SettingsSubPage(title = "Лента и реклама", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Блокировка рекламы", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Автопропуск рекламы", "Вырезает встроенную рекламу и спонсоров", autoSkip, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoSkipAds(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Block, monoIconTint, "Категории SponsorBlock", "Спонсоры, интро, аутро, самореклама", if (sbEnabled) "${sbCats.size} акт." else "Выкл", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenSponsorBlock)
                        }
                    }
                    item {
                        GroupLabel("Фильтры ленты", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Скрывать прямые эфиры", "Убирает трансляции из главной ленты", hideLive, primaryFg, secondaryFg, switchAccent) { UiStyleExtras.setHideLiveStreams(context, it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Скрывать видео старше года", "Фильтрует старые ролики в ленте", hideOld, primaryFg, secondaryFg, switchAccent) { UiStyleExtras.setHideOldVideos(context, it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Скрыть количество просмотров", "Прячет число просмотров в карточках", hideViews, primaryFg, secondaryFg, switchAccent) { UiStyleExtras.setHideFeedViews(context, it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Анти-кликбейт (DeArrow)", "Спокойные заголовки и реальные кадры", antiClickbait, primaryFg, secondaryFg, switchAccent) { AppSettings.setAntiClickbaitEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Block, monoIconTint, "Анти-спойлер", "Стоп-слова и чёрный список каналов", if (!spoilerOn) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { showAntiSpoilerDialog = true }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Воспроизведение в фидах", feedLbl, primaryFg, secondaryFg) { activeRadioDialog = "feed_preview" }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Безопасный режим", "Скрывает видео с возрастными ограничениями", restricted, primaryFg, secondaryFg, switchAccent) {
                                AppSettings.setRestrictedModeEnabled(it)
                                onRegionChanged()
                            }
                        }
                    }
                }
            }

            "network" -> {
                val dpiMode by AppSettings.dpiBypassMode.collectAsState()
                val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
                val region by AppSettings.contentRegion.collectAsState()
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
                val dpiLabel = if (vpnActive) "Через VPN" else AppSettings.dpiModeLabel(dpiMode)

                SettingsSubPage(title = "Сеть и озвучка", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Обход блокировок", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveNavRow(Icons.Rounded.Public, monoIconTint, "Автопилот DPI", "Встроенный ByeDPI без VPN для Wi-Fi и 4G/5G", dpiLabel, valueTint = if (vpnActive || dpiMode != "off") Color(0xFF30D158) else secondaryFg, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenDpiDialog)
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Местоположение (регион)", AppSettings.contentRegionLabel(region), primaryFg, secondaryFg) { activeRadioDialog = "region" }
                        }
                    }
                    item {
                        GroupLabel("Озвучка и перевод видео", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Русская озвучка YouTube", "Автоматически выбирать русскую дорожку", autoYtRu, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoYtRuDub(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Озвучка Яндекса (VOT)", "Закадровый перевод для зарубежных видео", allowVot, primaryFg, secondaryFg, switchAccent) { AppSettings.setAllowYandexVotFallback(it) }
                        }
                    }
                    item {
                        GroupLabel("Ссылки", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Спрашивать при открытии ссылок", "Выбор между NothingTube и официальным YouTube", askLinks, primaryFg, secondaryFg, switchAccent) { AppSettings.setAskBeforeOpeningLinks(it) }
                        }
                    }
                }
            }

            "account" -> {
                val hist by WatchHistoryManager.history.collectAsState()
                val searchHist by WatchHistoryManager.searchHistory.collectAsState()
                val autoDlFavOn by AppSettings.autoDownloadFavChannels.collectAsState()
                val autoDlFavList by AutoDownloadChannelsManager.channels.collectAsState()
                val bugReports by CrashBugTracker.reports.collectAsState()

                SettingsSubPage(title = "Аккаунт и данные", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Аккаунт и время", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveNavRow(
                                icon = Icons.Rounded.Person,
                                tint = monoIconTint,
                                title = "Аккаунты Google",
                                subtitle = activeAccount?.handle?.takeIf { it.isNotBlank() } ?: if (isLoggedIn) "Подключён" else "Не выполнен вход",
                                value = activeAccount?.name ?: "Войти",
                                valueTint = if (isLoggedIn) Color(0xFF30D158) else sectionAccent,
                                isYtMode = isYtMode,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight,
                                onClick = { showAccountsDialog = true }
                            )
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.Timer, monoIconTint, "Тайм-менеджмент", "Статистика, напоминания о сне и лимит Shorts", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { page = "timemanagement" }
                        }
                    }
                    item {
                        GroupLabel("История и загрузки", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveActionRow("История просмотров", "Сохранено видео: ${hist.size}", "Очистить", primaryFg, secondaryFg, isLight) {
                                WatchHistoryManager.clearHistory()
                                NothingHaptics.confirm()
                                statusNote = "История просмотров очищена"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("История поиска", "Сохранено запросов: ${searchHist.size}", "Очистить", primaryFg, secondaryFg, isLight) {
                                WatchHistoryManager.clearSearchHistory()
                                NothingHaptics.confirm()
                                statusNote = "История поиска очищена"
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Автозагрузка любимых каналов", "Сохранять новинки каналов по Wi-Fi", autoDlFavOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoDownloadFavChannels(it) }
                            if (autoDlFavList.isNotEmpty()) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveActionRow("Выбрано каналов: ${autoDlFavList.size}", autoDlFavList.take(2).joinToString(", ") { it.name }, "Проверить", primaryFg, secondaryFg, isLight) {
                                    scope.launch {
                                        val n = AutoDownloadChannelsManager.syncNow(context, force = true)
                                        statusNote = if (n > 0) "В очереди: $n" else "Новых видео нет"
                                    }
                                }
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveActionRow("Импорт подписок (Takeout)", "Файл subscriptions.csv или .json", "Импорт", primaryFg, secondaryFg, isLight) {
                                pickTakeoutFile.launch(arrayOf("text/*", "application/json", "*/*"))
                            }
                        }
                    }
                    item {
                        GroupLabel("Память и бэкап", sectionAccent, isYtMode)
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
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Download, monoIconTint, "Резервная копия JSON", "Экспорт и импорт всех настроек", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenBackupDialog)
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.AutoAwesome, monoIconTint, "Мастер быстрой настройки", "Пройти стартовую настройку заново", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { AppSettings.setOnboardingCompleted(false) }
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.BugReport, monoIconTint, "Отчёты об ошибках", value = if (bugReports.isNotEmpty()) "${bugReports.size}" else null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { showCrashTracker = true }
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                    }
                }
            }

            "timemanagement" -> {
                val stats by UsageStatsManager.stats.collectAsState()
                val bedtimeOn by AppSettings.bedtimeReminderEnabled.collectAsState()
                val bedtimeHour by AppSettings.bedtimeHour.collectAsState()
                val breakMin by AppSettings.breakReminderMinutes.collectAsState()
                val shortsLimit by AppSettings.shortsDailyLimitMinutes.collectAsState()
                SettingsSubPage(title = "Тайм-менеджмент", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "account" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveActionRow(
                                title = "Время просмотра",
                                subtitle = "В клиенте: ${UsageStatsManager.formatDurationRu(stats.totalAppSec)} · Видео: ${UsageStatsManager.formatDurationRu(stats.totalWatchSec)} · SponsorBlock: ${UsageStatsManager.formatDurationRu(stats.sponsorSavedSec)}",
                                actionLabel = "Сброс",
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                isLight = isLight
                            ) {
                                UsageStatsManager.resetStats()
                                NothingHaptics.confirm()
                                statusNote = "Статистика сброшена"
                            }
                        }
                    }
                    item {
                        GroupLabel("Напоминания и лимиты", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().clickable { activeRadioDialog = "bedtime_hour" }.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Напоминать, что пора спать", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(if (bedtimeOn) "Каждый день в ${String.format(Locale.US, "%02d:00", bedtimeHour)}" else "Отключено", color = secondaryFg, fontSize = 12.5.sp)
                                }
                                Switch(checked = bedtimeOn, onCheckedChange = { NothingHaptics.tick(); AppSettings.setBedtimeReminderEnabled(it) }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = switchAccent))
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().clickable { activeRadioDialog = "break_min" }.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Напоминать делать перерывы", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(if (breakMin > 0) "Каждые $breakMin мин" else "Отключено", color = secondaryFg, fontSize = 12.5.sp)
                                }
                                Switch(checked = breakMin > 0, onCheckedChange = { NothingHaptics.tick(); AppSettings.setBreakReminderMinutes(if (it) 30 else 0) }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = switchAccent))
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().clickable { activeRadioDialog = "shorts_limit" }.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Ограничение для Shorts", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(if (shortsLimit > 0) "$shortsLimit мин в день" else "Отключено", color = secondaryFg, fontSize = 12.5.sp)
                                }
                                Switch(checked = shortsLimit > 0, onCheckedChange = { NothingHaptics.tick(); AppSettings.setShortsDailyLimitMinutes(if (it) 30 else 0) }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = switchAccent))
                            }
                        }
                    }
                }
            }

            "subtitles" -> {
                val capDef by AppSettings.captionsDefaultEnabled.collectAsState()
                val subSize by AppSettings.subtitleSizeSp.collectAsState()
                val subAlign by AppSettings.subtitleAlign.collectAsState()
                val sizeName = when (subSize) {
                    12 -> "Очень мелкий"
                    16 -> "Мелкий"
                    20 -> "Средний"
                    24 -> "Крупный"
                    else -> "Очень крупный"
                }
                val alignName = when (subAlign) {
                    "left" -> "Слева"
                    "right" -> "Справа"
                    else -> "По центру"
                }
                SettingsSubPage(title = "Субтитры", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "player" }) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isYtMode) 16.dp else 0.dp, vertical = 6.dp)
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFFDCDCE0))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.16f, h * 0.25f))
                                val hill = Path().apply {
                                    moveTo(0f, h)
                                    lineTo(0f, h * 0.62f)
                                    quadraticBezierTo(w * 0.22f, h * 0.34f, w * 0.44f, h * 0.56f)
                                    quadraticBezierTo(w * 0.72f, h * 0.16f, w, h * 0.48f)
                                    lineTo(w, h)
                                    close()
                                }
                                drawPath(hill, color = Color.White)
                            }
                            val boxAlign = when (subAlign) {
                                "left" -> Alignment.BottomStart
                                "right" -> Alignment.BottomEnd
                                else -> Alignment.BottomCenter
                            }
                            Box(
                                modifier = Modifier
                                    .align(boxAlign)
                                    .padding(14.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xE0141414))
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Так будут выглядеть субтитры",
                                    color = Color.White,
                                    fontSize = (subSize * 0.85f).coerceIn(11f, 22f).sp,
                                    textAlign = when (subAlign) {
                                        "left" -> TextAlign.Start
                                        "right" -> TextAlign.End
                                        else -> TextAlign.Center
                                    }
                                )
                            }
                        }
                    }
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Авто-включение субтитров", "Включать субтитры при запуске видео", capDef, primaryFg, secondaryFg, switchAccent) { AppSettings.setCaptionsDefaultEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Размер субтитров", "$sizeName (${subSize}sp)", primaryFg, secondaryFg) { activeRadioDialog = "sub_size" }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Позиция субтитров", alignName, primaryFg, secondaryFg) { activeRadioDialog = "sub_align" }
                        }
                    }
                }
            }

            "a11y" -> {
                val a11yOn by AppSettings.a11yControlsEnabled.collectAsState()
                val hideSec by AppSettings.a11yHideDelaySec.collectAsState()
                val haptic by AppSettings.hapticProfile.collectAsState()
                val hideLbl = if (hideSec <= 0) "Никогда" else "Через $hideSec сек."
                SettingsSubPage(title = "Спец. возможности", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "player" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Задержка скрытия HUD", "Удерживать кнопки управления на экране", a11yOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setA11yControlsEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Box(modifier = Modifier.alpha(if (a11yOn) 1f else 0.45f)) {
                                YtValueRow("Скрывать кнопки", hideLbl, primaryFg, secondaryFg) { if (a11yOn) activeRadioDialog = "a11y_hide" }
                            }
                        }
                    }
                    item {
                        GroupLabel("Тактильный отклик", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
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
}

@Composable
private fun MainSettingsHub(
    appVersion: String,
    isYtMode: Boolean,
    uiPreset: String,
    isLoggedIn: Boolean,
    activeAccount: SavedGoogleAccount?,
    savedAccountsCount: Int,
    searchActive: Boolean,
    searchQuery: String,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    sectionAccent: Color,
    monoIconTint: Color,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onBack: (() -> Unit)?,
    onOpenPage: (String) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenDpi: () -> Unit,
    onOpenSponsorBlock: () -> Unit,
    onOpenAntiSpoiler: () -> Unit,
    onOpenUiCustomizer: () -> Unit,
    onOpenPlayerCustomizer: () -> Unit,
    onOpenGestureZones: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenCodecs: () -> Unit,
    onOpenBugs: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    val activeDpiTitle by com.nothingtube.app.data.NativeByeDpiEngine.activePresetTitle.collectAsState()

    val ytBg = if (isLight) Color.White else Color(0xFF0F0F0F)
    val mainListState = rememberLazyListState()
    val dpiShort = when {
        vpnActive -> "VPN"
        dpiMode == "off" -> "Выкл"
        else -> activeDpiTitle
    }

    val searchItems = remember {
        listOf(
            SettingsSearchEntry("Свайпы яркости и громкости", "Включить, отключить или настроить зоны жестов", "жесты яркость громкость свайп звук убрать отключить зоны", Icons.Rounded.Tune, "player"),
            SettingsSearchEntry("Зоны и размер меню жестов", "Ширина зон и масштаб индикатора яркости/звука", "жесты яркость громкость зоны размер", Icons.Rounded.Tune, "act:gestures"),
            SettingsSearchEntry("Кнопки плеера (HUD)", "Скрыть кнопки, шаг двойного тапа, удержание 2x", "кнопки плеер hud двойной тап удержание щипок", Icons.Rounded.VideoLibrary, "act:player"),
            SettingsSearchEntry("Внешний вид", "Тема, цвета, Material You, шрифт, значок, аватарки, обои, снег", "тема цвет значок иконка шрифт аватар обои снег ambilight стиль youtube nothingtube", Icons.Rounded.Palette, "appearance"),
            SettingsSearchEntry("Панели и вкладки", "Порядок вкладок и расположение нижней панели", "панель вкладки навигация порядок", Icons.Rounded.Tune, "act:ui"),
            SettingsSearchEntry("Плеер и жесты", "Жесты, PiP, мини-плеер, фоновый звук, субтитры", "плеер pip фон экран миниплеер пауза звук ночной субтитры", Icons.Rounded.PlayArrow, "player"),
            SettingsSearchEntry("Качество и скорость", "Wi-Fi, 4G, аудио, GPU, трафик, Гц, Lite, кодеки", "качество 4k 1080p wifi 4g трафик экономия гц fps lite кодеки", Icons.Rounded.Speed, "quality"),
            SettingsSearchEntry("Лента и реклама", "SponsorBlock, реклама, эфиры, старые видео, просмотры", "реклама sponsorblock спонсор лента эфиры просмотры кликбейт спойлер", Icons.Rounded.Block, "feed"),
            SettingsSearchEntry("Сеть и озвучка", "Обход DPI, ByeDPI, VPN, регион, русская озвучка", "dpi byedpi vpn обход регион язык озвучка яндекс перевод ссылки", Icons.Rounded.Public, "network"),
            SettingsSearchEntry("Автопилот DPI", "Выбор стратегии обхода для Wi-Fi и 4G/5G", "dpi byedpi стратегия обход", Icons.Rounded.Public, "act:dpi"),
            SettingsSearchEntry("Категории SponsorBlock", "Спонсоры, интро, аутро, самореклама", "sponsorblock реклама категории", Icons.Rounded.Block, "act:sb"),
            SettingsSearchEntry("Анти-спойлер", "Стоп-слова и чёрный список каналов", "спойлер фильтр слова каналы", Icons.Rounded.Block, "act:spoiler"),
            SettingsSearchEntry("Аккаунт и данные", "Google, история, кэш, автозагрузка, Takeout, бэкап", "аккаунт google история кэш память бэкап json takeout тайм сон shorts", Icons.Rounded.Person, "account"),
            SettingsSearchEntry("Аккаунты Google", "Сменить или добавить аккаунт", "аккаунт google вход выход", Icons.Rounded.Person, "act:accounts"),
            SettingsSearchEntry("Субтитры", "Размер, позиция и авто-включение", "субтитры титры размер", Icons.Rounded.ClosedCaption, "subtitles"),
            SettingsSearchEntry("Обновление приложения", "Проверить релизы на GitHub", "обновление ota версия", Icons.Rounded.Refresh, "act:update")
        )
    }
    val q = searchQuery.trim()
    val found = remember(q) {
        if (q.isBlank()) emptyList()
        else searchItems.filter { it.title.contains(q, true) || it.subtitle.contains(q, true) || it.keywords.contains(q, true) }
    }

    fun openSearchTarget(t: String) {
        when (t) {
            "act:accounts" -> onOpenAccounts()
            "act:dpi" -> onOpenDpi()
            "act:sb" -> onOpenSponsorBlock()
            "act:spoiler" -> onOpenAntiSpoiler()
            "act:ui" -> onOpenUiCustomizer()
            "act:player" -> onOpenPlayerCustomizer()
            "act:gestures" -> onOpenGestureZones()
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
                    Text("Настройки", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f).padding(start = 6.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).clickable { NothingHaptics.tick(); onToggleSearch() }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = primaryFg, modifier = Modifier.size(22.dp))
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Настройки", color = primaryFg, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, letterSpacing = (-0.8).sp, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
                    val hasUpd = updaterState.availableRelease != null
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (hasUpd) "Обновление" else "v$appVersion",
                            color = if (hasUpd) Color(0xFF30D158) else secondaryFg,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onUpdateClick)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isLight) Color(0xFFECEEF3) else Color(0xFF191C24))
                                .bounceClickable(scaleDown = 0.92f, onClick = onToggleSearch)
                        ) {
                            Icon(
                                imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Поиск настроек",
                                tint = primaryFg,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = searchActive || searchQuery.isNotEmpty(),
                    enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                ) {
                    val searchFill = if (isLight) Color(0xFFECEEF3) else Color(0xFF181B23)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(searchFill)
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) Text("Поиск: жесты, яркость, значок, DPI...", color = secondaryFg, fontSize = 14.sp, maxLines = 1)
                            BasicTextField(value = searchQuery, onValueChange = onSearchChange, singleLine = true, textStyle = TextStyle(color = primaryFg, fontSize = 14.sp), cursorBrush = SolidColor(sectionAccent), modifier = Modifier.fillMaxWidth())
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = secondaryFg, modifier = Modifier.size(18.dp).clickable { onSearchChange("") })
                        }
                    }
                }
            }
        }

        val hasMini = LocalSettingsHasMiniPlayer.current
        LazyColumn(
            state = mainListState,
            contentPadding = PaddingValues(
                start = if (isYtMode) 0.dp else 16.dp,
                end = if (isYtMode) 0.dp else 16.dp,
                top = 8.dp,
                bottom = if (isYtMode) (if (hasMini) 156.dp else 44.dp) else (if (hasMini) 248.dp else 148.dp)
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
                                AdaptiveNavRow(entry.icon, monoIconTint, entry.title, entry.subtitle, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { openSearchTarget(entry.target) }
                            }
                        }
                    }
                }
            } else {
                item {
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Palette,
                            tint = monoIconTint,
                            title = "Внешний вид",
                            subtitle = "${UiStyleManager.presetLabel(uiPreset)} · тема, цвета, значок, шрифт, аватарки",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("appearance") }
                        AdaptiveDivider(isYtMode, isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.PlayArrow,
                            tint = monoIconTint,
                            title = "Плеер и жесты",
                            subtitle = "Яркость/звук свайпами, кнопки HUD, PiP, фон, субтитры",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("player") }
                        AdaptiveDivider(isYtMode, isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Speed,
                            tint = monoIconTint,
                            title = "Качество и скорость",
                            subtitle = "${formatQualityShort(wifiQ)} / ${formatQualityShort(mobileQ)} · трафик, Гц, GPU, Lite",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("quality") }
                        AdaptiveDivider(isYtMode, isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Block,
                            tint = monoIconTint,
                            title = "Лента и реклама",
                            subtitle = "${if (sbEnabled) "Реклама вырезается" else "Стандарт"} · фильтры, спойлеры, DeArrow",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("feed") }
                        AdaptiveDivider(isYtMode, isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Public,
                            tint = monoIconTint,
                            title = "Сеть и озвучка",
                            subtitle = "Обход: $dpiShort · регион, русская озвучка и VOT",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("network") }
                        AdaptiveDivider(isYtMode, isLight)
                        val accName = activeAccount?.name ?: if (isLoggedIn) "Google" else "Не подключён"
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Person,
                            tint = monoIconTint,
                            title = "Аккаунт и данные",
                            subtitle = "$accName · история, кэш, автозагрузка, бэкап",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("account") }
                    }
                }

                item {
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        val hasUpd = updaterState.availableRelease != null
                        val updSub = when {
                            updaterState.isChecking -> "Проверка..."
                            hasUpd -> "Доступна ${updaterState.availableRelease!!.tagName}"
                            !updaterState.errorMessage.isNullOrBlank() -> updaterState.errorMessage
                            !updaterState.statusMessage.isNullOrBlank() -> updaterState.statusMessage
                            else -> "Проверить обновления на GitHub"
                        }
                        val updTint = when {
                            hasUpd -> Color(0xFF30D158)
                            !updaterState.errorMessage.isNullOrBlank() -> Color(0xFFFF453A)
                            else -> secondaryFg
                        }
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Refresh,
                            tint = monoIconTint,
                            title = "Обновление приложения",
                            subtitle = updSub,
                            value = if (hasUpd) "Скачать" else null,
                            valueTint = updTint,
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = if (hasUpd) updTint else secondaryFg,
                            isLight = isLight,
                            onClick = onUpdateClick
                        )
                        AdaptiveDivider(isYtMode, isLight)
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Info,
                            tint = monoIconTint,
                            title = "О приложении",
                            value = "v$appVersion",
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight
                        ) { onOpenPage("about") }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeAccountsModalDialog(
    accounts: List<SavedGoogleAccount>,
    activeAccountId: String?,
    isLight: Boolean,
    onSelect: (String?) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dlgBg = if (isLight) Color.White else Color(0xFF1A1C24)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFFAAAAAA)
    val divCol = if (isLight) Color(0xFFE5E5E5) else Color(0xFF2C2F3A)
    val active = accounts.firstOrNull { it.id == activeAccountId }
    val others = accounts.filter { it.id != activeAccountId }
    var manageMode by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = dlgBg,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    Text("Аккаунты", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onAdd)) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить аккаунт", tint = primaryFg, modifier = Modifier.size(24.dp))
                    }
                }
                if (active != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val letter = active.name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "G"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onDismiss() }.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF1A5A4A))) {
                            if (!active.avatarUrl.isNullOrBlank()) {
                                AsyncImage(model = active.avatarUrl, contentDescription = active.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Text(letter, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(active.name, color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (active.handle.isNotBlank()) {
                                Text(active.handle, color = secondaryFg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (manageMode) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = Color(0xFFFF453A), modifier = Modifier.size(20.dp).clickable { onRemove(active.id) })
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = "Активен", tint = Color(0xFF3EA6FF), modifier = Modifier.size(21.dp))
                        }
                    }
                }
                if (others.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(divCol))
                    Text("Другие аккаунты", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
                    others.forEach { acc ->
                        val letter = acc.name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "G"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(acc.id) }.padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFD81B60))) {
                                if (!acc.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(model = acc.avatarUrl, contentDescription = acc.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Text(letter, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (acc.handle.isNotBlank()) {
                                    Text(acc.handle, color = secondaryFg, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (manageMode) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = Color(0xFFFF453A), modifier = Modifier.size(20.dp).clickable { onRemove(acc.id) })
                            }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(divCol))
                Text(
                    text = "Добавить аккаунт",
                    color = primaryFg,
                    fontSize = 15.5.sp,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onAdd).padding(horizontal = 18.dp, vertical = 11.dp)
                )
                if (accounts.isNotEmpty()) {
                    Text(
                        text = if (manageMode) "Готово" else "Управление аккаунтами",
                        color = if (manageMode) Color(0xFF3EA6FF) else primaryFg,
                        fontSize = 15.5.sp,
                        modifier = Modifier.fillMaxWidth().clickable { manageMode = !manageMode }.padding(horizontal = 18.dp, vertical = 11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun YouTubeChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    isLight: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val bg = if (isLight) Color.White else Color(0xFF1D2028)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(18.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                Text(title, color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                options.forEach { (id, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            NothingHaptics.tick()
                            onSelect(id)
                        }.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = id == selectedId,
                            onClick = { NothingHaptics.tick(); onSelect(id) },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF3EA6FF), unselectedColor = Color(0xFF909090))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(label, color = primaryFg, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun YtValueRow(title: String, value: String, primaryFg: Color, secondaryFg: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                NothingHaptics.tick()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = secondaryFg, fontSize = 13.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GroupLabel(title: String, color: Color, isYtMode: Boolean) {
    Text(
        text = title,
        color = color,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = if (isYtMode) 16.dp else 10.dp, top = if (isYtMode) 12.dp else 0.dp, bottom = 7.dp)
    )
}

@Composable
private fun AdaptiveGroupContainer(isYtMode: Boolean, isLight: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (isYtMode) Column(modifier = Modifier.fillMaxWidth(), content = content)
    else InsetGroupCard(isLight, content)
}

@Composable
private fun AdaptiveDivider(isYtMode: Boolean, isLight: Boolean, indented: Boolean = true) {
    if (isYtMode) Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(if (isLight) Color(0xFFE5E5E5) else Color(0xFF242424)))
    else InsetDivider(isLight, indented)
}

@Composable
private fun InsetGroupCard(isLight: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val fill = if (isLight) Color(0xFAFFFFFF) else Color(0xF215171F)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = fill,
        border = if (isLight) BorderStroke(0.7.dp, NothingColors.BorderSubtle) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun InsetDivider(isLight: Boolean, indented: Boolean = true) {
    Box(modifier = Modifier.fillMaxWidth().padding(start = if (indented) 54.dp else 16.dp, end = 16.dp).height(0.55.dp).background(if (isLight) Color(0xFFE8EAF0) else Color(0x0EFFFFFF)))
}

@Composable
private fun AdaptiveNavRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueTint: Color? = null,
    isYtMode: Boolean,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onClick: () -> Unit
) {
    val resolvedValTint = valueTint ?: secondaryFg
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { NothingHaptics.tick(); onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isYtMode) primaryFg else tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = secondaryFg, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(value, color = resolvedValTint, fontSize = 13.sp, maxLines = 1, softWrap = false)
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
        modifier = Modifier.fillMaxWidth().clickable { NothingHaptics.tick(); onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = secondaryFg, fontSize = 12.5.sp, lineHeight = 16.5.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { NothingHaptics.tick(); onCheckedChange(it) },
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
private fun AdaptiveActionRow(title: String, subtitle: String, actionLabel: String, primaryFg: Color, secondaryFg: Color, isLight: Boolean, onAction: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = secondaryFg, fontSize = 12.sp, lineHeight = 15.5.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isLight) Color(0xFFECECF2) else Color(0xFF242733))
                .bounceClickable(scaleDown = 0.95f, onClick = onAction)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(actionLabel, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun AdaptiveChip(label: String, selected: Boolean, accent: Color, isLight: Boolean, isYtMode: Boolean, onClick: () -> Unit) {
    val bg = when {
        isYtMode && selected && isLight -> Color(0xFF0F0F0F)
        isYtMode && selected -> Color.White
        isYtMode && isLight -> Color(0xFFEEEEEE)
        isYtMode -> Color(0xFF272727)
        selected -> accent
        isLight -> Color(0xFFECECF2)
        else -> Color(0xFF232632)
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
    val subListState = rememberLazyListState()
    val showCompactTitle by remember {
        derivedStateOf {
            !isYtMode && (subListState.firstVisibleItemIndex > 0 || subListState.firstVisibleItemScrollOffset > 72)
        }
    }
    Column(modifier = Modifier.fillMaxSize().then(if (isYtMode) Modifier.background(ytBg).navigationBarsPadding() else Modifier)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = if (isYtMode) 8.dp else 16.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isYtMode) 40.dp else 38.dp)
                    .clip(CircleShape)
                    .then(if (isYtMode) Modifier else Modifier.background(if (isLight) Color(0xFFECEEF3) else Color(0xDC1B1E28)))
                    .bounceClickable(scaleDown = 0.94f, onClick = onBack)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(if (isYtMode) 22.dp else 19.dp))
            }
            if (isYtMode || showCompactTitle) {
                Text(title, color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = (-0.4).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (isYtMode) {
            Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(ytDiv))
        }
        val hasMiniSub = LocalSettingsHasMiniPlayer.current
        LazyColumn(
            state = subListState,
            contentPadding = PaddingValues(start = if (isYtMode) 0.dp else 16.dp, end = if (isYtMode) 0.dp else 16.dp, top = if (isYtMode) 8.dp else 2.dp, bottom = if (isYtMode) (if (hasMiniSub) 156.dp else 44.dp) else (if (hasMiniSub) 248.dp else 152.dp)),
            verticalArrangement = Arrangement.spacedBy(if (isYtMode) 4.dp else 14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            if (!isYtMode) {
                item(key = "expressive_sub_header") {
                    Text(
                        text = title,
                        color = primaryFg,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.8).sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                    )
                }
            }
            content()
        }
    }
}
