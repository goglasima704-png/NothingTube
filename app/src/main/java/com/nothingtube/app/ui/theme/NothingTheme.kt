package com.nothingtube.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.UiStyleExtras
import com.nothingtube.app.ui.player.PlayerAmbientBridge

object NothingColors {
    var isLightTheme by mutableStateOf(false)
    var accentColor by mutableStateOf(Color(0xFFD71921))
    var customTextColor by mutableStateOf<Color?>(null)

    val Black: Color get() = if (isLightTheme) Color(0xFFF6F7F9) else Color(0xFF08090C)
    val Surface: Color get() = if (isLightTheme) Color(0xFFFFFFFF) else Color(0xFF13151B)
    val SurfaceElevated: Color get() = if (isLightTheme) Color(0xFFEDEEF2) else Color(0xFF1C1F27)
    val Border: Color get() = if (isLightTheme) Color(0xFFD9DCE3) else Color(0xFF282C36)
    val BorderSubtle: Color get() = if (isLightTheme) Color(0xFFE6E8EE) else Color(0xFF1E212B)
    val White: Color get() = customTextColor ?: if (isLightTheme) Color(0xFF111318) else Color(0xFFF3F4F7)
    val TextPrimary: Color get() = customTextColor ?: if (isLightTheme) Color(0xFF111318) else Color(0xFFF3F4F7)
    val TextSecondary: Color get() = customTextColor?.copy(alpha = 0.76f) ?: if (isLightTheme) Color(0xFF4E5361) else Color(0xFFADAFB9)
    val TextMuted: Color get() = customTextColor?.copy(alpha = 0.58f) ?: if (isLightTheme) Color(0xFF5E6472) else Color(0xFF878B98)
    val Red: Color get() = accentColor
    val RedGlow: Color get() = accentColor.copy(alpha = 0.18f)
    val DotGrid: Color get() = if (isLightTheme) Color(0x12111318) else Color(0x16FFFFFF)
}

private fun buildNothingTypography(family: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        fontFeatureSettings = "tnum"
    )
)

val NothingTypography = buildNothingTypography(FontFamily.SansSerif)

@Composable
fun NothingTubeTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    UiStyleExtras.ensureInit(context)
    val themeMode by AppSettings.themeMode.collectAsState()
    val accentId by AppSettings.accentColor.collectAsState()
    val customArgb by AppSettings.customAccentArgb.collectAsState()
    val customTextEnabled by AppSettings.customTextColorEnabled.collectAsState()
    val customTextArgb by AppSettings.customTextArgb.collectAsState()
    val uiPresetNow by com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState()
    val liveAmb by PlayerAmbientBridge.liveAccentColor.collectAsState()
    val dynamicColorsOn by UiStyleExtras.dynamicColorsEnabled.collectAsState()
    val fontStyle by UiStyleExtras.appFontStyle.collectAsState()

    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    NothingColors.isLightTheme = !useDark

    val resolvedCustomText = if (uiPresetNow != "youtube" && customTextEnabled) Color(customTextArgb) else null
    if (NothingColors.customTextColor != resolvedCustomText) {
        NothingColors.customTextColor = resolvedCustomText
    }

    val dynamicScheme = if (dynamicColorsOn && uiPresetNow != "youtube" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val targetAccent = when {
        dynamicScheme != null -> dynamicScheme.primary
        accentId == "ambilight" -> liveAmb
        accentId == "custom" -> Color(customArgb)
        else -> Color(AppSettings.accentColorArgb(accentId))
    }
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(if (accentId == "custom") 90 else 220),
        label = "globalAccent"
    )
    if (NothingColors.accentColor != animatedAccent) {
        NothingColors.accentColor = animatedAccent
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val scheme = if (useDark) {
        darkColorScheme(
            primary = animatedAccent,
            onPrimary = Color(0xFFF3F4F7),
            background = Color(0xFF08090C),
            onBackground = Color(0xFFF3F4F7),
            surface = Color(0xFF13151B),
            onSurface = Color(0xFFF3F4F7),
            surfaceVariant = Color(0xFF1C1F27),
            onSurfaceVariant = Color(0xFFADAFB9),
            outline = Color(0xFF282C36)
        )
    } else {
        lightColorScheme(
            primary = animatedAccent,
            onPrimary = Color(0xFFFFFFFF),
            background = Color(0xFFF6F7F9),
            onBackground = Color(0xFF111318),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF111318),
            surfaceVariant = Color(0xFFEDEEF2),
            onSurfaceVariant = Color(0xFF4E5361),
            outline = Color(0xFFD9DCE3)
        )
    }

    val activeFamily = when {
        uiPresetNow == "youtube" -> FontFamily.SansSerif
        fontStyle == "serif" -> FontFamily.Serif
        fontStyle == "mono" -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val activeTypography = remember(activeFamily) { buildNothingTypography(activeFamily) }

    MaterialTheme(
        colorScheme = scheme,
        typography = activeTypography,
        content = content
    )
}
