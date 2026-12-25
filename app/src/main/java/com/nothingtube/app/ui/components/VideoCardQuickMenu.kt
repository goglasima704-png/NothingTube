package com.nothingtube.app.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nothingtube.app.data.ContentFilterManager
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.MenuCustomizationManager
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.PlaybackQueueManager
import com.nothingtube.app.data.SocialFriendsManager
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.VideoDownloadManager
import com.nothingtube.app.data.VideoQualityOption
import com.nothingtube.app.data.WatchPartyManager
import com.nothingtube.app.data.YandexVotManager
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.launch

@Composable
internal fun VideoCardQuickActionDialog(
    video: VideoCardItem,
    onOpenVideo: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val rawAccent = rememberLiquidGlassAccentColor()
    val accent = remember(rawAccent) {
        if (rawAccent.luminance() < 0.24f) lerp(rawAccent, Color.White, 0.58f) else rawAccent
    }
    val watchLater by UserLibraryManager.watchLater.collectAsState()
    val friends by SocialFriendsManager.friends.collectAsState()
    val wpState by WatchPartyManager.state.collectAsState()
    val hiddenCardIds by MenuCustomizationManager.hiddenCardItems.collectAsState()

    val inWatchLater = remember(watchLater, video.url) { UserLibraryManager.isInWatchLater(video.url) }
    val videoId = remember(video.url) { InnerTubeFallback.extractVideoId(video.url) }

    var editMode by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }
    var showDownloadPicker by remember { mutableStateOf(false) }
    var loadingStreams by remember { mutableStateOf(false) }
    var qualityChoices by remember { mutableStateOf(emptyList<VideoQualityOption>()) }
    var wantRuDub by remember(videoId, video.title) {
        mutableStateOf(YandexVotManager.shouldDefaultRuDubForDownload(videoId, video.title))
    }
    var showFriendsRow by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val isYtSheet = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"

    if (isYtSheet) {
        val isLight = NothingColors.isLightTheme
        val ytSheetBg = if (isLight) Color.White else Color(0xFF212121)
        val ytFg = if (isLight) Color(0xFF0F0F0F) else Color.White
        val ytSub = if (isLight) Color(0xFF606060) else Color(0xFFAAAAAA)
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onDismiss)
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                    color = ytSheetBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = {})
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 22.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ytSub.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        YtMenuSheetRow(Icons.Rounded.PlaylistPlay, "Воспроизвести следующим", ytFg) {
                            PlaybackQueueManager.playNext(video)
                            NothingHaptics.confirm()
                            onDismiss()
                        }
                        YtMenuSheetRow(Icons.Rounded.QueueMusic, "Добавить в очередь", ytFg) {
                            PlaybackQueueManager.enqueue(video)
                            NothingHaptics.confirm()
                            onDismiss()
                        }
                        YtMenuSheetRow(
                            if (inWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            if (inWatchLater) "Удалить из «Смотреть позже»" else "Сохранить в «Смотреть позже»",
                            ytFg
                        ) {
                            UserLibraryManager.toggleWatchLater(video)
                            NothingHaptics.confirm()
                            onDismiss()
                        }
                        YtMenuSheetRow(Icons.Rounded.Download, if (showDownloadPicker) "Скрыть качества" else "Скачать видео", ytFg) {
                            NothingHaptics.tick()
                            showDownloadPicker = !showDownloadPicker
                            if (showDownloadPicker && qualityChoices.isEmpty() && !loadingStreams) {
                                loadingStreams = true
                                scope.launch {
                                    try { qualityChoices = YouTubeRepository.loadDownloadQualities(video.url).take(7) }
                                    catch (_: Throwable) {}
                                    finally { loadingStreams = false }
                                }
                            }
                        }
                        if (showDownloadPicker) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).horizontalScroll(rememberScrollState())
                            ) {
                                if (loadingStreams) {
                                    CircularProgressIndicator(color = ytFg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    qualityChoices.forEach { opt ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isLight) Color(0xFFEEEEEE) else Color(0xFF383838))
                                                .clickable {
                                                    VideoDownloadManager.startDownload(context, video.title, opt, opt.userAgent, videoId, wantRuDub)
                                                    NothingHaptics.confirm()
                                                    onDismiss()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(opt.label, color = ytFg, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
                                        }
                                    }
                                }
                            }
                        }
                        YtMenuSheetRow(Icons.Rounded.Share, "Поделиться", ytFg) {
                            try {
                                val shareUrl = videoId?.let { "https://youtu.be/$it" } ?: video.url
                                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareUrl) }
                                context.startActivity(Intent.createChooser(i, "Поделиться видео"))
                            } catch (_: Throwable) {}
                            onDismiss()
                        }
                        YtMenuSheetRow(Icons.Rounded.ContentCopy, "Копировать ссылку", ytFg) {
                            val shareUrl = videoId?.let { "https://youtu.be/$it" } ?: video.url
                            clipboard.setText(AnnotatedString(shareUrl))
                            NothingHaptics.confirm()
                            onDismiss()
                        }
                        YtMenuSheetRow(Icons.Rounded.Block, "Не рекомендовать видео с этого канала", ytFg) {
                            ContentFilterManager.addBlockedChannel(video.channel)
                            NothingHaptics.confirm()
                            onDismiss()
                        }
                    }
                }
            }
        }
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF2121217),
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.65f), Color(0x28FFFFFF)))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 380f))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NothingColors.SurfaceElevated)
                    ) {
                        if (!video.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editMode) "Настройка меню карточки" else video.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (editMode) "Выключи ненужные пункты" else video.channel,
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (editMode) Color(0x2830D158) else Color(0x24FFFFFF))
                            .border(0.8.dp, if (editMode) Color(0xFF30D158) else Color.Transparent, CircleShape)
                            .clickable {
                                NothingHaptics.tick()
                                editMode = !editMode
                            }
                    ) {
                        Icon(
                            imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Tune,
                            contentDescription = "Настроить",
                            tint = if (editMode) Color(0xFF30D158) else Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0x24FFFFFF))
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x1FFFFFFF)))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    if (editMode) {
                        MenuCustomizationManager.cardMenuCatalog.forEach { def ->
                            val visible = def.id !in hiddenCardIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0x16FFFFFF))
                                    .clickable {
                                        NothingHaptics.tick()
                                        MenuCustomizationManager.toggleCardItem(def.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(def.title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
                                    Text(def.subtitle, color = NothingColors.TextSecondary, fontSize = 10.5.sp)
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = {
                                        NothingHaptics.tick()
                                        MenuCustomizationManager.toggleCardItem(def.id)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF30D158))
                                )
                            }
                        }
                        if (hiddenCardIds.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(Color(0x1EFFFFFF))
                                    .clickable {
                                        NothingHaptics.tick()
                                        MenuCustomizationManager.resetCardMenu()
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text("Показать все пункты", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        QuickMenuActionRow(
                            icon = Icons.Rounded.PlayArrow,
                            title = "Открыть видео",
                            accent = accent,
                            highlight = true,
                            onClick = {
                                NothingHaptics.tap()
                                onDismiss()
                                onOpenVideo()
                            }
                        )

                        if ("queue_row" !in hiddenCardIds) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickMenuMiniBtn(
                                    icon = Icons.Rounded.PlaylistPlay,
                                    label = "ИГРАТЬ СЛЕД.",
                                    accent = accent,
                                    onClick = {
                                        PlaybackQueueManager.playNext(video)
                                        NothingHaptics.confirm()
                                        isErr = false
                                        note = "Поставлено следующим в очередь (${PlaybackQueueManager.queue.value.size})"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickMenuMiniBtn(
                                    icon = Icons.Rounded.QueueMusic,
                                    label = "В ОЧЕРЕДЬ",
                                    accent = accent,
                                    onClick = {
                                        PlaybackQueueManager.enqueue(video)
                                        NothingHaptics.confirm()
                                        isErr = false
                                        note = "Добавлено в конец очереди (${PlaybackQueueManager.queue.value.size})"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if ("watch_later" !in hiddenCardIds) {
                            QuickMenuActionRow(
                                icon = if (inWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                title = if (inWatchLater) "Убрать из «Смотреть позже»" else "Добавить в «Смотреть позже»",
                                accent = accent,
                                highlight = inWatchLater,
                                onClick = {
                                    NothingHaptics.confirm()
                                    val added = UserLibraryManager.toggleWatchLater(video)
                                    isErr = false
                                    note = if (added) "Добавлено в «Смотреть позже»" else "Удалено из «Смотреть позже»"
                                }
                            )
                        }

                        if ("download" !in hiddenCardIds) {
                            QuickMenuActionRow(
                                icon = Icons.Rounded.Download,
                                title = if (showDownloadPicker) "Скрыть выбор качества" else "Скачать видео",
                                accent = accent,
                                highlight = showDownloadPicker,
                                onClick = {
                                    NothingHaptics.tick()
                                    showDownloadPicker = !showDownloadPicker
                                    if (showDownloadPicker && qualityChoices.isEmpty() && !loadingStreams) {
                                        loadingStreams = true
                                        note = null
                                        scope.launch {
                                            try {
                                                val qs = YouTubeRepository.loadDownloadQualities(video.url)
                                                qualityChoices = qs.take(7)
                                                if (qualityChoices.isEmpty()) {
                                                    isErr = true
                                                    note = "Прямые потоки не найдены — открой видео"
                                                }
                                            } catch (t: Throwable) {
                                                isErr = true
                                                note = "Не удалось получить потоки: ${t.message?.take(45) ?: "ошибка"}"
                                            } finally {
                                                loadingStreams = false
                                            }
                                        }
                                    }
                                }
                            )

                            AnimatedVisibility(
                                visible = showDownloadPicker,
                                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 400f)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0x1CFFFFFF))
                                        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                                        .padding(10.dp)
                                ) {
                                    if (!videoId.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Русская озвучка (Яндекс / YT)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                            Switch(
                                                checked = wantRuDub,
                                                onCheckedChange = { wantRuDub = it },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = Color(0xFF30D158),
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.Surface,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                    }
                                    if (loadingStreams) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            Text("Загрузка качеств...", color = NothingColors.TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                                        }
                                    } else if (qualityChoices.isNotEmpty()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                        ) {
                                            qualityChoices.forEach { opt ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(NothingColors.Red)
                                                        .clickable {
                                                            NothingHaptics.confirm()
                                                            VideoDownloadManager.startDownload(
                                                                context = context,
                                                                title = video.title,
                                                                quality = opt,
                                                                userAgent = opt.userAgent,
                                                                videoId = videoId,
                                                                preferRussianDub = wantRuDub
                                                            )
                                                            isErr = false
                                                            note = "Загрузка ${opt.label} запущена — вкладка ФАЙЛЫ"
                                                            showDownloadPicker = false
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                                ) {
                                                    Text(opt.label, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if ("send_friend" !in hiddenCardIds) {
                            QuickMenuActionRow(
                                icon = Icons.Rounded.Send,
                                title = if (friends.isEmpty()) "Отправить другу (добавь друзей в «Вместе»)" else "Отправить другу в личный чат",
                                accent = accent,
                                highlight = showFriendsRow,
                                onClick = {
                                    NothingHaptics.tick()
                                    if (friends.isEmpty()) {
                                        isErr = false
                                        note = "Сначала добавь друга на вкладке «Друзья» в кнопке группы"
                                    } else {
                                        showFriendsRow = !showFriendsRow
                                    }
                                }
                            )

                            AnimatedVisibility(
                                visible = showFriendsRow && friends.isNotEmpty(),
                                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 400f)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(140)) + fadeOut(tween(110))
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                ) {
                                    friends.forEach { f ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x24FFFFFF))
                                                .border(1.dp, if (f.isOnline) Color(0xFF30D158).copy(alpha = 0.7f) else Color(0x30FFFFFF), CircleShape)
                                                .clickable(enabled = !busy) {
                                                    busy = true
                                                    scope.launch {
                                                        val res = SocialFriendsManager.sendDirectMessage(f.code, "Посмотри это видео!", video)
                                                        res.onSuccess {
                                                            NothingHaptics.confirm()
                                                            isErr = false
                                                            note = "Видео отправлено: ${f.name}"
                                                            showFriendsRow = false
                                                        }.onFailure {
                                                            isErr = true
                                                            note = it.message ?: "Ошибка отправки"
                                                        }
                                                        busy = false
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (f.isOnline) Color(0xFF30D158) else NothingColors.TextMuted))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(f.name, color = Color.White, fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        if ("watch_party" !in hiddenCardIds) {
                            if (wpState.isActive) {
                                QuickMenuActionRow(
                                    icon = Icons.Rounded.PlaylistAdd,
                                    title = "В общую очередь комнаты ${wpState.roomCode}",
                                    accent = Color(0xFF30D158),
                                    highlight = true,
                                    onClick = {
                                        val added = WatchPartyManager.addToRoomQueue(video)
                                        NothingHaptics.confirm()
                                        isErr = false
                                        note = if (added) "Добавлено в очередь комнаты ${wpState.roomCode}" else "Уже есть в очереди комнаты"
                                    }
                                )
                            }
                            QuickMenuActionRow(
                                icon = Icons.Rounded.Groups,
                                title = if (wpState.isActive) "Включить в комнате ${wpState.roomCode}" else "Создать комнату «Смотреть вместе»",
                                accent = accent,
                                highlight = wpState.isActive,
                                onClick = {
                                    if (busy) return@QuickMenuActionRow
                                    busy = true
                                    scope.launch {
                                        if (wpState.isActive) {
                                            WatchPartyManager.pushVideoChange(video)
                                            NothingHaptics.confirm()
                                            busy = false
                                            onDismiss()
                                            onOpenVideo()
                                        } else {
                                            val res = WatchPartyManager.createRoom(video, 0f, true, 1f)
                                            busy = false
                                            res.onSuccess {
                                                NothingHaptics.confirm()
                                                onDismiss()
                                                onOpenVideo()
                                            }.onFailure {
                                                isErr = true
                                                note = it.message ?: "Ошибка создания комнаты"
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        if ("hide_channel" !in hiddenCardIds) {
                            QuickMenuActionRow(
                                icon = Icons.Rounded.Block,
                                title = "Скрыть канал «${video.channel.take(26)}» (Анти-спойлер)",
                                accent = accent,
                                highlight = false,
                                onClick = {
                                    val ok = ContentFilterManager.addBlockedChannel(video.channel)
                                    NothingHaptics.confirm()
                                    isErr = false
                                    note = if (ok) "Канал скрыт из ленты (вернуть можно в Настройках)" else "Канал уже скрыт"
                                }
                            )
                        }

                        if ("share_copy" !in hiddenCardIds) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickMenuMiniBtn(
                                    icon = Icons.Rounded.Share,
                                    label = "ПОДЕЛИТЬСЯ",
                                    accent = accent,
                                    onClick = {
                                        NothingHaptics.tick()
                                        try {
                                            val shareUrl = videoId?.let { "https://youtu.be/$it" } ?: video.url
                                            val i = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareUrl)
                                            }
                                            context.startActivity(Intent.createChooser(i, "Поделиться видео"))
                                        } catch (_: Throwable) {
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickMenuMiniBtn(
                                    icon = Icons.Rounded.ContentCopy,
                                    label = "КОПИРОВАТЬ",
                                    accent = accent,
                                    onClick = {
                                        val shareUrl = videoId?.let { "https://youtu.be/$it" } ?: video.url
                                        clipboard.setText(AnnotatedString(shareUrl))
                                        NothingHaptics.confirm()
                                        isErr = false
                                        note = "Ссылка скопирована"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (!note.isNullOrBlank()) {
                    Text(
                        text = note ?: "",
                        color = if (isErr) NothingColors.Red else Color(0xFF30D158),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun YtMenuSheetRow(
    icon: ImageVector,
    title: String,
    fg: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(18.dp))
        Text(title, color = fg, fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickMenuActionRow(
    icon: ImageVector,
    title: String,
    accent: Color,
    highlight: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlight) accent.copy(alpha = 0.16f) else Color(0x18FFFFFF))
            .border(1.dp, if (highlight) accent.copy(alpha = 0.55f) else Color(0x22FFFFFF), RoundedCornerShape(14.dp))
            .bounceClickable(scaleDown = 0.98f, haptic = false, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (highlight) accent else Color.White, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickMenuMiniBtn(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x1AFFFFFF))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(12.dp))
            .bounceClickable(scaleDown = 0.96f, haptic = false, onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
    }
}
