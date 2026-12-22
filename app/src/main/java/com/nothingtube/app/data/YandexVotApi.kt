package com.nothingtube.app.data

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class VotTranslationResult(
    val status: Int,
    val audioUrl: String?,
    val remainingSec: Int,
    val detectedLang: String,
    val message: String?
)

data class VotDubUiState(
    val videoId: String? = null,
    val enabled: Boolean = false,
    val isLoading: Boolean = false,
    val isNativeInline: Boolean = false,
    val isOfficialYtDub: Boolean = false,
    val isHls: Boolean = false,
    val audioUrl: String? = null,
    val audioUserAgent: String = "",
    val selectedTrackId: String = "",
    val availableTracks: List<YouTubeAudioTrackOption> = emptyList(),
    val showTrackSheet: Boolean = false,
    val sourceLabel: String? = null,
    val statusText: String? = null,
    val errorText: String? = null
)

object YandexVotApi {
    private const val YANDEX_HMAC_KEY = "bt8xH3VOlb4mqf0nqAibnDOoiPlXsisf"
    private const val COMPONENT_VERSION = "25.6.0.2259"
    const val YANDEX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 YaBrowser/25.6.0.2259 Safari/537.36"
    private const val BASE_URL = "https://api.browser.yandex.ru"
    private val PROTO_MEDIA = "application/x-protobuf".toMediaType()

