package com.nothingtube.app.data

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@androidx.compose.runtime.Immutable
data class ActiveDownloadTask(
    val id: String,
    val title: String,
    val quality: String,
    val progress: Int,
    val status: String,
    val etaText: String = "",
    val isError: Boolean = false
)

@androidx.compose.runtime.Immutable
data class SavedVideoFile(
    val path: String,
    val name: String,
    val sizeText: String,
    val dateText: String,
    val lastModified: Long
)

data class OfflineFileMeta(
    val videoId: String = "",
    val title: String = "",
    val channel: String = "",
    val avatarUrl: String? = null,
    val thumbnailUrl: String? = null,
    val channelUrl: String? = null,
    val positionSec: Float = 0f,
    val durationSec: Float = 0f
)

typealias OfflineProgressMap = Map<String, Pair<Float, Float>>

@androidx.compose.runtime.Immutable
data class ResumableDownloadRecord(
    val taskId: String,
    val videoId: String?,
    val title: String,
    val qualityLabel: String,
    val targetHeight: Int,
    val videoUrl: String,
    val audioUrl: String?,
    val isVideoOnly: Boolean,
    val isHls: Boolean,
    val userAgent: String,
    val preferRussianDub: Boolean,
    val durationSec: Float,
    val channel: String,
    val avatarUrl: String?,
    val thumbnailUrl: String?,
    val channelUrl: String?,
    val tmpVideoPath: String,
    val tmpAudioPath: String,
    val videoTotalBytes: Long = -1L,
    val audioTotalBytes: Long = -1L,
    val savedAtMs: Long = System.currentTimeMillis()
) {
    fun partialBytesOnDisk(): Long {
        val vLen = try { File(tmpVideoPath).takeIf { it.exists() }?.length() ?: 0L } catch (_: Throwable) { 0L }
        val aLen = try { File(tmpAudioPath).takeIf { it.exists() }?.length() ?: 0L } catch (_: Throwable) { 0L }
        return vLen + aLen
    }
}

object VideoDownloadManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US)
    private const val PARALLEL_CHUNK_BYTES = 5L * 1024L * 1024L
    private const val SEQ_CHUNK_BYTES = 9L * 1024L * 1024L
    private const val PARALLEL_WORKERS = 3
    private const val MAX_CONCURRENT_QUEUE_DOWNLOADS = 2
    private const val SAFARI_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.2 Safari/605.1.15"

    private const val OFFLINE_INDEX_PREFS = "nothingtube_offline_index_v1"
    private const val OFFLINE_META_PREFS = "nothingtube_offline_meta_v1"
    private const val RESUME_PREFS = "nothingtube_dl_resume_v1"
    @Volatile private var offlinePrefs: SharedPreferences? = null
    @Volatile private var metaPrefs: SharedPreferences? = null
    @Volatile private var resumePrefs: SharedPreferences? = null
    @Volatile private var appVaultDir: File? = null
    private val offlineByVideoId = ConcurrentHashMap<String, String>()
    private val offlineMetaByPath = ConcurrentHashMap<String, OfflineFileMeta>()
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val taskCalls = ConcurrentHashMap<String, MutableList<Call>>()
    private val cancelledIds = Collections.synchronizedSet(HashSet<String>())
    private val cyrillicRegex = Regex("[А-Яа-яЁё]")

    private val downloadClient: OkHttpClient by lazy {
        val dlDisp = Dispatcher().apply {
            maxRequests = 24
            maxRequestsPerHost = 10
        }
        NetworkClient.okHttpClient.newBuilder()
            .dispatcher(dlDisp)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .protocols(listOf(Protocol.HTTP_1_1))
            .retryOnConnectionFailure(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    private val _tasks = MutableStateFlow<List<ActiveDownloadTask>>(emptyList())
    val tasks: StateFlow<List<ActiveDownloadTask>> = _tasks.asStateFlow()

    private val _savedFiles = MutableStateFlow<List<SavedVideoFile>>(emptyList())
    val savedFiles: StateFlow<List<SavedVideoFile>> = _savedFiles.asStateFlow()

    private val _offlineProgress = MutableStateFlow<OfflineProgressMap>(emptyMap())
    val offlineProgress: StateFlow<OfflineProgressMap> = _offlineProgress.asStateFlow()

    private val _resumableDownloads = MutableStateFlow<List<ResumableDownloadRecord>>(emptyList())
    val resumableDownloads: StateFlow<List<ResumableDownloadRecord>> = _resumableDownloads.asStateFlow()

    private data class QueuedDownloadItem(
        val video: VideoCardItem,
        val targetHeight: Int,
        val preferRussianDub: Boolean
    )

    private val queueLock = Any()
    private val downloadQueue = ArrayDeque<QueuedDownloadItem>()
    private val lastTaskEmitMs = ConcurrentHashMap<String, Long>()
    @Volatile private var lastAppContext: Context? = null

    private val _queuedCount = MutableStateFlow(0)
    val queuedCount: StateFlow<Int> = _queuedCount.asStateFlow()

    private val _waitingForWifi = MutableStateFlow(false)
    val waitingForWifi: StateFlow<Boolean> = _waitingForWifi.asStateFlow()

    fun enqueueVideos(
        context: Context,
        videos: List<VideoCardItem>,
        targetHeight: Int = 720,
        preferRussianDub: Boolean = true
    ): Int {
        val appCtx = context.applicationContext
        lastAppContext = appCtx
        init(appCtx)
        var added = 0
        synchronized(queueLock) {
            val existingKeys = downloadQueue.map { WatchHistoryManager.canonicalKey(it.video.url) }.toHashSet()
            for (v in videos) {
                if (v.url.isBlank() || v.url.startsWith("file://")) continue
                if (findOfflineVideoFile(v.url, v.title) != null) continue
                val key = WatchHistoryManager.canonicalKey(v.url)
                if (existingKeys.add(key)) {
                    downloadQueue.addLast(QueuedDownloadItem(v, targetHeight, preferRussianDub))
                    added++
                }
            }
            _queuedCount.value = downloadQueue.size
        }
        if (added > 0) {
            NetworkClient.log("В очередь загрузки добавлено: $added")
            processQueue(appCtx)
        }
        return added
    }

    fun clearQueue() {
        synchronized(queueLock) {
            downloadQueue.clear()
            _queuedCount.value = 0
            _waitingForWifi.value = false
        }
        NetworkClient.log("Очередь загрузок очищена")
    }

    fun resumeQueueIfPossible(context: Context) {
        lastAppContext = context.applicationContext
        processQueue(context.applicationContext)
    }

    private fun processQueue(appCtx: Context) {
        if (AppSettings.downloadWifiOnly.value && !AppSettings.isWifiConnected(appCtx)) {
            synchronized(queueLock) {
                _waitingForWifi.value = downloadQueue.isNotEmpty()
            }
            return
        }
        _waitingForWifi.value = false
        val toStart = ArrayList<QueuedDownloadItem>()
        synchronized(queueLock) {
            val freeSlots = (MAX_CONCURRENT_QUEUE_DOWNLOADS - activeJobs.size).coerceAtLeast(0)
            repeat(freeSlots) {
                val next = downloadQueue.removeFirstOrNull() ?: return@repeat
                toStart.add(next)
            }
            _queuedCount.value = downloadQueue.size
        }
        for (item in toStart) {
            launchQueuedItem(appCtx, item)
        }
    }

    private fun launchQueuedItem(appCtx: Context, item: QueuedDownloadItem) {
        val cleanTitle = sanitizeFileTitle(item.video.title).ifBlank { "NothingTube_Video" }
        val prepId = "q_${System.currentTimeMillis()}_${item.video.url.hashCode() and 0xFFFF}"
        updateTask(ActiveDownloadTask(prepId, cleanTitle, "${item.targetHeight}P", 0, "Поиск потока..."))
        DownloadForegroundService.start(appCtx)
        val prepJob = scope.launch {
            try {
                checkCancelled(prepId)
                val vid = InnerTubeFallback.extractVideoId(item.video.url)
                val details = YouTubeRepository.loadStreamDetails(item.video.url)
                checkCancelled(prepId)
                val allQualities = if (details.qualities.none { it.height >= 480 }) {
                    YouTubeRepository.loadDownloadQualities(item.video.url, forceRefresh = true).ifEmpty { details.qualities }
                } else {
                    details.qualities
                }
                checkCancelled(prepId)
                val chosen = if (item.targetHeight <= 1) {
                    allQualities.firstOrNull { it.height <= 1 } ?: allQualities.lastOrNull()
                } else {
                    allQualities
                        .filter { it.height >= 144 }
                        .minByOrNull { kotlin.math.abs(it.height - item.targetHeight) }
                        ?: allQualities.firstOrNull()
                } ?: throw IllegalStateException("Поток не найден")
                _tasks.value = _tasks.value.filterNot { it.id == prepId }
                activeJobs.remove(prepId)
                startDownload(
                    context = appCtx,
                    title = details.title.ifBlank { item.video.title },
                    quality = chosen,
                    userAgent = chosen.userAgent,
                    videoId = vid,
                    preferRussianDub = item.preferRussianDub,
                    channel = details.channel.ifBlank { item.video.channel },
                    avatarUrl = details.avatarUrl ?: item.video.avatarUrl,
                    thumbnailUrl = item.video.thumbnailUrl,
                    channelUrl = details.channelUrl ?: item.video.channelUrl
                )
            } catch (_: CancellationException) {
                _tasks.value = _tasks.value.filterNot { it.id == prepId }
            } catch (t: Throwable) {
                val msg = t.message ?: t.javaClass.simpleName
                updateTask(ActiveDownloadTask(prepId, cleanTitle, "${item.targetHeight}P", 0, "Ошибка: $msg", isError = true))
            } finally {
                activeJobs.remove(prepId)
                cancelledIds.remove(prepId)
                processQueue(appCtx)
            }
        }
        activeJobs[prepId] = prepJob
    }

    fun init(context: Context) {
        val appCtx = context.applicationContext
        if (appVaultDir == null) appVaultDir = getVaultDir(appCtx)
        if (offlinePrefs != null && metaPrefs != null) return
        synchronized(this) {
            if (offlinePrefs == null) {
                val sp = appCtx.getSharedPreferences(OFFLINE_INDEX_PREFS, Context.MODE_PRIVATE)
                offlinePrefs = sp
                for ((k, v) in sp.all) {
                    val path = v as? String ?: continue
                    if (k.length == 11 && File(path).exists()) {
                        offlineByVideoId[k] = path
                    }
                }
            }
            if (metaPrefs == null) {
                val mp = appCtx.getSharedPreferences(OFFLINE_META_PREFS, Context.MODE_PRIVATE)
                metaPrefs = mp
                val progMap = HashMap<String, Pair<Float, Float>>()
                for ((path, raw) in mp.all) {
                    val str = raw as? String ?: continue
                    val meta = decodeMeta(str) ?: continue
                    if (File(path).exists()) {
                        offlineMetaByPath[path] = meta
                        if (meta.positionSec >= 2f) {
                            progMap[path] = meta.positionSec to meta.durationSec
                        }
                    }
                }
                _offlineProgress.value = progMap
            }
            if (resumePrefs == null) {
                val rp = appCtx.getSharedPreferences(RESUME_PREFS, Context.MODE_PRIVATE)
                resumePrefs = rp
                refreshResumableList()
            }
        }
    }

    private fun encodeResumeRecord(r: ResumableDownloadRecord): String = JSONObject().apply {
        put("taskId", r.taskId)
        put("vid", r.videoId ?: "")
        put("title", r.title)
        put("qLabel", r.qualityLabel)
        put("h", r.targetHeight)
        put("vUrl", r.videoUrl)
        put("aUrl", r.audioUrl ?: "")
        put("vOnly", r.isVideoOnly)
        put("hls", r.isHls)
        put("ua", r.userAgent)
        put("ruDub", r.preferRussianDub)
        put("dur", r.durationSec.toDouble())
        put("ch", r.channel)
        put("av", r.avatarUrl ?: "")
        put("th", r.thumbnailUrl ?: "")
        put("chUrl", r.channelUrl ?: "")
        put("tmpV", r.tmpVideoPath)
        put("tmpA", r.tmpAudioPath)
        put("vTotal", r.videoTotalBytes)
        put("aTotal", r.audioTotalBytes)
        put("ts", r.savedAtMs)
    }.toString()

    private fun decodeResumeRecord(raw: String): ResumableDownloadRecord? = try {
        val o = JSONObject(raw)
        val tid = o.optString("taskId", "").trim()
        val vUrl = o.optString("vUrl", "").trim()
        if (tid.isBlank() || vUrl.isBlank()) null else ResumableDownloadRecord(
            taskId = tid,
            videoId = o.optString("vid", "").takeIf { it.isNotBlank() },
            title = o.optString("title", "Видео"),
            qualityLabel = o.optString("qLabel", "720P"),
            targetHeight = o.optInt("h", 720),
            videoUrl = vUrl,
            audioUrl = o.optString("aUrl", "").takeIf { it.isNotBlank() },
            isVideoOnly = o.optBoolean("vOnly", false),
            isHls = o.optBoolean("hls", false),
            userAgent = o.optString("ua", NetworkClient.USER_AGENT),
            preferRussianDub = o.optBoolean("ruDub", false),
            durationSec = o.optDouble("dur", 0.0).toFloat(),
            channel = o.optString("ch", ""),
            avatarUrl = o.optString("av", "").takeIf { it.isNotBlank() },
            thumbnailUrl = o.optString("th", "").takeIf { it.isNotBlank() },
            channelUrl = o.optString("chUrl", "").takeIf { it.isNotBlank() },
            tmpVideoPath = o.optString("tmpV", ""),
            tmpAudioPath = o.optString("tmpA", ""),
            videoTotalBytes = o.optLong("vTotal", -1L),
            audioTotalBytes = o.optLong("aTotal", -1L),
            savedAtMs = o.optLong("ts", System.currentTimeMillis())
        )
    } catch (_: Throwable) {
        null
    }

    private fun saveResumeRecord(r: ResumableDownloadRecord) {
        resumePrefs?.edit()?.putString(r.taskId, encodeResumeRecord(r))?.apply()
        refreshResumableList()
    }

    private fun removeResumeRecord(taskId: String, deletePartials: Boolean = false) {
        val raw = resumePrefs?.getString(taskId, null)
        if (deletePartials && !raw.isNullOrBlank()) {
            decodeResumeRecord(raw)?.let { r ->
                try { if (r.tmpVideoPath.isNotBlank()) File(r.tmpVideoPath).delete() } catch (_: Throwable) {}
                try { if (r.tmpAudioPath.isNotBlank()) File(r.tmpAudioPath).delete() } catch (_: Throwable) {}
            }
        }
        resumePrefs?.edit()?.remove(taskId)?.apply()
        refreshResumableList()
    }

    private fun refreshResumableList() {
        val rp = resumePrefs ?: return
        val list = ArrayList<ResumableDownloadRecord>()
        for ((_, v) in rp.all) {
            val raw = v as? String ?: continue
            val rec = decodeResumeRecord(raw) ?: continue
            if (!activeJobs.containsKey(rec.taskId)) {
                list.add(rec)
            }
        }
        _resumableDownloads.value = list.sortedByDescending { it.savedAtMs }
    }

    fun discardResumableDownload(taskId: String) {
        removeResumeRecord(taskId, deletePartials = true)
    }

    fun resumeInterruptedDownload(context: Context, rec: ResumableDownloadRecord) {
        val appCtx = context.applicationContext
        init(appCtx)
        val q = VideoQualityOption(
            label = rec.qualityLabel,
            height = rec.targetHeight,
            videoUrl = rec.videoUrl,
            audioUrl = rec.audioUrl,
            isVideoOnly = rec.isVideoOnly,
            isMp4 = !rec.isHls,
            isHls = rec.isHls,
            userAgent = rec.userAgent
        )
        startDownload(
            context = appCtx,
            title = rec.title,
            quality = q,
            userAgent = rec.userAgent,
            videoId = rec.videoId,
            preferRussianDub = rec.preferRussianDub,
            durationSec = rec.durationSec,
            channel = rec.channel,
            avatarUrl = rec.avatarUrl,
            thumbnailUrl = rec.thumbnailUrl,
            channelUrl = rec.channelUrl,
            resumeRecord = rec
        )
    }

    fun resumeAllInterrupted(context: Context) {
        val copy = _resumableDownloads.value.toList()
        for (rec in copy) {
            resumeInterruptedDownload(context, rec)
        }
    }

    private fun sanitizeFileTitle(title: String): String {
        return title.replace(Regex("[^\\p{L}\\p{N}\\s._-]"), "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(48)
    }

    private fun encodeMeta(m: OfflineFileMeta): String = JSONObject().apply {
        put("vid", m.videoId)
        put("title", m.title)
        put("channel", m.channel)
        put("avatar", m.avatarUrl ?: "")
        put("thumb", m.thumbnailUrl ?: "")
        put("chUrl", m.channelUrl ?: "")
        put("pos", m.positionSec.toDouble())
        put("dur", m.durationSec.toDouble())
    }.toString()

    private fun decodeMeta(raw: String): OfflineFileMeta? = try {
        val o = JSONObject(raw)
        OfflineFileMeta(
            videoId = o.optString("vid", ""),
            title = o.optString("title", ""),
            channel = o.optString("channel", ""),
            avatarUrl = o.optString("avatar", "").takeIf { it.isNotBlank() },
            thumbnailUrl = o.optString("thumb", "").takeIf { it.isNotBlank() },
            channelUrl = o.optString("chUrl", "").takeIf { it.isNotBlank() },
            positionSec = o.optDouble("pos", 0.0).toFloat().coerceAtLeast(0f),
            durationSec = o.optDouble("dur", 0.0).toFloat().coerceAtLeast(0f)
        )
    } catch (_: Throwable) {
        null
    }

    fun getOfflineMeta(path: String): OfflineFileMeta? = offlineMetaByPath[path]

    fun getOfflinePositionSec(path: String): Float {
        val m = offlineMetaByPath[path] ?: return 0f
        if (m.durationSec > 10f && m.positionSec >= m.durationSec - 4f) return 0f
        return m.positionSec.coerceAtLeast(0f)
    }

    fun saveOfflineProgress(context: Context, path: String, posSec: Float, durSec: Float) {
        if (path.isBlank() || posSec < 1f) return
        init(context)
        val safePos = if (durSec > 10f && posSec >= durSec - 4f) 0f else posSec.coerceAtLeast(0f)
        val prev = offlineMetaByPath[path] ?: OfflineFileMeta()
        val updated = prev.copy(
            positionSec = safePos,
            durationSec = if (durSec > 1f) durSec else prev.durationSec
        )
        offlineMetaByPath[path] = updated
        metaPrefs?.edit()?.putString(path, encodeMeta(updated))?.apply()
        val nextMap = _offlineProgress.value.toMutableMap()
        if (safePos >= 2f) nextMap[path] = safePos to updated.durationSec else nextMap.remove(path)
        _offlineProgress.value = nextMap
    }

    private fun registerOfflineVideo(
        context: Context,
        videoId: String?,
        file: File,
        title: String,
        channel: String,
        avatarUrl: String?,
        thumbnailUrl: String?,
        channelUrl: String?,
        durationSec: Float
    ) {
        if (!file.exists()) return
        init(context)
        val path = file.absolutePath
        val prev = offlineMetaByPath[path]
        val meta = OfflineFileMeta(
            videoId = videoId.orEmpty(),
            title = title,
            channel = channel,
            avatarUrl = avatarUrl,
            thumbnailUrl = thumbnailUrl,
            channelUrl = channelUrl,
            positionSec = prev?.positionSec ?: 0f,
            durationSec = if (durationSec > 1f) durationSec else (prev?.durationSec ?: 0f)
        )
        offlineMetaByPath[path] = meta
        metaPrefs?.edit()?.putString(path, encodeMeta(meta))?.apply()
        if (!videoId.isNullOrBlank() && videoId.length == 11 && !file.name.endsWith(".m4a", ignoreCase = true)) {
            offlineByVideoId[videoId] = path
            offlinePrefs?.edit()?.putString(videoId, path)?.apply()
        }
    }

    fun findOfflineVideoFile(videoUrl: String?, title: String? = null): File? {
        val vid = videoUrl?.let { InnerTubeFallback.extractVideoId(it) }
        if (!vid.isNullOrBlank()) {
            val mapped = offlineByVideoId[vid]
            if (!mapped.isNullOrBlank()) {
                val f = File(mapped)
                if (f.exists() && f.length() > 1024L && !f.name.endsWith(".m4a", ignoreCase = true)) {
                    return f
                } else {
                    offlineByVideoId.remove(vid)
                    offlinePrefs?.edit()?.remove(vid)?.apply()
                }
            }
        }
        val clean = sanitizeFileTitle(title.orEmpty())
        if (clean.length >= 6) {
            val fromSaved = _savedFiles.value.firstOrNull { sf ->
                !sf.path.endsWith(".m4a", ignoreCase = true) &&
                    (sf.name.startsWith(clean, ignoreCase = true) || clean.startsWith(sf.name.substringBeforeLast('_'), ignoreCase = true))
            }?.let { File(it.path) }
            val matched = fromSaved?.takeIf { it.exists() && it.length() > 1024L }
                ?: appVaultDir?.listFiles()?.firstOrNull { f ->
                    f.isFile && !f.name.startsWith("tmp_") && !f.name.startsWith("part_") &&
                        (f.name.endsWith(".mp4", ignoreCase = true) || f.name.endsWith(".ts", ignoreCase = true)) &&
                        f.nameWithoutExtension.startsWith(clean, ignoreCase = true) &&
                        f.length() > 1024L
                }
            if (matched != null) {
                if (!vid.isNullOrBlank() && vid.length == 11) {
                    offlineByVideoId[vid] = matched.absolutePath
                    offlinePrefs?.edit()?.putString(vid, matched.absolutePath)?.apply()
                }
                return matched
            }
        }
        return null
    }

    private fun checkCancelled(taskId: String) {
        if (cancelledIds.contains(taskId)) throw CancellationException("Отменено пользователем")
    }

    private fun newTrackedCall(taskId: String, req: Request): Call {
        checkCancelled(taskId)
        val call = downloadClient.newCall(req)
        val list = taskCalls.getOrPut(taskId) { Collections.synchronizedList(ArrayList()) }
        list.add(call)
        if (cancelledIds.contains(taskId)) {
            call.cancel()
            throw CancellationException("Отменено пользователем")
        }
        return call
    }

    private fun untrackCall(taskId: String, call: Call) {
        taskCalls[taskId]?.remove(call)
    }

    fun cancelDownload(taskId: String) {
        cancelledIds.add(taskId)
        taskCalls.remove(taskId)?.let { list ->
            synchronized(list) {
                list.forEach { c -> try { c.cancel() } catch (_: Throwable) {} }
                list.clear()
            }
        }
        activeJobs.remove(taskId)?.cancel()
        removeResumeRecord(taskId, deletePartials = true)
        _tasks.value = _tasks.value.filterNot { it.id == taskId }
        NetworkClient.log("Загрузка отменена пользователем")
    }

    private fun getVaultDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        val dir = File(base, "NothingTube")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun cleanupStaleTemps(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            try {
                val dir = getVaultDir(appCtx)
                val cutoff = System.currentTimeMillis() - 12L * 3600L * 1000L
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.startsWith("tmp_") && f.lastModified() < cutoff && activeJobs.isEmpty()) {
                        f.delete()
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun refreshSavedFiles(context: Context) {
        init(context)
        scope.launch {
            val dir = getVaultDir(context)
            val files = dir.listFiles()
                ?.filter {
                    it.isFile && !it.name.startsWith("tmp_") && !it.name.startsWith("part_") &&
                        (it.name.endsWith(".mp4", ignoreCase = true) ||
                            it.name.endsWith(".ts", ignoreCase = true) ||
                            it.name.endsWith(".m4a", ignoreCase = true))
                }
                ?.sortedByDescending { it.lastModified() }
                ?.map { f ->
                    SavedVideoFile(
                        path = f.absolutePath,
                        name = f.nameWithoutExtension,
                        sizeText = formatSize(f.length()),
                        dateText = dateFmt.format(Date(f.lastModified())),
                        lastModified = f.lastModified()
                    )
                }
                .orEmpty()
            _savedFiles.value = files
        }
    }

    fun deleteFile(context: Context, path: String) {
        scope.launch {
            try {
                File(path).delete()
                offlineMetaByPath.remove(path)
                metaPrefs?.edit()?.remove(path)?.apply()
                _offlineProgress.value = _offlineProgress.value - path
                val toRemove = offlineByVideoId.entries.filter { it.value == path }.map { it.key }
                toRemove.forEach { k ->
                    offlineByVideoId.remove(k)
                    offlinePrefs?.edit()?.remove(k)?.apply()
                }
            } catch (_: Throwable) {
            }
            refreshSavedFiles(context)
        }
    }

    suspend fun exportToGallery(context: Context, path: String): String = withContext(Dispatchers.IO) {
        val src = File(path)
        if (!src.exists()) return@withContext "Файл не найден"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext "Файл сохранён в: ${src.absolutePath}"
        }
        try {
            val isAudio = src.name.endsWith(".m4a", ignoreCase = true)
            val mime = when {
                isAudio -> "audio/mp4"
                src.name.endsWith(".ts", ignoreCase = true) -> "video/mp2t"
                else -> "video/mp4"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, src.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    if (isAudio) "Music/NothingTube" else "Movies/NothingTube"
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val collection = if (isAudio) {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
                ?: return@withContext "Не удалось создать запись в Галерее"
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(src).use { inp ->
                    inp.copyTo(out, 64 * 1024)
                }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            if (isAudio) "Сохранено в Music/NothingTube" else "Сохранено в Галерею (Movies/NothingTube)"
        } catch (t: Throwable) {
            "Ошибка экспорта: ${t.message ?: t.javaClass.simpleName}"
        }
    }

    fun startDownload(
        context: Context,
        title: String,
        quality: VideoQualityOption,
        userAgent: String,
        videoId: String? = null,
        preferRussianDub: Boolean = true,
        durationSec: Float = 0f,
        channel: String = "",
        avatarUrl: String? = null,
        thumbnailUrl: String? = null,
        channelUrl: String? = null,
        resumeRecord: ResumableDownloadRecord? = null
    ) {
        val appCtx = context.applicationContext
        init(appCtx)
        val taskId = resumeRecord?.taskId ?: "${System.currentTimeMillis()}_${quality.label}"
        val cleanTitle = sanitizeFileTitle(title).ifBlank { "NothingTube_Video" }
        val startedAtMs = System.currentTimeMillis()
        val isResuming = resumeRecord != null

        updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 0, if (isResuming) "Докачка с места обрыва..." else "Подготовка..."))
        DownloadForegroundService.start(appCtx)

        val job = scope.launch {
            val dir = getVaultDir(appCtx)
            val isAudioOnly = quality.height <= 1 || quality.label.equals("АУДИО", ignoreCase = true)
            val outFile = uniqueFile(dir, "${cleanTitle}_${quality.label}", if (isAudioOnly) "m4a" else "mp4")
            val safeTid = taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val tmpVideo = resumeRecord?.tmpVideoPath?.takeIf { it.isNotBlank() }?.let { File(it) } ?: File(dir, "part_${safeTid}_v.mp4")
            val tmpAudio = resumeRecord?.tmpAudioPath?.takeIf { it.isNotBlank() }?.let { File(it) } ?: File(dir, "part_${safeTid}_a.m4a")
            var curResumeRec = (resumeRecord ?: ResumableDownloadRecord(
                taskId = taskId,
                videoId = videoId,
                title = title.ifBlank { cleanTitle },
                qualityLabel = quality.label,
                targetHeight = quality.height,
                videoUrl = quality.videoUrl,
                audioUrl = quality.audioUrl,
                isVideoOnly = quality.isVideoOnly,
                isHls = quality.isHls,
                userAgent = userAgent,
                preferRussianDub = preferRussianDub,
                durationSec = durationSec,
                channel = channel,
                avatarUrl = avatarUrl,
                thumbnailUrl = thumbnailUrl,
                channelUrl = channelUrl,
                tmpVideoPath = tmpVideo.absolutePath,
                tmpAudioPath = tmpAudio.absolutePath
            )).copy(savedAtMs = System.currentTimeMillis())
            var finishedCleanly = false
            if (!quality.isHls) {
                saveResumeRecord(curResumeRec)
            }
            val tmpTs = File(dir, "tmp_hls_${System.currentTimeMillis()}.ts")
            val tmpVotMp3 = File(dir, "tmp_vot_${System.currentTimeMillis()}.mp3")
            val tmpVotM4a = File(dir, "tmp_vot_${System.currentTimeMillis()}.m4a")

            try {
                checkCancelled(taskId)
                val needRuDub = preferRussianDub && !cyrillicRegex.containsMatchIn(title)
                val (cutRangesUs, ytRuAudioPair) = if (!videoId.isNullOrBlank()) {
                    coroutineScope {
                        val sbDef = async(Dispatchers.IO) {
                            mergeCutRangesUs(SponsorBlockApi.fetchSegments(videoId))
                        }
                        val ruDef = async(Dispatchers.IO) {
                            if (needRuDub) InnerTubeFallback.fetchRussianAudioStream(videoId) else null
                        }
                        sbDef.await() to ruDef.await()
                    }
                } else {
                    emptyList<Pair<Long, Long>>() to null
                }
                checkCancelled(taskId)
                val hasCuts = cutRangesUs.isNotEmpty()
                var usedRuDub = false
                var usedYandexVot = false
                var preparedVotM4a: File? = null

                if (needRuDub && ytRuAudioPair == null && AppSettings.allowYandexVotFallback.value && !videoId.isNullOrBlank()) {
                    updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 2, "Запрос озвучки Яндекса..."))
                    val votRes = YandexVotApi.requestRussianAudioUrl(
                        videoId = videoId,
                        durationSec = durationSec,
                        sourceLang = "en",
                        maxPolls = 6,
                        onProgress = { msg ->
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 3, msg))
                        }
                    )
                    checkCancelled(taskId)
                    val votUrl = votRes.getOrNull()
                    if (!votUrl.isNullOrBlank()) {
                        try {
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 5, "Загрузка озвучки..."))
                            downloadStreamSmart(taskId, votUrl, NetworkClient.USER_AGENT, tmpVotMp3, forceSeq = true) { _ -> }
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 8, "Подготовка аудио..."))
                            if (YandexVotApi.transcodeAudioToAacM4a(tmpVotMp3, tmpVotM4a)) {
                                preparedVotM4a = tmpVotM4a
                                usedYandexVot = true
                                usedRuDub = true
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                        }
                    }
                }
                val ruAudioPair = ytRuAudioPair

                suspend fun executeQuality(
                    activeQ: VideoQualityOption,
                    activeUa: String,
                    ruDub: Pair<String, String>?,
                    forceSeq: Boolean = false
                ) {
                    checkCancelled(taskId)
                    val localVot = preparedVotM4a?.takeIf { it.exists() && it.length() > 1_024L }
                    if (isAudioOnly && localVot != null) {
                        if (!localVot.renameTo(outFile)) {
                            localVot.copyTo(outFile, overwrite = true)
                        }
                        return
                    }
                    val effectiveQ = when {
                        isAudioOnly && ruDub != null -> {
                            usedRuDub = true
                            activeQ.copy(videoUrl = ruDub.first, audioUrl = null, isVideoOnly = false, isHls = false, userAgent = ruDub.second)
                        }
                        !isAudioOnly && !activeQ.isHls && ruDub != null -> {
                            usedRuDub = true
                            activeQ.copy(audioUrl = ruDub.first, isVideoOnly = true)
                        }
                        else -> activeQ
                    }
                    val videoUa = if (isAudioOnly && ruDub != null) ruDub.second else activeUa
                    val audioUa = if (!isAudioOnly && !activeQ.isHls && ruDub != null) ruDub.second else activeUa

                    when {
                        effectiveQ.isHls -> {
                            val hlsUsedRu = downloadHlsStream(
                                masterUrl = effectiveQ.videoUrl,
                                presetAudioUrl = effectiveQ.audioUrl,
                                userAgent = videoUa,
                                ruFallbackAudio = ruDub,
                                localVotAudioFile = localVot,
                                tmpTs = tmpTs,
                                outMp4 = outFile,
                                fallbackDir = dir,
                                cleanTitle = cleanTitle,
                                qualityLabel = effectiveQ.label,
                                taskId = taskId,
                                startedAtMs = startedAtMs,
                                cutRangesUs = cutRangesUs
                            )
                            if (hlsUsedRu) usedRuDub = true
                        }
                        localVot != null && !isAudioOnly -> {
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 10, "Видео 0%"))
                            downloadStreamSmart(taskId, effectiveQ.videoUrl, videoUa, tmpVideo, forceSeq) { pct ->
                                val mapped = (10 + (pct * 0.80f).toInt()).coerceIn(10, 90)
                                val eta = estimateEta(startedAtMs, mapped)
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, mapped, "Видео $pct%", eta))
                            }
                            checkCancelled(taskId)
                            val muxStatus = if (hasCuts) "Склейка и вырезка рекламы..." else "Склейка MP4..."
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 93, muxStatus))
                            try {
                                muxMp4(taskId, tmpVideo, localVot, outFile, cutRangesUs, normalizePts = true)
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (_: Throwable) {
                                outFile.delete()
                                muxMp4(taskId, tmpVideo, localVot, outFile, emptyList(), normalizePts = true)
                            }
                        }
                        !effectiveQ.isVideoOnly || effectiveQ.audioUrl.isNullOrBlank() -> {
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 1, if (usedRuDub) "RU аудио..." else "Загрузка..."))
                            downloadStreamSmart(
                                taskId = taskId,
                                url = effectiveQ.videoUrl,
                                userAgent = videoUa,
                                dest = tmpVideo,
                                forceSeq = forceSeq,
                                expectedTotalBytes = curResumeRec.videoTotalBytes,
                                onTotalLengthKnown = { tot ->
                                    if (tot > 0L && curResumeRec.videoTotalBytes != tot) {
                                        curResumeRec = curResumeRec.copy(videoTotalBytes = tot)
                                        saveResumeRecord(curResumeRec)
                                    }
                                }
                            ) { pct ->
                                val mapped = if (hasCuts) (pct * 0.90f).toInt().coerceIn(1, 90) else pct
                                val eta = estimateEta(startedAtMs, mapped)
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, mapped, "Загрузка $pct%", eta))
                            }
                            checkCancelled(taskId)
                            if (hasCuts && !isAudioOnly) {
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 93, "Вырезка рекламы..."))
                                try {
                                    muxSingleToMp4(taskId, tmpVideo, outFile, cutRangesUs)
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (_: Throwable) {
                                    outFile.delete()
                                    tmpVideo.copyTo(outFile, overwrite = true)
                                }
                            } else {
                                if (!tmpVideo.renameTo(outFile)) {
                                    tmpVideo.copyTo(outFile, overwrite = true)
                                    tmpVideo.delete()
                                }
                            }
                        }
                        else -> {
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 1, "Видео 0%"))
                            downloadStreamSmart(
                                taskId = taskId,
                                url = effectiveQ.videoUrl,
                                userAgent = videoUa,
                                dest = tmpVideo,
                                forceSeq = forceSeq,
                                expectedTotalBytes = curResumeRec.videoTotalBytes,
                                onTotalLengthKnown = { tot ->
                                    if (tot > 0L && curResumeRec.videoTotalBytes != tot) {
                                        curResumeRec = curResumeRec.copy(videoTotalBytes = tot)
                                        saveResumeRecord(curResumeRec)
                                    }
                                }
                            ) { pct ->
                                val mapped = (pct * 0.72f).toInt().coerceIn(1, 72)
                                val eta = estimateEta(startedAtMs, mapped)
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, mapped, "Видео $pct%", eta))
                            }
                            checkCancelled(taskId)
                            val audioTag = if (usedRuDub) "RU озвучка" else "Аудио"
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 74, "$audioTag 0%", estimateEta(startedAtMs, 74)))
                            try {
                                downloadStreamSmart(
                                    taskId = taskId,
                                    url = effectiveQ.audioUrl,
                                    userAgent = audioUa,
                                    dest = tmpAudio,
                                    forceSeq = forceSeq,
                                    expectedTotalBytes = curResumeRec.audioTotalBytes,
                                    onTotalLengthKnown = { tot ->
                                        if (tot > 0L && curResumeRec.audioTotalBytes != tot) {
                                            curResumeRec = curResumeRec.copy(audioTotalBytes = tot)
                                            saveResumeRecord(curResumeRec)
                                        }
                                    }
                                ) { pct ->
                                    val mapped = 72 + (pct * 0.18f).toInt().coerceIn(0, 18)
                                    val eta = estimateEta(startedAtMs, mapped)
                                    updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, mapped, "$audioTag $pct%", eta))
                                }
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (audioErr: Throwable) {
                                if (usedRuDub && !activeQ.audioUrl.isNullOrBlank() && activeQ.audioUrl != effectiveQ.audioUrl) {
                                    usedRuDub = false
                                    tmpAudio.delete()
                                    downloadStreamSmart(taskId, activeQ.audioUrl, activeUa, tmpAudio, forceSeq) { pct ->
                                        val mapped = 72 + (pct * 0.18f).toInt().coerceIn(0, 18)
                                        val eta = estimateEta(startedAtMs, mapped)
                                        updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, mapped, "Аудио $pct%", eta))
                                    }
                                } else if (usedRuDub && !activeQ.isVideoOnly) {
                                    usedRuDub = false
                                    tmpAudio.delete()
                                } else {
                                    throw audioErr
                                }
                            }
                            checkCancelled(taskId)
                            if (tmpAudio.exists() && tmpAudio.length() > 0L) {
                                val muxStatus = if (hasCuts) "Склейка и вырезка рекламы..." else "Склейка MP4..."
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, effectiveQ.label, 92, muxStatus))
                                try {
                                    muxMp4(taskId, tmpVideo, tmpAudio, outFile, cutRangesUs)
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (_: Throwable) {
                                    outFile.delete()
                                    muxMp4(taskId, tmpVideo, tmpAudio, outFile, emptyList())
                                }
                            } else {
                                if (!tmpVideo.renameTo(outFile)) {
                                    tmpVideo.copyTo(outFile, overwrite = true)
                                    tmpVideo.delete()
                                }
                            }
                        }
                    }
                }

                fun cleanTemps() {
                    tmpVideo.delete()
                    tmpAudio.delete()
                    tmpTs.delete()
                    outFile.delete()
                }

                try {
                    executeQuality(quality, userAgent, ruAudioPair, forceSeq = false)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (firstErr: Throwable) {
                    checkCancelled(taskId)
                    val low = (firstErr.message ?: "").lowercase(Locale.US)
                    val canRecover = low.contains("403") ||
                        low.contains("410") ||
                        low.contains("stream was reset") ||
                        low.contains("internal_error") ||
                        low.contains("unexpected end of stream")
                    if (!canRecover || videoId.isNullOrBlank()) throw firstErr

                    var recovered = false
                    var lastErr: Throwable = firstErr
                    var freshDetails: StreamDetails? = null

                    try {
                        tmpTs.delete()
                        outFile.delete()
                        updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 2, "Обновление ссылки для докачки..."))
                        NetworkClient.log("DL 403/сбой — запрашиваю свежий поток ($videoId)")
                        freshDetails = InnerTubeFallback.fetchStreamDetailsFast("https://www.youtube.com/watch?v=$videoId")
                        val freshQ = if (isAudioOnly) {
                            freshDetails.qualities.firstOrNull { it.height <= 1 }
                        } else {
                            freshDetails.qualities
                                .filter { it.height >= 144 && !it.isHls }
                                .minByOrNull { kotlin.math.abs(it.height - quality.height) }
                                ?: freshDetails.qualities.firstOrNull { it.height >= 144 }
                        }
                        if (freshQ != null) {
                            curResumeRec = curResumeRec.copy(videoUrl = freshQ.videoUrl, audioUrl = freshQ.audioUrl, userAgent = freshQ.userAgent)
                            saveResumeRecord(curResumeRec)
                            executeQuality(freshQ, freshQ.userAgent, ruAudioPair, forceSeq = true)
                            recovered = true
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Throwable) {
                        lastErr = e
                    }

                    if (!recovered && !isAudioOnly) {
                        val hlsUrl = freshDetails?.hlsUrl?.takeIf { it.isNotBlank() }
                        if (!hlsUrl.isNullOrBlank()) {
                            try {
                                cleanTemps()
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 3, "Переход на HLS поток..."))
                                val hlsOpt = VideoQualityOption(
                                    label = quality.label,
                                    height = quality.height.coerceAtLeast(720),
                                    videoUrl = hlsUrl,
                                    audioUrl = null,
                                    isVideoOnly = false,
                                    isMp4 = false,
                                    isHls = true,
                                    userAgent = freshDetails?.streamUserAgent ?: SAFARI_UA
                                )
                                executeQuality(hlsOpt, hlsOpt.userAgent, ruAudioPair, forceSeq = true)
                                recovered = true
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Throwable) {
                                lastErr = e
                            }
                        }
                    }

                    if (!recovered) {
                        cleanTemps()
                        usedRuDub = false
                        updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 4, "Повтор через прокси..."))
                        val proxyOpt = InvidiousFallback.fetchProxyQuality(videoId, quality.height)
                            ?: throw lastErr
                        executeQuality(proxyOpt, proxyOpt.userAgent, null, forceSeq = true)
                    }
                }

                checkCancelled(taskId)
                val doneStatus = buildList {
                    add("Готово")
                    if (usedYandexVot) add("RU (Яндекс)")
                    else if (usedRuDub) add("RU (YouTube)")
                    if (hasCuts && !isAudioOnly) add("Без рекламы")
                }.joinToString(" • ")
                if (outFile.exists()) {
                    registerOfflineVideo(
                        context = appCtx,
                        videoId = videoId,
                        file = outFile,
                        title = title.ifBlank { cleanTitle },
                        channel = channel,
                        avatarUrl = avatarUrl,
                        thumbnailUrl = thumbnailUrl,
                        channelUrl = channelUrl,
                        durationSec = durationSec
                    )
                }
                finishedCleanly = true
                removeResumeRecord(taskId, deletePartials = false)
                updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 100, doneStatus))
                NetworkClient.log("Скачано: $cleanTitle [${quality.label}] ($doneStatus)")
                refreshSavedFiles(appCtx)
            } catch (_: CancellationException) {
                outFile.delete()
                _tasks.value = _tasks.value.filterNot { it.id == taskId }
            } catch (t: Throwable) {
                outFile.delete()
                if (cancelledIds.contains(taskId)) {
                    _tasks.value = _tasks.value.filterNot { it.id == taskId }
                } else {
                    val msg = t.message ?: t.javaClass.simpleName
                    NetworkClient.log("Ошибка загрузки: $msg")
                    CrashBugTracker.recordIssue("Download", "$cleanTitle [${quality.label}]: $msg", "ERROR")
                    updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 0, "Ошибка: $msg", isError = true))
                }
            } finally {
                val wasCancelled = cancelledIds.contains(taskId)
                activeJobs.remove(taskId)
                taskCalls.remove(taskId)
                cancelledIds.remove(taskId)
                lastTaskEmitMs.remove(taskId)
                if (finishedCleanly || wasCancelled || quality.isHls) {
                    tmpVideo.delete()
                    tmpAudio.delete()
                    removeResumeRecord(taskId, deletePartials = false)
                } else {
                    refreshResumableList()
                }
                tmpTs.delete()
                tmpVotMp3.delete()
                tmpVotM4a.delete()
                lastAppContext?.let { processQueue(it) }
            }
        }
        activeJobs[taskId] = job
    }

    fun clearFinishedTasks() {
        _tasks.value = _tasks.value.filter { it.progress < 100 && !it.isError }
    }

    private fun updateTask(task: ActiveDownloadTask) {
        if (cancelledIds.contains(task.id)) return
        val now = System.currentTimeMillis()
        val isTerminal = task.progress <= 0 || task.progress >= 92 || task.isError
        if (!isTerminal) {
            val prev = lastTaskEmitMs[task.id] ?: 0L
            if (now - prev < 250L) return
        }
        lastTaskEmitMs[task.id] = now
        val current = _tasks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) current[idx] = task else current.add(0, task)
        _tasks.value = current
    }

    private fun estimateEta(startedAtMs: Long, pct: Int): String {
        if (pct < 3 || pct >= 99) return ""
        val elapsedMs = System.currentTimeMillis() - startedAtMs
        if (elapsedMs < 1500L) return ""
        val remainingSec = ((elapsedMs * (100 - pct)) / (pct * 1000L)).coerceAtLeast(1L)
        return when {
            remainingSec < 60L -> "~${remainingSec} сек"
            remainingSec < 3600L -> {
                val m = remainingSec / 60L
                val s = remainingSec % 60L
                if (s > 0L) "~${m} мин ${s} сек" else "~${m} мин"
            }
            else -> "~${remainingSec / 3600L} ч"
        }
    }

    private fun mergeCutRangesUs(segments: List<SponsorSegment>): List<Pair<Long, Long>> {
        if (segments.isEmpty()) return emptyList()
        val sorted = segments
            .map { (it.startSec.toDouble() * 1_000_000.0).toLong().coerceAtLeast(0L) to (it.endSec.toDouble() * 1_000_000.0).toLong() }
            .filter { it.second > it.first + 500_000L }
            .sortedBy { it.first }
        if (sorted.isEmpty()) return emptyList()
        val merged = ArrayList<Pair<Long, Long>>()
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        for (i in 1 until sorted.size) {
            val (s, e) = sorted[i]
            if (s <= curEnd + 500_000L) {
                if (e > curEnd) curEnd = e
            } else {
                merged.add(curStart to curEnd)
                curStart = s
                curEnd = e
            }
        }
        merged.add(curStart to curEnd)
        return merged
    }

    private fun buildMediaRequest(
        url: String,
        userAgent: String,
        rangeHeader: String? = null
    ): Request {
        var targetUrl = url
        var applyHeader = rangeHeader
        if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=") &&
            url.contains("googlevideo.com", ignoreCase = true) &&
            !url.contains("&range=", ignoreCase = true) &&
            !url.contains("?range=", ignoreCase = true)
        ) {
            val rangeVal = rangeHeader.removePrefix("bytes=").trim()
            if (rangeVal.contains("-")) {
                val sep = if (url.contains("?")) "&" else "?"
                targetUrl = "${url}${sep}range=$rangeVal"
                applyHeader = null
            }
        }
        val b = Request.Builder()
            .url(targetUrl)
            .header("User-Agent", userAgent)
            .header("Accept", "*/*")
            .get()
        if (!applyHeader.isNullOrBlank()) {
            b.header("Range", applyHeader)
        }
        return b.build()
    }

    private fun fetchText(taskId: String, url: String, userAgent: String): String {
        val call = newTrackedCall(taskId, buildMediaRequest(url, userAgent))
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                return resp.body?.string() ?: throw IllegalStateException("Пустой плейлист")
            }
        } finally {
            untrackCall(taskId, call)
        }
    }

    private suspend fun downloadStreamSmart(
        taskId: String,
        url: String,
        userAgent: String,
        dest: File,
        forceSeq: Boolean = false,
        expectedTotalBytes: Long = -1L,
        onTotalLengthKnown: ((Long) -> Unit)? = null,
        onProgress: (Int) -> Unit
    ) {
        if (dest.exists() && dest.length() > 0L) {
            val resumedOk = doDownloadResumableSequential(taskId, url, userAgent, dest, expectedTotalBytes, onTotalLengthKnown, onProgress)
            if (resumedOk) return
            dest.delete()
        }
        if (!forceSeq) {
            try {
                doDownloadParallelChunked(taskId, url, userAgent, dest, onTotalLengthKnown, onProgress)
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (firstErr: Throwable) {
                checkCancelled(taskId)
                val low = (firstErr.message ?: "").lowercase(Locale.US)
                if (!(low.contains("403") || low.contains("reset") || low.contains("internal_error") || low.contains("unexpected end"))) {
                    throw firstErr
                }
                dest.delete()
            }
        }
        try {
            doDownloadSequentialChunked(taskId, url, userAgent, dest, onTotalLengthKnown, onProgress)
        } catch (ce: CancellationException) {
            throw ce
        } catch (seqErr: Throwable) {
            checkCancelled(taskId)
            val low = (seqErr.message ?: "").lowercase(Locale.US)
            if (low.contains("403") || low.contains("416") || low.contains("reset")) {
                dest.delete()
                doDownloadDirectGet(taskId, url, userAgent, dest, onProgress)
            } else {
                throw seqErr
            }
        }
    }

    private fun doDownloadResumableSequential(
        taskId: String,
        url: String,
        userAgent: String,
        dest: File,
        expectedTotalBytes: Long,
        onTotalLengthKnown: ((Long) -> Unit)?,
        onProgress: (Int) -> Unit
    ): Boolean {
        val buf = ByteArray(256 * 1024)
        var downloaded = dest.length()
        if (expectedTotalBytes > 0L && downloaded >= expectedTotalBytes) {
            onProgress(100)
            return true
        }
        var totalLength = expectedTotalBytes
        var lastReported = if (totalLength > 0L) ((downloaded * 100L) / totalLength).toInt().coerceIn(0, 99) else -1
        if (lastReported > 0) onProgress(lastReported)
        FileOutputStream(dest, true).use { output ->
            while (true) {
                checkCancelled(taskId)
                val endByte = if (totalLength > 0L) minOf(downloaded + SEQ_CHUNK_BYTES - 1L, totalLength - 1L) else downloaded + SEQ_CHUNK_BYTES - 1L
                if (endByte < downloaded) break
                val call = newTrackedCall(taskId, buildMediaRequest(url, userAgent, "bytes=$downloaded-$endByte"))
                var chunkRead = 0L
                try {
                    call.execute().use { resp ->
                        if (resp.code == 416) {
                            onProgress(100)
                            return true
                        }
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        if (resp.code != 206) return false
                        val cr = resp.header("Content-Range") ?: ""
                        val slash = cr.lastIndexOf('/')
                        if (slash > 0) {
                            val parsed = cr.substring(slash + 1).trim().toLongOrNull() ?: -1L
                            if (parsed > 0L) {
                                if (expectedTotalBytes > 0L && parsed != expectedTotalBytes) {
                                    return false
                                }
                                totalLength = parsed
                                onTotalLengthKnown?.invoke(parsed)
                            }
                        }
                        val body = resp.body ?: throw IllegalStateException("Пустой поток")
                        body.byteStream().use { input ->
                            while (true) {
                                checkCancelled(taskId)
                                val n = input.read(buf)
                                if (n <= 0) break
                                output.write(buf, 0, n)
                                downloaded += n
                                chunkRead += n
                                if (totalLength > 0L) {
                                    val pct = ((downloaded * 100L) / totalLength).toInt().coerceIn(0, 100)
                                    if (pct != lastReported && (pct - lastReported >= 2 || pct == 100)) {
                                        lastReported = pct
                                        onProgress(pct)
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    untrackCall(taskId, call)
                }
                if (chunkRead <= 0L) break
                if (totalLength > 0L && downloaded >= totalLength) break
            }
        }
        return dest.length() > 0L
    }

    private fun doDownloadSequentialChunked(
        taskId: String,
        url: String,
        userAgent: String,
        dest: File,
        onTotalLengthKnown: ((Long) -> Unit)? = null,
        onProgress: (Int) -> Unit
    ) {
        val buf = ByteArray(256 * 1024)
        var downloaded = 0L
        var totalLength = -1L
        var lastReported = -1
        FileOutputStream(dest).use { output ->
            while (true) {
                checkCancelled(taskId)
                val endByte = if (totalLength > 0L) minOf(downloaded + SEQ_CHUNK_BYTES - 1L, totalLength - 1L) else downloaded + SEQ_CHUNK_BYTES - 1L
                val call = newTrackedCall(taskId, buildMediaRequest(url, userAgent, "bytes=$downloaded-$endByte"))
                var chunkRead = 0L
                var fullResponse = false
                try {
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val body = resp.body ?: throw IllegalStateException("Пустой поток")
                        if (resp.code == 206) {
                            val cr = resp.header("Content-Range") ?: ""
                            val slash = cr.lastIndexOf('/')
                            if (slash > 0) {
                                val parsed = cr.substring(slash + 1).trim().toLongOrNull()
                                if (parsed != null && parsed > 0L) {
                                    totalLength = parsed
                                    onTotalLengthKnown?.invoke(parsed)
                                }
                            }
                        } else {
                            fullResponse = true
                            val cl = body.contentLength()
                            if (cl > 0L) totalLength = cl
                        }
                        body.byteStream().use { input ->
                            while (true) {
                                checkCancelled(taskId)
                                val n = input.read(buf)
                                if (n <= 0) break
                                output.write(buf, 0, n)
                                downloaded += n
                                chunkRead += n
                                if (totalLength > 0L) {
                                    val pct = ((downloaded * 100L) / totalLength).toInt().coerceIn(0, 100)
                                    if (pct != lastReported && (pct - lastReported >= 2 || pct == 100)) {
                                        lastReported = pct
                                        onProgress(pct)
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    untrackCall(taskId, call)
                }
                if (fullResponse || chunkRead <= 0L) break
                if (totalLength > 0L && downloaded >= totalLength) break
            }
        }
        if (dest.length() == 0L) throw IllegalStateException("Загружен пустой файл")
    }

    private fun doDownloadDirectGet(
        taskId: String,
        url: String,
        userAgent: String,
        dest: File,
        onProgress: (Int) -> Unit
    ) {
        val buf = ByteArray(128 * 1024)
        var downloaded = 0L
        var lastReported = -1
        val call = newTrackedCall(taskId, buildMediaRequest(url, userAgent))
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val body = resp.body ?: throw IllegalStateException("Пустой поток")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(dest).use { output ->
                        while (true) {
                            checkCancelled(taskId)
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            if (total > 0L) {
                                val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                if (pct != lastReported && (pct - lastReported >= 2 || pct == 100)) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            untrackCall(taskId, call)
        }
        if (dest.length() == 0L) throw IllegalStateException("Загружен пустой файл")
    }

    private suspend fun doDownloadParallelChunked(
        taskId: String,
        url: String,
        userAgent: String,
        dest: File,
        onTotalLengthKnown: ((Long) -> Unit)? = null,
        onProgress: (Int) -> Unit
    ) {
        val chunkSize = if (AppSettings.liteModeEnabled.value) 2L * 1024L * 1024L else PARALLEL_CHUNK_BYTES
        val buf = ByteArray(128 * 1024)
        var downloaded = 0L
        var totalLength = -1L
        var lastReported = -1
        var fullResponse = false

        FileOutputStream(dest).use { output ->
            val firstCall = newTrackedCall(taskId, buildMediaRequest(url, userAgent, "bytes=0-${chunkSize - 1L}"))
            try {
                firstCall.execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                    val body = resp.body ?: throw IllegalStateException("Пустой поток")
                    if (resp.code == 206) {
                        val cr = resp.header("Content-Range") ?: ""
                        val slash = cr.lastIndexOf('/')
                        if (slash > 0) {
                            totalLength = cr.substring(slash + 1).trim().toLongOrNull() ?: -1L
                            if (totalLength > 0L) onTotalLengthKnown?.invoke(totalLength)
                        }
                    } else {
                        fullResponse = true
                        totalLength = body.contentLength()
                    }
                    body.byteStream().use { input ->
                        while (true) {
                            checkCancelled(taskId)
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            if (totalLength > 0L) {
                                val pct = ((downloaded * 100L) / totalLength).toInt().coerceIn(0, 100)
                                if (pct != lastReported && (pct - lastReported >= 2 || pct == 100)) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
            } finally {
                untrackCall(taskId, firstCall)
            }

            if (fullResponse || (totalLength > 0L && downloaded >= totalLength)) {
                onProgress(100)
                return
            }

            if (totalLength > downloaded) {
                val ranges = ArrayList<Pair<Long, Long>>()
                var pos = downloaded
                while (pos < totalLength) {
                    val end = minOf(pos + chunkSize - 1L, totalLength - 1L)
                    ranges.add(pos to end)
                    pos = end + 1L
                }
                for (batch in ranges.chunked(PARALLEL_WORKERS)) {
                    checkCancelled(taskId)
                    val parts = coroutineScope {
                        batch.map { (start, end) ->
                            async(Dispatchers.IO) {
                                fetchRangeBytes(taskId, url, userAgent, start, end)
                            }
                        }.awaitAll()
                    }
                    for (data in parts) {
                        checkCancelled(taskId)
                        output.write(data)
                        downloaded += data.size
                        val pct = ((downloaded * 100L) / totalLength).toInt().coerceIn(0, 100)
                        if (pct != lastReported) {
                            lastReported = pct
                            onProgress(pct)
                        }
                    }
                }
            } else {
                while (true) {
                    checkCancelled(taskId)
                    val data = fetchRangeBytes(taskId, url, userAgent, downloaded, downloaded + chunkSize - 1L)
                    if (data.isEmpty()) break
                    output.write(data)
                    downloaded += data.size
                    if (data.size < chunkSize) break
                }
            }
        }
        if (dest.length() == 0L) throw IllegalStateException("Загружен пустой файл")
    }

    private fun fetchRangeBytes(taskId: String, url: String, ua: String, start: Long, end: Long): ByteArray {
        val call = newTrackedCall(taskId, buildMediaRequest(url, ua, "bytes=$start-$end"))
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                return resp.body?.bytes() ?: ByteArray(0)
            }
        } finally {
            untrackCall(taskId, call)
        }
    }

    private suspend fun downloadHlsStream(
        masterUrl: String,
        presetAudioUrl: String?,
        userAgent: String,
        ruFallbackAudio: Pair<String, String>?,
        localVotAudioFile: File?,
        tmpTs: File,
        outMp4: File,
        fallbackDir: File,
        cleanTitle: String,
        qualityLabel: String,
        taskId: String,
        startedAtMs: Long,
        cutRangesUs: List<Pair<Long, Long>>
    ): Boolean {
        updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, 2, "Чтение HLS..."))
        val masterText = fetchText(taskId, masterUrl, userAgent)
        val lines = masterText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var mediaPlaylistUrl = masterUrl
        var bestHeight = -1
        var bestAudioUrl: String? = presetAudioUrl
        var bestAudioScore = if (presetAudioUrl != null) 100 else -1
        var hasRuHlsAudio = false

        for (line in lines) {
            if (line.startsWith("#EXT-X-MEDIA:") && line.contains("TYPE=AUDIO", ignoreCase = true)) {
                val uriMatch = Regex("URI=\"([^\"]+)\"").find(line)
                val raw = uriMatch?.groupValues?.get(1)
                if (!raw.isNullOrBlank()) {
                    val low = line.lowercase(Locale.US)
                    var score = 0
                    val isRu = low.contains("language=\"ru") || low.contains("рус") || low.contains("russian")
                    if (isRu) score += 2000
                    if (low.contains("descriptive") || low.contains("describes-video") || low.contains("описан")) score -= 1200
                    if (low.contains("default=yes")) score += 50
                    if (score > bestAudioScore) {
                        bestAudioScore = score
                        bestAudioUrl = resolveRelative(masterUrl, raw)
                        hasRuHlsAudio = isRu
                    }
                }
            }
        }

        var idx = 0
        while (idx < lines.size) {
            val line = lines[idx]
            if (line.startsWith("#EXT-X-STREAM-INF:") && idx + 1 < lines.size) {
                val nextUrl = lines[idx + 1]
                if (!nextUrl.startsWith("#")) {
                    val resMatch = Regex("RESOLUTION=(\\d+)x(\\d+)").find(line)
                    val h = resMatch?.groupValues?.get(2)?.toIntOrNull() ?: 360
                    if (h <= 1080 && h > bestHeight) {
                        bestHeight = h
                        mediaPlaylistUrl = resolveRelative(masterUrl, nextUrl)
                    } else if (bestHeight < 0) {
                        bestHeight = h
                        mediaPlaylistUrl = resolveRelative(masterUrl, nextUrl)
                    }
                }
            }
            idx++
        }

        val mediaText = if (mediaPlaylistUrl == masterUrl) masterText else fetchText(taskId, mediaPlaylistUrl, userAgent)
        val segUrls = mediaText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { resolveRelative(mediaPlaylistUrl, it) }

        if (segUrls.isEmpty()) throw IllegalStateException("Сегменты HLS не найдены")

        val tmpAudioTs = File(fallbackDir, "tmp_hls_a_${System.currentTimeMillis()}.ts")
        val tmpRuM4a = File(fallbackDir, "tmp_hls_ru_${System.currentTimeMillis()}.m4a")
        var usedExternalRu = false
        try {
            val willFetchAudio = ruFallbackAudio != null || !bestAudioUrl.isNullOrBlank()
            downloadSegments(taskId, segUrls, userAgent, tmpTs) { done, total ->
                val pct = if (willFetchAudio) {
                    5 + ((done * 65L) / total).toInt()
                } else {
                    5 + ((done * 85L) / total).toInt()
                }.coerceIn(5, 90)
                updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, pct, "Видео $done/$total", estimateEta(startedAtMs, pct)))
            }

            val useLocalVot = !hasRuHlsAudio && localVotAudioFile != null && localVotAudioFile.exists() && localVotAudioFile.length() > 1_024L
            if (!useLocalVot && !hasRuHlsAudio && ruFallbackAudio != null) {
                try {
                    updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, 72, "RU озвучка 0%", estimateEta(startedAtMs, 72)))
                    downloadStreamSmart(taskId, ruFallbackAudio.first, ruFallbackAudio.second, tmpRuM4a, forceSeq = true) { pct ->
                        val mapped = (70 + (pct * 0.20f).toInt()).coerceIn(70, 90)
                        updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, mapped, "RU озвучка $pct%", estimateEta(startedAtMs, mapped)))
                    }
                    if (tmpRuM4a.exists() && tmpRuM4a.length() > 0L) {
                        usedExternalRu = true
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    tmpRuM4a.delete()
                    usedExternalRu = false
                }
            }

            if (!useLocalVot && !usedExternalRu && !bestAudioUrl.isNullOrBlank()) {
                val audioText = fetchText(taskId, bestAudioUrl, userAgent)
                val audioSegs = audioText.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .map { resolveRelative(bestAudioUrl, it) }
                if (audioSegs.isNotEmpty()) {
                    downloadSegments(taskId, audioSegs, userAgent, tmpAudioTs) { done, total ->
                        val pct = (70 + ((done * 20L) / total).toInt()).coerceIn(70, 90)
                        updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, pct, "Аудио $done/$total", estimateEta(startedAtMs, pct)))
                    }
                }
            }

            checkCancelled(taskId)
            val audioFile = when {
                useLocalVot -> localVotAudioFile!!
                usedExternalRu -> tmpRuM4a
                else -> tmpAudioTs
            }
            if (useLocalVot) usedExternalRu = true
            val muxMsg = if (cutRangesUs.isNotEmpty()) "Сборка и вырезка рекламы..." else "Сборка MP4..."
            updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, 93, muxMsg))
            try {
                if (audioFile.exists() && audioFile.length() > 0L) {
                    muxMp4(taskId, tmpTs, audioFile, outMp4, cutRangesUs, normalizePts = usedExternalRu)
                } else {
                    muxSingleToMp4(taskId, tmpTs, outMp4, cutRangesUs)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                outMp4.delete()
                try {
                    if (audioFile.exists() && audioFile.length() > 0L) {
                        muxMp4(taskId, tmpTs, audioFile, outMp4, emptyList(), normalizePts = usedExternalRu)
                    } else {
                        muxSingleToMp4(taskId, tmpTs, outMp4, emptyList())
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    outMp4.delete()
                    val tsOut = uniqueFile(fallbackDir, "${cleanTitle}_${qualityLabel}", "ts")
                    tmpTs.copyTo(tsOut, overwrite = true)
                }
            }
            return usedExternalRu || hasRuHlsAudio
        } finally {
            tmpAudioTs.delete()
            tmpRuM4a.delete()
        }
    }

    private suspend fun downloadSegments(
        taskId: String,
        urls: List<String>,
        userAgent: String,
        dest: File,
        onSeg: (Int, Int) -> Unit
    ) {
        val total = urls.size
        var done = 0
        FileOutputStream(dest).use { out ->
            for (batch in urls.chunked(6)) {
                checkCancelled(taskId)
                val chunks = coroutineScope {
                    batch.map { segUrl ->
                        async(Dispatchers.IO) {
                            val attempts = listOf(userAgent, SAFARI_UA)
                            var lastCode = 0
                            var bytes: ByteArray? = null
                            for (ua in attempts) {
                                checkCancelled(taskId)
                                val call = newTrackedCall(taskId, buildMediaRequest(segUrl, ua))
                                try {
                                    call.execute().use { resp ->
                                        lastCode = resp.code
                                        if (resp.isSuccessful) {
                                            bytes = resp.body?.bytes() ?: throw IllegalStateException("Пустой сегмент")
                                        }
                                    }
                                } finally {
                                    untrackCall(taskId, call)
                                }
                                if (bytes != null) break
                            }
                            bytes ?: throw IllegalStateException("HLS HTTP $lastCode")
                        }
                    }.awaitAll()
                }
                for (data in chunks) {
                    checkCancelled(taskId)
                    out.write(data)
                    done++
                }
                onSeg(done, total)
            }
        }
    }

    private fun resolveRelative(base: String, ref: String): String {
        if (ref.startsWith("http://") || ref.startsWith("https://")) return ref
        return try {
            URI(base).resolve(ref).toString()
        } catch (_: Throwable) {
            ref
        }
    }

    private fun muxSingleToMp4(
        taskId: String,
        srcFile: File,
        outFile: File,
        cutRangesUs: List<Pair<Long, Long>> = emptyList()
    ) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        try {
            extractor.setDataSource(srcFile.absolutePath)
            val vTrack = findTrack(extractor, "video/")
            val aTrack = findTrack(extractor, "audio/")
            if (vTrack < 0) throw IllegalStateException("Видеодорожка не найдена")
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outV = muxer.addTrack(extractor.getTrackFormat(vTrack))
            val outA = if (aTrack >= 0) muxer.addTrack(extractor.getTrackFormat(aTrack)) else -1
            muxer.start()
            started = true
            val buffer = ByteBuffer.allocate(2 * 1024 * 1024)
            val info = MediaCodec.BufferInfo()
            extractor.selectTrack(vTrack)
            val actualCuts = copyVideoSamplesWithCuts(taskId, extractor, muxer, outV, buffer, info, cutRangesUs)
            if (outA >= 0) {
                extractor.unselectTrack(vTrack)
                extractor.selectTrack(aTrack)
                extractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                copyAudioSamplesWithCuts(taskId, extractor, muxer, outA, buffer, info, actualCuts)
            }
        } finally {
            try { if (started) muxer?.stop() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }
    }

    private fun muxMp4(
        taskId: String,
        videoFile: File,
        audioFile: File,
        outFile: File,
        cutRangesUs: List<Pair<Long, Long>> = emptyList(),
        normalizePts: Boolean = false
    ) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val vTrack = findTrack(videoExtractor, "video/")
            val aTrack = findTrack(audioExtractor, "audio/")
            if (vTrack < 0) throw IllegalStateException("Видеодорожка не найдена")

            videoExtractor.selectTrack(vTrack)
            val vFormat = videoExtractor.getTrackFormat(vTrack)
            val videoBasePtsUs = if (normalizePts) videoExtractor.sampleTime.coerceAtLeast(0L) else 0L

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outVideoTrack = muxer.addTrack(vFormat)
            var outAudioTrack = -1
            var audioBasePtsUs = 0L
            if (aTrack >= 0) {
                audioExtractor.selectTrack(aTrack)
                val aFormat = audioExtractor.getTrackFormat(aTrack)
                audioBasePtsUs = if (normalizePts) audioExtractor.sampleTime.coerceAtLeast(0L) else 0L
                outAudioTrack = muxer.addTrack(aFormat)
            }

            muxer.start()
            started = true

            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()

            val actualCuts = copyVideoSamplesWithCuts(taskId, videoExtractor, muxer, outVideoTrack, buffer, info, cutRangesUs, videoBasePtsUs)
            if (outAudioTrack >= 0) {
                copyAudioSamplesWithCuts(taskId, audioExtractor, muxer, outAudioTrack, buffer, info, actualCuts, audioBasePtsUs)
            }
        } finally {
            try { if (started) muxer?.stop() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
            try { videoExtractor.release() } catch (_: Throwable) {}
            try { audioExtractor.release() } catch (_: Throwable) {}
        }
    }

    private fun findTrack(extractor: MediaExtractor, prefix: String): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith(prefix)) return i
        }
        return -1
    }

    private fun copyVideoSamplesWithCuts(
        taskId: String,
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        trackIndex: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        requestedCuts: List<Pair<Long, Long>>,
        basePtsUs: Long = 0L
    ): List<Pair<Long, Long>> {
        val actualCuts = ArrayList<Pair<Long, Long>>()
        var cutIdx = 0
        var inCut = false
        var curCutStartUs = 0L
        var totalCutOffsetUs = 0L
        var lastWrittenPtsUs = -1L
        var samples = 0

        while (true) {
            if ((++samples and 127) == 0) checkCancelled(taskId)
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val rawPts = extractor.sampleTime
            if (rawPts >= 0L) {
                val pts = (rawPts - basePtsUs).coerceAtLeast(0L)
                val isSync = (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0

                if (!inCut && cutIdx < requestedCuts.size && pts >= requestedCuts[cutIdx].first) {
                    inCut = true
                    curCutStartUs = pts
                }

                if (inCut) {
                    val targetEnd = requestedCuts[cutIdx].second
                    if (pts >= targetEnd && isSync) {
                        val removed = (pts - curCutStartUs).coerceAtLeast(0L)
                        if (removed > 0L) {
                            actualCuts.add(curCutStartUs to pts)
                            totalCutOffsetUs += removed
                        }
                        inCut = false
                        cutIdx++
                        while (cutIdx < requestedCuts.size && requestedCuts[cutIdx].second <= pts) {
                            cutIdx++
                        }
                    } else {
                        extractor.advance()
                        continue
                    }
                }

                val adjustedPts = (pts - totalCutOffsetUs).coerceAtLeast(lastWrittenPtsUs + 1L)
                info.offset = 0
                info.size = size
                info.presentationTimeUs = adjustedPts
                info.flags = if (isSync) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                muxer.writeSampleData(trackIndex, buffer, info)
                lastWrittenPtsUs = adjustedPts
            }
            extractor.advance()
        }
        return actualCuts
    }

    private fun copyAudioSamplesWithCuts(
        taskId: String,
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        trackIndex: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        actualCuts: List<Pair<Long, Long>>,
        basePtsUs: Long = 0L
    ) {
        var cutIdx = 0
        var totalCutOffsetUs = 0L
        var lastWrittenPtsUs = -1L
        var samples = 0

        while (true) {
            if ((++samples and 127) == 0) checkCancelled(taskId)
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val rawPts = extractor.sampleTime
            if (rawPts >= 0L) {
                val pts = (rawPts - basePtsUs).coerceAtLeast(0L)
                while (cutIdx < actualCuts.size && pts >= actualCuts[cutIdx].second) {
                    totalCutOffsetUs += (actualCuts[cutIdx].second - actualCuts[cutIdx].first).coerceAtLeast(0L)
                    cutIdx++
                }
                if (cutIdx < actualCuts.size && pts >= actualCuts[cutIdx].first && pts < actualCuts[cutIdx].second) {
                    extractor.advance()
                    continue
                }
                val adjustedPts = (pts - totalCutOffsetUs).coerceAtLeast(lastWrittenPtsUs + 1L)
                info.offset = 0
                info.size = size
                info.presentationTimeUs = adjustedPts
                val flags = extractor.sampleFlags
                info.flags = if ((flags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(trackIndex, buffer, info)
                lastWrittenPtsUs = adjustedPts
            }
            extractor.advance()
        }
    }

    private fun uniqueFile(dir: File, baseName: String, ext: String): File {
        var candidate = File(dir, "$baseName.$ext")
        var idx = 2
        while (candidate.exists()) {
            candidate = File(dir, "${baseName}_$idx.$ext")
            idx++
        }
        return candidate
    }

    private fun formatSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f ГБ", bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> String.format(Locale.US, "%.0f КБ", bytes / 1024.0)
            else -> "$bytes Б"
        }
    }
}
