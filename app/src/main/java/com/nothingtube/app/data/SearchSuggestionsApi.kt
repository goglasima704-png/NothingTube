package com.nothingtube.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder

object SearchSuggestionsApi {
    suspend fun fetchSuggestions(query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            withTimeout(4_000L) {
                withContext(Dispatchers.IO) {
                    val encoded = URLEncoder.encode(trimmed, "UTF-8")
                    val url = "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&hl=ru&q=$encoded"
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", NetworkClient.USER_AGENT)
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful || !raw.startsWith("[")) return@withContext emptyList()
                        val root = JSONArray(raw)
                        val arr = root.optJSONArray(1) ?: return@withContext emptyList()
                        val out = ArrayList<String>(arr.length())
                        for (i in 0 until arr.length()) {
                            val s = arr.optString(i, "").trim()
                            if (s.isNotBlank() && !s.equals(trimmed, ignoreCase = true)) {
                                out.add(s)
                            }
                            if (out.size >= 10) break
                        }
                        out
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
