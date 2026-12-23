package com.nothingtube.app.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.data.GoogleSyncApi
import com.nothingtube.app.data.SubscribedChannel
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchHistoryEntry
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeAccountApi
import com.nothingtube.app.ui.components.NothingWatchedVideoCard
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.components.staggeredEntrance
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    isLoggedIn: Boolean,
    watchHistory: List<WatchHistoryEntry>,
    subscriptions: List<SubscribedChannel>,
    progressMap: Map<String, Float>,
    likedCount: Int,
    savedFilesCount: Int,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenChannel: (String?, String, String?) -> Unit,
    onSelectVideo: (VideoCardItem, Float) -> Unit
) {
    val historyListState = rememberLazyListState()
    val watchLaterList by UserLibraryManager.watchLater.collectAsState()
    val likedList by UserLibraryManager.likedVideos.collectAsState()
    var cloudItems by remember(isLoggedIn) { mutableStateOf(emptyList<VideoCardItem>()) }
    var cloudContinuation by remember(isLoggedIn) { mutableStateOf<String?>(null) }
    var cloudLoading by remember(isLoggedIn) { mutableStateOf(isLoggedIn) }
    var cloudLoadingMore by remember(isLoggedIn) { mutableStateOf(false) }
    var subsSyncing by remember(isLoggedIn) { mutableStateOf(false) }
    var refreshNonce by remember { mutableStateOf(0) }
    var profileSection by remember { mutableStateOf("overview") }
    var historySearch by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val linkedDevCode by com.nothingtube.app.data.SocialFriendsManager.linkedDeviceCode.collectAsState()
    val remoteHandoff by com.nothingtube.app.data.SocialFriendsManager.remoteHandoff.collectAsState()
    var handoffInput by remember(linkedDevCode) { mutableStateOf(linkedDevCode) }
    var handoffBusy by remember { mutableStateOf(false) }
    var handoffErr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isLoggedIn, refreshNonce) {
        if (!isLoggedIn) {
            cloudItems = emptyList()
            cloudContinuation = null
            cloudLoading = false
            subsSyncing = false
            return@LaunchedEffect
        }
        launch {
            subsSyncing = true
            try {
                val googleSubs = GoogleSyncApi.fetchGoogleSubscriptions()
                if (googleSubs.isNotEmpty()) {
                    WatchHistoryManager.mergeCloudSubscriptions(googleSubs)
                }
            } catch (_: Throwable) {
            } finally {
                subsSyncing = false
            }
        }
        cloudLoading = true
        try {
            val page = YouTubeAccountApi.fetchHistoryFeed()
            cloudItems = page.items
            cloudContinuation = page.continuation
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
        } finally {
            cloudLoading = false
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = historyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = historyListState.layoutInfo.totalItemsCount
            total > 3 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(profileSection, shouldLoadMore, cloudContinuation, cloudLoading, cloudLoadingMore) {
        val token = cloudContinuation
        if (profileSection == "history" && isLoggedIn && shouldLoadMore && !token.isNullOrBlank() && !cloudLoading && !cloudLoadingMore) {
            cloudLoadingMore = true
            try {
                val more = YouTubeAccountApi.fetchHistoryFeed(token)
                val existing = cloudItems.map { it.id }.toHashSet()
                cloudItems = cloudItems + more.items.filter { existing.add(it.id) }
                cloudContinuation = more.continuation
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                cloudContinuation = null
            } finally {
                cloudLoadingMore = false
            }
        }
    }

    val localKeys = remember(watchHistory) {
        watchHistory.map { WatchHistoryManager.canonicalKey(it.video.url) }.toHashSet()
    }
    val filteredCloud = remember(cloudItems, localKeys) {
        cloudItems.filter { WatchHistoryManager.canonicalKey(it.url) !in localKeys }
    }
    val combinedHistory = remember(watchHistory, filteredCloud) {
        watchHistory.map { it.video } + filteredCloud
    }
    val totalHistoryCount = combinedHistory.size
    val totalLikedDisplay = maxOf(likedCount, likedList.size)

    val profileAnim by com.nothingtube.app.data.AppSettings.startupAnimationEnabled.collectAsState()
    AnimatedContent(
        targetState = profileSection,
        transitionSpec = {
            val glide = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
            val forward = targetState != "overview"
            if (forward) {
                (slideInHorizontally(tween(240, easing = glide)) { it / 5 } + fadeIn(tween(190)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = glide)) { -it / 7 } + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(tween(240, easing = glide)) { -it / 5 } + fadeIn(tween(190)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = glide)) { it / 7 } + fadeOut(tween(140)))
            }
        },
        label = "profileSectionTransition",
        modifier = Modifier.fillMaxSize()
    ) { activeSection ->
    if (activeSection == "watch_later" || activeSection == "liked") {
        ProfilePlaylistSectionFromManager(
            section = activeSection,
            progressMap = progressMap,
            onBack = { profileSection = "overview" },
            onSelectVideo = onSelectVideo
        )
    } else if (activeSection == "history") {
        BackHandler {
            historySearch = ""
            profileSection = "overview"
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable { profileSection = "overview" }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = NothingColors.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "История просмотров",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "$totalHistoryCount видео",
                            color = NothingColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
                if (watchHistory.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable(onClick = onClearHistory)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Очистить",
                            tint = NothingColors.TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Очистить",
                            color = NothingColors.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = historySearch,
                onValueChange = { historySearch = it },
                placeholder = { Text("Поиск по истории...", color = NothingColors.TextMuted, fontSize = 13.sp) },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = NothingColors.TextSecondary, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (historySearch.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = NothingColors.TextSecondary,
                            modifier = Modifier.size(18.dp).clickable { historySearch = "" }
                        )
                    }
                },
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NothingColors.Surface,
                    unfocusedContainerColor = NothingColors.Surface,
                    focusedBorderColor = NothingColors.Red,
                    unfocusedBorderColor = NothingColors.Border,
                    focusedTextColor = NothingColors.White,
                    unfocusedTextColor = NothingColors.White,
                    cursorColor = NothingColors.Red
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            )
            val qHist = historySearch.trim()
            val localFiltered = remember(watchHistory, qHist) {
                val list = watchHistory.map { it.video }
                if (qHist.isEmpty()) list else list.filter { it.title.contains(qHist, true) || it.channel.contains(qHist, true) }
            }
            val cloudFiltered = remember(filteredCloud, qHist) {
                if (qHist.isEmpty()) filteredCloud else filteredCloud.filter { it.title.contains(qHist, true) || it.channel.contains(qHist, true) }
            }
            if (localFiltered.isEmpty() && cloudFiltered.isEmpty() && !cloudLoading) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(28.dp)) {
                    Text(
                        text = "История просмотров пуста",
                        color = NothingColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    state = historyListState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (localFiltered.isNotEmpty()) {
                        item(key = "hdr_local_hist") {
                            Text(
                                text = "НЕДАВНИЕ НА ЭТОМ УСТРОЙСТВЕ (${localFiltered.size})",
                                color = NothingColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp
                            )
                        }
                        items(localFiltered, key = { "lh_${it.url}" }, contentType = { "video_card" }) { video ->
                            val prog = progressMap[WatchHistoryManager.canonicalKey(video.url)] ?: 0f
                            NothingWatchedVideoCard(
                                title = video.title,
                                channel = video.channel,
                                meta = video.metaText,
                                duration = video.durationText,
                                thumbnailUrl = video.thumbnailUrl,
                                avatarUrl = video.avatarUrl,
                                isLive = video.isLive,
                                watchProgress = prog,
                                videoUrl = video.url,
                                onClick = {
                                    onSelectVideo(video, WatchHistoryManager.getSavedPositionSec(video.url))
                                }
                            )
                        }
                    }
                    if (cloudFiltered.isNotEmpty()) {
                        item(key = "hdr_cloud_hist") {
                            Text(
                                text = "ИЗ АККАУНТА GOOGLE (${cloudFiltered.size})",
                                color = NothingColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(cloudFiltered, key = { "ch_${it.url}" }, contentType = { "video_card" }) { video ->
                            val prog = progressMap[WatchHistoryManager.canonicalKey(video.url)] ?: 0f
                            NothingWatchedVideoCard(
                                title = video.title,
                                channel = video.channel,
                                meta = video.metaText,
                                duration = video.durationText,
                                thumbnailUrl = video.thumbnailUrl,
                                avatarUrl = video.avatarUrl,
                                isLive = video.isLive,
                                watchProgress = prog,
                                videoUrl = video.url,
                                onClick = {
                                    onSelectVideo(video, WatchHistoryManager.getSavedPositionSec(video.url))
                                }
                            )
                        }
                    }
                    if (cloudLoadingMore || cloudLoading) {
                        item {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = NothingColors.Red,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
    // Основной экран Профиля: Шапка -> История (горизонтально) -> Плейлисты -> Подписки -> Загрузки
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Аккуратная карточка профиля в стиле YouTube + Nothing OS
        item {
            val accentGlow = if (isLoggedIn) Color(0xFF30D158) else NothingColors.Red
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NothingColors.Surface,
                border = BorderStroke(1.dp, NothingColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(profileAnim, 0, 26f, 400)
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accentGlow.copy(alpha = if (NothingColors.isLightTheme) 0.08f else 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.size(56.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.5.dp, NothingColors.Border, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Профиль",
                                    tint = NothingColors.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(NothingColors.Surface)
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                                    .background(accentGlow)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLoggedIn) "Мой профиль" else "Гость",
                                color = NothingColors.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isLoggedIn) {
                                    if (subsSyncing || cloudLoading) "Синхронизация с Google..." else "Google подключён"
                                } else {
                                    "Локальный режим • без аккаунта"
                                },
                                color = NothingColors.TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isLoggedIn) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, CircleShape)
                                    .clickable { refreshNonce++ }
                            ) {
                                if (subsSyncing || cloudLoading) {
                                    CircularProgressIndicator(
                                        color = NothingColors.Red,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Обновить",
                                        tint = NothingColors.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isLoggedIn) NothingColors.SurfaceElevated else NothingColors.Red)
                                .border(
                                    1.dp,
                                    if (isLoggedIn) NothingColors.Border else NothingColors.Red,
                                    CircleShape
                                )
                                .clickable { if (isLoggedIn) onLogout() else onOpenLogin() }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isLoggedIn) "Выйти" else "Войти",
                                color = if (isLoggedIn) NothingColors.White else Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Быстрые чипы статистики профиля
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ProfileStatChip(
                                icon = Icons.Rounded.History,
                                label = "История",
                                count = totalHistoryCount,
                                onClick = { profileSection = "history" }
                            )
                        }
                        item {
                            ProfileStatChip(
                                icon = Icons.Rounded.Bookmark,
                                label = "Позже",
                                count = watchLaterList.size,
                                onClick = { profileSection = "watch_later" }
                            )
                        }
                        item {
                            ProfileStatChip(
                                icon = Icons.Rounded.ThumbUp,
                                label = "Лайки",
                                count = totalLikedDisplay,
                                onClick = { profileSection = "liked" }
                            )
                        }
                        item {
                            ProfileStatChip(
                                icon = Icons.Rounded.Download,
                                label = "Файлы",
                                count = savedFilesCount,
                                onClick = onOpenDownloads
                            )
                        }
                    }
                }
            }
        }

        // 1.5. Продолжить с другого устройства (Handoff)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NothingColors.Surface,
                border = BorderStroke(1.dp, NothingColors.Border),
                modifier = Modifier.fillMaxWidth().staggeredEntrance(profileAnim, 1, 26f, 410)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(18.dp))
                        Text(
                            text = "ПРОДОЛЖИТЬ С ДРУГОГО УСТРОЙСТВА",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = handoffInput,
                            onValueChange = { handoffInput = it.uppercase(java.util.Locale.US).take(6); handoffErr = null },
                            placeholder = { Text("Код 2-го устройства (6 симв.)", color = NothingColors.TextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NothingColors.SurfaceElevated,
                                unfocusedContainerColor = NothingColors.SurfaceElevated,
                                focusedBorderColor = NothingColors.Red,
                                unfocusedBorderColor = NothingColors.Border,
                                focusedTextColor = NothingColors.White,
                                unfocusedTextColor = NothingColors.White,
                                cursorColor = NothingColors.Red
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(13.dp))
                                .background(NothingColors.Red)
                                .clickable(enabled = !handoffBusy && handoffInput.isNotBlank()) {
                                    handoffBusy = true
                                    handoffErr = null
                                    scope.launch {
                                        val res = com.nothingtube.app.data.SocialFriendsManager.fetchHandoffFromCode(handoffInput)
                                        res.onFailure { handoffErr = it.message ?: "Ошибка" }
                                        handoffBusy = false
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Text(if (handoffBusy) "..." else "НАЙТИ", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                    if (!handoffErr.isNullOrBlank()) {
                        Text(handoffErr ?: "", color = NothingColors.Red, fontSize = 11.sp)
                    }
                    remoteHandoff?.let { ho ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, Color(0xFF30D158).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .clickable { onSelectVideo(ho.toVideoCard(), ho.positionSec) }
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ho.deviceName} • с ${com.nothingtube.app.data.YouTubeRepository.formatDuration(ho.positionSec.toLong())}",
                                    color = Color(0xFF30D158),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                                Text(ho.title, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF30D158))
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Продолжить", tint = Color.Black, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        // 1.6. Статистика использования клиента
        item {
            ProfileUsageStatsCard(
                modifier = Modifier.staggeredEntrance(profileAnim, 1, 28f, 420)
            )
        }

        // 2. История просмотров — горизонтальная лента как в оригинальном YouTube
        item {
            Column(modifier = Modifier.fillMaxWidth().staggeredEntrance(profileAnim, 1, 30f, 430)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "История",
                        color = NothingColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (watchHistory.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NothingColors.Surface)
                                    .border(1.dp, NothingColors.Border, CircleShape)
                                    .clickable(onClick = onClearHistory)
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Очистить",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        if (combinedHistory.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, CircleShape)
                                    .clickable { profileSection = "history" }
                                    .padding(start = 11.dp, end = 7.dp, top = 5.dp, bottom = 5.dp)
                            ) {
                                Text(
                                    text = "Все",
                                    color = NothingColors.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = NothingColors.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                when {
                    cloudLoading && combinedHistory.isEmpty() -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NothingColors.Red,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    combinedHistory.isEmpty() -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NothingColors.Surface,
                            border = BorderStroke(1.dp, NothingColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Просмотренные видео появятся здесь",
                                color = NothingColors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    else -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(combinedHistory.take(15), key = { it.url }) { video ->
                                val prog = progressMap[WatchHistoryManager.canonicalKey(video.url)] ?: 0f
                                ProfileCompactHistoryCard(
                                    video = video,
                                    watchProgress = prog,
                                    onClick = {
                                        onSelectVideo(video, WatchHistoryManager.getSavedPositionSec(video.url))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Плейлисты: Смотреть позже + Понравившиеся
        item {
            Box(modifier = Modifier.fillMaxWidth().staggeredEntrance(profileAnim, 2, 32f, 460)) {
            ProfilePlaylistsShelfFromManager(
                onOpenWatchLater = { profileSection = "watch_later" },
                onOpenLiked = { profileSection = "liked" }
            )
            }
        }

        // 4. Подписки
        if (subscriptions.isNotEmpty()) {
            item {
                Column(modifier = Modifier.fillMaxWidth().staggeredEntrance(profileAnim, 3, 34f, 480)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Подписки",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = if (isLoggedIn) "GOOGLE SYNC • ${subscriptions.size}" else "${subscriptions.size}",
                            color = if (isLoggedIn) Color(0xFF30D158) else NothingColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(subscriptions, key = { it.url ?: it.name }) { ch ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenChannel(ch.url, ch.name, ch.avatarUrl) }
                                    .padding(vertical = 4.dp)
                            ) {
                                YouTubeAvatar(
                                    name = ch.name,
                                    avatarUrl = ch.avatarUrl,
                                    size = 56.dp,
                                    fontSize = 20.sp,
                                    borderColor = NothingColors.Border
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ch.name,
                                    color = NothingColors.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Быстрый вход в скачанные офлайн-видео
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NothingColors.Surface,
                border = BorderStroke(1.dp, NothingColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(profileAnim, 4, 36f, 500)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenDownloads)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = NothingColors.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Скачанные видео",
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (savedFilesCount == 0) "Офлайн-библиотека пуста" else "Доступно офлайн: $savedFilesCount",
                                color = NothingColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = NothingColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
    }
    }
}

@Composable
private fun ProfileStatChip(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = NothingColors.TextSecondary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = NothingColors.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = count.toString(),
            color = NothingColors.TextSecondary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ProfileCompactHistoryCard(
    video: VideoCardItem,
    watchProgress: Float,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val hasProgress = watchProgress > 0.005f
    val req = remember(video.thumbnailUrl) {
        if (video.thumbnailUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(video.thumbnailUrl)
            .size(336, 189)
            .crossfade(120)
            .allowHardware(true)
            .build()
    }

    Column(
        modifier = Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(NothingColors.SurfaceElevated)
                .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
        ) {
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (video.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = if (hasProgress) 8.dp else 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xD90A0A0D))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = video.durationText,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
            }
            if (hasProgress) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x55FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(watchProgress.coerceIn(0.04f, 1f))
                            .background(NothingColors.Red)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = video.title,
            color = NothingColors.White,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = video.channel,
            color = NothingColors.TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileUsageStatsCard(modifier: Modifier = Modifier) {
    val stats by com.nothingtube.app.data.UsageStatsManager.stats.collectAsState()
    LaunchedEffect(Unit) {
        while (true) {
            com.nothingtube.app.data.UsageStatsManager.flushActiveSession()
            kotlinx.coroutines.delay(5_000L)
        }
    }
    val totalMediaSec = stats.totalWatchSec + stats.sponsorSavedSec
    val savedPct = if (totalMediaSec > 0L && stats.sponsorSavedSec > 0L) {
        ((stats.sponsorSavedSec * 100L) / totalMediaSec).toInt().coerceIn(1, 99)
    } else 0

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NothingColors.Surface,
        border = BorderStroke(1.dp, NothingColors.Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(NothingColors.Red)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "СТАТИСТИКА // КЛИЕНТ",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp
                    )
                }
                Text(
                    text = "С ${com.nothingtube.app.data.UsageStatsManager.formatFirstDate(stats.firstUsedMs)}",
                    color = NothingColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatsMetricTile(
                    label = "В ПРИЛОЖЕНИИ",
                    value = com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.totalAppSec),
                    sub = "запусков: ${stats.appLaunches}",
                    accent = NothingColors.White,
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    label = "СЭКОНОМЛЕНО",
                    value = com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.sponsorSavedSec),
                    sub = "рекламы: ${stats.sponsorSkippedCount}",
                    accent = Color(0xFF30D158),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatsMetricTile(
                    label = "ПРОСМОТР ВИДЕО",
                    value = com.nothingtube.app.data.UsageStatsManager.formatDurationRu(stats.totalWatchSec),
                    sub = "роликов: ${stats.videosWatchedCount}",
                    accent = NothingColors.White,
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    label = "АКТИВНЫХ ДНЕЙ",
                    value = "${stats.activeDaysCount}",
                    sub = "в NothingTube",
                    accent = NothingColors.Red,
                    modifier = Modifier.weight(1f)
                )
            }

            if (savedPct > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "SponsorBlock вырезал $savedPct% лишнего времени",
                        color = NothingColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp
                    )
                    Text(
                        text = "+$savedPct%",
                        color = Color(0xFF30D158),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((savedPct / 100f).coerceIn(0.04f, 1f))
                            .clip(CircleShape)
                            .background(Color(0xFF30D158))
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsMetricTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = NothingColors.TextMuted,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = sub,
            color = NothingColors.TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
