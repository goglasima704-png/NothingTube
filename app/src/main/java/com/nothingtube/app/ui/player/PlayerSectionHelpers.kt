package com.nothingtube.app.ui.player

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.nothingtube.app.data.MenuCustomizationManager
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val miniPlayerStyle: String = "docked",
    val backgroundPlaybackEnabled: Boolean = false,
    val screenOffPlaybackEnabled: Boolean = false,
    val newYearModeEnabled: Boolean = true,
    val snowIntensity: Float = 0.8f,
    val snowSpeed: Float = 1.0f,
    val snowOverContent: Boolean = false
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
    val backgroundPlaybackEnabled by AppSettings.backgroundPlaybackEnabled.collectAsState()
    val screenOffPlaybackEnabled by AppSettings.screenOffPlaybackEnabled.collectAsState()
    val newYearModeEnabled by AppSettings.newYearModeEnabled.collectAsState()
    val snowIntensity by AppSettings.snowIntensity.collectAsState()
    val snowSpeed by AppSettings.snowSpeed.collectAsState()
    val snowOverContent by AppSettings.snowOverContent.collectAsState()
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
        miniPlayerStyle = miniPlayerStyle,
        backgroundPlaybackEnabled = backgroundPlaybackEnabled,
        screenOffPlaybackEnabled = screenOffPlaybackEnabled,
        newYearModeEnabled = newYearModeEnabled,
        snowIntensity = snowIntensity,
        snowSpeed = snowSpeed,
        snowOverContent = snowOverContent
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
                delay(550L)
                val m = YouTubeInteractionsApi.fetchVideoRuMeta(videoId)
                if (m != null) holder.ruMeta = m
            }
            launch {
                delay(1_300L)
                val v = YouTubeInteractionsApi.fetchVideoVotes(videoId)
                if (v.likes >= 0L || v.dislikes >= 0L) holder.fetchedVotes = v
            }
            launch {
                delay(2_100L)
                val hm = YouTubeInteractionsApi.fetchVideoHeatmap(videoId)
                if (hm.isNotEmpty()) holder.heatmapPoints = hm
            }
        }
        delay(1_450L)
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
    val onSelectRelated: (VideoCardItem) -> Unit,
    val onOpenMoreMenu: () -> Unit = {}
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
    val watchLaterKeys by UserLibraryManager.watchLaterKeys.collectAsState()
    val watchPartyState by WatchPartyManager.state.collectAsState()
    val offlineProgressMap by com.nothingtube.app.data.VideoDownloadManager.offlineProgress.collectAsState()
    val progressMap = remember(watchHistory) { WatchHistoryManager.buildProgressMap(watchHistory) }
    val screenCfg = androidx.compose.ui.platform.LocalConfiguration.current
    val useNarrowScrollBar = screenCfg.screenWidthDp < 370 || screenCfg.fontScale > 1.12f
    val isLight = NothingColors.isLightTheme
    val ytCardBg = if (isLight) Color(0xFFF1F1F6) else Color(0xCC1B1B20)
    val ytSubtleBorder = if (isLight) Color(0xFFE0E0EA) else Color(0x16FFFFFF)

    val firstPrefetchUrl = data.relatedItems.getOrNull(0)?.url
    val secondPrefetchUrl = data.relatedItems.getOrNull(1)?.url
    val thirdPrefetchUrl = data.relatedItems.getOrNull(2)?.url
    LaunchedEffect(firstPrefetchUrl, secondPrefetchUrl, thirdPrefetchUrl, data.isLocalFile) {
        if (data.isLocalFile) return@LaunchedEffect
        if (!firstPrefetchUrl.isNullOrBlank()) {
            delay(650L)
            YouTubeRepository.prefetchStreamAsync(firstPrefetchUrl)
        }
        if (!secondPrefetchUrl.isNullOrBlank()) {
            delay(750L)
            YouTubeRepository.prefetchStreamAsync(secondPrefetchUrl)
        }
        if (!thirdPrefetchUrl.isNullOrBlank()) {
            delay(950L)
            YouTubeRepository.prefetchStreamAsync(thirdPrefetchUrl)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = if (data.hasBottomNav) 96.dp else 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Шапка видео в стиле оригинального YouTube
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
            val curKey = remember(data.initialVideo.url) { WatchHistoryManager.canonicalKey(data.initialVideo.url) }
            val inWatchLater = curKey in watchLaterKeys

            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = true) {
                            NothingHaptics.tick()
                            actions.onToggleDescription()
                        }
                        .padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = data.resolvedTitle,
                        color = NothingColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val metaStr = if (data.isLocalFile) {
                            listOf(
                                data.resolvedChannel.takeIf { it.isNotBlank() },
                                data.initialVideo.durationText.takeIf { it.isNotBlank() },
                                data.initialVideo.metaText.takeIf { it.isNotBlank() }
                            ).filterNotNull().joinToString("  •  ")
                        } else {
                            buildString {
                                if (data.resolvedChannel.isNotBlank()) append(data.resolvedChannel)
                                if (displayedLikeCount > 0L) {
                                    if (isNotEmpty()) append("  •  ")
                                    append("$likeLabel лайк.")
                                }
                                if (descViewsStr != "—") {
                                    if (isNotEmpty()) append("  •  ")
                                    if (descViewsStr.contains("просм", ignoreCase = true)) append(descViewsStr)
                                    else append("$descViewsStr просм.")
                                }
                            }
                        }
                        if (metaStr.isNotBlank()) {
                            Text(
                                text = metaStr,
                                color = NothingColors.TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (!data.isLocalFile || data.resolvedDescription.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "...ещё",
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val doShare: () -> Unit = {
                    try {
                        if (data.isLocalFile) {
                            val localPath = android.net.Uri.parse(data.initialVideo.url).path ?: data.initialVideo.url.removePrefix("file://")
                            val localFile = java.io.File(localPath)
                            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = if (localPath.endsWith(".m4a", true)) "audio/*" else "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Поделиться файлом"))
                        } else {
                            val shareUrl = data.videoId?.let { "https://youtu.be/$it" } ?: data.initialVideo.url
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareUrl)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Поделиться видео"))
                        }
                    } catch (_: Throwable) {
                    }
                }
                val doLike: () -> Unit = {
                    val next = if (data.videoReaction == 1) 0 else 1
                    WatchHistoryManager.setVideoReaction(data.videoReactionKey, next)
                    if (!data.isLocalFile) {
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
                    }
                }
                val doDislike: () -> Unit = {
                    val next = if (data.videoReaction == -1) 0 else -1
                    WatchHistoryManager.setVideoReaction(data.videoReactionKey, next)
                    if (!data.isLocalFile) {
                        if (next == -1) UserLibraryManager.setLikedVideo(data.initialVideo, false)
                        if (!data.videoId.isNullOrBlank()) {
                            scope.launch { YouTubeInteractionsApi.sendVideoReaction(data.videoId, next) }
                        }
                    }
                }
                val doSave: () -> Unit = {
                    val added = UserLibraryManager.toggleWatchLater(
                        data.initialVideo.copy(
                            title = data.resolvedTitle,
                            channel = data.resolvedChannel,
                            avatarUrl = resolvedAvatar,
                            channelUrl = data.resolvedChannelUrl
                        )
                    )
                    actions.onDownloadBanner(if (added) "Сохранено в «Смотреть позже»" else "Удалено из «Смотреть позже»")
                }
                val isSubNow = remember(subscriptions, data.resolvedChannelUrl, data.resolvedChannel) {
                    WatchHistoryManager.isSubscribed(data.resolvedChannelUrl, data.resolvedChannel)
                }
                val subFill by animateColorAsState(
                    targetValue = if (isSubNow) ytCardBg else NothingColors.White,
                    animationSpec = tween(200),
                    label = "subBtnFill"
                )
                val subTextColor by animateColorAsState(
                    targetValue = if (isSubNow) NothingColors.White else NothingColors.Black,
                    animationSpec = tween(200),
                    label = "subBtnTxt"
                )
                if (!useNarrowScrollBar) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            YouTubeAvatar(
                                name = data.resolvedChannel,
                                avatarUrl = resolvedAvatar,
                                size = 36.dp,
                                fontSize = 14.sp,
                                modifier = Modifier.bounceClickable(enabled = !data.isLocalFile, scaleDown = 0.92f) {
                                    actions.onOpenChannel(data.resolvedChannelUrl, data.resolvedChannel, resolvedAvatar)
                                }
                            )
                            if (!data.isLocalFile) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(subFill)
                                        .border(if (isSubNow) 0.75.dp else 0.dp, if (isSubNow) ytSubtleBorder else Color.Transparent, CircleShape)
                                        .bounceClickable(scaleDown = 0.94f) {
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
                                    if (isSubNow) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = subTextColor, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (isSubNow) "Вы подписаны" else "Подписаться",
                                        color = subTextColor,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        val likeTint by animateColorAsState(if (data.videoReaction == 1) NothingColors.Red else NothingColors.White, tween(180), label = "ytLk")
                        val disTint by animateColorAsState(if (data.videoReaction == -1) NothingColors.Red else NothingColors.White, tween(180), label = "ytDs")
                        val saveTint by animateColorAsState(if (inWatchLater) NothingColors.Red else NothingColors.White, tween(180), label = "ytSv")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(CircleShape).bounceClickable(scaleDown = 0.88f, onClick = doLike)) {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = "Нравится", tint = likeTint, modifier = Modifier.size(20.dp))
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(CircleShape).bounceClickable(scaleDown = 0.88f, onClick = doDislike)) {
                                Icon(Icons.Rounded.ThumbDown, contentDescription = "Не нравится", tint = disTint, modifier = Modifier.size(20.dp))
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(CircleShape).bounceClickable(scaleDown = 0.88f, onClick = doShare)) {
                                Icon(Icons.Rounded.Share, contentDescription = "Поделиться", tint = NothingColors.White, modifier = Modifier.size(20.dp))
                            }
                            if (!data.isLocalFile) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(CircleShape).bounceClickable(scaleDown = 0.88f, onClick = doSave)) {
                                    Icon(if (inWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = "Сохранить", tint = saveTint, modifier = Modifier.size(20.dp))
                                }
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(CircleShape).bounceClickable(scaleDown = 0.88f) { actions.onOpenMoreMenu() }) {
                                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Ещё", tint = NothingColors.White, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                                .clickable(enabled = !data.isLocalFile) {
                                    NothingHaptics.tick()
                                    actions.onOpenChannel(data.resolvedChannelUrl, data.resolvedChannel, resolvedAvatar)
                                }
                        ) {
                            YouTubeAvatar(name = data.resolvedChannel, avatarUrl = resolvedAvatar, size = 36.dp, fontSize = 14.sp)
                            Text(
                                text = data.resolvedChannel,
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (!data.isLocalFile) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(subFill)
                                    .border(if (isSubNow) 0.75.dp else 0.dp, if (isSubNow) ytSubtleBorder else Color.Transparent, CircleShape)
                                    .bounceClickable(scaleDown = 0.94f) {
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
                                if (isSubNow) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = subTextColor, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (isSubNow) "Вы подписаны" else "Подписаться",
                                    color = subTextColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "act_like_dislike") {
                            VideoLikeDislikePill(
                                likeLabel = likeLabel,
                                dislikeLabel = dislikeLabel,
                                likesCount = displayedLikeCount,
                                dislikesCount = displayedDislikeCount,
                                videoReaction = data.videoReaction,
                                onLike = doLike,
                                onDislike = doDislike
                            )
                        }
                        if (!data.isLocalFile) {
                            item(key = "act_watch_party") {
                                ActionChip(
                                    icon = Icons.Rounded.Groups,
                                    label = if (watchPartyState.isActive) "Вместе (${watchPartyState.memberCount})" else "Вместе",
                                    accent = watchPartyState.isActive,
                                    onClick = actions.onOpenWatchParty
                                )
                            }
                        }
                        item(key = "act_share") {
                            ActionChip(icon = Icons.Rounded.Share, label = "Поделиться", accent = false, onClick = doShare)
                        }
                        if (!data.isLocalFile) {
                            item(key = "act_save") {
                                ActionChip(
                                    icon = if (inWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    label = if (inWatchLater) "Сохранено" else "Сохранить",
                                    accent = inWatchLater,
                                    onClick = doSave
                                )
                            }
                            item(key = "act_download") {
                                ActionChip(icon = Icons.Rounded.Download, label = "Скачать", accent = false, onClick = actions.onOpenDownload)
                            }
                        }
                        item(key = "act_more") {
                            ActionChip(icon = Icons.Rounded.MoreHoriz, label = "Ещё", accent = false, onClick = actions.onOpenMoreMenu)
                        }
                    }
                }

                if (data.downloadBanner != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = data.downloadBanner,
                        color = NothingColors.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }

        // Компактная карточка комментариев в стиле YouTube
        if (!data.isLocalFile) {
            item(key = "comments_preview", contentType = "comments") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ytCardBg)
                        .border(0.75.dp, ytSubtleBorder, RoundedCornerShape(14.dp))
                        .bounceClickable(scaleDown = 0.98f) {
                            actions.onOpenComments()
                        }
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Комментарии",
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                            val countStr = when {
                                data.commentsTotalCount > 0 -> YouTubeInteractionsApi.formatShortCount(data.commentsTotalCount.toLong())
                                data.comments.isNotEmpty() -> "${data.comments.size}+"
                                else -> ""
                            }
                            if (countStr.isNotBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = countStr,
                                    color = NothingColors.TextSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.UnfoldMore,
                            contentDescription = "Открыть комментарии",
                            tint = NothingColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    when {
                        data.commentsDisabled -> {
                            Text(
                                text = "Комментарии отключены автором",
                                color = NothingColors.TextMuted,
                                fontSize = 12.5.sp
                            )
                        }
                        data.commentsLoading && data.comments.isEmpty() -> {
                            Text(
                                text = "Загрузка комментариев...",
                                color = NothingColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        data.comments.isNotEmpty() -> {
                            val first = data.comments.first()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                YouTubeAvatar(
                                    name = first.author,
                                    avatarUrl = first.avatarUrl,
                                    size = 24.dp,
                                    fontSize = 10.sp
                                )
                                Spacer(modifier = Modifier.width(9.dp))
                                Text(
                                    text = first.text,
                                    color = NothingColors.White.copy(alpha = 0.9f),
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = "Открыть комментарии",
                                color = NothingColors.TextMuted,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }

            if (data.relatedLoading && data.relatedItems.isEmpty()) {
                items(3, contentType = { "skeleton" }) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) { NothingSkeletonCard() }
                }
            } else {
                items(data.relatedItems, key = { it.id }, contentType = { "video_card" }) { rel ->
                    val relKey = WatchHistoryManager.canonicalKey(rel.url)
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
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
                }
                if (data.relatedLoadingMore) {
                    item(contentType = "skeleton") {
                        Box(modifier = Modifier.padding(horizontal = 12.dp)) { NothingSkeletonCard() }
                    }
                }
            }
        } else if (data.relatedItems.isNotEmpty()) {
            item(key = "offline_more_header") {
                Text(
                    text = "Другие скачанные видео",
                    color = NothingColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                )
            }
            items(data.relatedItems, key = { "off_${it.id}" }, contentType = { "video_card" }) { rel ->
                val lp = android.net.Uri.parse(rel.url).path ?: rel.url.removePrefix("file://")
                val offProg = offlineProgressMap[lp]
                val progFrac = if (offProg != null && offProg.second > 1f) (offProg.first / offProg.second).coerceIn(0f, 1f) else 0f
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    NothingWatchedVideoCard(
                        title = rel.title,
                        channel = rel.channel,
                        meta = rel.metaText,
                        duration = rel.durationText,
                        thumbnailUrl = rel.thumbnailUrl,
                        avatarUrl = rel.avatarUrl,
                        isLive = false,
                        watchProgress = progFrac,
                        videoUrl = rel.url,
                        onClick = { actions.onSelectRelated(rel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun YtQuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val isYtRow = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(scaleDown = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (isYtRow) {
            Icon(icon, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(20.dp))
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NothingColors.SurfaceElevated)
            ) {
                Icon(icon, contentDescription = null, tint = NothingColors.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(subtitle, color = NothingColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun PlayerQuickMoreSheet(
    isLocalFile: Boolean,
    localFileUrl: String,
    queueCount: Int = 0,
    topMomentsCount: Int = 0,
    isDigestActive: Boolean = false,
    statsForNerdsEnabled: Boolean = false,
    onToggleStatsForNerds: () -> Unit = {},
    onOpenTranscriptSearch: () -> Unit = {},
    onOpenTopMoments: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onCaptureScreenshot: () -> Unit = {},
    onExportBanner: (String) -> Unit,
    onOpenDownload: () -> Unit,
    onToggleRuDub: () -> Unit,
    onOpenWatchParty: () -> Unit,
    onReloadStream: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val watchPartyState by WatchPartyManager.state.collectAsState()
    val hiddenIds by MenuCustomizationManager.hiddenPlayerItems.collectAsState()
    var editMode by remember { mutableStateOf(false) }
    val isYtMore = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"
    val isLight = NothingColors.isLightTheme
    val accent = NothingColors.Red
    val sheetFill = when {
        isYtMore && isLight -> Color.White
        isYtMore -> Color(0xFF212121)
        isLight -> NothingColors.Surface
        else -> Color(0xF612151C)
    }
    val sheetBorder = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .then(if (isYtMore) Modifier else Modifier.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 18.dp))
    ) {
        Surface(
            shape = if (isYtMore) RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp) else RoundedCornerShape(22.dp),
            color = sheetFill,
            border = if (isYtMore || !isLight) null else BorderStroke(0.7.dp, NothingColors.BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 380f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 6.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (isLight) Color(0xFFBEBECA) else Color(0x4DFFFFFF))
                        .clickable(onClick = onDismiss)
                )
                if (!isYtMore) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (editMode) "Настройка меню" else "Действия",
                        color = NothingColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (editMode && hiddenIds.isNotEmpty()) {
                            Text(
                                text = "Сброс",
                                color = NothingColors.TextSecondary,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { MenuCustomizationManager.resetPlayerMenu() }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (editMode) Color(0x2830D158) else NothingColors.SurfaceElevated)
                                .border(0.75.dp, if (editMode) Color(0xFF30D158) else NothingColors.Border, CircleShape)
                                .bounceClickable(scaleDown = 0.94f) { editMode = !editMode }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Tune,
                                contentDescription = "Настроить",
                                tint = if (editMode) Color(0xFF30D158) else NothingColors.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (editMode) "Готово" else "Настроить",
                                color = if (editMode) Color(0xFF30D158) else NothingColors.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isYtMore) Modifier.navigationBarsPadding() else Modifier)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (editMode) {
                        MenuCustomizationManager.playerMenuCatalog.forEach { def ->
                            val visible = def.id !in hiddenIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        NothingHaptics.tick()
                                        MenuCustomizationManager.togglePlayerItem(def.id)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(def.title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                                    Text(def.subtitle, color = NothingColors.TextSecondary, fontSize = 11.sp)
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = {
                                        NothingHaptics.tick()
                                        MenuCustomizationManager.togglePlayerItem(def.id)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF30D158))
                                )
                            }
                        }
                    } else {
                        var renderedAny = false
                        if (!isLocalFile && "transcript_search" !in hiddenIds) {
                            renderedAny = true
                            YtQuickActionRow(Icons.Rounded.Search, "Поиск слов в видео", "Найти момент по субтитрам") {
                                onDismiss()
                                onOpenTranscriptSearch()
                            }
                        }
                        if (!isLocalFile && topMomentsCount > 0 && "top_moments" !in hiddenIds) {
                            renderedAny = true
                            YtQuickActionRow(
                                Icons.Rounded.Whatshot,
                                if (isDigestActive) "Топ-моменты (Дайджест активен)" else "Топ-моменты ($topMomentsCount)",
                                "Прыжок по пикам и режим Дайджеста"
                            ) {
                                onDismiss()
                                onOpenTopMoments()
                            }
                        }
                        if ("screenshot" !in hiddenIds) {
                            renderedAny = true
                            YtQuickActionRow(Icons.Rounded.CameraAlt, "Скриншот чистого кадра", "Pictures/NothingTube") {
                                onDismiss()
                                onCaptureScreenshot()
                            }
                        }
                        if ("queue" !in hiddenIds) {
                            renderedAny = true
                            YtQuickActionRow(
                                Icons.Rounded.QueueMusic,
                                if (queueCount > 0) "Очередь воспроизведения ($queueCount)" else "Очередь воспроизведения",
                                if (queueCount > 0) "Порядок следующих видео" else "Добавляй ролики через ⋮"
                            ) {
                                onDismiss()
                                onOpenQueue()
                            }
                        }
                        if (isLocalFile) {
                            renderedAny = true
                            YtQuickActionRow(Icons.Rounded.Download, "Сохранить в Галерею", "Movies/NothingTube") {
                                onDismiss()
                                val localPath = android.net.Uri.parse(localFileUrl).path ?: localFileUrl.removePrefix("file://")
                                scope.launch {
                                    val res = com.nothingtube.app.data.VideoDownloadManager.exportToGallery(context, localPath)
                                    onExportBanner(res)
                                }
                            }
                        } else {
                            if ("download" !in hiddenIds) {
                                renderedAny = true
                                YtQuickActionRow(Icons.Rounded.Download, "Скачать", "") {
                                    onDismiss()
                                    onOpenDownload()
                                }
                            }
                            if ("audio_track" !in hiddenIds) {
                                renderedAny = true
                                YtQuickActionRow(Icons.Rounded.Translate, "Звуковая дорожка", "") {
                                    onDismiss()
                                    onToggleRuDub()
                                }
                            }
                            if ("watch_party" !in hiddenIds) {
                                renderedAny = true
                                YtQuickActionRow(
                                    Icons.Rounded.Groups,
                                    if (watchPartyState.isActive) "Смотреть вместе (${watchPartyState.memberCount})" else "Смотреть вместе",
                                    ""
                                ) {
                                    onDismiss()
                                    onOpenWatchParty()
                                }
                            }
                        }
                        if ("stats_nerds" !in hiddenIds) {
                            renderedAny = true
                            YtQuickActionRow(
                                Icons.Rounded.Speed,
                                if (statsForNerdsEnabled) "Скрыть Stats for Nerds" else "Статистика (Stats for Nerds)",
                                "Кодек, битрейт, буфер и тест кодеков"
                            ) {
                                onDismiss()
                                onToggleStatsForNerds()
                            }
                        }
                        if (!isLocalFile && "reload" !in hiddenIds) {
                            renderedAny = true
                            YtQuickActionRow(Icons.Rounded.Refresh, "Обновить поток", "") {
                                onDismiss()
                                onReloadStream()
                            }
                        }
                        if (!renderedAny) {
                            Text(
                                text = "Все пункты скрыты — нажми «Настроить» сверху, чтобы вернуть нужные.",
                                color = NothingColors.TextSecondary,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlaybackQueueOverlaySheet(
    queue: List<VideoCardItem>,
    onPlayItem: (Int, VideoCardItem) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = NothingColors.isLightTheme
    val accent = NothingColors.Red
    val sheetFill = if (isLight) NothingColors.Surface else Color(0xF5121219)
    val sheetBorder = androidx.compose.ui.graphics.Brush.verticalGradient(
        listOf(accent.copy(alpha = 0.55f), if (isLight) NothingColors.Border else Color(0x1EFFFFFF))
    )
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 18.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = sheetFill,
            border = BorderStroke(1.dp, sheetBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "Очередь (${queue.size})",
                        color = NothingColors.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (queue.isNotEmpty()) {
                            Text(
                                text = "Очистить",
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable(onClick = onClearQueue).padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(NothingColors.SurfaceElevated).clickable(onClick = onDismiss)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NothingColors.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (queue.isEmpty()) {
                    Text(
                        text = "Очередь пуста. Нажми ⋮ или удержи любую карточку в ленте -> «Играть след.» или «В очередь».",
                        color = NothingColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(queue, key = { _, it -> "pq_${it.url}" }) { idx, item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(0.75.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                    .clickable { onPlayItem(idx, item) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, color = NothingColors.White, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.channel, color = NothingColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (idx > 0) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Выше",
                                        tint = NothingColors.TextSecondary,
                                        modifier = Modifier.size(20.dp).clickable { onMoveItem(idx, idx - 1) }
                                    )
                                }
                                if (idx < queue.lastIndex) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Ниже",
                                        tint = NothingColors.TextSecondary,
                                        modifier = Modifier.size(20.dp).clickable { onMoveItem(idx, idx + 1) }
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp).clickable { onRemoveItem(idx) }
                                )
                            }
                        }
                    }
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
            description = state.resolvedDescription.ifBlank { "Описание отсутствует" },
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
            -1 -> "СОН: КОНЕЦ ВИДЕО"
            10 -> "СОН: 10 МИН"
            15 -> "СОН: 15 МИН"
            30 -> "СОН: 30 МИН"
            45 -> "СОН: 45 МИН"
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
