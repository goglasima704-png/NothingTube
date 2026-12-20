package com.nothingtube.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import java.util.Locale

data class CommentItem(
    val id: String,
    val author: String,
    val authorUrl: String?,
    val avatarUrl: String?,
    val text: String,
    val dateText: String,
    val likeCount: Int,
    val likeCountText: String,
    val isPinned: Boolean,
    val isHearted: Boolean,
    val replyCount: Int,
    val repliesPage: Page?
)

data class CommentsPageResult(
    val items: List<CommentItem>,
    val nextPage: Page?,
    val totalCount: Int,
    val isDisabled: Boolean
)

data class VideoRuMeta(
    val title: String = "",
    val author: String = "",
    val channelId: String = "",
    val viewCount: Long = -1L,
    val likeCount: Long = -1L,
    val uploadDate: String = "",
    val description: String = "",
    val availableHeights: List<Int> = emptyList(),
    val storyboardSpec: String = ""
)

data class VideoVotes(
    val likes: Long = -1L,
    val dislikes: Long = -1L
)

object YouTubeInteractionsApi {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private const val WEB_CLIENT_VERSION = "2.20260901.00.00"
    private val heatmapCache = android.util.LruCache<String, List<Float>>(48)

    suspend fun sendVideoReaction(videoId: String, reaction: Int): Boolean = withContext(Dispatchers.IO) {
        if (!YouTubeAuthManager.isLoggedIn()) return@withContext false
        val endpoint = when (reaction) {
            1 -> "https://www.youtube.com/youtubei/v1/like/like?prettyPrint=false"
            -1 -> "https://www.youtube.com/youtubei/v1/like/dislike?prettyPrint=false"
            else -> "https://www.youtube.com/youtubei/v1/like/removelike?prettyPrint=false"
        }
        try {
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
                put("target", JSONObject().put("videoId", videoId))
            }
            val cookie = YouTubeAuthManager.getCookieString() ?: return@withContext false
            val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com") ?: return@withContext false
            val req = Request.Builder()
                .url(endpoint)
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
            NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                NetworkClient.log("Реакция ($reaction) $videoId: HTTP ${resp.code}")
                resp.isSuccessful
            }
        } catch (t: Throwable) {
            NetworkClient.log("Реакция сбой: ${t.javaClass.simpleName}")
            false
        }
    }

    suspend fun fetchVideoVotes(videoId: String): VideoVotes = withContext(Dispatchers.IO) {
        var rydLikes = -1L
        var rydDislikes = -1L
        try {
            withTimeout(4_500L) {
                val rydReq = Request.Builder()
                    .url("https://returnyoutubedislikeapi.com/votes?videoId=$videoId")
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .header("Accept", "application/json")
                    .get()
                    .build()
                NetworkClient.probeHttpClient.newCall(rydReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && raw.startsWith("{")) {
                        val obj = JSONObject(raw)
                        rydLikes = obj.optLong("likes", -1L)
                        rydDislikes = obj.optLong("dislikes", -1L)
                    }
                }
            }
        } catch (_: Throwable) {
        }
        if (rydLikes >= 0L) {
            return@withContext VideoVotes(likes = rydLikes, dislikes = rydDislikes)
        }
        val fallbackLikes = fetchVideoLikeCountFromNext(videoId)
        VideoVotes(likes = fallbackLikes, dislikes = rydDislikes)
    }

    suspend fun fetchVideoHeatmap(videoId: String): List<Float> = withContext(Dispatchers.IO) {
        if (videoId.length != 11) return@withContext emptyList()
        synchronized(heatmapCache) { heatmapCache.get(videoId) }?.let { return@withContext it }
        val result = try {
            withTimeout(7_000L) {
                val payload = JSONObject().apply {
                    put(
                        "context",
                        JSONObject().put(
                            "client",
                            JSONObject().apply {
                                put("clientName", "WEB")
                                put("clientVersion", WEB_CLIENT_VERSION)
                                put("hl", "en")
                                put("gl", "US")
                            }
                        )
                    )
                    put("videoId", videoId)
                }
                val req = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/next?prettyPrint=false")
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .header("Content-Type", "application/json")
                    .header("Origin", "https://www.youtube.com")
                    .header("X-YouTube-Client-Name", "1")
                    .header("X-YouTube-Client-Version", WEB_CLIENT_VERSION)
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful || raw.isBlank()) return@use emptyList()
                    val m1 = Regex("\"heatMarkerIntensityScoreNormalized\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)")
                        .findAll(raw)
                        .mapNotNull { it.groupValues[1].toFloatOrNull()?.coerceIn(0f, 1f) }
                        .toList()
                    if (m1.size >= 8) return@use m1.take(120)
                    val m2 = Regex("\"intensityScoreNormalized\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)")
                        .findAll(raw)
                        .mapNotNull { it.groupValues[1].toFloatOrNull()?.coerceIn(0f, 1f) }
                        .toList()
                    if (m2.size >= 8) m2.take(120) else emptyList()
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
        synchronized(heatmapCache) { heatmapCache.put(videoId, result) }
        result
    }

    suspend fun fetchVideoLikeCount(videoId: String): Long = fetchVideoVotes(videoId).likes

    private suspend fun fetchVideoLikeCountFromNext(videoId: String): Long = withContext(Dispatchers.IO) {

        // 2. Резерв: парсинг youtubei/v1/next (все актуальные поля YouTube)
        try {
            val payload = JSONObject().apply {
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject().apply {
                            put("clientName", "WEB")
                            put("clientVersion", WEB_CLIENT_VERSION)
                            put("hl", "en")
                            put("gl", "US")
                        }
                    )
                )
                put("videoId", videoId)
            }
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/next?prettyPrint=false")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .header("User-Agent", NetworkClient.USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Content-Type", "application/json")
                .header("Origin", "https://www.youtube.com")
                .header("X-YouTube-Client-Name", "1")
                .header("X-YouTube-Client-Version", WEB_CLIENT_VERSION)
                .build()
            NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || raw.isBlank()) return@use -1L
                val exact = Regex("\"likeCount\"\\s*:\\s*\"?(\\d+)\"?").find(raw)?.groupValues?.get(1)?.toLongOrNull()
                if (exact != null && exact >= 0L) return@use exact
                val alongWith = Regex("along with ([0-9,\\s]+) other").find(raw)?.groupValues?.get(1)
                    ?.replace(Regex("[^0-9]"), "")?.toLongOrNull()
                if (alongWith != null && alongWith >= 0L) return@use alongWith
                val factoid = Regex("\"accessibilityText\"\\s*:\\s*\"([0-9,\\s]+) likes\"").find(raw)?.groupValues?.get(1)
                    ?.replace(Regex("[^0-9]"), "")?.toLongOrNull()
                if (factoid != null && factoid >= 0L) return@use factoid
                val toggled = Regex("\"toggledTitle\"\\s*:\\s*\"([0-9.,]+\\s*[KMB]?)\"").find(raw)?.groupValues?.get(1)
                parseCompactCount(toggled)
            }
        } catch (_: Throwable) {
            -1L
        }
    }

    private fun parseCompactCount(raw: String?): Long {
        if (raw.isNullOrBlank()) return -1L
        val clean = raw.trim().uppercase(Locale.US).replace(",", ".")
        return try {
            when {
                clean.endsWith("B") -> (clean.dropLast(1).trim().toDouble() * 1_000_000_000.0).toLong()
                clean.endsWith("M") -> (clean.dropLast(1).trim().toDouble() * 1_000_000.0).toLong()
                clean.endsWith("K") -> (clean.dropLast(1).trim().toDouble() * 1_000.0).toLong()
                else -> clean.replace(Regex("[^0-9]"), "").toLongOrNull() ?: -1L
            }
        } catch (_: Throwable) {
            -1L
        }
    }

    suspend fun fetchVideoRuMeta(videoId: String): VideoRuMeta? = withContext(Dispatchers.IO) {
        try {
            withTimeout(8_000L) {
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
                    put("videoId", videoId)
                }
                val req = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .header("Accept-Language", "ru-RU,ru;q=0.9")
                    .header("Content-Type", "application/json")
                    .header("Cookie", "PREF=hl=ru&gl=RU")
                    .header("Origin", "https://www.youtube.com")
                    .header("X-YouTube-Client-Name", "1")
                    .header("X-YouTube-Client-Version", WEB_CLIENT_VERSION)
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful || !raw.startsWith("{")) return@use null
                    val root = JSONObject(raw)
                    val vd = root.optJSONObject("videoDetails")
                    val mf = root.optJSONObject("microformat")?.optJSONObject("playerMicroformatRenderer")
                    val title = vd?.optString("title", "").orEmpty().trim()
                    val author = vd?.optString("author", "").orEmpty().trim()
                    val channelId = vd?.optString("channelId", "").orEmpty().trim()
                    val views = vd?.optString("viewCount", "")?.toLongOrNull() ?: -1L
                    val desc = vd?.optString("shortDescription", "").orEmpty().trim()
                    val rawDate = mf?.optString("publishDate", "").orEmpty()
                        .ifBlank { mf?.optString("uploadDate", "").orEmpty() }
                    val formattedDate = formatRuDate(rawDate)
                    val heightsSet = LinkedHashSet<Int>()
                    val sd = root.optJSONObject("streamingData")
                    if (sd != null) {
                        for (arrName in listOf("adaptiveFormats", "formats")) {
                            val arr = sd.optJSONArray(arrName) ?: continue
                            for (i in 0 until arr.length()) {
                                val f = arr.optJSONObject(i) ?: continue
                                val mime = f.optString("mimeType", "").lowercase(Locale.US)
                                if (mime.isNotBlank() && !mime.startsWith("video/")) continue
                                val qLabel = f.optString("qualityLabel", "")
                                val fromLabel = Regex("^(\\d{3,4})p").find(qLabel)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                                val rawW = f.optInt("width", 0)
                                val rawH = f.optInt("height", 0)
                                val eff = when {
                                    fromLabel >= 144 -> fromLabel
                                    rawW > 0 && rawH > 0 -> minOf(rawW, rawH)
                                    else -> rawH
                                }
                                val std = when {
                                    eff >= 2000 -> 2160
                                    eff >= 1350 -> 1440
                                    eff >= 1000 -> 1080
                                    eff >= 680 -> 720
                                    eff >= 440 -> 480
                                    eff >= 320 -> 360
                                    eff >= 210 -> 240
                                    eff >= 120 -> 144
                                    else -> 0
                                }
                                if (std > 0) heightsSet.add(std)
                            }
                        }
                    }
                    val sortedHeights = heightsSet.sortedDescending()
                    val sbSpec = root.optJSONObject("storyboards")
                        ?.optJSONObject("playerStoryboardSpecRenderer")
                        ?.optString("spec", "")
                        .orEmpty()
                        .trim()
                    if (title.isBlank() && author.isBlank() && desc.isBlank() && views < 0L && sortedHeights.isEmpty() && sbSpec.isBlank()) return@use null
                    VideoRuMeta(
                        title = title,
                        author = author,
                        channelId = channelId,
                        viewCount = views,
                        likeCount = -1L,
                        uploadDate = formattedDate,
                        description = desc,
                        availableHeights = sortedHeights,
                        storyboardSpec = sbSpec
                    )
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun formatRuDate(raw: String): String {
        val clean = raw.trim().take(10)
        val parts = clean.split("-")
        if (parts.size != 3) return raw.trim()
        val year = parts[0]
        val month = when (parts[1]) {
            "01" -> "янв."
            "02" -> "февр."
            "03" -> "мар."
            "04" -> "апр."
            "05" -> "мая"
            "06" -> "июн."
            "07" -> "июл."
            "08" -> "авг."
            "09" -> "сент."
            "10" -> "окт."
            "11" -> "нояб."
            "12" -> "дек."
            else -> parts[1]
        }
        val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
        return "$day $month $year г."
    }

    suspend fun loadComments(videoUrl: String): CommentsPageResult = withTimeout(22_000L) {
        withContext(Dispatchers.IO) {
            YouTubeRepository.ensureInitialized()
            val info = CommentsInfo.getInfo(ServiceList.YouTube, videoUrl)
                ?: return@withContext CommentsPageResult(emptyList(), null, 0, true)
            if (info.isCommentsDisabled) {
                return@withContext CommentsPageResult(emptyList(), null, 0, true)
            }
            CommentsPageResult(
                items = mapComments(info.relatedItems),
                nextPage = info.nextPage,
                totalCount = info.commentsCount,
                isDisabled = false
            )
        }
    }

    suspend fun loadMoreComments(videoUrl: String, nextPage: Page): CommentsPageResult = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            YouTubeRepository.ensureInitialized()
            val page = CommentsInfo.getMoreItems(ServiceList.YouTube, videoUrl, nextPage)
            CommentsPageResult(
                items = mapComments(page.items),
                nextPage = page.nextPage,
                totalCount = -1,
                isDisabled = false
            )
        }
    }

    suspend fun loadCommentReplies(videoUrl: String, repliesPage: Page): CommentsPageResult = withTimeout(20_000L) {
        withContext(Dispatchers.IO) {
            YouTubeRepository.ensureInitialized()
            val page = CommentsInfo.getMoreItems(ServiceList.YouTube, videoUrl, repliesPage)
            CommentsPageResult(
                items = mapComments(page.items),
                nextPage = page.nextPage,
                totalCount = -1,
                isDisabled = false
            )
        }
    }

    private fun mapComments(items: List<CommentsInfoItem>?): List<CommentItem> {
        if (items == null) return emptyList()
        val list = ArrayList<CommentItem>(items.size)
        for (c in items) {
            val cleanText = cleanHtml(c.commentText?.content)
            if (cleanText.isBlank()) continue
            val avatar = c.uploaderAvatars.maxByOrNull { it.width }?.url
                ?: c.uploaderAvatars.lastOrNull()?.url
            val cid = c.commentId?.takeIf { it.isNotBlank() }
                ?: "${c.uploaderName}_${cleanText.hashCode()}"
            val likes = c.likeCount.coerceAtLeast(0)
            val likeTxt = c.textualLikeCount?.takeIf { it.isNotBlank() }
                ?: if (likes > 0) formatShortCount(likes.toLong()) else ""
            list.add(
                CommentItem(
                    id = cid,
                    author = c.uploaderName?.takeIf { it.isNotBlank() } ?: "Пользователь",
                    authorUrl = c.uploaderUrl?.takeIf { it.isNotBlank() },
                    avatarUrl = avatar,
                    text = cleanText,
                    dateText = c.textualUploadDate.orEmpty(),
                    likeCount = likes,
                    likeCountText = likeTxt,
                    isPinned = c.isPinned,
                    isHearted = c.isHeartedByUploader,
                    replyCount = c.replyCount.coerceAtLeast(0),
                    repliesPage = c.replies
                )
            )
        }
        return list
    }

    private fun cleanHtml(raw: String?): String {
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

    fun formatShortCount(count: Long): String {
        if (count <= 0L) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1f млрд", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1f млн", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1f тыс.", count / 1_000.0)
            else -> count.toString()
        }
    }
}