    private val votClient by lazy {
        NetworkClient.okHttpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val urlCache = LruCache<String, Pair<String, Long>>(64)
    private const val CACHE_TTL_MS = 25L * 60_000L

    @Volatile private var cachedSessionUuid: String? = null
    @Volatile private var cachedSessionKey: String? = null
    @Volatile private var cachedSessionExpireMs: Long = 0L
    @Volatile private var preferredAuthMode: Int = 0

    fun getCachedAudioUrl(videoId: String): String? {
        val entry = synchronized(urlCache) { urlCache.get(videoId) } ?: return null
        return if (System.currentTimeMillis() - entry.second < CACHE_TTL_MS) entry.first else null
    }

    private fun cacheAudioUrl(videoId: String, url: String) {
        synchronized(urlCache) { urlCache.put(videoId, url to System.currentTimeMillis()) }
    }

    suspend fun requestRussianAudioUrl(
        videoId: String,
        durationSec: Float = 0f,
        sourceLang: String = "en",
        maxPolls: Int = 10,
        onProgress: ((String) -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.length != 11) {
            return@withContext Result.failure(IllegalArgumentException("Некорректный ID видео"))
        }
        getCachedAudioUrl(cleanId)?.let { return@withContext Result.success(it) }

        val safeDur = if (durationSec > 5f) durationSec.toDouble() else 343.0
        val langsToTry = if (sourceLang.isNotBlank()) listOf(sourceLang, "") else listOf("")
        var lastErr = "Перевод временно недоступен"

        for (lang in langsToTry) {
            var first = true
            for (attempt in 0 until maxPolls.coerceAtLeast(1)) {
                val resp = try {
                    sendTranslateRequest(cleanId, safeDur, lang, first)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    lastErr = t.message ?: t.javaClass.simpleName
                    NetworkClient.log("VOT ERR ($cleanId): $lastErr")
                    return@withContext Result.failure(IllegalStateException(lastErr))
                }
                first = false

                val audioUrl = resp.audioUrl
                if ((resp.status == 1 || resp.status == 5) && !audioUrl.isNullOrBlank()) {
                    cacheAudioUrl(cleanId, audioUrl)
                    NetworkClient.log("VOT RU готов ($cleanId)")
                    return@withContext Result.success(audioUrl)
                }
                when (resp.status) {
                    2, 3 -> {
                        val waitSec = resp.remainingSec.let { if (it > 0) it else 8 }
                        val msg = if (resp.remainingSec > 0) "Яндекс переводит (~${resp.remainingSec}с)..." else "Яндекс переводит видео..."
                        onProgress?.invoke(msg)
                        delay(waitSec.coerceIn(4, 15) * 1_000L)
                    }
                    0 -> {
                        lastErr = resp.message?.takeIf { it.isNotBlank() } ?: "Яндекс не смог перевести видео"
                        NetworkClient.log("VOT status=0 ($cleanId, lang=$lang): $lastErr")
                        break
                    }
                    else -> {
                        lastErr = resp.message?.takeIf { it.isNotBlank() } ?: "Статус ${resp.status}"
                        delay(4_000L)
                    }
                }
            }
        }
        Result.failure(IllegalStateException(lastErr))
    }

    private fun buildSecToken(uuid: String, path: String): String {
        val rawToken = "$uuid:$path:$COMPONENT_VERSION"
        val sig = hmacSha256Hex(YANDEX_HMAC_KEY, rawToken.toByteArray(Charsets.UTF_8))
        return "$sig:$rawToken"
    }

    private suspend fun ensureSession(): Pair<String, String>? {
        val now = System.currentTimeMillis()
        val existingUuid = cachedSessionUuid
        val existingKey = cachedSessionKey
        if (!existingUuid.isNullOrBlank() && !existingKey.isNullOrBlank() && now < cachedSessionExpireMs) {
            return existingUuid to existingKey
        }
        val uuid = UUID.randomUUID().toString().replace("-", "").lowercase(Locale.US)
        val body = encodeSessionRequest(uuid, "video-translation")
        val sig = hmacSha256Hex(YANDEX_HMAC_KEY, body)
        val req = Request.Builder()
            .url("$BASE_URL/session/create")
            .post(body.toRequestBody(PROTO_MEDIA))
            .header("Accept", "application/x-protobuf")
            .header("Accept-Language", "ru")
            .header("Content-Type", "application/x-protobuf")
            .header("User-Agent", YANDEX_UA)
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .header("Vtrans-Signature", sig)
            .build()
        return try {
            NetworkClient.executeCancellable(votClient, req).use { resp ->
                if (!resp.isSuccessful) {
                    NetworkClient.log("VOT session HTTP ${resp.code}")
                    return null
                }
                val bytes = resp.body?.bytes() ?: return null
                val (key, expSec) = decodeSessionResponse(bytes)
                if (key.isBlank()) return null
                cachedSessionUuid = uuid
                cachedSessionKey = key
                cachedSessionExpireMs = System.currentTimeMillis() + (expSec.coerceIn(300, 7200) - 60) * 1_000L
                uuid to key
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun sendTranslateRequest(
        videoId: String,
        durationSec: Double,
        sourceLang: String,
        firstRequest: Boolean
    ): VotTranslationResult {
        val path = "/video-translation/translate"
        val body = encodeTranslateRequest(
            url = "https://youtu.be/$videoId",
            firstRequest = firstRequest,
            durationSec = durationSec,
            sourceLang = sourceLang,
            responseLang = "ru"
        )
        val bodySig = hmacSha256Hex(YANDEX_HMAC_KEY, body)
        val order = listOf(preferredAuthMode, 0, 1, 2).distinct()
        var lastCode = 0
        var lastBodySnippet = ""
        for (mode in order) {
            val reqBuilder = Request.Builder()
                .url("$BASE_URL$path")
                .post(body.toRequestBody(PROTO_MEDIA))
                .header("Accept", "application/x-protobuf")
                .header("Accept-Language", "en")
                .header("Content-Type", "application/x-protobuf")
                .header("User-Agent", YANDEX_UA)
                .header("Pragma", "no-cache")
                .header("Cache-Control", "no-cache")
                .header("Sec-Fetch-Mode", "no-cors")

            when (mode) {
                0 -> {
                    val sess = ensureSession() ?: continue
                    reqBuilder.header("Vtrans-Signature", bodySig)
                    reqBuilder.header("Sec-Vtrans-Sk", sess.second)
                    reqBuilder.header("Sec-Vtrans-Token", sess.first)
                }
                1 -> {
                    val sess = ensureSession()
                    val uuid = sess?.first ?: UUID.randomUUID().toString().replace("-", "").lowercase(Locale.US)
                    reqBuilder.header("Vtrans-Signature", bodySig)
                    reqBuilder.header("Sec-Vtrans-Token", buildSecToken(uuid, path))
                    if (!sess?.second.isNullOrBlank()) {
                        reqBuilder.header("Sec-Vtrans-Sk", sess!!.second)
                    }
                }
                else -> {
                    val uuid = UUID.randomUUID().toString().replace("-", "").lowercase(Locale.US)
                    reqBuilder.header("Vtrans-Signature", bodySig)
                    reqBuilder.header("Sec-Vtrans-Token", uuid)
                }
            }

            NetworkClient.executeCancellable(votClient, reqBuilder.build()).use { resp ->
                lastCode = resp.code
                val rawBytes = resp.body?.bytes() ?: ByteArray(0)
                if (resp.isSuccessful && rawBytes.isNotEmpty()) {
                    preferredAuthMode = mode
                    return decodeTranslateResponse(rawBytes)
                }
                lastBodySnippet = String(rawBytes, Charsets.UTF_8).take(80)
                if (resp.code == 401 || resp.code == 403) {
                    cachedSessionExpireMs = 0L
                }
            }
        }
        throw IllegalStateException("HTTP $lastCode ${lastBodySnippet.trim()}".trim())
    }

    private fun hmacSha256Hex(key: String, data: ByteArray): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(data)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(Character.forDigit(v ushr 4, 16))
            sb.append(Character.forDigit(v and 0x0F, 16))
        }
        return sb.toString()
    }

    private fun encodeSessionRequest(uuid: String, module: String): ByteArray {
        val out = ByteArrayOutputStream(64)
        writeStringField(out, 1, uuid)
        writeStringField(out, 2, module)
        return out.toByteArray()
    }

    private fun decodeSessionResponse(bytes: ByteArray): Pair<String, Int> {
        var secretKey = ""
        var expires = 3600
        var pos = 0
        while (pos < bytes.size) {
            val (tag, p1) = readVarint(bytes, pos) ?: break
            pos = p1
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x07L).toInt()
            when (wireType) {
                0 -> {
                    val (v, p2) = readVarint(bytes, pos) ?: break
                    pos = p2
                    if (fieldNum == 2) expires = v.toInt()
                }
                1 -> pos += 8
                2 -> {
                    val (lenL, p2) = readVarint(bytes, pos) ?: break
                    val len = lenL.toInt().coerceAtLeast(0)
                    if (p2 + len > bytes.size) break
                    if (fieldNum == 1) secretKey = String(bytes, p2, len, Charsets.UTF_8)
                    pos = p2 + len
                }
                5 -> pos += 4
                else -> break
            }
        }
        return secretKey to expires
    }

    private fun encodeTranslateRequest(
        url: String,
        firstRequest: Boolean,
        durationSec: Double,
        sourceLang: String,
        responseLang: String
    ): ByteArray {
        val out = ByteArrayOutputStream(128)
        writeStringField(out, 3, url)
        writeVarintField(out, 5, if (firstRequest) 1L else 0L)
        writeDoubleField(out, 6, durationSec)
        writeVarintField(out, 7, 1L)
        if (sourceLang.isNotBlank()) {
            writeStringField(out, 8, sourceLang)
        }
        writeVarintField(out, 9, 0L)
        writeVarintField(out, 10, 0L)
        writeVarintField(out, 13, 0L)
        writeStringField(out, 14, responseLang)
        writeVarintField(out, 15, 1L)
        writeVarintField(out, 16, 1L)
        writeVarintField(out, 17, 0L)
        return out.toByteArray()
    }

    private fun decodeTranslateResponse(bytes: ByteArray): VotTranslationResult {
        var url: String? = null
        var status = 0
        var remaining = 0
        var lang = ""
        var message: String? = null
        var pos = 0
        while (pos < bytes.size) {
            val (tag, p1) = readVarint(bytes, pos) ?: break
            pos = p1
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x07L).toInt()
            when (wireType) {
                0 -> {
                    val (v, p2) = readVarint(bytes, pos) ?: break
                    pos = p2
                    when (fieldNum) {
                        4 -> status = v.toInt()
                        5 -> remaining = v.toInt()
                    }
                }
                1 -> pos += 8
                2 -> {
                    val (lenL, p2) = readVarint(bytes, pos) ?: break
                    val len = lenL.toInt().coerceAtLeast(0)
                    if (p2 + len > bytes.size) break
                    when (fieldNum) {
                        1 -> url = String(bytes, p2, len, Charsets.UTF_8)
                        8 -> lang = String(bytes, p2, len, Charsets.UTF_8)
                        9 -> message = String(bytes, p2, len, Charsets.UTF_8)
                    }
                    pos = p2 + len
                }
                5 -> pos += 4
                else -> break
            }
        }
        return VotTranslationResult(
            status = status,
            audioUrl = url?.takeIf { it.startsWith("http") },
            remainingSec = remaining,
            detectedLang = lang,
            message = message
        )
    }

