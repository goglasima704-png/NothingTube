package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.Locale

@Immutable
data class MenuOptionDef(
    val id: String,
    val title: String,
    val subtitle: String
)

object MenuCustomizationManager {
    private const val PREFS_NAME = "nothingtube_menu_custom_v1"
    private const val KEY_HIDDEN_PLAYER = "hidden_player_items"
    private const val KEY_HIDDEN_CARD = "hidden_card_items"

    @Volatile private var prefs: SharedPreferences? = null

    val playerMenuCatalog: List<MenuOptionDef> = listOf(
        MenuOptionDef("transcript_search", "Поиск слов в видео", "Поиск по субтитрам"),
        MenuOptionDef("top_moments", "Топ-моменты", "Прыжки по пикам и Дайджест"),
        MenuOptionDef("screenshot", "Скриншот чистого кадра", "Сохранение кадра в Галерею"),
        MenuOptionDef("queue", "Очередь воспроизведения", "Порядок следующих видео"),
        MenuOptionDef("download", "Скачать", "Сохранить видео или аудио"),
        MenuOptionDef("audio_track", "Звуковая дорожка", "Переключение озвучки"),
        MenuOptionDef("watch_party", "Смотреть вместе", "Комната с друзьями"),
        MenuOptionDef("stats_nerds", "Статистика (Stats for Nerds)", "Кодек, битрейт, буфер и кадры"),
        MenuOptionDef("reload", "Обновить поток", "Перезапустить видеопоток")
    )

    val cardMenuCatalog: List<MenuOptionDef> = listOf(
        MenuOptionDef("queue_row", "Играть след. / В очередь", "Кнопки очереди воспроизведения"),
        MenuOptionDef("watch_later", "Смотреть позже", "Сохранить в список"),
        MenuOptionDef("download", "Скачать видео", "Выбор качества прямо из ленты"),
        MenuOptionDef("send_friend", "Отправить другу", "Личный чат в NothingTube"),
        MenuOptionDef("watch_party", "Смотреть вместе", "Комната и общая очередь"),
        MenuOptionDef("hide_channel", "Скрыть канал", "Анти-спойлер для ленты"),
        MenuOptionDef("share_copy", "Поделиться / Копировать", "Нижний ряд со ссылкой")
    )

    private val _hiddenPlayerItems = MutableStateFlow<Set<String>>(emptySet())
    val hiddenPlayerItems: StateFlow<Set<String>> = _hiddenPlayerItems.asStateFlow()

    private val _hiddenCardItems = MutableStateFlow<Set<String>>(emptySet())
    val hiddenCardItems: StateFlow<Set<String>> = _hiddenCardItems.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _hiddenPlayerItems.value = MenuCustomizationCodec.decodeSet(sp.getString(KEY_HIDDEN_PLAYER, null))
            _hiddenCardItems.value = MenuCustomizationCodec.decodeSet(sp.getString(KEY_HIDDEN_CARD, null))
        }
    }

    fun togglePlayerItem(id: String) {
        val cur = _hiddenPlayerItems.value
        val next = if (id in cur) cur - id else cur + id
        _hiddenPlayerItems.value = next
        prefs?.edit()?.putString(KEY_HIDDEN_PLAYER, MenuCustomizationCodec.encodeSet(next))?.apply()
    }

    fun toggleCardItem(id: String) {
        val cur = _hiddenCardItems.value
        val next = if (id in cur) cur - id else cur + id
        _hiddenCardItems.value = next
        prefs?.edit()?.putString(KEY_HIDDEN_CARD, MenuCustomizationCodec.encodeSet(next))?.apply()
    }

    fun resetPlayerMenu() {
        _hiddenPlayerItems.value = emptySet()
        prefs?.edit()?.remove(KEY_HIDDEN_PLAYER)?.apply()
    }

    fun resetCardMenu() {
        _hiddenCardItems.value = emptySet()
        prefs?.edit()?.remove(KEY_HIDDEN_CARD)?.apply()
    }
}

