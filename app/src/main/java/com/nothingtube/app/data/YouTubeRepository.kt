package com.nothingtube.app.data

import android.util.LruCache
import androidx.media3.common.MimeTypes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.util.Collections
import java.util.Locale

@androidx.compose.runtime.Immutable
data class VideoCardItem(
    val id: String,
    val url: String,
    val title: String,
    val channel: String,
    val avatarUrl: String?,
    val thumbnailUrl: String?,
    val durationText: String,
    val metaText: String,
    val isLive: Boolean,
    val channelUrl: String? = null,
    val viewCount: Long = -1L,
    val isShort: Boolean = false
)

data class FeedPageResult(
    val items: List<VideoCardItem>,
    val nextPage: Page?,
    val query: String
)

@androidx.compose.runtime.Immutable
data class VideoQualityOption(
    val label: String,
    val height: Int,
    val videoUrl: String,
    val audioUrl: String?,
    val isVideoOnly: Boolean,
    val isMp4: Boolean = true,
    val isHls: Boolean = false,
    val userAgent: String = NetworkClient.USER_AGENT
)

@androidx.compose.runtime.Immutable
data class SubtitleOption(
    val label: String,
    val languageTag: String,
    val url: String,
    val mimeType: String,
    val isAuto: Boolean
)

data class StreamDetails(
    val url: String,
    val title: String,
    val channel: String,
    val avatarUrl: String?,
    val metaText: String,
    val hlsUrl: String?,
    val streamUserAgent: String = NetworkClient.USER_AGENT,
    val qualities: List<VideoQualityOption>,
    val subtitles: List<SubtitleOption>,
    val related: List<VideoCardItem>,
    val description: String = "",
    val channelUrl: String? = null,
    val likeCount: Long = -1L
)

@androidx.compose.runtime.Immutable
data class ChannelTabOption(
    val title: String,
    val contentFilter: String,
    val handler: ListLinkHandler
)

data class ChannelDetails(
    val url: String,
    val name: String,
    val handle: String,
    val avatarUrl: String?,
    val bannerUrl: String?,
    val subscribersText: String,
    val subscribersShort: String,
    val primaryLinkLabel: String?,
    val primaryLinkUrl: String?,
    val description: String,
    val tabs: List<ChannelTabOption>,
    val homeVideos: List<VideoCardItem>,
    val homeShorts: List<VideoCardItem>,
    val videosNextPage: Page?,
    val shortsNextPage: Page?
)

data class ChannelTabPage(
    val items: List<VideoCardItem>,
    val nextPage: Page?
)

object YouTubeRepository {
    @Volatile
    private var initialized = false

    @Volatile
    private var lastDirectFailureAt: Long = 0L

    @Volatile
    private var consecutiveDirectFailures: Int = 0

    private val streamCache = LruCache<String, Pair<Long, StreamDetails>>(64)
    private val inFlightStreams = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.CompletableDeferred<StreamDetails?>>()
    private val shortsQueries = listOf("#shorts", "#shorts приколы", "#shorts майнкрафт", "#shorts игры", "#shorts топ")
    @Volatile private var diskCachePrefs: android.content.SharedPreferences? = null
    @Volatile private var appContext: android.content.Context? = null

    @Volatile var lastStreamSource: String = "—"
    @Volatile var lastStreamLoadMs: Long = 0L

    fun initStreamCache(context: android.content.Context) {
        appContext = context.applicationContext
        if (diskCachePrefs == null) {
            diskCachePrefs = context.applicationContext.getSharedPreferences("nothingtube_stream_cache_v1", android.content.Context.MODE_PRIVATE)
        }
    }

    private fun isUrlExpired(url: String): Boolean {
        val idx = url.indexOf("expire=")
        if (idx < 0) return false
        val start = idx + 7
        var end = start
        while (end < url.length && url[end].isDigit()) end++
        val expSec = url.substring(start, end).toLongOrNull() ?: return false
        return expSec <= (System.currentTimeMillis() / 1000L) + 180L
    }

