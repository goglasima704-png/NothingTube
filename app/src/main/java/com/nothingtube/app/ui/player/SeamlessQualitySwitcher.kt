package com.nothingtube.app.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.VideoQualityOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

internal object SeamlessQualityCache {
    private fun maxUrlBytes(): Long = if (AppSettings.liteModeEnabled.value) 18L * 1024L * 1024L else 36L * 1024L * 1024L

    internal class UrlByteEntry {
        @Volatile var totalLength: Long = -1L
        @Volatile var headers: Map<String, List<String>> = emptyMap()
        private val segments = TreeMap<Long, ByteArray>()
        private var cachedBytes: Long = 0L

        @Synchronized
        fun put(offset: Long, data: ByteArray, srcOffset: Int, count: Int) {
            if (count <= 0 || cachedBytes + count > maxUrlBytes()) return
            val end = offset + count
            var effStart = offset
            val prev = segments.floorEntry(effStart)
            if (prev != null) {
                val prevEnd = prev.key + prev.value.size
                if (prevEnd >= end) return
                if (prevEnd > effStart) effStart = prevEnd
            }
            var effEnd = end
            val next = segments.ceilingEntry(effStart)
            if (next != null && next.key < effEnd) {
                effEnd = next.key
            }
            val sliceLen = (effEnd - effStart).toInt()
            if (sliceLen <= 0) return
            val copy = ByteArray(sliceLen)
            System.arraycopy(data, srcOffset + (effStart - offset).toInt(), copy, 0, sliceLen)
            segments[effStart] = copy
            cachedBytes += sliceLen
        }

        @Synchronized
        fun hasByteAt(pos: Long): Boolean {
            val e = segments.floorEntry(pos) ?: return false
            return pos < e.key + e.value.size
        }

        @Synchronized
        fun read(pos: Long, dest: ByteArray, destOffset: Int, maxLen: Int): Int {
            val e = segments.floorEntry(pos) ?: return 0
            val offInChunk = (pos - e.key).toInt()
            if (offInChunk < 0 || offInChunk >= e.value.size) return 0
            val avail = e.value.size - offInChunk
            val toCopy = minOf(maxLen, avail)
            if (toCopy <= 0) return 0
            System.arraycopy(e.value, offInChunk, dest, destOffset, toCopy)
            return toCopy
        }
    }

    private val map = ConcurrentHashMap<String, UrlByteEntry>()

    fun getEntry(url: String): UrlByteEntry? = map[url]

    fun getOrCreate(url: String): UrlByteEntry {
        if (map.size > 6 && !map.containsKey(url)) {
            map.clear()
        }
        return map.getOrPut(url) { UrlByteEntry() }
    }

    fun setMeta(url: String, totalLen: Long, headers: Map<String, List<String>>) {
        val e = getOrCreate(url)
        if (totalLen > 0L) e.totalLength = totalLen
        if (headers.isNotEmpty()) e.headers = headers
    }

    fun putBytes(url: String, offset: Long, data: ByteArray, srcOffset: Int, count: Int) {
        getOrCreate(url).put(offset, data, srcOffset, count)
    }

    fun clearForOtherUrls(keepVideoUrl: String?, keepAudioUrl: String?) {
        val it = map.keys.iterator()
        while (it.hasNext()) {
            val k = it.next()
            if (k != keepVideoUrl && k != keepAudioUrl) it.remove()
        }
    }

    fun clear() {
        map.clear()
    }
}

private fun extractUrlClen(url: String): Long {
    val idx = url.indexOf("clen=")
    if (idx < 0) return -1L
    val start = idx + 5
    var end = start
    while (end < url.length && url[end].isDigit()) end++
    if (end <= start) return -1L
    return url.substring(start, end).toLongOrNull() ?: -1L
}

