package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.util.LruCache
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs

object ContentFilterManager {
    private const val PREFS_NAME = "nothingtube_antispoiler_v1"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_WORDS = "blocked_words"
    private const val KEY_CHANNELS = "blocked_channels"

    @Volatile private var prefs: SharedPreferences? = null

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _blockedWords = MutableStateFlow<List<String>>(emptyList())
    val blockedWords: StateFlow<List<String>> = _blockedWords.asStateFlow()

    private val _blockedChannels = MutableStateFlow<List<String>>(emptyList())
    val blockedChannels: StateFlow<List<String>> = _blockedChannels.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _enabled.value = sp.getBoolean(KEY_ENABLED, true)
            _blockedWords.value = decodeList(sp.getString(KEY_WORDS, null))
            _blockedChannels.value = decodeList(sp.getString(KEY_CHANNELS, null))
        }
    }

    fun setEnabled(on: Boolean) {
        _enabled.value = on
        prefs?.edit()?.putBoolean(KEY_ENABLED, on)?.apply()
    }

    fun addBlockedWord(raw: String): Boolean {
        val clean = raw.trim().lowercase(Locale.getDefault()).take(40)
        if (clean.length < 2) return false
        val cur = _blockedWords.value
        if (cur.any { it.equals(clean, ignoreCase = true) }) return false
        val next = (listOf(clean) + cur).take(60)
        _blockedWords.value = next
        prefs?.edit()?.putString(KEY_WORDS, encodeList(next))?.apply()
        return true
    }

    fun removeBlockedWord(word: String) {
        val next = _blockedWords.value.filterNot { it.equals(word, ignoreCase = true) }
        _blockedWords.value = next
        prefs?.edit()?.putString(KEY_WORDS, encodeList(next))?.apply()
    }

    fun addBlockedChannel(raw: String): Boolean {
        val clean = raw.trim().take(60)
        if (clean.length < 2 || clean.equals("YouTube", ignoreCase = true)) return false
        val cur = _blockedChannels.value
        if (cur.any { it.equals(clean, ignoreCase = true) }) return false
        val next = (listOf(clean) + cur).take(80)
        _blockedChannels.value = next
        prefs?.edit()?.putString(KEY_CHANNELS, encodeList(next))?.apply()
        return true
    }

    fun removeBlockedChannel(channel: String) {
        val next = _blockedChannels.value.filterNot { it.equals(channel, ignoreCase = true) }
        _blockedChannels.value = next
        prefs?.edit()?.putString(KEY_CHANNELS, encodeList(next))?.apply()
    }

    fun isVideoAllowed(
        video: VideoCardItem,
        enabledNow: Boolean = _enabled.value,
        words: List<String> = _blockedWords.value,
        channels: List<String> = _blockedChannels.value
    ): Boolean {
        if (!enabledNow) return true
        if (channels.isNotEmpty()) {
            val ch = video.channel.trim()
            if (ch.isNotBlank() && channels.any { ch.equals(it, ignoreCase = true) }) {
                return false
            }
        }
        if (words.isNotEmpty()) {
            val title = video.title
            val ch = video.channel
            for (w in words) {
                if (w.isNotBlank() && (title.contains(w, ignoreCase = true) || ch.contains(w, ignoreCase = true))) {
                    return false
                }
            }
        }
        return true
    }

    private fun encodeList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotBlank()) out.add(s)
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }
}

@Immutable
data class SearchFilterState(
    val sort: String = "relevance",
    val date: String = "any",
    val duration: String = "any"
) {
    val isDefault: Boolean
        get() = sort == "relevance" && date == "any" && duration == "any"
}

object SearchFilterHelper {
    fun apply(items: List<VideoCardItem>, filter: SearchFilterState): List<VideoCardItem> {
        if (filter.isDefault) return items
        val filtered = items.filter { item ->
            val durOk = when (filter.duration) {
                "live" -> item.isLive
                "short" -> {
                    val s = parseDurationSec(item.durationText)
                    !item.isLive && s in 1..240
                }
                "medium" -> {
                    val s = parseDurationSec(item.durationText)
                    !item.isLive && s in 241..1200
                }
                "long" -> {
                    val s = parseDurationSec(item.durationText)
                    !item.isLive && s > 1200
                }
                else -> true
            }
            if (!durOk) return@filter false
            val dateOk = when (filter.date) {
                "today" -> parseAgeHours(item.metaText) <= 24L
                "week" -> parseAgeHours(item.metaText) <= 24L * 7L
                "month" -> parseAgeHours(item.metaText) <= 24L * 31L
                else -> true
            }
            dateOk
        }
        return when (filter.sort) {
            "views" -> filtered.sortedByDescending { it.viewCount }
            "date" -> filtered.sortedBy { parseAgeHours(it.metaText) }
            else -> filtered
        }
    }

