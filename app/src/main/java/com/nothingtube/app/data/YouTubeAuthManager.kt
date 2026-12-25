package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

@Immutable
data class SavedGoogleAccount(
    val id: String,
    val name: String,
    val handle: String,
    val avatarUrl: String?,
    val cookie: String,
    val addedAtMs: Long
)

object YouTubeAuthManager {
    private const val PREFS_NAME = "nothingtube_auth"
    private const val KEY_COOKIE = "yt_cookie"
    private const val KEY_ACCOUNTS = "yt_accounts_v2"
    private const val KEY_ACTIVE_ID = "yt_active_account_id_v2"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _accounts = MutableStateFlow<List<SavedGoogleAccount>>(emptyList())
    val accounts: StateFlow<List<SavedGoogleAccount>> = _accounts.asStateFlow()

    private val _activeAccountId = MutableStateFlow<String?>(null)
    val activeAccountId: StateFlow<String?> = _activeAccountId.asStateFlow()

    private val _activeAccount = MutableStateFlow<SavedGoogleAccount?>(null)
    val activeAccount: StateFlow<SavedGoogleAccount?> = _activeAccount.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val loaded = decodeAccounts(sp.getString(KEY_ACCOUNTS, null))
            if (loaded.isNotEmpty()) {
                _accounts.value = loaded
                val savedActive = sp.getString(KEY_ACTIVE_ID, null)
                val active = if (savedActive == "__guest__") null else loaded.firstOrNull { it.id == savedActive } ?: loaded.first()
                _activeAccountId.value = active?.id
                _activeAccount.value = active
                syncLegacyCookiePref(active?.cookie)
            } else {
                val legacyCookie = sp.getString(KEY_COOKIE, null)?.trim()
                if (!legacyCookie.isNullOrBlank() && hasAuthTokens(legacyCookie)) {
                    val id = accountKeyForCookie(legacyCookie)
                    val migrated = SavedGoogleAccount(
                        id = id,
                        name = "Аккаунт Google",
                        handle = "",
                        avatarUrl = null,
                        cookie = legacyCookie,
                        addedAtMs = System.currentTimeMillis()
                    )
                    _accounts.value = listOf(migrated)
                    _activeAccountId.value = migrated.id
                    _activeAccount.value = migrated
                    persistAccounts()
                }
            }
        }
    }

    fun getCookieString(): String? {
        val active = _activeAccount.value
        if (active != null && active.cookie.isNotBlank()) return active.cookie
        if (_activeAccountId.value == null && _accounts.value.isNotEmpty()) return null
        val raw = prefs?.getString(KEY_COOKIE, null)?.trim()
        return if (raw.isNullOrBlank()) null else raw
    }

    fun isLoggedIn(): Boolean {
        val cookie = getCookieString() ?: return false
        return hasAuthTokens(cookie)
    }

    private fun hasAuthTokens(cookie: String): Boolean {
        return extractCookieValue(cookie, "SAPISID") != null ||
            extractCookieValue(cookie, "__Secure-3PAPISID") != null
    }

    fun prepareForAddAccount() {
        try {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        } catch (_: Throwable) {
        }
    }

    fun cancelAddAccount() {
        applyCookiesToWebView(_activeAccount.value?.cookie)
    }

    fun syncFromCookieManager(): Boolean {
        return try {
            val cm = CookieManager.getInstance()
            cm.flush()
            val map = LinkedHashMap<String, String>()
            val urls = listOf(
                "https://www.youtube.com",
                "https://m.youtube.com",
                "https://youtube.com"
            )
            for (u in urls) {
                val raw = cm.getCookie(u) ?: continue
                for (part in raw.split(";")) {
                    val idx = part.indexOf('=')
                    if (idx > 0) {
                        val k = part.substring(0, idx).trim()
                        val v = part.substring(idx + 1).trim()
                        if (k.isNotEmpty() && v.isNotEmpty()) {
                            map[k] = v
                        }
                    }
                }
            }
            val hasAuth = map.containsKey("SAPISID") || map.containsKey("__Secure-3PAPISID")
            if (hasAuth) {
                val merged = map.entries.joinToString("; ") { "${it.key}=${it.value}" }
                val id = accountKeyForCookie(merged)
                val currentList = _accounts.value.toMutableList()
                val existingIdx = currentList.indexOfFirst { it.id == id }
                val updated = if (existingIdx >= 0) {
                    currentList[existingIdx].copy(cookie = merged)
                } else {
                    SavedGoogleAccount(
                        id = id,
                        name = "Аккаунт ${currentList.size + 1}",
                        handle = "",
                        avatarUrl = null,
                        cookie = merged,
                        addedAtMs = System.currentTimeMillis()
                    )
                }
                if (existingIdx >= 0) currentList[existingIdx] = updated else currentList.add(updated)
                _accounts.value = currentList
                _activeAccountId.value = updated.id
                _activeAccount.value = updated
                persistAccounts()
                syncLegacyCookiePref(merged)
                NetworkClient.log("Google аккаунт подключён (${map.size} cookies, всего: ${currentList.size})")
            }
            hasAuth
        } catch (t: Throwable) {
            NetworkClient.log("Ошибка чтения cookies: ${t.javaClass.simpleName}")
            false
        }
    }

    fun updateActiveAccountProfile(name: String, handle: String, avatarUrl: String?) {
        val curId = _activeAccountId.value ?: return
        val cleanName = name.trim()
        val cleanHandle = handle.trim()
        if (cleanName.isBlank() && cleanHandle.isBlank() && avatarUrl.isNullOrBlank()) return
        val currentList = _accounts.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == curId }
        if (idx < 0) return
        val old = currentList[idx]
        val next = old.copy(
            name = cleanName.ifBlank { old.name },
            handle = cleanHandle.ifBlank { old.handle },
            avatarUrl = avatarUrl?.takeIf { it.isNotBlank() } ?: old.avatarUrl
        )
        currentList[idx] = next
        // Убираем возможный дубликат того же канала по handle
        if (next.handle.isNotBlank()) {
            val dupIdx = currentList.indexOfFirst { it.id != next.id && it.handle.equals(next.handle, ignoreCase = true) }
            if (dupIdx >= 0) currentList.removeAt(dupIdx)
        }
        _accounts.value = currentList
        _activeAccount.value = next
        persistAccounts()
    }

    fun switchToAccount(accountId: String?): Boolean {
        if (accountId == null) {
            _activeAccountId.value = null
            _activeAccount.value = null
            prefs?.edit()?.putString(KEY_ACTIVE_ID, "__guest__")?.remove(KEY_COOKIE)?.apply()
            applyCookiesToWebView(null)
            NetworkClient.log("Переключено на гостевой режим")
            return true
        }
        val target = _accounts.value.firstOrNull { it.id == accountId } ?: return false
        _activeAccountId.value = target.id
        _activeAccount.value = target
        persistAccounts()
        syncLegacyCookiePref(target.cookie)
        applyCookiesToWebView(target.cookie)
        NetworkClient.log("Активный аккаунт: ${target.name}")
        return true
    }

    fun removeAccount(accountId: String) {
        val remaining = _accounts.value.filterNot { it.id == accountId }
        _accounts.value = remaining
        if (_activeAccountId.value == accountId) {
            val fallback = remaining.firstOrNull()
            _activeAccountId.value = fallback?.id
            _activeAccount.value = fallback
            syncLegacyCookiePref(fallback?.cookie)
            applyCookiesToWebView(fallback?.cookie)
        }
        persistAccounts()
        NetworkClient.log("Аккаунт удалён (осталось: ${remaining.size})")
    }

    fun logout() {
        val curId = _activeAccountId.value
        if (curId != null) {
            removeAccount(curId)
        } else {
            prefs?.edit()?.remove(KEY_COOKIE)?.apply()
            applyCookiesToWebView(null)
            NetworkClient.log("Выход из Google аккаунта")
        }
    }

    private fun applyCookiesToWebView(cookieStr: String?) {
        try {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            if (!cookieStr.isNullOrBlank()) {
                for (part in cookieStr.split(";")) {
                    val trimmed = part.trim()
                    if (trimmed.contains("=")) {
                        cm.setCookie("https://.youtube.com", "$trimmed; Path=/; Domain=.youtube.com; Secure")
                        cm.setCookie("https://www.youtube.com", "$trimmed; Path=/; Secure")
                    }
                }
            }
            cm.flush()
        } catch (_: Throwable) {
        }
    }

    private fun accountKeyForCookie(cookie: String): String {
        val seed = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: cookie.take(64)
        return "acc_${sha1Hex(seed).take(12)}"
    }

    private fun syncLegacyCookiePref(cookie: String?) {
        if (cookie.isNullOrBlank()) {
            prefs?.edit()?.remove(KEY_COOKIE)?.apply()
        } else {
            prefs?.edit()?.putString(KEY_COOKIE, cookie)?.apply()
        }
    }

    private fun persistAccounts() {
        val arr = JSONArray()
        for (a in _accounts.value) {
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("handle", a.handle)
                put("avatar", a.avatarUrl ?: "")
                put("cookie", a.cookie)
                put("ts", a.addedAtMs)
            })
        }
        prefs?.edit()
            ?.putString(KEY_ACCOUNTS, arr.toString())
            ?.putString(KEY_ACTIVE_ID, _activeAccountId.value ?: "__guest__")
            ?.apply()
    }

    private fun decodeAccounts(raw: String?): List<SavedGoogleAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<SavedGoogleAccount>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val ck = o.optString("cookie", "").trim()
                if (id.isBlank() || ck.isBlank()) continue
                out.add(
                    SavedGoogleAccount(
                        id = id,
                        name = o.optString("name", "Аккаунт Google").ifBlank { "Аккаунт Google" },
                        handle = o.optString("handle", ""),
                        avatarUrl = o.optString("avatar", "").takeIf { it.isNotBlank() },
                        cookie = ck,
                        addedAtMs = o.optLong("ts", 0L)
                    )
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun buildSapisidHash(origin: String = "https://www.youtube.com"): String? {
        val cookie = getCookieString() ?: return null
        val sapisid = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: return null
        val ts = System.currentTimeMillis() / 1000L
        val parts = ArrayList<String>()
        parts.add("SAPISIDHASH ${ts}_${sha1Hex("$ts $sapisid $origin")}")
        extractCookieValue(cookie, "__Secure-1PAPISID")?.let { s1 ->
            parts.add("SAPISID1PHASH ${ts}_${sha1Hex("$ts $s1 $origin")}")
        }
        extractCookieValue(cookie, "__Secure-3PAPISID")?.let { s3 ->
            parts.add("SAPISID3PHASH ${ts}_${sha1Hex("$ts $s3 $origin")}")
        }
        return parts.joinToString(" ")
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun mergeCookies(existing: String?, authCookie: String): String {
        if (existing.isNullOrBlank()) return authCookie
        val map = LinkedHashMap<String, String>()
        for (source in listOf(existing, authCookie)) {
            for (part in source.split(";")) {
                val idx = part.indexOf('=')
                if (idx > 0) {
                    val k = part.substring(0, idx).trim()
                    val v = part.substring(idx + 1).trim()
                    if (k.isNotEmpty()) map[k] = v
                }
            }
        }
        return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private fun extractCookieValue(cookie: String, name: String): String? {
        for (part in cookie.split(";")) {
            val trimmed = part.trim()
            if (trimmed.startsWith("$name=")) {
                val value = trimmed.substring(name.length + 1).trim()
                if (value.isNotEmpty()) return value
            }
        }
        return null
    }
}
