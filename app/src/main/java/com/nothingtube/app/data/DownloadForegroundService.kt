package com.nothingtube.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.nothingtube.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var observerJob: Job? = null
    private val notifiedFinishedIds = HashSet<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels()
        val currentActive = VideoDownloadManager.tasks.value.firstOrNull { !it.isError && it.progress < 100 }
        val initial = buildProgressNotification(
            title = currentActive?.let { "${it.title} [${it.quality}]" } ?: "NothingTube • Загрузка",
            text = currentActive?.status ?: "Подготовка фоновой загрузки...",
            progress = currentActive?.progress?.coerceIn(0, 100) ?: 0,
            indeterminate = (currentActive?.progress ?: 0) <= 1
        )
        startForegroundCompat(initial)

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                VideoDownloadManager.tasks.collect { tasks ->
                    val active = tasks.filter { !it.isError && it.progress < 100 }
                    val finished = tasks.filter { it.progress >= 100 || it.isError }

                    for (doneTask in finished) {
                        if (notifiedFinishedIds.add(doneTask.id)) {
                            postResultNotification(nm, doneTask)
                        }
                    }

                    if (active.isEmpty()) {
                        stopForegroundCompat()
                        stopSelf()
                        return@collect
                    }

                    val primary = active.first()
                    val title = if (active.size > 1) {
                        "${primary.title} (+${active.size - 1})"
                    } else {
                        "${primary.title} [${primary.quality}]"
                    }
                    val text = buildString {
                        append(primary.status)
                        if (primary.etaText.isNotBlank()) {
                            append(" • ")
                            append(primary.etaText)
                        }
                    }
                    val notif = buildProgressNotification(
                        title = title,
                        text = text,
                        progress = primary.progress.coerceIn(0, 100),
                        indeterminate = primary.progress <= 1
                    )
                    nm.notify(PROGRESS_NOTIF_ID, notif)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        observerJob?.cancel()
        observerJob = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PROGRESS_NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(PROGRESS_NOTIF_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(this, 0, intent, flags)
    }

    private fun buildProgressNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setProgress(100, progress, indeterminate)
            .setContentIntent(openAppIntent())
            .build()
    }

    private fun postResultNotification(nm: NotificationManager, task: ActiveDownloadTask) {
        val title = if (task.isError) "Ошибка загрузки" else "Видео скачано"
        val text = if (task.isError) {
            "${task.title}: ${task.status}"
        } else {
            "${task.title} [${task.quality}] • ${task.status}"
        }
        val notif = NotificationCompat.Builder(this, CHANNEL_DONE)
            .setSmallIcon(
                if (task.isError) android.R.drawable.stat_notify_error
                else android.R.drawable.stat_sys_download_done
            )
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent())
            .build()
        val notifId = (task.id.hashCode() and 0x7FFFFFFF).coerceAtLeast(2000)
        nm.notify(notifId, notif)
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_PROGRESS) == null) {
                val ch = NotificationChannel(
                    CHANNEL_PROGRESS,
                    "Фоновые загрузки",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Прогресс и остаток времени скачивания видео"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
            if (nm.getNotificationChannel(CHANNEL_DONE) == null) {
                val ch = NotificationChannel(
                    CHANNEL_DONE,
                    "Завершённые загрузки",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Уведомления о скачанных видео"
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    companion object {
        private const val CHANNEL_PROGRESS = "nothingtube_dl_progress_v2"
        private const val CHANNEL_DONE = "nothingtube_dl_done"
        private const val PROGRESS_NOTIF_ID = 1042

        fun start(context: Context) {
            try {
                val intent = Intent(context.applicationContext, DownloadForegroundService::class.java)
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (t: Throwable) {
                NetworkClient.log("Сервис загрузки: ${t.javaClass.simpleName}")
            }
        }
    }
}