object UiStyleManager {
    private const val PREFS_NAME = "nothingtube_ui_style_v1"
    private const val KEY_PRESET = "ui_preset"
    private const val KEY_CUSTOM_FEED = "custom_feed_style"
    private const val KEY_CUSTOM_NAV = "custom_nav_style"
    private const val KEY_CUSTOM_DOTS = "custom_dot_grid"
    private const val KEY_CUSTOM_GLOW = "custom_top_glow"
    private const val KEY_CUSTOM_CARD_RADIUS = "custom_card_radius_dp"
    private const val KEY_CUSTOM_THUMB_RADIUS = "custom_thumb_radius_dp"
    private const val KEY_CUSTOM_CARD_ALPHA = "custom_card_alpha"
    private const val KEY_CUSTOM_FONT_SCALE = "custom_font_scale"
    private const val KEY_CUSTOM_AVATAR_SIZE = "custom_avatar_size_dp"
    private const val KEY_CUSTOM_SHOW_AVATAR = "custom_show_avatar"
    private const val KEY_CUSTOM_SHOW_DURATION = "custom_show_duration"
    private const val KEY_CUSTOM_SHOW_META = "custom_show_meta"
    private const val KEY_CUSTOM_SHOW_PROGRESS = "custom_show_progress"
    private const val KEY_CUSTOM_SHOW_MENU = "custom_show_menu"
    private const val KEY_PARALLAX_HERO_ENABLED = "parallax_hero_enabled_v1"
    private const val KEY_PARALLAX_ART_THEME = "parallax_art_theme_v1"
    private const val KEY_HIGHRES_COVER_PATH = "highres_cover_path_v1"
    private const val KEY_THREE_MODES_MIGRATED = "three_modes_migrated_v3"

    @Volatile private var prefs: SharedPreferences? = null

    private val _uiPreset = MutableStateFlow("youtube")
    val uiPreset: StateFlow<String> = _uiPreset.asStateFlow()

    private val _customFeedStyle = MutableStateFlow("cards")
    val customFeedStyle: StateFlow<String> = _customFeedStyle.asStateFlow()

    private val _customNavStyle = MutableStateFlow("liquid")
    val customNavStyle: StateFlow<String> = _customNavStyle.asStateFlow()

    private val _customDotGrid = MutableStateFlow(true)
    val customDotGrid: StateFlow<Boolean> = _customDotGrid.asStateFlow()

    private val _customTopGlow = MutableStateFlow(true)
    val customTopGlow: StateFlow<Boolean> = _customTopGlow.asStateFlow()

    private val _customCardRadius = MutableStateFlow(22)
    val customCardRadius: StateFlow<Int> = _customCardRadius.asStateFlow()

    private val _customThumbRadius = MutableStateFlow(16)
    val customThumbRadius: StateFlow<Int> = _customThumbRadius.asStateFlow()

    private val _customCardAlpha = MutableStateFlow(0.90f)
    val customCardAlpha: StateFlow<Float> = _customCardAlpha.asStateFlow()

    private val _customFontScale = MutableStateFlow(1.0f)
    val customFontScale: StateFlow<Float> = _customFontScale.asStateFlow()

    private val _customAvatarSize = MutableStateFlow(36)
    val customAvatarSize: StateFlow<Int> = _customAvatarSize.asStateFlow()

    private val _customShowAvatar = MutableStateFlow(true)
    val customShowAvatar: StateFlow<Boolean> = _customShowAvatar.asStateFlow()

    private val _customShowDuration = MutableStateFlow(true)
    val customShowDuration: StateFlow<Boolean> = _customShowDuration.asStateFlow()

    private val _customShowMeta = MutableStateFlow(true)
    val customShowMeta: StateFlow<Boolean> = _customShowMeta.asStateFlow()

