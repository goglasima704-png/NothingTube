package com.nothingtube.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.CrashBugTracker
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CrashTrackerDialog(onDismiss: () -> Unit) {
    val reports by CrashBugTracker.reports.collectAsState()
    val cloudSync by CrashBugTracker.cloudSyncEnabled.collectAsState()
    val clipboard = LocalClipboardManager.current
    val timeFmt = remember { SimpleDateFormat("dd.MM HH:mm:ss", Locale.US) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    val isLight = NothingColors.isLightTheme
    val accent = NothingColors.Red

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isLight) NothingColors.Surface else Color(0xF4101016),
            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.6f), NothingColors.Border))),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp)
                .heightIn(max = 620.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Трекер ошибок (${reports.size})",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(NothingColors.SurfaceElevated)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NothingColors.White, modifier = Modifier.size(17.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(0.75.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                        .clickable { CrashBugTracker.setCloudSyncEnabled(!cloudSync) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Облачная отправка (Firebase)", color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Text("Автоматически сохраняет краши в базу NothingTube", color = NothingColors.TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = cloudSync,
                        onCheckedChange = { CrashBugTracker.setCloudSyncEnabled(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NothingPillTag(text = "Копировать всё", accent = true) {
                        clipboard.setText(AnnotatedString(CrashBugTracker.formatAllReportsForCopy()))
                        NothingHaptics.confirm()
                        toastMsg = "Отчёты скопированы в буфер"
                    }
                    NothingPillTag(text = "Тест", accent = false) {
                        CrashBugTracker.sendTestReport()
                        NothingHaptics.tick()
                        toastMsg = "Тестовый отчёт записан"
                    }
                    if (reports.isNotEmpty()) {
                        NothingPillTag(text = "Очистить", accent = false) {
                            CrashBugTracker.clearAll()
                            toastMsg = "Журнал очищен"
                        }
                    }
                }

                if (!toastMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(toastMsg ?: "", color = Color(0xFF30D158), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (reports.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(160.dp)
                    ) {
                        Text(
                            text = "Ошибок пока не зафиксировано — всё работает чисто",
                            color = NothingColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                    ) {
                        items(reports, key = { it.id }) { item ->
                            val isOpen = expandedId == item.id
                            val badgeColor = when (item.level) {
                                "CRASH" -> Color(0xFFFF3B30)
                                "ERROR" -> Color(0xFFFF9F0A)
                                "TEST" -> Color(0xFF30D158)
                                else -> Color(0xFF64D2FF)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(0.75.dp, if (isOpen) badgeColor.copy(alpha = 0.7f) else NothingColors.Border, RoundedCornerShape(14.dp))
                                    .clickable { expandedId = if (isOpen) null else item.id }
                                    .padding(11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(badgeColor.copy(alpha = 0.22f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(item.level, color = badgeColor, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                        }
                                        Text(item.tag, color = NothingColors.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        if (item.synced) {
                                            Icon(Icons.Rounded.CloudDone, contentDescription = "Отправлено", tint = Color(0xFF30D158), modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(timeFmt.format(Date(item.timestampMs)), color = NothingColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Копировать",
                                            tint = NothingColors.TextSecondary,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable {
                                                    clipboard.setText(AnnotatedString(CrashBugTracker.formatReportForCopy(item)))
                                                    NothingHaptics.confirm()
                                                    toastMsg = "Отчёт скопирован"
                                                }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.message,
                                    color = NothingColors.White,
                                    fontSize = 12.sp,
                                    maxLines = if (isOpen) 8 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                AnimatedVisibility(visible = isOpen, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                    Column(modifier = Modifier.padding(top = 8.dp)) {
                                        if (item.breadcrumbs.isNotEmpty()) {
                                            Text("Последние действия:", color = NothingColors.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = item.breadcrumbs.takeLast(8).joinToString("\n"),
                                                color = NothingColors.TextMuted,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.5.sp,
                                                lineHeight = 13.sp
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        if (item.stackTrace.isNotBlank()) {
                                            Text(
                                                text = item.stackTrace.take(1200),
                                                color = NothingColors.TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.sp,
                                                lineHeight = 12.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
