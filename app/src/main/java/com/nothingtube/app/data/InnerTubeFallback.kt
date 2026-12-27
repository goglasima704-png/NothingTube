package com.nothingtube.app.data

import androidx.media3.common.MimeTypes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.Collections
import java.util.Locale

data class RussianAudioTrack(
    val url: String,
    val userAgent: String,
    val isHls: Boolean = false,
    val isMp4: Boolean = true
)

data class YouTubeAudioTrackOption(
    val id: String,
    val label: String,
    val languageCode: String,
    val url: String,
    val userAgent: String,
    val isRussian: Boolean,
    val isOriginal: Boolean,
    val isAutoDub: Boolean,
    val isHls: Boolean = false,
    val isMp4: Boolean = true
)

object InnerTubeFallback {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    @Volatile var lastWorkingProfileLabel: String? = null
    @Volatile private var lastWorkingProfileVpn: String? = null
    @Volatile private var lastWorkingProfileDpi: String? = null
    @Volatile private var lastDpiPresetVerifiedAtMs: Long = 0L
    @Volatile private var lastDpiPresetVerifiedId: String? = null
    @Volatile private var botCheckDetectedAtMs: Long = 0L
    private val nativeRuAudioCache = android.util.LruCache<String, RussianAudioTrack>(64)
    private val audioTracksCache = android.util.LruCache<String, List<YouTubeAudioTrackOption>>(64)
    private val videoIdCache = android.util.LruCache<String, String>(256)
    private val videoIdVRegex = Regex("[?&]v=([a-zA-Z0-9_-]{11})")
    private val videoIdPathRegex = Regex("(?:youtu\\.be/|/shorts/|/live/|/embed/)([a-zA-Z0-9_-]{11})")
    private val verifiedMediaHosts = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun isBotCheckActive(): Boolean {
        val ts = botCheckDetectedAtMs
        return ts > 0L && (System.currentTimeMillis() - ts) < 1_800_000L
    }

    fun clearVerifiedHosts() {
        verifiedMediaHosts.clear()
        lastDpiPresetVerifiedAtMs = 0L
        lastDpiPresetVerifiedId = null
        botCheckDetectedAtMs = 0L
    }

    fun getCachedYouTubeAudioTracks(videoId: String?): List<YouTubeAudioTrackOption> {
        if (videoId.isNullOrBlank()) return emptyList()
        return synchronized(audioTracksCache) { audioTracksCache.get(videoId.trim()) }.orEmpty()
    }
    private val selectedRuAudioVideoIds = Collections.synchronizedSet(HashSet<String>())

    fun didSelectRussianAudioFor(videoId: String?): Boolean {
        if (videoId.isNullOrBlank()) return false
        return selectedRuAudioVideoIds.contains(videoId.trim())
    }

    private const val IOS_UA =
        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
    private const val SAFARI_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.2 Safari/605.1.15"
    private const val TIZEN_UA =
        "Mozilla/5.0 (SMART-TV; LINUX; Tizen 6.5) AppleWebKit/537.36 (KHTML, like Gecko) 85.0.4183.93/6.5 TV Safari/537.36"
    private const val VR_UA =
        "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

    private data class ClientProfile(
        val label: String,
        val name: String,
        val version: String,
        val clientId: String,
        val userAgent: String,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val osName: String? = null,
        val osVersion: String? = null,
        val androidSdk: Int? = null,
        val referer: String? = null,
        val isEmbed: Boolean = false,
        val preferHls: Boolean = false,
        val supportsWebAuth: Boolean = false
    )

    private val profiles = listOf(
        ClientProfile(
            label = "ANDROID_VR",
            name = "ANDROID_VR",
            version = "1.65.10",
            clientId = "28",
            userAgent = VR_UA,
            deviceMake = "Oculus",
            deviceModel = "Quest 3",
            osName = "Android",
            osVersion = "12L",
            androidSdk = 32
        ),
        ClientProfile(
            label = "IOS",
            name = "IOS",
            version = "20.10.4",
            clientId = "5",
            userAgent = IOS_UA,
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            osName = "iPhone",
            osVersion = "18.3.2.22D82",
            preferHls = true
        ),
        ClientProfile(
            label = "VISIONOS",
            name = "VISIONOS",
            version = "1.02",
            clientId = "101",
            userAgent = SAFARI_UA,
            deviceMake = "Apple",
            deviceModel = "RealityDevice14,1",
            osName = "visionOS",
            osVersion = "2.0",
            preferHls = true
        ),
        ClientProfile(
            label = "TV_AUTH",
            name = "TVHTML5",
            version = "7.20260218.19.00",
            clientId = "7",
            userAgent = TIZEN_UA,
            referer = "https://www.youtube.com/tv",
            supportsWebAuth = true
        ),
        ClientProfile(
            label = "MWEB_AUTH",
            name = "MWEB",
            version = "2.20251201.00.00",
            clientId = "2",
            userAgent = SAFARI_UA,
            referer = "https://m.youtube.com/",
            preferHls = true,
            supportsWebAuth = true
        ),
        ClientProfile(
            label = "EMBED_AUTH",
            name = "WEB_EMBEDDED_PLAYER",
            version = "1.20260707.01.00",
            clientId = "56",
            userAgent = SAFARI_UA,
            referer = "https://www.youtube-nocookie.com/",
            isEmbed = true,
            preferHls = true,
            supportsWebAuth = true
        )
    )