    private val _customShowProgress = MutableStateFlow(true)
    val customShowProgress: StateFlow<Boolean> = _customShowProgress.asStateFlow()

    private val _customShowMenuBtn = MutableStateFlow(true)
    val customShowMenuBtn: StateFlow<Boolean> = _customShowMenuBtn.asStateFlow()

    private val _parallaxHeroEnabled = MutableStateFlow(true)
    val parallaxHeroEnabled: StateFlow<Boolean> = _parallaxHeroEnabled.asStateFlow()

    private val _parallaxArtTheme = MutableStateFlow("obsidian")
    val parallaxArtTheme: StateFlow<String> = _parallaxArtTheme.asStateFlow()

    private val _highResCoverPath = MutableStateFlow("")
    val highResCoverPath: StateFlow<String> = _highResCoverPath.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val rawPreset = sp.getString(KEY_PRESET, "youtube") ?: "youtube"
            val migrated = sp.getBoolean(KEY_THREE_MODES_MIGRATED, false)
            val resolvedPreset = if (!migrated && rawPreset == "custom") {
                sp.edit().putString(KEY_PRESET, "nothing").putBoolean(KEY_THREE_MODES_MIGRATED, true).apply()
                "nothing"
            } else {
                if (!migrated) sp.edit().putBoolean(KEY_THREE_MODES_MIGRATED, true).apply()
                if (rawPreset in listOf("youtube", "nothing", "custom")) rawPreset else "youtube"
            }
            _uiPreset.value = resolvedPreset
            _customFeedStyle.value = sp.getString(KEY_CUSTOM_FEED, "cards") ?: "cards"
            _customNavStyle.value = sp.getString(KEY_CUSTOM_NAV, "liquid") ?: "liquid"
            _customDotGrid.value = sp.getBoolean(KEY_CUSTOM_DOTS, true)
            _customTopGlow.value = sp.getBoolean(KEY_CUSTOM_GLOW, true)
            _customCardRadius.value = sp.getInt(KEY_CUSTOM_CARD_RADIUS, 22).coerceIn(0, 28)
            _customThumbRadius.value = sp.getInt(KEY_CUSTOM_THUMB_RADIUS, 16).coerceIn(0, 24)
            _customCardAlpha.value = sp.getFloat(KEY_CUSTOM_CARD_ALPHA, 0.90f).coerceIn(0.25f, 1.0f)
            _customFontScale.value = sp.getFloat(KEY_CUSTOM_FONT_SCALE, 1.0f).coerceIn(0.80f, 1.30f)
            _customAvatarSize.value = sp.getInt(KEY_CUSTOM_AVATAR_SIZE, 36).coerceIn(24, 48)
            _customShowAvatar.value = sp.getBoolean(KEY_CUSTOM_SHOW_AVATAR, true)
            _customShowDuration.value = sp.getBoolean(KEY_CUSTOM_SHOW_DURATION, true)
            _customShowMeta.value = sp.getBoolean(KEY_CUSTOM_SHOW_META, true)
            _customShowProgress.value = sp.getBoolean(KEY_CUSTOM_SHOW_PROGRESS, true)
            _customShowMenuBtn.value = sp.getBoolean(KEY_CUSTOM_SHOW_MENU, true)
            _parallaxHeroEnabled.value = sp.getBoolean(KEY_PARALLAX_HERO_ENABLED, true)
            val savedArt = sp.getString(KEY_PARALLAX_ART_THEME, "obsidian") ?: "obsidian"
            _parallaxArtTheme.value = if (savedArt in listOf("obsidian", "nocturnal", "alpine", "custom_4k")) savedArt else "obsidian"
            _highResCoverPath.value = sp.getString(KEY_HIGHRES_COVER_PATH, "") ?: ""
        }
    }

    fun setCustomCardRadius(dp: Int) {
        val safe = dp.coerceIn(0, 28)
        _customCardRadius.value = safe
        prefs?.edit()?.putInt(KEY_CUSTOM_CARD_RADIUS, safe)?.apply()
    }

    fun setCustomThumbRadius(dp: Int) {
        val safe = dp.coerceIn(0, 24)
        _customThumbRadius.value = safe
        prefs?.edit()?.putInt(KEY_CUSTOM_THUMB_RADIUS, safe)?.apply()
    }

    fun setCustomCardAlpha(alpha: Float) {
        val safe = alpha.coerceIn(0.25f, 1.0f)
        _customCardAlpha.value = safe
        prefs?.edit()?.putFloat(KEY_CUSTOM_CARD_ALPHA, safe)?.apply()
    }

    fun setCustomFontScale(scale: Float) {
        val safe = scale.coerceIn(0.80f, 1.30f)
        _customFontScale.value = safe
        prefs?.edit()?.putFloat(KEY_CUSTOM_FONT_SCALE, safe)?.apply()
    }

    fun setCustomAvatarSize(dp: Int) {
        val safe = dp.coerceIn(24, 48)
        _customAvatarSize.value = safe
        prefs?.edit()?.putInt(KEY_CUSTOM_AVATAR_SIZE, safe)?.apply()
    }

    fun setCustomShowAvatar(show: Boolean) {
        _customShowAvatar.value = show
        prefs?.edit()?.putBoolean(KEY_CUSTOM_SHOW_AVATAR, show)?.apply()
    }

    fun setCustomShowDuration(show: Boolean) {
        _customShowDuration.value = show
        prefs?.edit()?.putBoolean(KEY_CUSTOM_SHOW_DURATION, show)?.apply()
    }

    fun setCustomShowMeta(show: Boolean) {
        _customShowMeta.value = show
        prefs?.edit()?.putBoolean(KEY_CUSTOM_SHOW_META, show)?.apply()
    }

    fun setCustomShowProgress(show: Boolean) {
        _customShowProgress.value = show
        prefs?.edit()?.putBoolean(KEY_CUSTOM_SHOW_PROGRESS, show)?.apply()
    }

    fun setCustomShowMenuBtn(show: Boolean) {
        _customShowMenuBtn.value = show
        prefs?.edit()?.putBoolean(KEY_CUSTOM_SHOW_MENU, show)?.apply()
    }

    fun setParallaxHeroEnabled(enabled: Boolean) {
        _parallaxHeroEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_PARALLAX_HERO_ENABLED, enabled)?.apply()
    }

    fun setParallaxArtTheme(theme: String) {
        val safe = if (theme in listOf("obsidian", "nocturnal", "alpine", "custom_4k")) theme else "obsidian"
        _parallaxArtTheme.value = safe
        prefs?.edit()?.putString(KEY_PARALLAX_ART_THEME, safe)?.apply()
    }

    fun setHighResCoverPath(path: String) {
        _highResCoverPath.value = path
        prefs?.edit()?.putString(KEY_HIGHRES_COVER_PATH, path)?.apply()
    }

    fun resetCustomStyle() {
        setCustomFeedStyle("cards")
        setCustomNavStyle("liquid")
        setCustomDotGrid(true)
        setCustomTopGlow(true)
        setCustomCardRadius(22)
        setCustomThumbRadius(16)
        setCustomCardAlpha(0.90f)
        setCustomFontScale(1.0f)
        setCustomAvatarSize(36)
        setCustomShowAvatar(true)
        setCustomShowDuration(true)
        setCustomShowMeta(true)
        setCustomShowProgress(true)
        setCustomShowMenuBtn(true)
    }

    fun setUiPreset(preset: String) {
        val safe = if (preset in listOf("youtube", "nothing", "custom")) preset else "youtube"
        _uiPreset.value = safe
        prefs?.edit()?.putString(KEY_PRESET, safe)?.apply()
    }

    fun setCustomFeedStyle(style: String) {
        val safe = if (style in listOf("youtube", "cards")) style else "cards"
        _customFeedStyle.value = safe
        prefs?.edit()?.putString(KEY_CUSTOM_FEED, safe)?.apply()
    }

    fun setCustomNavStyle(style: String) {
        val safe = if (style in listOf("youtube", "liquid", "dock", "compact")) style else "liquid"
        _customNavStyle.value = safe
        prefs?.edit()?.putString(KEY_CUSTOM_NAV, safe)?.apply()
    }

    fun setCustomDotGrid(enabled: Boolean) {
        _customDotGrid.value = enabled
        prefs?.edit()?.putBoolean(KEY_CUSTOM_DOTS, enabled)?.apply()
    }

    fun setCustomTopGlow(enabled: Boolean) {
        _customTopGlow.value = enabled
        prefs?.edit()?.putBoolean(KEY_CUSTOM_GLOW, enabled)?.apply()
    }

    fun presetLabel(preset: String): String = when (preset) {
        "nothing" -> "NothingTube"
        "custom" -> "Свой"
        else -> "YouTube"
    }

    fun effectiveFeedStyle(preset: String = _uiPreset.value, customFeed: String = _customFeedStyle.value): String = when (preset) {
        "youtube" -> "youtube"
        "nothing" -> customFeed
        else -> customFeed
    }

    fun effectiveNavStyle(preset: String = _uiPreset.value, customNav: String = _customNavStyle.value, legacyNav: String = "liquid"): String = when (preset) {
        "youtube" -> "youtube"
        "nothing" -> customNav
        else -> customNav
    }

    fun effectiveDotGrid(preset: String = _uiPreset.value, customDots: Boolean = _customDotGrid.value): Boolean = if (preset == "youtube") false else customDots

    fun effectiveTopGlow(preset: String = _uiPreset.value, customGlow: Boolean = _customTopGlow.value, legacyGlow: Boolean = true): Boolean = if (preset == "youtube") false else (customGlow && legacyGlow)

    private fun encodeSet_unused_placeholder() {}
}

