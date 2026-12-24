package com.nothingtube.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class ReleaseDownloadStat(
    val tagName: String,
    val downloads: Long,
    val publishedAt: String
)

data class ClientAudienceStats(
    val totalDownloads: Long = 0L,
    val latestTag: String = "",
    val latestDownloads: Long = 0L,
    val releasesCount: Int = 0,
    val stars: Int = 0,
    val forks: Int = 0,
    val recentReleases: List<ReleaseDownloadStat> = emptyList(),
    val fetchedAtMs: Long = 0L
)

data class UpdateReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val apkUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long,
    val htmlUrl: String,
    val publishedAt: String,
    val isPrerelease: Boolean = false
)

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val availableRelease: UpdateReleaseInfo? = null,
    val showDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val needsInstallPermission: Boolean = false
)

object AppUpdater {
    private const val REPO_OWNER = "goglasima704-png"
    private const val REPO_NAME = "NothingTube"
    private const val LATEST_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=12"
    private const val PREFS_NAME = "nothingtube_updater_v1"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_SKIPPED_TAG = "skipped_tag"
    private const val AUTO_CHECK_INTERVAL_MS = 4L * 60L * 60L * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var activeCall: Call? = null
    @Volatile private var downloadJob: Job? = null

    private val _state = MutableStateFlow(UpdaterUiState())
    val state: StateFlow<UpdaterUiState> = _state.asStateFlow()