    private fun saveToDiskCache(videoUrl: String, details: StreamDetails) {
        val sp = diskCachePrefs ?: return
        val key = InnerTubeFallback.extractVideoId(videoUrl) ?: return
        try {
            val qArr = org.json.JSONArray()
            details.qualities.take(10).forEach { q ->
                qArr.put(org.json.JSONObject().apply {
                    put("l", q.label)
                    put("h", q.height)
                    put("v", q.videoUrl)
                    put("a", q.audioUrl ?: "")
                    put("vo", q.isVideoOnly)
                    put("m", q.isMp4)
                    put("hl", q.isHls)
                    put("ua", q.userAgent)
                })
            }
            val sArr = org.json.JSONArray()
            details.subtitles.take(8).forEach { s ->
                sArr.put(org.json.JSONObject().apply {
                    put("l", s.label)
                    put("lg", s.languageTag)
                    put("u", s.url)
                    put("mt", s.mimeType)
                    put("au", s.isAuto)
                })
            }
            val obj = org.json.JSONObject().apply {
                put("ts", System.currentTimeMillis())
                put("url", details.url)
                put("title", details.title)
                put("ch", details.channel)
                put("av", details.avatarUrl ?: "")
                put("mt", details.metaText)
                put("hls", details.hlsUrl ?: "")
                put("ua", details.streamUserAgent)
                put("desc", details.description.take(2500))
                put("chUrl", details.channelUrl ?: "")
                put("lk", details.likeCount)
                put("qs", qArr)
                put("ss", sArr)
            }
            val all = sp.all
            val ed = sp.edit()
            if (all.size > 24) {
                all.keys.take(all.size - 18).forEach { ed.remove(it) }
            }
            ed.putString("s_$key", obj.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    private fun loadFromDiskCache(videoUrl: String): StreamDetails? {
        val sp = diskCachePrefs ?: return null
        val key = InnerTubeFallback.extractVideoId(videoUrl) ?: return null
        val raw = sp.getString("s_$key", null) ?: return null
        return try {
            val o = org.json.JSONObject(raw)
            val ts = o.optLong("ts", 0L)
            if (System.currentTimeMillis() - ts > 35 * 60_000L) {
                sp.edit().remove("s_$key").apply()
                return null
            }
            val qArr = o.optJSONArray("qs") ?: return null
            val qs = ArrayList<VideoQualityOption>(qArr.length())
            for (i in 0 until qArr.length()) {
                val qi = qArr.optJSONObject(i) ?: continue
                val vUrl = qi.optString("v", "")
                if (vUrl.isBlank() || isUrlExpired(vUrl)) continue
                val aUrl = qi.optString("a", "").takeIf { it.isNotBlank() && !isUrlExpired(it) }
                val isVo = qi.optBoolean("vo", false)
                if (isVo && aUrl == null) continue
                qs.add(VideoQualityOption(qi.optString("l"), qi.optInt("h"), vUrl, aUrl, isVo, qi.optBoolean("m", true), qi.optBoolean("hl", false), qi.optString("ua", NetworkClient.USER_AGENT)))
            }
            val hls = o.optString("hls", "").takeIf { it.isNotBlank() && !isUrlExpired(it) }
            if (qs.isEmpty() && hls == null) {
                sp.edit().remove("s_$key").apply()
                return null
            }
            val sArr = o.optJSONArray("ss")
            val subs = ArrayList<SubtitleOption>()
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val si = sArr.optJSONObject(i) ?: continue
                    val su = si.optString("u", "")
                    if (su.isNotBlank()) subs.add(SubtitleOption(si.optString("l"), si.optString("lg"), su, si.optString("mt", MimeTypes.TEXT_VTT), si.optBoolean("au", false)))
                }
            }
            StreamDetails(
                url = o.optString("url", videoUrl),
                title = o.optString("title", ""),
                channel = o.optString("ch", ""),
                avatarUrl = o.optString("av", "").takeIf { it.isNotBlank() },
                metaText = o.optString("mt", ""),
                hlsUrl = hls,
                streamUserAgent = o.optString("ua", NetworkClient.USER_AGENT),
                qualities = qs,
                subtitles = subs,
                related = emptyList(),
                description = o.optString("desc", ""),
                channelUrl = o.optString("chUrl", "").takeIf { it.isNotBlank() },
                likeCount = o.optLong("lk", -1L)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun clearStreamCache() {
        synchronized(streamCache) { streamCache.evictAll() }
        FastStartByteCache.clear()
        InnerTubeFallback.clearVerifiedHosts()
        try { diskCachePrefs?.edit()?.clear()?.apply() } catch (_: Throwable) {}
        lastDirectFailureAt = 0L
        consecutiveDirectFailures = 0
        NetworkClient.log("Кэш потоков очищен")
    }

    fun invalidateStream(videoUrl: String) {
        if (videoUrl.isBlank()) return
        synchronized(streamCache) { streamCache.remove(videoUrl) }
        InnerTubeFallback.extractVideoId(videoUrl)?.let { key ->
            try { diskCachePrefs?.edit()?.remove("s_$key")?.apply() } catch (_: Throwable) {}
        }
    }

    fun getStreamCacheSize(): Int = synchronized(streamCache) { streamCache.size() }

    fun shouldStartWebImmediately(): Boolean {
        val ts = lastDirectFailureAt
        return ts > 0L && consecutiveDirectFailures >= 1 && (System.currentTimeMillis() - ts) < 1_500_000L
    }

    fun resetDirectFailureHint() {
        lastDirectFailureAt = 0L
        consecutiveDirectFailures = 0
        InnerTubeFallback.clearVerifiedHosts()
    }

    fun ensureInitialized() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    NewPipe.init(
                        OkHttpDownloader(),
                        Localization("ru", "RU"),
                        ContentCountry("RU")
                    )
                    initialized = true
                    NetworkClient.log("NewPipeExtractor инициализирован")
                }
            }
        }
    }

    fun queryForCategory(category: String): String = when (category) {
        "ТЕХНО" -> "обзор смартфонов технологии"
        "МУЗЫКА" -> "новая музыка клипы"
        "ИГРЫ" -> "игры геймплей обзор"
        "ДИЗАЙН" -> "nothing phone дизайн обзор"
        else -> "интересные видео ютуб"
    }

