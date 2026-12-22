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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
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
    var statusNote by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var diagRunning by remember { mutableStateOf(false) }
    var diagLines by remember { mutableStateOf<List<String>>(emptyList()) }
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
                NothingHaptics.confirm()
                statusNote = "Обои установлены"
            } else {
                statusNote = "Не удалось открыть изображение"
            }
        }
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (liteMode) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val glide = CubicBezierEasing(0.18f, 1f, 0.3f, 1f)
                val forward = initialState == "main" && targetState != "main"
                if (forward) {
                    (slideInHorizontally(tween(240, easing = glide)) { it / 4 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(200, easing = glide)) { -it / 8 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(240, easing = glide)) { -it / 4 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(200, easing = glide)) { it / 8 } + fadeOut(tween(140)))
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
                val topGlow by AppSettings.topGlowEnabled.collectAsState()
                val wallpaperPath by AppSettings.wallpaperPath.collectAsState()
                val wallpaperDim by AppSettings.wallpaperDim.collectAsState()
                val activeArgb = if (accentId == "custom") customArgb else AppSettings.accentColorArgb(accentId)
                val hasWall = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()
                SettingsSubPageScaffold(
                    title = "Цвета, тема и обои",
                    onBack = { page = "main" }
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
                    CleanSectionHeader("Тема")
                    CleanGroupedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                            SmoothSegmentedControl(
                                options = listOf("system" to "Системная", "dark" to "Тёмная", "light" to "Светлая"),
                                selectedId = themeMode,
                                onSelect = { AppSettings.setThemeMode(it) }
                            )
                        }
                        CleanDivider()
                        CleanSwitchRow(
                            title = "Мягкое свечение сверху",
                            subtitle = "Небольшой цветовой градиент в шапке ленты",
                            checked = topGlow,
                            onCheckedChange = { AppSettings.setTopGlowEnabled(it) }
                        )
                    }
                }

                item {
                    CleanSectionHeader("Фоновые обои")
                    CleanGroupedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(136.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(0.8.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                            ) {
                                if (hasWall) {
                                    AsyncImage(
                                        model = File(wallpaperPath),
                                        contentDescription = "Обои",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = wallpaperDim)))
                                    Text("Предпросмотр фона", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(28.dp))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Стандартный фон", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                    }
                                }
                            }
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
                                        Text("Затемнение", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                        Text("${(wallpaperDim * 100f).roundToInt()}%", color = NothingColors.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Slider(
                                        value = wallpaperDim,
                                        onValueChange = { AppSettings.setWallpaperDim(it) },
                                        valueRange = 0.25f..0.92f,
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
                }
            }

            "layout" -> {
                val ambEnabled by AppSettings.ambilightEnabled.collectAsState()
                val ambIntensity by AppSettings.ambilightIntensity.collectAsState()
                val ambLive by AppSettings.ambilightLiveMode.collectAsState()
                val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
                val navStyle by AppSettings.navBarStyle.collectAsState()
                val compactCards by AppSettings.compactFeedCards.collectAsState()
                SettingsSubPageScaffold(
                    title = "Подсветка и интерфейс",
                    onBack = { page = "main" }
                ) {

                item {
                    CleanSectionHeader("Подсветка вокруг видео (Ambilight)")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Включить подсветку",
                            subtitle = "Мягкое свечение в цвет ролика под плеером",
                            checked = ambEnabled,
                            onCheckedChange = { AppSettings.setAmbilightEnabled(it) }
                        )
                        AnimatedVisibility(visible = ambEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column {
                                CleanDivider()
                                CleanSwitchRow(
                                    title = "Живое переливание по кадрам",
                                    subtitle = "Если выключить, цвет берётся только с обложки (меньше нагрузка)",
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
                                        onValueChange = { AppSettings.setAmbilightIntensity(it) },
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
                    CleanSectionHeader("Стиль элементов")
                    CleanGroupedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                            Text("Свёрнутый мини-плеер", color = NothingColors.TextSecondary, fontSize = 12.sp)
                            SmoothSegmentedControl(
                                options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                selectedId = miniStyle,
                                onSelect = { AppSettings.setMiniPlayerStyle(it) }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Нижняя навигация", color = NothingColors.TextSecondary, fontSize = 12.sp)
                            SmoothSegmentedControl(
                                options = listOf("liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт"),
                                selectedId = navStyle,
                                onSelect = { AppSettings.setNavBarStyle(it) }
                            )
                        }
                        CleanDivider()
                        CleanSwitchRow(
                            title = "Компактные карточки в ленте",
                            subtitle = "Больше видео помещается на одном экране",
                            checked = compactCards,
                            onCheckedChange = { AppSettings.setCompactFeedCards(it) }
                        )
                        CleanDivider()
                        CleanNavRow(
                            icon = Icons.Rounded.Tune,
                            title = "Конструктор вкладок и блоков",
                            value = "Настроить",
                            onClick = onOpenUiCustomizer
                        )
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
                val allowYandex by AppSettings.allowYandexVotFallback.collectAsState()
                val subSize by AppSettings.subtitleSizeSp.collectAsState()
                val subAlign by AppSettings.subtitleAlign.collectAsState()
                SettingsSubPageScaffold(
                    title = "Качество и звук",
                    onBack = { page = "main" }
                ) {

                item {
                    CleanSectionHeader("Качество видео по умолчанию")
                    CleanGroupedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                            Text("По Wi-Fi", color = NothingColors.TextSecondary, fontSize = 12.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                    NothingPillTag(text = lbl, accent = wifiQ == h, onClick = { AppSettings.setWifiQualityHeight(h) })
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("По мобильной сети (4G/5G)", color = NothingColors.TextSecondary, fontSize = 12.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p", 240 to "240p")) { (h, lbl) ->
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
                            title = "Ночной режим звука",
                            subtitle = "Выравнивает тихую речь и приглушает резкие крики",
                            checked = nightAudio,
                            onCheckedChange = { AppSettings.setNightAudioEnabled(it) }
                        )
                        CleanDivider()
                        CleanSwitchRow(
                            title = "Оригинальная русская озвучка YouTube",
                            subtitle = "Автоматически включает официальный дубляж YouTube на иностранных видео",
                            checked = autoYtRu,
                            onCheckedChange = { AppSettings.setAutoYtRuDub(it) }
                        )
                        CleanDivider()
                        CleanSwitchRow(
                            title = "Резервный перевод Яндекса",
                            subtitle = "Запускать нейроперевод автоматически, если у YouTube нет русской дорожки",
                            checked = allowYandex,
                            onCheckedChange = { AppSettings.setAllowYandexVotFallback(it) }
                        )
                    }
                }

                item {
                    CleanSectionHeader("Субтитры")
                    CleanGroupedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                            Text("Размер шрифта", color = NothingColors.TextSecondary, fontSize = 12.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(12, 16, 20, 24, 28)) { sz ->
                                    NothingPillTag(text = "$sz", accent = subSize == sz, onClick = { AppSettings.setSubtitleSizeSp(sz) })
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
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

            "player" -> {
                val miniOn by AppSettings.miniPlayerEnabled.collectAsState()
                val pipOn by AppSettings.pipEnabled.collectAsState()
                val swipeOn by AppSettings.swipeGesturesEnabled.collectAsState()
                SettingsSubPageScaffold(
                    title = "Управление и окна",
                    onBack = { page = "main" }
                ) {

                item {
                    CleanSectionHeader("Фоновые окна")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Мини-плеер в приложении",
                            subtitle = "Сворачивает видео вниз при переходе в ленту или чаты",
                            checked = miniOn,
                            onCheckedChange = {
                                AppSettings.setMiniPlayerEnabled(it)
                                if (!it) onMiniPlayerDisabled()
                            }
                        )
                        CleanDivider()
                        CleanSwitchRow(
                            title = "Картинка в картинке (PiP)",
                            subtitle = "Маленькое окно поверх других приложений при выходе",
                            checked = pipOn,
                            onCheckedChange = { AppSettings.setPipEnabled(it) }
                        )
                    }
                }

                item {
                    CleanSectionHeader("Жесты и кнопки")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Свайпы яркости и громкости",
                            subtitle = "Работают в горизонтальном полноэкранном режиме",
                            checked = swipeOn,
                            onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) }
                        )
                        CleanDivider()
                        CleanNavRow(
                            icon = Icons.Rounded.Tune,
                            title = "Зоны яркости и громкости",
                            value = "Изменить",
                            onClick = onOpenGestureZones
                        )
                        CleanDivider()
                        CleanNavRow(
                            icon = Icons.Rounded.Settings,
                            title = "Кнопки и жесты плеера",
                            value = "Конструктор",
                            onClick = onOpenPlayerOverlayCustomizer
                        )
                    }
                }
                }
            }

            "adblock" -> {
                val autoSkip by AppSettings.autoSkipAds.collectAsState()
                val sbEnabled by AppSettings.sbEnabled.collectAsState()
                val sbCats by AppSettings.sbCategories.collectAsState()
                val antiCb by AppSettings.antiClickbaitEnabled.collectAsState()
                val antiTitles by AppSettings.antiClickbaitTitles.collectAsState()
                val antiThumbs by AppSettings.antiClickbaitThumbs.collectAsState()
                val antiApi by AppSettings.antiClickbaitDeArrowApi.collectAsState()
                SettingsSubPageScaffold(
                    title = "Антиреклама и лента",
                    onBack = { page = "main" }
                ) {

                item {
                    CleanSectionHeader("SponsorBlock и реклама")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Автопропуск рекламы",
                            subtitle = "Перематывает встроенную рекламу и спонсорские вставки",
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
                    }
                }

                item {
                    CleanSectionHeader("Анти-кликбейт (DeArrow)")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Убирать кликбейт в ленте",
                            subtitle = "Очищает кричащие заголовки и заменяет обложки на кадр из видео",
                            checked = antiCb,
                            onCheckedChange = { AppSettings.setAntiClickbaitEnabled(it) }
                        )
                        AnimatedVisibility(visible = antiCb, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column {
                                CleanDivider()
                                CleanSwitchRow("Очищать заголовки", "Убирает CAPS LOCK и лишние символы", antiTitles) { AppSettings.setAntiClickbaitTitles(it) }
                                CleanDivider()
                                CleanSwitchRow("Кадр вместо обложки", "Показывает реальный момент из ролика", antiThumbs) { AppSettings.setAntiClickbaitThumbs(it) }
                                CleanDivider()
                                CleanSwitchRow("База DeArrow", "Подгружает проверенные названия сообщества", antiApi) { AppSettings.setAntiClickbaitDeArrowApi(it) }
                            }
                        }
                    }
                }
                }
            }

            else -> {
                val targetFps by AppSettings.targetFps.collectAsState()
                val availFps by DisplayRefreshManager.availableTargets.collectAsState()
                val tabTrans by AppSettings.tabTransitionsEnabled.collectAsState()
                val startAnim by AppSettings.startupAnimationEnabled.collectAsState()
                val haptic by AppSettings.hapticProfile.collectAsState()
                SettingsSubPageScaffold(
                    title = "Скорость и оптимизация",
                    onBack = { page = "main" }
                ) {

                item {
                    CleanSectionHeader("Производительность")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Лёгкий режим (для старых телефонов)",
                            subtitle = "Убирает тяжёлые эффекты, живой захват Ambilight и снижает расход RAM",
                            checked = liteMode,
                            onCheckedChange = { AppSettings.applyPerformancePreset(it) }
                        )
                        CleanDivider()
                        CleanNavRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Мастер быстрой настройки",
                            subtitle = "Выбрать версию (Обычная / Lite) и стиль заново",
                            onClick = { AppSettings.setOnboardingCompleted(false) }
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
                    }
                }

                item {
                    CleanSectionHeader("Анимации и отклик")
                    CleanGroupedCard {
                        CleanSwitchRow(
                            title = "Плавные переходы вкладок",
                            subtitle = "Анимация сдвига при переключении экранов",
                            checked = tabTrans,
                            onCheckedChange = { AppSettings.setTabTransitionsEnabled(it) }
                        )
                        CleanDivider()
                        CleanSwitchRow(
                            title = "Анимация при запуске",
                            subtitle = "Плавное появление элементов при открытии клиента",
                            checked = startAnim,
                            onCheckedChange = { AppSettings.setStartupAnimationEnabled(it) }
                        )
                        CleanDivider()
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
                    CleanSectionHeader("Кэш и сеть")
                    CleanGroupedCard {
                        CleanActionRow(
                            title = "Кэш обложек",
                            subtitle = String.format(Locale.US, "Занято %.1f МБ на диске", cacheMb),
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
                            subtitle = "Ускоряет переподключение при смене сети",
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
                        CleanDivider()
                        CleanActionRow(
                            title = "Диагностика соединения",
                            subtitle = "Проверка задержки до серверов YouTube",
                            actionLabel = if (diagRunning) "..." else "Тест",
                            onAction = {
                                if (!diagRunning) {
                                    diagRunning = true
                                    scope.launch {
                                        diagLines = NetworkClient.runDiagnostics()
                                        diagRunning = false
                                    }
                                }
                            }
                        )
                        if (diagLines.isNotEmpty()) {
                            CleanDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(14.dp)) {
                                diagLines.forEach { line ->
                                    Text(
                                        text = line,
                                        color = if (line.contains("ОШИБКА")) NothingColors.Red else Color(0xFF30D158),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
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
    val pipOn by AppSettings.pipEnabled.collectAsState()
    val sbOn by AppSettings.sbEnabled.collectAsState()
    val sbCats by AppSettings.sbCategories.collectAsState()
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()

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
            CleanSectionHeader("Оформление")
            CleanGroupedCard {
                CleanNavRow(
                    icon = Icons.Rounded.Palette,
                    title = "Цвета, тема и обои",
                    subtitle = "$themeText • ${AppSettings.accentColorLabel(accentId)}",
                    swatchColor = liveAccent,
                    onClick = { onOpenPage("appearance") }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Подсветка и интерфейс",
                    subtitle = "Ambilight, мини-плеер, навигация",
                    onClick = { onOpenPage("layout") }
                )
            }
        }

        item {
            CleanSectionHeader("Видео и плеер")
            CleanGroupedCard {
                CleanNavRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Качество и звук",
                    value = "${AppSettings.qualityHeightLabel(wifiQ)} / ${AppSettings.qualityHeightLabel(mobileQ)}",
                    onClick = { onOpenPage("video") }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Управление и окна",
                    value = if (pipOn) "PiP вкл" else "Обычный",
                    onClick = { onOpenPage("player") }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.Block,
                    title = "Антиреклама и лента",
                    value = if (sbOn) "${sbCats.size} катег." else "Выкл",
                    onClick = { onOpenPage("adblock") }
                )
            }
        }

        item {
            CleanSectionHeader("Скорость и сеть")
            CleanGroupedCard {
                CleanNavRow(
                    icon = Icons.Rounded.Speed,
                    title = "Скорость и оптимизация",
                    value = if (liteMode) "Lite" else AppSettings.fpsLabel(targetFps),
                    onClick = { onOpenPage("speed") }
                )
                CleanDivider()
                CleanNavRow(
                    icon = Icons.Rounded.Public,
                    title = "Сеть и обход DPI",
                    value = if (vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiMode),
                    onClick = onOpenDpiDialog
                )
            }
        }

        item {
            CleanSectionHeader("Аккаунт и система")
            CleanGroupedCard {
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
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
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
