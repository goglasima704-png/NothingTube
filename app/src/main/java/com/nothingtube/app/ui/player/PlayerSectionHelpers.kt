package com.nothingtube.app.ui.player

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.CommentItem
import com.nothingtube.app.data.GoogleSyncApi
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.StreamDetails
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.VideoRuMeta
import com.nothingtube.app.data.VideoVotes
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.WatchPartyManager
import com.nothingtube.app.data.YouTubeInteractionsApi
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.data.parseChaptersFromDescription
import androidx.compose.animation.animateColorAsState
import com.nothingtube.app.ui.components.NothingSkeletonCard
import com.nothingtube.app.ui.components.NothingWatchedVideoCard
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.components.bounceClickable
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

private val GlassCardFill = Color(0xA8121218)
private val GlassCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xB8181822), Color(0xCC0D0D12))
)
private val GlassBorderBrush = Brush.verticalGradient(
    colors = listOf(Color(0x3BFFFFFF), Color(0x12FFFFFF))
)

internal data class PlayerAppSettings(
    val autoSkipAds: Boolean,
    val subtitleSizeSp: Int,
    val subtitleAlign: String,
    val miniPlayerEnabled: Boolean,
    val pipEnabled: Boolean,
    val aiEnhanceMode: String,
    val aiEnhanceStrength: Float,
    val wifiQualityHeight: Int,
    val mobileQualityHeight: Int,
    val sbEnabled: Boolean,
    val sbCategories: Set<String>,
    val miniPlayerCorner: String,
    val nightAudioEnabled: Boolean,
    val targetFps: Int,
    val ambilightEnabled: Boolean = true,
    val ambilightIntensity: Float = 0.58f,
    val ambilightLiveMode: Boolean = true,
    val liteModeEnabled: Boolean = false,
    val miniPlayerStyle: String = "docked"
)

@Composable
internal fun rememberPlayerAppSettings(): PlayerAppSettings {
    val autoSkipAds by AppSettings.autoSkipAds.collectAsState()
    val subtitleSizeSp by AppSettings.subtitleSizeSp.collectAsState()
    val subtitleAlign by AppSettings.subtitleAlign.collectAsState()
    val miniPlayerEnabled by AppSettings.miniPlayerEnabled.collectAsState()
    val pipEnabled by AppSettings.pipEnabled.collectAsState()
    val aiEnhanceMode by AppSettings.aiEnhanceMode.collectAsState()
    val aiEnhanceStrength by AppSettings.aiEnhanceStrength.collectAsState()
    val wifiQualityHeight by AppSettings.wifiQualityHeight.collectAsState()
    val mobileQualityHeight by AppSettings.mobileQualityHeight.collectAsState()
    val sbEnabled by AppSettings.sbEnabled.collectAsState()
    val sbCategories by AppSettings.sbCategories.collectAsState()
    val miniPlayerCorner by AppSettings.miniPlayerCorner.collectAsState()
    val nightAudioEnabled by AppSettings.nightAudioEnabled.collectAsState()
    val targetFps by AppSettings.targetFps.collectAsState()
    val ambilightEnabled by AppSettings.ambilightEnabled.collectAsState()
    val ambilightIntensity by AppSettings.ambilightIntensity.collectAsState()
    val ambilightLiveMode by AppSettings.ambilightLiveMode.collectAsState()
    val liteModeEnabled by AppSettings.liteModeEnabled.collectAsState()
    val miniPlayerStyle by AppSettings.miniPlayerStyle.collectAsState()
    return PlayerAppSettings(
        autoSkipAds = autoSkipAds,
        subtitleSizeSp = subtitleSizeSp,
        subtitleAlign = subtitleAlign,
        miniPlayerEnabled = miniPlayerEnabled,
        pipEnabled = pipEnabled,
        aiEnhanceMode = aiEnhanceMode,
        aiEnhanceStrength = aiEnhanceStrength,
        wifiQualityHeight = wifiQualityHeight,
        mobileQualityHeight = mobileQualityHeight,
        sbEnabled = sbEnabled,
        sbCategories = sbCategories,
        miniPlayerCorner = miniPlayerCorner,
        nightAudioEnabled = nightAudioEnabled,
        targetFps = targetFps,
        ambilightEnabled = ambilightEnabled,
        ambilightIntensity = ambilightIntensity,
        ambilightLiveMode = ambilightLiveMode,
        liteModeEnabled = liteModeEnabled,
        miniPlayerStyle = miniPlayerStyle
    )
}

