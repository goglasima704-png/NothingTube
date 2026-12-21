package com.nothingtube.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Collections
import java.util.Locale

object InvidiousFallback {
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val defaultInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be",
        "https://inv.perditum.com"
    )

    @Volatile
    private var cachedDynamic: List<String> = emptyList()
    @Volatile
    private var fetchedAt: Long = 0L
    @Volatile
    private var refreshInFlight: Boolean = false
    @Volatile
    private var lastWorkingInstance: String? = null

    private fun triggerBackgroundRefreshIfNeeded() {
        val now = System.currentTimeMillis()
        if (refreshInFlight || (cachedDynamic.isNotEmpty() && now - fetchedAt < 30 * 60_000L)) return
        refreshInFlight = true
        bgScope.launch {
            try {
                val dynamic = ArrayList<String>()
                val req = Request.Builder()
                    .url("https://api.invidious.io/instances.json?sort_by=health")
                    .header("Accept", "application/json")
                    .get()
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && raw.startsWith("[")) {
                        val arr = JSONArray(raw)
                        for (i in 0 until arr.length()) {
                            val entry = arr.optJSONArray(i) ?: continue
                            val meta = entry.optJSONObject(1) ?: continue
                            if (meta.optString("type", "") != "https") continue
                            if (!meta.optBoolean("api", false)) continue
                            val uri = meta.optString("uri", "").trim().trimEnd('/')
                            if (uri.startsWith("https://") && !uri.contains(".onion") && !uri.contains(".i2p")) {
                                dynamic.add(uri)
                            }
                            if (dynamic.size >= 5) break
                        }
                    }
                }
                if (dynamic.isNotEmpty()) {
                    val merged = LinkedHashSet<String>()
                    merged.addAll(dynamic)
                    merged.addAll(defaultInstances)
                    cachedDynamic = merged.toList()
                    fetchedAt = System.currentTimeMillis()
                }
            } catch (_: Throwable) {
            } finally {
                refreshInFlight = false
            }
        }
    }

    private fun resolveInstancesImmediate(): List<String> {
        triggerBackgroundRefreshIfNeeded()
        val baseList = cachedDynamic.ifEmpty { defaultInstances }
        val preferred = lastWorkingInstance
        return if (!preferred.isNullOrBlank()) {
            (listOf(preferred) + baseList.filter { it != preferred }).take(4)
        } else {
            baseList.take(4)
        }
    }

    suspend fun fetchStreamDetailsFast(videoUrl: String, forceProxy: Boolean = false): StreamDetails = coroutineScope {
        val videoId = InnerTubeFallback.extractVideoId(videoUrl)
            ?: throw IllegalStateException("Не удалось определить ID видео")

        val targets = resolveInstancesImmediate()
        val ch = Channel<StreamDetails?>(targets.size)
        val errors = Collections.synchronizedList(ArrayList<String>())

        val jobs = targets.map { base ->
            launch(Dispatchers.IO) {
                val host = base.substringAfter("://")
                try {
                    val req = Request.Builder()
                        .url("$base/api/v1/videos/$videoId")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    var parsed: StreamDetails? = null
                    NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful || !raw.startsWith("{")) {
                            errors.add("$host: HTTP ${resp.code}")
                            return@use
                        }
                        val json = JSONObject(raw)
                        if (json.optString("error", "").isNotBlank()) {
                            errors.add("$host: ${json.optString("error")}")
                            return@use
                        }
                        parsed = parseInvidiousResponse(videoUrl, videoId, base, json, forceProxy)
                    }
                    if (parsed != null && parsed!!.qualities.isNotEmpty()) {
                        lastWorkingInstance = base
                        NetworkClient.log("Invidious $host: OK (${parsed!!.qualities.size} кач.)")
                        ch.trySend(parsed)
                    } else {
                        ch.trySend(null)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    errors.add("$host: ${t.javaClass.simpleName}")
                    ch.trySend(null)
                }
            }
        }

        try {
            for (i in 0 until targets.size) {
                val res = ch.receive()
                if (res != null) {
                    jobs.forEach { it.cancel() }
                    return@coroutineScope res
                }
            }
        } finally {
            jobs.forEach { it.cancel() }
            ch.close()
        }

        throw IllegalStateException(errors.firstOrNull() ?: "Серверы Invidious не ответили")
    }

    suspend fun fetchProxyQuality(videoId: String, targetHeight: Int): VideoQualityOption? {
        return try {
            val details = fetchStreamDetailsFast("https://www.youtube.com/watch?v=$videoId", forceProxy = true)
            if (targetHeight <= 1) {
                details.qualities.firstOrNull { it.height <= 1 }
            } else {
                details.qualities.firstOrNull { it.height == targetHeight }
                    ?: details.qualities.filter { it.height >= 144 }.minByOrNull { kotlin.math.abs(it.height - targetHeight) }
                    ?: details.qualities.firstOrNull()
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun parseInvidiousResponse(
        videoUrl: String,
        videoId: String,
        base: String,
        json: JSONObject,
        forceProxy: Boolean
    ): StreamDetails {
        val ua = NetworkClient.USER_AGENT
        val title = json.optString("title", "").trim()
        val author = json.optString("author", "").trim()
        val authorId = json.optString("authorId", "").trim()
        val channelUrl = if (authorId.isNotBlank()) "https://www.youtube.com/channel/$authorId" else null
        val description = json.optString("description", "").trim()
        val views = json.optLong("viewCount", -1L)
        val meta = if (views >= 0L) YouTubeRepository.formatViews(views) else ""

        val adaptive = json.optJSONArray("adaptiveFormats") ?: JSONArray()
        val progressive = json.optJSONArray("formatStreams") ?: JSONArray()

        var bestAudioDirect: String? = null
        var bestAudioItag: String? = null
        var bestAudioScore = -1L
        data class VideoCand(val h: Int, val codecScore: Int, val url: String, val itag: String)
        val videoAdaptive = ArrayList<VideoCand>()

        for (i in 0 until adaptive.length()) {
            val item = adaptive.optJSONObject(i) ?: continue
            val type = item.optString("type", "").lowercase(Locale.US)
            val url = item.optString("url", "").trim()
            val itag = item.optString("itag", "").trim()
            if (url.isBlank() && itag.isBlank()) continue
            if (type.startsWith("audio/")) {
                val br = item.optString("bitrate", "0").toLongOrNull() ?: 0L
                val track = item.optJSONObject("audioTrack")
                val trackId = track?.optString("id", "").orEmpty()
                val trackName = track?.optString("displayName", "").orEmpty()
                val xtags = item.optString("xtags", "")
                val isDefault = track?.optBoolean("audioIsDefault", false) == true
                val isRussian = InnerTubeFallback.isExplicitRussianTrack(trackId, trackName, xtags)
                val isDesc = InnerTubeFallback.isAudioDescriptionTrack(trackName, xtags)
                val lowName = trackName.lowercase(Locale.US)
                val isOriginal = lowName.contains("оригинал") || lowName.contains("original")
                var score = br
                if (type.contains("mp4") || type.contains("mp4a")) score += 400_000_000L
                if (isDefault) score += 500_000_000L
                if (isOriginal) score += 1_000_000_000L
                if (isRussian) score += 5_000_000_000L
                if (isDesc) score -= 2_500_000_000L
                if (score > bestAudioScore) {
                    bestAudioScore = score
                    bestAudioDirect = url.ifBlank { null }
                    bestAudioItag = itag.ifBlank { null }
                }
            } else if (type.startsWith("video/") && type.contains("mp4")) {
                val h = parseQualityHeight(item.optString("qualityLabel", ""), item.optString("resolution", ""))
                if (h > 0) {
                    val codecScore = if (type.contains("avc1")) 3 else 2
                    videoAdaptive.add(VideoCand(h, codecScore, url, itag))
                }
            }
        }

        val sortedVideos = videoAdaptive.sortedWith(compareByDescending<VideoCand> { it.h }.thenByDescending { it.codecScore })
        val sampleVideoDirect = sortedVideos.firstOrNull { it.h in 360..1080 }?.url ?: sortedVideos.firstOrNull()?.url

        // Проверяем ОБА потока (и аудио, и видео) — если IP-блок даёт 403, используем прокси Invidious (local=true)
        val directBothOk = !forceProxy &&
            !bestAudioDirect.isNullOrBlank() &&
            !sampleVideoDirect.isNullOrBlank() &&
            InnerTubeFallback.isStreamReachable(bestAudioDirect, ua, false) &&
            InnerTubeFallback.isStreamReachable(sampleVideoDirect, ua, false)

        val proxyAudioUrl = bestAudioItag?.let { "$base/latest_version?id=$videoId&itag=$it&local=true" }
        val resolvedAudioUrl = if (directBothOk) bestAudioDirect else proxyAudioUrl
        val useProxy = !directBothOk

        val qualityMap = LinkedHashMap<Int, VideoQualityOption>()

        if (!resolvedAudioUrl.isNullOrBlank()) {
            sortedVideos.forEach { cand ->
                if (!qualityMap.containsKey(cand.h)) {
                    val chosenVideo = if (useProxy && cand.itag.isNotBlank()) {
                        "$base/latest_version?id=$videoId&itag=${cand.itag}&local=true"
                    } else if (cand.url.isNotBlank()) {
                        cand.url
                    } else if (cand.itag.isNotBlank()) {
                        "$base/latest_version?id=$videoId&itag=${cand.itag}&local=true"
                    } else {
                        ""
                    }
                    if (chosenVideo.isNotBlank()) {
                        qualityMap[cand.h] = VideoQualityOption(
                            label = if (cand.h >= 2160) "4K" else "${cand.h}P",
                            height = cand.h,
                            videoUrl = chosenVideo,
                            audioUrl = resolvedAudioUrl,
                            isVideoOnly = true,
                            isMp4 = true,
                            isHls = false,
                            userAgent = ua
                        )
                    }
                }
            }
        }

        for (i in 0 until progressive.length()) {
            val item = progressive.optJSONObject(i) ?: continue
            val directUrl = item.optString("url", "").trim()
            val itag = item.optString("itag", "").trim()
            val h = parseQualityHeight(item.optString("qualityLabel", ""), item.optString("resolution", ""))
            if (h > 0 && !qualityMap.containsKey(h)) {
                val chosen = if (useProxy && itag.isNotBlank()) {
                    "$base/latest_version?id=$videoId&itag=$itag&local=true"
                } else if (directUrl.isNotBlank()) {
                    directUrl
                } else if (itag.isNotBlank()) {
                    "$base/latest_version?id=$videoId&itag=$itag&local=true"
                } else {
                    ""
                }
                if (chosen.isNotBlank()) {
                    qualityMap[h] = VideoQualityOption(
                        label = "${h}P",
                        height = h,
                        videoUrl = chosen,
                        audioUrl = null,
                        isVideoOnly = false,
                        isMp4 = true,
                        isHls = false,
                        userAgent = ua
                    )
                }
            }
        }

        if (!resolvedAudioUrl.isNullOrBlank()) {
            qualityMap[1] = VideoQualityOption(
                label = "АУДИО",
                height = 1,
                videoUrl = resolvedAudioUrl,
                audioUrl = null,
                isVideoOnly = false,
                isMp4 = false,
                isHls = false,
                userAgent = ua
            )
        }

        return StreamDetails(
            url = videoUrl,
            title = title,
            channel = author,
            avatarUrl = null,
            metaText = meta,
            hlsUrl = null,
            streamUserAgent = ua,
            qualities = qualityMap.values.sortedByDescending { it.height },
            subtitles = emptyList(),
            related = emptyList(),
            description = description,
            channelUrl = channelUrl,
            likeCount = json.optLong("likeCount", -1L)
        )
    }

    private fun parseQualityHeight(label: String, resolution: String): Int {
        val fromLabel = label.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        if (fromLabel > 0) return fromLabel
        return resolution.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }
}
