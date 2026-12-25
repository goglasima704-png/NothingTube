package com.nothingtube.app.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.SavedGoogleAccount
import com.nothingtube.app.data.UsageStatsManager
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeAccountApi
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.delay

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
    onAddAccount: () -> Unit,
    onSwitchAccount: (String?) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onSelectVideo: (VideoCardItem, Float) -> Unit
) {
    val isLight = NothingColors.isLightTheme
    val bgCol = if (isLight) Color.White else Color(0xFF0F0F0F)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFFAAAAAA)

    val savedAccounts by YouTubeAuthManager.accounts.collectAsState()
    val activeAccount by YouTubeAuthManager.activeAccount.collectAsState()
    val usageStats by UsageStatsManager.stats.collectAsState()
    val watchLaterKeys by UserLibraryManager.watchLaterKeys.collectAsState()
    val videoReactions by WatchHistoryManager.videoReactions.collectAsState()

    var subPage by remember { mutableStateOf("main") }
    var showRecapStories by remember { mutableStateOf(false) }
    var recapDismissed by remember { mutableStateOf(false) }
    var showAccountsSheet by remember { mutableStateOf(false) }

    var remoteListItems by remember(subPage, activeAccount?.id) { mutableStateOf<List<VideoCardItem>>(emptyList()) }
    var remoteListLoading by remember(subPage, activeAccount?.id) { mutableStateOf(false) }

    LaunchedEffect(subPage, activeAccount?.id, isLoggedIn) {
        val browseId = when (subPage) {
            "watch_later" -> "VLWL"
            "liked" -> "VLLL"
            "subscriptions" -> "FEsubscriptions"
            else -> null
        } ?: return@LaunchedEffect
        if (!isLoggedIn) {
            remoteListItems = emptyList()
            remoteListLoading = false
            return@LaunchedEffect
        }
        remoteListLoading = true
        try {
            remoteListItems = YouTubeAccountApi.fetchBrowseFeed(browseId).items
        } catch (_: Throwable) {
            remoteListItems = emptyList()
        } finally {
            remoteListLoading = false
        }
    }

    BackHandler(enabled = showRecapStories || showAccountsSheet || subPage != "main") {
        NothingHaptics.tick()
        when {
            showRecapStories -> showRecapStories = false
            showAccountsSheet -> showAccountsSheet = false
            else -> subPage = "main"
        }
    }

    val displayName = activeAccount?.name?.takeIf { it.isNotBlank() } ?: if (isLoggedIn) "Аккаунт Google" else "Гость"
    val initialChar = displayName.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "G"
    val handleText = when {
        !activeAccount?.handle.isNullOrBlank() -> activeAccount!!.handle
        isLoggedIn -> "Аккаунт Google"
        else -> "Войдите в аккаунт Google"
    }
    val avatarUrl = activeAccount?.avatarUrl

    val localWatchLater = remember(historyVideos, watchLaterKeys) {
        historyVideos.filter { WatchHistoryManager.canonicalKey(it.url) in watchLaterKeys }
    }
    val localLiked = remember(historyVideos, videoReactions) {
        historyVideos.filter {
            val k = WatchHistoryManager.canonicalKey(it.url)
            val vid = InnerTubeFallback.extractVideoId(it.url)
            (videoReactions[k] ?: vid?.let { id -> videoReactions[id] } ?: 0) == 1
        }
    }
    val watchLaterThumb = localWatchLater.firstOrNull()?.thumbnailUrl ?: historyVideos.firstOrNull()?.thumbnailUrl
    val likedThumb = localLiked.firstOrNull()?.thumbnailUrl ?: historyVideos.getOrNull(1)?.thumbnailUrl ?: historyVideos.firstOrNull()?.thumbnailUrl

    if (subPage != "main") {
        val pageTitle = when (subPage) {
            "history" -> "История"
            "watch_later" -> "Смотреть позже"
            "liked" -> "Понравившиеся"
            "subscriptions" -> "Подписки"
            else -> "Библиотека"
        }
        val listToShow = when (subPage) {
            "history" -> historyVideos
            "watch_later" -> if (remoteListItems.isNotEmpty()) remoteListItems else localWatchLater
            "liked" -> if (remoteListItems.isNotEmpty()) remoteListItems else localLiked
            "subscriptions" -> remoteListItems
            else -> emptyList()
        }
        YouTubeVideoListSubPage(
            title = pageTitle,
            items = listToShow,
            isLoading = remoteListLoading && listToShow.isEmpty(),
            showClearHistory = subPage == "history" && historyVideos.isNotEmpty(),
            emptyText = when (subPage) {
                "history" -> "История просмотров пуста"
                "watch_later" -> "В списке «Смотреть позже» пока пусто"
                "liked" -> "Понравившихся видео пока нет"
                "subscriptions" -> if (isLoggedIn) "Новых видео от подписок пока нет" else "Войдите в аккаунт Google, чтобы видеть ленту подписок"
                else -> "Пусто"
            },
            progressMap = progressMap,
            bgCol = bgCol,
            primaryFg = primaryFg,
            secondaryFg = secondaryFg,
            isLight = isLight,
            onBack = { subPage = "main" },
            onClearHistory = onClearHistory,
            onSelectVideo = onSelectVideo
        )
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
                                showAccountsSheet = true
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (savedAccounts.size > 1) "Аккаунты (${savedAccounts.size})" else "Аккаунты",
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

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAccountsSheet = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A5A4A))
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = initialChar,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 28.sp
                            )
                        }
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
                            if (isLoggedIn) subPage = "subscriptions" else onAddAccount()
                        }
                ) {
                    Text(
                        text = if (isLoggedIn) "Перейти к подпискам" else "Войти в аккаунт Google",
                        color = pillFg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    )
                }
            }

            if (!recapDismissed && (usageStats.totalAppSec > 0L || usageStats.totalWatchSec > 0L || historyVideos.isNotEmpty())) {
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
                                showRecapStories = true
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFFFF0033), Color(0xFF8B5CF6), Color(0xFF3EA6FF))))
                        ) {
                            Text("26", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ваш Recap 2026 готов!",
                                color = primaryFg,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Вспомните, как прошёл ваш год на YouTube.",
                                color = secondaryFg,
                                fontSize = 12.5.sp,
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
                    Text(text = "История", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp)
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
                                        val imgCtx = LocalContext.current
                                        val req = remember(v.thumbnailUrl) {
                                            ImageRequest.Builder(imgCtx)
                                                .data(v.thumbnailUrl)
                                                .size(360, 202)
                                                .precision(Precision.INEXACT)
                                                .allowRgb565(true)
                                                .crossfade(120)
                                                .build()
                                        }
                                        AsyncImage(model = req, contentDescription = v.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
                                    Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = v.channel, color = secondaryFg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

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
                    onClick = { subPage = "watch_later" }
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
                    onClick = { subPage = "liked" }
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
                    subtitle = if (subscriptionsCount <= 0) "Новые видео каналов" else "Каналов: $subscriptionsCount",
                    thumbUrl = historyVideos.getOrNull(2)?.thumbnailUrl,
                    badgeIcon = Icons.Rounded.Subscriptions,
                    primaryFg = primaryFg,
                    secondaryFg = secondaryFg,
                    isLight = isLight,
                    onClick = { subPage = "subscriptions" }
                )
            }
        }
    }

    if (showAccountsSheet) {
        YouTubeAccountsSheet(
            accounts = savedAccounts,
            activeAccountId = activeAccount?.id,
            isLight = isLight,
            onSelectAccount = {
                showAccountsSheet = false
                onSwitchAccount(it)
            },
            onAddAccount = {
                showAccountsSheet = false
                onAddAccount()
            },
            onRemoveAccount = onRemoveAccount,
            onDismiss = { showAccountsSheet = false }
        )
    }

    if (showRecapStories) {
        YouTubeRecapStoriesDialog(
            displayName = displayName,
            historyVideos = historyVideos,
            watchSec = usageStats.totalWatchSec,
            appSec = usageStats.totalAppSec,
            sponsorSavedSec = usageStats.sponsorSavedSec,
            onDismiss = { showRecapStories = false }
        )
    }
}

