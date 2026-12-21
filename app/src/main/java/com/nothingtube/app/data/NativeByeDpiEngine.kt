package com.nothingtube.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class ByeDpiPreset(
    val id: String,
    val title: String,
    val desc: String,
    val args: List<String>
)

data class AutoPickResult(
    val preset: ByeDpiPreset?,
    val summary: String,
    val success: Boolean
)

object NativeByeDpiEngine {
    val presets: List<ByeDpiPreset> = listOf(
        ByeDpiPreset(
            id = "best_13_13",
            title = "Турбо 13/13",
            desc = "Основная стратегия (-r5+s -s25+s -a1 -At,r,s,c -s50 -r5+s -s50+s -a1)",
            args = listOf("-r5+s", "-s25+s", "-a1", "-At,r,s,c", "-s50", "-r5+s", "-s50+s", "-a1")
        ),
        ByeDpiPreset(
            id = "split_ladder_13",
            title = "Лесенка Split",
            desc = "Disorder + частая нарезка SNI от +1 до +30 (-d1 -s1+s...-s30+s -a1)",
            args = listOf("-d1", "-s1+s", "-s3+s", "-s6+s", "-s9+s", "-s12+s", "-s15+s", "-s20+s", "-s30+s", "-a1")
        ),
        ByeDpiPreset(
            id = "disorder_ladder_13",
            title = "Disorder-микс",
            desc = "Комбинация Disorder и Split по всему SNI (-d1 -s1+s -d6+s...-s30+s -a1)",
            args = listOf("-d1", "-s1+s", "-s2+s", "-s3+s", "-d6+s", "-s12+s", "-d14+s", "-s20+s", "-d24+s", "-s30+s", "-a1")
        ),
        ByeDpiPreset(
            id = "disorder_wide_13",
            title = "Широкий Dis",
            desc = "Широкая нарезка Disorder/Split до +35 (-d1 -s1+s -d3+s...-d35+s -a1)",
            args = listOf("-d1", "-s1+s", "-d3+s", "-s6+s", "-d9+s", "-s12+s", "-d15+s", "-s20+s", "-d25+s", "-s30+s", "-d35+s", "-a1")
        ),
        ByeDpiPreset(
            id = "oob_fake_google",
            title = "OOB + Fake",
            desc = "OOB + TLSRec от конца SNI + авто-фейк google.com (-o1 -r-5+se -a1...)",
            args = listOf("-o1", "-r-5+se", "-a1", "-At,r,s,c", "-d1", "-n", "google.com", "-Qr", "-f-1", "-a1")
        ),
        ByeDpiPreset(
            id = "tls_multi",
            title = "Multi TLSRec",
            desc = "Многосекционная нарезка TLS-записей + Split вокруг SNI",
            args = listOf("-r", "1+s", "-r", "3+s", "-r", "5+s", "-s", "1+s")
        ),
        ByeDpiPreset(
            id = "oob_tls",
            title = "OOB + TLSRec",
            desc = "Срочный байт TCP OOB + двойная нарезка TLS-записи",
            args = listOf("-o", "1", "-r", "1+s", "-r", "3+s")
        ),
        ByeDpiPreset(
            id = "fake_sni_ttl5",
            title = "Fake SNI TTL5",
            desc = "Фейковый TLS с подменой SNI (TTL 5) + OOB + TLSRec",
            args = listOf("-f", "-1", "-t", "5", "-n", "www.google.com", "-o", "1", "-r", "1+s")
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
    fun start(context: Context, presetId: String): Int {
        val preset = findPreset(presetId)
        val customNow = if (preset.id == "custom") AppSettings.nativeDpiCustomArgs.value.trim() else ""
        val cur = process
        if (cur != null && cur.isAlive && activePort > 0 && activePresetId == preset.id && activeCustomArgsSnapshot == customNow) {
            return activePort
        }
        stop()
        lastLaunchError = null
        val bin = resolveBinary(context) ?: run {
            lastLaunchError = "libbyedpi.so не найден в APK"
            return 0
        }
        val port = allocateFreePort()
        if (port <= 0) {
            lastLaunchError = "Не удалось выделить локальный порт"
            return 0
        }
        val outLog = StringBuilder()
        val proc = launchProcess(bin, port, preset.args, outLog) ?: return 0
        if (!waitForPortReady(proc, port, 1_100L)) {
            val codeStr = try {
                if (!proc.isAlive) "exit=${proc.exitValue()}" else "порт не открылся"
            } catch (_: Throwable) {
                "сбой старта"
            }
            val detail = outLog.toString().trim().take(120)
            killProcess(proc)
            lastLaunchError = if (detail.isNotBlank()) "$codeStr: $detail" else codeStr
            NetworkClient.log("ByeDPI ядро ошибка ($codeStr): $detail")
            return 0
        }
        process = proc
        activePort = port
        activePresetId = preset.id
        activeCustomArgsSnapshot = customNow
        NetworkClient.log("ByeDPI ядро запущено: 127.0.0.1:$port (${preset.title})")
        return port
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
        val error: String?
    )

    private fun probeHttpsThroughSocks5(
        proxyPort: Int,
        host: String,
        resolvedIpv4: InetAddress?,
        timeoutMs: Int = 4_000,
        attempts: Int = 1
    ): ProbeOutcome {
        var last = ProbeOutcome(false, 0L, 0, "No attempt")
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

                val req = "GET /generate_204 HTTP/1.1\r\nHost: $host\r\nUser-Agent: ${NetworkClient.USER_AGENT}\r\nConnection: close\r\n\r\n"
                val out = sslSock.outputStream
                out.write(req.toByteArray(Charsets.ISO_8859_1))
                out.flush()

                val reader = BufferedReader(InputStreamReader(BufferedInputStream(sslSock.inputStream), Charsets.ISO_8859_1))
                val statusLine = reader.readLine() ?: throw EOFException("Empty HTTP")
                val parts = statusLine.split(" ")
                val code = parts.getOrNull(1)?.toIntOrNull() ?: 0
                val ms = System.currentTimeMillis() - started
                ProbeOutcome(code in 200..499, ms, code, if (code in 200..499) null else "HTTP $code")
            } catch (t: Throwable) {
                val ms = System.currentTimeMillis() - started
                ProbeOutcome(false, ms, 0, t.javaClass.simpleName + (t.message?.let { ": ${it.take(36)}" } ?: ""))
            } finally {
                try { sslSock?.close() } catch (_: Throwable) {}
                try { rawSock?.close() } catch (_: Throwable) {}
            }
            if (last.ok) return last
        }
        return last
    }

