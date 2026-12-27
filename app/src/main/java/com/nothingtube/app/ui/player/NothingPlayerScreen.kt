package com.nothingtube.app.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.net.Uri
import android.app.KeyguardManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.nothingtube.app.MainActivity
import com.nothingtube.app.R
import com.nothingtube.app.data.AppSettings
import com.nothingtube.app.data.DisplayRefreshManager
import com.nothingtube.app.data.BackgroundAudioService
import com.nothingtube.app.data.CommentItem
import com.nothingtube.app.data.InnerTubeFallback
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.SponsorBlockApi
import com.nothingtube.app.data.SponsorSegment
import com.nothingtube.app.data.StreamDetails
import com.nothingtube.app.data.SubtitleOption
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.VideoDownloadManager
import com.nothingtube.app.data.VideoQualityOption
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoChapter
import com.nothingtube.app.data.VideoRuMeta
import com.nothingtube.app.data.findCurrentChapter
import com.nothingtube.app.data.parseChaptersFromDescription
import com.nothingtube.app.data.parseStoryboardSpec
import com.nothingtube.app.data.GoogleSyncApi
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.data.YouTubeAccountApi
import com.nothingtube.app.data.YouTubeAuthManager
import com.nothingtube.app.data.YouTubeInteractionsApi
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.components.NothingPillTag
import com.nothingtube.app.ui.components.NothingSkeletonCard
import com.nothingtube.app.ui.components.NothingVideoCard
import com.nothingtube.app.ui.components.NothingWatchedVideoCard
import com.nothingtube.app.ui.components.LiquidGlassFloatingNavBar
import com.nothingtube.app.ui.components.buildOrderedNavItems
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.components.nothingDotGrid
import com.nothingtube.app.ui.components.pressScale
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page
import java.io.File

private val SponsorGreen = Color(0xFF30D158)
private val PlayerRichTextRegex = Regex("((?:https?://|www\\.)[^\\s<>()]+)|(?<!\\d)(\\d{1,2}:\\d{2}(?::\\d{2})?)(?!\\d)")

@OptIn(UnstableApi::class)
private class YouTubeChunkedDataSource(
    private val upstream: DataSource
) : DataSource {
    private var activeUri: Uri? = null
    private var baseUrl: String = ""
    private var chunked: Boolean = false
    private var upstreamOpen: Boolean = false
    private var currentPos: Long = 0L
    private var endPos: Long = 0L
    private var chunkOpen: Boolean = false
    private var chunkBytesRead: Long = 0L
    private var chunkIndex: Int = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        closeInternal()
        val uri = dataSpec.uri
        activeUri = uri
        val rawUrl = uri.toString()
        val clen = extractClen(rawUrl)
        val shouldChunk = clen > 0L &&
            rawUrl.contains("googlevideo.com", ignoreCase = true) &&
            !rawUrl.contains("m3u8", ignoreCase = true) &&
            !rawUrl.contains("/hls", ignoreCase = true) &&
            !rawUrl.contains("seg.ts", ignoreCase = true) &&
            !rawUrl.contains("/sq/", ignoreCase = true) &&
            !rawUrl.contains("&range=", ignoreCase = true) &&
            !rawUrl.contains("?range=", ignoreCase = true)

        if (!shouldChunk) {
            chunked = false
            val res = upstream.open(dataSpec)
            upstreamOpen = true
            return res
        }

        val start = dataSpec.position.coerceAtLeast(0L)
        if (start >= clen) {
            chunked = true
            currentPos = clen
            endPos = clen
            return 0L
        }
        val targetEnd = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            minOf(start + dataSpec.length, clen)
        } else {
            clen
        }
        baseUrl = rawUrl
        currentPos = start
        endPos = targetEnd
        chunkIndex = 0
        chunked = true

        return try {
            openNextChunk()
            endPos - start
        } catch (_: Throwable) {
            closeInternal()
            chunked = false
            val res = upstream.open(dataSpec)
            upstreamOpen = true
            res
        }
    }

    private fun openNextChunk(): Boolean {
        closeChunk()
        if (currentPos >= endPos) return false
        val step = when (chunkIndex) {
            0 -> 384L * 1024L
            1 -> 1_536L * 1024L
            else -> 4L * 1024L * 1024L
        }
        val chunkEnd = minOf(currentPos + step - 1L, endPos - 1L)
        if (chunkEnd < currentPos) return false
        val sep = if (baseUrl.contains("?")) "&" else "?"
        val chunkUri = Uri.parse("${baseUrl}${sep}range=$currentPos-$chunkEnd")
        val spec = DataSpec.Builder().setUri(chunkUri).build()
        upstream.open(spec)
        chunkOpen = true
        chunkBytesRead = 0L
        chunkIndex++
        return true
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!chunked) return upstream.read(buffer, offset, length)
        while (true) {
            val rem = endPos - currentPos
            if (rem <= 0L) return C.RESULT_END_OF_INPUT
            if (!chunkOpen && !openNextChunk()) return C.RESULT_END_OF_INPUT
            val toRead = minOf(length.toLong(), rem).toInt()
            val n = upstream.read(buffer, offset, toRead)
            if (n == C.RESULT_END_OF_INPUT) {
                val hadBytes = chunkBytesRead > 0L
                closeChunk()
                if (!hadBytes) return C.RESULT_END_OF_INPUT
            } else if (n > 0) {
                currentPos += n
                chunkBytesRead += n
                return n
            } else {
                return 0
            }
        }
    }

    override fun getUri(): Uri? = activeUri ?: upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeInternal()
        activeUri = null
    }

    private fun closeChunk() {
        if (chunkOpen) {
            chunkOpen = false
            try { upstream.close() } catch (_: Throwable) {}
        }
    }

    private fun closeInternal() {
        if (chunked) {
            closeChunk()
        } else if (upstreamOpen) {
            upstreamOpen = false
            try { upstream.close() } catch (_: Throwable) {}
        }
        chunked = false
        chunkBytesRead = 0L
    }

    private fun extractClen(url: String): Long {
        val idx = url.indexOf("clen=")
        if (idx < 0) return -1L
        val start = idx + 5
        var end = start
        while (end < url.length && url[end].isDigit()) end++
        if (end <= start) return -1L
        return url.substring(start, end).toLongOrNull() ?: -1L
    }
}

private data class SettingsQualityEntry(
    val id: String,
    val label: String
)

@Composable
private fun TimelineHeatmapWave(
    points: List<Float>,
    progressFraction: Float,
    isDragging: Boolean,
    modifier: Modifier = Modifier
) {
    val waveHeight by animateDpAsState(
        targetValue = if (isDragging) 24.dp else 15.dp,
        animationSpec = tween(180),
        label = "heatmapHeight"
    )
    Canvas(modifier = modifier.height(waveHeight)) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val maxVal = (points.maxOrNull() ?: 1f).coerceAtLeast(0.15f)
        val stepX = w / (points.size - 1).toFloat()
        val padPx = 1.5.dp.toPx()
        val usableH = (h - padPx * 2f).coerceAtLeast(1f)

        val xs = FloatArray(points.size) { i -> i * stepX }
        val ys = FloatArray(points.size) { i ->
            val norm = (points[i] / maxVal).coerceIn(0f, 1f)
            h - (norm * usableH) - padPx
        }

        val strokePath = androidx.compose.ui.graphics.Path().apply {
            moveTo(xs[0], ys[0])
            for (i in 0 until points.size - 1) {
                val midX = (xs[i] + xs[i + 1]) * 0.5f
                cubicTo(midX, ys[i], midX, ys[i + 1], xs[i + 1], ys[i + 1])
            }
        }
        val fillPath = androidx.compose.ui.graphics.Path().apply {
            addPath(strokePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        val p = progressFraction.coerceIn(0.001f, 0.998f)
        val pNext = (p + 0.001f).coerceAtMost(1f)
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x52FFFFFF), Color(0x08FFFFFF))
            )
        )
        drawPath(
            path = fillPath,
            brush = Brush.horizontalGradient(
                0f to NothingColors.Red.copy(alpha = 0.34f),
                p to NothingColors.Red.copy(alpha = 0.34f),
                pNext to Color.Transparent,
                1f to Color.Transparent
            )
        )
        drawPath(
            path = strokePath,
            brush = Brush.horizontalGradient(
                0f to NothingColors.Red.copy(alpha = 0.92f),
                p to NothingColors.Red.copy(alpha = 0.92f),
                pNext to Color(0x8CFFFFFF),
                1f to Color(0x8CFFFFFF)
            ),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.3.dp.toPx())
        )
    }
}

@Composable
internal fun VideoLikeDislikePill(
    likeLabel: String,
    dislikeLabel: String,
    likesCount: Long,
    dislikesCount: Long,
    videoReaction: Int,
    onLike: () -> Unit,
    onDislike: () -> Unit
) {
    val hasRatio = likesCount >= 0L && dislikesCount >= 0L && (likesCount + dislikesCount) > 0L
    val likeFrac = if (hasRatio) {
        (likesCount.toFloat() / (likesCount + dislikesCount).toFloat()).coerceIn(0f, 1f)
    } else 1f

    val isYtPill = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"
    val pillFill = if (isYtPill) (if (NothingColors.isLightTheme) Color(0xFFF2F2F2) else Color(0xFF272727)) else if (NothingColors.isLightTheme) Color(0xFFF1F1F6) else Color(0xCC1E1E24)
    val pillBorder = if (isYtPill) Color.Transparent else if (NothingColors.isLightTheme) Color(0xFFE0E0EA) else Color(0x18FFFFFF)
    Column(
        modifier = Modifier
            .width(androidx.compose.foundation.layout.IntrinsicSize.Max)
            .clip(CircleShape)
            .background(pillFill)
            .border(
                0.75.dp,
                if (!isYtPill && videoReaction != 0) NothingColors.Red.copy(alpha = 0.7f) else pillBorder,
                CircleShape
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onLike)
                    .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = if (hasRatio) 6.dp else 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ThumbUp,
                    contentDescription = "Лайк",
                    tint = if (videoReaction == 1) NothingColors.Red else NothingColors.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = likeLabel,
                    color = if (videoReaction == 1) NothingColors.Red else NothingColors.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(NothingColors.Border)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onDislike)
                    .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = if (hasRatio) 6.dp else 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ThumbDown,
                    contentDescription = "Дизлайк",
                    tint = if (videoReaction == -1) NothingColors.Red else NothingColors.White,
                    modifier = Modifier.size(15.dp)
                )
                if (dislikeLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = dislikeLabel,
                        color = if (videoReaction == -1) NothingColors.Red else NothingColors.TextSecondary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }
        if (hasRatio && !isYtPill) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(NothingColors.Border)
            ) {
                if (likeFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(likeFrac.coerceIn(0.01f, 1f))
                            .height(2.5.dp)
                            .background(Color(0xFF30D158))
                    )
                }
                val disFrac = 1f - likeFrac
                if (disFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(disFrac.coerceIn(0.01f, 1f))
                            .height(2.5.dp)
                            .background(NothingColors.Red)
                    )
                }
            }
        }
    }
}

private data class PlayerHudConfig(
    val swipeGesturesEnabled: Boolean,
    val brightnessOnLeft: Boolean,
    val brightnessZonePercent: Int,
    val volumeZonePercent: Int,
    val gestureHudScale: Float,
    val hudButtonScale: Float,
    val hudShowCaptions: Boolean,
    val hudShowPrevNext: Boolean,
    val hudShowZoomBtn: Boolean,
    val hudShowMuteBtn: Boolean,
    val hudShowChapter: Boolean,
    val hudShowActionsRow: Boolean,
    val hudActionsAlign: String,
    val doubleTapSeekEnabled: Boolean,
    val doubleTapSeekSec: Int,
    val safeDoubleTapZone: Boolean,
    val holdSpeedEnabled: Boolean,
    val holdSpeedRate: Float,
    val pinchZoomEnabled: Boolean,
    val defaultZoomFill: Boolean
)

@Composable
private fun rememberPlayerHudConfig(): PlayerHudConfig {
    val swipeGesturesEnabled by AppSettings.swipeGesturesEnabled.collectAsState()
    val brightnessOnLeft by AppSettings.brightnessOnLeft.collectAsState()
    val brightnessZonePercent by AppSettings.brightnessZonePercent.collectAsState()
    val volumeZonePercent by AppSettings.volumeZonePercent.collectAsState()
    val gestureHudScale by AppSettings.gestureHudScale.collectAsState()
    val hudButtonScale by AppSettings.hudButtonScale.collectAsState()
    val hudShowCaptions by AppSettings.hudShowCaptions.collectAsState()
    val hudShowPrevNext by AppSettings.hudShowPrevNext.collectAsState()
    val hudShowZoomBtn by AppSettings.hudShowZoomBtn.collectAsState()
    val hudShowMuteBtn by AppSettings.hudShowMuteBtn.collectAsState()
    val hudShowChapter by AppSettings.hudShowChapter.collectAsState()
    val hudShowActionsRow by AppSettings.hudShowActionsRow.collectAsState()
    val hudActionsAlign by AppSettings.hudActionsAlign.collectAsState()
    val doubleTapSeekEnabled by AppSettings.doubleTapSeekEnabled.collectAsState()
    val doubleTapSeekSec by AppSettings.doubleTapSeekSec.collectAsState()
    val safeDoubleTapZone by AppSettings.safeDoubleTapZone.collectAsState()
    val holdSpeedEnabled by AppSettings.holdSpeedEnabled.collectAsState()
    val holdSpeedRate by AppSettings.holdSpeedRate.collectAsState()
    val pinchZoomEnabled by AppSettings.pinchZoomEnabled.collectAsState()
    val defaultZoomFill by AppSettings.defaultZoomFill.collectAsState()
    return PlayerHudConfig(
        swipeGesturesEnabled = swipeGesturesEnabled,
        brightnessOnLeft = brightnessOnLeft,
        brightnessZonePercent = brightnessZonePercent,
        volumeZonePercent = volumeZonePercent,
        gestureHudScale = gestureHudScale,
        hudButtonScale = hudButtonScale,
        hudShowCaptions = hudShowCaptions,
        hudShowPrevNext = hudShowPrevNext,
        hudShowZoomBtn = hudShowZoomBtn,
        hudShowMuteBtn = hudShowMuteBtn,
        hudShowChapter = hudShowChapter,
        hudShowActionsRow = hudShowActionsRow,
        hudActionsAlign = hudActionsAlign,
        doubleTapSeekEnabled = doubleTapSeekEnabled,
        doubleTapSeekSec = doubleTapSeekSec,
        safeDoubleTapZone = safeDoubleTapZone,
        holdSpeedEnabled = holdSpeedEnabled,
        holdSpeedRate = holdSpeedRate,
        pinchZoomEnabled = pinchZoomEnabled,
        defaultZoomFill = defaultZoomFill
    )
}

private fun buildExactQualityOptions(
    ruHeights: List<Int>?,
    directQualities: List<VideoQualityOption>?,
    webRealHeights: List<Int>,
    webAvailableQualities: List<String>,
    useMasterHls: Boolean,
    usingExo: Boolean,
    settingsQualityEntries: List<SettingsQualityEntry>
): List<Pair<String, String>> {
    val set = LinkedHashSet<Int>()
    ruHeights?.forEach { if (it >= 144) set.add(it) }
    webRealHeights.forEach { if (it >= 144) set.add(it) }
    directQualities?.forEach { if (it.height >= 144) set.add(it.height) }
    if (set.isEmpty()) {
        webAvailableQualities.forEach { code ->
            val h = when (code.lowercase(java.util.Locale.US)) {
                "highres", "hd2160" -> 2160
                "hd1440" -> 1440
                "hd1080" -> 1080
                "hd720" -> 720
                "large" -> 480
                "medium" -> 360
                "small" -> 240
                "tiny" -> 144
                else -> 0
            }
            if (h >= 144) set.add(h)
        }
    }
    val realHeights = set.sortedDescending()
    val realMaxH = realHeights.firstOrNull() ?: 0
    if (realHeights.isEmpty()) {
        return settingsQualityEntries.map { it.id to it.label }
    }
    fun fmtH(h: Int): String = when {
        h >= 2160 -> "4K (2160p)"
        h >= 1440 -> "2K (1440p)"
        else -> "${h}p"
    }
    fun codeForH(h: Int): String = when {
        h >= 2160 -> "hd2160"
        h >= 1440 -> "hd1440"
        h >= 1080 -> "hd1080"
        h >= 720 -> "hd720"
        h >= 480 -> "large"
        h >= 360 -> "medium"
        h >= 240 -> "small"
        else -> "tiny"
    }
    return when {
        useMasterHls -> buildList {
            add("0" to "Авто")
            realHeights.forEach { h -> add(h.toString() to fmtH(h)) }
        }
        usingExo -> settingsQualityEntries
            .filter { entry ->
                val eh = entry.id.replace("4K", "2160").replace("2K", "1440").filter { it.isDigit() }.toIntOrNull() ?: 0
                eh == 0 || eh <= realMaxH
            }
            .map { entry ->
                val lbl = when (entry.label) {
                    "2160P", "4K" -> "4K (2160p)"
                    "1440P", "2K" -> "2K (1440p)"
                    else -> entry.label
                }
                entry.id to lbl
            }
        else -> buildList {
            add("auto" to "Авто")
            val seenCodes = HashSet<String>()
            realHeights.forEach { h ->
                val c = codeForH(h)
                if (seenCodes.add(c)) add(c to fmtH(h))
            }
        }
    }
}

