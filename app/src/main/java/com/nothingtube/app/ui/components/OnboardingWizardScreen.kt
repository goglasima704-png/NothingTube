package com.nothingtube.app.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.ContentFilterManager
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun OnboardingWizardScreen(
    onOpenLogin: (() -> Unit)? = null,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf("auto") }

    val themeMode by AppSettings.themeMode.collectAsState()
    val accentId by AppSettings.accentColor.collectAsState()
    val customArgb by AppSettings.customAccentArgb.collectAsState()
    val liveAccent = rememberLiquidGlassAccentColor()
    val miniEnabled by AppSettings.miniPlayerEnabled.collectAsState()
    val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
    val navStyle by AppSettings.navBarStyle.collectAsState()
    val compactCards by AppSettings.compactFeedCards.collectAsState()
    val ambEnabled by AppSettings.ambilightEnabled.collectAsState()
    val ambLive by AppSettings.ambilightLiveMode.collectAsState()
    val newYearMode by AppSettings.newYearModeEnabled.collectAsState()
    val snowOverContent by AppSettings.snowOverContent.collectAsState()
    val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
    val nightAudio by AppSettings.nightAudioEnabled.collectAsState()
    val autoSkipAds by AppSettings.autoSkipAds.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val livePreviewOn by AppSettings.feedLivePreviewEnabled.collectAsState()
    val autoDlFavOn by AppSettings.autoDownloadFavChannels.collectAsState()
    val dpiMode by AppSettings.dpiBypassMode.collectAsState()
    val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
    val screenOffPlay by AppSettings.screenOffPlaybackEnabled.collectAsState()
    val pipEnabled by AppSettings.pipEnabled.collectAsState()
    val swipeGestures by AppSettings.swipeGesturesEnabled.collectAsState()
    val askLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val availFps by DisplayRefreshManager.availableTargets.collectAsState()
    val maxHz by DisplayRefreshManager.maxSupportedHz.collectAsState()
    val spoilerOn by ContentFilterManager.enabled.collectAsState()

    val activeArgb = if (accentId == "custom") customArgb else AppSettings.accentColorArgb(accentId)
    val isLight = NothingColors.isLightTheme
    val cardBg = if (isLight) NothingColors.Surface else Color(0xEB121218)
    val readableAccent = remember(liveAccent, isLight) {
        val lum = liveAccent.luminance()
        when {
            !isLight && lum < 0.22f -> lerp(liveAccent, Color.White, 0.62f)
            isLight && lum > 0.78f -> lerp(liveAccent, Color(0xFF1A1A22), 0.55f)
            else -> liveAccent
        }
    }
    val onAccentText = if (liveAccent.luminance() > 0.62f) Color.Black else Color.White

    fun applyBundlePreset(id: String) {
        selectedPreset = id
        when (id) {
            "max" -> {
                AppSettings.applyPerformancePreset(lite = false)
                AppSettings.setWifiQualityHeight(2160)
                AppSettings.setMobileQualityHeight(1080)
                AppSettings.setDpiBypassMode("native_byedpi")
                AppSettings.setAutoSkipAds(true)
                AppSettings.setSbEnabled(true)
                AppSettings.setAutoYtRuDub(true)
                AppSettings.setBackgroundPlaybackEnabled(true)
                AppSettings.setScreenOffPlaybackEnabled(true)
                AppSettings.setPipEnabled(true)
                AppSettings.setMiniPlayerEnabled(true)
                AppSettings.setSwipeGesturesEnabled(true)
                AppSettings.setFeedLivePreviewEnabled(true)
                AppSettings.setAutoDownloadFavChannels(true)
                AppSettings.setAmbilightEnabled(true)
                AppSettings.setAmbilightLiveMode(true)
                AppSettings.setNewYearModeEnabled(true)
                AppSettings.setSnowOverContent(false)
                AppSettings.setTargetFps(maxHz.coerceAtLeast(60))
                ContentFilterManager.setEnabled(true)
            }
            "lite" -> {
                AppSettings.applyPerformancePreset(lite = true)
                AppSettings.setWifiQualityHeight(720)
                AppSettings.setMobileQualityHeight(480)
                AppSettings.setDpiBypassMode("native_byedpi")
                AppSettings.setAutoSkipAds(true)
                AppSettings.setSbEnabled(true)
                AppSettings.setAutoYtRuDub(true)
                AppSettings.setBackgroundPlaybackEnabled(true)
                AppSettings.setScreenOffPlaybackEnabled(true)
                AppSettings.setPipEnabled(false)
                AppSettings.setMiniPlayerEnabled(true)
                AppSettings.setFeedLivePreviewEnabled(false)
                AppSettings.setAutoDownloadFavChannels(false)
                AppSettings.setAmbilightEnabled(false)
                AppSettings.setAmbilightLiveMode(false)
                AppSettings.setNewYearModeEnabled(false)
                AppSettings.setTargetFps(60)
            }
            else -> {
                AppSettings.applyPerformancePreset(lite = false)
                AppSettings.setWifiQualityHeight(0)
                AppSettings.setMobileQualityHeight(0)
                AppSettings.setDpiBypassMode("native_byedpi")
                AppSettings.setAutoSkipAds(true)
                AppSettings.setSbEnabled(true)
                AppSettings.setAutoYtRuDub(true)
                AppSettings.setBackgroundPlaybackEnabled(true)
                AppSettings.setScreenOffPlaybackEnabled(true)
                AppSettings.setPipEnabled(true)
                AppSettings.setMiniPlayerEnabled(true)
                AppSettings.setSwipeGesturesEnabled(true)
                AppSettings.setFeedLivePreviewEnabled(true)
                AppSettings.setAutoDownloadFavChannels(true)
                AppSettings.setAmbilightEnabled(true)
                AppSettings.setAmbilightLiveMode(true)
                AppSettings.setNewYearModeEnabled(true)
                AppSettings.setSnowOverContent(false)
                AppSettings.setTargetFps(0)
                ContentFilterManager.setEnabled(true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingColors.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DotMatrixPlayEmblem(modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "NothingTube",
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Text(
                text = "Пропустить",
                color = NothingColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        NothingHaptics.tick()
                        AppSettings.setOnboardingCompleted(true)
                        onFinish()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (i in 0..3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(if (i <= step) readableAccent else NothingColors.Border)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val glide = CubicBezierEasing(0.2f, 1f, 0.3f, 1f)
                val dir = if (targetState >= initialState) 1 else -1
                (slideInHorizontally(tween(240, easing = glide)) { dir * it / 4 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = glide)) { -dir * it / 6 } + fadeOut(tween(130)))
            },
            label = "onbStep",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { curStep ->
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            ) {
                when (curStep) {
                    0 -> {
                        Text(
                            text = "Настрой клиент за 5 секунд",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            lineHeight = 28.sp
                        )
                        Text(
                            text = "Выбери готовый профиль — он сам выставит качество, обход DPI, фон и рекламу. Или пройди быстрые шаги вручную.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )

                        PerfPresetCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Авто (рекомендуем)",
                            badge = "ВСЁ ГОТОВО ИЗ КОРОБКИ",
                            desc = "Авто-качество под сеть, Автопилот DPI без VPN, SponsorBlock, фоновый звук, живое превью и Ambilight.",
                            selected = selectedPreset == "auto",
                            accent = readableAccent,
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                applyBundlePreset("auto")
                            }
                        )

                        PerfPresetCard(
                            icon = Icons.Rounded.Speed,
                            title = "Максимум (4K и все фичи)",
                            badge = "ДЛЯ ФЛАГМАНОВ • ${maxHz} ГЦ",
                            desc = "4K по Wi-Fi, 1080p по 4G, живой Ambilight, макс. частота экрана, фоновый режим, PiP и автозагрузка новинок.",
                            selected = selectedPreset == "max",
                            accent = readableAccent,
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                applyBundlePreset("max")
                            }
                        )

                        PerfPresetCard(
                            icon = Icons.Rounded.Bolt,
                            title = "Эконом / Lite",
                            badge = "ДЛЯ СЛАБЫХ ТЕЛЕФОНОВ И ТРАФИКА",
                            desc = "720p/480p, 60 Гц, минимум RAM и батареи, без тяжёлых эффектов и превью, но с DPI и фоновым звуком.",
                            selected = selectedPreset == "lite",
                            accent = readableAccent,
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                applyBundlePreset("lite")
                            }
                        )
                    }

                    1 -> {
                        Text(
                            text = "Оформление и интерфейс",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Цвет, тема, стиль панелей и визуальные эффекты.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Цвет акцента", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                FullColorPalettePicker(
                                    selectedAccentId = accentId,
                                    currentArgb = activeArgb,
                                    liveColor = liveAccent,
                                    onPickCustomArgb = { AppSettings.setCustomAccentArgb(it) },
                                    onSelectPreset = { AppSettings.setAccentColor(it) }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Тема", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                SmoothSegmentedControl(
                                    options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"),
                                    selectedId = themeMode,
                                    onSelect = { AppSettings.setThemeMode(it) }
                                )
                                Text("Нижняя панель", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                SmoothSegmentedControl(
                                    options = listOf("liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт"),
                                    selectedId = navStyle,
                                    onSelect = { AppSettings.setNavBarStyle(it) }
                                )
                                Text("Мини-плеер", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                SmoothSegmentedControl(
                                    options = listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно"),
                                    selectedId = miniStyle,
                                    onSelect = { AppSettings.setMiniPlayerStyle(it) }
                                )
                                OnbToggleRow(
                                    title = "Компактные карточки ленты",
                                    subtitle = "Больше видео помещается на экране",
                                    checked = compactCards,
                                    onCheckedChange = { AppSettings.setCompactFeedCards(it) }
                                )
                                OnbToggleRow(
                                    title = "Подсветка Ambilight",
                                    subtitle = "Мягкое свечение вокруг видео",
                                    checked = ambEnabled,
                                    onCheckedChange = { AppSettings.setAmbilightEnabled(it) }
                                )
                                if (ambEnabled) {
                                    OnbToggleRow(
                                        title = "Живое переливание по кадрам",
                                        subtitle = "Выключи для экономии батареи",
                                        checked = ambLive,
                                        onCheckedChange = { AppSettings.setAmbilightLiveMode(it) }
                                    )
                                }
                                OnbToggleRow(
                                    title = "Новогодний снег и шапочка",
                                    subtitle = "Снегопад, сугробы и шапка на логотипе",
                                    checked = newYearMode,
                                    onCheckedChange = { AppSettings.setNewYearModeEnabled(it) }
                                )
                                if (newYearMode) {
                                    OnbToggleRow(
                                        title = "Не перекрывать видео и обложки",
                                        subtitle = "Снег и сугробы остаются строго на фоне",
                                        checked = !snowOverContent,
                                        onCheckedChange = { AppSettings.setSnowOverContent(!it) }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = "Видео, звук и лента",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Качество потока, озвучка, реклама и умные фичи ленты.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Качество по Wi-Fi", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = wifiQ == h, onClick = { AppSettings.setWifiQualityHeight(h) })
                                    }
                                }
                                Text("Качество по 4G / 5G", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p")) { (h, lbl) ->
                                        NothingPillTag(text = lbl, accent = mobileQ == h, onClick = { AppSettings.setMobileQualityHeight(h) })
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                OnbToggleRow(
                                    title = "Автопропуск рекламы и SponsorBlock",
                                    subtitle = "Пропускает рекламу и спонсорские интеграции",
                                    checked = autoSkipAds && sbEnabled,
                                    onCheckedChange = {
                                        AppSettings.setAutoSkipAds(it)
                                        AppSettings.setSbEnabled(it)
                                    }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Русская озвучка YouTube",
                                    subtitle = "Автоматически включает официальный русский дубляж",
                                    checked = autoYtRu,
                                    onCheckedChange = { AppSettings.setAutoYtRuDub(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Ночной режим звука",
                                    subtitle = "Выравнивает тихую речь и приглушает резкие крики",
                                    checked = nightAudio,
                                    onCheckedChange = { AppSettings.setNightAudioEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Живое превью в ленте",
                                    subtitle = "Тихий запуск видео внутри обложки при остановке скролла",
                                    checked = livePreviewOn,
                                    onCheckedChange = { AppSettings.setFeedLivePreviewEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Автозагрузка любимых каналов (Wi-Fi)",
                                    subtitle = "Тихо сохраняет новинки выбранных каналов в офлайн",
                                    checked = autoDlFavOn,
                                    onCheckedChange = { AppSettings.setAutoDownloadFavChannels(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Анти-спойлер для ленты",
                                    subtitle = "Фильтрация по стоп-словам и скрытым каналам",
                                    checked = spoilerOn,
                                    onCheckedChange = { ContentFilterManager.setEnabled(it) }
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Сеть, фон и управление",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Последний шаг — после этого всё работает на автомате.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                OnbToggleRow(
                                    title = "Автопилот DPI без VPN",
                                    subtitle = "Сам подбирает обход для Wi-Fi и 4G/5G и ставится на паузу при VPN",
                                    checked = dpiMode != "off",
                                    onCheckedChange = { AppSettings.setDpiBypassMode(if (it) "native_byedpi" else "off") }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Фоновое воспроизведение",
                                    subtitle = "Звук продолжает играть при сворачивании клиента",
                                    checked = bgPlay,
                                    onCheckedChange = { AppSettings.setBackgroundPlaybackEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Играть с выключенным экраном",
                                    subtitle = "Не ставить на паузу при блокировке телефона",
                                    checked = screenOffPlay,
                                    onCheckedChange = { AppSettings.setScreenOffPlaybackEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Картинка в картинке (PiP)",
                                    subtitle = "Маленькое окно поверх других приложений",
                                    checked = pipEnabled,
                                    onCheckedChange = { AppSettings.setPipEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Мини-плеер внутри приложения",
                                    subtitle = "Сворачивает видео вниз при поиске других роликов",
                                    checked = miniEnabled,
                                    onCheckedChange = { AppSettings.setMiniPlayerEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Свайпы яркости и громкости",
                                    subtitle = "В горизонтальном полном экране",
                                    checked = swipeGestures,
                                    onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Спрашивать при открытии ссылок",
                                    subtitle = "Выбор между NothingTube и обычным YouTube",
                                    checked = askLinks,
                                    onCheckedChange = { AppSettings.setAskBeforeOpeningLinks(it) }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Частота кадров экрана", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(availFps) { hz ->
                                        NothingPillTag(text = AppSettings.fpsLabel(hz), accent = targetFps == hz, onClick = { AppSettings.setTargetFps(hz) })
                                    }
                                }
                            }
                        }

                        if (onOpenLogin != null && !YouTubeAuthManager.isLoggedIn()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(0.9.dp, readableAccent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                    .bounceClickable(scaleDown = 0.98f) {
                                        NothingHaptics.confirm()
                                        onOpenLogin()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = readableAccent, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Войти в аккаунт Google", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                        Text("Подтянет твои подписки и рекомендации (по желанию)", color = NothingColors.TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Text("Войти", color = readableAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (step == 0) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(liveAccent)
                        .bounceClickable(scaleDown = 0.96f) {
                            NothingHaptics.confirm()
                            applyBundlePreset(selectedPreset)
                            AppSettings.setOnboardingCompleted(true)
                            onFinish()
                        }
                        .padding(vertical = 14.dp)
                ) {
                    Text(
                        text = "Применить и начать",
                        color = onAccentText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(0.8.dp, NothingColors.Border, CircleShape)
                        .bounceClickable(scaleDown = 0.96f) {
                            applyBundlePreset(selectedPreset)
                            step = 1
                        }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "Настроить детали по шагам →",
                        color = NothingColors.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.42f)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(0.8.dp, NothingColors.Border, CircleShape)
                        .bounceClickable(scaleDown = 0.96f) { step -= 1 }
                        .padding(vertical = 14.dp)
                ) {
                    Text("Назад", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(liveAccent)
                        .bounceClickable(scaleDown = 0.96f) {
                            if (step < 3) {
                                step += 1
                            } else {
                                NothingHaptics.confirm()
                                AppSettings.setOnboardingCompleted(true)
                                onFinish()
                            }
                        }
                        .padding(vertical = 14.dp)
                ) {
                    Text(
                        text = if (step < 3) "Далее" else "Готово, поехали!",
                        color = onAccentText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PerfPresetCard(
    icon: ImageVector,
    title: String,
    badge: String,
    desc: String,
    selected: Boolean,
    accent: Color,
    cardBg: Color,
    onClick: () -> Unit
) {
    val onBadgeFg = if (accent.luminance() > 0.62f) Color.Black else Color.White
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else cardBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.85.dp,
            brush = if (selected) Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.45f))) else Brush.verticalGradient(listOf(NothingColors.Border, NothingColors.Border))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .bounceClickable(scaleDown = 0.975f, onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else NothingColors.SurfaceElevated)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (selected) onBadgeFg else NothingColors.White, modifier = Modifier.size(19.dp))
                    }
                    Column {
                        Text(title, color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(badge, color = if (selected) accent else NothingColors.TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp)
                    }
                }
                if (selected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(22.dp).clip(CircleShape).background(accent)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = onBadgeFg, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(desc, color = NothingColors.TextSecondary, fontSize = 12.sp, lineHeight = 16.5.sp)
        }
    }
}

@Composable
private fun OnbToggleRow(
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
            .padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
            Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.sp, lineHeight = 14.5.sp)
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
