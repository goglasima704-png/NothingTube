package com.nothingtube.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import kotlin.math.roundToInt

@Composable
fun PlayerOverlayCustomizerDialog(
    onOpenGestureZones: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val btnScale by AppSettings.hudButtonScale.collectAsState()
    val showCaptions by AppSettings.hudShowCaptions.collectAsState()
    val showPrevNext by AppSettings.hudShowPrevNext.collectAsState()
    val showZoomBtn by AppSettings.hudShowZoomBtn.collectAsState()
    val showMuteBtn by AppSettings.hudShowMuteBtn.collectAsState()
    val showChapter by AppSettings.hudShowChapter.collectAsState()
    val showActionsRow by AppSettings.hudShowActionsRow.collectAsState()
    val actionsAlign by AppSettings.hudActionsAlign.collectAsState()
    val dtapEnabled by AppSettings.doubleTapSeekEnabled.collectAsState()
    val dtapSec by AppSettings.doubleTapSeekSec.collectAsState()
    val safeDtapZone by AppSettings.safeDoubleTapZone.collectAsState()
    val holdEnabled by AppSettings.holdSpeedEnabled.collectAsState()
    val holdRate by AppSettings.holdSpeedRate.collectAsState()
    val swipeGesturesOn by AppSettings.swipeGesturesEnabled.collectAsState()
    val pinchZoom by AppSettings.pinchZoomEnabled.collectAsState()
    val defaultZoom by AppSettings.defaultZoomFill.collectAsState()

    var activeTab by remember { mutableStateOf("elements") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .staggeredEntrance(true, 0, 26f, 340)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "КОНСТРУКТОР ПЛЕЕРА И ЖЕСТОВ",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Нажимай на кнопки в превью — скрывай, меняй размер и положение",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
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

                Spacer(modifier = Modifier.height(12.dp))

                // Интерактивное 16:9 превью плеера
                val sc = btnScale.coerceIn(0.75f, 1.35f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF15151C), Color(0xFF0A0A0F), Color(0xFF1A1114))
                            )
                        )
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                        .padding(10.dp)
                ) {
                    // Верхняя строка: Назад + заголовок + CC + Настройки
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PreviewHudBtn(
                                icon = Icons.Rounded.ArrowBack,
                                size = (22f * sc).dp,
                                active = true,
                                accent = false,
                                onClick = {}
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Название видео",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            PreviewHudBtn(
                                icon = Icons.Rounded.ClosedCaption,
                                size = (22f * sc).dp,
                                active = showCaptions,
                                accent = showCaptions,
                                onClick = {
                                    NothingHaptics.tick()
                                    AppSettings.setHudShowCaptions(!showCaptions)
                                }
                            )
                            PreviewHudBtn(
                                icon = Icons.Rounded.Settings,
                                size = (22f * sc).dp,
                                active = true,
                                accent = false,
                                onClick = {}
                            )
                        }
                    }

                    // Бейдж активных жестов сверху по центру
                    val gestureSummary = buildString {
                        if (dtapEnabled) append("±${dtapSec}с")
                        if (holdEnabled) {
                            if (isNotEmpty()) append(" • ")
                            append("${if (holdRate % 1f == 0f) holdRate.toInt() else holdRate}X")
                        }
                        if (pinchZoom) {
                            if (isNotEmpty()) append(" • ")
                            append("ЩИПОК")
                        }
                    }
                    if (gestureSummary.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 24.dp)
                                .clip(CircleShape)
                                .background(Color(0x99000000))
                                .border(1.dp, Color(0x44FFFFFF), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = gestureSummary,
                                color = Color(0xFFE0E0E8),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp
                            )
                        }
                    }

                    // Центр: Предыдущее — Play — Следующее
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        PreviewHudBtn(
                            icon = Icons.Rounded.SkipPrevious,
                            size = (26f * sc).dp,
                            active = showPrevNext,
                            accent = false,
                            onClick = {
                                NothingHaptics.tick()
                                AppSettings.setHudShowPrevNext(!showPrevNext)
                            }
                        )
                        PreviewHudBtn(
                            icon = Icons.Rounded.PlayArrow,
                            size = (34f * sc).dp,
                            active = true,
                            accent = true,
                            onClick = {}
                        )
                        PreviewHudBtn(
                            icon = Icons.Rounded.SkipNext,
                            size = (26f * sc).dp,
                            active = showPrevNext,
                            accent = false,
                            onClick = {
                                NothingHaptics.tick()
                                AppSettings.setHudShowPrevNext(!showPrevNext)
                            }
                        )
                    }

                    // Низ: полоса прогресса + время/глава + кнопки справа + панель действий
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color(0x55FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.36f)
                                    .height(3.dp)
                                    .background(NothingColors.Red)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "17:11 / 1:41:03",
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .alpha(if (showChapter) 1f else 0.3f)
                                        .clip(CircleShape)
                                        .background(Color(0x77000000))
                                        .border(1.dp, if (showChapter) Color(0x55FFFFFF) else NothingColors.Red, CircleShape)
                                        .clickable {
                                            NothingHaptics.tick()
                                            AppSettings.setHudShowChapter(!showChapter)
                                        }
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (showChapter) "Глава ›" else "Глава (скрыта)",
                                        color = Color.White,
                                        fontSize = 7.sp
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                PreviewHudBtn(
                                    icon = Icons.Rounded.AspectRatio,
                                    size = (20f * sc).dp,
                                    active = showZoomBtn,
                                    accent = defaultZoom,
                                    onClick = {
                                        NothingHaptics.tick()
                                        AppSettings.setHudShowZoomBtn(!showZoomBtn)
                                    }
                                )
                                PreviewHudBtn(
                                    icon = Icons.Rounded.VolumeUp,
                                    size = (20f * sc).dp,
                                    active = showMuteBtn,
                                    accent = false,
                                    onClick = {
                                        NothingHaptics.tick()
                                        AppSettings.setHudShowMuteBtn(!showMuteBtn)
                                    }
                                )
                                PreviewHudBtn(
                                    icon = Icons.Rounded.FullscreenExit,
                                    size = (20f * sc).dp,
                                    active = true,
                                    accent = false,
                                    onClick = {}
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        val rowArr = when (actionsAlign) {
                            "center" -> Arrangement.Center
                            "end" -> Arrangement.End
                            else -> Arrangement.Start
                        }
                        Row(
                            horizontalArrangement = rowArr,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (showActionsRow) 1f else 0.28f)
                                .clickable {
                                    NothingHaptics.tick()
                                    AppSettings.setHudShowActionsRow(!showActionsRow)
                                }
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                PreviewHudBtn(Icons.Rounded.ThumbUp, (19f * sc).dp, showActionsRow, false) {
                                    NothingHaptics.tick()
                                    AppSettings.setHudShowActionsRow(!showActionsRow)
                                }
                                PreviewHudBtn(Icons.Rounded.ThumbDown, (19f * sc).dp, showActionsRow, false) {
                                    NothingHaptics.tick()
                                    AppSettings.setHudShowActionsRow(!showActionsRow)
                                }
                                PreviewHudBtn(Icons.Rounded.ChatBubbleOutline, (19f * sc).dp, showActionsRow, false) {
                                    NothingHaptics.tick()
                                    AppSettings.setHudShowActionsRow(!showActionsRow)
                                }
                                PreviewHudBtn(Icons.Rounded.Share, (19f * sc).dp, showActionsRow, false) {
                                    NothingHaptics.tick()
                                    AppSettings.setHudShowActionsRow(!showActionsRow)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Вкладки конструктора
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "elements" to "Элементы",
                        "gestures" to "Жесты",
                        "size" to "Размер и место"
                    ).forEach { (id, label) ->
                        val sel = activeTab == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (sel) NothingColors.Red else NothingColors.SurfaceElevated)
                                .border(1.dp, if (sel) NothingColors.Red else NothingColors.Border, CircleShape)
                                .clickable {
                                    NothingHaptics.tick()
                                    activeTab = id
                                }
                                .padding(vertical = 7.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color.White else NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 320f))
                        .clip(RoundedCornerShape(16.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    when (activeTab) {
                        "elements" -> {
                            OverlayToggleRow("Кнопка субтитров (CC)", showCaptions) { AppSettings.setHudShowCaptions(it) }
                            OverlayToggleRow("Кнопки «Назад / Вперёд» по центру", showPrevNext) { AppSettings.setHudShowPrevNext(it) }
                            OverlayToggleRow("Кнопка «Растянуть экран»", showZoomBtn) { AppSettings.setHudShowZoomBtn(it) }
                            OverlayToggleRow("Кнопка звука (Mute)", showMuteBtn) { AppSettings.setHudShowMuteBtn(it) }
                            OverlayToggleRow("Название текущей главы", showChapter) { AppSettings.setHudShowChapter(it) }
                            OverlayToggleRow("Нижние кнопки (Лайк / Комм. / Подел.)", showActionsRow) { AppSettings.setHudShowActionsRow(it) }
                        }
                        "gestures" -> {
                            OverlayToggleRow("Свайпы яркости и громкости (в полном экране)", swipeGesturesOn) { AppSettings.setSwipeGesturesEnabled(it) }
                            OverlayToggleRow("Растянуть экран щипком (2 пальца)", pinchZoom) { AppSettings.setPinchZoomEnabled(it) }
                            OverlayToggleRow("Всегда растягивать полный экран", defaultZoom) { AppSettings.setDefaultZoomFill(it) }
                            OverlayToggleRow("Двойной тап — перемотка", dtapEnabled) { AppSettings.setDoubleTapSeekEnabled(it) }
                            if (dtapEnabled) {
                                Text(
                                    text = "ШАГ ПЕРЕМОТКИ ПО ДВОЙНОМУ ТАПУ",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(5, 10, 15, 20, 30)) { s ->
                                        NothingPillTag(
                                            text = "${s}С",
                                            accent = dtapSec == s,
                                            onClick = {
                                                NothingHaptics.tick()
                                                AppSettings.setDoubleTapSeekSec(s)
                                            }
                                        )
                                    }
                                }
                                OverlayToggleRow("Защита от случайной перемотки (только края)", safeDtapZone) {
                                    AppSettings.setSafeDoubleTapZone(it)
                                }
                            }
                            OverlayToggleRow("Удержание экрана — ускорение", holdEnabled) { AppSettings.setHoldSpeedEnabled(it) }
                            if (holdEnabled) {
                                Text(
                                    text = "СКОРОСТЬ ПРИ УДЕРЖАНИИ",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(1.5f, 2.0f, 2.5f, 3.0f)) { r ->
                                        NothingPillTag(
                                            text = "${if (r % 1f == 0f) r.toInt() else r}X",
                                            accent = holdRate == r,
                                            onClick = {
                                                NothingHaptics.tick()
                                                AppSettings.setHoldSpeedRate(r)
                                            }
                                        )
                                    }
                                }
                            }
                            if (onOpenGestureZones != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NothingColors.Surface)
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            NothingHaptics.tap()
                                            onOpenGestureZones()
                                        }
                                        .padding(vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = NothingColors.Red,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "НАСТРОИТЬ ЗОНЫ ЯРКОСТИ И ЗВУКА",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                        else -> {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "РАЗМЕР КНОПОК В ПЛЕЕРЕ",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "${(btnScale * 100f).roundToInt()}%",
                                    color = NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                            Slider(
                                value = btnScale,
                                onValueChange = { AppSettings.setHudButtonScale(it) },
                                valueRange = 0.75f..1.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NothingColors.White,
                                    activeTrackColor = NothingColors.Red,
                                    inactiveTrackColor = NothingColors.Border
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "РАСПОЛОЖЕНИЕ НИЖНИХ КНОПОК (ЛАЙК / КОММ.)",
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("start" to "Слева", "center" to "По центру", "end" to "Справа").forEach { (id, lbl) ->
                                    val sel = actionsAlign == id
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (sel) NothingColors.Red else NothingColors.Surface)
                                            .border(1.dp, if (sel) NothingColors.Red else NothingColors.Border, RoundedCornerShape(11.dp))
                                            .clickable {
                                                NothingHaptics.tick()
                                                AppSettings.setHudActionsAlign(id)
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (sel) Color.White else NothingColors.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable {
                                NothingHaptics.tap()
                                AppSettings.resetPlayerOverlaySettings()
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = "СБРОСИТЬ",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(NothingColors.Red)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = "ГОТОВО",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewHudBtn(
    icon: ImageVector,
    size: Dp,
    active: Boolean,
    accent: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .alpha(if (active) 1f else 0.25f)
            .clip(CircleShape)
            .background(Color(0xB80A0A0D))
            .border(1.dp, if (accent) NothingColors.Red else Color(0x55FFFFFF), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
private fun OverlayToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            color = NothingColors.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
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
                uncheckedTrackColor = NothingColors.Surface,
                uncheckedBorderColor = NothingColors.Border
            )
        )
    }
}
