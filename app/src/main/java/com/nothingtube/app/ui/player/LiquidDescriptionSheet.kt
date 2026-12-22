package com.nothingtube.app.ui.player

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.components.bounceClickable
import com.nothingtube.app.ui.theme.NothingColors

@Composable
internal fun LiquidVideoDescriptionSheet(
    title: String,
    channelName: String,
    avatarUrl: String?,
    description: String,
    likesText: String,
    viewsText: String,
    dateText: String,
    onOpenChannel: () -> Unit,
    onSeekTimestamp: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val videoHeightDp = (config.screenWidthDp * 9f / 16f).dp
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val isLight = NothingColors.isLightTheme
    val accent = NothingColors.Red

    var rawDragPx by remember { mutableFloatStateOf(0f) }
    var isDraggingHandle by remember { mutableStateOf(false) }
    val animatedOffsetPx by animateFloatAsState(
        targetValue = rawDragPx,
        animationSpec = if (isDraggingHandle) tween(0) else spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "descSheetDragY"
    )
    val handleColor by animateColorAsState(
        targetValue = if (isDraggingHandle) accent else if (isLight) Color(0xFFBEBECA) else Color(0x55FFFFFF),
        animationSpec = tween(150),
        label = "descHandleColor"
    )

    val annotatedDesc = remember(description, accent) {
        val regex = Regex("((?:https?://|www\\.)[^\\s<>()]+)|(?<!\\d)(\\d{1,2}:\\d{2}(?::\\d{2})?)(?!\\d)")
        buildAnnotatedString {
            var lastIdx = 0
            for (match in regex.findAll(description)) {
                val start = match.range.first
                val end = match.range.last + 1
                if (start > lastIdx) append(description.substring(lastIdx, start))
                val rawUrl = match.groups[1]?.value
                val rawTime = match.groups[2]?.value
                if (rawUrl != null) {
                    var cleanUrl: String = rawUrl
                    var trailing = ""
                    while (cleanUrl.isNotEmpty() && cleanUrl.last() in listOf('.', ',', ')', ']', '!', '?', ';')) {
                        trailing = cleanUrl.last() + trailing
                        cleanUrl = cleanUrl.dropLast(1)
                    }
                    val target = if (cleanUrl.startsWith("www.", ignoreCase = true)) "https://$cleanUrl" else cleanUrl
                    val linkStart = length
                    append(cleanUrl)
                    addStyle(
                        style = SpanStyle(color = Color(0xFF58A6FF), textDecoration = TextDecoration.Underline),
                        start = linkStart,
                        end = length
                    )
                    addStringAnnotation(tag = "URL", annotation = target, start = linkStart, end = length)
                    if (trailing.isNotEmpty()) append(trailing)
                } else if (rawTime != null) {
                    val sec = parseDescTimestampSec(rawTime)
                    val timeStart = length
                    append(rawTime)
                    if (sec != null) {
                        addStyle(
                            style = SpanStyle(
                                color = accent,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            start = timeStart,
                            end = length
                        )
                        addStringAnnotation(tag = "TIME", annotation = sec.toString(), start = timeStart, end = length)
                    }
                }
                lastIdx = end
            }
            if (lastIdx < description.length) append(description.substring(lastIdx))
        }
    }

    val sheetFill = if (isLight) Color(0xFAFFFFFF) else Color(0xEE0D0D13)
    val sheetBorder = Brush.verticalGradient(
        listOf(
            accent.copy(alpha = 0.55f),
            if (isLight) NothingColors.Border else Color(0x18FFFFFF)
        )
    )
    val tileFill = if (isLight) Color(0xFFF1F1F7) else Color(0x18FFFFFF)
    val tileBorder = if (isLight) NothingColors.Border else Color(0x22FFFFFF)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = videoHeightDp)
            .navigationBarsPadding()
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = sheetFill,
            border = BorderStroke(1.dp, sheetBorder),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = animatedOffsetPx }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(dismissThresholdPx) {
                            detectVerticalDragGestures(
                                onDragStart = { isDraggingHandle = true },
                                onDragEnd = {
                                    isDraggingHandle = false
                                    if (rawDragPx >= dismissThresholdPx) {
                                        NothingHaptics.tick()
                                        onDismiss()
                                    } else {
                                        rawDragPx = 0f
                                    }
                                },
                                onDragCancel = {
                                    isDraggingHandle = false
                                    rawDragPx = 0f
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                rawDragPx = (rawDragPx + dragAmount).coerceAtLeast(0f)
                            }
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                NothingHaptics.tick()
                                onDismiss()
                            }
                            .padding(top = 10.dp, bottom = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.5.dp)
                                .clip(CircleShape)
                                .background(handleColor)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Описание",
                            color = NothingColors.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(tileFill)
                                .border(0.8.dp, tileBorder, CircleShape)
                                .bounceClickable(scaleDown = 0.90f, onClick = onDismiss)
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(if (isLight) NothingColors.BorderSubtle else Color(0x18FFFFFF))
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = title,
                        color = NothingColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                        lineHeight = 22.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tileFill)
                            .border(0.8.dp, tileBorder, RoundedCornerShape(16.dp))
                            .bounceClickable(scaleDown = 0.98f, onClick = onOpenChannel)
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            YouTubeAvatar(
                                name = channelName,
                                avatarUrl = avatarUrl,
                                size = 34.dp,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channelName,
                                    color = NothingColors.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Открыть канал",
                                    color = NothingColors.TextMuted,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = NothingColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LiquidDescStatTile(likesText.ifBlank { "—" }, "Лайки", tileFill, tileBorder, Modifier.weight(1f))
                        LiquidDescStatTile(viewsText.ifBlank { "—" }, "Просмотры", tileFill, tileBorder, Modifier.weight(1f))
                        LiquidDescStatTile(dateText.ifBlank { "—" }, "Дата", tileFill, tileBorder, Modifier.weight(1f))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(tileFill)
                            .border(0.8.dp, tileBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        ClickableText(
                            text = annotatedDesc,
                            style = TextStyle(
                                color = if (isLight) NothingColors.TextPrimary else Color(0xFFDCDCE6),
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            ),
                            onClick = { offset ->
                                val urlAnn = annotatedDesc.getStringAnnotations(tag = "URL", start = offset, end = offset).firstOrNull()
                                if (urlAnn != null) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlAnn.item)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                    return@ClickableText
                                }
                                val timeAnn = annotatedDesc.getStringAnnotations(tag = "TIME", start = offset, end = offset).firstOrNull()
                                if (timeAnn != null) {
                                    timeAnn.item.toFloatOrNull()?.let {
                                        NothingHaptics.tick()
                                        onSeekTimestamp(it)
                                        onDismiss()
                                    }
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun LiquidDescStatTile(
    value: String,
    label: String,
    fill: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(fill)
            .border(0.8.dp, border, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            color = NothingColors.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = NothingColors.TextMuted,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

private fun parseDescTimestampSec(raw: String): Float? {
    val parts = raw.split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> if (parts[1] < 60) (parts[0] * 60 + parts[1]).toFloat() else null
        3 -> if (parts[1] < 60 && parts[2] < 60) (parts[0] * 3600 + parts[1] * 60 + parts[2]).toFloat() else null
        else -> null
    }
}
