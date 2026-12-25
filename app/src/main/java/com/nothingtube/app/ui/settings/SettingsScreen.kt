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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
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

private data class SettingsSearchEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val targetPage: String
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
    val readableAccent = remember(liveAccent, isLight) {
        val lum = liveAccent.luminance()
        when {
            !isLight && lum < 0.22f -> lerp(liveAccent, Color.White, 0.58f)
            isLight && lum > 0.78f -> lerp(liveAccent, Color(0xFF1A1A22), 0.52f)
            else -> liveAccent
        }
    }

    var page by remember { mutableStateOf("main") }
    var searchQuery by remember { mutableStateOf("") }
    var previewMode by remember { mutableStateOf("feed") }
    var previewExpanded by remember { mutableStateOf(true) }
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

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (liteMode) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                if (initialState == "main") {
                    (slideInHorizontally(tween(220, easing = glide)) { it / 5 } + fadeIn(tween(170)))
                        .togetherWith(slideOutHorizontally(tween(170, easing = glide)) { -it / 10 } + fadeOut(tween(120)))
                } else {
                    (slideInHorizontally(tween(220, easing = glide)) { -it / 5 } + fadeIn(tween(170)))
                        .togetherWith(slideOutHorizontally(tween(170, easing = glide)) { it / 10 } + fadeOut(tween(120)))
                }
            }
        },
        label = "settingsHubNav",
        modifier = Modifier.fillMaxSize()
    ) { currentPage ->
        when (currentPage) {
            "main" -> SettingsControlHubPage(
                appVersion = appVersion,
                isLoggedIn = isLoggedIn,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                liveAccent = liveAccent,
                readableAccent = readableAccent,
                onOpenPage = { page = it; statusNote = null },
                onOpenUiCustomizer = onOpenUiCustomizer,
                onOpenPlayerOverlayCustomizer = onOpenPlayerOverlayCustomizer,
                onOpenDpiDialog = onOpenDpiDialog,
                onOpenSponsorBlock = onOpenSponsorBlock,
                onOpenAntiSpoiler = { showAntiSpoilerDialog = true },
                onOpenCodecTest = { showCodecTestDialog = true },
                onOpenCrashTracker = { showCrashTracker = true },
                onOpenBackupDialog = onOpenBackupDialog,
                onOpenUpdate = {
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

                SettingsSubPageScaffold(
                    title = "Оформление и стиль",
                    onBack = { page = "main" },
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
                        SectionCaption("Режим и компоновка")
                        HubCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Режим интерфейса", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "YouTube", "nothing" to "Glass", "custom" to "Свой"),
                                    selectedId = uiPreset,
                                    onSelect = { UiStyleManager.setUiPreset(it) }
                                )
                                Text(
                                    text = when (uiPreset) {
                                        "youtube" -> "Классический вид YouTube без обоев и снега."
                                        "nothing" -> "Стиль NothingTube: стеклянная панель, плитки и сетка."
                                        else -> "Свой стиль: комбинируй карточки, панель, обои и эффекты."
                                    },
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.5.sp
                                )
                                Text("Тема", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                                Text("Карточки в ленте", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("youtube" to "Как в YouTube", "cards" to "Плитки Glass"),
                                    selectedId = customFeed,
                                    onSelect = {
                                        UiStyleManager.setUiPreset("custom")
                                        UiStyleManager.setCustomFeedStyle(it)
                                    }
                                )
                                Text("Нижняя панель", color = NothingColors.TextSecondary, fontSize = 12.sp)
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
                            }
                            HubDivider()
                            HubSwitchRow(
                                title = "Компактные карточки ленты",
                                subtitle = "Больше роликов на одном экране",
                                checked = compactCards,
                                onCheckedChange = { AppSettings.setCompactFeedCards(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Точечная сетка на фоне",
                                subtitle = "Фирменный узор Nothing OS",
                                checked = customDots,
                                onCheckedChange = {
                                    UiStyleManager.setUiPreset("custom")
                                    UiStyleManager.setCustomDotGrid(it)
                                }
                            )
                            HubDivider()
                            HubSwitchRow(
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
                        SectionCaption("Конструкторы")
                        HubCard {
                            HubNavRow(
                                icon = Icons.Rounded.Tune,
                                title = "Панели и вкладки",
                                subtitle = "Порядок вкладок, позиция панели и скрытие блоков",
                                onClick = onOpenUiCustomizer
                            )
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.VideoLibrary,
                                title = "Плеер и жесты",
                                subtitle = "Кнопки на видео, двойной тап, удержание и щипок",
                                onClick = onOpenPlayerOverlayCustomizer
                            )
                        }
                    }

                    item {
                        SectionCaption("Акцентный цвет")
                        HubCard {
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
                        SectionCaption("Фоновые обои")
                        HubCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    val btnFg = if (liveAccent.luminance() > 0.62f) Color.Black else Color.White
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (!isLight && liveAccent.luminance() < 0.16f) Color(0xFF3EA6FF) else liveAccent)
                                            .bounceClickable(scaleDown = 0.96f) { pickWallpaper.launch("image/*") }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text("Выбрать из галереи", color = btnFg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = readableAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(18.dp))
                                        Text("Поставь любую картинку на фон (работает в режимах Glass и Свой)", color = NothingColors.TextSecondary, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionCaption("Ambilight и новогодний режим")
                        HubCard {
                            HubSwitchRow(
                                title = "Подсветка Ambilight",
                                subtitle = "Мягкое свечение вокруг видео",
                                checked = ambEnabled,
                                onCheckedChange = {
                                    previewMode = "player"
                                    AppSettings.setAmbilightEnabled(it)
                                }
                            )
                            AnimatedVisibility(visible = ambEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    HubDivider()
                                    HubSwitchRow(
                                        title = "Живое переливание по кадрам",
                                        subtitle = "Выключи для экономии заряда",
                                        checked = ambLive,
                                        onCheckedChange = { AppSettings.setAmbilightLiveMode(it) }
                                    )
                                    HubDivider()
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
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = readableAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                }
                            }
                            HubDivider()
                            HubSwitchRow(
                                title = "Падающий снег и шапочка",
                                subtitle = "Снегопад, сугробы и шапочка на логотипе",
                                checked = newYearMode,
                                onCheckedChange = { AppSettings.setNewYearModeEnabled(it) }
                            )
                            AnimatedVisibility(visible = newYearMode, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    HubDivider()
                                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                        SnowSettingsPreviewCard(
                                            intensity = snowIntensity,
                                            speed = snowSpeed,
                                            snowOverContent = snowOverContent,
                                            liteMode = liteMode,
                                            accent = readableAccent
                                        )
                                    }
                                    HubDivider()
                                    HubSwitchRow(
                                        title = "Не перекрывать видео и обложки",
                                        subtitle = "Снежинки и сугробы остаются на фоне",
                                        checked = !snowOverContent,
                                        onCheckedChange = { AppSettings.setSnowOverContent(!it) }
                                    )
                                    HubDivider()
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность снега", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text("${(snowIntensity * 100f).roundToInt()}%", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = snowIntensity,
                                            onValueChange = { AppSettings.setSnowIntensity(it) },
                                            valueRange = 0.2f..1.5f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = readableAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Скорость падения", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text(String.format(Locale.US, "%.1fx", snowSpeed), color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = snowSpeed,
                                            onValueChange = { AppSettings.setSnowSpeed(it) },
                                            valueRange = 0.35f..2.0f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = readableAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "video" -> {
                val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
                val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
                val aiMode by AppSettings.aiEnhanceMode.collectAsState()
                val aiStrength by AppSettings.aiEnhanceStrength.collectAsState()
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val bgPlayOn by AppSettings.backgroundPlaybackEnabled.collectAsState()
                val screenOffOn by AppSettings.screenOffPlaybackEnabled.collectAsState()
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val allowVot by AppSettings.allowYandexVotFallback.collectAsState()
                val subSize by AppSettings.subtitleSizeSp.collectAsState()
                val subAlign by AppSettings.subtitleAlign.collectAsState()

                SettingsSubPageScaffold(title = "Видео, звук и плеер", onBack = { page = "main" }) {
                    item {
                        SectionCaption("Качество потока и картинка")
                        HubCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Качество видео по Wi-Fi", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = wifiQ == h, onClick = { AppSettings.setWifiQualityHeight(h) })
                                    }
                                }
                                Text("Качество по 4G / 5G", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = mobileQ == h, onClick = { AppSettings.setMobileQualityHeight(h) })
                                    }
                                }
                                Text("Улучшение картинки (GPU)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Оригинал", "auto" to "Кино", "sharp" to "Чёткость", "vivid" to "Яркий"),
                                    selectedId = aiMode,
                                    onSelect = { AppSettings.setAiEnhanceMode(it) }
                                )
                                AnimatedVisibility(visible = aiMode != "off", enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column(modifier = Modifier.padding(top = 4.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                            Text("${(aiStrength * 100f).roundToInt()}%", color = NothingColors.White, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = aiStrength,
                                            onValueChange = { AppSettings.setAiEnhanceStrength(it) },
                                            valueRange = 0.2f..1.0f,
                                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = readableAccent, inactiveTrackColor = NothingColors.Border)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionCaption("Фон, окна и управление")
                        HubCard {
                            HubSwitchRow(
                                title = "Фоновое воспроизведение",
                                subtitle = "Звук продолжает играть при выходе из клиента",
                                checked = bgPlayOn,
                                onCheckedChange = { AppSettings.setBackgroundPlaybackEnabled(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Играть с выключенным экраном",
                                subtitle = "Не ставить на паузу при блокировке телефона",
                                checked = screenOffOn,
                                onCheckedChange = { AppSettings.setScreenOffPlaybackEnabled(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Картинка в картинке (PiP)",
                                subtitle = "Маленькое окно поверх других приложений",
                                checked = pipOn,
                                onCheckedChange = { AppSettings.setPipEnabled(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Мини-плеер в приложении",
                                subtitle = "Сворачивает видео вниз при поиске других роликов",
                                checked = miniOn,
                                onCheckedChange = {
                                    AppSettings.setMiniPlayerEnabled(it)
                                    if (!it) onMiniPlayerDisabled()
                                }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Свайпы яркости и громкости",
                                subtitle = "В горизонтальном полном экране",
                                checked = swipeOn,
                                onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) }
                            )
                            if (swipeOn) {
                                HubDivider()
                                HubNavRow(
                                    icon = Icons.Rounded.Tune,
                                    title = "Зоны жестов и размер меню",
                                    subtitle = "Ширина зон и масштаб индикаторов",
                                    onClick = onOpenGestureZones
                                )
                            }
                        }
                    }

                    item {
                        SectionCaption("Озвучка, звук и субтитры")
                        HubCard {
                            HubSwitchRow(
                                title = "Русская озвучка YouTube",
                                subtitle = "Автоматически включает официальный русский дубляж",
                                checked = autoYtRu,
                                onCheckedChange = { AppSettings.setAutoYtRuDub(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Перевод голосом Яндекса (VOT)",
                                subtitle = "Резервная русская озвучка для зарубежных видео",
                                checked = allowVot,
                                onCheckedChange = { AppSettings.setAllowYandexVotFallback(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Ночной режим звука",
                                subtitle = "Выравнивает тихую речь и приглушает резкие крики",
                                checked = nightAudio,
                                onCheckedChange = { AppSettings.setNightAudioEnabled(it) }
                            )
                            HubDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Размер субтитров", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(12, 16, 20, 24, 28)) { sz ->
                                        NothingPillTag(text = "${sz}sp", accent = subSize == sz, onClick = { AppSettings.setSubtitleSizeSp(sz) })
                                    }
                                }
                                Text("Позиция субтитров", color = NothingColors.TextSecondary, fontSize = 12.sp)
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

            "mod" -> {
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

                SettingsSubPageScaffold(title = "Сеть, реклама и мод", onBack = { page = "main" }) {
                    item {
                        SectionCaption("Обход блокировок и реклама")
                        HubCard {
                            HubNavRow(
                                icon = Icons.Rounded.Public,
                                title = "Автопилот DPI",
                                subtitle = "Обход без VPN для Wi-Fi и 4G/5G + ручные стратегии",
                                value = if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode),
                                onClick = onOpenDpiDialog
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Автопропуск рекламы",
                                subtitle = "Блокирует рекламу и спонсорские вставки",
                                checked = autoSkip,
                                onCheckedChange = { AppSettings.setAutoSkipAds(it) }
                            )
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.Block,
                                title = "Категории SponsorBlock",
                                subtitle = "Спонсоры, интро, аутро, самореклама",
                                value = if (sbEnabled) "Активно: ${sbCats.size}" else "Выкл",
                                onClick = onOpenSponsorBlock
                            )
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.Block,
                                title = "Анти-спойлер",
                                subtitle = "Стоп-слова и чёрный список каналов",
                                value = if (!spoilerEnabled) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}",
                                onClick = { showAntiSpoilerDialog = true }
                            )
                        }
                    }

                    item {
                        SectionCaption("Умные функции ленты")
                        HubCard {
                            HubSwitchRow(
                                title = "Живое превью в ленте (Peek & Play)",
                                subtitle = "Тихий запуск видео внутри обложки при остановке скролла",
                                checked = livePreviewOn,
                                onCheckedChange = { AppSettings.setFeedLivePreviewEnabled(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Анти-кликбейт (DeArrow)",
                                subtitle = "Спокойные заголовки и реальные кадры вместо кликбейта",
                                checked = antiClickbait,
                                onCheckedChange = { AppSettings.setAntiClickbaitEnabled(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Автозагрузка любимых каналов (Wi-Fi)",
                                subtitle = "Тихо сохраняет новинки каналов с кнопкой «Авто»",
                                checked = autoDlFavOn,
                                onCheckedChange = { AppSettings.setAutoDownloadFavChannels(it) }
                            )
                            if (autoDlFavList.isNotEmpty()) {
                                HubDivider()
                                HubActionRow(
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
                        SectionCaption("Производительность и железо")
                        HubCard {
                            HubSwitchRow(
                                title = "Лёгкий режим (Lite)",
                                subtitle = "Минимум RAM и эффектов для слабых смартфонов",
                                checked = liteMode,
                                onCheckedChange = { AppSettings.applyPerformancePreset(it) }
                            )
                            HubDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Частота кадров экрана", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(availFps) { hz ->
                                        NothingPillTag(text = AppSettings.fpsLabel(hz), accent = targetFps == hz, onClick = { AppSettings.setTargetFps(hz) })
                                    }
                                }
                            }
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.Speed,
                                title = "Тест кодеков устройства",
                                subtitle = "Проверка аппаратных декодеров AV1 / VP9 / H.264 / HDR",
                                onClick = { showCodecTestDialog = true }
                            )
                        }
                    }
                    if (!statusNote.isNullOrBlank()) {
                        item { Text(statusNote ?: "", color = Color(0xFF30D158), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp)) }
                    }
                }
            }

            "account" -> {
                val hist by WatchHistoryManager.history.collectAsState()
                val searchHist by WatchHistoryManager.searchHistory.collectAsState()
                val stats by UsageStatsManager.stats.collectAsState()
                val dlWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
                val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()

                SettingsSubPageScaffold(title = "Аккаунт, история и кэш", onBack = { page = "main" }) {
                    item {
                        SectionCaption("Google аккаунт")
                        HubCard {
                            HubActionRow(
                                title = if (isLoggedIn) "Аккаунт Google подключён" else "Вы не вошли в Google",
                                subtitle = if (confirmLogout) "Нажми ещё раз, чтобы выйти" else if (isLoggedIn) "Активны личные рекомендации и подписки" else "Войди для синхронизации ленты",
                                actionLabel = if (!isLoggedIn) "Войти" else if (confirmLogout) "Точно выйти?" else "Выйти",
                                onAction = {
                                    if (!isLoggedIn) {
                                        onOpenLogin()
                                    } else if (!confirmLogout) {
                                        confirmLogout = true
                                    } else {
                                        confirmLogout = false
                                        onLogout()
                                    }
                                }
                            )
                        }
                    }

                    item {
                        SectionCaption("Статистика и история")
                        HubCard {
                            HubActionRow(
                                title = "Время в клиенте",
                                subtitle = "Всего: ${UsageStatsManager.formatDurationRu(stats.totalAppSec)} • Видео: ${UsageStatsManager.formatDurationRu(stats.totalWatchSec)} • SponsorBlock: ${UsageStatsManager.formatDurationRu(stats.sponsorSavedSec)}",
                                actionLabel = "Сброс",
                                onAction = {
                                    UsageStatsManager.resetStats()
                                    NothingHaptics.confirm()
                                    statusNote = "Статистика сброшена"
                                }
                            )
                            HubDivider()
                            HubActionRow(
                                title = "История просмотров",
                                subtitle = "Сохранено видео: ${hist.size}",
                                actionLabel = "Очистить",
                                onAction = {
                                    WatchHistoryManager.clearHistory()
                                    NothingHaptics.confirm()
                                    statusNote = "История просмотров очищена"
                                }
                            )
                            HubDivider()
                            HubActionRow(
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

                    item {
                        SectionCaption("Трафик, ссылки и кэш")
                        HubCard {
                            HubSwitchRow(
                                title = "Скачивать только по Wi-Fi",
                                subtitle = "Очередь загрузок и автозагрузка ждут Wi-Fi",
                                checked = dlWifiOnly,
                                onCheckedChange = { AppSettings.setDownloadWifiOnly(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Спрашивать при открытии ссылок",
                                subtitle = "Выбор между NothingTube и обычным YouTube",
                                checked = askLinks,
                                onCheckedChange = { AppSettings.setAskBeforeOpeningLinks(it) }
                            )
                            HubDivider()
                            HubActionRow(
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
                            HubDivider()
                            HubActionRow(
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

            else -> {
                val startupAnim by AppSettings.startupAnimationEnabled.collectAsState()
                val tabTrans by AppSettings.tabTransitionsEnabled.collectAsState()
                val haptic by AppSettings.hapticProfile.collectAsState()
                val updaterState by AppUpdater.state.collectAsState()
                val bugReports by CrashBugTracker.reports.collectAsState()

                SettingsSubPageScaffold(title = "Система и обновления", onBack = { page = "main" }) {
                    item {
                        SectionCaption("Обновления и перенос")
                        HubCard {
                            HubNavRow(
                                icon = Icons.Rounded.Refresh,
                                title = "Обновление приложения",
                                subtitle = when {
                                    updaterState.isChecking -> "Поиск обновлений на GitHub..."
                                    updaterState.availableRelease != null -> "Доступна ${updaterState.availableRelease!!.tagName}"
                                    else -> "Текущая версия v$appVersion"
                                },
                                value = if (updaterState.availableRelease != null) "Скачать" else "Проверить",
                                accentValue = updaterState.availableRelease != null,
                                onClick = {
                                    val st = AppUpdater.state.value
                                    if (st.availableRelease != null) AppUpdater.openUpdateDialog()
                                    else AppUpdater.checkForUpdates(context, manual = true)
                                }
                            )
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.Download,
                                title = "Резервная копия JSON",
                                subtitle = "Экспорт и импорт всех настроек клиента",
                                onClick = onOpenBackupDialog
                            )
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Мастер быстрой настройки",
                                subtitle = "Выбрать готовый профиль (Авто / 4K / Lite) заново",
                                onClick = { AppSettings.setOnboardingCompleted(false) }
                            )
                            HubDivider()
                            HubNavRow(
                                icon = Icons.Rounded.BugReport,
                                title = "Отчёты об ошибках",
                                subtitle = if (bugReports.isNotEmpty()) "Записей: ${bugReports.size}" else "Ошибок нет",
                                accentValue = bugReports.any { it.level == "CRASH" },
                                onClick = { showCrashTracker = true }
                            )
                        }
                    }

                    item {
                        SectionCaption("Анимации и отклик")
                        HubCard {
                            HubSwitchRow(
                                title = "Анимация запуска",
                                subtitle = "Заставка при входе в клиент",
                                checked = startupAnim,
                                onCheckedChange = { AppSettings.setStartupAnimationEnabled(it) }
                            )
                            HubDivider()
                            HubSwitchRow(
                                title = "Плавные переходы вкладок",
                                subtitle = "Пружинные анимации переключения экранов",
                                checked = tabTrans,
                                onCheckedChange = { AppSettings.setTabTransitionsEnabled(it) }
                            )
                            HubDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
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

                    item {
                        SectionCaption("О приложении")
                        HubCard {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(15.dp)) {
                                Text("NothingTube v$appVersion", color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = "Свободный клиент YouTube для Android с обходом DPI, SponsorBlock, плавной сменой качества, фоновым звуком, докачкой и режимом «Смотреть вместе».",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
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
private fun SettingsControlHubPage(
    appVersion: String,
    isLoggedIn: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    liveAccent: Color,
    readableAccent: Color,
    onOpenPage: (String) -> Unit,
    onOpenUiCustomizer: () -> Unit,
    onOpenPlayerOverlayCustomizer: () -> Unit,
    onOpenDpiDialog: () -> Unit,
    onOpenSponsorBlock: () -> Unit,
    onOpenAntiSpoiler: () -> Unit,
    onOpenCodecTest: () -> Unit,
    onOpenCrashTracker: () -> Unit,
    onOpenBackupDialog: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val uiPreset by UiStyleManager.uiPreset.collectAsState()
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val autoSkip by AppSettings.autoSkipAds.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
    val screenOff by AppSettings.screenOffPlaybackEnabled.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    val bugReports by CrashBugTracker.reports.collectAsState()
    val isLight = NothingColors.isLightTheme
    val adBlockOn = autoSkip || sbEnabled
    val bgAnyOn = bgPlay || screenOff
    val dpiOn = vpnActive || dpiMode != "off"

    val searchIndex = remember {
        listOf(
            SettingsSearchEntry("style", "Оформление и свой интерфейс", "YouTube, Glass, Свой, цвет, обои, Ambilight, снег", "тема цвет обои снег стиль youtube glass ambilight", Icons.Rounded.Palette, "appearance"),
            SettingsSearchEntry("panels", "Конструктор панелей и вкладок", "Порядок вкладок, позиция и скрытие", "панель вкладки навигация порядок скрыть", Icons.Rounded.Tune, "action:ui_customizer"),
            SettingsSearchEntry("player_ui", "Конструктор плеера и жестов", "Кнопки на видео, двойной тап, удержание, щипок", "плеер жесты кнопки двойной тап щипок ускорение", Icons.Rounded.VideoLibrary, "action:player_customizer"),
            SettingsSearchEntry("dpi", "Автопилот DPI (обход без VPN)", "Стратегии ByeDPI для Wi-Fi и 4G/5G", "dpi обход vpn сеть byedpi блокировка", Icons.Rounded.Public, "action:dpi"),
            SettingsSearchEntry("sb", "Категории SponsorBlock", "Спонсоры, интро, аутро, самореклама", "реклама спонсор sponsorblock пропуск", Icons.Rounded.Block, "action:sb"),
            SettingsSearchEntry("spoiler", "Анти-спойлер (слова и каналы)", "Чёрный список слов и скрытые каналы", "спойлер фильтр черный список каналы слова", Icons.Rounded.Block, "action:spoiler"),
            SettingsSearchEntry("quality", "Качество видео и GPU-улучшение", "Wi-Fi, 4G/5G, 4K, резкость и цвет", "качество 4k 1080p wifi 4g gpu улучшение", Icons.Rounded.PlayArrow, "video"),
            SettingsSearchEntry("audio", "Фоновый звук, экран выкл., PiP, озвучка", "Русский дубляж YouTube/Яндекс, ночной звук, субтитры", "фон экран выкл pip миниплеер озвучка яндекс субтитры звук", Icons.Rounded.Headphones, "video"),
            SettingsSearchEntry("feed", "Живое превью, Анти-кликбейт, Автозагрузка", "Умные фичи ленты и Lite-режим", "превью кликбейт dearrow автозагрузка lite fps герц", Icons.Rounded.AutoAwesome, "mod"),
            SettingsSearchEntry("codecs", "Тест кодеков устройства", "Аппаратные декодеры AV1 / VP9 / H.264 / HDR", "кодек av1 vp9 h264 hdr тест", Icons.Rounded.Speed, "action:codecs"),
            SettingsSearchEntry("account", "Аккаунт Google, история и кэш", "Вход/выход, статистика, очистка кэша, ссылки", "аккаунт google история кэш ссылки статистика трафик", Icons.Rounded.Person, "account"),
            SettingsSearchEntry("backup", "Резервная копия JSON", "Экспорт и импорт настроек", "бэкап json экспорт импорт перенос", Icons.Rounded.Download, "action:backup"),
            SettingsSearchEntry("update", "Обновление приложения", "Проверить свежую версию на GitHub", "обновление версия ota github", Icons.Rounded.Refresh, "action:update"),
            SettingsSearchEntry("bugs", "Отчёты об ошибках", "Трекер крашей и логов", "ошибки краш логи трекер баг", Icons.Rounded.BugReport, "action:bugs"),
            SettingsSearchEntry("system", "Система, вибрация и мастер старта", "Анимации, тактильный отклик, онбординг", "система анимация вибрация мастер старт онбординг о приложении", Icons.Rounded.Settings, "system")
        )
    }

    val q = searchQuery.trim()
    val filteredSearch = remember(q) {
        if (q.isBlank()) emptyList()
        else searchIndex.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true) ||
                it.keywords.contains(q, ignoreCase = true)
        }
    }

    fun handleSearchAction(target: String) {
        when (target) {
            "action:ui_customizer" -> onOpenUiCustomizer()
            "action:player_customizer" -> onOpenPlayerOverlayCustomizer()
            "action:dpi" -> onOpenDpiDialog()
            "action:sb" -> onOpenSponsorBlock()
            "action:spoiler" -> onOpenAntiSpoiler()
            "action:codecs" -> onOpenCodecTest()
            "action:backup" -> onOpenBackupDialog()
            "action:update" -> onOpenUpdate()
            "action:bugs" -> onOpenCrashTracker()
            else -> onOpenPage(target)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Column {
                    Text(
                        text = "Настройки",
                        color = NothingColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                    Text(
                        text = "Центр управления • ${UiStyleManager.presetLabel(uiPreset)}",
                        color = NothingColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isLight) Color(0xFFEAEAF2) else Color(0xCC161620))
                        .border(0.8.dp, NothingColors.Border, CircleShape)
                        .clickable(onClick = onOpenUpdate)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (updaterState.availableRelease != null) "NEW" else "v$appVersion",
                        color = if (updaterState.availableRelease != null) Color(0xFF30D158) else NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        // Поиск по настройкам
        item {
            val searchBg = if (isLight) Color(0xF2FFFFFF) else Color(0xE014141C)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(searchBg)
                    .border(0.85.dp, if (q.isNotEmpty()) readableAccent.copy(alpha = 0.7f) else NothingColors.Border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = NothingColors.TextSecondary, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Поиск: DPI, обои, реклама, качество...", color = NothingColors.TextMuted, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(color = NothingColors.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(readableAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Очистить",
                        tint = NothingColors.TextSecondary,
                        modifier = Modifier.size(18.dp).clickable { onSearchChange("") }
                    )
                }
            }
        }

        if (q.isNotEmpty()) {
            if (filteredSearch.isEmpty()) {
                item {
                    HubCard {
                        Text(
                            text = "По запросу «$q» ничего не найдено. Попробуй: DPI, реклама, звук, обои или кодеки.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item {
                    HubCard {
                        filteredSearch.forEachIndexed { idx, entry ->
                            if (idx > 0) HubDivider()
                            HubNavRow(
                                icon = entry.icon,
                                title = entry.title,
                                subtitle = entry.subtitle,
                                onClick = { handleSearchAction(entry.targetPage) }
                            )
                        }
                    }
                }
            }
        } else {
            // Панель быстрых переключателей 2×2
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickControlTile(
                            icon = Icons.Rounded.Public,
                            title = "Обход DPI",
                            status = if (vpnActive) "Через VPN" else if (dpiMode != "off") "Автопилот" else "Выкл",
                            active = dpiOn,
                            accent = Color(0xFF30D158),
                            onClick = onOpenDpiDialog,
                            modifier = Modifier.weight(1f)
                        )
                        QuickControlTile(
                            icon = Icons.Rounded.Block,
                            title = "Без рекламы",
                            status = if (adBlockOn) "Вкл (SB)" else "Выкл",
                            active = adBlockOn,
                            accent = Color(0xFF30D158),
                            onClick = {
                                val next = !adBlockOn
                                AppSettings.setAutoSkipAds(next)
                                AppSettings.setSbEnabled(next)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickControlTile(
                            icon = Icons.Rounded.Headphones,
                            title = "Фон и экран",
                            status = if (bgAnyOn) "Активно" else "Выкл",
                            active = bgAnyOn,
                            accent = Color(0xFF3EA6FF),
                            onClick = {
                                val next = !bgAnyOn
                                AppSettings.setBackgroundPlaybackEnabled(next)
                                AppSettings.setScreenOffPlaybackEnabled(next)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickControlTile(
                            icon = Icons.Rounded.Palette,
                            title = "Стиль UI",
                            status = when (uiPreset) {
                                "nothing" -> "Glass"
                                "custom" -> "Свой"
                                else -> "YouTube"
                            },
                            active = true,
                            accent = readableAccent,
                            swatchColor = liveAccent,
                            onClick = { onOpenPage("appearance") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Основные разделы настроек (все в читаемых стеклянных карточках)
            item {
                SectionCaption("Внешний вид и конструкторы")
                HubCard {
                    HubNavRow(
                        icon = Icons.Rounded.Palette,
                        title = "Оформление и свой интерфейс",
                        subtitle = "Режим YouTube / Glass / Свой, цвет, обои, Ambilight, снег",
                        swatchColor = liveAccent,
                        onClick = { onOpenPage("appearance") }
                    )
                    HubDivider()
                    HubNavRow(
                        icon = Icons.Rounded.Tune,
                        title = "Панели и вкладки",
                        subtitle = "Порядок вкладок, позиция панели и скрытие блоков",
                        onClick = onOpenUiCustomizer
                    )
                    HubDivider()
                    HubNavRow(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Плеер и жесты",
                        subtitle = "Кнопки на видео, двойной тап, удержание и щипок",
                        onClick = onOpenPlayerOverlayCustomizer
                    )
                }
            }

            item {
                SectionCaption("Просмотр и функции мода")
                HubCard {
                    HubNavRow(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Видео, звук и плеер",
                        subtitle = "Wi-Fi: ${AppSettings.qualityHeightLabel(wifiQ)} • 4G: ${AppSettings.qualityHeightLabel(mobileQ)} • Озвучка, фон, субтитры",
                        onClick = { onOpenPage("video") }
                    )
                    HubDivider()
                    HubNavRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Сеть, реклама и лента",
                        subtitle = "DPI, SponsorBlock, Анти-спойлер, превью, автозагрузка, кодеки",
                        onClick = { onOpenPage("mod") }
                    )
                }
            }

            item {
                SectionCaption("Аккаунт и система")
                HubCard {
                    HubNavRow(
                        icon = Icons.Rounded.Person,
                        title = "Аккаунт, история и кэш",
                        subtitle = if (isLoggedIn) "Google подключён • Статистика, трафик, очистка" else "Войти в Google • История, трафик, очистка",
                        accentValue = !isLoggedIn,
                        value = if (isLoggedIn) "OK" else "Войти",
                        onClick = { onOpenPage("account") }
                    )
                    HubDivider()
                    HubNavRow(
                        icon = Icons.Rounded.Settings,
                        title = "Система и обновления",
                        subtitle = when {
                            updaterState.availableRelease != null -> "Доступна ${updaterState.availableRelease!!.tagName} • Бэкап и мастер"
                            bugReports.isNotEmpty() -> "Бэкап JSON, мастер старта • Ошибок: ${bugReports.size}"
                            else -> "Обновления OTA, бэкап JSON, мастер старта, о клиенте"
                        },
                        accentValue = updaterState.availableRelease != null,
                        value = if (updaterState.availableRelease != null) "Обновить" else null,
                        onClick = { onOpenPage("system") }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickControlTile(
    icon: ImageVector,
    title: String,
    status: String,
    active: Boolean,
    accent: Color,
    swatchColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = NothingColors.isLightTheme
    val fill = when {
        active && isLight -> accent.copy(alpha = 0.14f)
        active -> Color(0xE614181E)
        isLight -> Color(0xF5FFFFFF)
        else -> Color(0xDC121218)
    }
    val borderCol = if (active) accent.copy(alpha = 0.65f) else if (isLight) Color(0xFFDADAE5) else Color(0x22FFFFFF)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = fill,
        border = BorderStroke(0.9.dp, borderCol),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .bounceClickable(scaleDown = 0.96f, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (active) accent.copy(alpha = 0.22f) else if (isLight) Color(0xFFEAEAF2) else Color(0x1CFFFFFF))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (active) accent else NothingColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = NothingColors.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (swatchColor != null) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(0.7.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        )
                    }
                    Text(
                        text = status,
                        color = if (active) accent else NothingColors.TextMuted,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCaption(title: String) {
    Text(
        text = title.uppercase(Locale.getDefault()),
        color = NothingColors.TextSecondary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 5.dp)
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
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (NothingColors.isLightTheme) Color(0xF0FFFFFF) else Color(0xDD161620))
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
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 152.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun HubCard(content: @Composable ColumnScope.() -> Unit) {
    val isLight = NothingColors.isLightTheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isLight) Color(0xF5FFFFFF) else Color(0xE6111118),
        border = BorderStroke(
            0.85.dp,
            Brush.verticalGradient(
                listOf(
                    if (isLight) Color(0xFFD8D8E4) else Color(0x2AFFFFFF),
                    if (isLight) Color(0xFFE6E6F0) else Color(0x10FFFFFF)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun HubDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.6.dp)
            .background(if (NothingColors.isLightTheme) NothingColors.BorderSubtle else Color(0x18FFFFFF))
    )
}

@Composable
private fun HubNavRow(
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
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (NothingColors.isLightTheme) Color(0xFFEEEEF4) else Color(0x1AFFFFFF))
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
                color = if (accentValue) Color(0xFF30D158) else NothingColors.TextSecondary,
                fontWeight = if (accentValue) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun HubSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val onTrack = if (!NothingColors.isLightTheme && NothingColors.Red.luminance() < 0.14f) Color(0xFF3EA6FF) else NothingColors.Red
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
                checkedTrackColor = onTrack,
                uncheckedThumbColor = NothingColors.TextSecondary,
                uncheckedTrackColor = NothingColors.SurfaceElevated,
                uncheckedBorderColor = NothingColors.Border
            )
        )
    }
}

@Composable
private fun HubActionRow(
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
            Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
        }
        NothingPillTag(text = actionLabel, accent = false, onClick = onAction)
    }
}
