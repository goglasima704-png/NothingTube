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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.AppUpdater
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.SponsorBlockApi
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.FullColorPalettePicker
import com.nothingtube.app.ui.components.LiveAppearancePreviewCard
import com.nothingtube.app.ui.components.NothingImageLoader
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.SmoothSegmentedControl
import com.nothingtube.app.ui.components.bounceClickable
import com.nothingtube.app.ui.components.rememberLiquidGlassAccentColor
import com.nothingtube.app.ui.components.saveDownscaledWallpaper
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
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    BackHandler(enabled = page != "main") {
        NothingHaptics.tick()
        page = "main"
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
                previewMode = "feed"
                NothingHaptics.confirm()
                statusNote = "Обои установлены"
            } else {
                statusNote = "Не удалось открыть изображение"
            }
        }
    }

    if (showAntiSpoilerDialog) {
        com.nothingtube.app.ui.player.AntiSpoilerSettingsDialog(onDismiss = { showAntiSpoilerDialog = false })
    }
    if (showCodecTestDialog) {
        com.nothingtube.app.ui.player.DeviceCodecTestDialog(onDismiss = { showCodecTestDialog = false })
    }
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (liteMode) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                val forward = initialState == "main" && targetState != "main"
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
            "main" -> SettingsMainPage(
                appVersion = appVersion,
                isLoggedIn = isLoggedIn,
                liveAccent = liveAccent,
                confirmLogout = confirmLogout,
                onOpenPage = { page = it },
                onOpenDpiDialog = onOpenDpiDialog,
                onOpenBackupDialog = onOpenBackupDialog,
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
                    if (st.availableRelease != null) {
                        AppUpdater.openUpdateDialog()
                    } else {
                        AppUpdater.checkForUpdates(context, manual = true)
                    }
                }
            )

            "appearance" -> {
                val themeMode by AppSettings.themeMode.collectAsState()
                val accentId by AppSettings.accentColor.collectAsState()
                val customArgb by AppSettings.customAccentArgb.collectAsState()
                val wallpaperPath by AppSettings.wallpaperPath.collectAsState()
                val wallpaperDim by AppSettings.wallpaperDim.collectAsState()
                val ambEnabled by AppSettings.ambilightEnabled.collectAsState()
                val ambIntensity by AppSettings.ambilightIntensity.collectAsState()
                val ambLive by AppSettings.ambilightLiveMode.collectAsState()
                val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
                val navStyle by AppSettings.navBarStyle.collectAsState()
                val compactCards by AppSettings.compactFeedCards.collectAsState()
                val newYearMode by AppSettings.newYearModeEnabled.collectAsState()
                val snowIntensity by AppSettings.snowIntensity.collectAsState()
                val snowSpeed by AppSettings.snowSpeed.collectAsState()
                val snowOverContent by AppSettings.snowOverContent.collectAsState()
                val activeArgb = if (accentId == "custom") customArgb else AppSettings.accentColorArgb(accentId)
                val hasWall = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()

                SettingsSubPageScaffold(
                    title = "Оформление",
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
                            navStyle = navStyle,
                            ambEnabled = ambEnabled,
                            ambIntensity = ambIntensity,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                ) {
                    item {
                        CleanSectionHeader("Акцентный цвет")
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
                        CleanSectionHeader("Тема и панели")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = {
                                        previewMode = "feed"
                                        AppSettings.setThemeMode(it)
                                    }
                                )
                                Text("Мини-плеер", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                    selectedId = miniStyle,
                                    onSelect = {
                                        previewMode = "feed"
                                        AppSettings.setMiniPlayerStyle(it)
                                    }
                                )
                                Text("Нижняя панель", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт"),
                                    selectedId = navStyle,
                                    onSelect = {
                                        previewMode = "feed"
                                        AppSettings.setNavBarStyle(it)
                                    }
                                )
                            }
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Компактные карточки ленты",
                                subtitle = "Больше видео помещается на экране",
                                checked = compactCards,
                                onCheckedChange = {
                                    previewMode = "feed"
                                    AppSettings.setCompactFeedCards(it)
                                }
                            )
                        }
                    }

                    item {
                        CleanSectionHeader("Подсветка Ambilight")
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
                                        subtitle = "Выключи для экономии заряда (цвет только с обложки)",
                                        checked = ambLive,
                                        onCheckedChange = {
                                            previewMode = "player"
                                            AppSettings.setAmbilightLiveMode(it)
                                        }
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
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color.White,
                                                activeTrackColor = liveAccent,
                                                inactiveTrackColor = NothingColors.Border
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        CleanSectionHeader("Новогоднее оформление")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Падающий снег и шапочка",
                                subtitle = "Снегопад, сугробы и новогодняя шапочка на логотипе",
                                checked = newYearMode,
                                onCheckedChange = { AppSettings.setNewYearModeEnabled(it) }
                            )
                            AnimatedVisibility(visible = newYearMode, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column {
                                    CleanDivider()
                                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                        com.nothingtube.app.ui.components.SnowSettingsPreviewCard(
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
                                        subtitle = "Снежинки летят только на фоне (выключи, чтобы летели поверх видео)",
                                        checked = !snowOverContent,
                                        onCheckedChange = { AppSettings.setSnowOverContent(!it) }
                                    )
                                    CleanDivider()
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность снега и сугробов", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text("${(snowIntensity * 100f).roundToInt()}%", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = snowIntensity,
                                            onValueChange = { AppSettings.setSnowIntensity(it) },
                                            valueRange = 0.2f..1.5f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color.White,
                                                activeTrackColor = liveAccent,
                                                inactiveTrackColor = NothingColors.Border
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Скорость падения", color = NothingColors.White, fontSize = 13.5.sp)
                                            Text(String.format(Locale.US, "%.1fx", snowSpeed), color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = snowSpeed,
                                            onValueChange = { AppSettings.setSnowSpeed(it) },
                                            valueRange = 0.35f..2.0f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color.White,
                                                activeTrackColor = liveAccent,
                                                inactiveTrackColor = NothingColors.Border
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        CleanSectionHeader("Фоновые обои")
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
                                                    previewMode = "feed"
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
                                            onValueChange = {
                                                previewMode = "feed"
                                                AppSettings.setWallpaperDim(it)
                                            },
                                            valueRange = 0.25f..0.92f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color.White,
                                                activeTrackColor = liveAccent,
                                                inactiveTrackColor = NothingColors.Border
                                            )
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(18.dp))
                                        Text("Можно поставить любую картинку на фон — превью обновится сразу", color = NothingColors.TextSecondary, fontSize = 11.5.sp)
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
                val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
                val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
                val autoSkip by AppSettings.autoSkipAds.collectAsState()
                val sbEnabled by AppSettings.sbEnabled.collectAsState()
                val sbCats by AppSettings.sbCategories.collectAsState()
                val subSize by AppSettings.subtitleSizeSp.collectAsState()
                val subAlign by AppSettings.subtitleAlign.collectAsState()
                val livePreviewOn by AppSettings.feedLivePreviewEnabled.collectAsState()
                val autoDlFavOn by AppSettings.autoDownloadFavChannels.collectAsState()
                val autoDlFavList by com.nothingtube.app.data.AutoDownloadChannelsManager.channels.collectAsState()
                val spoilerEnabled by com.nothingtube.app.data.ContentFilterManager.enabled.collectAsState()
                val spoilerWords by com.nothingtube.app.data.ContentFilterManager.blockedWords.collectAsState()
                val spoilerChannels by com.nothingtube.app.data.ContentFilterManager.blockedChannels.collectAsState()

                SettingsSubPageScaffold(
                    title = "Видео и звук",
                    onBack = { page = "main" }
                ) {
                    item {
                        CleanSectionHeader("Качество по умолчанию")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("По Wi-Fi", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = wifiQ == h, onClick = { AppSettings.setWifiQualityHeight(h) })
                                    }
                                }
                                Text("По 4G / 5G", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = mobileQ == h, onClick = { AppSettings.setMobileQualityHeight(h) })
                                    }
                                }
                            }
                        }
                    }

                    item {
                        CleanSectionHeader("Картинка и звук")
                        CleanGroupedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Обработка картинки (GPU)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                SmoothSegmentedControl(
                                    options = listOf("off" to "Оригинал", "auto" to "Кино", "sharp" to "Чёткость", "vivid" to "Яркий"),
                                    selectedId = aiMode,
                                    onSelect = { AppSettings.setAiEnhanceMode(it) }
                                )
                                AnimatedVisibility(visible = aiMode != "off", enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column(modifier = Modifier.padding(top = 6.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Интенсивность", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                            Text("${(aiStrength * 100f).roundToInt()}%", color = NothingColors.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Slider(
                                            value = aiStrength,
                                            onValueChange = { AppSettings.setAiEnhanceStrength(it) },
                                            valueRange = 0.2f..1.0f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color.White,
                                                activeTrackColor = liveAccent,
                                                inactiveTrackColor = NothingColors.Border
                                            )
                                        )
                                    }
                                }
                            }
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Русская озвучка YouTube",
                                subtitle = "Автоматически включает официальный русский дубляж",
                                checked = autoYtRu,
                                onCheckedChange = { AppSettings.setAutoYtRuDub(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Ночной режим звука",
                                subtitle = "Выравнивает тихую речь и приглушает резкие крики",
                                checked = nightAudio,
                                onCheckedChange = { AppSettings.setNightAudioEnabled(it) }
                            )
                        }
                    }

                    item {
                        CleanSectionHeader("Реклама и субтитры")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Автопропуск рекламы",
                                subtitle = "Пропускает спонсорские вставки SponsorBlock",
                                checked = autoSkip,
                                onCheckedChange = { AppSettings.setAutoSkipAds(it) }
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Block,
                                title = "Категории SponsorBlock",
                                value = if (sbEnabled) "Активно: ${sbCats.size}" else "Выкл",
                                onClick = onOpenSponsorBlock
                            )
                            CleanDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Размер субтитров", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(12, 16, 20, 24, 28)) { sz ->
                                        NothingPillTag(text = "$sz", accent = subSize == sz, onClick = { AppSettings.setSubtitleSizeSp(sz) })
                                    }
                                }
                                SmoothSegmentedControl(
                                    options = listOf("left" to "Слева", "center" to "По центру", "right" to "Справа"),
                                    selectedId = subAlign,
                                    onSelect = { AppSettings.setSubtitleAlign(it) }
                                )
                            }
                        }
                    }

                    item {
                        CleanSectionHeader("Умные функции")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Живое превью в ленте",
                                subtitle = "Тихий запуск видео внутри обложки при остановке скролла (до 480p без звука)",
                                checked = livePreviewOn,
                                onCheckedChange = { AppSettings.setFeedLivePreviewEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Автозагрузка любимых каналов (Wi-Fi)",
                                subtitle = "Тихо сохраняет новые ролики каналов с кнопкой «Авто» в офлайн",
                                checked = autoDlFavOn,
                                onCheckedChange = { AppSettings.setAutoDownloadFavChannels(it) }
                            )
                            CleanDivider()
                            CleanNavRow(
                                icon = Icons.Rounded.Block,
                                title = "Анти-спойлер (слова и каналы)",
                                subtitle = "Скрывать спойлеры и ненужные каналы из ленты",
                                value = if (!spoilerEnabled) "Выкл" else "${spoilerWords.size} / ${spoilerChannels.size}",
                                onClick = { showAntiSpoilerDialog = true }
                            )
                            if (autoDlFavList.isNotEmpty()) {
                                CleanDivider()
                                CleanActionRow(
                                    title = "Выбрано каналов: ${autoDlFavList.size}",
                                    subtitle = autoDlFavList.take(3).joinToString(", ") { it.name },
                                    actionLabel = "Проверить",
                                    onAction = {
                                        scope.launch {
                                            val n = com.nothingtube.app.data.AutoDownloadChannelsManager.syncNow(context, force = true)
                                            statusNote = if (n > 0) "Добавлено в очередь: $n рол." else "Новых видео пока нет (или нет Wi-Fi)"
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (!statusNote.isNullOrBlank()) {
                        item {
                            Text(
                                text = statusNote ?: "",
                                color = Color(0xFF30D158),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            else -> {
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val bgPlayOn by AppSettings.backgroundPlaybackEnabled.collectAsState()
                val screenOffOn by AppSettings.screenOffPlaybackEnabled.collectAsState()
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                val targetFps by AppSettings.targetFps.collectAsState()
                val availFps by DisplayRefreshManager.availableTargets.collectAsState()

                SettingsSubPageScaffold(
                    title = "Окна и скорость",
                    onBack = { page = "main" }
                ) {
                    item {
                        CleanSectionHeader("Окна и жесты")
                        CleanGroupedCard {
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
                                title = "Фоновое воспроизведение",
                                subtitle = "Звук продолжает играть при выходе из приложения, а при возврате видео сразу идёт без чёрного экрана",
                                checked = bgPlayOn,
                                onCheckedChange = { AppSettings.setBackgroundPlaybackEnabled(it) }
                            )
                            CleanDivider()
                            CleanSwitchRow(
                                title = "Играть с выключенным экраном",
                                subtitle = "Продолжать звук при блокировке телефона (выключи, чтобы видео ставилось на паузу)",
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
                                title = "Свайпы яркости и громкости",
                                subtitle = "В горизонтальном полном экране",
                                checked = swipeOn,
                                onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) }
                            )
                        }
                    }

                    item {
                        CleanSectionHeader("Производительность")
                        CleanGroupedCard {
                            CleanSwitchRow(
                                title = "Лёгкий режим (Lite)",
                                subtitle = "Для старых и слабых телефонов: минимум RAM и эффектов",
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
                                subtitle = "Выбрать готовый профиль или пройти шаги заново",
                                onClick = { AppSettings.setOnboardingCompleted(false) }
                            )
                        }
                    }

                    item {
                        CleanSectionHeader("Память и кэш")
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
                        item {
                            Text(
                                text = statusNote ?: "",
                                color = Color(0xFF30D158),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMainPage(
    appVersion: String,
    isLoggedIn: Boolean,
    liveAccent: Color,
    confirmLogout: Boolean,
    onOpenPage: (String) -> Unit,
    onOpenDpiDialog: () -> Unit,
    onOpenBackupDialog: () -> Unit,
    onAccountClick: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val accentId by AppSettings.accentColor.collectAsState()
    val themeMode by AppSettings.themeMode.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    val bugReports by com.nothingtube.app.data.CrashBugTracker.reports.collectAsState()
    var showCrashTracker by remember { mutableStateOf(false) }
    if (showCrashTracker) {
        com.nothingtube.app.ui.components.CrashTrackerDialog(onDismiss = { showCrashTracker = false })
    }

    val themeText = when (themeMode) {
        "dark" -> "Тёмная"
        "light" -> "Светлая"
        else -> "Авто"
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 180.dp),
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
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                )
                Text(
                    text = "v$appVersion",
                    color = NothingColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }

        item {
            CleanSectionHeader("Основное")
            CleanGroupedCard {
                CleanNavRow(
                    icon = Icons.Rounded.Palette,
                    title = "Оформление",
                    subtitle = "$themeText • ${AppSettings.accentColorLabel(accentId)} • Обои и Ambilight",
                    swatchColor = liveAccent,
                    onClick = { onOpenPage("appearance") }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Видео и звук",
                    subtitle = "Качество, картинка, озвучка, реклама",
                    value = "${AppSettings.qualityHeightLabel(wifiQ)} / ${AppSettings.qualityHeightLabel(mobileQ)}",
                    onClick = { onOpenPage("video") }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.Speed,
                    title = "Окна и скорость",
                    subtitle = "PiP, мини-плеер, Lite-режим и кэш",
                    value = if (liteMode) "Lite" else AppSettings.fpsLabel(targetFps),
                    onClick = { onOpenPage("speed") }
                )
            }
        }

        item {
            CleanSectionHeader("Сеть и система")
            CleanGroupedCard {
                CleanNavRow(
                    icon = Icons.Rounded.Public,
                    title = "Сеть и обход DPI",
                    value = if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode),
                    onClick = onOpenDpiDialog
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.Person,
                    title = "Аккаунт Google",
                    subtitle = if (confirmLogout) "Нажми ещё раз, чтобы выйти" else null,
                    value = when {
                        confirmLogout -> "Выйти?"
                        isLoggedIn -> "Подключён"
                        else -> "Войти"
                    },
                    accentValue = confirmLogout || !isLoggedIn,
                    onClick = onAccountClick
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Отчёты об ошибках",
                    subtitle = "Встроенный трекер багов + Firebase",
                    value = if (bugReports.isNotEmpty()) "${bugReports.size}" else "Чисто",
                    accentValue = bugReports.any { it.level == "CRASH" },
                    onClick = { showCrashTracker = true }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.Download,
                    title = "Резервная копия",
                    value = "JSON",
                    onClick = onOpenBackupDialog
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Обновление приложения",
                    value = when {
                        updaterState.isChecking -> "Поиск..."
                        updaterState.availableRelease != null -> updaterState.availableRelease!!.tagName
                        else -> "Проверить"
                    },
                    accentValue = updaterState.availableRelease != null,
                    onClick = onUpdateClick
                )
            }
        }
    }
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
        if (pinnedHeader != null) {
            pinnedHeader()
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun CleanSectionHeader(title: String) {
    Text(
        text = title,
        color = NothingColors.TextMuted,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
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
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.Medium,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    color = NothingColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                checkedTrackColor = NothingColors.Red,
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
