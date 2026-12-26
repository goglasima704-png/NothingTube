package com.nothingtube.app.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.data.AppSessionCache
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.CancellationException

@Composable
fun MoreVideosDrawerOverlay(
    currentVideoUrl: String,
    channelName: String,
    channelUrl: String?,
    relatedItems: List<VideoCardItem>,
    fallbackVideos: List<VideoCardItem>,
    isFullscreen: Boolean,
    onSelectVideo: (VideoCardItem) -> Unit,
    onDismiss: () -> Unit
) {
    val watchHistory by WatchHistoryManager.history.collectAsState()
    val progressMap = remember(watchHistory) { WatchHistoryManager.buildProgressMap(watchHistory) }
    val currentKey = remember(currentVideoUrl) { WatchHistoryManager.canonicalKey(currentVideoUrl) }

    var selectedTab by remember(currentVideoUrl) { mutableStateOf("all") }
    var authorVideos by remember(currentVideoUrl) { mutableStateOf<List<VideoCardItem>>(emptyList()) }
    var authorLoading by remember(currentVideoUrl) { mutableStateOf(false) }
    var authorFetched by remember(currentVideoUrl) { mutableStateOf(false) }

    var dragOffsetPx by remember { mutableStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "moreVideosDragY"
    )
    val dismissThresholdPx = with(LocalDensity.current) { 86.dp.toPx() }

    val cleanChannel = remember(channelName) {
        channelName.trim().takeIf { it.isNotBlank() && !it.equals("YouTube", ignoreCase = true) }
    }

    val localAuthorMatches = remember(relatedItems, fallbackVideos, cleanChannel, currentKey) {
        if (cleanChannel == null) emptyList()
        else {
            val seen = HashSet<String>().apply { add(currentKey) }
            (relatedItems + fallbackVideos).filter {
                !it.isShort &&
                    it.channel.equals(cleanChannel, ignoreCase = true) &&
                    seen.add(WatchHistoryManager.canonicalKey(it.url))
            }
        }
    }

    LaunchedEffect(selectedTab, currentVideoUrl, cleanChannel, channelUrl) {
        if (selectedTab != "author" || authorFetched || cleanChannel == null) return@LaunchedEffect
        if (localAuthorMatches.size >= 8) {
            authorFetched = true
            return@LaunchedEffect
        }
        authorLoading = true
        try {
            val ch = YouTubeRepository.loadChannel(channelUrl, cleanChannel, currentVideoUrl)
            val seen = HashSet<String>().apply { add(currentKey) }
            val merged = (localAuthorMatches + ch.homeVideos).filter {
                !it.isShort && seen.add(WatchHistoryManager.canonicalKey(it.url))
            }
            authorVideos = merged
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
        } finally {
            authorFetched = true
            authorLoading = false
        }
    }

    val allTabItems = remember(relatedItems, fallbackVideos, currentKey) {
        val seen = HashSet<String>().apply { add(currentKey) }
        (relatedItems + fallbackVideos).filter { !it.isShort && seen.add(WatchHistoryManager.canonicalKey(it.url)) }
    }

    val authorTabItems = remember(authorVideos, localAuthorMatches) {
        if (authorVideos.isNotEmpty()) authorVideos else localAuthorMatches
    }

    val similarTabItems = remember(relatedItems, fallbackVideos, cleanChannel, currentKey) {
        val seen = HashSet<String>().apply { add(currentKey) }
        val others = relatedItems.filter {
            !it.isShort &&
                (cleanChannel == null || !it.channel.equals(cleanChannel, ignoreCase = true)) &&
                seen.add(WatchHistoryManager.canonicalKey(it.url))
        }
        if (others.isNotEmpty()) others else allTabItems
    }

    val forYouTabItems = remember(fallbackVideos, relatedItems, currentKey) {
        val seen = HashSet<String>().apply { add(currentKey) }
        val pool = AppSessionCache.feedItems + fallbackVideos + relatedItems
        pool.filter { !it.isShort && seen.add(WatchHistoryManager.canonicalKey(it.url)) }
    }

    val activeItems = when (selectedTab) {
        "author" -> authorTabItems
        "similar" -> similarTabItems
        "foryou" -> forYouTabItems
        else -> allTabItems
    }

    val tabs = remember(cleanChannel) {
        buildList {
            add("all" to "Все видео")
            if (cleanChannel != null) { add("author" to "Автор: ${cleanChannel.take(20)}") }
            add("similar" to "Похожий контент")
            add("foryou" to "Для вас")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0x55000000),
                    0.35f to Color(0xBD0A0B0F),
                    1f to Color(0xF208090D)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = animatedDragY }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffsetPx > dismissThresholdPx) {
                                NothingHaptics.tick()
                                onDismiss()
                            }
                            dragOffsetPx = 0f
                        },
                        onDragCancel = { dragOffsetPx = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            val next = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                            if (next > 0f || dragOffsetPx > 0f) {
                                change.consume()
                                dragOffsetPx = next
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier.navigationBarsPadding())
                .padding(top = 8.dp, bottom = if (isFullscreen) 12.dp else 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0x55FFFFFF))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Ещё видео",
                    color = Color(0xFFF3F4F7),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x28FFFFFF))
                        .clickable {
                            NothingHaptics.tick()
                            onDismiss()
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(tabs, key = { it.first }) { (id, label) ->
                    val selected = id == selectedTab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Color(0xFFF3F4F7) else Color(0x36FFFFFF))
                            .clickable {
                                if (selectedTab != id) {
                                    NothingHaptics.tick()
                                    selectedTab = id
                                }
                            }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color(0xFF0F0F0F) else Color(0xFFF3F4F7),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val cardWidth = if (isFullscreen) 232.dp else 216.dp
            val rowMinHeight = if (isFullscreen) 186.dp else 176.dp
            if (selectedTab == "author" && authorLoading && activeItems.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowMinHeight)
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else if (activeItems.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowMinHeight)
                ) {
                    Text(
                        text = "В этой вкладке пока нет рекомендаций",
                        color = Color(0xFFA8ACB8),
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(activeItems.take(24), key = { "mv_${selectedTab}_${it.id}" }) { item ->
                        val prog = progressMap[WatchHistoryManager.canonicalKey(item.url)] ?: 0f
                        MoreVideoCard(
                            item = item,
                            watchProgress = prog,
                            widthDp = cardWidth,
                            onClick = {
                                NothingHaptics.tap()
                                onSelectVideo(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreVideoCard(
    item: VideoCardItem,
    watchProgress: Float,
    widthDp: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val thumbReq = remember(item.thumbnailUrl) {
        if (item.thumbnailUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(item.thumbnailUrl)
            .size(480, 270)
            .precision(coil.size.Precision.INEXACT)
            .crossfade(60)
            .allowHardware(true)
            .build()
    }
    val subtitle = remember(item.channel, item.metaText) {
        if (item.metaText.isNotBlank()) "${item.channel} · ${item.metaText}" else item.channel
    }

    Column(
        modifier = Modifier
            .width(widthDp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1D25))
        ) {
            if (thumbReq != null) {
                AsyncImage(
                    model = thumbReq,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (item.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = if (watchProgress > 0.01f) 8.dp else 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (item.isLive) NothingColors.Red else Color(0xCC0A0B0F))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.durationText,
                        color = Color(0xFFF6F7F9),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            if (watchProgress > 0.01f) {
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
                            .fillMaxWidth(watchProgress.coerceIn(0.03f, 1f))
                            .background(NothingColors.Red)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            YouTubeAvatar(
                name = item.channel,
                avatarUrl = item.avatarUrl,
                size = 28.dp,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color(0xFFF3F4F7),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 16.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color(0xFFB0B4C0),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}
