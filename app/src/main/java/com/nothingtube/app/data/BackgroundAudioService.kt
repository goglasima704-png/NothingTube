package com.nothingtube.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.nothingtube.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.Request

class BackgroundAudioService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var mediaSession: MediaSession? = null
    private var isForegroundNow: Boolean = false

    private var curTitle: String = "NothingTube • В дороге"
    private var curChannel: String = "Фоновое воспроизведение"
    private var curPlaying: Boolean = true
    private var curPositionMs: Long = 0L
    private var curDurationMs: Long = 0L
    private var curThumbUrl: String? = null
    private var curThumbBitmap: Bitmap? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isServiceAlive = true
        pendingStart = false
        ensureChannel()
        acquireLocks()
        initMediaSession()
        try {
            startForegroundCompat(buildNotification())
            isForegroundNow = true
        } catch (t: Throwable) {
            CrashBugTracker.recordNonFatal("BackgroundAudioService.onCreate", t)
        }
    }

    private fun initMediaSession() {
        if (mediaSession != null) return
        mediaSession = MediaSession(this, "NothingTubeRoadMode").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (!curPlaying) {
                        curPlaying = true
                        mainHandler.post { onTogglePlayCallback?.invoke() }
                        syncSessionAndNotification()
                    }
                }
                override fun onPause() {
                    if (curPlaying) {
                        curPlaying = false
                        mainHandler.post { onTogglePlayCallback?.invoke() }
                        syncSessionAndNotification()
                    }
                }
                override fun onRewind() {
                    mainHandler.post { onSeekByCallback?.invoke(-15f) }
                }
                override fun onFastForward() {
                    mainHandler.post { onSeekByCallback?.invoke(15f) }
                }
                override fun onStop() {
                    mainHandler.post { onStopCallback?.invoke() }
                    stopForegroundCompat()
                    stopSelf()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        acquireLocks()
        initMediaSession()
        if (!isForegroundNow) {
            try {
                startForegroundCompat(buildNotification())
                isForegroundNow = true
            } catch (t: Throwable) {
                CrashBugTracker.recordNonFatal("BackgroundAudioService.startFg", t)
            }
        }
        if (stopWhenStarted || intent?.action == ACTION_STOP) {
            stopWhenStarted = false
            if (intent?.action == ACTION_STOP) {
                mainHandler.post { onStopCallback?.invoke() }
            }
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_TOGGLE -> {
                curPlaying = !curPlaying
                mainHandler.post { onTogglePlayCallback?.invoke() }
                syncSessionAndNotification()
                return START_STICKY
            }
            ACTION_REWIND -> {
                mainHandler.post { onSeekByCallback?.invoke(-15f) }
                return START_STICKY
            }
            ACTION_FORWARD -> {
                mainHandler.post { onSeekByCallback?.invoke(15f) }
                return START_STICKY
            }
            else -> {
                intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }?.let { curTitle = it }
                intent?.getStringExtra(EXTRA_CHANNEL)?.takeIf { it.isNotBlank() }?.let { curChannel = it }
                if (intent?.hasExtra(EXTRA_PLAYING) == true) {
                    curPlaying = intent.getBooleanExtra(EXTRA_PLAYING, true)
                }
                if (intent?.hasExtra(EXTRA_POSITION_MS) == true) {
                    curPositionMs = intent.getLongExtra(EXTRA_POSITION_MS, curPositionMs).coerceAtLeast(0L)
                }
                if (intent?.hasExtra(EXTRA_DURATION_MS) == true) {
                    curDurationMs = intent.getLongExtra(EXTRA_DURATION_MS, curDurationMs).coerceAtLeast(0L)
                }
                val newThumb = intent?.getStringExtra(EXTRA_THUMB_URL)?.takeIf { it.isNotBlank() }
                if (newThumb != null && newThumb != curThumbUrl) {
                    curThumbUrl = newThumb
                    curThumbBitmap = null
                    loadCoverAsync(newThumb)
                }
                syncSessionAndNotification()
            }
        }
        return START_STICKY
    }

    private fun loadCoverAsync(url: String) {
        serviceScope.launch {
            try {
                val req = Request.Builder().url(url).get().build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val bytes = resp.body?.bytes() ?: return@use
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use
                    if (curThumbUrl == url) {
                        curThumbBitmap = bmp
                        mainHandler.post { syncSessionAndNotification() }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    override fun onDestroy() {
        isServiceAlive = false
        pendingStart = false
        stopWhenStarted = false
        isForegroundNow = false
        serviceScope.cancel()
        try {
            mediaSession?.isActive = false
            mediaSession?.release()
        } catch (_: Throwable) {
        }
        mediaSession = null
        releaseLocks()
        super.onDestroy()
    }

    private fun acquireLocks() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NothingTube::RoadModeAudio")
                    .apply { setReferenceCounted(false) }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(4L * 60L * 60L * 1000L)
            }
        } catch (_: Throwable) {
        }
        try {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(mode, "NothingTube::RoadModeWifi")
                    ?.apply { setReferenceCounted(false) }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        } catch (_: Throwable) {
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Throwable) {
        }
        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Throwable) {
        }
        wakeLock = null
        wifiLock = null
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        isForegroundNow = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun updateMediaSessionState() {
        val ms = mediaSession ?: return
        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, curTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, curChannel)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "NothingTube")
        if (curDurationMs > 0L) {
            metaBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, curDurationMs)
        }
        curThumbBitmap?.let { bmp ->
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp)
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, bmp)
        }
        ms.setMetadata(metaBuilder.build())

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_REWIND or
            PlaybackState.ACTION_FAST_FORWARD or
            PlaybackState.ACTION_STOP
        val state = if (curPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        ms.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(state, curPositionMs, if (curPlaying) 1f else 0f)
                .build()
        )
    }

    private fun syncSessionAndNotification() {
        updateMediaSessionState()
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildNotification())
        } catch (_: Throwable) {
        }
    }

    private fun serviceActionIntent(action: String, reqCode: Int): PendingIntent {
        val i = Intent(this, BackgroundAudioService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            reqCode,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAppIntent(): PendingIntent {
        val i = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            10,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(): Notification {
        val playLabel = if (curPlaying) "Пауза" else "Играть"
        val playIconRes = if (curPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val mediaStyle = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { mediaStyle.setMediaSession(it) }

        builder
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle(curTitle)
            .setContentText(curChannel)
            .setSubText("Фоновый звук")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent())
            .setStyle(mediaStyle)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_rew),
                    "-15с",
                    serviceActionIntent(ACTION_REWIND, 1)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, playIconRes),
                    playLabel,
                    serviceActionIntent(ACTION_TOGGLE, 2)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_ff),
                    "+15с",
                    serviceActionIntent(ACTION_FORWARD, 3)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "Закрыть",
                    serviceActionIntent(ACTION_STOP, 4)
                ).build()
            )

        curThumbBitmap?.let { builder.setLargeIcon(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Фоновое воспроизведение",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Медиаплеер фонового воспроизведения с обложкой"
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "nothingtube_road_media_v2"
        private const val NOTIF_ID = 1099
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_CHANNEL = "extra_channel"
        private const val EXTRA_PLAYING = "extra_playing"
        private const val EXTRA_THUMB_URL = "extra_thumb_url"
        private const val EXTRA_POSITION_MS = "extra_pos_ms"
        private const val EXTRA_DURATION_MS = "extra_dur_ms"
        private const val ACTION_TOGGLE = "com.nothingtube.ROAD_TOGGLE"
        private const val ACTION_REWIND = "com.nothingtube.ROAD_REWIND"
        private const val ACTION_FORWARD = "com.nothingtube.ROAD_FORWARD"
        private const val ACTION_STOP = "com.nothingtube.ROAD_STOP"

        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile private var isServiceAlive: Boolean = false
        @Volatile private var pendingStart: Boolean = false
        @Volatile private var stopWhenStarted: Boolean = false
        @Volatile private var onTogglePlayCallback: (() -> Unit)? = null
        @Volatile private var onSeekByCallback: ((Float) -> Unit)? = null
        @Volatile private var onStopCallback: (() -> Unit)? = null

        fun bindControls(
            onTogglePlay: () -> Unit,
            onSeekBy: (Float) -> Unit,
            onStop: () -> Unit
        ) {
            onTogglePlayCallback = onTogglePlay
            onSeekByCallback = onSeekBy
            onStopCallback = onStop
        }

        fun clearControls() {
            onTogglePlayCallback = null
            onSeekByCallback = null
            onStopCallback = null
        }

        fun startOrUpdate(
            context: Context,
            title: String,
            channel: String,
            isPlaying: Boolean,
            thumbnailUrl: String? = null,
            positionMs: Long = 0L,
            durationMs: Long = 0L
        ) {
            val appCtx = context.applicationContext
            stopWhenStarted = false
            try {
                val i = Intent(appCtx, BackgroundAudioService::class.java).apply {
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_CHANNEL, channel)
                    putExtra(EXTRA_PLAYING, isPlaying)
                    if (!thumbnailUrl.isNullOrBlank()) putExtra(EXTRA_THUMB_URL, thumbnailUrl)
                    putExtra(EXTRA_POSITION_MS, positionMs)
                    putExtra(EXTRA_DURATION_MS, durationMs)
                }
                if (isServiceAlive) {
                    appCtx.startService(i)
                } else if (!pendingStart) {
                    pendingStart = true
                    ContextCompat.startForegroundService(appCtx, i)
                }
            } catch (t: Throwable) {
                pendingStart = false
                NetworkClient.log("Фоновый звук: ${t.javaClass.simpleName}")
                CrashBugTracker.recordNonFatal("BackgroundAudioService.start", t)
            }
        }

        fun stop(context: Context) {
            clearControls()
            if (pendingStart && !isServiceAlive) {
                stopWhenStarted = true
                return
            }
            if (!isServiceAlive) return
            val appCtx = context.applicationContext
            try {
                val stopIntent = Intent(appCtx, BackgroundAudioService::class.java).apply {
                    action = ACTION_STOP
                }
                appCtx.startService(stopIntent)
            } catch (_: Throwable) {
                try {
                    appCtx.stopService(Intent(appCtx, BackgroundAudioService::class.java))
                } catch (_: Throwable) {
                }
            }
        }
    }
}