internal class PlayerMetaAndCommentsState(isLocalFile: Boolean) {
    var fetchedVotes by mutableStateOf(VideoVotes())
    var heatmapPoints by mutableStateOf<List<Float>>(emptyList())
    var ruMeta by mutableStateOf<VideoRuMeta?>(null)
    var comments by mutableStateOf<List<CommentItem>>(emptyList())
    var commentsNextPage by mutableStateOf<Page?>(null)
    var commentsTotalCount by mutableStateOf(-1)
    var commentsDisabled by mutableStateOf(false)
    var commentsLoading by mutableStateOf(!isLocalFile)
    var commentsLoadingMore by mutableStateOf(false)
    var commentsError by mutableStateOf<String?>(null)

    fun loadMore(scope: CoroutineScope, videoUrl: String) {
        val np = commentsNextPage ?: return
        if (commentsLoadingMore) return
        scope.launch {
            commentsLoadingMore = true
            try {
                val more = YouTubeInteractionsApi.loadMoreComments(videoUrl, np)
                val seen = comments.map { it.id }.toHashSet()
                comments = comments + more.items.filter { seen.add(it.id) }
                commentsNextPage = more.nextPage
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                commentsNextPage = null
            } finally {
                commentsLoadingMore = false
            }
        }
    }

    fun retry(scope: CoroutineScope, videoUrl: String) {
        scope.launch {
            commentsLoading = true
            commentsError = null
            try {
                val res = YouTubeInteractionsApi.loadComments(videoUrl)
                comments = res.items
                commentsNextPage = res.nextPage
                commentsTotalCount = res.totalCount
                commentsDisabled = res.isDisabled
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                commentsError = t.message ?: "Не удалось загрузить комментарии"
            } finally {
                commentsLoading = false
            }
        }
    }
}

@Composable
internal fun rememberPlayerMetaAndCommentsState(
    videoUrl: String,
    videoId: String?,
    isLocalFile: Boolean
): PlayerMetaAndCommentsState {
    val holder = remember(videoUrl) { PlayerMetaAndCommentsState(isLocalFile) }
    LaunchedEffect(videoUrl, videoId) {
        if (isLocalFile) return@LaunchedEffect
        if (!videoId.isNullOrBlank()) {
            launch {
                val v = YouTubeInteractionsApi.fetchVideoVotes(videoId)
                if (v.likes >= 0L || v.dislikes >= 0L) holder.fetchedVotes = v
            }
            launch {
                val hm = YouTubeInteractionsApi.fetchVideoHeatmap(videoId)
                if (hm.isNotEmpty()) holder.heatmapPoints = hm
            }
            launch {
                val m = YouTubeInteractionsApi.fetchVideoRuMeta(videoId)
                if (m != null) holder.ruMeta = m
            }
        }
        holder.commentsLoading = true
        holder.commentsError = null
        try {
            val res = YouTubeInteractionsApi.loadComments(videoUrl)
            holder.comments = res.items
            holder.commentsNextPage = res.nextPage
            holder.commentsTotalCount = res.totalCount
            holder.commentsDisabled = res.isDisabled
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            holder.commentsError = t.message ?: "Не удалось загрузить комментарии"
        } finally {
            holder.commentsLoading = false
        }
    }
    return holder
}

