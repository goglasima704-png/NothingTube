package com.nothingtube.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class AccountFeedPage(
    val items: List<VideoCardItem>,
    val continuation: String?
)

data class AccountProfileInfo(
    val name: String,
    val handle: String,
    val avatarUrl: String?
)

object YouTubeAccountApi {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private const val WEB_VERSION = "2.20251201.00.00"
    private val channelBrowseIdCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val channelRuTitlesCache = java.util.concurrent.ConcurrentHashMap<String, Map<String, String>>()
    private val channelAvatarCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun rememberChannelAvatar(channelName: String?, channelUrl: String?, avatarUrl: String?) {
        val av = avatarUrl?.trim()?.takeIf { it.startsWith("http") } ?: return
        if (channelAvatarCache.size > 400) channelAvatarCache.clear()
        val cleanName = channelName?.trim()?.lowercase(java.util.Locale.US)
        if (!cleanName.isNullOrBlank() && cleanName != "youtube") {
            channelAvatarCache[cleanName] = av
        }
        val cleanUrl = channelUrl?.trim()?.lowercase(java.util.Locale.US)
        if (!cleanUrl.isNullOrBlank()) {
            channelAvatarCache[cleanUrl] = av
        }
    }

    fun getCachedChannelAvatar(channelName: String?, channelUrl: String? = null): String? {
        val cleanUrl = channelUrl?.trim()?.lowercase(java.util.Locale.US)
        if (!cleanUrl.isNullOrBlank()) {
            channelAvatarCache[cleanUrl]?.let { return it }
        }
        val cleanName = channelName?.trim()?.lowercase(java.util.Locale.US)
        if (!cleanName.isNullOrBlank() && cleanName != "youtube") {
            channelAvatarCache[cleanName]?.let { return it }
            val fromSub = WatchHistoryManager.subscriptions.value.firstOrNull {
                it.name.equals(channelName.trim(), ignoreCase = true) && !it.avatarUrl.isNullOrBlank()
            }?.avatarUrl
            if (!fromSub.isNullOrBlank()) {
                channelAvatarCache[cleanName] = fromSub
                return fromSub
            }
        }
        return null
    }

    private fun forceRuPrefCookie(raw: String?, region: String = AppSettings.contentRegion.value): String {
        if (raw.isNullOrBlank()) return "PREF=hl=ru&gl=$region&f6=400"
        val parts = raw.split(";").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        var found = false
        for (i in parts.indices) {
            if (parts[i].startsWith("PREF=", ignoreCase = true)) {
                found = true
                val kv = parts[i].substringAfter("=").split("&").filter { it.isNotBlank() }.toMutableList()
                kv.removeAll { it.startsWith("hl=", ignoreCase = true) || it.startsWith("gl=", ignoreCase = true) }
                kv.add("hl=ru")
                kv.add("gl=$region")
                parts[i] = "PREF=${kv.joinToString("&")}"
                break
            }
        }
        if (!found) parts.add("PREF=hl=ru&gl=$region&f6=400")
        return parts.joinToString("; ")
    }