    fun extractVideoId(videoUrl: String): String? {
        val clean = videoUrl.trim()
        if (clean.length == 11) return clean
        synchronized(videoIdCache) { videoIdCache.get(clean) }?.let { return it }
        val found = videoIdVRegex.find(clean)?.groupValues?.get(1)
            ?: videoIdPathRegex.find(clean)?.groupValues?.get(1)
        if (found != null) {
            synchronized(videoIdCache) { videoIdCache.put(clean, found) }
        }
        return found
    }

    private fun probeStreamError(url: String, userAgent: String, isHls: Boolean): String? {
        return try {
            val b = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "*/*")
                .get()
            if (!isHls) {
                b.header("Range", "bytes=0-1023")
            }
            NetworkClient.probeHttpClient.newCall(b.build()).execute().use { resp ->
                if (resp.code == 200 || resp.code == 206) null else "Stream HTTP ${resp.code}"
            }
        } catch (t: Throwable) {
            "Stream ${t.javaClass.simpleName}"
        }
    }

    private suspend fun probeStreamErrorSuspend(url: String, userAgent: String, isHls: Boolean): String? {
        if (NothingDpiProxy.isVpnActive.value) return null
        if (!isHls && FastStartByteCache.hasAtLeast(url, 18_432)) return null
        val hostKey = try { URI(url).host.orEmpty() } catch (_: Throwable) { "" }
        val now = System.currentTimeMillis()
        if (hostKey.isNotBlank()) {
            val verifiedAt = verifiedMediaHosts[hostKey]
            if (verifiedAt != null && now - verifiedAt < 120_000L) return null
        }
        val curPreset = NativeByeDpiEngine.activePresetId
        if (!curPreset.isNullOrBlank() && curPreset == lastDpiPresetVerifiedId && (now - lastDpiPresetVerifiedAtMs) < 45_000L) {
            return null
        }
        return try {
            val isGv = url.contains("googlevideo.com", ignoreCase = true)
            val targetBytes = 65_536
            val reqUrl = if (!isHls && isGv && !url.contains("range=", ignoreCase = true)) {
                val sep = if (url.contains("?")) "&" else "?"
                "${url}${sep}range=0-${targetBytes - 1}"
            } else {
                url
            }
            val b = Request.Builder()
                .url(reqUrl)
                .header("User-Agent", userAgent)
                .header("Accept", "*/*")
                .get()
            if (!isHls && !isGv) {
                b.header("Range", "bytes=0-${targetBytes - 1}")
            }
            val result = withTimeoutOrNull(2_400L) {
                NetworkClient.executeCancellable(NetworkClient.streamingHttpClient, b.build()).use { resp ->
                    if (resp.code != 200 && resp.code != 206) return@use "Stream HTTP ${resp.code}"
                    if (!isHls) {
                        val body = resp.body ?: return@use "Stream Empty"
                        val ins = body.byteStream()
                        val out = java.io.ByteArrayOutputStream(targetBytes)
                        val buf = ByteArray(16_384)
                        while (out.size() < targetBytes) {
                            val n = ins.read(buf, 0, minOf(buf.size, targetBytes - out.size()))
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                        val downloaded = out.toByteArray()
                        if (downloaded.size < 18_432) {
                            if (hostKey.isNotBlank()) NothingDpiProxy.reportVideo16kStall(hostKey)
                            return@use "Stream 16KB stall"
                        }
                        FastStartByteCache.put(url, downloaded)
                    }
                    null
                }
            } ?: "Stream Timeout"
            if (result == null) {
                val okAt = System.currentTimeMillis()
                if (hostKey.isNotBlank()) {
                    if (verifiedMediaHosts.size > 64) verifiedMediaHosts.clear()
                    verifiedMediaHosts[hostKey] = okAt
                }
                if (!curPreset.isNullOrBlank()) {
                    lastDpiPresetVerifiedId = curPreset
                    lastDpiPresetVerifiedAtMs = okAt
                }
            }
            result
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            "Stream ${t.javaClass.simpleName}"
        }
    }

    fun isStreamReachable(url: String, userAgent: String, isHls: Boolean): Boolean {
        return probeStreamError(url, userAgent, isHls) == null
    }

    internal fun isExplicitRussianTrack(trackId: String, trackName: String, xtags: String): Boolean {
        val id = trackId.lowercase(Locale.US)
        val name = trackName.lowercase(Locale.US)
        val xt = xtags.lowercase(Locale.US)
        return id == "ru" || id.startsWith("ru.") || id.startsWith("ru-") || id.startsWith("ru_") ||
            name.contains("рус") || name.contains("russian") ||
            xt.contains("lang=ru")
    }

    internal fun isAudioDescriptionTrack(trackName: String, xtags: String): Boolean {
        val name = trackName.lowercase(Locale.US)
        val xt = xtags.lowercase(Locale.US)
        return name.contains("descriptive") || name.contains("описан") || name.contains("тифло") ||
            xt.contains("acont=descriptive")
    }

    internal fun isAutoDubTrack(trackName: String, xtags: String, url: String): Boolean {
        val name = trackName.lowercase(Locale.US)
        val xt = xtags.lowercase(Locale.US)
        val u = url.lowercase(Locale.US)
        return xt.contains("dubbed-auto") || u.contains("dubbed-auto") ||
            name.contains("auto-dub") || name.contains("автоперевод") || name.contains("автодубляж")
    }

    suspend fun fetchAllYouTubeAudioTracks(videoId: String): List<YouTubeAudioTrackOption> {
        val safeId = videoId.trim()
        if (safeId.length != 11) return emptyList()
        val cached = getCachedYouTubeAudioTracks(safeId)
        if (cached.size >= 2 || cached.any { it.isRussian }) return cached
        val audioProfiles = listOfNotNull(
            profiles.firstOrNull { it.label == "ANDROID_VR" },
            profiles.firstOrNull { it.label == "IOS" },
            profiles.firstOrNull { it.label == "TV_AUTH" && YouTubeAuthManager.isLoggedIn() }
        )
        return withTimeoutOrNull(5_500L) {
            for (profile in audioProfiles) {
                try {
                    val useAuth = profile.supportsWebAuth && YouTubeAuthManager.isLoggedIn()
                    val root = requestPlayer(safeId, profile, useAuth)
                    val streamingData = root.optJSONObject("streamingData") ?: continue
                    val collected = LinkedHashMap<String, Pair<Long, YouTubeAudioTrackOption>>()
                    val adaptive = streamingData.optJSONArray("adaptiveFormats")
                    if (adaptive != null) {
                        for (i in 0 until adaptive.length()) {
                            val item = adaptive.optJSONObject(i) ?: continue
                            val url = item.optString("url", "")
                            if (url.isBlank()) continue
                            val mime = item.optString("mimeType", "").lowercase(Locale.US)
                            if (!mime.startsWith("audio/")) continue
                            val isMp4 = mime.contains("mp4") || mime.contains("mp4a")
                            val audioTrack = item.optJSONObject("audioTrack")
                            val trackId = audioTrack?.optString("id", "").orEmpty()
                            val trackName = audioTrack?.optString("displayName", "").orEmpty()
                            val xtags = item.optString("xtags", "")
                            if (isAudioDescriptionTrack(trackName, xtags)) continue
                            val urlRu = url.contains("lang%3Dru", true) || url.contains("lang=ru", true)
                            val isRu = isExplicitRussianTrack(trackId, trackName, xtags) || urlRu
                            val isAuto = isAutoDubTrack(trackName, xtags, url)
                            val lowName = trackName.lowercase(Locale.US)
                            val isOrig = lowName.contains("оригинал") || lowName.contains("original") ||
                                (audioTrack?.optBoolean("audioIsDefault", false) == true && !isRu)
                            val langCode = when {
                                isRu -> "ru"
                                trackId.isNotBlank() -> trackId.substringBefore(".").substringBefore("-").lowercase(Locale.US)
                                else -> "orig"
                            }
                            val key = "${langCode}_${if (isAuto) "auto" else "std"}"
                            val niceLabel = when {
                                isRu && isAuto -> "Русский (Автодубляж YouTube)"
                                isRu -> "Русский (Дубляж YouTube)"
                                trackName.isNotBlank() -> trackName
                                isOrig -> "Оригинал"
                                else -> langCode.uppercase(Locale.US)
                            }
                            val score = item.optLong("bitrate", 0L) + (if (isMp4) 500_000_000L else 0L)
                            val prev = collected[key]
                            if (prev == null || score > prev.first) {
                                collected[key] = score to YouTubeAudioTrackOption(
                                    id = key,
                                    label = niceLabel,
                                    languageCode = langCode,
                                    url = url,
                                    userAgent = profile.userAgent,
                                    isRussian = isRu,
                                    isOriginal = isOrig,
                                    isAutoDub = isAuto,
                                    isHls = false,
                                    isMp4 = isMp4
                                )
                            }
                        }
                    }
                    if (collected.isEmpty()) {
                        val rawHls = streamingData.optString("hlsManifestUrl").takeIf { it.isNotBlank() }
                        if (!rawHls.isNullOrBlank()) {
                            val hlsList = parseAllHlsAudioTracks(rawHls, profile.userAgent)
                            hlsList.forEach { t -> collected[t.id] = 1L to t }
                        }
                    }
                    val list = collected.values.map { it.second }.sortedWith(
                        compareByDescending<YouTubeAudioTrackOption> { it.isRussian && !it.isAutoDub }
                            .thenByDescending { it.isRussian }
                            .thenByDescending { it.isOriginal }
                    )
                    if (list.isNotEmpty()) {
                        val ru = list.firstOrNull { it.isRussian }
                        val checkTrack = ru ?: list.first()
                        if (probeStreamErrorSuspend(checkTrack.url, checkTrack.userAgent, checkTrack.isHls) == null) {
                            synchronized(audioTracksCache) { audioTracksCache.put(safeId, list) }
                            if (ru != null) {
                                synchronized(nativeRuAudioCache) {
                                    nativeRuAudioCache.put(safeId, RussianAudioTrack(ru.url, ru.userAgent, ru.isHls, ru.isMp4))
                                }
                            }
                            NetworkClient.log("YT аудиодорожки (${profile.label}): ${list.size} шт.${if (ru != null) " • RU OK" else ""}")
                            return@withTimeoutOrNull list
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }
            emptyList()
        } ?: emptyList()
    }

    private suspend fun parseAllHlsAudioTracks(masterUrl: String, ua: String): List<YouTubeAudioTrackOption> {
        return try {
            val req = Request.Builder().url(masterUrl).header("User-Agent", ua).get().build()
            val text = NetworkClient.executeCancellable(NetworkClient.probeHttpClient, req).use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (text.isBlank()) return emptyList()
            val map = LinkedHashMap<String, YouTubeAudioTrackOption>()
            for (line in text.lines()) {
                val trimmed = line.trim()
                if (!trimmed.startsWith("#EXT-X-MEDIA:") || !trimmed.contains("TYPE=AUDIO", true)) continue
                val low = trimmed.lowercase(Locale.US)
                if (low.contains("descriptive") || low.contains("describes-video") || low.contains("описан")) continue
                val uri = Regex("URI=\"([^\"]+)\"").find(trimmed)?.groupValues?.get(1) ?: continue
                val lang = Regex("LANGUAGE=\"([^\"]+)\"").find(trimmed)?.groupValues?.get(1).orEmpty().lowercase(Locale.US)
                val name = Regex("NAME=\"([^\"]+)\"").find(trimmed)?.groupValues?.get(1).orEmpty()
                val isRu = lang == "ru" || lang.startsWith("ru-") || name.lowercase(Locale.US).contains("рус") || name.lowercase(Locale.US).contains("russian")
                val isOrig = low.contains("оригинал") || low.contains("original") || (low.contains("default=yes") && !isRu)
                val isAuto = low.contains("auto") || low.contains("авто")
                val key = "hls_${lang.ifBlank { name.lowercase(Locale.US) }}_${if (isAuto) "auto" else "std"}"
                if (!map.containsKey(key)) {
                    map[key] = YouTubeAudioTrackOption(
                        id = key,
                        label = when {
                            isRu && isAuto -> "Русский (Автодубляж YouTube)"
                            isRu -> "Русский (Дубляж YouTube)"
                            name.isNotBlank() -> name
                            isOrig -> "Оригинал"
                            else -> lang.uppercase(Locale.US).ifBlank { "Аудио" }
                        },
                        languageCode = if (isRu) "ru" else lang.ifBlank { "orig" },
                        url = resolveUrl(masterUrl, uri),
                        userAgent = ua,
                        isRussian = isRu,
                        isOriginal = isOrig,
                        isAutoDub = isAuto,
                        isHls = true,
                        isMp4 = false
                    )
                }
            }
            map.values.toList()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun fetchRussianAudioStream(videoId: String): Pair<String, String>? {
        return fetchRussianAudioTrack(videoId, mp4Only = true)?.let { it.url to it.userAgent }
    }

    suspend fun fetchRussianAudioTrack(videoId: String, mp4Only: Boolean = false): RussianAudioTrack? {
        val safeId = videoId.trim()
        if (safeId.length != 11) return null
        synchronized(nativeRuAudioCache) { nativeRuAudioCache.get(safeId) }?.let { cached ->
            if (!mp4Only || (cached.isMp4 && !cached.isHls)) return cached
        }
        val audioProfiles = listOfNotNull(
            profiles.firstOrNull { it.label == "ANDROID_VR" },
            profiles.firstOrNull { it.label == "TV_AUTH" && YouTubeAuthManager.isLoggedIn() },
            profiles.firstOrNull { it.label == "TV_EMBED_AUTH" && YouTubeAuthManager.isLoggedIn() },
            profiles.firstOrNull { it.label == "IOS" }
        )
        return withTimeoutOrNull(5_500L) {
            for (profile in audioProfiles) {
                try {
                    val useAuth = profile.supportsWebAuth && YouTubeAuthManager.isLoggedIn()
                    val root = requestPlayer(safeId, profile, useAuth)
                    val streamingData = root.optJSONObject("streamingData") ?: continue
                    val adaptive = streamingData.optJSONArray("adaptiveFormats")
                    if (adaptive != null) {
                        var bestUrl: String? = null
                        var bestScore = -1L
                        var bestIsMp4 = false
                        for (i in 0 until adaptive.length()) {
                            val item = adaptive.optJSONObject(i) ?: continue
                            val url = item.optString("url", "")
                            if (url.isBlank()) continue
                            val mime = item.optString("mimeType", "").lowercase(Locale.US)
                            if (!mime.startsWith("audio/")) continue
                            val isMp4 = mime.contains("mp4") || mime.contains("mp4a")
                            if (mp4Only && !isMp4) continue
                            val audioTrack = item.optJSONObject("audioTrack")
                            val trackId = audioTrack?.optString("id", "").orEmpty()
                            val trackName = audioTrack?.optString("displayName", "").orEmpty()
                            val xtags = item.optString("xtags", "")
                            val urlRu = url.contains("lang%3Dru", ignoreCase = true) || url.contains("lang=ru", ignoreCase = true)
                            if (!isExplicitRussianTrack(trackId, trackName, xtags) && !urlRu) continue
                            var score = item.optLong("bitrate", 0L) + 1_000_000_000L
                            if (isMp4) score += 500_000_000L
                            if (isAudioDescriptionTrack(trackName, xtags)) score -= 800_000_000L
                            if (score > bestScore) {
                                bestScore = score
                                bestUrl = url
                                bestIsMp4 = isMp4
                            }
                        }
                        if (!bestUrl.isNullOrBlank()) {
                            val probeErr = probeStreamErrorSuspend(bestUrl, profile.userAgent, isHls = false)
                            if (probeErr == null) {
                                val track = RussianAudioTrack(bestUrl, profile.userAgent, isHls = false, isMp4 = bestIsMp4)
                                synchronized(nativeRuAudioCache) { nativeRuAudioCache.put(safeId, track) }
                                NetworkClient.log("YT RU дубляж OK (${profile.label})")
                                return@withTimeoutOrNull track
                            } else {
                                NetworkClient.log("YT RU (${profile.label}) недоступен: $probeErr")
                            }
                        }
                    }
                    if (!mp4Only) {
                        val rawHls = streamingData.optString("hlsManifestUrl").takeIf { it.isNotBlank() }
                        if (!rawHls.isNullOrBlank()) {
                            val hlsRu = extractRussianHlsAudioUrl(rawHls, profile.userAgent)
                            if (!hlsRu.isNullOrBlank()) {
                                val hlsErr = probeStreamErrorSuspend(hlsRu, profile.userAgent, isHls = true)
                                if (hlsErr == null) {
                                    val track = RussianAudioTrack(hlsRu, profile.userAgent, isHls = true, isMp4 = false)
                                    synchronized(nativeRuAudioCache) { nativeRuAudioCache.put(safeId, track) }
                                    NetworkClient.log("YT RU дубляж OK (HLS ${profile.label})")
                                    return@withTimeoutOrNull track
                                } else {
                                    NetworkClient.log("YT RU HLS (${profile.label}) недоступен: $hlsErr")
                                }
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }
            null
        }
    }

    private suspend fun extractRussianHlsAudioUrl(masterUrl: String, ua: String): String? {
        return try {
            val req = Request.Builder().url(masterUrl).header("User-Agent", ua).get().build()
            val text = NetworkClient.executeCancellable(NetworkClient.probeHttpClient, req).use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (text.isBlank()) return null
            var bestUrl: String? = null
            var bestScore = -1
            for (line in text.lines()) {
                val trimmed = line.trim()
                if (trimmed.startsWith("#EXT-X-MEDIA:") && trimmed.contains("TYPE=AUDIO", ignoreCase = true)) {
                    val low = trimmed.lowercase(Locale.US)
                    val isRu = low.contains("language=\"ru") || low.contains("рус") || low.contains("russian")
                    if (!isRu) continue
                    val uri = Regex("URI=\"([^\"]+)\"").find(trimmed)?.groupValues?.get(1) ?: continue
                    var score = 1000
                    if (low.contains("descriptive") || low.contains("describes-video") || low.contains("описан")) score -= 800
                    if (low.contains("group-id=\"234\"") || low.contains("group-id=\"140\"")) score += 40
                    if (score > bestScore) {
                        bestScore = score
                        bestUrl = resolveUrl(masterUrl, uri)
                    }
                }
            }
            bestUrl
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fetchStreamDetailsFast(videoUrl: String): StreamDetails = coroutineScope {
        val videoId = extractVideoId(videoUrl)
            ?: throw IllegalStateException("Не удалось определить ID видео")

        val isVpn = NothingDpiProxy.isVpnActive.value
        val loggedIn = YouTubeAuthManager.isLoggedIn()
        val rawProfiles = profiles.filter { !it.supportsWebAuth || loggedIn }
        val skipAnon = isBotCheckActive()
        val filteredProfiles = if (skipAnon && loggedIn) {
            rawProfiles.filter { it.supportsWebAuth }
        } else {
            rawProfiles
        }
        if (filteredProfiles.isEmpty()) {
            throw IllegalStateException("IP ограничен бот-проверкой YouTube")
        }
        val preferred = (if (isVpn) lastWorkingProfileVpn else lastWorkingProfileDpi) ?: lastWorkingProfileLabel
        val activeProfiles = filteredProfiles.sortedWith(
            compareByDescending<ClientProfile> { it.label == preferred }
                .thenByDescending { it.label == "ANDROID_VR" }
                .thenBy { it.preferHls }
        )
        val resultChannel = Channel<Pair<String, StreamDetails>?>(activeProfiles.size)
        val errors = Collections.synchronizedList(ArrayList<String>())

        val botCheckSignal = kotlinx.coroutines.CompletableDeferred<Unit>()
        val jobs = activeProfiles.mapIndexed { idx, profile ->
            launch(Dispatchers.IO) {
                var sent = false
                try {
                    if (idx >= 2) {
                        delay(if (idx == 2) 140L else 260L)
                    }
                    if (!profile.supportsWebAuth && (isBotCheckActive() || botCheckSignal.isCompleted)) {
                        return@launch
                    }
                    val res = coroutineScope {
                        val fetchDef = async {
                            withTimeoutOrNull(1_500L) {
                                fetchSingleProfile(videoUrl, videoId, profile)
                            }
                        }
                        val abortJob = if (!profile.supportsWebAuth) {
                            launch {
                                botCheckSignal.await()
                                fetchDef.cancel()
                            }
                        } else null
                        try {
                            fetchDef.await()
                        } catch (ce: CancellationException) {
                            if (!profile.supportsWebAuth && botCheckSignal.isCompleted) null else throw ce
                        } finally {
                            abortJob?.cancel()
                        }
                    } ?: throw IllegalStateException(if (!profile.supportsWebAuth && botCheckSignal.isCompleted) "Пропуск (бот-проверка)" else "Timeout 1.5s")
                    sent = true
                    resultChannel.trySend(profile.label to res)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    val rawErr = t.message ?: t.javaClass.simpleName
                    if (!profile.supportsWebAuth && (
                            rawErr.contains("не бот", ignoreCase = true) ||
                            rawErr.contains("not a bot", ignoreCase = true) ||
                            rawErr.contains("LOGIN_REQUIRED", ignoreCase = true)
                        )
                    ) {
                        botCheckDetectedAtMs = System.currentTimeMillis()
                        botCheckSignal.complete(Unit)
                    }
                    val msg = "${profile.label}: $rawErr"
                    errors.add(msg)
                    NetworkClient.log(msg)
                } finally {
                    if (!sent) resultChannel.trySend(null)
                }
            }
        }

        var bestSdFallback: StreamDetails? = null
        try {
            for (i in 0 until activeProfiles.size) {
                val pair = resultChannel.receive()
                if (pair != null) {
                    val (label, candidate) = pair
                    val hasHd = candidate.qualities.any { it.height >= 480 }
                    if (hasHd) {
                        botCheckDetectedAtMs = 0L
                        lastWorkingProfileLabel = label
                        if (isVpn) lastWorkingProfileVpn = label else lastWorkingProfileDpi = label
                        jobs.forEach { it.cancel() }
                        return@coroutineScope candidate
                    } else {
                        val curMax = candidate.qualities.maxOfOrNull { it.height } ?: 0
                        NetworkClient.log("$label: только SD (${curMax}p) — жду HD-профили")
                        val prevMax = bestSdFallback?.qualities?.maxOfOrNull { it.height } ?: 0
                        if (bestSdFallback == null || curMax > prevMax || candidate.qualities.size > bestSdFallback.qualities.size) {
                            bestSdFallback = candidate
                        }
                    }
                }
            }
        } finally {
            jobs.forEach { it.cancel() }
            resultChannel.close()
        }
        if (bestSdFallback != null) {
            return@coroutineScope bestSdFallback
        }

        throw IllegalStateException(errors.firstOrNull() ?: "YouTube отклонил прямые потоки")
    }

    private suspend fun fetchSingleProfile(videoUrl: String, videoId: String, profile: ClientProfile): StreamDetails {
        val useAuth = profile.supportsWebAuth && YouTubeAuthManager.isLoggedIn()
        val root = requestPlayer(videoId, profile, useAuth)
        val playability = root.optJSONObject("playabilityStatus")
        val status = playability?.optString("status", "") ?: ""
        if (status != "OK") {
            val reason = playability?.optString("reason", "")?.ifBlank { status } ?: status
            throw IllegalStateException(reason)
        }

        val parsed = parsePlayerResponse(videoUrl, root, profile)
        val hasHls = !parsed.hlsUrl.isNullOrBlank() && parsed.qualities.any { it.isHls }
        if (hasHls) {
            NetworkClient.log("${profile.label}: HLS OK (${parsed.qualities.size} кач.)")
            return parsed
        }
        if (parsed.qualities.isEmpty()) {
            throw IllegalStateException("Потоки защищены SABR/cipher")
        }

        if (!DevModeManager.skipStreamProbe.value && !NothingDpiProxy.isVpnActive.value) {
            val sample = parsed.qualities.firstOrNull { !it.isHls && it.height in 360..1080 } ?: parsed.qualities.first()
            val err = probeStreamErrorSuspend(sample.videoUrl, sample.userAgent, sample.isHls)
            if (err != null) {
                throw IllegalStateException(err)
            }
        }
        NetworkClient.log("${profile.label}: MP4 OK (${parsed.qualities.size} кач.)")
        return parsed
    }

    private suspend fun requestPlayer(videoId: String, profile: ClientProfile, useAuth: Boolean): JSONObject {
        val clientJson = JSONObject().apply {
            put("clientName", profile.name)
            put("clientVersion", profile.version)
            put("hl", "ru")
            put("gl", "RU")
            if (profile.deviceMake != null) put("deviceMake", profile.deviceMake)
            if (profile.deviceModel != null) put("deviceModel", profile.deviceModel)
            if (profile.osName != null) put("osName", profile.osName)
            if (profile.osVersion != null) put("osVersion", profile.osVersion)
            if (profile.androidSdk != null) put("androidSdkVersion", profile.androidSdk)
        }
        val contextJson = JSONObject().apply {
            put("client", clientJson)
            if (profile.isEmbed) {
                put("thirdParty", JSONObject().put("embedUrl", "https://www.youtube-nocookie.com/"))
            }
        }
        val payload = JSONObject().apply {
            put("videoId", videoId)
            put("context", contextJson)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }

        val reqBuilder = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .header("User-Agent", profile.userAgent)
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("Content-Type", "application/json")
            .header("Origin", "https://www.youtube.com")
            .header("X-YouTube-Client-Name", profile.clientId)
            .header("X-YouTube-Client-Version", profile.version)

        if (!profile.referer.isNullOrBlank()) {
            reqBuilder.header("Referer", profile.referer)
        }
        if (useAuth) {
            val cookie = YouTubeAuthManager.getCookieString()
            val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com")
            if (!cookie.isNullOrBlank()) reqBuilder.header("Cookie", cookie)
            if (!hash.isNullOrBlank()) {
                reqBuilder.header("Authorization", hash)
                reqBuilder.header("X-Origin", "https://www.youtube.com")
                reqBuilder.header("X-Goog-AuthUser", "0")
            }
        }

        NetworkClient.executeCancellable(NetworkClient.probeHttpClient, reqBuilder.build()).use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful || body.isBlank()) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            return JSONObject(body)
        }
    }

    private suspend fun parsePlayerResponse(videoUrl: String, root: JSONObject, profile: ClientProfile): StreamDetails {
        val ua = profile.userAgent
        val videoDetails = root.optJSONObject("videoDetails")
        val title = videoDetails?.optString("title").orEmpty().trim()
        val author = videoDetails?.optString("author").orEmpty().trim()
        val channelId = videoDetails?.optString("channelId").orEmpty().trim()
        val channelUrl = if (channelId.isNotBlank()) "https://www.youtube.com/channel/$channelId" else null
        val description = videoDetails?.optString("shortDescription").orEmpty().trim()
        val viewCount = videoDetails?.optString("viewCount")?.toLongOrNull() ?: -1L
        val meta = if (viewCount >= 0L) YouTubeRepository.formatViews(viewCount) else ""

        val streamingData = root.optJSONObject("streamingData")
        var verifiedHlsUrl: String? = null
        val rawHlsUrl = streamingData?.optString("hlsManifestUrl")?.takeIf { it.isNotBlank() }
        val qualityMap = LinkedHashMap<Int, VideoQualityOption>()

        run {
            val adaptive = streamingData?.optJSONArray("adaptiveFormats") ?: JSONArray()
            val progressive = streamingData?.optJSONArray("formats") ?: JSONArray()

            var bestAudioUrl: String? = null
            var bestAudioScore = -1L
            var bestAudioIsRu = false
            var bestAudioIsMp4 = false
            val videoOnlyCandidates = ArrayList<Triple<Int, Int, String>>()

            for (i in 0 until adaptive.length()) {
                val item = adaptive.optJSONObject(i) ?: continue
                val url = item.optString("url", "")
                if (url.isBlank()) continue
                val mime = item.optString("mimeType", "").lowercase(Locale.US)
                if (mime.startsWith("audio/")) {
                    val bitrate = item.optLong("bitrate", 0L)
                    val audioTrack = item.optJSONObject("audioTrack")
                    val trackId = audioTrack?.optString("id", "").orEmpty()
                    val trackName = audioTrack?.optString("displayName", "").orEmpty()
                    val xtags = item.optString("xtags", "")
                    val isDefault = audioTrack?.optBoolean("audioIsDefault", false) == true
                    val urlRu = url.contains("lang%3Dru", true) || url.contains("lang=ru", true)
                    val isRussian = isExplicitRussianTrack(trackId, trackName, xtags) || urlRu
                    val isAutoDub = isAutoDubTrack(trackName, xtags, url)
                    val isDesc = isAudioDescriptionTrack(trackName, xtags)
                    val lowName = trackName.lowercase(Locale.US)
                    val isOriginal = lowName.contains("оригинал") || lowName.contains("original")
                    val wantRu = AppSettings.autoYtRuDub.value
                    var score = bitrate
                    if (mime.contains("mp4") || mime.contains("mp4a")) score += 400_000_000L
                    if (isDefault) score += 500_000_000L
                    if (isOriginal) score += 1_000_000_000L
                    if (wantRu && isRussian) score += if (isAutoDub) 4_000_000_000L else 6_000_000_000L
                    if (isDesc) score -= 2_500_000_000L
                    if (score > bestAudioScore) {
                        bestAudioScore = score
                        bestAudioUrl = url
                        bestAudioIsRu = isRussian && !isDesc
                        bestAudioIsMp4 = mime.contains("mp4") || mime.contains("mp4a")
                    }
                } else if (mime.startsWith("video/")) {
                    val height = item.optInt("height", 0)
                    if (height > 0) {
                        val fps = item.optInt("fps", 30)
                        val fpsBonus = if (fps >= 50) 10 else 0
                        val codecScore = when {
                            mime.contains("mp4") && mime.contains("avc1") -> 3
                            mime.contains("mp4") -> 2
                            else -> 1
                        }
                        videoOnlyCandidates.add(Triple(height, fpsBonus + codecScore, url))
                    }
                }
            }

            val parsedVid = extractVideoId(videoUrl) ?: videoDetails?.optString("videoId").orEmpty()
            if (parsedVid.length == 11) {
                if (bestAudioIsRu && !bestAudioUrl.isNullOrBlank()) {
                    selectedRuAudioVideoIds.add(parsedVid)
                    synchronized(nativeRuAudioCache) {
                        nativeRuAudioCache.put(parsedVid, RussianAudioTrack(bestAudioUrl, ua, isHls = false, isMp4 = bestAudioIsMp4))
                    }
                } else {
                    selectedRuAudioVideoIds.remove(parsedVid)
                }
            }

            if (!bestAudioUrl.isNullOrBlank()) {
                videoOnlyCandidates
                    .sortedWith(
                        compareByDescending<Triple<Int, Int, String>> { it.first }
                            .thenByDescending { it.second }
                    )
                    .forEach { (h, codecScore, url) ->
                        if (!qualityMap.containsKey(h)) {
                            qualityMap[h] = VideoQualityOption(
                                label = if (h >= 2160) "4K" else "${h}P",
                                height = h,
                                videoUrl = url,
                                audioUrl = bestAudioUrl,
                                isVideoOnly = true,
                                isMp4 = (codecScore % 10) >= 2,
                                isHls = false,
                                userAgent = ua
                            )
                        }
                    }
            }

            for (i in 0 until progressive.length()) {
                val item = progressive.optJSONObject(i) ?: continue
                val url = item.optString("url", "")
                val height = item.optInt("height", 0)
                if (url.isNotBlank() && height > 0 && !qualityMap.containsKey(height)) {
                    qualityMap[height] = VideoQualityOption(
                        label = "${height}P",
                        height = height,
                        videoUrl = url,
                        audioUrl = null,
                        isVideoOnly = false,
                        isMp4 = true,
                        isHls = false,
                        userAgent = ua
                    )
                }
            }

            if (!bestAudioUrl.isNullOrBlank()) {
                qualityMap[1] = VideoQualityOption(
                    label = "АУДИО",
                    height = 1,
                    videoUrl = bestAudioUrl,
                    audioUrl = null,
                    isVideoOnly = false,
                    isMp4 = false,
                    isHls = false,
                    userAgent = ua
                )
            }
        }

        if (!rawHlsUrl.isNullOrBlank() && qualityMap.keys.none { it >= 480 }) {
            val hlsQualities = withTimeoutOrNull(900L) { parseMasterHlsQualities(rawHlsUrl, ua) }.orEmpty()
            verifiedHlsUrl = rawHlsUrl
            if (hlsQualities.isNotEmpty()) {
                for (hq in hlsQualities) {
                    if (!qualityMap.containsKey(hq.height)) { qualityMap[hq.height] = hq }
                }
            } else if (qualityMap.keys.none { it >= 480 }) {
                qualityMap[720] = VideoQualityOption(
                    label = "720P",
                    height = 720,
                    videoUrl = rawHlsUrl,
                    audioUrl = null,
                    isVideoOnly = false,
                    isMp4 = false,
                    isHls = true,
                    userAgent = ua
                )
            }
        }

        val subtitles = ArrayList<SubtitleOption>()
        val captionTracks = root.optJSONObject("captions")
            ?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks")

        if (captionTracks != null) {
            val seen = HashSet<String>()
            for (i in 0 until captionTracks.length()) {
                val track = captionTracks.optJSONObject(i) ?: continue
                val rawUrl = track.optString("baseUrl", "")
                val lang = track.optString("languageCode", "")
                if (rawUrl.isBlank() || lang.isBlank()) continue
                val isAuto = track.optString("kind", "") == "asr"
                if (!seen.add("${lang}_$isAuto")) continue

                val nameObj = track.optJSONObject("name")
                val simpleName = nameObj?.optString("simpleText").orEmpty()
                    .ifBlank {
                        nameObj?.optJSONArray("runs")?.optJSONObject(0)?.optString("text").orEmpty()
                    }
                    .ifBlank { lang.uppercase(Locale.US) }

                val vttUrl = if (rawUrl.contains("fmt=")) rawUrl else "$rawUrl&fmt=vtt"
                subtitles.add(
                    SubtitleOption(
                        label = if (isAuto) "$simpleName (АВТО)" else simpleName,
                        languageTag = lang,
                        url = vttUrl,
                        mimeType = MimeTypes.TEXT_VTT,
                        isAuto = isAuto
                    )
                )
            }
        }

        val sortedSubs = subtitles.sortedWith(
            compareBy<SubtitleOption> { it.isAuto }
                .thenByDescending { it.languageTag.startsWith("ru", ignoreCase = true) }
                .thenByDescending { it.languageTag.startsWith("en", ignoreCase = true) }
        )

        return StreamDetails(
            url = videoUrl,
            title = title,
            channel = author,
            avatarUrl = null,
            metaText = meta,
            hlsUrl = verifiedHlsUrl,
            streamUserAgent = ua,
            qualities = qualityMap.values.sortedByDescending { it.height },
            subtitles = sortedSubs,
            related = emptyList(),
            description = description,
            channelUrl = channelUrl
        )
    }

    private suspend fun parseMasterHlsQualities(masterUrl: String, ua: String): List<VideoQualityOption> {
        return try {
            val req = Request.Builder()
                .url(masterUrl)
                .header("User-Agent", ua)
                .get()
                .build()
            val text = NetworkClient.executeCancellable(NetworkClient.probeHttpClient, req).use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (text.isBlank()) return emptyList()

            val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
            var bestAudioUrl: String? = null
            var bestAudioScore = -1
            for (line in lines) {
                if (line.startsWith("#EXT-X-MEDIA:") && line.contains("TYPE=AUDIO", ignoreCase = true)) {
                    val m = Regex("URI=\"([^\"]+)\"").find(line)
                    val u = m?.groupValues?.get(1)
                    if (!u.isNullOrBlank()) {
                        val low = line.lowercase(Locale.US)
                        var score = 0
                        if (low.contains("language=\"ru") || low.contains("рус") || low.contains("russian")) score += 2000
                        if (low.contains("descriptive") || low.contains("describes-video") || low.contains("описан")) score -= 1200
                        if (low.contains("group-id=\"234\"") || low.contains("group-id=\"140\"")) score += 40
                        if (low.contains("оригинал") || low.contains("original")) score += 200
                        if (low.contains("default=yes")) score += 100
                        if (score > bestAudioScore) {
                            bestAudioScore = score
                            bestAudioUrl = resolveUrl(masterUrl, u)
                        }
                    }
                }
            }

            val map = LinkedHashMap<Int, VideoQualityOption>()
            var idx = 0
            while (idx < lines.size) {
                val line = lines[idx]
                if (line.startsWith("#EXT-X-STREAM-INF:") && idx + 1 < lines.size) {
                    val next = lines[idx + 1]
                    if (!next.startsWith("#")) {
                        val res = Regex("RESOLUTION=(\\d+)x(\\d+)").find(line)
                        val w = res?.groupValues?.get(1)?.toIntOrNull() ?: 0
                        val h = res?.groupValues?.get(2)?.toIntOrNull() ?: 0
                        val normH = normalizeHeight(w, h)
                        if (normH > 0 && !map.containsKey(normH)) {
                            val variantUrl = resolveUrl(masterUrl, next)
                            map[normH] = VideoQualityOption(
                                label = if (normH >= 2160) "4K" else "${normH}P",
                                height = normH,
                                videoUrl = variantUrl,
                                audioUrl = bestAudioUrl,
                                isVideoOnly = bestAudioUrl != null,
                                isMp4 = false,
                                isHls = true,
                                userAgent = ua
                            )
                        }
                    }
                }
                idx++
            }
            map.values.sortedByDescending { it.height }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun normalizeHeight(w: Int, h: Int): Int {
        val shortSide = minOf(w, h).takeIf { it > 0 } ?: h
        return when {
            shortSide >= 2000 -> 2160
            shortSide >= 1350 -> 1440
            shortSide >= 1000 -> 1080
            shortSide >= 680 -> 720
            shortSide >= 450 -> 480
            shortSide >= 330 -> 360
            shortSide >= 220 -> 240
            shortSide > 0 -> 144
            else -> 0
        }
    }

    private fun resolveUrl(base: String, ref: String): String {
        if (ref.startsWith("http://") || ref.startsWith("https://")) return ref
        return try {
            URI(base).resolve(ref).toString()
        } catch (_: Throwable) {
            ref
        }
    }
}