internal data class PortraitFeedUiData(
    val isLocalFile: Boolean,
    val isLoggedIn: Boolean,
    val hasBottomNav: Boolean,
    val initialVideo: VideoCardItem,
    val videoId: String?,
    val videoReactionKey: String,
    val videoReaction: Int,
    val directDetails: StreamDetails?,
    val fetchedVotes: VideoVotes,
    val ruMeta: VideoRuMeta?,
    val resolvedTitle: String,
    val resolvedChannel: String,
    val resolvedDescription: String,
    val resolvedChannelUrl: String?,
    val descriptionExpanded: Boolean,
    val downloadBanner: String?,
    val comments: List<CommentItem>,
    val commentsTotalCount: Int,
    val commentsDisabled: Boolean,
    val commentsLoading: Boolean,
    val relatedItems: List<VideoCardItem>,
    val relatedLoading: Boolean,
    val relatedLoadingMore: Boolean
)

internal data class PortraitFeedActions(
    val onToggleDescription: () -> Unit,
    val onOpenChannel: (String?, String, String?) -> Unit,
    val onDownloadBanner: (String) -> Unit,
    val onOpenWatchParty: () -> Unit,
    val onToggleRuDub: () -> Unit = {},
    val onOpenDownload: () -> Unit,
    val onReloadStream: () -> Unit,
    val onOpenComments: () -> Unit,
    val onSelectRelated: (VideoCardItem) -> Unit
)