    private fun parseDurationSec(raw: String): Int {
        val clean = raw.trim()
        if (clean.isBlank() || !clean.contains(":")) return -1
        val parts = clean.split(":").mapNotNull { it.trim().toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> -1
        }
    }

    private fun parseAgeHours(metaText: String): Long {
        val low = metaText.lowercase(Locale.getDefault())
        if (low.contains("эфир") || low.contains("live") || low.contains("сейчас")) return 0L
        val m = Regex("(\\d+)\\s*([a-zа-яё]+)").findAll(low)
        for (match in m) {
            val n = match.groupValues[1].toLongOrNull() ?: continue
            val unit = match.groupValues[2]
            when {
                unit.startsWith("сек") || unit.startsWith("sec") -> return 0L
                unit.startsWith("мин") || unit.startsWith("min") -> return 0L
                unit == "ч" || unit.startsWith("час") || unit.startsWith("hour") -> return n
                unit.startsWith("дн") || unit.startsWith("ден") || unit.startsWith("day") -> return n * 24L
                unit.startsWith("нед") || unit.startsWith("week") -> return n * 24L * 7L
                unit.startsWith("мес") || unit.startsWith("month") -> return n * 24L * 30L
                unit == "г" || unit.startsWith("год") || unit.startsWith("лет") || unit.startsWith("year") -> return n * 24L * 365L
            }
        }
        return Long.MAX_VALUE
    }
}

@Immutable
data class TranscriptCue(
    val startSec: Float,
    val endSec: Float,
    val text: String
)

object TranscriptSearchHelper {
    private val cache = LruCache<String, List<TranscriptCue>>(16)
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val VR_UA = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

    suspend fun loadCues(videoId: String?, subtitles: List<SubtitleOption>): List<TranscriptCue> = withContext(Dispatchers.IO) {
        val cacheKey = videoId?.takeIf { it.length == 11 } ?: subtitles.firstOrNull()?.url ?: return@withContext emptyList()
        synchronized(cache) { cache.get(cacheKey) }?.let { return@withContext it }

        val orderedUrls = ArrayList<String>()
        if (subtitles.isNotEmpty()) {
            val sorted = subtitles.sortedWith(
                compareByDescending<SubtitleOption> { it.languageTag.startsWith("ru", true) && !it.isAuto }
                    .thenByDescending { it.languageTag.startsWith("ru", true) }
                    .thenByDescending { it.languageTag.startsWith("en", true) && !it.isAuto }
                    .thenByDescending { it.languageTag.startsWith("en", true) }
                    .thenBy { it.isAuto }
            )
            sorted.take(2).forEach { orderedUrls.add(it.url) }
        }
        if (orderedUrls.isEmpty() && !videoId.isNullOrBlank() && videoId.length == 11) {
            fetchFallbackTrackUrl(videoId)?.let { orderedUrls.add(it) }
        }

        for (rawUrl in orderedUrls) {
            val vttUrl = if (rawUrl.contains("fmt=", true)) rawUrl else "$rawUrl&fmt=vtt"
            val cues = downloadAndParse(vttUrl)
            if (cues.isNotEmpty()) {
                synchronized(cache) { cache.put(cacheKey, cues) }
                return@withContext cues
            }
        }
        emptyList()
    }

    fun searchCues(cues: List<TranscriptCue>, query: String): List<TranscriptCue> {
        val q = query.trim()
        if (q.isBlank()) return cues.take(50)
        val tokens = q.split(' ').filter { it.isNotBlank() }
        return cues.filter { cue ->
            tokens.all { tok -> cue.text.contains(tok, ignoreCase = true) }
        }.take(120)
    }