@Composable
private fun YouTubeVideoListSubPage(
    title: String,
    items: List<VideoCardItem>,
    isLoading: Boolean,
    showClearHistory: Boolean,
    emptyText: String,
    progressMap: Map<String, Float>,
    bgCol: Color,
    primaryFg: Color,
    secondaryFg: Color,
    isLight: Boolean,
    onBack: () -> Unit,
    onClearHistory: () -> Unit,
    onSelectVideo: (VideoCardItem, Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(bgCol).statusBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = primaryFg, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(title, color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            if (showClearHistory) {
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
        when {
            isLoading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                }
            }
            items.isEmpty() -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(28.dp)) {
                    Text(emptyText, color = secondaryFg, fontSize = 14.sp, textAlign = TextAlign.Center)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(items, key = { "ytlist_${it.id}_${it.url}" }) { v ->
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
                                    AsyncImage(model = v.thumbnailUrl, contentDescription = v.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
                                if (v.metaText.isNotBlank()) {
                                    Text(v.metaText, color = secondaryFg, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun YouTubeAccountsSheet(
    accounts: List<SavedGoogleAccount>,
    activeAccountId: String?,
    isLight: Boolean,
    onSelectAccount: (String?) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetBg = if (isLight) Color.White else Color(0xFF212121)
    val primaryFg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val secondaryFg = if (isLight) Color(0xFF606060) else Color(0xFFAAAAAA)
    val divCol = if (isLight) Color(0xFFE5E5E5) else Color(0xFF333333)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                color = sheetBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            ) {
                Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 10.dp, bottom = 14.dp)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(secondaryFg.copy(alpha = 0.4f))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text("Аккаунты", color = primaryFg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onAddAccount)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Добавить аккаунт", tint = primaryFg, modifier = Modifier.size(24.dp))
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(divCol))

                    accounts.forEach { acc ->
                        val isSel = acc.id == activeAccountId
                        val letter = acc.name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "G"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    NothingHaptics.tick()
                                    onSelectAccount(acc.id)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF1A5A4A))
                            ) {
                                if (!acc.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(model = acc.avatarUrl, contentDescription = acc.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Text(letter, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (acc.handle.isNotBlank()) {
                                    Text(acc.handle, color = secondaryFg, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (isSel) {
                                Icon(Icons.Rounded.Check, contentDescription = "Активен", tint = Color(0xFF3EA6FF), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(32.dp).clip(CircleShape).clickable {
                                    NothingHaptics.tick()
                                    onRemoveAccount(acc.id)
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = secondaryFg, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(divCol))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                NothingHaptics.tick()
                                onAddAccount()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = primaryFg, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Добавить аккаунт", color = primaryFg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                NothingHaptics.tick()
                                onSelectAccount(null)
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = primaryFg, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Использовать без аккаунта", color = primaryFg, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (activeAccountId == null) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF3EA6FF), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeRecapStoriesDialog(
    displayName: String,
    historyVideos: List<VideoCardItem>,
    watchSec: Long,
    appSec: Long,
    sponsorSavedSec: Long,
    onDismiss: () -> Unit
) {
    val topChannelPair = remember(historyVideos) {
        historyVideos
            .filter { it.channel.isNotBlank() && !it.channel.equals("YouTube", ignoreCase = true) }
            .groupingBy { it.channel }
            .eachCount()
            .maxByOrNull { it.value }
    }
    val topChannelName = topChannelPair?.key ?: "Разные авторы"
    val topChannelVideos = topChannelPair?.value ?: 0
    val topChannelThumb = remember(historyVideos, topChannelName) {
        historyVideos.firstOrNull { it.channel == topChannelName }?.thumbnailUrl ?: historyVideos.firstOrNull()?.thumbnailUrl
    }
    val totalSlides = 4
    var slideIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(slideIdx) {
        delay(6_000L)
        if (slideIdx < totalSlides - 1) slideIdx++ else onDismiss()
    }

    val bgGradients = listOf(
        Brush.verticalGradient(listOf(Color(0xFF0E2A3A), Color(0xFF0A0A0F))),
        Brush.verticalGradient(listOf(Color(0xFF3A1228), Color(0xFF0A0A0F))),
        Brush.verticalGradient(listOf(Color(0xFF103324), Color(0xFF0A0A0F))),
        Brush.verticalGradient(listOf(Color(0xFF231842), Color(0xFF0A0A0F)))
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgGradients[slideIdx.coerceIn(0, bgGradients.lastIndex)])
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.35f)
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            NothingHaptics.tick()
                            if (slideIdx > 0) slideIdx--
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(0.65f)
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            NothingHaptics.tick()
                            if (slideIdx < totalSlides - 1) slideIdx++ else onDismiss()
                        }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    for (i in 0 until totalSlides) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (i <= slideIdx) Color.White else Color(0x44FFFFFF))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Recap 2026 · $displayName", color = Color(0xCCFFFFFF), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0x33000000)).clickable(onClick = onDismiss)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                when (slideIdx) {
                    0 -> {
                        Text("Ваш год на YouTube", color = Color(0xFF7DD3FC), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = UsageStatsManager.formatDurationRu(watchSec.coerceAtLeast(appSec)),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 42.sp,
                            lineHeight = 46.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Вы посмотрели ${historyVideos.size} видео в истории. Нажмите справа, чтобы листать дальше.",
                            color = Color(0xCCFFFFFF),
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                    }
                    1 -> {
                        Text("Ваш любимый канал", color = Color(0xFFF472B6), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(14.dp))
                        if (!topChannelThumb.isNullOrBlank()) {
                            AsyncImage(
                                model = topChannelThumb,
                                contentDescription = topChannelName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        Text(topChannelName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 35.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (topChannelVideos > 0) "Посмотрено роликов этого автора: $topChannelVideos" else "Смотрите больше видео, чтобы собрать топ авторов",
                            color = Color(0xCCFFFFFF),
                            fontSize = 15.sp
                        )
                    }
                    2 -> {
                        Text("Без лишней рекламы", color = Color(0xFF4ADE80), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = UsageStatsManager.formatDurationRu(sponsorSavedSec),
                            color = Color(0xFF4ADE80),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 42.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Столько времени SponsorBlock сэкономил вам на рекламных вставках и спонсорах.",
                            color = Color(0xCCFFFFFF),
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                    }
                    else -> {
                        Text("Итоги 2026", color = Color(0xFFC4B5FD), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0x26FFFFFF))
                                .padding(18.dp)
                        ) {
                            RecapSummaryLine("Время просмотра", UsageStatsManager.formatDurationRu(watchSec.coerceAtLeast(appSec)))
                            RecapSummaryLine("Топ-канал", topChannelName)
                            RecapSummaryLine("Видео в истории", historyVideos.size.toString())
                            RecapSummaryLine("Сэкономлено времени", UsageStatsManager.formatDurationRu(sponsorSavedSec))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(onClick = onDismiss)
                        ) {
                            Text("Готово", color = Color(0xFF0F0F0F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1.2f))
                Text(
                    text = "Нажмите слева или справа для переключения",
                    color = Color(0x66FFFFFF),
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun RecapSummaryLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color(0xB8FFFFFF), fontSize = 14.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                val imgCtx = LocalContext.current
                val req = remember(thumbUrl) {
                    ImageRequest.Builder(imgCtx)
                        .data(thumbUrl)
                        .size(320, 180)
                        .precision(Precision.INEXACT)
                        .allowRgb565(true)
                        .crossfade(120)
                        .build()
                }
                AsyncImage(model = req, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Color(0x38000000)))
            } else {
                Icon(imageVector = badgeIcon, contentDescription = null, tint = secondaryFg, modifier = Modifier.align(Alignment.Center).size(26.dp))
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
            Text(text = title, color = primaryFg, fontWeight = FontWeight.Medium, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = subtitle, color = secondaryFg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = secondaryFg, modifier = Modifier.size(18.dp))
    }
}
