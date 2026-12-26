package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class ByeDpiPreset(
    val id: String,
    val title: String,
    val desc: String,
    val args: List<String>,
    val mobilePriority: Int = 5
)

data class AutoPickResult(
    val preset: ByeDpiPreset?,
    val summary: String,
    val success: Boolean
)

object NativeByeDpiEngine {
    private const val SCORE_PREFS = "nothingtube_dpi_scores_v1"

    @Volatile private var scorePrefs: SharedPreferences? = null
    private val scoreCache = ConcurrentHashMap<String, Int>()

    fun init(context: Context) {
        if (scorePrefs != null) return
        synchronized(this) {
            if (scorePrefs != null) return
            val sp = context.applicationContext.getSharedPreferences(SCORE_PREFS, Context.MODE_PRIVATE)
            scorePrefs = sp
            for ((k, v) in sp.all) {
                if (v is Int) scoreCache[k] = v
            }
        }
    }

    fun getPresetScore(netType: String, presetId: String): Int {
        return scoreCache["${netType}_$presetId"] ?: 0
    }

    fun recordPresetOutcome(netType: String, presetId: String?, ok: Boolean) {
        if (presetId.isNullOrBlank() || presetId == "custom") return
        val key = "${netType}_$presetId"
        val cur = scoreCache[key] ?: 0
        val next = if (ok) (cur + 3).coerceAtMost(30) else (cur - 4).coerceAtLeast(-20)
        scoreCache[key] = next
        scorePrefs?.edit()?.putInt(key, next)?.apply()
    }

