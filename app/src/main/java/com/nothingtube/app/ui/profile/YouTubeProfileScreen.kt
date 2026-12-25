package com.nothingtube.app.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.UsageStatsManager
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.WatchPartyManager
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun YouTubeProfileScreen(
    isLoggedIn: Boolean,
    historyVideos: List<VideoCardItem>,
    progressMap: Map<String, Float>,
    likedCount: Int,
    savedFilesCount: Int,
    subscriptionsCount: Int,
    latestDownloadThumb: String?,
    unreadNotifCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onSelectVideo: (VideoCardItem, Float) -> Unit,
    legacyLibraryContent: @Composable () -> Unit
) {
    val isLight = NothingColors.isLightTheme
    val bgCol = if (isLight) Color.White else Color(0xFF0F0F0F)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFFAAAAAA)
    val nick by WatchPartyManager.nickname.collectAsState()
    val usageStats by UsageStatsManager.stats.collectAsState()
    val watchLaterKeys by UserLibraryManager.watchLaterKeys.collectAsState()
    val videoReactions by WatchHistoryManager.videoReactions.collectAsState()

    var subPage by remember { mutableStateOf("main") }
    var recapDismissed by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = subPage != "main") {
        NothingHaptics.tick()
        subPage = "main"
    }

    val displayName = nick.trim().ifBlank { "Мой профиль" }
    val initialChar = displayName.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "N"
    val handleText = remember(displayName, isLoggedIn) {
        if (isLoggedIn) "@${displayName.replace(" ", "")}" else "Гостевой режим"
    }

    val watchLaterThumb = remember(historyVideos, watchLaterKeys) {
        historyVideos.firstOrNull { WatchHistoryManager.canonicalKey(it.url) in watchLaterKeys }?.thumbnailUrl
            ?: historyVideos.firstOrNull()?.thumbnailUrl
    }
    val likedThumb = remember(historyVideos, videoReactions) {
        historyVideos.firstOrNull { (videoReactions[WatchHistoryManager.canonicalKey(it.url)] ?: 0) == 1 }?.thumbnailUrl
            ?: historyVideos.getOrNull(1)?.thumbnailUrl
            ?: historyVideos.firstOrNull()?.thumbnailUrl
    }

    if (subPage == "legacy") {
        Column(modifier = Modifier.fillMaxSize().background(bgCol).statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable { subPage = "main" }
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Библиотека и каналы", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                legacyLibraryContent()
            }
        }
        return
    }

    if (subPage == "history") {
        Column(modifier = Modifier.fillMaxSize().background(bgCol).statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { subPage = "main" }
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("История", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
                if (historyVideos.isNotEmpty()) {
                    Text(
                        text = "Очистить",
                        color = Color(0xFF3EA6FF),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                NothingHaptics.confirm()
                                onClearHistory()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            if (historyVideos.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                    Text("История просмотров пуста", color = secondaryFg, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(historyVideos, key = { "yth_${it.id}_${it.url}" }) { v ->
                        val prog = progressMap[WatchHistoryManager.canonicalKey(v.url)] ?: 0f
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    NothingHaptics.tap()
                                    onSelectVideo(v, WatchHistoryManager.getSavedPositionSec(v.url))
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(148.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isLight) Color(0xFFEAEAEA) else Color(0xFF202020))
                            ) {
                                if (!v.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = v.thumbnailUrl,
                                        contentDescription = v.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (v.durationText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 5.dp, bottom = if (prog > 0.01f) 7.dp else 5.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xCC0A0A0A))
                                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(v.durationText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                                if (prog > 0.01f) {
                                    Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x55FFFFFF))) {
                                        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(prog.coerceIn(0.03f, 1f)).background(Color(0xFFFF0033)))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.title, color = primaryFg, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(v.channel, color = secondaryFg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val topTeal = if (isLight) Color(0xFFE1F5EE) else Color(0xFF0A3229)
    Box(modifier = Modifier.fillMaxSize().background(bgCol)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .background(Brush.verticalGradient(listOf(topTeal, bgCol)))
        )
        LazyColumn(
            contentPadding = PaddingValues(bottom = 106.dp),
            modifier = Modifier.fillMaxSize().statusBarsPadding()
        ) {
            // Верхняя строка: Аккаунты ⌄ + Колокольчик + Поиск + Шестерёнка
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isLight) Color(0x18000000) else Color(0x22FFFFFF))
                            .clickable {
                                NothingHaptics.tick()
                                if (!isLoggedIn) onOpenLogin() else showAccountMenu = !showAccountMenu
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Аккаунты",
                            color = primaryFg,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.5.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = primaryFg, modifier = Modifier.size(18.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                                NothingHaptics.tick()
                                onOpenNotifications()
                            }
                        ) {
                            Icon(Icons.Rounded.NotificationsNone, contentDescription = "Уведомления", tint = primaryFg, modifier = Modifier.size(23.dp))
                            if (unreadNotifCount > 0) {
                                Box(modifier = Modifier.align(Alignment.TopEnd).padding(9.dp).size(7.dp).clip(CircleShape).background(Color(0xFFFF0033)))
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                                NothingHaptics.tick()
                                onOpenSearch()
                            }
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = primaryFg, modifier = Modifier.size(23.dp))
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                                NothingHaptics.tick()
                                onOpenSettings()
                            }
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = primaryFg, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            if (showAccountMenu && isLoggedIn) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isLight) Color(0xFFF0F0F0) else Color(0xFF1F2A27))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("Аккаунт Google подключён", color = primaryFg, fontSize = 13.sp)
                        Text(
                            text = "Выйти",
                            color = Color(0xFFFF453A),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable {
                                showAccountMenu = false
                                onLogout()
                            }
                        )
                    }
                }
            }

            // Блок аватара и имени
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A5A4A))
                    ) {
                        Text(
                            text = initialChar,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            fontSize = 28.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = primaryFg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = handleText,
                            color = if (isLight) Color(0xFF2B6F5E) else Color(0xFFA7D9CB),
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Светлая пилюля-кнопка «Перейти в библиотеку» / «Войти в аккаунт»
            item {
                val pillBg = if (isLight) Color(0xFF0F0F0F) else Color(0xFFD5F6EB)
                val pillFg = if (isLight) Color.White else Color(0xFF062019)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable {
                            NothingHaptics.tick()
                            if (isLoggedIn) subPage = "legacy" else onOpenLogin()
                        }
                ) {
                    Text(
                        text = if (isLoggedIn) "Перейти к каналам и статистике" else "Войти в аккаунт Google",
                        color = pillFg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    )
                }
            }

            // Компактная карточка-сводка (в стиле Recap, легко закрывается крестиком)
            if (!recapDismissed && (usageStats.totalAppSec > 0L || usageStats.sponsorSavedSec > 0L)) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isLight) Color(0xFFF2F2F2) else Color(0xFF1F2423))
                            .clickable {
                                NothingHaptics.tick()
                                subPage = "legacy"
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFFFF0033), Color(0xFF3EA6FF))))
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ваша статистика готова",
                                color = primaryFg,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val subStats = "Просмотр: ${UsageStatsManager.formatDurationRu(usageStats.totalWatchSec)} • SponsorBlock: ${UsageStatsManager.formatDurationRu(usageStats.sponsorSavedSec)}"
                            Text(
                                text = subStats,
                                color = secondaryFg,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { recapDismissed = true }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Скрыть", tint = secondaryFg, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Секция «История >»
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            NothingHaptics.tick()
                            subPage = "history"
                        }
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = "История",
                        color = primaryFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = primaryFg, modifier = Modifier.size(22.dp))
                }
            }

            if (historyVideos.isEmpty()) {
                item {
                    Text(
                        text = "Посмотрите первое видео, и оно появится здесь.",
                        color = secondaryFg,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            } else {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(historyVideos.take(16), key = { "yt_hr_${it.id}_${it.url}" }) { v ->
                            val prog = progressMap[WatchHistoryManager.canonicalKey(v.url)] ?: 0f
                            Column(
                                modifier = Modifier
                                    .width(154.dp)
                                    .clickable {
                                        NothingHaptics.tap()
                                        onSelectVideo(v, WatchHistoryManager.getSavedPositionSec(v.url))
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isLight) Color(0xFFEAEAEA) else Color(0xFF222222))
                                ) {
                                    if (!v.thumbnailUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = v.thumbnailUrl,
                                            contentDescription = v.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (v.durationText.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 5.dp, bottom = if (prog > 0.01f) 7.dp else 5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xCC0A0A0A))
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                        ) {
                                            Text(v.durationText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    if (prog > 0.01f) {
                                        Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x55FFFFFF))) {
                                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(prog.coerceIn(0.03f, 1f)).background(Color(0xFFFF0033)))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(7.dp))
                                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = v.title,
                                        color = primaryFg,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        lineHeight = 17.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = null,
                                        tint = secondaryFg,
                                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = v.channel,
                                    color = secondaryFg,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Секция «Библиотека»
            item {
                Text(
                    text = "Библиотека",
                    color = primaryFg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp)
                )
            }

            item {
                YtLibraryShelfRow(
                    title = "Смотреть позже",
                    subtitle = if (watchLaterKeys.isEmpty()) "Ограниченный доступ" else "Ограниченный доступ • ${watchLaterKeys.size}",
                    thumbUrl = watchLaterThumb,
                    badgeIcon = Icons.Rounded.Schedule,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    isLight = isLight,
                    onClick = { subPage = "legacy" }
                )
            }
            item {
                YtLibraryShelfRow(
                    title = "Понравившиеся",
                    subtitle = if (likedCount <= 0) "Ограниченный доступ" else "Ограниченный доступ • $likedCount",
                    thumbUrl = likedThumb,
                    badgeIcon = Icons.Rounded.ThumbUp,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    isLight = isLight,
                    onClick = { subPage = "legacy" }
                )
            }
            item {
                YtLibraryShelfRow(
                    title = "Скачанные",
                    subtitle = if (savedFilesCount <= 0) "Офлайн-видео" else "Сохранено файлов: $savedFilesCount",
                    thumbUrl = latestDownloadThumb,
                    badgeIcon = Icons.Rounded.Download,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    isLight = isLight,
                    onClick = onOpenDownloads
                )
            }
            item {
                YtLibraryShelfRow(
                    title = "Подписки",
                    subtitle = if (subscriptionsCount <= 0) "Каналы" else "Каналов: $subscriptionsCount",
                    thumbUrl = historyVideos.getOrNull(2)?.thumbnailUrl,
                    badgeIcon = Icons.Rounded.Subscriptions,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    isLight = isLight,
                    onClick = { subPage = "legacy" }
                )
            }
        }
    }
}

@Composable
private fun YtLibraryShelfRow(
    title: String,
    subtitle: String,
    thumbUrl: String?,
    badgeIcon: ImageVector,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                NothingHaptics.tick()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isLight) Color(0xFFE8E8EE) else Color(0xFF212126))
        ) {
            if (!thumbUrl.isNullOrBlank()) {
                AsyncImage(
                    model = thumbUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.fillMaxSize().background(Color(0x38000000)))
            } else {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = secondaryFg,
                    modifier = Modifier.align(Alignment.Center).size(26.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xB8000000))
            ) {
                Icon(badgeIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = primaryFg,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = secondaryFg,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
    }
}