private object MenuCustomizationCodec {
    fun encodeSet(set: Set<String>): String {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            val out = LinkedHashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotBlank()) out.add(s)
            }
            out
        } catch (_: Throwable) {
            emptySet()
        }
    }
}

@Immutable
data class CodecSupportInfo(
    val title: String,
    val mimeType: String,
    val isVideo: Boolean,
    val hasHardware: Boolean,
    val hasSoftware: Boolean,
    val maxResolution: String,
    val maxFps: Int,
    val hasHdr: Boolean,
    val primaryDecoder: String
)

object DeviceCodecProbe {
    private data class CodecQuery(val title: String, val mime: String, val isVideo: Boolean)

    private val targets = listOf(
        CodecQuery("AV1 (YouTube 4K/HDR)", "video/av01", true),
        CodecQuery("VP9 (YouTube 2K/4K)", "video/x-vnd.on2.vp9", true),
        CodecQuery("H.264 / AVC", "video/avc", true),
        CodecQuery("H.265 / HEVC", "video/hevc", true),
        CodecQuery("Opus Audio", "audio/opus", false),
        CodecQuery("AAC Audio", "audio/mp4a-latm", false)
    )

    fun probe(): List<CodecSupportInfo> {
        val allCodecs = try {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.toList()
        } catch (_: Throwable) {
            emptyList()
        }
        return targets.map { target ->
            var hasHw = false
            var hasSw = false
            var bestW = 0
            var bestH = 0
            var bestFps = 0
            var hasHdr = false
            var hwName = ""
            var swName = ""

            for (info in allCodecs) {
                if (info.isEncoder) continue
                val matchedType = info.supportedTypes.firstOrNull { it.equals(target.mime, ignoreCase = true) } ?: continue
                val isHw = isHardwareDecoder(info)
                if (isHw) {
                    hasHw = true
                    if (hwName.isBlank()) hwName = info.name
                } else {
                    hasSw = true
                    if (swName.isBlank()) swName = info.name
                }
                if (target.isVideo) {
                    try {
                        val caps = info.getCapabilitiesForType(matchedType)
                        val vc = caps.videoCapabilities
                        if (vc != null) {
                            val mw = vc.supportedWidths.upper
                            val mh = vc.supportedHeights.upper
                            val consider = isHw || !hasHw
                            if (consider && (mw * mh >= bestW * bestH)) {
                                bestW = mw
                                bestH = mh
                                val probeW = minOf(1920, mw)
                                val probeH = minOf(1080, mh)
                                val fps = try {
                                    vc.getSupportedFrameRatesFor(probeW, probeH).upper.toInt()
                                } catch (_: Throwable) {
                                    vc.supportedFrameRates.upper.toInt()
                                }
                                if (fps > bestFps) bestFps = fps.coerceAtMost(240)
                            }
                        }
                        if (hasHdrProfile(target.mime, caps)) hasHdr = true
                    } catch (_: Throwable) {
                    }
                }
            }

            val resLabel = if (!target.isVideo) {
                if (hasHw || hasSw) "Аудио OK" else "Нет"
            } else if (bestW > 0 && bestH > 0) {
                val shortSide = minOf(bestW, bestH)
                val tag = when {
                    shortSide >= 4000 -> "8K"
                    shortSide >= 2000 -> "4K"
                    shortSide >= 1350 -> "2K"
                    shortSide >= 1000 -> "1080p"
                    shortSide >= 680 -> "720p"
                    else -> "${shortSide}p"
                }
                "$tag (${bestW}x${bestH})"
            } else {
                "—"
            }

            CodecSupportInfo(
                title = target.title,
                mimeType = target.mime,
                isVideo = target.isVideo,
                hasHardware = hasHw,
                hasSoftware = hasSw,
                maxResolution = resLabel,
                maxFps = bestFps,
                hasHdr = hasHdr,
                primaryDecoder = hwName.ifBlank { swName.ifBlank { "Не найден" } }
            )
        }
    }

