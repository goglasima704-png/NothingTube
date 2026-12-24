package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.schabi.newpipe.extractor.Page
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedActiveVideo(
    val video: VideoCardItem,
    val positionSec: Float,
    val minimized: Boolean
)

object AppSessionCache {
    private const val PREFS_NAME = "nothingtube_session_v1"
    private const val KEY_LAST_TAB = "last_tab"
    private const val KEY_LAST_CATEGORY = "last_category"
    private const val KEY_ACTIVE_VIDEO_JSON = "last_active_video_json"
    private const val KEY_LAST_SEEN_VERSION = "last_seen_version"

    @Volatile var restoredActiveVideo: SavedActiveVideo? = null
    @Volatile var lastActiveMinimized: Boolean = false

    @Volatile var hasShownSplash: Boolean = false
    @Volatile var selectedTab: String = "feed"
    @Volatile var selectedCategory: String = "РЕКОМЕНДАЦИИ"

    @Volatile var cachedCategory: String? = null
    @Volatile var cachedLoggedIn: Boolean? = null
    @Volatile var feedItems: List<VideoCardItem> = emptyList()
    @Volatile var feedNextPage: Page? = null
    @Volatile var feedContinuation: String? = null
    @Volatile var feedQuery: String = ""
    @Volatile var extraFeedItems: List<VideoCardItem> = emptyList()
    @Volatile var extraFeedStep: Int = 0
    @Volatile var extraFeedGoogleCont: String? = null
    @Volatile var feedScrollIndex: Int = 0
    @Volatile var feedScrollOffset: Int = 0

    @Volatile var globalShortsItems: List<VideoCardItem> = emptyList()
    @Volatile var globalShortsNextPage: Page? = null
    @Volatile var globalShortsQuery: String = "#shorts"
    @Volatile var globalShortsGoogleCont: String? = null