    private fun writeVarintRaw(out: ByteArrayOutputStream, value: Long) {
        var v = value
        while (true) {
            if ((v and 0x7FL.inv()) == 0L) {
                out.write(v.toInt())
                return
            }
            out.write(((v and 0x7FL) or 0x80L).toInt())
            v = v ushr 7
        }
    }

    private fun writeVarintField(out: ByteArrayOutputStream, fieldNum: Int, value: Long) {
        writeVarintRaw(out, ((fieldNum shl 3) or 0).toLong())
        writeVarintRaw(out, value)
    }

    private fun writeDoubleField(out: ByteArrayOutputStream, fieldNum: Int, value: Double) {
        writeVarintRaw(out, ((fieldNum shl 3) or 1).toLong())
        val bits = java.lang.Double.doubleToRawLongBits(value)
        val bb = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(bits)
        out.write(bb.array())
    }

    private fun writeStringField(out: ByteArrayOutputStream, fieldNum: Int, value: String) {
        val b = value.toByteArray(Charsets.UTF_8)
        writeVarintRaw(out, ((fieldNum shl 3) or 2).toLong())
        writeVarintRaw(out, b.size.toLong())
        out.write(b)
    }

    private fun readVarint(bytes: ByteArray, start: Int): Pair<Long, Int>? {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < bytes.size && shift < 64) {
            val b = bytes[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        return null
    }

    fun transcodeAudioToAacM4a(inputAudio: File, outputM4a: File): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            extractor.setDataSource(inputAudio.absolutePath)
            var trackIdx = -1
            var inFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIdx = i
                    inFormat = fmt
                    break
                }
            }
            if (trackIdx < 0 || inFormat == null) return false
            val inMime = inFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            if (inMime == MediaFormat.MIMETYPE_AUDIO_AAC) {
                inputAudio.copyTo(outputM4a, overwrite = true)
                return true
            }
            extractor.selectTrack(trackIdx)
            var sampleRate = if (inFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) inFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            var channelCount = if (inFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) inFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

            decoder = MediaCodec.createDecoderByType(inMime).apply {
                configure(inFormat, null, null, 0)
                start()
            }

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            val pcmQueue = ArrayDeque<ByteArray>()
            var pcmOffset = 0
            var inputDone = false
            var decoderDone = false
            var encoderInputDone = false
            var encoderDone = false
            var muxTrack = -1
            var totalPcmBytes = 0L
            var idleRounds = 0

            while (!encoderDone && idleRounds < 8_000) {
                var progressed = false

                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(2_000L)
                    if (inIdx >= 0) {
                        progressed = true
                        val buf = decoder.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val pts = extractor.sampleTime.coerceAtLeast(0L)
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                if (!decoderDone && pcmQueue.size < 24) {
                    val outIdx = decoder.dequeueOutputBuffer(decInfo, 2_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            progressed = true
                            val df = decoder.outputFormat
                            if (df.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = df.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            if (df.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channelCount = df.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        outIdx >= 0 -> {
                            progressed = true
                            if (decInfo.size > 0) {
                                val outBuf = decoder.getOutputBuffer(outIdx)
                                if (outBuf != null) {
                                    outBuf.position(decInfo.offset)
                                    outBuf.limit(decInfo.offset + decInfo.size)
                                    val chunk = ByteArray(decInfo.size)
                                    outBuf.get(chunk)
                                    pcmQueue.addLast(chunk)
                                }
                            }
                            decoder.releaseOutputBuffer(outIdx, false)
                            if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                decoderDone = true
                            }
                        }
                    }
                }

                if (encoder == null && (pcmQueue.isNotEmpty() || decoderDone)) {
                    val safeSr = sampleRate.coerceIn(8000, 48000)
                    val safeCh = channelCount.coerceIn(1, 2)
                    sampleRate = safeSr
                    channelCount = safeCh
                    val encFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, safeSr, safeCh).apply {
                        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                        setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32_768)
                    }
                    encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                        configure(encFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        start()
                    }
                }

                val enc = encoder
                if (enc != null && !encoderInputDone && (pcmQueue.isNotEmpty() || decoderDone)) {
                    val eInIdx = enc.dequeueInputBuffer(2_000L)
                    if (eInIdx >= 0) {
                        progressed = true
                        val eInBuf = enc.getInputBuffer(eInIdx)!!
                        eInBuf.clear()
                        val bytesPerSec = sampleRate.toLong() * channelCount.toLong() * 2L
                        if (pcmQueue.isNotEmpty()) {
                            val curChunk = pcmQueue.first()
                            val copyLen = minOf(curChunk.size - pcmOffset, eInBuf.remaining())
                            eInBuf.put(curChunk, pcmOffset, copyLen)
                            pcmOffset += copyLen
                            if (pcmOffset >= curChunk.size) {
                                pcmQueue.removeFirst()
                                pcmOffset = 0
                            }
                            val ptsUs = (totalPcmBytes * 1_000_000L) / bytesPerSec.coerceAtLeast(1L)
                            totalPcmBytes += copyLen.toLong()
                            enc.queueInputBuffer(eInIdx, 0, copyLen, ptsUs, 0)
                        } else if (decoderDone) {
                            val ptsUs = (totalPcmBytes * 1_000_000L) / bytesPerSec.coerceAtLeast(1L)
                            enc.queueInputBuffer(eInIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            encoderInputDone = true
                        }
                    }
                }

                if (enc != null) {
                    while (true) {
                        val eOutIdx = enc.dequeueOutputBuffer(encInfo, 2_000L)
                        when {
                            eOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                progressed = true
                                if (!muxerStarted) {
                                    muxer = MediaMuxer(outputM4a.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                                    muxTrack = muxer.addTrack(enc.outputFormat)
                                    muxer.start()
                                    muxerStarted = true
                                }
                            }
                            eOutIdx >= 0 -> {
                                progressed = true
                                val eOutBuf = enc.getOutputBuffer(eOutIdx)
                                if ((encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && encInfo.size > 0 && muxerStarted && eOutBuf != null) {
                                    eOutBuf.position(encInfo.offset)
                                    eOutBuf.limit(encInfo.offset + encInfo.size)
                                    muxer!!.writeSampleData(muxTrack, eOutBuf, encInfo)
                                }
                                enc.releaseOutputBuffer(eOutIdx, false)
                                if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    encoderDone = true
                                    break
                                }
                            }
                            else -> break
                        }
                    }
                }

                if (progressed) idleRounds = 0 else idleRounds++
            }
            return muxerStarted && outputM4a.exists() && outputM4a.length() > 1_024L
        } catch (t: Throwable) {
            NetworkClient.log("VOT transcode ERR: ${t.javaClass.simpleName}: ${t.message?.take(60)}")
            outputM4a.delete()
            return false
        } finally {
            try { if (muxerStarted) muxer?.stop() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
            try { encoder?.stop() } catch (_: Throwable) {}
            try { encoder?.release() } catch (_: Throwable) {}
            try { decoder?.stop() } catch (_: Throwable) {}
            try { decoder?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }
    }
}

object YandexVotManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var activeJob: Job? = null
    @Volatile private var autoStartedVideoId: String? = null
    private val manuallyDisabledIds = Collections.synchronizedSet(HashSet<String>())

    private val _state = MutableStateFlow(VotDubUiState())
    val state: StateFlow<VotDubUiState> = _state.asStateFlow()

    private val cyrillicRegex = Regex("[А-Яа-яЁё]")
    private val latinRegex = Regex("[A-Za-z]")

    fun shouldShowRuDubButton(
        title: String,
        channel: String = "",
        description: String = "",
        videoId: String? = null
    ): Boolean {
        if (videoId != null && videoId.length != 11) return false
        val st = _state.value
        if (videoId != null && st.videoId == videoId && (st.availableTracks.size > 1 || st.enabled)) return true
        val cleanTitle = title.trim()
        if (cleanTitle.length < 4) return false
        if (cyrillicRegex.containsMatchIn(cleanTitle)) return false
        if (latinRegex.findAll(cleanTitle).count() < 4) return false
        val descSample = description.take(320)
        if (cyrillicRegex.findAll(descSample).count() >= 12) return false
        if (cyrillicRegex.containsMatchIn(channel) && cyrillicRegex.findAll(descSample).count() >= 4) return false
        return true
    }

    fun isActiveFor(videoId: String?): Boolean {
        val st = _state.value
        return !videoId.isNullOrBlank() && st.videoId == videoId && st.enabled
    }

    fun shouldDefaultRuDubForDownload(videoId: String?, title: String): Boolean {
        if (isActiveFor(videoId)) return true
        return AppSettings.autoYtRuDub.value && shouldShowRuDubButton(title, videoId = videoId)
    }

    fun markNativeAlreadyPlaying(videoId: String) {
        if (videoId.length != 11) return
        activeJob?.cancel()
        activeJob = null
        autoStartedVideoId = videoId
        val cachedTracks = InnerTubeFallback.getCachedYouTubeAudioTracks(videoId)
        val ruTrack = cachedTracks.firstOrNull { it.isRussian }
        _state.value = VotDubUiState(
            videoId = videoId,
            enabled = true,
            isLoading = false,
            isNativeInline = true,
            isOfficialYtDub = true,
            selectedTrackId = ruTrack?.id ?: "yt_native_ru",
            availableTracks = cachedTracks,
            showTrackSheet = _state.value.showTrackSheet && _state.value.videoId == videoId,
            sourceLabel = if (ruTrack?.isAutoDub == true) "RU АВТО (YT)" else "RU (YouTube)",
            statusText = "Оригинальная русская дорожка YouTube",
            errorText = null
        )
    }

    fun maybeAutoStartForVideo(
        videoId: String?,
        title: String,
        durationSec: Float,
        channel: String = "",
        description: String = ""
    ) {
        if (videoId.isNullOrBlank() || videoId.length != 11) return
        if (!AppSettings.autoYtRuDub.value) return
        if (manuallyDisabledIds.contains(videoId)) return
        if (!shouldShowRuDubButton(title, channel, description, videoId)) {
            if (_state.value.videoId == videoId) stop()
            return
        }
        if (autoStartedVideoId == videoId) return
        if (_state.value.videoId != videoId) {
            stop()
        }
        autoStartedVideoId = videoId
        startForVideo(videoId, durationSec, allowYandex = AppSettings.allowYandexVotFallback.value, silentIfMissing = true)
    }

    fun toggleForVideo(videoId: String?, title: String, durationSec: Float) {
        if (videoId.isNullOrBlank() || videoId.length != 11) return
        val cur = _state.value
        val same = cur.videoId == videoId
        val tracks = if (same && cur.availableTracks.isNotEmpty()) cur.availableTracks else InnerTubeFallback.getCachedYouTubeAudioTracks(videoId)
        _state.value = (if (same) cur else VotDubUiState(videoId = videoId)).copy(
            videoId = videoId,
            availableTracks = tracks,
            showTrackSheet = true
        )
        if (tracks.isEmpty()) {
            scope.launch {
                val fetched = InnerTubeFallback.fetchAllYouTubeAudioTracks(videoId)
                if (_state.value.videoId == videoId) {
                    _state.value = _state.value.copy(availableTracks = fetched)
                }
            }
        }
    }

    fun dismissTrackSheet() {
        _state.value = _state.value.copy(showTrackSheet = false)
    }

    fun selectYouTubeTrack(videoId: String, track: YouTubeAudioTrackOption) {
        activeJob?.cancel()
        activeJob = null
        autoStartedVideoId = videoId
        if (track.isOriginal && !track.isRussian) {
            manuallyDisabledIds.add(videoId)
            _state.value = _state.value.copy(
                videoId = videoId,
                enabled = false,
                isLoading = false,
                isNativeInline = false,
                isOfficialYtDub = false,
                audioUrl = null,
                selectedTrackId = track.id,
                showTrackSheet = false,
                sourceLabel = null,
                statusText = null,
                errorText = null
            )
            return
        }
        manuallyDisabledIds.remove(videoId)
        _state.value = _state.value.copy(
            videoId = videoId,
            enabled = true,
            isLoading = false,
            isNativeInline = false,
            isOfficialYtDub = true,
            isHls = track.isHls,
            audioUrl = track.url,
            audioUserAgent = track.userAgent,
            selectedTrackId = track.id,
            showTrackSheet = false,
            sourceLabel = when {
                track.isRussian && track.isAutoDub -> "RU АВТО (YT)"
                track.isRussian -> "RU (YouTube)"
                else -> track.languageCode.uppercase(Locale.US)
            },
            statusText = track.label,
            errorText = null
        )
    }

    fun startYandexManually(videoId: String, durationSec: Float) {
        if (videoId.length != 11) return
        manuallyDisabledIds.remove(videoId)
        autoStartedVideoId = videoId
        _state.value = _state.value.copy(showTrackSheet = false)
        startForVideo(videoId, durationSec, skipYoutubeNative = true, allowYandex = true, silentIfMissing = false)
    }

    fun stopAndDisableForVideo(videoId: String?) {
        if (!videoId.isNullOrBlank()) {
            manuallyDisabledIds.add(videoId)
            autoStartedVideoId = videoId
        }
        val keepTracks = _state.value.availableTracks
        val keepId = _state.value.videoId
        activeJob?.cancel()
        activeJob = null
        _state.value = VotDubUiState(
            videoId = keepId,
            availableTracks = keepTracks,
            showTrackSheet = false
        )
    }

    fun onPlaybackFailed(videoId: String?, durationSec: Float, wasOfficialYtDub: Boolean, reason: String) {
        if (videoId.isNullOrBlank() || _state.value.videoId != videoId) return
        NetworkClient.log("Озвучка сбой (yt=$wasOfficialYtDub): $reason")
        if (wasOfficialYtDub && AppSettings.allowYandexVotFallback.value) {
            startForVideo(videoId, durationSec, skipYoutubeNative = true, allowYandex = true, silentIfMissing = true)
        } else {
            _state.value = _state.value.copy(
                enabled = false,
                isLoading = false,
                audioUrl = null,
                sourceLabel = null,
                statusText = null,
                errorText = null
            )
        }
    }

    fun startForVideo(
        videoId: String,
        durationSec: Float,
        skipYoutubeNative: Boolean = false,
        allowYandex: Boolean = AppSettings.allowYandexVotFallback.value,
        silentIfMissing: Boolean = true
    ) {
        activeJob?.cancel()
        val prevTracks = if (_state.value.videoId == videoId) _state.value.availableTracks else emptyList()
        _state.value = VotDubUiState(
            videoId = videoId,
            enabled = true,
            isLoading = !silentIfMissing,
            availableTracks = prevTracks,
            statusText = if (skipYoutubeNative) "Запрос перевода Яндекса..." else "Поиск озвучки YouTube...",
            errorText = null
        )
        activeJob = scope.launch {
            if (!skipYoutubeNative) {
                val allTracks = try {
                    InnerTubeFallback.fetchAllYouTubeAudioTracks(videoId)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    emptyList()
                }
                if (_state.value.videoId != videoId || !_state.value.enabled) return@launch
                val ruTrack = allTracks.firstOrNull { it.isRussian }
                if (ruTrack != null) {
                    _state.value = VotDubUiState(
                        videoId = videoId,
                        enabled = true,
                        isLoading = false,
                        isNativeInline = false,
                        isOfficialYtDub = true,
                        isHls = ruTrack.isHls,
                        audioUrl = ruTrack.url,
                        audioUserAgent = ruTrack.userAgent,
                        selectedTrackId = ruTrack.id,
                        availableTracks = allTracks,
                        sourceLabel = if (ruTrack.isAutoDub) "RU АВТО (YT)" else "RU (YouTube)",
                        statusText = ruTrack.label,
                        errorText = null
                    )
                    return@launch
                } else if (!allowYandex) {
                    _state.value = VotDubUiState(
                        videoId = videoId,
                        enabled = false,
                        isLoading = false,
                        availableTracks = allTracks
                    )
                    return@launch
                } else {
                    _state.value = _state.value.copy(availableTracks = allTracks)
                }
            }

            if (!allowYandex) {
                _state.value = _state.value.copy(enabled = false, isLoading = false, statusText = null)
                return@launch
            }

            _state.value = _state.value.copy(isLoading = true, statusText = "Запрос перевода Яндекса...")
            val res = YandexVotApi.requestRussianAudioUrl(
                videoId = videoId,
                durationSec = durationSec,
                sourceLang = "en",
                maxPolls = 10,
                onProgress = { msg ->
                    if (_state.value.videoId == videoId && _state.value.enabled) {
                        _state.value = _state.value.copy(statusText = msg)
                    }
                }
            )
            if (_state.value.videoId != videoId || !_state.value.enabled) return@launch
            res.onSuccess { url ->
                _state.value = _state.value.copy(
                    enabled = true,
                    isLoading = false,
                    isNativeInline = false,
                    isOfficialYtDub = false,
                    isHls = false,
                    audioUrl = url,
                    audioUserAgent = YandexVotApi.YANDEX_UA,
                    selectedTrackId = "yandex_vot",
                    sourceLabel = "RU (Яндекс)",
                    statusText = "Перевод Яндекса",
                    errorText = null
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    enabled = false,
                    isLoading = false,
                    audioUrl = null,
                    statusText = null,
                    errorText = if (silentIfMissing) null else (err.message ?: "Не удалось перевести")
                )
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        _state.value = VotDubUiState()
    }
}