    private fun isHardwareDecoder(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isHardwareAccelerated
        }
        val low = info.name.lowercase(Locale.US)
        val isSw = low.startsWith("omx.google.") || low.startsWith("c2.android.") || low.contains(".sw.") || low.contains("software")
        return !isSw
    }

    private fun hasHdrProfile(mime: String, caps: MediaCodecInfo.CodecCapabilities): Boolean {
        val pls = caps.profileLevels ?: return false
        return when (mime) {
            "video/x-vnd.on2.vp9" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                pls.any {
                    it.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR ||
                        it.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile3HDR
                }
            } else false
            "video/av01" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                pls.any {
                    it.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10 ||
                        it.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10Plus
                }
            } else false
            "video/hevc" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                pls.any { it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 }
            } else false
            else -> false
        }
    }

    fun buildSummaryReport(list: List<CodecSupportInfo>): String = buildString {
        appendLine("=== NothingTube Device Codec Report ===")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
        for (c in list) {
            val mode = when {
                c.hasHardware -> "HW"
                c.hasSoftware -> "SW"
                else -> "NONE"
            }
            val extra = if (c.isVideo) " ${c.maxResolution} ${if (c.maxFps > 0) "${c.maxFps}fps" else ""} ${if (c.hasHdr) "HDR" else ""}" else ""
            appendLine("${c.title}: [$mode]$extra (${c.primaryDecoder})")
        }
    }
}

