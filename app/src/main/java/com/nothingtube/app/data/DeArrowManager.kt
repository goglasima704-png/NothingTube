package com.nothingtube.app.data

import android.util.LruCache
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class DeArrowResult(
    val title: String?,
    val thumbnailUrl: String?
)

object DeArrowManager {
    private val cache = LruCache<String, DeArrowResult>(256)
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<DeArrowResult>>() 
    private val thumbIdRegex = Regex("/vi(?:_webp)?/([a-zA-Z0-9_-]{11})/")
    private val clickbaitEmojiRegex = Regex("[\\uD83D\\uDE31\\uD83E\\uDD2F\\uD83D\\uDD25\\uD83D\\uDC80\\uD83D\\uDEA8\\uD83D\\uDC49\\uD83D\\uDC47\\uD83D\\uDD34\\u2757\\u2753\\u26A1\\uD83D\\uDCA5\\uD83E\\uDD11\\uD83D\\uDCAF\\uD83D\\uDC40\\u2B55]+")
    private val clickbaitBracketRegex = Regex("(?i)\\s*[\\[(](?:шок|не кликбейт|смотреть до конца|вы не поверите|жесть|кликбейт|gone wrong|not clickbait|must watch)[!?.\\s]*[\\])]")
    private val preservedUpperTokens = setOf(
        "AI", "GPT", "HDR", "4K", "2K", "8K", "HD", "FHD", "FPS", "PC", "VPN", "DPI",
        "IOS", "USB", "RTX", "GTX", "CPU", "GPU", "SSD", "RAM", "TV", "OS", "UI", "UX",
        "API", "VIP", "PRO", "MAX", "GTA", "CS2", "DIY", "FAQ", "ASMR", "POV", "RPG",
        "MMO", "USA", "DLC", "OLED", "AMOLED", "RGB", "WiFi", "LTE", "5G", "APK", "MP4",
        "ПК", "США", "РФ", "СССР", "НЛО", "ДТП", "МВД", "ИИ", "ГТА", "КП"
    )

    fun extractVideoId(videoUrl: String?, thumbnailUrl: String?): String? {
        if (!videoUrl.isNullOrBlank()) {
            InnerTubeFallback.extractVideoId(videoUrl)?.let { return it }
        }
        if (!thumbnailUrl.isNullOrBlank()) {
            thumbIdRegex.find(thumbnailUrl)?.groupValues?.get(1)?.let { return it }
        }
        return null
    }

    fun neutralFrameThumbnail(videoId: String): String {
        return "https://i.ytimg.com/vi/$videoId/hq2.jpg"
    }

    fun getCached(videoId: String): DeArrowResult? {
        return synchronized(cache) { cache.get(videoId) }
    }

    fun cleanTitleLocal(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length < 4) return trimmed
        var cleaned = trimmed
            .replace(clickbaitBracketRegex, "")
            .replace(clickbaitEmojiRegex, "")
            .replace(Regex("!{2,}"), "!")
            .replace(Regex("\\?{2,}"), "?")
            .replace(Regex("[!?]{3,}"), "?")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

        if (cleaned.isBlank()) cleaned = trimmed

        val letters = cleaned.filter { it.isLetter() }
        val upperCount = letters.count { it.isUpperCase() }
        val isAllCaps = letters.length >= 6 && (upperCount.toFloat() / letters.length.toFloat()) >= 0.65f
        if (!isAllCaps) return cleaned

