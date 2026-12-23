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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun OnboardingWizardScreen(onFinish: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val themeMode by AppSettings.themeMode.collectAsState()
    val accentId by AppSettings.accentColor.collectAsState()
    val customArgb by AppSettings.customAccentArgb.collectAsState()
    val liveAccent = rememberLiquidGlassAccentColor()
    val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
    val navStyle by AppSettings.navBarStyle.collectAsState()
    val ambEnabled by AppSettings.ambilightEnabled.collectAsState()
    val mascotEnabled by AppSettings.mascotEnabled.collectAsState()
    val mascotType by AppSettings.mascotType.collectAsState()
    val newYearMode by AppSettings.newYearModeEnabled.collectAsState()
    val autoYtRu by AppSettings.autoYtRuDub.collectAsState()
    val autoSkipAds by AppSettings.autoSkipAds.collectAsState()
    val bgPlay by AppSettings.backgroundPlaybackEnabled.collectAsState()
    val wifiQ by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQ by AppSettings.mobileQualityHeight.collectAsState()

    val activeArgb = if (accentId == "custom") customArgb else AppSettings.accentColorArgb(accentId)
    val isLight = NothingColors.isLightTheme
    val cardBg = if (isLight) NothingColors.Surface else Color(0xEB121218)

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
                    text = "NothingTube 2.0",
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
            for (i in 0..2) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(if (i <= step) liveAccent else NothingColors.Border)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            ) {
                when (curStep) {
                    0 -> {
                        Text(
                            text = "Выбери версию клиента",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            lineHeight = 29.sp
                        )
                        Text(
                            text = "Подбери режим производительности под свой смартфон и выбери питомца-маскота.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )

                        PerfPresetCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Обычная версия",
                            badge = "ДЛЯ МОЩНЫХ ТЕЛЕФОНОВ",
                            desc = "Стеклянный интерфейс, живой Ambilight, плавные анимации и 120 Гц.",
                            selected = !liteMode,
                            accent = liveAccent,
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                AppSettings.applyPerformancePreset(lite = false)
                            }
                        )

                        PerfPresetCard(
                            icon = Icons.Rounded.Bolt,
                            title = "Облегчённая (Lite)",
                            badge = "ДЛЯ СЛАБЫХ И СТАРЫХ",
                            desc = "Минимум нагрузки на процессор и память, быстрый запуск, 60 Гц без тяжёлых эффектов.",
                            selected = liteMode,
                            accent = liveAccent,
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                AppSettings.applyPerformancePreset(lite = true)
                            }
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Пиксельный маскот (можно перетащить к краю экрана)", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        val offSel = !mascotEnabled
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(74.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (offSel) liveAccent.copy(alpha = 0.18f) else NothingColors.SurfaceElevated)
                                                .border(if (offSel) 1.4.dp else 0.8.dp, if (offSel) liveAccent else NothingColors.Border, RoundedCornerShape(14.dp))
                                                .bounceClickable(scaleDown = 0.94f) { AppSettings.setMascotEnabled(false) }
                                                .padding(vertical = 10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Block, contentDescription = null, tint = NothingColors.TextSecondary, modifier = Modifier.size(34.dp))
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Убрать", color = NothingColors.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    items(listOf("manul", "dino", "cat", "dog")) { id ->
                                        val sel = mascotEnabled && mascotType == id
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(74.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (sel) liveAccent.copy(alpha = 0.18f) else NothingColors.SurfaceElevated)
                                                .border(if (sel) 1.4.dp else 0.8.dp, if (sel) liveAccent else NothingColors.Border, RoundedCornerShape(14.dp))
                                                .bounceClickable(scaleDown = 0.94f) {
                                                    AppSettings.setMascotEnabled(true)
                                                    AppSettings.setMascotType(id)
                                                }
                                                .padding(vertical = 10.dp)
                                        ) {
                                            PixelMascotSprite(type = id, modifier = Modifier.size(34.dp))
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(mascotTitle(id), color = NothingColors.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "Оформление под себя",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Text(
                            text = "Выбери любой цвет акцента из палитры, тему и новогодние эффекты.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.5.sp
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
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(14.dp)) {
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
                                    title = "Новогодний снег и шапочка",
                                    subtitle = "Падающий снег на фоне и праздничная шапка на логотипе",
                                    checked = newYearMode,
                                    onCheckedChange = { AppSettings.setNewYearModeEnabled(it) }
                                )
                                OnbToggleRow(
                                    title = "Подсветка Ambilight",
                                    subtitle = "Мягкое свечение вокруг видео",
                                    checked = ambEnabled,
                                    onCheckedChange = { AppSettings.setAmbilightEnabled(it) }
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Видео и звук",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Text(
                            text = "Последний штрих перед началом просмотра.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.5.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                OnbToggleRow(
                                    title = "Русская озвучка YouTube",
                                    subtitle = "Автоматически включает официальный русский дубляж",
                                    checked = autoYtRu,
                                    onCheckedChange = { AppSettings.setAutoYtRuDub(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Фоновое воспроизведение",
                                    subtitle = "Звук продолжает играть при выходе из приложения",
                                    checked = bgPlay,
                                    onCheckedChange = { AppSettings.setBackgroundPlaybackEnabled(it) }
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(NothingColors.Border))
                                OnbToggleRow(
                                    title = "Автопропуск рекламы",
                                    subtitle = "SponsorBlock пропускает рекламные вставки в видео",
                                    checked = autoSkipAds,
                                    onCheckedChange = { AppSettings.setAutoSkipAds(it) }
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
                                Text("Качество по Wi-Fi", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0 to "Авто", 2160 to "4K", 1080 to "1080p", 720 to "720p")) { (h, lbl) ->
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
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (step > 0) {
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
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(liveAccent)
                    .bounceClickable(scaleDown = 0.96f) {
                        if (step < 2) {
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
                    text = if (step < 2) "Далее" else "Начать просмотр",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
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
        Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else NothingColors.SurfaceElevated)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (selected) Color.White else NothingColors.White, modifier = Modifier.size(19.dp))
                    }
                    Column {
                        Text(title, color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        Text(badge, color = if (selected) accent else NothingColors.TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
                    }
                }
                if (selected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(22.dp).clip(CircleShape).background(accent)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(desc, color = NothingColors.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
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
            Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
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
