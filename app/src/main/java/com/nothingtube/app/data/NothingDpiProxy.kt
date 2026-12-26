package com.nothingtube.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.LruCache
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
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
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketAddress
import java.net.URI
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

object NothingDpiProxy {
    private val autoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var configuredMode: String = "off"

    @Volatile
    private var autoVpnEnabled: Boolean = true

    @Volatile
    private var activeMode: String = "off"

    @Volatile
    private var loginBypassPaused: Boolean = false

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    var localPort: Int = 0
        private set

    @Volatile
    private var callbackRegistered: Boolean = false

    @Volatile
    private var lastNetworkSignature: String = ""

    @Volatile
    private var lastAppliedWebViewRule: String? = null

    @Volatile
    private var lastNetResetLogMs: Long = 0L

    @Volatile
    private var verifyJob: Job? = null

    private val consecutiveFailures = AtomicInteger(0)
    private val lastAutoHealAtMs = AtomicLong(0L)

    private val _isVpnActive = MutableStateFlow(false)
    val isVpnActive: StateFlow<Boolean> = _isVpnActive.asStateFlow()

    private val _networkType = MutableStateFlow("wifi")
    val networkType: StateFlow<String> = _networkType.asStateFlow()

    private val _effectiveMode = MutableStateFlow("off")
    val effectiveMode: StateFlow<String> = _effectiveMode.asStateFlow()

    private val _isLoginDpiPaused = MutableStateFlow(false)
    val isLoginDpiPaused: StateFlow<Boolean> = _isLoginDpiPaused.asStateFlow()

    private val dnsCache = LruCache<String, Pair<InetAddress, Long>>(300)
    private const val DNS_TTL_MS = 600_000L

    @Volatile
    private var lastObservedMediaNode: String? = null

    @Volatile
    private var lastFailedMediaNode: String? = null

    @Volatile
    private var preferDohForTargets: Boolean = false

    fun recordObservedMediaNode(host: String) {
        val low = host.lowercase(Locale.US)
        if (low.endsWith(".googlevideo.com") && low.contains("---sn-")) {
            lastObservedMediaNode = low
        }
    }

    fun clearFailedMediaNode() {
        lastFailedMediaNode = null
    }

    fun getSmartMediaProbeHost(preferredHost: String? = null): String {
        val pref = preferredHost?.lowercase(Locale.US)?.takeIf {
            it.endsWith(".googlevideo.com") && it.contains("---sn-")
        }
        return pref
            ?: lastFailedMediaNode
            ?: lastObservedMediaNode
            ?: "redirector.googlevideo.com"
    }