@Composable
private fun CompactMiniPlayerOverlay(
    title: String,
    curSec: Float,
    durSec: Float,
    miniControlsVisible: Boolean,
    currentlyPlaying: Boolean,
    isMutedNow: Boolean,
    canGoNext: Boolean,
    playbackRate: Float,
    onTapOverlay: () -> Unit,
    onCycleSize: () -> Unit,
    onCycleSpeed: () -> Unit,
    onClose: () -> Unit,
    onSeekBy: (Float) -> Unit,
    onNext: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onExpand: () -> Unit
) {
    val miniFrac = if (durSec > 1f) (curSec / durSec).coerceIn(0f, 1f) else 0f
    val rateText = if (playbackRate == 1f) "1X" else if (playbackRate % 1f == 0f) "${playbackRate.toInt()}X" else "${playbackRate}X"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapOverlay
            )
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = miniControlsVisible || !currentlyPlaying,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(210)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x9E000000), Color(0x44000000), Color(0xA6000000))
                        )
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(25.dp)
                            .clip(CircleShape)
                            .background(Color(0xB80E0E14))
                            .border(1.dp, Color(0x36FFFFFF), CircleShape)
                            .clickable(onClick = onCycleSize)
                    ) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = "Размер", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(25.dp)
                            .clip(CircleShape)
                            .background(Color(0xB80E0E14))
                            .border(1.dp, Color(0x36FFFFFF), CircleShape)
                            .clickable {
                                NothingHaptics.tick()
                                onClose()
                            }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xB80E0E14))
                            .border(1.dp, Color(0x30FFFFFF), CircleShape)
                            .clickable { onSeekBy(-10f) }
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "-10 сек", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xD80A0A10))
                            .border(1.2.dp, NothingColors.Red, CircleShape)
                            .clickable(onClick = onTogglePlay)
                    ) {
                        Icon(
                            imageVector = if (currentlyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (currentlyPlaying) "Пауза" else "Пуск",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xB80E0E14))
                            .border(1.dp, Color(0x30FFFFFF), CircleShape)
                            .clickable { onSeekBy(10f) }
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "+10 сек", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (canGoNext) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xB80E0E14))
                                .border(1.dp, Color(0x30FFFFFF), CircleShape)
                                .clickable(onClick = onNext)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Следующее", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, bottom = 7.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xB80E0E14))
                                .border(1.dp, if (isMutedNow) NothingColors.Red else Color(0x30FFFFFF), CircleShape)
                                .clickable(onClick = onToggleMute)
                        ) {
                            Icon(
                                imageVector = if (isMutedNow) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Звук",
                                tint = if (isMutedNow) NothingColors.Red else Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xB80E0E14))
                                .border(1.dp, if (playbackRate != 1f) NothingColors.Red else Color(0x30FFFFFF), CircleShape)
                                .clickable(onClick = onCycleSpeed)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(rateText, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(25.dp)
                            .clip(CircleShape)
                            .background(Color(0xB80E0E14))
                            .border(1.dp, Color(0x36FFFFFF), CircleShape)
                            .clickable {
                                NothingHaptics.tick()
                                onExpand()
                            }
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Развернуть", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.5.dp)
                .background(Color(0x44FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(miniFrac)
                    .height(2.5.dp)
                    .background(NothingColors.Red)
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun NothingPlayerScreen(
    initialVideo: VideoCardItem,
    initialStartSec: Float = 0f,
    fallbackVideos: List<VideoCardItem>,
    isLoggedIn: Boolean,
    canGoPrevious: Boolean = false,
    hasForwardHistory: Boolean = false,
    onPreviousVideo: (currentSec: Float) -> Unit = {},
    onNextVideo: (currentSec: Float, nextCandidate: VideoCardItem?) -> Unit = { _, _ -> },
    isMinimized: Boolean = false,
    isInPipMode: Boolean = false,
    expandSignal: Int = 0,
    onMinimize: () -> Unit = {},
    onExpand: () -> Unit = {},
    activeNavTab: String = "feed",
    onSelectNavTab: ((String) -> Unit)? = null,
    onOpenLogin: () -> Unit,
    onOpenChannel: (channelUrl: String?, channelName: String, avatarUrl: String?, sourceVideoUrl: String) -> Unit = { _, _, _, _ -> },
    onClose: () -> Unit,
    onSelectVideo: (VideoCardItem, currentSec: Float) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val rawInPip = rememberEffectivePipMode(isInPipMode)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isLocalFile = remember(initialVideo.url) { initialVideo.url.startsWith("file://") }
    val videoId = remember(initialVideo.url) { InnerTubeFallback.extractVideoId(initialVideo.url) }
    val savedOfflineFiles by VideoDownloadManager.savedFiles.collectAsState()
    val offlineLocalFile = remember(initialVideo.url, initialVideo.title, isLocalFile, savedOfflineFiles) {
        if (isLocalFile) null else VideoDownloadManager.findOfflineVideoFile(initialVideo.url, initialVideo.title)
    }
    val hasOfflineCopy = offlineLocalFile != null && offlineLocalFile.exists()
    val playFromLocal = isLocalFile || hasOfflineCopy
    val appCfg = rememberPlayerAppSettings()
    val hudCfg = rememberPlayerHudConfig()
    var showPlayerGestureDialog by remember { mutableStateOf(false) }
    var showPlayerCustomizerDialog by remember { mutableStateOf(false) }
    var miniOffsetX by remember { mutableStateOf(0f) }
    var miniOffsetY by remember { mutableStateOf(0f) }
    var miniWidthDp by remember { mutableStateOf(216f) }
    var isMiniDragging by remember { mutableStateOf(false) }
    var miniDismissing by remember(initialVideo.url, isMinimized) { mutableStateOf(false) }
    var pipBoundsRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
    var miniControlsVisible by remember(initialVideo.url) { mutableStateOf(false) }
    var miniTouchNonce by remember(initialVideo.url) { mutableStateOf(0) }
    var isSpeedBoost by remember(initialVideo.url) { mutableStateOf(false) }
    var showChaptersSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var showMoreVideosDrawer by remember(initialVideo.url) { mutableStateOf(false) }
    var scrubDragging by remember(initialVideo.url) { mutableStateOf(false) }
    var scrubSec by remember(initialVideo.url) { mutableStateOf(0f) }
    var scrubFraction by remember(initialVideo.url) { mutableStateOf(0f) }
    var gestureLabel by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    var gestureFraction by remember(initialVideo.url) { mutableStateOf(0f) }
    var gestureIsBrightness by remember(initialVideo.url) { mutableStateOf(true) }
    val handleCollapse: () -> Unit = {
        NothingHaptics.tick()
        if (appCfg.miniPlayerEnabled) {
            onMinimize()
        } else {
            onClose()
        }
    }
    val configuration = LocalConfiguration.current
    val screenOrientation = configuration.orientation
    val isPipSizedWindow = configuration.screenWidthDp <= 380 && configuration.screenHeightDp <= 360
    val inPip = rawInPip || (appCfg.pipEnabled && !isMinimized && isPipSizedWindow)

    var sponsorSegments by remember(initialVideo.url) { mutableStateOf<List<SponsorSegment>>(emptyList()) }
    var skippedSponsorIds by remember(initialVideo.url) { mutableStateOf<Set<String>>(emptySet()) }
    var sponsorToast by remember(initialVideo.url) { mutableStateOf<String?>(null) }

    val cached = remember(initialVideo.url) { YouTubeRepository.getCachedStream(initialVideo.url) }
    val startWebFast = remember(initialVideo.url, playFromLocal) {
        !playFromLocal && (com.nothingtube.app.data.DevModeManager.forceWebPlayer.value || (cached == null && YouTubeRepository.shouldStartWebImmediately()))
    }
    var directDetails by remember(initialVideo.url) { mutableStateOf<StreamDetails?>(cached) }
    var directLoading by remember(initialVideo.url, playFromLocal) { mutableStateOf(!playFromLocal && cached == null) }
    var directError by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    var useWebFallback by remember(initialVideo.url) { mutableStateOf(startWebFast) }

    val initialNetPrefHeight = AppSettings.getPreferredQualityHeight(context)
    var hlsTargetHeight by remember(initialVideo.url) { mutableStateOf(initialNetPrefHeight) }
    var isAutoQualityMode by remember(initialVideo.url) { mutableStateOf(initialNetPrefHeight == 0) }
    var pendingDirectQuality by remember(initialVideo.url) { mutableStateOf<VideoQualityOption?>(null) }
    var seamlessSwitchInProgress by remember(initialVideo.url) { mutableStateOf(false) }
    var awaitingSwapFrame by remember(initialVideo.url) { mutableStateOf(false) }
    var exoRenderedFrameNonce by remember(initialVideo.url) { mutableStateOf(0) }
    var swapFreezeFrame by remember(initialVideo.url) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var qualitySwitchToast by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    var recentBufferingStalls by remember(initialVideo.url) { mutableStateOf(0) }
    var lastAutoSwitchAtMs by remember(initialVideo.url) { mutableStateOf(0L) }
    var selectedDirectQuality by remember(initialVideo.url) {
        val vidsAll = cached?.qualities?.filter { it.height >= 144 }.orEmpty()
        val vids = vidsAll.filter { !it.isHls }.ifEmpty { vidsAll }
        val targetH = if (initialNetPrefHeight > 0) initialNetPrefHeight else if (AppSettings.isWifiConnected(context)) 1080 else 720
        mutableStateOf(vids.firstOrNull { it.height <= targetH } ?: vids.lastOrNull() ?: vids.firstOrNull())
    }
    var selectedDirectSubtitle by remember(initialVideo.url) { mutableStateOf<SubtitleOption?>(null) }
    var lastPlayedUrl by remember { mutableStateOf<String?>(null) }
    var nativeErrorCount by remember(initialVideo.url) { mutableStateOf(0) }
    var forceSkipHls by remember(initialVideo.url) { mutableStateOf(false) }
    var retriedAfter403 by remember(initialVideo.url) { mutableStateOf(false) }

    val webController = remember(initialVideo.url) { NothingEngineController() }
    var webState by remember(initialVideo.url) { mutableStateOf(WebPlayerState()) }
    var webHadReady by remember(initialVideo.url) { mutableStateOf(false) }
    var captionsEnabled by remember(initialVideo.url) { mutableStateOf(AppSettings.captionsDefaultEnabled.value) }
    var playbackRate by remember(initialVideo.url) { mutableStateOf(1f) }
    var selectedWebQuality by remember(initialVideo.url) { mutableStateOf("auto") }
    var controlsVisible by remember(initialVideo.url) { mutableStateOf(false) }
    var hudTouchNonce by remember(initialVideo.url) { mutableStateOf(0) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isZoomFill by remember { mutableStateOf(false) }
    var isScreenLocked by remember(initialVideo.url) { mutableStateOf(false) }
    var showSettingsSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var settingsSubPage by remember(initialVideo.url) { mutableStateOf("main") }
    var showMoreMenuSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var showQueueSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var showTranscriptSearchSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var showPeaksSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var showStatsForNerds by remember(initialVideo.url) { mutableStateOf(AppSettings.statsForNerdsDefault.value) }
    var showCodecTestDialog by remember { mutableStateOf(false) }
    var statsSnapshot by remember(initialVideo.url) { mutableStateOf<com.nothingtube.app.data.StatsForNerdsSnapshot?>(null) }
    var isDigestMode by remember(initialVideo.url) { mutableStateOf(false) }
    var digestPeakIndex by remember(initialVideo.url) { mutableStateOf(0) }
    var digestRemainingSec by remember(initialVideo.url) { mutableStateOf(18) }
    val playbackQueue by com.nothingtube.app.data.PlaybackQueueManager.queue.collectAsState()
    var exoEndedNonce by remember(initialVideo.url) { mutableStateOf(0) }

    var webExtractedQualities by remember(initialVideo.url) { mutableStateOf<List<VideoQualityOption>>(emptyList()) }
    var webDescription by remember(initialVideo.url) { mutableStateOf("") }
    var webChannelId by remember(initialVideo.url) { mutableStateOf("") }
    var sniffedVideoUrl by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    var sniffedAudioUrl by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    var sniffedUa by remember(initialVideo.url) { mutableStateOf(NetworkClient.USER_AGENT) }

    var showDownloadDialog by remember(initialVideo.url) { mutableStateOf(false) }
    var extraDownloadQualities by remember(initialVideo.url) { mutableStateOf<List<VideoQualityOption>>(emptyList()) }
    var downloadQualitiesLoading by remember(initialVideo.url) { mutableStateOf(false) }
    var downloadFetchNonce by remember(initialVideo.url) { mutableStateOf(0) }
    var showCommentsSheet by remember(initialVideo.url) { mutableStateOf(false) }
    var showWatchPartySheet by remember(initialVideo.url) { mutableStateOf(false) }
    var isRoadMode by remember(initialVideo.url) { mutableStateOf(false) }
    var sleepMinutes by remember(initialVideo.url) { mutableStateOf(0) }
    var sleepEndMs by remember(initialVideo.url) { mutableStateOf(0L) }
    var descriptionExpanded by remember(initialVideo.url) { mutableStateOf(false) }
    var downloadBanner by remember(initialVideo.url) { mutableStateOf<String?>(null) }

    val videoReactionKey = videoId ?: initialVideo.url
    val allVideoReactions by WatchHistoryManager.videoReactions.collectAsState()
    val videoReaction = allVideoReactions[videoReactionKey] ?: 0
    val metaState = rememberPlayerMetaAndCommentsState(initialVideo.url, videoId, isLocalFile)
    var dismissDragPx by remember(initialVideo.url) { mutableStateOf(0f) }
    var streamReloadNonce by remember(initialVideo.url) { mutableStateOf(0) }

    var relatedItems by remember(initialVideo.url) { mutableStateOf<List<VideoCardItem>>(emptyList()) }
    var relatedContinuation by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    var relatedLoading by remember(initialVideo.url) { mutableStateOf(!isLocalFile) }
    var relatedLoadingMore by remember(initialVideo.url) { mutableStateOf(false) }
    var relatedInfiniteStep by remember(initialVideo.url) { mutableStateOf(0) }

    var effectiveStartSec by remember(initialVideo.url) { mutableStateOf(initialStartSec) }
    var seekHoldUntilMs by remember(initialVideo.url) { mutableStateOf(0L) }
    var exoIsPlaying by remember(initialVideo.url) { mutableStateOf(false) }
    var exoPositionSec by remember(initialVideo.url) { mutableStateOf(initialStartSec) }
    var exoDurationSec by remember(initialVideo.url) { mutableStateOf(0f) }
    var exoReady by remember(initialVideo.url) { mutableStateOf(false) }
    var exoFirstFrame by remember(initialVideo.url) { mutableStateOf(false) }
    var everRenderedFrame by remember(initialVideo.url) { mutableStateOf(false) }
    var exoBuffering by remember(initialVideo.url) { mutableStateOf(true) }
    var exoMuted by remember(initialVideo.url) { mutableStateOf(false) }
    var exoLiveHeight by remember(initialVideo.url) { mutableStateOf(0) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    val bandwidthMeter = remember {
        androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.Builder(context).build()
    }
    val exoPlayer = remember {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        val isLite = AppSettings.liteModeEnabled.value
        val fastLoadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (isLite) 10_000 else 15_000,
                if (isLite) 30_000 else 50_000,
                250,
                1_500
            )
            .setBackBuffer(if (isLite) 8_000 else 18_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context)
            .setBandwidthMeter(bandwidthMeter)
            .setLoadControl(fastLoadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                videoChangeFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
                setSeekParameters(SeekParameters.CLOSEST_SYNC)
                playWhenReady = true
            }
    }

    val nativeVideoQualities = remember(directDetails) {
        directDetails?.qualities?.filter { it.height >= 144 }.orEmpty()
    }
    val hasDirectNonHls = remember(nativeVideoQualities) {
        nativeVideoQualities.any { !it.isHls && it.height >= 360 }
    }
    val useMasterHls = !playFromLocal && !useWebFallback && !forceSkipHls && !hasDirectNonHls && !directDetails?.hlsUrl.isNullOrBlank()
    val curDirectDetails by rememberUpdatedState(directDetails)
    val curUseMasterHls by rememberUpdatedState(useMasterHls)
    val curSelectedDirectQ by rememberUpdatedState(selectedDirectQuality)
    val hasNativePlayable = useMasterHls || nativeVideoQualities.isNotEmpty()
    val usingExo = playFromLocal || (!useWebFallback && hasNativePlayable)
    val usingWeb = !playFromLocal && useWebFallback && !videoId.isNullOrBlank()

    fun applyFullscreenSystemBars(hidden: Boolean) {
        val win = activity?.window ?: return
        if (hidden) {
            WindowCompat.setDecorFitsSystemWindows(win, false)
            @Suppress("DEPRECATION")
            win.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                win.attributes = win.attributes.apply {
                    layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
            val controller = WindowCompat.getInsetsController(win, win.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                win.insetsController?.let { ic ->
                    ic.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    ic.hide(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.navigationBars())
                }
            } else {
                @Suppress("DEPRECATION")
                win.decorView.systemUiVisibility =
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                        android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
            win.decorView.post {
                WindowCompat.getInsetsController(win, win.decorView)
                    .hide(WindowInsetsCompat.Type.systemBars())
            }
        } else {
            @Suppress("DEPRECATION")
            win.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                win.attributes = win.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                }
            }
            WindowCompat.getInsetsController(win, win.decorView)
                .show(WindowInsetsCompat.Type.systemBars())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                win.insetsController?.show(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.navigationBars())
            }
        }
    }

    fun restartFromBeginning() {
        NothingHaptics.tick()
        effectiveStartSec = 0f
        exoPositionSec = 0f
        seekHoldUntilMs = android.os.SystemClock.elapsedRealtime() + 900L
        if (usingExo) {
            try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
            exoPlayer.seekTo(0L)
            exoPlayer.playWhenReady = true
            if (exoPlayer.playbackState == Player.STATE_IDLE) exoPlayer.prepare()
            exoPlayer.play()
        } else if (usingWeb) {
            webController.seekTo(0f)
        }
    }

    fun exitFullscreen() {
        isFullscreen = false
        showMoreVideosDrawer = false
        MainActivity.isPlayerFullscreenNow = false
        isZoomFill = false
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        applyFullscreenSystemBars(false)
    }

    LaunchedEffect(appCfg.targetFps, isFullscreen, exoFirstFrame, webHadReady, inPip) {
        if (!inPip) {
            activity?.let { DisplayRefreshManager.applyToActivity(it, appCfg.targetFps) }
        }
    }

    LaunchedEffect(isFullscreen) {
        MainActivity.isPlayerFullscreenNow = isFullscreen
        if (usingWeb) webController.protectRotation()
        val shouldResumeExo = usingExo && exoPlayer.playWhenReady
        if (isFullscreen) {
            isZoomFill = hudCfg.defaultZoomFill
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            applyFullscreenSystemBars(true)
        } else {
            exitFullscreen()
        }
        if (usingWeb) {
            delay(280L)
            webController.protectRotation()
        }
        if (usingExo) {
            delay(180L)
            playerViewRef?.let { pv ->
                if (pv.player !== exoPlayer) pv.player = exoPlayer
                pv.requestLayout()
            }
            if (shouldResumeExo) {
                if (exoPlayer.playbackState == Player.STATE_IDLE) exoPlayer.prepare()
                if (!exoPlayer.isPlaying) exoPlayer.play()
            }
        }
        if (isFullscreen && !inPip) {
            delay(260L)
            applyFullscreenSystemBars(true)
        }
    }

    LaunchedEffect(isFullscreen, inPip, controlsVisible, showSettingsSheet, showCommentsSheet, showWatchPartySheet, showMoreMenuSheet, showMoreVideosDrawer) {
        if (isFullscreen && !inPip && !showSettingsSheet && !showCommentsSheet && !showWatchPartySheet && !showMoreMenuSheet) {
            delay(140L)
            applyFullscreenSystemBars(true)
        }
    }

    LaunchedEffect(screenOrientation, isFullscreen, inPip) {
        if (!isFullscreen && !inPip && screenOrientation == Configuration.ORIENTATION_LANDSCAPE) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (isFullscreen && !inPip) {
            applyFullscreenSystemBars(true)
            delay(220L)
            applyFullscreenSystemBars(true)
        }
        if (usingWeb && webHadReady) {
            webController.protectRotation()
        } else if (usingExo && exoPlayer.playWhenReady && !exoPlayer.isPlaying) {
            delay(200L)
            exoPlayer.play()
        }
    }

    BackHandler(enabled = !isMinimized && !inPip) {
        when {
            isRoadMode -> isRoadMode = false
            showMoreVideosDrawer -> showMoreVideosDrawer = false
            showChaptersSheet -> showChaptersSheet = false
            descriptionExpanded -> descriptionExpanded = false
            showWatchPartySheet -> showWatchPartySheet = false
            showCommentsSheet -> showCommentsSheet = false
            showCodecTestDialog -> showCodecTestDialog = false
            showTranscriptSearchSheet -> showTranscriptSearchSheet = false
            showPeaksSheet -> showPeaksSheet = false
            showQueueSheet -> showQueueSheet = false
            showMoreMenuSheet -> showMoreMenuSheet = false
            showSettingsSheet -> showSettingsSheet = false
            showDownloadDialog -> showDownloadDialog = false
            isScreenLocked -> isScreenLocked = false
            isFullscreen -> exitFullscreen()
            else -> handleCollapse()
        }
    }

    DisposableEffect(exoPlayer, initialVideo.url) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                    exoReady = true
                    if (!awaitingSwapFrame) seamlessSwitchInProgress = false
                }
                if (playbackState == Player.STATE_BUFFERING && exoFirstFrame && !seamlessSwitchInProgress) {
                    recentBufferingStalls++
                }
                if (playbackState == Player.STATE_ENDED) {
                    exoEndedNonce++
                }
                exoBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onRenderedFirstFrame() {
                exoFirstFrame = true
                exoReady = true
                exoRenderedFrameNonce++
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    val prevH = exoLiveHeight
                    exoLiveHeight = videoSize.height
                    if (awaitingSwapFrame && videoSize.height != prevH) {
                        exoRenderedFrameNonce++
                    }
                    if (videoSize.width > 0) {
                        val ratio = videoSize.width.toFloat() / videoSize.height.toFloat()
                        if (ratio in 0.45f..2.35f) {
                            MainActivity.pipAspectRatio = android.util.Rational(videoSize.width, videoSize.height)
                        }
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                exoIsPlaying = isPlaying
            }

            override fun onPlayerError(error: PlaybackException) {
                var cause: Throwable? = error.cause
                var httpCode = -1
                var depth = 0
                while (cause != null && depth < 5) {
                    if (cause is HttpDataSource.InvalidResponseCodeException) {
                        httpCode = cause.responseCode
                        break
                    }
                    cause = cause.cause
                    depth++
                }
                val isExpiredHttp = httpCode == 403 || httpCode == 410
                val logTag = if (httpCode > 0) "${error.errorCodeName} (HTTP $httpCode)" else error.errorCodeName
                NetworkClient.log("EXO ERR: $logTag")
                if (!isLocalFile) {
                    val nonHlsVids = curDirectDetails?.qualities?.filter { it.height >= 144 && !it.isHls }.orEmpty()
                    if (curUseMasterHls && nonHlsVids.isNotEmpty()) {
                        NetworkClient.log("EXO HLS $logTag -> переход на MP4")
                        forceSkipHls = true
                        val curQ = curSelectedDirectQ
                        if (curQ == null || curQ.isHls) {
                            val prefH = AppSettings.getPreferredQualityHeight(context).let { if (it > 0) it else 720 }
                            selectedDirectQuality = nonHlsVids.firstOrNull { it.height <= prefH } ?: nonHlsVids.last()
                        }
                        return
                    }
                    if (isExpiredHttp && !retriedAfter403) {
                        retriedAfter403 = true
                        NetworkClient.log("EXO $logTag -> авто-обновление ссылки")
                        YouTubeRepository.invalidateStream(initialVideo.url)
                        directDetails = null
                        nativeErrorCount = 0
                        useWebFallback = false
                        exoFirstFrame = false
                        streamReloadNonce++
                        return
                    }
                    val curIdx = nonHlsVids.indexOfFirst { it.label == curSelectedDirectQ?.label }
                    val nextFallback = if (curIdx >= 0 && curIdx + 1 < nonHlsVids.size) nonHlsVids[curIdx + 1] else null
                    if (nativeErrorCount < 1 && nextFallback != null && !curUseMasterHls) {
                        nativeErrorCount++
                        selectedDirectQuality = nextFallback
                        return
                    }
                    com.nothingtube.app.data.CrashBugTracker.recordNonFatal("ExoPlayer", error, initialVideo.title)
                    if (!videoId.isNullOrBlank()) {
                        useWebFallback = true
                    }
                } else {
                    com.nothingtube.app.data.CrashBugTracker.recordNonFatal("ExoPlayer", error, initialVideo.title)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SeamlessQualityCache.clear()
            MainActivity.isVideoPlayingForPip = false
            BackgroundAudioService.stop(context)
            exitFullscreen()
            exoPlayer.release()
        }
    }

    LaunchedEffect(initialVideo.url, directLoading, directDetails, useWebFallback, playFromLocal) {
        if (!playFromLocal && directLoading && directDetails == null && !useWebFallback && !videoId.isNullOrBlank()) {
            delay(2_000L)
            if (directDetails == null && !useWebFallback) {
                NetworkClient.log("Быстрый старт: запуск WebView без ожидания")
                useWebFallback = true
            }
        }
    }

    LaunchedEffect(usingExo, useMasterHls, exoFirstFrame, directLoading, initialVideo.url, playFromLocal) {
        if (!playFromLocal && usingExo && !exoFirstFrame && !directLoading) {
            if (useMasterHls) {
                delay(4_200L)
                val nonHlsVids = curDirectDetails?.qualities?.filter { it.height >= 144 && !it.isHls }.orEmpty()
                if (!exoFirstFrame && nonHlsVids.isNotEmpty() && !forceSkipHls) {
                    NetworkClient.log("EXO HLS долго буферится — быстрый переход на MP4")
                    forceSkipHls = true
                    val prefH = AppSettings.getPreferredQualityHeight(context).let { if (it > 0) it else if (AppSettings.isWifiConnected(context)) 1080 else 720 }
                    selectedDirectQuality = nonHlsVids.firstOrNull { it.height <= prefH } ?: nonHlsVids.last()
                    return@LaunchedEffect
                }
            }
            delay(9_500L)
            if (!exoFirstFrame && exoPlayer.bufferedPosition > exoPlayer.currentPosition + 800L) {
                delay(3_500L)
            }
            if (!exoFirstFrame && !videoId.isNullOrBlank()) {
                NetworkClient.log("EXO нет кадра — резервный поток")
                useWebFallback = true
            }
        }
    }

    LaunchedEffect(videoId, appCfg.sbEnabled, appCfg.sbCategories) {
        skippedSponsorIds = emptySet()
        if (!isLocalFile && !videoId.isNullOrBlank() && appCfg.sbEnabled && appCfg.sbCategories.isNotEmpty()) {
            sponsorSegments = SponsorBlockApi.fetchSegments(videoId)
        } else {
            sponsorSegments = emptyList()
        }
    }

    LaunchedEffect(sponsorToast) {
        if (sponsorToast != null) {
            delay(2200L)
            sponsorToast = null
        }
    }

    LaunchedEffect(usingExo, exoIsPlaying, controlsVisible, scrubDragging, showStatsForNerds) {
        while (usingExo) {
            val nowElapsed = android.os.SystemClock.elapsedRealtime()
            val nextPos = (exoPlayer.currentPosition.coerceAtLeast(0L)) / 1000f
            val wpOn = com.nothingtube.app.data.WatchPartyManager.state.value.isActive
            val hudActive = controlsVisible || scrubDragging || showStatsForNerds || wpOn
            val minDelta = if (wpOn) 0.12f else if (hudActive) 0.2f else 0.45f
            if (!scrubDragging && nowElapsed >= seekHoldUntilMs && kotlin.math.abs(nextPos - exoPositionSec) >= minDelta) {
                exoPositionSec = nextPos
            }
            val d = exoPlayer.duration
            if (d > 0L && d != C.TIME_UNSET) {
                val nextDur = d / 1000f
                if (nextDur != exoDurationSec) exoDurationSec = nextDur
            }
            val pollMs = when {
                wpOn -> 200L
                !exoIsPlaying -> 850L
                appCfg.liteModeEnabled || isMinimized -> 600L
                hudActive -> 220L
                else -> 420L
            }
            delay(pollMs)
        }
    }

    val isQualitySwapping = seamlessSwitchInProgress || awaitingSwapFrame || swapFreezeFrame != null
    val isBufferingNow = if (usingExo) (exoBuffering && !isQualitySwapping) else webState.isBuffering
    val currentlyPlaying = if (usingExo) ((exoIsPlaying && !exoBuffering) || (isQualitySwapping && exoPlayer.playWhenReady)) else (webState.isPlaying && !webState.isBuffering)
    val a11yControlsOn by AppSettings.a11yControlsEnabled.collectAsState()
    val a11yHideSec by AppSettings.a11yHideDelaySec.collectAsState()
    LaunchedEffect(controlsVisible, currentlyPlaying, hudTouchNonce, showSettingsSheet, a11yControlsOn, a11yHideSec) {
        if (controlsVisible && currentlyPlaying && !showSettingsSheet) {
            if (a11yControlsOn && a11yHideSec <= 0) return@LaunchedEffect
            val hideMs = if (a11yControlsOn) (a11yHideSec.coerceAtLeast(3) * 1000L) else 3800L
            delay(hideMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(initialVideo.url, offlineLocalFile?.absolutePath) {
        if (playFromLocal) {
            try {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    .clearVideoSizeConstraints()
                    .build()
            } catch (_: Throwable) {
            }
            val file = if (isLocalFile) {
                val rawPath = Uri.parse(initialVideo.url).path ?: initialVideo.url.removePrefix("file://")
                File(rawPath)
            } else {
                offlineLocalFile
            }
            if (file != null && file.exists()) {
                val resumeMs = if (lastPlayedUrl == initialVideo.url && exoPlayer.currentPosition > 500L) {
                    exoPlayer.currentPosition
                } else {
                    (effectiveStartSec * 1000f).toLong().coerceAtLeast(0L)
                }
                lastPlayedUrl = initialVideo.url
                useWebFallback = false
                exoReady = false
                exoFirstFrame = false
                exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                exoPlayer.prepare()
                if (resumeMs > 500L) exoPlayer.seekTo(resumeMs)
                exoPlayer.setPlaybackSpeed(playbackRate)
                exoPlayer.volume = if (exoMuted) 0f else 1f
                exoPlayer.playWhenReady = true
                if (hasOfflineCopy) {
                    NetworkClient.log("Офлайн-режим: открыт локальный файл ${file.name}")
                }
            }
        }
    }

    LaunchedEffect(initialVideo.url, streamReloadNonce, isLoggedIn, hasOfflineCopy, showDownloadDialog) {
        if (isLocalFile) return@LaunchedEffect
        val force = streamReloadNonce > 0
        if (hasOfflineCopy && !force && !showDownloadDialog) {
            directLoading = false
            return@LaunchedEffect
        }
        if (!force && directDetails != null) {
            directLoading = false
            return@LaunchedEffect
        }
        if (!force && !showDownloadDialog && useWebFallback) {
            directLoading = false
            return@LaunchedEffect
        }
        directLoading = true
        directError = null
        if (force && !showDownloadDialog) {
            useWebFallback = false
            exoFirstFrame = false
        }
        try {
            val loaded = YouTubeRepository.loadStreamDetails(initialVideo.url, forceRefresh = force)
            directDetails = loaded
            if (AppSettings.captionsDefaultEnabled.value && selectedDirectSubtitle == null && loaded.subtitles.isNotEmpty()) {
                selectedDirectSubtitle = loaded.subtitles.firstOrNull { it.languageTag.startsWith("ru", true) }
                    ?: loaded.subtitles.first()
            }
            val vidsAll = loaded.qualities.filter { it.height >= 144 }
            val vids = vidsAll.filter { !it.isHls }.ifEmpty { vidsAll }
            val prefH = AppSettings.getPreferredQualityHeight(context)
            val targetH = if (prefH > 0) prefH else if (AppSettings.isWifiConnected(context)) 1080 else 720
            selectedDirectQuality = vids.firstOrNull { it.height <= targetH } ?: vids.lastOrNull() ?: vids.firstOrNull()
            val canPlayHls = !forceSkipHls && !loaded.hlsUrl.isNullOrBlank()
            if (!canPlayHls && vids.isEmpty() && !videoId.isNullOrBlank()) {
                useWebFallback = true
            } else if (useWebFallback && !webHadReady) {
                useWebFallback = false
            }
            if (relatedItems.isEmpty() && loaded.related.isNotEmpty()) {
                val curK = WatchHistoryManager.canonicalKey(initialVideo.url)
                relatedItems = loaded.related.filter { !it.isShort && WatchHistoryManager.canonicalKey(it.url) != curK }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            directError = t.message ?: "Потоки ограничены на текущем IP"
            if (!videoId.isNullOrBlank()) {
                useWebFallback = true
            }
        } finally {
            directLoading = false
        }
    }

    LaunchedEffect(qualitySwitchToast) {
        if (qualitySwitchToast != null) {
            delay(2_200L)
            qualitySwitchToast = null
        }
    }
    LaunchedEffect(exoRenderedFrameNonce) {
        if (exoRenderedFrameNonce > 0 && (awaitingSwapFrame || swapFreezeFrame != null || seamlessSwitchInProgress)) {
            var waited = 0L
            while (exoPlayer.playbackState != Player.STATE_READY && waited < 1_400L) {
                delay(40L)
                waited += 40L
            }
            delay(95L)
            swapFreezeFrame = null
            awaitingSwapFrame = false
            seamlessSwitchInProgress = false
            try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(swapFreezeFrame, awaitingSwapFrame) {
        if (swapFreezeFrame != null || awaitingSwapFrame) {
            delay(2_800L)
            swapFreezeFrame = null
            awaitingSwapFrame = false
            seamlessSwitchInProgress = false
            try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(pendingDirectQuality, initialVideo.url) {
        val target = pendingDirectQuality ?: return@LaunchedEffect
        if (playFromLocal || useWebFallback || useMasterHls) {
            pendingDirectQuality = null
            return@LaunchedEffect
        }
        if (selectedDirectQuality?.videoUrl == target.videoUrl) {
            pendingDirectQuality = null
            return@LaunchedEffect
        }
        if (!isAutoQualityMode) {
            qualitySwitchToast = "Подгрузка ${target.label}..."
        }
        val ok = preloadQualityForSeamlessSwap(
            context = context,
            quality = target,
            getCurrentPosMs = { exoPlayer.currentPosition.coerceAtLeast(0L) },
            createUpstream = { ua ->
                val hf = OkHttpDataSource.Factory(NetworkClient.streamingHttpClient).setUserAgent(ua)
                YouTubeChunkedDataSource(hf.createDataSource())
            }
        )
        if (pendingDirectQuality == target) {
            swapFreezeFrame = captureSwapFreezeFrameSync(playerViewRef) ?: captureSwapFreezeFrame(playerViewRef)
            seamlessSwitchInProgress = true
            awaitingSwapFrame = true
            selectedDirectQuality = target
            pendingDirectQuality = null
            qualitySwitchToast = when {
                isAutoQualityMode -> "Авто: ${target.label}"
                ok -> "Качество: ${target.label}"
                else -> "Переключено на ${target.label}"
            }
            delay(12_000L)
            SeamlessQualityCache.clearForOtherUrls(target.videoUrl, target.audioUrl)
        }
    }
    LaunchedEffect(isAutoQualityMode, usingExo, useMasterHls, playFromLocal, initialVideo.url, directDetails) {
        if (!isAutoQualityMode || !usingExo || useMasterHls || playFromLocal) return@LaunchedEffect
        val pool = directDetails?.qualities?.filter { it.height >= 144 && !it.isHls }.orEmpty()
        if (pool.size <= 1) return@LaunchedEffect
        delay(16_000L)
        while (true) {
            val now = android.os.SystemClock.elapsedRealtime()
            val playing = exoPlayer.isPlaying && !exoBuffering && !seamlessSwitchInProgress && pendingDirectQuality == null
            val bufAheadMs = (exoPlayer.bufferedPosition - exoPlayer.currentPosition).coerceAtLeast(0L)
            val cooldownOk = (now - lastAutoSwitchAtMs) >= 45_000L
            val stallForced = recentBufferingStalls >= 3 && (now - lastAutoSwitchAtMs) >= 20_000L
            if ((playing && cooldownOk) || (stallForced && pendingDirectQuality == null)) {
                val isWifi = AppSettings.isWifiConnected(context)
                val bps = bandwidthMeter.bitrateEstimate
                val cur = selectedDirectQuality
                val target = pickAutoTargetQuality(
                    qualities = pool,
                    bitrateBps = bps,
                    isWifi = isWifi,
                    currentQuality = cur,
                    recentStalls = recentBufferingStalls
                )
                if (target != null && cur != null && target.height != cur.height) {
                    val steppingUp = target.height > cur.height
                    val allowUp = steppingUp && recentBufferingStalls == 0 && bufAheadMs >= 10_000L && playing
                    val allowDown = !steppingUp && (stallForced || bufAheadMs < 2_500L)
                    if (allowUp || allowDown) {
                        lastAutoSwitchAtMs = now
                        recentBufferingStalls = 0
                        pendingDirectQuality = target
                    }
                } else if (recentBufferingStalls > 0 && playing && bufAheadMs >= 5_000L) {
                    recentBufferingStalls = 0
                }
            }
            delay(10_000L)
        }
    }
    LaunchedEffect(useMasterHls, hlsTargetHeight) {
        if (!useMasterHls) return@LaunchedEffect
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage("ru")
        if (hlsTargetHeight <= 0) {
            builder.clearVideoSizeConstraints()
            builder.setForceHighestSupportedBitrate(false)
        } else {
            builder.setMaxVideoSize(Int.MAX_VALUE, hlsTargetHeight)
            builder.setForceHighestSupportedBitrate(true)
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    val mp4QualityKey = if (useMasterHls) null else selectedDirectQuality
    LaunchedEffect(initialVideo.url, directDetails, mp4QualityKey, selectedDirectSubtitle, useWebFallback, playFromLocal, forceSkipHls) {
        if (playFromLocal) return@LaunchedEffect
        if (useWebFallback) {
            exoPlayer.pause()
            return@LaunchedEffect
        }
        val currentDetails = directDetails ?: return@LaunchedEffect
        val sameVideo = lastPlayedUrl == initialVideo.url
        val resumeMs = if (sameVideo) exoPlayer.currentPosition.coerceAtLeast(0L) else (effectiveStartSec * 1000f).toLong().coerceAtLeast(0L)
        val keepPlaying = if (sameVideo) exoPlayer.playWhenReady else true
        if (!sameVideo) {
            exoReady = false
            exoFirstFrame = false
            exoPositionSec = effectiveStartSec
            exoDurationSec = 0f
            exoLiveHeight = 0
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }

        val sources = ArrayList<MediaSource>()
        val hlsMaster = if (!useMasterHls) null else currentDetails.hlsUrl
        val ua = if (!hlsMaster.isNullOrBlank()) {
            currentDetails.streamUserAgent
        } else {
            mp4QualityKey?.userAgent ?: currentDetails.streamUserAgent
        }
        val httpFactory = OkHttpDataSource.Factory(NetworkClient.streamingHttpClient)
            .setUserAgent(ua)
            .setTransferListener(bandwidthMeter)
        val dataSourceFactory: DataSource.Factory = if (!hlsMaster.isNullOrBlank()) {
            httpFactory
        } else {
            DataSource.Factory {
                com.nothingtube.app.data.FastStartByteCache.wrapDataSource(
                    CachedMediaDataSource(YouTubeChunkedDataSource(httpFactory.createDataSource()), recordToCache = false)
                )
            }
        }

        if (!hlsMaster.isNullOrBlank()) {
            sources.add(
                HlsMediaSource.Factory(dataSourceFactory)
                    .setAllowChunklessPreparation(true)
                    .createMediaSource(MediaItem.fromUri(hlsMaster))
            )
        } else if (mp4QualityKey != null) {
            sources.add(
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(mp4QualityKey.videoUrl))
            )
            if (mp4QualityKey.isVideoOnly && !mp4QualityKey.audioUrl.isNullOrBlank()) {
                sources.add(
                    ProgressiveMediaSource.Factory(dataSourceFactory)
                        .createMediaSource(MediaItem.fromUri(mp4QualityKey.audioUrl))
                )
            }
        } else {
            if (!videoId.isNullOrBlank()) useWebFallback = true
            return@LaunchedEffect
        }

        val sub = selectedDirectSubtitle
        if (sub != null) {
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(sub.mimeType)
                .setLanguage(sub.languageTag)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            sources.add(
                SingleSampleMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(subConfig, C.TIME_UNSET)
            )
        }

        val finalSource = if (sources.size == 1) sources[0] else MergingMediaSource(*sources.toTypedArray())
        if (sameVideo && swapFreezeFrame == null && exoFirstFrame) {
            swapFreezeFrame = captureSwapFreezeFrameSync(playerViewRef) ?: captureSwapFreezeFrame(playerViewRef)
        }
        lastPlayedUrl = initialVideo.url
        try {
            val tsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                .setPreferredAudioLanguage("ru")
            if (!hlsMaster.isNullOrBlank()) {
                if (hlsTargetHeight > 0) {
                    tsBuilder.setMaxVideoSize(Int.MAX_VALUE, hlsTargetHeight).setForceHighestSupportedBitrate(true)
                } else {
                    tsBuilder.clearVideoSizeConstraints().setForceHighestSupportedBitrate(false)
                }
            } else {
                tsBuilder.clearVideoSizeConstraints().setForceHighestSupportedBitrate(false)
            }
            exoPlayer.trackSelectionParameters = tsBuilder.build()
        } catch (_: Throwable) {
        }
        if (!sameVideo && appCfg.aiEnhanceMode != "off") {
            try {
                val initEffs = buildExoVideoEffects(appCfg.aiEnhanceMode, appCfg.aiEnhanceStrength)
                if (initEffs.isNotEmpty()) exoPlayer.setVideoEffects(initEffs)
            } catch (_: Throwable) {
            }
        }
        playerViewRef?.let { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer }
        val resumePlayNow = if (sameVideo) (keepPlaying || exoPlayer.isPlaying || seamlessSwitchInProgress) else true
        if (sameVideo) {
            awaitingSwapFrame = true
            seamlessSwitchInProgress = true
            try { exoPlayer.setSeekParameters(SeekParameters.PREVIOUS_SYNC) } catch (_: Throwable) {}
        } else {
            try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
        }
        if (resumeMs > 500L) {
            exoPlayer.setMediaSource(finalSource, resumeMs)
        } else {
            exoPlayer.setMediaSource(finalSource)
        }
        exoPlayer.prepare()
        exoPlayer.setPlaybackSpeed(playbackRate)
        exoPlayer.volume = if (exoMuted) 0f else 1f
        exoPlayer.playWhenReady = resumePlayNow
        if (resumePlayNow) exoPlayer.play()
    }

    LaunchedEffect(initialVideo.url, isLoggedIn) {
        if (isLocalFile) return@LaunchedEffect
        relatedLoading = true
        relatedContinuation = null
        var waitMs = 0L
        while (!exoFirstFrame && !webHadReady && waitMs < 2_600L) {
            delay(120L)
            waitMs += 120L
        }
        val curKey = WatchHistoryManager.canonicalKey(initialVideo.url)
        val watchedMap = WatchHistoryManager.buildProgressMap(WatchHistoryManager.history.value)
        fun rankRelated(raw: List<VideoCardItem>): List<VideoCardItem> {
            val seen = HashSet<String>()
            seen.add(curKey)
            val unique = raw.filter { !it.isShort && seen.add(WatchHistoryManager.canonicalKey(it.url)) }
            val fresh = ArrayList<VideoCardItem>()
            val watched = ArrayList<VideoCardItem>()
            for (v in unique) {
                val k = WatchHistoryManager.canonicalKey(v.url)
                if ((watchedMap[k] ?: 0f) >= 0.78f) watched.add(v) else fresh.add(v)
            }
            return fresh + watched
        }
        try {
            val nextPage = YouTubeAccountApi.fetchRelatedVideos(initialVideo.url)
            val fromApi = rankRelated(nextPage.items)
            if (fromApi.isNotEmpty()) {
                relatedItems = fromApi
                relatedContinuation = nextPage.continuation
            } else {
                val fromDetails = rankRelated(directDetails?.related.orEmpty())
                if (fromDetails.isNotEmpty()) {
                    relatedItems = fromDetails
                } else {
                    val topic = initialVideo.channel.takeIf { it.isNotBlank() && it != "YouTube" }
                        ?: initialVideo.title.split(" ").take(3).joinToString(" ")
                    val byTopic = try {
                        if (topic.isNotBlank()) rankRelated(YouTubeRepository.loadFeed(topic).items) else emptyList()
                    } catch (_: Throwable) {
                        emptyList()
                    }
                    relatedItems = if (byTopic.isNotEmpty()) byTopic else rankRelated(fallbackVideos)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            val fromDetails = rankRelated(directDetails?.related.orEmpty())
            relatedItems = if (fromDetails.isNotEmpty()) fromDetails else rankRelated(fallbackVideos)
        } finally {
            relatedLoading = false
        }
    }

    val shouldPrefetchRelated by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 2 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldPrefetchRelated, relatedContinuation, relatedLoading, relatedInfiniteStep) {
        if (isLocalFile) return@LaunchedEffect
        if (!shouldPrefetchRelated || relatedLoading || relatedLoadingMore) return@LaunchedEffect
        val token = relatedContinuation
        relatedLoadingMore = true
        try {
            val existingKeys = (relatedItems.map { WatchHistoryManager.canonicalKey(it.url) } +
                WatchHistoryManager.canonicalKey(initialVideo.url)).toHashSet()
            if (!token.isNullOrBlank()) {
                val more = YouTubeAccountApi.fetchRelatedVideos(initialVideo.url, token)
                val fresh = more.items.filter { existingKeys.add(WatchHistoryManager.canonicalKey(it.url)) }
                relatedItems = relatedItems + fresh
                relatedContinuation = more.continuation?.takeIf { it != token }
            } else {
                // Бесконечная подгрузка похожих и персональных рекомендаций, когда кончился токен YouTube
                val (extra, _) = GoogleSyncApi.fetchInfiniteRecommendations(
                    seenKeys = existingKeys,
                    step = relatedInfiniteStep,
                    category = "РЕКОМЕНДАЦИИ"
                )
                if (extra.isNotEmpty()) {
                    relatedItems = relatedItems + extra
                }
                relatedInfiniteStep++
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            relatedContinuation = null
            relatedInfiniteStep++
        } finally {
            relatedLoadingMore = false
        }
    }

    val downloadChoices: List<VideoQualityOption> = remember(
        directDetails,
        extraDownloadQualities,
        webExtractedQualities,
        sniffedVideoUrl,
        sniffedAudioUrl,
        sniffedUa
    ) {
        val map = LinkedHashMap<Int, VideoQualityOption>()
        fun addBest(q: VideoQualityOption) {
            val prev = map[q.height]
            if (prev == null) {
                map[q.height] = q
            } else if (prev.isHls && !q.isHls) {
                map[q.height] = q
            } else if (!prev.isMp4 && q.isMp4 && prev.isHls == q.isHls) {
                map[q.height] = q
            }
        }
        directDetails?.qualities?.forEach { addBest(it) }
        extraDownloadQualities.forEach { addBest(it) }
        webExtractedQualities.forEach { addBest(it) }
        if (map.isEmpty() && !sniffedVideoUrl.isNullOrBlank()) {
            addBest(
                VideoQualityOption(
                    label = formatQualityLabel(webState.currentQuality),
                    height = 720,
                    videoUrl = sniffedVideoUrl!!,
                    audioUrl = sniffedAudioUrl,
                    isVideoOnly = !sniffedAudioUrl.isNullOrBlank(),
                    isMp4 = true,
                    userAgent = sniffedUa
                )
            )
        }
        map.values.sortedByDescending { it.height }
    }
    LaunchedEffect(showDownloadDialog, initialVideo.url, downloadFetchNonce) {
        if (!showDownloadDialog || isLocalFile) return@LaunchedEffect
        val hasHdNow = (directDetails?.qualities.orEmpty() + extraDownloadQualities + webExtractedQualities)
            .any { it.height >= 720 }
        if (hasHdNow && downloadFetchNonce == 0) return@LaunchedEffect
        downloadQualitiesLoading = true
        try {
            val found = YouTubeRepository.loadDownloadQualities(initialVideo.url, forceRefresh = downloadFetchNonce > 0)
            if (found.isNotEmpty()) {
                extraDownloadQualities = found
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
        } finally {
            downloadQualitiesLoading = false
        }
    }

    val offlinePlaylist = remember(isLocalFile, savedOfflineFiles, initialVideo.url) {
        if (!isLocalFile) emptyList()
        else savedOfflineFiles.map { f ->
            val meta = VideoDownloadManager.getOfflineMeta(f.path)
            VideoCardItem(
                id = f.path,
                url = "file://${f.path}",
                title = meta?.title?.takeIf { it.isNotBlank() } ?: f.name,
                channel = meta?.channel?.takeIf { it.isNotBlank() } ?: "Офлайн-хранилище",
                avatarUrl = meta?.avatarUrl,
                thumbnailUrl = meta?.thumbnailUrl,
                durationText = f.sizeText,
                metaText = f.dateText,
                isLive = false,
                channelUrl = meta?.channelUrl
            )
        }.filter { it.url != initialVideo.url }
    }
    val nextCandidate = remember(playbackQueue, isLocalFile, offlinePlaylist, relatedItems, fallbackVideos, initialVideo.url) {
        playbackQueue.firstOrNull { it.url != initialVideo.url } ?: if (isLocalFile) {
            offlinePlaylist.firstOrNull()
        } else {
            relatedItems.firstOrNull { it.url != initialVideo.url }
                ?: fallbackVideos.firstOrNull { it.url != initialVideo.url }
        }
    }
    LaunchedEffect(exoEndedNonce) {
        if (exoEndedNonce > 0 && sleepMinutes != -1) {
            val wpNow = com.nothingtube.app.data.WatchPartyManager.state.value
            val nextFromWp = if (wpNow.isActive && com.nothingtube.app.data.WatchPartyManager.canControl(wpNow)) {
                com.nothingtube.app.data.WatchPartyManager.popNextFromRoomQueue()
            } else null
            val nextFromQ = nextFromWp ?: com.nothingtube.app.data.PlaybackQueueManager.popNext()
            val autoNext = nextFromQ ?: if (AppSettings.autoplayNextEnabled.value) nextCandidate else null
            if (autoNext != null) {
                if (nextFromWp != null) com.nothingtube.app.data.WatchPartyManager.pushVideoChange(nextFromWp)
                val endedSec = (exoPlayer.currentPosition.coerceAtLeast(0L) / 1000f)
                onSelectVideo(autoNext, endedSec)
            }
        }
    }
    val canGoNext = hasForwardHistory || nextCandidate != null
    var prefetchedNextUrl by remember(initialVideo.url) { mutableStateOf<String?>(null) }
    LaunchedEffect(nextCandidate?.url, exoPositionSec, exoDurationSec, isLocalFile) {
        val cand = nextCandidate ?: return@LaunchedEffect
        if (!isLocalFile && !cand.url.startsWith("file://") && exoDurationSec > 20f && (exoPositionSec >= exoDurationSec - 35f || exoPositionSec >= exoDurationSec * 0.65f) && prefetchedNextUrl != cand.url) {
            prefetchedNextUrl = cand.url
            YouTubeRepository.prefetchStreamAsync(cand.url)
        }
    }

    val resolvedTitle = metaState.ruMeta?.title?.takeIf { it.isNotBlank() }
        ?: directDetails?.title?.takeIf { it.isNotBlank() && it != "Без названия" }
        ?: initialVideo.title
    val resolvedChannel = metaState.ruMeta?.author?.takeIf { it.isNotBlank() }
        ?: directDetails?.channel?.takeIf { it.isNotBlank() && it != "YouTube" }
        ?: initialVideo.channel
    val resolvedDescription = metaState.ruMeta?.description?.takeIf { it.isNotBlank() }
        ?: directDetails?.description?.takeIf { it.isNotBlank() }
        ?: webDescription
    val resolvedChannelUrl = directDetails?.channelUrl
        ?.takeIf { it.isNotBlank() }
        ?: webChannelId.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/channel/$it" }
        ?: initialVideo.channelUrl?.takeIf { it.isNotBlank() }

    val webVidMatches = webState.videoId.isBlank() || webState.videoId == videoId
    if (webVidMatches && webState.isReady && !webState.isAd && webState.actualHeight > 0 && webState.currentSec > 0.01f) {
        webHadReady = true
    }
    var webBlackHealTried by remember(initialVideo.url) { mutableStateOf(false) }
    LaunchedEffect(usingWeb, webState.isPlaying, webState.actualHeight, webState.currentSec, webBlackHealTried) {
        if (usingWeb && !webBlackHealTried && !videoId.isNullOrBlank() && webState.actualHeight == 0 && (webState.isPlaying || webState.currentSec > 0.5f)) {
            delay(2_200L)
            if (usingWeb && webState.actualHeight == 0 && !webBlackHealTried) {
                webBlackHealTried = true
                NetworkClient.log("WebView чёрный кадр -> авто-перезагрузка поверхности")
                webHadReady = false
                everRenderedFrame = false
                webController.reload(videoId)
            }
        }
    }
    val isVideoReady = when {
        usingExo -> exoFirstFrame || (playFromLocal && exoReady)
        usingWeb -> webHadReady
        else -> false
    }
    if (isVideoReady && !everRenderedFrame) everRenderedFrame = true
    val showLoadingPoster = !isVideoReady && !everRenderedFrame
    var loadTimedOut by remember(initialVideo.url, streamReloadNonce) { mutableStateOf(false) }
    LaunchedEffect(showLoadingPoster, initialVideo.url, streamReloadNonce) {
        if (showLoadingPoster) {
            delay(15_000L)
            if (!isVideoReady && !everRenderedFrame) {
                loadTimedOut = true
            }
        } else {
            loadTimedOut = false
        }
    }
    val wpRoomState by com.nothingtube.app.data.WatchPartyManager.state.collectAsState()
    val isWpHostLocked = wpRoomState.isActive && !com.nothingtube.app.data.WatchPartyManager.canControl(wpRoomState)
    fun blockIfWpHostLocked(): Boolean {
        if (!isWpHostLocked) return false
        NothingHaptics.tick()
        com.nothingtube.app.data.WatchPartyManager.showBanner("Управляет только ведущий комнаты", 1_800L)
        return true
    }
    val curSec = if (usingExo) exoPositionSec else webState.currentSec
    val durSec = if (usingExo) exoDurationSec else webState.durationSec
    val heatmapPeaks = remember(metaState.heatmapPoints, durSec) {
        com.nothingtube.app.data.HeatmapPeakHelper.extractTopPeaks(metaState.heatmapPoints, durSec)
    }
    val antiSpoilerEnabled by com.nothingtube.app.data.ContentFilterManager.enabled.collectAsState()
    val antiSpoilerWords by com.nothingtube.app.data.ContentFilterManager.blockedWords.collectAsState()
    val antiSpoilerChannels by com.nothingtube.app.data.ContentFilterManager.blockedChannels.collectAsState()
    val filteredRelatedItems = remember(relatedItems, antiSpoilerEnabled, antiSpoilerWords, antiSpoilerChannels) {
        relatedItems.filter { com.nothingtube.app.data.ContentFilterManager.isVideoAllowed(it, antiSpoilerEnabled, antiSpoilerWords, antiSpoilerChannels) }
    }
    LaunchedEffect(isDigestMode, digestPeakIndex, heatmapPeaks.size) {
        if (!isDigestMode) return@LaunchedEffect
        if (heatmapPeaks.isEmpty() || digestPeakIndex !in heatmapPeaks.indices) {
            isDigestMode = false
            return@LaunchedEffect
        }
        val pk = heatmapPeaks[digestPeakIndex]
        if (usingExo) {
            exoPlayer.seekTo((pk.startSec * 1000f).toLong())
            if (!exoPlayer.isPlaying) exoPlayer.play()
        } else {
            webController.seekTo(pk.startSec)
        }
        var rem = 18
        digestRemainingSec = rem
        while (isDigestMode && rem > 0) {
            delay(1_000L)
            val playingNow = if (usingExo) exoPlayer.isPlaying else webState.isPlaying
            if (playingNow) {
                rem--
                digestRemainingSec = rem
            }
        }
        if (isDigestMode) {
            if (digestPeakIndex + 1 < heatmapPeaks.size) {
                digestPeakIndex++
            } else {
                isDigestMode = false
                qualitySwitchToast = "Дайджест завершён"
            }
        }
    }

    // Автосохранение позиции просмотра в историю (каждые 3с и при выходе)
    val latestCurSec by rememberUpdatedState(curSec)
    val latestDurSec by rememberUpdatedState(durSec)
    val latestReady by rememberUpdatedState(isVideoReady)
    val latestHistoryVideo by rememberUpdatedState(
        initialVideo.copy(
            title = resolvedTitle,
            channel = resolvedChannel,
            avatarUrl = directDetails?.avatarUrl ?: initialVideo.avatarUrl,
            channelUrl = resolvedChannelUrl
        )
    )

    LaunchedEffect(initialVideo.url) {
        if (lastPlayedUrl != null && lastPlayedUrl != initialVideo.url) {
            try {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
            } catch (_: Throwable) {
            }
            exoReady = false
            exoFirstFrame = false
            exoBuffering = true
            swapFreezeFrame = null
            awaitingSwapFrame = false
            seamlessSwitchInProgress = false
        }
        SeamlessQualityCache.clear()
        com.nothingtube.app.ui.components.FeedPreviewPlayerManager.stop()
        com.nothingtube.app.data.UsageStatsManager.recordVideoOpened(initialVideo.url)
        var lastTickSec = latestCurSec
        while (true) {
            delay(3_000L)
            if (latestReady) {
                val cur = latestCurSec
                val delta = cur - lastTickSec
                if (delta > 0.5f && delta <= 12f) {
                    com.nothingtube.app.data.UsageStatsManager.addWatchSeconds(kotlin.math.round(delta).toLong())
                }
                lastTickSec = cur
                if (cur >= 2f) {
                    if (isLocalFile) {
                        val lp = Uri.parse(initialVideo.url).path ?: initialVideo.url.removePrefix("file://")
                        VideoDownloadManager.saveOfflineProgress(context, lp, cur, latestDurSec)
                    } else {
                        WatchHistoryManager.saveProgress(latestHistoryVideo, cur, latestDurSec)
                        com.nothingtube.app.data.SocialFriendsManager.pushHandoffState(latestHistoryVideo, cur)
                        offlineLocalFile?.let { VideoDownloadManager.saveOfflineProgress(context, it.absolutePath, cur, latestDurSec) }
                    }
                }
                com.nothingtube.app.data.AppSessionCache.saveActiveVideo(
                    context,
                    latestHistoryVideo,
                    cur,
                    com.nothingtube.app.data.AppSessionCache.lastActiveMinimized
                )
            }
        }
    }

    DisposableEffect(initialVideo.url) {
        onDispose {
            if (latestReady && latestCurSec >= 2f) {
                if (isLocalFile) {
                    val lp = Uri.parse(initialVideo.url).path ?: initialVideo.url.removePrefix("file://")
                    VideoDownloadManager.saveOfflineProgress(context, lp, latestCurSec, latestDurSec)
                } else {
                    WatchHistoryManager.saveProgress(latestHistoryVideo, latestCurSec, latestDurSec)
                    offlineLocalFile?.let { VideoDownloadManager.saveOfflineProgress(context, it.absolutePath, latestCurSec, latestDurSec) }
                }
            }
        }
    }

    WatchPartyPlayerBridge(
        video = latestHistoryVideo,
        videoId = videoId,
        isLocalFile = isLocalFile,
        isVideoReady = isVideoReady,
        currentlyPlaying = currentlyPlaying,
        isBuffering = isBufferingNow,
        curSec = curSec,
        playbackRate = playbackRate,
        isPlayWhenReady = if (usingExo) exoPlayer.playWhenReady else currentlyPlaying,
        getExactPosSec = { if (usingExo) (exoPlayer.currentPosition.coerceAtLeast(0L) / 1000f) else webState.currentSec },
        onApplyPlayPause = { targetPlay ->
            if (usingExo) {
                exoPlayer.playWhenReady = targetPlay
                if (targetPlay && !exoPlayer.isPlaying) exoPlayer.play()
                else if (!targetPlay && exoPlayer.isPlaying) exoPlayer.pause()
            } else if (usingWeb) {
                if (targetPlay != currentlyPlaying) webController.togglePlayPause()
            }
        },
        onApplySeekTo = { targetSec ->
            if (usingExo) {
                try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
                val targetMs = (targetSec * 1000f).toLong().coerceAtLeast(0L)
                exoPlayer.seekTo(targetMs)
                exoPositionSec = targetSec.coerceAtLeast(0f)
            } else if (usingWeb) {
                webState = webState.copy(isBuffering = true, isPlaying = false)
                webController.seekTo(targetSec)
            }
        },
        onApplyExactSeekTo = { targetSec ->
            if (usingExo) {
                try { exoPlayer.setSeekParameters(SeekParameters.EXACT) } catch (_: Throwable) {}
                val targetMs = (targetSec * 1000f).toLong().coerceAtLeast(0L)
                exoPlayer.seekTo(targetMs)
                exoPositionSec = targetSec.coerceAtLeast(0f)
                scope.launch {
                    delay(400L)
                    try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
                }
            } else if (usingWeb) {
                webController.seekTo(targetSec)
            }
        },
        onApplyTempSpeed = { spd ->
            if (usingExo) exoPlayer.setPlaybackSpeed(spd) else if (usingWeb) webController.setPlaybackRate(spd)
        },
        onApplyRate = { rate ->
            playbackRate = rate
            if (usingExo) exoPlayer.setPlaybackSpeed(rate) else if (usingWeb) webController.setPlaybackRate(rate)
        },
        onSwitchRoomVideo = { nextCard, _ ->
            onSelectVideo(nextCard, curSec)
        }
    )

    VotDubPlayerBridge(
        exoPlayer = exoPlayer,
        isMasterHls = useMasterHls,
        videoId = videoId,
        title = resolvedTitle,
        channel = resolvedChannel,
        description = resolvedDescription,
        isLocalFile = playFromLocal,
        isVideoReady = isVideoReady,
        currentlyPlaying = currentlyPlaying,
        isBuffering = isBufferingNow,
        curSec = curSec,
        durSec = durSec,
        playbackRate = playbackRate,
        isMutedNow = if (usingExo) exoMuted else webState.isMuted,
        usingExo = usingExo,
        usingWeb = usingWeb,
        onSetExoVolume = { vol -> exoPlayer.volume = vol },
        onToggleWebMute = { webController.toggleMute() }
    )

    val pipNextActionRef = remember { arrayOfNulls<() -> Unit>(1) }
    pipNextActionRef[0] = {
        if (canGoNext) {
            onNextVideo(latestCurSec, nextCandidate)
        }
    }
    val pipMutedNow = if (usingExo) exoMuted else webState.isMuted

    LaunchedEffect(currentlyPlaying, isBufferingNow, isRoadMode, isMinimized, inPip, appCfg.pipEnabled, pipBoundsRect, pipMutedNow, canGoNext, resolvedTitle, resolvedChannel) {
        val canPip = appCfg.pipEnabled && !isRoadMode && !isMinimized && currentlyPlaying
        (activity as? MainActivity)?.syncPipState(
            canAutoEnter = canPip,
            isPlaying = currentlyPlaying,
            sourceRect = pipBoundsRect,
            isMuted = pipMutedNow,
            canNext = canGoNext,
            title = resolvedTitle,
            subtitle = resolvedChannel
        )
    }

    DisposableEffect(usingExo, usingWeb, exoPlayer, webController, videoId) {
        MainActivity.onPipTogglePlayCallback = {
            val wpNow = com.nothingtube.app.data.WatchPartyManager.state.value
            if (wpNow.isActive && !com.nothingtube.app.data.WatchPartyManager.canControl(wpNow)) {
                com.nothingtube.app.data.WatchPartyManager.showBanner("Управляет только ведущий комнаты", 1_800L)
            } else if (usingExo) {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            } else if (usingWeb) {
                webController.togglePlayPause()
            }
        }
        MainActivity.onPipSeekByCallback = { delta ->
            val wpNow = com.nothingtube.app.data.WatchPartyManager.state.value
            if (wpNow.isActive && !com.nothingtube.app.data.WatchPartyManager.canControl(wpNow)) {
                com.nothingtube.app.data.WatchPartyManager.showBanner("Управляет только ведущий комнаты", 1_800L)
            } else if (usingExo) {
                val next = (exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceAtLeast(0L)
                exoPlayer.seekTo(next)
            } else if (usingWeb) {
                webController.seekBy(delta)
            }
        }
        MainActivity.onPipToggleMuteCallback = {
            if (usingExo) {
                exoMuted = !exoMuted
                exoPlayer.volume = if (exoMuted) 0f else 1f
            } else if (usingWeb) {
                webController.toggleMute()
            }
        }
        MainActivity.onPipNextCallback = {
            val wpNow = com.nothingtube.app.data.WatchPartyManager.state.value
            if (!wpNow.isActive || com.nothingtube.app.data.WatchPartyManager.canControl(wpNow)) {
                pipNextActionRef[0]?.invoke()
            }
        }
        MainActivity.onPipDismissedCallback = {
            if (usingExo) {
                exoPlayer.pause()
            } else if (usingWeb) {
                webController.setBackgroundAudioMode(false)
                webController.pauseForBackground()
            }
            if (com.nothingtube.app.data.YandexVotManager.state.value.videoId == videoId) {
                com.nothingtube.app.data.YandexVotManager.stop()
            }
        }
        onDispose {
            MainActivity.onPipTogglePlayCallback = null
            MainActivity.onPipSeekByCallback = null
            MainActivity.onPipToggleMuteCallback = null
            MainActivity.onPipNextCallback = null
            MainActivity.onPipDismissedCallback = null
            MainActivity.pipAspectRatio = android.util.Rational(16, 9)
            (activity as? MainActivity)?.syncPipState(false, false, null)
        }
    }

    LaunchedEffect(inPip, isRoadMode, appCfg.pipEnabled, appCfg.backgroundPlaybackEnabled, appCfg.screenOffPlaybackEnabled, isMinimized, usingWeb, usingExo) {
        if (usingWeb) {
            webController.setBackgroundAudioMode(isRoadMode || inPip || appCfg.backgroundPlaybackEnabled || appCfg.screenOffPlaybackEnabled || (appCfg.pipEnabled && !isMinimized))
            webController.setPipMode(inPip)
        }
        if (inPip) {
            controlsVisible = false
            showSettingsSheet = false
            showCommentsSheet = false
            descriptionExpanded = false
            showWatchPartySheet = false
            showMoreVideosDrawer = false
            (activity as? MainActivity)?.updatePipActions(currentlyPlaying)
            if (usingWeb) {
                webController.protectRotation()
                delay(120L)
                webController.refit()
            }
        } else {
            if (usingExo && selectedDirectSubtitle != null) {
                delay(120L)
                exoPlayer.seekTo(exoPlayer.currentPosition)
            } else if (usingWeb) {
                delay(120L)
                webController.refit()
            }
        }
    }

    LaunchedEffect(usingWeb, usingExo, appCfg.aiEnhanceMode, appCfg.aiEnhanceStrength, appCfg.wifiQualityHeight, appCfg.mobileQualityHeight) {
        val prefH = AppSettings.getPreferredQualityHeight(context)
        if (usingWeb) {
            webController.setPreferredQualityHeight(prefH)
            webController.setAiEnhance(appCfg.aiEnhanceMode, appCfg.aiEnhanceStrength)
        }
        if (usingExo && !useMasterHls) {
            try {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    .setPreferredAudioLanguage("ru")
                    .clearVideoSizeConstraints()
                    .setForceHighestSupportedBitrate(false)
                    .build()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(usingWeb, appCfg.nightAudioEnabled) {
        if (usingWeb) {
            webController.setNightAudioMode(appCfg.nightAudioEnabled)
        }
    }

    DisposableEffect(usingExo, appCfg.nightAudioEnabled) {
        var nightProcessor: com.nothingtube.app.data.NightAudioProcessor? = null
        if (usingExo && appCfg.nightAudioEnabled) {
            try {
                val sid = exoPlayer.audioSessionId
                if (sid != androidx.media3.common.C.AUDIO_SESSION_ID_UNSET && sid > 0) {
                    nightProcessor = com.nothingtube.app.data.NightAudioProcessor().apply { attach(sid) }
                }
            } catch (_: Throwable) {
            }
        }
        onDispose {
            nightProcessor?.release()
        }
    }

    val exoEffectsActiveRef = remember(initialVideo.url) { booleanArrayOf(appCfg.aiEnhanceMode != "off") }
    LaunchedEffect(usingExo, appCfg.aiEnhanceMode, appCfg.aiEnhanceStrength) {
        if (!usingExo) return@LaunchedEffect
        val nowActive = appCfg.aiEnhanceMode != "off"
        val prevActive = exoEffectsActiveRef[0]
        if (!nowActive && !prevActive) return@LaunchedEffect
        delay(100L)
        try {
            val effs = buildExoVideoEffects(appCfg.aiEnhanceMode, appCfg.aiEnhanceStrength)
            if (nowActive != prevActive && exoReady && exoPlayer.isCurrentMediaItemSeekable) {
                val savedPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val keepPlay = exoPlayer.playWhenReady
                exoPlayer.stop()
                exoPlayer.setVideoEffects(effs)
                exoPlayer.prepare()
                if (savedPos > 300L) exoPlayer.seekTo(savedPos)
                exoPlayer.playWhenReady = keepPlay
            } else {
                exoPlayer.setVideoEffects(effs)
            }
            exoEffectsActiveRef[0] = nowActive
        } catch (t: Throwable) {
            NetworkClient.log("VideoEffect ERR: ${t.javaClass.simpleName}")
            exoEffectsActiveRef[0] = false
        }
    }

    LaunchedEffect(isMinimized, inPip, usingWeb, usingExo) {
        if (usingWeb) {
            val miniNow = isMinimized && !inPip
            webController.setMiniMode(miniNow)
            if (!miniNow) {
                delay(60L)
                webController.refit()
            }
        } else if (usingExo) {
            delay(50L)
            playerViewRef?.let { pv ->
                if (pv.player !== exoPlayer) pv.player = exoPlayer
                pv.requestLayout()
            }
        }
    }

    // Мгновенный возврат в видео после сворачивания приложения без долгой перезагрузки
    val curUsingExo by rememberUpdatedState(usingExo)
    val curUsingWeb by rememberUpdatedState(usingWeb)
    val curRoadMode by rememberUpdatedState(isRoadMode)
    val curInPip by rememberUpdatedState(inPip)
    val curIsFullscreen by rememberUpdatedState(isFullscreen)
    val curPlaybackRate by rememberUpdatedState(playbackRate)
    val curSpeedBoost by rememberUpdatedState(isSpeedBoost)
    val curHoldSpeedRate by rememberUpdatedState(hudCfg.holdSpeedRate)

    LaunchedEffect(playbackRate, usingExo, usingWeb, exoReady, webHadReady, isSpeedBoost) {
        if (isSpeedBoost) return@LaunchedEffect
        if (usingExo && exoReady) {
            exoPlayer.setPlaybackSpeed(playbackRate)
        } else if (usingWeb && webHadReady) {
            webController.setPlaybackRate(playbackRate)
        }
    }
    val curPlayingState by rememberUpdatedState(currentlyPlaying)
    val curIsMinimized by rememberUpdatedState(isMinimized)
    val curPipEnabled by rememberUpdatedState(appCfg.pipEnabled)
    val curBgPlay by rememberUpdatedState(appCfg.backgroundPlaybackEnabled)
    val curScreenOffPlay by rememberUpdatedState(appCfg.screenOffPlaybackEnabled)
    val curTitleState by rememberUpdatedState(resolvedTitle)
    val curChannelState by rememberUpdatedState(resolvedChannel)
    var wasPlayingBeforeStop by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val lifecycleHandler = Handler(Looper.getMainLooper())
        var pendingStopRunnable: Runnable? = null
        var screenOffFlag = false
        var videoTrackSuspended = false

        fun cancelPendingStop() {
            pendingStopRunnable?.let { lifecycleHandler.removeCallbacks(it) }
            pendingStopRunnable = null
        }

        fun isScreenOffOrLocked(): Boolean {
            if (screenOffFlag) return true
            val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            if (pm != null && !pm.isInteractive) return true
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isKeyguardLocked == true) return true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val st = try { activity?.display?.state } catch (_: Throwable) { null }
                if (st != null && st != Display.STATE_ON) return true
            }
            return false
        }

        fun startBgAudioService() {
            if (curUsingWeb) webController.setBackgroundAudioMode(true)
            BackgroundAudioService.bindControls(
                onTogglePlay = {
                    if (curUsingExo) {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    } else {
                        webController.togglePlayPause()
                    }
                },
                onSeekBy = { delta ->
                    if (curUsingExo) {
                        val next = (exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceAtLeast(0L)
                        exoPlayer.seekTo(next)
                    } else {
                        webController.seekBy(delta)
                    }
                },
                onStop = {
                    if (curUsingExo) exoPlayer.pause() else webController.pauseForBackground()
                }
            )
            BackgroundAudioService.startOrUpdate(
                context = context,
                title = curTitleState,
                channel = curChannelState,
                isPlaying = true,
                thumbnailUrl = initialVideo.thumbnailUrl,
                positionMs = (latestCurSec * 1000f).toLong(),
                durationMs = (latestDurSec * 1000f).toLong()
            )
        }

        fun enterBackgroundAudioMode() {
            startBgAudioService()
            if (curUsingExo) {
                if (!videoTrackSuspended) {
                    videoTrackSuspended = true
                    try {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                            .build()
                    } catch (_: Throwable) {
                    }
                }
                if (!exoPlayer.playWhenReady) exoPlayer.playWhenReady = true
                if (!exoPlayer.isPlaying) exoPlayer.play()
            } else if (curUsingWeb) {
                webController.keepPlayingInBackground()
            }
        }

        fun restoreVideoTrackIfNeeded(): Boolean {
            if (videoTrackSuspended) {
                videoTrackSuspended = false
                try {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                        .build()
                } catch (_: Throwable) {
                }
                return true
            }
            return false
        }

        fun pauseForStop() {
            cancelPendingStop()
            restoreVideoTrackIfNeeded()
            if (curUsingExo) {
                exoPlayer.pause()
            } else if (curUsingWeb) {
                webController.setBackgroundAudioMode(false)
                webController.pauseForBackground()
            }
            if (com.nothingtube.app.data.YandexVotManager.state.value.videoId == videoId) {
                com.nothingtube.app.data.YandexVotManager.stop()
            }
            BackgroundAudioService.stop(context)
        }

        val screenOffReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action != Intent.ACTION_SCREEN_OFF || curRoadMode) return
                screenOffFlag = true
                cancelPendingStop()
                val shouldBePlaying = curPlayingState || wasPlayingBeforeStop || (curUsingExo && exoPlayer.playWhenReady)
                if (curScreenOffPlay && shouldBePlaying) {
                    wasPlayingBeforeStop = true
                    enterBackgroundAudioMode()
                    lifecycleHandler.postDelayed({
                        if (screenOffFlag && curScreenOffPlay && !curRoadMode) {
                            if (curUsingExo && !exoPlayer.isPlaying && exoPlayer.playWhenReady) {
                                exoPlayer.play()
                            } else if (curUsingWeb) {
                                webController.keepPlayingInBackground()
                            }
                        }
                    }, 320L)
                } else if (!curScreenOffPlay) {
                    if (shouldBePlaying) wasPlayingBeforeStop = true
                    pauseForStop()
                }
            }
        }
        try {
            ContextCompat.registerReceiver(
                context,
                screenOffReceiver,
                android.content.IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Throwable) {
        }
        val lifecycle = (context as? LifecycleOwner)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val inSysPip = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity?.isInPictureInPictureMode == true) || curInPip
                    val willEnterPip = curPipEnabled && !curRoadMode && !curIsMinimized && MainActivity.isVideoPlayingForPip
                    if (!curRoadMode && !inSysPip && !willEnterPip) {
                        val playingNow = curPlayingState || (curUsingExo && exoPlayer.playWhenReady)
                        if (playingNow && (curBgPlay || curScreenOffPlay)) {
                            wasPlayingBeforeStop = true
                            startBgAudioService()
                        }
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (latestCurSec >= 1f) {
                        if (isLocalFile) {
                            val lp = Uri.parse(initialVideo.url).path ?: initialVideo.url.removePrefix("file://")
                            VideoDownloadManager.saveOfflineProgress(context, lp, latestCurSec, latestDurSec)
                        } else {
                            WatchHistoryManager.saveProgress(latestHistoryVideo, latestCurSec, latestDurSec)
                            offlineLocalFile?.let { VideoDownloadManager.saveOfflineProgress(context, it.absolutePath, latestCurSec, latestDurSec) }
                        }
                    }
                    com.nothingtube.app.data.AppSessionCache.saveActiveVideo(context, latestHistoryVideo, latestCurSec, curIsMinimized)
                    if (!curRoadMode) {
                        val playingBefore = curPlayingState || wasPlayingBeforeStop || (curUsingExo && exoPlayer.playWhenReady)
                        wasPlayingBeforeStop = playingBefore
                        val offOrLocked = isScreenOffOrLocked()
                        when {
                            offOrLocked && curScreenOffPlay && playingBefore -> {
                                enterBackgroundAudioMode()
                            }
                            !offOrLocked && curBgPlay && playingBefore -> {
                                enterBackgroundAudioMode()
                            }
                            !offOrLocked && curScreenOffPlay && playingBefore -> {
                                cancelPendingStop()
                                val checkRun = Runnable {
                                    pendingStopRunnable = null
                                    if (isScreenOffOrLocked()) {
                                        enterBackgroundAudioMode()
                                    } else if (!curBgPlay) {
                                        pauseForStop()
                                    }
                                }
                                pendingStopRunnable = checkRun
                                lifecycleHandler.postDelayed(checkRun, 450L)
                            }
                            else -> {
                                pauseForStop()
                            }
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    screenOffFlag = false
                    cancelPendingStop()
                    if (curIsFullscreen && !curInPip) {
                        applyFullscreenSystemBars(true)
                    }
                    val wasTrackSuspended = restoreVideoTrackIfNeeded()
                    val shouldResume = wasPlayingBeforeStop
                    wasPlayingBeforeStop = false
                    val bgAny = curBgPlay || curScreenOffPlay
                    if (!curRoadMode) {
                        BackgroundAudioService.stop(context)
                    }
                    val restoreRate = if (curSpeedBoost) curHoldSpeedRate else curPlaybackRate
                    if (curUsingExo) {
                        if (playerViewRef?.player !== exoPlayer) {
                            playerViewRef?.player = exoPlayer
                        }
                        if (exoPlayer.playbackState == androidx.media3.common.Player.STATE_IDLE) {
                            exoPlayer.prepare()
                        }
                        exoPlayer.setPlaybackSpeed(restoreRate)
                        if (exoPlayer.isPlaying || (bgAny && exoPlayer.playWhenReady)) {
                            exoReady = true
                            exoFirstFrame = true
                        } else if (shouldResume) {
                            exoPlayer.play()
                        } else if (wasTrackSuspended) {
                            val pMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            if (pMs > 0L) exoPlayer.seekTo(pMs)
                        }
                        lifecycleHandler.postDelayed({
                            if (curUsingExo) {
                                try { exoPlayer.setPlaybackSpeed(if (curSpeedBoost) curHoldSpeedRate else curPlaybackRate) } catch (_: Throwable) {}
                            }
                        }, 260L)
                    } else if (curUsingWeb) {
                        if (bgAny && shouldResume) {
                            webController.refit()
                        } else {
                            webController.onAppResumed(shouldResume)
                        }
                        webController.setPlaybackRate(restoreRate)
                        lifecycleHandler.postDelayed({
                            if (curUsingWeb) {
                                webController.setPlaybackRate(if (curSpeedBoost) curHoldSpeedRate else curPlaybackRate)
                            }
                        }, 340L)
                    }
                }
                else -> {}
            }
        }
        lifecycle?.addObserver(observer)
        onDispose {
            cancelPendingStop()
            restoreVideoTrackIfNeeded()
            lifecycle?.removeObserver(observer)
            try { context.unregisterReceiver(screenOffReceiver) } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(isRoadMode) {
        if (isRoadMode) {
            if (isFullscreen) exitFullscreen()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else if (!isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    var prevRoadMode by remember { mutableStateOf(false) }
    LaunchedEffect(isRoadMode, resolvedTitle, resolvedChannel, currentlyPlaying) {
        if (isRoadMode) {
            prevRoadMode = true
            if (usingWeb) webController.setBackgroundAudioMode(true)
            BackgroundAudioService.bindControls(
                onTogglePlay = {
                    if (usingExo) {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    } else {
                        webController.togglePlayPause()
                    }
                },
                onSeekBy = { delta ->
                    if (usingExo) {
                        val next = (exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceAtLeast(0L)
                        exoPlayer.seekTo(next)
                    } else {
                        webController.seekBy(delta)
                    }
                },
                onStop = {
                    isRoadMode = false
                    if (usingExo) exoPlayer.pause() else if (currentlyPlaying) webController.togglePlayPause()
                }
            )
            BackgroundAudioService.startOrUpdate(
                context = context,
                title = resolvedTitle,
                channel = resolvedChannel,
                isPlaying = currentlyPlaying,
                thumbnailUrl = initialVideo.thumbnailUrl,
                positionMs = (curSec * 1000f).toLong(),
                durationMs = (durSec * 1000f).toLong()
            )
        } else if (prevRoadMode) {
            prevRoadMode = false
            if (usingWeb) webController.setBackgroundAudioMode(inPip || appCfg.backgroundPlaybackEnabled || appCfg.screenOffPlaybackEnabled)
            BackgroundAudioService.stop(context)
        }
    }

    LaunchedEffect(sleepEndMs, sleepMinutes) {
        if (sleepMinutes > 0 && sleepEndMs > 0L) {
            try {
                val fadeMs = 10_000L
                val rem = (sleepEndMs - System.currentTimeMillis()).coerceAtLeast(0L)
                if (rem > fadeMs) {
                    delay(rem - fadeMs)
                }
                val steps = 10
                val fadeLeft = (sleepEndMs - System.currentTimeMillis()).coerceAtLeast(0L)
                val stepDelay = (fadeLeft / steps).coerceAtLeast(100L)
                for (i in steps - 1 downTo 1) {
                    if (sleepEndMs <= 0L) break
                    if (usingExo && !exoMuted) {
                        exoPlayer.volume = (i / steps.toFloat()).coerceIn(0.08f, 1f)
                    }
                    delay(stepDelay)
                }
                if (sleepEndMs > 0L) {
                    sleepMinutes = 0
                    sleepEndMs = 0L
                    if (usingExo) {
                        exoPlayer.pause()
                    } else if (currentlyPlaying) {
                        webController.togglePlayPause()
                    }
                    if (isRoadMode) isRoadMode = false
                }
            } finally {
                if (usingExo) {
                    exoPlayer.volume = if (exoMuted) 0f else 1f
                }
            }
        }
    }
    LaunchedEffect(sleepMinutes, curSec, durSec) {
        if (sleepMinutes == -1 && durSec > 5f && curSec >= durSec - 0.8f) {
            sleepMinutes = 0
            sleepEndMs = 0L
            if (usingExo) exoPlayer.pause() else if (currentlyPlaying) webController.togglePlayPause()
            if (isRoadMode) isRoadMode = false
        }
    }


    val isMutedNow = if (usingExo) exoMuted else webState.isMuted

    val settingsQualityEntries: List<SettingsQualityEntry> = remember(
        useMasterHls,
        usingExo,
        nativeVideoQualities,
        webState.availableQualities
    ) {
        when {
            useMasterHls -> {
                val hs = nativeVideoQualities.map { it.height }.distinct().sortedDescending()
                    .ifEmpty { listOf(1080, 720, 480, 360) }
                listOf(SettingsQualityEntry("0", "Авто")) + hs.map {
                    SettingsQualityEntry(it.toString(), if (it >= 2160) "4K" else "${it}P")
                }
            }
            usingExo -> listOf(SettingsQualityEntry("auto", "Авто")) + nativeVideoQualities.map { SettingsQualityEntry(it.label, it.label) }
            else -> {
                val base = webState.availableQualities.filter { it != "auto" && it != "unknown" }
                val codes = if (base.isEmpty()) listOf("auto", "hd1080", "hd720", "large", "medium") else listOf("auto") + base
                codes.map { SettingsQualityEntry(it, formatQualityLabel(it)) }
            }
        }
    }

    val currentQualitySelectedId = when {
        useMasterHls -> hlsTargetHeight.toString()
        usingExo -> if (isAutoQualityMode) "auto" else (pendingDirectQuality?.label ?: selectedDirectQuality?.label ?: "")
        else -> selectedWebQuality
    }

    val realWebQualityLabel = remember(webState.actualHeight, webState.currentQuality) {
        val fromHeight = formatHeightLabel(webState.actualHeight)
        when {
            fromHeight.isNotBlank() -> fromHeight
            webState.currentQuality != "auto" && webState.currentQuality != "unknown" -> formatQualityLabel(webState.currentQuality)
            else -> ""
        }
    }

    val topQualityBadge = when {
        playFromLocal -> "ОФЛАЙН"
        pendingDirectQuality != null -> "${pendingDirectQuality!!.label}…"
        usingExo && exoLiveHeight > 0 -> {
            val hLbl = formatHeightLabel(exoLiveHeight).ifBlank { "HD" }
            if (isAutoQualityMode || (useMasterHls && hlsTargetHeight == 0)) "АВТО • $hLbl" else hLbl
        }
        usingExo && !useMasterHls -> {
            val lbl = selectedDirectQuality?.label ?: "HD"
            if (isAutoQualityMode) "АВТО • $lbl" else lbl
        }
        realWebQualityLabel.isNotBlank() -> if (selectedWebQuality == "auto") "АВТО • $realWebQualityLabel" else realWebQualityLabel
        else -> "HD"
    }

    val currentQualitySummary = when {
        playFromLocal -> "Офлайн (скачано)"
        useMasterHls -> {
            val live = if (exoLiveHeight > 0) " (${formatHeightLabel(exoLiveHeight)})" else ""
            if (hlsTargetHeight == 0) "Авто$live" else formatHeightLabel(hlsTargetHeight).ifBlank { "HD" }
        }
        usingExo -> {
            val live = if (exoLiveHeight > 0) formatHeightLabel(exoLiveHeight) else (selectedDirectQuality?.label ?: "HD")
            when {
                pendingDirectQuality != null -> "Подгрузка ${pendingDirectQuality!!.label}…"
                isAutoQualityMode -> "Авто ($live)"
                else -> live
            }
        }
        else -> {
            val liveSuffix = if (realWebQualityLabel.isNotBlank()) " ($realWebQualityLabel)" else ""
            if (selectedWebQuality == "auto") {
                "Авто$liveSuffix"
            } else {
                val wanted = formatQualityLabel(selectedWebQuality)
                if (realWebQualityLabel.isNotBlank() && realWebQualityLabel != wanted) "$realWebQualityLabel" else wanted
            }
        }
    }

    val rateSummary = when (playbackRate) {
        0.5f -> "0.5x"
        0.75f -> "0.75x"
        1.25f -> "1.25x"
        1.5f -> "1.5x"
        1.75f -> "1.75x"
        2f -> "2x"
        else -> "Обычная"
    }

    val captionsSummary = if (usingExo) {
        selectedDirectSubtitle?.label ?: "Выкл"
    } else {
        if (captionsEnabled) "Вкл" else "Выкл"
    }
    val isCaptionsActive = if (usingExo) selectedDirectSubtitle != null else captionsEnabled

    val activeSponsor = remember(curSec, sponsorSegments) {
        sponsorSegments.firstOrNull { curSec >= it.startSec - 0.25f && curSec < it.endSec - 0.4f }
    }
    LaunchedEffect(activeSponsor?.uuid, appCfg.autoSkipAds, appCfg.sbEnabled, isVideoReady, currentlyPlaying) {
        val seg = activeSponsor ?: return@LaunchedEffect
        if (!appCfg.sbEnabled || !isVideoReady || !currentlyPlaying) return@LaunchedEffect
        if (appCfg.autoSkipAds && !skippedSponsorIds.contains(seg.uuid)) {
            skippedSponsorIds = skippedSponsorIds + seg.uuid
            val targetSec = (seg.endSec + 0.15f).let { t ->
                if (durSec > 1f) t.coerceAtMost(durSec - 0.2f).coerceAtLeast(seg.endSec) else t
            }
            if (usingExo) {
                exoPlayer.setSeekParameters(SeekParameters.NEXT_SYNC)
                exoPlayer.seekTo((targetSec * 1000f).toLong())
                exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                if (!exoPlayer.playWhenReady) exoPlayer.playWhenReady = true
            } else {
                webController.fastSkipTo(targetSec)
            }
            NothingHaptics.tick()
            com.nothingtube.app.data.UsageStatsManager.recordSponsorSkip((seg.endSec - seg.startSec).coerceAtLeast(0f))
            sponsorToast = "${SponsorBlockApi.categoryLabel(seg.category).uppercase()} ПРОПУЩЕНО"
        }
    }

    val playerOpenedAtMs = remember(initialVideo.url, expandSignal) { android.os.SystemClock.elapsedRealtime() }
    var screenEntered by remember(initialVideo.url) { mutableStateOf(false) }
    LaunchedEffect(initialVideo.url, expandSignal) {
        dismissDragPx = 0f
        screenEntered = true
    }
    val enterOffsetY by animateFloatAsState(
        targetValue = if (screenEntered) 0f else 48f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f),
        label = "playerEnterY"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (screenEntered) 1f else 0f,
        animationSpec = tween(190),
        label = "playerEnterAlpha"
    )
    val animatedDragY by animateFloatAsState(
        targetValue = dismissDragPx.coerceIn(0f, 260f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "dismissDragY"
    )
    val dragScale = (1f - (animatedDragY / 1600f)).coerceIn(0.92f, 1f)

    val uiPresetNow by com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState()
    val isYtUiMode = uiPresetNow == "youtube"
    val compactMini = isMinimized && !inPip
    val isDockedMini = compactMini && !isYtUiMode && appCfg.miniPlayerStyle == "docked"
    LaunchedEffect(compactMini) {
        if (compactMini) miniControlsVisible = false
    }
    val miniEnterAlpha = 1f
    val miniEnterScale = 1f
    LaunchedEffect(showStatsForNerds, usingExo, initialVideo.url) {
        if (!showStatsForNerds) {
            statsSnapshot = null
            return@LaunchedEffect
        }
        while (showStatsForNerds) {
            statsSnapshot = com.nothingtube.app.data.collectStatsForNerds(
                videoId = videoId,
                usingExo = usingExo,
                isLocalFile = playFromLocal,
                exoPlayer = exoPlayer,
                bandwidthMeter = bandwidthMeter,
                webHeight = webState.actualHeight,
                webCurSec = webState.currentSec,
                webBufSec = webState.bufferedSec
            )
            delay(1_000L)
        }
    }
    LaunchedEffect(compactMini, miniControlsVisible, miniTouchNonce, currentlyPlaying) {
        if (compactMini && miniControlsVisible && currentlyPlaying) {
            delay(2_400L)
            miniControlsVisible = false
        }
    }
    val maxMiniW = (configuration.screenWidthDp - 24).coerceIn(220, 330).toFloat()
    val animMiniWidth by animateDpAsState(
        targetValue = miniWidthDp.coerceIn(168f, maxMiniW).dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "miniWidth"
    )
    val animMiniOffsetX by animateFloatAsState(
        targetValue = miniOffsetX,
        animationSpec = if (isMiniDragging) tween(0) else spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "miniOffsetX"
    )
    val animMiniOffsetY by animateFloatAsState(
        targetValue = miniOffsetY,
        animationSpec = if (isMiniDragging) tween(0) else spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "miniOffsetY"
    )
    val densityPx = androidx.compose.ui.platform.LocalDensity.current.density
    val maxHorizDrag = (configuration.screenWidthDp - animMiniWidth.value - 24f).coerceAtLeast(16f) * densityPx
    val maxVertDrag = (configuration.screenHeightDp - (animMiniWidth.value * 9f / 16f) - 180f).coerceAtLeast(60f) * densityPx
    val isMiniLeft = appCfg.miniPlayerCorner == "bottom_start" || appCfg.miniPlayerCorner == "top_start"
    val isMiniTop = appCfg.miniPlayerCorner == "top_start" || appCfg.miniPlayerCorner == "top_end"
    val effMiniLeft = !isYtUiMode && isMiniLeft
    val effMiniTop = !isYtUiMode && isMiniTop
    val minXBound = if (effMiniLeft) 0f else -maxHorizDrag
    val maxXBound = if (effMiniLeft) maxHorizDrag else 0f
    val minYBound = if (effMiniTop) 0f else -maxVertDrag
    val maxYBound = if (effMiniTop) maxVertDrag else 0f
    val dismissOverscrollPx = 180f * densityPx
    val dismissTriggerPx = 72f * densityPx
    val overscrollOut = when {
        animMiniOffsetX < minXBound -> (minXBound - animMiniOffsetX)
        animMiniOffsetX > maxXBound -> (animMiniOffsetX - maxXBound)
        else -> 0f
    }
    val animMiniAlpha by animateFloatAsState(
        targetValue = if (miniDismissing) 0f else (1f - (overscrollOut / (dismissOverscrollPx * 1.15f))).coerceIn(0.28f, 1f),
        animationSpec = if (isMiniDragging) tween(0) else tween(160),
        label = "miniAlpha"
    )
    val animMiniDragScale by animateFloatAsState(
        targetValue = when {
            miniDismissing -> 0.84f
            isMiniDragging -> 1.03f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f),
        label = "miniDragScale"
    )
    LaunchedEffect(appCfg.miniPlayerCorner) {
        miniOffsetX = 0f
        miniOffsetY = 0f
    }
    LaunchedEffect(minXBound, maxXBound, minYBound, maxYBound) {
        if (!isMiniDragging && !miniDismissing) {
            miniOffsetX = miniOffsetX.coerceIn(minXBound, maxXBound)
            miniOffsetY = miniOffsetY.coerceIn(minYBound, maxYBound)
        }
    }

    val floatMiniAlign = when (appCfg.miniPlayerCorner) {
        "bottom_start" -> Alignment.BottomStart
        "top_end" -> Alignment.TopEnd
        "top_start" -> Alignment.TopStart
        else -> Alignment.BottomEnd
    }
    Box(
        modifier = if (compactMini) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxSize()
                .background(
                    when {
                        inPip -> Color.Black
                        isYtUiMode -> if (NothingColors.isLightTheme) Color.White else Color(0xFF0F0F0F)
                        else -> NothingColors.Black
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        }
    ) {
        if (!isFullscreen && !compactMini && !inPip && !isYtUiMode) {
            PlayerAmbientGlowBackdrop(
                thumbnailUrl = initialVideo.thumbnailUrl,
                isPlaying = currentlyPlaying,
                isVideoReady = isVideoReady,
                usingExo = usingExo,
                videoBoundsRect = pipBoundsRect,
                enabled = appCfg.ambilightEnabled,
                intensity = appCfg.ambilightIntensity,
                liveCapture = appCfg.ambilightLiveMode && !appCfg.liteModeEnabled,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = animatedDragY + if (appCfg.liteModeEnabled) 0f else enterOffsetY
                        alpha = if (appCfg.liteModeEnabled) 1f else enterAlpha
                        scaleX = dragScale
                        scaleY = dragScale
                    }
            )
            if (appCfg.newYearModeEnabled && !isYtUiMode) {
                com.nothingtube.app.ui.components.NewYearSnowfallOverlay(
                    liteMode = appCfg.liteModeEnabled,
                    intensity = appCfg.snowIntensity,
                    speed = appCfg.snowSpeed,
                    showDrifts = false,
                    modifier = Modifier.fillMaxSize()
                )
                if (!appCfg.snowOverContent) {
                    com.nothingtube.app.ui.components.NewYearSnowDriftsOverlay(
                        liteMode = appCfg.liteModeEnabled,
                        intensity = appCfg.snowIntensity,
                        speed = appCfg.snowSpeed,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        Column(
            modifier = when {
                isDockedMini -> Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .navigationBarsPadding()
                    .padding(
                        start = if (isYtUiMode) 0.dp else 12.dp,
                        end = if (isYtUiMode) 0.dp else 12.dp,
                        bottom = if (isYtUiMode) 60.dp else 104.dp
                    )
                    .graphicsLayer {
                        alpha = miniEnterAlpha
                        scaleX = miniEnterScale
                        scaleY = miniEnterScale
                    }
                    .clip(RoundedCornerShape(if (isYtUiMode) 0.dp else 18.dp))
                    .background(
                        when {
                            isYtUiMode && NothingColors.isLightTheme -> Color(0xFFFFFFFF)
                            isYtUiMode -> Color(0xFF212121)
                            NothingColors.isLightTheme -> Color(0xFAFFFFFF)
                            else -> Color(0xF2141720)
                        }
                    )
                    .then(
                        if (NothingColors.isLightTheme) Modifier.border(0.75.dp, Color(0xFFDDE0E8), RoundedCornerShape(if (isYtUiMode) 0.dp else 18.dp))
                        else if (isYtUiMode) Modifier.border(0.6.dp, Color(0x22FFFFFF))
                        else Modifier
                    )
                    .clickable {
                        NothingHaptics.tick()
                        onExpand()
                    }
                compactMini -> Modifier
                    .align(if (isYtUiMode) Alignment.BottomEnd else floatMiniAlign)
                    .then(
                        if (!isYtUiMode && isMiniTop) Modifier.statusBarsPadding().padding(top = 66.dp)
                        else Modifier.navigationBarsPadding().padding(bottom = if (isYtUiMode) 60.dp else 86.dp)
                    )
                    .padding(start = if (!isYtUiMode && isMiniLeft) 12.dp else 0.dp, end = if (isYtUiMode || !isMiniLeft) 12.dp else 0.dp)
                    .offset { IntOffset(kotlin.math.round(animMiniOffsetX).toInt(), kotlin.math.round(animMiniOffsetY).toInt()) }
                    .pointerInput(maxMiniW) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val ev = awaitPointerEvent()
                                if (ev.changes.count { it.pressed } >= 2) {
                                    val z = ev.calculateZoom()
                                    if (z != 1f) {
                                        miniWidthDp = (miniWidthDp * z).coerceIn(168f, maxMiniW)
                                        ev.changes.forEach { it.consume() }
                                    }
                                }
                            } while (ev.changes.any { it.pressed })
                        }
                    }
                    .pointerInput(minXBound, maxXBound, minYBound, maxYBound, dismissOverscrollPx, dismissTriggerPx) {
                        var vx = 0f
                        var vy = 0f
                        var lastTimeMs = 0L
                        detectDragGestures(
                            onDragStart = {
                                isMiniDragging = true
                                vx = 0f
                                vy = 0f
                                lastTimeMs = android.os.SystemClock.elapsedRealtime()
                            },
                            onDragCancel = {
                                isMiniDragging = false
                                val midX = (minXBound + maxXBound) * 0.5f
                                miniOffsetX = if (miniOffsetX < midX) minXBound else maxXBound
                                miniOffsetY = miniOffsetY.coerceIn(minYBound, maxYBound)
                            },
                            onDragEnd = {
                                isMiniDragging = false
                                val flingLeft = miniOffsetX < minXBound - dismissTriggerPx || (miniOffsetX < minXBound - 14f * densityPx && vx < -750f)
                                val flingRight = miniOffsetX > maxXBound + dismissTriggerPx || (miniOffsetX > maxXBound + 14f * densityPx && vx > 750f)
                                if (flingLeft || flingRight) {
                                    miniDismissing = true
                                    NothingHaptics.tick()
                                    miniOffsetX = if (flingLeft) minXBound - 240f * densityPx else maxXBound + 240f * densityPx
                                    scope.launch {
                                        delay(160L)
                                        onClose()
                                        miniOffsetX = 0f
                                        miniOffsetY = 0f
                                    }
                                } else {
                                    val projectedX = miniOffsetX + vx * 0.16f
                                    val projectedY = miniOffsetY + vy * 0.14f
                                    val midX = (minXBound + maxXBound) * 0.5f
                                    miniOffsetX = if (projectedX < midX) minXBound else maxXBound
                                    miniOffsetY = projectedY.coerceIn(minYBound, maxYBound)
                                    NothingHaptics.tick()
                                }
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val nowMs = android.os.SystemClock.elapsedRealtime()
                            val dtSec = ((nowMs - lastTimeMs).coerceIn(4L, 80L)) / 1000f
                            lastTimeMs = nowMs
                            val instVx = dragAmount.x / dtSec
                            val instVy = dragAmount.y / dtSec
                            vx = vx * 0.45f + instVx * 0.55f
                            vy = vy * 0.45f + instVy * 0.55f
                            val nextX = miniOffsetX + dragAmount.x
                            val nextY = miniOffsetY + dragAmount.y
                            miniOffsetX = nextX.coerceIn(minXBound - dismissOverscrollPx, maxXBound + dismissOverscrollPx)
                            miniOffsetY = nextY.coerceIn(minYBound - 28f * densityPx, maxYBound + 28f * densityPx)
                        }
                    }
                    .width(animMiniWidth)
                    .graphicsLayer {
                        alpha = miniEnterAlpha * animMiniAlpha
                        scaleX = miniEnterScale * animMiniDragScale
                        scaleY = miniEnterScale * animMiniDragScale
                    }
                    .clip(RoundedCornerShape(if (isYtUiMode) 12.dp else 18.dp))
                    .background(Color.Black)
                    .border(
                        if (isYtUiMode) 0.7.dp else 1.2.dp,
                        if (isYtUiMode) Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x18FFFFFF))) else Brush.verticalGradient(listOf(NothingColors.Red.copy(alpha = 0.72f), Color(0x40FFFFFF))),
                        RoundedCornerShape(if (isYtUiMode) 12.dp else 18.dp)
                    )
                else -> Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = animatedDragY + if (appCfg.liteModeEnabled) 0f else enterOffsetY
                        alpha = if (appCfg.liteModeEnabled) 1f else enterAlpha
                        scaleX = dragScale
                        scaleY = dragScale
                    }
                    .then(if (appCfg.liteModeEnabled || isYtUiMode) Modifier else Modifier.nothingDotGrid(spacing = 24.dp, dotRadius = 0.8.dp))
                    .then(if (isFullscreen || inPip) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
            }
        ) {


            val nonFullMaxHeight = if (screenOrientation == Configuration.ORIENTATION_LANDSCAPE) {
                (configuration.screenHeightDp - 64).coerceAtLeast(160).dp
            } else {
                600.dp
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = when {
                    isDockedMini -> Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp)
                    compactMini -> Modifier.width(animMiniWidth)
                    isFullscreen || inPip -> Modifier.fillMaxSize()
                    else -> Modifier.fillMaxWidth()
                }
            ) {
            BoxWithConstraints(
                modifier = (when {
                    isDockedMini -> Modifier.width(102.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))
                    compactMini -> Modifier.width(animMiniWidth).aspectRatio(16f / 9f)
                    isFullscreen || inPip || screenOrientation == Configuration.ORIENTATION_LANDSCAPE -> Modifier.fillMaxSize()
                    else -> Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                })
                    .onGloballyPositioned { coords ->
                        if (!compactMini && !inPip) {
                            val b = coords.boundsInWindow()
                            val r = android.graphics.Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
                            if (r.width() > 0 && r.height() > 0 && r != pipBoundsRect) {
                                pipBoundsRect = r
                            }
                        }
                    }
                    .background(Color.Black)
                    .clipToBounds()
            ) {
                val boxAspect = if (constraints.maxHeight > 0) {
                    constraints.maxWidth.toFloat() / constraints.maxHeight.toFloat()
                } else {
                    16f / 9f
                }
                val zoomScale = if (isFullscreen && isZoomFill && boxAspect > (16f / 9f + 0.02f)) {
                    (boxAspect / (16f / 9f)).coerceIn(1f, 1.45f)
                } else {
                    1f
                }

                if (showLoadingPoster && !initialVideo.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = initialVideo.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!usingWeb) {
                    AndroidView(
                        factory = { ctx ->
                            val view = LayoutInflater.from(ctx)
                                .inflate(R.layout.nothing_player_view, null, false) as PlayerView
                            playerViewRef = view
                            view.apply {
                                player = exoPlayer
                                useController = false
                                keepScreenOn = true
                                setKeepContentOnPlayerReset(true)
                                setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                                subtitleView?.setStyle(
                                    CaptionStyleCompat(
                                        AndroidColor.WHITE,
                                        AndroidColor.argb(215, 0, 0, 0),
                                        AndroidColor.TRANSPARENT,
                                        CaptionStyleCompat.EDGE_TYPE_NONE,
                                        AndroidColor.TRANSPARENT,
                                        Typeface.MONOSPACE
                                    )
                                )
                            }
                        },
                        update = { view ->
                            playerViewRef = view
                            if (view.player !== exoPlayer) view.player = exoPlayer
                            PlayerAmbientBridge.setExoSurface(view.videoSurfaceView)
                            val targetResize = if (isFullscreen && isZoomFill) {
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            } else {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                            if (view.resizeMode != targetResize) {
                                view.resizeMode = targetResize
                                view.requestLayout()
                            }
                            view.subtitleView?.let { sv ->
                                sv.visibility = if (inPip || compactMini) android.view.View.GONE else android.view.View.VISIBLE
                                sv.setFixedTextSize(
                                    TypedValue.COMPLEX_UNIT_SP,
                                    appCfg.subtitleSizeSp.toFloat()
                                )
                                val shift = (view.width * 0.28f).toInt().coerceAtLeast(0)
                                when (appCfg.subtitleAlign) {
                                    "left" -> sv.setPadding(16, 0, shift, 0)
                                    "right" -> sv.setPadding(shift, 0, 16, 0)
                                    else -> sv.setPadding(16, 0, 16, 0)
                                }
                            }
                        },
                        onRelease = { view ->
                            view.player = null
                            if (playerViewRef === view) playerViewRef = null
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (usingWeb) {
                    NothingVideoSurface(
                        videoId = videoId!!,
                        initialStartSec = if (exoPositionSec > 1f) exoPositionSec else effectiveStartSec,
                        zoomScale = zoomScale,
                        autoSkipAds = appCfg.autoSkipAds,
                        subtitleSizeSp = appCfg.subtitleSizeSp,
                        subtitleAlign = appCfg.subtitleAlign,
                        controller = webController,
                        onStateUpdate = { webState = it },
                        onDescription = { if (it.isNotBlank()) webDescription = it },
                        onChannelId = { if (it.isNotBlank()) webChannelId = it },
                        onWebStreams = { qs, _ ->
                            webExtractedQualities = qs
                        },
                        onSniffedStream = { isAudio, url, ua ->
                            sniffedUa = ua
                            if (isAudio && sniffedAudioUrl == null) sniffedAudioUrl = url
                            if (!isAudio && sniffedVideoUrl == null) sniffedVideoUrl = url
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = swapFreezeFrame != null,
                    enter = fadeIn(tween(0)),
                    exit = fadeOut(tween(110)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    swapFreezeFrame?.let { bmp ->
                        androidx.compose.foundation.Image(
                            bitmap = bmp,
                            contentDescription = null,
                            contentScale = if (isFullscreen && isZoomFill) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().background(Color.Black)
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLoadingPoster,
                    enter = fadeIn(tween(100)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        if (!initialVideo.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = initialVideo.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        val hasSavedStart = effectiveStartSec > 5f && !compactMini && !inPip
                        if (isYtUiMode) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(38.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .nothingDotGrid(spacing = 16.dp, dotRadius = 0.8.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = NothingColors.Red,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (hasSavedStart) "Загрузка с ${YouTubeRepository.formatDuration(effectiveStartSec.toLong())}..." else "Загрузка...",
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                val videoChapters = remember(resolvedDescription, durSec) {
                    parseChaptersFromDescription(resolvedDescription, durSec)
                }
                val storyboardLevel = remember(metaState.ruMeta?.storyboardSpec, durSec) {
                    parseStoryboardSpec(metaState.ruMeta?.storyboardSpec.orEmpty(), durSec)
                }
                if (!compactMini && !inPip && isYtUiMode) {
                    YouTubeNativePlayerHud(
                        visible = controlsVisible && isVideoReady,
                        swipeGesturesEnabled = hudCfg.swipeGesturesEnabled,
                        brightnessOnLeft = hudCfg.brightnessOnLeft,
                        brightnessZonePercent = hudCfg.brightnessZonePercent,
                        volumeZonePercent = hudCfg.volumeZonePercent,
                        doubleTapSeekEnabled = hudCfg.doubleTapSeekEnabled,
                        doubleTapSeekSec = hudCfg.doubleTapSeekSec,
                        safeDoubleTapZone = hudCfg.safeDoubleTapZone,
                        holdSpeedEnabled = hudCfg.holdSpeedEnabled,
                        pinchZoomEnabled = hudCfg.pinchZoomEnabled,
                        chapters = videoChapters,
                        isPlaying = currentlyPlaying,
                        isBuffering = isBufferingNow && isVideoReady,
                        isMuted = isMutedNow,
                        isFullscreen = isFullscreen,
                        isZoomFill = isZoomFill,
                        isScreenLocked = isScreenLocked,
                        isCaptionsActive = isCaptionsActive,
                        showCaptionsQuickBtn = !isLocalFile,
                        canGoPrevious = canGoPrevious,
                        canGoNext = canGoNext,
                        videoReaction = videoReaction,
                        showFullscreenActions = !isLocalFile,
                        title = resolvedTitle,
                        channel = resolvedChannel,
                        currentSec = curSec,
                        durationSec = durSec,
                        getBufferedSec = { if (usingExo) (exoPlayer.bufferedPosition.coerceAtLeast(0L) / 1000f) else webState.bufferedSec },
                        sponsorSegments = sponsorSegments,
                        sponsorToast = sponsorToast,
                        manualSkipSponsor = if (!appCfg.autoSkipAds && appCfg.sbEnabled && isVideoReady) activeSponsor else null,
                        onManualSkipSponsor = { seg ->
                            skippedSponsorIds = skippedSponsorIds + seg.uuid
                            val targetSec = (seg.endSec + 0.15f)
                            if (usingExo) {
                                exoPlayer.setSeekParameters(SeekParameters.NEXT_SYNC)
                                exoPlayer.seekTo((targetSec * 1000f).toLong())
                                exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                                if (!exoPlayer.playWhenReady) exoPlayer.playWhenReady = true
                            } else {
                                webController.fastSkipTo(targetSec)
                            }
                            NothingHaptics.tick()
                            com.nothingtube.app.data.UsageStatsManager.recordSponsorSkip((seg.endSec - seg.startSec).coerceAtLeast(0f))
                            sponsorToast = "${SponsorBlockApi.categoryLabel(seg.category)} пропущено"
                        },
                        onUnlockScreen = {
                            isScreenLocked = false
                            controlsVisible = true
                            hudTouchNonce++
                        },
                        onQuickToggleCaptions = {
                            hudTouchNonce++
                            if (usingExo) {
                                val subs = directDetails?.subtitles.orEmpty()
                                if (selectedDirectSubtitle != null) selectedDirectSubtitle = null
                                else if (subs.isNotEmpty()) selectedDirectSubtitle = subs.first()
                                else { settingsSubPage = "subtitles"; showSettingsSheet = true }
                            } else {
                                captionsEnabled = !captionsEnabled
                                webController.setCaptions(captionsEnabled)
                            }
                        },
                        onOpenSettings = {
                            hudTouchNonce++
                            settingsSubPage = "main"
                            showSettingsSheet = true
                        },
                        onOpenChapters = { showChaptersSheet = true },
                        onScrubChange = { dragging, sec, frac ->
                            scrubDragging = dragging
                            scrubSec = sec
                            scrubFraction = frac
                        },
                        onSpeedBoostChange = { boosted ->
                            if (boosted && blockIfWpHostLocked()) return@YouTubeNativePlayerHud
                            isSpeedBoost = boosted
                            val targetRate = if (boosted) hudCfg.holdSpeedRate else playbackRate
                            if (usingExo) exoPlayer.setPlaybackSpeed(targetRate) else webController.setPlaybackRate(targetRate)
                        },
                        onGestureOverlay = { lbl, frac, isBr ->
                            gestureLabel = lbl
                            gestureFraction = frac
                            gestureIsBrightness = isBr
                        },
                        onSetZoomFill = { fill -> hudTouchNonce++; isZoomFill = fill },
                        onToggleHud = { controlsVisible = !controlsVisible; hudTouchNonce++ },
                        onCollapse = { controlsVisible = false; dismissDragPx = 0f; handleCollapse() },
                        onPrevious = { if (!blockIfWpHostLocked() && canGoPrevious) { hudTouchNonce++; onPreviousVideo(curSec) } },
                        onNext = {
                            if (!blockIfWpHostLocked() && canGoNext) {
                                hudTouchNonce++
                                val fromQ = if (!hasForwardHistory) com.nothingtube.app.data.PlaybackQueueManager.popNext() else null
                                onNextVideo(curSec, fromQ ?: nextCandidate)
                            }
                        },
                        onPlayPause = {
                            if (blockIfWpHostLocked() || isBufferingNow) return@YouTubeNativePlayerHud
                            hudTouchNonce++
                            if (usingExo) { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() } else webController.togglePlayPause()
                        },
                        onSeekTo = { target ->
                            if (blockIfWpHostLocked()) return@YouTubeNativePlayerHud
                            hudTouchNonce++
                            val safeT = target.coerceIn(0f, durSec.coerceAtLeast(1f))
                            if (usingExo) {
                                exoPositionSec = safeT
                                seekHoldUntilMs = android.os.SystemClock.elapsedRealtime() + 700L
                                try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
                                exoPlayer.seekTo((safeT * 1000f).toLong())
                            } else {
                                webState = webState.copy(isBuffering = true, isPlaying = false)
                                webController.seekTo(safeT)
                            }
                        },
                        onSeekBy = { delta ->
                            if (blockIfWpHostLocked()) return@YouTubeNativePlayerHud
                            hudTouchNonce++
                            if (usingExo) {
                                val maxMs = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: Long.MAX_VALUE
                                val nextMs = (exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceIn(0L, maxMs)
                                exoPositionSec = nextMs / 1000f
                                seekHoldUntilMs = android.os.SystemClock.elapsedRealtime() + 650L
                                try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
                                exoPlayer.seekTo(nextMs)
                            } else {
                                webState = webState.copy(isBuffering = true, isPlaying = false)
                                webController.seekBy(delta)
                            }
                        },
                        onToggleMute = {
                            hudTouchNonce++
                            if (usingExo) { exoMuted = !exoMuted; exoPlayer.volume = if (exoMuted) 0f else 1f } else webController.toggleMute()
                        },
                        onToggleZoomFill = { hudTouchNonce++; isZoomFill = !isZoomFill },
                        onToggleFullscreen = { hudTouchNonce++; if (isFullscreen) exitFullscreen() else isFullscreen = true },
                        onLike = {
                            hudTouchNonce++
                            val next = if (videoReaction == 1) 0 else 1
                            WatchHistoryManager.setVideoReaction(videoReactionKey, next)
                            UserLibraryManager.setLikedVideo(initialVideo.copy(title = resolvedTitle, channel = resolvedChannel, avatarUrl = directDetails?.avatarUrl ?: initialVideo.avatarUrl, channelUrl = resolvedChannelUrl), next == 1)
                            if (!videoId.isNullOrBlank()) scope.launch { YouTubeInteractionsApi.sendVideoReaction(videoId, next) }
                        },
                        onDislike = {
                            hudTouchNonce++
                            val next = if (videoReaction == -1) 0 else -1
                            WatchHistoryManager.setVideoReaction(videoReactionKey, next)
                            if (next == -1) UserLibraryManager.setLikedVideo(initialVideo, false)
                            if (!videoId.isNullOrBlank()) scope.launch { YouTubeInteractionsApi.sendVideoReaction(videoId, next) }
                        },
                        onOpenComments = { hudTouchNonce++; showCommentsSheet = true },
                        onShare = {
                            hudTouchNonce++
                            (activity as? MainActivity)?.suppressPipTemporarily()
                            try {
                                val shareUrl = videoId?.let { "https://youtu.be/$it" } ?: initialVideo.url
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareUrl) }, "Поделиться видео"))
                            } catch (_: Throwable) {}
                        },
                        onSwipeDownProgress = { px -> if (!isFullscreen) dismissDragPx = px },
                        onSwipeDownDismiss = {
                            dismissDragPx = 0f
                            if (isFullscreen) exitFullscreen() else if (android.os.SystemClock.elapsedRealtime() - playerOpenedAtMs >= 800L) { controlsVisible = false; handleCollapse() }
                        }
                    )
                } else if (!compactMini && !inPip) {
                NothingPlayerHud(
                    visible = controlsVisible && isVideoReady,
                    swipeGesturesEnabled = hudCfg.swipeGesturesEnabled,
                    brightnessOnLeft = hudCfg.brightnessOnLeft,
                    brightnessZonePercent = hudCfg.brightnessZonePercent,
                    volumeZonePercent = hudCfg.volumeZonePercent,
                    isSpeedBoost = isSpeedBoost,
                    chapters = videoChapters,
                    heatmapPoints = metaState.heatmapPoints,
                    onOpenChapters = { showChaptersSheet = true },
                    onScrubChange = { dragging, sec, frac ->
                        scrubDragging = dragging
                        scrubSec = sec
                        scrubFraction = frac
                    },
                    hudButtonScale = hudCfg.hudButtonScale,
                    hudShowCaptions = hudCfg.hudShowCaptions,
                    hudShowPrevNext = hudCfg.hudShowPrevNext,
                    hudShowZoomBtn = hudCfg.hudShowZoomBtn,
                    hudShowMuteBtn = hudCfg.hudShowMuteBtn,
                    hudShowChapter = hudCfg.hudShowChapter,
                    hudShowActionsRow = hudCfg.hudShowActionsRow,
                    hudActionsAlign = hudCfg.hudActionsAlign,
                    doubleTapSeekEnabled = hudCfg.doubleTapSeekEnabled,
                    doubleTapSeekSec = hudCfg.doubleTapSeekSec,
                    safeDoubleTapZone = hudCfg.safeDoubleTapZone,
                    holdSpeedEnabled = hudCfg.holdSpeedEnabled,
                    pinchZoomEnabled = hudCfg.pinchZoomEnabled,
                    onSetZoomFill = { fill ->
                        hudTouchNonce++
                        isZoomFill = fill
                    },
                    onSpeedBoostChange = { boosted ->
                        if (boosted && blockIfWpHostLocked()) return@NothingPlayerHud
                        isSpeedBoost = boosted
                        val targetRate = if (boosted) hudCfg.holdSpeedRate else playbackRate
                        if (usingExo) exoPlayer.setPlaybackSpeed(targetRate) else webController.setPlaybackRate(targetRate)
                    },
                    onGestureOverlay = { lbl, frac, isBr ->
                        gestureLabel = lbl
                        gestureFraction = frac
                        gestureIsBrightness = isBr
                    },
                    isPlaying = currentlyPlaying,
                    isBuffering = isBufferingNow && isVideoReady,
                    isMuted = isMutedNow,
                    isFullscreen = isFullscreen,
                    isZoomFill = isZoomFill,
                    isScreenLocked = isScreenLocked,
                    isCaptionsActive = isCaptionsActive,
                    showCaptionsQuickBtn = !isLocalFile,
                    canGoPrevious = canGoPrevious,
                    canGoNext = canGoNext,
                    videoReaction = videoReaction,
                    showFullscreenActions = !isLocalFile,
                    onLike = {
                        hudTouchNonce++
                        val next = if (videoReaction == 1) 0 else 1
                        WatchHistoryManager.setVideoReaction(videoReactionKey, next)
                        UserLibraryManager.setLikedVideo(
                            initialVideo.copy(
                                title = resolvedTitle,
                                channel = resolvedChannel,
                                avatarUrl = directDetails?.avatarUrl ?: initialVideo.avatarUrl,
                                channelUrl = resolvedChannelUrl
                            ),
                            next == 1
                        )
                        if (!videoId.isNullOrBlank()) {
                            scope.launch { YouTubeInteractionsApi.sendVideoReaction(videoId, next) }
                        }
                    },
                    onDislike = {
                        hudTouchNonce++
                        val next = if (videoReaction == -1) 0 else -1
                        WatchHistoryManager.setVideoReaction(videoReactionKey, next)
                        if (next == -1) {
                            UserLibraryManager.setLikedVideo(initialVideo, false)
                        }
                        if (!videoId.isNullOrBlank()) {
                            scope.launch { YouTubeInteractionsApi.sendVideoReaction(videoId, next) }
                        }
                    },
                    onOpenComments = {
                        hudTouchNonce++
                        showCommentsSheet = true
                    },
                    onShare = {
                        hudTouchNonce++
                        (activity as? MainActivity)?.suppressPipTemporarily()
                        try {
                            val shareUrl = videoId?.let { "https://youtu.be/$it" } ?: initialVideo.url
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareUrl)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Поделиться видео"))
                        } catch (_: Throwable) {
                        }
                    },
                    qualityBadge = topQualityBadge,
                    getBufferedSec = { if (usingExo) (exoPlayer.bufferedPosition.coerceAtLeast(0L) / 1000f) else webState.bufferedSec },
                    onOpenQuality = {
                        hudTouchNonce++
                        settingsSubPage = "quality"
                        showSettingsSheet = true
                    },
                    onOpenWatchParty = {
                        hudTouchNonce++
                        showWatchPartySheet = true
                    },
                    onCollapse = {
                        controlsVisible = false
                        dismissDragPx = 0f
                        handleCollapse()
                    },
                    title = resolvedTitle,
                    channel = resolvedChannel,
                    currentSec = curSec,
                    durationSec = durSec,
                    sponsorSegments = sponsorSegments,
                    sponsorToast = sponsorToast,
                    manualSkipSponsor = if (!appCfg.autoSkipAds && appCfg.sbEnabled && isVideoReady) activeSponsor else null,
                    onManualSkipSponsor = { seg ->
                        skippedSponsorIds = skippedSponsorIds + seg.uuid
                        val targetSec = (seg.endSec + 0.15f)
                        if (usingExo) {
                            exoPlayer.setSeekParameters(SeekParameters.NEXT_SYNC)
                            exoPlayer.seekTo((targetSec * 1000f).toLong())
                            exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                            if (!exoPlayer.playWhenReady) exoPlayer.playWhenReady = true
                        } else {
                            webController.fastSkipTo(targetSec)
                        }
                        NothingHaptics.tick()
                        com.nothingtube.app.data.UsageStatsManager.recordSponsorSkip((seg.endSec - seg.startSec).coerceAtLeast(0f))
                        sponsorToast = "${SponsorBlockApi.categoryLabel(seg.category).uppercase()} ПРОПУЩЕНО"
                    },
                    onUnlockScreen = {
                        isScreenLocked = false
                        controlsVisible = true
                        hudTouchNonce++
                    },
                    onQuickToggleCaptions = {
                        hudTouchNonce++
                        if (usingExo) {
                            val subs = directDetails?.subtitles.orEmpty()
                            if (selectedDirectSubtitle != null) {
                                selectedDirectSubtitle = null
                            } else if (subs.isNotEmpty()) {
                                selectedDirectSubtitle = subs.first()
                            } else {
                                settingsSubPage = "subtitles"
                                showSettingsSheet = true
                            }
                        } else {
                            captionsEnabled = !captionsEnabled
                            webController.setCaptions(captionsEnabled)
                        }
                    },
                    onOpenSettings = {
                        hudTouchNonce++
                        settingsSubPage = "main"
                        showSettingsSheet = true
                    },
                    onToggleHud = {
                        controlsVisible = !controlsVisible
                        hudTouchNonce++
                    },
                    onPrevious = {
                        if (!blockIfWpHostLocked() && canGoPrevious) {
                            hudTouchNonce++
                            onPreviousVideo(curSec)
                        }
                    },
                    onNext = {
                        if (!blockIfWpHostLocked() && canGoNext) {
                            hudTouchNonce++
                            val fromQ = if (!hasForwardHistory) com.nothingtube.app.data.PlaybackQueueManager.popNext() else null
                            onNextVideo(curSec, fromQ ?: nextCandidate)
                        }
                    },
                    onPlayPause = {
                        if (blockIfWpHostLocked() || isBufferingNow) return@NothingPlayerHud
                        hudTouchNonce++
                        if (usingExo) {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        } else {
                            webController.togglePlayPause()
                        }
                    },
                    onSeekTo = { target ->
                        if (blockIfWpHostLocked()) return@NothingPlayerHud
                        hudTouchNonce++
                        val safeT = target.coerceIn(0f, durSec.coerceAtLeast(1f))
                        if (usingExo) {
                            exoPositionSec = safeT
                            seekHoldUntilMs = android.os.SystemClock.elapsedRealtime() + 700L
                            try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
                            exoPlayer.seekTo((safeT * 1000f).toLong())
                        } else {
                            webState = webState.copy(isBuffering = true, isPlaying = false)
                            webController.seekTo(safeT)
                        }
                    },
                    onSeekBy = { delta ->
                        if (blockIfWpHostLocked()) return@NothingPlayerHud
                        hudTouchNonce++
                        if (usingExo) {
                            val maxMs = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: Long.MAX_VALUE
                            val nextMs = (exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceIn(0L, maxMs)
                            exoPositionSec = nextMs / 1000f
                            seekHoldUntilMs = android.os.SystemClock.elapsedRealtime() + 650L
                            try { exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC) } catch (_: Throwable) {}
                            exoPlayer.seekTo(nextMs)
                        } else {
                            webState = webState.copy(isBuffering = true, isPlaying = false)
                            webController.seekBy(delta)
                        }
                    },
                    onToggleMute = {
                        hudTouchNonce++
                        if (usingExo) {
                            exoMuted = !exoMuted
                            exoPlayer.volume = if (exoMuted) 0f else 1f
                        } else {
                            webController.toggleMute()
                        }
                    },
                    onToggleZoomFill = {
                        hudTouchNonce++
                        isZoomFill = !isZoomFill
                    },
                    onSwipeDownProgress = { px -> if (!isFullscreen) dismissDragPx = px },
                    onSwipeDownDismiss = {
                        dismissDragPx = 0f
                        if (isFullscreen) {
                            exitFullscreen()
                        } else if (android.os.SystemClock.elapsedRealtime() - playerOpenedAtMs >= 800L) {
                            controlsVisible = false
                            handleCollapse()
                        }
                    },
                    onSwipeUpMoreVideos = {
                        if (isFullscreen && !isLocalFile) {
                            controlsVisible = false
                            showMoreVideosDrawer = true
                        }
                    },
                    onToggleFullscreen = {
                        hudTouchNonce++
                        if (isFullscreen) {
                            exitFullscreen()
                        } else {
                            isFullscreen = true
                        }
                    }
                )
                }
                if (!compactMini && !inPip) {
                    if (loadTimedOut && showLoadingPoster) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC08090D))
                                .padding(horizontal = 20.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Видео не удалось загрузить",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Возможно, это платный фильм (DRM) или сбой сети",
                                    color = Color(0xFFB5B8C4),
                                    fontSize = 11.5.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF232632))
                                        .clickable {
                                            loadTimedOut = false
                                            nativeErrorCount = 0
                                            forceSkipHls = false
                                            retriedAfter403 = false
                                            useWebFallback = false
                                            exoFirstFrame = false
                                            webHadReady = false
                                            webState = WebPlayerState()
                                            streamReloadNonce++
                                        }
                                        .padding(horizontal = 16.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Повторить", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    val showTopRestartBtn = !loadTimedOut && (showLoadingPoster || (!exoFirstFrame && !webHadReady && isBufferingNow)) && effectiveStartSec > 5f && !isWpHostLocked
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showTopRestartBtn,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(140)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xE6141720))
                                .border(0.8.dp, Color(0x40FFFFFF), CircleShape)
                                .clickable { restartFromBeginning() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "С начала (0:00)",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                    WatchPartyFloatingReactionsOverlay(modifier = Modifier.fillMaxSize())
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showStatsForNerds && statsSnapshot != null,
                        enter = fadeIn(tween(170)) + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = if (controlsVisible) 50.dp else 10.dp)
                    ) {
                        statsSnapshot?.let { snap ->
                            StatsForNerdsOverlay(
                                stats = snap,
                                onOpenCodecTest = { showCodecTestDialog = true },
                                onClose = { showStatsForNerds = false }
                            )
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isDigestMode && heatmapPeaks.isNotEmpty(),
                        enter = fadeIn(tween(170)) + scaleIn(initialScale = 0.92f),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (controlsVisible) 50.dp else 12.dp)
                    ) {
                        if (heatmapPeaks.isNotEmpty()) {
                            DigestModeBanner(
                                currentIdx = digestPeakIndex.coerceIn(0, heatmapPeaks.lastIndex),
                                total = heatmapPeaks.size,
                                secondsLeft = digestRemainingSec,
                                onNextPeak = {
                                    if (digestPeakIndex + 1 < heatmapPeaks.size) digestPeakIndex++ else isDigestMode = false
                                },
                                onStop = { isDigestMode = false }
                            )
                        }
                    }
                    if (false && isDigestMode && heatmapPeaks.isNotEmpty()) {
                        DigestModeBanner(
                            currentIdx = digestPeakIndex.coerceIn(0, heatmapPeaks.lastIndex),
                            total = heatmapPeaks.size,
                            secondsLeft = digestRemainingSec,
                            onNextPeak = {
                                if (digestPeakIndex + 1 < heatmapPeaks.size) digestPeakIndex++ else isDigestMode = false
                            },
                            onStop = { isDigestMode = false },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (controlsVisible) 50.dp else 12.dp)
                        )
                    }
                    val wpBannerMsg by com.nothingtube.app.data.WatchPartyManager.bannerText.collectAsState()
                    if (wpRoomState.isActive && !controlsVisible && !showLoadingPoster) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x8A0E1015))
                                .clickable {
                                    NothingHaptics.tick()
                                    showWatchPartySheet = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Чат комнаты",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            if (wpRoomState.unreadChatCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF30D158))
                                )
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !wpBannerMsg.isNullOrBlank() && !controlsVisible && !isSpeedBoost && gestureLabel == null && qualitySwitchToast == null,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 48.dp, end = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xCC0E1015))
                                .clickable { showWatchPartySheet = true }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = wpBannerMsg ?: "",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    VotVideoStatusBadge(
                        videoId = videoId,
                        onToggle = { com.nothingtube.app.data.YandexVotManager.toggleForVideo(videoId, resolvedTitle, durSec) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 12.dp, top = if (controlsVisible) 50.dp else 12.dp)
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = qualitySwitchToast != null && !isSpeedBoost && gestureLabel == null,
                        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.82f, stiffness = 440f)),
                        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(160)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (controlsVisible) 50.dp else 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xDC0A0A10))
                                .border(0.9.dp, Color(0x55FFFFFF), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 4.5.dp)
                        ) {
                            Text(
                                text = qualitySwitchToast ?: "",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    if (sleepMinutes != 0 && qualitySwitchToast == null && !isSpeedBoost && gestureLabel == null) {
                        val badgeTxt = if (sleepMinutes == -1) {
                            "Сон: конец видео"
                        } else {
                            val leftMin = (((sleepEndMs - System.currentTimeMillis()).coerceAtLeast(0L) + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                            "Сон: $leftMin мин"
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (controlsVisible) 50.dp else 12.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC0A0A10))
                                .border(0.9.dp, NothingColors.Red.copy(alpha = 0.78f), CircleShape)
                                .clickable {
                                    settingsSubPage = "sleep"
                                    showSettingsSheet = true
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = badgeTxt,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = !compactMini && !inPip && isSpeedBoost,
                    enter = fadeIn(tween(130)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f)),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.90f, animationSpec = tween(140)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xDD0A0A0D))
                            .border(1.dp, NothingColors.Red, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${if (hudCfg.holdSpeedRate % 1f == 0f) hudCfg.holdSpeedRate.toInt() else hudCfg.holdSpeedRate}X УСКОРЕНИЕ",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp
                        )
                    }
                }
                if (!compactMini && !inPip && gestureLabel != null) {
                    val sc = hudCfg.gestureHudScale.coerceIn(0.75f, 1.8f)
                    val barColor = if (gestureIsBrightness) Color(0xFFFFB300) else NothingColors.Red
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clip(CircleShape)
                            .background(Color(0xE60A0A0D))
                            .border(1.dp, Color(0x66FFFFFF), CircleShape)
                            .padding(horizontal = (12f * sc).dp, vertical = (7f * sc).dp)
                    ) {
                        Icon(
                            imageVector = if (gestureIsBrightness) Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (gestureIsBrightness) Color(0xFFFFB300) else Color.White,
                            modifier = Modifier.size((16f * sc).dp)
                        )
                        Spacer(modifier = Modifier.width((8f * sc).dp))
                        Box(
                            modifier = Modifier
                                .width((74f * sc).dp)
                                .height((4.5f * sc).dp)
                                .clip(CircleShape)
                                .background(Color(0x44FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(gestureFraction.coerceIn(0f, 1f))
                                    .height((4.5f * sc).dp)
                                    .background(barColor)
                            )
                        }
                        Spacer(modifier = Modifier.width((8f * sc).dp))
                        Text(
                            text = "${(gestureFraction * 100).toInt()}%",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = (10.5f * sc).sp
                        )
                    }
                }
                if (!compactMini && !inPip && scrubDragging) {
                    ScrubPreviewOverlay(
                        dragSec = scrubSec,
                        fraction = scrubFraction,
                        containerWidth = maxWidth,
                        isFullscreen = isFullscreen,
                        storyboardLevel = storyboardLevel,
                        fallbackThumbnailUrl = initialVideo.thumbnailUrl,
                        chapters = videoChapters,
                        currentSec = curSec,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
                if (inPip && durSec > 1f) {
                    val pipFrac = (curSec / durSec).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color(0x40FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(pipFrac)
                                .height(2.5.dp)
                                .background(NothingColors.Red)
                        )
                    }
                }

                if (isDockedMini) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                NothingHaptics.tick()
                                onExpand()
                            }
                    )
                }
                if (compactMini && !isDockedMini && isYtUiMode) {
                    val ytMiniFrac = if (durSec > 1f) (curSec / durSec).coerceIn(0f, 1f) else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (miniControlsVisible) {
                                    NothingHaptics.tick()
                                    onExpand()
                                } else {
                                    miniControlsVisible = true
                                    miniTouchNonce++
                                }
                            }
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = miniControlsVisible || !currentlyPlaying,
                            enter = fadeIn(tween(130)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0x52000000))) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (blockIfWpHostLocked()) return@clickable
                                            miniTouchNonce++
                                            NothingHaptics.tap()
                                            if (usingExo) {
                                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            } else {
                                                webController.togglePlayPause()
                                            }
                                        }
                                ) {
                                    Icon(
                                        imageVector = if (currentlyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (currentlyPlaying) "Пауза" else "Пуск",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            NothingHaptics.tick()
                                            onClose()
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Закрыть",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(Color(0x40FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ytMiniFrac)
                                    .height(2.5.dp)
                                    .background(Color(0xFFFF0033))
                            )
                        }
                    }
                } else if (compactMini && !isDockedMini) {
                    CompactMiniPlayerOverlay(
                        title = resolvedTitle,
                        curSec = curSec,
                        durSec = durSec,
                        miniControlsVisible = miniControlsVisible,
                        currentlyPlaying = currentlyPlaying,
                        isMutedNow = isMutedNow,
                        canGoNext = canGoNext,
                        playbackRate = playbackRate,
                        onTapOverlay = {
                            if (miniControlsVisible) {
                                onExpand()
                            } else {
                                miniControlsVisible = true
                                miniTouchNonce++
                            }
                        },
                        onCycleSize = {
                            miniTouchNonce++
                            NothingHaptics.tick()
                            miniWidthDp = when {
                                miniWidthDp < 200f -> 236f
                                miniWidthDp < 265f -> maxMiniW.coerceAtMost(300f)
                                else -> 178f
                            }
                        },
                        onCycleSpeed = {
                            if (blockIfWpHostLocked()) return@CompactMiniPlayerOverlay
                            miniTouchNonce++
                            NothingHaptics.tick()
                            val nextRate = when {
                                playbackRate < 1.2f -> 1.5f
                                playbackRate < 1.8f -> 2.0f
                                else -> 1.0f
                            }
                            playbackRate = nextRate
                            if (usingExo) exoPlayer.setPlaybackSpeed(nextRate) else webController.setPlaybackRate(nextRate)
                        },
                        onClose = onClose,
                        onSeekBy = { delta ->
                            if (blockIfWpHostLocked()) return@CompactMiniPlayerOverlay
                            miniTouchNonce++
                            NothingHaptics.tick()
                            if (usingExo) {
                                exoPlayer.seekTo((exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceAtLeast(0L))
                            } else {
                                webController.seekBy(delta)
                            }
                        },
                        onNext = {
                            if (blockIfWpHostLocked()) return@CompactMiniPlayerOverlay
                            miniTouchNonce++
                            NothingHaptics.tick()
                            if (canGoNext) onNextVideo(curSec, nextCandidate)
                        },
                        onTogglePlay = {
                            if (blockIfWpHostLocked()) return@CompactMiniPlayerOverlay
                            miniTouchNonce++
                            NothingHaptics.tap()
                            if (usingExo) {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            } else {
                                webController.togglePlayPause()
                            }
                        },
                        onToggleMute = {
                            miniTouchNonce++
                            NothingHaptics.tick()
                            if (usingExo) {
                                exoMuted = !exoMuted
                                exoPlayer.volume = if (exoMuted) 0f else 1f
                            } else {
                                webController.toggleMute()
                            }
                        },
                        onExpand = onExpand
                    )
                }
            }
            if (isDockedMini) {
                val isLightMini = NothingColors.isLightTheme
                val miniFg = if (isLightMini) Color(0xFF111318) else Color(0xFFF3F4F7)
                val miniSubFg = if (isLightMini) Color(0xFF555966) else Color(0xFFADAFB9)
                val playBg = if (isYtUiMode) Color.Transparent else if (isLightMini) Color(0xFFEDEEF2) else Color(0x26FFFFFF)
                val closeBg = if (isLightMini) Color(0xFFEDEEF2) else Color(0x1EFFFFFF)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resolvedTitle,
                        color = miniFg,
                        fontWeight = if (isYtUiMode) FontWeight.Normal else FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = resolvedChannel,
                        color = miniSubFg,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(playBg)
                        .clickable {
                            if (blockIfWpHostLocked()) return@clickable
                            NothingHaptics.tap()
                            if (usingExo) {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            } else {
                                webController.togglePlayPause()
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (currentlyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (currentlyPlaying) "Пауза" else "Пуск",
                        tint = miniFg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(closeBg)
                        .clickable {
                            NothingHaptics.tick()
                            onClose()
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = miniFg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            }
            if (isDockedMini && durSec > 1f) {
                val dockedFrac = (curSec / durSec).coerceIn(0f, 1f)
                val redLuma = NothingColors.Red.red * 0.299f + NothingColors.Red.green * 0.587f + NothingColors.Red.blue * 0.114f
                val barTrack = if (NothingColors.isLightTheme) Color(0x1F111318) else Color(0x33FFFFFF)
                val barFill = when {
                    isYtUiMode -> Color(0xFFFF0033)
                    !NothingColors.isLightTheme && redLuma < 0.16f -> Color(0xFFF3F4F7)
                    else -> NothingColors.Red
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(barTrack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(dockedFrac)
                            .height(2.5.dp)
                            .background(barFill)
                    )
                }
            }

            var showFeedAfterPip by remember { mutableStateOf(!inPip) }
            LaunchedEffect(inPip) {
                if (inPip) {
                    showFeedAfterPip = false
                } else {
                    delay(140L)
                    showFeedAfterPip = true
                }
            }
            if (!isFullscreen && !compactMini && !inPip && showFeedAfterPip) {
                PlayerPortraitFeedSection(
                    listState = listState,
                    data = PortraitFeedUiData(
                        isLocalFile = isLocalFile,
                        isLoggedIn = isLoggedIn,
                        hasBottomNav = false,
                        initialVideo = initialVideo,
                        videoId = videoId,
                        videoReactionKey = videoReactionKey,
                        videoReaction = videoReaction,
                        directDetails = directDetails,
                        fetchedVotes = metaState.fetchedVotes,
                        ruMeta = metaState.ruMeta,
                        resolvedTitle = resolvedTitle,
                        resolvedChannel = resolvedChannel,
                        resolvedDescription = resolvedDescription,
                        resolvedChannelUrl = resolvedChannelUrl,
                        descriptionExpanded = descriptionExpanded,
                        downloadBanner = downloadBanner,
                        comments = metaState.comments,
                        commentsTotalCount = metaState.commentsTotalCount,
                        commentsDisabled = metaState.commentsDisabled,
                        commentsLoading = metaState.commentsLoading,
                        relatedItems = if (isLocalFile) offlinePlaylist else filteredRelatedItems,
                        relatedLoading = relatedLoading,
                        relatedLoadingMore = relatedLoadingMore
                    ),
                    actions = PortraitFeedActions(
                        onToggleDescription = { descriptionExpanded = !descriptionExpanded },
                        onOpenChannel = { chUrl, chName, chAv -> onOpenChannel(chUrl, chName, chAv, initialVideo.url) },
                        onDownloadBanner = { downloadBanner = it },
                        onOpenWatchParty = { showWatchPartySheet = true },
                        onToggleRuDub = { com.nothingtube.app.data.YandexVotManager.toggleForVideo(videoId, resolvedTitle, durSec) },
                        onOpenDownload = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    ActivityCompat.requestPermissions(
                                        activity,
                                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                        1001
                                    )
                                }
                            }
                            showDownloadDialog = true
                        },
                        onReloadStream = {
                            nativeErrorCount = 0
                            forceSkipHls = false
                            retriedAfter403 = false
                            useWebFallback = false
                            exoFirstFrame = false
                            webHadReady = false
                            webState = WebPlayerState()
                            streamReloadNonce++
                        },
                        onOpenComments = { showCommentsSheet = true },
                        onSelectRelated = { rel -> onSelectVideo(rel, curSec) },
                        onOpenMoreMenu = { showMoreMenuSheet = true }
                    )
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showDownloadDialog && !compactMini && !inPip,
            enter = scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)) + fadeIn(tween(180)),
            exit = scaleOut(targetScale = 0.94f, animationSpec = tween(160)) + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            DownloadQualityOverlay(
                choices = downloadChoices,
                isLoading = directLoading || downloadQualitiesLoading,
                errorText = if (directLoading || downloadQualitiesLoading) null else directError,
                videoId = videoId,
                videoTitle = resolvedTitle,
                alreadyDownloaded = hasOfflineCopy,
                onRetry = {
                    directError = null
                    downloadFetchNonce++
                },
                onDismiss = { showDownloadDialog = false },
                onSelect = { opt, wantRuDub ->
                    VideoDownloadManager.startDownload(
                        context = context,
                        title = resolvedTitle,
                        quality = opt,
                        userAgent = opt.userAgent,
                        videoId = videoId,
                        preferRussianDub = wantRuDub,
                        durationSec = durSec,
                        channel = resolvedChannel,
                        avatarUrl = directDetails?.avatarUrl ?: initialVideo.avatarUrl,
                        thumbnailUrl = initialVideo.thumbnailUrl,
                        channelUrl = resolvedChannelUrl
                    )
                    showDownloadDialog = false
                    downloadBanner = if (wantRuDub) {
                        "Загрузка ${opt.label} (RU озвучка) запущена — смотри вкладку ФАЙЛЫ"
                    } else {
                        "Загрузка ${opt.label} запущена — смотри вкладку ФАЙЛЫ"
                    }
                }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showSettingsSheet && !compactMini && !inPip,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(dampingRatio = 0.86f, stiffness = 400f)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(180, easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f))) + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val exactQualityOptions = remember(
                metaState.ruMeta?.availableHeights,
                directDetails?.qualities,
                webState.realHeights,
                webState.availableQualities,
                useMasterHls,
                usingExo,
                settingsQualityEntries
            ) {
                buildExactQualityOptions(
                    ruHeights = metaState.ruMeta?.availableHeights,
                    directQualities = directDetails?.qualities,
                    webRealHeights = webState.realHeights,
                    webAvailableQualities = webState.availableQualities,
                    useMasterHls = useMasterHls,
                    usingExo = usingExo,
                    settingsQualityEntries = settingsQualityEntries
                )
            }
            YouTubePlayerSettingsSheet(
                isFullscreen = isFullscreen,
                subPage = settingsSubPage,
                onSubPageChange = { settingsSubPage = it },
                isLocalFile = playFromLocal,
                usingExo = usingExo,
                qualitySummary = currentQualitySummary,
                qualityOptions = exactQualityOptions,
                selectedQualityId = currentQualitySelectedId,
                onSelectQuality = { id ->
                    when {
                        useMasterHls -> {
                            val h = if (id == "auto") 0 else (id.toIntOrNull() ?: 0)
                            swapFreezeFrame = captureSwapFreezeFrameSync(playerViewRef)
                            seamlessSwitchInProgress = true
                            awaitingSwapFrame = true
                            hlsTargetHeight = h
                            isAutoQualityMode = (h == 0)
                            qualitySwitchToast = if (h == 0) "Режим Авто включён" else "Применяю ${formatHeightLabel(h)}..."
                        }
                        usingExo -> {
                            if (id == "auto") {
                                isAutoQualityMode = true
                                recentBufferingStalls = 0
                                lastAutoSwitchAtMs = android.os.SystemClock.elapsedRealtime()
                                val pool = nativeVideoQualities.filter { !it.isHls }.ifEmpty { nativeVideoQualities }
                                val autoTarget = pickAutoTargetQuality(
                                    qualities = pool,
                                    bitrateBps = bandwidthMeter.bitrateEstimate,
                                    isWifi = AppSettings.isWifiConnected(context),
                                    currentQuality = selectedDirectQuality,
                                    recentStalls = 0
                                )
                                if (autoTarget != null && autoTarget.videoUrl != selectedDirectQuality?.videoUrl) {
                                    pendingDirectQuality = autoTarget
                                    qualitySwitchToast = "Авто: подгрузка ${autoTarget.label}..."
                                } else {
                                    pendingDirectQuality = null
                                    qualitySwitchToast = "Режим Авто включён"
                                }
                            } else {
                                isAutoQualityMode = false
                                val picked = nativeVideoQualities.firstOrNull { it.label == id }
                                if (picked != null && picked.videoUrl != selectedDirectQuality?.videoUrl) {
                                    pendingDirectQuality = picked
                                } else {
                                    pendingDirectQuality = null
                                }
                            }
                        }
                        else -> {
                            selectedWebQuality = id
                            webController.setQuality(id)
                        }
                    }
                    showSettingsSheet = false
                },
                rateSummary = rateSummary,
                selectedRate = playbackRate,
                onSelectRate = { rate ->
                    if (!blockIfWpHostLocked()) {
                        playbackRate = rate
                        if (usingExo) exoPlayer.setPlaybackSpeed(rate) else webController.setPlaybackRate(rate)
                    }
                    showSettingsSheet = false
                },
                captionsSummary = captionsSummary,
                captionsEnabled = isCaptionsActive,
                exoSubtitles = directDetails?.subtitles.orEmpty(),
                selectedExoSubtitle = selectedDirectSubtitle,
                onToggleWebCaptions = {
                    captionsEnabled = !captionsEnabled
                    webController.setCaptions(captionsEnabled)
                    showSettingsSheet = false
                },
                onSelectExoSubtitle = { sub ->
                    selectedDirectSubtitle = sub
                    showSettingsSheet = false
                },
                autoSkipAds = appCfg.autoSkipAds,
                onToggleAutoSkipAds = { AppSettings.setAutoSkipAds(it) },
                aiEnhanceMode = appCfg.aiEnhanceMode,
                aiEnhanceStrength = appCfg.aiEnhanceStrength,
                onSelectAiMode = { AppSettings.setAiEnhanceMode(it) },
                onChangeAiStrength = { AppSettings.setAiEnhanceStrength(it) },
                onOpenGestureZones = {
                    showSettingsSheet = false
                    showPlayerGestureDialog = true
                },
                onOpenPlayerCustomizer = {
                    showSettingsSheet = false
                    showPlayerCustomizerDialog = true
                },
                sleepMinutes = sleepMinutes,
                sleepEndMs = sleepEndMs,
                onSelectSleepMinutes = { mins ->
                    sleepMinutes = mins
                    sleepEndMs = if (mins > 0) System.currentTimeMillis() + mins * 60_000L else 0L
                },
                audioTrackSummary = if (com.nothingtube.app.data.YandexVotManager.isActiveFor(videoId)) {
                    com.nothingtube.app.data.YandexVotManager.state.value.sourceLabel ?: "Русский"
                } else {
                    "Оригинал"
                },
                onOpenAudioTracks = {
                    showSettingsSheet = false
                    com.nothingtube.app.data.YandexVotManager.toggleForVideo(videoId, resolvedTitle, durSec)
                },
                onLockScreen = {
                    isScreenLocked = true
                    controlsVisible = false
                    showSettingsSheet = false
                },
                onOpenRoadMode = {
                    showSettingsSheet = false
                    if (isFullscreen) exitFullscreen()
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            ActivityCompat.requestPermissions(
                                activity,
                                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                1002
                            )
                        }
                    }
                    isRoadMode = true
                },
                onOpenDownload = {
                    showSettingsSheet = false
                    showDownloadDialog = true
                },
                onReloadStream = {
                    showSettingsSheet = false
                    nativeErrorCount = 0
                    forceSkipHls = false
                    retriedAfter403 = false
                    useWebFallback = false
                    exoFirstFrame = false
                    webHadReady = false
                    webState = WebPlayerState()
                    streamReloadNonce++
                },
                onDismiss = { showSettingsSheet = false }
            )
        }

        if (showPlayerGestureDialog) {
            com.nothingtube.app.ui.components.GestureZoneSettingsDialog(
                onDismiss = { showPlayerGestureDialog = false }
            )
        }
        if (showPlayerCustomizerDialog) {
            com.nothingtube.app.ui.components.UiCustomizerDialog(
                initialBlock = "player",
                onDismiss = { showPlayerCustomizerDialog = false }
            )
        }
        PlayerSecondaryModalsHost(
            state = SecondaryModalsState(
                isFullscreen = isFullscreen,
                compactMini = compactMini,
                isInPipMode = inPip,
                showWatchPartySheet = showWatchPartySheet,
                showChaptersSheet = showChaptersSheet,
                descriptionExpanded = descriptionExpanded,
                showCommentsSheet = showCommentsSheet,
                isRoadMode = isRoadMode,
                initialVideo = initialVideo,
                latestHistoryVideo = latestHistoryVideo,
                directDetails = directDetails,
                fetchedVotes = metaState.fetchedVotes,
                ruMeta = metaState.ruMeta,
                videoReaction = videoReaction,
                resolvedTitle = resolvedTitle,
                resolvedChannel = resolvedChannel,
                resolvedDescription = resolvedDescription,
                resolvedChannelUrl = resolvedChannelUrl,
                curSec = curSec,
                durSec = durSec,
                currentlyPlaying = currentlyPlaying,
                isBufferingNow = isBufferingNow,
                isVideoReady = isVideoReady,
                playbackRate = playbackRate,
                sleepMinutes = sleepMinutes,
                canGoPrevious = canGoPrevious,
                canGoNext = canGoNext,
                comments = metaState.comments,
                commentsTotalCount = metaState.commentsTotalCount,
                commentsDisabled = metaState.commentsDisabled,
                commentsLoading = metaState.commentsLoading,
                commentsLoadingMore = metaState.commentsLoadingMore,
                hasMoreComments = metaState.commentsNextPage != null,
                commentsError = metaState.commentsError
            ),
            actions = SecondaryModalsActions(
                onDismissWatchParty = { showWatchPartySheet = false },
                onDismissChapters = { showChaptersSheet = false },
                onDismissDescription = { descriptionExpanded = false },
                onDismissComments = { showCommentsSheet = false },
                onExitRoadMode = { isRoadMode = false },
                onSeekTo = { target ->
                    if (!blockIfWpHostLocked()) {
                        if (usingExo) {
                            exoPlayer.seekTo((target * 1000f).toLong())
                        } else {
                            webState = webState.copy(isBuffering = true, isPlaying = false)
                            webController.seekTo(target)
                        }
                    }
                },
                onSeekBy = { delta ->
                    if (!blockIfWpHostLocked()) {
                        if (usingExo) {
                            val next = (exoPlayer.currentPosition + (delta * 1000f).toLong()).coerceAtLeast(0L)
                            exoPlayer.seekTo(next)
                        } else {
                            webState = webState.copy(isBuffering = true, isPlaying = false)
                            webController.seekBy(delta)
                        }
                    }
                },
                onTogglePlay = {
                    if (!blockIfWpHostLocked()) {
                        if (usingExo) {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        } else {
                            webController.togglePlayPause()
                        }
                    }
                },
                onPrevious = { if (!blockIfWpHostLocked() && canGoPrevious) onPreviousVideo(curSec) },
                onNext = { if (!blockIfWpHostLocked() && canGoNext) onNextVideo(curSec, nextCandidate) },
                onCycleSpeed = {
                    if (!blockIfWpHostLocked()) {
                        val speeds = listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 0.75f)
                        val nextRate = speeds[(speeds.indexOf(playbackRate) + 1) % speeds.size]
                        playbackRate = nextRate
                        if (usingExo) exoPlayer.setPlaybackSpeed(nextRate) else webController.setPlaybackRate(nextRate)
                    }
                },
                onCycleSleepTimer = {
                    val nextMin = when (sleepMinutes) {
                        0 -> 15
                        15 -> 30
                        30 -> 60
                        else -> 0
                    }
                    sleepMinutes = nextMin
                    sleepEndMs = if (nextMin > 0) System.currentTimeMillis() + nextMin * 60_000L else 0L
                },
                onOpenChannel = { chUrl, chName, chAvatar -> onOpenChannel(chUrl, chName, chAvatar, initialVideo.url) },
                onSelectVideo = { nextCard -> onSelectVideo(nextCard, curSec) },
                onLoadMoreComments = { metaState.loadMore(scope, initialVideo.url) },
                onRetryComments = { metaState.retry(scope, initialVideo.url) }
            )
        )

        if (!isFullscreen && !compactMini && !inPip && appCfg.newYearModeEnabled && appCfg.snowOverContent && !isYtUiMode) {
            com.nothingtube.app.ui.components.NewYearForegroundSnowOverlay(
                liteMode = appCfg.liteModeEnabled,
                intensity = appCfg.snowIntensity,
                speed = appCfg.snowSpeed,
                modifier = Modifier.fillMaxSize()
            )
            com.nothingtube.app.ui.components.NewYearSnowDriftsOverlay(
                liteMode = appCfg.liteModeEnabled,
                intensity = appCfg.snowIntensity,
                speed = appCfg.snowSpeed,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showMoreVideosDrawer && isFullscreen && !compactMini && !inPip && !isLocalFile,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 400f)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(170)
            ) + fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            MoreVideosDrawerOverlay(
                currentVideoUrl = initialVideo.url,
                channelName = resolvedChannel,
                channelUrl = resolvedChannelUrl,
                relatedItems = filteredRelatedItems,
                fallbackVideos = fallbackVideos,
                isFullscreen = isFullscreen,
                onSelectVideo = { picked ->
                    showMoreVideosDrawer = false
                    onSelectVideo(picked, curSec)
                },
                onDismiss = { showMoreVideosDrawer = false }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showMoreMenuSheet && !compactMini && !inPip,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(170)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(170)) + fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerQuickMoreSheet(
                isLocalFile = isLocalFile,
                localFileUrl = initialVideo.url,
                queueCount = playbackQueue.size,
                topMomentsCount = heatmapPeaks.size,
                isDigestActive = isDigestMode,
                statsForNerdsEnabled = showStatsForNerds,
                onToggleStatsForNerds = { showStatsForNerds = !showStatsForNerds },
                onOpenTranscriptSearch = { showTranscriptSearchSheet = true },
                onOpenTopMoments = { showPeaksSheet = true },
                onOpenQueue = { showQueueSheet = true },
                onCaptureScreenshot = {
                    scope.launch {
                        val msg = com.nothingtube.app.data.FrameCaptureHelper.captureToGallery(context, playerViewRef, resolvedTitle)
                        downloadBanner = msg
                    }
                },
                onExportBanner = { downloadBanner = it },
                onOpenDownload = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            ActivityCompat.requestPermissions(
                                activity,
                                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                1001
                            )
                        }
                    }
                    showDownloadDialog = true
                },
                onToggleRuDub = { com.nothingtube.app.data.YandexVotManager.toggleForVideo(videoId, resolvedTitle, durSec) },
                onOpenWatchParty = { showWatchPartySheet = true },
                onReloadStream = {
                    nativeErrorCount = 0
                    forceSkipHls = false
                    retriedAfter403 = false
                    useWebFallback = false
                    exoFirstFrame = false
                    webHadReady = false
                    webState = WebPlayerState()
                    streamReloadNonce++
                },
                onDismiss = { showMoreMenuSheet = false }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showQueueSheet && !compactMini && !inPip,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(170)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(170)) + fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlaybackQueueOverlaySheet(
                queue = playbackQueue,
                onPlayItem = { idx, item ->
                    com.nothingtube.app.data.PlaybackQueueManager.removeAt(idx)
                    showQueueSheet = false
                    onSelectVideo(item, curSec)
                },
                onMoveItem = { from, to -> com.nothingtube.app.data.PlaybackQueueManager.move(from, to) },
                onRemoveItem = { idx -> com.nothingtube.app.data.PlaybackQueueManager.removeAt(idx) },
                onClearQueue = { com.nothingtube.app.data.PlaybackQueueManager.clear() },
                onDismiss = { showQueueSheet = false }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showTranscriptSearchSheet && !compactMini && !inPip,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(170)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(170)) + fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            TranscriptSearchSheet(
                videoId = videoId,
                subtitles = directDetails?.subtitles.orEmpty(),
                isFullscreen = isFullscreen,
                onSeekTo = { target ->
                    if (usingExo) exoPlayer.seekTo((target * 1000f).toLong()) else webController.seekTo(target)
                },
                onDismiss = { showTranscriptSearchSheet = false }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showPeaksSheet && !compactMini && !inPip && heatmapPeaks.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)) + fadeIn(tween(170)),
            exit = slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(170)) + fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            HeatmapPeaksSheet(
                peaks = heatmapPeaks,
                currentSec = curSec,
                isDigestActive = isDigestMode,
                isFullscreen = isFullscreen,
                onSelectPeak = { pk ->
                    isDigestMode = false
                    if (usingExo) exoPlayer.seekTo((pk.startSec * 1000f).toLong()) else webController.seekTo(pk.startSec)
                },
                onToggleDigest = {
                    if (isDigestMode) {
                        isDigestMode = false
                    } else {
                        digestPeakIndex = 0
                        isDigestMode = true
                    }
                },
                onDismiss = { showPeaksSheet = false }
            )
        }

        if (showCodecTestDialog) {
            DeviceCodecTestDialog(onDismiss = { showCodecTestDialog = false })
        }
    }
}

