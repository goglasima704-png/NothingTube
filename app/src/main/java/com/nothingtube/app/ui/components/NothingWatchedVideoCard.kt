package com.nothingtube.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.ui.theme.NothingColors

private val FullCardShape = RoundedCornerShape(22.dp)
private val CompactCardShape = RoundedCornerShape(18.dp)
private val InnerThumbShape = RoundedCornerShape(16.dp)
private val CompactThumbShape = RoundedCornerShape(12.dp)
private val DurationBadgeShape = RoundedCornerShape(8.dp)
private val CompactBadgeShape = RoundedCornerShape(7.dp)
private val VignetteBrush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x8E000000)))
private val DarkCardBorder = BorderStroke(0.75.dp, Brush.verticalGradient(listOf(Color(0x28FFFFFF), Color(0x0AFFFFFF))))
private val LightCardBorder = BorderStroke(0.75.dp, Brush.verticalGradient(listOf(Color(0xFFDADAE5), Color(0xFFEAEAF2))))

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
    videoUrl: String? = null,
    isPreviewActive: Boolean = false
) {
    val context = LocalContext.current
    val compactCards by AppSettings.compactFeedCards.collectAsState()
    val uiPreset by com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState()
    val customFeedStyle by com.nothingtube.app.data.UiStyleManager.customFeedStyle.collectAsState()
    val isCustomPreset = uiPreset == "custom"
    val customCardRadius by com.nothingtube.app.data.UiStyleManager.customCardRadius.collectAsState()
    val customThumbRadius by com.nothingtube.app.data.UiStyleManager.customThumbRadius.collectAsState()
    val customCardAlpha by com.nothingtube.app.data.UiStyleManager.customCardAlpha.collectAsState()
    val customFontScale by com.nothingtube.app.data.UiStyleManager.customFontScale.collectAsState()
    val customAvatarSize by com.nothingtube.app.data.UiStyleManager.customAvatarSize.collectAsState()
    val customShowAvatar by com.nothingtube.app.data.UiStyleManager.customShowAvatar.collectAsState()
    val customShowDuration by com.nothingtube.app.data.UiStyleManager.customShowDuration.collectAsState()
    val customShowMeta by com.nothingtube.app.data.UiStyleManager.customShowMeta.collectAsState()
    val customShowProgress by com.nothingtube.app.data.UiStyleManager.customShowProgress.collectAsState()
    val customShowMenu by com.nothingtube.app.data.UiStyleManager.customShowMenuBtn.collectAsState()
    val effFontScale = if (isCustomPreset) customFontScale else 1f
    val effShowAvatar = if (isCustomPreset) customShowAvatar else true
    val effShowDuration = if (isCustomPreset) customShowDuration else true
    val effShowMeta = if (isCustomPreset) customShowMeta else true
    val effShowProgress = if (isCustomPreset) customShowProgress else true
    val effShowMenu = if (isCustomPreset) customShowMenu else true
    val effAvatarDp = if (isCustomPreset) customAvatarSize.dp else 36.dp
    val isYtEdgeCard = !compactCards && com.nothingtube.app.data.UiStyleManager.effectiveFeedStyle(uiPreset, customFeedStyle) == "youtube"
    val cardProgressAccent = if (isYtEdgeCard) Color(0xFFFF0033) else NothingColors.Red
    val antiClickbaitEnabled by AppSettings.antiClickbaitEnabled.collectAsState()
    val turboScroll by com.nothingtube.app.data.DevModeManager.turboScrollEnabled.collectAsState()
    val liteMode by AppSettings.liteModeEnabled.collectAsState()
    val fastMode = turboScroll || liteMode
    val watchLaterKeys by UserLibraryManager.watchLaterKeys.collectAsState()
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
    val thumbRequest = remember(effectiveThumbUrl, compactCards, fastMode, liteMode) {
        if (effectiveThumbUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(effectiveThumbUrl)
            .size(if (compactCards) 320 else if (liteMode) 480 else 720, if (compactCards) 180 else if (liteMode) 270 else 405)
            .precision(coil.size.Precision.INEXACT)
            .crossfade(if (fastMode) 0 else 60)
            .allowHardware(true)
            .build()
    }
    val cardShape = when {
        isCustomPreset && !isYtEdgeCard -> RoundedCornerShape(customCardRadius.dp)
        compactCards -> CompactCardShape
        isYtEdgeCard -> RoundedCornerShape(0.dp)
        else -> FullCardShape
    }
    val effInnerThumbShape = if (isCustomPreset) RoundedCornerShape(customThumbRadius.dp) else InnerThumbShape
    val cardFill = when {
        isYtEdgeCard -> Color.Transparent
        isCustomPreset -> (if (isLight) NothingColors.Surface else Color(0xFF101015)).copy(alpha = customCardAlpha)
        isLight -> NothingColors.Surface
        else -> Color(0xE8101015)
    }
    val cardBorder = when {
        isYtEdgeCard -> null
        isLight -> LightCardBorder
        else -> DarkCardBorder
    }
    val resolvedQuickUrl = remember(videoUrl, thumbnailUrl) {
        videoUrl?.takeIf { it.isNotBlank() && !it.startsWith("file://") }
            ?: DeArrowManager.extractVideoId(videoUrl, thumbnailUrl)?.let { "https://www.youtube.com/watch?v=$it" }
    }
    val resolvedKey = remember(resolvedQuickUrl) {
        resolvedQuickUrl?.let { WatchHistoryManager.canonicalKey(it) }
    }
    val isSavedLater = resolvedKey != null && resolvedKey in watchLaterKeys
    var showQuickMenu by remember(resolvedQuickUrl) { mutableStateOf(false) }
    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()
    val thumbZoom by animateFloatAsState(
        targetValue = if (isPressed && !fastMode) 1.028f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "thumbZoom"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && !fastMode) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 500f),
        label = "cardScale"
    )
    val subtitleLine = remember(channel, meta) {
        if (meta.isNotBlank()) "$channel  •  $meta" else channel
    }

    Surface(
        shape = cardShape,
        color = cardFill,
        border = cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (!fastMode) {
                    scaleX = cardScale
                    scaleY = cardScale
                }
            }
            .clip(cardShape)
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = LocalIndication.current,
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
                        .clip(CompactThumbShape)
                        .background(NothingColors.SurfaceElevated)
                        .border(0.75.dp, Color(0x1EFFFFFF), CompactThumbShape)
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
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                if (!fastMode) {
                                    scaleX = thumbZoom
                                    scaleY = thumbZoom
                                }
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(VignetteBrush)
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
                                .border(0.8.dp, NothingColors.Red.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (duration.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 5.dp, bottom = if (hasProgress) 7.dp else 5.dp)
                                .clip(CompactBadgeShape)
                                .background(if (isLive) NothingColors.Red else Color(0xC808080C))
                                .border(0.75.dp, if (isLive) NothingColors.Red else Color(0x2EFFFFFF), CompactBadgeShape)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = duration,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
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
                                .background(Color(0x4DFFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(clampedProgress)
                                    .clip(if (isYtEdgeCard) RoundedCornerShape(0.dp) else CircleShape)
                                    .background(cardProgressAccent)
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
                        fontSize = 13.5.sp,
                        lineHeight = 17.5.sp,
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
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (meta.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = meta,
                            color = NothingColors.TextMuted,
                            fontSize = 10.5.sp,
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
                        .then(if (isYtEdgeCard) Modifier else Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp))
                        .aspectRatio(16f / 9f)
                        .then(if (isYtEdgeCard) Modifier else Modifier.clip(effInnerThumbShape))
                        .background(NothingColors.SurfaceElevated)
                        .then(if (isYtEdgeCard) Modifier else Modifier.border(0.75.dp, if (isLight) Color(0x16000000) else Color(0x20FFFFFF), effInnerThumbShape))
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
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                if (!fastMode) {
                                    scaleX = thumbZoom
                                    scaleY = thumbZoom
                                }
                            }
                        )
                    }
                    if (isPreviewActive && !isLive && !fastMode && !resolvedQuickUrl.isNullOrBlank()) {
                        FeedLivePreviewOverlay(
                            videoUrl = resolvedQuickUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (!isYtEdgeCard) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(VignetteBrush)
                        )
                    }
                    if (isSavedLater) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(9.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xC408080D))
                                .border(0.8.dp, NothingColors.Red.copy(alpha = 0.72f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = NothingColors.Red, modifier = Modifier.size(14.dp))
                        }
                    }
                    if (effShowDuration && duration.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 9.dp, bottom = if (hasProgress) 11.dp else 9.dp)
                                .clip(if (isYtEdgeCard) RoundedCornerShape(4.dp) else DurationBadgeShape)
                                .background(if (isLive) cardProgressAccent else Color(0xCC0A0A0A))
                                .border(
                                    0.75.dp,
                                    if (isLive) cardProgressAccent else if (isYtEdgeCard) Color.Transparent else Color(0x30FFFFFF),
                                    if (isYtEdgeCard) RoundedCornerShape(4.dp) else DurationBadgeShape
                                )
                                .padding(horizontal = if (isYtEdgeCard) 6.dp else 7.dp, vertical = if (isYtEdgeCard) 2.dp else 3.dp)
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
                                fontFamily = if (isYtEdgeCard) FontFamily.Default else FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isYtEdgeCard) 11.5.sp else 10.sp,
                                letterSpacing = if (isYtEdgeCard) 0.sp else 0.4.sp
                            )
                        }
                    }
                    if (effShowProgress && hasProgress) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color(0x4DFFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(clampedProgress)
                                    .clip(if (isYtEdgeCard) RoundedCornerShape(0.dp) else CircleShape)
                                    .background(cardProgressAccent)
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
                    if (effShowAvatar) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(if (isYtEdgeCard) Modifier else Modifier.border(0.8.dp, if (isLight) Color(0x1E000000) else Color(0x2EFFFFFF), CircleShape))
                        ) {
                            YouTubeAvatar(
                                name = channel,
                                avatarUrl = avatarUrl,
                                size = effAvatarDp,
                                fontSize = (14f * effFontScale).sp
                            )
                        }
                        Spacer(modifier = Modifier.width(11.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            color = NothingColors.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (14.5f * effFontScale).sp,
                            lineHeight = (19.5f * effFontScale).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (effShowMeta) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitleLine,
                                color = NothingColors.TextSecondary,
                                fontSize = (12f * effFontScale).sp,
                                lineHeight = (16f * effFontScale).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (effShowMenu && resolvedQuickUrl != null) {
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
                                contentDescription = "Меню",
                                tint = NothingColors.TextMuted,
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
