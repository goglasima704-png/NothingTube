package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object UserLibraryManager {
    private const val PREFS_NAME = "nothingtube_user_library_v1"
    private const val KEY_WATCH_LATER = "watch_later_json"
    private const val KEY_LIKED = "liked_videos_json"
    private const val MAX_ITEMS = 250

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _watchLater = MutableStateFlow<List<VideoCardItem>>(emptyList())
    val watchLater: StateFlow<List<VideoCardItem>> = _watchLater.asStateFlow()

    private val _watchLaterKeys = MutableStateFlow<Set<String>>(emptySet())
    val watchLaterKeys: StateFlow<Set<String>> = _watchLaterKeys.asStateFlow()

    private val _likedVideos = MutableStateFlow<List<VideoCardItem>>(emptyList())
    val likedVideos: StateFlow<List<VideoCardItem>> = _likedVideos.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val wl = decodeList(sp.getString(KEY_WATCH_LATER, null))
        _watchLater.value = wl
        _watchLaterKeys.value = wl.mapTo(HashSet(wl.size)) { WatchHistoryManager.canonicalKey(it.url) }
        _likedVideos.value = decodeList(sp.getString(KEY_LIKED, null))
    }

    private fun updateWatchLater(list: List<VideoCardItem>) {
        _watchLater.value = list
        _watchLaterKeys.value = list.mapTo(HashSet(list.size)) { WatchHistoryManager.canonicalKey(it.url) }
        persist(KEY_WATCH_LATER, list)
    }

    fun isInWatchLater(videoUrl: String): Boolean {
        val key = WatchHistoryManager.canonicalKey(videoUrl)
        return key in _watchLaterKeys.value
    }

    fun toggleWatchLater(video: VideoCardItem): Boolean {
        val key = WatchHistoryManager.canonicalKey(video.url)
        val current = _watchLater.value
        val exists = key in _watchLaterKeys.value
        val updated = if (exists) {
            current.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }
        } else {
            (listOf(video) + current.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }).take(MAX_ITEMS)
        }
        updateWatchLater(updated)
        return !exists
    }

    fun removeFromWatchLater(videoUrl: String) {
        val key = WatchHistoryManager.canonicalKey(videoUrl)
        val updated = _watchLater.value.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }
        updateWatchLater(updated)
    }

    fun setLikedVideo(video: VideoCardItem, liked: Boolean) {
        val key = WatchHistoryManager.canonicalKey(video.url)
        val current = _likedVideos.value
        val updated = if (liked) {
            (listOf(video) + current.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }).take(MAX_ITEMS)
        } else {
            current.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }
        }
        _likedVideos.value = updated
        persist(KEY_LIKED, updated)
    }

    fun removeFromLiked(videoUrl: String) {
        val key = WatchHistoryManager.canonicalKey(videoUrl)
        val updated = _likedVideos.value.filterNot { WatchHistoryManager.canonicalKey(it.url) == key }
        _likedVideos.value = updated
        persist(KEY_LIKED, updated)
    }

    fun exportWatchLaterJson(): JSONArray = encodeList(_watchLater.value)

    fun exportLikedJson(): JSONArray = encodeList(_likedVideos.value)

    fun importWatchLaterJson(arr: JSONArray): Int {
        val imported = decodeList(arr.toString())
        if (imported.isEmpty()) return 0
        val seen = HashSet<String>()
        val merged = ArrayList<VideoCardItem>()
        for (v in _watchLater.value + imported) {
            if (seen.add(WatchHistoryManager.canonicalKey(v.url))) merged.add(v)
        }
        val finalList = merged.take(MAX_ITEMS)
        updateWatchLater(finalList)
        return imported.size
    }

    fun importLikedJson(arr: JSONArray): Int {
        val imported = decodeList(arr.toString())
        if (imported.isEmpty()) return 0
        val seen = HashSet<String>()
        val merged = ArrayList<VideoCardItem>()
        for (v in _likedVideos.value + imported) {
            if (seen.add(WatchHistoryManager.canonicalKey(v.url))) merged.add(v)
        }
        val finalList = merged.take(MAX_ITEMS)
        _likedVideos.value = finalList
        persist(KEY_LIKED, finalList)
        return imported.size
    }

    private fun encodeList(list: List<VideoCardItem>): JSONArray {
        val arr = JSONArray()
        for (v in list) {
            val o = JSONObject().apply {
                put("id", v.id)
                put("url", v.url)
                put("title", v.title)
                put("channel", v.channel)
                put("avatarUrl", v.avatarUrl ?: "")
                put("thumbnailUrl", v.thumbnailUrl ?: "")
                put("durationText", v.durationText)
                put("metaText", v.metaText)
                put("isLive", v.isLive)
                put("channelUrl", v.channelUrl ?: "")
                put("isShort", v.isShort)
            }
            arr.put(o)
        }
        return arr
    }

    private fun persist(key: String, list: List<VideoCardItem>) {
        val sp = prefs ?: return
        sp.edit().putString(key, encodeList(list).toString()).apply()
    }

    private fun decodeList(raw: String?): List<VideoCardItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<VideoCardItem>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("url", "").trim()
                if (url.isBlank()) continue
                out.add(
                    VideoCardItem(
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
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
