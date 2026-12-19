package com.nothingtube.app.data

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import org.json.JSONArray

data class SponsorSegment(
    val uuid: String,
    val startSec: Float,
    val endSec: Float,
    val category: String
)

object SponsorBlockApi {
    private val cache = LruCache<String, List<SponsorSegment>>(48)

    suspend fun fetchSegments(videoId: String): List<SponsorSegment> {
        val safeId = videoId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (safeId.length != 11) return emptyList()
        if (!AppSettings.sbEnabled.value) return emptyList()
        val sbActiveCats = AppSettings.sbCategories.value.sorted()
        if (sbActiveCats.isEmpty()) return emptyList()
        synchronized(cache) { cache.get("$safeId|${sbActiveCats.joinToString(",")}") }?.let { return it }

        return try {
            withTimeout(10_000L) {
                withContext(Dispatchers.IO) {
                    val url =
                        "https://sponsor.ajay.app/api/skipSegments?videoID=$safeId&categories=" + java.net.URLEncoder.encode(AppSettings.sbCategories.value.sorted().joinToString(",", "[", "]") { "\"$it\"" }, "UTF-8")
                    val req = Request.Builder()
                        .url(url)
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                        if (resp.code == 404) {
                            synchronized(cache) { cache.put(safeId, emptyList()) }
                            return@withContext emptyList()
                        }
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful || !raw.startsWith("[")) {
                            return@withContext emptyList()
                        }
                        val arr = JSONArray(raw)
                        val list = ArrayList<SponsorSegment>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val seg = obj.optJSONArray("segment") ?: continue
                            if (seg.length() < 2) continue
                            val start = seg.optDouble(0, -1.0).toFloat()
                            val end = seg.optDouble(1, -1.0).toFloat()
                            if (start >= 0f && end > start + 0.5f) {
                                val uuid = obj.optString("UUID", "${safeId}_$i")
                                val cat = obj.optString("category", "sponsor")
                                list.add(SponsorSegment(uuid, start, end, cat))
                            }
                        }
                        val sorted = list.sortedBy { it.startSec }
                        synchronized(cache) { cache.put(safeId, sorted) }
                        if (sorted.isNotEmpty()) {
                            NetworkClient.log("SponsorBlock: найдено ${sorted.size} блоков")
                        }
                        sorted
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