    suspend fun fetchChannelRuTitles(channelUrl: String?, tabFilter: String = "videos"): Map<String, String> = withContext(Dispatchers.IO) {
        val cleanUrl = channelUrl?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext emptyMap()
        try {
            val browseId = resolveChannelBrowseId(cleanUrl) ?: return@withContext emptyMap()
            val normTab = tabFilter.lowercase(java.util.Locale.US)
            val cacheKey = "$browseId|$normTab"
            channelRuTitlesCache[cacheKey]?.let { if (it.isNotEmpty()) return@withContext it }
            val result = LinkedHashMap<String, String>()
            when (normTab) {
                "home" -> {
                    fetchBrowseTabRuTitles(browseId, null, result, fetchSecondPage = false)
                    fetchBrowseTabRuTitles(browseId, "EgZ2aWRlb3PyBgQKAjoA", result, fetchSecondPage = false)
                    fetchBrowseTabRuTitles(browseId, "EgZzaG9ydHPyBgUKA5oBAA==", result, fetchSecondPage = false)
                }
                "videos" -> fetchBrowseTabRuTitles(browseId, "EgZ2aWRlb3PyBgQKAjoA", result, fetchSecondPage = true)
                "shorts" -> fetchBrowseTabRuTitles(browseId, "EgZzaG9ydHPyBgUKA5oBAA==", result, fetchSecondPage = true)
                "livestreams", "live", "streams" -> fetchBrowseTabRuTitles(browseId, "EgdzdHJlYW1z8gYECgJ6AA==", result, fetchSecondPage = false)
                else -> fetchBrowseTabRuTitles(browseId, null, result, fetchSecondPage = false)
            }
            if (result.isNotEmpty()) {
                if (channelRuTitlesCache.size > 40) channelRuTitlesCache.clear()
                channelRuTitlesCache[cacheKey] = result.toMap()
            }
            result
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun resolveChannelBrowseId(channelUrl: String): String? {
        val direct = Regex("/channel/(UC[a-zA-Z0-9_-]{20,})").find(channelUrl)?.groupValues?.getOrNull(1)
        if (!direct.isNullOrBlank()) return direct
        channelBrowseIdCache[channelUrl]?.let { return it }
        val clientJson = JSONObject().apply {
            put("clientName", "WEB")
            put("clientVersion", WEB_VERSION)
            put("hl", "ru")
            put("gl", "RU")
            put("utcOffsetMinutes", 180)
        }
        val payload = JSONObject().apply {
            put("context", JSONObject().put("client", clientJson))
            put("url", channelUrl)
        }
        val rb = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/navigation/resolve_url?prettyPrint=false")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .header("User-Agent", NetworkClient.USER_AGENT)
            .header("Content-Type", "application/json")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("Origin", "https://www.youtube.com")
            .header("X-Origin", "https://www.youtube.com")
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", WEB_VERSION)
        if (YouTubeAuthManager.isLoggedIn()) {
            rb.header("Cookie", forceRuPrefCookie(YouTubeAuthManager.getCookieString(), "RU"))
            YouTubeAuthManager.buildSapisidHash("https://www.youtube.com")?.let {
                rb.header("Authorization", it)
                rb.header("X-Goog-AuthUser", "0")
            }
        } else {
            rb.header("Cookie", "PREF=hl=ru&gl=RU&f6=400")
        }
        val req = rb.build()
        NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || raw.isBlank()) return null
            val bid = JSONObject(raw).optJSONObject("endpoint")
                ?.optJSONObject("browseEndpoint")
                ?.optString("browseId", "")
                ?.trim()
                ?.takeIf { it.startsWith("UC") }
            if (bid != null) channelBrowseIdCache[channelUrl] = bid
            return bid
        }
    }

    private fun fetchBrowseTabRuTitles(
        browseId: String,
        params: String?,
        out: MutableMap<String, String>,
        fetchSecondPage: Boolean
    ) {
        val maxPages = if (fetchSecondPage) 4 else 1
        var nextCont: String? = null
        for (pageIdx in 0 until maxPages) {
            val root = if (pageIdx == 0) { 
                postRuChannelBrowse(browseId, params, null)
            } else {
                val tok = nextCont ?: break
                postRuChannelBrowse(null, null, tok)
            } ?: break
            val contHolder = arrayOfNulls<String>(1)
            collectRuTitles(root, out, contHolder)
            val cand = contHolder[0]
            if (cand.isNullOrBlank() || cand == nextCont) break
            nextCont = cand
        }
    }

