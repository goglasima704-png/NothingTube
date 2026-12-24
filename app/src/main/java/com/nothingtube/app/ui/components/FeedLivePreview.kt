package com.nothingtube.app.ui.components

import android.content.Context
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.nothingtube.app.data.NetworkClient
import com.nothingtube.app.data.YouTubeRepository
import com.nothingtube.app.ui.theme.NothingColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
object FeedPreviewPlayerManager {
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: ExoPlayer? = null
    private var boundView: TextureView? = null
    private var loadJob: Job? = null
    private var progressJob: Job? = null
    private var activeUrl: String? = null

    private val _readyUrl = MutableStateFlow<String?>(null)
    val readyUrl: StateFlow<String?> = _readyUrl.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private fun ensurePlayer(context: Context): ExoPlayer {
        player?.let { return it }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2_000, 7_000, 100, 250)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        return ExoPlayer.Builder(context.applicationContext)
            .setLoadControl(loadControl)
            .build()
            .apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .setMaxVideoSize(Int.MAX_VALUE, 480)
                    .build()
                addListener(object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        _readyUrl.value = activeUrl
                    }
                })
                player = this
            }
    }

    fun startPreview(context: Context, videoUrl: String) {
        if (activeUrl == videoUrl && loadJob?.isActive == true) return
        stop()
        activeUrl = videoUrl
        val appCtx = context.applicationContext
        loadJob = mainScope.launch {
            try {
                val details = withContext(Dispatchers.IO) {
                    YouTubeRepository.getCachedStream(videoUrl) ?: YouTubeRepository.loadStreamDetails(videoUrl)
                }
                if (activeUrl != videoUrl) return@launch
                val nonHls = details.qualities
                    .filter { !it.isHls && it.height in 144..480 }
                    .sortedByDescending { it.height }
                val picked = nonHls.firstOrNull { it.height in 240..360 }
                    ?: nonHls.firstOrNull()
                    ?: details.qualities.filter { !it.isHls && it.height >= 144 }.minByOrNull { it.height }
                val exo = ensurePlayer(appCtx)
                boundView?.let { exo.setVideoTextureView(it) }
                val ua = picked?.userAgent ?: details.streamUserAgent
                val factory = OkHttpDataSource.Factory(NetworkClient.streamingHttpClient).setUserAgent(ua)
                val source = when {
                    picked != null -> ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(picked.videoUrl))
                    !details.hlsUrl.isNullOrBlank() -> HlsMediaSource.Factory(factory).setAllowChunklessPreparation(true).createMediaSource(MediaItem.fromUri(details.hlsUrl))
                    else -> return@launch
                }
                exo.volume = 0f
                exo.setMediaSource(source)
                exo.prepare()
                exo.playWhenReady = true
                startProgressTicker()
            } catch (_: CancellationException) {
            } catch (_: Throwable) {
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = mainScope.launch {
            while (activeUrl != null) {
                val exo = player
                if (exo != null && exo.duration > 1000L && exo.duration != C.TIME_UNSET) {
                    _progress.value = (exo.currentPosition.toFloat() / exo.duration.toFloat()).coerceIn(0f, 1f)
                }
                delay(350L)
            }
        }
    }

    fun bindTextureView(videoUrl: String, tv: TextureView) {
        if (activeUrl != videoUrl) return
        if (boundView === tv) return
        boundView = tv
        player?.setVideoTextureView(tv)
    }

    fun unbindTextureView(tv: TextureView) {
        if (boundView === tv) {
            try { player?.clearVideoTextureView(tv) } catch (_: Throwable) {}
            boundView = null
        }
    }

    fun stopIfCurrent(videoUrl: String) {
        if (activeUrl == videoUrl) stop()
    }

    fun stop() {
        loadJob?.cancel()
        loadJob = null
        progressJob?.cancel()
        progressJob = null
        activeUrl = null
        _readyUrl.value = null
        _progress.value = 0f
        try {
            player?.playWhenReady = false
            player?.stop()
            player?.clearMediaItems()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        stop()
        try {
            boundView?.let { player?.clearVideoTextureView(it) }
            player?.release()
        } catch (_: Throwable) {
        }
        boundView = null
        player = null
    }
}

@Composable
fun FeedLivePreviewOverlay(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val readyUrl by FeedPreviewPlayerManager.readyUrl.collectAsState()
    val previewProg by FeedPreviewPlayerManager.progress.collectAsState()
    val isReady = readyUrl == videoUrl
    val fadeAlpha by animateFloatAsState(
        targetValue = if (isReady) 1f else 0f,
        animationSpec = tween(220),
        label = "feedPeekAlpha"
    )

    LaunchedEffect(videoUrl) {
        FeedPreviewPlayerManager.startPreview(context, videoUrl)
    }
    DisposableEffect(videoUrl) {
        onDispose {
            FeedPreviewPlayerManager.stopIfCurrent(videoUrl)
        }
    }

    Box(modifier = modifier.alpha(fadeAlpha)) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    FeedPreviewPlayerManager.bindTextureView(videoUrl, this)
                }
            },
            update = { tv ->
                FeedPreviewPlayerManager.bindTextureView(videoUrl, tv)
            },
            onRelease = { tv ->
                FeedPreviewPlayerManager.unbindTextureView(tv)
            },
            modifier = Modifier.fillMaxSize()
        )
        if (isReady) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xB80A0A0F))
                    .border(0.75.dp, Color(0x38FFFFFF), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Icon(Icons.Rounded.VolumeOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "ПРЕВЬЮ",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                )
            }
            if (previewProg > 0.005f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x44FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(previewProg)
                            .height(3.dp)
                            .background(NothingColors.Red)
                    )
                }
            }
        }
    }
}
