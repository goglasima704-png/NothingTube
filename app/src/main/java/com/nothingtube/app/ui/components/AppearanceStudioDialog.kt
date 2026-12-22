package com.nothingtube.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AppearanceStudioDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeMode by AppSettings.themeMode.collectAsState()
    val accentId by AppSettings.accentColor.collectAsState()
    val liveAccent = rememberLiquidGlassAccentColor()
    val topGlow by AppSettings.topGlowEnabled.collectAsState()
    val wallpaperPath by AppSettings.wallpaperPath.collectAsState()
    val wallpaperDim by AppSettings.wallpaperDim.collectAsState()
    val ambEnabled by AppSettings.ambilightEnabled.collectAsState()
    val ambIntensity by AppSettings.ambilightIntensity.collectAsState()
    val ambLive by AppSettings.ambilightLiveMode.collectAsState()
    val miniStyle by AppSettings.miniPlayerStyle.collectAsState()
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val compactCards by AppSettings.compactFeedCards.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val availableFps by DisplayRefreshManager.availableTargets.collectAsState()

    var tab by remember { mutableStateOf("colors") }
    var note by remember { mutableStateOf<String?>(null) }
    var cacheMb by remember { mutableStateOf(NothingImageLoader.getDiskCacheSizeBytes(context) / (1024.0 * 1024.0)) }

    val pickWallpaper = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                saveDownscaledWallpaper(context, uri)
            }
            if (saved != null) {
                AppSettings.setWallpaperPath(saved.absolutePath)
                NothingHaptics.confirm()
                note = "Обои установлены!"
            } else {
                note = "Не удалось прочитать изображение"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (NothingColors.isLightTheme) NothingColors.Surface else Color(0xF2101016),
            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(liveAccent.copy(alpha = 0.7f), NothingColors.Border))),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(liveAccent.copy(alpha = 0.18f))
                                .border(1.dp, liveAccent.copy(alpha = 0.65f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = liveAccent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "СТУДИЯ ОФОРМЛЕНИЯ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.1.sp
                            )
                            Text(
                                text = "Цвета, обои, Ambilight и скорость",
                                color = NothingColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NothingColors.White, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "colors" to "Цвета",
                        "wallpaper" to "Обои",
                        "ambilight" to "Подсветка",
                        "speed" to "Скорость"
                    ).forEach { (id, label) ->
                        val sel = tab == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (sel) liveAccent else NothingColors.SurfaceElevated)
                                .border(1.dp, if (sel) liveAccent else NothingColors.Border, CircleShape)
                                .clickable {
                                    NothingHaptics.tick()
                                    tab = id
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color.White else NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (tab) {
                        "colors" -> {
                            StudioSectionTitle("АКЦЕНТНЫЙ ЦВЕТ ПРИЛОЖЕНИЯ")
                            val swatches = remember {
                                listOf(
                                    Triple("red", "Красный", Color(0xFFD71921)),
                                    Triple("emerald", "Изумруд", Color(0xFF30D158)),
                                    Triple("ice", "Лёд", Color(0xFF38BDF8)),
                                    Triple("violet", "Неон", Color(0xFFA855F7)),
                                    Triple("amber", "Янтарь", Color(0xFFFFB300)),
                                    Triple("ambilight", "Авто", Color(0xFFE0E0EC))
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                swatches.chunked(3).forEach { rowItems ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        rowItems.forEach { (id, title, swatchColor) ->
                                            val sel = accentId == id
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(if (sel) liveAccent.copy(alpha = 0.18f) else NothingColors.SurfaceElevated)
                                                    .border(if (sel) 1.5.dp else 1.dp, if (sel) liveAccent else NothingColors.Border, RoundedCornerShape(16.dp))
                                                    .clickable {
                                                        NothingHaptics.tick()
                                                        AppSettings.setAccentColor(id)
                                                    }
                                                    .padding(vertical = 11.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(if (id == "ambilight") liveAccent else swatchColor)
                                                        .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(title, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            StudioSectionTitle("ТЕМА ОФОРМЛЕНИЯ")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("system" to "Системная", "dark" to "Тёмная", "light" to "Светлая").forEach { (id, lbl) ->
                                    val sel = themeMode == id
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (sel) liveAccent else NothingColors.SurfaceElevated)
                                            .border(1.dp, if (sel) liveAccent else NothingColors.Border, RoundedCornerShape(14.dp))
                                            .clickable {
                                                NothingHaptics.tick()
                                                AppSettings.setThemeMode(id)
                                            }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(lbl, color = if (sel) Color.White else NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                }
                            }

                            StudioToggleCard(
                                title = "Верхнее свечение в ленте",
                                subtitle = "Мягкий градиент в цвет акцента в верхней части экрана",
                                checked = topGlow,
                                onCheckedChange = { AppSettings.setTopGlowEnabled(it) }
                            )
                        }

                        "wallpaper" -> {
                            StudioSectionTitle("СВОИ ОБОИ ФОНА")
                            val hasWall = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(18.dp))
                            ) {
                                if (hasWall) {
                                    AsyncImage(
                                        model = File(wallpaperPath),
                                        contentDescription = "Обои",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = wallpaperDim))
                                    )
                                    Text(
                                        text = "Так будет выглядеть фон в ленте",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NothingColors.TextMuted, modifier = Modifier.size(30.dp))
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Обои не выбраны", color = NothingColors.TextSecondary, fontSize = 12.sp)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(liveAccent)
                                        .clickable {
                                            NothingHaptics.tap()
                                            pickWallpaper.launch("image/*")
                                        }
                                        .padding(vertical = 11.dp)
                                ) {
                                    Text("ВЫБРАТЬ ИЗ ГАЛЕРЕИ", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                                if (hasWall) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(NothingColors.SurfaceElevated)
                                            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                            .clickable {
                                                NothingHaptics.tick()
                                                try { File(wallpaperPath).delete() } catch (_: Throwable) {}
                                                AppSettings.setWallpaperPath("")
                                                note = "Обои удалены"
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = NothingColors.Red, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (hasWall) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("ЗАТЕМНЕНИЕ ОБОЕВ", color = NothingColors.TextSecondary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    Text("${(wallpaperDim * 100f).roundToInt()}%", color = NothingColors.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                                Slider(
                                    value = wallpaperDim,
                                    onValueChange = { AppSettings.setWallpaperDim(it) },
                                    valueRange = 0.25f..0.92f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = liveAccent,
                                        inactiveTrackColor = NothingColors.Border
                                    )
                                )
                            }
                        }

                        "ambilight" -> {
                            StudioSectionTitle("ПОДСВЕТКА ВОКРУГ ВИДЕО (AMBILIGHT)")
                            StudioToggleCard(
                                title = "Включить подсветку Ambilight",
                                subtitle = "Мягкое цветное свечение вокруг плеера в портретном режиме",
                                checked = ambEnabled,
                                onCheckedChange = { AppSettings.setAmbilightEnabled(it) }
                            )
                            if (ambEnabled) {
                                StudioToggleCard(
                                    title = "Живое переливание по кадрам",
                                    subtitle = "Выключи для «Лёгкого режима» — цвет берётся 1 раз с обложки и не грузит процессор",
                                    checked = ambLive,
                                    onCheckedChange = { AppSettings.setAmbilightLiveMode(it) }
                                )
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("ЯРКОСТЬ ПОДСВЕТКИ", color = NothingColors.TextSecondary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    Text("${(ambIntensity * 100f).roundToInt()}%", color = NothingColors.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                                Slider(
                                    value = ambIntensity,
                                    onValueChange = { AppSettings.setAmbilightIntensity(it) },
                                    valueRange = 0.15f..1.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = liveAccent,
                                        inactiveTrackColor = NothingColors.Border
                                    )
                                )
                            }

                            StudioSectionTitle("СТИЛЬ СВЕРНУТОГО МИНИ-ПЛЕЕРА")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("docked" to "Полоса снизу", "floating" to "Плавающее окно").forEach { (id, lbl) ->
                                    val sel = miniStyle == id
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (sel) liveAccent else NothingColors.SurfaceElevated)
                                            .border(1.dp, if (sel) liveAccent else NothingColors.Border, RoundedCornerShape(14.dp))
                                            .clickable {
                                                NothingHaptics.tick()
                                                AppSettings.setMiniPlayerStyle(id)
                                            }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(lbl, color = if (sel) Color.White else NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        else -> {
                            StudioSectionTitle("ОПТИМИЗАЦИЯ ДЛЯ СТАРЫХ ТЕЛЕФОНОВ")
                            StudioToggleCard(
                                title = "Лёгкий режим (Lite)",
                                subtitle = "Убирает фоновую сетку, живой захват Ambilight и лишние анимации, уменьшает размер обложек в памяти",
                                checked = liteMode,
                                onCheckedChange = { AppSettings.setLiteModeEnabled(it) }
                            )
                            StudioToggleCard(
                                title = "Компактные карточки ленты",
                                subtitle = "Меньше нагрузка на экран и быстрее прокрутка списка",
                                checked = compactCards,
                                onCheckedChange = { AppSettings.setCompactFeedCards(it) }
                            )
                            StudioSectionTitle("ЧАСТОТА КАДРОВ ЭКРАНА")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(availableFps) { hz ->
                                    NothingPillTag(
                                        text = AppSettings.fpsLabel(hz),
                                        accent = targetFps == hz,
                                        onClick = {
                                            NothingHaptics.tick()
                                            AppSettings.setTargetFps(hz)
                                        }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 13.dp, vertical = 11.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = liveAccent, modifier = Modifier.size(16.dp))
                                        Text("Кэш обложек", color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                    Text(
                                        text = String.format(Locale.US, "Занято %.1f МБ на диске", cacheMb),
                                        color = NothingColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                NothingPillTag(
                                    text = "ОЧИСТИТЬ",
                                    accent = true,
                                    onClick = {
                                        NothingImageLoader.clearAllCaches(context)
                                        cacheMb = 0.0
                                        NothingHaptics.confirm()
                                        note = "Кэш очищен!"
                                    }
                                )
                            }
                        }
                    }
                }

                if (!note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(note ?: "", color = Color(0xFF30D158), fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(liveAccent)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp)
                ) {
                    Text("ГОТОВО", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
                }
            }
        }
    }
}

@Composable
private fun StudioSectionTitle(text: String) {
    Text(
        text = text,
        color = NothingColors.TextSecondary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp
    )
}

@Composable
private fun StudioToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 9.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = NothingColors.TextSecondary, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                NothingHaptics.tick()
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NothingColors.Red,
                uncheckedThumbColor = NothingColors.TextSecondary,
                uncheckedTrackColor = NothingColors.Surface,
                uncheckedBorderColor = NothingColors.Border
            )
        )
    }
}

private fun saveDownscaledWallpaper(context: android.content.Context, uri: Uri): File? {
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > 1440) { sample *= 2 }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        context.filesDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("custom_wallpaper_") && f.name.endsWith(".jpg")) f.delete()
        }
        val out = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
        FileOutputStream(out).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        bmp.recycle()
        out
    } catch (_: Throwable) {
        null
    }
}
