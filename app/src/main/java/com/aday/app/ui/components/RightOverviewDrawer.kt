package com.aday.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.aday.app.data.local.MediaItemEntity
import com.aday.app.model.DayOverviewUiModel
import com.aday.app.model.TimeSlotUtils
import com.aday.app.ui.theme.AdayTheme
import java.io.File

@Composable
fun RightOverviewDrawer(
    selectedDate: String,
    overview: DayOverviewUiModel,
    activeAudioId: Long?,
    isAudioPlaying: Boolean,
    onToggleAudio: (MediaItemEntity) -> Unit,
    onOpenTextSlot: (Int) -> Unit,
    onPreviewImage: (MediaItemEntity) -> Unit,
    onPreviewVideo: (MediaItemEntity) -> Unit,
    onJumpToSlot: (Int) -> Unit
) {
    val colors = AdayTheme.colors
    val context = LocalContext.current
    val videoImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    var textExpanded by remember { mutableStateOf(true) }
    var imageExpanded by remember { mutableStateOf(true) }
    var videoExpanded by remember { mutableStateOf(true) }
    var audioExpanded by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .background(colors.drawerSurface)
    ) {
        // Left 1px divider
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.8.dp)
                .background(colors.border)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .safeDrawingPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "当日总览",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.border)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 文字板块
                item {
                    OverviewSectionHeader(
                        title = "文字",
                        count = overview.texts.size,
                        expanded = textExpanded,
                        onToggle = { textExpanded = !textExpanded }
                    )
                    if (textExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        if (overview.texts.isEmpty()) {
                            EmptyOverviewHint("暂无文字记录")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                overview.texts.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(0.8.dp, colors.border, RoundedCornerShape(6.dp))
                                            .background(colors.surface)
                                            .clickable { onOpenTextSlot(item.slotIndex) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.startTimeLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textMuted
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = item.content,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textPrimary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onJumpToSlot(item.slotIndex) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.MyLocation,
                                                contentDescription = "定位到时段",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }

                // 2. 图片板块
                item {
                    OverviewSectionHeader(
                        title = "图片",
                        count = overview.images.size,
                        expanded = imageExpanded,
                        onToggle = { imageExpanded = !imageExpanded }
                    )
                    if (imageExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        if (overview.images.isEmpty()) {
                            EmptyOverviewHint("暂无图片")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                overview.images.chunked(3).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEach { media ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .border(0.8.dp, colors.border, RoundedCornerShape(6.dp))
                                                    .clickable { onPreviewImage(media) }
                                            ) {
                                                AsyncImage(
                                                    model = File(media.filePath),
                                                    contentDescription = "图片",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Text(
                                                    text = TimeSlotUtils.slotStartLabel(media.slotIndex),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 10.sp
                                                    ),
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(4.dp)
                                                        .background(
                                                            Color.Black.copy(alpha = 0.55f),
                                                            RoundedCornerShape(3.dp)
                                                        )
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }

                // 3. 视频板块
                item {
                    OverviewSectionHeader(
                        title = "视频",
                        count = overview.videos.size,
                        expanded = videoExpanded,
                        onToggle = { videoExpanded = !videoExpanded }
                    )
                    if (videoExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        if (overview.videos.isEmpty()) {
                            EmptyOverviewHint("暂无视频")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                overview.videos.forEach { video ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(0.8.dp, colors.border, RoundedCornerShape(6.dp))
                                            .background(colors.surface)
                                            .clickable { onPreviewVideo(video) }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(colors.boxBackground)
                                        ) {
                                            AsyncImage(
                                                model = File(video.filePath),
                                                imageLoader = videoImageLoader,
                                                contentDescription = "视频缩略图",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.25f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.PlayArrow,
                                                    contentDescription = "播放",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = TimeSlotUtils.slotStartLabel(video.slotIndex),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textPrimary
                                            )
                                            if (video.durationMs > 0L) {
                                                Text(
                                                    text = TimeSlotUtils.formatDuration(video.durationMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textMuted
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onJumpToSlot(video.slotIndex) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.MyLocation,
                                                contentDescription = "定位到时段",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }

                // 4. 录音板块
                item {
                    OverviewSectionHeader(
                        title = "录音",
                        count = overview.audios.size,
                        expanded = audioExpanded,
                        onToggle = { audioExpanded = !audioExpanded }
                    )
                    if (audioExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        if (overview.audios.isEmpty()) {
                            EmptyOverviewHint("暂无录音")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                overview.audios.forEach { audio ->
                                    val playingThis = activeAudioId == audio.id && isAudioPlaying
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(0.8.dp, colors.border, RoundedCornerShape(6.dp))
                                            .background(colors.surface)
                                            .clickable { onToggleAudio(audio) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (playingThis) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                            contentDescription = if (playingThis) "暂停" else "播放",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = TimeSlotUtils.slotStartLabel(audio.slotIndex),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.GraphicEq,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = TimeSlotUtils.formatDuration(audio.durationMs),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onJumpToSlot(audio.slotIndex) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.MyLocation,
                                                contentDescription = "定位到时段",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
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
private fun OverviewSectionHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = AdayTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            if (count > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
        }
        Icon(
            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun EmptyOverviewHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = AdayTheme.colors.textMuted,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
