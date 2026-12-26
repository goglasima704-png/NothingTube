package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UiStyleExtras {
    private const val PREFS = "nothingtube_style_extras_v1"
    private const val KEY_DYNAMIC_COLORS = "dynamic_colors_m3"
    private const val KEY_FONT_STYLE = "app_font_style"
    private const val KEY_HIDE_FEED_VIEWS = "hide_feed_views"
    private const val KEY_AVATAR_SHAPE = "avatar_shape_v1"
    private const val KEY_AVATAR_SPIN = "avatar_spin_v1"
    private const val KEY_HIDE_LIVE_STREAMS = "hide_live_streams_v1"
    private const val KEY_HIDE_OLD_VIDEOS = "hide_old_videos_v1"

    @Volatile private var prefs: SharedPreferences? = null

    private val _dynamicColorsEnabled = MutableStateFlow(false)
    val dynamicColorsEnabled: StateFlow<Boolean> = _dynamicColorsEnabled.asStateFlow()

    private val _appFontStyle = MutableStateFlow("default")
    val appFontStyle: StateFlow<String> = _appFontStyle.asStateFlow()

    private val _hideFeedViews = MutableStateFlow(false)
    val hideFeedViews: StateFlow<Boolean> = _hideFeedViews.asStateFlow()

    private val _avatarShape = MutableStateFlow("circle")
    val avatarShape: StateFlow<String> = _avatarShape.asStateFlow()

    private val _avatarSpinEnabled = MutableStateFlow(false)
    val avatarSpinEnabled: StateFlow<Boolean> = _avatarSpinEnabled.asStateFlow()

    private val _hideLiveStreams = MutableStateFlow(false)
    val hideLiveStreams: StateFlow<Boolean> = _hideLiveStreams.asStateFlow()

    private val _hideOldVideos = MutableStateFlow(false)
    val hideOldVideos: StateFlow<Boolean> = _hideOldVideos.asStateFlow()

    fun ensureInit(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs = sp
            _dynamicColorsEnabled.value = sp.getBoolean(KEY_DYNAMIC_COLORS, false)
            val savedFont = sp.getString(KEY_FONT_STYLE, "default") ?: "default"
            _appFontStyle.value = if (savedFont in listOf("default", "serif", "mono")) savedFont else "default"
            _hideFeedViews.value = sp.getBoolean(KEY_HIDE_FEED_VIEWS, false)
            val savedShape = sp.getString(KEY_AVATAR_SHAPE, "circle") ?: "circle"
            _avatarShape.value = if (savedShape in listOf("circle", "squircle", "cookie", "wave")) savedShape else "circle"
            _avatarSpinEnabled.value = sp.getBoolean(KEY_AVATAR_SPIN, false)
            _hideLiveStreams.value = sp.getBoolean(KEY_HIDE_LIVE_STREAMS, false)
            _hideOldVideos.value = sp.getBoolean(KEY_HIDE_OLD_VIDEOS, false)
        }
    }

    fun setDynamicColorsEnabled(context: Context, enabled: Boolean) {
        ensureInit(context)
        _dynamicColorsEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_DYNAMIC_COLORS, enabled)?.apply()
    }

    fun setAppFontStyle(context: Context, style: String) {
        ensureInit(context)
        val safe = if (style in listOf("default", "serif", "mono")) style else "default"
        _appFontStyle.value = safe
        prefs?.edit()?.putString(KEY_FONT_STYLE, safe)?.apply()
    }

    fun setHideFeedViews(context: Context, hide: Boolean) {
        ensureInit(context)
        _hideFeedViews.value = hide
        prefs?.edit()?.putBoolean(KEY_HIDE_FEED_VIEWS, hide)?.apply()
    }

    fun setAvatarShape(context: Context, shape: String) {
        ensureInit(context)
        val safe = if (shape in listOf("circle", "squircle", "cookie", "wave")) shape else "circle"
        _avatarShape.value = safe
        prefs?.edit()?.putString(KEY_AVATAR_SHAPE, safe)?.apply()
    }

    fun setAvatarSpinEnabled(context: Context, enabled: Boolean) {
        ensureInit(context)
        _avatarSpinEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_AVATAR_SPIN, enabled)?.apply()
    }

    fun setHideLiveStreams(context: Context, hide: Boolean) {
        ensureInit(context)
        _hideLiveStreams.value = hide
        prefs?.edit()?.putBoolean(KEY_HIDE_LIVE_STREAMS, hide)?.apply()
    }

    fun setHideOldVideos(context: Context, hide: Boolean) {
        ensureInit(context)
        _hideOldVideos.value = hide
        prefs?.edit()?.putBoolean(KEY_HIDE_OLD_VIDEOS, hide)?.apply()
    }

    fun isOldVideoMeta(meta: String): Boolean {
        if (meta.isBlank()) return false
        val low = meta.lowercase()
        return low.contains("год назад") ||
            low.contains("года назад") ||
            low.contains("лет назад") ||
            low.contains("г. назад") ||
            low.contains("year ago") ||
            low.contains("years ago")
    }

    fun stripViewsFromMeta(meta: String): String {
        if (meta.isBlank()) return ""
        val parts = meta.split("•", "·").map { it.trim() }.filter { it.isNotEmpty() }
        val filtered = parts.filterNot { p ->
            p.contains("просм", ignoreCase = true) ||
                p.contains("view", ignoreCase = true) ||
                p.contains("смотрят", ignoreCase = true) ||
                p.contains("watching", ignoreCase = true)
        }
        return filtered.joinToString(" · ")
    }
}