    fun getCurrentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.1.0"
        } catch (_: Throwable) {
            "2.1.0"
        }
    }

    fun openUpdateDialog() {
        if (_state.value.availableRelease != null) {
            _state.value = _state.value.copy(showDialog = true, errorMessage = null)
        }
    }

    fun dismissDialog() {
        _state.value = _state.value.copy(showDialog = false, needsInstallPermission = false)
    }

    fun cleanupOldApks(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            try {
                val currentVer = getCurrentVersionName(appCtx)
                val dir = File(appCtx.cacheDir, "updates")
                if (!dir.exists() || !dir.isDirectory) return@launch
                dir.listFiles()?.forEach { f ->
                    if (!f.isFile) return@forEach
                    if (f.name.endsWith(".part") && !_state.value.isDownloading) {
                        f.delete()
                    } else if (f.name.startsWith("NothingTube_") && f.name.endsWith(".apk")) {
                        val tag = f.name.removePrefix("NothingTube_").removeSuffix(".apk")
                        if (compareVersions(tag, currentVer) <= 0) {
                            f.delete()
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun onAppResumed(context: Context) {
        val st = _state.value
        if (st.needsInstallPermission && !st.downloadedApkPath.isNullOrBlank()) {
            try {
                if (context.packageManager.canRequestPackageInstalls()) {
                    installDownloadedApk(context)
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun skipCurrentRelease(context: Context) {
        val tag = _state.value.availableRelease?.tagName ?: return
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIPPED_TAG, tag)
            .apply()
        _state.value = _state.value.copy(showDialog = false)
    }

    fun clearSkippedRelease(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SKIPPED_TAG)
            .remove(KEY_LAST_CHECK_MS)
            .apply()
        NetworkClient.log("Пропуск обновлений сброшен")
    }

    fun isBetaTag(tag: String): Boolean {
        val low = tag.trim().lowercase(Locale.US)
        return low.contains("-beta") ||
            low.contains("-test") ||
            low.contains("-rc") ||
            low.contains("-alpha") ||
            low.contains("-dev") ||
            Regex("\\d+[a-z]$").containsMatchIn(low)
    }

    fun cancelDownload() {
        try {
            activeCall?.cancel()
        } catch (_: Throwable) {
        }
        activeCall = null
        downloadJob?.cancel()
        downloadJob = null
        _state.value = _state.value.copy(
            isDownloading = false,
            downloadProgress = 0f,
            downloadedBytes = 0L,
            statusMessage = "Загрузка отменена"
        )
    }

    fun checkForUpdates(context: Context, manual: Boolean) {
        if (_state.value.isChecking || _state.value.isDownloading) return
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!manual) {
            val last = sp.getLong(KEY_LAST_CHECK_MS, 0L)
            if (now - last < AUTO_CHECK_INTERVAL_MS && _state.value.availableRelease == null) {
                return
            }
        }

        _state.value = _state.value.copy(
            isChecking = true,
            errorMessage = null,
            statusMessage = if (manual) "Проверка обновлений на GitHub..." else _state.value.statusMessage
        )

        scope.launch {
            try {
                val currentVer = getCurrentVersionName(appCtx)
                val release = fetchLatestRelease()
                sp.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

                if (release == null) {
                    _state.value = _state.value.copy(
                        isChecking = false,
                        statusMessage = if (manual) "На GitHub пока нет опубликованных релизов" else null
                    )
                    return@launch
                }

                val isNewer = compareVersions(release.tagName, currentVer) > 0
                if (isNewer) {
                    val skippedTag = sp.getString(KEY_SKIPPED_TAG, null)
                    val cachedApk = findCachedApk(appCtx, release.tagName)
                    val shouldOpen = manual || skippedTag != release.tagName
                    NetworkClient.log("Найдено обновление: ${release.tagName} (текущая v$currentVer)")
                    _state.value = _state.value.copy(
                        isChecking = false,
                        availableRelease = release,
                        showDialog = shouldOpen,
                        downloadedApkPath = cachedApk?.absolutePath,
                        statusMessage = "Доступна версия ${release.tagName}",
                        errorMessage = null
                    )
                } else {
                    _state.value = _state.value.copy(
                        isChecking = false,
                        availableRelease = null,
                        showDialog = false,
                        statusMessage = if (manual) "Установлена последняя версия (v$currentVer)" else null,
                        errorMessage = null
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                NetworkClient.log("Проверка обновлений: ${t.javaClass.simpleName}")
                _state.value = _state.value.copy(
                    isChecking = false,
                    errorMessage = if (manual) "Не удалось проверить обновления: ${t.message ?: t.javaClass.simpleName}" else null,
                    statusMessage = if (manual) null else _state.value.statusMessage
                )
            }
        }
    }

    fun startDownloadAndInstall(context: Context) {
        val release = _state.value.availableRelease ?: return
        val apkUrl = release.apkUrl
        if (apkUrl.isNullOrBlank()) {
            openReleasePage(context, release.htmlUrl)
            return
        }
        if (_state.value.isDownloading) return

        val appCtx = context.applicationContext
        val existing = findCachedApk(appCtx, release.tagName)
        if (existing != null && (release.apkSizeBytes <= 0L || existing.length() == release.apkSizeBytes)) {
            _state.value = _state.value.copy(downloadedApkPath = existing.absolutePath)
            triggerInstall(context, existing)
            return
        }

        _state.value = _state.value.copy(
            isDownloading = true,
            downloadProgress = 0f,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
            errorMessage = null,
            needsInstallPermission = false,
            statusMessage = "Скачивание ${release.tagName}..."
        )

        downloadJob = scope.launch {
            val dir = File(appCtx.cacheDir, "updates").apply { if (!exists()) mkdirs() }
            dir.listFiles()?.forEach { old ->
                if (old.isFile) old.delete()
            }
            val safeTag = release.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val partFile = File(dir, "NothingTube_$safeTag.apk.part")
            val finalFile = File(dir, "NothingTube_$safeTag.apk")

            try {
                val req = Request.Builder()
                    .url(apkUrl)
                    .header("User-Agent", "NothingTube-Updater")
                    .header("Accept", "application/octet-stream")
                    .get()
                    .build()
                val call = NetworkClient.streamingHttpClient.newCall(req)
                activeCall = call

                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    val body = resp.body ?: throw IllegalStateException("Пустой ответ сервера")
                    val total = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                    val buf = ByteArray(128 * 1024)
                    var done = 0L
                    var lastEmitMs = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                output.write(buf, 0, n)
                                done += n
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 100L || (total > 0L && done >= total)) {
                                    lastEmitMs = now
                                    val prog = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                    _state.value = _state.value.copy(
                                        downloadProgress = prog,
                                        downloadedBytes = done,
                                        totalBytes = total
                                    )
                                }
                            }
                            output.flush()
                        }
                    }
                }
                activeCall = null
                if (partFile.length() < 100_000L) {
                    partFile.delete()
                    throw IllegalStateException("Файл обновления повреждён")
                }
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                _state.value = _state.value.copy(
                    isDownloading = false,
                    downloadProgress = 1f,
                    downloadedApkPath = finalFile.absolutePath,
                    statusMessage = "Обновление скачано"
                )
                NetworkClient.log("APK обновления скачан: ${finalFile.name}")
                withContext(Dispatchers.Main) {
                    triggerInstall(context, finalFile)
                }
            } catch (ce: CancellationException) {
                partFile.delete()
                throw ce
            } catch (t: Throwable) {
                partFile.delete()
                activeCall = null
                NetworkClient.log("Ошибка скачивания обновления: ${t.message}")
                _state.value = _state.value.copy(
                    isDownloading = false,
                    errorMessage = "Ошибка загрузки: ${t.message ?: t.javaClass.simpleName}"
                )
            }
        }
    }

    fun installDownloadedApk(context: Context) {
        val path = _state.value.downloadedApkPath ?: return
        val file = File(path)
        if (file.exists()) {
            triggerInstall(context, file)
        } else {
            _state.value = _state.value.copy(downloadedApkPath = null)
            startDownloadAndInstall(context)
        }
    }

    fun openReleasePage(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    private fun triggerInstall(context: Context, apkFile: File) {
        try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                _state.value = _state.value.copy(
                    needsInstallPermission = true,
                    statusMessage = "Разреши установку для NothingTube и вернись обратно"
                )
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            _state.value = _state.value.copy(needsInstallPermission = false)
            context.startActivity(installIntent)
        } catch (t: Throwable) {
            _state.value = _state.value.copy(
                errorMessage = "Не удалось открыть установщик: ${t.message ?: t.javaClass.simpleName}"
            )
        }
    }

    private fun findCachedApk(context: Context, tagName: String): File? {
        val safeTag = tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val f = File(File(context.cacheDir, "updates"), "NothingTube_$safeTag.apk")
        return if (f.exists() && f.length() > 100_000L) f else null
    }

    private fun parseReleaseJson(json: JSONObject): UpdateReleaseInfo? {
        if (json.optBoolean("draft", false)) return null
        val tag = json.optString("tag_name", "").trim()
        if (tag.isBlank()) return null
        val name = json.optString("name", "").trim().ifBlank { "NothingTube $tag" }
        val body = json.optString("body", "").trim()
        val htmlUrl = json.optString("html_url", "https://github.com/$REPO_OWNER/$REPO_NAME/releases").trim()
        val publishedAt = json.optString("published_at", "").take(10)
        val isPre = json.optBoolean("prerelease", false) || isBetaTag(tag)

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val aName = a.optString("name", "").trim()
                val dlUrl = a.optString("browser_download_url", "").trim()
                if (aName.endsWith(".apk", ignoreCase = true) && dlUrl.startsWith("http")) {
                    apkUrl = dlUrl
                    apkName = aName
                    apkSize = a.optLong("size", 0L)
                    break
                }
            }
        }
        return UpdateReleaseInfo(
            tagName = tag,
            title = name,
            changelog = body,
            apkUrl = apkUrl,
            apkName = apkName,
            apkSizeBytes = apkSize,
            htmlUrl = htmlUrl,
            publishedAt = publishedAt,
            isPrerelease = isPre
        )
    }

    private fun fetchLatestRelease(): UpdateReleaseInfo? {
        val includeBeta = DevModeManager.betaChannelEnabled.value
        var apiError: Throwable? = null
        try {
            val targetUrl = if (includeBeta) RELEASES_API_URL else LATEST_API_URL
            val req = Request.Builder()
                .url(targetUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NothingTube-Android")
                .get()
                .build()
            NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
                if (resp.code == 404) return null
                val raw = resp.body?.string().orEmpty()
                if (resp.isSuccessful && includeBeta && raw.startsWith("[")) {
                    val arr = org.json.JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val info = parseReleaseJson(obj)
                        if (info != null) return info
                    }
                    return null
                } else if (resp.isSuccessful && !includeBeta && raw.startsWith("{")) {
                    val info = parseReleaseJson(JSONObject(raw))
                    if (info != null && !info.isPrerelease) return info
                    return null
                }
                apiError = IllegalStateException("GitHub API HTTP ${resp.code}")
                NetworkClient.log("Обновления: GitHub API HTTP ${resp.code} -> веб-фолбэк")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            apiError = t
            NetworkClient.log("Обновления: GitHub API сбой (${t.javaClass.simpleName}) -> веб-фолбэк")
        }

        return try {
            fetchLatestReleaseViaWeb(includeBeta)
        } catch (ce: CancellationException) {
            throw ce
        } catch (webErr: Throwable) {
            throw (apiError ?: webErr)
        }
    }

    private fun fetchLatestReleaseViaWeb(includeBeta: Boolean = false): UpdateReleaseInfo? {
        var latestWebUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"
        if (includeBeta) {
            try {
                val listReq = Request.Builder()
                    .url("https://github.com/$REPO_OWNER/$REPO_NAME/releases")
                    .header("User-Agent", NetworkClient.USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .get()
                    .build()
                NetworkClient.okHttpClient.newCall(listReq).execute().use { r ->
                    if (r.isSuccessful) {
                        val html = r.body?.string().orEmpty()
                        val firstTag = Regex("/releases/tag/([^/?#\\s]+)").find(html)
                            ?.groupValues?.get(1)?.substringBefore('"')?.trim().orEmpty()
                        if (firstTag.isNotBlank()) {
                            latestWebUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/$firstTag"
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
        val req = Request.Builder()
            .url(latestWebUrl)
            .header("User-Agent", NetworkClient.USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .get()
            .build()

        var tag = ""
        var finalUrl = latestWebUrl
        var pageHtml = ""
        NetworkClient.okHttpClient.newCall(req).execute().use { resp ->
            if (resp.code == 404) return null
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub Web HTTP ${resp.code}")
            }
            finalUrl = resp.request.url.toString()
            pageHtml = resp.body?.string().orEmpty()
            val rawTag = Regex("/releases/tag/([^/?#]+)").find(finalUrl)?.groupValues?.get(1).orEmpty()
            tag = if (rawTag.isNotBlank()) {
                try {
                    java.net.URLDecoder.decode(rawTag, "UTF-8").trim()
                } catch (_: Throwable) {
                    rawTag.trim()
                }
            } else {
                ""
            }
        }
        if (tag.isBlank()) return null

        val publishedAt = Regex("datetime=\"(\\d{4}-\\d{2}-\\d{2})").find(pageHtml)?.groupValues?.get(1).orEmpty()
        val rawBody = Regex("<div[^>]*class=\"[^\"]*markdown-body[^\"]*\"[^>]*>([\\s\\S]*?)</div>", RegexOption.IGNORE_CASE)
            .find(pageHtml)?.groupValues?.get(1).orEmpty()
        val changelog = rawBody
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p>|</li>|</h[1-6]>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

        val apkRegex = Regex("href=\"(/[^\"]+/releases/download/[^\"]+\\.apk)\"", RegexOption.IGNORE_CASE)
        var apkPath = apkRegex.find(pageHtml)?.groupValues?.get(1)

        if (apkPath.isNullOrBlank()) {
            val encTag = try {
                java.net.URLEncoder.encode(tag, "UTF-8").replace("+", "%20")
            } catch (_: Throwable) {
                tag
            }
            val assetsUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/expanded_assets/$encTag"
            val aReq = Request.Builder()
                .url(assetsUrl)
                .header("User-Agent", NetworkClient.USER_AGENT)
                .header("Accept", "text/html")
                .header("X-Requested-With", "XMLHttpRequest")
                .get()
                .build()
            try {
                NetworkClient.okHttpClient.newCall(aReq).execute().use { aResp ->
                    if (aResp.isSuccessful) {
                        val aHtml = aResp.body?.string().orEmpty()
                        apkPath = apkRegex.find(aHtml)?.groupValues?.get(1)
                    }
                }
            } catch (_: Throwable) {
            }
        }

        val apkUrl = apkPath?.let { "https://github.com$it" }
        val apkName = apkPath?.substringAfterLast('/')
        NetworkClient.log("Обновления (веб): $tag${if (apkUrl != null) " • APK найден" else ""}")
        val isPre = isBetaTag(tag)
        if (!includeBeta && isPre) return null
        return UpdateReleaseInfo(
            tagName = tag,
            title = "NothingTube $tag",
            changelog = changelog,
            apkUrl = apkUrl,
            apkName = apkName,
            apkSizeBytes = 0L,
            htmlUrl = finalUrl,
            publishedAt = publishedAt,
            isPrerelease = isPre
        )
    }

    fun compareVersions(remoteTag: String, currentVersion: String): Int {
        val rParts = parseVersionParts(remoteTag)
        val cParts = parseVersionParts(currentVersion)
        val len = maxOf(rParts.size, cParts.size)
        for (i in 0 until len) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        val rPre = remoteTag.trim().substringAfter('-', "").lowercase(Locale.US)
        val cPre = currentVersion.trim().substringAfter('-', "").lowercase(Locale.US)
        if (rPre.isNotEmpty() || cPre.isNotEmpty()) {
            if (rPre == cPre) return 0
            if (rPre.isEmpty()) return 1
            if (cPre.isEmpty()) return -1
            val rLabel = rPre.dropLastWhile { it.isDigit() }
            val cLabel = cPre.dropLastWhile { it.isDigit() }
            if (rLabel != cLabel) return rLabel.compareTo(cLabel)
            val rNum = rPre.takeLastWhile { it.isDigit() }.toIntOrNull() ?: 0
            val cNum = cPre.takeLastWhile { it.isDigit() }.toIntOrNull() ?: 0
            return rNum.compareTo(cNum)
        }
        val rSuffix = extractVersionSuffix(remoteTag)
        val cSuffix = extractVersionSuffix(currentVersion)
        if (rSuffix == cSuffix) return 0
        if (rSuffix.isEmpty()) return -1
        if (cSuffix.isEmpty()) return 1
        return rSuffix.compareTo(cSuffix, ignoreCase = true)
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return clean.split(".").mapNotNull { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    private fun extractVersionSuffix(raw: String): String {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val last = clean.substringAfterLast('.')
        return last.dropWhile { it.isDigit() }.lowercase(Locale.US)
    }

    suspend fun fetchAudienceStats(): Result<ClientAudienceStats> = withContext(Dispatchers.IO) {
        try {
            val relReq = Request.Builder()
                .url("https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=30")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NothingTube-Android")
                .get()
                .build()
            var totalDl = 0L
            var latestTag = ""
            var latestDl = 0L
            var relCount = 0
            val recent = ArrayList<ReleaseDownloadStat>()

            NetworkClient.okHttpClient.newCall(relReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 403 || resp.code == 429) {
                    throw IllegalStateException("Лимит GitHub API (60/час на IP VPN) — повтори позже или смени сервер")
                }
                if (!resp.isSuccessful || !raw.startsWith("[")) {
                    throw IllegalStateException("GitHub API HTTP ${resp.code}")
                }
                val arr = org.json.JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false)) continue
                    val tag = obj.optString("tag_name", "").trim()
                    val pub = obj.optString("published_at", "").take(10)
                    var relDl = 0L
                    val assets = obj.optJSONArray("assets")
                    if (assets != null) {
                        for (j in 0 until assets.length()) {
                            val a = assets.optJSONObject(j) ?: continue
                            val aName = a.optString("name", "")
                            if (aName.endsWith(".apk", ignoreCase = true)) {
                                relDl += a.optLong("download_count", 0L)
                            }
                        }
                    }
                    totalDl += relDl
                    relCount++
                    if (relCount == 1) {
                        latestTag = tag
                        latestDl = relDl
                    }
                    if (recent.size < 8) {
                        recent.add(ReleaseDownloadStat(tag.ifBlank { "release" }, relDl, pub))
                    }
                }
            }

            var stars = 0
            var forks = 0
            try {
                val repoReq = Request.Builder()
                    .url("https://api.github.com/repos/$REPO_OWNER/$REPO_NAME")
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "NothingTube-Android")
                    .get()
                    .build()
                NetworkClient.okHttpClient.newCall(repoReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && raw.startsWith("{")) {
                        val j = JSONObject(raw)
                        stars = j.optInt("stargazers_count", 0)
                        forks = j.optInt("forks_count", 0)
                    }
                }
            } catch (_: Throwable) {
            }

            Result.success(
                ClientAudienceStats(
                    totalDownloads = totalDl,
                    latestTag = latestTag,
                    latestDownloads = latestDl,
                    releasesCount = relCount,
                    stars = stars,
                    forks = forks,
                    recentReleases = recent,
                    fetchedAtMs = System.currentTimeMillis()
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun formatMb(bytes: Long): String {
        if (bytes <= 0L) return ""
        return String.format(Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))
    }
}
