package com.nothingtube.app.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.NothingHaptics

data class AppIconOption(
    val id: String,
    val label: String,
    val aliasName: String
)

object AppIconManager {
    private const val PREFS = "nothingtube_app_icon_v1"
    private const val KEY_ICON = "selected_icon"

    val options: List<AppIconOption> = listOf(
        AppIconOption("default", "Nothing", "com.nothingtube.app.LauncherDefault"),
        AppIconOption("newyear", "Новый год", "com.nothingtube.app.LauncherNewYear"),
        AppIconOption("youtube", "YouTube", "com.nothingtube.app.LauncherYouTube"),
        AppIconOption("mono", "Монохром", "com.nothingtube.app.LauncherMono"),
        AppIconOption("neon", "Неон", "com.nothingtube.app.LauncherNeon")
    )

    fun getActiveIconId(context: Context): String {
        val pm = context.packageManager
        val pkg = context.packageName
        for (opt in options) {
            val state = try {
                pm.getComponentEnabledSetting(ComponentName(pkg, opt.aliasName))
            } catch (_: Throwable) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return opt.id
        }
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ICON, "default")
        return options.firstOrNull { it.id == saved }?.id ?: "default"
    }

    fun applyIcon(context: Context, iconId: String): Boolean {
        val target = options.firstOrNull { it.id == iconId } ?: return false
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            pm.setComponentEnabledSetting(
                ComponentName(pkg, target.aliasName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            for (opt in options) {
                if (opt.id != target.id) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, opt.aliasName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ICON, target.id)
                .apply()
            true
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
fun AppIconPickerRow(
    isLight: Boolean,
    primaryFg: Color,
    secondaryFg: Color,
    accent: Color,
    onIconChanged: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf(AppIconManager.getActiveIconId(context)) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(AppIconManager.options, key = { it.id }) { opt ->
                val isSel = opt.id == selectedId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (!isSel) {
                                NothingHaptics.confirm()
                                if (AppIconManager.applyIcon(context, opt.id)) {
                                    selectedId = opt.id
                                    onIconChanged(opt.label)
                                }
                            }
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .border(
                                width = if (isSel) 2.dp else 0.8.dp,
                                color = if (isSel) accent else if (isLight) Color(0xFFD6DAE3) else Color(0x28FFFFFF),
                                shape = RoundedCornerShape(15.dp)
                            )
                    ) {
                        AppIconPreviewArt(iconId = opt.id, modifier = Modifier.fillMaxSize())
                        if (isSel) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = opt.label,
                        color = if (isSel) primaryFg else secondaryFg,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Лаунчер обновит значок на рабочем столе за 1–3 секунды",
            color = secondaryFg,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun AppIconPreviewArt(iconId: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bg = when (iconId) {
            "newyear" -> Color(0xFF0A1628)
            "youtube" -> Color(0xFFFFFFFF)
            "mono" -> Color(0xFF08090C)
            "neon" -> Color(0xFF0B0718)
            else -> Color(0xFF0D0D10)
        }
        drawRect(color = bg)

        val tileW = w * 0.66f
        val tileH = h * 0.46f
        val tx = (w - tileW) / 2f
        val ty = (h - tileH) / 2f + if (iconId == "newyear") h * 0.04f else 0f
        val corner = CornerRadius(w * 0.12f, w * 0.12f)

        if (iconId == "newyear") {
            val snow = Color(0x66FFFFFF)
            drawCircle(snow, radius = w * 0.02f, center = Offset(w * 0.18f, h * 0.18f))
            drawCircle(snow, radius = w * 0.024f, center = Offset(w * 0.84f, h * 0.18f))
            drawCircle(snow, radius = w * 0.018f, center = Offset(w * 0.82f, h * 0.84f))
            drawCircle(snow, radius = w * 0.018f, center = Offset(w * 0.20f, h * 0.84f))
        }

        val tileColor = when (iconId) {
            "youtube" -> Color(0xFFFF0033)
            "mono" -> Color(0xFF1C1F27)
            "neon" -> Color(0xFF181130)
            else -> Color(0xFFE51924)
        }
        drawRoundRect(color = tileColor, topLeft = Offset(tx, ty), size = Size(tileW, tileH), cornerRadius = corner)

        if (iconId == "mono") {
            drawRoundRect(
                color = Color(0xFFE8EAEF),
                topLeft = Offset(tx, ty),
                size = Size(tileW, tileH),
                cornerRadius = corner,
                style = Stroke(width = w * 0.025f)
            )
        } else if (iconId == "neon") {
            drawRoundRect(
                color = Color(0xFF00E5FF),
                topLeft = Offset(tx, ty),
                size = Size(tileW, tileH),
                cornerRadius = corner,
                style = Stroke(width = w * 0.03f)
            )
        }

        if (iconId == "youtube") {
            val tri = Path().apply {
                moveTo(w * 0.42f, h * 0.39f)
                lineTo(w * 0.42f, h * 0.61f)
                lineTo(w * 0.62f, h * 0.50f)
                close()
            }
            drawPath(tri, color = Color.White)
        } else {
            val r = w * 0.026f
            val cols = listOf(
                0.38f to listOf(0.39f, 0.46f, 0.54f, 0.61f),
                0.46f to listOf(0.43f, 0.50f, 0.57f),
                0.54f to listOf(0.46f, 0.54f),
                0.62f to listOf(0.50f)
            )
            val yShift = if (iconId == "newyear") 0.04f else 0f
            for ((cx, ys) in cols) {
                for (cy in ys) {
                    drawCircle(color = Color.White, radius = r, center = Offset(w * cx, h * (cy + yShift)))
                }
            }
            val cornerDot = when (iconId) {
                "newyear" -> Color(0xFFFFD54F)
                "neon" -> Color(0xFFFF2A85)
                "mono" -> null
                else -> Color(0xFF0D0D10)
            }
            if (cornerDot != null) {
                drawCircle(color = cornerDot, radius = r * 1.05f, center = Offset(w * 0.72f, h * (0.37f + yShift)))
            }
        }

        if (iconId == "newyear") {
            val hat = Path().apply {
                moveTo(w * 0.18f, h * 0.35f)
                lineTo(w * 0.36f, h * 0.16f)
                lineTo(w * 0.52f, h * 0.28f)
                close()
            }
            drawPath(hat, color = Color(0xFFC61822))
            drawLine(
                color = Color.White,
                start = Offset(w * 0.17f, h * 0.36f),
                end = Offset(w * 0.53f, h * 0.28f),
                strokeWidth = w * 0.065f
            )
            drawCircle(color = Color.White, radius = w * 0.052f, center = Offset(w * 0.50f, h * 0.18f))
        }
    }
}
