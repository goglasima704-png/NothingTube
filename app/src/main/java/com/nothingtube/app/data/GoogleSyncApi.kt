package com.nothingtube.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class GoogleHomeBatch(
    val videos: List<VideoCardItem>,
    val shorts: List<VideoCardItem>,
    val continuation: String?
)

object GoogleSyncApi {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private const val WEB_CLIENT_VERSION = "2.20260901.00.00"

    private val fallbackVideoTopics = listOf(
        "интересные видео ютуб",
        "технологии гаджеты обзор",
        "игры геймплей лучшее",
        "наука факты документальное",
        "музыка новые клипы",
        "кино разбор трейлеры",
        "дизайн минимализм обзор"
    )

    private val fallbackShortsQueries = listOf(
        "#shorts тренды",
        "#shorts игры",
        "#shorts приколы",
        "#shorts факты",
        "#shorts техно",
        "#shorts майнкрафт",
        "#shorts кино",
        "#shorts топ",
        "#shorts мемы",
        "#shorts лайфхаки",
        "#shorts музыка",
        "#shorts наука"
    )

    private fun postBrowse(browseId: String?, continuation: String?): JSONObject? {
        if (!YouTubeAuthManager.isLoggedIn()) return null
        val cookie = YouTubeAuthManager.getCookieString() ?: return null
        val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com") ?: return null

        val payload = JSONObject().apply {
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject().apply {
                        put("clientName", "WEB")
                        put("clientVersion", WEB_CLIENT_VERSION)
                        put("hl", "ru")
                        put("gl", "RU")
                    }
                )
            )
            if (!continuation.isNullOrBlank()) {
                put("continuation", continuation)
            } else if (!browseId.isNullOrBlank()) {
                put("browseId", browseId)
            }
        }

        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .header("User-Agent", NetworkClient.USER_AGENT)
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("Content-Type", "application/json")
            .header("Cookie", cookie)
            .header("Authorization", hash)
            .header("Origin", "https://www.youtube.com")
            .header("X-Origin", "https://www.youtube.com")
            .header("X-Goog-AuthUser", "0")
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", WEB_CLIENT_VERSION)
            .build()

        return NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || !raw.startsWith("{")) null else JSONObject(raw)
        }
    }

    suspend fun fetchGoogleSubscriptions(): List<SubscribedChannel> {
        if (!YouTubeAuthManager.isLoggedIn()) return emptyList()
        return try {
            withTimeout(12_000L) {
                withContext(Dispatchers.IO) {
                    val collected = LinkedHashMap<String, SubscribedChannel>()
                    val browseIds = listOf("FEchannels", "FEsubscriptions")
                    for (bid in browseIds) {
                        val root = try { postBrowse(bid, null) } catch (_: Throwable) { null }
                        if (root != null) {
                            extractChannelsRecursive(root, collected, 0)
                        }
                        if (collected.size >= 12) break
                    }
                    val list = collected.values.toList()
                    if (list.isNotEmpty()) {
                        NetworkClient.log("Google подписки: загружено ${list.size}")
                    }
                    list
                }
            }
        } catch (t: Throwable) {
            NetworkClient.log("Google подписки (пропуск): ${t.javaClass.simpleName}")
            emptyList()
        }
    }

    suspend fun sendSubscriptionAction(channelUrl: String?, subscribe: Boolean): Boolean {
        if (!YouTubeAuthManager.isLoggedIn() || channelUrl.isNullOrBlank()) return false
        val channelId = Regex("channel/(UC[a-zA-Z0-9_-]+)").find(channelUrl)?.groupValues?.get(1)
            ?: return false
        return try {
            withTimeout(8_000L) {
                withContext(Dispatchers.IO) {
                    val cookie = YouTubeAuthManager.getCookieString() ?: return@withContext false
                    val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com") ?: return@withContext false
                    val endpoint = if (subscribe) {
                        "https://www.youtube.com/youtubei/v1/subscription/subscribe?prettyPrint=false"
                    } else {
                        "https://www.youtube.com/youtubei/v1/subscription/unsubscribe?prettyPrint=false"
                    }
                    val payload = JSONObject().apply {
                        put(
                            "context",
                            JSONObject().put(
                                "client",
                                JSONObject().apply {
                                    put("clientName", "WEB")
                                    put("clientVersion", WEB_CLIENT_VERSION)
                                    put("hl", "ru")
                                    put("gl", "RU")
                                }
                            )
                        )
                        put("channelIds", JSONArray().put(channelId))
                    }
                    val req = Request.Builder()
                        .url(endpoint)
                        .post(payload.toString().toRequestBody(JSON_MEDIA))
                        .header("User-Agent", NetworkClient.USER_AGENT)
                        .header("Content-Type", "application/json")
                        .header("Cookie", cookie)
                        .header("Authorization", hash)
                        .header("Origin", "https://www.youtube.com")
                        .header("X-Origin", "https://www.youtube.com")
                        .header("X-Goog-AuthUser", "0")
                        .header("X-YouTube-Client-Name", "1")
                        .header("X-YouTube-Client-Version", WEB_CLIENT_VERSION)
                        .build()
                    NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                        NetworkClient.log("Подписка ($subscribe) $channelId: HTTP ${resp.code}")
                        resp.isSuccessful
                    }
                }
            }
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun fetchGoogleHomeRecommendations(continuation: String? = null): GoogleHomeBatch? {
        if (!YouTubeAuthManager.isLoggedIn()) return null
        return try {
            withTimeout(12_000L) {
                withContext(Dispatchers.IO) {
                    val root = postBrowse(if (continuation.isNullOrBlank()) "FEwhat_to_watch" else null, continuation)
                        ?: return@withContext null
                    val videos = LinkedHashMap<String, VideoCardItem>()
                    val shorts = LinkedHashMap<String, VideoCardItem>()
                    val contHolder = arrayOfNulls<String>(1)
                    extractHomeRecursive(root, videos, shorts, contHolder, 0)
                    if (videos.isEmpty() && shorts.isEmpty()) return@withContext null
                    GoogleHomeBatch(
                        videos = videos.values.toList(),
                        shorts = shorts.values.toList(),
                        continuation = contHolder[0]
                    )
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fetchInfiniteRecommendations(
        seenKeys: Set<String>,
        step: Int,
        category: String = "РЕКОМЕНДАЦИИ",
        googleContinuation: String? = null
    ): Pair<List<VideoCardItem>, String?> {
        var nextGoogleCont = googleContinuation
        val out = ArrayList<VideoCardItem>()
        val localSeen = HashSet<String>(seenKeys)

        fun addUnique(list: List<VideoCardItem>) {
            for (item in list) {
                val k = WatchHistoryManager.canonicalKey(item.url)
                if (!item.isShort && localSeen.add(k)) {
                    out.add(item)
                }
            }
        }

        // 1. Если это РЕКОМЕНДАЦИИ и выполнен вход в Google — сначала берём реальную главную YouTube
        if (category == "РЕКОМЕНДАЦИИ" && YouTubeAuthManager.isLoggedIn() && (!googleContinuation.isNullOrBlank() || step == 0)) {
            val gBatch = fetchGoogleHomeRecommendations(googleContinuation)
            if (gBatch != null) {
                nextGoogleCont = gBatch.continuation
                addUnique(gBatch.videos)
                if (out.size >= 8) return out to nextGoogleCont
            }
        }

        // 2. Персональные рекомендации на основе твоей истории просмотров (реальные похожие ролики)
        val history = WatchHistoryManager.history.value
        if (category == "РЕКОМЕНДАЦИИ" && history.isNotEmpty()) {
            val seedIdx = step.coerceAtLeast(0) % history.size
            val seedVideo = history[seedIdx].video
            try {
                val rel = YouTubeAccountApi.fetchRelatedVideos(seedVideo.url)
                addUnique(rel.items)
            } catch (_: Throwable) {
            }
            if (out.size >= 6) return out to nextGoogleCont
        }

        // 3. Добор по подпискам пользователя, интересам из истории или по теме категории
        val subs = WatchHistoryManager.subscriptions.value
        val query = if (category == "РЕКОМЕНДАЦИИ" && subs.isNotEmpty() && step % 2 == 0) {
            val sub = subs[step.coerceAtLeast(0) % subs.size]
            "${sub.name} видео"
        } else {
            buildPersonalizedVideoQuery(category, history, step)
        }
        try {
            val page = YouTubeRepository.loadFeed(query)
            addUnique(page.items)
        } catch (_: Throwable) {
        }
        return out to nextGoogleCont
    }

    suspend fun fetchInfiniteShorts(
        seenKeys: Set<String>,
        step: Int,
        googleContinuation: String? = null
    ): Pair<List<VideoCardItem>, String?> {
        var nextGoogleCont = googleContinuation
        val out = ArrayList<VideoCardItem>()
        val localSeen = HashSet<String>(seenKeys)

        fun addShorts(list: List<VideoCardItem>) {
            for (item in list) {
                val k = WatchHistoryManager.canonicalKey(item.url)
                if (localSeen.add(k)) {
                    out.add(item.copy(isShort = true))
                }
            }
        }

        // 1. Персональные Shorts прямо из Google Home
        if (YouTubeAuthManager.isLoggedIn() && (!googleContinuation.isNullOrBlank() || step == 0)) {
            val gBatch = fetchGoogleHomeRecommendations(googleContinuation)
            if (gBatch != null) {
                nextGoogleCont = gBatch.continuation
                addShorts(gBatch.shorts)
                if (out.size >= 8) return out to nextGoogleCont
            }
        }

        // 2. Персональный запрос Shorts на основе каналов/видео, которые ты реально смотришь
        val history = WatchHistoryManager.history.value
        val query = buildPersonalizedShortsQuery(history, step)
        try {
            val res = YouTubeRepository.loadFeed(query)
            val preferShort = res.items.filter { it.isShort }.ifEmpty { res.items }
            addShorts(preferShort)
        } catch (_: Throwable) {
        }

        // 3. Если персональный запрос дал мало — подмешиваем бесконечный пул Shorts
        if (out.size < 5) {
            val fallbackQ = fallbackShortsQueries[step.coerceAtLeast(0) % fallbackShortsQueries.size]
            try {
                val res = YouTubeRepository.loadFeed(fallbackQ)
                val preferShort = res.items.filter { it.isShort }.ifEmpty { res.items }
                addShorts(preferShort)
            } catch (_: Throwable) {
            }
        }

        return out to nextGoogleCont
    }

    private fun buildPersonalizedVideoQuery(
        category: String,
        history: List<WatchHistoryEntry>,
        step: Int
    ): String {
        if (category != "РЕКОМЕНДАЦИИ") {
            val base = YouTubeRepository.queryForCategory(category)
            val modifiers = listOf("новое", "лучшее", "обзор", "2026", "топ", "интересное")
            return "$base ${modifiers[step.coerceAtLeast(0) % modifiers.size]}"
        }
        if (history.isNotEmpty()) {
            val entry = history[step.coerceAtLeast(0) % history.size].video
            val keywords = extractKeywords(entry.title)
            return if (step % 2 == 0 && entry.channel.isNotBlank() && entry.channel != "YouTube") {
                "${entry.channel} видео"
            } else if (keywords.isNotBlank()) {
                keywords
            } else {
                fallbackVideoTopics[step.coerceAtLeast(0) % fallbackVideoTopics.size]
            }
        }
        return fallbackVideoTopics[step.coerceAtLeast(0) % fallbackVideoTopics.size]
    }

    private fun buildPersonalizedShortsQuery(
        history: List<WatchHistoryEntry>,
        step: Int
    ): String {
        if (history.isNotEmpty() && step % 3 != 2) {
            val entry = history[step.coerceAtLeast(0) % history.size].video
            val kw = extractKeywords(entry.title)
            return if (step % 2 == 0 && kw.isNotBlank()) {
                "$kw #shorts"
            } else if (entry.channel.isNotBlank() && entry.channel != "YouTube") {
                "${entry.channel} #shorts"
            } else {
                fallbackShortsQueries[step.coerceAtLeast(0) % fallbackShortsQueries.size]
            }
        }
        return fallbackShortsQueries[step.coerceAtLeast(0) % fallbackShortsQueries.size]
    }

    private fun extractKeywords(title: String): String {
        val words = title
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 4 }
            .take(3)
        return words.joinToString(" ")
    }

    private fun extractChannelsRecursive(
        node: Any?,
        out: LinkedHashMap<String, SubscribedChannel>,
        depth: Int
    ) {
        if (node == null || depth > 26 || out.size >= 80) return
        when (node) {
            is JSONObject -> {
                val chObj = node.optJSONObject("channelRenderer")
                    ?: node.optJSONObject("gridChannelRenderer")
                if (chObj != null) {
                    parseChannelRenderer(chObj)?.let { ch ->
                        if (!out.containsKey(ch.key)) out[ch.key] = ch
                    }
                }
                val guideObj = node.optJSONObject("guideEntryRenderer")
                if (guideObj != null) {
                    parseGuideChannel(guideObj)?.let { ch ->
                        if (!out.containsKey(ch.key)) out[ch.key] = ch
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    extractChannelsRecursive(node.opt(k), out, depth + 1)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractChannelsRecursive(node.opt(i), out, depth + 1)
                }
            }
        }
    }

    private fun parseChannelRenderer(obj: JSONObject): SubscribedChannel? {
        val cid = obj.optString("channelId", "").trim()
        val name = extractText(obj.optJSONObject("title")).trim()
        if (name.isBlank() || cid.isBlank()) return null
        val url = "https://www.youtube.com/channel/$cid"
        val avatar = extractBestThumbnail(obj.optJSONObject("thumbnail"))
        val subs = extractText(obj.optJSONObject("subscriberCountText")).trim()
        return SubscribedChannel(
            key = WatchHistoryManager.channelKey(url, name),
            url = url,
            name = name,
            avatarUrl = avatar,
            subscribersText = subs
        )
    }

    private fun parseGuideChannel(obj: JSONObject): SubscribedChannel? {
        val nav = obj.optJSONObject("navigationEndpoint")
        val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId", "").orEmpty()
        if (!browseId.startsWith("UC")) return null
        val name = extractText(obj.optJSONObject("formattedTitle")).trim()
        if (name.isBlank()) return null
        val url = "https://www.youtube.com/channel/$browseId"
        val avatar = extractBestThumbnail(obj.optJSONObject("thumbnail"))
        return SubscribedChannel(
            key = WatchHistoryManager.channelKey(url, name),
            url = url,
            name = name,
            avatarUrl = avatar,
            subscribersText = ""
        )
    }

    private fun extractHomeRecursive(
        node: Any?,
        videos: LinkedHashMap<String, VideoCardItem>,
        shorts: LinkedHashMap<String, VideoCardItem>,
        contHolder: Array<String?>,
        depth: Int
    ) {
        if (node == null || depth > 28) return
        when (node) {
            is JSONObject -> {
                val vObj = node.optJSONObject("videoRenderer")
                    ?: node.optJSONObject("gridVideoRenderer")
                    ?: node.optJSONObject("compactVideoRenderer")
                if (vObj != null) {
                    parseVideoRenderer(vObj)?.let { item ->
                        val k = WatchHistoryManager.canonicalKey(item.url)
                        if (item.isShort) {
                            if (!shorts.containsKey(k)) shorts[k] = item
                        } else {
                            if (!videos.containsKey(k)) videos[k] = item
                        }
                    }
                }
                val reelObj = node.optJSONObject("reelItemRenderer")
                if (reelObj != null) {
                    parseReelRenderer(reelObj)?.let { item ->
                        val k = WatchHistoryManager.canonicalKey(item.url)
                        if (!shorts.containsKey(k)) shorts[k] = item
                    }
                }
                val lockup = node.optJSONObject("shortsLockupViewModel")
                if (lockup != null) {
                    parseShortsLockup(lockup)?.let { item ->
                        val k = WatchHistoryManager.canonicalKey(item.url)
                        if (!shorts.containsKey(k)) shorts[k] = item
                    }
                }
                if (contHolder[0] == null) {
                    val token = node.optJSONObject("continuationCommand")?.optString("token", "")
                    if (!token.isNullOrBlank()) contHolder[0] = token
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    extractHomeRecursive(node.opt(k), videos, shorts, contHolder, depth + 1)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractHomeRecursive(node.opt(i), videos, shorts, contHolder, depth + 1)
                }
            }
        }
    }

    private fun parseVideoRenderer(obj: JSONObject): VideoCardItem? {
        val vid = obj.optString("videoId", "").trim()
        if (vid.length != 11) return null
        val title = extractText(obj.optJSONObject("title")).trim()
        if (title.isBlank()) return null
        val owner = extractText(obj.optJSONObject("ownerText")).ifBlank {
            extractText(obj.optJSONObject("longBylineText"))
        }.ifBlank { "YouTube" }
        val lengthTxt = extractText(obj.optJSONObject("lengthText")).trim()
        val viewsTxt = extractText(obj.optJSONObject("shortViewCountText")).ifBlank {
            extractText(obj.optJSONObject("viewCountText"))
        }.trim()
        val dateTxt = extractText(obj.optJSONObject("publishedTimeText")).trim()
        val meta = listOf(viewsTxt, dateTxt).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "YOUTUBE" }
        if (YouTubeAccountApi.isPaidOrMovieContent(owner, meta, obj)) return null
        val thumb = extractBestThumbnail(obj.optJSONObject("thumbnail"))
            ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        val avatar = extractBestThumbnail(
            obj.optJSONObject("channelThumbnailSupportedRenderers")
                ?.optJSONObject("channelThumbnailWithLinkRenderer")
                ?.optJSONObject("thumbnail")
        )
        val chBrowseId = obj.optJSONObject("ownerText")
            ?.optJSONArray("runs")?.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId", "").orEmpty()
        val chUrl = if (chBrowseId.startsWith("UC")) "https://www.youtube.com/channel/$chBrowseId" else null
        val isLive = lengthTxt.isBlank() && meta.lowercase(Locale.US).contains("эфир")
        val isShort = lengthTxt.startsWith("0:") || lengthTxt == "1:00"
        val url = if (isShort) "https://www.youtube.com/shorts/$vid" else "https://www.youtube.com/watch?v=$vid"
        return VideoCardItem(
            id = url,
            url = url,
            title = title,
            channel = owner,
            avatarUrl = avatar,
            thumbnailUrl = thumb,
            durationText = if (isLive) "ЭФИР" else lengthTxt,
            metaText = meta,
            isLive = isLive,
            channelUrl = chUrl,
            isShort = isShort
        )
    }

    private fun parseReelRenderer(obj: JSONObject): VideoCardItem? {
        val vid = obj.optString("videoId", "").trim()
        if (vid.length != 11) return null
        val title = extractText(obj.optJSONObject("headline")).ifBlank { "Shorts" }
        val views = extractText(obj.optJSONObject("viewCountText")).ifBlank { "SHORTS" }
        val thumb = extractBestThumbnail(obj.optJSONObject("thumbnail"))
            ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        val url = "https://www.youtube.com/shorts/$vid"
        return VideoCardItem(
            id = url,
            url = url,
            title = title,
            channel = "YouTube Shorts",
            avatarUrl = null,
            thumbnailUrl = thumb,
            durationText = "",
            metaText = views,
            isLive = false,
            isShort = true
        )
    }

    private fun parseShortsLockup(obj: JSONObject): VideoCardItem? {
        val vid = obj.optJSONObject("onTap")
            ?.optJSONObject("innertubeCommand")
            ?.optJSONObject("reelWatchEndpoint")
            ?.optString("videoId", "").orEmpty().trim()
        if (vid.length != 11) return null
        val meta = obj.optJSONObject("overlayMetadata")
        val title = meta?.optJSONObject("primaryText")?.optString("content", "").orEmpty().ifBlank { "Shorts" }
        val views = meta?.optJSONObject("secondaryText")?.optString("content", "").orEmpty().ifBlank { "SHORTS" }
        val thumb = extractBestThumbnail(obj.optJSONObject("thumbnail"))
            ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        val url = "https://www.youtube.com/shorts/$vid"
        return VideoCardItem(
            id = url,
            url = url,
            title = title,
            channel = "YouTube Shorts",
            avatarUrl = null,
            thumbnailUrl = thumb,
            durationText = "",
            metaText = views,
            isLive = false,
            isShort = true
        )
    }

    private fun extractText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText", "")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text", "").orEmpty())
        }
        return sb.toString()
    }

    private fun extractBestThumbnail(obj: JSONObject?): String? {
        if (obj == null) return null
        val arr = obj.optJSONArray("thumbnails") ?: obj.optJSONArray("sources") ?: return null
        var best: String? = null
        var bestW = -1
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val u = t.optString("url", "").trim()
            if (u.isBlank()) continue
            val w = t.optInt("width", 0)
            if (w >= bestW) {
                bestW = w
                best = if (u.startsWith("//")) "https:$u" else u
            }
        }
        return best
    }
}
