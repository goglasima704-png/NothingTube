package com.nothingtube.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.compose.material.icons.rounded.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.nothingtube.app.data.AppSessionCache
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.AppUpdater
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.GoogleSyncApi
import com.nothingtube.app.data.IncomingLinkHandler
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.SearchSuggestionsApi
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.VideoDownloadManager
import com.nothingtube.app.data.YouTubeAccountApi
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.auth.GoogleLoginScreen
import com.nothingtube.app.ui.components.DotMatrixPlayEmblem
import com.nothingtube.app.ui.components.NothingBottomBar
import com.nothingtube.app.ui.components.NothingNavTab
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.NothingSkeletonCard
import com.nothingtube.app.ui.components.NothingVideoCard
import com.nothingtube.app.ui.components.NothingWatchedVideoCard
import com.nothingtube.app.ui.profile.ProfileScreen
import com.nothingtube.app.ui.shorts.ShortsPlayerScreen
import com.nothingtube.app.ui.components.nothingDotGrid
import com.nothingtube.app.ui.channel.ChannelScreen
import com.nothingtube.app.data.NotificationEntry
import com.nothingtube.app.data.NotificationsApi
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.ui.components.CustomMainNavBar
import com.nothingtube.app.ui.components.GestureZoneSettingsDialog
import com.nothingtube.app.ui.components.NothingImageLoader
import com.nothingtube.app.data.NothingDpiProxy
import com.nothingtube.app.ui.components.DpiBypassSettingsDialog
import com.nothingtube.app.ui.components.SponsorBlockSettingsDialog
import com.nothingtube.app.ui.components.PlayerOverlayCustomizerDialog
import com.nothingtube.app.ui.components.UpdateDialog
import com.nothingtube.app.ui.components.SettingsBackupDialog
import com.nothingtube.app.ui.components.SettingsCategoryBanner
import com.nothingtube.app.ui.components.UiCustomizerDialog
import com.nothingtube.app.ui.components.YouTubeSplashOverlay
import com.nothingtube.app.ui.components.bounceClickable
import com.nothingtube.app.ui.components.staggeredEntrance
import com.nothingtube.app.ui.notifications.NotificationsScreen
import com.nothingtube.app.ui.settings.SettingsScreen
import com.nothingtube.app.ui.player.ActiveVideoWebHolder
import com.nothingtube.app.ui.player.NothingPlayerScreen
import com.nothingtube.app.ui.theme.NothingColors
import com.nothingtube.app.ui.theme.NothingTubeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

class MainActivity : ComponentActivity() {
    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private var lastPipParamsKey: String = ""
    @Volatile
    private var suppressPipUntilMs: Long = 0L

    fun suppressPipTemporarily(durationMs: Long = 3_500L) {
        suppressPipUntilMs = SystemClock.elapsedRealtime() + durationMs
        isEnteringPipFlow.value = false
    }

    override fun startActivity(intent: Intent, options: Bundle?) {
        suppressPipTemporarily(3_500L)
        super.startActivity(intent, options)
    }