    suspend fun loadFeed(query: String): FeedPageResult = withTimeout(22_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            // Если открыты РЕКОМЕНДАЦИИ без входа в Google — подмешиваем реальные рекомендации по истории просмотров
            if (query == queryForCategory("РЕКОМЕНДАЦИИ")) {
                val hist = WatchHistoryManager.history.value
                if (hist.isNotEmpty()) {
                    val personalized = ArrayList<VideoCardItem>()
                    val seen = HashSet<String>()
                    for (entry in hist.take(2)) {
                        try {
                            val rel = YouTubeAccountApi.fetchRelatedVideos(entry.video.url)
                            for (it in rel.items) {
                                if (!it.isShort && seen.add(WatchHistoryManager.canonicalKey(it.url))) {
                                    personalized.add(it)
                                }
                            }
                        } catch (_: Throwable) {
                        }
                    }
                    if (personalized.size >= 6) {
                        return@withContext FeedPageResult(
                            items = personalized.shuffled().take(24),
                            nextPage = null,
                            query = query
                        )
                    }
                }
            }
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            val page = extractor.initialPage
            FeedPageResult(
                items = mapItems(page.items),
                nextPage = page.nextPage,
                query = query
            )
        }
    }

    suspend fun loadMore(query: String, nextPage: Page): FeedPageResult = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            val page = extractor.getPage(nextPage)
            FeedPageResult(
                items = mapItems(page.items),
                nextPage = page.nextPage,
                query = query
            )
        }
    }

    fun isStrictShort(item: VideoCardItem): Boolean {
        if (item.isLive) return false
        val isShortsUrl = item.url.contains("/shorts/", ignoreCase = true)
        val dur = item.durationText.trim()
        if (dur.isNotEmpty() && !dur.equals("SHORTS", ignoreCase = true)) {
            val parts = dur.split(":").mapNotNull { it.toIntOrNull() }
            if (parts.size >= 3) return false
            if (parts.size == 2) {
                val totalSec = parts[0] * 60 + parts[1]
                val maxAllowed = if (isShortsUrl) 185 else 65
                return totalSec in 1..maxAllowed
            }
        }
        return isShortsUrl || item.isShort
    }

    suspend fun loadShortsFeed(seedIndex: Int = 0): FeedPageResult = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val collected = ArrayList<VideoCardItem>()
            val seen = HashSet<String>()
            var lastNext: Page? = null
            var usedQuery = shortsQueries[seedIndex.coerceAtLeast(0) % shortsQueries.size]
            for (attempt in 0 until 3) {
                val q = shortsQueries[(seedIndex.coerceAtLeast(0) + attempt) % shortsQueries.size]
                try {
                    val extractor = ServiceList.YouTube.getSearchExtractor(q)
                    extractor.fetchPage()
                    val page = extractor.initialPage
                    val onlyShorts = mapItems(page.items).filter { isStrictShort(it) }
                    for (sh in onlyShorts) {
                        if (seen.add(WatchHistoryManager.canonicalKey(sh.url))) {
                            collected.add(sh.copy(isShort = true))
                        }
                    }
                    if (onlyShorts.isNotEmpty()) {
                        lastNext = page.nextPage
                        usedQuery = q
                    }
                    if (collected.size >= 6) break
                } catch (_: Throwable) {
                }
            }
            FeedPageResult(
                items = collected,
                nextPage = lastNext,
                query = usedQuery
            )
        }
    }

    suspend fun loadMoreShortsFeed(query: String, nextPage: Page): FeedPageResult = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            val page = extractor.getPage(nextPage)
            val onlyShorts = mapItems(page.items).filter { isStrictShort(it) }
            FeedPageResult(
                items = onlyShorts.map { it.copy(isShort = true) },
                nextPage = page.nextPage,
                query = query
            )
        }
    }

    suspend fun loadChannel(
        channelUrl: String?,
        channelName: String,
        sourceVideoUrl: String? = null
    ): ChannelDetails = withTimeout(26_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val resolvedUrl = resolveChannelUrl(channelUrl, channelName, sourceVideoUrl)
                ?: throw IllegalStateException("Не удалось найти канал «$channelName»")

            val info = ChannelInfo.getInfo(ServiceList.YouTube, resolvedUrl)
            val avatar = info.avatars.maxByOrNull { it.width }?.url ?: info.avatars.lastOrNull()?.url
            val banner = info.banners.maxByOrNull { it.width }?.url ?: info.banners.lastOrNull()?.url
            val cleanDesc = cleanHtmlDescription(info.description)

            val supportedOrder = listOf(
                "videos" to "Видео",
                "shorts" to "Shorts",
                "livestreams" to "Эфиры"
            )
            val tabOptions = ArrayList<ChannelTabOption>()
            for ((filterKey, label) in supportedOrder) {
                val matched = info.tabs.firstOrNull { tab ->
                    tab.contentFilters.any { it.equals(filterKey, ignoreCase = true) }
                }
                if (matched != null) {
                    tabOptions.add(ChannelTabOption(label, filterKey, matched))
                }
            }
            if (tabOptions.isEmpty() && info.tabs.isNotEmpty()) {
                val first = info.tabs.first()
                tabOptions.add(ChannelTabOption("Видео", first.contentFilters.firstOrNull() ?: "videos", first))
            }

            val videosTab = tabOptions.firstOrNull { it.contentFilter == "videos" }
            val shortsTab = tabOptions.firstOrNull { it.contentFilter == "shorts" }

            var homeVideos: List<VideoCardItem> = emptyList()
            var videosNext: Page? = null
            var homeShorts: List<VideoCardItem> = emptyList()
            var shortsNext: Page? = null

            coroutineScope {
                val vDef = async {
                    if (videosTab != null) {
                        try {
                            val ti = ChannelTabInfo.getInfo(ServiceList.YouTube, videosTab.handler)
                            Pair(
                                mapItems(ti.relatedItems, info.name, avatar, info.url, forceShort = false),
                                ti.nextPage
                            )
                        } catch (_: Throwable) {
                            Pair(emptyList<VideoCardItem>(), null)
                        }
                    } else Pair(emptyList<VideoCardItem>(), null)
                }
                val sDef = async {
                    if (shortsTab != null) {
                        try {
                            val ti = ChannelTabInfo.getInfo(ServiceList.YouTube, shortsTab.handler)
                            Pair(
                                mapItems(ti.relatedItems, info.name, avatar, info.url, forceShort = true),
                                ti.nextPage
                            )
                        } catch (_: Throwable) {
                            Pair(emptyList<VideoCardItem>(), null)
                        }
                    } else Pair(emptyList<VideoCardItem>(), null)
                }
                val vr = vDef.await()
                val sr = sDef.await()
                homeVideos = vr.first
                videosNext = vr.second
                homeShorts = sr.first
                shortsNext = sr.second
            }

            val handleFromUrl = Regex("/(@[^/?]+)").find(info.url)?.groupValues?.get(1)
            val handle = handleFromUrl ?: ("@" + info.name.ifBlank { channelName }.replace(Regex("\\s+"), "").take(22))

            val linkMatch = Regex("(https?://[^\\s<>()]+|www\\.[^\\s<>()]+)").find(cleanDesc)?.value
            val cleanLinkUrl = linkMatch?.trimEnd('.', ',', ')', ']', '!', '?', ';')?.let {
                if (it.startsWith("www.", ignoreCase = true)) "https://$it" else it
            }
            val cleanLinkLabel = cleanLinkUrl
                ?.removePrefix("https://")
                ?.removePrefix("http://")
                ?.removePrefix("www.")
                ?.trimEnd('/')
                ?.take(34)

            ChannelDetails(
                url = info.url.ifBlank { resolvedUrl },
                name = info.name.ifBlank { channelName },
                handle = handle,
                avatarUrl = avatar,
                bannerUrl = banner,
                subscribersText = formatSubscribers(info.subscriberCount),
                subscribersShort = formatSubscribersShort(info.subscriberCount),
                primaryLinkLabel = cleanLinkLabel,
                primaryLinkUrl = cleanLinkUrl,
                description = cleanDesc,
                tabs = tabOptions,
                homeVideos = homeVideos,
                homeShorts = homeShorts,
                videosNextPage = videosNext,
                shortsNextPage = shortsNext
            )
        }
    }

    suspend fun loadChannelTab(
        tab: ChannelTabOption,
        fallbackChannel: String? = null,
        fallbackAvatar: String? = null,
        fallbackChannelUrl: String? = null
    ): ChannelTabPage = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val tabInfo = ChannelTabInfo.getInfo(ServiceList.YouTube, tab.handler)
            val forceShort = tab.contentFilter.equals("shorts", ignoreCase = true)
            ChannelTabPage(
                items = mapItems(tabInfo.relatedItems, fallbackChannel, fallbackAvatar, fallbackChannelUrl, forceShort),
                nextPage = tabInfo.nextPage
            )
        }
    }

    suspend fun loadMoreChannelTab(
        tab: ChannelTabOption,
        nextPage: Page,
        fallbackChannel: String? = null,
        fallbackAvatar: String? = null,
        fallbackChannelUrl: String? = null
    ): ChannelTabPage = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val more = ChannelTabInfo.getMoreItems(ServiceList.YouTube, tab.handler, nextPage)
            val forceShort = tab.contentFilter.equals("shorts", ignoreCase = true)
            ChannelTabPage(
                items = mapItems(more.items, fallbackChannel, fallbackAvatar, fallbackChannelUrl, forceShort),
                nextPage = more.nextPage
            )
        }
    }

    private fun resolveChannelUrl(channelUrl: String?, channelName: String, sourceVideoUrl: String?): String? {
        if (!channelUrl.isNullOrBlank()) return channelUrl.trim()
        if (!sourceVideoUrl.isNullOrBlank() && !sourceVideoUrl.startsWith("file://")) {
            try {
                val info = StreamInfo.getInfo(ServiceList.YouTube, sourceVideoUrl)
                if (!info.uploaderUrl.isNullOrBlank()) return info.uploaderUrl
            } catch (_: Throwable) {
            }
        }
        if (channelName.isNotBlank()) {
            try {
                val search = ServiceList.YouTube.getSearchExtractor(channelName)
                search.fetchPage()
                val items = search.initialPage.items
                val exact = items.filterIsInstance<ChannelInfoItem>().firstOrNull { !it.url.isNullOrBlank() }
                if (exact != null) return exact.url
                val fromVideo = items.filterIsInstance<StreamInfoItem>().firstOrNull {
                    !it.uploaderUrl.isNullOrBlank() && it.uploaderName.equals(channelName, ignoreCase = true)
                } ?: items.filterIsInstance<StreamInfoItem>().firstOrNull { !it.uploaderUrl.isNullOrBlank() }
                if (fromVideo != null) return fromVideo.uploaderUrl
            } catch (_: Throwable) {
            }
        }
        return null
    }

    private val prefetchScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val prefetchInFlight = Collections.synchronizedSet(HashSet<String>())

    fun getCachedStream(videoUrl: String): StreamDetails? {
        val entry = synchronized(streamCache) { streamCache.get(videoUrl) }
        if (entry != null && System.currentTimeMillis() - entry.first < 30 * 60_000L) {
            val sample = entry.second.qualities.firstOrNull()?.videoUrl ?: entry.second.hlsUrl
            if (sample == null || !isUrlExpired(sample)) return entry.second
        }
        val fromDisk = loadFromDiskCache(videoUrl)
        if (fromDisk != null) {
            synchronized(streamCache) { streamCache.put(videoUrl, Pair(System.currentTimeMillis(), fromDisk)) }
            return fromDisk
        }
        return null
    }

    private fun pickPreferredDirectQuality(details: StreamDetails): VideoQualityOption? {
        val vids = details.qualities.filter { !it.isHls && it.height >= 144 }
        if (vids.isEmpty()) return null
        val ctx = appContext
        val prefH = if (ctx != null) AppSettings.getPreferredQualityHeight(ctx) else 0
        val isWifi = ctx == null || AppSettings.isWifiConnected(ctx)
        val targetH = if (prefH > 0) prefH else if (isWifi) 1080 else 720
        return vids.firstOrNull { it.height <= targetH } ?: vids.lastOrNull() ?: vids.firstOrNull()
    }

    fun warmStartBytesAsync(details: StreamDetails, force: Boolean = false) {
        if (AppSettings.liteModeEnabled.value && !force) return
        val targetQ = pickPreferredDirectQuality(details) ?: return
        val isWifi = appContext?.let { AppSettings.isWifiConnected(it) } ?: true
        val videoBytes = if (isWifi) 393_216 else 262_144
        prefetchScope.launch {
            FastStartByteCache.preloadPrefix(targetQ.videoUrl, targetQ.userAgent, videoBytes, force = force)
        }
        val audioUrl = targetQ.audioUrl
        if (targetQ.isVideoOnly && !audioUrl.isNullOrBlank()) {
            prefetchScope.launch {
                FastStartByteCache.preloadPrefix(audioUrl, targetQ.userAgent, 98_304, force = force)
            }
        }
    }

    fun prefetchStreamAsync(videoUrl: String) {
        if (videoUrl.isBlank() || videoUrl.startsWith("file://")) return
        val existing = getCachedStream(videoUrl)
        if (existing != null) {
            warmStartBytesAsync(existing, force = false)
            return
        }
        if (shouldStartWebImmediately() || DevModeManager.forceWebPlayer.value) return
        val deferred = kotlinx.coroutines.CompletableDeferred<StreamDetails?>()
        if (inFlightStreams.putIfAbsent(videoUrl, deferred) != null) return
        if (!prefetchInFlight.add(videoUrl)) {
            inFlightStreams.remove(videoUrl, deferred)
            deferred.complete(null)
            return
        }
        prefetchScope.launch {
            var resolved: StreamDetails? = null
            try {
                ensureInitialized()
                val fast = withTimeoutOrNull(4_800L) {
                    InnerTubeFallback.fetchStreamDetailsFast(videoUrl)
                }
                if (fast != null && fast.qualities.any { it.height >= 480 }) {
                    synchronized(streamCache) { streamCache.put(videoUrl, Pair(System.currentTimeMillis(), fast)) }
                    saveToDiskCache(videoUrl, fast)
                    resolved = fast
                    warmStartBytesAsync(fast, force = false)
                }
            } catch (_: Throwable) {
            } finally {
                deferred.complete(resolved)
                inFlightStreams.remove(videoUrl, deferred)
                prefetchInFlight.remove(videoUrl)
            }
        }
    }

    suspend fun loadStreamDetails(videoUrl: String, forceRefresh: Boolean = false): StreamDetails {
        val startedMs = System.currentTimeMillis()
        val vid = InnerTubeFallback.extractVideoId(videoUrl) ?: videoUrl.takeLast(11)
        if (forceRefresh) {
            resetDirectFailureHint()
        } else {
            getCachedStream(videoUrl)?.let {
                lastStreamSource = "Кэш"
                lastStreamLoadMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                warmStartBytesAsync(it, force = true)
                return it
            }
            inFlightStreams[videoUrl]?.let { pending ->
                val awaited = withTimeoutOrNull(3_400L) { pending.await() }
                if (awaited != null) {
                    lastDirectFailureAt = 0L
                    consecutiveDirectFailures = 0
                    lastStreamSource = "Предзагрузка"
                    lastStreamLoadMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                    NetworkClient.log("Поток $vid OK: Предзагрузка (${lastStreamLoadMs} мс)")
                    warmStartBytesAsync(awaited, force = true)
                    return awaited
                }
            }
        }
        ensureInitialized()
        val raceTimeoutMs = if (forceRefresh) 4_500L else 1_750L
        var stage1Err: String? = null
        val innerFailedSignal = kotlinx.coroutines.CompletableDeferred<Unit>()
        val winner = withTimeoutOrNull(raceTimeoutMs) {
            coroutineScope {
                val ch = Channel<Pair<String, StreamDetails>?>(2)
                val jInner = launch(Dispatchers.IO) {
                    try {
                        val res = InnerTubeFallback.fetchStreamDetailsFast(videoUrl)
                        ch.trySend("InnerTube (${InnerTubeFallback.lastWorkingProfileLabel ?: "Direct"})" to res)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        stage1Err = t.message
                        innerFailedSignal.complete(Unit)
                        NetworkClient.log("Гонка InnerTube ($vid): ${t.message ?: t.javaClass.simpleName}")
                        ch.trySend(null)
                    }
                }
                val jBackup = launch(Dispatchers.IO) {
                    try {
                        val waitMs = if (InnerTubeFallback.isBotCheckActive()) 0L else 450L
                        if (waitMs > 0L) withTimeoutOrNull(waitMs) { innerFailedSignal.await() }
                        val res = raceBackupProviders(videoUrl)
                        ch.trySend(if (res != null) "Гонка (NewPipe/Invidious)" to res else null)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        NetworkClient.log("Гонка Резерв ($vid): ${t.message ?: t.javaClass.simpleName}")
                        ch.trySend(null)
                    }
                }
                var acc: Pair<String, StreamDetails>? = null
                try {
                    for (i in 0 until 2) {
                        val item = ch.receive()
                        if (item != null) {
                            val (src, det) = item
                            val hasHd = det.qualities.any { it.height >= 480 } || !det.hlsUrl.isNullOrBlank()
                            if (hasHd) {
                                jInner.cancel()
                                jBackup.cancel()
                                return@coroutineScope src to (mergeDetails(det, acc?.second) ?: det)
                            }
                            acc = src to (mergeDetails(det, acc?.second) ?: det)
                        }
                    }
                } finally {
                    jInner.cancel()
                    jBackup.cancel()
                    ch.close()
                }
                acc
            }
        }
        if (winner != null && (winner.second.qualities.isNotEmpty() || !winner.second.hlsUrl.isNullOrBlank())) {
            lastDirectFailureAt = 0L
            consecutiveDirectFailures = 0
            lastStreamSource = winner.first
            lastStreamLoadMs = System.currentTimeMillis() - startedMs
            NetworkClient.log("Поток $vid OK: $lastStreamSource (${lastStreamLoadMs} мс)")
            synchronized(streamCache) { streamCache.put(videoUrl, Pair(System.currentTimeMillis(), winner.second)) }
            saveToDiskCache(videoUrl, winner.second)
            warmStartBytesAsync(winner.second, force = true)
            return winner.second
        }

        consecutiveDirectFailures++
        lastDirectFailureAt = System.currentTimeMillis()
        lastStreamSource = "Fallback -> WebView"
        lastStreamLoadMs = System.currentTimeMillis() - startedMs
        val msg = stage1Err ?: "Потоки заблокированы на текущем VPN-сервере"
        NetworkClient.log("Поток $vid сбой (${lastStreamLoadMs} мс): $msg -> WebView")
        throw IllegalStateException("$msg (попробуй сменить сервер VPN или нажми Повторить)")
    }

    suspend fun loadDownloadQualities(videoUrl: String, forceRefresh: Boolean = false): List<VideoQualityOption> {
        if (!forceRefresh) {
            val cached = getCachedStream(videoUrl)
            if (cached != null && cached.qualities.any { it.height >= 720 }) {
                return cached.qualities
            }
        }
        ensureInitialized()
        val merged = coroutineScope {
            val ch = Channel<StreamDetails?>(2)
            val j1 = launch(Dispatchers.IO) {
                val r = try {
                    withTimeoutOrNull(6_500L) { InnerTubeFallback.fetchStreamDetailsFast(videoUrl) }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                ch.trySend(r)
            }
            val j2 = launch(Dispatchers.IO) {
                val r = try {
                    withTimeoutOrNull(9_000L) { raceBackupProviders(videoUrl) }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                ch.trySend(r)
            }
            var acc: StreamDetails? = null
            try {
                for (i in 0 until 2) {
                    val item = ch.receive()
                    if (item != null) {
                        acc = mergeDetails(item, acc)
                        if (acc != null && acc.qualities.any { it.height >= 720 }) {
                            j1.cancel()
                            j2.cancel()
                            return@coroutineScope acc
                        }
                    }
                }
            } finally {
                j1.cancel()
                j2.cancel()
                ch.close()
            }
            acc
        }
        if (merged != null && merged.qualities.isNotEmpty()) {
            val combined = mergeDetails(merged, getCachedStream(videoUrl)) ?: merged
            if (combined.qualities.any { it.height >= 480 }) {
                synchronized(streamCache) { streamCache.put(videoUrl, Pair(System.currentTimeMillis(), combined)) }
            }
            return combined.qualities
        }
        return getCachedStream(videoUrl)?.qualities.orEmpty()
    }

    private fun mergeDetails(primary: StreamDetails?, secondary: StreamDetails?): StreamDetails? {
        if (primary == null) return secondary
        if (secondary == null) return primary
        val map = LinkedHashMap<Int, VideoQualityOption>()
        fun putBest(q: VideoQualityOption) {
            val prev = map[q.height]
            if (prev == null) {
                map[q.height] = q
            } else if (prev.isHls && !q.isHls) {
                map[q.height] = q
            } else if (!prev.isMp4 && q.isMp4 && prev.isHls == q.isHls) {
                map[q.height] = q
            }
        }
        for (q in primary.qualities) { putBest(q) }
        for (q in secondary.qualities) { putBest(q) }
        return primary.copy(
            title = primary.title.ifBlank { secondary.title },
            channel = primary.channel.ifBlank { secondary.channel },
            metaText = primary.metaText.ifBlank { secondary.metaText },
            hlsUrl = primary.hlsUrl ?: secondary.hlsUrl,
            qualities = map.values.sortedByDescending { it.height },
            subtitles = if (primary.subtitles.isNotEmpty()) primary.subtitles else secondary.subtitles,
            related = if (primary.related.isNotEmpty()) primary.related else secondary.related,
            description = primary.description.ifBlank { secondary.description },
            channelUrl = primary.channelUrl ?: secondary.channelUrl,
            likeCount = if (primary.likeCount >= 0L) primary.likeCount else secondary.likeCount
        )
    }

    private suspend fun raceBackupProviders(videoUrl: String): StreamDetails? = coroutineScope {
        val ch = Channel<StreamDetails?>(2)
        val errors = Collections.synchronizedList(ArrayList<String>())

        val invJob = launch(Dispatchers.IO) {
            try {
                ch.trySend(InvidiousFallback.fetchStreamDetailsFast(videoUrl))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errors.add("Invidious: ${t.message ?: t.javaClass.simpleName}")
                ch.trySend(null)
            }
        }

        val npJob = launch(Dispatchers.IO) {
            try {
                val np = tryNewPipeFast(videoUrl)
                ch.trySend(np)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                errors.add("NewPipe: ${t.message ?: t.javaClass.simpleName}")
                ch.trySend(null)
            }
        }

        try {
            for (i in 0 until 2) {
                val res = ch.receive()
                if (res != null && (res.qualities.isNotEmpty() || !res.hlsUrl.isNullOrBlank())) {
                    invJob.cancel()
                    npJob.cancel()
                    return@coroutineScope res
                }
            }
        } finally {
            invJob.cancel()
            npJob.cancel()
            ch.close()
        }
        null
    }

    private fun tryNewPipeFast(videoUrl: String): StreamDetails? {
        val useAuth = YouTubeAuthManager.isLoggedIn()
        return try {
            OkHttpDownloader.allowAuthInjection.set(useAuth)
            val rawNp = loadViaNewPipe(videoUrl)
            val sample = rawNp.qualities.firstOrNull { it.height in 360..1080 } ?: rawNp.qualities.firstOrNull()
            if (sample != null) {
                val ok = DevModeManager.skipStreamProbe.value || NothingDpiProxy.isVpnActive.value || (
                    InnerTubeFallback.isStreamReachable(sample.videoUrl, sample.userAgent, sample.isHls) &&
                    (sample.audioUrl.isNullOrBlank() || InnerTubeFallback.isStreamReachable(sample.audioUrl, sample.userAgent, sample.isHls))
                )
                if (ok) {
                    NetworkClient.log("NewPipe: OK (${rawNp.qualities.size} кач.)")
                    return rawNp
                }
            }
            null
        } finally {
            OkHttpDownloader.allowAuthInjection.set(false)
        }
    }

    private fun loadViaNewPipe(videoUrl: String): StreamDetails {
        val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
        val ua = NetworkClient.USER_AGENT

        val bestAudio = info.audioStreams
            .filter { it.isUrl && !it.content.isNullOrBlank() }
            .sortedWith(
                compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                    val lang = it.audioLocale?.language.orEmpty()
                    val name = it.audioTrackName.orEmpty().lowercase(Locale.US)
                    val tid = it.audioTrackId.orEmpty().lowercase(Locale.US)
                    lang.equals("ru", ignoreCase = true) || tid.startsWith("ru") || name.contains("рус") || name.contains("russian")
                }.thenByDescending {
                    it.audioTrackType?.name?.equals("ORIGINAL", ignoreCase = true) == true
                }.thenByDescending {
                    it.format?.suffix.equals("m4a", ignoreCase = true)
                }.thenByDescending { it.averageBitrate }
            )
            .firstOrNull()
            ?.content

        val qualityMap = LinkedHashMap<Int, VideoQualityOption>()

        val progressive = info.videoStreams
            .filter { it.isUrl && !it.content.isNullOrBlank() }
            .sortedByDescending { it.height }

        val adaptive = info.videoOnlyStreams
            .filter { it.isUrl && !it.content.isNullOrBlank() }
            .sortedWith(
                compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> { it.height }
                    .thenByDescending { it.fps >= 50 }
                    .thenByDescending { it.fps }
                    .thenByDescending { it.format?.suffix.equals("mp4", ignoreCase = true) }
                    .thenByDescending { it.bitrate }
            )

        if (!bestAudio.isNullOrBlank()) {
            for (vs in adaptive) {
                val h = parseHeight(vs.height, vs.resolution)
                if (h > 0 && !qualityMap.containsKey(h)) {
                    qualityMap[h] = VideoQualityOption(
                        label = when { h >= 2160 -> "4K"; h >= 1440 -> "2K"; else -> "${h}P" },
                        height = h,
                        videoUrl = vs.content,
                        audioUrl = bestAudio,
                        isVideoOnly = true,
                        isMp4 = vs.format?.suffix.equals("mp4", ignoreCase = true),
                        isHls = false,
                        userAgent = ua
                    )
                }
            }
        }

        for (vs in progressive) {
            val h = parseHeight(vs.height, vs.resolution)
            if (h > 0 && !qualityMap.containsKey(h)) {
                qualityMap[h] = VideoQualityOption(
                    label = "${h}P",
                    height = h,
                    videoUrl = vs.content,
                    audioUrl = null,
                    isVideoOnly = false,
                    isMp4 = true,
                    isHls = false,
                    userAgent = ua
                )
            }
        }

        if (!bestAudio.isNullOrBlank()) {
            qualityMap[1] = VideoQualityOption(
                label = "АУДИО",
                height = 1,
                videoUrl = bestAudio,
                audioUrl = null,
                isVideoOnly = false,
                isMp4 = false,
                isHls = false,
                userAgent = ua
            )
        }

        val sortedQualities = qualityMap.values.sortedByDescending { it.height }

        val subMap = LinkedHashMap<String, SubtitleOption>()
        val rawSubs = info.subtitles
            .filter { it.isUrl && !it.content.isNullOrBlank() }
            .sortedWith(
                compareBy<org.schabi.newpipe.extractor.stream.SubtitlesStream> { it.isAutoGenerated }
                    .thenByDescending { it.format?.suffix.equals("vtt", ignoreCase = true) }
                    .thenByDescending { it.languageTag.startsWith("ru", ignoreCase = true) }
                    .thenByDescending { it.languageTag.startsWith("en", ignoreCase = true) }
            )

        for (sub in rawSubs) {
            val key = "${sub.languageTag}_${sub.isAutoGenerated}"
            if (!subMap.containsKey(key)) {
                val suffix = sub.format?.suffix?.lowercase(Locale.US) ?: ""
                val mime = when (suffix) {
                    "vtt" -> MimeTypes.TEXT_VTT
                    "ttml" -> MimeTypes.APPLICATION_TTML
                    "srt" -> MimeTypes.APPLICATION_SUBRIP
                    else -> sub.format?.mimeType ?: MimeTypes.TEXT_VTT
                }
                val baseName = sub.displayLanguageName.ifBlank { sub.languageTag.uppercase(Locale.US) }
                val label = if (sub.isAutoGenerated) "$baseName (АВТО)" else baseName
                subMap[key] = SubtitleOption(
                    label = label,
                    languageTag = sub.languageTag,
                    url = sub.content,
                    mimeType = mime,
                    isAuto = sub.isAutoGenerated
                )
            }
        }

        val views = formatViews(info.viewCount)
        val date = info.textualUploadDate ?: ""
        val meta = listOf(views, date).filter { it.isNotBlank() }.joinToString("  •  ")

        return StreamDetails(
            url = videoUrl,
            title = info.name.orEmpty(),
            channel = info.uploaderName.orEmpty(),
            avatarUrl = info.uploaderAvatars.maxByOrNull { it.width }?.url ?: info.uploaderAvatars.lastOrNull()?.url,
            metaText = meta,
            hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
            streamUserAgent = ua,
            qualities = sortedQualities,
            subtitles = subMap.values.toList(),
            related = mapItems(info.relatedItems),
            description = cleanHtmlDescription(info.description?.content),
            channelUrl = info.uploaderUrl?.takeIf { it.isNotBlank() },
            likeCount = info.likeCount
        )
    }

    private fun cleanHtmlDescription(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun mapItems(
        items: List<InfoItem>?,
        fallbackChannel: String? = null,
        fallbackAvatar: String? = null,
        fallbackChannelUrl: String? = null,
        forceShort: Boolean = false
    ): List<VideoCardItem> {
        if (items == null) return emptyList()
        val result = ArrayList<VideoCardItem>()
        for (item in items) {
            if (item is StreamInfoItem && !item.url.isNullOrBlank()) {
                val isLive = item.streamType == StreamType.LIVE_STREAM
                val isShortItem = forceShort ||
                    item.url.contains("/shorts/", ignoreCase = true) ||
                    (!isLive && item.duration in 1L..62L)
                val durationTxt = when {
                    isLive -> "ЭФИР"
                    item.duration > 0L -> formatDuration(item.duration)
                    else -> ""
                }
                val thumb = item.thumbnails.maxByOrNull { it.width }?.url ?: item.thumbnails.lastOrNull()?.url
                val avatar = item.uploaderAvatars.maxByOrNull { it.width }?.url
                    ?: item.uploaderAvatars.lastOrNull()?.url
                    ?: fallbackAvatar
                val views = formatViews(item.viewCount)
                val date = localizeRelativeDateRu(item.textualUploadDate ?: "")
                val meta = listOf(views, date).filter { it.isNotBlank() }.joinToString(" • ")
                result.add(
                    VideoCardItem(
                        id = item.url,
                        url = item.url,
                        title = item.name ?: "Без названия",
                        channel = item.uploaderName?.takeIf { it.isNotBlank() } ?: fallbackChannel ?: "YouTube",
                        avatarUrl = avatar,
                        thumbnailUrl = thumb,
                        durationText = durationTxt,
                        metaText = meta.ifBlank { "YOUTUBE" },
                        isLive = isLive,
                        channelUrl = item.uploaderUrl?.takeIf { it.isNotBlank() } ?: fallbackChannelUrl,
                        viewCount = item.viewCount,
                        isShort = isShortItem
                    )
                )
            }
        }
        return result
    }

    private fun parseHeight(height: Int, resolution: String?): Int {
        if (height > 0) return height
        val digits = resolution?.takeWhile { it.isDigit() }?.toIntOrNull()
        return digits ?: 0
    }

    internal fun formatDuration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    internal fun formatViews(count: Long): String {
        if (count < 0) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1f млрд просм.", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1f млн просм.", count / 1_000_000.0)
            count >= 10_000L -> String.format(Locale.US, "%.0f тыс. просм.", count / 1_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1f тыс. просм.", count / 1_000.0)
            else -> "$count просм."
        }
    }

    internal fun localizeRelativeDateRu(raw: String): String {
        if (raw.isBlank()) return ""
        var s = raw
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
        return s.replace(Regex("\\s{2,}"), " ").trim()
    }

    internal fun formatShortGridViews(count: Long, fallbackMeta: String): String {
        if (count < 0) {
            val candidate = fallbackMeta.substringBefore(" • ").trim()
            return if (candidate.equals("YOUTUBE", ignoreCase = true) || candidate.equals("SHORTS", ignoreCase = true)) "" else candidate
        }
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1f млрд просм.", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1f млн просм.", count / 1_000_000.0)
            count >= 10_000L -> String.format(Locale.US, "%.0f тыс. просм.", count / 1_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1f тыс. просм.", count / 1_000.0)
            else -> "$count просм."
        }
    }

    internal fun formatSubscribers(count: Long): String {
        if (count < 0) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1f МЛРД ПОДП.", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.2f МЛН ПОДП.", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.0f ТЫС. ПОДП.", count / 1_000.0)
            else -> "$count ПОДП."
        }
    }

    internal fun formatSubscribersShort(count: Long): String {
        if (count < 0) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1f млрд", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1f млн", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.0f тыс.", count / 1_000.0)
            else -> count.toString()
        }
    }
}