    @Volatile var notificationsList: List<NotificationEntry> = emptyList()
    @Volatile var lastNotifFetchMs: Long = 0L

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        try {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val tab = sp.getString(KEY_LAST_TAB, "feed") ?: "feed"
            selectedTab = if (tab in listOf("feed", "chats", "shorts", "downloads", "profile", "system")) tab else "feed"
            val cat = sp.getString(KEY_LAST_CATEGORY, "РЕКОМЕНДАЦИИ") ?: "РЕКОМЕНДАЦИИ"
            selectedCategory = if (cat in listOf("РЕКОМЕНДАЦИИ", "ТЕХНО", "МУЗЫКА", "ИГРЫ", "ДИЗАЙН")) cat else "РЕКОМЕНДАЦИИ"
            restoredActiveVideo = decodeActiveVideo(sp.getString(KEY_ACTIVE_VIDEO_JSON, null))
            lastActiveMinimized = restoredActiveVideo?.minimized ?: false
        } catch (_: Throwable) {
        }
    }

    fun consumeRestoredActiveVideo(): SavedActiveVideo? {
        val res = restoredActiveVideo
        restoredActiveVideo = null
        return res
    }

    fun saveActiveVideo(context: Context, video: VideoCardItem?, positionSec: Float, minimized: Boolean) {
        lastActiveMinimized = minimized
        try {
            val ed = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            if (video == null || video.url.isBlank()) {
                ed.remove(KEY_ACTIVE_VIDEO_JSON).apply()
                return
            }
            val obj = org.json.JSONObject().apply {
                put("id", video.id)
                put("url", video.url)
                put("title", video.title)
                put("channel", video.channel)
                put("avatarUrl", video.avatarUrl ?: "")
                put("thumbnailUrl", video.thumbnailUrl ?: "")
                put("durationText", video.durationText)
                put("metaText", video.metaText)
                put("isLive", video.isLive)
                put("channelUrl", video.channelUrl ?: "")
                put("isShort", video.isShort)
                put("posSec", positionSec.coerceAtLeast(0f).toDouble())
                put("minimized", minimized)
            }
            ed.putString(KEY_ACTIVE_VIDEO_JSON, obj.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    private fun decodeActiveVideo(raw: String?): SavedActiveVideo? {
        if (raw.isNullOrBlank()) return null
        return try {
            val o = org.json.JSONObject(raw)
            val url = o.optString("url", "").trim()
            if (url.isBlank()) return null
            if (url.startsWith("file://")) {
                val path = url.removePrefix("file://")
                if (!java.io.File(path).exists()) return null
            }
            val card = VideoCardItem(
                id = o.optString("id", url).ifBlank { url },
                url = url,
                title = o.optString("title", "Видео").ifBlank { "Видео" },
                channel = o.optString("channel", "YouTube").ifBlank { "YouTube" },
                avatarUrl = o.optString("avatarUrl", "").takeIf { it.isNotBlank() },
                thumbnailUrl = o.optString("thumbnailUrl", "").takeIf { it.isNotBlank() },
                durationText = o.optString("durationText", ""),
                metaText = o.optString("metaText", ""),
                isLive = o.optBoolean("isLive", false),
                channelUrl = o.optString("channelUrl", "").takeIf { it.isNotBlank() },
                isShort = o.optBoolean("isShort", false)
            )
            SavedActiveVideo(
                video = card,
                positionSec = o.optDouble("posSec", 0.0).toFloat().coerceAtLeast(0f),
                minimized = o.optBoolean("minimized", false)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun shouldShowWhatsNew(context: Context, currentVersion: String): Boolean {
        return try {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            sp.getString(KEY_LAST_SEEN_VERSION, null) != currentVersion
        } catch (_: Throwable) {
            false
        }
    }

    fun markWhatsNewSeen(context: Context, currentVersion: String) {
        try {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_SEEN_VERSION, currentVersion)
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun saveNavState(context: Context, tab: String, category: String) {
        selectedTab = tab
        selectedCategory = category
        try {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_TAB, tab)
                .putString(KEY_LAST_CATEGORY, category)
                .apply()
        } catch (_: Throwable) {
        }
    }
}

data class UsageStatsSnapshot(
    val totalAppSec: Long = 0L,
    val totalWatchSec: Long = 0L,
    val sponsorSavedSec: Long = 0L,
    val sponsorSkippedCount: Int = 0,
    val videosWatchedCount: Int = 0,
    val appLaunches: Int = 0,
    val firstUsedMs: Long = 0L,
    val activeDaysCount: Int = 1
)

object UsageStatsManager {
    private const val PREFS_NAME = "nothingtube_usage_stats_v1"
    private const val KEY_APP_SEC = "total_app_sec"
    private const val KEY_WATCH_SEC = "total_watch_sec"
    private const val KEY_SPONSOR_SEC = "sponsor_saved_sec"
    private const val KEY_SPONSOR_CNT = "sponsor_skipped_cnt"
    private const val KEY_VIDEOS_CNT = "videos_watched_cnt"
    private const val KEY_LAUNCHES = "app_launches"
    private const val KEY_FIRST_MS = "first_used_ms"
    private const val KEY_ACTIVE_DAYS = "active_days_cnt"
    private const val KEY_LAST_DAY = "last_active_day"

    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var sessionStartElapsedMs: Long = 0L
    @Volatile private var lastOpenedVideoKey: String? = null

    private val _stats = MutableStateFlow(UsageStatsSnapshot())
    val stats: StateFlow<UsageStatsSnapshot> = _stats.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val now = System.currentTimeMillis()
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
            val firstMs = sp.getLong(KEY_FIRST_MS, 0L).let { if (it <= 0L) now else it }
            val prevDay = sp.getString(KEY_LAST_DAY, "") ?: ""
            val prevDays = sp.getInt(KEY_ACTIVE_DAYS, 0)
            val activeDays = when {
                prevDays <= 0 -> 1
                prevDay != today -> prevDays + 1
                else -> prevDays
            }
            val launches = sp.getInt(KEY_LAUNCHES, 0) + 1
            val snap = UsageStatsSnapshot(
                totalAppSec = sp.getLong(KEY_APP_SEC, 0L),
                totalWatchSec = sp.getLong(KEY_WATCH_SEC, 0L),
                sponsorSavedSec = sp.getLong(KEY_SPONSOR_SEC, 0L),
                sponsorSkippedCount = sp.getInt(KEY_SPONSOR_CNT, 0),
                videosWatchedCount = sp.getInt(KEY_VIDEOS_CNT, 0),
                appLaunches = launches,
                firstUsedMs = firstMs,
                activeDaysCount = activeDays
            )
            _stats.value = snap
            sp.edit()
                .putLong(KEY_FIRST_MS, firstMs)
                .putInt(KEY_LAUNCHES, launches)
                .putInt(KEY_ACTIVE_DAYS, activeDays)
                .putString(KEY_LAST_DAY, today)
                .apply()
        }
    }

    fun onAppForeground() {
        if (sessionStartElapsedMs == 0L) {
            sessionStartElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    fun onAppBackground() {
        flushActiveSession(endSession = true)
    }

    @Synchronized
    fun flushActiveSession(endSession: Boolean = false) {
        val start = sessionStartElapsedMs
        if (start <= 0L) return
        val now = SystemClock.elapsedRealtime()
        val deltaSec = ((now - start) / 1000L).coerceIn(0L, 12L * 3600L)
        sessionStartElapsedMs = if (endSession) 0L else now
        if (deltaSec > 0L) {
            val next = _stats.value.copy(totalAppSec = _stats.value.totalAppSec + deltaSec)
            _stats.value = next
            prefs?.edit()?.putLong(KEY_APP_SEC, next.totalAppSec)?.apply()
        }
    }

    @Synchronized
    fun addWatchSeconds(sec: Long) {
        if (sec !in 1L..60L) return
        val next = _stats.value.copy(totalWatchSec = _stats.value.totalWatchSec + sec)
        _stats.value = next
        prefs?.edit()?.putLong(KEY_WATCH_SEC, next.totalWatchSec)?.apply()
    }

    @Synchronized
    fun recordVideoOpened(url: String) {
        val key = WatchHistoryManager.canonicalKey(url)
        if (key == lastOpenedVideoKey) return
        lastOpenedVideoKey = key
        val next = _stats.value.copy(videosWatchedCount = _stats.value.videosWatchedCount + 1)
        _stats.value = next
        prefs?.edit()?.putInt(KEY_VIDEOS_CNT, next.videosWatchedCount)?.apply()
    }

    @Synchronized
    fun recordSponsorSkip(durationSec: Float) {
        val saved = kotlin.math.round(durationSec).toLong().coerceIn(1L, 3600L)
        val cur = _stats.value
        val next = cur.copy(
            sponsorSavedSec = cur.sponsorSavedSec + saved,
            sponsorSkippedCount = cur.sponsorSkippedCount + 1
        )
        _stats.value = next
        prefs?.edit()
            ?.putLong(KEY_SPONSOR_SEC, next.sponsorSavedSec)
            ?.putInt(KEY_SPONSOR_CNT, next.sponsorSkippedCount)
            ?.apply()
    }

    @Synchronized
    fun resetStats() {
        val now = System.currentTimeMillis()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        lastOpenedVideoKey = null
        if (sessionStartElapsedMs > 0L) sessionStartElapsedMs = SystemClock.elapsedRealtime()
        val fresh = UsageStatsSnapshot(appLaunches = 1, firstUsedMs = now, activeDaysCount = 1)
        _stats.value = fresh
        prefs?.edit()
            ?.putLong(KEY_APP_SEC, 0L)
            ?.putLong(KEY_WATCH_SEC, 0L)
            ?.putLong(KEY_SPONSOR_SEC, 0L)
            ?.putInt(KEY_SPONSOR_CNT, 0)
            ?.putInt(KEY_VIDEOS_CNT, 0)
            ?.putInt(KEY_LAUNCHES, 1)
            ?.putLong(KEY_FIRST_MS, now)
            ?.putInt(KEY_ACTIVE_DAYS, 1)
            ?.putString(KEY_LAST_DAY, today)
            ?.apply()
        NetworkClient.log("Статистика использования сброшена")
    }

    fun formatDurationRu(totalSec: Long): String {
        val s = totalSec.coerceAtLeast(0L)
        val hrs = s / 3600L
        val mins = (s % 3600L) / 60L
        val remSec = s % 60L
        return when {
            hrs >= 24L -> "${hrs / 24L} д ${hrs % 24L} ч"
            hrs > 0L -> "${hrs} ч ${mins} мин"
            mins >= 10L -> "${mins} мин"
            mins > 0L -> "${mins} мин ${remSec} с"
            else -> "${remSec} сек"
        }
    }

    fun formatFirstDate(ms: Long): String {
        if (ms <= 0L) return "сегодня"
        return try {
            SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date(ms))
        } catch (_: Throwable) {
            "сегодня"
        }
    }
}

object DevModeManager {
    private const val PREFS_NAME = "nothingtube_dev_mode_v1"
    private const val KEY_PIN_HASH = "pin_hash"
    private const val KEY_UNLOCKED_HASH = "unlocked_pin_hash"
    private const val KEY_BETA_CHANNEL = "beta_update_channel"
    private const val KEY_DEV_OVERLAY = "dev_overlay"
    private const val KEY_FORCE_WEB = "force_web_player"
    private const val KEY_TURBO_SCROLL = "turbo_scroll"
    private const val KEY_SKIP_PROBE = "skip_stream_probe"
    private const val DEFAULT_PASS = "2026"
    private const val CLOUD_DEV_URL = "https://nothingtube-sync-default-rtdb.europe-west1.firebasedatabase.app/rooms/NT_DEV_CFG.json"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val devScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var prefs: SharedPreferences? = null

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _betaChannelEnabled = MutableStateFlow(false)
    val betaChannelEnabled: StateFlow<Boolean> = _betaChannelEnabled.asStateFlow()

    private val _cloudPinStatus = MutableStateFlow("Локально")
    val cloudPinStatus: StateFlow<String> = _cloudPinStatus.asStateFlow()

    private val _devOverlayEnabled = MutableStateFlow(false)
    val devOverlayEnabled: StateFlow<Boolean> = _devOverlayEnabled.asStateFlow()

    private val _forceWebPlayer = MutableStateFlow(false)
    val forceWebPlayer: StateFlow<Boolean> = _forceWebPlayer.asStateFlow()

    private val _turboScrollEnabled = MutableStateFlow(false)
    val turboScrollEnabled: StateFlow<Boolean> = _turboScrollEnabled.asStateFlow()

    private val _skipStreamProbe = MutableStateFlow(false)
    val skipStreamProbe: StateFlow<Boolean> = _skipStreamProbe.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            var storedPin = sp.getString(KEY_PIN_HASH, null)
            if (storedPin.isNullOrBlank()) {
                storedPin = hashPass(DEFAULT_PASS)
                sp.edit().putString(KEY_PIN_HASH, storedPin).apply()
            }
            val unlockedHash = sp.getString(KEY_UNLOCKED_HASH, null)
            _isUnlocked.value = !unlockedHash.isNullOrBlank() && unlockedHash == storedPin
            _betaChannelEnabled.value = sp.getBoolean(KEY_BETA_CHANNEL, false)
            _devOverlayEnabled.value = sp.getBoolean(KEY_DEV_OVERLAY, false)
            _forceWebPlayer.value = sp.getBoolean(KEY_FORCE_WEB, false)
            _turboScrollEnabled.value = sp.getBoolean(KEY_TURBO_SCROLL, false)
            _skipStreamProbe.value = sp.getBoolean(KEY_SKIP_PROBE, false)
        }
        syncCloudPasswordAsync()
    }

    fun syncCloudPasswordAsync() {
        devScope.launch {
            try {
                val req = Request.Builder()
                    .url(CLOUD_DEV_URL)
                    .header("Accept", "application/json")
                    .get()
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val raw = resp.body?.string()?.trim().orEmpty()
                    if (raw.startsWith("{")) {
                        val obj = JSONObject(raw)
                        val remoteHash = obj.optString("pinHash", "").trim()
                        if (remoteHash.length == 64) {
                            val sp = prefs
                            val prevUnlocked = sp?.getString(KEY_UNLOCKED_HASH, null)
                            sp?.edit()?.putString(KEY_PIN_HASH, remoteHash)?.apply()
                            if (!prevUnlocked.isNullOrBlank() && prevUnlocked != remoteHash) {
                                sp.edit().remove(KEY_UNLOCKED_HASH).apply()
                                _isUnlocked.value = false
                            }
                            _cloudPinStatus.value = "Облако синхронизировано"
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun verifyPassword(input: String): Boolean {
        val stored = prefs?.getString(KEY_PIN_HASH, null) ?: hashPass(DEFAULT_PASS)
        val inputHash = hashPass(input.trim())
        val ok = inputHash == stored
        if (ok) {
            _isUnlocked.value = true
            prefs?.edit()?.putString(KEY_UNLOCKED_HASH, inputHash)?.apply()
        }
        return ok
    }

    fun lockSession() {
        _isUnlocked.value = false
        prefs?.edit()?.remove(KEY_UNLOCKED_HASH)?.apply()
        NetworkClient.log("Dev: сессия заблокирована")
    }

    fun changePassword(newPass: String): Boolean {
        val clean = newPass.trim()
        if (clean.length < 4) return false
        val newHash = hashPass(clean)
        prefs?.edit()
            ?.putString(KEY_PIN_HASH, newHash)
            ?.putString(KEY_UNLOCKED_HASH, newHash)
            ?.apply()
        _isUnlocked.value = true
        NetworkClient.log("Пароль Dev-режима обновлён")
        return true
    }

    suspend fun changePasswordGlobal(newPass: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = newPass.trim()
        if (clean.length < 4) return@withContext Result.failure(IllegalArgumentException("Минимум 4 символа"))
        val newHash = hashPass(clean)
        prefs?.edit()
            ?.putString(KEY_PIN_HASH, newHash)
            ?.putString(KEY_UNLOCKED_HASH, newHash)
            ?.apply()
        _isUnlocked.value = true
        try {
            val body = JSONObject().apply {
                put("pinHash", newHash)
                put("updatedAt", System.currentTimeMillis())
            }
            val req = Request.Builder()
                .url(CLOUD_DEV_URL)
                .put(body.toString().toRequestBody(JSON_MEDIA))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .build()
            NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    _cloudPinStatus.value = "Локально (HTTP ${resp.code})"
                    return@withContext Result.failure(IllegalStateException("Сохранён локально, но Firebase HTTP ${resp.code}"))
                }
            }
            _cloudPinStatus.value = "Облако обновлено"
            NetworkClient.log("Dev: глобальный пароль обновлён в Firebase")
            Result.success("Пароль обновлён глобально у всех пользователей")
        } catch (t: Throwable) {
            _cloudPinStatus.value = "Локально (нет сети)"
            Result.failure(IllegalStateException("Сохранён локально, ошибка облака: ${t.javaClass.simpleName}"))
        }
    }

    fun setBetaChannelEnabled(enabled: Boolean) {
        _betaChannelEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_BETA_CHANNEL, enabled)?.apply()
        NetworkClient.log("Канал обновлений: ${if (enabled) "BETA (микрообновления)" else "STABLE (только крупные)"}")
    }

    fun setDevOverlayEnabled(enabled: Boolean) {
        _devOverlayEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_DEV_OVERLAY, enabled)?.apply()
    }

    fun setForceWebPlayer(enabled: Boolean) {
        _forceWebPlayer.value = enabled
        prefs?.edit()?.putBoolean(KEY_FORCE_WEB, enabled)?.apply()
        NetworkClient.log("Dev: принудительный WebView = ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setTurboScrollEnabled(enabled: Boolean) {
        _turboScrollEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_TURBO_SCROLL, enabled)?.apply()
        NetworkClient.log("Dev: турбо-прокрутка = ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setSkipStreamProbe(enabled: Boolean) {
        _skipStreamProbe.value = enabled
        prefs?.edit()?.putBoolean(KEY_SKIP_PROBE, enabled)?.apply()
        NetworkClient.log("Dev: пропуск проверки потоков = ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    private fun hashPass(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("$raw:nothingtube_dev_v1".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
