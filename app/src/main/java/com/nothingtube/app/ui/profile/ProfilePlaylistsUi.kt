package com.nothingtube.app.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.Download
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nothingtube.app.data.NothingHaptics
import com.nothingtube.app.data.UserLibraryManager
import com.nothingtube.app.data.VideoCardItem
import com.nothingtube.app.data.VideoDownloadManager
import com.nothingtube.app.data.WatchHistoryManager
import com.nothingtube.app.ui.components.NothingWatchedVideoCard
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun ProfilePlaylistsShelfFromManager(
    onOpenWatchLater: () -> Unit,
    onOpenLiked: () -> Unit
) {
    val watchLater by UserLibraryManager.watchLater.collectAsState()
    val liked by UserLibraryManager.likedVideos.collectAsState()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Плейлисты",
                color = NothingColors.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
            Text(
                text = "${watchLater.size + liked.size} сохр.",
                color = NothingColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PlaylistTileCard(
                title = "Смотреть позже",
                count = watchLater.size,
                thumbUrl = watchLater.firstOrNull()?.thumbnailUrl,
                icon = Icons.Rounded.Bookmark,
                accentColor = Color(0xFF3EA6FF),
                onClick = onOpenWatchLater,
                modifier = Modifier.weight(1f)
            )
            PlaylistTileCard(
                title = "Понравившиеся",
                count = liked.size,
                thumbUrl = liked.firstOrNull()?.thumbnailUrl,
                icon = Icons.Rounded.ThumbUp,
                accentColor = NothingColors.Red,
                onClick = onOpenLiked,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PlaylistTileCard(
    title: String,
    count: Int,
    thumbUrl: String?,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "playlistScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Верхний «корешок» стопки плейлиста как в YouTube
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(5.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(accentColor.copy(alpha = 0.28f))
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = NothingColors.Surface,
            border = BorderStroke(1.dp, NothingColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentColor.copy(alpha = if (NothingColors.isLightTheme) 0.16f else 0.22f),
                                    NothingColors.SurfaceElevated
                                )
                            )
                        )
                ) {
                    if (!thumbUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color(0x18000000), Color(0xAA000000)))
                                )
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0A0A0D))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = count.toString(),
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = title,
                        color = NothingColors.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            count == 0 -> "Нет видео"
                            count == 1 -> "1 видео"
                            else -> "$count видео"
                        },
                        color = NothingColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ProfilePlaylistSectionFromManager(
    section: String,
    progressMap: Map<String, Float>,
    onBack: () -> Unit,
    onSelectVideo: (VideoCardItem, Float) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val watchLater by UserLibraryManager.watchLater.collectAsState()
    val liked by UserLibraryManager.likedVideos.collectAsState()
    val isWatchLater = section == "watch_later"
    val items = if (isWatchLater) watchLater else liked
    var queueToast by remember { mutableStateOf<String?>(null) }
    val title = if (isWatchLater) "Смотреть позже" else "Понравившиеся"
    val emptyHint = if (isWatchLater) {
        "Нажми кнопку «ПОЗЖЕ» под любым видео, чтобы сохранить его сюда."
    } else {
        "Ставь лайк на видео или Shorts — они автоматически появятся здесь."
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(NothingColors.SurfaceElevated)
                    .border(1.dp, NothingColors.Border, CircleShape)
                    .clickable(onClick = onBack)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    tint = NothingColors.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "${items.size} видео",
                    color = NothingColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
            if (items.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NothingColors.Red)
                        .clickable {
                            NothingHaptics.confirm()
                            val added = VideoDownloadManager.enqueueVideos(context, items, targetHeight = 720, preferRussianDub = true)
                            queueToast = if (added > 0) "Добавлено в очередь: $added (вкладка ФАЙЛЫ)" else "Все ролики уже скачаны или в очереди"
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "Скачать все", tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Скачать все", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }
        }
        if (!queueToast.isNullOrBlank()) {
            Text(
                text = queueToast ?: "",
                color = Color(0xFF30D158),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (items.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(28.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.ThumbUp,
                        contentDescription = null,
                        tint = NothingColors.TextMuted,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Список пока пуст",
                        color = NothingColors.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = emptyHint,
                        color = NothingColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.url }) { video ->
                    val prog = progressMap[WatchHistoryManager.canonicalKey(video.url)] ?: 0f
                    Box(modifier = Modifier.fillMaxWidth()) {
                        NothingWatchedVideoCard(
                            title = video.title,
                            channel = video.channel,
                            meta = video.metaText,
                            duration = video.durationText,
                            thumbnailUrl = video.thumbnailUrl,
                            avatarUrl = video.avatarUrl,
                            isLive = video.isLive,
                            watchProgress = prog,
                            videoUrl = video.url,
                            onClick = {
                                onSelectVideo(video, WatchHistoryManager.getSavedPositionSec(video.url))
                            }
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xB80A0A0D))
                                .border(1.dp, Color(0x55FFFFFF), CircleShape)
                                .clickable {
                                    if (isWatchLater) {
                                        UserLibraryManager.removeFromWatchLater(video.url)
                                    } else {
                                        UserLibraryManager.removeFromLiked(video.url)
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Убрать",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
