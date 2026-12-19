package com.nothingtube.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.nothingtube.app.ui.theme.NothingColors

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
    val antiClickbaitTitles by AppSettings.antiClickbaitTitles.collectAsState()
    val antiClickbaitThumbs by AppSettings.antiClickbaitThumbs.collectAsState()
    val antiClickbaitApi by AppSettings.antiClickbaitDeArrowApi.collectAsState()

    val resolvedVideoId = remember(videoUrl, thumbnailUrl) {
        DeArrowManager.extractVideoId(videoUrl, thumbnailUrl)
    }
    var deArrow by remember(resolvedVideoId, antiClickbaitEnabled, antiClickbaitApi) {
        mutableStateOf(
            if (antiClickbaitEnabled && antiClickbaitApi && resolvedVideoId != null) {
                DeArrowManager.getCached(resolvedVideoId)
            } else {
                null
            }
        )
    }
    LaunchedEffect(resolvedVideoId, antiClickbaitEnabled, antiClickbaitApi) {
        if (antiClickbaitEnabled && antiClickbaitApi && resolvedVideoId != null && deArrow == null) {
            deArrow = DeArrowManager.fetchBranding(resolvedVideoId)
        }
    }

    val displayTitle = remember(title, antiClickbaitEnabled, antiClickbaitTitles, deArrow) {
        if (!antiClickbaitEnabled || !antiClickbaitTitles) {
            title
        } else {
            deArrow?.title?.takeIf { it.isNotBlank() } ?: DeArrowManager.cleanTitleLocal(title)
        }
    }
    val targetThumbUrl = remember(thumbnailUrl, isLive, resolvedVideoId, antiClickbaitEnabled, antiClickbaitThumbs, deArrow) {
        if (!antiClickbaitEnabled || !antiClickbaitThumbs || isLive || resolvedVideoId == null) {
            thumbnailUrl
        } else {
            deArrow?.thumbnailUrl?.takeIf { it.isNotBlank() }
                ?: DeArrowManager.neutralFrameThumbnail(resolvedVideoId)
        }
    }
    var thumbFallback by remember(targetThumbUrl) { mutableStateOf(false) }
    val effectiveThumbUrl = if (thumbFallback) thumbnailUrl else targetThumbUrl

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cardScale"
    )
    val hasProgress = watchProgress > 0.005f
    val animatedProgress by animateFloatAsState(
        targetValue = if (hasProgress) watchProgress.coerceIn(0.03f, 1f) else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "watchProgress"
    )
    val thumbRequest = remember(effectiveThumbUrl) {
        if (effectiveThumbUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(effectiveThumbUrl)
            .crossfade(120)
            .allowHardware(true)
            .build()
    }
    val cornerRadius = if (compactCards) 16.dp else 22.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = NothingColors.Surface,
        border = BorderStroke(1.dp, if (isPressed) NothingColors.Red.copy(alpha = 0.55f) else NothingColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    NothingHaptics.tap()
                    onClick()
                }
            )
    ) {
        if (compactCards) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(142.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(NothingColors.SurfaceElevated)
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
                    if (duration.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 5.dp, bottom = if (hasProgress) 7.dp else 5.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isLive) NothingColors.Red else Color(0xD90A0A0D))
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
                                .background(Color(0x66FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress)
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
            }
        } else {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(NothingColors.SurfaceElevated)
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
                    if (duration.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = if (hasProgress) 12.dp else 10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isLive) NothingColors.Red else Color(0xD90A0A0D))
                                .border(
                                    1.dp,
                                    if (isLive) NothingColors.Red else Color(0x44FFFFFF),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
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
                                .height(4.dp)
                                .background(Color(0x66FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress)
                                    .background(NothingColors.Red)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    YouTubeAvatar(
                        name = channel,
                        avatarUrl = avatarUrl,
                        size = 34.dp,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            color = NothingColors.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (meta.isNotBlank()) "$channel  •  $meta" else channel,
                            color = NothingColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
