package com.nothingtube.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit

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
            id = "auto_smart",
            title = "Умный Auto",
            desc = "Disorder + автопереключение на TLSRec при сбросе",
            args = listOf("--disorder", "1", "--auto=torst", "--tlsrec", "1+s")
        ),
        ByeDpiPreset(
            id = "disoob_sni",
            title = "DisOOB SNI",
            desc = "Disorder + OOB внутри SNI + TLSRec (строгий ТСПУ)",
            args = listOf("--disoob", "1+s", "--tlsrec", "1+s", "--auto=torst", "--disorder", "1")
        ),
        ByeDpiPreset(
            id = "fake_ttl8",
            title = "Fake TTL 8",
            desc = "Фейковый TLS-пакет (TTL 8) + Disorder + TLSRec",
            args = listOf("--fake", "-1", "--ttl", "8", "--disorder", "1", "--tlsrec", "1+s")
        ),
        ByeDpiPreset(
            id = "fake_ttl5",
            title = "Fake TTL 5",
            desc = "Фейковый пакет (TTL 5) + OOB + TLSRec (для 4G/LTE)",
            args = listOf("--fake", "-1", "--ttl", "5", "--oob", "1", "--tlsrec", "3+s")
        ),
        ByeDpiPreset(
            id = "oob_split",
            title = "OOB + Split",
            desc = "Срочный байт TCP OOB + сплит + HTTP-модификация",
            args = listOf("--oob", "1", "--split", "2", "--tlsrec", "1+s", "--mod-http=h,d")
        ),
        ByeDpiPreset(
            id = "disorder_sni",
            title = "Disorder SNI",
            desc = "Чистый Disorder + Split вокруг SNI без фейков",
            args = listOf("--disorder", "3+s", "--split", "1+s", "--tlsrec", "1+s")
        ),
        ByeDpiPreset(
            id = "fake_md5",
            title = "Fake MD5Sig",
            desc = "Фейк с невалидной TCP MD5-подписью + Disorder",
            args = listOf("--fake", "-1", "--md5sig", "--disorder", "1", "--tlsrec", "1+s")
        )
    )

    @Volatile
    var activePort: Int = 0
        private set

    @Volatile
    var activePresetId: String? = null
        private set

    @Volatile
    private var process: Process? = null

    fun findPreset(id: String): ByeDpiPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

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
        val cur = process
        if (cur != null && cur.isAlive && activePort > 0 && activePresetId == preset.id) {
            return activePort
        }
        stop()
        val bin = resolveBinary(context) ?: return 0
        val port = allocateFreePort()
        if (port <= 0) return 0
        val proc = launchProcess(bin, port, preset.args) ?: return 0
        if (!waitForPortReady(proc, port, 800L)) {
            killProcess(proc)
            NetworkClient.log("ByeDPI ядро не смогло открыть порт $port (${preset.title})")
            return 0
        }
        process = proc
        activePort = port
        activePresetId = preset.id
        NetworkClient.log("ByeDPI ядро запущено: 127.0.0.1:$port (${preset.title})")
        return port
    }

    @Synchronized
    fun stop() {
        val cur = process
        process = null
        activePort = 0
        activePresetId = null
        if (cur != null) {
            killProcess(cur)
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

        var partialWinner: Pair<ByeDpiPreset, Long>? = null
        val ipv4Dns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val all = Dns.SYSTEM.lookup(hostname)
                val v4 = all.filterIsInstance<Inet4Address>()
                return if (v4.isNotEmpty()) v4 + all.filter { it !is Inet4Address } else all
            }
        }

        for ((idx, preset) in presets.withIndex()) {
            onProgress("Проверка ${idx + 1}/${presets.size}: ${preset.title}...")
            val testPort = allocateFreePort()
            if (testPort <= 0) continue
            val testProc = launchProcess(bin, testPort, preset.args) ?: continue
            val pool = ConnectionPool(2, 10, TimeUnit.SECONDS)
            try {
                if (!waitForPortReady(testProc, testPort, 650L)) continue
                val client = OkHttpClient.Builder()
                    .dns(ipv4Dns)
                    .connectionPool(pool)
                    .proxy(Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", testPort)))
                    .connectTimeout(2500, TimeUnit.MILLISECONDS)
                    .readTimeout(3200, TimeUnit.MILLISECONDS)
                    .callTimeout(4200, TimeUnit.MILLISECONDS)
                    .retryOnConnectionFailure(false)
                    .build()

                val ytStart = System.currentTimeMillis()
                val ytOk = try {
                    val req = Request.Builder()
                        .url("https://www.youtube.com/generate_204")
                        .header("User-Agent", NetworkClient.USER_AGENT)
                        .get()
                        .build()
                    client.newCall(req).execute().use { it.code in 200..399 }
                } catch (_: Throwable) {
                    false
                }
                val ytMs = System.currentTimeMillis() - ytStart
                if (!ytOk) continue

                if (partialWinner == null || ytMs < partialWinner.second) {
                    partialWinner = preset to ytMs
                }

                val gvStart = System.currentTimeMillis()
                val gvOk = try {
                    val req = Request.Builder()
                        .url("https://redirector.googlevideo.com/generate_204")
                        .header("User-Agent", NetworkClient.USER_AGENT)
                        .get()
                        .build()
                    client.newCall(req).execute().use { it.code in 200..499 }
                } catch (_: Throwable) {
                    false
                }
                val gvMs = System.currentTimeMillis() - gvStart
                if (gvOk) {
                    AppSettings.setNativeDpiPreset(preset.id)
                    AppSettings.setDpiBypassMode("native_byedpi")
                    val msg = "YouTube ${ytMs} мс • Видео OK (${gvMs} мс) • ${preset.title}"
                    NetworkClient.log("Автоподбор ByeDPI: $msg")
                    return@withContext AutoPickResult(preset, msg, true)
                }
            } finally {
                try {
                    pool.evictAll()
                } catch (_: Throwable) {
                }
                killProcess(testProc)
            }
        }

        if (partialWinner != null) {
            val (p, ytMs) = partialWinner
            AppSettings.setNativeDpiPreset(p.id)
            AppSettings.setDpiBypassMode("native_byedpi")
            val msg = "YouTube ${ytMs} мс • Видео БЛОК (${p.title})"
            NetworkClient.log("Автоподбор ByeDPI (частично): $msg")
            return@withContext AutoPickResult(p, msg, true)
        }

        AutoPickResult(
            preset = null,
            summary = "Стратегия не пробила сеть (${presets.size} проверено) — используй VPN",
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

    private fun launchProcess(bin: File, port: Int, extraArgs: List<String>): Process? {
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
                            if (logged < 3 && line.isNotBlank() && (line.contains("error", true) || line.contains("invalid", true) || line.contains("fail", true))) {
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
            NetworkClient.log("Ошибка запуска ByeDPI: ${t.javaClass.simpleName}: ${t.message}")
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
