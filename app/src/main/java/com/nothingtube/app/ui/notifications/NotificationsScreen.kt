package com.nothingtube.app.ui.notifications

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nothingtube.app.data.NotifGroup
import com.nothingtube.app.data.NotificationEntry
import com.nothingtube.app.ui.components.YouTubeAvatar
import com.nothingtube.app.ui.theme.NothingColors

@Composable
fun NotificationsScreen(
    items: List<NotificationEntry>,
    isLoading: Boolean,
    isLoggedIn: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLogin: () -> Unit,
    onClickItem: (NotificationEntry) -> Unit
) {
    BackHandler(onBack = onBack)

    val today = items.filter { it.group == NotifGroup.TODAY }
    val thisWeek = items.filter { it.group == NotifGroup.THIS_WEEK }
    val older = items.filter { it.group == NotifGroup.OLDER }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val slideX by animateFloatAsState(
        targetValue = if (entered) 0f else 48f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "notifX"
    )
    val fadeA by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(210),
        label = "notifAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingColors.Black)
            .graphicsLayer {
                translationX = slideX
                alpha = fadeA
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = NothingColors.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Уведомления",
                    color = NothingColors.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onSearch)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Поиск",
                        tint = NothingColors.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRefresh)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Обновить",
                        tint = NothingColors.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(NothingColors.Border))

        if (isLoading && items.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(
                    color = NothingColors.Red,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(32.dp)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 10.dp, bottom = 36.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (!isLoggedIn) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = NothingColors.Surface,
                            border = BorderStroke(1.dp, NothingColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsNone,
                                        contentDescription = null,
                                        tint = NothingColors.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Подключите Google",
                                        color = NothingColors.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Тогда здесь появятся уведомления YouTube и новые видео с каналов, на которые вы подписаны.",
                                    color = NothingColors.TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(NothingColors.White)
                                        .clickable(onClick = onOpenLogin)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Войти в Google",
                                        color = NothingColors.Black,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (items.isEmpty()) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = null,
                                tint = NothingColors.TextMuted,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Пока нет новых уведомлений",
                                color = NothingColors.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Подпишитесь на любимые каналы — новые видео появятся здесь автоматически.",
                                color = NothingColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    if (today.isNotEmpty()) {
                        item { NotifSectionHeader("Сегодня") }
                        items(today, key = { it.id }) { entry ->
                            NotificationRow(entry = entry, onClick = { onClickItem(entry) })
                        }
                    }
                    if (thisWeek.isNotEmpty()) {
                        item { NotifSectionHeader("На этой неделе") }
                        items(thisWeek, key = { it.id }) { entry ->
                            NotificationRow(entry = entry, onClick = { onClickItem(entry) })
                        }
                    }
                    if (older.isNotEmpty()) {
                        item { NotifSectionHeader("Раньше") }
                        items(older, key = { it.id }) { entry ->
                            NotificationRow(entry = entry, onClick = { onClickItem(entry) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifSectionHeader(title: String) {
    Text(
        text = title,
        color = NothingColors.TextSecondary,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun NotificationRow(
    entry: NotificationEntry,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(12.dp)
                .height(42.dp)
        ) {
            if (entry.isUnread) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3EA6FF))
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        YouTubeAvatar(
            name = entry.channelName,
            avatarUrl = entry.avatarUrl,
            size = 42.dp,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.channelName,
                color = NothingColors.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.message,
                color = NothingColors.White,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.timeText,
                color = NothingColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(entry.thumbnailUrl)
                .crossfade(160)
                .build(),
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(78.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(NothingColors.SurfaceElevated)
        )
    }
}
