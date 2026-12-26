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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.ui.graphics.Brush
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
import com.nothingtube.app.data.UiStyleManager
import com.nothingtube.app.data.UsageStatsManager
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeAuthManager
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
    val savedAccounts by YouTubeAuthManager.accounts.collectAsState()
    val activeAccount by YouTubeAuthManager.activeAccount.collectAsState()

    var page by remember { mutableStateOf("main") }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(true) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var showAccountsDialog by remember { mutableStateOf(false) }
    var showAntiSpoilerDialog by remember { mutableStateOf(false) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var showCrashTracker by remember { mutableStateOf(false) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    // Диалоги выбора в стиле официального YouTube
    var activeRadioDialog by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeRadioDialog != null || showAccountsDialog || page != "main" || searchQuery.isNotEmpty() || searchActive) {
        NothingHaptics.tick()
        when {
            activeRadioDialog != null -> activeRadioDialog = null
            showAccountsDialog -> showAccountsDialog = false
            page == "appearance" -> { page = "mod"; statusNote = null }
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

    // Универсальный YouTube Radio-диалог
    when (activeRadioDialog) {
        "theme" -> {
            val cur by AppSettings.themeMode.collectAsState()
            YouTubeChoiceDialog(
                title = "Тема",
                options = listOf("system" to "Как на устройстве", "light" to "Светлая", "dark" to "Тёмная"),
                selectedId = cur,
                isLight = isLight,
                onSelect = { AppSettings.setThemeMode(it); activeRadioDialog = null },
                onDismiss = { activeRadioDialog = null }
            )
        }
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
        label = "officialSettingsNav",
        modifier = Modifier.fillMaxSize()
    ) { currentPage ->
        when (currentPage) {
            "main" -> MainSettingsPage(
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
                liveAccent = liveAccent,
                switchAccent = switchAccent,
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
                onOpenBackup = onOpenBackupDialog,
                onOpenCodecs = { showCodecTestDialog = true },
                onOpenBugs = { showCrashTracker = true },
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
                val antiClickbait by AppSettings.antiClickbaitEnabled.collectAsState()
                val autoDlFavOn by AppSettings.autoDownloadFavChannels.collectAsState()
                val autoDlFavList by AutoDownloadChannelsManager.channels.collectAsState()
                val targetFps by AppSettings.targetFps.collectAsState()
                val availFps by DisplayRefreshManager.availableTargets.collectAsState()

                val monoIconTint = if (isLight) Color(0xFF424754) else Color(0xFFC5CAD6)
                val sectionAccent = when {
                    isYtMode -> secondaryFg
                    !isLight && switchAccent.luminance() < 0.16f -> Color(0xFFC5CAD6)
                    isLight && switchAccent.luminance() > 0.85f -> Color(0xFF1A1D24)
                    else -> switchAccent
                }
                SettingsSubPage(title = "Настройки мода", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        GroupLabel("Значок приложения", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            com.nothingtube.app.ui.settings.AppIconPickerRow(
                                isLight = isLight,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = sectionAccent,
                                onIconChanged = { label ->
                                    statusNote = "Значок изменён на «$label»"
                                }
                            )
                        }
                    }
                    item {
                        val dynColors by com.nothingtube.app.data.UiStyleExtras.dynamicColorsEnabled.collectAsState()
                        val appFont by com.nothingtube.app.data.UiStyleExtras.appFontStyle.collectAsState()
                        val avatarShape by com.nothingtube.app.data.UiStyleExtras.avatarShape.collectAsState()
                        val avatarSpin by com.nothingtube.app.data.UiStyleExtras.avatarSpinEnabled.collectAsState()
                        GroupLabel("Внешний вид", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                AdaptiveSwitchRow(
                                    title = "Цвета из обоев (Material You)",
                                    subtitle = "Палитра акцента подстраивается под обои системы",
                                    checked = dynColors,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg,
                                    accent = switchAccent,
                                    onCheckedChange = {
                                        com.nothingtube.app.data.UiStyleExtras.setDynamicColorsEnabled(context, it)
                                    }
                                )
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                            }
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text("Шрифт интерфейса", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Применяется к настройкам, карточкам и окнам", color = secondaryFg, fontSize = 12.5.sp)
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
                                                    com.nothingtube.app.data.UiStyleExtras.setAppFontStyle(context, id)
                                                }
                                                .padding(vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = lbl,
                                                color = if (sel) primaryFg else secondaryFg,
                                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                                fontSize = 13.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text("Форма аватарок", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Аватарка канала вырезается выбранной фигурой", color = secondaryFg, fontSize = 12.5.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        "circle" to "Круг",
                                        "squircle" to "Квадрат",
                                        "cookie" to "Печенька",
                                        "wave" to "Волны"
                                    ).forEach { (id, lbl) ->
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
                                                    com.nothingtube.app.data.UiStyleExtras.setAvatarShape(context, id)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                        ) {
                                            com.nothingtube.app.ui.components.AvatarShapePreview(
                                                shapeId = id,
                                                color = figCol,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = lbl,
                                                color = if (sel) primaryFg else secondaryFg,
                                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (avatarShape != "circle") {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveSwitchRow(
                                    title = "Вращение фигурки",
                                    subtitle = "Контур аватарки медленно вращается",
                                    checked = avatarSpin,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg,
                                    accent = switchAccent,
                                    onCheckedChange = {
                                        com.nothingtube.app.data.UiStyleExtras.setAvatarSpinEnabled(context, it)
                                    }
                                )
                            }
                        }
                    }
                    item {
                        val hideViews by com.nothingtube.app.data.UiStyleExtras.hideFeedViews.collectAsState()
                        val hideLive by com.nothingtube.app.data.UiStyleExtras.hideLiveStreams.collectAsState()
                        val hideOld by com.nothingtube.app.data.UiStyleExtras.hideOldVideos.collectAsState()
                        GroupLabel("Лента", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow(
                                title = "Скрывать прямые эфиры",
                                subtitle = "Убирает трансляции из главной ленты",
                                checked = hideLive,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { com.nothingtube.app.data.UiStyleExtras.setHideLiveStreams(context, it) }
                            )
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow(
                                title = "Скрывать видео старше года",
                                subtitle = "Фильтрует старые ролики в ленте",
                                checked = hideOld,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { com.nothingtube.app.data.UiStyleExtras.setHideOldVideos(context, it) }
                            )
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow(
                                title = "Скрыть количество просмотров",
                                subtitle = "Прячет число просмотров в карточках ленты",
                                checked = hideViews,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { com.nothingtube.app.data.UiStyleExtras.setHideFeedViews(context, it) }
                            )
                        }
                    }
                    item {
                        GroupLabel("Режим интерфейса", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "NothingTube", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text(
                                    text = when (uiPreset) {
                                        "youtube" -> "Официальный вид YouTube: лента, плеер, профиль, меню и настройки."
                                        "nothing" -> "Фирменный стиль NothingTube со стеклом, обоями, Ambilight и цветами."
                                        else -> "Полный конструктор карточек, отступов и шрифтов."
                                    },
                                    color = secondaryFg,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Palette, monoIconTint, "Оформление и стиль", "Цвет акцента, цвет текста, обои, снег", UiStyleManager.presetLabel(uiPreset), swatchColor = liveAccent, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { page = "appearance" }
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.Tune, monoIconTint, "Панели и вкладки", "Порядок вкладок и позиция панели", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenUiCustomizer)
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.VideoLibrary, monoIconTint, "Кнопки плеера и жесты", "Жесты яркости, удержание, щипок, HUD", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenPlayerOverlayCustomizer)
                        }
                    }
                    item {
                        GroupLabel("Обход блокировок и реклама", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            val dpiLabel = if (vpnActive) "Через VPN" else AppSettings.dpiModeLabel(dpiMode)
                            AdaptiveNavRow(Icons.Rounded.Public, monoIconTint, "Автопилот DPI", "Встроенный ByeDPI без VPN для Wi-Fi и 4G/5G", dpiLabel, valueTint = if (vpnActive || dpiMode != "off") Color(0xFF30D158) else secondaryFg, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenDpiDialog)
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Автопропуск рекламы", "Реклама и спонсорские блоки", autoSkip, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoSkipAds(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Block, monoIconTint, "Категории SponsorBlock", "Спонсоры, интро, аутро, самореклама", if (sbEnabled) "${sbCats.size} акт." else "Выкл", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenSponsorBlock)
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.Block, monoIconTint, "Анти-спойлер", "Стоп-слова и чёрный список каналов", if (!spoilerOn) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { showAntiSpoilerDialog = true }
                        }
                    }
                    item {
                        GroupLabel("Умные функции и оптимизация", sectionAccent, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Анти-кликбейт (DeArrow)", "Спокойные заголовки и реальные кадры", antiClickbait, primaryFg, secondaryFg, switchAccent) { AppSettings.setAntiClickbaitEnabled(it) }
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
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveNavRow(Icons.Rounded.Speed, monoIconTint, "Тест кодеков устройства", "AV1, VP9, H.264, HDR", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { showCodecTestDialog = true }
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.Download, monoIconTint, "Импорт подписок (Google Takeout)", "Загрузить subscriptions.csv или .json", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) {
                                pickTakeoutFile.launch(arrayOf("text/*", "application/json", "*/*"))
                            }
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.Download, monoIconTint, "Резервная копия JSON", "Экспорт и импорт настроек", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenBackupDialog)
                            AdaptiveDivider(isYtMode, isLight)
                            AdaptiveNavRow(Icons.Rounded.AutoAwesome, monoIconTint, "Мастер быстрой настройки", "Пройти стартовую настройку заново", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { AppSettings.setOnboardingCompleted(false) }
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
                            GroupLabel("Конструктор режима «Свой»", secondaryFg, isYtMode)
                            com.nothingtube.app.ui.components.NothingWatchedVideoCard(
                                title = "Пример видео в твоём режиме «Свой»",
                                channel = "Мой канал",
                                meta = "148 тыс. просм. • 1 ч. назад",
                                duration = "12:34",
                                thumbnailUrl = null,
                                avatarUrl = null,
                                isLive = false,
                                watchProgress = 0.55f,
                                onClick = {}
                            )
                            Spacer(modifier = Modifier.height(10.dp))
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
                    if (uiPreset == "nothing" || uiPreset == "custom") {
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
                                AdaptiveSwitchRow("Свой цвет текста", "Красит заголовки и подписи в NothingTube", customTextOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setCustomTextColorEnabled(it) }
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

            // ОБЩИЕ (1-в-1 YouTube)
            "general" -> {
                val themeMode by AppSettings.themeMode.collectAsState()
                val feedPrev by AppSettings.feedLivePreviewEnabled.collectAsState()
                val feedPrevWifi by AppSettings.feedPreviewWifiOnly.collectAsState()
                val region by AppSettings.contentRegion.collectAsState()
                val restricted by AppSettings.restrictedModeEnabled.collectAsState()
                val statsDef by AppSettings.statsForNerdsDefault.collectAsState()
                val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
                val themeLbl = when (themeMode) {
                    "dark" -> "Тёмная"
                    "light" -> "Светлая"
                    else -> "Как на устройстве"
                }
                val feedLbl = when {
                    !feedPrev -> "Откл."
                    feedPrevWifi -> "Только по Wi-Fi"
                    else -> "Всегда включено"
                }
                SettingsSubPage(title = "Общие", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            YtSimpleTextRow("Тема", "Выбрать тёмную или светлую тему · $themeLbl", primaryFg, secondaryFg) { activeRadioDialog = "theme" }
                            if (!isYtMode) InsetDivider(isLight, false)
                            YtSimpleTextRow("Воспроизведение в фидах", feedLbl, primaryFg, secondaryFg) { activeRadioDialog = "feed_preview" }
                            if (!isYtMode) InsetDivider(isLight, false)
                            YtSimpleTextRow("Местоположение", AppSettings.contentRegionLabel(region), primaryFg, secondaryFg) { activeRadioDialog = "region" }
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow(
                                title = "Безопасный режим",
                                subtitle = "Будут скрыты видео с возрастными ограничениями. 100% защита не гарантируется. Настройки действуют на этом устройстве.",
                                checked = restricted,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = {
                                    AppSettings.setRestrictedModeEnabled(it)
                                    onRegionChanged()
                                }
                            )
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow(
                                title = "Статистика для сисадминов",
                                subtitle = "Показывать кодек, буфер и битрейт поверх видео",
                                checked = statsDef,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { AppSettings.setStatsForNerdsDefault(it) }
                            )
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow(
                                title = "Спрашивать при открытии ссылок",
                                subtitle = "Выбор между NothingTube и официальным YouTube",
                                checked = askLinks,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { AppSettings.setAskBeforeOpeningLinks(it) }
                            )
                        }
                    }
                }
            }

            // ЯЗЫКИ (1-в-1 YouTube)
            "languages" -> {
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                SettingsSubPage(title = "Языки", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            YtSimpleTextRow("Язык приложения", "русский (Россия)", primaryFg, secondaryFg) {}
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow("Русская озвучка YouTube", "Автоматически выбирать русскую звуковую дорожку", autoYtRu, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoYtRuDub(it) }
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow("Озвучка Яндекса (VOT)", "Закадровый перевод для зарубежных видео без русского дубляжа", allowVot, primaryFg, secondaryFg, switchAccent) { AppSettings.setAllowYandexVotFallback(it) }
                        }
                    }
                }
            }

            // ТАЙМ-МЕНЕДЖМЕНТ (1-в-1 YouTube + реальные таймеры)
            "timemanagement" -> {
                val stats by UsageStatsManager.stats.collectAsState()
                val bedtimeOn by AppSettings.bedtimeReminderEnabled.collectAsState()
                val bedtimeHour by AppSettings.bedtimeHour.collectAsState()
                val breakMin by AppSettings.breakReminderMinutes.collectAsState()
                val shortsLimit by AppSettings.shortsDailyLimitMinutes.collectAsState()
                SettingsSubPage(title = "Тайм-менеджмент", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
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
                        GroupLabel("Напоминания", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeRadioDialog = "bedtime_hour" }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Напоминать, что пора спать", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(if (bedtimeOn) "Каждый день в ${String.format(Locale.US, "%02d:00", bedtimeHour)}" else "Отключено", color = secondaryFg, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = bedtimeOn,
                                    onCheckedChange = {
                                        NothingHaptics.tick()
                                        AppSettings.setBedtimeReminderEnabled(it)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = switchAccent)
                                )
                            }
                            if (!isYtMode) InsetDivider(isLight, false)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeRadioDialog = "break_min" }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Напоминать делать перерывы", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(if (breakMin > 0) "Каждые $breakMin мин" else "Отключено", color = secondaryFg, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = breakMin > 0,
                                    onCheckedChange = {
                                        NothingHaptics.tick()
                                        AppSettings.setBreakReminderMinutes(if (it) 30 else 0)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = switchAccent)
                                )
                            }
                        }
                    }
                    item {
                        GroupLabel("Дневные ограничения", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeRadioDialog = "shorts_limit" }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Ограничение для Shorts", color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (shortsLimit > 0) "$shortsLimit мин в день" else "Вы можете установить ограничение на время просмотра Shorts",
                                        color = secondaryFg,
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                                Switch(
                                    checked = shortsLimit > 0,
                                    onCheckedChange = {
                                        NothingHaptics.tick()
                                        AppSettings.setShortsDailyLimitMinutes(if (it) 30 else 0)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = switchAccent)
                                )
                            }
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
                            AdaptiveActionRow("Подписки (Google Takeout)", "Импорт из файла subscriptions.csv или .json", "Импорт", primaryFg, secondaryFg, isLight) {
                                pickTakeoutFile.launch(arrayOf("text/*", "application/json", "*/*"))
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

            // КАЧЕСТВО (1-в-1 YouTube радиокнопки в режиме YouTube + расширенный выбор в NothingTube)
            "quality" -> {
                val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val highAudio by AppSettings.highAudioQuality.collectAsState()
                val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                SettingsSubPage(title = "Качество", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    if (isYtMode) {
                        item {
                            Text(
                                text = "Выберите качество воспроизведения видео по умолчанию. Изменить качество отдельного видео можно в настройках проигрывателя.",
                                color = secondaryFg,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        item {
                            GroupLabel("Качество видео в мобильных сетях", primaryFg, true, boldYt = true)
                            YtRadioOptionRow("Авто (рекомендуется)", "Учитываются условия воспроизведения", mobileQ == 0, primaryFg, secondaryFg) { AppSettings.setMobileQualityHeight(0) }
                            YtRadioOptionRow("Высокое качество изображения", "Используется больше трафика (1080p)", mobileQ >= 720, primaryFg, secondaryFg) { AppSettings.setMobileQualityHeight(1080) }
                            YtRadioOptionRow("Экономия трафика", "Ниже качество (480p)", mobileQ in 1..480, primaryFg, secondaryFg) { AppSettings.setMobileQualityHeight(480) }
                        }
                        item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(0.7.dp).background(if (isLight) Color(0xFFE5E5E5) else Color(0xFF272727))) }
                        item {
                            GroupLabel("Качество видео по Wi-Fi", primaryFg, true, boldYt = true)
                            YtRadioOptionRow("Авто (рекомендуется)", "Учитываются условия воспроизведения", wifiQ == 0, primaryFg, secondaryFg) { AppSettings.setWifiQualityHeight(0) }
                            YtRadioOptionRow("Высокое качество изображения", "Используется больше трафика (до 4K)", wifiQ >= 720, primaryFg, secondaryFg) { AppSettings.setWifiQualityHeight(2160) }
                            YtRadioOptionRow("Экономия трафика", "Ниже качество (480p)", wifiQ in 1..480, primaryFg, secondaryFg) { AppSettings.setWifiQualityHeight(480) }
                        }
                        item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(0.7.dp).background(if (isLight) Color(0xFFE5E5E5) else Color(0xFF272727))) }
                        item {
                            GroupLabel("Качество аудио", primaryFg, true, boldYt = true)
                            YtRadioOptionRow("Более высокое качество", "Максимальный битрейт аудиодорожки. Используется больше трафика.", highAudio, primaryFg, secondaryFg) { AppSettings.setHighAudioQuality(true) }
                            YtRadioOptionRow("Обычное", "Используется меньше трафика", !highAudio, primaryFg, secondaryFg) { AppSettings.setHighAudioQuality(false) }
                        }
                    } else {
                        item {
                            GroupLabel("Предпочитаемое разрешение", secondaryFg, false)
                            InsetGroupCard(isLight) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                    Text("По Wi-Fi", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                            AdaptiveChip(lbl, wifiQ == h, switchAccent, isLight, false) { AppSettings.setWifiQualityHeight(h) }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("По мобильной сети", color = secondaryFg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                            AdaptiveChip(lbl, mobileQ == h, switchAccent, isLight, false) { AppSettings.setMobileQualityHeight(h) }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            GroupLabel("Улучшение картинки (GPU)", secondaryFg, false)
                            InsetGroupCard(isLight) {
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
            }

            // ВОСПРОИЗВЕДЕНИЕ (1-в-1 YouTube)
            "playback" -> {
                val autoplayNext by AppSettings.autoplayNextEnabled.collectAsState()
                val dtapOn by AppSettings.doubleTapSeekEnabled.collectAsState()
                val dtapSec by AppSettings.doubleTapSeekSec.collectAsState()
                val zoomFill by AppSettings.defaultZoomFill.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
                val screenOff by AppSettings.screenOffPlaybackEnabled.collectAsState()
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
                SettingsSubPage(title = "Воспроизведение", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Следующее видео", "Если функция включена, то следующий ролик начнет воспроизводиться автоматически.", autoplayNext, primaryFg, secondaryFg, switchAccent) { AppSettings.setAutoplayNextEnabled(it) }
                            if (!isYtMode) InsetDivider(isLight, false)
                            YtSimpleTextRow("Перемотка двойным нажатием", if (!dtapOn) "Выкл" else "$dtapSec секунд", primaryFg, secondaryFg) { activeRadioDialog = "dtap" }
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow("Растянуть на весь экран", "Всегда масштабировать по размеру экрана", zoomFill, primaryFg, secondaryFg, switchAccent) { AppSettings.setDefaultZoomFill(it) }
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow("Картинка в картинке", "Если во время просмотра видео вы перейдете на главный экран, воспроизведение продолжится в уменьшенном окне.", pipOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setPipEnabled(it) }
                        }
                    }
                    item {
                        GroupLabel("Фон и звук", secondaryFg, isYtMode)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Фоновый звук", "Продолжать при сворачивании приложения", bgPlay, primaryFg, secondaryFg, switchAccent) { AppSettings.setBackgroundPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("С выключенным экраном", "Не ставить на паузу при блокировке", screenOff, primaryFg, secondaryFg, switchAccent) { AppSettings.setScreenOffPlaybackEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Мини-плеер", "Сворачивать видео внутри приложения", miniOn, primaryFg, secondaryFg, switchAccent) {
                                AppSettings.setMiniPlayerEnabled(it)
                                if (!it) onMiniPlayerDisabled()
                            }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Ночной режим звука", "Сглаживает резкие перепады громкости", nightAudio, primaryFg, secondaryFg, switchAccent) { AppSettings.setNightAudioEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            AdaptiveSwitchRow("Свайпы яркости и громкости", "В горизонтальном полном экране", swipeOn, primaryFg, secondaryFg, switchAccent) { AppSettings.setSwipeGesturesEnabled(it) }
                            if (swipeOn) {
                                AdaptiveDivider(isYtMode, isLight, indented = false)
                                AdaptiveNavRow(Icons.Rounded.Tune, Color(0xFF0A84FF), "Зоны жестов и масштаб", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenGestureZones)
                            }
                        }
                    }
                }
            }

            // СУБТИТРЫ (1-в-1 YouTube с живым превью)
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
                SettingsSubPage(title = "Настройки субтитров", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isYtMode) 16.dp else 0.dp, vertical = 6.dp)
                                .height(168.dp)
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
                        Text(
                            text = "Настройте размер и стиль субтитров, чтобы их было проще читать.",
                            color = secondaryFg,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = if (isYtMode) 16.dp else 4.dp, vertical = 4.dp)
                        )
                    }
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Субтитры", "Включать субтитры автоматически при запуске видео", capDef, primaryFg, secondaryFg, switchAccent) { AppSettings.setCaptionsDefaultEnabled(it) }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Размер субтитров", "$sizeName (${subSize}sp)", primaryFg, secondaryFg) { activeRadioDialog = "sub_size" }
                            AdaptiveDivider(isYtMode, isLight, indented = false)
                            YtValueRow("Позиция субтитров", alignName, primaryFg, secondaryFg) { activeRadioDialog = "sub_align" }
                        }
                    }
                }
            }

            // ЭКОНОМИЯ ТРАФИКА (1-в-1 YouTube)
            "datasaver" -> {
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val dlWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
                val prevWifiOnly by AppSettings.feedPreviewWifiOnly.collectAsState()
                val lowerMobQ = mobileQ in 1..480
                val dataSaverActive = lowerMobQ && dlWifiOnly && prevWifiOnly
                SettingsSubPage(title = "Экономия трафика", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow(
                                title = "Режим экономии трафика",
                                subtitle = "Скорректировать настройки так, чтобы расходовалось меньше трафика",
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
                        }
                    }
                    item {
                        GroupLabel("Настройки по умолчанию", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Снизить качество видео", null, lowerMobQ, primaryFg, secondaryFg, switchAccent) {
                                AppSettings.setMobileQualityHeight(if (it) 480 else 0)
                            }
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow("Загружать только через Wi-Fi", null, dlWifiOnly, primaryFg, secondaryFg, switchAccent) { AppSettings.setDownloadWifiOnly(it) }
                            if (!isYtMode) InsetDivider(isLight, false)
                            AdaptiveSwitchRow("Предпросмотр только через Wi-Fi", null, prevWifiOnly, primaryFg, secondaryFg, switchAccent) { AppSettings.setFeedPreviewWifiOnly(it) }
                        }
                    }
                    item {
                        GroupLabel("Контроль трафика", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow("Лёгкий режим (меньше RAM и эффектов)", null, liteMode, primaryFg, secondaryFg, switchAccent) { AppSettings.applyPerformancePreset(it) }
                        }
                    }
                }
            }

            // СПЕЦИАЛЬНЫЕ ВОЗМОЖНОСТИ (1-в-1 YouTube)
            "a11y" -> {
                val a11yOn by AppSettings.a11yControlsEnabled.collectAsState()
                val hideSec by AppSettings.a11yHideDelaySec.collectAsState()
                val haptic by AppSettings.hapticProfile.collectAsState()
                val hideLbl = if (hideSec <= 0) "Никогда" else "Через $hideSec сек."
                SettingsSubPage(title = "Специальные возможности", isYtMode = isYtMode, primaryFg = primaryFg, isLight = isLight, onBack = { page = "main" }) {
                    item {
                        AdaptiveGroupContainer(isYtMode, isLight) {
                            AdaptiveSwitchRow(
                                title = "Спец. возможности в проигрывателе",
                                subtitle = "Показывать специальные элементы управления в проигрывателе",
                                checked = a11yOn,
                                primaryFg = primaryFg,
                                secondaryFg = secondaryFg,
                                accent = switchAccent,
                                onCheckedChange = { AppSettings.setA11yControlsEnabled(it) }
                            )
                            if (!isYtMode) InsetDivider(isLight, false)
                            Box(modifier = Modifier.alpha(if (a11yOn) 1f else 0.45f)) {
                                YtSimpleTextRow(
                                    title = "Скрывать элементы управления в проигрывателе",
                                    subtitle = hideLbl,
                                    primaryFg = primaryFg,
                                    secondaryFg = secondaryFg
                                ) {
                                    if (a11yOn) activeRadioDialog = "a11y_hide"
                                }
                            }
                        }
                    }
                    if (!isYtMode) {
                        item {
                            GroupLabel("Тактильный отклик", secondaryFg, false)
                            InsetGroupCard(isLight) {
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
private fun MainSettingsPage(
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
    liveAccent: Color,
    switchAccent: Color,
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
    val bugReports by CrashBugTracker.reports.collectAsState()

    val ytBg = if (isLight) Color.White else Color(0xFF0F0F0F)
    val ytDiv = if (isLight) Color(0xFFE5E5E5) else Color(0xFF272727)
    val activeDpiTitle by com.nothingtube.app.data.NativeByeDpiEngine.activePresetTitle.collectAsState()
    val dpiShort = when {
        vpnActive -> "VPN"
        dpiMode == "off" -> "Выкл"
        else -> activeDpiTitle
    }
    val modBadgeCol = when {
        isYtMode -> Color(0xFF3EA6FF)
        !isLight && liveAccent.luminance() < 0.16f -> Color(0xFFE6E8EF)
        isLight && liveAccent.luminance() > 0.85f -> Color(0xFF1A1D24)
        else -> liveAccent
    }
    val mainListState = rememberLazyListState()

    val searchItems = remember {
        listOf(
            SettingsSearchEntry("Настройки мода", "Режим YouTube/NothingTube/Свой, DPI, SponsorBlock, оформление", "мод dpi vpn обход sponsorblock реклама обои цвет снег стиль youtube nothingtube", Icons.Rounded.AutoAwesome, Color(0xFF30D158), "mod"),
            SettingsSearchEntry("Оформление и стиль", "Цвет акцента, цвет текста, обои, Ambilight, снег", "тема цвет текст обои снег ambilight интерфейс", Icons.Rounded.Palette, Color(0xFF5E5CE6), "appearance"),
            SettingsSearchEntry("Общие", "Тема, фиды, местоположение, безопасный режим, сисадмин", "общие тема регион фиды безопасный сисадмин ссылки", Icons.Rounded.Settings, Color(0xFF8E8E93), "general"),
            SettingsSearchEntry("Смена или настройка аккаунта", "Несколько аккаунтов Google и инкогнито", "аккаунт google инкогнито вход выход", Icons.Rounded.Person, Color(0xFF4285F4), "act:accounts"),
            SettingsSearchEntry("Языки", "Русская озвучка YouTube и перевод Яндекса", "язык озвучка перевод яндекс дубляж", Icons.Rounded.Translate, Color(0xFF5AC8FA), "languages"),
            SettingsSearchEntry("Тайм-менеджмент", "Напоминания о сне, перерывах и лимит Shorts", "время статистика тайм сон перерыв shorts", Icons.Rounded.Timer, Color(0xFFFF9F0A), "timemanagement"),
            SettingsSearchEntry("Управление историей", "История просмотров и поиска", "история просмотры поиск очистить", Icons.Rounded.History, Color(0xFF8E8E93), "history"),
            SettingsSearchEntry("Конфиденциальность и кэш", "Очистка кэша обложек, потоков и DNS", "кэш dns конфиденциальность память", Icons.Rounded.Lock, Color(0xFF5E5CE6), "privacy"),
            SettingsSearchEntry("Качество", "Мобильная сеть, Wi-Fi и качество аудио", "качество 4k 1080p wifi 4g аудио", Icons.Rounded.PlayArrow, Color(0xFFFF9F0A), "quality"),
            SettingsSearchEntry("Воспроизведение", "Следующее видео, двойной тап, растянуть, PiP, фон", "фон экран pip миниплеер двойной тап следующее растянуть", Icons.Rounded.Headphones, Color(0xFF0A84FF), "playback"),
            SettingsSearchEntry("Субтитры", "Авто-включение, размер и позиция", "субтитры титры размер", Icons.Rounded.ClosedCaption, Color(0xFF5AC8FA), "subtitles"),
            SettingsSearchEntry("Экономия трафика", "Режим экономии, загрузка и превью по Wi-Fi", "трафик wifi lite экономия", Icons.Rounded.Tune, Color(0xFF30D158), "datasaver"),
            SettingsSearchEntry("Специальные возможности", "Управление в плеере и задержка скрытия", "специальные доступность скрывать элементы", Icons.Rounded.Headphones, Color(0xFFBF5AF2), "a11y"),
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
            "act:accounts" -> onOpenAccounts()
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
                            if (searchQuery.isEmpty()) Text("Поиск настроек", color = secondaryFg, fontSize = 14.sp, maxLines = 1)
                            BasicTextField(value = searchQuery, onValueChange = onSearchChange, singleLine = true, textStyle = TextStyle(color = primaryFg, fontSize = 14.sp), cursorBrush = SolidColor(modBadgeCol), modifier = Modifier.fillMaxWidth())
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = secondaryFg, modifier = Modifier.size(18.dp).clickable { onSearchChange("") })
                        }
                    }
                }
            }
        }

        LazyColumn(
            state = mainListState,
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
                                AdaptiveNavRow(entry.icon, entry.tint, entry.title, entry.subtitle, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { openSearchTarget(entry.target) }
                            }
                        }
                    }
                }
            } else {
                // САМЫЙ ВЕРХ — НАСТРОЙКИ МОДА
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
                                    Text("DPI: $dpiShort · ${if (sbEnabled) "SponsorBlock" else "Без SB"} · Стиль", color = secondaryFg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(20.dp))
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(ytDiv))
                        }
                    } else {
                        val modFill = if (isLight) Color(0xFAFFFFFF) else Color(0xF2171922)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = modFill,
                            border = if (isLight) BorderStroke(0.7.dp, NothingColors.BorderSubtle) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .bounceClickable(scaleDown = 0.98f) { onOpenPage("mod") }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 17.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(modBadgeCol.copy(alpha = if (isLight) 0.12f else 0.16f))
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = modBadgeCol, modifier = Modifier.size(21.dp))
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Настройки мода", color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 16.5.sp, letterSpacing = (-0.25).sp)
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${UiStyleManager.presetLabel(uiPreset)} · $dpiShort · ${if (sbEnabled) "Без рекламы" else "Стандарт"}",
                                        color = secondaryFg,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // АККАУНТ
                item {
                    GroupLabel("Аккаунт", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        AdaptiveNavRow(Icons.Rounded.Settings, Color(0xFF8E8E93), "Общие", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("general") }
                        if (!isYtMode) InsetDivider(isLight)
                        val accSub = when {
                            activeAccount != null -> activeAccount.name + if (savedAccountsCount > 1) " (+${savedAccountsCount - 1})" else ""
                            isLoggedIn -> "Аккаунт Google подключён"
                            else -> "Режим инкогнито"
                        }
                        AdaptiveNavRow(
                            icon = Icons.Rounded.Person,
                            tint = Color(0xFF4285F4),
                            title = "Смена или настройка аккаунта",
                            subtitle = if (isYtMode) accSub else null,
                            value = if (!isYtMode) (activeAccount?.name ?: "Войти") else null,
                            valueTint = if (isLoggedIn) Color(0xFF30D158) else switchAccent,
                            isYtMode = isYtMode,
                            primaryFg = primaryFg,
                            secondaryFg = secondaryFg,
                            isLight = isLight,
                            onClick = onOpenAccounts
                        )
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Translate, Color(0xFF5AC8FA), "Языки", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("languages") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Timer, Color(0xFFFF9F0A), "Тайм-менеджмент", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("timemanagement") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.History, Color(0xFF8E8E93), "Управление историей", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("history") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Lock, Color(0xFF5E5CE6), "Конфиденциальность и кэш", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("privacy") }
                    }
                }

                if (isYtMode) item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(ytDiv)) }

                // НАСТРОЙКИ ВИДЕО И АУДИО
                item {
                    GroupLabel("Настройки видео и аудио", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                    AdaptiveGroupContainer(isYtMode, isLight) {
                        AdaptiveNavRow(Icons.Rounded.VideoLibrary, Color(0xFFFF9F0A), "Качество", value = if (!isYtMode) "${formatQualityShort(wifiQ)} · ${formatQualityShort(mobileQ)}" else null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("quality") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.PlayArrow, Color(0xFF0A84FF), "Воспроизведение", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("playback") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.ClosedCaption, Color(0xFF5AC8FA), "Субтитры", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("subtitles") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Tune, Color(0xFF30D158), "Экономия трафика", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("datasaver") }
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Headphones, Color(0xFFBF5AF2), "Специальные возможности", isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("a11y") }
                    }
                }

                if (isYtMode) item { Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(0.8.dp).background(ytDiv)) }

                // СПРАВКА И ПРАВИЛА
                item {
                    GroupLabel("Справка и правила", if (isYtMode) primaryFg else secondaryFg, isYtMode, boldYt = true)
                    AdaptiveGroupContainer(isYtMode, isLight) {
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
                        AdaptiveNavRow(Icons.Rounded.Refresh, Color(0xFF34C759), "Обновление приложения", subtitle = updSub, value = if (!isYtMode && hasUpd) "Скачать" else null, valueTint = updTint, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = if (isYtMode) updTint else secondaryFg, isLight = isLight, onClick = onUpdateClick)
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.BugReport, Color(0xFFFF9F0A), "Отчёты об ошибках", value = if (bugReports.isNotEmpty()) "${bugReports.size}" else null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight, onClick = onOpenBugs)
                        if (!isYtMode) InsetDivider(isLight)
                        AdaptiveNavRow(Icons.Rounded.Info, Color(0xFF8E8E93), "О приложении", subtitle = if (isYtMode) "NothingTube v$appVersion" else null, value = if (!isYtMode) "v$appVersion" else null, isYtMode = isYtMode, primaryFg = primaryFg, secondaryFg = secondaryFg, isLight = isLight) { onOpenPage("about") }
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
    val dlgBg = if (isLight) Color.White else Color(0xFF212121)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFFAAAAAA)
    val divCol = if (isLight) Color(0xFFE5E5E5) else Color(0xFF333333)
    val active = accounts.firstOrNull { it.id == activeAccountId }
    val others = accounts.filter { it.id != activeAccountId }
    var manageMode by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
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
    val bg = if (isLight) Color.White else Color(0xFF282828)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(14.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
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
private fun YtSimpleTextRow(title: String, subtitle: String?, primaryFg: Color, secondaryFg: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                NothingHaptics.tick()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 16.sp)
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, color = secondaryFg, fontSize = 13.5.sp, lineHeight = 18.sp)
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
        Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = secondaryFg, fontSize = 13.5.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun YtRadioOptionRow(title: String, subtitle: String, selected: Boolean, primaryFg: Color, secondaryFg: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                NothingHaptics.tick()
                onClick()
            }
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = secondaryFg, fontSize = 13.5.sp, lineHeight = 18.sp)
        }
        RadioButton(
            selected = selected,
            onClick = { NothingHaptics.tick(); onClick() },
            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF3EA6FF), unselectedColor = Color(0xFF909090))
        )
    }
}

