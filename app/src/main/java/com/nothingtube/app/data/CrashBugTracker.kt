package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BugReportEntry(
    val id: String,
    val timestampMs: Long,
    val level: String,
    val tag: String,
    val message: String,
    val stackTrace: String,
    val breadcrumbs: List<String>,
    val deviceInfo: String,
    val synced: Boolean = false
)

object CrashBugTracker {
    private const val PREFS_NAME = "nothingtube_bug_tracker_v1"
    private const val KEY_REPORTS = "bug_reports_json"
    private const val KEY_CLOUD_SYNC = "bug_cloud_sync_enabled"
    private const val DB_BASE_URL = "https://nothingtube-sync-default-rtdb.europe-west1.firebasedatabase.app"
    private const val MAX_REPORTS = 30
    private const val MAX_BREADCRUMBS = 40
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val timeFmt = SimpleDateFormat("dd.MM HH:mm:ss", Locale.US)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var appVersionName: String = "2.0.3"
    @Volatile private var lastIssueKey: String = ""
    @Volatile private var lastIssueMs: Long = 0L
    @Volatile private var installedHandler = false

    private val crumbs = ArrayDeque<String>()

    private val _reports = MutableStateFlow<List<BugReportEntry>>(emptyList())
    val reports: StateFlow<List<BugReportEntry>> = _reports.asStateFlow()

    private val _cloudSyncEnabled = MutableStateFlow(true)
    val cloudSyncEnabled: StateFlow<Boolean> = _cloudSyncEnabled.asStateFlow()

    fun init(context: Context): String? {
        val appCtx = context.applicationContext
        appVersionName = try {
            appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).versionName ?: "2.0.3"
        } catch (_: Throwable) {
            "2.0.3"
        }
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _cloudSyncEnabled.value = sp.getBoolean(KEY_CLOUD_SYNC, true)
        val loaded = decodeReports(sp.getString(KEY_REPORTS, null))
        _reports.value = loaded

        var pendingCrashText: String? = null
        val crashFile = File(appCtx.filesDir, "last_crash.txt")
        if (crashFile.exists()) {
            val raw = try { crashFile.readText() } catch (_: Throwable) { "" }
            crashFile.delete()
            if (raw.isNotBlank()) {
                pendingCrashText = raw
                val alreadyLogged = loaded.any { it.level == "CRASH" && System.currentTimeMillis() - it.timestampMs < 60_000L && raw.startsWith(it.stackTrace.take(80)) }
                if (!alreadyLogged) {
                    val firstLine = raw.lineSequence().drop(1).firstOrNull()?.trim().orEmpty().ifBlank { "Необработанный вылет" }
                    addEntryInternal(
                        level = "CRASH",
                        tag = "Crash",
                        message = firstLine.take(180),
                        stackTrace = raw.take(4000),
                        syncNow = true
                    )
                }
            }
        }

