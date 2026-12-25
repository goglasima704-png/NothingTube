package com.nothingtube.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.EOFException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.SSLException

data class DpiReconnectUiState(
    val isReconnecting: Boolean = false,
    val statusText: String = "",
    val lastSuccessPreset: String = "",
    val reconnectedNonce: Int = 0
)

object DpiAutoReconnect {
    const val INTERNAL_PROBE_HEADER = "X-NT-Internal-Probe"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isRunning = AtomicBoolean(false)
    private val consecutiveFailures = AtomicInteger(0)
    private val lastAttemptMs = AtomicLong(0L)
    @Volatile private var appContext: Context? = null

    private val _state = MutableStateFlow(DpiReconnectUiState())
    val state: StateFlow<DpiReconnectUiState> = _state.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun onYouTubeSuccess() {
        consecutiveFailures.set(0)
    }

    fun onYouTubeNetworkFailure(error: Throwable) {
        if (NothingDpiProxy.isVpnActive.value) return
        if (AppSettings.dpiBypassMode.value == "off") return
        val isSslOrReset = error is SSLException ||
            error is SocketException ||
            error is EOFException ||
            error is ConnectException ||
            error is SocketTimeoutException ||
            error.cause is SSLException ||
            error.cause is SocketException
        if (!isSslOrReset) return

        val fails = consecutiveFailures.incrementAndGet()
        val threshold = if (error is SSLException || error.cause is SSLException) 1 else 2
        if (fails < threshold) return

        val now = System.currentTimeMillis()
        if (now - lastAttemptMs.get() < 12_000L) return
        triggerReconnect(forceRotate = error is SSLException || error.cause is SSLException)
    }

    fun forceReconnectAndSwitchAsync() {
        lastAttemptMs.set(0L)
        if (AppSettings.dpiBypassMode.value == "off") {
            AppSettings.setDpiBypassMode("native_byedpi")
        }
        triggerReconnect(forceRotate = true)
    }

    private fun triggerReconnect(forceRotate: Boolean) {
        if (!isRunning.compareAndSet(false, true)) return
        lastAttemptMs.set(System.currentTimeMillis())
        scope.launch {
            try {
                NothingDpiProxy.refreshNetworkState()
                if (NothingDpiProxy.isVpnActive.value) {
                    _state.value = _state.value.copy(isReconnecting = false, statusText = "Активен VPN")
                    return@launch
                }
                val ctx = appContext
                val netType = if (ctx != null && !AppSettings.isWifiConnected(ctx)) "mobile" else "wifi"
                val curPresetId = AppSettings.getPresetForNetwork(netType)

                _state.value = _state.value.copy(
                    isReconnecting = true,
                    statusText = "Переподключение обхода..."
                )
                NetworkClient.log("DPI Watchdog: сбой TLS/сети ($netType), переподключаем...")
                NothingDpiProxy.clearDnsCache()
                NothingDpiProxy.applyMode("native_byedpi")
                NetworkClient.evictAllConnections(prewarm = false)
                delay(420L)

                if (!forceRotate && probeYouTubeOk()) {
                    onReconnectSuccess("Переподключено", curPresetId)
                    return@launch
                }

                val allPresets = NativeByeDpiEngine.presets.filter { it.id != "custom" }
                val ordered = if (netType == "mobile") {
                    allPresets.sortedBy { if (it.mobilePriority > 0) it.mobilePriority else 50 }
                } else {
                    allPresets
                }
                val candidates = ordered.filter { it.id != curPresetId } + ordered.filter { it.id == curPresetId }

                for (preset in candidates.take(7)) {
                    _state.value = _state.value.copy(
                        isReconnecting = true,
                        statusText = "Пробуем: ${preset.title}..."
                    )
                    AppSettings.setPresetForNetwork(netType, preset.id, triggerRestart = true)
                    NothingDpiProxy.clearDnsCache()
                    NetworkClient.evictAllConnections(prewarm = false)
                    delay(520L)
                    if (probeYouTubeOk()) {
                        NetworkClient.log("DPI Watchdog: найден рабочий обход (${preset.title})")
                        onReconnectSuccess("Подключено: ${preset.title}", preset.title)
                        return@launch
                    }
                }

                NetworkClient.log("DPI Watchdog: не удалось подобрать стратегию автоматически")
                _state.value = _state.value.copy(
                    isReconnecting = false,
                    statusText = "Не удалось пробить сеть — попробуй VPN или ручной выбор DPI"
                )
            } catch (_: Throwable) {
                _state.value = _state.value.copy(isReconnecting = false)
            } finally {
                isRunning.set(false)
            }
        }
    }

    private fun onReconnectSuccess(msg: String, presetLabel: String) {
        consecutiveFailures.set(0)
        YouTubeRepository.resetDirectFailureHint()
        NetworkClient.prewarmConnectionsAsync()
        val prev = _state.value
        _state.value = prev.copy(
            isReconnecting = false,
            statusText = msg,
            lastSuccessPreset = presetLabel,
            reconnectedNonce = prev.reconnectedNonce + 1
        )
    }

    private fun probeYouTubeOk(): Boolean {
        val urls = listOf(
            "https://www.youtube.com/generate_204",
            "https://i.ytimg.com/generate_204"
        )
        for (u in urls) {
            try {
                val req = Request.Builder()
                    .url(u)
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .header(INTERNAL_PROBE_HEADER, "1")
                    .get()
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    if (resp.code in 200..399) return true
                }
            } catch (_: Throwable) {
            }
        }
        return false
    }
}
