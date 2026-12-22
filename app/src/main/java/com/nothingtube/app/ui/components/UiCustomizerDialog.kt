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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun UiCustomizerDialog(
    initialBlock: String = "navbar",
    onDismiss: () -> Unit
) {
    val showQuickNotifs by AppSettings.showQuickNotifs.collectAsState()
    val showQuickQuality by AppSettings.showQuickQuality.collectAsState()
    val showCategoriesRow by AppSettings.showCategoriesRow.collectAsState()
    val categoriesAboveQuickBar by AppSettings.categoriesAboveQuickBar.collectAsState()
    val navTabOrder by AppSettings.navTabOrder.collectAsState()
    val hiddenNavTabs by AppSettings.hiddenNavTabs.collectAsState()
    val navBarPosition by AppSettings.navBarPosition.collectAsState()
    val navBarStyle by AppSettings.navBarStyle.collectAsState()
    val accentColorId by AppSettings.accentColor.collectAsState()
    val liveGlassAccent = rememberLiquidGlassAccentColor()
    val miniPlayerCorner by AppSettings.miniPlayerCorner.collectAsState()
    val compactFeedCards by AppSettings.compactFeedCards.collectAsState()
    val startupAnim by AppSettings.startupAnimationEnabled.collectAsState()
    val tabTransitions by AppSettings.tabTransitionsEnabled.collectAsState()
    val plShowQuality by AppSettings.playerShowQuality.collectAsState()
    val plShowAi by AppSettings.playerShowAi.collectAsState()
    val plShowNightAudio by AppSettings.playerShowNightAudio.collectAsState()
    val plShowSpeed by AppSettings.playerShowSpeed.collectAsState()
    val plShowSubs by AppSettings.playerShowSubtitles.collectAsState()
    val plShowLock by AppSettings.playerShowLock.collectAsState()

    var selectedBlock by remember(initialBlock) { mutableStateOf(initialBlock) }
    var animReplayKey by remember { mutableStateOf(0) }
    val orderedNavItems = remember(navTabOrder, hiddenNavTabs) {
        buildOrderedNavItems(navTabOrder, hiddenNavTabs)
    }
    val tabTitles = remember {
        mapOf(
            "feed" to "Лента",
            "shorts" to "Shorts",
            "downloads" to "Файлы",
            "profile" to "Профиль",
            "system" to "Система"
        )
    }
    val blocks = remember {
        listOf(
            "navbar" to "Навигация",
            "accent" to "Цвет стекла",
            "player" to "Плеер ⚙",
            "quick_bar" to "Панель",
            "categories" to "Категории",
            "feed" to "Карточки",
            "mini" to "Мини-видео",
            "anim" to "Анимация"
        )
    }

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
                .staggeredEntrance(true, 0, 28f, 380)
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
                            text = "КОНСТРУКТОР ИНТЕРФЕЙСА",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Нажми на любой блок в превью — скрывай, двигай и настраивай",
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

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    val phoneBg = if (NothingColors.isLightTheme) Color(0xFFF3F3F7) else Color(0xFF08080B)
                    val cardBg = if (NothingColors.isLightTheme) Color.White else Color(0xFF16161C)
                    val navPreviewBg = if (NothingColors.isLightTheme) Color(0xF5FFFFFF) else Color(0xEE181820)

                    if (selectedBlock == "player") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(phoneBg)
                                .border(1.5.dp, NothingColors.Red.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 7.5f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF111118))
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.align(Alignment.Center).size(30.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth(0.6f)
                                            .height(3.dp)
                                            .background(NothingColors.Red)
                                    )
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 320f))
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardBg)
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "МЕНЮ ⚙ ВНУТРИ ВИДЕО",
                                        color = NothingColors.TextSecondary,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                    val previewRows = buildList {
                                        if (plShowQuality) add("Качество видео")
                                        if (plShowAi) add("Улучшение качества")
                                        if (plShowNightAudio) add("Ночной режим звука")
                                        if (plShowSpeed) add("Скорость воспроизведения")
                                        if (plShowSubs) add("Субтитры")
                                        if (plShowLock) add("Блокировка экрана")
                                    }
                                    if (previewRows.isEmpty()) {
                                        Text(
                                            text = "Все пункты скрыты",
                                            color = NothingColors.TextMuted,
                                            fontSize = 10.sp
                                        )
                                    } else {
                                        previewRows.forEach { label ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(NothingColors.SurfaceElevated)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(NothingColors.Red)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = label,
                                                    color = NothingColors.White,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val miniAlign = when (miniPlayerCorner) {
                            "bottom_start" -> Alignment.BottomStart
                            "top_end" -> Alignment.TopEnd
                            "top_start" -> Alignment.TopStart
                            else -> Alignment.BottomEnd
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(phoneBg)
                                .border(1.5.dp, NothingColors.Border, RoundedCornerShape(22.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .staggeredEntrance(startupAnim, 0, 16f, 380, animReplayKey)
                                ) {
                                    Text(
                                        text = "NOTHING // TUBE",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(cardBg)
                                                .border(1.dp, NothingColors.Border, CircleShape)
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(cardBg)
                                                .border(1.dp, NothingColors.Border, CircleShape)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "GOOGLE",
                                                color = NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 7.sp
                                            )
                                        }
                                    }
                                }

                                if (navBarPosition == "top") {
                                    PreviewNavBlock(
                                        items = orderedNavItems,
                                        style = navBarStyle,
                                        bg = navPreviewBg,
                                        selected = selectedBlock == "navbar",
                                        onClick = { selectedBlock = "navbar" }
                                    )
                                }

                                val renderQuickBar: @Composable () -> Unit = {
                                    val quickVisible = showQuickNotifs || showQuickQuality
                                    val sel = selectedBlock == "quick_bar"
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .staggeredEntrance(startupAnim, 1, 20f, 400, animReplayKey)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) NothingColors.Red.copy(alpha = 0.14f) else Color.Transparent)
                                            .border(
                                                if (sel) 1.5.dp else 1.dp,
                                                if (sel) NothingColors.Red else NothingColors.Border.copy(alpha = if (quickVisible) 0.5f else 0.3f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedBlock = "quick_bar" }
                                            .padding(horizontal = 6.dp, vertical = 5.dp)
                                    ) {
                                        if (!quickVisible) {
                                            Text(
                                                text = "Панель уведомлений и качества (скрыта — нажми)",
                                                color = NothingColors.TextMuted,
                                                fontSize = 9.sp
                                            )
                                        } else {
                                            if (showQuickNotifs) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(cardBg)
                                                        .border(1.dp, NothingColors.Border, CircleShape)
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = "Уведомления • 3",
                                                        color = NothingColors.White,
                                                        fontSize = 8.sp
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(1.dp))
                                            }
                                            if (showQuickQuality) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(NothingColors.Red)
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = "Качество",
                                                        color = Color.White,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                val renderCategories: @Composable () -> Unit = {
                                    val sel = selectedBlock == "categories"
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .staggeredEntrance(startupAnim, 2, 22f, 420, animReplayKey)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) NothingColors.Red.copy(alpha = 0.14f) else Color.Transparent)
                                            .border(
                                                if (sel) 1.5.dp else 1.dp,
                                                if (sel) NothingColors.Red else NothingColors.Border.copy(alpha = if (showCategoriesRow) 0.5f else 0.3f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedBlock = "categories" }
                                            .padding(horizontal = 6.dp, vertical = 5.dp)
                                    ) {
                                        if (!showCategoriesRow) {
                                            Text(
                                                text = "Строка категорий (скрыта — нажми)",
                                                color = NothingColors.TextMuted,
                                                fontSize = 9.sp
                                            )
                                        } else {
                                            listOf("РЕКОМ.", "ТЕХНО", "МУЗЫКА", "ИГРЫ").forEachIndexed { idx, tag ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (idx == 0) NothingColors.Red else cardBg)
                                                        .border(1.dp, if (idx == 0) NothingColors.Red else NothingColors.Border, CircleShape)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        color = if (idx == 0) Color.White else NothingColors.TextSecondary,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 7.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (categoriesAboveQuickBar) {
                                    renderCategories()
                                    renderQuickBar()
                                } else {
                                    renderQuickBar()
                                    renderCategories()
                                }

                                val feedSel = selectedBlock == "feed"
                                val miniSel = selectedBlock == "mini"
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(106.dp)
                                        .staggeredEntrance(startupAnim, 3, 28f, 450, animReplayKey)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (feedSel) NothingColors.Red.copy(alpha = 0.10f) else Color.Transparent)
                                        .border(
                                            if (feedSel) 1.5.dp else 1.dp,
                                            if (feedSel) NothingColors.Red else NothingColors.Border.copy(alpha = 0.45f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedBlock = "feed" }
                                        .padding(6.dp)
                                ) {
                                    if (compactFeedCards) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            repeat(2) { idx ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(cardBg)
                                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(9.dp))
                                                        .padding(5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(66.dp)
                                                            .height(32.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(NothingColors.SurfaceElevated)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(if (idx == 0) 96.dp else 78.dp)
                                                                .height(6.dp)
                                                                .clip(CircleShape)
                                                                .background(NothingColors.White.copy(alpha = 0.7f))
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .width(58.dp)
                                                                .height(5.dp)
                                                                .clip(CircleShape)
                                                                .background(NothingColors.TextMuted.copy(alpha = 0.6f))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(cardBg)
                                                .border(1.dp, NothingColors.Border, RoundedCornerShape(10.dp))
                                                .padding(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(58.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(NothingColors.SurfaceElevated)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(126.dp)
                                                    .height(7.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingColors.White.copy(alpha = 0.7f))
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(74.dp)
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingColors.TextMuted.copy(alpha = 0.6f))
                                            )
                                        }
                                    }

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(miniAlign)
                                            .padding(4.dp)
                                            .width(76.dp)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xE8101016))
                                            .border(
                                                if (miniSel) 2.dp else 1.dp,
                                                if (miniSel) NothingColors.Red else Color(0x88FFFFFF),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { selectedBlock = "mini" }
                                    ) {
                                        Text(
                                            text = "МИНИ",
                                            color = Color.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 8.sp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth(0.55f)
                                                .height(2.dp)
                                                .background(NothingColors.Red)
                                        )
                                    }
                                }

                                if (navBarPosition == "bottom") {
                                    PreviewNavBlock(
                                        items = orderedNavItems,
                                        style = navBarStyle,
                                        bg = navPreviewBg,
                                        selected = selectedBlock == "navbar",
                                        onClick = { selectedBlock = "navbar" },
                                        modifier = Modifier.staggeredEntrance(startupAnim, 4, 34f, 480, animReplayKey)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(blocks) { (id, label) ->
                            val sel = selectedBlock == id
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (sel) NothingColors.Red else NothingColors.SurfaceElevated)
                                    .border(1.dp, if (sel) NothingColors.Red else NothingColors.Border, CircleShape)
                                    .clickable { selectedBlock = id }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (sel) Color.White else NothingColors.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 300f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        when (selectedBlock) {
                            "accent" -> {
                                Text(
                                    text = "ЦВЕТ АКЦЕНТА LIQUID GLASS",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Окрашивает стеклянную панель навигации, грани карточек плеера и быстрое меню",
                                    color = NothingColors.TextMuted,
                                    fontSize = 11.sp
                                )
                                val swatches = remember {
                                    listOf(
                                        Triple("red", "Red", Color(0xFFD71921)),
                                        Triple("emerald", "Green", Color(0xFF30D158)),
                                        Triple("ice", "Ice", Color(0xFF38BDF8)),
                                        Triple("violet", "Violet", Color(0xFFA855F7)),
                                        Triple("amber", "Amber", Color(0xFFFFB300)),
                                        Triple("ambilight", "Авто", Color(0xFFE0E0EA))
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    swatches.forEach { (id, shortLabel, swatchColor) ->
                                        val sel = accentColorId == id
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (sel) liveGlassAccent.copy(alpha = 0.18f) else NothingColors.Surface)
                                                .border(
                                                    if (sel) 1.5.dp else 1.dp,
                                                    if (sel) liveGlassAccent else NothingColors.Border,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    com.nothingtube.app.data.NothingHaptics.tick()
                                                    AppSettings.setAccentColor(id)
                                                }
                                                .padding(vertical = 8.dp, horizontal = 2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(if (id == "ambilight") liveGlassAccent else swatchColor)
                                                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = shortLabel,
                                                color = if (sel) NothingColors.White else NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 8.5.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(liveGlassAccent.copy(alpha = 0.18f))
                                        .border(1.dp, liveGlassAccent.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                        .padding(vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "АКТИВЕН: ${AppSettings.accentColorLabel(accentColorId).uppercase()}",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                            "player" -> {
                                Text(
                                    text = "КНОПКИ В МЕНЮ ⚙ ВНУТРИ ВИДЕО",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка «Качество видео»",
                                    checked = plShowQuality,
                                    onToggle = { AppSettings.setPlayerShowQuality(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка «Улучшение качества»",
                                    checked = plShowAi,
                                    onToggle = { AppSettings.setPlayerShowAi(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка «Ночной режим звука»",
                                    checked = plShowNightAudio,
                                    onToggle = { AppSettings.setPlayerShowNightAudio(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка «Скорость воспроизведения»",
                                    checked = plShowSpeed,
                                    onToggle = { AppSettings.setPlayerShowSpeed(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка «Субтитры»",
                                    checked = plShowSubs,
                                    onToggle = { AppSettings.setPlayerShowSubtitles(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка «Блокировка экрана»",
                                    checked = plShowLock,
                                    onToggle = { AppSettings.setPlayerShowLock(it) }
                                )
                            }
                            "anim" -> {
                                CustomizerToggleRow(
                                    title = "Плавное выдвижение элементов при входе",
                                    checked = startupAnim,
                                    onToggle = { AppSettings.setStartupAnimationEnabled(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Плавные переходы между вкладками",
                                    checked = tabTransitions,
                                    onToggle = { AppSettings.setTabTransitionsEnabled(it) }
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NothingColors.Surface)
                                        .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                        .clickable { animReplayKey++ }
                                        .padding(vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = NothingColors.Red,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ПОВТОРИТЬ АНИМАЦИЮ В ПРЕВЬЮ",
                                        color = NothingColors.White,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            "quick_bar" -> {
                                CustomizerToggleRow(
                                    title = "Кнопка «Уведомления»",
                                    checked = showQuickNotifs,
                                    onToggle = { AppSettings.setShowQuickNotifs(it) }
                                )
                                CustomizerToggleRow(
                                    title = "Кнопка качества в шапке",
                                    checked = showQuickQuality,
                                    onToggle = { AppSettings.setShowQuickQuality(it) }
                                )
                                SwapOrderButton(
                                    label = if (categoriesAboveQuickBar) "ПЕРЕНЕСТИ ВЫШЕ КАТЕГОРИЙ" else "ПЕРЕНЕСТИ НИЖЕ КАТЕГОРИЙ",
                                    onClick = { AppSettings.setCategoriesAboveQuickBar(!categoriesAboveQuickBar) }
                                )
                            }
                            "categories" -> {
                                CustomizerToggleRow(
                                    title = "Показывать строку категорий",
                                    checked = showCategoriesRow,
                                    onToggle = { AppSettings.setShowCategoriesRow(it) }
                                )
                                SwapOrderButton(
                                    label = if (categoriesAboveQuickBar) "ПЕРЕНЕСТИ НИЖЕ ПАНЕЛИ" else "ПЕРЕНЕСТИ ВЫШЕ ПАНЕЛИ",
                                    onClick = { AppSettings.setCategoriesAboveQuickBar(!categoriesAboveQuickBar) }
                                )
                            }
                            "feed" -> {
                                Text(
                                    text = "ВИД КАРТОЧЕК ВИДЕО В ЛЕНТЕ",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ChoiceChipButton(
                                        text = "Крупные",
                                        selected = !compactFeedCards,
                                        onClick = { AppSettings.setCompactFeedCards(false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoiceChipButton(
                                        text = "Компактные",
                                        selected = compactFeedCards,
                                        onClick = { AppSettings.setCompactFeedCards(true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            "mini" -> {
                                Text(
                                    text = "СТАРТОВЫЙ УГОЛ МИНИ-ВИДЕО",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ChoiceChipButton(
                                        text = "Сверху слева",
                                        selected = miniPlayerCorner == "top_start",
                                        onClick = { AppSettings.setMiniPlayerCorner("top_start") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoiceChipButton(
                                        text = "Сверху справа",
                                        selected = miniPlayerCorner == "top_end",
                                        onClick = { AppSettings.setMiniPlayerCorner("top_end") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ChoiceChipButton(
                                        text = "Снизу слева",
                                        selected = miniPlayerCorner == "bottom_start",
                                        onClick = { AppSettings.setMiniPlayerCorner("bottom_start") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoiceChipButton(
                                        text = "Снизу справа",
                                        selected = miniPlayerCorner == "bottom_end",
                                        onClick = { AppSettings.setMiniPlayerCorner("bottom_end") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = "РАСПОЛОЖЕНИЕ ПАНЕЛИ НАВИГАЦИИ",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ChoiceChipButton(
                                        text = "Снизу",
                                        selected = navBarPosition == "bottom",
                                        onClick = { AppSettings.setNavBarPosition("bottom") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoiceChipButton(
                                        text = "Сверху",
                                        selected = navBarPosition == "top",
                                        onClick = { AppSettings.setNavBarPosition("top") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "СТИЛЬ ПАНЕЛИ",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    ChoiceChipButton(
                                        text = "Liquid Glass",
                                        selected = navBarStyle == "liquid",
                                        onClick = { AppSettings.setNavBarStyle("liquid") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoiceChipButton(
                                        text = "Во всю шир.",
                                        selected = navBarStyle == "dock",
                                        onClick = { AppSettings.setNavBarStyle("dock") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoiceChipButton(
                                        text = "Компакт",
                                        selected = navBarStyle == "compact",
                                        onClick = { AppSettings.setNavBarStyle("compact") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "ПОРЯДОК И ВИДИМОСТЬ ВКЛАДОК",
                                    color = NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                navTabOrder.forEachIndexed { idx, tabId ->
                                    val locked = tabId == "feed" || tabId == "system"
                                    val isHidden = tabId in hiddenNavTabs
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(NothingColors.Surface)
                                            .border(1.dp, NothingColors.Border, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = tabTitles[tabId] ?: tabId,
                                            color = if (isHidden) NothingColors.TextMuted else NothingColors.White,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingColors.SurfaceElevated)
                                                    .clickable(enabled = idx > 0) { AppSettings.moveNavTab(tabId, -1) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowBack,
                                                    contentDescription = "Влево",
                                                    tint = if (idx > 0) NothingColors.White else NothingColors.TextMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingColors.SurfaceElevated)
                                                    .clickable(enabled = idx < navTabOrder.lastIndex) { AppSettings.moveNavTab(tabId, 1) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowForward,
                                                    contentDescription = "Вправо",
                                                    tint = if (idx < navTabOrder.lastIndex) NothingColors.White else NothingColors.TextMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            if (!locked) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (isHidden) NothingColors.SurfaceElevated else NothingColors.Red.copy(alpha = 0.18f))
                                                        .border(1.dp, if (isHidden) NothingColors.Border else NothingColors.Red, CircleShape)
                                                        .clickable { AppSettings.toggleNavTabHidden(tabId) }
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = if (isHidden) "СКРЫТА" else "ВИДНА",
                                                        color = if (isHidden) NothingColors.TextMuted else NothingColors.White,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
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
                            .clickable { AppSettings.resetUiLayoutSettings() }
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
private fun PreviewNavBlock(
    items: List<Triple<String, String, androidx.compose.ui.graphics.vector.ImageVector>>,
    style: String,
    bg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = if (style == "dock") RoundedCornerShape(10.dp) else CircleShape
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth(if (style == "dock") 1f else 0.88f)
                .clip(shape)
                .background(bg)
                .border(if (selected) 1.5.dp else 1.dp, if (selected) NothingColors.Red else NothingColors.Border, shape)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            items.forEachIndexed { idx, (_, _, icon) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (idx == 0) NothingColors.Red else NothingColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    if (idx == 0 && style != "dock") {
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(NothingColors.Red)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizerToggleRow(
    title: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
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
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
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

@Composable
private fun SwapOrderButton(
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NothingColors.Surface)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = null,
            tint = NothingColors.Red,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = NothingColors.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun ChoiceChipButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) NothingColors.Red else NothingColors.Surface)
            .border(1.dp, if (selected) NothingColors.Red else NothingColors.Border, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else NothingColors.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
