package com.nothingtube.app.data

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.LruCache
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

object PlaybackQueueManager {
    private val _queue = MutableStateFlow<List<VideoCardItem>>(emptyList())
    val queue: StateFlow<List<VideoCardItem>> = _queue.asStateFlow()

    fun playNext(video: VideoCardItem) {
        val key = WatchHistoryManager.canonicalKey(video.url)
        val filtered = _queue.value.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }
        _queue.value = (listOf(video) + filtered).take(50)
    }

    fun enqueue(video: VideoCardItem) {
        val key = WatchHistoryManager.canonicalKey(video.url)
        val cur = _queue.value
        if (cur.any { WatchHistoryManager.canonicalKey(it.url) == key }) return
        _queue.value = (cur + video).take(50)
    }

    fun popNext(): VideoCardItem? {
        val cur = _queue.value
        if (cur.isEmpty()) return null
        val first = cur.first()
        _queue.value = cur.drop(1)
        return first
    }

    fun removeAt(index: Int) {
        val cur = _queue.value
        if (index !in cur.indices) return
        _queue.value = cur.toMutableList().apply { removeAt(index) }
    }

    fun move(fromIndex: Int, toIndex: Int) {
        val cur = _queue.value
        if (fromIndex !in cur.indices || toIndex !in cur.indices || fromIndex == toIndex) return
        val list = cur.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _queue.value = list
    }

    fun clear() {
        _queue.value = emptyList()
    }
}

object CommentTranslatorApi {
    private val cache = LruCache<String, String>(200)
    private val latinOrForeignRegex = Regex("[A-Za-zÀ-ÖØ-öø-ÿ]")

    fun shouldOfferTranslate(text: String): Boolean {
        val clean = text.trim()
        if (clean.length < 3) return false
        var cyr = 0
        var letters = 0
        for (ch in clean) {
            if (ch.isLetter()) {
                letters++
                if (ch in 'А'..'я' || ch == 'Ё' || ch == 'ё') cyr++
            }
        }
        if (letters < 3) return false
        val hasNonCyr = latinOrForeignRegex.containsMatchIn(clean) || (letters - cyr) >= 3
        return hasNonCyr && (cyr.toFloat() / letters.toFloat()) < 0.45f
    }

