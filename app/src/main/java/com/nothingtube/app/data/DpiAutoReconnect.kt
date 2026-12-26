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
        NativeByeDpiEngine.init(context.applicationContext)
    }

    fun onYouTubeSuccess() {
        consecutiveFailures.set(0)
    }

    fun notifyExternalReconnect(presetTitle: String) {
        consecutiveFailures.set(0)
        InnerTubeFallback.clearVerifiedHosts()
        YouTubeRepository.clearStreamCache()
        YouTubeRepository.resetDirectFailureHint()
        val prev = _state.value
        _state.value = prev.copy(
            isReconnecting = false,
            statusText = "Подключено: $presetTitle",
            lastSuccessPreset = presetTitle,
            reconnectedNonce = prev.reconnectedNonce + 1
        )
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
        if (now - lastAttemptMs.get() < 15_000L) return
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
        val ctx = appContext ?: return
        if (!isRunning.compareAndSet(false, true)) return
        lastAttemptMs.set(System.currentTimeMillis())
        scope.launch {
            try {
                NothingDpiProxy.refreshNetworkState()
                if (NothingDpiProxy.isVpnActive.value) {
                    _state.value = _state.value.copy(isReconnecting = false, statusText = "Активен VPN")
                    return@launch
                }
                val netType = NothingDpiProxy.currentNetType()
                val curPresetId = NativeByeDpiEngine.activePresetId ?: AppSettings.getPresetForNetwork(netType)
                if (forceRotate) {
                    NativeByeDpiEngine.recordPresetOutcome(netType, curPresetId, ok = false)
                }

                _state.value = _state.value.copy(
                    isReconnecting = true,
                    statusText = "Подбираем стабильный обход..."
                )

                if (!forceRotate) {
                    if (NativeByeDpiEngine.getRunningPort() <= 0) {
                        NativeByeDpiEngine.hotSwap(ctx, curPresetId)
                        delay(350L)
                    }
                    if (NativeByeDpiEngine.checkActiveHealth()) {
                        NothingDpiProxy.clearDnsCache()
                        NetworkClient.evictAllConnections(prewarm = true)
                        notifyExternalReconnect(NativeByeDpiEngine.activePresetTitle.value)
                        return@launch
                    }
                }

                val result = NativeByeDpiEngine.autoPickBestPreset(
                    context = ctx,
                    netType = netType,
                    excludePresetId = if (forceRotate) curPresetId else null,
                    onProgress = { txt ->
                        _state.value = _state.value.copy(isReconnecting = true, statusText = txt)
                    }
                )

                if (result.success && result.preset != null) {
                    NothingDpiProxy.clearDnsCache()
                    NetworkClient.evictAllConnections(prewarm = true)
                    notifyExternalReconnect(result.preset.title)
                } else {
                    _state.value = _state.value.copy(
                        isReconnecting = false,
                        statusText = result.summary.ifBlank { "Обход не пробил текущую сеть — включи VPN" }
                    )
                }
            } catch (_: Throwable) {
                _state.value = _state.value.copy(isReconnecting = false)
            } finally {
                isRunning.set(false)
            }
        }
    }
}