    private fun postRuChannelBrowse(browseId: String?, params: String?, continuation: String?): JSONObject? {
        return try {
            val clientJson = JSONObject().apply {
                put("clientName", "WEB")
                put("clientVersion", WEB_VERSION)
                put("hl", "ru")
                put("gl", "RU")
                put("utcOffsetMinutes", 180)
            }
            val payload = JSONObject().apply {
                put("context", JSONObject().put("client", clientJson))
                if (!continuation.isNullOrBlank()) {
                    put("continuation", continuation)
                } else {
                    if (!browseId.isNullOrBlank()) put("browseId", browseId)
                    if (!params.isNullOrBlank()) put("params", params)
                }
            }
            val rb = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .header("User-Agent", NetworkClient.USER_AGENT)
                .header("Content-Type", "application/json")
                .header("Accept-Language", "ru-RU,ru;q=0.9")
                .header("Origin", "https://www.youtube.com")
                .header("X-Origin", "https://www.youtube.com")
                .header("X-YouTube-Client-Name", "1")
                .header("X-YouTube-Client-Version", WEB_VERSION)
            if (YouTubeAuthManager.isLoggedIn()) {
                rb.header("Cookie", forceRuPrefCookie(YouTubeAuthManager.getCookieString(), "RU"))
                YouTubeAuthManager.buildSapisidHash("https://www.youtube.com")?.let {
                    rb.header("Authorization", it)
                    rb.header("X-Goog-AuthUser", "0")
                }
            } else {
                rb.header("Cookie", "PREF=hl=ru&gl=RU&f6=400")
            }
            val req = rb.build()
            NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || raw.isBlank()) null else JSONObject(raw)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun collectRuTitles(node: Any?, out: MutableMap<String, String>, continuationHolder: Array<String?>) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = node.opt(key)
                    when (key) {
                        "videoRenderer", "gridVideoRenderer", "compactVideoRenderer" -> {
                            if (value is JSONObject) {
                                val vid = value.optString("videoId", "").trim()
                                val t = extractText(value.optJSONObject("title"))
                                if (vid.length == 11 && t.isNotBlank()) out[vid] = t
                            }
                        }
                        "reelItemRenderer" -> {
                            if (value is JSONObject) {
                                val vid = value.optString("videoId", "").trim()
                                val t = extractText(value.optJSONObject("headline"))
                                if (vid.length == 11 && t.isNotBlank()) out[vid] = t
                            }
                        }
                        "lockupViewModel" -> {
                            if (value is JSONObject) {
                                val vid = value.optString("contentId", "").trim()
                                val t = value.optJSONObject("metadata")
                                    ?.optJSONObject("lockupMetadataViewModel")
                                    ?.optJSONObject("title")
                                    ?.optString("content", "")
                                    ?.trim()
                                    .orEmpty()
                                if (vid.length == 11 && t.isNotBlank()) out[vid] = t
                            }
                        }
                        "shortsLockupViewModel" -> {
                            if (value is JSONObject) {
                                val vid = value.optJSONObject("onTap")
                                    ?.optJSONObject("innertubeCommand")
                                    ?.optJSONObject("reelWatchEndpoint")
                                    ?.optString("videoId", "")
                                    ?.trim()
                                    .orEmpty()
                                val t = value.optJSONObject("overlayMetadata")
                                    ?.optJSONObject("primaryText")
                                    ?.optString("content", "")
                                    ?.trim()
                                    .orEmpty()
                                if (vid.length == 11 && t.isNotBlank()) out[vid] = t
                            }
                        }
                        "continuationItemRenderer" -> {
                            if (value is JSONObject && continuationHolder[0] == null) {
                                val tok = value.optJSONObject("continuationEndpoint")
                                    ?.optJSONObject("continuationCommand")
                                    ?.optString("token")
                                    ?.takeIf { it.isNotBlank() }
                                if (tok != null) continuationHolder[0] = tok
                            }
                        }
                        else -> collectRuTitles(value, out, continuationHolder)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectRuTitles(node.opt(i), out, continuationHolder)
            }
        }
    }

    suspend fun fetchHomeFeed(continuation: String? = null): AccountFeedPage = withTimeout(22_000L) {
        withContext(Dispatchers.IO) {
            val root = postInnerTube(
                endpoint = "browse",
                browseId = if (continuation == null) "FEwhat_to_watch" else null,
                videoId = null,
                continuation = continuation
            )
            parseFeedResponse(root)
        }
    }

    suspend fun fetchHistoryFeed(continuation: String? = null): AccountFeedPage = withTimeout(22_000L) {
        withContext(Dispatchers.IO) {
            val root = postInnerTube(
                endpoint = "browse",
                browseId = if (continuation == null) "FEhistory" else null,
                videoId = null,
                continuation = continuation
            )
            parseFeedResponse(root)
        }
    }

    suspend fun fetchBrowseFeed(browseId: String, continuation: String? = null): AccountFeedPage = withTimeout(22_000L) {
        withContext(Dispatchers.IO) {
            val root = postInnerTube(
                endpoint = "browse",
                browseId = if (continuation == null) browseId else null,
                videoId = null,
                continuation = continuation
            )
            parseFeedResponse(root)
        }
    }

    suspend fun fetchAccountProfile(): AccountProfileInfo? = withTimeout(15_000L) {
        withContext(Dispatchers.IO) {
            if (!YouTubeAuthManager.isLoggedIn()) return@withContext null
            try {
                val root = postInnerTube(
                    endpoint = "account/account_menu",
                    browseId = null,
                    videoId = null,
                    continuation = null
                )
                var found: AccountProfileInfo? = null
                fun scan(node: Any?) {
                    if (found != null) return
                    when (node) {
                        is JSONObject -> {
                            val hdr = node.optJSONObject("activeAccountHeaderRenderer")
                            if (hdr != null) {
                                val name = extractText(hdr.optJSONObject("accountName"))
                                val handle = extractText(hdr.optJSONObject("channelHandle"))
                                    .ifBlank { extractText(hdr.optJSONObject("email")) }
                                val avatar = lastImageUrl(hdr.optJSONObject("accountPhoto")?.optJSONArray("thumbnails"))
                                if (name.isNotBlank() || handle.isNotBlank()) {
                                    found = AccountProfileInfo(name, handle, avatar)
                                    return
                                }
                            }
                            val keys = node.keys()
                            while (keys.hasNext()) {
                                scan(node.opt(keys.next()))
                            }
                        }
                        is JSONArray -> {
                            for (i in 0 until node.length()) scan(node.opt(i))
                        }
                    }
                }
                scan(root)
                found
            } catch (_: Throwable) {
                null
            }
        }
    }

    suspend fun fetchRelatedVideos(videoUrl: String, continuation: String? = null): AccountFeedPage = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            val videoId = InnerTubeFallback.extractVideoId(videoUrl)
                ?: return@withContext AccountFeedPage(emptyList(), null)
            val root = postInnerTube(
                endpoint = "next",
                browseId = null,
                videoId = if (continuation == null) videoId else null,
                continuation = continuation
            )
            val secondary = root.optJSONObject("contents")
                ?.optJSONObject("twoColumnWatchNextResults")
                ?.optJSONObject("secondaryResults")
            val parsed = if (secondary != null) { parseFeedResponse(secondary, skipShorts = true) } else { parseFeedResponse(root, skipShorts = true) }
            val finalPage = if (parsed.items.isNotEmpty() || secondary == null) parsed else parseFeedResponse(root, skipShorts = true)
            finalPage.copy(items = finalPage.items.filterNot { InnerTubeFallback.extractVideoId(it.url) == videoId })
        }
    }

    private fun postInnerTube(
        endpoint: String,
        browseId: String?,
        videoId: String?,
        continuation: String?
    ): JSONObject {
        val restricted = AppSettings.restrictedModeEnabled.value
        val clientJson = JSONObject().apply {
            put("clientName", "WEB")
            put("clientVersion", WEB_VERSION)
            put("hl", "ru")
            put("gl", AppSettings.contentRegion.value)
            put("utcOffsetMinutes", 180)
        }
        val payload = JSONObject().apply {
            put("context", JSONObject().put("client", clientJson))
            put("racyCheckOk", !restricted)
            put("contentCheckOk", !restricted)
            if (!continuation.isNullOrBlank()) {
                put("continuation", continuation)
            } else {
                if (!browseId.isNullOrBlank()) put("browseId", browseId)
                if (!videoId.isNullOrBlank()) put("videoId", videoId)
            }
        }

        val reqBuilder = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .header("User-Agent", NetworkClient.USER_AGENT)
            .header("Content-Type", "application/json")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("Origin", "https://www.youtube.com")
            .header("X-Origin", "https://www.youtube.com")
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", WEB_VERSION)

        if (YouTubeAuthManager.isLoggedIn()) {
            val cookie = YouTubeAuthManager.getCookieString()
            val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com")
            reqBuilder.header("Cookie", forceRuPrefCookie(cookie))
            if (!hash.isNullOrBlank()) {
                reqBuilder.header("Authorization", hash)
                reqBuilder.header("X-Goog-AuthUser", "0")
            }
        } else {
            reqBuilder.header("Cookie", forceRuPrefCookie(null))
        }

        val tag = browseId ?: videoId ?: "next_page"
        NetworkClient.okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string() ?: ""
            NetworkClient.log("YT $endpoint($tag): HTTP ${resp.code}")
            if (!resp.isSuccessful || raw.isBlank()) {
                throw IllegalStateException("YouTube $endpoint вернул HTTP ${resp.code}")
            }
            return JSONObject(raw)
        }
    }

    private fun parseFeedResponse(root: JSONObject, skipShorts: Boolean = false): AccountFeedPage {
        val items = ArrayList<VideoCardItem>()
        val seen = HashSet<String>()
        val continuationHolder = arrayOfNulls<String>(1)
        walkJson(root, items, seen, continuationHolder, skipShorts)
        return AccountFeedPage(items = items, continuation = continuationHolder[0])
    }

    private fun walkJson(
        node: Any?,
        items: MutableList<VideoCardItem>,
        seen: MutableSet<String>,
        continuationHolder: Array<String?>,
        skipShorts: Boolean
    ) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = node.opt(key)
                    when (key) {
                        "videoRenderer", "compactVideoRenderer" -> {
                            if (value is JSONObject) {
                                parseClassicRenderer(value)?.let { card ->
                                    if ((!skipShorts || !card.isShort) && seen.add(card.id)) items.add(card)
                                }
                            }
                        }
                        "lockupViewModel" -> {
                            if (value is JSONObject) {
                                parseLockupViewModel(value)?.let { card ->
                                    if ((!skipShorts || !card.isShort) && seen.add(card.id)) items.add(card)
                                }
                            }
                        }
                        "continuationItemRenderer" -> {
                            if (value is JSONObject && continuationHolder[0] == null) {
                                val token = value.optJSONObject("continuationEndpoint")
                                    ?.optJSONObject("continuationCommand")
                                    ?.optString("token")
                                    ?.takeIf { it.isNotBlank() }
                                if (token != null) continuationHolder[0] = token
                            }
                        }
                        else -> walkJson(value, items, seen, continuationHolder, skipShorts)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    walkJson(node.opt(i), items, seen, continuationHolder, skipShorts)
                }
            }
        }
    }

    private val movieYearRegex = Regex("\\b(19|20)\\d{2}\\b")
    private val primetimeChannels = setOf(
        "youtube movies", "youtube фильмы", "movies & tv", "фильмы и сериалы",
        "paramount plus", "paramount+", "hallmark+", "hallmark", "starz",
        "showtime", "amc+", "mgm+", "freevee", "britbox", "acorn tv",
        "shudder", "cinemax", "discovery+", "max", "crunchyroll"
    )
    private val movieGenrePrefixes = listOf(
        "мультфильм", "боевик", "экшен", "праздник", "комеди", "драм",
        "триллер", "ужас", "фантастик", "мелодрам", "приключени", "семейн",
        "криминал", "документальн", "action", "holiday", "comedy", "drama",
        "thriller", "horror", "sci-fi", "romance", "family", "animation"
    )

    internal fun isPaidOrMovieContent(channel: String, meta: String, rawObj: JSONObject? = null): Boolean {
        val ch = channel.trim().lowercase(java.util.Locale.US)
        val mt = meta.trim().lowercase(java.util.Locale.US)
        if (ch in primetimeChannels) return true
        if (mt.contains("youtube movies") || mt.contains("бесплатно с рекламой") || mt.contains("free with ads") || mt.contains("купить или взять напрокат") || mt.contains("buy or rent") || mt.contains("primetime")) return true
        val hasYear = movieYearRegex.containsMatchIn(mt)
        val hasRegularStats = mt.contains("просм") || mt.contains("view") || mt.contains("назад") || mt.contains("ago") || mt.contains("эфир") || mt.contains("live")
        if (hasYear && !hasRegularStats && (mt.contains("youtube") || mt.contains("•") || mt.contains("·"))) {
            return true
        }
        if (movieGenrePrefixes.any { ch.startsWith(it) || mt.startsWith(it) } && (mt.contains("youtube") || hasYear)) {
            return true
        }
        if (rawObj != null) {
            val badges = rawObj.optJSONArray("badges")
            if (badges != null) {
                for (i in 0 until badges.length()) {
                    val br = badges.optJSONObject(i)?.optJSONObject("metadataBadgeRenderer") ?: continue
                    val style = br.optString("style", "").uppercase(java.util.Locale.US)
                    val label = br.optString("label", "").lowercase(java.util.Locale.US)
                    if (style.contains("YPC") || label.contains("купить") || label.contains("напрокат") || label.contains("бесплатно с рекламой") || label.contains("free with ads") || label.contains("buy or rent") || label.contains("подписк")) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun isLiveText(text: String): Boolean {
        val t = text.trim()
        return t.equals("LIVE", ignoreCase = true) ||
            t.equals("ЭФИР", ignoreCase = true) ||
            t.equals("В ЭФИРЕ", ignoreCase = true)
    }

    private fun isShortDuration(dur: String): Boolean {
        val clean = dur.trim()
        if (clean.equals("SHORTS", ignoreCase = true)) return true
        val parts = clean.split(":").mapNotNull { it.toIntOrNull() }
        if (parts.size == 2) {
            val sec = parts[0] * 60 + parts[1]
            return sec in 1..61
        }
        return false
    }

    private fun extractChannelUrl(obj: JSONObject): String? {
        val sources = listOf(
            obj.optJSONObject("ownerText"),
            obj.optJSONObject("longBylineText"),
            obj.optJSONObject("shortBylineText")
        )
        for (src in sources) {
            val runs = src?.optJSONArray("runs") ?: continue
            for (i in 0 until runs.length()) {
                val be = runs.optJSONObject(i)?.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint") ?: continue
                val canon = be.optString("canonicalBaseUrl", "").trim()
                if (canon.startsWith("/")) return "https://www.youtube.com$canon"
                val bid = be.optString("browseId", "").trim()
                if (bid.startsWith("UC")) return "https://www.youtube.com/channel/$bid"
            }
        }
        return null
    }

    private fun parseClassicRenderer(obj: JSONObject): VideoCardItem? {
        val videoId = obj.optString("videoId", "").trim()
        if (videoId.length != 11) return null
        val title = extractText(obj.optJSONObject("title")).ifBlank { return null }
        val channel = extractText(obj.optJSONObject("ownerText"))
            .ifBlank { extractText(obj.optJSONObject("longBylineText")) }
            .ifBlank { extractText(obj.optJSONObject("shortBylineText")) }
            .ifBlank { "YouTube" }

        var lengthText = extractText(obj.optJSONObject("lengthText"))
        var isLive = isLiveText(lengthText)

        val overlays = obj.optJSONArray("thumbnailOverlays")
        if (overlays != null && lengthText.isBlank()) {
            for (i in 0 until overlays.length()) {
                val ts = overlays.optJSONObject(i)?.optJSONObject("thumbnailOverlayTimeStatusRenderer") ?: continue
                val style = ts.optString("style", "")
                val txt = extractText(ts.optJSONObject("text"))
                if (style.equals("LIVE", ignoreCase = true) || isLiveText(txt)) {
                    isLive = true
                    lengthText = "ЭФИР"
                    break
                } else if (txt.isNotBlank()) {
                    lengthText = txt
                    break
                }
            }
        }

        val badges = obj.optJSONArray("badges")
        if (!isLive && badges != null) {
            for (i in 0 until badges.length()) {
                val br = badges.optJSONObject(i)?.optJSONObject("metadataBadgeRenderer") ?: continue
                val style = br.optString("style", "")
                val label = br.optString("label", "")
                if (style.contains("LIVE", ignoreCase = true) || isLiveText(label)) {
                    isLive = true
                    break
                }
            }
        }

        val views = YouTubeRepository.localizeRelativeDateRu(
            extractText(obj.optJSONObject("shortViewCountText"))
                .ifBlank { extractText(obj.optJSONObject("viewCountText")) }
        )
        val published = YouTubeRepository.localizeRelativeDateRu(extractText(obj.optJSONObject("publishedTimeText")))
        val meta = listOf(views, published).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "YouTube" }
        if (isPaidOrMovieContent(channel, meta, obj)) return null

        val thumb = pickOptimalThumbnailUrl(obj.optJSONObject("thumbnail")?.optJSONArray("thumbnails"))
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val chUrl = extractChannelUrl(obj)
        val rawAvatar = pickOptimalAvatarUrl(
            obj.optJSONObject("channelThumbnailSupportedRenderers")
                ?.optJSONObject("channelThumbnailWithLinkRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        ) ?: pickOptimalAvatarUrl(obj.optJSONObject("channelThumbnail")?.optJSONArray("thumbnails"))
            ?: findAnyAvatarUrl(obj.opt("channelThumbnailSupportedRenderers"))
            ?: findAnyAvatarUrl(obj.opt("avatar"))
        if (rawAvatar != null) rememberChannelAvatar(channel, chUrl, rawAvatar)
        val avatar = rawAvatar ?: getCachedChannelAvatar(channel, chUrl)

        val url = "https://www.youtube.com/watch?v=$videoId"
        return VideoCardItem(
            id = url,
            url = url,
            title = title,
            channel = channel,
            avatarUrl = avatar,
            thumbnailUrl = thumb,
            durationText = if (isLive) "ЭФИР" else lengthText,
            metaText = meta,
            isLive = isLive,
            channelUrl = chUrl,
            isShort = !isLive && isShortDuration(lengthText)
        )
    }

    private fun parseLockupViewModel(obj: JSONObject): VideoCardItem? {
        val videoId = obj.optString("contentId", "").trim()
        if (videoId.length != 11) return null
        val contentType = obj.optString("contentType", "")
        if (contentType.contains("PLAYLIST", ignoreCase = true) ||
            contentType.contains("CHANNEL", ignoreCase = true) ||
            contentType.contains("SHORT", ignoreCase = true) ||
            contentType.contains("MOVIE", ignoreCase = true) ||
            contentType.contains("SHOW", ignoreCase = true) ||
            contentType.contains("EPISODE", ignoreCase = true) ||
            contentType.contains("FILM", ignoreCase = true)
        ) return null

        val metaVm = obj.optJSONObject("metadata")?.optJSONObject("lockupMetadataViewModel") ?: return null
        val title = metaVm.optJSONObject("title")?.optString("content", "").orEmpty().trim()
        if (title.isBlank()) return null

        val rows = metaVm.optJSONObject("metadata")
            ?.optJSONObject("contentMetadataViewModel")
            ?.optJSONArray("metadataRows")

        var channel = "YouTube"
        val metaParts = ArrayList<String>()
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val parts = rows.optJSONObject(i)?.optJSONArray("metadataParts") ?: continue
                val rowTexts = ArrayList<String>()
                for (j in 0 until parts.length()) {
                    val txt = parts.optJSONObject(j)?.optJSONObject("text")?.optString("content", "").orEmpty().trim()
                    if (txt.isNotEmpty()) rowTexts.add(txt)
                }
                if (i == 0 && rowTexts.isNotEmpty()) {
                    channel = rowTexts[0]
                    if (rowTexts.size > 1) metaParts.addAll(rowTexts.drop(1))
                } else {
                    metaParts.addAll(rowTexts)
                }
            }
        }

        val thumbVm = obj.optJSONObject("contentImage")?.optJSONObject("thumbnailViewModel")
        val thumb = pickOptimalThumbnailUrl(thumbVm?.optJSONObject("image")?.optJSONArray("sources"))
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val rawAvatar = pickOptimalAvatarUrl(
            metaVm.optJSONObject("image")
                ?.optJSONObject("decoratedAvatarViewModel")
                ?.optJSONObject("avatar")
                ?.optJSONObject("avatarViewModel")
                ?.optJSONObject("image")
                ?.optJSONArray("sources")
        ) ?: findAnyAvatarUrl(metaVm.opt("image"))
        if (rawAvatar != null) rememberChannelAvatar(channel, null, rawAvatar)
        val avatar = rawAvatar ?: getCachedChannelAvatar(channel, null)

        val badgeInfo = extractLockupBadge(thumbVm?.opt("overlays"))
        val duration = badgeInfo.first
        val isLive = badgeInfo.second
        val url = "https://www.youtube.com/watch?v=$videoId"
        val niceMeta = metaParts.map { YouTubeRepository.localizeRelativeDateRu(it) }.filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "YouTube" }
        if (isPaidOrMovieContent(channel, niceMeta, obj)) return null

        return VideoCardItem(
            id = url,
            url = url,
            title = title,
            channel = channel,
            avatarUrl = avatar,
            thumbnailUrl = thumb,
            durationText = if (isLive) "ЭФИР" else duration,
            metaText = niceMeta,
            isLive = isLive,
            isShort = !isLive && isShortDuration(duration)
        )
    }

    private fun extractLockupBadge(node: Any?): Pair<String, Boolean> {
        var foundText = ""
        var foundLive = false

        fun scan(cur: Any?) {
            when (cur) {
                is JSONObject -> {
                    val bvm = cur.optJSONObject("thumbnailBadgeViewModel")
                    if (bvm != null) {
                        val txt = bvm.optString("text", "").trim()
                        val style = bvm.optString("badgeStyle", "")
                        if (style.contains("LIVE", ignoreCase = true) || isLiveText(txt)) {
                            foundLive = true
                            foundText = "ЭФИР"
                            return
                        }
                        if (txt.isNotEmpty() && txt.contains(":")) {
                            foundText = txt
                        } else if (foundText.isEmpty() && txt.isNotEmpty() && txt.length <= 10) {
                            foundText = txt
                        }
                    }
                    val keys = cur.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (k != "thumbnailBadgeViewModel") {
                            scan(cur.opt(k))
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until cur.length()) {
                        scan(cur.opt(i))
                    }
                }
            }
        }

        scan(node)
        return Pair(foundText, foundLive)
    }

    private fun extractText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText", "").trim()
        if (simple.isNotEmpty()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text", "").orEmpty())
        }
        return sb.toString().trim()
    }

    private fun pickOptimalThumbnailUrl(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        var bestFit: String? = null
        var bestFitWidth = 0
        var fallback: String? = null
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val raw = item.optString("url", "").trim()
            val u = when {
                raw.startsWith("http") -> raw
                raw.startsWith("//") -> "https:$raw"
                else -> continue
            }
            fallback = u
            val w = item.optInt("width", 0)
            if (w in 360..760 && w >= bestFitWidth) {
                bestFitWidth = w
                bestFit = u
            }
        }
        return bestFit ?: fallback
    }

    private fun findAnyAvatarUrl(node: Any?, depth: Int = 0): String? {
        if (node == null || depth > 8) return null
        when (node) {
            is JSONObject -> {
                pickOptimalAvatarUrl(node.optJSONArray("sources"))?.let { return it }
                pickOptimalAvatarUrl(node.optJSONArray("thumbnails"))?.let { return it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "sources" || k == "thumbnails") continue
                    findAnyAvatarUrl(node.opt(k), depth + 1)?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until minOf(node.length(), 4)) {
                    findAnyAvatarUrl(node.opt(i), depth + 1)?.let { return it }
                }
            }
        }
        return null
    }

    private fun pickOptimalAvatarUrl(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        var chosen: String? = null
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val raw = item.optString("url", "").trim()
            val u = when {
                raw.startsWith("http") -> raw
                raw.startsWith("//") -> "https:$raw"
                else -> continue
            }
            val w = item.optInt("width", 0)
            if (chosen == null || (w in 60..176)) {
                chosen = u
                if (w in 68..120) break
            }
        }
        return chosen?.replace(Regex("=s\\d+-c"), "=s88-c")
    }

    private fun lastImageUrl(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        var best: String? = null
        for (i in 0 until arr.length()) {
            val u = arr.optJSONObject(i)?.optString("url", "")?.trim().orEmpty()
            if (u.startsWith("http")) best = u
            else if (u.startsWith("//")) best = "https:$u"
        }
        return best
    }
}
