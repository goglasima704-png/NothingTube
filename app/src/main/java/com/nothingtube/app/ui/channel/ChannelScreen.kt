package com.nothingtube.app.ui.channel

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import com.nothingtube.app.data.AutoDownloadChannelsManager
import com.nothingtube.app.data.NothingHaptics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nothingtube.app.data.ChannelDetails
import com.nothingtube.app.data.GoogleSyncApi
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeAccountApi
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.NothingSkeletonCard
import com.nothingtube.app.ui.components.NothingWatchedVideoCard
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page
import java.util.Locale

private fun applyChannelRuTitles(
    src: List<VideoCardItem>,
    titles: Map<String, String>
): List<VideoCardItem> {
    if (titles.isEmpty() || src.isEmpty()) return src
    return src.map { item ->
        val vid = InnerTubeFallback.extractVideoId(item.url)
        val ru = if (vid != null) titles[vid] else null
        if (ru != null && ru.isNotBlank() && ru != item.title) item.copy(title = ru) else item
    }
}

private fun localizeChannelTabTitle(filter: String, rawTitle: String): String {
    return when (filter.lowercase(Locale.US)) {
        "home" -> "Главная"
        "videos" -> "Видео"
        "shorts" -> "Shorts"
        "livestreams", "live", "streams" -> "Трансляции"
        "playlists" -> "Плейлисты"
        "albums", "releases" -> "Релизы"
        "podcasts" -> "Подкасты"
        "community", "posts" -> "Сообщество"
        "channels" -> "Каналы"
        else -> when (rawTitle.trim().lowercase(Locale.US)) {
            "home" -> "Главная"
            "videos" -> "Видео"
            "shorts" -> "Shorts"
            "live", "livestreams", "streams" -> "Трансляции"
            "playlists" -> "Плейлисты"
            "releases", "albums" -> "Релизы"
            "podcasts" -> "Подкасты"
            "community", "posts" -> "Сообщество"
            "channels" -> "Каналы"
            "featured" -> "Главная"
            else -> rawTitle
        }
    }
}

private fun localizeChannelTextRu(raw: String): String {
    if (raw.isBlank()) return ""
    var s = raw
    s = s.replace(Regex("(\\d+(?:[.,]\\d+)?)\\s*B\\b", RegexOption.IGNORE_CASE), "$1 млрд")
    s = s.replace(Regex("(\\d+(?:[.,]\\d+)?)\\s*M\\b", RegexOption.IGNORE_CASE), "$1 млн")
    s = s.replace(Regex("(\\d+(?:[.,]\\d+)?)\\s*K\\b", RegexOption.IGNORE_CASE), "$1 тыс.")
    s = s.replace(Regex("\\bsubscribers?\\b", RegexOption.IGNORE_CASE), "подп.")
    s = s.replace(Regex("\\bviews?\\b", RegexOption.IGNORE_CASE), "просм.")
    s = s.replace(Regex("\\bwatching\\b", RegexOption.IGNORE_CASE), "смотрят")
    s = s.replace(Regex("\\bStreamed\\b", RegexOption.IGNORE_CASE), "Трансляция")
    s = s.replace(Regex("\\bPremiered\\b", RegexOption.IGNORE_CASE), "Премьера")
    s = s.replace(Regex("\\bseconds?\\b", RegexOption.IGNORE_CASE), "сек.")
    s = s.replace(Regex("\\bminutes?\\b", RegexOption.IGNORE_CASE), "мин.")
    s = s.replace(Regex("\\bhours?\\b", RegexOption.IGNORE_CASE), "ч.")
    s = s.replace(Regex("\\bdays\\b", RegexOption.IGNORE_CASE), "дн.")
    s = s.replace(Regex("\\bday\\b", RegexOption.IGNORE_CASE), "день")
    s = s.replace(Regex("\\bweeks\\b", RegexOption.IGNORE_CASE), "нед.")
    s = s.replace(Regex("\\bweek\\b", RegexOption.IGNORE_CASE), "неделю")
    s = s.replace(Regex("\\bmonths\\b", RegexOption.IGNORE_CASE), "мес.")
    s = s.replace(Regex("\\bmonth\\b", RegexOption.IGNORE_CASE), "месяц")
    s = s.replace(Regex("\\byears\\b", RegexOption.IGNORE_CASE), "г.")
    s = s.replace(Regex("\\byear\\b", RegexOption.IGNORE_CASE), "год")
    s = s.replace(Regex("\\bago\\b", RegexOption.IGNORE_CASE), "назад")
    s = s.replace(Regex("\\bLive\\b", RegexOption.IGNORE_CASE), "ЭФИР")
    s = s.replace(Regex("\\bNo views\\b", RegexOption.IGNORE_CASE), "Нет просмотров")
    return s.replace(Regex("\\s{2,}"), " ").trim()
}