@OptIn(UnstableApi::class)
internal class CachedMediaDataSource(
    private val upstream: DataSource,
    private val recordToCache: Boolean
) : DataSource {
    private var activeUri: Uri? = null
    private var rawUrl: String = ""
    private var currentPos: Long = 0L
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var upstreamOpen: Boolean = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        closeUpstream()
        val uri = dataSpec.uri
        activeUri = uri
        rawUrl = uri.toString()
        currentPos = dataSpec.position.coerceAtLeast(0L)

        val entry = SeamlessQualityCache.getEntry(rawUrl)
        val knownTotal = when {
            entry != null && entry.totalLength > 0L -> entry.totalLength
            else -> extractUrlClen(rawUrl)
        }
        if (!recordToCache && entry != null && knownTotal > 0L && entry.hasByteAt(currentPos)) {
            if (entry.totalLength <= 0L) entry.totalLength = knownTotal
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                minOf(dataSpec.length, (knownTotal - currentPos).coerceAtLeast(0L))
            } else {
                (knownTotal - currentPos).coerceAtLeast(0L)
            }
            return bytesRemaining
        }

        val res = upstream.open(dataSpec)
        upstreamOpen = true
        bytesRemaining = res
        if (recordToCache) {
            val totalLen = when {
                res > 0L && dataSpec.length == C.LENGTH_UNSET.toLong() -> currentPos + res
                else -> extractUrlClen(rawUrl)
            }
            if (totalLen > 0L) {
                SeamlessQualityCache.setMeta(rawUrl, totalLen, upstream.responseHeaders)
            }
        }
        return res
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val toRead = if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            minOf(length.toLong(), bytesRemaining).toInt()
        } else {
            length
        }
        if (toRead <= 0) return C.RESULT_END_OF_INPUT

        if (!upstreamOpen) {
            val cachedRead = SeamlessQualityCache.getEntry(rawUrl)?.read(currentPos, buffer, offset, toRead) ?: 0
            if (cachedRead > 0) {
                currentPos += cachedRead
                if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= cachedRead
                return cachedRead
            }
            val uri = activeUri ?: return C.RESULT_END_OF_INPUT
            val b = DataSpec.Builder().setUri(uri).setPosition(currentPos)
            if (bytesRemaining != C.LENGTH_UNSET.toLong()) b.setLength(bytesRemaining)
            upstream.open(b.build())
            upstreamOpen = true
        }

        val n = upstream.read(buffer, offset, toRead)
        if (n > 0) {
            if (recordToCache) {
                SeamlessQualityCache.putBytes(rawUrl, currentPos, buffer, offset, n)
            }
            currentPos += n
            if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= n
        }
        return n
    }

    override fun getUri(): Uri? = activeUri ?: upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> {
        return if (upstreamOpen) upstream.responseHeaders else (SeamlessQualityCache.getEntry(rawUrl)?.headers ?: emptyMap())
    }

    override fun close() {
        closeUpstream()
        activeUri = null
    }

    private fun closeUpstream() {
        if (upstreamOpen) {
            upstreamOpen = false
            try { upstream.close() } catch (_: Throwable) {}
        }
    }
}