    private fun resolveIpv4(host: String): InetAddress? {
        return try {
            val all = InetAddress.getAllByName(host)
            all.firstOrNull { it is Inet4Address } ?: all.firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun autoPickBestPreset(
        context: Context,
        onProgress: (String) -> Unit
    ): AutoPickResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val bin = resolveBinary(appCtx)
            ?: return@withContext AutoPickResult(
                preset = null,
                summary = "Бинарник libbyedpi.so не найден (нужна сборка через GitHub Actions)",
                success = false
            )

        NothingDpiProxy.refreshNetworkState()
        if (NothingDpiProxy.isVpnActive.value && AppSettings.dpiAutoVpn.value) {
            return@withContext AutoPickResult(
                preset = null,
                summary = "Выключи VPN на время автоподбора стратегии для этой сети",
                success = false
            )
        }

        onProgress("Проверка стратегий...")
        val ytIp = resolveIpv4("www.youtube.com")
        val gvIp = resolveIpv4("manifest.googlevideo.com")

        val candidates = buildList {
            val customRaw = AppSettings.nativeDpiCustomArgs.value.trim()
            if (customRaw.isNotBlank() && parseCustomArgs(customRaw).isNotEmpty()) {
                add(findPreset("custom"))
            }
            addAll(presets)
        }

        data class CandidateEval(
            val preset: ByeDpiPreset,
            val launchErr: String?,
            val yt: ProbeOutcome?,
            val gv: ProbeOutcome?
        )

        var partialWinner: CandidateEval? = null
        var firstLaunchErr: String? = null
        var launchOkCount = 0
        val doneCounter = AtomicInteger(0)

        val batches = candidates.chunked(3)
        for (batch in batches) {
            val evals = coroutineScope {
                batch.map { preset ->
                    async(Dispatchers.IO) {
                        val testPort = allocateFreePort()
                        if (testPort <= 0) {
                            return@async CandidateEval(preset, "Нет порта", null, null)
                        }
                        val outBuf = StringBuilder()
                        val testProc = launchProcess(bin, testPort, preset.args, outBuf)
                        if (testProc == null) {
                            return@async CandidateEval(preset, lastLaunchError ?: "exec error", null, null)
                        }
                        try {
                            if (!waitForPortReady(testProc, testPort, 1_000L)) {
                                val code = try {
                                    if (!testProc.isAlive) "exit=${testProc.exitValue()}" else "timeout port"
                                } catch (_: Throwable) {
                                    "no port"
                                }
                                val msg = outBuf.toString().trim().take(80)
                                val err = if (msg.isNotBlank()) "$code ($msg)" else code
                                return@async CandidateEval(preset, err, null, null)
                            }
                            val hasAuto = preset.args.any { it.startsWith("-A") || it.startsWith("--auto") }
                            val tries = if (hasAuto) 2 else 1
                            val ytRes = probeHttpsThroughSocks5(testPort, "www.youtube.com", ytIp, 4_200, tries)
                            val gvRes = if (ytRes.ok) {
                                probeHttpsThroughSocks5(testPort, "manifest.googlevideo.com", gvIp, 4_200, tries)
                            } else {
                                null
                            }
                            val n = doneCounter.incrementAndGet()
                            onProgress("Проверка $n/${candidates.size}: ${preset.title}...")
                            CandidateEval(preset, null, ytRes, gvRes)
                        } finally {
                            killProcess(testProc)
                        }
                    }
                }.awaitAll()
            }

            for (ev in evals) {
                if (ev.launchErr != null) {
                    if (firstLaunchErr == null) firstLaunchErr = ev.launchErr
                    NetworkClient.log("Автоподбор [${ev.preset.title}]: запуск ERR ${ev.launchErr}")
                    continue
                }
                launchOkCount++
                val yt = ev.yt ?: continue
                val gv = ev.gv
                NetworkClient.log(
                    "Автоподбор [${ev.preset.title}]: YT=${if (yt.ok) "OK(${yt.ms}мс)" else yt.error} • GV=${when {
                        gv == null -> "—"
                        gv.ok -> "OK(${gv.ms}мс)"
                        else -> gv.error
                    }}"
                )
                if (yt.ok && gv?.ok == true) {
                    AppSettings.setNativeDpiPreset(ev.preset.id)
                    AppSettings.setDpiBypassMode("native_byedpi")
                    val msg = "YouTube ${yt.ms} мс • Видео OK (${gv.ms} мс) • ${ev.preset.title}"
                    NetworkClient.log("Автоподбор ByeDPI ПОБЕДА: $msg")
                    return@withContext AutoPickResult(ev.preset, msg, true)
                }
                if (yt.ok && (partialWinner == null || yt.ms < (partialWinner.yt?.ms ?: Long.MAX_VALUE))) {
                    partialWinner = ev
                }
            }

            if (launchOkCount == 0 && firstLaunchErr != null) {
                return@withContext AutoPickResult(
                    preset = null,
                    summary = "Ошибка запуска ядра ciadpi: $firstLaunchErr",
                    success = false
                )
            }
        }

        if (partialWinner != null) {
            val yt = partialWinner.yt!!
            val gvErr = partialWinner.gv?.error?.substringBefore(":") ?: "Timeout"
            AppSettings.setNativeDpiPreset(partialWinner.preset.id)
            AppSettings.setDpiBypassMode("native_byedpi")
            val msg = "YouTube ${yt.ms} мс • Видео БЛОК ($gvErr) • ${partialWinner.preset.title}"
            NetworkClient.log("Автоподбор ByeDPI (частично): $msg")
            return@withContext AutoPickResult(partialWinner.preset, msg, true)
        }

        AutoPickResult(
            preset = null,
            summary = "Стратегии не пробили сеть (см. Dev -> ЛОГИ)",
            success = false
        )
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
                Thread.sleep(30L)
            } catch (_: InterruptedException) {
                return false
            }
        }
        return proc.isAlive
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
