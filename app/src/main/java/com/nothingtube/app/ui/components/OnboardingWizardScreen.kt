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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.ContentFilterManager
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.UiStyleManager
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.ui.theme.NothingColors
import kotlin.math.roundToInt

@Composable
fun OnboardingWizardScreen(
    isLoggedIn: Boolean = YouTubeAuthManager.isLoggedIn(),
    onOpenLogin: (() -> Unit)? = null,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(if (isLoggedIn) 1 else 0) }
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && step == 0) step = 1
    }

    val uiPreset by UiStyleManager.uiPreset.collectAsState()
    val customFeed by UiStyleManager.customFeedStyle.collectAsState()
    val customNav by UiStyleManager.customNavStyle.collectAsState()
    val customDots by UiStyleManager.customDotGrid.collectAsState()
    val customGlow by UiStyleManager.customTopGlow.collectAsState()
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

    val themeMode by AppSettings.themeMode.collectAsState()
    val accentId by AppSettings.accentColor.collectAsState()
    val customArgb by AppSettings.customAccentArgb.collectAsState()
    val customTextOn by AppSettings.customTextColorEnabled.collectAsState()
    val customTextArgb by AppSettings.customTextArgb.collectAsState()
    val liveAccent = rememberLiquidGlassAccentColor()
    val compactCards by AppSettings.compactFeedCards.collectAsState()
    val activeAccount by YouTubeAuthManager.activeAccount.collectAsState()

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
    val totalSteps = if (uiPreset == "custom") 3 else 2

    fun finishSetup() {
        AppSettings.setDpiBypassMode("native_byedpi")
        AppSettings.setAutoSkipAds(true)
        AppSettings.setSbEnabled(true)
        AppSettings.setAutoYtRuDub(true)
        AppSettings.setBackgroundPlaybackEnabled(true)
        AppSettings.setScreenOffPlaybackEnabled(true)
        AppSettings.setPipEnabled(true)
        AppSettings.setMiniPlayerEnabled(true)
        ContentFilterManager.setEnabled(true)
        AppSettings.setOnboardingCompleted(true)
        NothingHaptics.confirm()
        onFinish()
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
                Text("NothingTube", color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
                text = "Шаг ${step + 1} из $totalSteps",
                color = NothingColors.TextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (i in 0 until totalSteps) {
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
                (slideInHorizontally(tween(220, easing = glide)) { dir * it / 4 } + fadeIn(tween(160)))
                    .togetherWith(slideOutHorizontally(tween(170, easing = glide)) { -dir * it / 6 } + fadeOut(tween(120)))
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
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(readableAccent.copy(alpha = 0.16f))
                                .border(1.dp, readableAccent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = readableAccent, modifier = Modifier.size(32.dp))
                        }
                        Text(
                            text = "Вход в аккаунт Google",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            lineHeight = 29.sp
                        )
                        Text(
                            text = "Для работы NothingTube и персональных рекомендаций YouTube необходимо войти в аккаунт Google. Позже в настройках можно добавить сразу несколько аккаунтов.",
                            color = NothingColors.TextSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF30D158), modifier = Modifier.size(18.dp))
                                    Text("Безопасный прямой вход", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                Text(
                                    text = "Авторизация идёт напрямую на официальной странице Google. Ваши данные хранятся только на этом телефоне.",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "Выбери интерфейс клиента",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            lineHeight = 28.sp
                        )
                        Text(
                            text = if (activeAccount != null) "Аккаунт ${activeAccount!!.name} подключён. Какой стиль интерфейса поставить?" else "Аккаунт подключён. Переключить стиль можно в любой момент в «Настройках мода».",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 18.5.sp
                        )

                        ModeChoiceCard(
                            icon = Icons.Rounded.PlayArrow,
                            title = "YouTube",
                            badge = "ОРИГИНАЛЬНЫЙ ВИД 1-В-1",
                            desc = "Чистый интерфейс официального YouTube (лента, плеер, профиль, настройки) + сверху «Настройки мода» с DPI и SponsorBlock.",
                            selected = uiPreset == "youtube",
                            accent = Color(0xFFFF0033),
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                UiStyleManager.setUiPreset("youtube")
                            }
                        )

                        ModeChoiceCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "NothingTube",
                            badge = "ФИРМЕННЫЙ СТИЛЬ",
                            desc = "Стеклянные панели, сетка точек, обои из галереи, живой Ambilight, выбор цвета акцента и текста.",
                            selected = uiPreset == "nothing",
                            accent = readableAccent,
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                UiStyleManager.setUiPreset("nothing")
                            }
                        )

                        ModeChoiceCard(
                            icon = Icons.Rounded.Tune,
                            title = "Свой",
                            badge = "ПОЛНЫЙ КОНСТРУКТОР",
                            desc = "Настрой буквально всё сам: скругления, прозрачность карточек, размер шрифтов и аватаров, скрытие любых блоков и цвета.",
                            selected = uiPreset == "custom",
                            accent = Color(0xFF3EA6FF),
                            cardBg = cardBg,
                            onClick = {
                                NothingHaptics.confirm()
                                UiStyleManager.setUiPreset("custom")
                            }
                        )
                    }

                    else -> {
                        Text(
                            text = "Конструктор режима «Свой»",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Меняй параметры и сразу смотри результат на карточке ниже.",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp
                        )

                        NothingWatchedVideoCard(
                            title = "Пример карточки в твоём стиле NothingTube",
                            channel = "Мой канал",
                            meta = "125 тыс. просм. • 2 ч. назад",
                            duration = "14:28",
                            thumbnailUrl = null,
                            avatarUrl = null,
                            isLive = false,
                            watchProgress = 0.45f,
                            onClick = {}
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Тема и разметка", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                SmoothSegmentedControl(options = listOf("system" to "Авто", "dark" to "Тёмная", "light" to "Светлая"), selectedId = themeMode, onSelect = { AppSettings.setThemeMode(it) })
                                SmoothSegmentedControl(options = listOf("cards" to "Плитки", "youtube" to "Во всю ширину"), selectedId = customFeed, onSelect = { UiStyleManager.setCustomFeedStyle(it) })
                                SmoothSegmentedControl(options = listOf("liquid" to "Стекло", "dock" to "Док", "compact" to "Компакт", "youtube" to "YouTube"), selectedId = customNav, onSelect = { UiStyleManager.setCustomNavStyle(it) })

                                OnbSliderRow("Скругление карточек", "${cardRadius}dp", cardRadius.toFloat(), 0f..28f, readableAccent) { UiStyleManager.setCustomCardRadius(it.roundToInt()) }
                                OnbSliderRow("Скругление обложки", "${thumbRadius}dp", thumbRadius.toFloat(), 0f..24f, readableAccent) { UiStyleManager.setCustomThumbRadius(it.roundToInt()) }
                                OnbSliderRow("Прозрачность карточек", "${(cardAlpha * 100f).roundToInt()}%", cardAlpha, 0.25f..1.0f, readableAccent) { UiStyleManager.setCustomCardAlpha(it) }
                                OnbSliderRow("Размер шрифта", "${(fontScale * 100f).roundToInt()}%", fontScale, 0.80f..1.30f, readableAccent) { UiStyleManager.setCustomFontScale(it) }
                                OnbSliderRow("Размер аватара", "${avatarSize}dp", avatarSize.toFloat(), 24f..48f, readableAccent) { UiStyleManager.setCustomAvatarSize(it.roundToInt()) }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Элементы и эффекты", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                OnbToggleRow("Компактные карточки", "Миниатюра слева, текст справа", compactCards) { AppSettings.setCompactFeedCards(it) }
                                OnbToggleRow("Аватар канала", "Показывать кружок автора под видео", showAvatar) { UiStyleManager.setCustomShowAvatar(it) }
                                OnbToggleRow("Длительность видео", "Плашка времени на обложке", showDuration) { UiStyleManager.setCustomShowDuration(it) }
                                OnbToggleRow("Просмотры и дата", "Подпись канала под заголовком", showMeta) { UiStyleManager.setCustomShowMeta(it) }
                                OnbToggleRow("Полоса просмотра", "Красная шкала просмотренного", showProgress) { UiStyleManager.setCustomShowProgress(it) }
                                OnbToggleRow("Кнопка меню (⋮)", "Быстрое меню на карточках", showMenu) { UiStyleManager.setCustomShowMenuBtn(it) }
                                OnbToggleRow("Точечная сетка", "Фирменная сетка на фоне", customDots) { UiStyleManager.setCustomDotGrid(it) }
                                OnbToggleRow("Верхнее свечение", "Мягкий градиент сверху", customGlow) { UiStyleManager.setCustomTopGlow(it) }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(0.8.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                Text("Цвет акцента (поддерживает #000000)", color = NothingColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                FullColorPalettePicker(
                                    selectedAccentId = accentId,
                                    currentArgb = activeArgb,
                                    liveColor = liveAccent,
                                    onPickCustomArgb = { AppSettings.setCustomAccentArgb(it) },
                                    onSelectPreset = { AppSettings.setAccentColor(it) }
                                )
                                OnbToggleRow("Свой цвет текста", "Красить шрифт по всему клиенту", customTextOn) { AppSettings.setCustomTextColorEnabled(it) }
                                if (customTextOn) {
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
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (step) {
            0 -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(liveAccent)
                        .bounceClickable(scaleDown = 0.96f) {
                            NothingHaptics.confirm()
                            if (isLoggedIn) step = 1 else onOpenLogin?.invoke()
                        }
                        .padding(vertical = 15.dp)
                ) {
                    Text(
                        text = if (isLoggedIn) "Продолжить" else "Войти в аккаунт Google",
                        color = onAccentText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
            1 -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(liveAccent)
                        .bounceClickable(scaleDown = 0.96f) {
                            if (uiPreset == "custom") {
                                NothingHaptics.tick()
                                step = 2
                            } else {
                                finishSetup()
                            }
                        }
                        .padding(vertical = 15.dp)
                ) {
                    Text(
                        text = if (uiPreset == "custom") "Настроить режим «Свой» →" else "Начать просмотр",
                        color = onAccentText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.42f)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(0.8.dp, NothingColors.Border, CircleShape)
                            .bounceClickable(scaleDown = 0.96f) { step = 1 }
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
                            .bounceClickable(scaleDown = 0.96f) { finishSetup() }
                            .padding(vertical = 14.dp)
                    ) {
                        Text("Готово, поехали!", color = onAccentText, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnbSliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(title, color = NothingColors.TextSecondary, fontSize = 12.sp)
            Text(valueText, color = NothingColors.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = NothingColors.Border
            )
        )
    }
}

@Composable
private fun ModeChoiceCard(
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
        Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(38.dp).clip(CircleShape).background(if (selected) accent else NothingColors.SurfaceElevated)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (selected) onBadgeFg else NothingColors.White, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(title, color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(badge, color = if (selected) accent else NothingColors.TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp)
                    }
                }
                if (selected) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(22.dp).clip(CircleShape).background(accent)) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = onBadgeFg, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(desc, color = NothingColors.TextSecondary, fontSize = 12.5.sp, lineHeight = 17.sp)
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
