package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import java.security.MessageDigest

object YouTubeAuthManager {
    private const val PREFS_NAME = "nothingtube_auth"
    private const val KEY_COOKIE = "yt_cookie"

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun getCookieString(): String? {
        val raw = prefs?.getString(KEY_COOKIE, null)?.trim()
        return if (raw.isNullOrBlank()) null else raw
    }

    fun isLoggedIn(): Boolean {
        val cookie = getCookieString() ?: return false
        return extractCookieValue(cookie, "SAPISID") != null ||
            extractCookieValue(cookie, "__Secure-3PAPISID") != null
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
                prefs?.edit()?.putString(KEY_COOKIE, merged)?.apply()
                NetworkClient.log("Google аккаунт подключён (${map.size} cookies)")
            }
            hasAuth
        } catch (t: Throwable) {
            NetworkClient.log("Ошибка чтения cookies: ${t.javaClass.simpleName}")
            false
        }
    }

    fun logout() {
        prefs?.edit()?.remove(KEY_COOKIE)?.apply()
        try {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        } catch (_: Throwable) {
        }
        NetworkClient.log("Выход из Google аккаунта")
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