    suspend fun translateToRu(text: String): String? = withContext(Dispatchers.IO) {
        val clean = text.trim().take(1500)
        if (clean.isBlank()) return@withContext null
        cache.get(clean)?.let { return@withContext it }
        try {
            val enc = URLEncoder.encode(clean, "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=ru&dt=t&q=$enc"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", NetworkClient.USER_AGENT)
                .get()
                .build()
            NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val raw = resp.body?.string().orEmpty().trim()
                if (!raw.startsWith("[")) return@withContext null
                val root = JSONArray(raw)
                val segs = root.optJSONArray(0) ?: return@withContext null
                val sb = StringBuilder()
                for (i in 0 until segs.length()) {
                    val part = segs.optJSONArray(i)?.optString(0, "").orEmpty()
                    sb.append(part)
                }
                val out = sb.toString().trim()
                if (out.isNotBlank()) {
                    cache.put(clean, out)
                    out
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}

@Immutable
data class AutoDownloadChannel(
    val key: String,
    val name: String,
    val url: String?,
    val channelId: String?
)

object AutoDownloadChannelsManager {
    private const val PREFS_NAME = "nothingtube_autodl_channels_v1"
    private const val KEY_CHANNELS = "channels_json"
    private const val KEY_SEEN_IDS = "seen_video_ids"
    private const val KEY_LAST_SYNC = "last_sync_ms"
    private const val SYNC_INTERVAL_MS = 2L * 3600L * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ucRegex = Regex("/channel/(UC[a-zA-Z0-9_-]{20,})")

    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var syncRunning: Boolean = false

    private val _channels = MutableStateFlow<List<AutoDownloadChannel>>(emptyList())
    val channels: StateFlow<List<AutoDownloadChannel>> = _channels.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _channels.value = decodeChannels(sp.getString(KEY_CHANNELS, null))
        }
    }

    private fun makeKey(url: String?, name: String): String {
        val cid = extractChannelId(url)
        if (!cid.isNullOrBlank()) return cid
        val cleanUrl = url?.trim()?.lowercase(Locale.US)?.substringBefore('?')?.trimEnd('/').orEmpty()
        return cleanUrl.ifBlank { name.trim().lowercase(Locale.US) }
    }

    private fun extractChannelId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return ucRegex.find(url)?.groupValues?.get(1)
    }

    fun isAutoDownloadEnabled(channelUrl: String?, channelName: String): Boolean {
        val k = makeKey(channelUrl, channelName)
        return _channels.value.any { it.key == k || it.name.equals(channelName, ignoreCase = true) }
    }

    fun toggleChannel(context: Context, channelUrl: String?, channelName: String): Boolean {
        init(context)
        val k = makeKey(channelUrl, channelName)
        val cur = _channels.value.toMutableList()
        val idx = cur.indexOfFirst { it.key == k || it.name.equals(channelName, ignoreCase = true) }
        val enabled: Boolean
        if (idx >= 0) {
            cur.removeAt(idx)
            enabled = false
        } else {
            cur.add(0, AutoDownloadChannel(k, channelName.ifBlank { "Канал" }, channelUrl, extractChannelId(channelUrl)))
            enabled = true
        }
        _channels.value = cur
        persistChannels(cur)
        NetworkClient.log("Автозагрузка канала $channelName: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
        return enabled
    }

    fun syncIfDueAsync(context: Context) {
        init(context)
        if (!AppSettings.autoDownloadFavChannels.value) return
        if (_channels.value.isEmpty()) return
        val appCtx = context.applicationContext
        if (!AppSettings.isWifiConnected(appCtx)) return
        val last = prefs?.getLong(KEY_LAST_SYNC, 0L) ?: 0L
        if (System.currentTimeMillis() - last < SYNC_INTERVAL_MS) return
        scope.launch { syncNow(appCtx, force = false) }
    }

    suspend fun syncNow(context: Context, force: Boolean = true): Int = withContext(Dispatchers.IO) {
        init(context)
        val appCtx = context.applicationContext
        if (!force && !AppSettings.autoDownloadFavChannels.value) return@withContext 0
        if (!AppSettings.isWifiConnected(appCtx)) return@withContext 0
        val list = _channels.value.take(6)
        if (list.isEmpty()) return@withContext 0
        if (syncRunning) return@withContext 0
        syncRunning = true
        try {
            val sp = prefs
            val seen = (sp?.getString(KEY_SEEN_IDS, "") ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.length == 11 }
                .toMutableSet()
            val isFirstRun = seen.isEmpty() && !force
            val toQueue = ArrayList<VideoCardItem>()
            for (ch in list) {
                val latest = fetchLatestVideosForChannel(ch).take(if (force) 1 else 2)
                for (v in latest) {
                    val vid = InnerTubeFallback.extractVideoId(v.url) ?: continue
                    if (seen.add(vid)) {
                        if (!isFirstRun && VideoDownloadManager.findOfflineVideoFile(v.url, v.title) == null) {
                            toQueue.add(v)
                        }
                    }
                }
            }
            sp?.edit()
                ?.putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                ?.putString(KEY_SEEN_IDS, seen.toList().takeLast(250).joinToString(","))
                ?.apply()
            if (toQueue.isNotEmpty()) {
                val added = VideoDownloadManager.enqueueVideos(appCtx, toQueue, targetHeight = 720, preferRussianDub = true)
                NetworkClient.log("Автозагрузка любимых каналов: в очереди $added рол.")
                added
            } else 0
        } catch (_: Throwable) {
            0
        } finally {
            syncRunning = false
        }
    }

    private suspend fun fetchLatestVideosForChannel(ch: AutoDownloadChannel): List<VideoCardItem> {
        val cid = ch.channelId ?: extractChannelId(ch.url)
        if (!cid.isNullOrBlank()) {
            try {
                val req = Request.Builder()
                    .url("https://www.youtube.com/feeds/videos.xml?channel_id=$cid")
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .get()
                    .build()
                NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val xml = resp.body?.string().orEmpty()
                        val parsed = parseRssEntries(xml, ch.name, ch.url)
                        if (parsed.isNotEmpty()) return parsed
                    }
                }
            } catch (_: Throwable) {
            }
        }
        return try {
            val details = YouTubeRepository.loadChannel(ch.url, ch.name)
            details.homeVideos.filter { !it.isShort && !it.isLive }.take(2)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun parseRssEntries(xml: String, channelName: String, channelUrl: String?): List<VideoCardItem> {
        val out = ArrayList<VideoCardItem>()
        val quoteStr = '"'.toString()
        val hrefPrefix = "href=" + quoteStr
        val chunks = xml.split("<entry>").drop(1)
        for (chunk in chunks.take(4)) {
            val entry = chunk.substringBefore("</entry>")
            val vid = entry.substringAfter("<yt:videoId>", "").substringBefore("</yt:videoId>", "").trim()
            if (vid.length != 11) continue
            val linkHref = entry.substringAfter(hrefPrefix, "").substringBefore(quoteStr, "")
            if (linkHref.contains("/shorts/", ignoreCase = true)) continue
            val rawTitle = entry.substringAfter("<title>", "").substringBefore("</title>", "")
                .replace("&amp;", "&")
                .replace("&quot;", quoteStr)
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .trim()
            val url = "https://www.youtube.com/watch?v=$vid"
            out.add(
                VideoCardItem(
                    id = url,
                    url = url,
                    title = rawTitle.ifBlank { "Новое видео" },
                    channel = channelName,
                    avatarUrl = null,
                    thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                    durationText = "",
                    metaText = "АВТОЗАГРУЗКА",
                    isLive = false,
                    channelUrl = channelUrl
                )
            )
        }
        return out
    }

    private fun persistChannels(list: List<AutoDownloadChannel>) {
        val arr = JSONArray()
        for (c in list) {
            arr.put(
                JSONObject().apply {
                    put("key", c.key)
                    put("name", c.name)
                    put("url", c.url ?: "")
                    put("cid", c.channelId ?: "")
                }
            )
        }
        prefs?.edit()?.putString(KEY_CHANNELS, arr.toString())?.apply()
    }

    private fun decodeChannels(raw: String?): List<AutoDownloadChannel> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<AutoDownloadChannel>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("key", "").trim()
                if (key.isBlank()) continue
                out.add(
                    AutoDownloadChannel(
                        key = key,
                        name = o.optString("name", "Канал").ifBlank { "Канал" },
                        url = o.optString("url", "").takeIf { it.isNotBlank() },
                        channelId = o.optString("cid", "").takeIf { it.isNotBlank() }
                    )
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }
}

@OptIn(UnstableApi::class)
object FrameCaptureHelper {
    suspend fun captureToGallery(context: Context, playerView: PlayerView?, title: String): String {
        val surfaceView = playerView?.videoSurfaceView
            ?: return "Скриншот доступен в основном плеере (ExoPlayer)"
        val bitmap: Bitmap? = withContext(Dispatchers.Main) {
            when {
                surfaceView is TextureView -> {
                    try { surfaceView.bitmap } catch (_: Throwable) { null }
                }
                surfaceView is SurfaceView && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && surfaceView.width > 0 && surfaceView.height > 0 -> {
                    suspendCancellableCoroutine { cont ->
                        try {
                            val bmp = Bitmap.createBitmap(surfaceView.width, surfaceView.height, Bitmap.Config.ARGB_8888)
                            PixelCopy.request(
                                surfaceView,
                                bmp,
                                { res ->
                                    if (cont.isActive) {
                                        if (res == PixelCopy.SUCCESS) cont.resume(bmp) else {
                                            bmp.recycle()
                                            cont.resume(null)
                                        }
                                    }
                                },
                                Handler(Looper.getMainLooper())
                            )
                        } catch (_: Throwable) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                else -> null
            }
        }
        if (bitmap == null) return "Не удалось захватить кадр — подожди загрузки видео"
        return withContext(Dispatchers.IO) {
            try {
                val safeName = title.replace(Regex("[^\\p{L}\\p{N}\\s_-]"), "").trim().replace(Regex("\\s+"), "_").take(32).ifBlank { "frame" }
                val fileName = "NothingTube_${safeName}_${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/NothingTube")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext "Ошибка записи в Галерею"
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Скриншот сохранён в Pictures/NothingTube"
                } else {
                    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "NothingTube")
                    if (!dir.exists()) dir.mkdirs()
                    val f = File(dir, fileName)
                    FileOutputStream(f).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                    "Скриншот сохранён: ${f.name}"
                }
            } catch (t: Throwable) {
                "Ошибка скриншота: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                try { bitmap.recycle() } catch (_: Throwable) {}
            }
        }
    }
}