@Immutable
data class StatsForNerdsSnapshot(
    val videoId: String,
    val engineLabel: String,
    val streamSource: String,
    val videoResFps: String,
    val videoCodec: String,
    val audioCodec: String,
    val bandwidthMbps: String,
    val bufferHealthSec: String,
    val droppedFrames: Int,
    val netTransport: String
)

@OptIn(UnstableApi::class)
fun collectStatsForNerds(
    videoId: String?,
    usingExo: Boolean,
    isLocalFile: Boolean,
    exoPlayer: ExoPlayer,
    bandwidthMeter: DefaultBandwidthMeter,
    webHeight: Int,
    webCurSec: Float,
    webBufSec: Float
): StatsForNerdsSnapshot {
    val netTransport = when {
        NothingDpiProxy.isVpnActive.value -> "VPN"
        NothingDpiProxy.effectiveMode.value != "off" -> "ByeDPI (${NativeByeDpiEngine.activePresetTitle.value})"
        else -> "Direct"
    }
    if (!usingExo) {
        val bufHealth = (webBufSec - webCurSec).coerceAtLeast(0f)
        return StatsForNerdsSnapshot(
            videoId = videoId ?: "—",
            engineLabel = "WebView",
            streamSource = YouTubeRepository.lastStreamSource,
            videoResFps = if (webHeight > 0) "${webHeight}p" else "Авто",
            videoCodec = "Chromium Media",
            audioCodec = "WebAudio",
            bandwidthMbps = "—",
            bufferHealthSec = String.format(Locale.US, "%.1f с", bufHealth),
            droppedFrames = 0,
            netTransport = netTransport
        )
    }
    val vf = exoPlayer.videoFormat
    val af = exoPlayer.audioFormat
    val w = vf?.width ?: 0
    val h = vf?.height ?: 0
    val fps = vf?.frameRate?.takeIf { it > 1f }?.toInt() ?: 0
    val resStr = when {
        w > 0 && h > 0 && fps > 0 -> "${w}x${h} @ ${fps}fps"
        w > 0 && h > 0 -> "${w}x${h}"
        else -> "—"
    }
    val vBr = vf?.bitrate?.takeIf { it > 0 }?.let { String.format(Locale.US, " • %.1f Mbps", it / 1_000_000.0) } ?: ""
    val vCodecStr = ((vf?.codecs?.takeIf { it.isNotBlank() } ?: vf?.sampleMimeType?.substringAfter("/")) ?: "—") + vBr
    val aBr = af?.bitrate?.takeIf { it > 0 }?.let { " • ${it / 1000} kbps" } ?: ""
    val aRate = af?.sampleRate?.takeIf { it > 0 }?.let { " • ${it / 1000}kHz" } ?: ""
    val aCodecStr = ((af?.codecs?.takeIf { it.isNotBlank() } ?: af?.sampleMimeType?.substringAfter("/")) ?: "—") + aBr + aRate
    val bps = bandwidthMeter.bitrateEstimate
    val bwStr = if (bps > 0L) String.format(Locale.US, "%.1f Mbps", bps / 1_000_000.0) else "—"
    val curMs = exoPlayer.currentPosition.coerceAtLeast(0L)
    val bufMs = exoPlayer.bufferedPosition.coerceAtLeast(curMs)
    val bufHealthSec = ((bufMs - curMs) / 1000.0).coerceAtLeast(0.0)
    val dropped = try { exoPlayer.videoDecoderCounters?.droppedBufferCount ?: 0 } catch (_: Throwable) { 0 }
    return StatsForNerdsSnapshot(
        videoId = videoId ?: if (isLocalFile) "LOCAL" else "—",
        engineLabel = if (isLocalFile) "ExoPlayer (Офлайн)" else "ExoPlayer",
        streamSource = if (isLocalFile) "Локальный файл" else "${YouTubeRepository.lastStreamSource} (${YouTubeRepository.lastStreamLoadMs} мс)",
        videoResFps = resStr,
        videoCodec = vCodecStr,
        audioCodec = aCodecStr,
        bandwidthMbps = bwStr,
        bufferHealthSec = String.format(Locale.US, "%.1f с", bufHealthSec),
        droppedFrames = dropped,
        netTransport = netTransport
    )
}
