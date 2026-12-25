package com.nothingtube.app.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.ui.player.PlayerAmbientBridge

object NothingColors {
    var isLightTheme by mutableStateOf(false)
    var accentColor by mutableStateOf(Color(0xFFD71921))
    var customTextColor by mutableStateOf<Color?>(null)

    val Black: Color get() = if (isLightTheme) Color(0xFFF5F5F7) else Color(0xFF000000)
    val Surface: Color get() = if (isLightTheme) Color(0xFFFFFFFF) else Color(0xFF0E0E10)
    val SurfaceElevated: Color get() = if (isLightTheme) Color(0xFFECECF1) else Color(0xFF161619)
    val Border: Color get() = if (isLightTheme) Color(0xFFDADAE2) else Color(0xFF26262C)
    val BorderSubtle: Color get() = if (isLightTheme) Color(0xFFE6E6EC) else Color(0xFF1C1C22)
    val White: Color get() = customTextColor ?: if (isLightTheme) Color(0xFF111114) else Color(0xFFFFFFFF)
    val TextPrimary: Color get() = customTextColor ?: if (isLightTheme) Color(0xFF111114) else Color(0xFFFFFFFF)
    val TextSecondary: Color get() = customTextColor?.copy(alpha = 0.72f) ?: if (isLightTheme) Color(0xFF555562) else Color(0xFF9A9AA6)
    val TextMuted: Color get() = customTextColor?.copy(alpha = 0.52f) ?: if (isLightTheme) Color(0xFF828290) else Color(0xFF6B6B76)
    val Red: Color get() = accentColor
    val RedGlow: Color get() = accentColor.copy(alpha = 0.20f)
    val DotGrid: Color get() = if (isLightTheme) Color(0x18111114) else Color(0x22FFFFFF)
}

val NothingTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = 1.6.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 1.2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.2.sp
    )
)

@Composable
fun NothingTubeTheme(content: @Composable () -> Unit) {
    val themeMode by AppSettings.themeMode.collectAsState()
    val accentId by AppSettings.accentColor.collectAsState()
    val customArgb by AppSettings.customAccentArgb.collectAsState()
    val customTextEnabled by AppSettings.customTextColorEnabled.collectAsState()
    val customTextArgb by AppSettings.customTextArgb.collectAsState()
    val uiPresetNow by com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState()
    val liveAmb by PlayerAmbientBridge.liveAccentColor.collectAsState()
    val resolvedCustomText = if (uiPresetNow != "youtube" && customTextEnabled) Color(customTextArgb) else null
    if (NothingColors.customTextColor != resolvedCustomText) {
        NothingColors.customTextColor = resolvedCustomText
    }
    val targetAccent = when (accentId) {
        "ambilight" -> liveAmb
        "custom" -> Color(customArgb)
        else -> Color(AppSettings.accentColorArgb(accentId))
    }
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(if (accentId == "custom") 90 else 280),
        label = "globalAccent"
    )
    if (NothingColors.accentColor != animatedAccent) {
        NothingColors.accentColor = animatedAccent
    }

    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    NothingColors.isLightTheme = !useDark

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
            onPrimary = Color.White,
            background = Color(0xFF000000),
            onBackground = Color.White,
            surface = Color(0xFF0E0E10),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF161619),
            onSurfaceVariant = Color(0xFF9A9AA6),
            outline = Color(0xFF26262C)
        )
    } else {
        lightColorScheme(
            primary = animatedAccent,
            onPrimary = Color.White,
            background = Color(0xFFF5F5F7),
            onBackground = Color(0xFF111114),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF111114),
            surfaceVariant = Color(0xFFECECF1),
            onSurfaceVariant = Color(0xFF555562),
            outline = Color(0xFFDADAE2)
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = NothingTypography,
        content = content
    )
}