@Composable
fun ChannelScreen(
    channelUrl: String?,
    channelName: String,
    initialAvatarUrl: String?,
    sourceVideoUrl: String?,
    onBack: () -> Unit,
    onSelectVideo: (VideoCardItem) -> Unit,
    onOpenShorts: (List<VideoCardItem>, Int) -> Unit = { list, idx -> list.getOrNull(idx)?.let(onSelectVideo) }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val watchHistory by WatchHistoryManager.history.collectAsState()
    val progressMap = remember(watchHistory) { WatchHistoryManager.buildProgressMap(watchHistory) }
    val subscriptions by WatchHistoryManager.subscriptions.collectAsState()

    var details by remember(channelUrl, channelName) { mutableStateOf<ChannelDetails?>(null) }
    var activeTabKey by remember(channelUrl, channelName) { mutableStateOf("home") }
    var sortMode by remember(channelUrl, channelName) { mutableStateOf("new") }
    var searchOpen by remember(channelUrl, channelName) { mutableStateOf(false) }
    var searchQuery by remember(channelUrl, channelName) { mutableStateOf("") }
    var descExpanded by remember(channelUrl, channelName) { mutableStateOf(false) }

    var tabVideos by remember(channelUrl, channelName) { mutableStateOf(emptyMap<String, List<VideoCardItem>>()) }
    var tabNextPages by remember(channelUrl, channelName) { mutableStateOf(emptyMap<String, Page?>()) }
    var isLoading by remember(channelUrl, channelName) { mutableStateOf(true) }
    var isTabLoading by remember(channelUrl, channelName) { mutableStateOf(false) }
    var isLoadingMore by remember(channelUrl, channelName) { mutableStateOf(false) }
    var errorText by remember(channelUrl, channelName) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(channelUrl, channelName) { mutableStateOf(0) }
    var ruTitles by remember(channelUrl, channelName) { mutableStateOf(emptyMap<String, String>()) }

    BackHandler {
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        } else {
            onBack()
        }
    }

    LaunchedEffect(channelUrl, channelName, reloadNonce) {
        isLoading = true
        errorText = null
        try {
            val loaded = YouTubeRepository.loadChannel(channelUrl, channelName, sourceVideoUrl)
            details = loaded
            val initMap = LinkedHashMap<String, List<VideoCardItem>>()
            val initPages = LinkedHashMap<String, Page?>()
            if (loaded.homeVideos.isNotEmpty()) {
                initMap["videos"] = loaded.homeVideos
                initPages["videos"] = loaded.videosNextPage
            }
            if (loaded.homeShorts.isNotEmpty()) {
                initMap["shorts"] = loaded.homeShorts
                initPages["shorts"] = loaded.shortsNextPage
            }
            tabVideos = initMap
            tabNextPages = initPages
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            errorText = t.message ?: "Не удалось загрузить канал"
        } finally {
            isLoading = false
        }
    }

    fun selectTab(key: String) {
        activeTabKey = key
        sortMode = "new"
        if (key == "home") return
        val d = details ?: return
        if (!tabVideos[key].isNullOrEmpty()) return
        val tab = d.tabs.firstOrNull { it.contentFilter == key } ?: return
        scope.launch {
            isTabLoading = true
            try {
                val page = YouTubeRepository.loadChannelTab(
                    tab = tab,
                    fallbackChannel = d.name,
                    fallbackAvatar = d.avatarUrl ?: initialAvatarUrl,
                    fallbackChannelUrl = d.url
                )
                tabVideos = tabVideos + (key to page.items)
                tabNextPages = tabNextPages + (key to page.nextPage)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                isTabLoading = false
            }
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 3 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore, activeTabKey, tabNextPages, isLoading, isTabLoading, isLoadingMore) {
        if (activeTabKey == "home") return@LaunchedEffect
        val d = details ?: return@LaunchedEffect
        val np = tabNextPages[activeTabKey] ?: return@LaunchedEffect
        val tab = d.tabs.firstOrNull { it.contentFilter == activeTabKey } ?: return@LaunchedEffect
        if (shouldLoadMore && !isLoading && !isTabLoading && !isLoadingMore) {
            isLoadingMore = true
            try {
                val more = YouTubeRepository.loadMoreChannelTab(
                    tab = tab,
                    nextPage = np,
                    fallbackChannel = d.name,
                    fallbackAvatar = d.avatarUrl ?: initialAvatarUrl,
                    fallbackChannelUrl = d.url
                )
                val prev = tabVideos[activeTabKey].orEmpty()
                val existing = prev.map { it.id }.toHashSet()
                tabVideos = tabVideos + (activeTabKey to (prev + more.items.filter { existing.add(it.id) }))
                tabNextPages = tabNextPages + (activeTabKey to more.nextPage)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                tabNextPages = tabNextPages + (activeTabKey to null)
            } finally {
                isLoadingMore = false
            }
        }
    }

    val resolvedName = details?.name?.ifBlank { channelName } ?: channelName
    val resolvedUrl = details?.url ?: channelUrl
    val resolvedAvatar = details?.avatarUrl ?: initialAvatarUrl
    val isSubscribed = remember(subscriptions, resolvedUrl, resolvedName) {
        WatchHistoryManager.isSubscribed(resolvedUrl, resolvedName)
    }

    LaunchedEffect(resolvedUrl, activeTabKey, reloadNonce) {
        val target = resolvedUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val map = YouTubeAccountApi.fetchChannelRuTitles(target, activeTabKey)
        if (map.isNotEmpty()) {
            ruTitles = ruTitles + map
        }
    }

    val rawShorts = tabVideos["shorts"] ?: details?.homeShorts.orEmpty()
    val rawVideos = tabVideos["videos"] ?: details?.homeVideos.orEmpty()
    val allShorts = remember(rawShorts, ruTitles) { applyChannelRuTitles(rawShorts, ruTitles) }
    val allVideos = remember(rawVideos, ruTitles) { applyChannelRuTitles(rawVideos, ruTitles) }
    val activeListRaw = remember(activeTabKey, allShorts, allVideos, tabVideos, ruTitles) {
        when (activeTabKey) {
            "shorts" -> allShorts
            "videos" -> allVideos
            else -> applyChannelRuTitles(tabVideos[activeTabKey].orEmpty(), ruTitles)
        }
    }
    val activeListSorted = remember(activeListRaw, sortMode, searchQuery) {
        val filtered = if (searchQuery.isBlank()) activeListRaw else {
            activeListRaw.filter { it.title.contains(searchQuery.trim(), ignoreCase = true) }
        }
        when (sortMode) {
            "popular" -> filtered.sortedByDescending { it.viewCount }
            "old" -> filtered.reversed()
            else -> filtered
        }
    }

    val homeForYou = remember(allShorts, allVideos, searchQuery) {
        val pool = if (allShorts.isNotEmpty()) allShorts else allVideos
        val filtered = if (searchQuery.isBlank()) pool else pool.filter { it.title.contains(searchQuery.trim(), ignoreCase = true) }
        filtered.sortedByDescending { it.viewCount }.take(10)
    }

    val visibleTabs = remember(details, allVideos, allShorts) {
        val out = ArrayList<Pair<String, String>>()
        out.add("home" to "Главная")
        val apiTabs = details?.tabs.orEmpty()
        for (t in apiTabs) {
            val hasContent = when (t.contentFilter) {
                "videos" -> allVideos.isNotEmpty() || allShorts.isEmpty()
                "shorts" -> true
                else -> true
            }
            if (hasContent && out.none { it.first == t.contentFilter }) {
                out.add(t.contentFilter to localizeChannelTabTitle(t.contentFilter, t.title))
            }
        }
        out
    }

    var chEntered by remember(channelUrl, channelName) { mutableStateOf(false) }
    LaunchedEffect(channelUrl, channelName) { chEntered = true }
    val chOffsetX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (chEntered) 0f else 56f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chEnterX"
    )
    val chAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (chEntered) 1f else 0f,
        animationSpec = tween(220),
        label = "chEnterAlpha"
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingColors.Black)
            .graphicsLayer {
                translationX = chOffsetX
                alpha = chAlpha
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (searchOpen) {
                            searchOpen = false
                            searchQuery = ""
                        } else {
                            onBack()
                        }
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    tint = NothingColors.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Поиск на канале...",
                            color = NothingColors.TextMuted,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Очистить",
                                tint = NothingColors.TextSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    },
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NothingColors.Surface,
                        unfocusedContainerColor = NothingColors.Surface,
                        focusedBorderColor = NothingColors.White,
                        unfocusedBorderColor = NothingColors.Border,
                        focusedTextColor = NothingColors.White,
                        unfocusedTextColor = NothingColors.White,
                        cursorColor = NothingColors.Red
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!searchOpen) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { searchOpen = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Поиск",
                            tint = NothingColors.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { reloadNonce++ }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Обновить",
                        tint = NothingColors.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    val bannerUrl = details?.bannerUrl
                    if (!bannerUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = bannerUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NothingColors.SurfaceElevated)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        YouTubeAvatar(
                            name = resolvedName,
                            avatarUrl = resolvedAvatar,
                            size = 72.dp,
                            fontSize = 28.sp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedName,
                                color = NothingColors.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                lineHeight = 28.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val handle = details?.handle.orEmpty()
                                if (handle.isNotBlank()) {
                                    Text(
                                        text = handle,
                                        color = NothingColors.White,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val subsShort = remember(details?.subscribersShort) {
                                    localizeChannelTextRu(details?.subscribersShort.orEmpty())
                                }
                                if (subsShort.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.People,
                                            contentDescription = null,
                                            tint = NothingColors.TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = subsShort,
                                            color = NothingColors.TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                val totalLoadedCount = allVideos.size + allShorts.size
                                if (totalLoadedCount > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.VideoLibrary,
                                            contentDescription = null,
                                            tint = NothingColors.TextSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = totalLoadedCount.toString(),
                                            color = NothingColors.TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val linkLabel = details?.primaryLinkLabel
                    val linkUrl = details?.primaryLinkUrl
                    if (!linkLabel.isNullOrBlank() && !linkUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(linkUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Throwable) {
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = NothingColors.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = linkLabel,
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val desc = details?.description.orEmpty()
                    if (desc.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = desc,
                            color = NothingColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = if (descExpanded) 18 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { descExpanded = !descExpanded }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val subBg by animateColorAsState(
                        targetValue = if (isSubscribed) NothingColors.SurfaceElevated else NothingColors.White,
                        animationSpec = tween(220),
                        label = "subBg"
                    )
                    val subBorder by animateColorAsState(
                        targetValue = if (isSubscribed) NothingColors.Border else NothingColors.White,
                        animationSpec = tween(220),
                        label = "subBorder"
                    )
                    val autoDlList by AutoDownloadChannelsManager.channels.collectAsState()
                    val isAutoDlChannel = remember(autoDlList, resolvedUrl, resolvedName) {
                        AutoDownloadChannelsManager.isAutoDownloadEnabled(resolvedUrl, resolvedName)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(subBg)
                                .border(1.dp, subBorder, CircleShape)
                                .clickable {
                                    val nowSub = WatchHistoryManager.toggleSubscription(
                                        channelUrl = resolvedUrl,
                                        channelName = resolvedName,
                                        avatarUrl = resolvedAvatar,
                                        subscribersText = localizeChannelTextRu(details?.subscribersShort.orEmpty())
                                    )
                                    if (YouTubeAuthManager.isLoggedIn()) {
                                        scope.launch { GoogleSyncApi.sendSubscriptionAction(resolvedUrl, nowSub) }
                                    }
                                }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isSubscribed) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = NothingColors.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (isSubscribed) "Вы подписаны" else "Подписаться",
                                    color = if (isSubscribed) NothingColors.White else NothingColors.Black,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(if (isAutoDlChannel) Color(0x2830D158) else NothingColors.SurfaceElevated)
                                .border(1.dp, if (isAutoDlChannel) Color(0xFF30D158) else NothingColors.Border, CircleShape)
                                .clickable {
                                    NothingHaptics.confirm()
                                    AutoDownloadChannelsManager.toggleChannel(context, resolvedUrl, resolvedName)
                                }
                                .padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Автозагрузка новинок",
                                tint = if (isAutoDlChannel) Color(0xFF30D158) else NothingColors.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isAutoDlChannel) "Wi-Fi Авто" else "Авто",
                                color = if (isAutoDlChannel) Color(0xFF30D158) else NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(14.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(visibleTabs, key = { it.first }) { (key, title) ->
                        val selected = key == activeTabKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { selectTab(key) }
                                .padding(top = 6.dp)
                        ) {
                            Text(
                                text = title,
                                color = if (selected) NothingColors.White else NothingColors.TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val indicatorWidth by animateDpAsState(
                                targetValue = if (selected) 44.dp else 0.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "tabIndicator"
                            )
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(NothingColors.White)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(NothingColors.Border)
                )
            }

            if (isLoading || isTabLoading) {
                items(3) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        NothingSkeletonCard()
                    }
                }
            } else if (errorText != null && allVideos.isEmpty() && allShorts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = NothingColors.Surface,
                        border = BorderStroke(1.dp, NothingColors.Red),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "ОШИБКА ЗАГРУЗКИ КАНАЛА",
                                color = NothingColors.Red,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = errorText ?: "Проверьте соединение",
                                color = NothingColors.TextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            NothingPillTag(
                                text = "Повторить",
                                accent = true,
                                onClick = { reloadNonce++ }
                            )
                        }
                    }
                }
            } else if (activeTabKey == "home") {
                if (homeForYou.isNotEmpty()) {
                    item {
                        Text(
                            text = "Для вас",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 10.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(homeForYou, key = { _, it -> "fy_${it.id}" }) { idx, item ->
                                ForYouShortCard(
                                    item = item,
                                    onClick = {
                                        if (item.isShort || allShorts.isNotEmpty()) {
                                            onOpenShorts(homeForYou, idx)
                                        } else {
                                            onSelectVideo(item)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (allShorts.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)
                        ) {
                            Text(
                                text = "Shorts",
                                color = NothingColors.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Все",
                                color = NothingColors.TextSecondary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable { selectTab("shorts") }
                            )
                        }
                    }
                    val homeShortsPreview = allShorts.take(9)
                    val rows = homeShortsPreview.chunked(3)
                    itemsIndexed(rows) { rowIdx, rowItems ->
                        ShortsGridRow(
                            rowItems = rowItems,
                            baseIndex = rowIdx * 3,
                            progressMap = progressMap,
                            onSelectIndex = { clickedIdx -> onOpenShorts(allShorts, clickedIdx) }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }

                if (allVideos.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)
                        ) {
                            Text(
                                text = "Видео",
                                color = NothingColors.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Все",
                                color = NothingColors.TextSecondary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable { selectTab("videos") }
                            )
                        }
                    }
                    items(allVideos.take(10), key = { "hv_${it.id}" }) { video ->
                        val key = WatchHistoryManager.canonicalKey(video.url)
                        val ruMeta = remember(video.metaText) { localizeChannelTextRu(video.metaText) }
                        val ruDur = remember(video.durationText) { localizeChannelTextRu(video.durationText) }
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            NothingWatchedVideoCard(
                                title = video.title,
                                channel = video.channel,
                                meta = ruMeta,
                                duration = ruDur,
                                thumbnailUrl = video.thumbnailUrl,
                                avatarUrl = video.avatarUrl,
                                isLive = video.isLive,
                                watchProgress = progressMap[key] ?: 0f,
                                videoUrl = video.url,
                                onClick = { onSelectVideo(video) }
                            )
                        }
                    }
                }
            } else {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        com.nothingtube.app.ui.components.SmoothSegmentedControl(
                            options = listOf("new" to "Новые", "popular" to "Популярные", "old" to "Старые"),
                            selectedId = sortMode,
                            onSelect = { sortMode = it }
                        )
                    }
                }

                if (activeListSorted.isEmpty()) {
                    item {
                        Text(
                            text = "В этом разделе пока нет видео",
                            color = NothingColors.TextMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                } else if (activeTabKey == "shorts") {
                    val rows = activeListSorted.chunked(3)
                    itemsIndexed(rows) { rowIdx, rowItems ->
                        ShortsGridRow(
                            rowItems = rowItems,
                            baseIndex = rowIdx * 3,
                            progressMap = progressMap,
                            onSelectIndex = { clickedIdx -> onOpenShorts(activeListSorted, clickedIdx) }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                } else {
                    items(activeListSorted, key = { "tv_${it.id}" }) { video ->
                        val key = WatchHistoryManager.canonicalKey(video.url)
                        val ruMeta = remember(video.metaText) { localizeChannelTextRu(video.metaText) }
                        val ruDur = remember(video.durationText) { localizeChannelTextRu(video.durationText) }
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            NothingWatchedVideoCard(
                                title = video.title,
                                channel = video.channel,
                                meta = ruMeta,
                                duration = ruDur,
                                thumbnailUrl = video.thumbnailUrl,
                                avatarUrl = video.avatarUrl,
                                isLive = video.isLive,
                                watchProgress = progressMap[key] ?: 0f,
                                videoUrl = video.url,
                                onClick = { onSelectVideo(video) }
                            )
                        }
                    }
                }

                if (isLoadingMore) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            NothingSkeletonCard()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForYouShortCard(
    item: VideoCardItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(146.dp)
            .aspectRatio(9f / 15.5f)
            .clip(RoundedCornerShape(14.dp))
            .background(NothingColors.SurfaceElevated)
            .clickable(onClick = onClick)
    ) {
        if (!item.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Transparent, Color(0xCC000000))
                    )
                )
        )
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(18.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text(
                text = item.title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val viewsTxt = remember(item.viewCount, item.metaText) {
                localizeChannelTextRu(YouTubeRepository.formatShortGridViews(item.viewCount, item.metaText))
            }
            if (viewsTxt.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = viewsTxt,
                    color = Color(0xFFE0E0E0),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShortsGridRow(
    rowItems: List<VideoCardItem>,
    baseIndex: Int,
    progressMap: Map<String, Float>,
    onSelectIndex: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        for (col in 0 until 3) {
            val item = rowItems.getOrNull(col)
            if (item != null) {
                val prog = progressMap[WatchHistoryManager.canonicalKey(item.url)] ?: 0f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(9f / 16f)
                        .background(NothingColors.SurfaceElevated)
                        .clickable { onSelectIndex(baseIndex + col) }
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x22000000), Color.Transparent, Color(0xBF000000))
                                )
                            )
                    )
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(16.dp)
                    )
                    val viewsTxt = remember(item.viewCount, item.metaText) {
                        localizeChannelTextRu(YouTubeRepository.formatShortGridViews(item.viewCount, item.metaText))
                    }
                    if (viewsTxt.isNotBlank()) {
                        Text(
                            text = viewsTxt,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 6.dp, end = 6.dp, bottom = if (prog > 0.01f) 8.dp else 6.dp)
                        )
                    }
                    if (prog > 0.01f) {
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
                                    .fillMaxWidth(prog.coerceIn(0.05f, 1f))
                                    .background(NothingColors.Red)
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
