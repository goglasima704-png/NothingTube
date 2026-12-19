package com.nothingtube.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.theme.NothingColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsBackupDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var includeLibrary by remember { mutableStateOf(true) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val json = AppSettings.exportToJson(includeLibrary = includeLibrary)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Не удалось открыть файл для записи")
            isError = false
            statusText = "Конфиг успешно сохранён в JSON-файл"
            NothingHaptics.confirm()
        } catch (t: Throwable) {
            isError = true
            statusText = "Ошибка экспорта: ${t.message ?: t.javaClass.simpleName}"
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: throw IllegalStateException("Не удалось прочитать файл")
            val res = AppSettings.importFromJson(raw, includeLibrary = includeLibrary)
            res.onSuccess { count ->
                isError = false
                statusText = "Восстановлено записей: $count"
                NothingHaptics.confirm()
            }.onFailure { err ->
                isError = true
                statusText = "Ошибка импорта: ${err.message ?: "неверный файл"}"
            }
        } catch (t: Throwable) {
            isError = true
            statusText = "Ошибка чтения: ${t.message ?: t.javaClass.simpleName}"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .staggeredEntrance(true, 0, 28f, 360)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "БЭКАП НАСТРОЕК (JSON)",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Настройки, UI, DPI, SponsorBlock, а также «Смотреть позже», «Лайки» и «Подписки»",
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp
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
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Включать библиотеку",
                            color = NothingColors.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Смотреть позже, Понравившиеся и Подписки",
                            color = NothingColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = includeLibrary,
                        onCheckedChange = {
                            NothingHaptics.tick()
                            includeLibrary = it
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

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackupActionCard(
                        icon = Icons.Rounded.Upload,
                        title = "Сохранить в JSON-файл",
                        subtitle = "Экспорт полного конфига в память телефона",
                        accent = true,
                        onClick = {
                            NothingHaptics.tap()
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("nothingtube_backup_$stamp.json")
                        }
                    )
                    BackupActionCard(
                        icon = Icons.Rounded.Download,
                        title = "Восстановить из JSON-файла",
                        subtitle = "Применит все сохранённые настройки мгновенно",
                        accent = false,
                        onClick = {
                            NothingHaptics.tap()
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BackupMiniAction(
                            icon = Icons.Rounded.ContentCopy,
                            label = "КОПИРОВАТЬ JSON",
                            onClick = {
                                clipboard.setText(AnnotatedString(AppSettings.exportToJson(includeLibrary = includeLibrary)))
                                isError = false
                                statusText = "JSON скопирован в буфер обмена"
                                NothingHaptics.confirm()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        BackupMiniAction(
                            icon = Icons.Rounded.ContentPaste,
                            label = "ВСТАВИТЬ JSON",
                            onClick = {
                                val raw = clipboard.getText()?.text.orEmpty()
                                if (raw.isBlank()) {
                                    isError = true
                                    statusText = "Буфер обмена пуст"
                                } else {
                                    AppSettings.importFromJson(raw, includeLibrary = includeLibrary)
                                        .onSuccess { count ->
                                            isError = false
                                            statusText = "Восстановлено из буфера: $count"
                                            NothingHaptics.confirm()
                                        }
                                        .onFailure { err ->
                                            isError = true
                                            statusText = "Ошибка: ${err.message ?: "неверный JSON"}"
                                        }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (statusText != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isError) NothingColors.Red.copy(alpha = 0.14f) else Color(0xFF30D158).copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                if (isError) NothingColors.Red else Color(0xFF30D158),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = statusText ?: "",
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = "ГОТОВО",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(if (accent) NothingColors.Red.copy(alpha = 0.14f) else NothingColors.SurfaceElevated)
            .border(
                1.dp,
                if (accent) NothingColors.Red.copy(alpha = 0.65f) else NothingColors.Border,
                RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (accent) NothingColors.Red else NothingColors.Surface)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = NothingColors.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = subtitle,
                color = NothingColors.TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun BackupMiniAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NothingColors.Red,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = NothingColors.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp
        )
    }
}
