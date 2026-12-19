package com.nothingtube.app.ui.player

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Switch
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.CommentItem
import kotlin.math.roundToInt
import com.nothingtube.app.data.SubtitleOption
import com.nothingtube.app.data.YouTubeInteractionsApi
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

private val YtAccentBlue = Color(0xFF3EA6FF)
private val YtGreen = Color(0xFF30D158)

@Composable
internal fun YouTubePlayerSettingsSheet(
    isFullscreen: Boolean,
    subPage: String,
    onSubPageChange: (String) -> Unit,
    isLocalFile: Boolean,
    usingExo: Boolean,
    qualitySummary: String,
    qualityOptions: List<Pair<String, String>>,
    selectedQualityId: String,
    onSelectQuality: (String) -> Unit,
    rateSummary: String,
    selectedRate: Float,
    onSelectRate: (Float) -> Unit,
    captionsSummary: String,
    captionsEnabled: Boolean,
    exoSubtitles: List<SubtitleOption>,
    selectedExoSubtitle: SubtitleOption?,
    onToggleWebCaptions: () -> Unit,
    onSelectExoSubtitle: (SubtitleOption?) -> Unit,
    autoSkipAds: Boolean,
    onToggleAutoSkipAds: (Boolean) -> Unit,
    aiEnhanceMode: String = "off",
    aiEnhanceStrength: Float = 0.75f,
    onSelectAiMode: (String) -> Unit = {},
    onChangeAiStrength: (Float) -> Unit = {},
    onOpenGestureZones: () -> Unit = {},
    onOpenPlayerCustomizer: () -> Unit = {},
    onLockScreen: () -> Unit,
    onOpenRoadMode: () -> Unit,
    onOpenDownload: () -> Unit,
    onReloadStream: () -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = remember { listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f) }

    Box(
        contentAlignment = if (isFullscreen) Alignment.Center else Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .heightIn(max = if (isFullscreen) 330.dp else 460.dp)
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Border)
                )
                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = subPage,
                    transitionSpec = {
                        val forward = targetState != "main"
                        if (forward) {
                            (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(150)))
                        } else {
                            (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(150)))
                        }
                    },
                    label = "ytSettingsPage"
                ) { page ->
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        if (page != "main") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSubPageChange("main") }
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = "Назад",
                                    tint = NothingColors.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = when (page) {
                                        "quality" -> "Качество"
                                        "ai" -> "Улучшение качества"
                                        "network_quality" -> "Качество Wi-Fi / 4G"
                                        "sponsorblock" -> "Гибкий SponsorBlock"
                                        "dpi" -> "Обход DPI (без VPN)"
                                        "speed" -> "Скорость воспроизведения"
                                        "subtitles" -> "Субтитры"
                                        else -> "Ещё"
                                    },
                                    color = NothingColors.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        when (page) {
                            "quality" -> {
                                qualityOptions.forEach { (id, lbl) ->
                                    YtOptionRow(
                                        label = lbl,
                                        selected = id == selectedQualityId,
                                        onClick = { onSelectQuality(id) }
                                    )
                                }
                            }
                            "ai" -> {
                                val aiModes = listOf(
                                    "off" to "Стандарт (Авто)",
                                    "auto" to "Макс. HD / 2K / 4K (60 FPS)",
                                    "sharp" to "Макс. качество + Чёткий звук",
                                    "vivid" to "Макс. качество + Яркий HDR"
                                )
                                aiModes.forEach { (id, lbl) ->
                                    YtOptionRow(
                                        label = lbl,
                                        selected = aiEnhanceMode == id,
                                        onClick = { onSelectAiMode(id) }
                                    )
                                }
                                if (aiEnhanceMode == "sharp" || aiEnhanceMode == "vivid") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = if (aiEnhanceMode == "sharp") "Усиление звука" else "Уровень HDR",
                                            color = NothingColors.TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${(aiEnhanceStrength * 100f).roundToInt()}%",
                                            color = NothingColors.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = aiEnhanceStrength,
                                        onValueChange = onChangeAiStrength,
                                        valueRange = 0.2f..1.0f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = NothingColors.Red,
                                            activeTrackColor = NothingColors.Red,
                                            inactiveTrackColor = NothingColors.Border
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }
                                Text(
                                    text = "Автоматически выбирает максимальное доступное разрешение YouTube (1080p/2K/4K 60fps) и самый высокий битрейт без затемняющих фильтров.",
                                    color = NothingColors.TextMuted,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            "network_quality" -> {
                                val wifiQ = AppSettings.wifiQualityHeight.collectAsState().value
                                val mobQ = AppSettings.mobileQualityHeight.collectAsState().value
                                Text(
                                    text = "ПО WI-FI",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                listOf(0 to "Авто", 2160 to "4K (2160p)", 1440 to "2K (1440p)", 1080 to "1080p", 720 to "720p", 480 to "480p").forEach { (h, lbl) ->
                                    YtOptionRow(
                                        label = lbl,
                                        selected = wifiQ == h,
                                        onClick = { AppSettings.setWifiQualityHeight(h) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "ПО МОБИЛЬНОЙ СЕТИ (4G/LTE)",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p", 240 to "240p").forEach { (h, lbl) ->
                                    YtOptionRow(
                                        label = lbl,
                                        selected = mobQ == h,
                                        onClick = { AppSettings.setMobileQualityHeight(h) }
                                    )
                                }
                            }
                            "sponsorblock" -> {
                                val sbOn = AppSettings.sbEnabled.collectAsState().value
                                val sbCats = AppSettings.sbCategories.collectAsState().value
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Автопропуск SponsorBlock",
                                        color = NothingColors.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Switch(
                                        checked = sbOn,
                                        onCheckedChange = { AppSettings.setSbEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = NothingColors.Red
                                        )
                                    )
                                }
                                val catNames = listOf(
                                    "sponsor" to "Спонсоры и интеграции",
                                    "selfpromo" to "Самореклама",
                                    "intro" to "Интро и заставки",
                                    "outro" to "Аутро и концовка",
                                    "interaction" to "«Лайк и подписка»",
                                    "preview" to "Повторы и тизеры",
                                    "filler" to "Вода и оффтоп",
                                    "music_offtopic" to "Немузыкальные вставки"
                                )
                                catNames.forEach { (id, lbl) ->
                                    YtOptionRow(
                                        label = lbl,
                                        selected = sbOn && id in sbCats,
                                        onClick = { if (sbOn) AppSettings.toggleSbCategory(id) }
                                    )
                                }
                            }
                            "dpi" -> {
                                val curDpi = AppSettings.dpiBypassMode.collectAsState().value
                                listOf(
                                    "off" to "Выкл (обычная сеть / VPN)",
                                    "tls_split" to "Встроенный DPI • TLS Split",
                                    "tls_multi" to "Агрессивный DPI • Multi-Record",
                                    "external_byedpi" to "Мост к ByeDPI (127.0.0.1:1080)"
                                ).forEach { (id, lbl) ->
                                    YtOptionRow(
                                        label = lbl,
                                        selected = curDpi == id,
                                        onClick = { AppSettings.setDpiBypassMode(id) }
                                    )
                                }
                                Text(
                                    text = com.nothingtube.app.data.NothingDpiProxy.statusSummary(curDpi),
                                    color = NothingColors.TextMuted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            "speed" -> {
                                speeds.forEach { sp ->
                                    val lbl = if (sp == 1f) "Обычная (1x)" else "${sp}x"
                                    YtOptionRow(
                                        label = lbl,
                                        selected = selectedRate == sp,
                                        onClick = { onSelectRate(sp) }
                                    )
                                }
                            }
                            "subtitles" -> {
                                if (!usingExo) {
                                    YtOptionRow(
                                        label = "Выкл",
                                        selected = !captionsEnabled,
                                        onClick = { if (captionsEnabled) onToggleWebCaptions() else onDismiss() }
                                    )
                                    YtOptionRow(
                                        label = "Вкл (Русский)",
                                        selected = captionsEnabled,
                                        onClick = { if (!captionsEnabled) onToggleWebCaptions() else onDismiss() }
                                    )
                                } else {
                                    YtOptionRow(
                                        label = "Выкл",
                                        selected = selectedExoSubtitle == null,
                                        onClick = { onSelectExoSubtitle(null) }
                                    )
                                    if (exoSubtitles.isEmpty()) {
                                        Text(
                                            text = "Для этого видео субтитры недоступны",
                                            color = NothingColors.TextMuted,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        )
                                    } else {
                                        exoSubtitles.forEach { sub ->
                                            YtOptionRow(
                                                label = sub.label,
                                                selected = selectedExoSubtitle?.url == sub.url,
                                                onClick = { onSelectExoSubtitle(sub) }
                                            )
                                        }
                                    }
                                }
                            }
                            "more" -> {
                                if (!isLocalFile) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(YtGreen)
                                            )
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column {
                                                Text(
                                                    text = "Автопропуск рекламы",
                                                    color = NothingColors.White,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "SponsorBlock и интеграции",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = autoSkipAds,
                                            onCheckedChange = onToggleAutoSkipAds,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = NothingColors.Red,
                                                uncheckedThumbColor = NothingColors.TextSecondary,
                                                uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                uncheckedBorderColor = NothingColors.Border
                                            )
                                        )
                                    }
                                    YtMenuRow(
                                        icon = Icons.Rounded.Download,
                                        title = "Скачать видео",
                                        subtitle = "Сохранить в MP4 для офлайна",
                                        value = "",
                                        showArrow = false,
                                        onClick = onOpenDownload
                                    )
                                    YtMenuRow(
                                        icon = Icons.Rounded.Refresh,
                                        title = "Перезагрузить поток",
                                        subtitle = "Обновить качество и плеер",
                                        value = "",
                                        showArrow = false,
                                        onClick = onReloadStream
                                    )
                                }
                            }
                            else -> {
                                if (!isLocalFile && qualityOptions.isNotEmpty()) {
                                    if (AppSettings.playerShowQuality.collectAsState().value) {
                                        YtMenuRow(
                                            icon = Icons.Rounded.Tune,
                                            title = "Качество",
                                            subtitle = null,
                                            value = qualitySummary,
                                            showArrow = true,
                                            onClick = { onSubPageChange("quality") }
                                        )
                                    }
                                }
                                val showAi = AppSettings.playerShowAi.collectAsState().value
                                val showNight = AppSettings.playerShowNightAudio.collectAsState().value
                                val showSpeed = AppSettings.playerShowSpeed.collectAsState().value
                                val showSubs = AppSettings.playerShowSubtitles.collectAsState().value
                                val showLock = AppSettings.playerShowLock.collectAsState().value
                                val nightAudioOn = AppSettings.nightAudioEnabled.collectAsState().value
                                if (showAi) {
                                    YtMenuRow(
                                        icon = Icons.Rounded.AutoAwesome,
                                        title = "Улучшение качества",
                                        subtitle = if (aiEnhanceMode != "off") "Принудительный макс. битрейт и HD/4K" else null,
                                        value = AppSettings.aiModeLabel(aiEnhanceMode),
                                        showArrow = true,
                                        onClick = { onSubPageChange("ai") }
                                    )
                                }
                                if (showNight) {
                                    YtMenuRow(
                                        icon = Icons.Rounded.DarkMode,
                                        title = "Ночной режим звука",
                                        subtitle = if (nightAudioOn) "Выравнивание речи и защита от пиков" else null,
                                        value = if (nightAudioOn) "Вкл" else "Выкл",
                                        showArrow = false,
                                        onClick = { AppSettings.setNightAudioEnabled(!nightAudioOn) }
                                    )
                                }
                                if (showSpeed) {
                                    YtMenuRow(
                                        icon = Icons.Rounded.Speed,
                                        title = "Скорость воспроизведения",
                                        subtitle = null,
                                        value = rateSummary,
                                        showArrow = true,
                                        onClick = { onSubPageChange("speed") }
                                    )
                                }
                                if (!isLocalFile && showSubs) {
                                    YtMenuRow(
                                        icon = Icons.Rounded.ClosedCaption,
                                        title = "Субтитры",
                                        subtitle = null,
                                        value = captionsSummary,
                                        showArrow = true,
                                        onClick = { onSubPageChange("subtitles") }
                                    )
                                }
                                if (showLock) {
                                    YtMenuRow(
                                        icon = Icons.Rounded.Lock,
                                        title = "Блокировка экрана",
                                        subtitle = null,
                                        value = "",
                                        showArrow = false,
                                        onClick = onLockScreen
                                    )
                                }
                                YtMenuRow(
                                    icon = Icons.Rounded.Headphones,
                                    title = "В дороге",
                                    subtitle = "Фоновый звук с выкл. экраном",
                                    value = "",
                                    showArrow = false,
                                    onClick = onOpenRoadMode
                                )
                                if (!isLocalFile) {
                                    YtMenuRow(
                                        icon = Icons.Rounded.Settings,
                                        title = "Ещё",
                                        subtitle = null,
                                        value = "",
                                        showArrow = true,
                                        onClick = { onSubPageChange("more") }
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
private fun YtMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    value: String,
    showArrow: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = NothingColors.White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = NothingColors.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = NothingColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (value.isNotBlank()) {
                Text(
                    text = value,
                    color = NothingColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
            if (showArrow) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = NothingColors.TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun YtOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NothingColors.SurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            color = if (selected) NothingColors.White else NothingColors.TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 14.sp
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = NothingColors.Red,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
internal fun VideoDescriptionSheet(
    title: String,
    channelName: String,
    avatarUrl: String?,
    description: String,
    likesText: String,
    viewsText: String,
    dateText: String,
    onOpenChannel: () -> Unit,
    onSeekTimestamp: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val videoHeightDp = (config.screenWidthDp * 9f / 16f).dp
    val annotated = remember(description) { buildRichYouTubeText(description) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = videoHeightDp)
            .background(NothingColors.Black)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(NothingColors.Border)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Описание",
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = NothingColors.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(NothingColors.Border))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    text = title,
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 23.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    YtDescStatColumn(value = likesText, label = "Отметки «Нравится»", modifier = Modifier.weight(1f))
                    YtDescStatColumn(value = viewsText, label = "Просмотры", modifier = Modifier.weight(1f))
                    YtDescStatColumn(value = dateText, label = "Дата", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NothingColors.Surface,
                    border = BorderStroke(1.dp, NothingColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(14.dp)) {
                        if (description.isBlank()) {
                            Text(
                                text = "Автор не добавил описание.",
                                color = NothingColors.TextMuted,
                                fontSize = 13.sp
                            )
                        } else {
                            ClickableText(
                                text = annotated,
                                style = TextStyle(
                                    color = NothingColors.White,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp
                                ),
                                onClick = { offset ->
                                    val urlAnn = annotated.getStringAnnotations(tag = "URL", start = offset, end = offset).firstOrNull()
                                    if (urlAnn != null) {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlAnn.item)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Throwable) {
                                        }
                                        return@ClickableText
                                    }
                                    val timeAnn = annotated.getStringAnnotations(tag = "TIME", start = offset, end = offset).firstOrNull()
                                    if (timeAnn != null) {
                                        timeAnn.item.toFloatOrNull()?.let { sec -> onSeekTimestamp(sec) }
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenChannel)
                        .padding(vertical = 4.dp)
                ) {
                    YouTubeAvatar(
                        name = channelName,
                        avatarUrl = avatarUrl,
                        size = 44.dp,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = channelName,
                        color = NothingColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable(onClick = onOpenChannel)
                            .padding(vertical = 9.dp)
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Видео", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable(onClick = onOpenChannel)
                            .padding(vertical = 9.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("О канале", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Сведения о видео",
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                YtInfoDetailRow(icon = Icons.Rounded.CalendarToday, label = "Дата", value = dateText)
                YtInfoDetailRow(icon = Icons.Rounded.Visibility, label = "Просмотры", value = viewsText)
                YtInfoDetailRow(icon = Icons.Rounded.ThumbUp, label = "Отметки «Нравится»", value = likesText)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun YtDescStatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = value,
            color = NothingColors.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = NothingColors.TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun YtInfoDetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = NothingColors.TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, color = NothingColors.TextSecondary, fontSize = 14.sp)
        }
        Text(text = value, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
internal fun YouTubeCommentsSheet(
    videoUrl: String,
    comments: List<CommentItem>,
    totalCount: Int,
    isDisabled: Boolean,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorText: String?,
    commentReactions: Map<String, Int>,
    isFullscreen: Boolean = false,
    belowVideoPortrait: Boolean = true,
    videoAuthorAvatarUrl: String? = null,
    videoAuthorName: String = "",
    onReactComment: (String, Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenAuthorChannel: (String?, String, String?) -> Unit,
    onSeekTimestamp: ((Float) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val config = LocalConfiguration.current
    val videoHeightDp = (config.screenWidthDp * 9f / 16f).dp

    var sortMode by remember(videoUrl) { mutableStateOf("top") }
    var expandedReplies by remember(videoUrl) { mutableStateOf(emptyMap<String, List<CommentItem>>()) }
    var replyNextPages by remember(videoUrl) { mutableStateOf(emptyMap<String, Page?>()) }
    var loadingReplies by remember(videoUrl) { mutableStateOf(emptySet<String>()) }
    var openReplyIds by remember(videoUrl) { mutableStateOf(emptySet<String>()) }

    val displayedComments = remember(comments, sortMode) {
        if (sortMode == "popular") comments.sortedByDescending { it.likeCount } else comments
    }

    val attachBelowVideo = !isFullscreen && belowVideoPortrait

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (attachBelowVideo) {
                    Modifier.statusBarsPadding().padding(top = videoHeightDp)
                } else {
                    Modifier
                        .background(Color(0x99000000))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(top = 44.dp, start = 8.dp, end = 8.dp, bottom = 8.dp)
                }
            )
            .navigationBarsPadding()
    ) {
        Surface(
            shape = if (attachBelowVideo) RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp) else RoundedCornerShape(22.dp),
            color = NothingColors.Surface,
            border = if (attachBelowVideo) null else BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Border)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Комментарии",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        if (totalCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = YouTubeInteractionsApi.formatShortCount(totalCount.toLong()),
                                color = NothingColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!isDisabled && comments.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                    ) {
                        YtFilterChip(label = "Интересные", selected = sortMode == "top") { sortMode = "top" }
                        YtFilterChip(label = "Популярные", selected = sortMode == "popular") { sortMode = "popular" }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(NothingColors.Border))

                when {
                    isDisabled -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                            Text("Комментарии отключены автором", color = NothingColors.TextSecondary, fontSize = 14.sp)
                        }
                    }
                    isLoading && comments.isEmpty() -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = NothingColors.Red, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                        }
                    }
                    errorText != null && comments.isEmpty() -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(24.dp)
                        ) {
                            Text(errorText, color = NothingColors.Red, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            NothingPillTag(text = "ПОВТОРИТЬ", accent = true, onClick = onRetry)
                        }
                    }
                    displayedComments.isEmpty() -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                            Text("Комментариев пока нет", color = NothingColors.TextMuted, fontSize = 14.sp)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayedComments, key = { it.id }) { item ->
                                val isOpen = openReplyIds.contains(item.id)
                                val isRepLoading = loadingReplies.contains(item.id)
                                val repList = expandedReplies[item.id].orEmpty()
                                val repNext = replyNextPages[item.id]

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                                ) {
                                    YtCommentItemView(
                                        item = item,
                                        reaction = commentReactions[item.id] ?: 0,
                                        isReply = false,
                                        videoAuthorAvatarUrl = videoAuthorAvatarUrl,
                                        videoAuthorName = videoAuthorName,
                                        onReact = { r -> onReactComment(item.id, r) },
                                        onAuthorClick = {
                                            if (!item.authorUrl.isNullOrBlank()) {
                                                onOpenAuthorChannel(item.authorUrl, item.author, item.avatarUrl)
                                            }
                                        },
                                        onSeekTimestamp = onSeekTimestamp
                                    )

                                    if (item.repliesPage != null || item.replyCount > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .padding(start = 42.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (isOpen) {
                                                        openReplyIds = openReplyIds - item.id
                                                    } else {
                                                        openReplyIds = openReplyIds + item.id
                                                        if (expandedReplies[item.id] == null && item.repliesPage != null && !isRepLoading) {
                                                            loadingReplies = loadingReplies + item.id
                                                            scope.launch {
                                                                try {
                                                                    val res = YouTubeInteractionsApi.loadCommentReplies(videoUrl, item.repliesPage)
                                                                    expandedReplies = expandedReplies + (item.id to res.items)
                                                                    replyNextPages = replyNextPages + (item.id to res.nextPage)
                                                                } catch (_: Throwable) {
                                                                    expandedReplies = expandedReplies + (item.id to emptyList())
                                                                } finally {
                                                                    loadingReplies = loadingReplies - item.id
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            val txt = if (isOpen) {
                                                "Скрыть ответы"
                                            } else if (item.replyCount > 0) {
                                                "${item.replyCount} отв."
                                            } else {
                                                "Ответы"
                                            }
                                            Text(
                                                text = txt,
                                                color = YtAccentBlue,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Icon(
                                                imageVector = if (isOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = YtAccentBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = isOpen,
                                        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
                                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(start = 18.dp, top = 8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .heightIn(min = 28.dp)
                                                    .background(NothingColors.Border)
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                if (isRepLoading) {
                                                    CircularProgressIndicator(
                                                        color = YtAccentBlue,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                } else {
                                                    repList.forEach { rep ->
                                                        YtCommentItemView(
                                                            item = rep,
                                                            reaction = commentReactions[rep.id] ?: 0,
                                                            isReply = true,
                                                            videoAuthorAvatarUrl = videoAuthorAvatarUrl,
                                                            videoAuthorName = videoAuthorName,
                                                            onReact = { r -> onReactComment(rep.id, r) },
                                                            onAuthorClick = {
                                                                if (!rep.authorUrl.isNullOrBlank()) {
                                                                    onOpenAuthorChannel(rep.authorUrl, rep.author, rep.avatarUrl)
                                                                }
                                                            },
                                                            onSeekTimestamp = onSeekTimestamp
                                                        )
                                                    }
                                                    if (repNext != null) {
                                                        Text(
                                                            text = "Показать ещё ответы",
                                                            color = YtAccentBlue,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 12.sp,
                                                            modifier = Modifier.clickable {
                                                                if (!loadingReplies.contains(item.id)) {
                                                                    loadingReplies = loadingReplies + item.id
                                                                    scope.launch {
                                                                        try {
                                                                            val more = YouTubeInteractionsApi.loadCommentReplies(videoUrl, repNext)
                                                                            val prev = expandedReplies[item.id].orEmpty()
                                                                            val seen = prev.map { it.id }.toHashSet()
                                                                            expandedReplies = expandedReplies + (item.id to (prev + more.items.filter { seen.add(it.id) }))
                                                                            replyNextPages = replyNextPages + (item.id to more.nextPage)
                                                                        } catch (_: Throwable) {
                                                                            replyNextPages = replyNextPages + (item.id to null)
                                                                        } finally {
                                                                            loadingReplies = loadingReplies - item.id
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasMore) {
                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(color = NothingColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                        } else {
                                            NothingPillTag(text = "ЗАГРУЗИТЬ ЕЩЁ", accent = false, onClick = onLoadMore)
                                        }
                                    }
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
private fun YtFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) NothingColors.White else NothingColors.SurfaceElevated, tween(180), label = "chipBg")
    val fg by animateColorAsState(if (selected) NothingColors.Black else NothingColors.White, tween(180), label = "chipFg")
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = label, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun YtCommentItemView(
    item: CommentItem,
    reaction: Int,
    isReply: Boolean,
    videoAuthorAvatarUrl: String?,
    videoAuthorName: String,
    onReact: (Int) -> Unit,
    onAuthorClick: () -> Unit,
    onSeekTimestamp: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val avatarSize = if (isReply) 26.dp else 34.dp
    val annotated = remember(item.text) { buildRichYouTubeText(item.text) }

    Row(modifier = Modifier.fillMaxWidth()) {
        YouTubeAvatar(
            name = item.author,
            avatarUrl = item.avatarUrl,
            size = avatarSize,
            fontSize = if (isReply) 11.sp else 14.sp,
            modifier = Modifier.clickable(onClick = onAuthorClick)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Закреплено",
                        tint = NothingColors.TextSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = item.author,
                    color = NothingColors.TextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onAuthorClick)
                )
                if (item.dateText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• ${item.dateText}",
                        color = NothingColors.TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            ClickableText(
                text = annotated,
                style = TextStyle(
                    color = NothingColors.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                onClick = { offset ->
                    val urlAnn = annotated.getStringAnnotations(tag = "URL", start = offset, end = offset).firstOrNull()
                    if (urlAnn != null) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlAnn.item)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Throwable) {
                        }
                        return@ClickableText
                    }
                    val timeAnn = annotated.getStringAnnotations(tag = "TIME", start = offset, end = offset).firstOrNull()
                    if (timeAnn != null && onSeekTimestamp != null) {
                        timeAnn.item.toFloatOrNull()?.let { onSeekTimestamp(it) }
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onReact(if (reaction == 1) 0 else 1) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = "Лайк",
                        tint = if (reaction == 1) NothingColors.Red else NothingColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    val displayLikes = when {
                        reaction == 1 && item.likeCount == 0 -> "1"
                        reaction == 1 && item.likeCount > 0 && item.likeCount < 1000 -> (item.likeCount + 1).toString()
                        item.likeCountText.isNotBlank() -> item.likeCountText
                        else -> ""
                    }
                    if (displayLikes.isNotBlank()) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = displayLikes,
                            color = if (reaction == 1) NothingColors.Red else NothingColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ThumbDown,
                    contentDescription = "Дизлайк",
                    tint = if (reaction == -1) NothingColors.Red else NothingColors.TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onReact(if (reaction == -1) 0 else -1) }
                )
                // Значок «Отмечено автором»: аватарка канала + маленькое красное сердечко в углу (как в YouTube)
                if (item.isHearted) {
                    Box(modifier = Modifier.size(21.dp)) {
                        YouTubeAvatar(
                            name = videoAuthorName.ifBlank { "A" },
                            avatarUrl = videoAuthorAvatarUrl,
                            size = 18.dp,
                            fontSize = 9.sp,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(11.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(NothingColors.Surface)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Сердечко автора",
                                tint = NothingColors.Red,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildRichYouTubeText(raw: String) = buildAnnotatedString {
    val regex = Regex("((?:https?://|www\\.)[^\\s<>()]+)|(?\u003c!\\d)(\\d{1,2}:\\d{2}(?::\\d{2})?)(?!\\d)|(#[\\p{L}\\p{N}_]+)")
    var lastIdx = 0
    for (match in regex.findAll(raw)) {
        val start = match.range.first
        val end = match.range.last + 1
        if (start > lastIdx) append(raw.substring(lastIdx, start))
        val rawUrl = match.groups[1]?.value
        val rawTime = match.groups[2]?.value
        val rawHash = match.groups[3]?.value
        when {
            rawUrl != null -> {
                var cleanUrl: String = rawUrl
                var trailing = ""
                while (cleanUrl.isNotEmpty() && cleanUrl.last() in listOf('.', ',', ')', ']', '!', '?', ';')) {
                    trailing = cleanUrl.last() + trailing
                    cleanUrl = cleanUrl.dropLast(1)
                }
                val target = if (cleanUrl.startsWith("www.", ignoreCase = true)) "https://$cleanUrl" else cleanUrl
                val linkStart = length
                append(cleanUrl)
                addStyle(
                    style = SpanStyle(color = YtAccentBlue, textDecoration = TextDecoration.Underline),
                    start = linkStart,
                    end = length
                )
                addStringAnnotation(tag = "URL", annotation = target, start = linkStart, end = length)
                if (trailing.isNotEmpty()) append(trailing)
            }
            rawTime != null -> {
                val sec = parseSheetTimestampToSec(rawTime)
                val timeStart = length
                append(rawTime)
                if (sec != null) {
                    addStyle(
                        style = SpanStyle(color = YtAccentBlue, fontWeight = FontWeight.Medium),
                        start = timeStart,
                        end = length
                    )
                    addStringAnnotation(tag = "TIME", annotation = sec.toString(), start = timeStart, end = length)
                }
            }
            rawHash != null -> {
                val hStart = length
                append(rawHash)
                addStyle(style = SpanStyle(color = YtAccentBlue), start = hStart, end = length)
            }
        }
        lastIdx = end
    }
    if (lastIdx < raw.length) append(raw.substring(lastIdx))
}

private fun parseSheetTimestampToSec(raw: String): Float? {
    val parts = raw.split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> if (parts[1] < 60) (parts[0] * 60 + parts[1]).toFloat() else null
        3 -> if (parts[1] < 60 && parts[2] < 60) (parts[0] * 3600 + parts[1] * 60 + parts[2]).toFloat() else null
        else -> null
    }
}
