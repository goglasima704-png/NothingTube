package com.nothingtube.app.ui.auth

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.data.UiStyleManager
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.ui.theme.NothingColors

private const val LOGIN_URL = "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&continue=https%3A%2F%2Fm.youtube.com%2F"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleLoginScreen(
    onClose: () -> Unit,
    onSuccess: () -> Unit,
    mandatory: Boolean = true,
    addAdditionalAccount: Boolean = false
) {
    val isYtMode = UiStyleManager.uiPreset.collectAsState().value == "youtube"
    var statusHint by remember { mutableStateOf(if (addAdditionalAccount) "Войди в новый аккаунт Google" else "Войди в Google — окно закроется само") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var failedUrl by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(10) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var completed by remember { mutableStateOf(false) }
    val vpnActive by NothingDpiProxy.isVpnActive.collectAsState()
    val effDpiMode by NothingDpiProxy.effectiveMode.collectAsState()
    val loginDpiPaused by NothingDpiProxy.isLoginDpiPaused.collectAsState()

    LaunchedEffect(Unit) {
        NothingDpiProxy.refreshNetworkState()
    }

    fun checkAndFinish(): Boolean {
        if (completed) return true
        if (YouTubeAuthManager.syncFromCookieManager()) {
            completed = true
            onSuccess()
            return true
        }
        return false
    }

    fun resetSessionAndReload() {
        errorText = null
        failedUrl = null
        statusHint = "Сброс сессии и перезапуск входа..."
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
        webViewRef?.apply {
            stopLoading()
            clearCache(true)
            clearHistory()
            loadUrl(LOGIN_URL)
        }
        reloadNonce++
    }

    BackHandler {
        val wv = webViewRef
        if (errorText == null && wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (!mandatory) {
            onClose()
        } else {
            statusHint = "Для работы клиента необходим вход в аккаунт Google"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            NothingDpiProxy.setLoginBypassPaused(false)
            if (!completed && addAdditionalAccount) {
                YouTubeAuthManager.cancelAddAccount()
            }
            try {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            } catch (_: Throwable) {
            }
            webViewRef = null
        }
    }

    val screenBg = if (isYtMode) (if (NothingColors.isLightTheme) Color.White else Color(0xFF0F0F0F)) else NothingColors.Black
    val accentCol = if (isYtMode) Color(0xFFFF0033) else NothingColors.Red

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        addAdditionalAccount -> if (isYtMode) "Добавить аккаунт" else "ДОБАВИТЬ АККАУНТ"
                        mandatory -> if (isYtMode) "Вход в Google" else "ВХОД ОБЯЗАТЕЛЕН"
                        else -> if (isYtMode) "Вход в аккаунт Google" else "ВХОД В GOOGLE"
                    },
                    color = NothingColors.White,
                    fontFamily = if (isYtMode) FontFamily.Default else FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isYtMode) 17.sp else 13.sp
                )
                Text(
                    text = statusHint,
                    color = NothingColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isYtMode) Color.Transparent else NothingColors.SurfaceElevated)
                        .clickable {
                            errorText = null
                            failedUrl = null
                            if (checkAndFinish()) return@clickable
                            webViewRef?.reload()
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Обновить",
                        tint = NothingColors.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (!mandatory) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isYtMode) Color.Transparent else NothingColors.SurfaceElevated)
                            .clickable(onClick = onClose)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = NothingColors.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
        ) {
            val transportLabel = when {
                vpnActive -> "Сеть: VPN активен"
                effDpiMode != "off" -> "Сеть: DPI (${AppSettings.dpiModeLabel(effDpiMode)})"
                loginDpiPaused -> "Сеть: прямая (DPI на паузе)"
                else -> "Сеть: прямое соединение"
            }
            val transportColor = when {
                vpnActive -> Color(0xFF30D158)
                effDpiMode != "off" -> Color(0xFFFFB300)
                else -> NothingColors.TextSecondary
            }
            Text(
                text = transportLabel,
                color = transportColor,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            )
            if (!vpnActive && (effDpiMode != "off" || loginDpiPaused)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .clickable {
                            NothingDpiProxy.setLoginBypassPaused(!loginDpiPaused)
                            errorText = null
                            failedUrl = null
                            webViewRef?.reload()
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (loginDpiPaused) "Вкл. DPI" else "Пауза DPI",
                        color = NothingColors.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { (progress / 100f).coerceIn(0f, 1f) },
            color = accentCol,
            trackColor = NothingColors.SurfaceElevated,
            modifier = Modifier.fillMaxWidth().height(3.dp)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    if (addAdditionalAccount) {
                        YouTubeAuthManager.prepareForAddAccount()
                    }
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        if (addAdditionalAccount) {
                            clearCache(true)
                            clearHistory()
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                errorText = null
                                failedUrl = null
                                statusHint = "Загрузка..."
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                CookieManager.getInstance().flush()
                                if (checkAndFinish()) return
                                if (url?.contains("youtube.com") == true && !url.contains("accounts.youtube.com")) {
                                    statusHint = "Сессия получена, завершаем вход..."
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame != true) return
                                val desc = error?.description?.toString().orEmpty()
                                val url = request.url?.toString().orEmpty()
                                if (url.contains("accounts.youtube.com") && checkAndFinish()) {
                                    return
                                }
                                failedUrl = url
                                errorText = if (desc.isBlank()) "Тайм-аут соединения при входе" else desc
                                statusHint = "Ошибка загрузки страницы входа"
                            }
                        }
                        loadUrl(LOGIN_URL)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    webViewRef = wv
                    if (reloadNonce > 0 && wv.url.isNullOrBlank()) {
                        wv.loadUrl(LOGIN_URL)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (errorText != null) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(screenBg)
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Сбой при входе в аккаунт",
                        color = accentCol,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = errorText.orEmpty(), color = NothingColors.White, fontSize = 13.sp)
                    if (!failedUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = failedUrl.orEmpty(),
                            color = NothingColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentCol)
                                .clickable {
                                    if (checkAndFinish()) return@clickable
                                    errorText = null
                                    webViewRef?.loadUrl("https://m.youtube.com/")
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            Text("Проверить вход", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
                                .clickable { resetSessionAndReload() }
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            Text("Сбросить сессию", color = NothingColors.White, fontSize = 12.5.sp)
                        }
                    }
                    if (!vpnActive && (effDpiMode != "off" || loginDpiPaused)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(12.dp))
                                .clickable {
                                    NothingDpiProxy.setLoginBypassPaused(!loginDpiPaused)
                                    errorText = null
                                    failedUrl = null
                                    webViewRef?.loadUrl(LOGIN_URL)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (loginDpiPaused) "Вернуть DPI и повторить" else "Отключить DPI на время входа",
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
