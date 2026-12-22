package com.nothingtube.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.DeArrowManager
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.ui.theme.NothingColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NothingWatchedVideoCard(
    title: String,
    channel: String,
    meta: String,
    duration: String,
    thumbnailUrl: String?,
    avatarUrl: String?,
    isLive: Boolean,
    watchProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    videoUrl: String? = null
) {
    val context = LocalContext.current
    val compactCards by AppSettings.compactFeedCards.collectAsState()
    val antiClickbaitEnabled by AppSettings.antiClickbaitEnabled.collectAsState()
    val turboScroll by com.nothingtube.app.data.DevModeManager.turboScrollEnabled.collectAsState()
    val watchLater by UserLibraryManager.watchLater.collectAsState()
    val isLight = NothingColors.isLightTheme

    var displayTitle = title
    var effectiveThumbUrl = thumbnailUrl
    var thumbFallback by remember(thumbnailUrl, antiClickbaitEnabled) { mutableStateOf(false) }

    if (antiClickbaitEnabled) {
        val antiClickbaitTitles by AppSettings.antiClickbaitTitles.collectAsState()
        val antiClickbaitThumbs by AppSettings.antiClickbaitThumbs.collectAsState()
        val antiClickbaitApi by AppSettings.antiClickbaitDeArrowApi.collectAsState()
        val resolvedVideoId = remember(videoUrl, thumbnailUrl) {
            DeArrowManager.extractVideoId(videoUrl, thumbnailUrl)
        }
        var deArrow by remember(resolvedVideoId, antiClickbaitApi) {
            mutableStateOf(
                if (antiClickbaitApi && resolvedVideoId != null) DeArrowManager.getCached(resolvedVideoId) else null
            )
        }
        LaunchedEffect(resolvedVideoId, antiClickbaitApi) {
            if (antiClickbaitApi && resolvedVideoId != null && deArrow == null) {
                deArrow = DeArrowManager.fetchBranding(resolvedVideoId)
            }
        }
        displayTitle = remember(title, antiClickbaitTitles, deArrow) {
            if (!antiClickbaitTitles) title
            else deArrow?.title?.takeIf { it.isNotBlank() } ?: DeArrowManager.cleanTitleLocal(title)
        }
        val targetThumb = remember(thumbnailUrl, isLive, resolvedVideoId, antiClickbaitThumbs, deArrow) {
            if (!antiClickbaitThumbs || isLive || resolvedVideoId == null) thumbnailUrl
            else deArrow?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: DeArrowManager.neutralFrameThumbnail(resolvedVideoId)
        }
        effectiveThumbUrl = if (thumbFallback) thumbnailUrl else targetThumb
    }

    val hasProgress = watchProgress > 0.005f
    val clampedProgress = if (hasProgress) watchProgress.coerceIn(0.03f, 1f) else 0f
    val thumbRequest = remember(effectiveThumbUrl, compactCards, turboScroll) {
        if (effectiveThumbUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(effectiveThumbUrl)
            .size(if (compactCards) 360 else 720, if (compactCards) 202 else 405)
            .precision(coil.size.Precision.INEXACT)
            .crossfade(if (turboScroll) 0 else 70)
            .allowHardware(true)
            .build()
    }
    val cornerRadius = if (compactCards) 18.dp else 24.dp
    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val innerThumbShape = remember { RoundedCornerShape(18.dp) }
    val cardFill = if (isLight) NothingColors.Surface else Color(0xEB101016)
    val cardBorderBrush = remember(isLight) {
        Brush.verticalGradient(
            if (isLight) listOf(Color(0xFFD6D6E2), Color(0xFFE8E8F0))
            else listOf(Color(0x32FFFFFF), Color(0x0EFFFFFF))
        )
    }
    val resolvedQuickUrl = remember(videoUrl, thumbnailUrl) {
        videoUrl?.takeIf { it.isNotBlank() && !it.startsWith("file://") }
            ?: DeArrowManager.extractVideoId(videoUrl, thumbnailUrl)?.let { "https://www.youtube.com/watch?v=$it" }
    }
    val isSavedLater = remember(watchLater, resolvedQuickUrl) {
        resolvedQuickUrl != null && UserLibraryManager.isInWatchLater(resolvedQuickUrl)
    }
    var showQuickMenu by remember(resolvedQuickUrl) { mutableStateOf(false) }

    Surface(
        shape = cardShape,
        color = cardFill,
        border = BorderStroke(1.dp, cardBorderBrush),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .combinedClickable(
                onClick = {
                    NothingHaptics.tap()
                    onClick()
                },
                onLongClick = {
                    if (resolvedQuickUrl != null) {
                        NothingHaptics.confirm()
                        showQuickMenu = true
                    }
                }
            )
    ) {
        if (compactCards) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(146.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NothingColors.SurfaceElevated)
                        .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                ) {
                    if (thumbRequest != null) {
                        AsyncImage(
                            model = thumbRequest,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            onError = {
                                if (!thumbFallback && effectiveThumbUrl != thumbnailUrl) {
                                    thumbFallback = true
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x88000000))))
                    )
                    if (isSavedLater) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC0A0A0F))
                                .border(1.dp, NothingColors.Red.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (duration.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 5.dp, bottom = if (hasProgress) 7.dp else 5.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isLive) NothingColors.Red else Color(0xCC0A0A0E))
                                .border(1.dp, if (isLive) NothingColors.Red else Color(0x33FFFFFF), RoundedCornerShape(7.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = duration,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                    if (hasProgress) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color(0x55FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(clampedProgress)
                                    .clip(CircleShape)
                                    .background(NothingColors.Red)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        color = NothingColors.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        YouTubeAvatar(
                            name = channel,
                            avatarUrl = avatarUrl,
                            size = 18.dp,
                            fontSize = 8.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = channel,
                            color = NothingColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (meta.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = meta,
                            color = NothingColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (resolvedQuickUrl != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable {
                                NothingHaptics.tick()
                                showQuickMenu = true
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Меню",
                            tint = NothingColors.TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        } else {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                        .aspectRatio(16f / 9f)
                        .clip(innerThumbShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(0.8.dp, if (isLight) Color(0x18000000) else Color(0x22FFFFFF), innerThumbShape)
                ) {
                    if (thumbRequest != null) {
                        AsyncImage(
                            model = thumbRequest,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            onError = {
                                if (!thumbFallback && effectiveThumbUrl != thumbnailUrl) {
                                    thumbFallback = true
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x9C000000))))
                    )
                    if (isSavedLater) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC0A0A10))
                                .border(1.dp, NothingColors.Red.copy(alpha = 0.72f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(11.dp))
                            Text("ПОЗЖЕ", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                        }
                    }
                    if (duration.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = if (hasProgress) 12.dp else 10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isLive) NothingColors.Red else Color(0xD40A0A0F))
                                .border(
                                    1.dp,
                                    if (isLive) NothingColors.Red else Color(0x3DFFFFFF),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            if (isLive) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                            Text(
                                text = duration,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                    if (hasProgress) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .background(Color(0x55FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(clampedProgress)
                                    .clip(CircleShape)
                                    .background(NothingColors.Red)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 6.dp, top = 11.dp, bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.dp, if (isLight) Color(0x22000000) else Color(0x33FFFFFF), CircleShape)
                    ) {
                        YouTubeAvatar(
                            name = channel,
                            avatarUrl = avatarUrl,
                            size = 36.dp,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            color = NothingColors.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = channel,
                                color = NothingColors.TextSecondary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (meta.isNotBlank()) {
                                Text(
                                    text = "  •  $meta",
                                    color = NothingColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (resolvedQuickUrl != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable {
                                    NothingHaptics.tick()
                                    showQuickMenu = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Быстрое меню",
                                tint = NothingColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    if (showQuickMenu && resolvedQuickUrl != null) {
        VideoCardQuickActionDialog(
            video = com.nothingtube.app.data.VideoCardItem(
                id = resolvedQuickUrl,
                url = resolvedQuickUrl,
                title = title,
                channel = channel,
                avatarUrl = avatarUrl,
                thumbnailUrl = thumbnailUrl,
                durationText = duration,
                metaText = meta,
                isLive = isLive
            ),
            onOpenVideo = onClick,
            onDismiss = { showQuickMenu = false }
        )
    }
}