        syncUnsentReports()
        installUncaughtHandler(appCtx)
        breadcrumb("Старт приложения v$appVersionName")
        return pendingCrashText
    }

    private fun installUncaughtHandler(appCtx: Context) {
        if (installedHandler) return
        installedHandler = true
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = "Thread: ${thread.name}\n" + Log.getStackTraceString(throwable)
                File(appCtx.filesDir, "last_crash.txt").writeText(trace)
                val entry = BugReportEntry(
                    id = "cr_${System.currentTimeMillis()}",
                    timestampMs = System.currentTimeMillis(),
                    level = "CRASH",
                    tag = throwable.javaClass.simpleName,
                    message = (throwable.message ?: throwable.javaClass.simpleName).take(180),
                    stackTrace = trace.take(4000),
                    breadcrumbs = snapshotBreadcrumbs(),
                    deviceInfo = buildDeviceInfo(),
                    synced = false
                )
                val updated = (listOf(entry) + _reports.value).take(MAX_REPORTS)
                _reports.value = updated
                prefs?.edit()?.putString(KEY_REPORTS, encodeReports(updated))?.commit()
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    fun breadcrumb(event: String) {
        val clean = event.trim().take(120)
        if (clean.isBlank()) return
        val ts = timeFmt.format(Date())
        synchronized(crumbs) {
            crumbs.addLast("[$ts] $clean")
            while (crumbs.size > MAX_BREADCRUMBS) crumbs.removeFirst()
        }
    }

    fun recordNonFatal(tag: String, throwable: Throwable, extra: String = "") {
        val msg = buildString {
            append(throwable.javaClass.simpleName)
            val m = throwable.message?.trim().orEmpty()
            if (m.isNotBlank()) append(": ").append(m)
            if (extra.isNotBlank()) append(" [").append(extra.take(60)).append("]")
        }.take(200)
        recordIssue(tag = tag, message = msg, level = "ERROR", stackTrace = Log.getStackTraceString(throwable).take(3200))
    }

    fun recordIssue(tag: String, message: String, level: String = "WARN", stackTrace: String = "") {
        val now = System.currentTimeMillis()
        val key = "$level|$tag|${message.take(70)}"
        if (key == lastIssueKey && now - lastIssueMs < 10_000L) return
        lastIssueKey = key
        lastIssueMs = now
        addEntryInternal(level = level, tag = tag, message = message.take(200), stackTrace = stackTrace.take(3200), syncNow = level != "WARN")
    }

    fun sendTestReport() {
        breadcrumb("Тест трекера ошибок")
        addEntryInternal(
            level = "TEST",
            tag = "Diagnostics",
            message = "Тестовый отчёт NothingTube v$appVersionName",
            stackTrace = "Проверка локального журнала и облачной синхронизации Firebase",
            syncNow = true
        )
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        _cloudSyncEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_CLOUD_SYNC, enabled)?.apply()
        if (enabled) syncUnsentReports()
    }

    fun clearAll() {
        _reports.value = emptyList()
        prefs?.edit()?.remove(KEY_REPORTS)?.apply()
    }

    fun formatReportForCopy(e: BugReportEntry): String = buildString {
        appendLine("=== NothingTube Bug Report ===")
        appendLine("Время: ${timeFmt.format(Date(e.timestampMs))}")
        appendLine("Уровень: ${e.level} | Модуль: ${e.tag}")
        appendLine("Устройство: ${e.deviceInfo}")
        appendLine("Ошибка: ${e.message}")
        if (e.breadcrumbs.isNotEmpty()) {
            appendLine("--- Последние действия ---")
            e.breadcrumbs.takeLast(15).forEach { appendLine(it) }
        }
        if (e.stackTrace.isNotBlank()) {
            appendLine("--- Стектрейс ---")
            appendLine(e.stackTrace)
        }
    }

    fun formatAllReportsForCopy(): String {
        val list = _reports.value
        if (list.isEmpty()) return "Отчётов об ошибках нет (NothingTube v$appVersionName)"
        return list.take(10).joinToString("\n\n") { formatReportForCopy(it) }
    }

    private fun addEntryInternal(level: String, tag: String, message: String, stackTrace: String, syncNow: Boolean) {
        val entry = BugReportEntry(
            id = "bg_${System.currentTimeMillis()}_${(100..999).random()}",
            timestampMs = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = message,
            stackTrace = stackTrace,
            breadcrumbs = snapshotBreadcrumbs(),
            deviceInfo = buildDeviceInfo(),
            synced = false
        )
        val updated = (listOf(entry) + _reports.value).take(MAX_REPORTS)
        _reports.value = updated
        prefs?.edit()?.putString(KEY_REPORTS, encodeReports(updated))?.apply()
        if (syncNow && _cloudSyncEnabled.value) {
            pushSingleToCloud(entry)
        }
    }

    private fun syncUnsentReports() {
        if (!_cloudSyncEnabled.value) return
        val unsent = _reports.value.filter { !it.synced && (it.level == "CRASH" || it.level == "ERROR") }.take(5)
        unsent.forEach { pushSingleToCloud(it) }
    }

    private fun pushSingleToCloud(entry: BugReportEntry) {
        scope.launch {
            try {
                val body = JSONObject().apply {
                    put("id", entry.id)
                    put("ts", entry.timestampMs)
                    put("level", entry.level)
                    put("tag", entry.tag)
                    put("message", entry.message)
                    put("device", entry.deviceInfo)
                    put("stack", entry.stackTrace.take(2500))
                    put("crumbs", JSONArray(entry.breadcrumbs.takeLast(15)))
                }
                val req = Request.Builder()
                    .url("$DB_BASE_URL/rooms/NT_BUGS/${entry.id}.json")
                    .put(body.toString().toRequestBody(JSON_MEDIA))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .build()
                NetworkClient.probeHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val updated = _reports.value.map { if (it.id == entry.id) it.copy(synced = true) else it }
                        _reports.value = updated
                        prefs?.edit()?.putString(KEY_REPORTS, encodeReports(updated))?.apply()
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun snapshotBreadcrumbs(): List<String> = synchronized(crumbs) { crumbs.toList() }

    private fun buildDeviceInfo(): String {
        val lite = if (AppSettings.liteModeEnabled.value) "Lite" else "Full"
        return "v$appVersionName | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL} | $lite"
    }

    private fun encodeReports(list: List<BugReportEntry>): String {
        val arr = JSONArray()
        for (e in list) {
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("ts", e.timestampMs)
                    put("level", e.level)
                    put("tag", e.tag)
                    put("msg", e.message)
                    put("stack", e.stackTrace)
                    put("crumbs", JSONArray(e.breadcrumbs))
                    put("dev", e.deviceInfo)
                    put("synced", e.synced)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeReports(raw: String?): List<BugReportEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<BugReportEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cArr = o.optJSONArray("crumbs")
                val cList = ArrayList<String>()
                if (cArr != null) {
                    for (j in 0 until cArr.length()) {
                        cArr.optString(j).takeIf { it.isNotBlank() }?.let { cList.add(it) }
                    }
                }
                out.add(
                    BugReportEntry(
                        id = o.optString("id", "r_$i"),
                        timestampMs = o.optLong("ts", 0L),
                        level = o.optString("level", "ERROR"),
                        tag = o.optString("tag", "App"),
                        message = o.optString("msg", ""),
                        stackTrace = o.optString("stack", ""),
                        breadcrumbs = cList,
                        deviceInfo = o.optString("dev", ""),
                        synced = o.optBoolean("synced", false)
                    )
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
