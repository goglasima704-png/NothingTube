package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

object AppSettings {
    private const val PREFS_NAME = "nothingtube_settings"
    private const val KEY_AUTO_SKIP_ADS = "auto_skip_ads"
    private const val KEY_SUBTITLE_SIZE = "subtitle_size_sp"
    private const val KEY_SUBTITLE_ALIGN = "subtitle_align"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_MINI_PLAYER = "mini_player_enabled"
    private const val KEY_PIP_ENABLED = "pip_enabled"
    private const val KEY_SWIPE_GESTURES = "swipe_gestures_enabled"
    private const val KEY_BRIGHTNESS_ON_LEFT = "brightness_on_left"
    private const val KEY_BRIGHTNESS_ZONE_PCT = "brightness_zone_pct"
    private const val KEY_VOLUME_ZONE_PCT = "volume_zone_pct"
    private const val KEY_GESTURE_HUD_SCALE = "gesture_hud_scale"
    private const val KEY_AI_ENHANCE_MODE = "ai_enhance_mode"
    private const val KEY_AI_ENHANCE_STRENGTH = "ai_enhance_strength"
    private const val KEY_WIFI_QUALITY = "wifi_quality_height"
    private const val KEY_MOBILE_QUALITY = "mobile_quality_height"
    private const val KEY_SB_ENABLED = "sb_enabled"
    private const val KEY_SB_CATEGORIES = "sb_categories_csv"
    private const val KEY_SHOW_QUICK_NOTIFS = "ui_show_quick_notifs"
    private const val KEY_SHOW_QUICK_QUALITY = "ui_show_quick_quality"
    private const val KEY_SHOW_CATEGORIES_ROW = "ui_show_categories_row"
    private const val KEY_CATEGORIES_ABOVE_QUICK = "ui_categories_above_quick"
    private const val KEY_NAV_TAB_ORDER = "ui_nav_tab_order_csv"
    private const val KEY_HIDDEN_NAV_TABS = "ui_hidden_nav_tabs_csv"
    private const val KEY_NAV_BAR_POSITION = "ui_nav_bar_position"
    private const val KEY_NAV_BAR_STYLE = "ui_nav_bar_style"
    private const val KEY_MINI_PLAYER_CORNER = "ui_mini_player_corner"
    private const val KEY_COMPACT_FEED_CARDS = "ui_compact_feed_cards"
    private const val KEY_STARTUP_ANIM = "ui_startup_animation"
    private const val KEY_DPI_MODE = "net_dpi_bypass_mode"
    private const val KEY_DPI_AUTO_VPN = "net_dpi_auto_vpn"
    private const val KEY_NATIVE_DPI_PRESET = "net_native_dpi_preset"
    private const val KEY_NATIVE_DPI_PRESET_WIFI = "net_native_dpi_preset_wifi"
    private const val KEY_NATIVE_DPI_PRESET_MOBILE = "net_native_dpi_preset_mobile"
    private const val KEY_NATIVE_DPI_CUSTOM_ARGS = "net_native_dpi_custom_args"
    private const val KEY_DPI_MIGRATED_171 = "net_dpi_migrated_171"
    private const val KEY_DPI_MIGRATED_172 = "net_dpi_migrated_172"
    private const val KEY_DPI_MIGRATED_2417 = "net_dpi_migrated_2417"
    private const val KEY_PL_SHOW_AI = "pl_show_ai"
    private const val KEY_PL_SHOW_NET_Q = "pl_show_net_q"
    private const val KEY_PL_SHOW_SB = "pl_show_sb"
    private const val KEY_PL_SHOW_GESTURES = "pl_show_gestures"
    private const val KEY_PL_SHOW_DPI = "pl_show_dpi"
    private const val KEY_PL_SHOW_LOCK = "pl_show_lock"
    private const val KEY_PL_SHOW_QUALITY = "pl_show_quality"
    private const val KEY_PL_SHOW_SPEED = "pl_show_speed"
    private const val KEY_PL_SHOW_SUBS = "pl_show_subs"
    private const val KEY_PL_SHOW_NIGHT_AUDIO = "pl_show_night_audio"
    private const val KEY_NIGHT_AUDIO = "player_night_audio"
    private const val KEY_TAB_TRANSITIONS = "ui_tab_transitions"
    private const val KEY_HAPTIC_PROFILE = "sys_haptic_profile"
    private const val KEY_ANTI_CLICKBAIT = "feed_anti_clickbait"
    private const val KEY_ANTI_CLICKBAIT_TITLES = "feed_anti_clickbait_titles"
    private const val KEY_ANTI_CLICKBAIT_THUMBS = "feed_anti_clickbait_thumbs"
    private const val KEY_ANTI_CLICKBAIT_API = "feed_anti_clickbait_api"
    private const val KEY_HUD_BTN_SCALE = "hud_btn_scale"
    private const val KEY_HUD_SHOW_CAPTIONS = "hud_show_captions"
    private const val KEY_HUD_SHOW_PREV_NEXT = "hud_show_prev_next"
    private const val KEY_HUD_SHOW_ZOOM = "hud_show_zoom"
    private const val KEY_HUD_SHOW_MUTE = "hud_show_mute"
    private const val KEY_HUD_SHOW_CHAPTER = "hud_show_chapter"
    private const val KEY_HUD_SHOW_ACTIONS = "hud_show_actions"
    private const val KEY_HUD_ACTIONS_ALIGN = "hud_actions_align"
    private const val KEY_DTAP_SEEK_ENABLED = "gest_dtap_seek_enabled"
    private const val KEY_DTAP_SEEK_SEC = "gest_dtap_seek_sec"
    private const val KEY_HOLD_SPEED_ENABLED = "gest_hold_speed_enabled"
    private const val KEY_HOLD_SPEED_RATE = "gest_hold_speed_rate"
    private const val KEY_PINCH_ZOOM_ENABLED = "gest_pinch_zoom_enabled"
    private const val KEY_DEFAULT_ZOOM_FILL = "player_default_zoom_fill"
    private const val KEY_TARGET_FPS = "display_target_fps"
    private const val KEY_SAFE_DTAP_ZONE = "gest_safe_dtap_zone"
    private const val KEY_ACCENT_COLOR = "ui_accent_color"
    private const val KEY_AMBILIGHT_ENABLED = "ui_ambilight_enabled"
    private const val KEY_AMBILIGHT_INTENSITY = "ui_ambilight_intensity"
    private const val KEY_AMBILIGHT_LIVE = "ui_ambilight_live"
    private const val KEY_TOP_GLOW_ENABLED = "ui_top_glow_enabled"
    private const val KEY_WALLPAPER_PATH = "ui_wallpaper_path"
    private const val KEY_WALLPAPER_DIM = "ui_wallpaper_dim"
    private const val KEY_LITE_MODE = "perf_lite_mode"
    private const val KEY_MINI_STYLE = "ui_mini_player_style"
    private const val KEY_CUSTOM_ACCENT_ARGB = "ui_custom_accent_argb"
    private const val KEY_CUSTOM_TEXT_ENABLED = "ui_custom_text_enabled"
    private const val KEY_CUSTOM_TEXT_ARGB = "ui_custom_text_argb"
    private const val KEY_ONBOARDING_DONE = "ui_onboarding_done_v200"
    private const val KEY_AUTO_YT_RU_DUB = "player_auto_yt_ru_dub"
    private const val KEY_ALLOW_YANDEX_VOT = "player_allow_yandex_vot"
    private const val KEY_BACKGROUND_PLAYBACK = "player_background_playback"
    private const val KEY_SCREEN_OFF_PLAYBACK = "player_screen_off_playback"
    private const val KEY_NEW_YEAR_MODE = "ui_new_year_mode"
    private const val KEY_SNOW_INTENSITY = "ui_snow_intensity"
    private const val KEY_SNOW_SPEED = "ui_snow_speed"
    private const val KEY_SNOW_OVER_CONTENT = "ui_snow_over_content"
    private const val KEY_DOWNLOAD_WIFI_ONLY = "dl_wifi_only"
    private const val KEY_ASK_LINK_OPEN = "sys_ask_link_open"
    private const val KEY_FEED_LIVE_PREVIEW = "feed_live_preview"
    private const val KEY_AUTO_DL_FAV_CHANNELS = "dl_auto_fav_channels"
    private const val KEY_FEED_PREVIEW_WIFI_ONLY = "feed_preview_wifi_only"
    private const val KEY_AUTOPLAY_NEXT = "player_autoplay_next"
    private const val KEY_CAPTIONS_DEFAULT = "player_captions_default"
    private const val KEY_STATS_NERDS_DEFAULT = "player_stats_nerds_default"
    private const val KEY_RESTRICTED_MODE = "yt_restricted_mode"
    private const val KEY_CONTENT_REGION = "yt_content_region"
    private const val KEY_HIGH_AUDIO_QUALITY = "player_high_audio_quality"
    private const val KEY_A11Y_CONTROLS = "a11y_controls_enabled"
    private const val KEY_A11Y_HIDE_SEC = "a11y_hide_sec"
    private const val KEY_BREAK_REMINDER_MIN = "tm_break_reminder_min"
    private const val KEY_BEDTIME_ENABLED = "tm_bedtime_enabled"
    private const val KEY_BEDTIME_HOUR = "tm_bedtime_hour"
    private const val KEY_SHORTS_LIMIT_MIN = "tm_shorts_limit_min"

    val defaultNavTabOrder = listOf("feed", "chats", "shorts", "downloads", "profile", "system")
    val defaultSbCategories = setOf("sponsor", "selfpromo")
    val allSbCategories = listOf(
        "sponsor",
        "selfpromo",
        "intro",
        "outro",
        "interaction",
        "preview",
        "filler",
        "music_offtopic"
    )

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _autoSkipAds = MutableStateFlow(true)
    val autoSkipAds: StateFlow<Boolean> = _autoSkipAds.asStateFlow()

    private val _subtitleSizeSp = MutableStateFlow(16)
    val subtitleSizeSp: StateFlow<Int> = _subtitleSizeSp.asStateFlow()

    private val _subtitleAlign = MutableStateFlow("center")
    val subtitleAlign: StateFlow<String> = _subtitleAlign.asStateFlow()

