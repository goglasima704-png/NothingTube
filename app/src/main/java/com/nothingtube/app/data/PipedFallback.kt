package com.nothingtube.app.data

import androidx.media3.common.MimeTypes
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object PipedFallback {
    private val instances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://api.piped.private.coffee",
        "https://pipedapi.adminforge.de",
        "https://pipedapi.in.projectsegfau.lt"
    )

    fun fetchStreamDetails(videoUrl: String): StreamDetails {
        val videoId = InnerTubeFallback.extractVideoId(videoUrl)
            ?: throw IllegalStateException("Неверный URL видео")

        var lastError = "Зеркала Piped недоступны"

        for (base in instances) {
            val host = base.substringAfter("://")
            try {
                NetworkClient.log("Piped зеркало: $host")
                val req = Request.Builder()
                    .url("$base/streams/$videoId")
                    .header("Accept", "application/json")
                    .get()
                    .build()

                NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string() ?: ""
                    if (!resp.isSuccessful || raw.isBlank()) {
                        lastError = "$host: HTTP ${resp.code}"
                        return@use
                    }
                    val json = JSONObject(raw)
                    val apiErr = json.optString("error", "")
                    if (apiErr.isNotBlank()) {
                        lastError = "$host: $apiErr"
                        return@use
                    }
                    val parsed = parsePipedJson(videoUrl, json)
                    if (parsed.qualities.isNotEmpty() || !parsed.hlsUrl.isNullOrBlank()) {
                        NetworkClient.log("Piped $host: OK (${parsed.qualities.size} кач.)")
                        return parsed
                    } else {
                        lastError = "$host: пустые потоки"
                    }
                }
            } catch (t: Throwable) {
                lastError = "$host: ${t.javaClass.simpleName}"
                NetworkClient.log("Piped $host сбой: ${t.javaClass.simpleName}")
            }
        }

        throw IllegalStateException(
            "YouTube блокирует этот IP (антибот), а резервные зеркала не ответили ($lastError). Попробуйте другой сервер VPN."
        )
    }

    private fun parsePipedJson(videoUrl: String, json: JSONObject): StreamDetails {
        val title = json.optString("title").ifBlank { "Без названия" }
        val uploader = json.optString("uploader").ifBlank { "YouTube" }
        val avatar = json.optString("uploaderAvatar").takeIf { it.isNotBlank() }
        val views = json.optLong("views", -1L)
        val uploadDate = json.optString("uploadDate", "")
        val meta = listOf(YouTubeRepository.formatViews(views), uploadDate)
            .filter { it.isNotBlank() }
            .joinToString("  •  ")

        val hlsUrl = json.optString("hls").takeIf { it.isNotBlank() && it != "null" }

        val audioArr = json.optJSONArray("audioStreams") ?: JSONArray()
        var bestAudioUrl: String? = null
        var bestAudioScore = -1L
        for (i in 0 until audioArr.length()) {
            val a = audioArr.optJSONObject(i) ?: continue
            val url = a.optString("url", "")
            if (url.isBlank()) continue
            val mime = a.optString("mimeType", "").lowercase(Locale.US)
            val bitrate = a.optLong("bitrate", 0L)
            val tId = a.optString("audioTrackId", "").ifBlank { a.optString("audioTrackLocale", "") }
            val tName = a.optString("audioTrackName", "")
            val isRu = InnerTubeFallback.isExplicitRussianTrack(tId, tName, "")
            val isDesc = InnerTubeFallback.isAudioDescriptionTrack(tName, "")
            var score = bitrate
            if (mime.contains("mp4") || mime.contains("m4a")) score += 400_000_000L
            if (isRu) score += 5_000_000_000L
            if (isDesc) score -= 2_500_000_000L
            if (score > bestAudioScore) {
                bestAudioScore = score
                bestAudioUrl = url
            }
        }

        val videoArr = json.optJSONArray("videoStreams") ?: JSONArray()
        val qualityMap = LinkedHashMap<Int, VideoQualityOption>()
        val adaptiveList = ArrayList<Triple<Int, Boolean, String>>()
        val progressiveList = ArrayList<Pair<Int, String>>()

        for (i in 0 until videoArr.length()) {
            val v = videoArr.optJSONObject(i) ?: continue
            val url = v.optString("url", "")
            if (url.isBlank()) continue
            val h = v.optInt("height", 0)
                .takeIf { it > 0 }
                ?: v.optString("quality", "").takeWhile { it.isDigit() }.toIntOrNull()
                ?: 0
            if (h <= 0) continue
            val videoOnly = v.optBoolean("videoOnly", true)
            val mime = v.optString("mimeType", "").lowercase(Locale.US)
            if (videoOnly) {
                adaptiveList.add(Triple(h, mime.contains("mp4"), url))
            } else {
                progressiveList.add(Pair(h, url))
            }
        }

        if (!bestAudioUrl.isNullOrBlank()) {
            adaptiveList
                .sortedWith(compareByDescending<Triple<Int, Boolean, String>> { it.first }.thenByDescending { it.second })
                .forEach { (h, _, url) ->
                    if (!qualityMap.containsKey(h)) {
                        qualityMap[h] = VideoQualityOption(
                            label = "${h}P",
                            height = h,
                            videoUrl = url,
                            audioUrl = bestAudioUrl,
                            isVideoOnly = true
                        )
                    }
                }
        }

        progressiveList
            .sortedByDescending { it.first }
            .forEach { (h, url) ->
                if (!qualityMap.containsKey(h)) {
                    qualityMap[h] = VideoQualityOption(
                        label = "${h}P",
                        height = h,
                        videoUrl = url,
                        audioUrl = null,
                        isVideoOnly = false
                    )
                }
            }

        val subsArr = json.optJSONArray("subtitles") ?: JSONArray()
        val subtitles = ArrayList<SubtitleOption>()
        val seenSubs = HashSet<String>()
        for (i in 0 until subsArr.length()) {
            val s = subsArr.optJSONObject(i) ?: continue
            val url = s.optString("url", "")
            val code = s.optString("code", "")
            if (url.isBlank() || code.isBlank()) continue
            val auto = s.optBoolean("autoGenerated", false)
            if (!seenSubs.add("${code}_$auto")) continue
            val name = s.optString("name").ifBlank { code.uppercase(Locale.US) }
            subtitles.add(
                SubtitleOption(
                    label = if (auto) "$name (АВТО)" else name,
                    languageTag = code,
                    url = url,
                    mimeType = MimeTypes.TEXT_VTT,
                    isAuto = auto
                )
            )
        }

        val relatedArr = json.optJSONArray("relatedStreams") ?: JSONArray()
        val related = ArrayList<VideoCardItem>()
        for (i in 0 until relatedArr.length()) {
            val r = relatedArr.optJSONObject(i) ?: continue
            if (r.optString("type", "stream") != "stream") continue
            val relPath = r.optString("url", "")
            if (relPath.isBlank()) continue
            val fullUrl = if (relPath.startsWith("http")) relPath else "https://www.youtube.com$relPath"
            val dur = r.optLong("duration", 0L)
            val isLive = dur <= 0L
            val rViews = YouTubeRepository.formatViews(r.optLong("views", -1L))
            val rDate = r.optString("uploadedDate", "")
            related.add(
                VideoCardItem(
                    id = fullUrl,
                    url = fullUrl,
                    title = r.optString("title").ifBlank { "Без названия" },
                    channel = r.optString("uploaderName").ifBlank { "YouTube" },
                    avatarUrl = r.optString("uploaderAvatar").takeIf { it.isNotBlank() },
                    thumbnailUrl = r.optString("thumbnail").takeIf { it.isNotBlank() },
                    durationText = if (isLive) "ЭФИР" else YouTubeRepository.formatDuration(dur),
                    metaText = listOf(rViews, rDate).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "YOUTUBE" },
                    isLive = isLive
                )
            )
        }

        return StreamDetails(
            url = videoUrl,
            title = title,
            channel = uploader,
            avatarUrl = avatar,
            metaText = meta,
            hlsUrl = hlsUrl,
            qualities = qualityMap.values.sortedByDescending { it.height },
            subtitles = subtitles,
            related = related
        )
    }
}