    private val pipActionReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            when (intent?.action) {
                ACTION_PIP_TOGGLE_PLAY -> onPipTogglePlayCallback?.invoke()
                ACTION_PIP_REWIND -> onPipSeekByCallback?.invoke(-10f)
                ACTION_PIP_FORWARD -> onPipSeekByCallback?.invoke(10f)
                ACTION_PIP_MUTE -> onPipToggleMuteCallback?.invoke()
                ACTION_PIP_NEXT -> onPipNextCallback?.invoke()
                ACTION_PIP_CLOSE -> onPipDismissedCallback?.invoke()
            }
        }
    }

    companion object {
        private const val ACTION_PIP_TOGGLE_PLAY = "com.nothingtube.app.ACTION_PIP_TOGGLE_PLAY"
        private const val ACTION_PIP_REWIND = "com.nothingtube.app.ACTION_PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "com.nothingtube.app.ACTION_PIP_FORWARD"
        private const val ACTION_PIP_MUTE = "com.nothingtube.app.ACTION_PIP_MUTE"
        private const val ACTION_PIP_NEXT = "com.nothingtube.app.ACTION_PIP_NEXT"
        private const val ACTION_PIP_CLOSE = "com.nothingtube.app.ACTION_PIP_CLOSE"
        @Volatile
        var isVideoPlayingForPip: Boolean = false
        @Volatile
        var isPipPlayingNow: Boolean = false
        @Volatile
        var isPipMutedNow: Boolean = false
        @Volatile
        var pipCanGoNext: Boolean = false
        @Volatile
        var pipTitle: String = ""
        @Volatile
        var pipSubtitle: String = ""
        @Volatile
        var pipAspectRatio: android.util.Rational = android.util.Rational(16, 9)
        @Volatile
        var pipSourceRect: android.graphics.Rect? = null
        @Volatile
        var onPipTogglePlayCallback: (() -> Unit)? = null
        @Volatile
        var onPipSeekByCallback: ((Float) -> Unit)? = null
        @Volatile
        var onPipToggleMuteCallback: (() -> Unit)? = null
        @Volatile
        var onPipNextCallback: (() -> Unit)? = null
        @Volatile
        var onPipDismissedCallback: (() -> Unit)? = null
        @Volatile
        var isPlayerFullscreenNow: Boolean = false
        val isInPipModeFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isEnteringPipFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun makePipAction(actionName: String, reqCode: Int, iconRes: Int, label: String): android.app.RemoteAction {
        val i = android.content.Intent(actionName).setPackage(packageName)
        val pi = android.app.PendingIntent.getBroadcast(
            this,
            reqCode,
            i,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        return android.app.RemoteAction(
            android.graphics.drawable.Icon.createWithResource(this, iconRes),
            label,
            label,
            pi
        )
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(
        isPlaying: Boolean,
        isMuted: Boolean,
        canNext: Boolean,
        autoEnter: Boolean
    ): android.app.PictureInPictureParams {
        val rewAction = makePipAction(ACTION_PIP_REWIND, 700, android.R.drawable.ic_media_rew, "-10 сек")
        val playAction = makePipAction(
            ACTION_PIP_TOGGLE_PLAY,
            701,
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            if (isPlaying) "Пауза" else "Продолжить"
        )
        val fwdAction = makePipAction(ACTION_PIP_FORWARD, 702, android.R.drawable.ic_media_ff, "+10 сек")
        val muteAction = makePipAction(
            ACTION_PIP_MUTE,
            703,
            if (isMuted) android.R.drawable.ic_lock_silent_mode else android.R.drawable.ic_lock_silent_mode_off,
            if (isMuted) "Включить звук" else "Без звука"
        )
        val nextAction = makePipAction(ACTION_PIP_NEXT, 704, android.R.drawable.ic_media_next, "Следующее")

        val maxActions = try { maxNumPictureInPictureActions } catch (_: Throwable) { 3 }
        val actionsList = when {
            maxActions >= 5 && canNext -> listOf(muteAction, rewAction, playAction, fwdAction, nextAction)
            maxActions >= 4 && canNext -> listOf(rewAction, playAction, fwdAction, nextAction)
            maxActions >= 4 -> listOf(muteAction, rewAction, playAction, fwdAction)
            else -> listOf(rewAction, playAction, fwdAction)
        }

        val builder = android.app.PictureInPictureParams.Builder()
            .setAspectRatio(pipAspectRatio)
            .setActions(actionsList)
        val rect = pipSourceRect
        if (!isInPictureInPictureMode && rect != null && rect.width() > 32 && rect.height() > 32) {
            builder.setSourceRectHint(rect)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnter)
            builder.setSeamlessResizeEnabled(true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (pipTitle.isNotBlank()) builder.setTitle(pipTitle.take(60))
            if (pipSubtitle.isNotBlank()) builder.setSubtitle(pipSubtitle.take(48))
            builder.setCloseAction(
                makePipAction(ACTION_PIP_CLOSE, 705, android.R.drawable.ic_menu_close_clear_cancel, "Закрыть")
            )
        }
        return builder.build()
    }

    fun syncPipState(
        canAutoEnter: Boolean,
        isPlaying: Boolean,
        sourceRect: android.graphics.Rect? = pipSourceRect,
        isMuted: Boolean = isPipMutedNow,
        canNext: Boolean = pipCanGoNext,
        title: String = pipTitle,
        subtitle: String = pipSubtitle
    ) {
        isVideoPlayingForPip = canAutoEnter
        isPipPlayingNow = isPlaying
        isPipMutedNow = isMuted
        pipCanGoNext = canNext
        if (title.isNotBlank()) pipTitle = title
        if (subtitle.isNotBlank()) pipSubtitle = subtitle
        if (!isInPictureInPictureMode && sourceRect != null && sourceRect.width() > 32 && sourceRect.height() > 32) {
            pipSourceRect = sourceRect
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effectiveAuto = canAutoEnter && AppSettings.pipEnabled.value
            val qRect = if (!isInPictureInPictureMode && pipSourceRect != null) {
                val r = pipSourceRect!!
                "${r.left / 8},${r.top / 8},${r.right / 8},${r.bottom / 8}"
            } else "pip"
            val key = "$effectiveAuto|$isPlaying|$isMuted|$canNext|${pipAspectRatio.numerator}:${pipAspectRatio.denominator}|$pipTitle|$pipSubtitle|$qRect"
            if (key == lastPipParamsKey) return
            lastPipParamsKey = key
            try {
                setPictureInPictureParams(buildPipParams(isPlaying, isMuted, canNext, effectiveAuto))
            } catch (_: Throwable) {
            }
        }
    }

    fun updatePipActions(isPlaying: Boolean) {
        syncPipState(isVideoPlayingForPip, isPlaying, pipSourceRect, isPipMutedNow, pipCanGoNext, pipTitle, pipSubtitle)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (SystemClock.elapsedRealtime() < suppressPipUntilMs) {
            isEnteringPipFlow.value = false
            return
        }
        val pm = getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
        val isScreenOn = pm?.isInteractive != false
        if (isScreenOn &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            AppSettings.pipEnabled.value &&
            isVideoPlayingForPip &&
            !isInPictureInPictureMode
        ) {
            isEnteringPipFlow.value = true
            window?.decorView?.postDelayed({
                if (!isInPictureInPictureMode) {
                    isEnteringPipFlow.value = false
                }
            }, 1_200L)
            try {
                enterPictureInPictureMode(buildPipParams(isPipPlayingNow || isVideoPlayingForPip, isPipMutedNow, pipCanGoNext, true))
            } catch (_: Throwable) {
                isEnteringPipFlow.value = false
            }
        }
    }

    override fun onPictureInPictureRequested(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            AppSettings.pipEnabled.value &&
            isVideoPlayingForPip &&
            !isInPictureInPictureMode
        ) {
            isEnteringPipFlow.value = true
            try {
                enterPictureInPictureMode(buildPipParams(isPipPlayingNow || isVideoPlayingForPip, isPipMutedNow, pipCanGoNext, true))
                return true
            } catch (_: Throwable) {
                isEnteringPipFlow.value = false
            }
        }
        return super.onPictureInPictureRequested()
    }

    override fun onResume() {
        super.onResume()
        if (!isInPictureInPictureMode) {
            isEnteringPipFlow.value = false
            if (!isPlayerFullscreenNow) {
                requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            DisplayRefreshManager.applyToActivity(this, AppSettings.targetFps.value)
        }
        NothingDpiProxy.onAppResumed()
        AppUpdater.onAppResumed(this)
        com.nothingtube.app.data.UsageStatsManager.onAppForeground()
        com.nothingtube.app.data.SocialFriendsManager.onAppForeground()
        com.nothingtube.app.data.AutoDownloadChannelsManager.syncIfDueAsync(applicationContext)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !isInPictureInPictureMode) {
            DisplayRefreshManager.applyToActivity(this, AppSettings.targetFps.value)
        }
    }

    override fun onPause() {
        com.nothingtube.app.ui.components.FeedPreviewPlayerManager.stop()
        com.nothingtube.app.data.UsageStatsManager.onAppBackground()
        com.nothingtube.app.data.SocialFriendsManager.onAppBackground()
        super.onPause()
    }

    private fun shouldKeepAudioOnStop(): Boolean {
        val pm = getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
        val km = getSystemService(android.content.Context.KEYGUARD_SERVICE) as? KeyguardManager
        val screenOffOrLocked = (pm?.isInteractive == false) || (km?.isKeyguardLocked == true)
        return if (screenOffOrLocked) AppSettings.screenOffPlaybackEnabled.value else AppSettings.backgroundPlaybackEnabled.value
    }

    override fun onStop() {
        super.onStop()
        if (isInPipModeFlow.value || isEnteringPipFlow.value) {
            isInPipModeFlow.value = false
            isEnteringPipFlow.value = false
            if (!shouldKeepAudioOnStop()) {
                onPipDismissedCallback?.invoke()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        val wasInPip = isInPipModeFlow.value
        isInPipModeFlow.value = isInPictureInPictureMode
        isEnteringPipFlow.value = false
        if (!isInPictureInPictureMode) {
            if (wasInPip && !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                if (!shouldKeepAudioOnStop()) {
                    onPipDismissedCallback?.invoke()
                }
            } else {
                if (!isPlayerFullscreenNow) {
                    requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
                window?.decorView?.postDelayed({
                    if (!isInPictureInPictureMode) {
                        DisplayRefreshManager.applyToActivity(this, AppSettings.targetFps.value)
                    }
                }, 350L)
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        IncomingLinkHandler.handleIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pendingCrashLog = com.nothingtube.app.data.CrashBugTracker.init(applicationContext)
        if (!pendingCrashLog.isNullOrBlank()) {
            android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Отчёт о вылете NothingTube")
                .setMessage(pendingCrashLog.take(3500))
                .setPositiveButton("Копировать") { _, _ ->
                    val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("NothingTube Crash", pendingCrashLog))
                }
                .setNegativeButton("Закрыть", null)
                .show()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        ContextCompat.registerReceiver(
            this,
            pipActionReceiver,
            android.content.IntentFilter().apply {
                addAction(ACTION_PIP_TOGGLE_PLAY)
                addAction(ACTION_PIP_REWIND)
                addAction(ACTION_PIP_FORWARD)
                addAction(ACTION_PIP_MUTE)
                addAction(ACTION_PIP_NEXT)
                addAction(ACTION_PIP_CLOSE)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (!isPlayerFullscreenNow) {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        AppSettings.init(applicationContext)
        AppSessionCache.init(applicationContext)
        VideoDownloadManager.init(applicationContext)
        NothingHaptics.init(applicationContext)
        DisplayRefreshManager.applyToActivity(this, AppSettings.targetFps.value)
        NothingDpiProxy.init(applicationContext)
        com.nothingtube.app.data.DpiAutoReconnect.init(applicationContext)
        NothingDpiProxy.setAutoVpn(AppSettings.dpiAutoVpn.value)
        NothingDpiProxy.applyMode(AppSettings.dpiBypassMode.value)
        NothingImageLoader.init(applicationContext)
        WatchHistoryManager.init(applicationContext)
        UserLibraryManager.init(applicationContext)
        YouTubeAuthManager.init(applicationContext)
        YouTubeRepository.initStreamCache(applicationContext)
        IncomingLinkHandler.handleIntent(intent)
        com.nothingtube.app.data.UsageStatsManager.init(applicationContext)
        com.nothingtube.app.data.DevModeManager.init(applicationContext)
        com.nothingtube.app.data.WatchPartyManager.init(applicationContext)
        com.nothingtube.app.data.AutoDownloadChannelsManager.init(applicationContext)
        com.nothingtube.app.data.ContentFilterManager.init(applicationContext)
        com.nothingtube.app.data.MenuCustomizationManager.init(applicationContext)
        com.nothingtube.app.data.UiStyleManager.init(applicationContext)
        window?.decorView?.post {
            com.nothingtube.app.data.SocialFriendsManager.init(applicationContext)
            VideoDownloadManager.refreshSavedFiles(applicationContext)
            VideoDownloadManager.cleanupStaleTemps(applicationContext)
            AppUpdater.cleanupOldApks(applicationContext)
            com.nothingtube.app.data.NetworkClient.prewarmConnectionsAsync()
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            NothingTubeTheme {
                NothingTubeApp()
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            try {
                coil.Coil.imageLoader(applicationContext).memoryCache?.clear()
            } catch (_: Throwable) {
            }
            if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
                com.nothingtube.app.ui.components.FeedPreviewPlayerManager.stop()
            }
        }
    }

    override fun onDestroy() {
        com.nothingtube.app.ui.components.FeedPreviewPlayerManager.release()
        try {
            unregisterReceiver(pipActionReceiver)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }
}

@Composable
private fun NothingTubeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.1.1"
        } catch (_: Throwable) {
            "2.1.1"
        }
    }
    val appVersionKey = remember {
        try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
            "${pi.versionName}_$code"
        } catch (_: Throwable) {
            "2.1.1_111"
        }
    }
    val autoSkipAds = AppSettings.autoSkipAds.value
    val subtitleSizeSp = AppSettings.subtitleSizeSp.value
    val subtitleAlign = AppSettings.subtitleAlign.value
    val themeMode = AppSettings.themeMode.value
    val miniPlayerEnabled by AppSettings.miniPlayerEnabled.collectAsState()
    val pipEnabled = AppSettings.pipEnabled.value
    val swipeGesturesEnabled = AppSettings.swipeGesturesEnabled.value
    val brightnessOnLeft = AppSettings.brightnessOnLeft.value
    val brightnessZonePercent = AppSettings.brightnessZonePercent.value
    val volumeZonePercent = AppSettings.volumeZonePercent.value
    val gestureHudScale = AppSettings.gestureHudScale.value
    val aiEnhanceMode = AppSettings.aiEnhanceMode.value
    val wifiQualityHeight = AppSettings.wifiQualityHeight.value
    val mobileQualityHeight = AppSettings.mobileQualityHeight.value
    val sbEnabled = AppSettings.sbEnabled.value
    val sbCategories = AppSettings.sbCategories.value
    val showQuickNotifs by AppSettings.showQuickNotifs.collectAsState()
    val showQuickQuality = AppSettings.showQuickQuality.value
    val showCategoriesRow by AppSettings.showCategoriesRow.collectAsState()
    val categoriesAboveQuickBar = AppSettings.categoriesAboveQuickBar.value
    val navTabOrder by AppSettings.navTabOrder.collectAsState()
    val hiddenNavTabs by AppSettings.hiddenNavTabs.collectAsState()
    val navBarPosition by AppSettings.navBarPosition.collectAsState()
    val navBarStyle by AppSettings.navBarStyle.collectAsState()
    val miniPlayerCorner by AppSettings.miniPlayerCorner.collectAsState()
    val dpiBypassMode = AppSettings.dpiBypassMode.value
    val dpiAutoVpn = AppSettings.dpiAutoVpn.value
    val vpnActive = NothingDpiProxy.isVpnActive.value
    val startupAnimationEnabled by AppSettings.startupAnimationEnabled.collectAsState()
    val tabTransitionsEnabled by AppSettings.tabTransitionsEnabled.collectAsState()
    val hapticProfile = AppSettings.hapticProfile.value
    val antiClickbaitEnabled = AppSettings.antiClickbaitEnabled.value
    val antiClickbaitTitles = AppSettings.antiClickbaitTitles.value
    val antiClickbaitThumbs = AppSettings.antiClickbaitThumbs.value
    val antiClickbaitApi = AppSettings.antiClickbaitDeArrowApi.value
    val nightAudioEnabled = AppSettings.nightAudioEnabled.value
    val showWhatsNewDialog = false
    val topGlowEnabled by AppSettings.topGlowEnabled.collectAsState()
    val uiPreset by com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState()
    val customFeedStyle by com.nothingtube.app.data.UiStyleManager.customFeedStyle.collectAsState()
    val customNavStyle by com.nothingtube.app.data.UiStyleManager.customNavStyle.collectAsState()
    val customDotGrid by com.nothingtube.app.data.UiStyleManager.customDotGrid.collectAsState()
    val customTopGlow by com.nothingtube.app.data.UiStyleManager.customTopGlow.collectAsState()
    val effectiveFeedIsYt = com.nothingtube.app.data.UiStyleManager.effectiveFeedStyle(uiPreset, customFeedStyle) == "youtube"
    val effectiveNavStyle = com.nothingtube.app.data.UiStyleManager.effectiveNavStyle(uiPreset, customNavStyle, navBarStyle)
    val effectiveDotGrid = com.nothingtube.app.data.UiStyleManager.effectiveDotGrid(uiPreset, customDotGrid)
    val effectiveTopGlow = com.nothingtube.app.data.UiStyleManager.effectiveTopGlow(uiPreset, customTopGlow, topGlowEnabled)
    val wallpaperPath by AppSettings.wallpaperPath.collectAsState()
    val wallpaperDim by AppSettings.wallpaperDim.collectAsState()
    val liteModeEnabled by AppSettings.liteModeEnabled.collectAsState()
    val miniPlayerStyle by AppSettings.miniPlayerStyle.collectAsState()
    val hasCompletedOnboarding by AppSettings.hasCompletedOnboarding.collectAsState()
    val newYearModeEnabled by AppSettings.newYearModeEnabled.collectAsState()
    val snowIntensity by AppSettings.snowIntensity.collectAsState()
    val snowSpeed by AppSettings.snowSpeed.collectAsState()
    val snowOverContent by AppSettings.snowOverContent.collectAsState()
    var showLaunchSplash by remember { mutableStateOf(!AppSessionCache.hasShownSplash && startupAnimationEnabled && !liteModeEnabled) }
    var splashContentRevealed by remember { mutableStateOf(!showLaunchSplash) }
    var showUiCustomizerDialog by remember { mutableStateOf(false) }
    var showSponsorBlockDialog by remember { mutableStateOf(false) }
    var showDpiDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showPlayerOverlayDialog by remember { mutableStateOf(false) }
    var showDevModeDialog by remember { mutableStateOf(false) }
    var showWatchPartyDialog by remember { mutableStateOf(false) }
    val watchPartyState by com.nothingtube.app.data.WatchPartyManager.state.collectAsState()
    val incomingInvites by com.nothingtube.app.data.SocialFriendsManager.incomingInvites.collectAsState()
    val incomingFriendReqs by com.nothingtube.app.data.SocialFriendsManager.incomingRequests.collectAsState()
    val unreadDmFriends by com.nothingtube.app.data.SocialFriendsManager.unreadDmFriendsCount.collectAsState()
    val chatsBadgeCount = unreadDmFriends + incomingInvites.size + incomingFriendReqs.size
    var devTapCount by remember { mutableStateOf(0) }
    var devLastTapMs by remember { mutableStateOf(0L) }
    val devOverlayEnabled by com.nothingtube.app.data.DevModeManager.devOverlayEnabled.collectAsState()
    val isDevUnlocked by com.nothingtube.app.data.DevModeManager.isUnlocked.collectAsState()
    val feedLivePreviewEnabled by AppSettings.feedLivePreviewEnabled.collectAsState()
    val feedPreviewWifiOnly by AppSettings.feedPreviewWifiOnly.collectAsState()
    val breakReminderMin by AppSettings.breakReminderMinutes.collectAsState()
    val bedtimeEnabled by AppSettings.bedtimeReminderEnabled.collectAsState()
    val bedtimeHour by AppSettings.bedtimeHour.collectAsState()
    val shortsLimitMin by AppSettings.shortsDailyLimitMinutes.collectAsState()
    var wellnessAlertTitle by remember { mutableStateOf<String?>(null) }
    var wellnessAlertBody by remember { mutableStateOf<String?>(null) }
    var activePreviewUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(breakReminderMin) {
        if (breakReminderMin <= 0) return@LaunchedEffect
        while (true) {
            delay(breakReminderMin * 60_000L)
            wellnessAlertTitle = "Пора сделать перерыв"
            wellnessAlertBody = "Вы смотрите видео уже $breakReminderMin мин. Отдохните пару минут."
        }
    }
    LaunchedEffect(bedtimeEnabled, bedtimeHour) {
        if (!bedtimeEnabled) return@LaunchedEffect
        var shownToday = -1
        while (true) {
            val cal = java.util.Calendar.getInstance()
            val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val day = cal.get(java.util.Calendar.DAY_OF_YEAR)
            if (h == bedtimeHour && shownToday != day) {
                shownToday = day
                wellnessAlertTitle = "Пора спать"
                wellnessAlertBody = "Уже $bedtimeHour:00 — напоминание о времени сна из Тайм-менеджмента."
            }
            delay(60_000L)
        }
    }
    val antiSpoilerEnabled by com.nothingtube.app.data.ContentFilterManager.enabled.collectAsState()
    val antiSpoilerWords by com.nothingtube.app.data.ContentFilterManager.blockedWords.collectAsState()
    val antiSpoilerChannels by com.nothingtube.app.data.ContentFilterManager.blockedChannels.collectAsState()
    val turboScrollEnabled by com.nothingtube.app.data.DevModeManager.turboScrollEnabled.collectAsState()
    val updaterState by AppUpdater.state.collectAsState()
    LaunchedEffect(Unit) {
        delay(2_200L)
        AppUpdater.checkForUpdates(context, manual = false)
    }
    val miniPlayerAlignment = when (miniPlayerCorner) {
        "bottom_start" -> Alignment.BottomStart
        "top_end" -> Alignment.TopEnd
        "top_start" -> Alignment.TopStart
        else -> Alignment.BottomEnd
    }
    var showGestureZonesDialog by remember { mutableStateOf(false) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var notificationsList by remember { mutableStateOf(AppSessionCache.notificationsList) }
    var notificationsLoading by remember { mutableStateOf(false) }
    var notifRefreshNonce by remember { mutableStateOf(0) }
    val unreadNotifCount = remember(notificationsList) { notificationsList.count { it.isUnread } }
    val targetFps by AppSettings.targetFps.collectAsState()
    LaunchedEffect(targetFps) {
        (context as? android.app.Activity)?.let {
            DisplayRefreshManager.applyToActivity(it, targetFps)
        }
    }
    val isInPipModeRaw by MainActivity.isInPipModeFlow.collectAsState()
    val isEnteringPip by MainActivity.isEnteringPipFlow.collectAsState()
    val isInPipMode = isInPipModeRaw || isEnteringPip
    val watchHistory by WatchHistoryManager.history.collectAsState()
    val subscriptions by WatchHistoryManager.subscriptions.collectAsState()
    val progressMap = remember(watchHistory) { WatchHistoryManager.buildProgressMap(watchHistory) }
    val videoReactions by WatchHistoryManager.videoReactions.collectAsState()
    val likedVideosCount = remember(videoReactions) { videoReactions.values.count { it == 1 } }
    val tabs = remember {
        listOf(
            NothingNavTab("feed", "ЛЕНТА", Icons.Rounded.Home),
            NothingNavTab("shorts", "SHORTS", Icons.Rounded.PlayArrow),
            NothingNavTab("downloads", "ФАЙЛЫ", Icons.Rounded.Download),
            NothingNavTab("profile", "ПРОФИЛЬ", Icons.Rounded.Person),
            NothingNavTab("system", "СИСТЕМА", Icons.Rounded.Tune)
        )
    }
    val categories = remember { listOf("РЕКОМЕНДАЦИИ", "ТЕХНО", "МУЗЫКА", "ИГРЫ", "ДИЗАЙН") }

    var selectedTab by remember { mutableStateOf(AppSessionCache.selectedTab) }
    var lastNonSystemTab by remember { mutableStateOf(if (AppSessionCache.selectedTab == "system") "feed" else AppSessionCache.selectedTab) }
    var selectedCategory by remember { mutableStateOf(AppSessionCache.selectedCategory) }
    LaunchedEffect(selectedTab, selectedCategory) {
        if (selectedTab != "system") lastNonSystemTab = selectedTab
        AppSessionCache.saveNavState(context, selectedTab, selectedCategory)
        com.nothingtube.app.data.CrashBugTracker.breadcrumb("Вкладка: $selectedTab / $selectedCategory")
    }
    LaunchedEffect(selectedTab, shortsLimitMin) {
        if (selectedTab == "shorts" && shortsLimitMin > 0) {
            delay(shortsLimitMin * 60_000L)
            if (selectedTab == "shorts") {
                wellnessAlertTitle = "Лимит Shorts исчерпан"
                wellnessAlertBody = "Вы достигли дневного ограничения Shorts ($shortsLimitMin мин)."
                selectedTab = "feed"
            }
        }
    }
    val restoredSession = remember { AppSessionCache.consumeRestoredActiveVideo() }
    var activeVideo by remember { mutableStateOf<VideoCardItem?>(restoredSession?.video) }
    var isPlayerMinimized by remember { mutableStateOf(restoredSession?.minimized ?: false) }
    var activeVideoStartSec by remember { mutableStateOf(restoredSession?.positionSec ?: 0f) }
    var prevActiveUrl by remember { mutableStateOf(restoredSession?.video?.url) }
    var lastVideoOpenElapsedMs by remember { mutableStateOf(0L) }
    var playerExpandNonce by remember { mutableStateOf(0) }
    LaunchedEffect(activeVideo?.url, isPlayerMinimized) {
        val cur = activeVideo
        if (cur == null) {
            prevActiveUrl = null
            ActiveVideoWebHolder.releaseAll()
            AppSessionCache.saveActiveVideo(context, null, 0f, false)
        } else {
            if (prevActiveUrl != cur.url) {
                prevActiveUrl = cur.url
                isPlayerMinimized = false
            }
            val pos = WatchHistoryManager.getSavedPositionSec(cur.url).coerceAtLeast(activeVideoStartSec)
            AppSessionCache.saveActiveVideo(context, cur, pos, isPlayerMinimized)
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { ActiveVideoWebHolder.releaseAll() }
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab == "shorts" && isPlayerMinimized) {
            activeVideo = null
            isPlayerMinimized = false
        }
    }
    var videoBackStack by remember { mutableStateOf<List<Pair<VideoCardItem, Float>>>(emptyList()) }
    var videoForwardStack by remember { mutableStateOf<List<Pair<VideoCardItem, Float>>>(emptyList()) }
    val openVideoFull: (VideoCardItem, Float, Boolean) -> Unit = { video, startSec, clearStack ->
        lastVideoOpenElapsedMs = SystemClock.elapsedRealtime()
        MainActivity.isInPipModeFlow.value = false
        MainActivity.isEnteringPipFlow.value = false
        activeVideoStartSec = startSec
        if (clearStack) {
            videoBackStack = emptyList()
            videoForwardStack = emptyList()
        }
        activeVideo = video
        isPlayerMinimized = false
        playerExpandNonce++
    }
    val incomingYouTubeLink by IncomingLinkHandler.pendingLink.collectAsState()
    val askBeforeOpeningLinks by AppSettings.askBeforeOpeningLinks.collectAsState()
    var pendingLinkChoice by remember { mutableStateOf(IncomingLinkHandler.pendingLink.value) }
    var activeChannelUrl by remember { mutableStateOf<String?>(null) }
    var activeChannelName by remember { mutableStateOf<String?>(null) }
    var activeChannelAvatar by remember { mutableStateOf<String?>(null) }
    var activeChannelSourceVideo by remember { mutableStateOf<String?>(null) }
    var activeShortsItems by remember { mutableStateOf(emptyList<VideoCardItem>()) }
    var activeShortsIndex by remember { mutableStateOf(0) }
    var globalShortsItems by remember { mutableStateOf(AppSessionCache.globalShortsItems) }
    var globalShortsNextPage by remember { mutableStateOf<Page?>(AppSessionCache.globalShortsNextPage) }
    var globalShortsQuery by remember { mutableStateOf(AppSessionCache.globalShortsQuery) }
    var globalShortsLoading by remember { mutableStateOf(false) }
    var globalShortsLoadingMore by remember { mutableStateOf(false) }
    var globalShortsError by remember { mutableStateOf<String?>(null) }
    var globalShortsSeed by remember { mutableStateOf(0) }
    var globalShortsGoogleCont by remember { mutableStateOf<String?>(AppSessionCache.globalShortsGoogleCont) }
    var activeShortsStep by remember { mutableStateOf(1) }
    var activeShortsLoadingMore by remember { mutableStateOf(false) }
    var extraFeedItems by remember { mutableStateOf(AppSessionCache.extraFeedItems) }
    var extraFeedLoading by remember { mutableStateOf(false) }
    var extraFeedStep by remember { mutableStateOf(AppSessionCache.extraFeedStep) }
    var extraFeedGoogleCont by remember { mutableStateOf<String?>(AppSessionCache.extraFeedGoogleCont) }
    var isLoggedIn by remember { mutableStateOf(YouTubeAuthManager.isLoggedIn()) }
    val activeAccountId by YouTubeAuthManager.activeAccountId.collectAsState()
    var showLoginScreen by remember { mutableStateOf(false) }
    var isAddingExtraAccount by remember { mutableStateOf(false) }

    var isSearchOpen by remember { mutableStateOf(false) }
    var searchInput by remember { mutableStateOf("") }
    var activeSearchQuery by remember { mutableStateOf("") }
    val savedSearchHistory by WatchHistoryManager.searchHistory.collectAsState()
    var searchSuggestions by remember { mutableStateOf(emptyList<String>()) }
    var showSearchSuggestions by remember { mutableStateOf(true) }
    var searchItems by remember { mutableStateOf(emptyList<VideoCardItem>()) }
    var searchNextPage by remember { mutableStateOf<Page?>(null) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchLoadingMore by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var searchFilter by remember { mutableStateOf(com.nothingtube.app.data.SearchFilterState()) }
    val searchFocusRequester = remember { FocusRequester() }

    var feedItems by remember { mutableStateOf<List<VideoCardItem>>(AppSessionCache.feedItems) }
    var feedNextPage by remember { mutableStateOf<Page?>(AppSessionCache.feedNextPage) }
    var feedContinuation by remember { mutableStateOf<String?>(AppSessionCache.feedContinuation) }
    var feedQuery by remember { mutableStateOf(AppSessionCache.feedQuery) }
    var feedLoading by remember { mutableStateOf(AppSessionCache.feedItems.isEmpty()) }
    var feedLoadingMore by remember { mutableStateOf(false) }
    var feedError by remember { mutableStateOf<String?>(null) }
    var feedRefreshNonce by remember { mutableStateOf(0) }
    val dpiReconnectState by com.nothingtube.app.data.DpiAutoReconnect.state.collectAsState()
    LaunchedEffect(dpiReconnectState.reconnectedNonce) {
        if (dpiReconnectState.reconnectedNonce > 0 && (feedError != null || feedItems.isEmpty())) {
            feedRefreshNonce++
        }
    }

    val downloadTasks by VideoDownloadManager.tasks.collectAsState()
    val resumableDownloads by VideoDownloadManager.resumableDownloads.collectAsState()
    val savedFiles by VideoDownloadManager.savedFiles.collectAsState()
    val offlineProgressMap by VideoDownloadManager.offlineProgress.collectAsState()
    val queuedDownloadsCount by VideoDownloadManager.queuedCount.collectAsState()
    val waitingForWifiDl by VideoDownloadManager.waitingForWifi.collectAsState()
    val downloadWifiOnly by AppSettings.downloadWifiOnly.collectAsState()
    var downloadsFilter by remember { mutableStateOf("all") }
    var galleryToast by remember { mutableStateOf<String?>(null) }
    var diagResults by remember { mutableStateOf<List<String>>(emptyList()) }
    var diagRunning by remember { mutableStateOf(false) }
    var logLines by remember { mutableStateOf<List<String>>(emptyList()) }

    val feedListState = rememberLazyListState(
        initialFirstVisibleItemIndex = AppSessionCache.feedScrollIndex,
        initialFirstVisibleItemScrollOffset = AppSessionCache.feedScrollOffset
    )
    androidx.compose.runtime.DisposableEffect(feedListState) {
        onDispose {
            AppSessionCache.feedScrollIndex = feedListState.firstVisibleItemIndex
            AppSessionCache.feedScrollOffset = feedListState.firstVisibleItemScrollOffset
        }
    }
    LaunchedEffect(feedListState.firstVisibleItemIndex, feedItems.size, extraFeedItems.size, liteModeEnabled) {
        if (liteModeEnabled) return@LaunchedEffect
        val firstIdx = feedListState.firstVisibleItemIndex.coerceAtLeast(0)
        val pool = if (extraFeedItems.isEmpty()) feedItems else feedItems + extraFeedItems
        if (pool.isNotEmpty()) {
            val from = (firstIdx + 1).coerceAtMost(pool.size)
            val to = (firstIdx + 8).coerceAtMost(pool.size)
            if (from < to) {
                val urls = pool.subList(from, to).mapNotNull { it.thumbnailUrl }
                if (urls.isNotEmpty()) {
                    NothingImageLoader.prefetchThumbnails(context, urls)
                }
            }
        }
    }
    LaunchedEffect(feedListState.firstVisibleItemIndex, feedItems.size, extraFeedItems.size, liteModeEnabled, activeVideo == null) {
        if (liteModeEnabled || activeVideo != null) return@LaunchedEffect
        val pool = if (extraFeedItems.isEmpty()) feedItems else feedItems + extraFeedItems
        if (pool.isEmpty()) return@LaunchedEffect
        delay(220L)
        val idx = feedListState.firstVisibleItemIndex.coerceIn(0, (pool.size - 1).coerceAtLeast(0))
        pool.getOrNull(idx)?.url?.let { YouTubeRepository.prefetchStreamAsync(it) }
        pool.getOrNull(idx + 1)?.url?.let { YouTubeRepository.prefetchStreamAsync(it) }
        pool.getOrNull(idx + 2)?.url?.let { YouTubeRepository.prefetchStreamAsync(it) }
    }
    LaunchedEffect(searchItems, isSearchOpen, liteModeEnabled) {
        if (!isSearchOpen || liteModeEnabled || searchItems.isEmpty()) return@LaunchedEffect
        delay(280L)
        searchItems.take(2).forEach { YouTubeRepository.prefetchStreamAsync(it.url) }
    }
    LaunchedEffect(
        feedListState.isScrollInProgress,
        feedListState.firstVisibleItemIndex,
        selectedTab,
        isSearchOpen,
        activeVideo != null,
        feedLivePreviewEnabled,
        liteModeEnabled,
        turboScrollEnabled,
        feedItems.size,
        extraFeedItems.size
    ) {
        if (selectedTab != "feed" || isSearchOpen || activeVideo != null || !feedLivePreviewEnabled || (feedPreviewWifiOnly && !AppSettings.isWifiConnected(context)) || liteModeEnabled || turboScrollEnabled || feedListState.isScrollInProgress) {
            activePreviewUrl = null
            com.nothingtube.app.ui.components.FeedPreviewPlayerManager.stop()
            return@LaunchedEffect
        }
        delay(650L)
        val info = feedListState.layoutInfo
        val centerY = (info.viewportStartOffset + info.viewportEndOffset) / 2
        val bestItem = info.visibleItemsInfo.minByOrNull { kotlin.math.abs((it.offset + it.size / 2) - centerY) }
        val keyStr = bestItem?.key as? String
        val pool = if (extraFeedItems.isEmpty()) feedItems else feedItems + extraFeedItems
        val matched = pool.firstOrNull { !it.isLive && !it.isShort && (it.id == keyStr || "inf_${it.id}" == keyStr) }
        activePreviewUrl = matched?.url
    }
    val searchListState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen && activeSearchQuery.isBlank()) {
            try { searchFocusRequester.requestFocus() } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(isSearchOpen, searchInput, showSearchSuggestions) {
        if (!isSearchOpen || !showSearchSuggestions) {
            searchSuggestions = emptyList()
            return@LaunchedEffect
        }
        val q = searchInput.trim()
        if (q.isEmpty()) {
            searchSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(200L)
        searchSuggestions = SearchSuggestionsApi.fetchSuggestions(q)
    }

    BackHandler(enabled = isSearchOpen && (activeVideo == null || isPlayerMinimized) && activeChannelName == null && activeShortsItems.isEmpty() && !showLoginScreen) {
        isSearchOpen = false
        keyboardController?.hide()
    }

    BackHandler(enabled = !isSearchOpen && selectedTab != "feed" && (activeVideo == null || isPlayerMinimized) && activeChannelName == null && activeShortsItems.isEmpty() && !showLoginScreen) {
        selectedTab = if (selectedTab == "system") lastNonSystemTab else "feed"
    }

    BackHandler(enabled = !isSearchOpen && selectedTab == "feed" && (activeVideo == null || isPlayerMinimized) && activeChannelName == null && activeShortsItems.isEmpty() && !showLoginScreen && !showNotificationsScreen && !showGestureZonesDialog && !showSponsorBlockDialog && !showUiCustomizerDialog && !showDpiDialog && !showBackupDialog && !showPlayerOverlayDialog) {
        AppSessionCache.feedScrollIndex = feedListState.firstVisibleItemIndex
        AppSessionCache.feedScrollOffset = feedListState.firstVisibleItemScrollOffset
        (context as? android.app.Activity)?.moveTaskToBack(true)
    }

    LaunchedEffect(selectedCategory, feedRefreshNonce, isLoggedIn) {
        if (feedRefreshNonce == 0 &&
            AppSessionCache.cachedCategory == selectedCategory &&
            AppSessionCache.cachedLoggedIn == isLoggedIn &&
            AppSessionCache.feedItems.isNotEmpty()
        ) {
            feedItems = AppSessionCache.feedItems
            feedNextPage = AppSessionCache.feedNextPage
            feedContinuation = AppSessionCache.feedContinuation
            feedQuery = AppSessionCache.feedQuery
            feedLoading = false
            feedError = null
            return@LaunchedEffect
        }
        feedLoading = true
        feedError = null
        feedNextPage = null
        feedContinuation = null
        try {
            when {
                selectedCategory == "РЕКОМЕНДАЦИИ" && isLoggedIn -> {
                    val page = YouTubeAccountApi.fetchHomeFeed()
                    feedItems = page.items
                    feedContinuation = page.continuation
                    if (page.items.isEmpty()) {
                        feedError = "Не удалось получить личные рекомендации. Попробуйте обновить."
                    }
                }
                selectedCategory == "ИСТОРИЯ" && isLoggedIn -> {
                    val page = YouTubeAccountApi.fetchHistoryFeed()
                    feedItems = page.items
                    feedContinuation = page.continuation
                    if (page.items.isEmpty()) {
                        feedError = "История просмотров пуста или отключена в аккаунте Google."
                    }
                }
                selectedCategory == "ИСТОРИЯ" && !isLoggedIn -> {
                    feedItems = emptyList()
                }
                else -> {
                    val query = YouTubeRepository.queryForCategory(selectedCategory)
                    feedQuery = query
                    val page = YouTubeRepository.loadFeed(query)
                    feedItems = page.items
                    feedNextPage = page.nextPage
                    if (page.items.isEmpty()) {
                        feedError = "YouTube вернул пустой список. Проверьте VPN."
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            feedItems = emptyList()
            feedError = "${t.javaClass.simpleName}: ${t.message ?: "Нет ответа от YouTube"}"
        } finally {
            feedLoading = false
            if (feedItems.isNotEmpty()) {
                AppSessionCache.cachedCategory = selectedCategory
                AppSessionCache.cachedLoggedIn = isLoggedIn
                AppSessionCache.feedItems = feedItems
                AppSessionCache.feedNextPage = feedNextPage
                AppSessionCache.feedContinuation = feedContinuation
                AppSessionCache.feedQuery = feedQuery
            }
            logLines = NetworkClient.getLogs()
        }
    }

    val shouldPrefetchFeed by remember {
        derivedStateOf {
            val lastVisible = feedListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = feedListState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 5
        }
    }

    LaunchedEffect(shouldPrefetchFeed, feedNextPage, feedContinuation, feedLoading, feedLoadingMore) {
        if (!shouldPrefetchFeed || feedLoading || feedLoadingMore) return@LaunchedEffect
        val cont = feedContinuation
        val next = feedNextPage
        if (!cont.isNullOrBlank() && isLoggedIn && (selectedCategory == "РЕКОМЕНДАЦИИ" || selectedCategory == "ИСТОРИЯ")) {
            feedLoadingMore = true
            try {
                val more = if (selectedCategory == "ИСТОРИЯ") {
                    YouTubeAccountApi.fetchHistoryFeed(cont)
                } else {
                    YouTubeAccountApi.fetchHomeFeed(cont)
                }
                val existing = feedItems.map { it.id }.toHashSet()
                feedItems = feedItems + more.items.filter { existing.add(it.id) }
                feedContinuation = more.continuation
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                feedContinuation = null
            } finally {
                feedLoadingMore = false
                logLines = NetworkClient.getLogs()
            }
        } else if (next != null) {
            feedLoadingMore = true
            try {
                val more = YouTubeRepository.loadMore(feedQuery, next)
                val existing = feedItems.map { it.id }.toHashSet()
                feedItems = feedItems + more.items.filter { existing.add(it.id) }
                feedNextPage = more.nextPage
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                feedNextPage = null
            } finally {
                feedLoadingMore = false
                logLines = NetworkClient.getLogs()
            }
        }
    }

    fun runSearch(q: String) {
        val trimmed = q.trim()
        if (trimmed.isEmpty()) return
        keyboardController?.hide()
        searchInput = trimmed
        activeSearchQuery = trimmed
        showSearchSuggestions = false
        WatchHistoryManager.addSearchQuery(trimmed)
        scope.launch {
            searchLoading = true
            searchError = null
            searchNextPage = null
            try {
                val page = YouTubeRepository.loadFeed(trimmed)
                if (page.items.isEmpty()) {
                    searchItems = emptyList()
                    searchError = "Ничего не найдено по запросу «$trimmed»"
                } else {
                    searchItems = page.items
                    searchNextPage = page.nextPage
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                searchItems = emptyList()
                searchError = "${t.javaClass.simpleName}: ${t.message ?: "Ошибка поиска"}"
            } finally {
                searchLoading = false
                logLines = NetworkClient.getLogs()
            }
        }
    }

    val shouldPrefetchSearch by remember {
        derivedStateOf {
            val lastVisible = searchListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = searchListState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 5
        }
    }

    LaunchedEffect(shouldPrefetchSearch, searchNextPage, searchLoading, searchLoadingMore) {
        val next = searchNextPage
        if (shouldPrefetchSearch && next != null && !searchLoading && !searchLoadingMore && activeSearchQuery.isNotBlank()) {
            searchLoadingMore = true
            try {
                val more = YouTubeRepository.loadMore(activeSearchQuery, next)
                val existing = searchItems.map { it.id }.toHashSet()
                searchItems = searchItems + more.items.filter { existing.add(it.id) }
                searchNextPage = more.nextPage
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                searchNextPage = null
            } finally {
                searchLoadingMore = false
                logLines = NetworkClient.getLogs()
            }
        }
    }

    val openIncomingInNothingTube = {
        val link = pendingLinkChoice
        if (link != null) {
            pendingLinkChoice = null
            activeChannelUrl = null
            activeChannelName = null
            activeChannelAvatar = null
            activeChannelSourceVideo = null
            isSearchOpen = false
            if (link.isShort) {
                activeVideo = null
                activeShortsItems = listOf(link.video)
                activeShortsIndex = 0
            } else {
                activeShortsItems = emptyList()
                activeVideoStartSec = if (link.startSec > 0f) {
                    link.startSec
                } else {
                    WatchHistoryManager.getSavedPositionSec(link.video.url)
                }
                videoBackStack = emptyList()
                videoForwardStack = emptyList()
                activeVideo = link.video
                isPlayerMinimized = false
                if (!link.watchPartyCode.isNullOrBlank()) {
                    com.nothingtube.app.data.WatchPartyManager.joinRoomAsync(link.watchPartyCode)
                }
            }
        }
    }

    LaunchedEffect(incomingYouTubeLink) {
        val link = incomingYouTubeLink ?: return@LaunchedEffect
        IncomingLinkHandler.consume()
        if (!link.watchPartyCode.isNullOrBlank() || !askBeforeOpeningLinks) {
            pendingLinkChoice = link
            openIncomingInNothingTube()
        } else {
            pendingLinkChoice = link
        }
    }

    LaunchedEffect(isLoggedIn, subscriptions.size, notifRefreshNonce) {
        if (notifRefreshNonce == 0 &&
            AppSessionCache.notificationsList.isNotEmpty() &&
            (System.currentTimeMillis() - AppSessionCache.lastNotifFetchMs) < 5 * 60_000L
        ) {
            notificationsList = AppSessionCache.notificationsList
            return@LaunchedEffect
        }
        notificationsLoading = true
        try {
            val loaded = NotificationsApi.fetchNotifications(context, subscriptions)
            notificationsList = loaded
            AppSessionCache.notificationsList = loaded
            AppSessionCache.lastNotifFetchMs = System.currentTimeMillis()
        } catch (_: Throwable) {
        } finally {
            notificationsLoading = false
        }
    }

    LaunchedEffect(isLoggedIn, activeAccountId) {
        if (isLoggedIn) {
            launch {
                val info = YouTubeAccountApi.fetchAccountProfile()
                if (info != null) {
                    YouTubeAuthManager.updateActiveAccountProfile(info.name, info.handle, info.avatarUrl)
                }
            }
            val googleSubs = GoogleSyncApi.fetchGoogleSubscriptions()
            if (googleSubs.isNotEmpty()) {
                WatchHistoryManager.mergeCloudSubscriptions(googleSubs)
            }
        }
    }

    LaunchedEffect(selectedCategory, feedRefreshNonce, isLoggedIn) {
        if (feedRefreshNonce == 0 &&
            AppSessionCache.cachedCategory == selectedCategory &&
            AppSessionCache.cachedLoggedIn == isLoggedIn &&
            AppSessionCache.extraFeedItems.isNotEmpty()
        ) {
            extraFeedItems = AppSessionCache.extraFeedItems
            extraFeedStep = AppSessionCache.extraFeedStep
            extraFeedGoogleCont = AppSessionCache.extraFeedGoogleCont
            return@LaunchedEffect
        }
        extraFeedItems = emptyList()
        extraFeedStep = 0
        extraFeedGoogleCont = null
        extraFeedLoading = false
        AppSessionCache.extraFeedItems = emptyList()
        AppSessionCache.extraFeedStep = 0
        AppSessionCache.extraFeedGoogleCont = null
    }

    LaunchedEffect(selectedTab, globalShortsSeed) {
        if (selectedTab == "system") {
            logLines = NetworkClient.getLogs()
        } else if (selectedTab == "downloads") {
            VideoDownloadManager.refreshSavedFiles(context)
        } else if (selectedTab == "shorts" && globalShortsItems.isEmpty()) {
            if (globalShortsLoading) return@LaunchedEffect
            globalShortsLoading = true
            globalShortsError = null
            try {
                val (items, nextCont) = GoogleSyncApi.fetchInfiniteShorts(
                    seenKeys = emptySet(),
                    step = globalShortsSeed,
                    googleContinuation = null
                )
                if (items.isNotEmpty()) {
                    globalShortsItems = items
                    globalShortsGoogleCont = nextCont
                    globalShortsNextPage = null
                } else {
                    val page = YouTubeRepository.loadShortsFeed(globalShortsSeed)
                    globalShortsItems = page.items
                    globalShortsNextPage = page.nextPage
                    globalShortsQuery = page.query
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                globalShortsError = t.message ?: "Не удалось загрузить Shorts"
            } finally {
                globalShortsLoading = false
            }
        }
    }

    val forceMandatoryLogin = !isLoggedIn && hasCompletedOnboarding
    if (showLoginScreen || forceMandatoryLogin) {
        Box(modifier = Modifier.fillMaxSize().background(NothingColors.Black)) {
            GoogleLoginScreen(
                mandatory = forceMandatoryLogin && !isAddingExtraAccount,
                addAdditionalAccount = isAddingExtraAccount,
                onClose = {
                    showLoginScreen = false
                    isAddingExtraAccount = false
                },
                onSuccess = {
                    isLoggedIn = YouTubeAuthManager.isLoggedIn()
                    showLoginScreen = false
                    isAddingExtraAccount = false
                    AppSessionCache.feedItems = emptyList()
                    feedRefreshNonce++
                    notifRefreshNonce++
                    scope.launch {
                        val info = YouTubeAccountApi.fetchAccountProfile()
                        if (info != null) {
                            YouTubeAuthManager.updateActiveAccountProfile(info.name, info.handle, info.avatarUrl)
                        }
                    }
                }
            )
            if (updaterState.showDialog && updaterState.availableRelease != null) {
                UpdateDialog(onDismiss = { AppUpdater.dismissDialog() })
            }
        }
        return
    }

    // Плеер рендерится напрямую в главном Box без movableContentOf — состояние isPlayerMinimized всегда обновляется мгновенно

    // Плеер теперь рендерится в единой точке главного Box ниже — без пересоздания SurfaceView при сворачивании

    if (activeShortsItems.isNotEmpty()) {
        ShortsPlayerScreen(
            items = activeShortsItems,
            initialIndex = activeShortsIndex,
            showBackButton = true,
            hasBottomNavBar = false,
            onBack = { activeShortsItems = emptyList() },
            onNeedMore = {
                if (!activeShortsLoadingMore) {
                    scope.launch {
                        activeShortsLoadingMore = true
                        try {
                            val seen = activeShortsItems.map { WatchHistoryManager.canonicalKey(it.url) }.toHashSet()
                            val (more, _) = GoogleSyncApi.fetchInfiniteShorts(
                                seenKeys = seen,
                                step = activeShortsStep,
                                googleContinuation = null
                            )
                            if (more.isNotEmpty()) {
                                activeShortsItems = activeShortsItems + more
                            }
                            activeShortsStep++
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                            activeShortsStep++
                        } finally {
                            activeShortsLoadingMore = false
                        }
                    }
                }
            },
            onOpenChannel = { chUrl, chName, chAvatar, srcVideoUrl ->
                activeShortsItems = emptyList()
                activeChannelUrl = chUrl
                activeChannelName = chName
                activeChannelAvatar = chAvatar
                activeChannelSourceVideo = srcVideoUrl
            }
        )
        return
    }

    val isYoutubePreset = uiPreset == "youtube"
    val hasCustomWall = wallpaperPath.isNotBlank() && java.io.File(wallpaperPath).exists()
    val showWallNow = hasCustomWall && selectedTab != "shorts" && !isYoutubePreset
    val showNewYearNow = newYearModeEnabled && selectedTab != "shorts" && !isYoutubePreset
    val rootBgColor = if (isYoutubePreset) (if (NothingColors.isLightTheme) Color.White else Color(0xFF0F0F0F)) else NothingColors.Black
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBgColor)
            .then(if (turboScrollEnabled || liteModeEnabled || showWallNow || !effectiveDotGrid) Modifier else Modifier.nothingDotGrid(spacing = 24.dp, dotRadius = 0.8.dp))
    ) {
        if (showWallNow) {
            coil.compose.AsyncImage(
                model = java.io.File(wallpaperPath),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val effWallDim = if (selectedTab == "system") wallpaperDim.coerceAtLeast(0.76f) else wallpaperDim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background((if (NothingColors.isLightTheme) Color.White else Color.Black).copy(alpha = effWallDim))
            )
        }
        if (effectiveTopGlow && !turboScrollEnabled && !liteModeEnabled && !NothingColors.isLightTheme && selectedTab != "shorts") {
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(NothingColors.Red.copy(alpha = 0.16f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.08f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.08f)
                )
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(NothingColors.Red.copy(alpha = 0.10f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(w * 0.84f, h * 0.18f),
                        radius = w * 0.56f
                    ),
                    radius = w * 0.56f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.84f, h * 0.18f)
                )
            }
        }
        if (showNewYearNow) {
            com.nothingtube.app.ui.components.NewYearSnowfallOverlay(
                liteMode = liteModeEnabled,
                intensity = snowIntensity,
                speed = snowSpeed
            )
            if (!snowOverContent && !isSearchOpen) {
                com.nothingtube.app.ui.components.NewYearSnowDriftsOverlay(
                    liteMode = liteModeEnabled,
                    intensity = snowIntensity,
                    speed = snowSpeed,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
        AnimatedVisibility(
            visible = showNotificationsScreen,
            enter = slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 400f)) { it / 5 } + fadeIn(tween(190)),
            exit = slideOutHorizontally(tween(170)) { it / 6 } + fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize().zIndex(40f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                NotificationsScreen(
                    items = notificationsList,
                    isLoading = notificationsLoading,
                    isLoggedIn = isLoggedIn,
                    onBack = { showNotificationsScreen = false },
                    onSearch = {
                        showNotificationsScreen = false
                        isSearchOpen = true
                        showSearchSuggestions = true
                    },
                    onRefresh = { notifRefreshNonce++ },
                    onOpenLogin = {
                        showNotificationsScreen = false
                        showLoginScreen = true
                    },
                    onClickItem = { entry ->
                        NotificationsApi.markRead(context, entry.id)
                        NotificationsApi.markRead(context, entry.videoId)
                        notificationsList = notificationsList.map {
                            if (it.id == entry.id || it.videoId == entry.videoId) it.copy(isUnread = false) else it
                        }
                        showNotificationsScreen = false
                        val card = VideoCardItem(
                            id = entry.videoUrl,
                            url = entry.videoUrl,
                            title = entry.title,
                            channel = entry.channelName,
                            avatarUrl = entry.avatarUrl,
                            thumbnailUrl = entry.thumbnailUrl,
                            durationText = "",
                            metaText = entry.timeText,
                            isLive = false,
                            channelUrl = entry.channelUrl,
                            isShort = entry.isShort
                        )
                        if (entry.isShort) {
                            activeVideo = null
                            isPlayerMinimized = false
                            activeShortsItems = listOf(card)
                            activeShortsIndex = 0
                        } else {
                            activeShortsItems = emptyList()
                            activeVideoStartSec = WatchHistoryManager.getSavedPositionSec(card.url)
                            videoBackStack = emptyList()
                            videoForwardStack = emptyList()
                            activeVideo = card
                            isPlayerMinimized = false
                        }
                    }
                )
            }
        }
        if (activeChannelName != null) {
            Box(modifier = Modifier.fillMaxSize().zIndex(42f)) {
                ChannelScreen(
                    channelUrl = activeChannelUrl,
                    channelName = activeChannelName!!,
                    initialAvatarUrl = activeChannelAvatar,
                    sourceVideoUrl = activeChannelSourceVideo,
                    onBack = {
                        activeChannelUrl = null
                        activeChannelName = null
                        activeChannelAvatar = null
                        activeChannelSourceVideo = null
                    },
                    onSelectVideo = { video ->
                        activeVideoStartSec = WatchHistoryManager.getSavedPositionSec(video.url)
                        videoBackStack = emptyList()
                        videoForwardStack = emptyList()
                        activeVideo = video
                        isPlayerMinimized = false
                    },
                    onOpenShorts = { list, idx ->
                        activeVideo = null
                        isPlayerMinimized = false
                        activeShortsItems = list
                        activeShortsIndex = idx
                    }
                )
            }
        }
        if (activeVideo != null) {
            val currentVid = activeVideo!!
            val expandedNow = !isPlayerMinimized || isInPipMode
            val miniAlign = if (miniPlayerStyle == "docked") Alignment.BottomCenter else miniPlayerAlignment
            val fallbackPool = if (isSearchOpen && searchItems.isNotEmpty()) searchItems else feedItems
            Box(
                contentAlignment = if (expandedNow) Alignment.TopStart else miniAlign,
                modifier = Modifier.fillMaxSize().zIndex(if (expandedNow) 95f else 55f)
            ) {
                NothingPlayerScreen(
                    initialVideo = currentVid,
                    initialStartSec = activeVideoStartSec,
                    fallbackVideos = fallbackPool,
                    isLoggedIn = isLoggedIn,
                    isMinimized = isPlayerMinimized,
                    isInPipMode = isInPipMode,
                    expandSignal = playerExpandNonce,
                    onMinimize = {
                        isPlayerMinimized = true
                    },
                    onExpand = {
                        lastVideoOpenElapsedMs = SystemClock.elapsedRealtime()
                        MainActivity.isInPipModeFlow.value = false
                        MainActivity.isEnteringPipFlow.value = false
                        isPlayerMinimized = false
                        playerExpandNonce++
                    },
                    canGoPrevious = videoBackStack.isNotEmpty(),
                    hasForwardHistory = videoForwardStack.isNotEmpty(),
                    onPreviousVideo = { currentSec ->
                        val prev = videoBackStack.lastOrNull()
                        if (prev != null) {
                            videoForwardStack = videoForwardStack + (currentVid to currentSec)
                            videoBackStack = videoBackStack.dropLast(1)
                            activeVideoStartSec = prev.second
                            activeVideo = prev.first
                            isPlayerMinimized = false
                        }
                    },
                    onNextVideo = { currentSec, nextCandidate ->
                        val fwd = videoForwardStack.lastOrNull()
                        if (fwd != null) {
                            videoBackStack = (videoBackStack + (currentVid to currentSec)).takeLast(30)
                            videoForwardStack = videoForwardStack.dropLast(1)
                            activeVideoStartSec = fwd.second
                            activeVideo = fwd.first
                            isPlayerMinimized = false
                        } else if (nextCandidate != null) {
                            videoBackStack = (videoBackStack + (currentVid to currentSec)).takeLast(30)
                            activeVideoStartSec = WatchHistoryManager.getSavedPositionSec(nextCandidate.url)
                            activeVideo = nextCandidate
                            isPlayerMinimized = false
                        }
                    },
                    activeNavTab = selectedTab,
                    onSelectNavTab = { tab ->
                        activeChannelUrl = null
                        activeChannelName = null
                        activeChannelAvatar = null
                        activeChannelSourceVideo = null
                        activeShortsItems = emptyList()
                        selectedTab = tab
                        if (miniPlayerEnabled && tab != "shorts") {
                            isPlayerMinimized = true
                        } else {
                            activeVideo = null
                            isPlayerMinimized = false
                            activeVideoStartSec = 0f
                            videoBackStack = emptyList()
                            videoForwardStack = emptyList()
                        }
                    },
                    onOpenLogin = { showLoginScreen = true },
                    onOpenChannel = { chUrl, chName, chAvatar, srcVideoUrl ->
                        activeChannelUrl = chUrl
                        activeChannelName = chName
                        activeChannelAvatar = chAvatar
                        activeChannelSourceVideo = srcVideoUrl
                        if (miniPlayerEnabled) {
                            isPlayerMinimized = true
                        } else {
                            activeVideo = null
                        }
                    },
                    onClose = {
                        activeVideo = null
                        isPlayerMinimized = false
                        activeVideoStartSec = 0f
                        videoBackStack = emptyList()
                        videoForwardStack = emptyList()
                    },
                    onSelectVideo = { nextItem, currentSec ->
                        videoBackStack = (videoBackStack + (currentVid to currentSec)).takeLast(30)
                        videoForwardStack = emptyList()
                        activeVideoStartSec = if (nextItem.url.startsWith("file://")) {
                            val lp = android.net.Uri.parse(nextItem.url).path ?: nextItem.url.removePrefix("file://")
                            VideoDownloadManager.getOfflinePositionSec(lp)
                        } else {
                            WatchHistoryManager.getSavedPositionSec(nextItem.url)
                        }
                        activeVideo = nextItem
                        isPlayerMinimized = false
                    }
                )
            }
        }

        if (showGestureZonesDialog) {
            GestureZoneSettingsDialog(onDismiss = { showGestureZonesDialog = false })
        }
        if (showSponsorBlockDialog) {
            SponsorBlockSettingsDialog(onDismiss = { showSponsorBlockDialog = false })
        }
        if (showUiCustomizerDialog) {
            UiCustomizerDialog(onDismiss = { showUiCustomizerDialog = false })
        }
        if (showDpiDialog) {
            DpiBypassSettingsDialog(onDismiss = { showDpiDialog = false })
        }
        if (showBackupDialog) {
            SettingsBackupDialog(onDismiss = { showBackupDialog = false })
        }
        if (wellnessAlertTitle != null) {
            Dialog(onDismissRequest = { wellnessAlertTitle = null }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (NothingColors.isLightTheme) Color.White else Color(0xFF212121),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(20.dp)) {
                        Text(wellnessAlertTitle ?: "", color = NothingColors.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(wellnessAlertBody ?: "", color = NothingColors.TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(CircleShape)
                                .background(Color(0xFF3EA6FF))
                                .clickable { wellnessAlertTitle = null }
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) {
                            Text("Понятно", color = Color(0xFF0F0F0F), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
        if (showPlayerOverlayDialog) {
            PlayerOverlayCustomizerDialog(
                onOpenGestureZones = {
                    showPlayerOverlayDialog = false
                    showGestureZonesDialog = true
                },
                onDismiss = { showPlayerOverlayDialog = false }
            )
        }
        if (updaterState.showDialog && updaterState.availableRelease != null) {
            UpdateDialog(onDismiss = { AppUpdater.dismissDialog() })
        }
        if (pendingLinkChoice != null) {
            val chosen = pendingLinkChoice!!
            YouTubeLinkChooserDialog(
                url = chosen.video.url,
                askEveryTime = askBeforeOpeningLinks,
                onToggleAsk = { AppSettings.setAskBeforeOpeningLinks(it) },
                onOpenInNothingTube = { openIncomingInNothingTube() },
                onOpenInOfficialYouTube = {
                    val targetUrl = chosen.video.url
                    pendingLinkChoice = null
                    try {
                        val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                            setPackage("com.google.android.youtube")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(ytIntent)
                    } catch (_: Throwable) {
                        try {
                            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(Intent.createChooser(webIntent, "Открыть ссылку"))
                        } catch (_: Throwable) {
                        }
                    }
                },
                onOpenAndroidLinkSettings = {
                    try {
                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS
                        } else {
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                        }
                        val i = Intent(action, Uri.parse("package:${context.packageName}")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(i)
                    } catch (_: Throwable) {
                    }
                },
                onDismiss = { pendingLinkChoice = null }
            )
        }
        if (false && showWhatsNewDialog) { AppSessionCache.markWhatsNewSeen(context, appVersionKey) }
        if (showDevModeDialog) {
            com.nothingtube.app.ui.components.DevConsoleDialog(
                appVersion = appVersion,
                onDismiss = { showDevModeDialog = false }
            )
        }
        if (showWatchPartyDialog) {
            com.nothingtube.app.ui.player.WatchPartyDialog(
                currentVideo = activeVideo,
                onOpenRoomVideo = { roomCard, startPos ->
                    activeChannelUrl = null
                    activeChannelName = null
                    activeShortsItems = emptyList()
                    activeVideoStartSec = startPos
                    videoBackStack = emptyList()
                    videoForwardStack = emptyList()
                    activeVideo = roomCard
                    isPlayerMinimized = false
                },
                onDismiss = { showWatchPartyDialog = false }
            )
        }
        if (devOverlayEnabled) {
            com.nothingtube.app.ui.components.DevLiveOverlayBadge(
                appVersion = appVersion,
                targetFps = targetFps,
                onClick = { showDevModeDialog = true },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 2.dp)
                    .zIndex(150f)
            )
        }
        com.nothingtube.app.ui.player.GlobalWatchInviteBanner(
            onAcceptInvite = { invite ->
                activeChannelUrl = null
                activeChannelName = null
                activeShortsItems = emptyList()
                activeVideoStartSec = 0f
                videoBackStack = emptyList()
                videoForwardStack = emptyList()
                activeVideo = invite.toVideoCard()
                isPlayerMinimized = false
                com.nothingtube.app.data.WatchPartyManager.joinRoomAsync(invite.roomCode)
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                .zIndex(180f)
        )
        if (!hasCompletedOnboarding) {
            Box(modifier = Modifier.fillMaxSize().zIndex(195f)) {
                com.nothingtube.app.ui.components.OnboardingWizardScreen(
                    isLoggedIn = isLoggedIn,
                    onOpenLogin = {
                        showLaunchSplash = false
                        splashContentRevealed = true
                        isAddingExtraAccount = false
                        showLoginScreen = true
                    },
                    onFinish = {
                        showLaunchSplash = false
                        splashContentRevealed = true
                    }
                )
            }
        }
        if (showLaunchSplash && hasCompletedOnboarding) {
            YouTubeSplashOverlay(
                onRevealContent = { splashContentRevealed = true },
                onFinished = {
                    AppSessionCache.hasShownSplash = true
                    splashContentRevealed = true
                    showLaunchSplash = false
                }
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if ((selectedTab == "shorts" || (isYoutubePreset && selectedTab == "profile")) && !isSearchOpen) Modifier else Modifier.statusBarsPadding())
        ) {
            if (isSearchOpen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .staggeredEntrance(startupAnimationEnabled, 0, 20f, 340)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .border(1.dp, NothingColors.Border, CircleShape)
                            .clickable {
                                isSearchOpen = false
                                keyboardController?.hide()
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Закрыть поиск",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = {
                            searchInput = it
                            showSearchSuggestions = true
                        },
                        placeholder = {
                            Text(
                                text = "Поиск на YouTube...",
                                fontSize = 14.sp,
                                color = NothingColors.TextMuted
                            )
                        },
                        singleLine = true,
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                if (searchInput.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Очистить",
                                        tint = NothingColors.TextSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable {
                                                searchInput = ""
                                                activeSearchQuery = ""
                                                searchItems = emptyList()
                                                showSearchSuggestions = true
                                            }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (searchInput.isNotBlank()) NothingColors.Red else NothingColors.SurfaceElevated)
                                        .clickable { runSearch(searchInput) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Найти",
                                        tint = NothingColors.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = if (isYoutubePreset) (if (NothingColors.isLightTheme) Color(0xFFF2F2F2) else Color(0xFF222222)) else NothingColors.Surface,
                            unfocusedContainerColor = if (isYoutubePreset) (if (NothingColors.isLightTheme) Color(0xFFF2F2F2) else Color(0xFF222222)) else NothingColors.Surface,
                            focusedBorderColor = if (isYoutubePreset) Color.Transparent else NothingColors.White,
                            unfocusedBorderColor = if (isYoutubePreset) Color.Transparent else NothingColors.Border,
                            focusedTextColor = NothingColors.White,
                            unfocusedTextColor = NothingColors.White,
                            cursorColor = if (isYoutubePreset) Color(0xFFFF0033) else NothingColors.Red
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch(searchInput) }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester)
                    )
                }

                val trimmedQuery = searchInput.trim()
                val matchingHistory = remember(savedSearchHistory, trimmedQuery) {
                    if (trimmedQuery.isEmpty()) savedSearchHistory.take(12)
                    else savedSearchHistory.filter { it.contains(trimmedQuery, ignoreCase = true) }.take(5)
                }
                val historyLowerSet = remember(matchingHistory) {
                    matchingHistory.map { it.lowercase() }.toHashSet()
                }
                val filteredSuggestions = remember(searchSuggestions, historyLowerSet) {
                    searchSuggestions.filter { it.lowercase() !in historyLowerSet }
                }
                AnimatedVisibility(
                    visible = !showSearchSuggestions && (searchItems.isNotEmpty() || !searchFilter.isDefault),
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 400f)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                ) {
                    val sortLabel = when (searchFilter.sort) {
                        "views" -> "По просмотрам"
                        "date" -> "Сначала новые"
                        else -> "Сортировка"
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        item {
                            NothingPillTag(
                                text = sortLabel,
                                accent = searchFilter.sort != "relevance",
                                onClick = {
                                    NothingHaptics.tick()
                                    val nextSort = when (searchFilter.sort) {
                                        "relevance" -> "views"
                                        "views" -> "date"
                                        else -> "relevance"
                                    }
                                    searchFilter = searchFilter.copy(sort = nextSort)
                                }
                            )
                        }
                        items(listOf("today" to "Сегодня", "week" to "Неделя", "month" to "Месяц")) { (id, lbl) ->
                            NothingPillTag(
                                text = lbl,
                                accent = searchFilter.date == id,
                                onClick = {
                                    NothingHaptics.tick()
                                    searchFilter = searchFilter.copy(date = if (searchFilter.date == id) "any" else id)
                                }
                            )
                        }
                        items(listOf("short" to "< 4 мин", "medium" to "4–20 мин", "long" to "20+ мин", "live" to "Эфиры")) { (id, lbl) ->
                            NothingPillTag(
                                text = lbl,
                                accent = searchFilter.duration == id,
                                onClick = {
                                    NothingHaptics.tick()
                                    searchFilter = searchFilter.copy(duration = if (searchFilter.duration == id) "any" else id)
                                }
                            )
                        }
                        if (!searchFilter.isDefault) {
                            item {
                                NothingPillTag(
                                    text = "Сброс",
                                    accent = false,
                                    onClick = {
                                        NothingHaptics.tick()
                                        searchFilter = com.nothingtube.app.data.SearchFilterState()
                                    }
                                )
                            }
                        }
                    }
                }
                val filteredSearchItems = remember(searchItems, searchFilter) {
                    com.nothingtube.app.data.SearchFilterHelper.apply(searchItems, searchFilter)
                }

                val searchHorizPad = if (isYoutubePreset && !showSearchSuggestions) 0.dp else 14.dp
                LazyColumn(
                    state = searchListState,
                    contentPadding = PaddingValues(start = searchHorizPad, end = searchHorizPad, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(if (showSearchSuggestions) 2.dp else if (isYoutubePreset) 16.dp else 14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (showSearchSuggestions) {
                        if (matchingHistory.isNotEmpty() && trimmedQuery.isEmpty()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "История поиска",
                                        color = NothingColors.TextSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "Очистить",
                                        color = NothingColors.Red,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        modifier = Modifier.clickable { WatchHistoryManager.clearSearchHistory() }
                                    )
                                }
                            }
                        }
                        items(matchingHistory, key = { "sh_$it" }) { q ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { runSearch(q) }
                                    .padding(horizontal = 8.dp, vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = NothingColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = q,
                                    color = NothingColors.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Удалить",
                                    tint = NothingColors.TextMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { WatchHistoryManager.removeSearchQuery(q) }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    imageVector = Icons.Rounded.NorthWest,
                                    contentDescription = "Подставить",
                                    tint = NothingColors.TextSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            searchInput = "$q "
                                            showSearchSuggestions = true
                                        }
                                )
                            }
                        }
                        items(filteredSuggestions, key = { "sg_$it" }) { sug ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { runSearch(sug) }
                                    .padding(horizontal = 8.dp, vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = NothingColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = sug,
                                    color = NothingColors.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.NorthWest,
                                    contentDescription = "Подставить",
                                    tint = NothingColors.TextSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            searchInput = "$sug "
                                            showSearchSuggestions = true
                                        }
                                )
                            }
                        }
                    } else if (searchLoading) {
                        items(4) { NothingSkeletonCard() }
                    } else if (searchError != null && searchItems.isEmpty()) {
                        item {
                            ErrorCard(
                                message = searchError ?: "Ошибка поиска",
                                onRetry = { runSearch(activeSearchQuery) },
                                onDiagnostics = {
                                    isSearchOpen = false
                                    selectedTab = "system"
                                }
                            )
                        }
                    } else if (searchItems.isNotEmpty()) {
                        if (filteredSearchItems.isEmpty()) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                                ) {
                                    Text("По выбранным фильтрам среди загруженных роликов ничего не найдено", color = NothingColors.TextSecondary, fontSize = 12.5.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    NothingPillTag(text = "СБРОСИТЬ ФИЛЬТРЫ", accent = true, onClick = { searchFilter = com.nothingtube.app.data.SearchFilterState() })
                                }
                            }
                        }
                        items(filteredSearchItems, key = { it.id }, contentType = { "video_card" }) { item ->
                            val key = WatchHistoryManager.canonicalKey(item.url)
                            NothingWatchedVideoCard(
                                title = item.title,
                                channel = item.channel,
                                meta = item.metaText,
                                duration = item.durationText,
                                thumbnailUrl = item.thumbnailUrl,
                                avatarUrl = item.avatarUrl,
                                isLive = item.isLive,
                                watchProgress = progressMap[key] ?: 0f,
                                videoUrl = item.url,
                                onClick = {
                                    openVideoFull(item, WatchHistoryManager.getSavedPositionSec(item.url), true)
                                }
                            )
                        }
                        if (searchLoadingMore) {
                            item { NothingSkeletonCard() }
                        }
                    }
                }
            } else {
                if (selectedTab != "shorts") {
                val isFeedScrolled by remember {
                    derivedStateOf {
                        selectedTab == "feed" && (feedListState.firstVisibleItemIndex > 0 || feedListState.firstVisibleItemScrollOffset > 16)
                    }
                }
                val headerSurfaceBg by androidx.compose.animation.animateColorAsState(
                    targetValue = if (isFeedScrolled && !isYoutubePreset) NothingColors.Black.copy(alpha = 0.90f) else Color.Transparent,
                    animationSpec = tween(180, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                    label = "headerSurfaceBg"
                )
                Column(modifier = Modifier.fillMaxWidth().background(headerSurfaceBg)) {
                if (selectedTab != "system" && !(isYoutubePreset && (selectedTab == "profile" || selectedTab == "downloads"))) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .staggeredEntrance(startupAnimationEnabled && !liteModeEnabled, 0, 20f, 420, 0, startWhen = splashContentRevealed)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                if (isDevUnlocked) {
                                    NothingHaptics.tick()
                                    showDevModeDialog = true
                                } else {
                                    val now = System.currentTimeMillis()
                                    val next = if (now - devLastTapMs <= 1500L) devTapCount + 1 else 1
                                    devLastTapMs = now
                                    if (next >= 7) {
                                        devTapCount = 0
                                        NothingHaptics.confirm()
                                        showDevModeDialog = true
                                    } else {
                                        devTapCount = next
                                        if (next >= 5) NothingHaptics.tick()
                                    }
                                }
                            }
                    ) {
                        if (isYoutubePreset) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(29.dp)
                                        .height(21.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFF0033))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "YouTube",
                                    color = NothingColors.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp,
                                    letterSpacing = (-0.8).sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Box {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    DotMatrixPlayEmblem(modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(9.dp))
                                    Text(
                                        text = "NothingTube",
                                        color = NothingColors.TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        letterSpacing = (-0.6).sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (showNewYearNow) {
                                    com.nothingtube.app.ui.components.SantaHatBadge(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 31.dp)
                                            .graphicsLayer {
                                                translationX = 1.dp.toPx()
                                                translationY = (-2.5f).dp.toPx()
                                            }
                                    )
                                }
                            }

                        }
                    }
                    val hdrBtnFill = if (isYoutubePreset) Color.Transparent else NothingColors.SurfaceElevated.copy(alpha = if (NothingColors.isLightTheme) 0.92f else 0.85f)
                    val hdrBtnRim = androidx.compose.ui.graphics.Brush.verticalGradient(
                        if (isYoutubePreset) listOf(Color.Transparent, Color.Transparent)
                        else listOf(NothingColors.BorderSubtle, NothingColors.BorderSubtle)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showQuickNotifs) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(hdrBtnFill)
                                    .border(0.8.dp, hdrBtnRim, CircleShape)
                                    .bounceClickable(scaleDown = 0.90f) {
                                        showNotificationsScreen = true
                                        if (notificationsList.isEmpty()) notifRefreshNonce++
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsNone,
                                    contentDescription = "Уведомления",
                                    tint = NothingColors.White,
                                    modifier = Modifier.size(if (isYoutubePreset) 23.dp else 18.dp)
                                )
                                if (unreadNotifCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                    )
                                }
                            }
                        }
                        if (!isYoutubePreset || watchPartyState.isActive || incomingInvites.isNotEmpty() || incomingFriendReqs.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(hdrBtnFill)
                                    .border(
                                        0.8.dp,
                                        if (watchPartyState.isActive) androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF30D158), Color(0x6630D158))) else hdrBtnRim,
                                        CircleShape
                                    )
                                    .bounceClickable(scaleDown = 0.90f) { showWatchPartyDialog = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "Смотреть вместе",
                                    tint = if (watchPartyState.isActive) Color(0xFF30D158) else NothingColors.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (incomingInvites.isNotEmpty() || incomingFriendReqs.isNotEmpty() || watchPartyState.unreadChatCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(NothingColors.Red)
                                    )
                                }
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(hdrBtnFill)
                                .border(0.8.dp, hdrBtnRim, CircleShape)
                                .bounceClickable(scaleDown = 0.90f) {
                                    isSearchOpen = true
                                    showSearchSuggestions = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Поиск",
                                tint = NothingColors.White,
                                modifier = Modifier.size(if (isYoutubePreset) 23.dp else 18.dp)
                            )
                        }
                        if (isYoutubePreset && selectedTab != "feed") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .bounceClickable(scaleDown = 0.90f) {
                                        selectedTab = "system"
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Настройки",
                                    tint = NothingColors.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (!isLoggedIn) {
                            NothingPillTag(
                                text = "Войти",
                                accent = true,
                                onClick = { showLoginScreen = true }
                            )
                        }
                    }
                }
                }
                if (navBarPosition == "top" && !isSearchOpen) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        CustomMainNavBar(
                            activeTab = selectedTab,
                            tabOrder = navTabOrder,
                            hiddenTabs = hiddenNavTabs,
                            style = effectiveNavStyle,
                            isTopBar = true,
                            onSelectTab = { selectedTab = it },
                            chatsBadgeCount = chatsBadgeCount
                        )
                    }
                }
                val parallaxHeroOn by com.nothingtube.app.data.UiStyleManager.parallaxHeroEnabled.collectAsState()
                val parallaxArtTheme by com.nothingtube.app.data.UiStyleManager.parallaxArtTheme.collectAsState()
                val highResCoverPath by com.nothingtube.app.data.UiStyleManager.highResCoverPath.collectAsState()
                val showHeroStage = selectedTab == "feed" && !isYoutubePreset && !isSearchOpen && !isFeedScrolled && parallaxHeroOn
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHeroStage,
                    enter = androidx.compose.animation.expandVertically(tween(230, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) + fadeIn(tween(190)),
                    exit = androidx.compose.animation.shrinkVertically(tween(190, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) + fadeOut(tween(140))
                ) {
                    com.nothingtube.app.ui.components.ParallaxFeedHeroStage(
                        themeId = parallaxArtTheme,
                        customCoverPath = highResCoverPath,
                        categoryLabel = selectedCategory,
                        accentColor = NothingColors.Red,
                        liteMode = liteModeEnabled,
                        onOpenCustomize = { selectedTab = "system" },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp)
                    )
                }
                if (isFeedScrolled && !isYoutubePreset) {
                    Box(modifier = Modifier.fillMaxWidth().height(0.7.dp).background(NothingColors.BorderSubtle))
                }
                }
                }

                LaunchedEffect(hiddenNavTabs) {
                    if (selectedTab in hiddenNavTabs) selectedTab = "feed"
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        if (!tabTransitionsEnabled || liteModeEnabled) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val fromIdx = navTabOrder.indexOf(initialState).takeIf { it >= 0 } ?: 0
                            val toIdx = navTabOrder.indexOf(targetState).takeIf { it >= 0 } ?: 0
                            val dir = if (toIdx >= fromIdx) 1 else -1
                            val glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                            (slideInHorizontally(tween(190, easing = glide)) { w -> dir * (w / 16) } +
                                fadeIn(tween(180, easing = glide)))
                                .togetherWith(
                                    slideOutHorizontally(tween(150, easing = glide)) { w -> -dir * (w / 24) } +
                                        fadeOut(tween(120, easing = glide))
                                )
                        }
                    },
                    label = "mainTabTransition",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { currentTab ->
                when (currentTab) {
                    "feed" -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                        val renderFeedQuickBar: @Composable () -> Unit = {
                            if (false) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                        .staggeredEntrance(startupAnimationEnabled, 1, 30f, 500, 0, startWhen = splashContentRevealed)
                                ) {
                                    val glassQuickBg = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xCC14141B)
                                    val glassQuickRim = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(
                                            if (NothingColors.isLightTheme) NothingColors.Border else Color(0x32FFFFFF),
                                            NothingColors.Border
                                        )
                                    )
                                    if (showQuickNotifs) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(glassQuickBg)
                                                .border(1.dp, glassQuickRim, CircleShape)
                                                .clickable {
                                                    NothingHaptics.tick()
                                                    showNotificationsScreen = true
                                                    if (notificationsList.isEmpty()) notifRefreshNonce++
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsNone,
                                                contentDescription = "Уведомления",
                                                tint = NothingColors.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Уведомления",
                                                color = NothingColors.White,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            if (unreadNotifCount > 0) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(NothingColors.Red)
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = if (unreadNotifCount > 9) "9+" else unreadNotifCount.toString(),
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.5.sp
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }
                                    if (showQuickQuality) {
                                        val aiOn = aiEnhanceMode != "off"
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (aiOn) NothingColors.Red.copy(alpha = if (NothingColors.isLightTheme) 0.14f else 0.22f) else glassQuickBg)
                                                .border(
                                                    1.dp,
                                                    if (aiOn) androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NothingColors.Red.copy(alpha = 0.85f), NothingColors.Red.copy(alpha = 0.35f))) else glassQuickRim,
                                                    CircleShape
                                                )
                                                .clickable {
                                                    NothingHaptics.tick()
                                                    val order = listOf("off", "auto", "sharp", "vivid")
                                                    val next = order[(order.indexOf(aiEnhanceMode) + 1) % order.size]
                                                    AppSettings.setAiEnhanceMode(next)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "Качество",
                                                tint = if (aiOn) NothingColors.Red else NothingColors.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = if (!aiOn) "Авто качество" else AppSettings.aiModeLabel(aiEnhanceMode),
                                                color = NothingColors.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!categoriesAboveQuickBar) {
                            renderFeedQuickBar()
                        }
                        if (showCategoriesRow) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .staggeredEntrance(startupAnimationEnabled && !liteModeEnabled, 1, 24f, 440, 0, startWhen = splashContentRevealed)
                            ) {
                                items(categories) { cat ->
                                    val niceLabel = when (cat) {
                                        "РЕКОМЕНДАЦИИ" -> if (isYoutubePreset) "Главная" else "Для вас"
                                        "ТЕХНО" -> "Техно"
                                        "МУЗЫКА" -> "Музыка"
                                        "ИГРЫ" -> "Игры"
                                        "ДИЗАЙН" -> "Дизайн"
                                        else -> cat
                                    }
                                    if (effectiveFeedIsYt) {
                                        val sel = cat == selectedCategory
                                        val isLightT = NothingColors.isLightTheme
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        sel && isLightT -> Color(0xFFE8E8E8)
                                                        sel -> Color(0xFF282828)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable {
                                                    if (selectedCategory != cat) {
                                                        NothingHaptics.tick()
                                                        selectedCategory = cat
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = niceLabel,
                                                color = if (sel) NothingColors.White else NothingColors.White.copy(alpha = 0.85f),
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                                fontSize = 14.5.sp
                                            )
                                        }
                                    } else {
                                        NothingPillTag(
                                            text = niceLabel,
                                            accent = cat == selectedCategory,
                                            onClick = {
                                                if (selectedCategory != cat) {
                                                    NothingHaptics.tick()
                                                    selectedCategory = cat
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (categoriesAboveQuickBar) {
                            renderFeedQuickBar()
                        }

                        val feedHorizPad = if (effectiveFeedIsYt) 0.dp else 16.dp
                        LazyColumn(
                            state = feedListState,
                            contentPadding = PaddingValues(start = feedHorizPad, end = feedHorizPad, bottom = if (activeVideo != null && isPlayerMinimized) 186.dp else 108.dp),
                            verticalArrangement = Arrangement.spacedBy(if (effectiveFeedIsYt) 16.dp else 14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (selectedCategory == "ИСТОРИЯ" && watchHistory.isNotEmpty()) {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "НЕДАВНО ПРОСМОТРЕННЫЕ (${watchHistory.size})",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        NothingPillTag(
                                            text = "ОЧИСТИТЬ",
                                            accent = false,
                                            onClick = { WatchHistoryManager.clearHistory() }
                                        )
                                    }
                                }
                                items(watchHistory, key = { "hist_${it.video.id}" }) { entry ->
                                    val resumePos = WatchHistoryManager.getSavedPositionSec(entry.video.url)
                                    val resumeMeta = if (resumePos >= 3f) {
                                        "ПРОДОЛЖИТЬ С ${YouTubeRepository.formatDuration(resumePos.toLong())} • ${entry.video.metaText}"
                                    } else {
                                        entry.video.metaText
                                    }
                                    NothingVideoCard(
                                        title = entry.video.title,
                                        channel = entry.video.channel,
                                        meta = resumeMeta,
                                        duration = entry.video.durationText,
                                        thumbnailUrl = entry.video.thumbnailUrl,
                                        avatarUrl = entry.video.avatarUrl,
                                        isLive = entry.video.isLive,
                                        onClick = {
                                            openVideoFull(entry.video, resumePos, true)
                                        }
                                    )
                                }
                            }

                            if (!isLoggedIn && (selectedCategory == "РЕКОМЕНДАЦИИ" || (selectedCategory == "ИСТОРИЯ" && watchHistory.isEmpty()))) {
                                item {
                                    LoginPromptCard(
                                        title = if (selectedCategory == "ИСТОРИЯ") "ИСТОРИЯ YOUTUBE" else "ЛИЧНЫЕ РЕКОМЕНДАЦИИ",
                                        desc = "Войди в свой аккаунт Google, чтобы подтянуть рекомендации и историю просмотров.",
                                        onLogin = { showLoginScreen = true }
                                    )
                                }
                            }

                            if (feedLoading) {
                                items(4) { NothingSkeletonCard() }
                            } else if (feedError != null && feedItems.isEmpty() && !(selectedCategory == "ИСТОРИЯ" && watchHistory.isNotEmpty())) {
                                item {
                                    ErrorCard(
                                        message = feedError ?: "Ошибка сети",
                                        onRetry = { feedRefreshNonce++ },
                                        onDiagnostics = { selectedTab = "system" }
                                    )
                                }
                            } else {
                                val localHistoryKeys = if (selectedCategory == "ИСТОРИЯ") {
                                    watchHistory.map { InnerTubeFallback.extractVideoId(it.video.url) ?: it.video.url }.toHashSet()
                                } else emptySet()
                                val displayFeed = (if (localHistoryKeys.isEmpty()) {
                                    feedItems
                                } else {
                                    feedItems.filter { (InnerTubeFallback.extractVideoId(it.url) ?: it.url) !in localHistoryKeys }
                                }).filter { com.nothingtube.app.data.ContentFilterManager.isVideoAllowed(it, antiSpoilerEnabled, antiSpoilerWords, antiSpoilerChannels) }
                                val visibleExtraFeed = extraFeedItems.filter { com.nothingtube.app.data.ContentFilterManager.isVideoAllowed(it, antiSpoilerEnabled, antiSpoilerWords, antiSpoilerChannels) }
                                items(displayFeed, key = { it.id }, contentType = { "video_card" }) { item ->
                                    val key = WatchHistoryManager.canonicalKey(item.url)
                                    NothingWatchedVideoCard(
                                        title = item.title,
                                        channel = item.channel,
                                        meta = item.metaText,
                                        duration = item.durationText,
                                        thumbnailUrl = item.thumbnailUrl,
                                        avatarUrl = item.avatarUrl,
                                        isLive = item.isLive,
                                        watchProgress = progressMap[key] ?: 0f,
                                        videoUrl = item.url,
                                        isPreviewActive = (activePreviewUrl == item.url),
                                        onClick = {
                                            activePreviewUrl = null
                                            com.nothingtube.app.ui.components.FeedPreviewPlayerManager.stop()
                                            openVideoFull(item, WatchHistoryManager.getSavedPositionSec(item.url), true)
                                        }
                                    )
                                }
                                items(visibleExtraFeed, key = { "inf_${it.id}" }, contentType = { "video_card" }) { item ->
                                    val key = WatchHistoryManager.canonicalKey(item.url)
                                    NothingWatchedVideoCard(
                                        title = item.title,
                                        channel = item.channel,
                                        meta = item.metaText,
                                        duration = item.durationText,
                                        thumbnailUrl = item.thumbnailUrl,
                                        avatarUrl = item.avatarUrl,
                                        isLive = item.isLive,
                                        watchProgress = progressMap[key] ?: 0f,
                                        videoUrl = item.url,
                                        isPreviewActive = (activePreviewUrl == item.url),
                                        onClick = {
                                            activePreviewUrl = null
                                            com.nothingtube.app.ui.components.FeedPreviewPlayerManager.stop()
                                            openVideoFull(item, WatchHistoryManager.getSavedPositionSec(item.url), true)
                                        }
                                    )
                                }
                                if (feedLoadingMore || extraFeedLoading) {
                                    item { NothingSkeletonCard() }
                                }
                                if (!feedLoading && (displayFeed.isNotEmpty() || extraFeedItems.isNotEmpty())) {
                                    item(key = "inf_tail_${selectedCategory}_${displayFeed.size}_${extraFeedItems.size}_${extraFeedStep}") {
                                        LaunchedEffect(selectedCategory, extraFeedStep, feedLoadingMore) {
                                            if (feedLoadingMore || extraFeedLoading) return@LaunchedEffect
                                            extraFeedLoading = true
                                            try {
                                                val seen = (displayFeed + extraFeedItems)
                                                    .map { WatchHistoryManager.canonicalKey(it.url) }
                                                    .toHashSet()
                                                val (more, nextCont) = GoogleSyncApi.fetchInfiniteRecommendations(
                                                    seenKeys = seen,
                                                    step = extraFeedStep,
                                                    category = selectedCategory,
                                                    googleContinuation = extraFeedGoogleCont
                                                )
                                                if (more.isNotEmpty()) {
                                                    val existingIds = (displayFeed + extraFeedItems).map { it.id }.toHashSet()
                                                    extraFeedItems = extraFeedItems + more.filter { existingIds.add(it.id) }
                                                }
                                                extraFeedGoogleCont = nextCont
                                                extraFeedStep++
                                            } catch (ce: CancellationException) {
                                                throw ce
                                            } catch (_: Throwable) {
                                                extraFeedStep++
                                            } finally {
                                                extraFeedLoading = false
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                        }
                    }

                    "chats" -> {
                        com.nothingtube.app.ui.chat.FriendsChatScreen(
                            currentVideo = activeVideo,
                            hasMiniPlayer = activeVideo != null && isPlayerMinimized,
                            onOpenVideo = { card, startSec ->
                                activeChannelUrl = null
                                activeChannelName = null
                                activeShortsItems = emptyList()
                                activeVideoStartSec = startSec
                                videoBackStack = emptyList()
                                videoForwardStack = emptyList()
                                activeVideo = card
                                isPlayerMinimized = false
                            },
                            onJoinRoom = { code, card ->
                                activeChannelUrl = null
                                activeChannelName = null
                                activeShortsItems = emptyList()
                                activeVideoStartSec = 0f
                                videoBackStack = emptyList()
                                videoForwardStack = emptyList()
                                activeVideo = card
                                isPlayerMinimized = false
                                com.nothingtube.app.data.WatchPartyManager.joinRoomAsync(code)
                            }
                        )
                    }

                    "downloads" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = if (activeVideo != null && isPlayerMinimized) 186.dp else 108.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .staggeredEntrance(startupAnimationEnabled, 0, 34f, 480, savedFiles.size)
                        ) {
                            if (galleryToast != null) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = NothingColors.SurfaceElevated,
                                        border = BorderStroke(1.dp, NothingColors.Red),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = galleryToast ?: "",
                                            color = NothingColors.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }

                            if (isYoutubePreset) {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)
                                    ) {
                                        Text(
                                            text = "Скачанные",
                                            color = NothingColors.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable {
                                                    isSearchOpen = true
                                                    showSearchSuggestions = true
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = NothingColors.White, modifier = Modifier.size(22.dp))
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable { selectedTab = "system" }
                                            ) {
                                                Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = NothingColors.White, modifier = Modifier.size(21.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                Surface(
                                    shape = RoundedCornerShape(if (isYoutubePreset) 12.dp else 18.dp),
                                    color = if (isYoutubePreset) (if (NothingColors.isLightTheme) Color(0xFFF2F2F2) else Color(0xFF1A1A1A)) else if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xEB121218),
                                    border = if (isYoutubePreset && !waitingForWifiDl) null else BorderStroke(0.85.dp, if (waitingForWifiDl) Color(0xFFFFB300) else NothingColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "Скачивать только по Wi-Fi",
                                                    color = NothingColors.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = when {
                                                        waitingForWifiDl -> "Пауза: ожидание Wi-Fi (в очереди: $queuedDownloadsCount)"
                                                        queuedDownloadsCount > 0 -> "В очереди: $queuedDownloadsCount рол."
                                                        else -> "Очередь плейлистов ждёт Wi-Fi, если включено"
                                                    },
                                                    color = if (waitingForWifiDl) Color(0xFFFFB300) else NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = downloadWifiOnly,
                                                onCheckedChange = {
                                                    AppSettings.setDownloadWifiOnly(it)
                                                    if (!it) VideoDownloadManager.resumeQueueIfPossible(context)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = NothingColors.Red
                                                )
                                            )
                                        }
                                        if (queuedDownloadsCount > 0) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (waitingForWifiDl) {
                                                    NothingPillTag(
                                                        text = "ПРОВЕРИТЬ WI-FI",
                                                        accent = true,
                                                        onClick = { VideoDownloadManager.resumeQueueIfPossible(context) }
                                                    )
                                                }
                                                NothingPillTag(
                                                    text = "ОЧИСТИТЬ ОЧЕРЕДЬ ($queuedDownloadsCount)",
                                                    accent = false,
                                                    onClick = { VideoDownloadManager.clearQueue() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (resumableDownloads.isNotEmpty()) {
                                item {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "ПРЕРВАННЫЕ ЗАГРУЗКИ (${resumableDownloads.size})",
                                            color = Color(0xFFFFB300),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.3.sp
                                        )
                                        NothingPillTag(
                                            text = "ДОКАЧАТЬ ВСЕ",
                                            accent = true,
                                            onClick = { VideoDownloadManager.resumeAllInterrupted(context) }
                                        )
                                    }
                                }
                                items(resumableDownloads, key = { "res_${it.taskId}" }) { rec ->
                                    val savedMb = rec.partialBytesOnDisk() / (1024.0 * 1024.0)
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xEB151318),
                                        border = BorderStroke(0.9.dp, Color(0xFFFFB300).copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth().padding(13.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${rec.title} [${rec.qualityLabel}]",
                                                    color = NothingColors.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = if (savedMb >= 0.1) String.format(java.util.Locale.US, "Сохранено %.1f МБ — можно докачать", savedMb) else "Прервано — готово к докачке",
                                                    color = Color(0xFFFFB300),
                                                    fontSize = 11.sp
                                                )
                                            }
                                            NothingPillTag(
                                                text = "ДОКАЧАТЬ",
                                                accent = true,
                                                onClick = { VideoDownloadManager.resumeInterruptedDownload(context, rec) }
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingColors.SurfaceElevated)
                                                    .clickable { VideoDownloadManager.discardResumableDownload(rec.taskId) }
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Удалить", tint = NothingColors.TextSecondary, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            if (downloadTasks.isNotEmpty()) {
                                item {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "АКТИВНЫЕ ЗАГРУЗКИ",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.5.sp
                                        )
                                        NothingPillTag(
                                            text = "СКРЫТЬ ГОТОВЫЕ",
                                            accent = false,
                                            onClick = { VideoDownloadManager.clearFinishedTasks() }
                                        )
                                    }
                                }
                                items(downloadTasks, key = { it.id }) { task ->
                                    val animProg by androidx.compose.animation.core.animateFloatAsState(
                                        targetValue = (task.progress / 100f).coerceIn(0f, 1f),
                                        animationSpec = tween(220),
                                        label = "dlProg"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xEB121218),
                                        border = BorderStroke(
                                            0.85.dp,
                                            if (task.isError) NothingColors.Red else NothingColors.Border
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "${task.title} [${task.quality}]",
                                                    color = NothingColors.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(NothingColors.SurfaceElevated)
                                                        .border(0.75.dp, NothingColors.Border, CircleShape)
                                                        .bounceClickable(scaleDown = 0.88f) {
                                                            VideoDownloadManager.cancelDownload(task.id)
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Отменить загрузку",
                                                        tint = NothingColors.Red,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = if (task.etaText.isNotBlank() && !task.isError && task.progress < 100) {
                                                    "${task.status}  •  ${task.etaText}"
                                                } else {
                                                    task.status
                                                },
                                                color = if (task.isError) NothingColors.Red else NothingColors.TextSecondary,
                                                fontSize = 11.sp
                                            )
                                            if (!task.isError && task.progress < 100) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                LinearProgressIndicator(
                                                    progress = { animProg },
                                                    color = NothingColors.Red,
                                                    trackColor = NothingColors.SurfaceElevated,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .clip(CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val filteredSaved = when (downloadsFilter) {
                                "video" -> savedFiles.filter { !it.path.endsWith(".m4a", ignoreCase = true) }
                                "audio" -> savedFiles.filter { it.path.endsWith(".m4a", ignoreCase = true) }
                                else -> savedFiles
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    ) {
                                        if (isYoutubePreset) {
                                            Text(
                                                text = if (savedFiles.isEmpty()) "Ваши загрузки" else "Скачанные видео (${savedFiles.size})",
                                                color = NothingColors.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 16.sp
                                            )
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NothingColors.Red))
                                                Text(
                                                    text = "ОФЛАЙН-ХРАНИЛИЩЕ (${savedFiles.size})",
                                                    color = NothingColors.TextSecondary,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.4.sp
                                                )
                                            }
                                        }
                                    }
                                    if (savedFiles.isNotEmpty()) {
                                        com.nothingtube.app.ui.components.SmoothSegmentedControl(
                                            options = listOf("all" to "Все (${savedFiles.size})", "video" to "Видео", "audio" to "Аудио"),
                                            selectedId = downloadsFilter,
                                            onSelect = { downloadsFilter = it }
                                        )
                                    }
                                }
                            }

                            if (filteredSaved.isEmpty()) {
                                item {
                                    if (isYoutubePreset) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                                    .background(if (NothingColors.isLightTheme) Color(0xFFF0F0F0) else Color(0xFF212121))
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, tint = NothingColors.TextSecondary, modifier = Modifier.size(30.dp))
                                            }
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = if (savedFiles.isEmpty()) "Здесь появятся скачанные видео" else "В этом фильтре пока пусто",
                                                color = NothingColors.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 16.sp
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Нажмите «Скачать» под любым видео, чтобы смотреть его офлайн без интернета.",
                                                color = NothingColors.TextSecondary,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    } else {
                                        ModulePlaceholder(
                                            code = "ФАЙЛЫ",
                                            title = if (savedFiles.isEmpty()) "ПОКА ПУСТО" else "НЕТ ФАЙЛОВ В ФИЛЬТРЕ",
                                            desc = if (savedFiles.isEmpty()) "Открой любое видео и нажми СКАЧАТЬ — ролик сохранится в MP4 (с русской озвучкой и без спонсоров) для просмотра офлайн." else "Переключи фильтр на «ВСЕ», чтобы увидеть остальные загрузки."
                                        )
                                    }
                                }
                            } else {
                                items(filteredSaved, key = { it.path }) { file ->
                                    val isAudioFile = file.path.endsWith(".m4a", ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xEB111117),
                                        border = BorderStroke(
                                            1.dp,
                                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                                listOf(Color(0x32FFFFFF), NothingColors.Border)
                                            )
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = file.name,
                                                    color = NothingColors.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp,
                                                    lineHeight = 19.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (isAudioFile) Color(0x2830D158) else NothingColors.Red.copy(alpha = 0.2f))
                                                        .border(1.dp, if (isAudioFile) Color(0xFF30D158).copy(alpha = 0.6f) else NothingColors.Red.copy(alpha = 0.6f), CircleShape)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = if (isAudioFile) "M4A" else "MP4",
                                                        color = Color.White,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.5.sp
                                                    )
                                                }
                                            }
                                            val offPair = offlineProgressMap[file.path]
                                            val offPos = offPair?.first ?: VideoDownloadManager.getOfflinePositionSec(file.path)
                                            val offDur = offPair?.second ?: 0f
                                            val offFrac = if (offDur > 1f) (offPos / offDur).coerceIn(0f, 1f) else 0f
                                            val offMeta = VideoDownloadManager.getOfflineMeta(file.path)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = buildString {
                                                    append("${file.sizeText}  •  ${file.dateText}")
                                                    if (offPos >= 2f) {
                                                        append("  •  с ${YouTubeRepository.formatDuration(offPos.toLong())}")
                                                    }
                                                },
                                                color = NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp
                                            )
                                            if (offFrac > 0.01f) {
                                                Spacer(modifier = Modifier.height(7.dp))
                                                LinearProgressIndicator(
                                                    progress = { offFrac },
                                                    color = NothingColors.Red,
                                                    trackColor = NothingColors.SurfaceElevated,
                                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                NothingPillTag(
                                                    text = if (offPos >= 2f) "ПРОДОЛЖИТЬ" else "СМОТРЕТЬ",
                                                    accent = true,
                                                    onClick = {
                                                        activeVideoStartSec = VideoDownloadManager.getOfflinePositionSec(file.path)
                                                        videoBackStack = emptyList()
                                                        videoForwardStack = emptyList()
                                                        activeVideo = VideoCardItem(
                                                            id = file.path,
                                                            url = "file://${file.path}",
                                                            title = offMeta?.title?.takeIf { it.isNotBlank() } ?: file.name,
                                                            channel = offMeta?.channel?.takeIf { it.isNotBlank() } ?: "Офлайн-хранилище",
                                                            avatarUrl = offMeta?.avatarUrl,
                                                            thumbnailUrl = offMeta?.thumbnailUrl,
                                                            durationText = file.sizeText,
                                                            metaText = file.dateText,
                                                            isLive = false,
                                                            channelUrl = offMeta?.channelUrl
                                                        )
                                                        isPlayerMinimized = false
                                                    }
                                                )
                                                NothingPillTag(
                                                    text = "В ГАЛЕРЕЮ",
                                                    accent = false,
                                                    onClick = {
                                                        scope.launch {
                                                            galleryToast = VideoDownloadManager.exportToGallery(context, file.path)
                                                        }
                                                    }
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(NothingColors.SurfaceElevated)
                                                        .border(1.dp, NothingColors.Border, CircleShape)
                                                        .clickable {
                                                            VideoDownloadManager.deleteFile(context, file.path)
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = "Удалить",
                                                        tint = NothingColors.Red,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "shorts" -> {
                        ShortsPlayerScreen(
                            items = globalShortsItems,
                            initialIndex = 0,
                            isLoading = globalShortsLoading,
                            errorText = globalShortsError,
                            showBackButton = true,
                            showRefreshButton = true,
                            hasBottomNavBar = true,
                            onBack = { selectedTab = "feed" },
                            onRefresh = {
                                globalShortsItems = emptyList()
                                globalShortsGoogleCont = null
                                globalShortsSeed++
                            },
                            onNeedMore = {
                                if (!globalShortsLoadingMore) {
                                    scope.launch {
                                        globalShortsLoadingMore = true
                                        try {
                                            val seenKeys = globalShortsItems
                                                .map { WatchHistoryManager.canonicalKey(it.url) }
                                                .toHashSet()
                                            val seenIds = globalShortsItems.map { it.id }.toHashSet()
                                            val np = globalShortsNextPage
                                            if (np != null) {
                                                val more = YouTubeRepository.loadMoreShortsFeed(globalShortsQuery, np)
                                                val fresh = more.items.filter {
                                                    seenKeys.add(WatchHistoryManager.canonicalKey(it.url)) && seenIds.add(it.id)
                                                }
                                                globalShortsItems = globalShortsItems + fresh
                                                globalShortsNextPage = more.nextPage
                                            } else {
                                                globalShortsSeed++
                                                val (more, nextCont) = GoogleSyncApi.fetchInfiniteShorts(
                                                    seenKeys = seenKeys,
                                                    step = globalShortsSeed,
                                                    googleContinuation = globalShortsGoogleCont
                                                )
                                                val fresh = more.filter { seenIds.add(it.id) }
                                                if (fresh.isNotEmpty()) {
                                                    globalShortsItems = globalShortsItems + fresh
                                                }
                                                globalShortsGoogleCont = nextCont
                                            }
                                        } catch (ce: CancellationException) {
                                            throw ce
                                        } catch (_: Throwable) {
                                            globalShortsNextPage = null
                                            globalShortsGoogleCont = null
                                        } finally {
                                            globalShortsLoadingMore = false
                                        }
                                    }
                                }
                            },
                            onOpenChannel = { chUrl, chName, chAvatar, srcVideoUrl ->
                                activeChannelUrl = chUrl
                                activeChannelName = chName
                                activeChannelAvatar = chAvatar
                                activeChannelSourceVideo = srcVideoUrl
                            }
                        )
                    }

                    "profile" -> {
                        val renderLegacyProfile: @Composable () -> Unit = {
                            ProfileScreen(
                                isLoggedIn = isLoggedIn,
                                watchHistory = watchHistory,
                                subscriptions = subscriptions,
                                progressMap = progressMap,
                                likedCount = likedVideosCount,
                                savedFilesCount = savedFiles.size,
                                onOpenLogin = { showLoginScreen = true },
                                onLogout = {
                                    YouTubeAuthManager.logout()
                                    isLoggedIn = false
                                    feedRefreshNonce++
                                    logLines = NetworkClient.getLogs()
                                },
                                onClearHistory = { WatchHistoryManager.clearHistory() },
                                onOpenDownloads = { selectedTab = "downloads" },
                                onOpenChannel = { chUrl, chName, chAvatar ->
                                    activeChannelUrl = chUrl
                                    activeChannelName = chName
                                    activeChannelAvatar = chAvatar
                                    activeChannelSourceVideo = null
                                },
                                onSelectVideo = { video, startSec ->
                                    if (video.isShort) {
                                        activeShortsItems = listOf(video)
                                        activeShortsIndex = 0
                                    } else {
                                        openVideoFull(video, startSec, true)
                                    }
                                }
                            )
                        }
                        if (isYoutubePreset) {
                            val histList = remember(watchHistory) { watchHistory.map { it.video } }
                            val dlThumb = remember(savedFiles) {
                                savedFiles.firstOrNull()?.let { VideoDownloadManager.getOfflineMeta(it.path)?.thumbnailUrl }
                            }
                            com.nothingtube.app.ui.profile.YouTubeProfileScreen(
                                isLoggedIn = isLoggedIn,
                                historyVideos = histList,
                                progressMap = progressMap,
                                likedCount = likedVideosCount,
                                savedFilesCount = savedFiles.size,
                                subscriptionsCount = subscriptions.size,
                                latestDownloadThumb = dlThumb,
                                unreadNotifCount = unreadNotifCount,
                                onOpenNotifications = {
                                    showNotificationsScreen = true
                                    if (notificationsList.isEmpty()) notifRefreshNonce++
                                },
                                onOpenSearch = {
                                    isSearchOpen = true
                                    showSearchSuggestions = true
                                },
                                onOpenSettings = { selectedTab = "system" },
                                onAddAccount = {
                                    isAddingExtraAccount = true
                                    showLoginScreen = true
                                },
                                onSwitchAccount = { accId ->
                                    YouTubeAuthManager.switchToAccount(accId)
                                    isLoggedIn = YouTubeAuthManager.isLoggedIn()
                                    AppSessionCache.feedItems = emptyList()
                                    feedRefreshNonce++
                                    notifRefreshNonce++
                                },
                                onRemoveAccount = { accId ->
                                    YouTubeAuthManager.removeAccount(accId)
                                    isLoggedIn = YouTubeAuthManager.isLoggedIn()
                                    AppSessionCache.feedItems = emptyList()
                                    feedRefreshNonce++
                                    notifRefreshNonce++
                                },
                                onClearHistory = { WatchHistoryManager.clearHistory() },
                                onOpenDownloads = { selectedTab = "downloads" },
                                onSelectVideo = { video, startSec ->
                                    if (video.isShort) {
                                        activeShortsItems = listOf(video)
                                        activeShortsIndex = 0
                                    } else {
                                        openVideoFull(video, startSec, true)
                                    }
                                }
                            )
                        } else {
                            renderLegacyProfile()
                        }
                    }

                    else -> {
                        SettingsScreen(
                            appVersion = appVersion,
                            isLoggedIn = isLoggedIn,
                            onBack = { selectedTab = lastNonSystemTab },
                            onOpenLogin = { showLoginScreen = true },
                            onLogout = {
                                YouTubeAuthManager.logout()
                                isLoggedIn = false
                                feedRefreshNonce++
                                logLines = NetworkClient.getLogs()
                            },
                            onAddAccount = {
                                isAddingExtraAccount = true
                                showLoginScreen = true
                            },
                            onSwitchAccount = { accId ->
                                YouTubeAuthManager.switchToAccount(accId)
                                isLoggedIn = YouTubeAuthManager.isLoggedIn()
                                AppSessionCache.feedItems = emptyList()
                                feedRefreshNonce++
                                notifRefreshNonce++
                            },
                            onRemoveAccount = { accId ->
                                YouTubeAuthManager.removeAccount(accId)
                                isLoggedIn = YouTubeAuthManager.isLoggedIn()
                                AppSessionCache.feedItems = emptyList()
                                feedRefreshNonce++
                                notifRefreshNonce++
                            },
                            onRegionChanged = {
                                AppSessionCache.feedItems = emptyList()
                                feedRefreshNonce++
                            },
                            onOpenUiCustomizer = { showUiCustomizerDialog = true },
                            onOpenSponsorBlock = { showSponsorBlockDialog = true },
                            onOpenDpiDialog = { showDpiDialog = true },
                            onOpenGestureZones = { showGestureZonesDialog = true },
                            onOpenPlayerOverlayCustomizer = { showPlayerOverlayDialog = true },
                            onOpenBackupDialog = { showBackupDialog = true },
                            onMiniPlayerDisabled = {
                                if (isPlayerMinimized) {
                                    activeVideo = null
                                    isPlayerMinimized = false
                                }
                            }
                        )
                        if (false) LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = NothingColors.Surface,
                                    border = BorderStroke(1.dp, NothingColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF30D158))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "SPONSORBLOCK // РЕКЛАМА",
                                                color = NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                                Text(
                                                    text = "АВТОПРОПУСК РЕКЛАМЫ",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    letterSpacing = 1.2.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Автоматически пропускает зелёные спонсорские блоки (SponsorBlock) и встроенную рекламу. При выключении метки останутся на шкале.",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                            Switch(
                                                checked = autoSkipAds,
                                                onCheckedChange = {
                                                    AppSettings.setAutoSkipAds(it)
                                                    logLines = NetworkClient.getLogs()
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = NothingColors.White,
                                                    checkedTrackColor = NothingColors.Red,
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = "РАЗМЕР СУБТИТРОВ",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf(12, 16, 20, 24, 28)) { sz ->
                                                NothingPillTag(
                                                    text = "${sz}SP",
                                                    accent = subtitleSizeSp == sz,
                                                    onClick = { AppSettings.setSubtitleSizeSp(sz) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "ПОЗИЦИЯ СУБТИТРОВ",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf("left" to "СЛЕВА", "center" to "ПО ЦЕНТРУ", "right" to "СПРАВА")) { (id, label) ->
                                                NothingPillTag(
                                                    text = label,
                                                    accent = subtitleAlign == id,
                                                    onClick = { AppSettings.setSubtitleAlign(id) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "ТЕМА ОФОРМЛЕНИЯ",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf("system" to "СИСТЕМНАЯ", "dark" to "ТЁМНАЯ", "light" to "СВЕТЛАЯ")) { (id, label) ->
                                                NothingPillTag(
                                                    text = label,
                                                    accent = themeMode == id,
                                                    onClick = { AppSettings.setThemeMode(id) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        SettingsCategoryBanner(
                                            title = "ВИДЕО И РАЗРЕШЕНИЕ",
                                            subtitle = "Качество видеопотока для Wi-Fi и 4G/LTE"
                                        )
                                        Text(
                                            text = "УЛУЧШЕНИЕ КАЧЕСТВА ВИДЕО",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf("off" to "СТАНДАРТ", "auto" to "МАКС. HD/4K", "sharp" to "МАКС. + ЗВУК", "vivid" to "МАКС. + HDR")) { (id, label) ->
                                                NothingPillTag(
                                                    text = label,
                                                    accent = aiEnhanceMode == id,
                                                    onClick = { AppSettings.setAiEnhanceMode(id) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = "КАЧЕСТВО ПО WI-FI",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf(0 to "АВТО", 2160 to "4K", 1440 to "2K", 1080 to "1080P", 720 to "720P", 480 to "480P")) { (h, lbl) ->
                                                NothingPillTag(
                                                    text = lbl,
                                                    accent = wifiQualityHeight == h,
                                                    onClick = { AppSettings.setWifiQualityHeight(h) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "КАЧЕСТВО ПО МОБИЛЬНОЙ СЕТИ (4G/LTE)",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.4.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf(0 to "АВТО", 1080 to "1080P", 720 to "720P", 480 to "480P", 360 to "360P", 240 to "240P")) { (h, lbl) ->
                                                NothingPillTag(
                                                    text = lbl,
                                                    accent = mobileQualityHeight == h,
                                                    onClick = { AppSettings.setMobileQualityHeight(h) }
                                                )
                                            }
                                        }
                                        SettingsCategoryBanner(
                                            title = "РЕКЛАМА И SPONSORBLOCK",
                                            subtitle = "Гибкий выбор категорий автопропуска",
                                            accentColor = Color(0xFF00D400)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NothingColors.SurfaceElevated)
                                                .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                                .clickable { showSponsorBlockDialog = true }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "ГИБКИЙ SPONSORBLOCK",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.9.sp
                                                )
                                                Text(
                                                    text = if (sbEnabled) "Включено • категорий: ${sbCategories.size}" else "Отключено",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            NothingPillTag(
                                                text = "НАСТРОИТЬ",
                                                accent = sbEnabled,
                                                onClick = { showSponsorBlockDialog = true }
                                            )
                                        }
                                        SettingsCategoryBanner(
                                            title = "СЕТЬ И ОБХОД DPI",
                                            subtitle = if (dpiAutoVpn) {
                                                if (vpnActive) "Авто-VPN: обнаружен VPN, DPI на паузе" else "Авто-VPN: без VPN, DPI активен"
                                            } else {
                                                "Ручной режим обхода без VPN"
                                            },
                                            accentColor = Color(0xFF30D158)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NothingColors.SurfaceElevated)
                                                .border(1.dp, if (vpnActive || dpiBypassMode != "off") Color(0xFF30D158).copy(alpha = 0.6f) else NothingColors.Border, RoundedCornerShape(14.dp))
                                                .clickable { showDpiDialog = true }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "ОБХОД DPI И АВТО-VPN",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.9.sp
                                                )
                                                Text(
                                                    text = NothingDpiProxy.statusSummary(dpiBypassMode),
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            NothingPillTag(
                                                text = if (dpiAutoVpn && vpnActive) "VPN" else AppSettings.dpiModeLabel(dpiBypassMode).uppercase(),
                                                accent = vpnActive || dpiBypassMode != "off",
                                                onClick = { showDpiDialog = true }
                                            )
                                        }
                                        SettingsCategoryBanner(
                                            title = "ДИСПЛЕЙ И ГРАФИКА",
                                            subtitle = "Макет экрана, навигация и плавные анимации",
                                            accentColor = Color(0xFF3EA6FF)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NothingColors.SurfaceElevated)
                                                .border(1.dp, NothingColors.Red.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                                .clickable { showUiCustomizerDialog = true }
                                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "КОНСТРУКТОР ИНТЕРФЕЙСА",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.9.sp
                                                )
                                                Text(
                                                    text = "Скрывать, переносить блоки и настраивать панели на живом макете",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            NothingPillTag(
                                                text = "ОТКРЫТЬ",
                                                accent = true,
                                                onClick = { showUiCustomizerDialog = true }
                                            )
                                        }
                                        SettingsCategoryBanner(
                                            title = "АНТИ-КЛИКБЕЙТ (DEARROW)",
                                            subtitle = "Очистка CAPS LOCK, эмодзи и подмена кликбейтных обложек",
                                            accentColor = Color(0xFFFFB300)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = "ВКЛЮЧИТЬ АНТИ-КЛИКБЕЙТ",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = "Спокойные заголовки и реальные кадры из видео в ленте",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = antiClickbaitEnabled,
                                                onCheckedChange = {
                                                    NothingHaptics.tap()
                                                    AppSettings.setAntiClickbaitEnabled(it)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = NothingColors.Red,
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                        if (antiClickbaitEnabled) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                item {
                                                    NothingPillTag(
                                                        text = "ЗАГОЛОВКИ",
                                                        accent = antiClickbaitTitles,
                                                        onClick = {
                                                            NothingHaptics.tick()
                                                            AppSettings.setAntiClickbaitTitles(!antiClickbaitTitles)
                                                        }
                                                    )
                                                }
                                                item {
                                                    NothingPillTag(
                                                        text = "КАДР ВМЕСТО ОБЛОЖКИ",
                                                        accent = antiClickbaitThumbs,
                                                        onClick = {
                                                            NothingHaptics.tick()
                                                            AppSettings.setAntiClickbaitThumbs(!antiClickbaitThumbs)
                                                        }
                                                    )
                                                }
                                                item {
                                                    NothingPillTag(
                                                        text = "DEARROW API",
                                                        accent = antiClickbaitApi,
                                                        onClick = {
                                                            NothingHaptics.tick()
                                                            AppSettings.setAntiClickbaitDeArrowApi(!antiClickbaitApi)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        SettingsCategoryBanner(
                                            title = "ТАКТИЛЬНАЯ СХЕМА (HAPTICS)",
                                            subtitle = "Виброотклик при переключении вкладок, чипов и карточек"
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(listOf("off" to "ВЫКЛ", "soft" to "МЯГКАЯ", "standard" to "СТАНДАРТ", "crisp" to "NOTHING")) { (id, label) ->
                                                NothingPillTag(
                                                    text = label,
                                                    accent = hapticProfile == id,
                                                    onClick = {
                                                        AppSettings.setHapticProfile(id)
                                                        NothingHaptics.preview(id)
                                                    }
                                                )
                                            }
                                        }
                                        SettingsCategoryBanner(
                                            title = "БЭКАП И ПЕРЕНОС НАСТРОЕК",
                                            subtitle = "Экспорт и импорт полного конфига в JSON",
                                            accentColor = Color(0xFF3EA6FF)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NothingColors.SurfaceElevated)
                                                .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                                .clickable {
                                                    NothingHaptics.tap()
                                                    showBackupDialog = true
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "ЭКСПОРТ / ИМПОРТ JSON",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.9.sp
                                                )
                                                Text(
                                                    text = "Сохранить настройки в файл или восстановить из бэкапа",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            NothingPillTag(
                                                text = "ОТКРЫТЬ",
                                                accent = true,
                                                onClick = {
                                                    NothingHaptics.tap()
                                                    showBackupDialog = true
                                                }
                                            )
                                        }
                                        SettingsCategoryBanner(
                                            title = "ПЛЕЕР И УПРАВЛЕНИЕ",
                                            subtitle = "Ночной звук, мини-окно, PiP и жесты яркости/звука"
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                                Text(
                                                    text = "НОЧНОЙ РЕЖИМ ЗВУКА",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = "Усиливает тихую речь и сглаживает резкие крики и пики громкости",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = nightAudioEnabled,
                                                onCheckedChange = { AppSettings.setNightAudioEnabled(it) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = NothingColors.Red,
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = "МИНИ-ПЛЕЕР",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = "Сворачивать видео в полоску снизу",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = miniPlayerEnabled,
                                                onCheckedChange = {
                                                    AppSettings.setMiniPlayerEnabled(it)
                                                    if (!it && isPlayerMinimized) {
                                                        activeVideo = null
                                                        isPlayerMinimized = false
                                                    }
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = NothingColors.Red,
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = "КАРТИНКА В КАРТИНКЕ (PiP)",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = "Плавающее окно при сворачивании приложения",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = pipEnabled,
                                                onCheckedChange = { AppSettings.setPipEnabled(it) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = NothingColors.Red,
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = "ЖЕСТЫ ЯРКОСТИ И ГРОМКОСТИ",
                                                    color = NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = "Только в полном экране: яркость и звук",
                                                    color = NothingColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = swipeGesturesEnabled,
                                                onCheckedChange = { AppSettings.setSwipeGesturesEnabled(it) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = NothingColors.Red,
                                                    uncheckedThumbColor = NothingColors.TextSecondary,
                                                    uncheckedTrackColor = NothingColors.SurfaceElevated,
                                                    uncheckedBorderColor = NothingColors.Border
                                                )
                                            )
                                        }
                                        if (swipeGesturesEnabled) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(NothingColors.SurfaceElevated)
                                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                                    .clickable { showGestureZonesDialog = true }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "НАСТРОИТЬ ЗОНЫ И РАЗМЕР МЕНЮ",
                                                        color = NothingColors.White,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        letterSpacing = 0.9.sp
                                                    )
                                                    val zoneDesc = if (brightnessOnLeft) {
                                                        "Яркость слева $brightnessZonePercent% • Звук справа $volumeZonePercent% • Меню ${(gestureHudScale * 100).toInt()}%"
                                                    } else {
                                                        "Звук слева $volumeZonePercent% • Яркость справа $brightnessZonePercent% • Меню ${(gestureHudScale * 100).toInt()}%"
                                                    }
                                                    Text(
                                                        text = zoneDesc,
                                                        color = NothingColors.TextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                NothingPillTag(
                                                    text = "ИЗМЕНИТЬ",
                                                    accent = true,
                                                    onClick = { showGestureZonesDialog = true }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = NothingColors.Surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isLoggedIn) Color(0xFF30D158) else NothingColors.Border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isLoggedIn) Color(0xFF30D158) else NothingColors.Red)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isLoggedIn) "АККАУНТ ПОДКЛЮЧЁН" else "АВТОРИЗАЦИЯ",
                                                color = NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "GOOGLE АККАУНТ",
                                            color = NothingColors.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            letterSpacing = 1.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isLoggedIn) {
                                                "Активны личные рекомендации YouTube, история просмотров и авторизованное воспроизведение."
                                            } else {
                                                "Войди в Google, чтобы видеть свою ленту, историю и смотреть через резервный веб-плеер."
                                            },
                                            color = NothingColors.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        if (isLoggedIn) {
                                            NothingPillTag(
                                                text = "ВЫЙТИ",
                                                accent = false,
                                                onClick = {
                                                    YouTubeAuthManager.logout()
                                                    isLoggedIn = false
                                                    feedRefreshNonce++
                                                    logLines = NetworkClient.getLogs()
                                                }
                                            )
                                        } else {
                                            NothingPillTag(
                                                text = "ВОЙТИ В GOOGLE",
                                                accent = true,
                                                onClick = { showLoginScreen = true }
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = NothingColors.Surface,
                                    border = BorderStroke(1.dp, NothingColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingColors.Red)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "СИСТЕМА // v$appVersion",
                                                color = NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "ДИАГНОСТИКА СЕТИ",
                                            color = NothingColors.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            letterSpacing = 1.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "SponsorBlock • Media3 • Invidious • MediaMuxer MP4",
                                            color = NothingColors.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        NothingPillTag(
                                            text = if (diagRunning) "ПРОВЕРКА..." else "ПРОВЕРИТЬ СЕТЬ",
                                            accent = true,
                                            onClick = {
                                                if (!diagRunning) {
                                                    scope.launch {
                                                        diagRunning = true
                                                        diagResults = NetworkClient.runDiagnostics()
                                                        logLines = NetworkClient.getLogs()
                                                        diagRunning = false
                                                    }
                                                }
                                            }
                                        )
                                        if (diagResults.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            diagResults.forEach { line ->
                                                Text(
                                                    text = line,
                                                    color = if (line.contains("ОШИБКА")) NothingColors.Red else NothingColors.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = NothingColors.Surface,
                                    border = BorderStroke(1.dp, NothingColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text(
                                            text = "ЖУРНАЛ ЗАПРОСОВ",
                                            color = NothingColors.TextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 1.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (logLines.isEmpty()) {
                                            Text(
                                                text = "Записей пока нет",
                                                color = NothingColors.TextMuted,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp
                                            )
                                        } else {
                                            logLines.forEach { line ->
                                                Text(
                                                    text = line,
                                                    color = if (line.contains("ERR") || line.contains("ОШИБКА") || line.contains("сбой")) NothingColors.Red else NothingColors.TextSecondary,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        if (showNewYearNow && !isSearchOpen && snowOverContent) {
            com.nothingtube.app.ui.components.NewYearForegroundSnowOverlay(
                liteMode = liteModeEnabled,
                intensity = snowIntensity,
                speed = snowSpeed,
                modifier = Modifier.fillMaxSize().zIndex(35f)
            )
            com.nothingtube.app.ui.components.NewYearSnowDriftsOverlay(
                liteMode = liteModeEnabled,
                intensity = snowIntensity,
                speed = snowSpeed,
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(36f)
            )
        }
        if (!isSearchOpen && navBarPosition == "bottom" && !(isYoutubePreset && selectedTab == "system")) {
            val isEdgeBar = effectiveNavStyle == "dock" || effectiveNavStyle == "youtube"
            if (!isEdgeBar && selectedTab != "shorts") {
                val scrimBase = if (NothingColors.isLightTheme) Color(0xFFF4F5F8) else Color(0xFF000000)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.34f to scrimBase.copy(alpha = 0.78f),
                                0.70f to scrimBase.copy(alpha = 0.96f),
                                1f to scrimBase
                            )
                        )
                )
            }
            CustomMainNavBar(
                activeTab = selectedTab,
                tabOrder = navTabOrder,
                hiddenTabs = hiddenNavTabs,
                style = effectiveNavStyle,
                isTopBar = false,
                onSelectTab = { selectedTab = it },
                chatsBadgeCount = chatsBadgeCount,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(if (isEdgeBar) Modifier else Modifier.navigationBarsPadding().padding(bottom = 14.dp))
                    .staggeredEntrance(startupAnimationEnabled && !liteModeEnabled, 3, 48f, 560, 0, startWhen = splashContentRevealed)
            )
        }

    }
}

@Composable
private fun WhatsNewDialog(
    appVersion: String,
    onDismiss: () -> Unit
) {
    val items = remember {
        listOf(
            "Исправлен баг с чёрным экраном при нажатии «Поделиться» (больше не включает ложный PiP)",
            "Ускорена загрузка и перемотка видео: встроенный чанковый загрузчик ExoPlayer обходит ограничение скорости CDN YouTube",
            "Меню выбора при открытии ссылок YouTube (NothingTube / Обычный YouTube), как в AyuGram",
            "Пружинные плавные анимации для переключения вкладок, меню плеера и уведомлений"
        )
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xF5101016),
            border = BorderStroke(
                1.dp,
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NothingColors.Red.copy(alpha = 0.7f), NothingColors.Border))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NothingColors.Red))
                    Text(
                        text = "ОБНОВЛЕНО ДО v$appVersion",
                        color = NothingColors.Red,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Что нового в NothingTube",
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items.forEach { line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(NothingColors.Red)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = line,
                                color = NothingColors.TextSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 17.5.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp)
                ) {
                    Text(
                        text = "ОТЛИЧНО",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun YouTubeLinkChooserDialog(
    url: String,
    askEveryTime: Boolean,
    onToggleAsk: (Boolean) -> Unit,
    onOpenInNothingTube: () -> Unit,
    onOpenInOfficialYouTube: () -> Unit,
    onOpenAndroidLinkSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xF5101016),
            border = BorderStroke(
                1.dp,
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NothingColors.Red.copy(alpha = 0.7f), NothingColors.Border))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "ГДЕ ОТКРЫТЬ ССЫЛКУ?",
                    color = NothingColors.Red,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = url,
                    color = NothingColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                        .bounceClickable(scaleDown = 0.96f) { onOpenInNothingTube() }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "ОТКРЫТЬ В NOTHINGTUBE",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, CircleShape)
                        .bounceClickable(scaleDown = 0.96f) { onOpenInOfficialYouTube() }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "ОТКРЫТЬ В ОБЫЧНОМ YOUTUBE",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Спрашивать каждый раз",
                        color = NothingColors.White,
                        fontSize = 12.5.sp
                    )
                    Switch(
                        checked = askEveryTime,
                        onCheckedChange = onToggleAsk,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NothingColors.Red
                        )
                    )
                }
                Text(
                    text = "Настроить ссылки по умолчанию в Android →",
                    color = NothingColors.TextMuted,
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(onClick = onOpenAndroidLinkSettings)
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun LoginPromptCard(
    title: String,
    desc: String,
    onLogin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NothingColors.Surface.copy(alpha = if (NothingColors.isLightTheme) 1f else 0.94f),
        border = BorderStroke(0.7.dp, NothingColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title.lowercase().replaceFirstChar { it.uppercase() },
                color = NothingColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                letterSpacing = (-0.25).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = desc,
                color = NothingColors.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            NothingPillTag(text = "Войти в Google", accent = true, onClick = onLogin)
        }
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetry: () -> Unit,
    onDiagnostics: () -> Unit
) {
    val dpiState by com.nothingtube.app.data.DpiAutoReconnect.state.collectAsState()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NothingColors.Surface.copy(alpha = if (NothingColors.isLightTheme) 1f else 0.95f),
        border = BorderStroke(0.75.dp, if (dpiState.isReconnecting) Color(0x66FFB300) else NothingColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = if (dpiState.isReconnecting) "Подбираем рабочий обход" else "Не удалось загрузить ленту",
                color = NothingColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                letterSpacing = (-0.25).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (dpiState.isReconnecting && dpiState.statusText.isNotBlank()) dpiState.statusText else message,
                color = NothingColors.TextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
            if (!dpiState.isReconnecting && dpiState.statusText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = dpiState.statusText, color = Color(0xFF30D158), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                NothingPillTag(
                    text = if (dpiState.isReconnecting) "Подбираем..." else "Починить обход",
                    accent = true,
                    onClick = { com.nothingtube.app.data.DpiAutoReconnect.forceReconnectAndSwitchAsync() }
                )
                Text(
                    text = "Повторить",
                    color = NothingColors.TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )
                Text(
                    text = "Настройки",
                    color = NothingColors.TextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDiagnostics)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ModulePlaceholder(code: String, title: String, desc: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 28.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = NothingColors.Surface.copy(alpha = if (NothingColors.isLightTheme) 1f else 0.94f),
            border = BorderStroke(0.7.dp, NothingColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Red.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = NothingColors.Red,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = title.lowercase().replaceFirstChar { it.uppercase() },
                    color = NothingColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = desc,
                    color = NothingColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