@Composable
private fun QuickSettingsTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    status: String,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileFill = if (isLight) Color(0xFAFFFFFF) else Color(0xE6151821)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tileFill,
        border = if (isLight) BorderStroke(0.7.dp, NothingColors.BorderSubtle) else null,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .bounceClickable(scaleDown = 0.975f, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.11f))))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = primaryFg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = (-0.15).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Text(status, color = secondaryFg, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(fontFeatureSettings = "tnum"))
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
        modifier = Modifier.padding(start = if (isYtMode) 16.dp else 12.dp, top = if (isYtMode) 12.dp else 0.dp, bottom = 6.dp)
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
        shape = RoundedCornerShape(24.dp),
        color = fill,
        border = if (isLight) BorderStroke(0.7.dp, NothingColors.BorderSubtle) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun InsetDivider(isLight: Boolean, indented: Boolean = true) {
    Box(modifier = Modifier.fillMaxWidth().padding(start = if (indented) 60.dp else 16.dp, end = 16.dp).height(0.55.dp).background(if (isLight) Color(0xFFE8EAF0) else Color(0x0EFFFFFF)))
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
            modifier = Modifier.fillMaxWidth().clickable { NothingHaptics.tick(); onClick() }.padding(horizontal = 16.dp, vertical = 14.dp)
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
            modifier = Modifier.fillMaxWidth().clickable { NothingHaptics.tick(); onClick() }.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(tint.copy(alpha = if (isLight) 0.14f else 0.18f))) {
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
                .background(if (isLight) Color(0xFFECECF2) else Color(0xFF262630))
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
    val subListState = rememberLazyListState()
    val showCompactTitle by remember {
        androidx.compose.runtime.derivedStateOf {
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
        LazyColumn(
            state = subListState,
            contentPadding = PaddingValues(start = if (isYtMode) 0.dp else 16.dp, end = if (isYtMode) 0.dp else 16.dp, top = if (isYtMode) 8.dp else 2.dp, bottom = if (isYtMode) 36.dp else 152.dp),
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