    private val pool = java.util.concurrent.ThreadPoolExecutor(
        0,
        512,
        15L,
        java.util.concurrent.TimeUnit.SECONDS,
        java.util.concurrent.SynchronousQueue<Runnable>(),
        java.util.concurrent.ThreadFactory { r ->
            Thread(r, "NothingDpiProxy").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY
            }
        },
        java.util.concurrent.RejectedExecutionHandler { r, _ ->
            Thread(r, "NothingDpiProxy-Overflow").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY
            }.start()
        }
    )

    private val sniTargets = listOf(
        "googlevideo.com",
        "youtube.com",
        "youtube-nocookie.com",
        "ytimg.com",
        "ggpht.com",
        "youtu.be",
        "googleapis.com",
        "google.com",
        "googleusercontent.com",
        "gstatic.com",
        "gvt1.com",
        "gvt2.com"
    )

    private val prewarmHosts = listOf(
        "www.youtube.com",
        "m.youtube.com",
        "youtubei.googleapis.com",
        "i.ytimg.com",
        "yt3.ggpht.com",
        "manifest.googlevideo.com"
    )

    private val sniBypassHosts = listOf(
        "accounts.google.com",
        "myaccount.google.com"
    )

    private val sniTargetCache = LruCache<String, Boolean>(256)

    private fun isSniTargetHost(host: String): Boolean {
        if (host.isBlank()) return false
        sniTargetCache.get(host)?.let { return it }
        val low = host.lowercase(Locale.US)
        val res = if (sniBypassHosts.any { target -> low == target || low.endsWith(".$target") }) {
            false
        } else {
            sniTargets.any { target -> low == target || low.endsWith(".$target") }
        }
        sniTargetCache.put(host, res)
        return res
    }

    fun currentNetType(): String = _networkType.value

    fun networkLabel(netType: String = _networkType.value): String = when (netType) {
        "mobile" -> "4G / 5G"
        "wifi" -> "Wi-Fi"
        else -> "Сеть"
    }

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        NativeByeDpiEngine.init(ctx)
        _isVpnActive.value = detectVpnActive(ctx)
        _networkType.value = detectPhysicalNetworkType(ctx)
        lastNetworkSignature = currentNetworkSignature(ctx)
        registerNetworkWatcher(ctx)
        recomputeEffectiveMode(networkChanged = false, netTypeChanged = false)
        prewarmDnsAsync()
    }

    private fun prewarmDnsAsync() {
        for (h in prewarmHosts) {
            pool.execute { resolveHostFast(h) }
        }
    }

    fun setAutoVpn(enabled: Boolean) {
        autoVpnEnabled = enabled
        refreshNetworkState()
    }

    fun applyMode(mode: String) {
        configuredMode = if (mode == "off") "off" else "native_byedpi"
        refreshNetworkState()
    }

    fun setLoginBypassPaused(paused: Boolean) {
        if (loginBypassPaused == paused) return
        loginBypassPaused = paused
        _isLoginDpiPaused.value = paused
        recomputeEffectiveMode(networkChanged = false, netTypeChanged = false)
    }

    fun onNativePresetChanged(presetId: String) {
        if (activeMode == "native_byedpi" && !_isVpnActive.value) {
            val ctx = appContext ?: return
            autoScope.launch {
                NativeByeDpiEngine.hotSwap(ctx, presetId)
                NetworkClient.evictAllConnections(prewarm = false)
            }
        }
    }

    fun onAppResumed() {
        autoScope.launch {
            refreshNetworkState(forceReset = false)
            if (activeMode == "native_byedpi" && !_isVpnActive.value && NativeByeDpiEngine.getRunningPort() <= 0) {
                val ctx = appContext
                if (ctx != null) {
                    val preset = AppSettings.getPresetForNetwork(_networkType.value)
                    NativeByeDpiEngine.hotSwap(ctx, preset)
                    NetworkClient.evictAllConnections(prewarm = true)
                    YouTubeRepository.clearStreamCache()
                    NetworkClient.log("Ядро ByeDPI восстановлено после возврата из фона")
                }
            }
        }
    }

    fun clearDnsCache() {
        dnsCache.evictAll()
        NetworkClient.log("DPI: DNS-кэш очищен")
    }

    fun getDnsCacheSize(): Int = dnsCache.size()

    fun resolveHostForProbe(host: String): InetAddress? = resolveHostFast(host)

    private fun detectPhysicalNetworkType(ctx: Context): String {
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "wifi"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val active = cm.activeNetwork
                val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
                if (activeCaps != null && !activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                    if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    ) return "wifi"
                    if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "mobile"
                }
                @Suppress("DEPRECATION")
                val nonVpnCaps = cm.allNetworks.mapNotNull { cm.getNetworkCapabilities(it) }
                    .filter { !it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) }
                if (nonVpnCaps.any {
                        it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                            it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    }
                ) return "wifi"
                if (nonVpnCaps.any { it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) }) return "mobile"
                "wifi"
            } else {
                "wifi"
            }
        } catch (_: Throwable) {
            "wifi"
        }
    }

    private fun currentNetworkSignature(ctx: Context): String {
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return ""
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val active = cm.activeNetwork
                val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
                val activeHandle = active?.networkHandle ?: 0L
                val hasWifi = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                val hasCell = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
                val hasVpn = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
                @Suppress("DEPRECATION")
                val vpnHandles = cm.allNetworks
                    .filter { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }
                    .map { it.networkHandle }
                    .sorted()
                    .joinToString(",")
                "$activeHandle|$hasWifi|$hasCell|$hasVpn|$vpnHandles"
            } else {
                ""
            }
        } catch (_: Throwable) {
            ""
        }
    }

    fun refreshNetworkState(forceReset: Boolean = false) {
        val ctx = appContext
        var netChanged = forceReset
        var typeChanged = false
        if (ctx != null) {
            val prevVpn = _isVpnActive.value
            val nowVpn = detectVpnActive(ctx)
            _isVpnActive.value = nowVpn

            val prevType = _networkType.value
            val nowType = detectPhysicalNetworkType(ctx)
            if (nowType != prevType) {
                _networkType.value = nowType
                typeChanged = true
            }

            val newSig = currentNetworkSignature(ctx)
            if (nowVpn != prevVpn || typeChanged || (newSig.isNotEmpty() && lastNetworkSignature.isNotEmpty() && newSig != lastNetworkSignature)) {
                netChanged = true
            }
            if (newSig.isNotEmpty()) {
                lastNetworkSignature = newSig
            }
        }
        recomputeEffectiveMode(networkChanged = netChanged, netTypeChanged = typeChanged)
    }

    private fun recomputeEffectiveMode(networkChanged: Boolean = false, netTypeChanged: Boolean = false) {
        val vpn = _isVpnActive.value
        val netType = _networkType.value
        val target = when {
            loginBypassPaused -> "off"
            configuredMode == "off" -> "off"
            autoVpnEnabled && vpn -> "off"
            else -> "native_byedpi"
        }
        val modeChanged = target != activeMode
        activeMode = target
        _effectiveMode.value = target

        var desiredWebViewRule = "off"
        if (target == "native_byedpi") {
            val ctx = appContext
            val desiredPreset = AppSettings.getPresetForNetwork(netType)
            if (ctx != null) {
                autoScope.launch {
                    NativeByeDpiEngine.hotSwap(ctx, desiredPreset)
                }
            }
            val httpPort = ensureServerStarted()
            if (httpPort > 0) desiredWebViewRule = "http://127.0.0.1:$httpPort"

            if (modeChanged || netTypeChanged || networkChanged) {
                scheduleBackgroundVerifyAndHeal(netType, reason = when {
                    netTypeChanged -> "Смена сети на ${networkLabel(netType)}"
                    modeChanged -> "Старт автопилота (${networkLabel(netType)})"
                    else -> "Обновление сети (${networkLabel(netType)})"
                })
            }
        } else {
            verifyJob?.cancel()
            verifyJob = null
            consecutiveFailures.set(0)
            NativeByeDpiEngine.stop()
            if (serverSocket != null) stopServer()
            desiredWebViewRule = "off"
        }

        if (modeChanged || networkChanged || netTypeChanged) {
            preferDohForTargets = false
            dnsCache.evictAll()
            NetworkClient.evictAllConnections(prewarm = true)
            YouTubeRepository.clearStreamCache()
            InnerTubeFallback.lastWorkingProfileLabel = null
            if (modeChanged && configuredMode != "off") {
                NetworkClient.log(
                    if (vpn) "VPN активен -> Автопилот на паузе"
                    else "Без VPN (${networkLabel(netType)}) -> Автопилот включён"
                )
            } else if (netTypeChanged && !vpn && configuredMode != "off") {
                val pTitle = NativeByeDpiEngine.findPreset(AppSettings.getPresetForNetwork(netType)).title
                NetworkClient.log("Сеть -> ${networkLabel(netType)} • профиль $pTitle")
            } else if (networkChanged) {
                val now = System.currentTimeMillis()
                if (now - lastNetResetLogMs >= 1_500L) {
                    lastNetResetLogMs = now
                    NetworkClient.log("Сеть/VPN изменилась -> сброс пулов соединений и DNS")
                }
            }
        }
        if (lastAppliedWebViewRule != desiredWebViewRule) {
            lastAppliedWebViewRule = desiredWebViewRule
            applyWebViewProxyRule(desiredWebViewRule)
        }
    }

    private fun scheduleBackgroundVerifyAndHeal(netType: String, reason: String) {
        val ctx = appContext ?: return
        verifyJob?.cancel()
        verifyJob = autoScope.launch {
            delay(950L)
            var waitLoops = 0
            while (NativeByeDpiEngine.getRunningPort() <= 0 && waitLoops < 6) {
                delay(250L)
                waitLoops++
            }
            if (_isVpnActive.value || activeMode != "native_byedpi") return@launch
            if (NativeByeDpiEngine.getRunningPort() > 0 && NativeByeDpiEngine.checkActiveHealth()) {
                consecutiveFailures.set(0)
                val title = NativeByeDpiEngine.activePresetTitle.value
                NetworkClient.log("$reason: стратегия «$title» работает OK")
                return@launch
            }
            if (_isVpnActive.value || activeMode != "native_byedpi") return@launch
            NetworkClient.log("$reason: текущая стратегия не пробила сеть -> фоновый подбор")
            lastAutoHealAtMs.set(System.currentTimeMillis())
            val res = NativeByeDpiEngine.autoPickBestPreset(
                context = ctx,
                netType = _networkType.value,
                excludePresetId = NativeByeDpiEngine.activePresetId
            )
            if (res.success && res.preset != null) {
                DpiAutoReconnect.notifyExternalReconnect(res.preset.title)
            }
            consecutiveFailures.set(0)
        }
    }

    private fun onProxyConnectionSuccess() {
        if (consecutiveFailures.get() != 0) {
            consecutiveFailures.set(0)
        }
    }

    fun reportVideo16kStall(host: String) {
        if (activeMode != "native_byedpi" || _isVpnActive.value || loginBypassPaused) return
        val clean = host.trim().lowercase(Locale.US)
        if (clean.isBlank() || !clean.contains("googlevideo.com")) return
        NetworkClient.log("DPI: подтверждён блок 16КБ на $clean — меняем стратегию")
        onProxyConnectionFailure(clean, immediate = true)
    }

    private fun onProxyConnectionFailure(host: String, immediate: Boolean = false) {
        if (activeMode != "native_byedpi" || _isVpnActive.value || loginBypassPaused) return
        val fails = consecutiveFailures.incrementAndGet()
        if (!immediate && fails < 3) return
        val now = System.currentTimeMillis()
        val prev = lastAutoHealAtMs.get()
        if (now - prev < 20_000L) return
        if (!lastAutoHealAtMs.compareAndSet(prev, now)) return
        consecutiveFailures.set(0)

        val lowHost = host.lowercase(Locale.US)
        if (lowHost.endsWith(".googlevideo.com") && lowHost.contains("---sn-")) {
            lastFailedMediaNode = lowHost
        }
        val ctx = appContext ?: return
        val curNet = _networkType.value
        val curPreset = NativeByeDpiEngine.activePresetId
        if (curNet == "mobile") preferDohForTargets = true
        NativeByeDpiEngine.recordPresetOutcome(curNet, curPreset, ok = false)
        autoScope.launch {
            if (_isVpnActive.value || activeMode != "native_byedpi") return@launch
            if (!immediate && NativeByeDpiEngine.getRunningPort() > 0 && NativeByeDpiEngine.checkActiveHealth(mediaProbeHost = lowHost)) {
                NetworkClient.log("Сбой на $host, но узел видео жив — оставляем стратегию")
                return@launch
            }
            NetworkClient.log("Сбой на $host -> самонастройка обхода (${networkLabel(curNet)})")
            val res = NativeByeDpiEngine.autoPickBestPreset(
                context = ctx,
                netType = curNet,
                excludePresetId = curPreset,
                mediaProbeHost = lowHost
            )
            if (res.preset != null) {
                InnerTubeFallback.clearVerifiedHosts()
                DpiAutoReconnect.notifyExternalReconnect(res.preset.title)
            }
        }
    }

    private fun registerNetworkWatcher(ctx: Context) {
        if (callbackRegistered) return
        try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = refreshNetworkState(forceReset = false)
                override fun onLost(network: Network) = refreshNetworkState(forceReset = true)
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = refreshNetworkState(forceReset = false)
            }
            val req = NetworkRequest.Builder()
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            cm.registerNetworkCallback(req, cb)
            callbackRegistered = true
        } catch (_: Throwable) {
        }
    }

    private fun detectVpnActive(ctx: Context): Boolean {
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val active = cm.activeNetwork
                if (active != null && cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) {
                    return true
                }
                @Suppress("DEPRECATION")
                cm.allNetworks.any { net ->
                    cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
                }
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    val dynamicProxySelector: ProxySelector = object : ProxySelector() {
        override fun select(uri: URI?): MutableList<Proxy> {
            val host = uri?.host.orEmpty()
            if (host == "127.0.0.1" || host == "localhost" || host == "::1") {
                return mutableListOf(Proxy.NO_PROXY)
            }
            return when (activeMode) {
                "native_byedpi" -> {
                    if (!isSniTargetHost(host)) {
                        return mutableListOf(Proxy.NO_PROXY)
                    }
                    val port = ensureServerStarted()
                    if (port > 0) {
                        mutableListOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", port)))
                    } else {
                        mutableListOf(Proxy.NO_PROXY)
                    }
                }
                else -> mutableListOf(Proxy.NO_PROXY)
            }
        }

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
        }
    }

    fun statusSummary(mode: String): String {
        val vpn = _isVpnActive.value
        val netLbl = networkLabel(_networkType.value)
        if (vpn) {
            return "VPN активен • Авто-обход на паузе"
        }
        if (mode == "off") {
            return "$netLbl • Авто-обход выключен"
        }
        if (NativeByeDpiEngine.isHealing.value) {
            return "$netLbl • Подбор рабочей стратегии..."
        }
        val presetTitle = NativeByeDpiEngine.activePresetTitle.value
        return when {
            NativeByeDpiEngine.getRunningPort() > 0 -> "$netLbl • Автопилот ($presetTitle)"
            localPort > 0 -> "$netLbl • Резерв TLS Split"
            else -> "$netLbl • Запуск автопилота..."
        }
    }

    private fun applyWebViewProxyRule(rule: String) {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return
            val controller = ProxyController.getInstance()
            if (rule == "off" || rule.isBlank()) {
                controller.clearProxyOverride({ it.run() }, {})
                return
            }
            val cfg = ProxyConfig.Builder()
                .addProxyRule(rule)
                .addBypassRule("127.0.0.1")
                .addBypassRule("localhost")
                .addBypassRule("<local>")
                .addBypassRule("accounts.google.com")
                .addBypassRule("myaccount.google.com")
                .build()
            controller.setProxyOverride(cfg, { it.run() }, {})
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    private fun ensureServerStarted(): Int {
        val cur = serverSocket
        if (cur != null && !cur.isClosed && localPort > 0) return localPort
        return try {
            val srv = ServerSocket(0, 256, InetAddress.getByName("127.0.0.1"))
            serverSocket = srv
            localPort = srv.localPort
            pool.execute { acceptLoop(srv) }
            NetworkClient.log("Локальный мост DPI запущен на 127.0.0.1:$localPort")
            localPort
        } catch (t: Throwable) {
            NetworkClient.log("Ошибка старта моста DPI: ${t.message}")
            0
        }
    }

    @Synchronized
    private fun stopServer() {
        try {
            serverSocket?.close()
        } catch (_: Throwable) {
        }
        serverSocket = null
        localPort = 0
    }

    private fun acceptLoop(srv: ServerSocket) {
        while (!srv.isClosed) {
            try {
                val client = srv.accept()
                pool.execute { handleClient(client) }
            } catch (_: Throwable) {
                break
            }
        }
    }

    private fun handleClient(client: Socket) {
        try {
            client.tcpNoDelay = true
            client.receiveBufferSize = 524_288
            client.sendBufferSize = 524_288
            client.soTimeout = 35_000
            val cIn = BufferedInputStream(client.getInputStream(), 32_768)
            val cOut = client.getOutputStream()

            val headerBytes = readHttpHeader(cIn) ?: return
            val headerStr = String(headerBytes, Charsets.ISO_8859_1)
            val firstLine = headerStr.lineSequence().firstOrNull()?.trim().orEmpty()
            val parts = firstLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.US)

            if (method == "CONNECT") {
                val target = parts[1]
                val colon = target.lastIndexOf(':')
                val host = if (colon > 0) target.substring(0, colon).trim('[', ']') else target
                val port = if (colon > 0) target.substring(colon + 1).toIntOrNull() ?: 443 else 443
                recordObservedMediaNode(host)
                val isMediaHost = host.contains("googlevideo.com", ignoreCase = true) || host.contains("ytimg.com", ignoreCase = true)
                val isTarget = isSniTargetHost(host)
                val upstream = connectUpstream(host, port, isMediaHost) ?: run {
                    if (isTarget) onProxyConnectionFailure(host)
                    cOut.write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray())
                    cOut.flush()
                    return
                }
                upstream.use { remote ->
                    remote.tcpNoDelay = true
                    val sockBuf = if (isMediaHost) 524_288 else 262_144
                    remote.receiveBufferSize = sockBuf
                    remote.sendBufferSize = sockBuf
                    remote.soTimeout = 35_000
                    cOut.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    cOut.flush()

                    val rOut = remote.getOutputStream()
                    val rIn = remote.getInputStream()
                    val useKotlinTlsSplit = isTarget && activeMode == "native_byedpi" && NativeByeDpiEngine.getRunningPort() <= 0
                    if (useKotlinTlsSplit) {
                        forwardFirstTlsPacketWithSplitV2(cIn, rOut, multi = true, isMediaHost = isMediaHost)
                    }

                    val isVideoHost = host.contains("googlevideo.com", ignoreCase = true)
                    val isImageHost = host.contains("ytimg.com", ignoreCase = true) ||
                        host.contains("ggpht.com", ignoreCase = true) ||
                        host.contains("googleusercontent.com", ignoreCase = true)
                    val pipeBufSize = if (isVideoHost) 131_072 else 65_536
                    val firstByteTimeout = when {
                        !isTarget -> 0
                        isImageHost -> 4_000
                        isVideoHost -> 4_500
                        else -> 5_500
                    }
                    val ongoingTimeout = when {
                        isImageHost -> 45_000
                        isVideoHost -> 35_000
                        else -> 35_000
                    }
                    val tDown = pool.submit<Long> {
                        val down = pipeStreams(rIn, cOut, pipeBufSize, remote, firstByteTimeout, ongoingTimeout, null)
                        try { client.shutdownOutput() } catch (_: Throwable) {}
                        down
                    }
                    val bytesUp = pipeStreams(cIn, rOut, pipeBufSize, null, 0)
                    try { remote.shutdownOutput() } catch (_: Throwable) {}
                    val bytesDown = try { tDown.get() } catch (_: Throwable) { 0L }

                    if (isTarget) {
                        if (bytesDown > 0L) {
                            onProxyConnectionSuccess()
                        } else if (bytesUp > 40L) {
                            onProxyConnectionFailure(host, immediate = false)
                        }
                    }
                }
            } else {
                val uri = try { URI(parts[1]) } catch (_: Throwable) { null }
                val host = uri?.host ?: extractHostHeader(headerStr) ?: return
                val port = if (uri != null && uri.port > 0) uri.port else 80
                val upstream = connectUpstream(host, port, false) ?: return
                upstream.use { remote ->
                    remote.tcpNoDelay = true
                    remote.receiveBufferSize = 262_144
                    remote.sendBufferSize = 262_144
                    val rOut = remote.getOutputStream()
                    val rIn = remote.getInputStream()
                    val rewritten = if (uri != null && uri.rawPath != null) {
                        val path = uri.rawPath.ifBlank { "/" } + (uri.rawQuery?.let { "?$it" } ?: "")
                        headerStr.replaceFirst(parts[1], path).toByteArray(Charsets.ISO_8859_1)
                    } else headerBytes
                    rOut.write(rewritten)
                    rOut.flush()
                    val tDown = pool.submit<Long> {
                        val down = pipeStreams(rIn, cOut, 65_536, remote, 7_500)
                        try { client.shutdownOutput() } catch (_: Throwable) {}
                        down
                    }
                    pipeStreams(cIn, rOut, 65_536, null, 0)
                    try { remote.shutdownOutput() } catch (_: Throwable) {}
                    try { tDown.get() } catch (_: Throwable) {}
                }
            }
        } catch (_: Throwable) {
        } finally {
            try { client.close() } catch (_: Throwable) {}
        }
    }

    private fun isBogusIpv4(addr: InetAddress?): Boolean {
        if (addr == null) return true
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isMulticastAddress) {
            return true
        }
        if (addr is Inet4Address) {
            val b = addr.address
            val b0 = b[0].toInt() and 0xFF
            val b1 = b[1].toInt() and 0xFF
            if (b0 == 0 || b0 == 127 || (b0 == 100 && (b1 and 0xC0) == 64)) return true
        }
        return false
    }

    private fun resolveViaDoh(host: String): InetAddress? {
        val endpoints = listOf(
            "https://94.140.14.14/resolve?name=$host&type=A",
            "https://8.8.8.8/resolve?name=$host&type=A",
            "https://8.8.4.4/resolve?name=$host&type=A",
            "https://9.9.9.9:5053/dns-query?name=$host&type=A",
            "https://1.1.1.1/dns-query?name=$host&type=A"
        )
        for (ep in endpoints) {
            try {
                val conn = java.net.URL(ep)
                    .openConnection(Proxy.NO_PROXY) as javax.net.ssl.HttpsURLConnection
                conn.connectTimeout = 1_200
                conn.readTimeout = 1_200
                conn.setRequestProperty("Accept", "application/dns-json")
                try {
                    if (conn.responseCode !in 200..299) continue
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val answers = org.json.JSONObject(raw).optJSONArray("Answer") ?: continue
                    for (i in 0 until answers.length()) {
                        val item = answers.optJSONObject(i) ?: continue
                        if (item.optInt("type", 0) == 1) {
                            val ip = item.optString("data", "").trim()
                            if (ip.isNotBlank()) {
                                val parsed = InetAddress.getByName(ip)
                                if (!isBogusIpv4(parsed)) return parsed
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Throwable) {
            }
        }
        return null
    }

    private fun resolveHostFast(host: String): InetAddress? {
        val now = System.currentTimeMillis()
        val cached = dnsCache.get(host)
        if (cached != null && now - cached.second < DNS_TTL_MS) {
            return cached.first
        }
        val preferDoh = (preferDohForTargets && isSniTargetHost(host)) || (lastFailedMediaNode != null && host.equals(lastFailedMediaNode, ignoreCase = true))
        val resolved = if (preferDoh) {
            resolveViaDoh(host) ?: try {
                val addrs = InetAddress.getAllByName(host)
                val v4 = addrs.firstOrNull { it is Inet4Address } ?: addrs.firstOrNull()
                if (!isBogusIpv4(v4)) v4 else null
            } catch (_: Throwable) { null }
        } else {
            val sysAddr = try {
                val addrs = InetAddress.getAllByName(host)
                val v4 = addrs.firstOrNull { it is Inet4Address } ?: addrs.firstOrNull()
                if (!isBogusIpv4(v4)) v4 else null
            } catch (_: Throwable) {
                null
            }
            sysAddr ?: resolveViaDoh(host)
        }
        if (resolved != null) {
            dnsCache.put(host, resolved to now)
            return resolved
        }
        return cached?.first
    }

    private fun connectUpstream(host: String, port: Int, isMediaHost: Boolean): Socket? {
        val addr = resolveHostFast(host)
        val sockBuf = if (isMediaHost) 524_288 else 262_144
        if (isSniTargetHost(host) && activeMode == "native_byedpi") {
            var socksPort = NativeByeDpiEngine.getRunningPort()
            if (socksPort <= 0) {
                val ctx = appContext
                if (ctx != null) {
                    socksPort = NativeByeDpiEngine.hotSwap(ctx, AppSettings.getPresetForNetwork(_networkType.value))
                }
            }
            if (socksPort > 0) {
                try {
                    return NativeByeDpiEngine.openSocks5Tunnel(socksPort, host, port, addr, 6_000).apply {
                        receiveBufferSize = sockBuf
                        sendBufferSize = sockBuf
                    }
                } catch (_: Throwable) {
                    val freshDoh = resolveViaDoh(host)
                    if (freshDoh != null && freshDoh != addr && NativeByeDpiEngine.getRunningPort() > 0) {
                        dnsCache.put(host, freshDoh to System.currentTimeMillis())
                        try {
                            return NativeByeDpiEngine.openSocks5Tunnel(socksPort, host, port, freshDoh, 5_500).apply {
                                receiveBufferSize = sockBuf
                                sendBufferSize = sockBuf
                            }
                        } catch (_: Throwable) {
                        }
                    }
                    if (NativeByeDpiEngine.getRunningPort() <= 0) {
                        val ctx = appContext
                        if (ctx != null) {
                            val restarted = NativeByeDpiEngine.hotSwap(ctx, AppSettings.getPresetForNetwork(_networkType.value))
                            if (restarted > 0) {
                                return try {
                                    NativeByeDpiEngine.openSocks5Tunnel(restarted, host, port, addr, 6_000).apply {
                                        receiveBufferSize = sockBuf
                                        sendBufferSize = sockBuf
                                    }
                                } catch (_: Throwable) {
                                    dnsCache.remove(host)
                                    null
                                }
                            }
                        }
                    }
                    dnsCache.remove(host)
                    null
                }
            }
        }
        return try {
            val resolved = addr ?: return null
            Socket().apply {
                tcpNoDelay = true
                receiveBufferSize = sockBuf
                sendBufferSize = sockBuf
                connect(InetSocketAddress(resolved, port), 5_500)
            }
        } catch (_: Throwable) {
            dnsCache.remove(host)
            null
        }
    }

    private fun forwardFirstTlsPacketWithSplitV2(
        cIn: InputStream,
        rOut: OutputStream,
        multi: Boolean,
        isMediaHost: Boolean = false
    ) {
        val buf = ByteArray(24_576)
        val firstRead = cIn.read(buf, 0, buf.size)
        if (firstRead <= 0) return
        if (firstRead >= 5 && buf[0].toInt() == 0x16 && buf[1].toInt() == 0x03) {
            val verMajor = buf[1]
            val verMinor = buf[2]
            val recLen = ((buf[3].toInt() and 0xFF) shl 8) or (buf[4].toInt() and 0xFF)
            if (recLen in 40..16_384) {
                var total = firstRead
                val need = 5 + recLen
                while (total < need && total < buf.size) {
                    val n = cIn.read(buf, total, minOf(need - total, buf.size - total))
                    if (n <= 0) break
                    total += n
                }
                if (total >= need) {
                    val sniRange = findTlsSniRange(buf, 5, recLen)
                    val sniStart = sniRange?.first ?: findSniOffset(buf, 5, recLen)
                    val sniEnd = sniRange?.second ?: (sniStart + 10).coerceAtMost(recLen - 2)
                    val sniLen = (sniEnd - sniStart).coerceAtLeast(4)
                    val cutPoints = if (multi) {
                        val p1 = 1
                        val p2 = (sniStart + 1).coerceIn(3, recLen - 5)
                        val p3 = (sniStart + (sniLen / 2).coerceAtLeast(3)).coerceIn(p2 + 2, recLen - 3)
                        val p4 = (sniEnd - 2).coerceIn(p3 + 2, recLen - 1)
                        listOf(0, p1, p2, p3, p4, recLen).distinct().sorted()
                    } else {
                        val p = (sniStart + (sniLen / 2).coerceAtLeast(3)).coerceIn(2, recLen - 2)
                        listOf(0, p, recLen)
                    }
                    val pauseMs = if (multi && isMediaHost) 8L else 4L
                    for (i in 0 until cutPoints.size - 1) {
                        val from = cutPoints[i]
                        val to = cutPoints[i + 1]
                        val chunkLen = to - from
                        if (chunkLen <= 0) continue
                        val packet = ByteArray(5 + chunkLen)
                        packet[0] = 0x16
                        packet[1] = verMajor
                        packet[2] = verMinor
                        packet[3] = ((chunkLen ushr 8) and 0xFF).toByte()
                        packet[4] = (chunkLen and 0xFF).toByte()
                        System.arraycopy(buf, 5 + from, packet, 5, chunkLen)
                        rOut.write(packet)
                        rOut.flush()
                        if (i < cutPoints.size - 2) {
                            try {
                                Thread.sleep(pauseMs)
                            } catch (_: InterruptedException) {
                            }
                        }
                    }
                    if (total > need) {
                        rOut.write(buf, need, total - need)
                        rOut.flush()
                    }
                    return
                }
            }
        }
        rOut.write(buf, 0, firstRead)
        rOut.flush()
    }

    private fun findTlsSniRange(buf: ByteArray, offset: Int, len: Int): Pair<Int, Int>? {
        if (len < 44) return null
        if ((buf[offset].toInt() and 0xFF) != 0x01) return null
        var pos = 38
        if (pos >= len) return null
        val sidLen = buf[offset + pos].toInt() and 0xFF
        pos += 1 + sidLen
        if (pos + 2 > len) return null
        val csLen = ((buf[offset + pos].toInt() and 0xFF) shl 8) or (buf[offset + pos + 1].toInt() and 0xFF)
        pos += 2 + csLen
        if (pos + 1 > len) return null
        val compLen = buf[offset + pos].toInt() and 0xFF
        pos += 1 + compLen
        if (pos + 2 > len) return null
        val extLen = ((buf[offset + pos].toInt() and 0xFF) shl 8) or (buf[offset + pos + 1].toInt() and 0xFF)
        pos += 2
        val extEnd = minOf(len, pos + extLen)
        while (pos + 4 <= extEnd) {
            val eType = ((buf[offset + pos].toInt() and 0xFF) shl 8) or (buf[offset + pos + 1].toInt() and 0xFF)
            val eLen = ((buf[offset + pos + 2].toInt() and 0xFF) shl 8) or (buf[offset + pos + 3].toInt() and 0xFF)
            pos += 4
            if (eType == 0 && pos + 5 <= extEnd) {
                val nameLen = ((buf[offset + pos + 3].toInt() and 0xFF) shl 8) or (buf[offset + pos + 4].toInt() and 0xFF)
                val start = pos + 5
                val end = minOf(extEnd, start + nameLen)
                if (end > start) return start to end
            }
            pos += eLen
        }
        return null
    }

    private fun findSniOffset(buf: ByteArray, offset: Int, len: Int): Int {
        val text = String(buf, offset, len, Charsets.ISO_8859_1)
        for (domain in sniTargets) {
            val idx = text.indexOf(domain, ignoreCase = true)
            if (idx > 0) return idx
        }
        return (len / 3).coerceIn(10, (len - 10).coerceAtLeast(10))
    }

    private fun readHttpHeader(ins: InputStream): ByteArray? {
        val out = ByteArrayOutputStream(512)
        var state = 0
        while (out.size() < 16_384) {
            val b = ins.read()
            if (b == -1) return null
            out.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return out.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return null
    }

    private fun extractHostHeader(headerStr: String): String? {
        for (line in headerStr.lineSequence()) {
            if (line.startsWith("Host:", ignoreCase = true)) {
                return line.substringAfter(":").trim().substringBefore(":")
            }
        }
        return null
    }

    private fun pipeStreams(
        ins: InputStream,
        outs: OutputStream,
        bufSize: Int,
        timeoutSocket: Socket?,
        firstByteTimeoutMs: Int,
        ongoingTimeoutMs: Int = 35_000,
        stallFlag: java.util.concurrent.atomic.AtomicBoolean? = null
    ): Long {
        val buf = ByteArray(bufSize)
        var total = 0L
        if (timeoutSocket != null && firstByteTimeoutMs > 0) {
            try { timeoutSocket.soTimeout = firstByteTimeoutMs } catch (_: Throwable) {}
        }
        try {
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                if (total == 0L && timeoutSocket != null && firstByteTimeoutMs > 0) {
                    try { timeoutSocket.soTimeout = ongoingTimeoutMs } catch (_: Throwable) {}
                }
                outs.write(buf, 0, n)
                total += n
                if (ins.available() == 0) {
                    outs.flush()
                }
            }
        } catch (_: java.net.SocketTimeoutException) {
            stallFlag?.set(true)
        } catch (_: Throwable) {
        }
        return total
    }

    suspend fun testYouTubeConnection(): String = withContext(Dispatchers.IO) {
        refreshNetworkState()
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url("https://www.youtube.com/generate_204")
                .header("User-Agent", NetworkClient.USER_AGENT)
                .get()
                .build()
            NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                val ms = System.currentTimeMillis() - start
                if (resp.code in 200..399) {
                    val tag = when {
                        _isVpnActive.value -> "через VPN"
                        activeMode == "native_byedpi" && NativeByeDpiEngine.getRunningPort() > 0 ->
                            "${networkLabel(_networkType.value)} • ${NativeByeDpiEngine.activePresetTitle.value}"
                        else -> networkLabel(_networkType.value)
                    }
                    val vStart = System.currentTimeMillis()
                    val videoStatus = try {
                        val vReq = Request.Builder()
                            .url("https://manifest.googlevideo.com/generate_204")
                            .header("User-Agent", NetworkClient.USER_AGENT)
                            .get()
                            .build()
                        NetworkClient.probeHttpClient.newCall(vReq).execute().use { vResp ->
                            val vMs = System.currentTimeMillis() - vStart
                            if (vResp.code in 200..499) {
                                val nodeHost = getSmartMediaProbeHost()
                                if (nodeHost == "manifest.googlevideo.com") {
                                    "Видео OK (${vMs} мс)"
                                } else {
                                    val nStart = System.currentTimeMillis()
                                    try {
                                        val nReq = Request.Builder()
                                            .url("https://$nodeHost/generate_204")
                                            .header("User-Agent", NetworkClient.USER_AGENT)
                                            .get()
                                            .build()
                                        NetworkClient.probeHttpClient.newCall(nReq).execute().use { nResp ->
                                            val nMs = System.currentTimeMillis() - nStart
                                            if (nResp.code in 200..499) "Видео OK • Узел ${nMs} мс" else "Узел HTTP ${nResp.code}"
                                        }
                                    } catch (nt: Throwable) {
                                        "Манифест OK • Узел БЛОК (${nt.javaClass.simpleName})"
                                    }
                                }
                            } else {
                                "Видео HTTP ${vResp.code}"
                            }
                        }
                    } catch (vt: Throwable) {
                        "Видео БЛОК (${vt.javaClass.simpleName})"
                    }
                    "YouTube ${ms} мс • $videoStatus ($tag)"
                } else {
                    "Ответ HTTP ${resp.code} • ${ms} мс"
                }
            }
        } catch (t: Throwable) {
            "Нет связи: ${t.message?.take(60) ?: "таймаут"}"
        }
    }
}
