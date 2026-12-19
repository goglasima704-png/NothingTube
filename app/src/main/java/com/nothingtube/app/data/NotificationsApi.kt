package com.nothingtube.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class NotifGroup {
    TODAY, THIS_WEEK, OLDER
}

data class NotificationEntry(
    val id: String,
    val videoId: String,
    val videoUrl: String,
    val title: String,
    val message: String,
    val channelName: String,
    val channelUrl: String?,
    val avatarUrl: String?,
    val thumbnailUrl: String,
    val timeText: String,
    val group: NotifGroup,
    val isShort: Boolean,
    val isUnread: Boolean,
    val publishedMs: Long
)

object NotificationsApi {
    private const val PREFS_NAME = "nothingtube_notifs_v1"
    private const val KEY_READ_IDS = "read_ids_json"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private const val WEB_CLIENT_VERSION = "2.20260901.00.00"

    fun getReadIds(context: Context): Set<String> {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_READ_IDS, null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            val set = HashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotBlank()) set.add(s)
            }
            set
        } catch (_: Throwable) {
            emptySet()
        }
    }

    fun markRead(context: Context, id: String) {
        markAllRead(context, listOf(id))
    }

    fun markAllRead(context: Context, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val set = getReadIds(context).toMutableList()
        for (id in ids) {
            if (id.isNotBlank() && id !in set) set.add(0, id)
        }
        val trimmed = set.take(250)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        sp.edit().putString(KEY_READ_IDS, arr.toString()).apply()
    }

    suspend fun fetchNotifications(
        context: Context,
        subscriptions: List<SubscribedChannel>
    ): List<NotificationEntry> = withContext(Dispatchers.IO) {
        val readIds = getReadIds(context)
        val collected = LinkedHashMap<String, NotificationEntry>()

        coroutineScope {
            val googleDef = async {
                if (YouTubeAuthManager.isLoggedIn()) fetchFromGoogleMenu(readIds) else emptyList()
            }
            val rssSubs = subscriptions
                .mapNotNull { sub ->
                    val cid = extractChannelId(sub.url)
                    if (cid != null) sub to cid else null
                }
                .take(10)
            val rssDefs = rssSubs.map { (sub, cid) ->
                async { fetchChannelRss(sub, cid, readIds) }
            }

            for (item in googleDef.await()) {
                if (!collected.containsKey(item.videoId)) collected[item.videoId] = item
            }
            for (batch in rssDefs.awaitAll()) {
                for (item in batch) {
                    if (!collected.containsKey(item.videoId)) collected[item.videoId] = item
                }
            }
        }

        collected.values
            .sortedByDescending { it.publishedMs }
            .take(40)
    }

    private suspend fun fetchFromGoogleMenu(readIds: Set<String>): List<NotificationEntry> {
        return try {
            withTimeout(9_000L) {
                val cookie = YouTubeAuthManager.getCookieString() ?: return@withTimeout emptyList()
                val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com") ?: return@withTimeout emptyList()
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
                    put("notificationsMenuRequestType", "NOTIFICATIONS_MENU_REQUEST_TYPE_INBOX")
                }
                val req = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/notification/get_notification_menu?prettyPrint=false")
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
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful || !raw.startsWith("{")) return@withTimeout emptyList()
                    val out = ArrayList<NotificationEntry>()
                    extractGoogleNotifications(JSONObject(raw), readIds, out, 0)
                    out
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun extractGoogleNotifications(
        node: Any?,
        readIds: Set<String>,
        out: MutableList<NotificationEntry>,
        depth: Int
    ) {
        if (node == null || depth > 26 || out.size >= 30) return
        when (node) {
            is JSONObject -> {
                val nr = node.optJSONObject("notificationRenderer")
                if (nr != null) {
                    parseGoogleNotif(nr, readIds)?.let { out.add(it) }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    extractGoogleNotifications(node.opt(keys.next()), readIds, out, depth + 1)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractGoogleNotifications(node.opt(i), readIds, out, depth + 1)
                }
            }
        }
    }

    private fun parseGoogleNotif(nr: JSONObject, readIds: Set<String>): NotificationEntry? {
        val nav = nr.optJSONObject("navigationEndpoint")
        val watchVid = nav?.optJSONObject("watchEndpoint")?.optString("videoId", "").orEmpty().trim()
        val reelVid = nav?.optJSONObject("reelWatchEndpoint")?.optString("videoId", "").orEmpty().trim()
        val vid = watchVid.ifBlank { reelVid }
        if (vid.length != 11) return null
        val isShort = reelVid.isNotBlank()
        val message = extractText(nr.optJSONObject("shortMessage")).trim()
        if (message.isBlank()) return null
        val sentTime = extractText(nr.optJSONObject("sentTimeText")).trim()
        val avatar = extractThumb(nr.optJSONObject("thumbnail"))
        val thumb = extractThumb(nr.optJSONObject("videoThumbnail"))
            ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        val isReadApi = nr.optBoolean("read", false)
        val id = nr.optString("notificationId", vid).ifBlank { vid }
        val (group, approxMs) = inferGroupFromText(sentTime)
        val url = if (isShort) "https://www.youtube.com/shorts/$vid" else "https://www.youtube.com/watch?v=$vid"
        val chName = message.substringBefore(":").takeIf { it.length in 2..36 && message.contains(":") }
            ?: "YouTube"
        val cleanMsg = if (chName != "YouTube") message.substringAfter(":").trim() else message
        return NotificationEntry(
            id = id,
            videoId = vid,
            videoUrl = url,
            title = cleanMsg.ifBlank { message },
            message = cleanMsg.ifBlank { message },
            channelName = chName,
            channelUrl = null,
            avatarUrl = avatar,
            thumbnailUrl = thumb,
            timeText = sentTime.ifBlank { "Недавно" },
            group = group,
            isShort = isShort,
            isUnread = !isReadApi && id !in readIds && vid !in readIds,
            publishedMs = approxMs
        )
    }

    private suspend fun fetchChannelRss(
        sub: SubscribedChannel,
        channelId: String,
        readIds: Set<String>
    ): List<NotificationEntry> {
        return try {
            withTimeout(5_500L) {
                val req = Request.Builder()
                    .url("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .header("Accept-Language", "ru-RU,ru;q=0.9")
                    .get()
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    val xml = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful || xml.isBlank()) return@withTimeout emptyList()
                    parseRssEntries(xml, sub, readIds)
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun parseRssEntries(
        xml: String,
        sub: SubscribedChannel,
        readIds: Set<String>
    ): List<NotificationEntry> {
        val out = ArrayList<NotificationEntry>()
        val entryRegex = Regex("<entry>([\\s\\S]*?)</entry>")
        val vidRegex = Regex("<yt:videoId>([^<]+)</yt:videoId>")
        val titleRegex = Regex("<title>([^<]+)</title>")
        val pubRegex = Regex("<published>([^<]+)</published>")
        val linkRegex = Regex("<link\\s+rel=\"alternate\"\\s+href=\"([^\"]+)\"") 
        val now = System.currentTimeMillis()

        for (m in entryRegex.findAll(xml).take(4)) {
            val block = m.groupValues[1]
            val vid = vidRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            if (vid.length != 11) continue
            val rawTitle = decodeXml(titleRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty())
                .ifBlank { "Новое видео" }
            val pubStr = pubRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val link = linkRegex.find(block)?.groupValues?.get(1).orEmpty()
            val isShort = link.contains("/shorts/", ignoreCase = true)
            val pubMs = parseIsoTime(pubStr)
            val ageMs = (now - pubMs).coerceAtLeast(0L)
            val group = when {
                ageMs < 24L * 3600_000L -> NotifGroup.TODAY
                ageMs < 7L * 24L * 3600_000L -> NotifGroup.THIS_WEEK
                else -> NotifGroup.OLDER
            }
            val url = if (isShort) "https://www.youtube.com/shorts/$vid" else "https://www.youtube.com/watch?v=$vid"
            val isRecent = ageMs < 3L * 24L * 3600_000L
            out.add(
                NotificationEntry(
                    id = "rss_$vid",
                    videoId = vid,
                    videoUrl = url,
                    title = rawTitle,
                    message = "Загружено видео «$rawTitle»",
                    channelName = sub.name,
                    channelUrl = sub.url,
                    avatarUrl = sub.avatarUrl,
                    thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                    timeText = formatRelativeRu(ageMs),
                    group = group,
                    isShort = isShort,
                    isUnread = isRecent && vid !in readIds && "rss_$vid" !in readIds,
                    publishedMs = pubMs
                )
            )
        }
        return out
    }

    private fun extractChannelId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return Regex("channel/(UC[a-zA-Z0-9_-]+)").find(url)?.groupValues?.get(1)
    }

    private fun parseIsoTime(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis() - 3L * 86_400_000L
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss'Z'")
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                val d = sdf.parse(raw)
                if (d != null) return d.time
            } catch (_: Throwable) {
            }
        }
        return System.currentTimeMillis() - 3L * 86_400_000L
    }

    private fun formatRelativeRu(ageMs: Long): String {
        val min = ageMs / 60_000L
        val hrs = min / 60L
        val days = hrs / 24L
        return when {
            min < 60L -> "${min.coerceAtLeast(1L)} мин. назад"
            hrs < 24L -> "$hrs ч. назад"
            days == 1L -> "1 день назад"
            days in 2L..4L -> "$days дня назад"
            days < 30L -> "$days дн. назад"
            else -> "${days / 30L} мес. назад"
        }
    }

    private fun inferGroupFromText(raw: String): Pair<NotifGroup, Long> {
        val now = System.currentTimeMillis()
        val lower = raw.lowercase(Locale.US)
        val num = Regex("(\\d+)").find(lower)?.groupValues?.get(1)?.toLongOrNull() ?: 1L
        return when {
            lower.contains("сек") || lower.contains("мин") || lower.contains("час") || lower.contains("hour") || lower.contains("min") ->
                NotifGroup.TODAY to (now - num * 3600_000L)
            lower.contains("дн") || lower.contains("ден") || lower.contains("day") -> {
                val g = if (num <= 7L) NotifGroup.THIS_WEEK else NotifGroup.OLDER
                g to (now - num * 86_400_000L)
            }
            else -> NotifGroup.OLDER to (now - 14L * 86_400_000L)
        }
    }

    private fun decodeXml(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")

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

    private fun extractThumb(obj: JSONObject?): String? {
        if (obj == null) return null
        val arr = obj.optJSONArray("thumbnails") ?: return null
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