@OptIn(UnstableApi::class)
internal fun captureSwapFreezeFrameSync(playerView: PlayerView?): ImageBitmap? {
    val view = playerView?.videoSurfaceView ?: return null
    if (view !is TextureView || !view.isAvailable) return null
    val vw = view.width
    val vh = view.height
    if (vw < 16 || vh < 16) return null
    val targetW = minOf(vw, 720)
    val targetH = ((vh.toFloat() / vw.toFloat()) * targetW).toInt().coerceAtLeast(16)
    return try {
        view.getBitmap(targetW, targetH)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@OptIn(UnstableApi::class)
internal suspend fun captureSwapFreezeFrame(playerView: PlayerView?): ImageBitmap? = withContext(Dispatchers.Main) {
    val view = playerView?.videoSurfaceView ?: return@withContext null
    val vw = view.width
    val vh = view.height
    if (vw < 16 || vh < 16) return@withContext null
    val targetW = minOf(vw, 720)
    val targetH = ((vh.toFloat() / vw.toFloat()) * targetW).toInt().coerceAtLeast(16)
    when {
        view is TextureView -> {
            if (!view.isAvailable) return@withContext null
            try {
                view.getBitmap(targetW, targetH)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
        view is SurfaceView && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
            withTimeoutOrNull(200L) {
                suspendCancellableCoroutine<ImageBitmap?> { cont ->
                    try {
                        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        PixelCopy.request(
                            view,
                            bmp,
                            { res ->
                                if (cont.isActive) {
                                    if (res == PixelCopy.SUCCESS) {
                                        cont.resume(bmp.asImageBitmap())
                                    } else {
                                        try { bmp.recycle() } catch (_: Throwable) {}
                                        cont.resume(null)
                                    }
                                } else {
                                    try { bmp.recycle() } catch (_: Throwable) {}
                                }
                            },
                            Handler(Looper.getMainLooper())
                        )
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
        else -> null
    }
}

@OptIn(UnstableApi::class)
internal suspend fun preloadQualityForSeamlessSwap(
    context: Context,
    quality: VideoQualityOption,
    getCurrentPosMs: () -> Long,
    createUpstream: (String) -> DataSource,
    timeoutMs: Long = 9_000L
): Boolean = withContext(Dispatchers.Main) {
    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(8_000, 18_000, 1_500, 2_000)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()
    val staging = ExoPlayer.Builder(context.applicationContext)
        .setLoadControl(loadControl)
        .build()
        .apply {
            volume = 0f
            playWhenReady = false
            setSeekParameters(SeekParameters.PREVIOUS_SYNC)
        }
    try {
        val ready = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val listener = object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY && cont.isActive) {
                            cont.resume(true)
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        if (cont.isActive) cont.resume(false)
                    }
                }
                staging.addListener(listener)
                cont.invokeOnCancellation {
                    try { staging.removeListener(listener) } catch (_: Throwable) {}
                }
                val recFactory = DataSource.Factory {
                    CachedMediaDataSource(createUpstream(quality.userAgent), recordToCache = true)
                }
                val sources = ArrayList<MediaSource>()
                sources.add(
                    ProgressiveMediaSource.Factory(recFactory)
                        .createMediaSource(MediaItem.fromUri(quality.videoUrl))
                )
                if (quality.isVideoOnly && !quality.audioUrl.isNullOrBlank()) {
                    sources.add(
                        ProgressiveMediaSource.Factory(recFactory)
                            .createMediaSource(MediaItem.fromUri(quality.audioUrl))
                    )
                }
                val finalSource = if (sources.size == 1) sources[0] else MergingMediaSource(*sources.toTypedArray())
                val startPosMs = (getCurrentPosMs() - 1_500L).coerceAtLeast(0L)
                if (startPosMs > 500L) {
                    staging.setMediaSource(finalSource, startPosMs)
                } else {
                    staging.setMediaSource(finalSource)
                }
                staging.prepare()
            }
        } ?: false
        if (ready) {
            val extraDeadline = System.currentTimeMillis() + 4_500L
            while (System.currentTimeMillis() < extraDeadline) {
                val livePos = getCurrentPosMs().coerceAtLeast(0L)
                if (staging.bufferedPosition >= livePos + 6_500L) break
                delay(80L)
            }
        }
        ready
    } finally {
        try {
            staging.stop()
            staging.release()
        } catch (_: Throwable) {
        }
    }
}

internal fun pickAutoTargetQuality(
    qualities: List<VideoQualityOption>,
    bitrateBps: Long,
    isWifi: Boolean,
    currentQuality: VideoQualityOption?,
    recentStalls: Int
): VideoQualityOption? {
    val vids = qualities.filter { it.height >= 144 && !it.isHls }.sortedByDescending { it.height }
        .ifEmpty { qualities.filter { it.height >= 144 }.sortedByDescending { it.height } }
    if (vids.size <= 1) return vids.firstOrNull()
    if (recentStalls >= 3 && currentQuality != null) {
        val curIdx = vids.indexOfFirst { it.height == currentQuality.height }
        if (curIdx >= 0 && curIdx + 1 < vids.size) return vids[curIdx + 1]
        return vids.last()
    }
    if (bitrateBps <= 0L) return currentQuality ?: vids.firstOrNull { it.height <= if (isWifi) 1080 else 720 } ?: vids.last()
    val maxH = when {
        isWifi && bitrateBps >= 26_000_000L -> 2160
        isWifi && bitrateBps >= 14_000_000L -> 1440
        bitrateBps >= 7_000_000L -> 1080
        bitrateBps >= 3_200_000L -> 720
        bitrateBps >= 1_500_000L -> 480
        bitrateBps >= 700_000L -> 360
        else -> 240
    }
    val cappedMaxH = if (isWifi) maxH else minOf(maxH, 1080)
    val candidate = vids.firstOrNull { it.height <= cappedMaxH } ?: vids.last()
    if (currentQuality != null && candidate.height < currentQuality.height && recentStalls < 2) {
        return currentQuality
    }
    return candidate
}