        val words = cleaned.split(" ")
        var isSentenceStart = true
        val normalized = words.map { token ->
            val core = token.trim { !it.isLetterOrDigit() }
            val hasDigitsAndLetters = core.any { it.isDigit() } && core.any { it.isLetter() }
            val result = when {
                core.isEmpty() -> token
                core.uppercase(Locale.ROOT) in preservedUpperTokens -> token
                hasDigitsAndLetters && core.length <= 6 -> token
                else -> {
                    val low = token.lowercase(Locale.getDefault())
                    if (isSentenceStart) {
                        val firstLetterIdx = low.indexOfFirst { it.isLetter() }
                        if (firstLetterIdx >= 0) {
                            low.substring(0, firstLetterIdx) +
                                low[firstLetterIdx].uppercaseChar() +
                                low.substring(firstLetterIdx + 1)
                        } else low
                    } else low
                }
            }
            isSentenceStart = token.endsWith(".") || token.endsWith("!") || token.endsWith("?") ||
                token.endsWith(":") || token == "|" || token == "—" || token == "-"
            result
        }
        return normalized.joinToString(" ").trim()
    }

    suspend fun fetchBranding(videoId: String): DeArrowResult {
        val safeId = videoId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (safeId.length != 11) return DeArrowResult(null, null)
        synchronized(cache) { cache.get(safeId) }?.let { return it }

        val existing = inFlight[safeId]
        if (existing != null) {
            return try {
                existing.await()
            } catch (_: Throwable) {
                DeArrowResult(null, null)
            }
        }

        val deferred = CompletableDeferred<DeArrowResult>()
        val prev = inFlight.putIfAbsent(safeId, deferred)
        if (prev != null) {
            return try {
                prev.await()
            } catch (_: Throwable) {
                DeArrowResult(null, null)
            }
        }

        val result = try {
            withTimeout(3_500L) {
                withContext(Dispatchers.IO) {
                    val req = Request.Builder()
                        .url("https://sponsor.ajay.app/api/branding?videoID=$safeId")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            return@use DeArrowResult(null, null)
                        }
                        val raw = resp.body?.string().orEmpty()
                        if (!raw.startsWith("{")) {
                            return@use DeArrowResult(null, null)
                        }
                        val root = JSONObject(raw)
                        var bestTitle: String? = null
                        val titlesArr = root.optJSONArray("titles")
                        if (titlesArr != null) {
                            var bestVotes = Int.MIN_VALUE
                            for (i in 0 until titlesArr.length()) {
                                val item = titlesArr.optJSONObject(i) ?: continue
                                if (item.optBoolean("original", false)) continue
                                val votes = item.optInt("votes", 0)
                                val locked = item.optBoolean("locked", false)
                                val rawTitle = item.optString("title", "").trim()
                                if (rawTitle.isBlank()) continue
                                val score = if (locked) Int.MAX_VALUE else votes
                                if (votes >= 0 && score >= bestVotes) {
                                    bestVotes = score
                                    bestTitle = rawTitle.replace(Regex("(?<=^|\\s)>"), "").trim()
                                }
                            }
                        }

                        var bestThumb: String? = null
                        val thumbsArr = root.optJSONArray("thumbnails")
                        if (thumbsArr != null) {
                            var bestVotes = Int.MIN_VALUE
                            for (i in 0 until thumbsArr.length()) {
                                val item = thumbsArr.optJSONObject(i) ?: continue
                                if (item.optBoolean("original", false)) continue
                                val votes = item.optInt("votes", 0)
                                val locked = item.optBoolean("locked", false)
                                val ts = item.optDouble("timestamp", -1.0)
                                val score = if (locked) Int.MAX_VALUE else votes
                                if (ts >= 0.0 && votes >= 0 && score >= bestVotes) {
                                    bestVotes = score
                                    bestThumb = "https://dearrow-thumb.ajay.app/api/v1/getThumbnail?videoID=$safeId&time=${String.format(Locale.US, "%.2f", ts)}"
                                }
                            }
                        }
                        DeArrowResult(bestTitle, bestThumb)
                    }
                }
            }
        } catch (_: Throwable) {
            DeArrowResult(null, null)
        } finally {
            inFlight.remove(safeId)
        }

        synchronized(cache) { cache.put(safeId, result) }
        deferred.complete(result)
        return result
    }
}