@Composable
internal fun PlayerPortraitFeedSection(
    listState: LazyListState,
    data: PortraitFeedUiData,
    actions: PortraitFeedActions
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val watchHistory by WatchHistoryManager.history.collectAsState()
    val subscriptions by WatchHistoryManager.subscriptions.collectAsState()
    val watchLaterList by UserLibraryManager.watchLater.collectAsState()
    val watchPartyState by WatchPartyManager.state.collectAsState()
    val votState by com.nothingtube.app.data.YandexVotManager.state.collectAsState()
    val glassAccent = com.nothingtube.app.ui.components.rememberLiquidGlassAccentColor()
    val progressMap = remember(watchHistory) { WatchHistoryManager.buildProgressMap(watchHistory) }

    val firstPrefetchUrl = data.relatedItems.getOrNull(0)?.url
    val secondPrefetchUrl = data.relatedItems.getOrNull(1)?.url
    LaunchedEffect(firstPrefetchUrl, secondPrefetchUrl, data.isLocalFile) {
        if (data.isLocalFile) return@LaunchedEffect
        if (!firstPrefetchUrl.isNullOrBlank()) {
            delay(1_600L)
            YouTubeRepository.prefetchStreamAsync(firstPrefetchUrl)
        }
        if (!secondPrefetchUrl.isNullOrBlank()) {
            delay(1_800L)
            YouTubeRepository.prefetchStreamAsync(secondPrefetchUrl)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 12.dp,
            bottom = if (data.hasBottomNav) 104.dp else 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "header_card", contentType = "header") {
            val baseLikeCount = data.directDetails?.likeCount?.takeIf { it >= 0L } ?: data.fetchedVotes.likes
            val displayedLikeCount = if (baseLikeCount >= 0L) {
                (baseLikeCount + if (data.videoReaction == 1) 1L else 0L).coerceAtLeast(0L)
            } else -1L
            val displayedDislikeCount = if (data.fetchedVotes.dislikes >= 0L) {
                (data.fetchedVotes.dislikes + if (data.videoReaction == -1) 1L else 0L).coerceAtLeast(0L)
            } else -1L
            val likeLabel = when {
                displayedLikeCount > 0L -> YouTubeInteractionsApi.formatShortCount(displayedLikeCount)
                else -> "Нравится"
            }
            val dislikeLabel = when {
                displayedDislikeCount > 0L -> YouTubeInteractionsApi.formatShortCount(displayedDislikeCount)
                displayedDislikeCount == 0L -> "0"
                else -> ""
            }
            val descViewsStr = when {
                (data.ruMeta?.viewCount ?: -1L) >= 0L -> YouTubeInteractionsApi.formatShortCount(data.ruMeta!!.viewCount)
                data.initialVideo.viewCount >= 0L -> YouTubeInteractionsApi.formatShortCount(data.initialVideo.viewCount)
                else -> data.initialVideo.metaText.substringBefore(" • ").ifBlank { "—" }
            }
            val descDateStr = data.ruMeta?.uploadDate?.takeIf { it.isNotBlank() }
                ?: data.initialVideo.metaText.substringAfter(" • ", "").ifBlank { "—" }
            val resolvedAvatar = data.directDetails?.avatarUrl ?: data.initialVideo.avatarUrl

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassCardGradient)
                    .border(1.dp, Brush.verticalGradient(listOf(glassAccent.copy(alpha = 0.52f), Color(0x16FFFFFF))), RoundedCornerShape(24.dp))
                    .padding(15.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = data.resolvedDescription.isNotBlank()) {
                            NothingHaptics.tick()
                            actions.onToggleDescription()
                        }
                ) {
                    Text(
                        text = data.resolvedTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        maxLines = if (data.descriptionExpanded) 4 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val metaStr = buildString {
                            if (descViewsStr != "—") {
                                if (descViewsStr.contains("просм", ignoreCase = true)) append(descViewsStr)
                                else append("$descViewsStr просм.")
                            }
                            if (descDateStr != "—") {
                                if (isNotEmpty()) append(" • ")
                                append(descDateStr)
                            }
                        }
                        if (metaStr.isNotBlank()) {
                            Text(
                                text = metaStr,
                                color = Color(0xFFB8B8C4),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (data.resolvedDescription.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x26FFFFFF))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (data.descriptionExpanded) "СВЕРНУТЬ" else "ОПИСАНИЕ",
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    letterSpacing = 0.7.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0x18FFFFFF))
                )
                Spacer(modifier = Modifier.height(11.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x14FFFFFF))
                        .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !data.isLocalFile) {
                                NothingHaptics.tick()
                                actions.onOpenChannel(data.resolvedChannelUrl, data.resolvedChannel, resolvedAvatar)
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(1.dp, Color(0x38FFFFFF), CircleShape)
                        ) {
                            YouTubeAvatar(
                                name = data.resolvedChannel,
                                avatarUrl = resolvedAvatar,
                                size = 38.dp,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = data.resolvedChannel,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!data.isLocalFile) {
                                Text(
                                    text = "Перейти на канал",
                                    color = Color(0xFF8E8E9A),
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (!data.isLocalFile) {
                        val isSubNow = remember(subscriptions, data.resolvedChannelUrl, data.resolvedChannel) {
                            WatchHistoryManager.isSubscribed(data.resolvedChannelUrl, data.resolvedChannel)
                        }
                        val subFill by animateColorAsState(
                            targetValue = if (isSubNow) Color(0x26FFFFFF) else Color.White,
                            animationSpec = tween(220),
                            label = "subBtnFill"
                        )
                        val subTextColor by animateColorAsState(
                            targetValue = if (isSubNow) Color.White else Color.Black,
                            animationSpec = tween(220),
                            label = "subBtnTxt"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(subFill)
                                .border(
                                    1.dp,
                                    if (isSubNow) Color(0x40FFFFFF) else Color.White,
                                    CircleShape
                                )
                                .bounceClickable(scaleDown = 0.93f) {
                                    val nowSub = WatchHistoryManager.toggleSubscription(
                                        channelUrl = data.resolvedChannelUrl,
                                        channelName = data.resolvedChannel,
                                        avatarUrl = resolvedAvatar
                                    )
                                    if (data.isLoggedIn) {
                                        scope.launch { GoogleSyncApi.sendSubscriptionAction(data.resolvedChannelUrl, nowSub) }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isSubNow) "Вы подписаны" else "Подписаться",
                                color = subTextColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!data.isLocalFile) {
                        item {
                            VideoLikeDislikePill(
                                likeLabel = likeLabel,
                                dislikeLabel = dislikeLabel,
                                likesCount = displayedLikeCount,
                                dislikesCount = displayedDislikeCount,
                                videoReaction = data.videoReaction,
                                onLike = {
                                    NothingHaptics.tick()
                                    val next = if (data.videoReaction == 1) 0 else 1
                                    WatchHistoryManager.setVideoReaction(data.videoReactionKey, next)
                                    UserLibraryManager.setLikedVideo(
                                        data.initialVideo.copy(
                                            title = data.resolvedTitle,
                                            channel = data.resolvedChannel,
                                            avatarUrl = resolvedAvatar,
                                            channelUrl = data.resolvedChannelUrl
                                        ),
                                        next == 1
                                    )
                                    if (!data.videoId.isNullOrBlank()) {
                                        scope.launch { YouTubeInteractionsApi.sendVideoReaction(data.videoId, next) }
                                    }
                                },
                                onDislike = {
                                    NothingHaptics.tick()
                                    val next = if (data.videoReaction == -1) 0 else -1
                                    WatchHistoryManager.setVideoReaction(data.videoReactionKey, next)
                                    if (next == -1) {
                                        UserLibraryManager.setLikedVideo(data.initialVideo, false)
                                    }
                                    if (!data.videoId.isNullOrBlank()) {
                                        scope.launch { YouTubeInteractionsApi.sendVideoReaction(data.videoId, next) }
                                    }
                                }
                            )
                        }
                        if (com.nothingtube.app.data.YandexVotManager.shouldShowRuDubButton(data.resolvedTitle, data.resolvedChannel, data.resolvedDescription, data.videoId)) {
                            item {
                                val votForThis = !data.videoId.isNullOrBlank() && votState.videoId == data.videoId
                                val votActive = votForThis && votState.enabled
                                val votLbl = when {
                                    votForThis && votState.isLoading -> "АУДИО..."
                                    votActive && (votState.isNativeInline || !votState.audioUrl.isNullOrBlank()) -> if (votState.isOfficialYtDub) "RU (YT)" else "RU (ЯНДЕКС)"
                                    else -> "АУДИО"
                                }
                                ActionChip(
                                    icon = Icons.Rounded.Translate,
                                    label = votLbl,
                                    accent = votActive,
                                    onClick = {
                                        NothingHaptics.tick()
                                        actions.onToggleRuDub()
                                    }
                                )
                            }
                        }
                        item {
                            ActionChip(
                                icon = Icons.Rounded.Groups,
                                label = if (watchPartyState.isActive) "ВМЕСТЕ (${watchPartyState.memberCount})" else "ВМЕСТЕ",
                                accent = watchPartyState.isActive,
                                onClick = {
                                    NothingHaptics.tick()
                                    actions.onOpenWatchParty()
                                }
                            )
                        }
                        item {
                            val inWatchLater = remember(watchLaterList, data.initialVideo.url) {
                                UserLibraryManager.isInWatchLater(data.initialVideo.url)
                            }
                            ActionChip(
                                icon = if (inWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                label = if (inWatchLater) "В СПИСКЕ" else "ПОЗЖЕ",
                                accent = inWatchLater,
                                onClick = {
                                    NothingHaptics.tick()
                                    val added = UserLibraryManager.toggleWatchLater(
                                        data.initialVideo.copy(
                                            title = data.resolvedTitle,
                                            channel = data.resolvedChannel,
                                            avatarUrl = resolvedAvatar,
                                            channelUrl = data.resolvedChannelUrl
                                        )
                                    )
                                    actions.onDownloadBanner(if (added) "Добавлено в «Смотреть позже»" else "Удалено из «Смотреть позже»")
                                }
                            )
                        }
                        item {
                            ActionChip(
                                icon = Icons.Rounded.Download,
                                label = "СКАЧАТЬ",
                                accent = false,
                                onClick = {
                                    NothingHaptics.tick()
                                    actions.onOpenDownload()
                                }
                            )
                        }
                        item {
                            ActionChip(
                                icon = Icons.Rounded.Share,
                                label = "ПОДЕЛИТЬСЯ",
                                accent = false,
                                onClick = {
                                    NothingHaptics.tick()
                                    try {
                                        val shareUrl = data.videoId?.let { "https://youtu.be/$it" } ?: data.initialVideo.url
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Поделиться видео"))
                                    } catch (_: Throwable) {
                                    }
                                }
                            )
                        }
                        item {
                            ActionChip(
                                icon = Icons.Rounded.Refresh,
                                label = "ОБНОВИТЬ",
                                accent = false,
                                onClick = {
                                    NothingHaptics.tick()
                                    actions.onReloadStream()
                                }
                            )
                        }
                    }
                }

                if (data.downloadBanner != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = data.downloadBanner,
                        color = NothingColors.Red,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }

        if (!data.isLocalFile) {
            item(key = "comments_preview", contentType = "comments") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassCardGradient)
                        .border(1.dp, GlassBorderBrush, RoundedCornerShape(22.dp))
                        .bounceClickable(scaleDown = 0.975f) {
                            actions.onOpenComments()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "КОММЕНТАРИИ",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp
                            )
                            val countStr = when {
                                data.commentsTotalCount > 0 -> YouTubeInteractionsApi.formatShortCount(data.commentsTotalCount.toLong())
                                data.comments.isNotEmpty() -> "${data.comments.size}+"
                                else -> ""
                            }
                            if (countStr.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x22FFFFFF))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = countStr,
                                        color = Color(0xFFDCDCE6),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Открыть комментарии",
                            tint = Color(0xFFA0A0AE),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(9.dp))
                    when {
                        data.commentsDisabled -> {
                            Text(
                                text = "Комментарии отключены автором",
                                color = NothingColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        data.commentsLoading && data.comments.isEmpty() -> {
                            Text(
                                text = "Загрузка комментариев...",
                                color = NothingColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        data.comments.isNotEmpty() -> {
                            val first = data.comments.first()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                YouTubeAvatar(
                                    name = first.author,
                                    avatarUrl = first.avatarUrl,
                                    size = 26.dp,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.width(9.dp))
                                Text(
                                    text = first.text,
                                    color = Color(0xFFD0D0DC),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = "Нажми, чтобы открыть комментарии",
                                color = NothingColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            item(key = "related_header", contentType = "section_title") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(glassAccent)
                    )
                    Text(
                        text = "ДАЛЕЕ",
                        color = Color(0xFFC8C8D4),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(Color(0x1FFFFFFF))
                    )
                }
            }

            if (data.relatedLoading && data.relatedItems.isEmpty()) {
                items(3, contentType = { "skeleton" }) { NothingSkeletonCard() }
            } else {
                items(data.relatedItems, key = { it.id }, contentType = { "video_card" }) { rel ->
                    val relKey = WatchHistoryManager.canonicalKey(rel.url)
                    NothingWatchedVideoCard(
                        title = rel.title,
                        channel = rel.channel,
                        meta = rel.metaText,
                        duration = rel.durationText,
                        thumbnailUrl = rel.thumbnailUrl,
                        avatarUrl = rel.avatarUrl,
                        isLive = rel.isLive,
                        watchProgress = progressMap[relKey] ?: 0f,
                        videoUrl = rel.url,
                        onClick = { actions.onSelectRelated(rel) }
                    )
                }
                if (data.relatedLoadingMore) {
                    item(contentType = "skeleton") { NothingSkeletonCard() }
                }
            }
        }
    }
}

internal data class SecondaryModalsState(
    val isFullscreen: Boolean,
    val compactMini: Boolean,
    val isInPipMode: Boolean,
    val showWatchPartySheet: Boolean,
    val showChaptersSheet: Boolean,
    val descriptionExpanded: Boolean,
    val showCommentsSheet: Boolean,
    val isRoadMode: Boolean,
    val initialVideo: VideoCardItem,
    val latestHistoryVideo: VideoCardItem,
    val directDetails: StreamDetails?,
    val fetchedVotes: VideoVotes,
    val ruMeta: VideoRuMeta?,
    val videoReaction: Int,
    val resolvedTitle: String,
    val resolvedChannel: String,
    val resolvedDescription: String,
    val resolvedChannelUrl: String?,
    val curSec: Float,
    val durSec: Float,
    val currentlyPlaying: Boolean,
    val isBufferingNow: Boolean,
    val isVideoReady: Boolean,
    val playbackRate: Float,
    val sleepMinutes: Int,
    val canGoPrevious: Boolean,
    val canGoNext: Boolean,
    val comments: List<CommentItem>,
    val commentsTotalCount: Int,
    val commentsDisabled: Boolean,
    val commentsLoading: Boolean,
    val commentsLoadingMore: Boolean,
    val hasMoreComments: Boolean,
    val commentsError: String?
)

internal data class SecondaryModalsActions(
    val onDismissWatchParty: () -> Unit,
    val onDismissChapters: () -> Unit,
    val onDismissDescription: () -> Unit,
    val onDismissComments: () -> Unit,
    val onExitRoadMode: () -> Unit,
    val onSeekTo: (Float) -> Unit,
    val onSeekBy: (Float) -> Unit,
    val onTogglePlay: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onCycleSpeed: () -> Unit,
    val onCycleSleepTimer: () -> Unit,
    val onOpenChannel: (String?, String, String?) -> Unit,
    val onSelectVideo: (VideoCardItem) -> Unit,
    val onLoadMoreComments: () -> Unit,
    val onRetryComments: () -> Unit
)

@Composable
internal fun PlayerSecondaryModalsHost(
    state: SecondaryModalsState,
    actions: SecondaryModalsActions
) {
    val allCommentReactions by WatchHistoryManager.commentReactions.collectAsState()

    val wpActiveNow by WatchPartyManager.state.collectAsState()
    var forceFullWpDialog by remember(state.showWatchPartySheet) { mutableStateOf(false) }
    if (state.showWatchPartySheet && !state.compactMini && !state.isInPipMode) {
        if (state.isFullscreen && wpActiveNow.isActive && !forceFullWpDialog) {
            WatchPartyFullscreenChatDrawer(
                onOpenFullDialog = { forceFullWpDialog = true },
                onDismiss = actions.onDismissWatchParty,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            WatchPartyDialog(
                currentVideo = state.latestHistoryVideo,
                currentSec = state.curSec,
                isPlaying = state.currentlyPlaying,
                playbackRate = state.playbackRate,
                onOpenRoomVideo = { nextCard, _ -> actions.onSelectVideo(nextCard) },
                onDismiss = {
                    forceFullWpDialog = false
                    actions.onDismissWatchParty()
                }
            )
        }
    }

    AnimatedVisibility(
        visible = state.showChaptersSheet && !state.compactMini && !state.isInPipMode,
        enter = slideInVertically(initialOffsetY = { it / 3 }, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(200)) + fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        val sheetChapters = remember(state.resolvedDescription, state.durSec) {
            parseChaptersFromDescription(state.resolvedDescription, state.durSec)
        }
        ChaptersSheetOverlay(
            chapters = sheetChapters,
            currentSec = state.curSec,
            isFullscreen = state.isFullscreen,
            onSelectChapter = { ch ->
                actions.onDismissChapters()
                actions.onSeekTo(ch.startSec)
            },
            onDismiss = actions.onDismissChapters
        )
    }

    AnimatedVisibility(
        visible = state.descriptionExpanded && !state.isFullscreen && !state.compactMini && !state.isInPipMode,
        enter = slideInVertically(initialOffsetY = { it / 3 }, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(200)) + fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        val baseL = state.directDetails?.likeCount?.takeIf { it >= 0L } ?: state.fetchedVotes.likes
        val dispL = if (baseL >= 0L) (baseL + if (state.videoReaction == 1) 1L else 0L).coerceAtLeast(0L) else -1L
        val likesStr = if (dispL > 0L) YouTubeInteractionsApi.formatShortCount(dispL) else "—"
        val viewsStr = when {
            (state.ruMeta?.viewCount ?: -1L) >= 0L -> YouTubeInteractionsApi.formatShortCount(state.ruMeta!!.viewCount)
            state.initialVideo.viewCount >= 0L -> YouTubeInteractionsApi.formatShortCount(state.initialVideo.viewCount)
            else -> state.initialVideo.metaText.substringBefore(" • ").ifBlank { "—" }
        }
        val dateStr = state.ruMeta?.uploadDate?.takeIf { it.isNotBlank() }
            ?: state.initialVideo.metaText.substringAfter(" • ", "").ifBlank { "—" }
        val avatar = state.directDetails?.avatarUrl ?: state.initialVideo.avatarUrl
        LiquidVideoDescriptionSheet(
            title = state.resolvedTitle,
            channelName = state.resolvedChannel,
            avatarUrl = avatar,
            description = state.resolvedDescription,
            likesText = likesStr,
            viewsText = viewsStr,
            dateText = dateStr,
            onOpenChannel = {
                actions.onDismissDescription()
                actions.onOpenChannel(state.resolvedChannelUrl, state.resolvedChannel, avatar)
            },
            onSeekTimestamp = actions.onSeekTo,
            onDismiss = actions.onDismissDescription
        )
    }

    AnimatedVisibility(
        visible = state.showCommentsSheet && !state.compactMini && !state.isInPipMode,
        enter = slideInVertically(initialOffsetY = { it / 3 }, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(200)) + fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        YouTubeCommentsSheet(
            isFullscreen = state.isFullscreen,
            belowVideoPortrait = true,
            videoAuthorAvatarUrl = state.directDetails?.avatarUrl ?: state.initialVideo.avatarUrl,
            videoAuthorName = state.resolvedChannel,
            videoUrl = state.initialVideo.url,
            comments = state.comments,
            totalCount = state.commentsTotalCount,
            isDisabled = state.commentsDisabled,
            isLoading = state.commentsLoading,
            isLoadingMore = state.commentsLoadingMore,
            hasMore = state.hasMoreComments,
            errorText = state.commentsError,
            commentReactions = allCommentReactions,
            onReactComment = { cid, reaction ->
                WatchHistoryManager.setCommentReaction(cid, reaction)
            },
            onLoadMore = actions.onLoadMoreComments,
            onRetry = actions.onRetryComments,
            onOpenAuthorChannel = { chUrl, chName, chAvatar ->
                actions.onDismissComments()
                actions.onOpenChannel(chUrl, chName, chAvatar)
            },
            onSeekTimestamp = { sec ->
                actions.onDismissComments()
                actions.onSeekTo(sec)
            },
            onDismiss = actions.onDismissComments
        )
    }

    AnimatedVisibility(
        visible = state.isRoadMode && !state.compactMini && !state.isInPipMode,
        enter = slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(260)) + fadeIn(tween(200)),
        exit = slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween(220)) + fadeOut(tween(180)),
        modifier = Modifier.fillMaxSize()
    ) {
        val sleepLabel = when (state.sleepMinutes) {
            15 -> "СОН: 15 МИН"
            30 -> "СОН: 30 МИН"
            60 -> "СОН: 60 МИН"
            else -> "СОН: ВЫКЛ"
        }
        RoadModeOverlay(
            title = state.resolvedTitle,
            channel = state.resolvedChannel,
            thumbnailUrl = state.initialVideo.thumbnailUrl,
            isPlaying = state.currentlyPlaying,
            isBuffering = state.isBufferingNow && state.isVideoReady,
            currentSec = state.curSec,
            durationSec = state.durSec,
            playbackRate = state.playbackRate,
            sleepTimerLabel = sleepLabel,
            canGoPrevious = state.canGoPrevious,
            canGoNext = state.canGoNext,
            onTogglePlay = actions.onTogglePlay,
            onSeekTo = actions.onSeekTo,
            onSeekBy = actions.onSeekBy,
            onPrevious = actions.onPrevious,
            onNext = actions.onNext,
            onCycleSpeed = actions.onCycleSpeed,
            onCycleSleepTimer = actions.onCycleSleepTimer,
            onExitRoadMode = actions.onExitRoadMode
        )
    }
}
