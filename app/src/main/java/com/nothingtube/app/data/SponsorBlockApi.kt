package com.nothingtube.app.data

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder

data class SponsorSegment(
    val uuid: String,
    val startSec: Float,
    val endSec: Float,
    val category: String
)

object SponsorBlockApi {
    private val cache = LruCache<String, List<SponsorSegment>>(96)

    fun categoryLabel(category: String): String = when (category) {
        "sponsor" -> "Спонсор"
        "selfpromo" -> "Самореклама"
        "intro" -> "Интро"
        "outro" -> "Аутро"
        "interaction" -> "Призыв подписаться"
        "preview" -> "Тизер"
        "filler" -> "Оффтоп"
        "music_offtopic" -> "Вставка"
        else -> "Реклама"
    }

    fun categoryColorArgb(category: String): Long = when (category) {
        "sponsor" -> 0xFF00D400L
        "selfpromo" -> 0xFFFFD600L
        "intro" -> 0xFF00E5FFL
        "outro" -> 0xFF448AFFL
        "interaction" -> 0xFFE040FBL
        "preview" -> 0xFF00B0FFL
        "filler" -> 0xFF9C27B0L
        "music_offtopic" -> 0xFFFF9100L
        else -> 0xFF30D158L
    }

    fun clearCache() {
        synchronized(cache) { cache.evictAll() }
    }

    suspend fun fetchSegments(videoId: String): List<SponsorSegment> {
        val safeId = videoId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (safeId.length != 11) return emptyList()
        if (!AppSettings.sbEnabled.value) return emptyList()
        val sbActiveCats = AppSettings.sbCategories.value.sorted()
        if (sbActiveCats.isEmpty()) return emptyList()
        val cacheKey = "$safeId|${sbActiveCats.joinToString(",")}"
        synchronized(cache) { cache.get(cacheKey) }?.let { return it }

        val catsQuery = sbActiveCats.joinToString("&") {
            "category=${URLEncoder.encode(it, "UTF-8")}"
        }
        val url = "https://sponsor.ajay.app/api/skipSegments?videoID=$safeId&$catsQuery&actionType=skip"

        return try {
            withTimeout(12_000L) {
                withContext(Dispatchers.IO) {
                    val req = Request.Builder()
                        .url(url)
                        .header("Accept", "application/json")
                        .header("User-Agent", "NothingTube/1.53")
                        .get()
                        .build()
                    NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                        if (resp.code == 404) {
                            synchronized(cache) { cache.put(cacheKey, emptyList()) }
                            return@withContext emptyList()
                        }
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful || !raw.startsWith("[")) {
                            NetworkClient.log("SponsorBlock HTTP ${resp.code}")
                            return@withContext emptyList()
                        }
                        val arr = JSONArray(raw)
                        val list = ArrayList<SponsorSegment>(arr.length())
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val seg = obj.optJSONArray("segment") ?: continue
                            if (seg.length() < 2) continue
                            val start = seg.optDouble(0, -1.0).toFloat()
                            val end = seg.optDouble(1, -1.0).toFloat()
                            if (start >= 0f && end > start + 0.4f) {
                                val uuid = obj.optString("UUID", "${safeId}_$i")
                                val cat = obj.optString("category", "sponsor")
                                list.add(SponsorSegment(uuid, start, end, cat))
                            }
                        }
                        val sorted = list.sortedBy { it.startSec }
                        synchronized(cache) { cache.put(cacheKey, sorted) }
                        if (sorted.isNotEmpty()) {
                            NetworkClient.log("SponsorBlock: найдено ${sorted.size} блоков")
                        }
                        sorted
                    }
                }
            }
        } catch (t: Throwable) {
            NetworkClient.log("SponsorBlock сбой: ${t.javaClass.simpleName}")
            emptyList()
        }
    }
}