@Composable
private fun PlayerSettingsOverlay(
    isFullscreen: Boolean,
    subPage: String,
    onSubPageChange: (String) -> Unit,
    isLocalFile: Boolean,
    usingExo: Boolean,
    qualitySummary: String,
    qualityEntries: List<SettingsQualityEntry>,
    selectedQualityId: String,
    onSelectQuality: (String) -> Unit,
    rateSummary: String,
    selectedRate: Float,
    onSelectRate: (Float) -> Unit,
    captionsSummary: String,
    captionsEnabled: Boolean,
    exoSubtitles: List<SubtitleOption>,
    selectedExoSubtitle: SubtitleOption?,
    onToggleWebCaptions: () -> Unit,
    onSelectExoSubtitle: (SubtitleOption?) -> Unit,
    autoSkipAds: Boolean,
    onToggleAutoSkipAds: (Boolean) -> Unit,
    onLockScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = remember { listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f) }

    Box(
        contentAlignment = if (isFullscreen) Alignment.Center else Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .heightIn(max = if (isFullscreen) 320.dp else 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Border)
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (subPage != "main") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubPageChange("main") }
                            .padding(bottom = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = NothingColors.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (subPage) {
                                "quality" -> "КАЧЕСТВО"
                                "speed" -> "СКОРОСТЬ ВОСПРОИЗВЕДЕНИЯ"
                                else -> "СУБТИТРЫ"
                            },
                            color = NothingColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                when (subPage) {
                    "quality" -> {
                        qualityEntries.forEach { entry ->
                            SettingsOptionRow(
                                label = entry.label,
                                selected = entry.id == selectedQualityId,
                                onClick = { onSelectQuality(entry.id) }
                            )
                        }
                    }

                    "speed" -> {
                        speeds.forEach { sp ->
                            val lbl = if (sp == 1f) "Обычная (1x)" else "${sp}x"
                            SettingsOptionRow(
                                label = lbl,
                                selected = selectedRate == sp,
                                onClick = { onSelectRate(sp) }
                            )
                        }
                    }

                    "subtitles" -> {
                        if (!usingExo) {
                            SettingsOptionRow(
                                label = "Выключить субтитры",
                                selected = !captionsEnabled,
                                onClick = { if (captionsEnabled) onToggleWebCaptions() else onDismiss() }
                            )
                            SettingsOptionRow(
                                label = "Включить субтитры",
                                selected = captionsEnabled,
                                onClick = { if (!captionsEnabled) onToggleWebCaptions() else onDismiss() }
                            )
                        } else {
                            SettingsOptionRow(
                                label = "Выкл",
                                selected = selectedExoSubtitle == null,
                                onClick = { onSelectExoSubtitle(null) }
                            )
                            if (exoSubtitles.isEmpty()) {
                                Text(
                                    text = "Для этого видео субтитры недоступны",
                                    color = NothingColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            } else {
                                exoSubtitles.forEach { sub ->
                                    SettingsOptionRow(
                                        label = sub.label,
                                        selected = selectedExoSubtitle?.url == sub.url,
                                        onClick = { onSelectExoSubtitle(sub) }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (!isLocalFile && qualityEntries.isNotEmpty()) {
                            SettingsMenuRow(
                                icon = Icons.Rounded.Tune,
                                title = "Качество",
                                value = qualitySummary,
                                showArrow = true,
                                onClick = { onSubPageChange("quality") }
                            )
                        }
                        SettingsMenuRow(
                            icon = Icons.Rounded.Speed,
                            title = "Скорость воспроизведения",
                            value = rateSummary,
                            showArrow = true,
                            onClick = { onSubPageChange("speed") }
                        )
                        if (!isLocalFile) {
                            SettingsMenuRow(
                                icon = Icons.Rounded.ClosedCaption,
                                title = "Субтитры",
                                value = captionsSummary,
                                showArrow = true,
                                onClick = { onSubPageChange("subtitles") }
                            )
                        }
                        SettingsMenuRow(
                            icon = Icons.Rounded.Lock,
                            title = "Блокировка экрана",
                            value = "",
                            showArrow = false,
                            onClick = onLockScreen
                        )
                        if (!isLocalFile) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(SponsorGreen)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = "Автопропуск рекламы",
                                        color = NothingColors.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = autoSkipAds,
                                    onCheckedChange = onToggleAutoSkipAds,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NothingColors.White,
                                        checkedTrackColor = NothingColors.Red,
                                        uncheckedThumbColor = NothingColors.TextSecondary,
                                        uncheckedTrackColor = NothingColors.SurfaceElevated,
                                        uncheckedBorderColor = NothingColors.Border
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    value: String,
    showArrow: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = NothingColors.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                color = NothingColors.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (value.isNotBlank()) {
                Text(
                    text = value,
                    color = NothingColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
            if (showArrow) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = NothingColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NothingColors.SurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Text(
            text = label,
            color = if (selected) NothingColors.Red else NothingColors.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = NothingColors.Red,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DownloadQualityOverlay(
    choices: List<VideoQualityOption>,
    isLoading: Boolean,
    errorText: String?,
    videoId: String? = null,
    videoTitle: String = "",
    alreadyDownloaded: Boolean = false,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (VideoQualityOption, Boolean) -> Unit
) {
    var wantRuDub by remember(videoId, videoTitle) {
        mutableStateOf(com.nothingtube.app.data.YandexVotManager.shouldDefaultRuDubForDownload(videoId, videoTitle))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .heightIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "СКАЧАТЬ ВИДЕО",
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.6.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = NothingColors.TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDismiss() }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (alreadyDownloaded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x2230D158))
                            .border(0.8.dp, Color(0x8830D158), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF30D158), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Уже скачано — сейчас играет без интернета",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (!videoId.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NothingColors.SurfaceElevated)
                            .border(
                                1.dp,
                                if (wantRuDub) Color(0xFF30D158).copy(alpha = 0.65f) else NothingColors.Border,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { wantRuDub = !wantRuDub }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Русская озвучка (Яндекс / YT)",
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = if (wantRuDub) "Скачает с русским переводом" else "Оригинальная аудиодорожка",
                                color = NothingColors.TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = wantRuDub,
                            onCheckedChange = { wantRuDub = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF30D158),
                                uncheckedThumbColor = NothingColors.TextSecondary,
                                uncheckedTrackColor = NothingColors.Surface,
                                uncheckedBorderColor = NothingColors.Border
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (isLoading && choices.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = NothingColors.Red,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "ПОИСК ДОСТУПНЫХ РАЗРЕШЕНИЙ...",
                            color = NothingColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                } else if (choices.isEmpty()) {
                    Text(
                        text = errorText ?: "Потоки для скачивания не получены на текущем IP.",
                        color = NothingColors.Red,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    NothingPillTag(
                        text = "ПОВТОРИТЬ ПОИСК",
                        accent = true,
                        onClick = onRetry
                    )
                } else {
                    Text(
                        text = "ВЫБЕРИ РАЗРЕШЕНИЕ:",
                        color = NothingColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEach { opt ->
                            val tag = when {
                                opt.height <= 1 -> "M4A АУДИО"
                                opt.isHls -> "HLS → MP4"
                                opt.isVideoOnly -> "MP4 + ЗВУК"
                                else -> "MP4"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NothingColors.SurfaceElevated)
                                    .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
                                    .clickable { onSelect(opt, wantRuDub) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = opt.label,
                                    color = NothingColors.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = tag,
                                    color = if (opt.height >= 720) NothingColors.Red else NothingColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    if (isLoading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = NothingColors.Red,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ищем 720P / 1080P...",
                                color = NothingColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    } else if (choices.none { it.height >= 480 }) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NothingPillTag(
                            text = "НАЙТИ 720P / 1080P",
                            accent = true,
                            onClick = onRetry
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NothingPlayerHud(
    visible: Boolean,
    swipeGesturesEnabled: Boolean = true,
    brightnessOnLeft: Boolean = true,
    brightnessZonePercent: Int = 35,
    volumeZonePercent: Int = 35,
    hudButtonScale: Float = 1.0f,
    hudShowCaptions: Boolean = true,
    hudShowPrevNext: Boolean = true,
    hudShowZoomBtn: Boolean = true,
    hudShowMuteBtn: Boolean = true,
    hudShowChapter: Boolean = true,
    hudShowActionsRow: Boolean = true,
    hudActionsAlign: String = "start",
    doubleTapSeekEnabled: Boolean = true,
    doubleTapSeekSec: Int = 10,
    safeDoubleTapZone: Boolean = true,
    holdSpeedEnabled: Boolean = true,
    pinchZoomEnabled: Boolean = true,
    onSetZoomFill: (Boolean) -> Unit = {},
    isSpeedBoost: Boolean = false,
    chapters: List<VideoChapter> = emptyList(),
    heatmapPoints: List<Float> = emptyList(),
    onOpenChapters: () -> Unit = {},
    onScrubChange: (Boolean, Float, Float) -> Unit = { _, _, _ -> },
    onSpeedBoostChange: (Boolean) -> Unit = {},
    onGestureOverlay: (String?, Float, Boolean) -> Unit = { _, _, _ -> },
    isPlaying: Boolean,
    isBuffering: Boolean,
    isMuted: Boolean,
    isFullscreen: Boolean,
    isZoomFill: Boolean,
    isScreenLocked: Boolean,
    isCaptionsActive: Boolean,
    showCaptionsQuickBtn: Boolean,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    videoReaction: Int = 0,
    showFullscreenActions: Boolean = false,
    onLike: () -> Unit = {},
    onDislike: () -> Unit = {},
    onOpenComments: () -> Unit = {},
    onShare: () -> Unit = {},
    qualityBadge: String = "HD",
    getBufferedSec: () -> Float = { 0f },
    onOpenQuality: () -> Unit = {},
    onOpenWatchParty: () -> Unit = {},
    onCollapse: () -> Unit = {},
    title: String,
    channel: String,
    currentSec: Float,
    durationSec: Float,
    sponsorSegments: List<SponsorSegment>,
    sponsorToast: String?,
    manualSkipSponsor: SponsorSegment?,
    onManualSkipSponsor: (SponsorSegment) -> Unit,
    onUnlockScreen: () -> Unit,
    onQuickToggleCaptions: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleHud: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onSeekBy: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onSwipeDownProgress: (Float) -> Unit = {},
    onSwipeDownDismiss: () -> Unit = {},
    onSwipeUpMoreVideos: () -> Unit = {},
    onToggleZoomFill: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    val hudContext = LocalContext.current
    val hudActivity = hudContext as? Activity
    val hudScope = rememberCoroutineScope()
    val dismissThresholdPx = androidx.compose.ui.platform.LocalDensity.current.density * 120f
    val audioManager = remember(hudContext) { hudContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val currentOnToggleHud by rememberUpdatedState(onToggleHud)
    val currentOnCollapse by rememberUpdatedState(onCollapse)
    val currentOnSwipeProgress by rememberUpdatedState(onSwipeDownProgress)
    val currentOnSwipeDismiss by rememberUpdatedState(onSwipeDownDismiss)
    val currentOnSwipeUpMore by rememberUpdatedState(onSwipeUpMoreVideos)
    val currentVisible by rememberUpdatedState(visible)
    val currentOnSeekBy by rememberUpdatedState(onSeekBy)
    val currentOnSpeedBoost by rememberUpdatedState(onSpeedBoostChange)
    val currentOnGestureOverlay by rememberUpdatedState(onGestureOverlay)
    val currentOnOpenChapters by rememberUpdatedState(onOpenChapters)
    val currentOnScrubChange by rememberUpdatedState(onScrubChange)
    var suppressNextTap by remember { mutableStateOf(false) }
    var lastBoostEndMs by remember { mutableStateOf(0L) }
    val currentSwipeGestures by rememberUpdatedState(swipeGesturesEnabled)
    val currentBrightnessOnLeft by rememberUpdatedState(brightnessOnLeft)
    val currentBrightnessZonePct by rememberUpdatedState(brightnessZonePercent)
    val currentVolumeZonePct by rememberUpdatedState(volumeZonePercent)
    val currentLocked by rememberUpdatedState(isScreenLocked)
    val currentFullscreen by rememberUpdatedState(isFullscreen)
    val currentDtapEnabled by rememberUpdatedState(doubleTapSeekEnabled)
    val currentDtapSec by rememberUpdatedState(doubleTapSeekSec)
    val currentSafeDtap by rememberUpdatedState(safeDoubleTapZone)
    val currentHoldEnabled by rememberUpdatedState(holdSpeedEnabled)
    val currentPinchZoom by rememberUpdatedState(pinchZoomEnabled)
    val currentOnSetZoomFill by rememberUpdatedState(onSetZoomFill)
    val btnSc = hudButtonScale.coerceIn(0.75f, 1.35f)
    var isDragging by remember { mutableStateOf(false) }
    val currentScrubDragging by rememberUpdatedState(isDragging)
    var dragSec by remember { mutableStateOf(0f) }
    var boxWidth by remember { mutableStateOf(0) }
    var boxHeight by remember { mutableStateOf(1) }
    var seekBadge by remember { mutableStateOf<String?>(null) }
    var zoomBadge by remember { mutableStateOf<String?>(null) }
    var showUnlockHint by remember { mutableStateOf(false) }
    val displaySec = if (isDragging) dragSec else currentSec
    val safeMax = durationSec.coerceAtLeast(1f)
    val currentGetBuffered by rememberUpdatedState(getBufferedSec)
    var bufferedSec by remember { mutableStateOf(0f) }
    val wpState by com.nothingtube.app.data.WatchPartyManager.state.collectAsState()
    val isWpHostLockedHud = wpState.isActive && !com.nothingtube.app.data.WatchPartyManager.canControl(wpState)
    val currentWpHostLockedHud by rememberUpdatedState(isWpHostLockedHud)
    val isYtHud = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"
    val hudAccent = if (isYtHud) Color(0xFFFF0033) else NothingColors.Red
    LaunchedEffect(visible, isPlaying) {
        if (!visible) return@LaunchedEffect
        while (true) {
            bufferedSec = currentGetBuffered().coerceAtLeast(0f)
            delay(700L)
        }
    }

    LaunchedEffect(seekBadge) {
        if (seekBadge != null) {
            delay(650L)
            seekBadge = null
        }
    }

    LaunchedEffect(zoomBadge) {
        if (zoomBadge != null) {
            delay(1200L)
            zoomBadge = null
        }
    }

    LaunchedEffect(showUnlockHint) {
        if (showUnlockHint) {
            delay(2500L)
            showUnlockHint = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                boxWidth = it.width
                if (it.height > 0) boxHeight = it.height
            }
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                val dragSlop = touchSlop * 1.45f
                val doubleTapWindowMs = 250L
                val doubleTapSlopPx = touchSlop * 4.2f
                var lastTapTimeMs = 0L
                var lastTapPos = Offset.Zero
                var pendingSingleTapJob: kotlinx.coroutines.Job? = null

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.isConsumed) return@awaitEachGesture
                    val startPos = down.position
                    var mode = 0
                    var curLevel = 0.5f
                    var totalDown = 0f
                    var totalUp = 0f
                    var zoomAccum = 1f
                    var zoomTriggered = false
                    var consumedByChild = false

                    val canStartHold = !currentLocked && !currentWpHostLockedHud && currentHoldEnabled && !(boxHeight > 0 && startPos.y > boxHeight * 0.78f)
                    val holdJob = if (canStartHold) {
                        hudScope.launch {
                            delay(340L)
                            if (mode == 0 && !consumedByChild) {
                                mode = 4
                                pendingSingleTapJob?.cancel()
                                pendingSingleTapJob = null
                                NothingHaptics.tick()
                                currentOnSpeedBoost(true)
                            }
                        }
                    } else null

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed }
                            if (active.isEmpty()) {
                                if (event.changes.any { it.isConsumed }) consumedByChild = true
                                break
                            }

                            if (active.size >= 2) {
                                holdJob?.cancel()
                                if (mode == 4) currentOnSpeedBoost(false)
                                if (mode == 1 || mode == 2) currentOnGestureOverlay(null, 0f, true)
                                if (mode == 3) currentOnSwipeProgress(0f)
                                mode = 5
                                if (!currentLocked && currentFullscreen && currentPinchZoom) {
                                    val z = event.calculateZoom()
                                    if (z != 1f) {
                                        zoomAccum *= z
                                        event.changes.forEach { it.consume() }
                                        if (!zoomTriggered && zoomAccum > 1.15f) {
                                            zoomTriggered = true
                                            currentOnSetZoomFill(true)
                                            zoomBadge = "РАСТЯНУТО НА ВЕСЬ ЭКРАН"
                                            NothingHaptics.tick()
                                        } else if (!zoomTriggered && zoomAccum < 0.86f) {
                                            zoomTriggered = true
                                            currentOnSetZoomFill(false)
                                            zoomBadge = "ИСХОДНЫЙ РАЗМЕР"
                                            NothingHaptics.tick()
                                        }
                                    }
                                }
                                continue
                            }

                            val change = event.changes.firstOrNull { it.id == down.id } ?: continue

                            if (mode == 4) {
                                change.consume()
                                continue
                            }
                            if (mode == 5) continue

                            if (change.isConsumed && mode == 0) {
                                consumedByChild = true
                                holdJob?.cancel()
                                continue
                            }

                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            if (mode == 0) {
                                val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                if (dist > dragSlop) {
                                    holdJob?.cancel()
                                    val isUpward = currentFullscreen && dy < 0f && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.15f
                                    if (currentLocked || currentScrubDragging) {
                                        mode = 6
                                    } else if (isUpward && (!currentVisible || boxHeight <= 0 || startPos.y < boxHeight * 0.72f)) {
                                        if (currentFullscreen && currentSwipeGestures && boxWidth > 0 && startPos.y < boxHeight * 0.72f) {
                                            val leftIsBr = currentBrightnessOnLeft
                                            val leftFrac = (if (leftIsBr) currentBrightnessZonePct else currentVolumeZonePct).coerceIn(15, 50) / 100f
                                            val rightFrac = (if (leftIsBr) currentVolumeZonePct else currentBrightnessZonePct).coerceIn(15, 50) / 100f
                                            mode = when {
                                                startPos.x < boxWidth * leftFrac -> if (leftIsBr) 1 else 2
                                                startPos.x > boxWidth * (1f - rightFrac) -> if (leftIsBr) 2 else 1
                                                else -> 7
                                            }
                                            if (mode == 1) {
                                                val attr = hudActivity?.window?.attributes?.screenBrightness ?: -1f
                                                curLevel = if (attr in 0f..1f) attr else 0.5f
                                            } else if (mode == 2) {
                                                val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                val curV = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                curLevel = curV.toFloat() / maxV.toFloat()
                                            }
                                        } else {
                                            mode = 7
                                        }
                                    } else if (boxHeight > 0 && startPos.y > boxHeight * 0.62f) {
                                        mode = 6
                                    } else if (kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.15f) {
                                        if (currentFullscreen && currentSwipeGestures && boxWidth > 0) {
                                            val leftIsBr = currentBrightnessOnLeft
                                            val leftFrac = (if (leftIsBr) currentBrightnessZonePct else currentVolumeZonePct).coerceIn(15, 50) / 100f
                                            val rightFrac = (if (leftIsBr) currentVolumeZonePct else currentBrightnessZonePct).coerceIn(15, 50) / 100f
                                            mode = when {
                                                startPos.x < boxWidth * leftFrac -> if (leftIsBr) 1 else 2
                                                startPos.x > boxWidth * (1f - rightFrac) -> if (leftIsBr) 2 else 1
                                                else -> 3
                                            }
                                            if (mode == 1) {
                                                val attr = hudActivity?.window?.attributes?.screenBrightness ?: -1f
                                                curLevel = if (attr in 0f..1f) attr else 0.5f
                                            } else if (mode == 2) {
                                                val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                val curV = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                curLevel = curV.toFloat() / maxV.toFloat()
                                            }
                                        } else {
                                            mode = 3
                                        }
                                    } else {
                                        mode = 6
                                    }
                                }
                            }

                            val deltaY = change.position.y - change.previousPosition.y
                            when (mode) {
                                1 -> {
                                    change.consume()
                                    val delta = -deltaY / (boxHeight.coerceAtLeast(220) * 0.85f)
                                    curLevel = (curLevel + delta).coerceIn(0.04f, 1f)
                                    hudActivity?.window?.let { win ->
                                        win.attributes = win.attributes.apply { screenBrightness = curLevel }
                                    }
                                    currentOnGestureOverlay("ЯРКОСТЬ ${(curLevel * 100).toInt()}%", curLevel, true)
                                }
                                2 -> {
                                    change.consume()
                                    val delta = -deltaY / (boxHeight.coerceAtLeast(220) * 0.85f)
                                    curLevel = (curLevel + delta).coerceIn(0f, 1f)
                                    val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val targetV = kotlin.math.round(curLevel * maxV).toInt().coerceIn(0, maxV)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetV, 0)
                                    currentOnGestureOverlay("ГРОМКОСТЬ ${(curLevel * 100).toInt()}%", curLevel, false)
                                }
                                3 -> {
                                    if (currentScrubDragging) {
                                        totalDown = 0f
                                        currentOnSwipeProgress(0f)
                                        mode = 6
                                    } else {
                                        totalDown = (totalDown + deltaY).coerceAtLeast(0f)
                                        currentOnSwipeProgress(totalDown)
                                    }
                                }
                                7 -> {
                                    change.consume()
                                    totalUp = (totalUp - deltaY).coerceAtLeast(0f)
                                }
                            }
                        }
                    } finally {
                        holdJob?.cancel()
                    }

                    when (mode) {
                        4 -> {
                            lastBoostEndMs = System.currentTimeMillis()
                            currentOnSpeedBoost(false)
                        }
                        1, 2 -> {
                            currentOnGestureOverlay(null, 0f, true)
                        }
                        3 -> {
                            if (!currentLocked && totalDown > dismissThresholdPx) {
                                currentOnSwipeDismiss()
                            } else {
                                currentOnSwipeProgress(0f)
                            }
                        }
                        7 -> {
                            if (!currentLocked && totalUp > dismissThresholdPx * 0.52f) {
                                NothingHaptics.tick()
                                currentOnSwipeUpMore()
                            }
                        }
                        0 -> {
                            if (!consumedByChild) {
                                if (currentLocked) {
                                    showUnlockHint = true
                                } else {
                                    val now = System.currentTimeMillis()
                                    val tapDist = kotlin.math.hypot(
                                        (startPos.x - lastTapPos.x).toDouble(),
                                        (startPos.y - lastTapPos.y).toDouble()
                                    ).toFloat()
                                    val inVertZone = boxHeight <= 0 || (startPos.y > boxHeight * 0.17f && startPos.y < boxHeight * 0.76f)
                                    val edgeFrac = if (currentSafeDtap) 0.33f else 0.48f
                                    val isLeftZone = boxWidth > 0 && startPos.x < boxWidth * edgeFrac
                                    val isRightZone = boxWidth > 0 && startPos.x > boxWidth * (1f - edgeFrac)
                                    val canSeek = currentDtapEnabled && inVertZone && (isLeftZone || isRightZone)

                                    if (canSeek && (now - lastTapTimeMs) <= doubleTapWindowMs && tapDist <= doubleTapSlopPx) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastTapTimeMs = 0L
                                        if (currentWpHostLockedHud) {
                                            NothingHaptics.tick()
                                            com.nothingtube.app.data.WatchPartyManager.showBanner("Управляет только ведущий комнаты", 1_800L)
                                        } else {
                                            val sec = currentDtapSec.coerceIn(5, 30)
                                            NothingHaptics.tick()
                                            if (isLeftZone) {
                                                currentOnSeekBy(-sec.toFloat())
                                                seekBadge = "-$sec СЕК"
                                            } else {
                                                currentOnSeekBy(sec.toFloat())
                                                seekBadge = "+$sec СЕК"
                                            }
                                        }
                                    } else {
                                        lastTapTimeMs = now
                                        lastTapPos = startPos
                                        pendingSingleTapJob?.cancel()
                                        if (canSeek) {
                                            pendingSingleTapJob = hudScope.launch {
                                                delay(doubleTapWindowMs)
                                                currentOnToggleHud()
                                            }
                                        } else {
                                            currentOnToggleHud()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
    ) {
        if (isBuffering && !visible && !isScreenLocked) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0xB80A0A0D))
                    .border(1.dp, NothingColors.Border, CircleShape)
            ) {
                CircularProgressIndicator(
                    color = NothingColors.Red,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        if (isScreenLocked && showUnlockHint) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
                    .clip(CircleShape)
                    .background(Color(0xE00A0A0D))
                    .border(1.dp, NothingColors.Red, CircleShape)
                    .clickable {
                        showUnlockHint = false
                        onUnlockScreen()
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = "Разблокировать",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "РАЗБЛОКИРОВАТЬ",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = visible && !isScreenLocked,
            enter = fadeIn(tween(170)),
            exit = fadeOut(tween(190)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x99000000),
                                Color(0x44000000),
                                Color(0xCC000000)
                            )
                        )
                    )
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    if (isFullscreen) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        ) {
                            HudCircleButton(
                                icon = Icons.Rounded.ArrowBack,
                                desc = "Назад",
                                size = 34.dp,
                                iconSize = 18.dp,
                                accentBorder = false,
                                onClick = onToggleFullscreen
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = channel,
                                    color = Color(0xFFB8B8C2),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            HudCircleButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                desc = "Свернуть",
                                size = 34.dp,
                                iconSize = 21.dp,
                                accentBorder = false,
                                onClick = { currentOnCollapse() }
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isYtHud) Brush.verticalGradient(listOf(Color(0x70000000), Color(0x70000000))) else Brush.verticalGradient(listOf(Color(0xCC181822), Color(0xB80A0A0F))))
                                    .then(if (isYtHud) Modifier else Modifier.border(1.dp, NothingColors.Red.copy(alpha = 0.78f), CircleShape))
                                    .clickable { onOpenQuality() }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = qualityBadge,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.6.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isFullscreen) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isYtHud) Brush.verticalGradient(listOf(Color(0x70000000), Color(0x70000000))) else Brush.verticalGradient(listOf(Color(0xCC181822), Color(0xB80A0A0F))))
                                    .then(if (isYtHud) Modifier else Modifier.border(1.dp, NothingColors.Red.copy(alpha = 0.78f), CircleShape))
                                    .clickable { onOpenQuality() }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = qualityBadge,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.6.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        if (wpState.isActive) {
                            Box {
                                HudCircleButton(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    desc = "Чат комнаты",
                                    size = (32f * btnSc).dp,
                                    iconSize = (16f * btnSc).dp,
                                    accentBorder = wpState.unreadChatCount > 0,
                                    onClick = onOpenWatchParty
                                )
                                if (wpState.unreadChatCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF30D158))
                                    )
                                }
                            }
                        }
                        if (showCaptionsQuickBtn && hudShowCaptions) {
                            HudCircleButton(
                                icon = Icons.Rounded.ClosedCaption,
                                desc = "Субтитры",
                                size = (32f * btnSc).dp,
                                iconSize = (17f * btnSc).dp,
                                accentBorder = isCaptionsActive,
                                onClick = onQuickToggleCaptions
                            )
                        }
                        HudCircleButton(
                            icon = Icons.Rounded.Settings,
                            desc = "Настройки",
                            size = (32f * btnSc).dp,
                            iconSize = (17f * btnSc).dp,
                            accentBorder = false,
                            onClick = onOpenSettings
                        )
                    }
                }

                // Центральный блок: Предыдущее — Пауза/Спиннер — Следующее
                val sideBtnDp = if (isFullscreen) (44f * btnSc).dp else (38f * btnSc).dp
                val sideIconDp = if (isFullscreen) (24f * btnSc).dp else (21f * btnSc).dp
                val playBtnDp = if (isFullscreen) (56f * btnSc).dp else (48f * btnSc).dp
                val playIconDp = if (isFullscreen) (29f * btnSc).dp else (25f * btnSc).dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 26.dp else 18.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    if (hudShowPrevNext) {
                        HudCircleButton(
                            icon = Icons.Rounded.SkipPrevious,
                            desc = "Предыдущее видео",
                            size = sideBtnDp,
                            iconSize = sideIconDp,
                            accentBorder = false,
                            enabled = canGoPrevious,
                            onClick = onPrevious
                        )
                    }
                    if (isBuffering) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(playBtnDp)
                                .clip(CircleShape)
                                .background(Color(0xB80A0A0D))
                                .border(1.dp, NothingColors.Border, CircleShape)
                        ) {
                            CircularProgressIndicator(
                                color = NothingColors.Red,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(playIconDp)
                            )
                        }
                    } else {
                        HudCircleButton(
                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            desc = if (isPlaying) "Пауза" else "Пуск",
                            size = playBtnDp,
                            iconSize = playIconDp,
                            accentBorder = true,
                            onClick = onPlayPause
                        )
                    }
                    if (hudShowPrevNext) {
                        HudCircleButton(
                            icon = Icons.Rounded.SkipNext,
                            desc = "Следующее видео",
                            size = sideBtnDp,
                            iconSize = sideIconDp,
                            accentBorder = false,
                            enabled = canGoNext,
                            onClick = onNext
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (heatmapPoints.size >= 4 && durationSec > 1f) {
                        TimelineHeatmapWave(
                            points = heatmapPoints,
                            progressFraction = (displaySec / safeMax).coerceIn(0f, 1f),
                            isDragging = isDragging,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    ) {
                        val barHeightDp by animateDpAsState(
                            targetValue = if (isDragging) 6.dp else 4.dp,
                            animationSpec = tween(140),
                            label = "barHeight"
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .height(barHeightDp)
                        ) {
                            val h = size.height
                            val w = size.width
                            val r = CornerRadius(h / 2f, h / 2f)
                            drawRoundRect(
                                color = Color(0x3DFFFFFF),
                                cornerRadius = r
                            )
                            val bufW = ((bufferedSec / safeMax).coerceIn(0f, 1f)) * w
                            if (bufW > 0f) {
                                drawRoundRect(
                                    color = Color(0x88FFFFFF),
                                    size = Size(bufW, h),
                                    cornerRadius = r
                                )
                            }
                            val playedW = ((displaySec / safeMax).coerceIn(0f, 1f)) * w
                            if (playedW > 0f) {
                                drawRoundRect(
                                    color = hudAccent,
                                    size = Size(playedW, h),
                                    cornerRadius = r
                                )
                            }
                            if (durationSec > 1f) {
                                for (seg in sponsorSegments) {
                                    val sx = ((seg.startSec / safeMax).coerceIn(0f, 1f)) * w
                                    val ex = ((seg.endSec / safeMax).coerceIn(0f, 1f)) * w
                                    val minW = 3.dp.toPx()
                                    val sw = (ex - sx).coerceAtLeast(minW).coerceAtMost((w - sx).coerceAtLeast(0f))
                                    if (sw > 0f) {
                                        drawRoundRect(
                                            color = Color(SponsorBlockApi.categoryColorArgb(seg.category)),
                                            topLeft = Offset(sx, 0f),
                                            size = Size(sw, h),
                                            cornerRadius = r
                                        )
                                    }
                                }
                            }
                        }
                        if (chapters.size > 1 && durationSec > 1f) {
                            androidx.compose.foundation.Canvas(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .padding(horizontal = 10.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                chapters.drop(1).forEach { ch ->
                                    val fx = (ch.startSec / safeMax).coerceIn(0.01f, 0.99f)
                                    val x = fx * w
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = androidx.compose.ui.geometry.Offset(x - 1.5.dp.toPx(), 0f),
                                        size = androidx.compose.ui.geometry.Size(3.dp.toPx(), h)
                                    )
                                }
                            }
                        }
                        Slider(
                            value = displaySec.coerceIn(0f, safeMax),
                            enabled = !isWpHostLockedHud,
                            onValueChange = {
                                if (!isWpHostLockedHud) {
                                    isDragging = true
                                    dragSec = it
                                    currentOnScrubChange(true, it, (it / safeMax).coerceIn(0f, 1f))
                                }
                            },
                            onValueChangeFinished = {
                                if (!isWpHostLockedHud) {
                                    onSeekTo(dragSec)
                                    isDragging = false
                                    currentOnScrubChange(false, dragSec, (dragSec / safeMax).coerceIn(0f, 1f))
                                }
                            },
                            valueRange = 0f..safeMax,
                            colors = SliderDefaults.colors(
                                thumbColor = hudAccent,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val activeChapter = remember(chapters, displaySec) { findCurrentChapter(chapters, displaySec) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Text(
                                text = "${YouTubeRepository.formatDuration(displaySec.toLong())} / ${YouTubeRepository.formatDuration(durationSec.toLong())}",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                            if (activeChapter != null && hudShowChapter) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(CircleShape)
                                        .background(Color(0x66000000))
                                        .clickable { currentOnOpenChapters() }
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = activeChapter.title,
                                        color = Color(0xFFEAEAF0),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Главы",
                                        tint = Color(0xFFD0D0D8),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isFullscreen && hudShowZoomBtn) {
                                HudCircleButton(
                                    icon = Icons.Rounded.AspectRatio,
                                    desc = "Заполнить экран",
                                    size = (30f * btnSc).dp,
                                    iconSize = (16f * btnSc).dp,
                                    accentBorder = isZoomFill,
                                    onClick = onToggleZoomFill
                                )
                            }
                            if (hudShowMuteBtn) {
                                HudCircleButton(
                                    icon = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    desc = "Звук",
                                    size = (30f * btnSc).dp,
                                    iconSize = (16f * btnSc).dp,
                                    accentBorder = isMuted,
                                    onClick = onToggleMute
                                )
                            }
                            HudCircleButton(
                                icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                desc = "Полный экран",
                                size = (30f * btnSc).dp,
                                iconSize = (16f * btnSc).dp,
                                accentBorder = false,
                                onClick = onToggleFullscreen
                            )
                        }
                    }
                    if (isFullscreen && showFullscreenActions && hudShowActionsRow) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val actionRowArr = when (hudActionsAlign) {
                            "center" -> Arrangement.Center
                            "end" -> Arrangement.End
                            else -> Arrangement.Start
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = actionRowArr,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HudCircleButton(
                                    icon = Icons.Rounded.ThumbUp,
                                    desc = "Лайк",
                                    size = (30f * btnSc).dp,
                                    iconSize = (15f * btnSc).dp,
                                    accentBorder = videoReaction == 1,
                                    onClick = onLike
                                )
                                HudCircleButton(
                                    icon = Icons.Rounded.ThumbDown,
                                    desc = "Дизлайк",
                                    size = (30f * btnSc).dp,
                                    iconSize = (15f * btnSc).dp,
                                    accentBorder = videoReaction == -1,
                                    onClick = onDislike
                                )
                                HudCircleButton(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    desc = "Комментарии",
                                    size = (30f * btnSc).dp,
                                    iconSize = (15f * btnSc).dp,
                                    accentBorder = false,
                                    onClick = onOpenComments
                                )
                                HudCircleButton(
                                    icon = Icons.Rounded.Share,
                                    desc = "Поделиться",
                                    size = (30f * btnSc).dp,
                                    iconSize = (15f * btnSc).dp,
                                    accentBorder = false,
                                    onClick = onShare
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x9A0E1015))
                                        .clickable {
                                            NothingHaptics.tick()
                                            currentOnSwipeUpMore()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Ещё видео",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size((16f * btnSc).dp)
                                            .graphicsLayer { rotationZ = 180f }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Ещё видео",
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (wpState.isActive) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xCC0A0A0D))
                                            .border(1.dp, Color(0xFF30D158).copy(alpha = 0.85f), CircleShape)
                                            .clickable(onClick = onOpenWatchParty)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = "Чат комнаты",
                                            tint = Color(0xFF30D158),
                                            modifier = Modifier.size((15f * btnSc).dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        val unread = if (wpState.unreadChatCount > 0) " • +${wpState.unreadChatCount}" else ""
                                        Text(
                                            text = "ВМЕСТЕ (${wpState.memberCount})$unread",
                                            color = Color.White,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (seekBadge != null) {
            Box(
                modifier = Modifier
                    .align(if (seekBadge!!.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 24.dp)
                    .clip(CircleShape)
                    .background(Color(0xD80A0A0D))
                    .border(1.dp, NothingColors.Red, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = seekBadge ?: "",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        if (zoomBadge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .clip(CircleShape)
                    .background(Color(0xE00A0A0D))
                    .border(1.dp, Color(0x66FFFFFF), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = zoomBadge ?: "",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        if (sponsorToast != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .clip(CircleShape)
                    .background(Color(0xE00A0A0D))
                    .border(1.dp, SponsorGreen, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = sponsorToast,
                    color = SponsorGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.1.sp
                )
            }
        }

        if (manualSkipSponsor != null && !isScreenLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = if (visible) 74.dp else 14.dp)
                    .clip(CircleShape)
                    .background(Color(0xE00A0A0D))
                    .border(1.dp, SponsorGreen, CircleShape)
                    .clickable { onManualSkipSponsor(manualSkipSponsor) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "ПРОПУСТИТЬ СПОНСОРА",
                    color = SponsorGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun HudCircleButton(
    icon: ImageVector,
    desc: String,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    accentBorder: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isYtBtn = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"
    val btnInteraction = remember { MutableInteractionSource() }
    val hitSize = if (size < 42.dp) 42.dp else size
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(hitSize)
            .clickable(
                interactionSource = btnInteraction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.38f)
                .pressScale(btnInteraction, 0.90f)
                .clip(CircleShape)
                .background(
                    if (isYtBtn) Brush.verticalGradient(listOf(Color(0x70000000), Color(0x70000000)))
                    else Brush.verticalGradient(listOf(Color(0xCC181822), Color(0xB80A0A0F)))
                )
                .then(
                    if (isYtBtn) {
                        if (accentBorder) Modifier.border(1.dp, Color(0x55FFFFFF), CircleShape) else Modifier
                    } else {
                        Modifier.border(
                            1.dp,
                            if (accentBorder) Brush.verticalGradient(listOf(NothingColors.Red, NothingColors.Red.copy(alpha = 0.55f)))
                            else Brush.verticalGradient(listOf(Color(0x52FFFFFF), Color(0x20FFFFFF))),
                            CircleShape
                        )
                    }
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
internal fun ActionChip(
    icon: ImageVector,
    label: String,
    accent: Boolean,
    onClick: () -> Unit
) {
    val chipInteraction = remember { MutableInteractionSource() }
    val isLight = NothingColors.isLightTheme
    val isYtChip = com.nothingtube.app.data.UiStyleManager.uiPreset.collectAsState().value == "youtube"
    val chipBg = when {
        isYtChip && accent -> if (isLight) Color(0xFF0F0F0F) else Color.White
        isYtChip -> if (isLight) Color(0xFFF2F2F2) else Color(0xFF272727)
        accent -> NothingColors.Red
        isLight -> Color(0xFFF1F1F6)
        else -> Color(0xCC1E1E24)
    }
    val chipBorder = when {
        isYtChip -> Color.Transparent
        accent -> NothingColors.Red
        isLight -> Color(0xFFE0E0EA)
        else -> Color(0x18FFFFFF)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .pressScale(chipInteraction, 0.95f)
            .clip(CircleShape)
            .background(chipBg)
            .border(0.75.dp, chipBorder, CircleShape)
            .clickable(
                interactionSource = chipInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        val redLuma = NothingColors.Red.red * 0.299f + NothingColors.Red.green * 0.587f + NothingColors.Red.blue * 0.114f
        val chipFg = when {
            isYtChip && accent -> if (isLight) Color.White else Color(0xFF0F0F0F)
            accent && redLuma > 0.62f -> Color(0xFF111318)
            accent -> Color.White
            else -> NothingColors.White
        }
        Icon(
            imageVector = icon,
            contentDescription = label.ifBlank { "Действие" },
            tint = chipFg,
            modifier = Modifier.size(16.dp)
        )
        if (label.isNotBlank()) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = chipFg,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun CommentsSheetOverlay(
    videoUrl: String,
    comments: List<CommentItem>,
    totalCount: Int,
    isDisabled: Boolean,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorText: String?,
    commentReactions: Map<String, Int>,
    onReactComment: (String, Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenAuthorChannel: (String?, String, String?) -> Unit,
    onSeekTimestamp: ((Float) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var expandedReplies by remember(videoUrl) { mutableStateOf(emptyMap<String, List<CommentItem>>()) }
    var replyNextPages by remember(videoUrl) { mutableStateOf(emptyMap<String, Page?>()) }
    var loadingReplies by remember(videoUrl) { mutableStateOf<Set<String>>(emptySet()) }
    var openReplyIds by remember(videoUrl) { mutableStateOf<Set<String>>(emptySet()) }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(top = 48.dp, start = 8.dp, end = 8.dp, bottom = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NothingColors.Border)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val headerText = if (totalCount > 0) {
                        "КОММЕНТАРИИ (${YouTubeInteractionsApi.formatShortCount(totalCount.toLong())})"
                    } else {
                        "КОММЕНТАРИИ"
                    }
                    Text(
                        text = headerText,
                        color = NothingColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.4.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = NothingColors.TextSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { onDismiss() }
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(NothingColors.Border)
                )

                when {
                    isDisabled -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                            Text(
                                text = "Комментарии отключены автором",
                                color = NothingColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                    isLoading && comments.isEmpty() -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = NothingColors.Red, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                        }
                    }
                    errorText != null && comments.isEmpty() -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(24.dp)
                        ) {
                            Text(
                                text = errorText,
                                color = NothingColors.Red,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            NothingPillTag(text = "ПОВТОРИТЬ", accent = true, onClick = onRetry)
                        }
                    }
                    comments.isEmpty() -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                            Text(
                                text = "Комментариев пока нет",
                                color = NothingColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(comments, key = { it.id }) { item ->
                                val isOpen = openReplyIds.contains(item.id)
                                val isRepLoading = loadingReplies.contains(item.id)
                                val repList = expandedReplies[item.id].orEmpty()
                                val repNext = replyNextPages[item.id]

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    CommentRowView(
                                        item = item,
                                        reaction = commentReactions[item.id] ?: 0,
                                        isReply = false,
                                        onReact = { r -> onReactComment(item.id, r) },
                                        onAuthorClick = {
                                            if (!item.authorUrl.isNullOrBlank()) {
                                                onOpenAuthorChannel(item.authorUrl, item.author, item.avatarUrl)
                                            }
                                        },
                                        onSeekTimestamp = onSeekTimestamp
                                    )

                                    if (item.repliesPage != null || item.replyCount > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val replyLabel = if (isOpen) {
                                            "СКРЫТЬ ОТВЕТЫ"
                                        } else if (item.replyCount > 0) {
                                            "ОТВЕТЫ (${item.replyCount})"
                                        } else {
                                            "ПОКАЗАТЬ ОТВЕТЫ"
                                        }
                                        Text(
                                            text = replyLabel,
                                            color = NothingColors.Red,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.sp,
                                            modifier = Modifier
                                                .padding(start = 42.dp)
                                                .clickable {
                                                    if (isOpen) {
                                                        openReplyIds = openReplyIds - item.id
                                                    } else {
                                                        openReplyIds = openReplyIds + item.id
                                                        if (expandedReplies[item.id] == null && item.repliesPage != null && !isRepLoading) {
                                                            loadingReplies = loadingReplies + item.id
                                                            scope.launch {
                                                                try {
                                                                    val res = YouTubeInteractionsApi.loadCommentReplies(videoUrl, item.repliesPage)
                                                                    expandedReplies = expandedReplies + (item.id to res.items)
                                                                    replyNextPages = replyNextPages + (item.id to res.nextPage)
                                                                } catch (_: Throwable) {
                                                                    expandedReplies = expandedReplies + (item.id to emptyList())
                                                                } finally {
                                                                    loadingReplies = loadingReplies - item.id
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                        )
                                    }

                                    if (isOpen) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 40.dp, top = 8.dp)
                                        ) {
                                            if (isRepLoading) {
                                                CircularProgressIndicator(
                                                    color = NothingColors.Red,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                repList.forEach { rep ->
                                                    CommentRowView(
                                                        item = rep,
                                                        reaction = commentReactions[rep.id] ?: 0,
                                                        isReply = true,
                                                        onReact = { r -> onReactComment(rep.id, r) },
                                                        onAuthorClick = {
                                                            if (!rep.authorUrl.isNullOrBlank()) {
                                                                onOpenAuthorChannel(rep.authorUrl, rep.author, rep.avatarUrl)
                                                            }
                                                        },
                                                        onSeekTimestamp = onSeekTimestamp
                                                    )
                                                }
                                                if (repNext != null) {
                                                    Text(
                                                        text = "ЗАГРУЗИТЬ ЕЩЁ ОТВЕТЫ",
                                                        color = NothingColors.TextSecondary,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.clickable {
                                                            if (!loadingReplies.contains(item.id)) {
                                                                loadingReplies = loadingReplies + item.id
                                                                scope.launch {
                                                                    try {
                                                                        val more = YouTubeInteractionsApi.loadCommentReplies(videoUrl, repNext)
                                                                        val prev = expandedReplies[item.id].orEmpty()
                                                                        val seen = prev.map { it.id }.toHashSet()
                                                                        expandedReplies = expandedReplies + (item.id to (prev + more.items.filter { seen.add(it.id) }))
                                                                        replyNextPages = replyNextPages + (item.id to more.nextPage)
                                                                    } catch (_: Throwable) {
                                                                        replyNextPages = replyNextPages + (item.id to null)
                                                                    } finally {
                                                                        loadingReplies = loadingReplies - item.id
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasMore) {
                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(color = NothingColors.Red, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                        } else {
                                            NothingPillTag(text = "ЗАГРУЗИТЬ ЕЩЁ", accent = false, onClick = onLoadMore)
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

@Composable
private fun CommentRowView(
    item: CommentItem,
    reaction: Int,
    isReply: Boolean,
    onReact: (Int) -> Unit,
    onAuthorClick: () -> Unit,
    onSeekTimestamp: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val avatarSize = if (isReply) 24.dp else 32.dp
    val annotatedComment = remember(item.text) {
        buildAnnotatedString {
            var lastIdx = 0
            for (match in PlayerRichTextRegex.findAll(item.text)) {
                val start = match.range.first
                val end = match.range.last + 1
                if (start > lastIdx) append(item.text.substring(lastIdx, start))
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
                    val sec = parseTimestampToSec(rawTime)
                    val timeStart = length
                    append(rawTime)
                    if (sec != null) {
                        addStyle(
                            style = SpanStyle(
                                color = NothingColors.Red,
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
            if (lastIdx < item.text.length) append(item.text.substring(lastIdx))
        }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(NothingColors.SurfaceElevated)
                .border(1.dp, NothingColors.Border, CircleShape)
                .clickable(onClick = onAuthorClick)
        ) {
            Text(
                text = item.author.take(1).uppercase(),
                color = NothingColors.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = if (isReply) 10.sp else 12.sp
            )
            if (!item.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.avatarUrl,
                    contentDescription = item.author,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Закреплено",
                        tint = NothingColors.Red,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = item.author,
                    color = NothingColors.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onAuthorClick)
                )
                if (item.dateText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.dateText,
                        color = NothingColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            ClickableText(
                text = annotatedComment,
                style = TextStyle(
                    color = NothingColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                onClick = { offset ->
                    val urlAnn = annotatedComment.getStringAnnotations(tag = "URL", start = offset, end = offset).firstOrNull()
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
                    val timeAnn = annotatedComment.getStringAnnotations(tag = "TIME", start = offset, end = offset).firstOrNull()
                    if (timeAnn != null && onSeekTimestamp != null) {
                        timeAnn.item.toFloatOrNull()?.let { onSeekTimestamp(it) }
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onReact(if (reaction == 1) 0 else 1) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = "Лайк",
                        tint = if (reaction == 1) NothingColors.Red else NothingColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    val displayLikes = when {
                        reaction == 1 && item.likeCount == 0 -> "1"
                        reaction == 1 && item.likeCount > 0 && item.likeCount < 1000 -> (item.likeCount + 1).toString()
                        item.likeCountText.isNotBlank() -> item.likeCountText
                        else -> ""
                    }
                    if (displayLikes.isNotBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = displayLikes,
                            color = if (reaction == 1) NothingColors.Red else NothingColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ThumbDown,
                    contentDescription = "Дизлайк",
                    tint = if (reaction == -1) NothingColors.Red else NothingColors.TextMuted,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable { onReact(if (reaction == -1) 0 else -1) }
                )
                if (item.isHearted) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Отмечено автором",
                        tint = NothingColors.Red,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoDescriptionBlock(
    description: String,
    likesText: String = "",
    viewsText: String = "",
    dateText: String = "",
    initialExpanded: Boolean = false,
    onOpenUrl: (String) -> Unit,
    onSeekTimestamp: (Float) -> Unit
) {
    var expanded by remember(description, initialExpanded) { mutableStateOf(initialExpanded) }
    val annotated = remember(description) {
        buildAnnotatedString {
            var lastIdx = 0
            for (match in PlayerRichTextRegex.findAll(description)) {
                val start = match.range.first
                val end = match.range.last + 1
                if (start > lastIdx) {
                    append(description.substring(lastIdx, start))
                }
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
                        style = SpanStyle(
                            color = Color(0xFF58A6FF),
                            textDecoration = TextDecoration.Underline
                        ),
                        start = linkStart,
                        end = length
                    )
                    addStringAnnotation(tag = "URL", annotation = target, start = linkStart, end = length)
                    if (trailing.isNotEmpty()) append(trailing)
                } else if (rawTime != null) {
                    val sec = parseTimestampToSec(rawTime)
                    val timeStart = length
                    append(rawTime)
                    if (sec != null) {
                        addStyle(
                            style = SpanStyle(
                                color = NothingColors.Red,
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
            if (lastIdx < description.length) {
                append(description.substring(lastIdx))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .clip(RoundedCornerShape(14.dp))
            .background(NothingColors.SurfaceElevated)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(14.dp))
            .clickable(enabled = !expanded) { expanded = true }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ОПИСАНИЕ",
                color = NothingColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = if (expanded) "СВЕРНУТЬ" else "ЕЩЁ",
                color = NothingColors.Red,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.clickable { expanded = !expanded }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (!expanded) {
            Text(
                text = description,
                color = NothingColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            if (likesText.isNotBlank() || viewsText.isNotBlank() || dateText.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    DescStatCard(value = likesText.ifBlank { "—" }, label = "ЛАЙКИ", modifier = Modifier.weight(1f))
                    DescStatCard(value = viewsText.ifBlank { "—" }, label = "ПРОСМОТРЫ", modifier = Modifier.weight(1f))
                    DescStatCard(value = dateText.ifBlank { "—" }, label = "ДАТА", modifier = Modifier.weight(1f))
                }
            }
            ClickableText(
                text = annotated,
                style = TextStyle(
                    color = NothingColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                ),
                onClick = { offset ->
                    val urlAnn = annotated.getStringAnnotations(tag = "URL", start = offset, end = offset).firstOrNull()
                    if (urlAnn != null) {
                        onOpenUrl(urlAnn.item)
                        return@ClickableText
                    }
                    val timeAnn = annotated.getStringAnnotations(tag = "TIME", start = offset, end = offset).firstOrNull()
                    if (timeAnn != null) {
                        timeAnn.item.toFloatOrNull()?.let { onSeekTimestamp(it) }
                    }
                }
            )
        }
    }
}

private fun parseTimestampToSec(raw: String): Float? {
    val parts = raw.split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
        2 -> if (parts[1] < 60) (parts[0] * 60 + parts[1]).toFloat() else null
        3 -> if (parts[1] < 60 && parts[2] < 60) (parts[0] * 3600 + parts[1] * 60 + parts[2]).toFloat() else null
        else -> null
    }
}

@Composable
private fun DescStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NothingColors.Surface)
            .border(1.dp, NothingColors.Border, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            color = NothingColors.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = NothingColors.TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp
        )
    }
}