    val presets: List<ByeDpiPreset> = listOf(
        ByeDpiPreset(
            id = "atomic_disoob_sni",
            title = "4G DisOOB + SNI",
            desc = "Мгновенный старт с 1-го пакета: DisOOB + TLSRec + срез внутри SNI",
            args = listOf("-q1+s", "-r1+s", "-s1+s", "-a1"),
            mobilePriority = 1
        ),
        ByeDpiPreset(
            id = "atomic_disoob_end",
            title = "4G DisOOB Конец SNI",
            desc = "Мгновенный старт: DisOOB + срез конца SNI (устойчив к TLS 1.3 PQ)",
            args = listOf("-q1+s", "-r-5+se", "-s-1+se", "-a1"),
            mobilePriority = 1
        ),
        ByeDpiPreset(
            id = "atomic_disorder_tls",
            title = "Disorder + TLSRec",
            desc = "Мгновенный старт: перестановка + TLSRec + двойной срез SNI (Wi-Fi и 4G)",
            args = listOf("-d1", "-r1+s", "-s1+s", "-s4+s", "-a1"),
            mobilePriority = 1
        ),
        ByeDpiPreset(
            id = "atomic_split_tls_deep",
            title = "Чистый TLSRec + Split",
            desc = "Без OOB/TTL: многослойная нарезка SNI для любых операторов и CGNAT",
            args = listOf("-r1+s", "-r3+s", "-s1+s", "-s3+s", "-s8+s", "-a1"),
            mobilePriority = 1
        ),
        ByeDpiPreset(
            id = "atomic_oob_end",
            title = "OOB Конец SNI",
            desc = "Мгновенный старт: TCP OOB + срез конца SNI",
            args = listOf("-o1", "-r-5+se", "-s-1+se", "-a1"),
            mobilePriority = 2
        ),
        ByeDpiPreset(
            id = "atomic_fake_ttl4",
            title = "Fake TTL4 + Disorder",
            desc = "Мгновенный старт: фейк TTL 4 + подмена SNI + Disorder + TLSRec",
            args = listOf("-f-1", "-t4", "-n", "www.google.com", "-d1", "-r1+s", "-a1"),
            mobilePriority = 2
        ),
        ByeDpiPreset(
            id = "atomic_fake_md5",
            title = "Fake MD5 + Disorder",
            desc = "Мгновенный старт: фейк с невалидной MD5-подписью + Disorder + TLSRec",
            args = listOf("-f-1", "-S", "-d1", "-r1+s", "-a1"),
            mobilePriority = 2
        ),
        ByeDpiPreset(
            id = "ru_mobile_4g_2026",
            title = "4G/LTE Анти-16КБ 2026",
            desc = "Каскад: OOB + TLSRec -> Disorder + Split SNI -> DisOOB -> чистый срез",
            args = listOf("-o1", "-r1+s", "-a1", "-At,r,s", "-d1", "-r1+s", "-s2+s", "-a1", "-At,r,s", "-q1+s", "-r1+s", "-a1", "-At,r,s", "-r1+s", "-s1+s", "-s5+s", "-s11+s", "-a1"),
            mobilePriority = 2
        ),
        ByeDpiPreset(
            id = "ru_fake_sni_2026",
            title = "Fake SNI + OOB (Универсал)",
            desc = "Каскад: Fake TTL4 + Disorder -> OOB конец SNI -> Fake MD5",
            args = listOf("-f-1", "-t4", "-n", "www.google.com", "-r1+s", "-d1", "-a1", "-At,r,s", "-o1", "-r-5+se", "-s-1+se", "-a1", "-At,r,s", "-f-1", "-S", "-d1", "-r1+s", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "ru_cascade_2026",
            title = "РФ Универсал 2026",
            desc = "Каскад: TLSRec + Split внутри SNI + Disorder -> OOB -> DisOOB -> Fake TTL3",
            args = listOf("-r1+s", "-s1+s", "-d1", "-a1", "-At,r,s", "-o1", "-r1+s", "-s2+s", "-a1", "-At,r,s", "-q1+s", "-r-3+se", "-s1+s", "-a1", "-At,r,s", "-f-1", "-t3", "-n", "www.google.com", "-d1", "-r1+s", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "turbo_sni_2026",
            title = "Турбо SNI 2026",
            desc = "Срез внутри SNI (+1/+2) + Disorder + TLSRec + авто-откат на OOB и Fake TTL4",
            args = listOf("-r1+s", "-s1+s", "-d1", "-a1", "-At,r,s", "-o1", "-r1+s", "-s2+s", "-a1", "-At,r,s", "-f-1", "-t4", "-n", "www.google.com", "-d1", "-r1+s", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "oob_tlsrec_2026",
            title = "OOB + TLSRec Универсал",
            desc = "TCP OOB + двойной срез TLSRec внутри SNI + откат на DisOOB",
            args = listOf("-o1", "-r1+s", "-r3+s", "-s1+s", "-a1", "-At,r,s", "-q1+s", "-r-5+se", "-s-1+se", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "best_13_13",
            title = "Турбо 13/13 (SNI Fix)",
            desc = "TLSRec + Split внутри SNI + авто-откат на Disorder и широкий срез",
            args = listOf("-r1+s", "-s2+s", "-s6+s", "-a1", "-At,r,s", "-d1", "-r1+s", "-s3+s", "-s12+s", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "tspu_16kb_breaker",
            title = "Анти-16КБ Каскад",
            desc = "Дробный TLSRec + Disorder + OOB-откат против зависания ТСПУ после 16 КБ",
            args = listOf("-d1", "-r1+s", "-r2+s", "-s1+s", "-s4+s", "-a1", "-At,r,s", "-o1+s", "-r1+s", "-d2+s", "-a1", "-At,r,s", "-f-1", "-t5", "-n", "www.google.com", "-o1", "-r1+s", "-a1"),
            mobilePriority = 2
        ),
        ByeDpiPreset(
            id = "split_ladder_13",
            title = "Лесенка 4G/LTE",
            desc = "Disorder + нарезка SNI от +1 до +30 (для 4G/LTE/5G)",
            args = listOf("-d1", "-s1+s", "-s3+s", "-s6+s", "-s9+s", "-s12+s", "-s15+s", "-s20+s", "-s30+s", "-a1"),
            mobilePriority = 2
        ),
        ByeDpiPreset(
            id = "disorder_ladder_13",
            title = "Disorder-микс",
            desc = "Перестановка + нарезка SNI до +30 (Wi-Fi и 4G/5G)",
            args = listOf("-d1", "-s1+s", "-s2+s", "-s3+s", "-d6+s", "-s12+s", "-d14+s", "-s20+s", "-d24+s", "-s30+s", "-a1"),
            mobilePriority = 4
        ),
        ByeDpiPreset(
            id = "mobile_pq_sni_end",
            title = "4G PQ SNI-End",
            desc = "OOB + TLSRec от конца SNI (для большого TLS 1.3)",
            args = listOf("-o1", "-r-5+se", "-s-1+se", "-a1", "-At,r,s", "-d1", "-r1+s", "-a1"),
            mobilePriority = 4
        ),
        ByeDpiPreset(
            id = "ggc_fake_sni_oob",
            title = "GGC Fake TTL4",
            desc = "Фейк TTL 4 + SNI + OOB + Split (для видеоузлов googlevideo)",
            args = listOf("-f-1", "-t4", "-n", "www.google.com", "-o1", "-r1+s", "-s1+s", "-a1"),
            mobilePriority = 4
        ),
        ByeDpiPreset(
            id = "mobile_ttl3_sni",
            title = "4G/5G TTL3 SNI",
            desc = "Короткий фейк TTL 3 + подмена SNI + Split + TLSRec",
            args = listOf("-f-1", "-t3", "-n", "www.google.com", "-s1+s", "-r1+s", "-a1"),
            mobilePriority = 5
        ),
        ByeDpiPreset(
            id = "mobile_ttl8_dis",
            title = "Fake TTL8 + Dis",
            desc = "Фейк TTL 8 + подмена SNI + Disorder + TLSRec",
            args = listOf("-f-1", "-t8", "-n", "www.google.com", "-d1", "-r1+s", "-a1"),
            mobilePriority = 6
        ),
        ByeDpiPreset(
            id = "oob_sni_split",
            title = "OOB SNI + Split",
            desc = "Срочный байт TCP OOB внутри SNI + двойной TLSRec",
            args = listOf("-o1+s", "-s1", "-r1+s", "-r3+s", "-a1"),
            mobilePriority = 6
        ),
        ByeDpiPreset(
            id = "deep_tlsrec_universal",
            title = "Глубокий TLSRec",
            desc = "Многослойная фрагментация TLS-записей (для любых ядер Android)",
            args = listOf("-r1+s", "-r2+s", "-r4+s", "-r8+s", "-s1+s", "-s3+s", "-a1", "-At,r,s", "-d1", "-r1+s", "-r5+s", "-s2+s", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "pure_userspace_sni",
            title = "Чистый SNI-Срез",
            desc = "Без OOB/TTL/MD5 — максимальная совместимость со всеми провайдерами",
            args = listOf("-r1+s", "-s1+s", "-s3+s", "-s7+s", "-s14+s", "-s24+s", "-a1", "-At,r,s", "-r3+s", "-s2+s", "-s10+s", "-s20+s", "-a1"),
            mobilePriority = 3
        ),
        ByeDpiPreset(
            id = "ttl_ladder_auto",
            title = "Авто-TTL 3/5/7",
            desc = "Автоматический перебор TTL 3 -> 5 -> 7 с подменой SNI и Disorder",
            args = listOf("-f-1", "-t3", "-n", "www.google.com", "-d1", "-r1+s", "-a1", "-At,r,s", "-f-1", "-t5", "-n", "www.google.com", "-d1", "-r1+s", "-a1", "-At,r,s", "-f-1", "-t7", "-n", "www.google.com", "-s1+s", "-r1+s", "-a1"),
            mobilePriority = 4
        )
    )

    @Volatile
    var activePort: Int = 0
        private set

    @Volatile
    var activePresetId: String? = null
        private set

    @Volatile
    var activeCustomArgsSnapshot: String = ""
        private set

    @Volatile
    var lastLaunchError: String? = null
        private set

    @Volatile
    private var process: Process? = null

    private val healingInFlight = AtomicBoolean(false)

    private val _isHealing = MutableStateFlow(false)
    val isHealing: StateFlow<Boolean> = _isHealing.asStateFlow()

    private val _healStatusText = MutableStateFlow<String?>(null)
    val healStatusText: StateFlow<String?> = _healStatusText.asStateFlow()

    private val _activePresetTitle = MutableStateFlow(presets.first().title)
    val activePresetTitle: StateFlow<String> = _activePresetTitle.asStateFlow()

    fun parseCustomArgs(raw: String): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        for (ch in raw.trim()) {
            when {
                quote != null -> {
                    if (ch == quote) quote = null else cur.append(ch)
                }
                ch == '"' || ch == '\'' -> quote = ch
                ch.isWhitespace() -> {
                    if (cur.isNotEmpty()) {
                        out.add(cur.toString())
                        cur.setLength(0)
                    }
                }
                else -> cur.append(ch)
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    fun findPreset(id: String): ByeDpiPreset {
        if (id == "custom") {
            val raw = AppSettings.nativeDpiCustomArgs.value.trim()
            val parsed = parseCustomArgs(raw)
            if (parsed.isNotEmpty()) {
                return ByeDpiPreset(
                    id = "custom",
                    title = "Своя",
                    desc = raw.take(72),
                    args = parsed
                )
            }
        }
        return presets.firstOrNull { it.id == id } ?: presets.first()
    }

    fun orderedPresetsForNetwork(netType: String, preferredId: String? = null): List<ByeDpiPreset> {
        val base = presets.sortedWith(
            compareByDescending<ByeDpiPreset> { getPresetScore(netType, it.id) }
                .thenBy { if (netType == "mobile") it.mobilePriority else 5 }
                .thenBy { it.args.any { a -> a.startsWith("-A") || a.startsWith("--auto") } }
        )
        val list = ArrayList<ByeDpiPreset>()
        val customRaw = AppSettings.nativeDpiCustomArgs.value.trim()
        if (preferredId == "custom" && customRaw.isNotBlank() && parseCustomArgs(customRaw).isNotEmpty()) {
            list.add(findPreset("custom"))
        } else if (!preferredId.isNullOrBlank()) {
            base.firstOrNull { it.id == preferredId }?.let {
                if (getPresetScore(netType, it.id) >= 0) list.add(it)
            }
        }
        for (p in base) {
            if (list.none { it.id == p.id }) list.add(p)
        }
        return list
    }

    fun resolveBinary(context: Context): File? {
        return try {
            val dir = context.applicationContext.applicationInfo.nativeLibraryDir ?: return null
            val f = File(dir, "libbyedpi.so")
            if (f.exists() && f.isFile && f.length() > 8_192L && f.canExecute()) f else null
        } catch (_: Throwable) {
            null
        }
    }

    fun isBinaryAvailable(context: Context): Boolean = resolveBinary(context) != null

    @Synchronized
    fun hotSwap(context: Context, presetId: String): Int {
        init(context)
        val preset = findPreset(presetId)
        val customNow = if (preset.id == "custom") AppSettings.nativeDpiCustomArgs.value.trim() else ""
        val cur = process
        if (cur != null && cur.isAlive && activePort > 0 && activePresetId == preset.id && activeCustomArgsSnapshot == customNow) {
            _activePresetTitle.value = preset.title
            return activePort
        }
        lastLaunchError = null
        val bin = resolveBinary(context) ?: run {
            lastLaunchError = "libbyedpi.so не найден в APK"
            return activePort
        }
        val newPort = allocateFreePort()
        if (newPort <= 0) {
            lastLaunchError = "Не удалось выделить локальный порт"
            return activePort
        }
        val outLog = StringBuilder()
        val newProc = launchProcess(bin, newPort, preset.args, outLog) ?: return activePort
        if (!waitForPortReady(newProc, newPort, 1_800L)) {
            val codeStr = try {
                if (!newProc.isAlive) "exit=${newProc.exitValue()}" else "порт не открылся"
            } catch (_: Throwable) {
                "сбой старта"
            }
            val detail = outLog.toString().trim().take(120)
            killProcess(newProc)
            lastLaunchError = if (detail.isNotBlank()) "$codeStr: $detail" else codeStr
            NetworkClient.log("ByeDPI ядро ошибка ($codeStr): $detail")
            return activePort
        }

        val oldProc = process
        process = newProc
        activePort = newPort
        activePresetId = preset.id
        activeCustomArgsSnapshot = customNow
        _activePresetTitle.value = preset.title
        NetworkClient.log("Автопилот ByeDPI -> ${preset.title} (:$newPort)")

        if (oldProc != null && oldProc != newProc) {
            Thread({
                try {
                    Thread.sleep(4_000L)
                } catch (_: InterruptedException) {
                }
                killProcess(oldProc)
            }, "ByeDpi-GraceStop").apply {
                isDaemon = true
                start()
            }
        }
        return newPort
    }

    fun start(context: Context, presetId: String): Int = hotSwap(context, presetId)

    fun getRunningPort(): Int {
        val cur = process
        return if (cur != null && cur.isAlive) activePort else 0
    }

    fun warmUpLivePort() {
        val port = getRunningPort()
        if (port <= 0) return
        val preset = activePresetId?.let { findPreset(it) }
        val autoCount = preset?.args?.count { it.startsWith("-A") || it.startsWith("--auto") } ?: 0
        val tries = if (autoCount > 0) (autoCount + 1).coerceAtMost(3) else 1
        val hosts = listOf("www.youtube.com", "youtubei.googleapis.com", "manifest.googlevideo.com")
        for (h in hosts) {
            val ip = NothingDpiProxy.resolveHostForProbe(h)
            probeHttpsThroughSocks5(port, h, ip, 2_400, tries)
        }
    }

    @Synchronized
    fun stop() {
        val cur = process
        process = null
        activePort = 0
        activePresetId = null
        activeCustomArgsSnapshot = ""
        if (cur != null) {
            killProcess(cur)
        }
    }

    fun openSocks5Tunnel(
        proxyPort: Int,
        targetHost: String,
        targetPort: Int,
        resolvedIpv4: InetAddress? = null,
        connectTimeoutMs: Int = 5_500
    ): Socket {
        val sock = Socket()
        try {
            sock.tcpNoDelay = true
            sock.connect(InetSocketAddress("127.0.0.1", proxyPort), minOf(connectTimeoutMs, 2_500))
            sock.soTimeout = connectTimeoutMs
            val ins = sock.getInputStream()
            val outs = sock.getOutputStream()

            outs.write(byteArrayOf(0x05, 0x01, 0x00))
            outs.flush()
            val greet = readExact(ins, 2)
            if (greet[0].toInt() != 0x05 || greet[1].toInt() != 0x00) {
                throw IOException("SOCKS5 auth err: ${greet[0]}/${greet[1]}")
            }

            val req: ByteArray = if (resolvedIpv4 is Inet4Address) {
                val ip = resolvedIpv4.address
                byteArrayOf(
                    0x05, 0x01, 0x00, 0x01,
                    ip[0], ip[1], ip[2], ip[3],
                    ((targetPort ushr 8) and 0xFF).toByte(),
                    (targetPort and 0xFF).toByte()
                )
            } else {
                val hostBytes = targetHost.toByteArray(Charsets.UTF_8)
                if (hostBytes.size > 255) throw IOException("Host too long")
                ByteArray(7 + hostBytes.size).apply {
                    this[0] = 0x05
                    this[1] = 0x01
                    this[2] = 0x00
                    this[3] = 0x03
                    this[4] = hostBytes.size.toByte()
                    System.arraycopy(hostBytes, 0, this, 5, hostBytes.size)
                    this[5 + hostBytes.size] = ((targetPort ushr 8) and 0xFF).toByte()
                    this[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
                }
            }
            outs.write(req)
            outs.flush()

            val hdr = readExact(ins, 4)
            if (hdr[0].toInt() != 0x05) throw IOException("SOCKS5 bad ver ${hdr[0]}")
            val rep = hdr[1].toInt() and 0xFF
            if (rep != 0) throw IOException("SOCKS5 REP=$rep")
            when (hdr[3].toInt() and 0xFF) {
                0x01 -> readExact(ins, 6)
                0x03 -> {
                    val len = readExact(ins, 1)[0].toInt() and 0xFF
                    readExact(ins, len + 2)
                }
                0x04 -> readExact(ins, 18)
            }
            return sock
        } catch (t: Throwable) {
            try {
                sock.close()
            } catch (_: Throwable) {
            }
            throw t
        }
    }

    private fun readExact(ins: InputStream, count: Int): ByteArray {
        val buf = ByteArray(count)
        var read = 0
        while (read < count) {
            val n = ins.read(buf, read, count - read)
            if (n < 0) throw EOFException("SOCKS5 EOF")
            read += n
        }
        return buf
    }

    private data class ProbeOutcome(
        val ok: Boolean,
        val ms: Long,
        val code: Int,
        val error: String?,
        val attemptsUsed: Int = 1
    )

    private fun probeHttpsThroughSocks5(
        proxyPort: Int,
        host: String,
        resolvedIpv4: InetAddress?,
        timeoutMs: Int = 3_400,
        attempts: Int = 1,
        path: String = "/generate_204",
        minPayloadBytes: Int = 0
    ): ProbeOutcome {
        var last = ProbeOutcome(false, 0L, 0, "No attempt", 1)
        for (attempt in 0 until attempts.coerceAtLeast(1)) {
            val started = System.currentTimeMillis()
            var rawSock: Socket? = null
            var sslSock: SSLSocket? = null
            last = try {
                rawSock = openSocks5Tunnel(proxyPort, host, 443, resolvedIpv4, timeoutMs)
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                sslSock = factory.createSocket(rawSock, host, 443, true) as SSLSocket
                sslSock.soTimeout = timeoutMs
                val params = sslSock.sslParameters
                params.serverNames = listOf(SNIHostName(host))
                sslSock.sslParameters = params
                sslSock.startHandshake()

                val req = "GET $path HTTP/1.1\r\nHost: $host\r\nUser-Agent: ${NetworkClient.USER_AGENT}\r\nAccept-Encoding: identity\r\nConnection: close\r\n\r\n"
                val out = sslSock.outputStream
                out.write(req.toByteArray(Charsets.ISO_8859_1))
                out.flush()

                val bis = BufferedInputStream(sslSock.inputStream, 16_384)
                val lineBuf = StringBuilder(64)
                while (lineBuf.length < 256) {
                    val b = bis.read()
                    if (b == -1 || b == '\n'.code) break
                    if (b != '\r'.code) lineBuf.append(b.toChar())
                }
                val statusLine = lineBuf.toString().trim()
                if (statusLine.isEmpty()) throw EOFException("Empty HTTP")
                val parts = statusLine.split(" ")
                val code = parts.getOrNull(1)?.toIntOrNull() ?: 0
                var payloadOk = true
                if (code in 200..399 && minPayloadBytes > 0) {
                    var totalRead = 0
                    val tmp = ByteArray(8_192)
                    val deadline = System.currentTimeMillis() + timeoutMs.toLong()
                    while (totalRead < minPayloadBytes && System.currentTimeMillis() < deadline) {
                        val n = bis.read(tmp)
                        if (n <= 0) break
                        totalRead += n
                    }
                    payloadOk = totalRead >= minPayloadBytes
                }
                val ms = System.currentTimeMillis() - started
                when {
                    code !in 200..499 -> ProbeOutcome(false, ms, code, "HTTP $code", attempt + 1)
                    !payloadOk -> ProbeOutcome(false, ms, code, "16KB stall", attempt + 1)
                    else -> ProbeOutcome(true, ms, code, null, attempt + 1)
                }
            } catch (t: Throwable) {
                val ms = System.currentTimeMillis() - started
                ProbeOutcome(false, ms, 0, t.javaClass.simpleName + (t.message?.let { ": ${it.take(36)}" } ?: ""), attempt + 1)
            } finally {
                try { sslSock?.close() } catch (_: Throwable) {}
                try { rawSock?.close() } catch (_: Throwable) {}
            }
            if (last.ok) return last
        }
        return last
    }

    fun checkActiveHealth(mediaProbeHost: String? = null): Boolean {
        val port = activePort
        val proc = process
        if (port <= 0 || proc == null || !proc.isAlive) return false
        val ytIp = NothingDpiProxy.resolveHostForProbe("www.youtube.com")
        val gvIp = NothingDpiProxy.resolveHostForProbe("manifest.googlevideo.com")
        val imgIp = NothingDpiProxy.resolveHostForProbe("i.ytimg.com")
        val yt = probeHttpsThroughSocks5(port, "www.youtube.com", ytIp, 3_000, 2)
        if (!yt.ok) return false
        val img = probeHttpsThroughSocks5(
            proxyPort = port,
            host = "i.ytimg.com",
            resolvedIpv4 = imgIp,
            timeoutMs = 3_400,
            attempts = 2,
            path = "/vi/dQw4w9WgXcQ/sddefault.jpg",
            minPayloadBytes = 24_576
        )
        if (!img.ok) return false
        val gv = probeHttpsThroughSocks5(port, "manifest.googlevideo.com", gvIp, 3_000, 2)
        if (!gv.ok) return false
        val nodeHost = NothingDpiProxy.getSmartMediaProbeHost(mediaProbeHost)
        if (nodeHost != "manifest.googlevideo.com") {
            val nodeIp = NothingDpiProxy.resolveHostForProbe(nodeHost)
            val node = probeHttpsThroughSocks5(port, nodeHost, nodeIp, 3_200, 2)
            if (!node.ok) return false
        }
        return true
    }

    suspend fun autoPickBestPreset(
        context: Context,
        netType: String = NothingDpiProxy.currentNetType(),
        excludePresetId: String? = null,
        mediaProbeHost: String? = null,
        onProgress: ((String) -> Unit)? = null
    ): AutoPickResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        init(appCtx)
        val bin = resolveBinary(appCtx)
            ?: return@withContext AutoPickResult(
                preset = null,
                summary = "Ядро libbyedpi.so не найдено в APK",
                success = false
            )

        if (NothingDpiProxy.isVpnActive.value) {
            return@withContext AutoPickResult(
                preset = null,
                summary = "VPN активен — авто-обход на паузе",
                success = false
            )
        }

        if (!healingInFlight.compareAndSet(false, true)) {
            return@withContext AutoPickResult(
                preset = null,
                summary = _healStatusText.value ?: "Подбор стратегии уже выполняется...",
                success = false
            )
        }

        _isHealing.value = true
        val netLabel = if (netType == "mobile") "4G/5G" else "Wi-Fi"
        val emitStatus: (String) -> Unit = { txt ->
            _healStatusText.value = txt
            onProgress?.invoke(txt)
        }

        try {
            val nodeHost = NothingDpiProxy.getSmartMediaProbeHost(mediaProbeHost)
            val nodeShort = nodeHost.substringBefore(".googlevideo.com").take(14)
            emitStatus("Автопилот ($netLabel): подбор обхода...")
            val ytIp = NothingDpiProxy.resolveHostForProbe("www.youtube.com")
            val imgIp = NothingDpiProxy.resolveHostForProbe("i.ytimg.com")
            val gvIp = NothingDpiProxy.resolveHostForProbe("manifest.googlevideo.com")
            val nodeIp = if (nodeHost != "manifest.googlevideo.com") {
                NothingDpiProxy.resolveHostForProbe(nodeHost)
            } else {
                gvIp
            }

            val allOrdered = orderedPresetsForNetwork(netType, AppSettings.getPresetForNetwork(netType))
            val candidates = if (!excludePresetId.isNullOrBlank()) {
                val others = allOrdered.filter { it.id != excludePresetId }
                val excluded = allOrdered.filter { it.id == excludePresetId }
                others + excluded
            } else {
                allOrdered
            }

            data class CandidateEval(
                val preset: ByeDpiPreset,
                val launchErr: String?,
                val yt: ProbeOutcome?,
                val gv: ProbeOutcome?,
                val node: ProbeOutcome?,
                val firstShotClean: Boolean
            )

            var cascadeWinner: CandidateEval? = null
            var manifestWinner: CandidateEval? = null
            var partialWinner: CandidateEval? = null
            val doneCounter = AtomicInteger(0)

            for (batch in candidates.chunked(3)) {
                if (NothingDpiProxy.isVpnActive.value || AppSettings.dpiBypassMode.value == "off") {
                    return@withContext AutoPickResult(null, "Отменено (активен VPN или обход выключен)", false)
                }
                val evals = coroutineScope {
                    batch.map { preset ->
                        async(Dispatchers.IO) {
                            val testPort = allocateFreePort()
                            if (testPort <= 0) {
                                return@async CandidateEval(preset, "Нет порта", null, null, null, false)
                            }
                            val outBuf = StringBuilder()
                            val testProc = launchProcess(bin, testPort, preset.args, outBuf)
                            if (testProc == null) {
                                return@async CandidateEval(preset, lastLaunchError ?: "exec error", null, null, null, false)
                            }
                            try {
                                if (!waitForPortReady(testProc, testPort, 1_600L)) {
                                    val code = try {
                                        if (!testProc.isAlive) "exit=${testProc.exitValue()}" else "timeout port"
                                    } catch (_: Throwable) {
                                        "no port"
                                    }
                                    val msg = outBuf.toString().trim().take(80)
                                    return@async CandidateEval(preset, if (msg.isNotBlank()) "$code ($msg)" else code, null, null, null, false)
                                }
                                val autoCount = preset.args.count { it.startsWith("-A") || it.startsWith("--auto") }
                                val tries = when {
                                    autoCount >= 2 -> 3
                                    autoCount == 1 -> 2
                                    else -> 1
                                }
                                val ytRes = probeHttpsThroughSocks5(testPort, "www.youtube.com", ytIp, 3_000, tries)
                                val imgRes = if (ytRes.ok) {
                                    probeHttpsThroughSocks5(
                                        proxyPort = testPort,
                                        host = "i.ytimg.com",
                                        resolvedIpv4 = imgIp,
                                        timeoutMs = 3_400,
                                        attempts = tries,
                                        path = "/vi/dQw4w9WgXcQ/sddefault.jpg",
                                        minPayloadBytes = 24_576
                                    )
                                } else {
                                    null
                                }
                                val gvRes = if (imgRes?.ok == true) {
                                    probeHttpsThroughSocks5(testPort, "manifest.googlevideo.com", gvIp, 3_000, tries)
                                } else if (ytRes.ok && imgRes != null) {
                                    imgRes
                                } else {
                                    null
                                }
                                val nodeRes = if (imgRes?.ok == true && gvRes?.ok == true) {
                                    if (nodeHost == "manifest.googlevideo.com") gvRes
                                    else probeHttpsThroughSocks5(testPort, nodeHost, nodeIp, 3_200, tries)
                                } else {
                                    null
                                }
                                val n = doneCounter.incrementAndGet()
                                emitStatus("Автопилот ($netLabel): $n/${candidates.size} (${preset.title})...")
                                val cleanFirstShot = ytRes.ok && ytRes.attemptsUsed == 1 && (gvRes?.attemptsUsed ?: 1) == 1
                                CandidateEval(preset, null, ytRes, gvRes, nodeRes, cleanFirstShot)
                            } finally {
                                killProcess(testProc)
                            }
                        }
                    }.awaitAll()
                }

                for (ev in evals) {
                    if (ev.launchErr != null) {
                        recordPresetOutcome(netType, ev.preset.id, ok = false)
                        continue
                    }
                    val yt = ev.yt ?: continue
                    val gv = ev.gv
                    val nd = ev.node
                    if (yt.ok && gv?.ok == true && nd?.ok == true) {
                        if (ev.firstShotClean) {
                            if (NothingDpiProxy.isVpnActive.value || AppSettings.dpiBypassMode.value == "off") {
                                return@withContext AutoPickResult(null, "Отменено (активен VPN)", false)
                            }
                            recordPresetOutcome(netType, ev.preset.id, ok = true)
                            AppSettings.setPresetForNetwork(netType, ev.preset.id, triggerRestart = false)
                            hotSwap(appCtx, ev.preset.id)
                            warmUpLivePort()
                            NothingDpiProxy.clearFailedMediaNode()
                            NetworkClient.evictAllConnections(prewarm = false)
                            YouTubeRepository.resetDirectFailureHint()
                            val msg = "YouTube ${yt.ms} мс · Видео OK (${nd.ms} мс) · ${ev.preset.title}"
                            NetworkClient.log("Автопилот ($netLabel) 1-SHOT ГОТОВ: $msg")
                            return@withContext AutoPickResult(ev.preset, msg, true)
                        } else if (cascadeWinner == null || yt.ms < (cascadeWinner.yt?.ms ?: Long.MAX_VALUE)) {
                            cascadeWinner = ev
                        }
                    } else {
                        recordPresetOutcome(netType, ev.preset.id, ok = false)
                    }
                    if (yt.ok && gv?.ok == true && (manifestWinner == null || gv.ms < (manifestWinner.gv?.ms ?: Long.MAX_VALUE))) {
                        manifestWinner = ev
                    }
                    if (yt.ok && (partialWinner == null || yt.ms < (partialWinner.yt?.ms ?: Long.MAX_VALUE))) {
                        partialWinner = ev
                    }
                }
            }

            val bestFallback = cascadeWinner ?: manifestWinner ?: partialWinner
            if (bestFallback != null && !NothingDpiProxy.isVpnActive.value && AppSettings.dpiBypassMode.value != "off") {
                val yt = bestFallback.yt!!
                val fullyOk = bestFallback.gv?.ok == true
                recordPresetOutcome(netType, bestFallback.preset.id, ok = fullyOk)
                AppSettings.setPresetForNetwork(netType, bestFallback.preset.id, triggerRestart = false)
                hotSwap(appCtx, bestFallback.preset.id)
                warmUpLivePort()
                NetworkClient.evictAllConnections(prewarm = false)
                YouTubeRepository.resetDirectFailureHint()
                val msg = if (bestFallback.node?.ok == true) {
                    "YouTube ${yt.ms} мс · Видео OK · ${bestFallback.preset.title}"
                } else if (fullyOk) {
                    "YouTube ${yt.ms} мс · Видео OK, узел $nodeShort медленный · ${bestFallback.preset.title}"
                } else {
                    "YouTube ${yt.ms} мс · Видео ограничено · ${bestFallback.preset.title}"
                }
                NetworkClient.log("Автопилот ($netLabel) выбран: $msg")
                return@withContext AutoPickResult(bestFallback.preset, msg, fullyOk)
            }

            AutoPickResult(
                preset = null,
                summary = "На текущей сети ($netLabel) обход не пробился — включи VPN",
                success = false
            )
        } finally {
            _isHealing.value = false
            _healStatusText.value = null
            healingInFlight.set(false)
        }
    }

    private fun allocateFreePort(): Int {
        return try {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
        } catch (_: Throwable) {
            0
        }
    }

    private fun launchProcess(
        bin: File,
        port: Int,
        extraArgs: List<String>,
        outCapture: StringBuilder? = null
    ): Process? {
        return try {
            val cmd = ArrayList<String>(5 + extraArgs.size).apply {
                add(bin.absolutePath)
                add("-i")
                add("127.0.0.1")
                add("-p")
                add(port.toString())
                addAll(extraArgs)
            }
            val proc = ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .start()
            Thread({
                try {
                    BufferedReader(InputStreamReader(proc.inputStream)).use { br ->
                        var logged = 0
                        while (true) {
                            val line = br.readLine() ?: break
                            if (outCapture != null && outCapture.length < 240 && line.isNotBlank()) {
                                if (outCapture.isNotEmpty()) outCapture.append(" | ")
                                outCapture.append(line.trim())
                            }
                            if (logged < 3 && line.isNotBlank()) {
                                NetworkClient.log("ciadpi: ${line.take(90)}")
                                logged++
                            }
                        }
                    }
                } catch (_: Throwable) {
                }
            }, "ByeDpi-Log").apply {
                isDaemon = true
                start()
            }
            proc
        } catch (t: Throwable) {
            lastLaunchError = "${t.javaClass.simpleName}: ${t.message?.take(70) ?: "exec failed"}"
            NetworkClient.log("Ошибка запуска ByeDPI: $lastLaunchError")
            null
        }
    }

    private fun waitForPortReady(proc: Process, port: Int, maxWaitMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + maxWaitMs
        while (System.currentTimeMillis() < deadline) {
            if (!proc.isAlive) return false
            try {
                Socket().use { s ->
                    s.connect(InetSocketAddress("127.0.0.1", port), 120)
                    return true
                }
            } catch (_: Throwable) {
            }
            try {
                Thread.sleep(35L)
            } catch (_: InterruptedException) {
                return false
            }
        }
        return false
    }

    private fun killProcess(proc: Process) {
        try {
            proc.destroy()
            if (!proc.waitFor(150L, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly()
            }
        } catch (_: Throwable) {
            try {
                proc.destroyForcibly()
            } catch (_: Throwable) {
            }
        }
    }
}