    private fun fetchFallbackTrackUrl(videoId: String): String? {
        return try {
            val body = JSONObject().apply {
                put("videoId", videoId)
                put("context", JSONObject().put("client", JSONObject().apply {
                    put("clientName", "ANDROID_VR")
                    put("clientVersion", "1.65.10")
                    put("hl", "ru")
                    put("gl", "RU")
                    put("androidSdkVersion", 32)
                }))
            }
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                .post(body.toString().toRequestBody(JSON_MEDIA))
                .header("User-Agent", VR_UA)
                .header("X-YouTube-Client-Name", "28")
                .header("X-YouTube-Client-Version", "1.65.10")
                .build()
            NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string().orEmpty())
                val tracks = root.optJSONObject("captions")
                    ?.optJSONObject("playerCaptionsTracklistRenderer")
                    ?.optJSONArray("captionTracks") ?: return null
                var bestUrl: String? = null
                var bestScore = -1
                for (i in 0 until tracks.length()) {
                    val t = tracks.optJSONObject(i) ?: continue
                    val u = t.optString("baseUrl", "").trim()
                    if (u.isBlank()) continue
                    val lang = t.optString("languageCode", "").lowercase(Locale.US)
                    val isAsr = t.optString("kind", "") == "asr"
                    var score = 10
                    if (lang.startsWith("ru")) score += 100
                    else if (lang.startsWith("en")) score += 50
                    if (!isAsr) score += 20
                    if (score > bestScore) {
                        bestScore = score
                        bestUrl = u
                    }
                }
                bestUrl
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun downloadAndParse(url: String): List<TranscriptCue> {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", NetworkClient.USER_AGENT)
                .get()
                .build()
            val text = NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (text.isBlank()) return emptyList()
            if (text.trimStart().startsWith("<")) parseXmlCaptions(text) else parseVttCaptions(text)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun parseVttCaptions(raw: String): List<TranscriptCue> {
        val out = ArrayList<TranscriptCue>()
        val lines = raw.replace("\r\n", "\n").split("\n")
        var i = 0
        var lastText = ""
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.contains("-->")) {
                val parts = line.split("-->")
                val start = parseVttTime(parts.getOrNull(0).orEmpty())
                val end = parseVttTime(parts.getOrNull(1).orEmpty().substringBefore(" "))
                i++
                val sb = StringBuilder()
                while (i < lines.size && lines[i].isNotBlank()) {
                    if (sb.isNotEmpty()) sb.append(' ')
                    sb.append(lines[i].trim())
                    i++
                }
                val clean = cleanCaptionText(sb.toString())
                if (start >= 0f && clean.isNotBlank() && !clean.equals(lastText, ignoreCase = true)) {
                    lastText = clean
                    out.add(TranscriptCue(start, if (end > start) end else start + 3f, clean))
                }
            } else {
                i++
            }
        }
        return out
    }

    private fun parseXmlCaptions(raw: String): List<TranscriptCue> {
        val out = ArrayList<TranscriptCue>()
        val regex = Regex("<text[^>]*start=\"([0-9.]+)\"(?:[^>]*dur=\"([0-9.]+)\")?[^>]*>([\\s\\S]*?)</text>")
        var lastText = ""
        for (m in regex.findAll(raw)) {
            val start = m.groupValues[1].toFloatOrNull() ?: continue
            val dur = m.groupValues[2].toFloatOrNull() ?: 3f
            val clean = cleanCaptionText(m.groupValues[3])
            if (clean.isNotBlank() && !clean.equals(lastText, ignoreCase = true)) {
                lastText = clean
                out.add(TranscriptCue(start, start + dur, clean))
            }
        }
        return out
    }

    private fun parseVttTime(raw: String): Float {
        val clean = raw.trim().replace(',', '.')
        val parts = clean.split(":")
        return try {
            when (parts.size) {
                3 -> parts[0].toInt() * 3600f + parts[1].toInt() * 60f + parts[2].toFloat()
                2 -> parts[0].toInt() * 60f + parts[1].toFloat()
                else -> -1f
            }
        } catch (_: Throwable) {
            -1f
        }
    }

    private fun cleanCaptionText(raw: String): String {
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

@Immutable
data class HeatmapPeak(
    val peakSec: Float,
    val startSec: Float,
    val score: Float,
    val rank: Int
)

object HeatmapPeakHelper {
    fun extractTopPeaks(points: List<Float>, durationSec: Float, maxPeaks: Int = 5): List<HeatmapPeak> {
        if (points.size < 5 || durationSec < 20f) return emptyList()
        val maxVal = (points.maxOrNull() ?: 0f).coerceAtLeast(0.01f)
        val candidates = ArrayList<Pair<Int, Float>>()
        for (i in 1 until points.lastIndex) {
            val v = points[i]
            if (v >= points[i - 1] && v >= points[i + 1] && v >= maxVal * 0.35f) {
                candidates.add(i to (v / maxVal).coerceIn(0f, 1f))
            }
        }
        if (candidates.isEmpty()) {
            val bestIdx = points.indices.maxByOrNull { points[it] } ?: return emptyList()
            candidates.add(bestIdx to 1f)
        }
        candidates.sortByDescending { it.second }
        val minGapSec = (durationSec / 9f).coerceIn(14f, 45f)
        val picked = ArrayList<HeatmapPeak>()
        for ((idx, norm) in candidates) {
            val frac = idx.toFloat() / (points.size - 1).toFloat()
            val peakSec = (frac * durationSec).coerceIn(0f, (durationSec - 4f).coerceAtLeast(0f))
            if (picked.none { abs(it.peakSec - peakSec) < minGapSec }) {
                val startSec = (peakSec - 3f).coerceAtLeast(0f)
                picked.add(HeatmapPeak(peakSec = peakSec, startSec = startSec, score = norm, rank = picked.size + 1))
                if (picked.size >= maxPeaks) break
            }
        }
        return picked.sortedBy { it.startSec }
    }
}
