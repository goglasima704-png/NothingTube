package com.nothingtube.app.data

import android.content.Context
import org.schabi.newpipe.extractor.Page

object AppSessionCache {
    private const val PREFS_NAME = "nothingtube_session_v1"
    private const val KEY_LAST_TAB = "last_tab"
    private const val KEY_LAST_CATEGORY = "last_category"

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
            selectedTab = if (tab in listOf("feed", "shorts", "downloads", "profile", "system")) tab else "feed"
            val cat = sp.getString(KEY_LAST_CATEGORY, "РЕКОМЕНДАЦИИ") ?: "РЕКОМЕНДАЦИИ"
            selectedCategory = if (cat in listOf("РЕКОМЕНДАЦИИ", "ТЕХНО", "МУЗЫКА", "ИГРЫ", "ДИЗАЙН")) cat else "РЕКОМЕНДАЦИИ"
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
