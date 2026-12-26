package com.nothingtube.app.data

import android.net.Uri
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object FastStartByteCache {
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024
    private const val ENTRY_TTL_MS = 25 * 60_000L
    private const val MAX_CONCURRENT_PRELOADS = 3

    data class CachedPrefix(
        val bytes: ByteArray,
        val totalLength: Long,
        val savedAtMs: Long
    )

    private val cache = object : LruCache<String, CachedPrefix>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: CachedPrefix): Int {
            return value.bytes.size.coerceAtLeast(1)
        }
    }

    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val activePreloads = AtomicInteger(0)

    private fun normalizeKey(url: String): String {
        val idx = url.indexOf("&range=")
        return if (idx > 0) url.substring(0, idx) else url
    }

    fun put(url: String, bytes: ByteArray, totalLength: Long = -1L) {
        if (url.isBlank() || bytes.size < 16_384 || bytes.size > 1_048_576) return
        val key = normalizeKey(url)
        val resolvedTotal = if (totalLength > 0L) totalLength else extractClen(key)
        synchronized(cache) {
            val prev = cache.get(key)
            if (prev != null && prev.bytes.size >= bytes.size && (System.currentTimeMillis() - prev.savedAtMs) < ENTRY_TTL_MS) {
                return
            }
            cache.put(key, CachedPrefix(bytes, resolvedTotal, System.currentTimeMillis()))
        }
    }

    fun get(url: String): CachedPrefix? {
        if (url.isBlank()) return null
        val key = normalizeKey(url)
        val entry = synchronized(cache) { cache.get(key) } ?: return null
        if (System.currentTimeMillis() - entry.savedAtMs > ENTRY_TTL_MS) {
            synchronized(cache) { cache.remove(key) }
            return null
        }
        return entry
    }

    fun hasAtLeast(url: String, minBytes: Int): Boolean {
        val entry = get(url) ?: return false
        return entry.bytes.size >= minBytes
    }

    fun clear() {
        synchronized(cache) { cache.evictAll() }
    }

    fun extractClen(url: String): Long {
        val idx = url.indexOf("clen=")
        if (idx < 0) return -1L
        val start = idx + 5
        var end = start
        while (end < url.length && url[end].isDigit()) end++
        if (end <= start) return -1L
        return url.substring(start, end).toLongOrNull() ?: -1L
    }

    private fun parseTotalFromContentRange(header: String?): Long {
        if (header.isNullOrBlank()) return -1L
        val slash = header.lastIndexOf('/')
        if (slash < 0 || slash + 1 >= header.length) return -1L
        return header.substring(slash + 1).trim().toLongOrNull() ?: -1L
    }

    fun preloadPrefix(
        url: String,
        userAgent: String,
        targetBytes: Int,
        force: Boolean = false
    ): Boolean {
        if (url.isBlank() || targetBytes < 16_384) return false
        if (url.contains("m3u8", ignoreCase = true) || url.contains("/hls", ignoreCase = true)) return false
        val key = normalizeKey(url)
        if (hasAtLeast(key, targetBytes - 4_096)) return true
        if (!force && activePreloads.get() >= MAX_CONCURRENT_PRELOADS) return false
        if (!inFlight.add(key)) return false
        activePreloads.incrementAndGet()
        try {
            val isGoogleVideo = key.contains("googlevideo.com", ignoreCase = true)
            val clen = extractClen(key)
            val clampedTarget = if (clen > 0L) minOf(targetBytes.toLong(), clen).toInt() else targetBytes
            if (clampedTarget < 16_384) return false
            val reqUrl = if (isGoogleVideo && !key.contains("range=", ignoreCase = true)) {
                val sep = if (key.contains("?")) "&" else "?"
                "${key}${sep}range=0-${clampedTarget - 1}"
            } else {
                key
            }
            val rb = Request.Builder()
                .url(reqUrl)
                .header("User-Agent", userAgent)
                .header("Accept", "*/*")
                .get()
            if (!isGoogleVideo) {
                rb.header("Range", "bytes=0-${clampedTarget - 1}")
            }
            NetworkClient.streamingHttpClient.newCall(rb.build()).execute().use { resp ->
                if (resp.code != 200 && resp.code != 206) return false
                val body = resp.body ?: return false
                val totalLen = clen.takeIf { it > 0L } ?: parseTotalFromContentRange(resp.header("Content-Range"))
                val out = ByteArrayOutputStream(clampedTarget)
                val buf = ByteArray(16_384)
                val ins = body.byteStream()
                while (out.size() < clampedTarget) {
                    val toRead = minOf(buf.size, clampedTarget - out.size())
                    val n = ins.read(buf, 0, toRead)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                }
                val bytes = out.toByteArray()
                if (bytes.size >= 16_384) {
                    put(key, bytes, totalLen)
                    return true
                }
                return false
            }
        } catch (_: Throwable) {
            return false
        } finally {
            inFlight.remove(key)
            activePreloads.decrementAndGet()
        }
    }

    @OptIn(UnstableApi::class)
    fun wrapDataSource(upstream: DataSource): DataSource = FastStartDataSource(upstream)

    @OptIn(UnstableApi::class)
    private class FastStartDataSource(
        private val upstream: DataSource
    ) : DataSource {
        private var activeSpec: DataSpec? = null
        private var cached: CachedPrefix? = null
        private var currentPos: Long = 0L
        private var endPos: Long = C.LENGTH_UNSET.toLong()
        private var upstreamOpen: Boolean = false

        override fun addTransferListener(transferListener: TransferListener) {
            upstream.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            closeInternal()
            activeSpec = dataSpec
            val rawUrl = dataSpec.uri.toString()
            val entry = get(rawUrl)
            val start = dataSpec.position.coerceAtLeast(0L)
            if (entry == null || start >= entry.bytes.size.toLong()) {
                val res = upstream.open(dataSpec)
                upstreamOpen = true
                return res
            }
            val totalLen = entry.totalLength.takeIf { it > 0L } ?: extractClen(rawUrl)
            if (totalLen <= 0L) {
                if (dataSpec.length != C.LENGTH_UNSET.toLong() && start + dataSpec.length <= entry.bytes.size.toLong()) {
                    cached = entry
                    currentPos = start
                    endPos = start + dataSpec.length
                    return dataSpec.length
                }
                val res = upstream.open(dataSpec)
                upstreamOpen = true
                return res
            }
            if (start >= totalLen) {
                cached = entry
                currentPos = totalLen
                endPos = totalLen
                return 0L
            }
            val targetEnd = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                minOf(start + dataSpec.length, totalLen)
            } else {
                totalLen
            }
            cached = entry
            currentPos = start
            endPos = targetEnd
            return targetEnd - start
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            val entry = cached ?: return upstream.read(buffer, offset, length)
            if (endPos != C.LENGTH_UNSET.toLong() && currentPos >= endPos) {
                return C.RESULT_END_OF_INPUT
            }
            val cachedLimit = entry.bytes.size.toLong()
            if (currentPos < cachedLimit) {
                val maxFromCache = if (endPos != C.LENGTH_UNSET.toLong()) {
                    minOf(cachedLimit, endPos) - currentPos
                } else {
                    cachedLimit - currentPos
                }
                val toCopy = minOf(length.toLong(), maxFromCache).toInt()
                if (toCopy > 0) {
                    System.arraycopy(entry.bytes, currentPos.toInt(), buffer, offset, toCopy)
                    currentPos += toCopy
                    return toCopy
                }
            }
            if (!upstreamOpen) {
                val orig = activeSpec ?: return C.RESULT_END_OF_INPUT
                val remLen = if (endPos != C.LENGTH_UNSET.toLong()) {
                    (endPos - currentPos).coerceAtLeast(0L)
                } else {
                    C.LENGTH_UNSET.toLong()
                }
                if (remLen == 0L) return C.RESULT_END_OF_INPUT
                val nextSpec = orig.buildUpon()
                    .setPosition(currentPos)
                    .setLength(remLen)
                    .build()
                upstream.open(nextSpec)
                upstreamOpen = true
            }
            val n = upstream.read(buffer, offset, length)
            if (n > 0) currentPos += n
            return n
        }

        override fun getUri(): Uri? = if (upstreamOpen) upstream.uri else activeSpec?.uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            if (upstreamOpen) upstream.responseHeaders else emptyMap()

        override fun close() {
            closeInternal()
            activeSpec = null
        }

        private fun closeInternal() {
            cached = null
            currentPos = 0L
            endPos = C.LENGTH_UNSET.toLong()
            if (upstreamOpen) {
                upstreamOpen = false
                try { upstream.close() } catch (_: Throwable) {}
            }
        }
    }
}
