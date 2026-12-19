package com.nothingtube.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ActiveDownloadTask(
    val id: String,
    val title: String,
    val quality: String,
    val progress: Int,
    val status: String,
    val etaText: String = "",
    val isError: Boolean = false
)

data class SavedVideoFile(
    val path: String,
    val name: String,
    val sizeText: String,
    val dateText: String,
    val lastModified: Long
)

object VideoDownloadManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US)
    private const val CHUNK_BYTES = 8L * 1024L * 1024L
    private const val SAFARI_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.2 Safari/605.1.15"

    private val downloadClient: OkHttpClient by lazy {
        NetworkClient.okHttpClient.newBuilder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .retryOnConnectionFailure(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    private val _tasks = MutableStateFlow<List<ActiveDownloadTask>>(emptyList())
    val tasks: StateFlow<List<ActiveDownloadTask>> = _tasks.asStateFlow()

    private val _savedFiles = MutableStateFlow<List<SavedVideoFile>>(emptyList())
    val savedFiles: StateFlow<List<SavedVideoFile>> = _savedFiles.asStateFlow()

    private fun getVaultDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        val dir = File(base, "NothingTube")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun refreshSavedFiles(context: Context) {
        scope.launch {
            val dir = getVaultDir(context)
            val files = dir.listFiles()
                ?.filter {
                    it.isFile && !it.name.startsWith("tmp_") &&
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
        videoId: String? = null
    ) {
        val appCtx = context.applicationContext
        val taskId = "${System.currentTimeMillis()}_${quality.label}"
        val cleanTitle = title.replace(Regex("[^\\p{L}\\p{N}\\s._-]"), "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(48)
            .ifBlank { "NothingTube_Video" }
        val startedAtMs = System.currentTimeMillis()

        updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 0, "ПОДГОТОВКА..."))
        DownloadForegroundService.start(appCtx)

        scope.launch {
            val dir = getVaultDir(appCtx)
            val isAudioOnly = quality.height <= 1 || quality.label.equals("АУДИО", ignoreCase = true)
            val outFile = uniqueFile(dir, "${cleanTitle}_${quality.label}", if (isAudioOnly) "m4a" else "mp4")
            val tmpVideo = File(dir, "tmp_v_${System.currentTimeMillis()}.mp4")
            val tmpAudio = File(dir, "tmp_a_${System.currentTimeMillis()}.m4a")
            val tmpTs = File(dir, "tmp_hls_${System.currentTimeMillis()}.ts")

            try {
                // Получаем сегменты SponsorBlock, чтобы вырезать спонсорскую рекламу из скачанного файла
                val cutRangesUs = if (!videoId.isNullOrBlank()) {
                    val segs = SponsorBlockApi.fetchSegments(videoId)
                    mergeCutRangesUs(segs)
                } else {
                    emptyList()
                }
                val hasCuts = cutRangesUs.isNotEmpty()

                suspend fun executeQuality(activeQ: VideoQualityOption, activeUa: String) {
                    when {
                        activeQ.isHls -> {
                            downloadHlsStream(
                                masterUrl = activeQ.videoUrl,
                                presetAudioUrl = activeQ.audioUrl,
                                userAgent = activeUa,
                                tmpTs = tmpTs,
                                outMp4 = outFile,
                                fallbackDir = dir,
                                cleanTitle = cleanTitle,
                                qualityLabel = activeQ.label,
                                taskId = taskId,
                                startedAtMs = startedAtMs,
                                cutRangesUs = cutRangesUs
                            )
                        }
                        !activeQ.isVideoOnly || activeQ.audioUrl.isNullOrBlank() -> {
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, 1, "ЗАГРУЗКА..."))
                            downloadStreamSmart(activeQ.videoUrl, activeUa, tmpVideo) { pct ->
                                val mapped = if (hasCuts) (pct * 0.90f).toInt().coerceIn(1, 90) else pct
                                val eta = estimateEta(startedAtMs, mapped)
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, mapped, "ЗАГРУЗКА $pct%", eta))
                            }
                            if (hasCuts && !isAudioOnly) {
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, 93, "ВЫРЕЗКА СПОНСОРА..."))
                                try {
                                    muxSingleToMp4(tmpVideo, outFile, cutRangesUs)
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
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, 1, "ВИДЕО 0%"))
                            downloadStreamSmart(activeQ.videoUrl, activeUa, tmpVideo) { pct ->
                                val mapped = (pct * 0.72f).toInt().coerceIn(1, 72)
                                val eta = estimateEta(startedAtMs, mapped)
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, mapped, "ВИДЕО $pct%", eta))
                            }
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, 74, "АУДИО 0%", estimateEta(startedAtMs, 74)))
                            downloadStreamSmart(activeQ.audioUrl, activeUa, tmpAudio) { pct ->
                                val mapped = 72 + (pct * 0.18f).toInt().coerceIn(0, 18)
                                val eta = estimateEta(startedAtMs, mapped)
                                updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, mapped, "АУДИО $pct%", eta))
                            }
                            val muxStatus = if (hasCuts) "СКЛЕЙКА И ВЫРЕЗКА СПОНСОРА..." else "СКЛЕЙКА MP4..."
                            updateTask(ActiveDownloadTask(taskId, cleanTitle, activeQ.label, 92, muxStatus))
                            try {
                                muxMp4(tmpVideo, tmpAudio, outFile, cutRangesUs)
                            } catch (_: Throwable) {
                                outFile.delete()
                                muxMp4(tmpVideo, tmpAudio, outFile, emptyList())
                            }
                        }
                    }
                }

                try {
                    executeQuality(quality, userAgent)
                } catch (firstErr: Throwable) {
                    val low = (firstErr.message ?: "").lowercase(Locale.US)
                    val canRetryProxy = low.contains("403") ||
                        low.contains("stream was reset") ||
                        low.contains("internal_error") ||
                        low.contains("unexpected end of stream") ||
                        low.contains("cancel")
                    if (canRetryProxy && !videoId.isNullOrBlank()) {
                        tmpVideo.delete()
                        tmpAudio.delete()
                        tmpTs.delete()
                        outFile.delete()
                        updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 2, "ПОВТОР ЧЕРЕЗ ПРОКСИ..."))
                        NetworkClient.log("Сбой потока (${firstErr.message}) — пробую прокси Invidious")
                        val proxyOpt = InvidiousFallback.fetchProxyQuality(videoId, quality.height)
                            ?: throw firstErr
                        executeQuality(proxyOpt, proxyOpt.userAgent)
                    } else {
                        throw firstErr
                    }
                }

                val doneStatus = if (hasCuts && !isAudioOnly) "ГОТОВО • БЕЗ СПОНСОРОВ" else "ГОТОВО"
                updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 100, doneStatus))
                NetworkClient.log("Скачано: $cleanTitle [${quality.label}] ($doneStatus)")
                refreshSavedFiles(appCtx)
            } catch (t: Throwable) {
                outFile.delete()
                val msg = t.message ?: t.javaClass.simpleName
                NetworkClient.log("Ошибка загрузки: $msg")
                updateTask(ActiveDownloadTask(taskId, cleanTitle, quality.label, 0, "ОШИБКА: $msg", isError = true))
            } finally {
                tmpVideo.delete()
                tmpAudio.delete()
                tmpTs.delete()
            }
        }
    }

    fun clearFinishedTasks() {
        _tasks.value = _tasks.value.filter { it.progress < 100 && !it.isError }
    }

    private fun updateTask(task: ActiveDownloadTask) {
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
            remainingSec < 60L -> "осталось ~${remainingSec} сек"
            remainingSec < 3600L -> {
                val m = remainingSec / 60L
                val s = remainingSec % 60L
                if (s > 0L) "осталось ~${m} мин ${s} сек" else "осталось ~${m} мин"
            }
            else -> "осталось ~${remainingSec / 3600L} ч"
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
        val b = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "*/*")
            .get()
        if (!rangeHeader.isNullOrBlank()) {
            b.header("Range", rangeHeader)
        }
        return b.build()
    }

    private fun fetchText(url: String, userAgent: String): String {
        downloadClient.newCall(buildMediaRequest(url, userAgent)).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            return resp.body?.string() ?: throw IllegalStateException("Пустой плейлист")
        }
    }

    private fun downloadStreamSmart(
        url: String,
        userAgent: String,
        dest: File,
        onProgress: (Int) -> Unit
    ) {
        try {
            doDownloadChunked(url, userAgent, dest, onProgress)
        } catch (firstErr: Throwable) {
            val low = (firstErr.message ?: "").lowercase(Locale.US)
            if (low.contains("403") || low.contains("reset") || low.contains("internal_error") || low.contains("unexpected end")) {
                dest.delete()
                NetworkClient.log("Повтор загрузки прямым HTTP/1.1 GET")
                doDownloadDirectGet(url, userAgent, dest, onProgress)
            } else {
                throw firstErr
            }
        }
    }

    private fun doDownloadDirectGet(
        url: String,
        userAgent: String,
        dest: File,
        onProgress: (Int) -> Unit
    ) {
        val buf = ByteArray(64 * 1024)
        var downloaded = 0L
        var lastReported = -1
        downloadClient.newCall(buildMediaRequest(url, userAgent)).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("Пустой поток")
            val total = body.contentLength()
            body.byteStream().use { input ->
                FileOutputStream(dest).use { output ->
                    while (true) {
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
        if (dest.length() == 0L) throw IllegalStateException("Загружен пустой файл")
    }

    private fun doDownloadChunked(
        url: String,
        userAgent: String,
        dest: File,
        onProgress: (Int) -> Unit
    ) {
        val buf = ByteArray(64 * 1024)
        var downloaded = 0L
        var totalLength = -1L
        var lastReported = -1

        FileOutputStream(dest).use { output ->
            while (true) {
                val endByte = if (totalLength > 0L) {
                    minOf(downloaded + CHUNK_BYTES - 1L, totalLength - 1L)
                } else {
                    downloaded + CHUNK_BYTES - 1L
                }
                val range = "bytes=$downloaded-$endByte"
                val req = buildMediaRequest(url, userAgent, rangeHeader = range)
                var chunkRead = 0L
                var fullResponse = false

                downloadClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    val body = resp.body ?: throw IllegalStateException("Пустой поток")
                    if (resp.code == 206) {
                        val cr = resp.header("Content-Range") ?: ""
                        val slash = cr.lastIndexOf('/')
                        if (slash > 0) {
                            val parsedTotal = cr.substring(slash + 1).trim().toLongOrNull()
                            if (parsedTotal != null && parsedTotal > 0L) totalLength = parsedTotal
                        }
                    } else {
                        fullResponse = true
                        val cl = body.contentLength()
                        if (cl > 0L) totalLength = cl
                    }

                    body.byteStream().use { input ->
                        while (true) {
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

                if (fullResponse || chunkRead <= 0L) break
                if (totalLength > 0L && downloaded >= totalLength) break
            }
        }
        if (dest.length() == 0L) throw IllegalStateException("Загружен пустой файл")
    }

    private fun downloadHlsStream(
        masterUrl: String,
        presetAudioUrl: String?,
        userAgent: String,
        tmpTs: File,
        outMp4: File,
        fallbackDir: File,
        cleanTitle: String,
        qualityLabel: String,
        taskId: String,
        startedAtMs: Long,
        cutRangesUs: List<Pair<Long, Long>>
    ) {
        updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, 2, "ЧТЕНИЕ HLS..."))
        val masterText = fetchText(masterUrl, userAgent)
        val lines = masterText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var mediaPlaylistUrl = masterUrl
        var bestHeight = -1
        var bestAudioUrl: String? = presetAudioUrl
        var bestAudioScore = if (presetAudioUrl != null) 100 else -1

        for (line in lines) {
            if (line.startsWith("#EXT-X-MEDIA:") && line.contains("TYPE=AUDIO", ignoreCase = true)) {
                val uriMatch = Regex("URI=\"([^\"]+)\"").find(line)
                val raw = uriMatch?.groupValues?.get(1)
                if (!raw.isNullOrBlank()) {
                    val low = line.lowercase(Locale.US)
                    var score = 0
                    if (low.contains("language=\"ru") || low.contains("рус") || low.contains("russian")) score += 1000
                    if (low.contains("default=yes")) score += 50
                    if (score > bestAudioScore) {
                        bestAudioScore = score
                        bestAudioUrl = resolveRelative(masterUrl, raw)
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

        val mediaText = if (mediaPlaylistUrl == masterUrl) masterText else fetchText(mediaPlaylistUrl, userAgent)
        val segUrls = mediaText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { resolveRelative(mediaPlaylistUrl, it) }

        if (segUrls.isEmpty()) throw IllegalStateException("Сегменты HLS не найдены")

        val tmpAudioTs = File(fallbackDir, "tmp_hls_a_${System.currentTimeMillis()}.ts")
        try {
            downloadSegments(segUrls, userAgent, tmpTs) { done, total ->
                val pct = if (bestAudioUrl != null) {
                    5 + ((done * 65L) / total).toInt()
                } else {
                    5 + ((done * 85L) / total).toInt()
                }.coerceIn(5, 90)
                updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, pct, "ВИДЕО $done/$total", estimateEta(startedAtMs, pct)))
            }

            if (!bestAudioUrl.isNullOrBlank()) {
                val audioText = fetchText(bestAudioUrl, userAgent)
                val audioSegs = audioText.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .map { resolveRelative(bestAudioUrl, it) }
                if (audioSegs.isNotEmpty()) {
                    downloadSegments(audioSegs, userAgent, tmpAudioTs) { done, total ->
                        val pct = (70 + ((done * 20L) / total).toInt()).coerceIn(70, 90)
                        updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, pct, "АУДИО $done/$total", estimateEta(startedAtMs, pct)))
                    }
                }
            }

            val muxMsg = if (cutRangesUs.isNotEmpty()) "СБОРКА И ВЫРЕЗКА СПОНСОРА..." else "СБОРКА MP4..."
            updateTask(ActiveDownloadTask(taskId, cleanTitle, qualityLabel, 93, muxMsg))
            try {
                if (tmpAudioTs.exists() && tmpAudioTs.length() > 0L) {
                    muxMp4(tmpTs, tmpAudioTs, outMp4, cutRangesUs)
                } else {
                    muxSingleToMp4(tmpTs, outMp4, cutRangesUs)
                }
            } catch (_: Throwable) {
                outMp4.delete()
                try {
                    if (tmpAudioTs.exists() && tmpAudioTs.length() > 0L) {
                        muxMp4(tmpTs, tmpAudioTs, outMp4, emptyList())
                    } else {
                        muxSingleToMp4(tmpTs, outMp4, emptyList())
                    }
                } catch (_: Throwable) {
                    outMp4.delete()
                    val tsOut = uniqueFile(fallbackDir, "${cleanTitle}_${qualityLabel}", "ts")
                    tmpTs.copyTo(tsOut, overwrite = true)
                }
            }
        } finally {
            tmpAudioTs.delete()
        }
    }

    private fun downloadSegments(
        urls: List<String>,
        userAgent: String,
        dest: File,
        onSeg: (Int, Int) -> Unit
    ) {
        val buf = ByteArray(64 * 1024)
        FileOutputStream(dest).use { out ->
            urls.forEachIndexed { index, segUrl ->
                var ok = false
                val attempts = listOf(userAgent, SAFARI_UA)
                var lastCode = 0
                for (ua in attempts) {
                    downloadClient.newCall(buildMediaRequest(segUrl, ua)).execute().use { resp ->
                        lastCode = resp.code
                        if (resp.isSuccessful) {
                            val inp = resp.body?.byteStream() ?: throw IllegalStateException("Пустой сегмент")
                            while (true) {
                                val n = inp.read(buf)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                            }
                            ok = true
                        }
                    }
                    if (ok) break
                }
                if (!ok) throw IllegalStateException("HLS HTTP $lastCode")
                val done = index + 1
                if (done == urls.size || done % 3 == 0 || done == 1) {
                    onSeg(done, urls.size)
                }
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
            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()
            extractor.selectTrack(vTrack)
            val actualCuts = copyVideoSamplesWithCuts(extractor, muxer, outV, buffer, info, cutRangesUs)
            if (outA >= 0) {
                extractor.unselectTrack(vTrack)
                extractor.selectTrack(aTrack)
                extractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                copyAudioSamplesWithCuts(extractor, muxer, outA, buffer, info, actualCuts)
            }
        } finally {
            try { if (started) muxer?.stop() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }
    }

    private fun muxMp4(
        videoFile: File,
        audioFile: File,
        outFile: File,
        cutRangesUs: List<Pair<Long, Long>> = emptyList()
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

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outVideoTrack = muxer.addTrack(vFormat)
            var outAudioTrack = -1
            if (aTrack >= 0) {
                audioExtractor.selectTrack(aTrack)
                val aFormat = audioExtractor.getTrackFormat(aTrack)
                outAudioTrack = muxer.addTrack(aFormat)
            }

            muxer.start()
            started = true

            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()

            val actualCuts = copyVideoSamplesWithCuts(videoExtractor, muxer, outVideoTrack, buffer, info, cutRangesUs)
            if (outAudioTrack >= 0) {
                copyAudioSamplesWithCuts(audioExtractor, muxer, outAudioTrack, buffer, info, actualCuts)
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

    // Вырезает спонсорские интервалы по ключевым кадрам и возвращает точные границы вырезки для синхронизации аудио
    private fun copyVideoSamplesWithCuts(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        trackIndex: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        requestedCuts: List<Pair<Long, Long>>
    ): List<Pair<Long, Long>> {
        val actualCuts = ArrayList<Pair<Long, Long>>()
        var cutIdx = 0
        var inCut = false
        var curCutStartUs = 0L
        var totalCutOffsetUs = 0L
        var lastWrittenPtsUs = -1L

        while (true) {
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val pts = extractor.sampleTime
            if (pts >= 0L) {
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
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        trackIndex: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        actualCuts: List<Pair<Long, Long>>
    ) {
        var cutIdx = 0
        var totalCutOffsetUs = 0L
        var lastWrittenPtsUs = -1L

        while (true) {
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val pts = extractor.sampleTime
            if (pts >= 0L) {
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
