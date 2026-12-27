package com.nothingtube.app.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Outline
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.nothingtube.app.R
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.VideoQualityOption
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.Locale

data class WebPlayerState(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = true,
    val isAd: Boolean = false,
    val isMuted: Boolean = false,
    val playerState: Int = -1,
    val currentSec: Float = 0f,
    val durationSec: Float = 0f,
    val bufferedSec: Float = 0f,
    val actualHeight: Int = 0,
    val currentQuality: String = "auto",
    val availableQualities: List<String> = emptyList(),
    val realHeights: List<Int> = emptyList(),
    val videoId: String = ""
)

object ActiveVideoWebHolder {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val adHosts = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "pagead",
        "adservice.google",
        "/api/stats/ads",
        "/youtubei/v1/log_event",
        "/ptracking"
    )
    private val bloatHosts = listOf(
        "/youtubei/v1/next",
        "/youtubei/v1/browse",
        "/youtubei/v1/guide",
        "/youtubei/v1/notification",
        "/youtubei/v1/feedback",
        "/api/stats/qoe",
        "/api/stats/watchtime",
        "/api/stats/atr",
        "/api/stats/playback",
        "google-analytics.com",
        "fonts.gstatic.com",
        "yt3.ggpht.com",
        "yt3.googleusercontent.com",
        "i.ytimg.com/vi/"
    )
    private val rangeRegex = Regex("[?&](?:range|rn|rbuf)=[^&]*")

    private var currentVideoId: String? = null
    private var wasParked: Boolean = false
    private var lastVideoHadFrame: Boolean = false
    private var container: FrameLayout? = null
    private var webView: WebView? = null

    @Volatile var onStateCb: ((WebPlayerState) -> Unit)? = null
    @Volatile var onDescCb: ((String) -> Unit)? = null
    @Volatile var onChanIdCb: ((String) -> Unit)? = null
    @Volatile var onWebStreamsCb: ((List<VideoQualityOption>, String) -> Unit)? = null
    @Volatile var onSniffedCb: ((Boolean, String, String) -> Unit)? = null

    fun setMiniClipping(enabled: Boolean) {
        val root = container ?: return
        val wv = webView
        root.post {
            if (enabled) {
                val radiusPx = 16f * root.resources.displayMetrics.density
                root.outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                    }
                }
                root.clipToOutline = true
            } else {
                root.clipToOutline = false
                root.outlineProvider = ViewOutlineProvider.BACKGROUND
            }
            wv?.scrollTo(0, 0)
            wv?.requestLayout()
            wv?.invalidate()
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    fun attachToHost(
        context: Context,
        host: FrameLayout,
        videoId: String,
        initialStartSec: Float,
        controller: NothingEngineController
    ) {
        if (container != null && webView != null) {
            val existingRoot = container!!
            val existingWv = webView!!
            val sameVideo = currentVideoId == videoId
            val canFastSwitch = !sameVideo && !wasParked && lastVideoHadFrame
            val reloadSameAfterPark = sameVideo && wasParked && !lastVideoHadFrame
            currentVideoId = videoId
            wasParked = false
            if (!sameVideo) {
                lastVideoHadFrame = false
                onStateCb?.invoke(WebPlayerState(videoId = videoId))
            }
            if (existingRoot.parent !== host) {
                (existingRoot.parent as? ViewGroup)?.removeView(existingRoot)
                host.removeAllViews()
                host.addView(
                    existingRoot,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
            controller.attach(existingWv)
            val safeStart = initialStartSec.coerceAtLeast(0f)
            val tParam = if (safeStart >= 2f) "&t=${safeStart.toInt()}s" else ""
            existingWv.post {
                try {
                    existingWv.onResume()
                    existingWv.resumeTimers()
                    existingWv.scrollTo(0, 0)
                    existingWv.requestLayout()
                    existingWv.invalidate()
                } catch (_: Throwable) {
                }
                when {
                    sameVideo && !reloadSameAfterPark -> {
                        existingWv.evaluateJavascript("if(window.__ntRefit) window.__ntRefit();", null)
                    }
                    canFastSwitch -> {
                        val safeVid = videoId.replace("'", "")
                        existingWv.evaluateJavascript(
                            "if(window.__ntSwitchVideo){window.__ntSwitchVideo('$safeVid',$safeStart);}else{location.replace('https://m.youtube.com/watch?v=$safeVid$tParam&hl=ru&gl=RU');}",
                            null
                        )
                    }
                    else -> {
                        existingWv.stopLoading()
                        existingWv.loadUrl(
                            "https://m.youtube.com/watch?v=$videoId$tParam&hl=ru&gl=RU",
                            mapOf("Accept-Language" to "ru-RU,ru;q=0.9")
                        )
                    }
                }
            }
            return
        }

        releaseAll()

        val root = LayoutInflater.from(context.applicationContext)
            .inflate(R.layout.nothing_web_container, null, false) as FrameLayout
        root.setBackgroundColor(AndroidColor.BLACK)
        root.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val wv = root.findViewById<WebView>(R.id.nothing_web_view)
        wv.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        currentVideoId = videoId
        container = root
        webView = wv
        controller.attach(wv)

        root.addOnLayoutChangeListener { _, l, t, r, b, oldL, oldT, oldR, oldB ->
            if ((r - l) != (oldR - oldL) || (b - t) != (oldB - oldT)) {
                wv.post {
                    wv.scrollTo(0, 0)
                    wv.invalidate()
                    wv.evaluateJavascript(
                        "if(window.__ntRefit) window.__ntRefit();if(window.__ntProtectRotation) window.__ntProtectRotation();",
                        null
                    )
                }
            }
        }

        wv.apply {
            setBackgroundColor(AndroidColor.BLACK)
            setInitialScale(0)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = WebView.OVER_SCROLL_NEVER
            setOnTouchListener { _, _ -> true }

            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(this, true)
            val existingYtCookies = cm.getCookie("https://m.youtube.com") ?: ""
            if (!existingYtCookies.contains("SOCS=")) {
                cm.setCookie(
                    "https://.youtube.com",
                    "SOCS=CAESEwgDEgk2MTg5MjY3ODQaAnJ1IAEaBgiA_LyaBg; Path=/; Domain=.youtube.com; Secure"
                )
            }
            cm.setCookie(
                "https://.youtube.com",
                "PREF=hl=ru&gl=RU&f6=400; Path=/; Domain=.youtube.com; Secure"
            )

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mediaPlaybackRequiresUserGesture = false
            settings.useWideViewPort = false
            settings.loadWithOverviewMode = false
            settings.textZoom = 100
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            val cleanUa = settings.userAgentString
                .replace("; wv)", ")")
                .replace("Version/4.0 ", "")
            settings.userAgentString = cleanUa

            addJavascriptInterface(object {
                @JavascriptInterface
                fun onState(jsonStr: String) {
                    try {
                        val j = JSONObject(jsonStr)
                        val qArr = j.optJSONArray("qs")
                        val qList = ArrayList<String>()
                        if (qArr != null) {
                            for (i in 0 until qArr.length()) {
                                val q = qArr.optString(i, "")
                                if (q.isNotBlank() && q != "unknown") qList.add(q)
                            }
                        }
                        val rhArr = j.optJSONArray("rh")
                        val rhList = ArrayList<Int>()
                        if (rhArr != null) {
                            for (i in 0 until rhArr.length()) {
                                val h = rhArr.optInt(i, 0)
                                if (h >= 144) rhList.add(h)
                            }
                        }
                        val rawQ = j.optString("q", "auto")
                        val stVid = j.optString("vid", "")
                        val st = WebPlayerState(
                            isReady = j.optBoolean("ready", false),
                            isPlaying = j.optBoolean("playing", false),
                            isBuffering = j.optBoolean("buffering", true),
                            isAd = j.optBoolean("ad", false),
                            isMuted = j.optBoolean("muted", false),
                            playerState = j.optInt("st", -1),
                            currentSec = j.optDouble("cur", 0.0).toFloat(),
                            durationSec = j.optDouble("dur", 0.0).toFloat(),
                            bufferedSec = j.optDouble("buf", 0.0).toFloat(),
                            actualHeight = j.optInt("vh", 0),
                            currentQuality = if (rawQ == "unknown" || rawQ.isBlank()) "auto" else rawQ,
                            availableQualities = qList,
                            realHeights = rhList,
                            videoId = stVid
                        )
                        mainHandler.post {
                            val activeVid = currentVideoId
                            if (stVid.isNotBlank() && activeVid != null && stVid != activeVid) return@post
                            if (st.isReady && !st.isAd && st.actualHeight > 0 && st.currentSec > 0.04f) {
                                lastVideoHadFrame = true
                            }
                            onStateCb?.invoke(st)
                        }
                    } catch (_: Throwable) {
                    }
                }

                @JavascriptInterface
                fun onDescription(text: String) {
                    val cleaned = text.trim()
                    if (cleaned.isNotEmpty()) {
                        mainHandler.post { onDescCb?.invoke(cleaned) }
                    }
                }

                @JavascriptInterface
                fun onChannelId(id: String) {
                    val cleaned = id.trim()
                    if (cleaned.isNotEmpty()) {
                        mainHandler.post { onChanIdCb?.invoke(cleaned) }
                    }
                }

                @JavascriptInterface
                fun onStreams(jsonStr: String) {
                    try {
                        val parsed = parseWebExtractedStreams(jsonStr, cleanUa)
                        if (parsed.isNotEmpty()) {
                            NetworkClient.log("WebView потоки: ${parsed.size} кач.")
                            mainHandler.post { onWebStreamsCb?.invoke(parsed, cleanUa) }
                        }
                    } catch (_: Throwable) {
                    }
                }
            }, "NothingBridge")

            webChromeClient = object : WebChromeClient() {
                override fun getDefaultVideoPoster(): Bitmap {
                    return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                }
            }

            val safeStartSec = initialStartSec.coerceAtLeast(0f)
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val u = request?.url?.toString() ?: return null
                    val blockAd = AppSettings.autoSkipAds.value && adHosts.any { u.contains(it, ignoreCase = true) }
                    val blockBloat = bloatHosts.any { u.contains(it, ignoreCase = true) }
                    if (blockAd || blockBloat) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    if (request.method.equals("GET", ignoreCase = true) &&
                        u.contains("googlevideo.com/videoplayback", ignoreCase = true) &&
                        !u.contains("sabr=1", ignoreCase = true)
                    ) {
                        val lower = u.lowercase(Locale.US)
                        val isMp4Video = lower.contains("mime=video%2fmp4") || lower.contains("mime=video/mp4")
                        val isMp4Audio = lower.contains("mime=audio%2fmp4") || lower.contains("mime=audio/mp4")
                        if (isMp4Video || isMp4Audio) {
                            val cleaned = rangeRegex.replace(u, "")
                            mainHandler.post { onSniffedCb?.invoke(isMp4Audio, cleaned, cleanUa) }
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                private fun injectPlayerJs(view: WebView?) {
                    val al = AppSettings.subtitleAlign.value
                    val aiMode = AppSettings.aiEnhanceMode.value
                    val aiStr = AppSettings.aiEnhanceStrength.value
                    val prefH = AppSettings.getPreferredQualityHeight(context)
                    val bgAllow = (view as? BackgroundWebView)?.allowBackgroundAudio == true || AppSettings.backgroundPlaybackEnabled.value || AppSettings.screenOffPlaybackEnabled.value
                    view?.evaluateJavascript(
                        "window.__ntBgAudio=$bgAllow;window.__ntAutoSkip=${AppSettings.autoSkipAds.value};window.__ntCaptionSize=${AppSettings.subtitleSizeSp.value};window.__ntCaptionAlign='$al';window.__ntStartSec=$safeStartSec;window.__ntAiMode='$aiMode';window.__ntAiStrength=$aiStr;window.__ntPrefHeight=$prefH;$SAFE_MOBILE_JS",
                        null
                    )
                }

                override fun onPageCommitVisible(view: WebView?, url: String?) {
                    super.onPageCommitVisible(view, url)
                    injectPlayerJs(view)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectPlayerJs(view)
                }
            }

            val tParam = if (safeStartSec >= 2f) "&t=${safeStartSec.toInt()}s" else ""
            loadUrl(
                "https://m.youtube.com/watch?v=$videoId$tParam&hl=ru&gl=RU",
                mapOf("Accept-Language" to "ru-RU,ru;q=0.9")
            )
        }

        host.removeAllViews()
        host.addView(
            root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    fun parkWarm() {
        if (!lastVideoHadFrame) {
            releaseAll()
            return
        }
        val root = container ?: return
        val wv = webView ?: return
        wasParked = true
        currentVideoId = null
        wv.post {
            try {
                (wv as? BackgroundWebView)?.allowBackgroundAudio = false
                wv.evaluateJavascript("if(window.__ntBgPauseSoft) window.__ntBgPauseSoft();", null)
                (root.parent as? ViewGroup)?.removeView(root)
            } catch (_: Throwable) {
            }
        }
    }

    fun releaseAll() {
        val oldRoot = container
        val oldWv = webView
        currentVideoId = null
        wasParked = false
        lastVideoHadFrame = false
        container = null
        webView = null
        try {
            (oldRoot?.parent as? ViewGroup)?.removeView(oldRoot)
        } catch (_: Throwable) {
        }
        if (oldWv != null) {
            try {
                (oldWv as? BackgroundWebView)?.allowBackgroundAudio = false
                oldWv.stopLoading()
                oldWv.loadUrl("about:blank")
                oldWv.removeAllViews()
                oldWv.destroy()
            } catch (_: Throwable) {
            }
        }
    }
}

class NothingEngineController {
    private var webView: WebView? = null

    fun attach(wv: WebView) {
        webView = wv
    }

    fun detach() {
        webView = null
    }

    private fun eval(js: String) {
        val wv = webView ?: return
        wv.post { wv.evaluateJavascript(js, null) }
    }

    fun refit() {
        val wv = webView ?: return
        wv.post {
            wv.scrollTo(0, 0)
            wv.invalidate()
            wv.evaluateJavascript("if(window.__ntRefit) window.__ntRefit();", null)
        }
    }

    fun setMiniMode(enabled: Boolean) {
        ActiveVideoWebHolder.setMiniClipping(enabled)
        eval("if(window.__ntSetMiniMode) window.__ntSetMiniMode($enabled);else{window.__ntMiniMode=$enabled;if(window.__ntRefit) window.__ntRefit();}")
    }

    fun setPipMode(enabled: Boolean) {
        eval("if(window.__ntSetPipMode) window.__ntSetPipMode($enabled);")
    }

    fun setZoomScale(scale: Float) {
        val safe = scale.coerceIn(1f, 1.6f)
        eval("if(window.__ntSetZoom) window.__ntSetZoom($safe);")
    }

    fun setAutoSkipAds(enabled: Boolean) {
        eval("window.__ntAutoSkip=$enabled;")
    }

    fun setNightAudioMode(enabled: Boolean) {
        val targetVol = if (enabled) "0.72" else "1.0"
        eval("(function(){window.__ntNightAudio=$enabled;var v=document.querySelector('video');if(v&&!window.__ntUserMuted){v.volume=$targetVol;}})();")
    }

    fun setPreferredQualityHeight(height: Int) {
        val safe = height.coerceAtLeast(0)
        eval("window.__ntPrefHeight=$safe;window.__ntAutoMaxDone=false;if(window.__ntApplyPrefQuality) window.__ntApplyPrefQuality(document.getElementById('movie_player'));")
    }

    fun setAiEnhance(mode: String, strength: Float) {
        val safeMode = if (mode in listOf("off", "auto", "sharp", "vivid")) mode else "off"
        val safeStr = strength.coerceIn(0.2f, 1.0f)
        eval("window.__ntAiMode='$safeMode';window.__ntAiStrength=$safeStr;window.__ntAutoMaxDone=false;if(window.__ntApplyAiFilter) window.__ntApplyAiFilter('$safeMode',$safeStr);")
    }

    fun setCaptionStyle(sizeSp: Int, align: String) {
        val safeSize = sizeSp.coerceIn(12, 28)
        val safeAlign = if (align in listOf("left", "center", "right")) align else "center"
        eval("if(window.__ntSetCaptionStyle) window.__ntSetCaptionStyle($safeSize,'$safeAlign');")
    }

    fun setBackgroundAudioMode(enabled: Boolean) {
        val wv = webView ?: return
        (wv as? BackgroundWebView)?.allowBackgroundAudio = enabled
        wv.post {
            try { wv.onResume() } catch (_: Throwable) {}
            wv.evaluateJavascript(
                "window.__ntBgAudio=$enabled;if($enabled && window.__ntEnableBgSpoof) window.__ntEnableBgSpoof();",
                null
            )
        }
    }

    fun keepPlayingInBackground() {
        val wv = webView ?: return
        (wv as? BackgroundWebView)?.allowBackgroundAudio = true
        wv.post {
            try {
                wv.onResume()
                wv.resumeTimers()
            } catch (_: Throwable) {
            }
            wv.evaluateJavascript("if(window.__ntKeepBgPlay) window.__ntKeepBgPlay();", null)
        }
    }

    fun pauseForBackground() {
        eval("if(window.__ntBgPauseSoft) window.__ntBgPauseSoft();")
    }

    fun onAppResumed(resumePlayback: Boolean) {
        val wv = webView ?: return
        wv.post {
            try {
                wv.onResume()
                wv.resumeTimers()
                wv.scrollTo(0, 0)
            } catch (_: Throwable) {
            }
            wv.evaluateJavascript(
                "if(window.__ntRefit) window.__ntRefit();if(window.__ntAppResume) window.__ntAppResume($resumePlayback);",
                null
            )
        }
    }

    fun protectRotation() {
        val wv = webView ?: return
        wv.post {
            try { wv.onResume() } catch (_: Throwable) {}
            wv.evaluateJavascript("if(window.__ntProtectRotation) window.__ntProtectRotation();", null)
        }
    }

    fun togglePlayPause() {
        val wv = webView ?: return
        wv.post {
            try { wv.onResume() } catch (_: Throwable) {}
            wv.evaluateJavascript("if(window.__ntTogglePlay) window.__ntTogglePlay();", null)
        }
    }

    fun seekTo(seconds: Float) {
        val s = seconds.coerceAtLeast(0f)
        eval("if(window.__ntSeekTo) window.__ntSeekTo($s);")
    }

    fun fastSkipTo(seconds: Float) {
        val s = seconds.coerceAtLeast(0f)
        eval("if(window.__ntFastSkip) window.__ntFastSkip($s);else if(window.__ntSeekTo) window.__ntSeekTo($s);")
    }

    fun seekBy(deltaSeconds: Float) {
        eval("if(window.__ntSeekBy) window.__ntSeekBy($deltaSeconds);")
    }

    fun setCaptions(enabled: Boolean) {
        eval("if(window.__ntSetCaptions) window.__ntSetCaptions($enabled);")
    }

    fun setQuality(code: String) {
        val safe = code.replace("'", "")
        eval("if(window.__ntSetQuality) window.__ntSetQuality('$safe');")
    }

    fun setPlaybackRate(rate: Float) {
        eval("if(window.__ntSetRate) window.__ntSetRate($rate);")
    }

    fun toggleMute() {
        eval("if(window.__ntToggleMute) window.__ntToggleMute();")
    }

    fun reload(videoId: String) {
        val wv = webView ?: return
        wv.post {
            wv.loadUrl(
                "https://m.youtube.com/watch?v=$videoId&hl=ru&gl=RU",
                mapOf("Accept-Language" to "ru-RU,ru;q=0.9")
            )
        }
    }
}

fun formatQualityLabel(code: String): String = when (code.lowercase(Locale.US)) {
    "highres", "hd2160" -> "4K"
    "hd1440" -> "2K"
    "hd1080" -> "1080P"
    "hd720" -> "720P"
    "large" -> "480P"
    "medium" -> "360P"
    "small" -> "240P"
    "tiny" -> "144P"
    "auto", "unknown", "" -> "АВТО"
    else -> code.uppercase(Locale.US)
}

fun formatHeightLabel(height: Int): String = when {
    height >= 2000 -> "4K"
    height >= 1350 -> "2K"
    height >= 1000 -> "1080P"
    height >= 680 -> "720P"
    height >= 450 -> "480P"
    height >= 330 -> "360P"
    height >= 220 -> "240P"
    height > 0 -> "144P"
    else -> ""
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun NothingVideoSurface(
    videoId: String,
    initialStartSec: Float,
    zoomScale: Float,
    autoSkipAds: Boolean,
    subtitleSizeSp: Int,
    subtitleAlign: String,
    controller: NothingEngineController,
    onStateUpdate: (WebPlayerState) -> Unit,
    onDescription: (String) -> Unit = {},
    onChannelId: (String) -> Unit = {},
    onWebStreams: (qualities: List<VideoQualityOption>, userAgent: String) -> Unit,
    onSniffedStream: (isAudio: Boolean, url: String, userAgent: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val curStateCb by rememberUpdatedState(onStateUpdate)
    val curDescCb by rememberUpdatedState(onDescription)
    val curChanCb by rememberUpdatedState(onChannelId)
    val curStreamsCb by rememberUpdatedState(onWebStreams)
    val curSniffCb by rememberUpdatedState(onSniffedStream)

    ActiveVideoWebHolder.onStateCb = curStateCb
    ActiveVideoWebHolder.onDescCb = curDescCb
    ActiveVideoWebHolder.onChanIdCb = curChanCb
    ActiveVideoWebHolder.onWebStreamsCb = curStreamsCb
    ActiveVideoWebHolder.onSniffedCb = curSniffCb

    LaunchedEffect(autoSkipAds) {
        controller.setAutoSkipAds(autoSkipAds)
    }

    LaunchedEffect(zoomScale) {
        controller.setZoomScale(zoomScale)
    }

    LaunchedEffect(subtitleSizeSp, subtitleAlign) {
        controller.setCaptionStyle(subtitleSizeSp, subtitleAlign)
    }

    AndroidView(
        factory = { ctx ->
            FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(AndroidColor.BLACK)
                ActiveVideoWebHolder.attachToHost(ctx, this, videoId, initialStartSec, controller)
            }
        },
        update = { host ->
            ActiveVideoWebHolder.attachToHost(host.context, host, videoId, initialStartSec, controller)
        },
        modifier = modifier
    )
}

private fun parseWebExtractedStreams(jsonStr: String, ua: String): List<VideoQualityOption> {
    val root = JSONObject(jsonStr)
    val hls = root.optString("hls", "").trim()
    val formats = root.optJSONArray("formats") ?: JSONArray()
    val adaptive = root.optJSONArray("adaptive") ?: JSONArray()

    var bestAudioUrl: String? = null
    var bestAudioScore = -1L
    val videoCandidates = ArrayList<Triple<Int, Int, String>>()

    for (i in 0 until adaptive.length()) {
        val item = adaptive.optJSONObject(i) ?: continue
        val url = item.optString("url", "")
        if (url.isBlank()) continue
        val mime = item.optString("mime", "").lowercase(Locale.US)
        if (mime.startsWith("audio/")) {
            val br = item.optLong("br", 0L)
            val tid = item.optString("tid", "").lowercase(Locale.US)
            val tname = item.optString("tname", "").lowercase(Locale.US)
            val tdef = item.optBoolean("tdef", false)
            val isRu = tid.startsWith("ru") || tname.contains("рус") || tname.contains("russian")
            val isOrig = tname.contains("оригинал") || tname.contains("original")
            var score = br
            if (mime.contains("mp4") || mime.contains("mp4a")) score += 100_000_000L
            if (tdef) score += 500_000_000L
            if (isOrig) score += 1_000_000_000L
            if (isRu) score += 5_000_000_000L
            if (score > bestAudioScore) {
                bestAudioScore = score
                bestAudioUrl = url
            }
        } else if (mime.startsWith("video/")) {
            val h = item.optInt("h", 0)
            if (h > 0) {
                val score = if (mime.contains("mp4")) 2 else 1
                videoCandidates.add(Triple(h, score, url))
            }
        }
    }

    val qualityMap = LinkedHashMap<Int, VideoQualityOption>()
    if (!bestAudioUrl.isNullOrBlank()) {
        videoCandidates
            .sortedWith(compareByDescending<Triple<Int, Int, String>> { it.first }.thenByDescending { it.second })
            .forEach { (h, score, url) ->
                if (!qualityMap.containsKey(h)) {
                    qualityMap[h] = VideoQualityOption(
                        label = when { h >= 2160 -> "4K"; h >= 1440 -> "2K"; else -> "${h}P" },
                        height = h,
                        videoUrl = url,
                        audioUrl = bestAudioUrl,
                        isVideoOnly = true,
                        isMp4 = score >= 2,
                        isHls = false,
                        userAgent = ua
                    )
                }
            }
    }

    for (i in 0 until formats.length()) {
        val item = formats.optJSONObject(i) ?: continue
        val url = item.optString("url", "")
        val h = item.optInt("h", 360)
        if (url.isNotBlank() && h > 0 && !qualityMap.containsKey(h)) {
            qualityMap[h] = VideoQualityOption(
                label = when { h >= 2160 -> "4K"; h >= 1440 -> "2K"; else -> "${h}P" },
                height = h,
                videoUrl = url,
                audioUrl = null,
                isVideoOnly = false,
                isMp4 = true,
                isHls = false,
                userAgent = ua
            )
        }
    }

    val result = qualityMap.values.sortedByDescending { it.height }.toMutableList()
    if (result.isEmpty() && hls.isNotBlank()) {
        result.add(
            VideoQualityOption(
                label = "HLS",
                height = 720,
                videoUrl = hls,
                audioUrl = null,
                isVideoOnly = false,
                isMp4 = false,
                isHls = true,
                userAgent = ua
            )
        )
    }
    return result
}

private const val SAFE_MOBILE_CSS =
    "html,body,ytm-app,#app,ytm-watch,.page-container{background:#000!important;background-color:#000!important;overflow:hidden!important;margin:0!important;padding:0!important;width:100%!important;height:100%!important;min-width:0!important;max-width:100%!important;}" +
    "body *{visibility:hidden!important;}" +
    "header,ytm-mobile-topbar-renderer,.mobile-topbar-header,#header-bar,ytm-watch-below-the-player,ytm-single-column-watch-next-results-renderer,ytm-item-section-renderer,ytm-pivot-bar-renderer,.watch-below-the-player,ytm-slim-video-metadata-section-renderer,.slim-video-information-renderer,ytm-companion-slot-renderer,ytm-dialog,tp-yt-paper-dialog,tp-yt-iron-overlay-backdrop,ytm-engagement-panel-section-list-renderer,.ytp-popup,.ytp-panel,.ytp-cards-teaser,.ytp-suggested-action,.player-controls-top,.player-controls-bottom,.player-controls-middle,.player-controls-content,.player-controls-background,.player-controls-background-container,#player-control-overlay,.player-control-overlay,.ytm-player-controls-overlay,.ytp-chrome-top,.ytp-chrome-bottom,.ytp-gradient-top,.ytp-gradient-bottom,.ytp-unmute,.ytp-cued-thumbnail-overlay,.ytp-bezel,.ytp-spinner,.ytp-watermark,.ytp-youtube-button,.ytp-title,.ytp-title-channel,.ytp-pause-overlay,.ytp-pause-overlay-container,.ytp-ce-element,.ytp-endscreen-content,.ytp-ad-overlay-container,.ytp-ad-module,.ytp-ad-message-container,.ytp-large-play-button,.ytp-progress-bar-container,.ytp-time-display,.ytm-autonav-overlay,ytm-custom-control,ytm-progress-bar,.page-load-progress-bar,.ytm-bottom-sheet-overlay,.ytm-mealbar-promo-renderer{display:none!important;opacity:0!important;visibility:hidden!important;pointer-events:none!important;}" +
    "#player-container-id,.player-container,#player,#movie_player,.html5-video-player,.html5-video-container{visibility:visible!important;position:fixed!important;top:0!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;min-width:0!important;min-height:0!important;margin:0!important;padding:0!important;background:#000!important;transform:none!important;contain:none!important;z-index:2147483640!important;}" +
    "video,video.html5-main-video{visibility:visible!important;opacity:1!important;position:fixed!important;top:0!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;min-width:0!important;min-height:0!important;object-fit:contain!important;background:#000!important;transform:none!important;z-index:2147483642!important;}" +
    "html.nt-cover video,html.nt-cover video.html5-main-video{object-fit:cover!important;}" +
    ".ytp-caption-window-container,.ytp-caption-window-container *,.caption-window,.caption-window *,.captions-text,.ytp-caption-segment{visibility:visible!important;z-index:2147483645!important;}" +
    "html.nt-hide-cc .ytp-caption-window-container,html.nt-hide-cc .ytp-caption-window-container *,html.nt-hide-cc .caption-window,html.nt-hide-cc .caption-window *,html.nt-hide-cc .captions-text,html.nt-hide-cc .ytp-caption-segment,html.nt-pip-hide-cc .ytp-caption-window-container,html.nt-pip-hide-cc .ytp-caption-window-container *,html.nt-pip-hide-cc .caption-window,html.nt-pip-hide-cc .caption-window *,html.nt-pip-hide-cc .captions-text,html.nt-pip-hide-cc .ytp-caption-segment,html.nt-mini-hide-cc .ytp-caption-window-container,html.nt-mini-hide-cc .ytp-caption-window-container *,html.nt-mini-hide-cc .caption-window,html.nt-mini-hide-cc .caption-window *,html.nt-mini-hide-cc .captions-text,html.nt-mini-hide-cc .ytp-caption-segment,html.nt-custom-cc .ytp-caption-window-container,html.nt-custom-cc .ytp-caption-window-container *,html.nt-custom-cc .caption-window,html.nt-custom-cc .caption-window *{display:none!important;opacity:0!important;visibility:hidden!important;}" +
    ".ytp-caption-segment{font-family:monospace!important;background:rgba(0,0,0,0.82)!important;color:#fff!important;border-radius:6px!important;padding:2px 6px!important;}" +
    "#nt-cc-box{position:fixed!important;left:4%!important;right:4%!important;bottom:8%!important;display:none;pointer-events:none!important;z-index:2147483647!important;visibility:visible!important;align-items:flex-end!important;}" +
    "#nt-cc-box span{visibility:visible!important;display:inline-block!important;font-family:monospace!important;background:rgba(0,0,0,0.84)!important;color:#fff!important;border-radius:7px!important;padding:4px 9px!important;line-height:1.3!important;white-space:pre-line!important;max-width:92%!important;text-shadow:0 1px 2px rgba(0,0,0,0.9)!important;}" +
    "html.nt-pip-hide-cc #nt-cc-box,html.nt-mini-hide-cc #nt-cc-box,html.nt-hide-cc #nt-cc-box{display:none!important;visibility:hidden!important;}"

private const val SAFE_MOBILE_JS =
    "(function(){try{" +
    "if(!window.__ntPausePatched){window.__ntPausePatched=true;var origPause=HTMLMediaElement.prototype.pause;window.__ntOrigPause=origPause;HTMLMediaElement.prototype.pause=function(){if(!window.__ntUserPaused&&!window.__ntSoftBgPaused&&(!document.hidden||window.__ntBgAudio)&&!this.ended){return;}return origPause.apply(this,arguments);};}" +
    "window.__ntEnableBgSpoof=function(){if(window.__ntVisSpoofed)return;window.__ntVisSpoofed=true;try{Object.defineProperty(document,'hidden',{configurable:true,get:function(){return window.__ntBgAudio?false:false;}});Object.defineProperty(document,'visibilityState',{configurable:true,get:function(){return 'visible';}});}catch(e){}document.addEventListener('visibilitychange',function(e){if(window.__ntBgAudio){e.stopImmediatePropagation();}},true);};if(window.__ntBgAudio)window.__ntEnableBgSpoof();window.__ntKeepBgPlay=function(){window.__ntBgAudio=true;window.__ntSoftBgPaused=false;if(window.__ntEnableBgSpoof)window.__ntEnableBgSpoof();var v=document.querySelector('video');if(v&&v.paused&&!v.ended&&!window.__ntUserPaused){var pr=v.play();if(pr&&pr.catch)pr.catch(function(){});}};" +
    "function injectMobCss(){if(!document.getElementById('nt-safe-mob')){var s=document.createElement('style');s.id='nt-safe-mob';s.textContent='$SAFE_MOBILE_CSS';(document.head||document.documentElement).appendChild(s);}var vp=document.querySelector('meta[name=\"viewport\"]');if(vp){vp.setAttribute('content','width=device-width,initial-scale=1.0,minimum-scale=1.0,maximum-scale=1.0,user-scalable=no');}}" +
    "function ensureCcBox(){var b=document.getElementById('nt-cc-box');if(!b){b=document.createElement('div');b.id='nt-cc-box';var sp=document.createElement('span');b.appendChild(sp);document.documentElement.appendChild(b);}return b;}" +
    "function applyCapStyle(sz,al){var st=document.getElementById('nt-cap-style');if(!st){st=document.createElement('style');st.id='nt-cap-style';(document.head||document.documentElement).appendChild(st);}var posCss='';var jc='center',ta='center';if(al==='left'){jc='flex-start';ta='left';posCss='.caption-window,.ytp-caption-window-bottom{left:3%!important;right:auto!important;margin-left:0!important;transform:none!important;text-align:left!important;}.captions-text{text-align:left!important;}';}else if(al==='right'){jc='flex-end';ta='right';posCss='.caption-window,.ytp-caption-window-bottom{left:auto!important;right:3%!important;margin-left:0!important;transform:none!important;text-align:right!important;}.captions-text{text-align:right!important;}';}else{posCss='.caption-window,.ytp-caption-window-bottom{left:50%!important;right:auto!important;margin-left:0!important;transform:translateX(-50%)!important;text-align:center!important;}.captions-text{text-align:center!important;}';}st.textContent='.ytp-caption-segment,.captions-text,.caption-visual-line{font-size:'+sz+'px!important;line-height:1.25!important;}#nt-cc-box{justify-content:'+jc+'!important;text-align:'+ta+'!important;}#nt-cc-box span{font-size:'+sz+'px!important;text-align:'+ta+'!important;}'+posCss;}" +
    "function getP(){return document.getElementById('movie_player');}function getV(){return document.querySelector('video');}" +
    "function renderCustomCc(curSec){var b=document.getElementById('nt-cc-box');if(!window.__ntCaptionsOn||window.__ntInPip||window.__ntMiniMode||!window.__ntCcReady||!window.__ntCues||window.__ntCues.length===0){if(b)b.style.display='none';return;}b=ensureCcBox();var sp=b.firstChild;var cues=window.__ntCues;var active=[];for(var i=0;i<cues.length;i++){var c=cues[i];if(c.s>curSec+0.05)break;if(curSec>=c.s-0.05&&curSec<c.e){if(active.length===0||active[active.length-1]!==c.t)active.push(c.t);}}var txt=active.slice(-2).join('\\n');if(txt){if(sp.textContent!==txt)sp.textContent=txt;b.style.display='flex';}else{b.style.display='none';}}" +
    "function loadCustomCaptions(){if(window.__ntCcLoading||window.__ntCcReady)return;var p=getP();var pr=null;try{if(p&&p.getPlayerResponse)pr=p.getPlayerResponse();}catch(e){}if(!pr&&window.ytInitialPlayerResponse)pr=window.ytInitialPlayerResponse;var tracks=pr&&pr.captions&&pr.captions.playerCaptionsTracklistRenderer&&pr.captions.playerCaptionsTracklistRenderer.captionTracks;if(!Array.isArray(tracks)||tracks.length===0)return;var best=null;for(var i=0;i<tracks.length;i++){var t=tracks[i];if(t&&t.languageCode&&t.languageCode.indexOf('ru')===0&&t.kind!=='asr'){best=t;break;}}if(!best){for(var i=0;i<tracks.length;i++){var t=tracks[i];if(t&&t.languageCode&&t.languageCode.indexOf('ru')===0){best=t;break;}}}if(!best){for(var i=0;i<tracks.length;i++){var t=tracks[i];if(t&&t.languageCode&&t.languageCode.indexOf('en')===0&&t.kind!=='asr'){best=t;break;}}}if(!best)best=tracks[0];if(!best||!best.baseUrl)return;window.__ntCcLoading=true;window.__ntCcAttempts=(window.__ntCcAttempts||0)+1;try{var u=new URL(best.baseUrl,location.origin);u.searchParams.set('fmt','json3');var fetchUrl=location.origin+u.pathname+u.search;fetch(fetchUrl,{credentials:'include'}).then(function(r){return r.ok?r.json():null;}).then(function(data){window.__ntCcLoading=false;if(!data||!Array.isArray(data.events))return;var raw=[];for(var i=0;i<data.events.length;i++){var ev=data.events[i];if(!ev||!Array.isArray(ev.segs))continue;var parts=[];for(var j=0;j<ev.segs.length;j++){if(ev.segs[j]&&ev.segs[j].utf8)parts.push(ev.segs[j].utf8);}var txt=parts.join('').replace(/\\s+/g,' ').trim();if(!txt)continue;var s=(ev.tStartMs||0)/1000;var d=ev.dDurationMs?(ev.dDurationMs/1000):0;raw.push({s:s,e:d>0?(s+d):-1,t:txt});}raw.sort(function(a,b){return a.s-b.s;});for(var k=0;k<raw.length;k++){if(raw[k].e<=raw[k].s){var nextS=(k+1<raw.length)?raw[k+1].s:(raw[k].s+4);raw[k].e=Math.max(raw[k].s+0.8,Math.min(raw[k].s+5,nextS));}else if(raw[k].e-raw[k].s>8){raw[k].e=raw[k].s+8;}}if(raw.length>0){window.__ntCues=raw;window.__ntCcReady=true;document.documentElement.classList.add('nt-custom-cc');var cv=getV();renderCustomCc(cv&&isFinite(cv.currentTime)?cv.currentTime:0);}}).catch(function(){window.__ntCcLoading=false;});}catch(e){window.__ntCcLoading=false;}}" +
    "window.__ntApplyPrefQuality=function(p){try{if(!p||window.__ntUserPickedQ||window.__ntAutoMaxDone)return;var prefH=Number(window.__ntPrefHeight)||0;if(prefH<=0)return;var lvls=p.getAvailableQualityLevels?p.getAvailableQualityLevels():[];if(!Array.isArray(lvls)||lvls.length===0)return;var map=[{h:2160,c:'hd2160'},{h:2160,c:'highres'},{h:1440,c:'hd1440'},{h:1080,c:'hd1080'},{h:720,c:'hd720'},{h:480,c:'large'},{h:360,c:'medium'},{h:240,c:'small'},{h:144,c:'tiny'}];var chosen='';for(var i=0;i<map.length;i++){if(map[i].h<=prefH&&lvls.indexOf(map[i].c)>=0){chosen=map[i].c;break;}}if(!chosen){for(var j=map.length-1;j>=0;j--){if(lvls.indexOf(map[j].c)>=0){chosen=map[j].c;break;}}}if(!chosen)return;window.__ntAutoMaxDone=true;if(p.setPlaybackQualityRange)p.setPlaybackQualityRange(chosen,chosen);if(p.setPlaybackQuality)p.setPlaybackQuality(chosen);}catch(e){}};" +
    "window.__ntForceMaxQuality=function(p){try{if((Number(window.__ntPrefHeight)||0)>0){window.__ntApplyPrefQuality(p);}}catch(e){}};" +
    "window.__ntEnsureSharpSvg=function(k){try{var svg=document.getElementById('nt-sharp-svg');if(!svg){var ns='http://www.w3.org/2000/svg';svg=document.createElementNS(ns,'svg');svg.id='nt-sharp-svg';svg.setAttribute('style','position:fixed;width:0;height:0;pointer-events:none;visibility:hidden;');var f=document.createElementNS(ns,'filter');f.id='nt-sharp-filter';var cm=document.createElementNS(ns,'feConvolveMatrix');cm.id='nt-sharp-matrix';cm.setAttribute('order','3');cm.setAttribute('preserveAlpha','true');f.appendChild(cm);svg.appendChild(f);document.documentElement.appendChild(svg);}var m=document.getElementById('nt-sharp-matrix');if(m){var c=(1+4*k).toFixed(3);var n=(-k).toFixed(3);m.setAttribute('kernelMatrix','0 '+n+' 0 '+n+' '+c+' '+n+' 0 '+n+' 0');}}catch(e){}};" +
    "window.__ntApplyAiFilter=function(mode,str){try{var s=Math.max(0.2,Math.min(1,Number(str)||0.75));var st=document.getElementById('nt-ai-css');if(!st){st=document.createElement('style');st.id='nt-ai-css';(document.head||document.documentElement).appendChild(st);}if(mode==='sharp'){window.__ntEnsureSharpSvg(0.22+0.52*s);var con=(1+0.07*s).toFixed(3);var sat=(1+0.05*s).toFixed(3);st.textContent='video,video.html5-main-video{filter:url(#nt-sharp-filter) contrast('+con+') saturate('+sat+')!important;}';}else if(mode==='auto'){var br=(1-0.03*s).toFixed(3);var con2=(1+0.14*s).toFixed(3);var sat2=(1+0.08*s).toFixed(3);st.textContent='video,video.html5-main-video{filter:brightness('+br+') contrast('+con2+') saturate('+sat2+')!important;}';}else if(mode==='vivid'){var br3=(1+0.04*s).toFixed(3);var con3=(1+0.09*s).toFixed(3);var sat3=(1+0.36*s).toFixed(3);st.textContent='video,video.html5-main-video{filter:brightness('+br3+') contrast('+con3+') saturate('+sat3+')!important;}';}else{st.textContent='video,video.html5-main-video{filter:none!important;}';}}catch(e){}};" +
    "injectMobCss();" +
    "applyCapStyle(window.__ntCaptionSize||16,window.__ntCaptionAlign||'center');" +
    "window.__ntApplyAiFilter(window.__ntAiMode||'off',window.__ntAiStrength||0.75);" +
    "if(window.__ntMobInit){if(window.__ntRefit)window.__ntRefit();return;}" +
    "window.__ntMobInit=true;window.__ntPlaybackRate=1;window.__ntCaptionsOn=false;window.__ntInPip=false;window.__ntCcReady=false;window.__ntCcLoading=false;window.__ntCcAttempts=0;window.__ntCues=[];window.__ntUserMuted=false;window.__ntUserPaused=false;window.__ntSoftBgPaused=false;window.__ntMiniMode=false;window.__ntStartedOnce=false;window.__ntStreamsSent=false;window.__ntDescSent=false;window.__ntChanSent=false;window.__ntMobZoom=1;window.__ntWaiting=false;window.__ntBoundV=null;window.__ntLastCur=-1;window.__ntLastResumeKick=0;window.__ntRotTimer=null;window.__ntRotTimer2=null;window.__ntStartSeekDone=false;window.__ntRealHeights=[];window.__ntLastEmit='';window.__ntUserPickedQ=false;window.__ntAutoMaxDone=false;" +
    "document.documentElement.classList.add('nt-hide-cc');" +
    "function normH(eff){if(eff>=2000)return 2160;if(eff>=1350)return 1440;if(eff>=1000)return 1080;if(eff>=680)return 720;if(eff>=440)return 480;if(eff>=320)return 360;if(eff>=210)return 240;if(eff>=120)return 144;return 0;}" +
    "function patchPlayerPause(p){if(!p||p.__ntPauseWrapped)return;p.__ntPauseWrapped=true;if(typeof p.pauseVideo==='function'){var origPV=p.pauseVideo;p.__ntOrigPauseVideo=origPV;p.pauseVideo=function(){if(!window.__ntUserPaused&&!window.__ntSoftBgPaused&&(!document.hidden||window.__ntBgAudio)){return;}return origPV.apply(this,arguments);};}}" +
    "function playClean(){var p=getP(),v=getV();patchPlayerPause(p);if(v&&!window.__ntUserMuted){v.muted=false;v.volume=window.__ntNightAudio?0.72:1;}if(p&&typeof p.playVideo==='function'){try{p.playVideo();}catch(e){}}setTimeout(function(){var cv=getV();if(cv&&cv.paused&&!cv.ended&&!window.__ntUserPaused&&!window.__ntSoftBgPaused&&(!document.hidden||window.__ntBgAudio)){var pr=cv.play();if(pr&&pr.catch){pr.catch(function(){try{cv.muted=true;var pr2=cv.play();if(pr2&&pr2.then){pr2.then(function(){setTimeout(function(){if(!window.__ntUserMuted&&cv&&!cv.paused){cv.muted=false;cv.volume=window.__ntNightAudio?0.72:1;}},180);}).catch(function(){});}}catch(e){}});}}},90);}" +
    "window.__ntBgPauseSoft=function(){if(window.__ntBgAudio)return;window.__ntSoftBgPaused=true;var p=getP(),v=getV();if(p&&p.__ntOrigPauseVideo){try{p.__ntOrigPauseVideo.call(p);}catch(e){}}if(v){if(window.__ntOrigPause){window.__ntOrigPause.call(v);}else{v.pause();}}};" +
    "window.__ntAppResume=function(shouldPlay){window.__ntSoftBgPaused=false;window.__ntWaiting=false;window.__ntRefit();var p=getP(),v=getV();var tr=Number(window.__ntPlaybackRate)||1;if(tr!==1){if(p&&p.setPlaybackRate){try{p.setPlaybackRate(tr);}catch(e){}}if(v)v.playbackRate=tr;}if(shouldPlay&&!window.__ntUserPaused&&v&&!v.ended){playClean();setTimeout(function(){var cv=getV();if(cv&&!window.__ntUserPaused&&!cv.ended&&(cv.paused||cv.readyState<3)){try{if(isFinite(cv.currentTime)&&cv.currentTime>0.2){cv.currentTime=cv.currentTime+0.01;}}catch(e){}playClean();}},280);}else if(v&&v.readyState>=2&&isFinite(v.currentTime)){try{v.currentTime=v.currentTime;}catch(e){}}if(v)renderCustomCc(isFinite(v.currentTime)?v.currentTime:0);emitMob(false,true);};" +
    "window.__ntSetCaptionStyle=function(sz,al){window.__ntCaptionSize=sz;window.__ntCaptionAlign=al;applyCapStyle(sz,al);};" +
    "function emitMob(forceBuf,forceSend){var p=getP(),v=getV();patchPlayerPause(p);var curVid='';if(p&&p.getVideoData){try{curVid=(p.getVideoData()&&p.getVideoData().video_id)||'';}catch(e){}}if(!curVid){try{curVid=(new URLSearchParams(location.search)).get('v')||'';}catch(e){}}var isAd=!!document.querySelector('.ad-showing,.ad-interrupting');var cur=(v&&isFinite(v.currentTime))?Math.round(v.currentTime*10)/10:0;var dur=(v&&isFinite(v.duration))?Math.round(v.duration*10)/10:0;var vh=(v&&v.videoHeight)?v.videoHeight:0;if(v&&!v.paused&&!v.ended&&window.__ntLastCur>=0&&Math.abs(cur-window.__ntLastCur)>0.04){window.__ntWaiting=false;}window.__ntLastCur=cur;var ready=!!(v&&(!isAd||window.__ntAutoSkip===false)&&((vh>0&&(v.readyState>=2||cur>0.05))||window.__ntStartedOnce));var isBuf=!!(forceBuf||!ready||(v&&(v.seeking||(!v.paused&&!v.ended&&(v.readyState<3||window.__ntWaiting)))));var playing=!!(v&&!v.paused&&!v.ended&&!isBuf);if(window.__ntExpectedVid&&curVid&&curVid!==window.__ntExpectedVid){ready=false;playing=false;isBuf=true;vh=0;cur=0;}var st=isBuf?3:(playing?1:(ready?2:-1));var q='auto',qs=[];if(p){try{if(p.getPlaybackQuality)q=p.getPlaybackQuality()||'auto';if(p.getAvailableQualityLevels)qs=p.getAvailableQualityLevels()||[];}catch(e){}}var bufSec=0;if(v&&v.buffered){try{for(var bi=0;bi<v.buffered.length;bi++){if(v.buffered.start(bi)<=cur+1&&v.buffered.end(bi)>bufSec){bufSec=Math.round(v.buffered.end(bi)*10)/10;}}}catch(e){}}var payload=JSON.stringify({ready:ready,playing:playing,buffering:isBuf,ad:isAd,muted:!!(v&&v.muted),st:st,cur:cur,dur:dur,buf:bufSec,vh:vh,q:q,qs:qs,rh:window.__ntRealHeights||[],vid:curVid||window.__ntExpectedVid||''});if(forceSend||payload!==window.__ntLastEmit){window.__ntLastEmit=payload;if(window.NothingBridge&&window.NothingBridge.onState){window.NothingBridge.onState(payload);}}}" +
    "function bindV(v){if(!v||v===window.__ntBoundV)return;window.__ntBoundV=v;v.addEventListener('timeupdate',function(){renderCustomCc(isFinite(v.currentTime)?v.currentTime:0);});v.addEventListener('waiting',function(){window.__ntWaiting=true;emitMob(true,true);});v.addEventListener('seeking',function(){window.__ntWaiting=true;renderCustomCc(isFinite(v.currentTime)?v.currentTime:0);emitMob(true,true);});v.addEventListener('stalled',function(){window.__ntWaiting=true;emitMob(true,true);});v.addEventListener('playing',function(){window.__ntWaiting=false;renderCustomCc(isFinite(v.currentTime)?v.currentTime:0);emitMob(false,true);});v.addEventListener('canplay',function(){if(!v.seeking)window.__ntWaiting=false;emitMob(false,true);});v.addEventListener('seeked',function(){if(v.readyState>=3||v.paused)window.__ntWaiting=false;renderCustomCc(isFinite(v.currentTime)?v.currentTime:0);emitMob(false,true);});v.addEventListener('pause',function(){if(!v.seeking)window.__ntWaiting=false;emitMob(false,true);});v.addEventListener('ended',function(){window.__ntWaiting=false;emitMob(false,true);});}" +
    "window.__ntSetZoom=function(sc){window.__ntMobZoom=sc;if(sc>1.01)document.documentElement.classList.add('nt-cover');else document.documentElement.classList.remove('nt-cover');if(window.__ntRefit)window.__ntRefit();};" +
    "window.__ntRefit=function(){injectMobCss();try{window.scrollTo(0,0);document.documentElement.scrollLeft=0;if(document.body)document.body.scrollLeft=0;}catch(e){}var v=getV();if(v){bindV(v);v.style.setProperty('position','fixed','important');v.style.setProperty('top','0px','important');v.style.setProperty('left','0px','important');v.style.setProperty('right','0px','important');v.style.setProperty('bottom','0px','important');v.style.setProperty('width','100%','important');v.style.setProperty('height','100%','important');v.style.setProperty('z-index','2147483642','important');var fit=(window.__ntMiniMode||window.__ntMobZoom>1.01)?'cover':'contain';v.style.setProperty('object-fit',fit,'important');}};" +
    "window.__ntProtectRotation=function(){if(window.__ntUserPaused||window.__ntSoftBgPaused||document.hidden)return;if(window.__ntRotTimer)clearTimeout(window.__ntRotTimer);if(window.__ntRotTimer2)clearTimeout(window.__ntRotTimer2);window.__ntRotTimer=setTimeout(function(){var v=getV();if(v&&v.paused&&!v.ended&&!window.__ntUserPaused&&!window.__ntSoftBgPaused&&!document.hidden){playClean();}},240);window.__ntRotTimer2=setTimeout(function(){var v=getV();if(v&&v.paused&&!v.ended&&!window.__ntUserPaused&&!window.__ntSoftBgPaused&&!document.hidden){playClean();}},680);};" +
    "window.addEventListener('resize',function(){window.__ntRefit();window.__ntProtectRotation();});" +
    "window.addEventListener('orientationchange',function(){window.__ntProtectRotation();setTimeout(function(){window.__ntRefit();},120);});" +
    "function tryExtractMeta(p){var pr=null;try{if(p&&p.getPlayerResponse)pr=p.getPlayerResponse();}catch(e){}if(!pr&&window.ytInitialPlayerResponse)pr=window.ytInitialPlayerResponse;if(!pr)return;if(!window.__ntChanSent&&pr.videoDetails&&pr.videoDetails.channelId){var cid=String(pr.videoDetails.channelId).trim();if(cid){window.__ntChanSent=true;if(window.NothingBridge&&window.NothingBridge.onChannelId)window.NothingBridge.onChannelId(cid);}}if(!window.__ntDescSent&&pr.videoDetails&&pr.videoDetails.shortDescription){var desc=String(pr.videoDetails.shortDescription).trim();if(desc){window.__ntDescSent=true;if(window.NothingBridge&&window.NothingBridge.onDescription)window.NothingBridge.onDescription(desc);}}if(pr.streamingData&&(!window.__ntRealHeights||window.__ntRealHeights.length===0)){var rmap={};var lists=[pr.streamingData.adaptiveFormats,pr.streamingData.formats];for(var li=0;li<lists.length;li++){var arr=lists[li];if(!Array.isArray(arr))continue;for(var fi=0;fi<arr.length;fi++){var it=arr[fi];if(!it)continue;var mt=String(it.mimeType||'').toLowerCase();if(mt&&mt.indexOf('video/')!==0)continue;var ql=String(it.qualityLabel||'');var qm=ql.match(/^([0-9]{3,4})p/);var eff=qm?parseInt(qm[1],10):((it.width&&it.height)?Math.min(it.width,it.height):(it.height||0));var sh=normH(eff);if(sh>0)rmap[sh]=true;}}var rarr=Object.keys(rmap).map(Number).sort(function(a,b){return b-a;});if(rarr.length>0)window.__ntRealHeights=rarr;}if(!window.__ntStreamsSent&&pr.streamingData){var sd=pr.streamingData;var out={hls:sd.hlsManifestUrl||'',formats:[],adaptive:[]};if(Array.isArray(sd.formats)){for(var i=0;i<sd.formats.length;i++){var f=sd.formats[i];if(f&&f.url)out.formats.push({h:f.height||360,mime:f.mimeType||'',url:f.url});}}if(Array.isArray(sd.adaptiveFormats)){for(var j=0;j<sd.adaptiveFormats.length;j++){var af=sd.adaptiveFormats[j];if(af&&af.url){var at=af.audioTrack||{};out.adaptive.push({h:af.height||0,mime:af.mimeType||'',br:af.bitrate||0,tid:at.id||'',tname:at.displayName||'',tdef:!!at.audioIsDefault,url:af.url});}}}if(out.hls||out.formats.length>0||out.adaptive.length>0){window.__ntStreamsSent=true;if(window.NothingBridge&&window.NothingBridge.onStreams)window.NothingBridge.onStreams(JSON.stringify(out));}}}" +
    "window.__ntTogglePlay=function(){var p=getP(),v=getV();if(!v)return;if(v.seeking||(!v.paused&&!v.ended&&(v.readyState<3||window.__ntWaiting)))return;if(v.paused){window.__ntUserPaused=false;window.__ntSoftBgPaused=false;playClean();emitMob(false,true);}else{window.__ntUserPaused=true;if(p&&p.__ntOrigPauseVideo){try{p.__ntOrigPauseVideo.call(p);}catch(e){}}else if(p&&p.pauseVideo){try{p.pauseVideo();}catch(e){}}if(window.__ntOrigPause){window.__ntOrigPause.call(v);}else{v.pause();}emitMob(false,true);}};" +
    "function isSecBuffered(v,sec){if(!v||!v.buffered)return false;try{for(var i=0;i<v.buffered.length;i++){if(sec>=v.buffered.start(i)-0.2&&sec<=v.buffered.end(i)-0.3)return true;}}catch(e){}return false;}" +
    "window.__ntSeekTo=function(sec){var p=getP(),v=getV();if(v&&isFinite(sec)){var inBuf=isSecBuffered(v,sec);window.__ntLastCur=-1;if(inBuf){window.__ntWaiting=false;v.currentTime=sec;}else{window.__ntWaiting=true;if(p&&p.seekTo){try{p.seekTo(sec,true);}catch(e){v.currentTime=sec;}}else{v.currentTime=sec;}}renderCustomCc(sec);emitMob(!inBuf,true);}};" +
    "window.__ntFastSkip=function(sec){var p=getP(),v=getV();if(v&&isFinite(sec)){var inBuf=isSecBuffered(v,sec);window.__ntLastCur=-1;if(inBuf){window.__ntWaiting=false;if(typeof v.fastSeek==='function'){try{v.fastSeek(sec);}catch(e){v.currentTime=sec;}}else{v.currentTime=sec;}}else{window.__ntWaiting=false;if(p&&p.seekTo){try{p.seekTo(sec,true);}catch(e){v.currentTime=sec;}}else{v.currentTime=sec;}}if(v.paused&&!v.ended&&!window.__ntUserPaused){playClean();}renderCustomCc(sec);emitMob(false,true);}};" +
    "window.__ntSeekBy=function(d){var v=getV();if(!v)return;window.__ntSeekTo(Math.max(0,Math.min(v.duration||999999,(v.currentTime||0)+d)));};" +
    "window.__ntToggleMute=function(){var p=getP(),v=getV();window.__ntUserMuted=!window.__ntUserMuted;if(window.__ntUserMuted){if(p&&p.mute){try{p.mute();}catch(e){}}if(v)v.muted=true;}else{if(p&&p.unMute){try{p.unMute();}catch(e){}}if(v){v.muted=false;v.volume=window.__ntNightAudio?0.72:1;}}};" +
    "window.__ntSetRate=function(r){var rate=Number(r)||1;window.__ntPlaybackRate=rate;var p=getP(),v=getV();if(p&&p.setPlaybackRate){try{p.setPlaybackRate(rate);}catch(e){}}if(v)v.playbackRate=rate;};" +
    "window.__ntSetQuality=function(q){var p=getP(),v=getV();if(!p)return;window.__ntUserPickedQ=(q!=='auto');try{if(q==='auto'){if(p.setPlaybackQualityRange)p.setPlaybackQualityRange('tiny','highres');}else{if(p.setPlaybackQualityRange)p.setPlaybackQualityRange(q,q);if(p.setPlaybackQuality)p.setPlaybackQuality(q);}}catch(e){}emitMob(false,true);};" +
    "window.__ntSetCaptions=function(on){window.__ntCaptionsOn=!!on;var p=getP(),v=getV();if(on){document.documentElement.classList.remove('nt-hide-cc');applyCapStyle(window.__ntCaptionSize||16,window.__ntCaptionAlign||'center');if(!window.__ntCcReady){window.__ntCcAttempts=0;loadCustomCaptions();try{if(p&&p.loadModule)p.loadModule('captions');var tl=p&&p.getOption?p.getOption('captions','tracklist'):null;if(Array.isArray(tl)&&tl.length>0&&p.setOption){var tr=tl.find(function(x){return x&&x.languageCode&&x.languageCode.indexOf('ru')===0;})||tl[0];if(tr)p.setOption('captions','track',tr);}}catch(e){}}renderCustomCc(v&&isFinite(v.currentTime)?v.currentTime:0);}else{document.documentElement.classList.add('nt-hide-cc');var b=document.getElementById('nt-cc-box');if(b)b.style.display='none';}};" +
    "window.__ntSetPipMode=function(inPip){window.__ntInPip=!!inPip;var v=getV();if(inPip){document.documentElement.classList.add('nt-pip-hide-cc');var b=document.getElementById('nt-cc-box');if(b)b.style.display='none';}else{document.documentElement.classList.remove('nt-pip-hide-cc');if(window.__ntCaptionsOn){document.documentElement.classList.remove('nt-hide-cc');if(!window.__ntCcReady)loadCustomCaptions();renderCustomCc(v&&isFinite(v.currentTime)?v.currentTime:0);}}};" +
    "window.__ntSwitchVideo=function(vid,startSec){try{var p=getP();if(window.__ntSwitchWd)clearTimeout(window.__ntSwitchWd);window.__ntExpectedVid=vid;window.__ntUserPaused=false;window.__ntSoftBgPaused=false;window.__ntStartedOnce=false;window.__ntStreamsSent=false;window.__ntDescSent=false;window.__ntChanSent=false;window.__ntRealHeights=[];window.__ntLastEmit='';window.__ntWaiting=true;window.__ntStartSec=startSec||0;window.__ntStartSeekDone=false;window.__ntCcReady=false;window.__ntCcLoading=false;window.__ntCcAttempts=0;window.__ntCues=[];window.__ntAutoMaxDone=false;if(p&&typeof p.loadVideoById==='function'){p.loadVideoById({videoId:vid,startSeconds:Math.max(0,startSec||0)});setTimeout(function(){playClean();window.__ntRefit();emitMob(true,true);},60);window.__ntSwitchWd=setTimeout(function(){var cv=getV();var cp=getP();var cvid='';try{cvid=(cp&&cp.getVideoData&&cp.getVideoData().video_id)||'';}catch(e){}if(!cv||cv.videoHeight<=0||cv.readyState<2||(cvid&&cvid!==vid)){var tp2=(startSec&&startSec>=2)?('&t='+Math.floor(startSec)+'s'):'';location.replace('https://m.youtube.com/watch?v='+vid+tp2+'&hl=ru&gl=RU');}},2200);return;}}catch(e){}var tp=(startSec&&startSec>=2)?('&t='+Math.floor(startSec)+'s'):'';location.replace('https://m.youtube.com/watch?v='+vid+tp+'&hl=ru&gl=RU');};" +
    "window.__ntSetMiniMode=function(inMini){window.__ntMiniMode=!!inMini;var v=getV();if(inMini){document.documentElement.classList.add('nt-mini-hide-cc');var b=document.getElementById('nt-cc-box');if(b)b.style.display='none';}else{document.documentElement.classList.remove('nt-mini-hide-cc');if(window.__ntCaptionsOn){document.documentElement.classList.remove('nt-hide-cc');if(!window.__ntCcReady)loadCustomCaptions();renderCustomCc(v&&isFinite(v.currentTime)?v.currentTime:0);}}if(window.__ntRefit)window.__ntRefit();};" +
    "window.__ntRefit();" +
    "function ntLoop(){try{var p=getP(),v=getV();if(v&&v!==window.__ntBoundV){window.__ntRefit();}patchPlayerPause(p);tryExtractMeta(p);if(!window.__ntCcReady&&!window.__ntCcLoading&&(window.__ntCcAttempts||0)<2){loadCustomCaptions();}if(v){renderCustomCc(isFinite(v.currentTime)?v.currentTime:0);}window.__ntForceMaxQuality(p);var isAd=!!document.querySelector('.ad-showing,.ad-interrupting');" +
    "if(window.__ntAutoSkip!==false&&isAd){var sk=document.querySelector('.ytp-skip-ad-button,.ytp-ad-skip-button,.ytp-ad-skip-button-modern');if(sk){try{sk.click();}catch(e){}}if(v&&isFinite(v.duration)&&v.duration>0){v.muted=true;v.currentTime=v.duration;}}" +
    "if(v&&(!isAd||window.__ntAutoSkip===false)){if(!window.__ntStartSeekDone&&window.__ntStartSec>2&&v.readyState>=2){window.__ntStartSeekDone=true;if(Math.abs(v.currentTime-window.__ntStartSec)>3){v.currentTime=window.__ntStartSec;}}if(!window.__ntUserMuted&&v.muted&&!v.paused){if(p&&p.unMute){try{p.unMute();}catch(e){}}v.muted=false;v.volume=window.__ntNightAudio?0.72:1;}if(!window.__ntUserPaused&&!window.__ntSoftBgPaused&&(!document.hidden||window.__ntBgAudio)&&v.paused&&!v.ended){var now=Date.now();if(now-(window.__ntLastResumeKick||0)>650){window.__ntLastResumeKick=now;playClean();}}var tr=Number(window.__ntPlaybackRate)||1;if(Math.abs((v.playbackRate||1)-tr)>0.03){if(p&&p.setPlaybackRate){try{p.setPlaybackRate(tr);}catch(e){}}v.playbackRate=tr;}if(v.currentTime>0.05)window.__ntStartedOnce=true;}" +
    "emitMob(false,false);}catch(e){}var cv2=getV();var delay=window.__ntMiniMode?780:((cv2&&cv2.paused)?900:340);setTimeout(ntLoop,delay);}" +
    "ntLoop();}catch(e){}})();"