    private val _themeMode = MutableStateFlow("system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _miniPlayerEnabled = MutableStateFlow(true)
    val miniPlayerEnabled: StateFlow<Boolean> = _miniPlayerEnabled.asStateFlow()

    private val _pipEnabled = MutableStateFlow(true)
    val pipEnabled: StateFlow<Boolean> = _pipEnabled.asStateFlow()

    private val _swipeGesturesEnabled = MutableStateFlow(true)
    val swipeGesturesEnabled: StateFlow<Boolean> = _swipeGesturesEnabled.asStateFlow()

    private val _brightnessOnLeft = MutableStateFlow(true)
    val brightnessOnLeft: StateFlow<Boolean> = _brightnessOnLeft.asStateFlow()

    private val _brightnessZonePercent = MutableStateFlow(35)
    val brightnessZonePercent: StateFlow<Int> = _brightnessZonePercent.asStateFlow()

    private val _volumeZonePercent = MutableStateFlow(35)
    val volumeZonePercent: StateFlow<Int> = _volumeZonePercent.asStateFlow()

    private val _gestureHudScale = MutableStateFlow(1.0f)
    val gestureHudScale: StateFlow<Float> = _gestureHudScale.asStateFlow()

    private val _aiEnhanceMode = MutableStateFlow("off")
    val aiEnhanceMode: StateFlow<String> = _aiEnhanceMode.asStateFlow()

    private val _aiEnhanceStrength = MutableStateFlow(0.75f)
    val aiEnhanceStrength: StateFlow<Float> = _aiEnhanceStrength.asStateFlow()

    private val _wifiQualityHeight = MutableStateFlow(0)
    val wifiQualityHeight: StateFlow<Int> = _wifiQualityHeight.asStateFlow()

    private val _mobileQualityHeight = MutableStateFlow(0)
    val mobileQualityHeight: StateFlow<Int> = _mobileQualityHeight.asStateFlow()

    private val _sbEnabled = MutableStateFlow(true)
    val sbEnabled: StateFlow<Boolean> = _sbEnabled.asStateFlow()

    private val _sbCategories = MutableStateFlow(defaultSbCategories)
    val sbCategories: StateFlow<Set<String>> = _sbCategories.asStateFlow()

    private val _showQuickNotifs = MutableStateFlow(true)
    val showQuickNotifs: StateFlow<Boolean> = _showQuickNotifs.asStateFlow()

    private val _showQuickQuality = MutableStateFlow(true)
    val showQuickQuality: StateFlow<Boolean> = _showQuickQuality.asStateFlow()

    private val _showCategoriesRow = MutableStateFlow(true)
    val showCategoriesRow: StateFlow<Boolean> = _showCategoriesRow.asStateFlow()

    private val _categoriesAboveQuickBar = MutableStateFlow(false)
    val categoriesAboveQuickBar: StateFlow<Boolean> = _categoriesAboveQuickBar.asStateFlow()

    private val _navTabOrder = MutableStateFlow(defaultNavTabOrder)
    val navTabOrder: StateFlow<List<String>> = _navTabOrder.asStateFlow()

    private val _hiddenNavTabs = MutableStateFlow<Set<String>>(emptySet())
    val hiddenNavTabs: StateFlow<Set<String>> = _hiddenNavTabs.asStateFlow()

    private val _navBarPosition = MutableStateFlow("bottom")
    val navBarPosition: StateFlow<String> = _navBarPosition.asStateFlow()

    private val _navBarStyle = MutableStateFlow("liquid")
    val navBarStyle: StateFlow<String> = _navBarStyle.asStateFlow()

    private val _miniPlayerCorner = MutableStateFlow("bottom_end")
    val miniPlayerCorner: StateFlow<String> = _miniPlayerCorner.asStateFlow()

    private val _compactFeedCards = MutableStateFlow(false)
    val compactFeedCards: StateFlow<Boolean> = _compactFeedCards.asStateFlow()

    private val _startupAnimationEnabled = MutableStateFlow(true)
    val startupAnimationEnabled: StateFlow<Boolean> = _startupAnimationEnabled.asStateFlow()

    private val _dpiBypassMode = MutableStateFlow("off")
    val dpiBypassMode: StateFlow<String> = _dpiBypassMode.asStateFlow()

    private val _dpiAutoVpn = MutableStateFlow(true)
    val dpiAutoVpn: StateFlow<Boolean> = _dpiAutoVpn.asStateFlow()

    private val _nativeDpiPreset = MutableStateFlow("best_13_13")
    val nativeDpiPreset: StateFlow<String> = _nativeDpiPreset.asStateFlow()

    private val _nativeDpiPresetWifi = MutableStateFlow("best_13_13")
    val nativeDpiPresetWifi: StateFlow<String> = _nativeDpiPresetWifi.asStateFlow()

    private val _nativeDpiPresetMobile = MutableStateFlow("split_ladder_13")
    val nativeDpiPresetMobile: StateFlow<String> = _nativeDpiPresetMobile.asStateFlow()

    private val _nativeDpiCustomArgs = MutableStateFlow("")
    val nativeDpiCustomArgs: StateFlow<String> = _nativeDpiCustomArgs.asStateFlow()

    private val _playerShowAi = MutableStateFlow(true)
    val playerShowAi: StateFlow<Boolean> = _playerShowAi.asStateFlow()

    private val _playerShowNetQuality = MutableStateFlow(true)
    val playerShowNetQuality: StateFlow<Boolean> = _playerShowNetQuality.asStateFlow()

    private val _playerShowSponsorBlock = MutableStateFlow(true)
    val playerShowSponsorBlock: StateFlow<Boolean> = _playerShowSponsorBlock.asStateFlow()

    private val _playerShowGestures = MutableStateFlow(true)
    val playerShowGestures: StateFlow<Boolean> = _playerShowGestures.asStateFlow()

    private val _playerShowDpi = MutableStateFlow(true)
    val playerShowDpi: StateFlow<Boolean> = _playerShowDpi.asStateFlow()

    private val _playerShowLock = MutableStateFlow(true)
    val playerShowLock: StateFlow<Boolean> = _playerShowLock.asStateFlow()

    private val _playerShowQuality = MutableStateFlow(true)
    val playerShowQuality: StateFlow<Boolean> = _playerShowQuality.asStateFlow()

    private val _playerShowSpeed = MutableStateFlow(true)
    val playerShowSpeed: StateFlow<Boolean> = _playerShowSpeed.asStateFlow()

    private val _playerShowSubtitles = MutableStateFlow(true)
    val playerShowSubtitles: StateFlow<Boolean> = _playerShowSubtitles.asStateFlow()

    private val _playerShowNightAudio = MutableStateFlow(true)
    val playerShowNightAudio: StateFlow<Boolean> = _playerShowNightAudio.asStateFlow()

    private val _nightAudioEnabled = MutableStateFlow(false)
    val nightAudioEnabled: StateFlow<Boolean> = _nightAudioEnabled.asStateFlow()

    private val _tabTransitionsEnabled = MutableStateFlow(true)
    val tabTransitionsEnabled: StateFlow<Boolean> = _tabTransitionsEnabled.asStateFlow()

    private val _hapticProfile = MutableStateFlow("standard")
    val hapticProfile: StateFlow<String> = _hapticProfile.asStateFlow()

    private val _antiClickbaitEnabled = MutableStateFlow(false)
    val antiClickbaitEnabled: StateFlow<Boolean> = _antiClickbaitEnabled.asStateFlow()

    private val _antiClickbaitTitles = MutableStateFlow(true)
    val antiClickbaitTitles: StateFlow<Boolean> = _antiClickbaitTitles.asStateFlow()

    private val _antiClickbaitThumbs = MutableStateFlow(true)
    val antiClickbaitThumbs: StateFlow<Boolean> = _antiClickbaitThumbs.asStateFlow()

    private val _antiClickbaitDeArrowApi = MutableStateFlow(true)
    val antiClickbaitDeArrowApi: StateFlow<Boolean> = _antiClickbaitDeArrowApi.asStateFlow()

    private val _hudButtonScale = MutableStateFlow(1.0f)
    val hudButtonScale: StateFlow<Float> = _hudButtonScale.asStateFlow()

    private val _hudShowCaptions = MutableStateFlow(true)
    val hudShowCaptions: StateFlow<Boolean> = _hudShowCaptions.asStateFlow()

    private val _hudShowPrevNext = MutableStateFlow(true)
    val hudShowPrevNext: StateFlow<Boolean> = _hudShowPrevNext.asStateFlow()

    private val _hudShowZoomBtn = MutableStateFlow(true)
    val hudShowZoomBtn: StateFlow<Boolean> = _hudShowZoomBtn.asStateFlow()

    private val _hudShowMuteBtn = MutableStateFlow(true)
    val hudShowMuteBtn: StateFlow<Boolean> = _hudShowMuteBtn.asStateFlow()

    private val _hudShowChapter = MutableStateFlow(true)
    val hudShowChapter: StateFlow<Boolean> = _hudShowChapter.asStateFlow()

    private val _hudShowActionsRow = MutableStateFlow(true)
    val hudShowActionsRow: StateFlow<Boolean> = _hudShowActionsRow.asStateFlow()

    private val _hudActionsAlign = MutableStateFlow("start")
    val hudActionsAlign: StateFlow<String> = _hudActionsAlign.asStateFlow()

    private val _doubleTapSeekEnabled = MutableStateFlow(true)
    val doubleTapSeekEnabled: StateFlow<Boolean> = _doubleTapSeekEnabled.asStateFlow()

    private val _doubleTapSeekSec = MutableStateFlow(10)
    val doubleTapSeekSec: StateFlow<Int> = _doubleTapSeekSec.asStateFlow()

    private val _holdSpeedEnabled = MutableStateFlow(true)
    val holdSpeedEnabled: StateFlow<Boolean> = _holdSpeedEnabled.asStateFlow()

    private val _holdSpeedRate = MutableStateFlow(2.0f)
    val holdSpeedRate: StateFlow<Float> = _holdSpeedRate.asStateFlow()

    private val _pinchZoomEnabled = MutableStateFlow(true)
    val pinchZoomEnabled: StateFlow<Boolean> = _pinchZoomEnabled.asStateFlow()

    private val _defaultZoomFill = MutableStateFlow(false)
    val defaultZoomFill: StateFlow<Boolean> = _defaultZoomFill.asStateFlow()

    private val _targetFps = MutableStateFlow(120)
    val targetFps: StateFlow<Int> = _targetFps.asStateFlow()

    private val _safeDoubleTapZone = MutableStateFlow(true)
    val safeDoubleTapZone: StateFlow<Boolean> = _safeDoubleTapZone.asStateFlow()

    private val _accentColor = MutableStateFlow("red")
    val accentColor: StateFlow<String> = _accentColor.asStateFlow()

    private val _ambilightEnabled = MutableStateFlow(true)
    val ambilightEnabled: StateFlow<Boolean> = _ambilightEnabled.asStateFlow()

    private val _ambilightIntensity = MutableStateFlow(0.58f)
    val ambilightIntensity: StateFlow<Float> = _ambilightIntensity.asStateFlow()

    private val _ambilightLiveMode = MutableStateFlow(true)
    val ambilightLiveMode: StateFlow<Boolean> = _ambilightLiveMode.asStateFlow()

    private val _topGlowEnabled = MutableStateFlow(true)
    val topGlowEnabled: StateFlow<Boolean> = _topGlowEnabled.asStateFlow()

    private val _wallpaperPath = MutableStateFlow("")
    val wallpaperPath: StateFlow<String> = _wallpaperPath.asStateFlow()

    private val _wallpaperDim = MutableStateFlow(0.68f)
    val wallpaperDim: StateFlow<Float> = _wallpaperDim.asStateFlow()

    private val _liteModeEnabled = MutableStateFlow(false)
    val liteModeEnabled: StateFlow<Boolean> = _liteModeEnabled.asStateFlow()

    private val _miniPlayerStyle = MutableStateFlow("docked")
    val miniPlayerStyle: StateFlow<String> = _miniPlayerStyle.asStateFlow()

    private val _customAccentArgb = MutableStateFlow(0xFFD71921L)
    val customAccentArgb: StateFlow<Long> = _customAccentArgb.asStateFlow()

    private val _customTextColorEnabled = MutableStateFlow(false)
    val customTextColorEnabled: StateFlow<Boolean> = _customTextColorEnabled.asStateFlow()

    private val _customTextArgb = MutableStateFlow(0xFFFFFFFFL)
    val customTextArgb: StateFlow<Long> = _customTextArgb.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(true)
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _autoYtRuDub = MutableStateFlow(true)
    val autoYtRuDub: StateFlow<Boolean> = _autoYtRuDub.asStateFlow()

    private val _allowYandexVotFallback = MutableStateFlow(false)
    val allowYandexVotFallback: StateFlow<Boolean> = _allowYandexVotFallback.asStateFlow()

    private val _backgroundPlaybackEnabled = MutableStateFlow(false)
    val backgroundPlaybackEnabled: StateFlow<Boolean> = _backgroundPlaybackEnabled.asStateFlow()

    private val _screenOffPlaybackEnabled = MutableStateFlow(false)
    val screenOffPlaybackEnabled: StateFlow<Boolean> = _screenOffPlaybackEnabled.asStateFlow()

    private val _newYearModeEnabled = MutableStateFlow(true)
    val newYearModeEnabled: StateFlow<Boolean> = _newYearModeEnabled.asStateFlow()

    private val _snowIntensity = MutableStateFlow(0.8f)
    val snowIntensity: StateFlow<Float> = _snowIntensity.asStateFlow()

    private val _snowSpeed = MutableStateFlow(1.0f)
    val snowSpeed: StateFlow<Float> = _snowSpeed.asStateFlow()

    private val _snowOverContent = MutableStateFlow(false)
    val snowOverContent: StateFlow<Boolean> = _snowOverContent.asStateFlow()

    private val _downloadWifiOnly = MutableStateFlow(false)
    val downloadWifiOnly: StateFlow<Boolean> = _downloadWifiOnly.asStateFlow()

    private val _askBeforeOpeningLinks = MutableStateFlow(true)
    val askBeforeOpeningLinks: StateFlow<Boolean> = _askBeforeOpeningLinks.asStateFlow()

    private val _feedLivePreviewEnabled = MutableStateFlow(true)
    val feedLivePreviewEnabled: StateFlow<Boolean> = _feedLivePreviewEnabled.asStateFlow()

    private val _autoDownloadFavChannels = MutableStateFlow(true)
    val autoDownloadFavChannels: StateFlow<Boolean> = _autoDownloadFavChannels.asStateFlow()

    private val _feedPreviewWifiOnly = MutableStateFlow(false)
    val feedPreviewWifiOnly: StateFlow<Boolean> = _feedPreviewWifiOnly.asStateFlow()

    private val _autoplayNextEnabled = MutableStateFlow(true)
    val autoplayNextEnabled: StateFlow<Boolean> = _autoplayNextEnabled.asStateFlow()

    private val _captionsDefaultEnabled = MutableStateFlow(false)
    val captionsDefaultEnabled: StateFlow<Boolean> = _captionsDefaultEnabled.asStateFlow()

    private val _statsForNerdsDefault = MutableStateFlow(false)
    val statsForNerdsDefault: StateFlow<Boolean> = _statsForNerdsDefault.asStateFlow()

    private val _restrictedModeEnabled = MutableStateFlow(false)
    val restrictedModeEnabled: StateFlow<Boolean> = _restrictedModeEnabled.asStateFlow()

    private val _contentRegion = MutableStateFlow("RU")
    val contentRegion: StateFlow<String> = _contentRegion.asStateFlow()

    private val _highAudioQuality = MutableStateFlow(true)
    val highAudioQuality: StateFlow<Boolean> = _highAudioQuality.asStateFlow()

    private val _a11yControlsEnabled = MutableStateFlow(false)
    val a11yControlsEnabled: StateFlow<Boolean> = _a11yControlsEnabled.asStateFlow()

    private val _a11yHideDelaySec = MutableStateFlow(0)
    val a11yHideDelaySec: StateFlow<Int> = _a11yHideDelaySec.asStateFlow()

    private val _breakReminderMinutes = MutableStateFlow(0)
    val breakReminderMinutes: StateFlow<Int> = _breakReminderMinutes.asStateFlow()

    private val _bedtimeReminderEnabled = MutableStateFlow(false)
    val bedtimeReminderEnabled: StateFlow<Boolean> = _bedtimeReminderEnabled.asStateFlow()

    private val _bedtimeHour = MutableStateFlow(23)
    val bedtimeHour: StateFlow<Int> = _bedtimeHour.asStateFlow()

    private val _shortsDailyLimitMinutes = MutableStateFlow(0)
    val shortsDailyLimitMinutes: StateFlow<Int> = _shortsDailyLimitMinutes.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _autoSkipAds.value = sp.getBoolean(KEY_AUTO_SKIP_ADS, true)
            _subtitleSizeSp.value = sp.getInt(KEY_SUBTITLE_SIZE, 16).coerceIn(12, 28)
            val savedAlign = sp.getString(KEY_SUBTITLE_ALIGN, "center") ?: "center"
            _subtitleAlign.value = if (savedAlign in listOf("left", "center", "right")) savedAlign else "center"
            val savedTheme = sp.getString(KEY_THEME_MODE, "system") ?: "system"
            _themeMode.value = if (savedTheme in listOf("system", "dark", "light")) savedTheme else "system"
            _miniPlayerEnabled.value = sp.getBoolean(KEY_MINI_PLAYER, true)
            _pipEnabled.value = sp.getBoolean(KEY_PIP_ENABLED, true)
            _swipeGesturesEnabled.value = sp.getBoolean(KEY_SWIPE_GESTURES, true)
            _brightnessOnLeft.value = sp.getBoolean(KEY_BRIGHTNESS_ON_LEFT, true)
            _brightnessZonePercent.value = sp.getInt(KEY_BRIGHTNESS_ZONE_PCT, 35).coerceIn(15, 50)
            _volumeZonePercent.value = sp.getInt(KEY_VOLUME_ZONE_PCT, 35).coerceIn(15, 50)
            _gestureHudScale.value = sp.getFloat(KEY_GESTURE_HUD_SCALE, 1.0f).coerceIn(0.75f, 1.8f)
            val savedAi = sp.getString(KEY_AI_ENHANCE_MODE, "off") ?: "off"
            _aiEnhanceMode.value = if (savedAi in listOf("off", "auto", "sharp", "vivid")) savedAi else "off"
            _aiEnhanceStrength.value = sp.getFloat(KEY_AI_ENHANCE_STRENGTH, 0.75f).coerceIn(0.2f, 1.0f)
            _wifiQualityHeight.value = sp.getInt(KEY_WIFI_QUALITY, 0)
            _mobileQualityHeight.value = sp.getInt(KEY_MOBILE_QUALITY, 0)
            _sbEnabled.value = sp.getBoolean(KEY_SB_ENABLED, true)
            val sbCsv = sp.getString(KEY_SB_CATEGORIES, null)
            _sbCategories.value = if (sbCsv == null) {
                defaultSbCategories
            } else {
                sbCsv.split(",").map { it.trim() }.filter { it in allSbCategories }.toSet()
            }
            _showQuickNotifs.value = sp.getBoolean(KEY_SHOW_QUICK_NOTIFS, true)
            _showQuickQuality.value = sp.getBoolean(KEY_SHOW_QUICK_QUALITY, true)
            _showCategoriesRow.value = sp.getBoolean(KEY_SHOW_CATEGORIES_ROW, true)
            _categoriesAboveQuickBar.value = sp.getBoolean(KEY_CATEGORIES_ABOVE_QUICK, false)
            _navTabOrder.value = parseNavOrder(sp.getString(KEY_NAV_TAB_ORDER, null))
            val hiddenCsv = sp.getString(KEY_HIDDEN_NAV_TABS, "") ?: ""
            _hiddenNavTabs.value = hiddenCsv.split(",")
                .map { it.trim() }
                .filter { it in listOf("chats", "shorts", "downloads", "profile") }
                .toSet()
            val pos = sp.getString(KEY_NAV_BAR_POSITION, "bottom") ?: "bottom"
            _navBarPosition.value = if (pos in listOf("bottom", "top")) pos else "bottom"
            val style = sp.getString(KEY_NAV_BAR_STYLE, "liquid") ?: "liquid"
            _navBarStyle.value = if (style in listOf("liquid", "dock", "compact")) style else "liquid"
            val corner = sp.getString(KEY_MINI_PLAYER_CORNER, "bottom_end") ?: "bottom_end"
            _miniPlayerCorner.value = if (corner in listOf("bottom_end", "bottom_start", "top_end", "top_start")) corner else "bottom_end"
            _compactFeedCards.value = sp.getBoolean(KEY_COMPACT_FEED_CARDS, false)
            _startupAnimationEnabled.value = sp.getBoolean(KEY_STARTUP_ANIM, true)
            val savedDpi = sp.getString(KEY_DPI_MODE, "native_byedpi") ?: "native_byedpi"
            _dpiBypassMode.value = if (savedDpi in listOf("off", "native_byedpi", "tls_split", "tls_multi", "external_byedpi")) savedDpi else "native_byedpi"
            _dpiAutoVpn.value = sp.getBoolean(KEY_DPI_AUTO_VPN, true)
            _nativeDpiCustomArgs.value = sp.getString(KEY_NATIVE_DPI_CUSTOM_ARGS, "") ?: ""
            val savedPreset = sp.getString(KEY_NATIVE_DPI_PRESET, "best_13_13") ?: "best_13_13"
            _nativeDpiPreset.value = NativeByeDpiEngine.findPreset(savedPreset).id
            val savedWifi = sp.getString(KEY_NATIVE_DPI_PRESET_WIFI, "best_13_13") ?: "best_13_13"
            _nativeDpiPresetWifi.value = NativeByeDpiEngine.findPreset(savedWifi).id
            val savedMobile = sp.getString(KEY_NATIVE_DPI_PRESET_MOBILE, "split_ladder_13") ?: "split_ladder_13"
            _nativeDpiPresetMobile.value = NativeByeDpiEngine.findPreset(savedMobile).id
            if (!sp.getBoolean(KEY_DPI_MIGRATED_172, false)) {
                val nextMode = if (_dpiBypassMode.value == "off") "off" else "native_byedpi"
                _dpiBypassMode.value = nextMode
                _dpiAutoVpn.value = true
                if (_nativeDpiPresetWifi.value != "custom") _nativeDpiPresetWifi.value = "ru_cascade_2026"
                if (_nativeDpiPresetMobile.value != "custom") _nativeDpiPresetMobile.value = "tspu_16kb_breaker"
                sp.edit()
                    .putString(KEY_DPI_MODE, nextMode)
                    .putBoolean(KEY_DPI_AUTO_VPN, true)
                    .putString(KEY_NATIVE_DPI_PRESET_WIFI, _nativeDpiPresetWifi.value)
                    .putString(KEY_NATIVE_DPI_PRESET_MOBILE, _nativeDpiPresetMobile.value)
                    .putBoolean(KEY_DPI_MIGRATED_171, true)
                    .putBoolean(KEY_DPI_MIGRATED_172, true)
                    .putBoolean(KEY_DPI_MIGRATED_2417, true)
                    .apply()
            } else if (!sp.getBoolean(KEY_DPI_MIGRATED_2417, false)) {
                if (_nativeDpiPresetWifi.value == "best_13_13") _nativeDpiPresetWifi.value = "ru_cascade_2026"
                if (_nativeDpiPresetMobile.value == "split_ladder_13" || _nativeDpiPresetMobile.value == "best_13_13") {
                    _nativeDpiPresetMobile.value = "tspu_16kb_breaker"
                }
                if (_nativeDpiPreset.value == "best_13_13") _nativeDpiPreset.value = "ru_cascade_2026"
                sp.edit()
                    .putString(KEY_NATIVE_DPI_PRESET, _nativeDpiPreset.value)
                    .putString(KEY_NATIVE_DPI_PRESET_WIFI, _nativeDpiPresetWifi.value)
                    .putString(KEY_NATIVE_DPI_PRESET_MOBILE, _nativeDpiPresetMobile.value)
                    .putBoolean(KEY_DPI_MIGRATED_2417, true)
                    .apply()
            }
            _playerShowAi.value = sp.getBoolean(KEY_PL_SHOW_AI, true)
            _playerShowNetQuality.value = sp.getBoolean(KEY_PL_SHOW_NET_Q, true)
            _playerShowSponsorBlock.value = sp.getBoolean(KEY_PL_SHOW_SB, true)
            _playerShowGestures.value = sp.getBoolean(KEY_PL_SHOW_GESTURES, true)
            _playerShowDpi.value = sp.getBoolean(KEY_PL_SHOW_DPI, true)
            _playerShowLock.value = sp.getBoolean(KEY_PL_SHOW_LOCK, true)
            _playerShowQuality.value = sp.getBoolean(KEY_PL_SHOW_QUALITY, true)
            _playerShowSpeed.value = sp.getBoolean(KEY_PL_SHOW_SPEED, true)
            _playerShowSubtitles.value = sp.getBoolean(KEY_PL_SHOW_SUBS, true)
            _playerShowNightAudio.value = sp.getBoolean(KEY_PL_SHOW_NIGHT_AUDIO, true)
            _nightAudioEnabled.value = sp.getBoolean(KEY_NIGHT_AUDIO, false)
            _tabTransitionsEnabled.value = sp.getBoolean(KEY_TAB_TRANSITIONS, true)
            val savedHaptic = sp.getString(KEY_HAPTIC_PROFILE, "standard") ?: "standard"
            _hapticProfile.value = if (savedHaptic in listOf("off", "soft", "standard", "crisp")) savedHaptic else "standard"
            _antiClickbaitEnabled.value = sp.getBoolean(KEY_ANTI_CLICKBAIT, false)
            _antiClickbaitTitles.value = sp.getBoolean(KEY_ANTI_CLICKBAIT_TITLES, true)
            _antiClickbaitThumbs.value = sp.getBoolean(KEY_ANTI_CLICKBAIT_THUMBS, true)
            _antiClickbaitDeArrowApi.value = sp.getBoolean(KEY_ANTI_CLICKBAIT_API, true)
            _hudButtonScale.value = sp.getFloat(KEY_HUD_BTN_SCALE, 1.0f).coerceIn(0.75f, 1.35f)
            _hudShowCaptions.value = sp.getBoolean(KEY_HUD_SHOW_CAPTIONS, true)
            _hudShowPrevNext.value = sp.getBoolean(KEY_HUD_SHOW_PREV_NEXT, true)
            _hudShowZoomBtn.value = sp.getBoolean(KEY_HUD_SHOW_ZOOM, true)
            _hudShowMuteBtn.value = sp.getBoolean(KEY_HUD_SHOW_MUTE, true)
            _hudShowChapter.value = sp.getBoolean(KEY_HUD_SHOW_CHAPTER, true)
            _hudShowActionsRow.value = sp.getBoolean(KEY_HUD_SHOW_ACTIONS, true)
            val savedActAlign = sp.getString(KEY_HUD_ACTIONS_ALIGN, "start") ?: "start"
            _hudActionsAlign.value = if (savedActAlign in listOf("start", "center", "end")) savedActAlign else "start"
            _doubleTapSeekEnabled.value = sp.getBoolean(KEY_DTAP_SEEK_ENABLED, true)
            _doubleTapSeekSec.value = sp.getInt(KEY_DTAP_SEEK_SEC, 10).coerceIn(5, 30)
            _holdSpeedEnabled.value = sp.getBoolean(KEY_HOLD_SPEED_ENABLED, true)
            _holdSpeedRate.value = sp.getFloat(KEY_HOLD_SPEED_RATE, 2.0f).coerceIn(1.25f, 3.0f)
            _pinchZoomEnabled.value = sp.getBoolean(KEY_PINCH_ZOOM_ENABLED, true)
            _defaultZoomFill.value = sp.getBoolean(KEY_DEFAULT_ZOOM_FILL, false)
            val savedFps = sp.getInt(KEY_TARGET_FPS, 120)
            _targetFps.value = if (savedFps == 0 || savedFps in 30..144) savedFps else 120
            _safeDoubleTapZone.value = sp.getBoolean(KEY_SAFE_DTAP_ZONE, true)
            val savedAccent = sp.getString(KEY_ACCENT_COLOR, "red") ?: "red"
            _accentColor.value = if (savedAccent in listOf("red", "emerald", "ice", "violet", "amber", "ambilight", "custom")) savedAccent else "red"
            _customAccentArgb.value = (sp.getLong(KEY_CUSTOM_ACCENT_ARGB, 0xFFD71921L) and 0x00FFFFFFL) or 0xFF000000L
            _customTextColorEnabled.value = sp.getBoolean(KEY_CUSTOM_TEXT_ENABLED, false)
            _customTextArgb.value = (sp.getLong(KEY_CUSTOM_TEXT_ARGB, 0xFFFFFFFFL) and 0x00FFFFFFL) or 0xFF000000L
            _ambilightEnabled.value = sp.getBoolean(KEY_AMBILIGHT_ENABLED, true)
            _ambilightIntensity.value = sp.getFloat(KEY_AMBILIGHT_INTENSITY, 0.58f).coerceIn(0.15f, 1.0f)
            _ambilightLiveMode.value = sp.getBoolean(KEY_AMBILIGHT_LIVE, true)
            _topGlowEnabled.value = sp.getBoolean(KEY_TOP_GLOW_ENABLED, true)
            _wallpaperPath.value = sp.getString(KEY_WALLPAPER_PATH, "") ?: ""
            _wallpaperDim.value = sp.getFloat(KEY_WALLPAPER_DIM, 0.68f).coerceIn(0.25f, 0.92f)
            _liteModeEnabled.value = sp.getBoolean(KEY_LITE_MODE, false)
            val savedMiniStyle = sp.getString(KEY_MINI_STYLE, "docked") ?: "docked"
            _miniPlayerStyle.value = if (savedMiniStyle in listOf("docked", "floating")) savedMiniStyle else "docked"
            _hasCompletedOnboarding.value = sp.getBoolean(KEY_ONBOARDING_DONE, false)
            _autoYtRuDub.value = sp.getBoolean(KEY_AUTO_YT_RU_DUB, true)
            _allowYandexVotFallback.value = sp.getBoolean(KEY_ALLOW_YANDEX_VOT, false)
            val bgDef = sp.getBoolean(KEY_BACKGROUND_PLAYBACK, false)
            _backgroundPlaybackEnabled.value = bgDef
            _screenOffPlaybackEnabled.value = sp.getBoolean(KEY_SCREEN_OFF_PLAYBACK, bgDef)
            _newYearModeEnabled.value = sp.getBoolean(KEY_NEW_YEAR_MODE, true)
            _snowIntensity.value = sp.getFloat(KEY_SNOW_INTENSITY, 0.8f).coerceIn(0.2f, 1.5f)
            _snowSpeed.value = sp.getFloat(KEY_SNOW_SPEED, 1.0f).coerceIn(0.35f, 2.0f)
            _snowOverContent.value = sp.getBoolean(KEY_SNOW_OVER_CONTENT, false)
            _downloadWifiOnly.value = sp.getBoolean(KEY_DOWNLOAD_WIFI_ONLY, false)
            _askBeforeOpeningLinks.value = sp.getBoolean(KEY_ASK_LINK_OPEN, true)
            _feedLivePreviewEnabled.value = sp.getBoolean(KEY_FEED_LIVE_PREVIEW, true)
            _autoDownloadFavChannels.value = sp.getBoolean(KEY_AUTO_DL_FAV_CHANNELS, true)
            _feedPreviewWifiOnly.value = sp.getBoolean(KEY_FEED_PREVIEW_WIFI_ONLY, false)
            _autoplayNextEnabled.value = sp.getBoolean(KEY_AUTOPLAY_NEXT, true)
            _captionsDefaultEnabled.value = sp.getBoolean(KEY_CAPTIONS_DEFAULT, false)
            _statsForNerdsDefault.value = sp.getBoolean(KEY_STATS_NERDS_DEFAULT, false)
            _restrictedModeEnabled.value = sp.getBoolean(KEY_RESTRICTED_MODE, false)
            val savedReg = sp.getString(KEY_CONTENT_REGION, "RU") ?: "RU"
            _contentRegion.value = if (savedReg in listOf("RU", "US", "DE", "KZ", "GB", "JP")) savedReg else "RU"
            _highAudioQuality.value = sp.getBoolean(KEY_HIGH_AUDIO_QUALITY, true)
            _a11yControlsEnabled.value = sp.getBoolean(KEY_A11Y_CONTROLS, false)
            _a11yHideDelaySec.value = sp.getInt(KEY_A11Y_HIDE_SEC, 0).coerceIn(0, 60)
            _breakReminderMinutes.value = sp.getInt(KEY_BREAK_REMINDER_MIN, 0).coerceIn(0, 240)
            _bedtimeReminderEnabled.value = sp.getBoolean(KEY_BEDTIME_ENABLED, false)
            _bedtimeHour.value = sp.getInt(KEY_BEDTIME_HOUR, 23).coerceIn(0, 23)
            _shortsDailyLimitMinutes.value = sp.getInt(KEY_SHORTS_LIMIT_MIN, 0).coerceIn(0, 240)
        }
    }

    fun setFeedLivePreviewEnabled(enabled: Boolean) {
        _feedLivePreviewEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_FEED_LIVE_PREVIEW, enabled)?.apply()
    }

    fun setAutoDownloadFavChannels(enabled: Boolean) {
        _autoDownloadFavChannels.value = enabled
        prefs?.edit()?.putBoolean(KEY_AUTO_DL_FAV_CHANNELS, enabled)?.apply()
    }

    fun setFeedPreviewWifiOnly(enabled: Boolean) {
        _feedPreviewWifiOnly.value = enabled
        prefs?.edit()?.putBoolean(KEY_FEED_PREVIEW_WIFI_ONLY, enabled)?.apply()
    }

    fun setAutoplayNextEnabled(enabled: Boolean) {
        _autoplayNextEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_AUTOPLAY_NEXT, enabled)?.apply()
    }

    fun setCaptionsDefaultEnabled(enabled: Boolean) {
        _captionsDefaultEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_CAPTIONS_DEFAULT, enabled)?.apply()
    }

    fun setStatsForNerdsDefault(enabled: Boolean) {
        _statsForNerdsDefault.value = enabled
        prefs?.edit()?.putBoolean(KEY_STATS_NERDS_DEFAULT, enabled)?.apply()
    }

    fun setRestrictedModeEnabled(enabled: Boolean) {
        _restrictedModeEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_RESTRICTED_MODE, enabled)?.apply()
    }

    fun setContentRegion(code: String) {
        val safe = if (code in listOf("RU", "US", "DE", "KZ", "GB", "JP")) code else "RU"
        _contentRegion.value = safe
        prefs?.edit()?.putString(KEY_CONTENT_REGION, safe)?.apply()
    }

    fun contentRegionLabel(code: String): String = when (code) {
        "US" -> "США"
        "DE" -> "Германия"
        "KZ" -> "Казахстан"
        "GB" -> "Великобритания"
        "JP" -> "Япония"
        else -> "Россия"
    }

    fun setHighAudioQuality(high: Boolean) {
        _highAudioQuality.value = high
        prefs?.edit()?.putBoolean(KEY_HIGH_AUDIO_QUALITY, high)?.apply()
    }

    fun setA11yControlsEnabled(enabled: Boolean) {
        _a11yControlsEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_A11Y_CONTROLS, enabled)?.apply()
    }

    fun setA11yHideDelaySec(sec: Int) {
        val safe = sec.coerceIn(0, 60)
        _a11yHideDelaySec.value = safe
        prefs?.edit()?.putInt(KEY_A11Y_HIDE_SEC, safe)?.apply()
    }

    fun setBreakReminderMinutes(mins: Int) {
        val safe = mins.coerceIn(0, 240)
        _breakReminderMinutes.value = safe
        prefs?.edit()?.putInt(KEY_BREAK_REMINDER_MIN, safe)?.apply()
    }

    fun setBedtimeReminderEnabled(enabled: Boolean) {
        _bedtimeReminderEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_BEDTIME_ENABLED, enabled)?.apply()
    }

    fun setBedtimeHour(hour: Int) {
        val safe = hour.coerceIn(0, 23)
        _bedtimeHour.value = safe
        prefs?.edit()?.putInt(KEY_BEDTIME_HOUR, safe)?.apply()
    }

    fun setShortsDailyLimitMinutes(mins: Int) {
        val safe = mins.coerceIn(0, 240)
        _shortsDailyLimitMinutes.value = safe
        prefs?.edit()?.putInt(KEY_SHORTS_LIMIT_MIN, safe)?.apply()
    }

    fun setAskBeforeOpeningLinks(enabled: Boolean) {
        _askBeforeOpeningLinks.value = enabled
        prefs?.edit()?.putBoolean(KEY_ASK_LINK_OPEN, enabled)?.apply()
    }

    fun setDownloadWifiOnly(enabled: Boolean) {
        _downloadWifiOnly.value = enabled
        prefs?.edit()?.putBoolean(KEY_DOWNLOAD_WIFI_ONLY, enabled)?.apply()
        NetworkClient.log("Скачивание только по Wi-Fi: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setScreenOffPlaybackEnabled(enabled: Boolean) {
        _screenOffPlaybackEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_SCREEN_OFF_PLAYBACK, enabled)?.apply()
        NetworkClient.log("Звук с выкл. экраном: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setNewYearModeEnabled(enabled: Boolean) {
        _newYearModeEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_NEW_YEAR_MODE, enabled)?.apply()
    }

    fun setSnowIntensity(value: Float) {
        val safe = value.coerceIn(0.2f, 1.5f)
        _snowIntensity.value = safe
        prefs?.edit()?.putFloat(KEY_SNOW_INTENSITY, safe)?.apply()
    }

    fun setSnowSpeed(value: Float) {
        val safe = value.coerceIn(0.35f, 2.0f)
        _snowSpeed.value = safe
        prefs?.edit()?.putFloat(KEY_SNOW_SPEED, safe)?.apply()
    }

    fun setSnowOverContent(enabled: Boolean) {
        _snowOverContent.value = enabled
        prefs?.edit()?.putBoolean(KEY_SNOW_OVER_CONTENT, enabled)?.apply()
    }

    fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        _backgroundPlaybackEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_BACKGROUND_PLAYBACK, enabled)?.apply()
        NetworkClient.log("Фоновое воспроизведение: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setOnboardingCompleted(done: Boolean) {
        _hasCompletedOnboarding.value = done
        prefs?.edit()?.putBoolean(KEY_ONBOARDING_DONE, done)?.apply()
    }

    fun setAutoYtRuDub(enabled: Boolean) {
        _autoYtRuDub.value = enabled
        prefs?.edit()?.putBoolean(KEY_AUTO_YT_RU_DUB, enabled)?.apply()
        YouTubeRepository.clearStreamCache()
    }

    fun setAllowYandexVotFallback(enabled: Boolean) {
        _allowYandexVotFallback.value = enabled
        prefs?.edit()?.putBoolean(KEY_ALLOW_YANDEX_VOT, enabled)?.apply()
    }

    fun applyPerformancePreset(lite: Boolean) {
        setLiteModeEnabled(lite)
        if (lite) {
            setAmbilightEnabled(false)
            setAmbilightLiveMode(false)
            setTopGlowEnabled(false)
            setStartupAnimationEnabled(false)
            setTabTransitionsEnabled(false)
            setTargetFps(60)
            setCompactFeedCards(true)
        } else {
            setAmbilightEnabled(true)
            setAmbilightLiveMode(true)
            setTopGlowEnabled(true)
            setStartupAnimationEnabled(true)
            setTabTransitionsEnabled(true)
            setTargetFps(120)
            setCompactFeedCards(false)
        }
    }

    fun setAmbilightEnabled(enabled: Boolean) {
        _ambilightEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_AMBILIGHT_ENABLED, enabled)?.apply()
    }

    fun setAmbilightIntensity(intensity: Float) {
        val safe = intensity.coerceIn(0.15f, 1.0f)
        _ambilightIntensity.value = safe
        prefs?.edit()?.putFloat(KEY_AMBILIGHT_INTENSITY, safe)?.apply()
    }

    fun setAmbilightLiveMode(live: Boolean) {
        _ambilightLiveMode.value = live
        prefs?.edit()?.putBoolean(KEY_AMBILIGHT_LIVE, live)?.apply()
    }

    fun setTopGlowEnabled(enabled: Boolean) {
        _topGlowEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_TOP_GLOW_ENABLED, enabled)?.apply()
    }

    fun setWallpaperPath(path: String) {
        val clean = path.trim()
        _wallpaperPath.value = clean
        prefs?.edit()?.putString(KEY_WALLPAPER_PATH, clean)?.apply()
    }

    fun setWallpaperDim(dim: Float) {
        val safe = dim.coerceIn(0.25f, 0.92f)
        _wallpaperDim.value = safe
        prefs?.edit()?.putFloat(KEY_WALLPAPER_DIM, safe)?.apply()
    }

    fun setLiteModeEnabled(enabled: Boolean) {
        _liteModeEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_LITE_MODE, enabled)?.apply()
        NetworkClient.log("Режим Lite (для слабых устройств): ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setMiniPlayerStyle(style: String) {
        val safe = if (style in listOf("docked", "floating")) style else "docked"
        _miniPlayerStyle.value = safe
        prefs?.edit()?.putString(KEY_MINI_STYLE, safe)?.apply()
    }

    fun setAccentColor(id: String) {
        val safe = if (id in listOf("red", "emerald", "ice", "violet", "amber", "ambilight", "custom")) id else "red"
        _accentColor.value = safe
        prefs?.edit()?.putString(KEY_ACCENT_COLOR, safe)?.apply()
        NetworkClient.log("Цвет акцента: ${accentColorLabel(safe)}")
    }

    fun setCustomAccentArgb(argb: Long) {
        val opaque = (argb and 0x00FFFFFFL) or 0xFF000000L
        _customAccentArgb.value = opaque
        _accentColor.value = "custom"
        prefs?.edit()
            ?.putLong(KEY_CUSTOM_ACCENT_ARGB, opaque)
            ?.putString(KEY_ACCENT_COLOR, "custom")
            ?.apply()
    }

    fun setCustomTextColorEnabled(enabled: Boolean) {
        _customTextColorEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_CUSTOM_TEXT_ENABLED, enabled)?.apply()
    }

    fun setCustomTextArgb(argb: Long) {
        val opaque = (argb and 0x00FFFFFFL) or 0xFF000000L
        _customTextArgb.value = opaque
        _customTextColorEnabled.value = true
        prefs?.edit()
            ?.putLong(KEY_CUSTOM_TEXT_ARGB, opaque)
            ?.putBoolean(KEY_CUSTOM_TEXT_ENABLED, true)
            ?.apply()
    }

    fun accentColorLabel(id: String): String = when (id) {
        "emerald" -> "Изумрудный"
        "ice" -> "Голубой"
        "violet" -> "Фиолетовый"
        "amber" -> "Янтарный"
        "ambilight" -> "Авто (видео)"
        "custom" -> String.format(java.util.Locale.US, "#%06X", _customAccentArgb.value and 0x00FFFFFFL)
        else -> "Красный"
    }

    fun accentColorArgb(id: String): Long = when (id) {
        "emerald" -> 0xFF30D158L
        "ice" -> 0xFF38BDF8L
        "violet" -> 0xFFA855F7L
        "amber" -> 0xFFFFB300L
        "custom" -> _customAccentArgb.value
        else -> 0xFFD71921L
    }

    private fun parseNavOrder(csv: String?): List<String> {
        if (csv.isNullOrBlank()) return defaultNavTabOrder
        val parsed = csv.split(",").map { it.trim() }.filter { it in defaultNavTabOrder }.distinct().toMutableList()
        if ("chats" !in parsed) {
            val feedIdx = parsed.indexOf("feed")
            if (feedIdx >= 0) parsed.add(feedIdx + 1, "chats") else parsed.add(0, "chats")
        }
        for (tab in defaultNavTabOrder) {
            if (tab !in parsed) parsed.add(tab)
        }
        return parsed
    }

    fun isWifiConnected(context: Context): Boolean {
        return try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val net = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(net) ?: return false
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            } else {
                @Suppress("DEPRECATION")
                cm.activeNetworkInfo?.type == ConnectivityManager.TYPE_WIFI
            }
        } catch (_: Throwable) {
            true
        }
    }

    fun getPreferredQualityHeight(context: Context): Int {
        return if (isWifiConnected(context)) _wifiQualityHeight.value else _mobileQualityHeight.value
    }

    fun qualityHeightLabel(height: Int): String = when (height) {
        2160 -> "4K"
        1440 -> "2K"
        1080 -> "1080P"
        720 -> "720P"
        480 -> "480P"
        360 -> "360P"
        240 -> "240P"
        else -> "АВТО"
    }

    fun aiModeLabel(mode: String): String = when (mode) {
        "auto" -> "Кино"
        "sharp" -> "Чёткость"
        "vivid" -> "Насыщенный"
        else -> "Оригинал"
    }

    fun dpiModeLabel(mode: String): String = when (mode) {
        "native_byedpi" -> "Автопилот"
        "tls_split" -> "Автопилот"
        "tls_multi" -> "Автопилот"
        "external_byedpi" -> "ByeDPI :1080"
        else -> "Выкл"
    }

    fun getPresetForNetwork(netType: String): String {
        return if (netType == "mobile") _nativeDpiPresetMobile.value else _nativeDpiPresetWifi.value
    }

    fun setPresetForNetwork(netType: String, presetId: String, triggerRestart: Boolean = true) {
        val safe = NativeByeDpiEngine.findPreset(presetId).id
        if (netType == "mobile") {
            _nativeDpiPresetMobile.value = safe
            prefs?.edit()?.putString(KEY_NATIVE_DPI_PRESET_MOBILE, safe)?.apply()
        } else {
            _nativeDpiPresetWifi.value = safe
            prefs?.edit()?.putString(KEY_NATIVE_DPI_PRESET_WIFI, safe)?.apply()
        }
        _nativeDpiPreset.value = safe
        prefs?.edit()?.putString(KEY_NATIVE_DPI_PRESET, safe)?.apply()
        if (triggerRestart) {
            NothingDpiProxy.onNativePresetChanged(safe)
        }
    }

    fun setAutoSkipAds(enabled: Boolean) {
        _autoSkipAds.value = enabled
        prefs?.edit()?.putBoolean(KEY_AUTO_SKIP_ADS, enabled)?.apply()
        NetworkClient.log("Автопропуск рекламы: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setSubtitleSizeSp(sizeSp: Int) {
        val safe = sizeSp.coerceIn(12, 28)
        _subtitleSizeSp.value = safe
        prefs?.edit()?.putInt(KEY_SUBTITLE_SIZE, safe)?.apply()
        NetworkClient.log("Размер субтитров: ${safe}sp")
    }

    fun setSubtitleAlign(align: String) {
        val safe = if (align in listOf("left", "center", "right")) align else "center"
        _subtitleAlign.value = safe
        prefs?.edit()?.putString(KEY_SUBTITLE_ALIGN, safe)?.apply()
        NetworkClient.log("Позиция субтитров: $safe")
    }

    fun setThemeMode(mode: String) {
        val safe = if (mode in listOf("system", "dark", "light")) mode else "system"
        _themeMode.value = safe
        prefs?.edit()?.putString(KEY_THEME_MODE, safe)?.apply()
        NetworkClient.log("Тема оформления: $safe")
    }

    fun setMiniPlayerEnabled(enabled: Boolean) {
        _miniPlayerEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_MINI_PLAYER, enabled)?.apply()
        NetworkClient.log("Мини-плеер: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setPipEnabled(enabled: Boolean) {
        _pipEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_PIP_ENABLED, enabled)?.apply()
        NetworkClient.log("Картинка в картинке (PiP): ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setSwipeGesturesEnabled(enabled: Boolean) {
        _swipeGesturesEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_SWIPE_GESTURES, enabled)?.apply()
        NetworkClient.log("Жесты яркости/громкости: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setBrightnessOnLeft(onLeft: Boolean) {
        _brightnessOnLeft.value = onLeft
        prefs?.edit()?.putBoolean(KEY_BRIGHTNESS_ON_LEFT, onLeft)?.apply()
    }

    fun setBrightnessZonePercent(pct: Int) {
        val safe = pct.coerceIn(15, 50)
        _brightnessZonePercent.value = safe
        prefs?.edit()?.putInt(KEY_BRIGHTNESS_ZONE_PCT, safe)?.apply()
    }

    fun setVolumeZonePercent(pct: Int) {
        val safe = pct.coerceIn(15, 50)
        _volumeZonePercent.value = safe
        prefs?.edit()?.putInt(KEY_VOLUME_ZONE_PCT, safe)?.apply()
    }

    fun setGestureHudScale(scale: Float) {
        val safe = scale.coerceIn(0.75f, 1.8f)
        _gestureHudScale.value = safe
        prefs?.edit()?.putFloat(KEY_GESTURE_HUD_SCALE, safe)?.apply()
    }

    fun setAiEnhanceMode(mode: String) {
        val safe = if (mode in listOf("off", "auto", "sharp", "vivid")) mode else "off"
        _aiEnhanceMode.value = safe
        prefs?.edit()?.putString(KEY_AI_ENHANCE_MODE, safe)?.apply()
        NetworkClient.log("Улучшение качества: ${aiModeLabel(safe)}")
    }

    fun setAiEnhanceStrength(strength: Float) {
        val safe = strength.coerceIn(0.2f, 1.0f)
        _aiEnhanceStrength.value = safe
        prefs?.edit()?.putFloat(KEY_AI_ENHANCE_STRENGTH, safe)?.apply()
    }

    fun setWifiQualityHeight(height: Int) {
        _wifiQualityHeight.value = height
        prefs?.edit()?.putInt(KEY_WIFI_QUALITY, height)?.apply()
        NetworkClient.log("Качество по Wi-Fi: ${qualityHeightLabel(height)}")
    }

    fun setMobileQualityHeight(height: Int) {
        _mobileQualityHeight.value = height
        prefs?.edit()?.putInt(KEY_MOBILE_QUALITY, height)?.apply()
        NetworkClient.log("Качество по 4G/LTE: ${qualityHeightLabel(height)}")
    }

    fun setSbEnabled(enabled: Boolean) {
        _sbEnabled.value = enabled
        val ed = prefs?.edit()?.putBoolean(KEY_SB_ENABLED, enabled)
        if (enabled && !_autoSkipAds.value) {
            _autoSkipAds.value = true
            ed?.putBoolean(KEY_AUTO_SKIP_ADS, true)
        }
        ed?.apply()
        SponsorBlockApi.clearCache()
        NetworkClient.log("SponsorBlock: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun toggleSbCategory(cat: String) {
        if (cat !in allSbCategories) return
        val next = _sbCategories.value.toMutableSet()
        if (!next.add(cat)) next.remove(cat)
        _sbCategories.value = next
        prefs?.edit()?.putString(KEY_SB_CATEGORIES, next.joinToString(","))?.apply()
    }

    fun resetSponsorBlockSettings() {
        _sbEnabled.value = true
        _sbCategories.value = defaultSbCategories
        prefs?.edit()
            ?.putBoolean(KEY_SB_ENABLED, true)
            ?.putString(KEY_SB_CATEGORIES, defaultSbCategories.joinToString(","))?.apply()
    }

    fun setShowQuickNotifs(show: Boolean) {
        _showQuickNotifs.value = show
        prefs?.edit()?.putBoolean(KEY_SHOW_QUICK_NOTIFS, show)?.apply()
    }

    fun setShowQuickQuality(show: Boolean) {
        _showQuickQuality.value = show
        prefs?.edit()?.putBoolean(KEY_SHOW_QUICK_QUALITY, show)?.apply()
    }

    fun setShowCategoriesRow(show: Boolean) {
        _showCategoriesRow.value = show
        prefs?.edit()?.putBoolean(KEY_SHOW_CATEGORIES_ROW, show)?.apply()
    }

    fun setCategoriesAboveQuickBar(above: Boolean) {
        _categoriesAboveQuickBar.value = above
        prefs?.edit()?.putBoolean(KEY_CATEGORIES_ABOVE_QUICK, above)?.apply()
    }

    fun moveNavTab(tabId: String, delta: Int) {
        val cur = _navTabOrder.value.toMutableList()
        val idx = cur.indexOf(tabId)
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, cur.lastIndex)
        if (target == idx) return
        val item = cur.removeAt(idx)
        cur.add(target, item)
        _navTabOrder.value = cur
        prefs?.edit()?.putString(KEY_NAV_TAB_ORDER, cur.joinToString(","))?.apply()
    }

    fun toggleNavTabHidden(tabId: String) {
        if (tabId == "feed" || tabId == "system") return
        val next = _hiddenNavTabs.value.toMutableSet()
        if (!next.add(tabId)) next.remove(tabId)
        _hiddenNavTabs.value = next
        prefs?.edit()?.putString(KEY_HIDDEN_NAV_TABS, next.joinToString(","))?.apply()
    }

    fun setNavBarPosition(pos: String) {
        val safe = if (pos in listOf("bottom", "top")) pos else "bottom"
        _navBarPosition.value = safe
        prefs?.edit()?.putString(KEY_NAV_BAR_POSITION, safe)?.apply()
    }

    fun setNavBarStyle(style: String) {
        val safe = if (style in listOf("liquid", "dock", "compact")) style else "liquid"
        _navBarStyle.value = safe
        prefs?.edit()?.putString(KEY_NAV_BAR_STYLE, safe)?.apply()
    }

    fun setMiniPlayerCorner(corner: String) {
        val safe = if (corner in listOf("bottom_end", "bottom_start", "top_end", "top_start")) corner else "bottom_end"
        _miniPlayerCorner.value = safe
        prefs?.edit()?.putString(KEY_MINI_PLAYER_CORNER, safe)?.apply()
    }

    fun setCompactFeedCards(compact: Boolean) {
        _compactFeedCards.value = compact
        prefs?.edit()?.putBoolean(KEY_COMPACT_FEED_CARDS, compact)?.apply()
    }

    fun setStartupAnimationEnabled(enabled: Boolean) {
        _startupAnimationEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_STARTUP_ANIM, enabled)?.apply()
    }

    fun setDpiBypassMode(mode: String) {
        val safe = if (mode == "off") "off" else "native_byedpi"
        _dpiBypassMode.value = safe
        _dpiAutoVpn.value = true
        prefs?.edit()
            ?.putString(KEY_DPI_MODE, safe)
            ?.putBoolean(KEY_DPI_AUTO_VPN, true)
            ?.apply()
        NothingDpiProxy.setAutoVpn(true)
        NothingDpiProxy.applyMode(safe)
        NetworkClient.log("Авто-обход без VPN: ${if (safe == "off") "ВЫКЛ" else "ВКЛ"}")
    }

    fun setDpiAutoVpn(enabled: Boolean) {
        _dpiAutoVpn.value = enabled
        prefs?.edit()?.putBoolean(KEY_DPI_AUTO_VPN, enabled)?.apply()
        if (enabled && _dpiBypassMode.value == "off") {
            _dpiBypassMode.value = "native_byedpi"
            prefs?.edit()?.putString(KEY_DPI_MODE, "native_byedpi")?.apply()
        }
        NothingDpiProxy.setAutoVpn(enabled)
        NothingDpiProxy.applyMode(_dpiBypassMode.value)
        NetworkClient.log("Автоопределение VPN: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setNativeDpiPreset(presetId: String) {
        val safe = NativeByeDpiEngine.findPreset(presetId).id
        _nativeDpiPreset.value = safe
        prefs?.edit()?.putString(KEY_NATIVE_DPI_PRESET, safe)?.apply()
        NothingDpiProxy.onNativePresetChanged(safe)
        NetworkClient.log("Стратегия ByeDPI: ${NativeByeDpiEngine.findPreset(safe).title}")
    }

    fun setNativeDpiCustomArgs(rawArgs: String) {
        val clean = rawArgs.trim()
        _nativeDpiCustomArgs.value = clean
        prefs?.edit()?.putString(KEY_NATIVE_DPI_CUSTOM_ARGS, clean)?.apply()
        if (clean.isNotBlank()) {
            _nativeDpiPreset.value = "custom"
            prefs?.edit()?.putString(KEY_NATIVE_DPI_PRESET, "custom")?.apply()
            NothingDpiProxy.onNativePresetChanged("custom")
            NetworkClient.log("Своя стратегия ByeDPI: $clean")
        }
    }

    fun setPlayerShowAi(show: Boolean) {
        _playerShowAi.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_AI, show)?.apply()
    }

    fun setPlayerShowNetQuality(show: Boolean) {
        _playerShowNetQuality.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_NET_Q, show)?.apply()
    }

    fun setPlayerShowSponsorBlock(show: Boolean) {
        _playerShowSponsorBlock.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_SB, show)?.apply()
    }

    fun setPlayerShowGestures(show: Boolean) {
        _playerShowGestures.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_GESTURES, show)?.apply()
    }

    fun setPlayerShowDpi(show: Boolean) {
        _playerShowDpi.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_DPI, show)?.apply()
    }

    fun setPlayerShowLock(show: Boolean) {
        _playerShowLock.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_LOCK, show)?.apply()
    }

    fun setPlayerShowQuality(show: Boolean) {
        _playerShowQuality.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_QUALITY, show)?.apply()
    }

    fun setPlayerShowSpeed(show: Boolean) {
        _playerShowSpeed.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_SPEED, show)?.apply()
    }

    fun setPlayerShowSubtitles(show: Boolean) {
        _playerShowSubtitles.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_SUBS, show)?.apply()
    }

    fun setPlayerShowNightAudio(show: Boolean) {
        _playerShowNightAudio.value = show
        prefs?.edit()?.putBoolean(KEY_PL_SHOW_NIGHT_AUDIO, show)?.apply()
    }

    fun setNightAudioEnabled(enabled: Boolean) {
        _nightAudioEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_NIGHT_AUDIO, enabled)?.apply()
        NetworkClient.log("Ночной режим звука: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun resetUiLayoutSettings() {
        setShowQuickNotifs(true)
        setShowQuickQuality(true)
        setShowCategoriesRow(true)
        setCategoriesAboveQuickBar(false)
        _navTabOrder.value = defaultNavTabOrder
        _hiddenNavTabs.value = emptySet()
        prefs?.edit()
            ?.putString(KEY_NAV_TAB_ORDER, defaultNavTabOrder.joinToString(","))
            ?.putString(KEY_HIDDEN_NAV_TABS, "")?.apply()
        setNavBarPosition("bottom")
        setNavBarStyle("liquid")
        setMiniPlayerCorner("bottom_end")
        setCompactFeedCards(false)
        setStartupAnimationEnabled(true)
        setTabTransitionsEnabled(true)
        setPlayerShowAi(true)
        setPlayerShowNetQuality(true)
        setPlayerShowSponsorBlock(true)
        setPlayerShowGestures(true)
        setPlayerShowDpi(true)
        setPlayerShowLock(true)
        setPlayerShowQuality(true)
        setPlayerShowSpeed(true)
        setPlayerShowSubtitles(true)
        setPlayerShowNightAudio(true)
        setAccentColor("red")
        setAmbilightEnabled(true)
        setAmbilightIntensity(0.58f)
        setAmbilightLiveMode(true)
        setTopGlowEnabled(true)
        setMiniPlayerStyle("docked")
        setLiteModeEnabled(false)
    }

    fun hapticProfileLabel(profile: String): String = when (profile) {
        "off" -> "Выкл"
        "soft" -> "Мягкая"
        "crisp" -> "Nothing"
        else -> "Стандарт"
    }

    fun setTabTransitionsEnabled(enabled: Boolean) {
        _tabTransitionsEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_TAB_TRANSITIONS, enabled)?.apply()
    }

    fun setHapticProfile(profile: String) {
        val safe = if (profile in listOf("off", "soft", "standard", "crisp")) profile else "standard"
        _hapticProfile.value = safe
        prefs?.edit()?.putString(KEY_HAPTIC_PROFILE, safe)?.apply()
        NetworkClient.log("Тактильная схема: ${hapticProfileLabel(safe)}")
    }

    fun setAntiClickbaitEnabled(enabled: Boolean) {
        _antiClickbaitEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_ANTI_CLICKBAIT, enabled)?.apply()
        NetworkClient.log("Анти-кликбейт: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun setAntiClickbaitTitles(enabled: Boolean) {
        _antiClickbaitTitles.value = enabled
        prefs?.edit()?.putBoolean(KEY_ANTI_CLICKBAIT_TITLES, enabled)?.apply()
    }

    fun setAntiClickbaitThumbs(enabled: Boolean) {
        _antiClickbaitThumbs.value = enabled
        prefs?.edit()?.putBoolean(KEY_ANTI_CLICKBAIT_THUMBS, enabled)?.apply()
    }

    fun setAntiClickbaitDeArrowApi(enabled: Boolean) {
        _antiClickbaitDeArrowApi.value = enabled
        prefs?.edit()?.putBoolean(KEY_ANTI_CLICKBAIT_API, enabled)?.apply()
    }

    fun exportToJson(includeLibrary: Boolean = true): String {
        val s = JSONObject().apply {
            put(KEY_AUTO_SKIP_ADS, _autoSkipAds.value)
            put(KEY_SUBTITLE_SIZE, _subtitleSizeSp.value)
            put(KEY_SUBTITLE_ALIGN, _subtitleAlign.value)
            put(KEY_THEME_MODE, _themeMode.value)
            put(KEY_MINI_PLAYER, _miniPlayerEnabled.value)
            put(KEY_PIP_ENABLED, _pipEnabled.value)
            put(KEY_SWIPE_GESTURES, _swipeGesturesEnabled.value)
            put(KEY_BRIGHTNESS_ON_LEFT, _brightnessOnLeft.value)
            put(KEY_BRIGHTNESS_ZONE_PCT, _brightnessZonePercent.value)
            put(KEY_VOLUME_ZONE_PCT, _volumeZonePercent.value)
            put(KEY_GESTURE_HUD_SCALE, _gestureHudScale.value.toDouble())
            put(KEY_AI_ENHANCE_MODE, _aiEnhanceMode.value)
            put(KEY_AI_ENHANCE_STRENGTH, _aiEnhanceStrength.value.toDouble())
            put(KEY_WIFI_QUALITY, _wifiQualityHeight.value)
            put(KEY_MOBILE_QUALITY, _mobileQualityHeight.value)
            put(KEY_SB_ENABLED, _sbEnabled.value)
            put(KEY_SB_CATEGORIES, _sbCategories.value.joinToString(","))
            put(KEY_SHOW_QUICK_NOTIFS, _showQuickNotifs.value)
            put(KEY_SHOW_QUICK_QUALITY, _showQuickQuality.value)
            put(KEY_SHOW_CATEGORIES_ROW, _showCategoriesRow.value)
            put(KEY_CATEGORIES_ABOVE_QUICK, _categoriesAboveQuickBar.value)
            put(KEY_NAV_TAB_ORDER, _navTabOrder.value.joinToString(","))
            put(KEY_HIDDEN_NAV_TABS, _hiddenNavTabs.value.joinToString(","))
            put(KEY_NAV_BAR_POSITION, _navBarPosition.value)
            put(KEY_NAV_BAR_STYLE, _navBarStyle.value)
            put(KEY_MINI_PLAYER_CORNER, _miniPlayerCorner.value)
            put(KEY_COMPACT_FEED_CARDS, _compactFeedCards.value)
            put(KEY_STARTUP_ANIM, _startupAnimationEnabled.value)
            put(KEY_TAB_TRANSITIONS, _tabTransitionsEnabled.value)
            put(KEY_DPI_MODE, _dpiBypassMode.value)
            put(KEY_DPI_AUTO_VPN, _dpiAutoVpn.value)
            put(KEY_NATIVE_DPI_PRESET, _nativeDpiPreset.value)
            put(KEY_NATIVE_DPI_PRESET_WIFI, _nativeDpiPresetWifi.value)
            put(KEY_NATIVE_DPI_PRESET_MOBILE, _nativeDpiPresetMobile.value)
            put(KEY_NATIVE_DPI_CUSTOM_ARGS, _nativeDpiCustomArgs.value)
            put(KEY_PL_SHOW_AI, _playerShowAi.value)
            put(KEY_PL_SHOW_NET_Q, _playerShowNetQuality.value)
            put(KEY_PL_SHOW_SB, _playerShowSponsorBlock.value)
            put(KEY_PL_SHOW_GESTURES, _playerShowGestures.value)
            put(KEY_PL_SHOW_DPI, _playerShowDpi.value)
            put(KEY_PL_SHOW_LOCK, _playerShowLock.value)
            put(KEY_PL_SHOW_QUALITY, _playerShowQuality.value)
            put(KEY_PL_SHOW_SPEED, _playerShowSpeed.value)
            put(KEY_PL_SHOW_SUBS, _playerShowSubtitles.value)
            put(KEY_PL_SHOW_NIGHT_AUDIO, _playerShowNightAudio.value)
            put(KEY_NIGHT_AUDIO, _nightAudioEnabled.value)
            put(KEY_HAPTIC_PROFILE, _hapticProfile.value)
            put(KEY_ANTI_CLICKBAIT, _antiClickbaitEnabled.value)
            put(KEY_ANTI_CLICKBAIT_TITLES, _antiClickbaitTitles.value)
            put(KEY_ANTI_CLICKBAIT_THUMBS, _antiClickbaitThumbs.value)
            put(KEY_ANTI_CLICKBAIT_API, _antiClickbaitDeArrowApi.value)
            put(KEY_HUD_BTN_SCALE, _hudButtonScale.value.toDouble())
            put(KEY_HUD_SHOW_CAPTIONS, _hudShowCaptions.value)
            put(KEY_HUD_SHOW_PREV_NEXT, _hudShowPrevNext.value)
            put(KEY_HUD_SHOW_ZOOM, _hudShowZoomBtn.value)
            put(KEY_HUD_SHOW_MUTE, _hudShowMuteBtn.value)
            put(KEY_HUD_SHOW_CHAPTER, _hudShowChapter.value)
            put(KEY_HUD_SHOW_ACTIONS, _hudShowActionsRow.value)
            put(KEY_HUD_ACTIONS_ALIGN, _hudActionsAlign.value)
            put(KEY_DTAP_SEEK_ENABLED, _doubleTapSeekEnabled.value)
            put(KEY_DTAP_SEEK_SEC, _doubleTapSeekSec.value)
            put(KEY_HOLD_SPEED_ENABLED, _holdSpeedEnabled.value)
            put(KEY_HOLD_SPEED_RATE, _holdSpeedRate.value.toDouble())
            put(KEY_PINCH_ZOOM_ENABLED, _pinchZoomEnabled.value)
            put(KEY_DEFAULT_ZOOM_FILL, _defaultZoomFill.value)
            put(KEY_TARGET_FPS, _targetFps.value)
            put(KEY_SAFE_DTAP_ZONE, _safeDoubleTapZone.value)
            put(KEY_ACCENT_COLOR, _accentColor.value)
            put(KEY_AMBILIGHT_ENABLED, _ambilightEnabled.value)
            put(KEY_AMBILIGHT_INTENSITY, _ambilightIntensity.value.toDouble())
            put(KEY_AMBILIGHT_LIVE, _ambilightLiveMode.value)
            put(KEY_TOP_GLOW_ENABLED, _topGlowEnabled.value)
            put(KEY_WALLPAPER_DIM, _wallpaperDim.value.toDouble())
            put(KEY_LITE_MODE, _liteModeEnabled.value)
            put(KEY_MINI_STYLE, _miniPlayerStyle.value)
            put(KEY_CUSTOM_ACCENT_ARGB, _customAccentArgb.value)
            put(KEY_AUTO_YT_RU_DUB, _autoYtRuDub.value)
            put(KEY_ALLOW_YANDEX_VOT, _allowYandexVotFallback.value)
            put(KEY_BACKGROUND_PLAYBACK, _backgroundPlaybackEnabled.value)
            put(KEY_SCREEN_OFF_PLAYBACK, _screenOffPlaybackEnabled.value)
            put(KEY_NEW_YEAR_MODE, _newYearModeEnabled.value)
            put(KEY_SNOW_INTENSITY, _snowIntensity.value.toDouble())
            put(KEY_SNOW_SPEED, _snowSpeed.value.toDouble())
            put(KEY_SNOW_OVER_CONTENT, _snowOverContent.value)
            put(KEY_DOWNLOAD_WIFI_ONLY, _downloadWifiOnly.value)
            put(KEY_ASK_LINK_OPEN, _askBeforeOpeningLinks.value)
            put(KEY_FEED_LIVE_PREVIEW, _feedLivePreviewEnabled.value)
            put(KEY_AUTO_DL_FAV_CHANNELS, _autoDownloadFavChannels.value)
        }
        val root = JSONObject().apply {
            put("app", "NothingTube")
            put("schemaVersion", 2)
            put("exportedAt", System.currentTimeMillis())
            put("settings", s)
            if (includeLibrary) {
                put(
                    "library",
                    JSONObject().apply {
                        put("watchLater", UserLibraryManager.exportWatchLaterJson())
                        put("likedVideos", UserLibraryManager.exportLikedJson())
                        put("subscriptions", WatchHistoryManager.exportSubscriptionsJson())
                    }
                )
            }
        }
        return root.toString(2)
    }

    fun importFromJson(rawJson: String, includeLibrary: Boolean = true): Result<Int> {
        return try {
            val trimmed = rawJson.trim()
            if (!trimmed.startsWith("{")) {
                return Result.failure(IllegalArgumentException("Некорректный формат JSON"))
            }
            val root = JSONObject(trimmed)
            val s = root.optJSONObject("settings") ?: root
            var count = 0

            if (s.has(KEY_AUTO_SKIP_ADS)) { setAutoSkipAds(s.optBoolean(KEY_AUTO_SKIP_ADS, true)); count++ }
            if (s.has(KEY_SUBTITLE_SIZE)) { setSubtitleSizeSp(s.optInt(KEY_SUBTITLE_SIZE, 16)); count++ }
            if (s.has(KEY_SUBTITLE_ALIGN)) { setSubtitleAlign(s.optString(KEY_SUBTITLE_ALIGN, "center")); count++ }
            if (s.has(KEY_THEME_MODE)) { setThemeMode(s.optString(KEY_THEME_MODE, "system")); count++ }
            if (s.has(KEY_MINI_PLAYER)) { setMiniPlayerEnabled(s.optBoolean(KEY_MINI_PLAYER, true)); count++ }
            if (s.has(KEY_PIP_ENABLED)) { setPipEnabled(s.optBoolean(KEY_PIP_ENABLED, true)); count++ }
            if (s.has(KEY_SWIPE_GESTURES)) { setSwipeGesturesEnabled(s.optBoolean(KEY_SWIPE_GESTURES, true)); count++ }
            if (s.has(KEY_BRIGHTNESS_ON_LEFT)) { setBrightnessOnLeft(s.optBoolean(KEY_BRIGHTNESS_ON_LEFT, true)); count++ }
            if (s.has(KEY_BRIGHTNESS_ZONE_PCT)) { setBrightnessZonePercent(s.optInt(KEY_BRIGHTNESS_ZONE_PCT, 35)); count++ }
            if (s.has(KEY_VOLUME_ZONE_PCT)) { setVolumeZonePercent(s.optInt(KEY_VOLUME_ZONE_PCT, 35)); count++ }
            if (s.has(KEY_GESTURE_HUD_SCALE)) { setGestureHudScale(s.optDouble(KEY_GESTURE_HUD_SCALE, 1.0).toFloat()); count++ }
            if (s.has(KEY_AI_ENHANCE_MODE)) { setAiEnhanceMode(s.optString(KEY_AI_ENHANCE_MODE, "off")); count++ }
            if (s.has(KEY_AI_ENHANCE_STRENGTH)) { setAiEnhanceStrength(s.optDouble(KEY_AI_ENHANCE_STRENGTH, 0.75).toFloat()); count++ }
            if (s.has(KEY_WIFI_QUALITY)) { setWifiQualityHeight(s.optInt(KEY_WIFI_QUALITY, 0)); count++ }
            if (s.has(KEY_MOBILE_QUALITY)) { setMobileQualityHeight(s.optInt(KEY_MOBILE_QUALITY, 0)); count++ }
            if (s.has(KEY_SB_ENABLED)) { setSbEnabled(s.optBoolean(KEY_SB_ENABLED, true)); count++ }
            if (s.has(KEY_SB_CATEGORIES)) {
                val cats = s.optString(KEY_SB_CATEGORIES, "").split(",").map { it.trim() }.filter { it in allSbCategories }.toSet()
                _sbCategories.value = cats
                prefs?.edit()?.putString(KEY_SB_CATEGORIES, cats.joinToString(","))?.apply()
                count++
            }
            if (s.has(KEY_SHOW_QUICK_NOTIFS)) { setShowQuickNotifs(s.optBoolean(KEY_SHOW_QUICK_NOTIFS, true)); count++ }
            if (s.has(KEY_SHOW_QUICK_QUALITY)) { setShowQuickQuality(s.optBoolean(KEY_SHOW_QUICK_QUALITY, true)); count++ }
            if (s.has(KEY_SHOW_CATEGORIES_ROW)) { setShowCategoriesRow(s.optBoolean(KEY_SHOW_CATEGORIES_ROW, true)); count++ }
            if (s.has(KEY_CATEGORIES_ABOVE_QUICK)) { setCategoriesAboveQuickBar(s.optBoolean(KEY_CATEGORIES_ABOVE_QUICK, false)); count++ }
            if (s.has(KEY_NAV_TAB_ORDER)) {
                val order = parseNavOrder(s.optString(KEY_NAV_TAB_ORDER, null))
                _navTabOrder.value = order
                prefs?.edit()?.putString(KEY_NAV_TAB_ORDER, order.joinToString(","))?.apply()
                count++
            }
            if (s.has(KEY_HIDDEN_NAV_TABS)) {
                val hidden = s.optString(KEY_HIDDEN_NAV_TABS, "").split(",").map { it.trim() }.filter { it in listOf("chats", "shorts", "downloads", "profile") }.toSet()
                _hiddenNavTabs.value = hidden
                prefs?.edit()?.putString(KEY_HIDDEN_NAV_TABS, hidden.joinToString(","))?.apply()
                count++
            }
            if (s.has(KEY_NAV_BAR_POSITION)) { setNavBarPosition(s.optString(KEY_NAV_BAR_POSITION, "bottom")); count++ }
            if (s.has(KEY_NAV_BAR_STYLE)) { setNavBarStyle(s.optString(KEY_NAV_BAR_STYLE, "liquid")); count++ }
            if (s.has(KEY_MINI_PLAYER_CORNER)) { setMiniPlayerCorner(s.optString(KEY_MINI_PLAYER_CORNER, "bottom_end")); count++ }
            if (s.has(KEY_COMPACT_FEED_CARDS)) { setCompactFeedCards(s.optBoolean(KEY_COMPACT_FEED_CARDS, false)); count++ }
            if (s.has(KEY_STARTUP_ANIM)) { setStartupAnimationEnabled(s.optBoolean(KEY_STARTUP_ANIM, true)); count++ }
            if (s.has(KEY_TAB_TRANSITIONS)) { setTabTransitionsEnabled(s.optBoolean(KEY_TAB_TRANSITIONS, true)); count++ }
            if (s.has(KEY_DPI_AUTO_VPN)) { setDpiAutoVpn(s.optBoolean(KEY_DPI_AUTO_VPN, true)); count++ }
            if (s.has(KEY_NATIVE_DPI_CUSTOM_ARGS)) { setNativeDpiCustomArgs(s.optString(KEY_NATIVE_DPI_CUSTOM_ARGS, "")); count++ }
            if (s.has(KEY_NATIVE_DPI_PRESET_WIFI)) { setPresetForNetwork("wifi", s.optString(KEY_NATIVE_DPI_PRESET_WIFI, "best_13_13"), triggerRestart = false); count++ }
            if (s.has(KEY_NATIVE_DPI_PRESET_MOBILE)) { setPresetForNetwork("mobile", s.optString(KEY_NATIVE_DPI_PRESET_MOBILE, "split_ladder_13"), triggerRestart = false); count++ }
            if (s.has(KEY_NATIVE_DPI_PRESET)) { setNativeDpiPreset(s.optString(KEY_NATIVE_DPI_PRESET, "best_13_13")); count++ }
            if (s.has(KEY_DPI_MODE)) { setDpiBypassMode(s.optString(KEY_DPI_MODE, "native_byedpi")); count++ }
            if (s.has(KEY_PL_SHOW_AI)) { setPlayerShowAi(s.optBoolean(KEY_PL_SHOW_AI, true)); count++ }
            if (s.has(KEY_PL_SHOW_NET_Q)) { setPlayerShowNetQuality(s.optBoolean(KEY_PL_SHOW_NET_Q, true)); count++ }
            if (s.has(KEY_PL_SHOW_SB)) { setPlayerShowSponsorBlock(s.optBoolean(KEY_PL_SHOW_SB, true)); count++ }
            if (s.has(KEY_PL_SHOW_GESTURES)) { setPlayerShowGestures(s.optBoolean(KEY_PL_SHOW_GESTURES, true)); count++ }
            if (s.has(KEY_PL_SHOW_DPI)) { setPlayerShowDpi(s.optBoolean(KEY_PL_SHOW_DPI, true)); count++ }
            if (s.has(KEY_PL_SHOW_LOCK)) { setPlayerShowLock(s.optBoolean(KEY_PL_SHOW_LOCK, true)); count++ }
            if (s.has(KEY_PL_SHOW_QUALITY)) { setPlayerShowQuality(s.optBoolean(KEY_PL_SHOW_QUALITY, true)); count++ }
            if (s.has(KEY_PL_SHOW_SPEED)) { setPlayerShowSpeed(s.optBoolean(KEY_PL_SHOW_SPEED, true)); count++ }
            if (s.has(KEY_PL_SHOW_SUBS)) { setPlayerShowSubtitles(s.optBoolean(KEY_PL_SHOW_SUBS, true)); count++ }
            if (s.has(KEY_PL_SHOW_NIGHT_AUDIO)) { setPlayerShowNightAudio(s.optBoolean(KEY_PL_SHOW_NIGHT_AUDIO, true)); count++ }
            if (s.has(KEY_NIGHT_AUDIO)) { setNightAudioEnabled(s.optBoolean(KEY_NIGHT_AUDIO, false)); count++ }
            if (s.has(KEY_HAPTIC_PROFILE)) { setHapticProfile(s.optString(KEY_HAPTIC_PROFILE, "standard")); count++ }
            if (s.has(KEY_ANTI_CLICKBAIT)) { setAntiClickbaitEnabled(s.optBoolean(KEY_ANTI_CLICKBAIT, false)); count++ }
            if (s.has(KEY_ANTI_CLICKBAIT_TITLES)) { setAntiClickbaitTitles(s.optBoolean(KEY_ANTI_CLICKBAIT_TITLES, true)); count++ }
            if (s.has(KEY_ANTI_CLICKBAIT_THUMBS)) { setAntiClickbaitThumbs(s.optBoolean(KEY_ANTI_CLICKBAIT_THUMBS, true)); count++ }
            if (s.has(KEY_ANTI_CLICKBAIT_API)) { setAntiClickbaitDeArrowApi(s.optBoolean(KEY_ANTI_CLICKBAIT_API, true)); count++ }
            if (s.has(KEY_HUD_BTN_SCALE)) { setHudButtonScale(s.optDouble(KEY_HUD_BTN_SCALE, 1.0).toFloat()); count++ }
            if (s.has(KEY_HUD_SHOW_CAPTIONS)) { setHudShowCaptions(s.optBoolean(KEY_HUD_SHOW_CAPTIONS, true)); count++ }
            if (s.has(KEY_HUD_SHOW_PREV_NEXT)) { setHudShowPrevNext(s.optBoolean(KEY_HUD_SHOW_PREV_NEXT, true)); count++ }
            if (s.has(KEY_HUD_SHOW_ZOOM)) { setHudShowZoomBtn(s.optBoolean(KEY_HUD_SHOW_ZOOM, true)); count++ }
            if (s.has(KEY_HUD_SHOW_MUTE)) { setHudShowMuteBtn(s.optBoolean(KEY_HUD_SHOW_MUTE, true)); count++ }
            if (s.has(KEY_HUD_SHOW_CHAPTER)) { setHudShowChapter(s.optBoolean(KEY_HUD_SHOW_CHAPTER, true)); count++ }
            if (s.has(KEY_HUD_SHOW_ACTIONS)) { setHudShowActionsRow(s.optBoolean(KEY_HUD_SHOW_ACTIONS, true)); count++ }
            if (s.has(KEY_HUD_ACTIONS_ALIGN)) { setHudActionsAlign(s.optString(KEY_HUD_ACTIONS_ALIGN, "start")); count++ }
            if (s.has(KEY_DTAP_SEEK_ENABLED)) { setDoubleTapSeekEnabled(s.optBoolean(KEY_DTAP_SEEK_ENABLED, true)); count++ }
            if (s.has(KEY_DTAP_SEEK_SEC)) { setDoubleTapSeekSec(s.optInt(KEY_DTAP_SEEK_SEC, 10)); count++ }
            if (s.has(KEY_HOLD_SPEED_ENABLED)) { setHoldSpeedEnabled(s.optBoolean(KEY_HOLD_SPEED_ENABLED, true)); count++ }
            if (s.has(KEY_HOLD_SPEED_RATE)) { setHoldSpeedRate(s.optDouble(KEY_HOLD_SPEED_RATE, 2.0).toFloat()); count++ }
            if (s.has(KEY_PINCH_ZOOM_ENABLED)) { setPinchZoomEnabled(s.optBoolean(KEY_PINCH_ZOOM_ENABLED, true)); count++ }
            if (s.has(KEY_DEFAULT_ZOOM_FILL)) { setDefaultZoomFill(s.optBoolean(KEY_DEFAULT_ZOOM_FILL, false)); count++ }
            if (s.has(KEY_TARGET_FPS)) { setTargetFps(s.optInt(KEY_TARGET_FPS, 120)); count++ }
            if (s.has(KEY_SAFE_DTAP_ZONE)) { setSafeDoubleTapZone(s.optBoolean(KEY_SAFE_DTAP_ZONE, true)); count++ }
            if (s.has(KEY_ACCENT_COLOR)) { setAccentColor(s.optString(KEY_ACCENT_COLOR, "red")); count++ }
            if (s.has(KEY_AMBILIGHT_ENABLED)) { setAmbilightEnabled(s.optBoolean(KEY_AMBILIGHT_ENABLED, true)); count++ }
            if (s.has(KEY_AMBILIGHT_INTENSITY)) { setAmbilightIntensity(s.optDouble(KEY_AMBILIGHT_INTENSITY, 0.58).toFloat()); count++ }
            if (s.has(KEY_AMBILIGHT_LIVE)) { setAmbilightLiveMode(s.optBoolean(KEY_AMBILIGHT_LIVE, true)); count++ }
            if (s.has(KEY_TOP_GLOW_ENABLED)) { setTopGlowEnabled(s.optBoolean(KEY_TOP_GLOW_ENABLED, true)); count++ }
            if (s.has(KEY_WALLPAPER_DIM)) { setWallpaperDim(s.optDouble(KEY_WALLPAPER_DIM, 0.68).toFloat()); count++ }
            if (s.has(KEY_LITE_MODE)) { setLiteModeEnabled(s.optBoolean(KEY_LITE_MODE, false)); count++ }
            if (s.has(KEY_MINI_STYLE)) { setMiniPlayerStyle(s.optString(KEY_MINI_STYLE, "docked")); count++ }
            if (s.has(KEY_CUSTOM_ACCENT_ARGB)) {
                val c = (s.optLong(KEY_CUSTOM_ACCENT_ARGB, 0xFFD71921L) and 0x00FFFFFFL) or 0xFF000000L
                _customAccentArgb.value = c
                prefs?.edit()?.putLong(KEY_CUSTOM_ACCENT_ARGB, c)?.apply()
                count++
            }
            if (s.has(KEY_AUTO_YT_RU_DUB)) { setAutoYtRuDub(s.optBoolean(KEY_AUTO_YT_RU_DUB, true)); count++ }
            if (s.has(KEY_ALLOW_YANDEX_VOT)) { setAllowYandexVotFallback(s.optBoolean(KEY_ALLOW_YANDEX_VOT, false)); count++ }
            if (s.has(KEY_BACKGROUND_PLAYBACK)) { setBackgroundPlaybackEnabled(s.optBoolean(KEY_BACKGROUND_PLAYBACK, false)); count++ }
            if (s.has(KEY_SCREEN_OFF_PLAYBACK)) { setScreenOffPlaybackEnabled(s.optBoolean(KEY_SCREEN_OFF_PLAYBACK, false)); count++ }
            if (s.has(KEY_NEW_YEAR_MODE)) { setNewYearModeEnabled(s.optBoolean(KEY_NEW_YEAR_MODE, true)); count++ }
            if (s.has(KEY_SNOW_INTENSITY)) { setSnowIntensity(s.optDouble(KEY_SNOW_INTENSITY, 0.8).toFloat()); count++ }
            if (s.has(KEY_SNOW_SPEED)) { setSnowSpeed(s.optDouble(KEY_SNOW_SPEED, 1.0).toFloat()); count++ }
            if (s.has(KEY_SNOW_OVER_CONTENT)) { setSnowOverContent(s.optBoolean(KEY_SNOW_OVER_CONTENT, false)); count++ }
            if (s.has(KEY_DOWNLOAD_WIFI_ONLY)) { setDownloadWifiOnly(s.optBoolean(KEY_DOWNLOAD_WIFI_ONLY, false)); count++ }
            if (s.has(KEY_ASK_LINK_OPEN)) { setAskBeforeOpeningLinks(s.optBoolean(KEY_ASK_LINK_OPEN, true)); count++ }
            if (s.has(KEY_FEED_LIVE_PREVIEW)) { setFeedLivePreviewEnabled(s.optBoolean(KEY_FEED_LIVE_PREVIEW, true)); count++ }
            if (s.has(KEY_AUTO_DL_FAV_CHANNELS)) { setAutoDownloadFavChannels(s.optBoolean(KEY_AUTO_DL_FAV_CHANNELS, true)); count++ }

            if (includeLibrary) {
                val lib = root.optJSONObject("library")
                if (lib != null) {
                    lib.optJSONArray("watchLater")?.let { count += UserLibraryManager.importWatchLaterJson(it) }
                    lib.optJSONArray("likedVideos")?.let { count += UserLibraryManager.importLikedJson(it) }
                    lib.optJSONArray("subscriptions")?.let { count += WatchHistoryManager.importSubscriptionsJson(it) }
                }
            }

            if (count == 0) {
                Result.failure(IllegalArgumentException("В JSON не найдено параметров NothingTube"))
            } else {
                NetworkClient.log("Импорт настроек: восстановлено $count записей")
                Result.success(count)
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun setHudButtonScale(scale: Float) {
        val safe = scale.coerceIn(0.75f, 1.35f)
        _hudButtonScale.value = safe
        prefs?.edit()?.putFloat(KEY_HUD_BTN_SCALE, safe)?.apply()
    }

    fun setHudShowCaptions(show: Boolean) {
        _hudShowCaptions.value = show
        prefs?.edit()?.putBoolean(KEY_HUD_SHOW_CAPTIONS, show)?.apply()
    }

    fun setHudShowPrevNext(show: Boolean) {
        _hudShowPrevNext.value = show
        prefs?.edit()?.putBoolean(KEY_HUD_SHOW_PREV_NEXT, show)?.apply()
    }

    fun setHudShowZoomBtn(show: Boolean) {
        _hudShowZoomBtn.value = show
        prefs?.edit()?.putBoolean(KEY_HUD_SHOW_ZOOM, show)?.apply()
    }

    fun setHudShowMuteBtn(show: Boolean) {
        _hudShowMuteBtn.value = show
        prefs?.edit()?.putBoolean(KEY_HUD_SHOW_MUTE, show)?.apply()
    }

    fun setHudShowChapter(show: Boolean) {
        _hudShowChapter.value = show
        prefs?.edit()?.putBoolean(KEY_HUD_SHOW_CHAPTER, show)?.apply()
    }

    fun setHudShowActionsRow(show: Boolean) {
        _hudShowActionsRow.value = show
        prefs?.edit()?.putBoolean(KEY_HUD_SHOW_ACTIONS, show)?.apply()
    }

    fun setHudActionsAlign(align: String) {
        val safe = if (align in listOf("start", "center", "end")) align else "start"
        _hudActionsAlign.value = safe
        prefs?.edit()?.putString(KEY_HUD_ACTIONS_ALIGN, safe)?.apply()
    }

    fun setDoubleTapSeekEnabled(enabled: Boolean) {
        _doubleTapSeekEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_DTAP_SEEK_ENABLED, enabled)?.apply()
    }

    fun setDoubleTapSeekSec(sec: Int) {
        val safe = sec.coerceIn(5, 30)
        _doubleTapSeekSec.value = safe
        prefs?.edit()?.putInt(KEY_DTAP_SEEK_SEC, safe)?.apply()
    }

    fun setHoldSpeedEnabled(enabled: Boolean) {
        _holdSpeedEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_HOLD_SPEED_ENABLED, enabled)?.apply()
    }

    fun setHoldSpeedRate(rate: Float) {
        val safe = rate.coerceIn(1.25f, 3.0f)
        _holdSpeedRate.value = safe
        prefs?.edit()?.putFloat(KEY_HOLD_SPEED_RATE, safe)?.apply()
    }

    fun setPinchZoomEnabled(enabled: Boolean) {
        _pinchZoomEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_PINCH_ZOOM_ENABLED, enabled)?.apply()
    }

    fun setDefaultZoomFill(enabled: Boolean) {
        _defaultZoomFill.value = enabled
        prefs?.edit()?.putBoolean(KEY_DEFAULT_ZOOM_FILL, enabled)?.apply()
    }

    fun setTargetFps(fps: Int) {
        val safe = if (fps <= 0) 0 else fps.coerceIn(30, 144)
        _targetFps.value = safe
        prefs?.edit()?.putInt(KEY_TARGET_FPS, safe)?.apply()
        NetworkClient.log("Целевая частота кадров: ${fpsLabel(safe)}")
    }

    fun fpsLabel(fps: Int): String = if (fps <= 0) "АВТО" else "${fps} FPS"

    fun setSafeDoubleTapZone(enabled: Boolean) {
        _safeDoubleTapZone.value = enabled
        prefs?.edit()?.putBoolean(KEY_SAFE_DTAP_ZONE, enabled)?.apply()
    }

    fun resetPlayerOverlaySettings() {
        setSafeDoubleTapZone(true)
        setHudButtonScale(1.0f)
        setHudShowCaptions(true)
        setHudShowPrevNext(true)
        setHudShowZoomBtn(true)
        setHudShowMuteBtn(true)
        setHudShowChapter(true)
        setHudShowActionsRow(true)
        setHudActionsAlign("start")
        setDoubleTapSeekEnabled(true)
        setDoubleTapSeekSec(10)
        setHoldSpeedEnabled(true)
        setHoldSpeedRate(2.0f)
        setPinchZoomEnabled(true)
        setDefaultZoomFill(false)
    }

    fun resetGestureSettings() {
        setBrightnessOnLeft(true)
        setBrightnessZonePercent(35)
        setVolumeZonePercent(35)
        setGestureHudScale(1.0f)
    }
}
