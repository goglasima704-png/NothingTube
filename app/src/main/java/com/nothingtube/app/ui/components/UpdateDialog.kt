package com.nothingtube.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.AppUpdater
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun UpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uiState by AppUpdater.state.collectAsState()
    val release = uiState.availableRelease ?: return
    val currentVer = remember { AppUpdater.getCurrentVersionName(context) }
    val hasDownloaded = !uiState.downloadedApkPath.isNullOrBlank()

    Dialog(
        onDismissRequest = {
            if (!uiState.isDownloading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .staggeredEntrance(true, 0, 26f, 340)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(NothingColors.Red.copy(alpha = 0.16f))
                                .border(1.dp, NothingColors.Red.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = NothingColors.Red,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (release.isPrerelease) "BETA // ${release.tagName.uppercase()}" else "ОБНОВЛЕНИЕ // ${release.tagName.uppercase()}",
                                color = if (release.isPrerelease) Color(0xFFFFB300) else NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            val sizeTxt = AppUpdater.formatMb(release.apkSizeBytes)
                            Text(
                                text = buildString {
                                    append("v$currentVer → ${release.tagName}")
                                    if (sizeTxt.isNotBlank()) append(" • $sizeTxt")
                                },
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                    if (!uiState.isDownloading) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .clickable(onClick = onDismiss)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Закрыть",
                                tint = NothingColors.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Список изменений из GitHub Release
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp, max = 260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(16.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(13.dp)
                ) {
                    Text(
                        text = "ЧТО БУДЕТ В ОБНОВЛЕНИИ",
                        color = NothingColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val lines = release.changelog.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    if (lines.isEmpty()) {
                        Text(
                            text = "Новая сборка NothingTube готова к установке.",
                            color = NothingColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        lines.forEach { raw ->
                            when {
                                raw.startsWith("###") || raw.startsWith("##") -> {
                                    val hdr = raw.trimStart('#').trim()
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = hdr.uppercase(),
                                        color = NothingColors.Red,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.1.sp
                                    )
                                }
                                raw.startsWith("- ") || raw.startsWith("* ") || raw.startsWith("• ") -> {
                                    val body = raw.drop(2).replace("**", "").trim()
                                    Row(verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(NothingColors.White)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = body,
                                            color = NothingColors.White,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                                else -> {
                                    Text(
                                        text = raw.replace("**", ""),
                                        color = NothingColors.TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.isDownloading) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val pct = (uiState.downloadProgress * 100f).toInt().coerceIn(0, 100)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "СКАЧИВАНИЕ APK... $pct%",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        val doneTxt = AppUpdater.formatMb(uiState.downloadedBytes)
                        val totTxt = AppUpdater.formatMb(uiState.totalBytes)
                        if (doneTxt.isNotBlank()) {
                            Text(
                                text = if (totTxt.isNotBlank()) "$doneTxt / $totTxt" else doneTxt,
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    LinearProgressIndicator(
                        progress = { uiState.downloadProgress.coerceIn(0f, 1f) },
                        color = NothingColors.Red,
                        trackColor = NothingColors.SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                    )
                }

                if (uiState.needsInstallPermission) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Включи «Разрешить установку из этого источника» для NothingTube, затем вернись и нажми «УСТАНОВИТЬ APK».",
                        color = Color(0xFFFFB300),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                if (uiState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.errorMessage ?: "",
                        color = NothingColors.Red,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isDownloading) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, CircleShape)
                                .clickable {
                                    NothingHaptics.tap()
                                    AppUpdater.cancelDownload()
                                }
                                .padding(vertical = 11.dp)
                        ) {
                            Text(
                                text = "ОТМЕНИТЬ ЗАГРУЗКУ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(NothingColors.SurfaceElevated)
                                .border(1.dp, NothingColors.Border, CircleShape)
                                .clickable {
                                    NothingHaptics.tick()
                                    onDismiss()
                                }
                                .padding(vertical = 11.dp)
                        ) {
                            Text(
                                text = "ПОЗЖЕ",
                                color = NothingColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1.45f)
                                .clip(CircleShape)
                                .background(NothingColors.Red)
                                .clickable {
                                    NothingHaptics.tap()
                                    if (hasDownloaded) {
                                        AppUpdater.installDownloadedApk(context)
                                    } else {
                                        AppUpdater.startDownloadAndInstall(context)
                                    }
                                }
                                .padding(vertical = 11.dp, horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    hasDownloaded -> "УСТАНОВИТЬ APK"
                                    release.apkUrl.isNullOrBlank() -> "ОТКРЫТЬ GITHUB"
                                    else -> "ОБНОВИТЬ"
                                },
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.9.sp
                            )
                        }
                    }
                }

                if (!uiState.isDownloading) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Пропустить эту версию",
                        color = NothingColors.TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable {
                                NothingHaptics.tick()
                                AppUpdater.skipCurrentRelease(context)
                            }
                            .padding(vertical = 2.dp, horizontal = 8.dp)
                    )
                }
            }
        }
    }
}
