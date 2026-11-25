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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.aday.app.model.MediaType
import com.aday.app.model.SlotUiModel
import com.aday.app.model.TimeSlotUtils
import com.aday.app.ui.theme.AdayTheme
import java.io.File

@Composable
fun TimelineMainScreen(
    selectedDate: String,
    slots: List<SlotUiModel>,
    listState: LazyListState,
    onOpenLeftDrawer: () -> Unit,
    onOpenRightDrawer: () -> Unit,
    onJumpToToday: () -> Unit,
    onClickTextBox: (Int) -> Unit,
    onClickMediaBox: (Int, MediaType) -> Unit
) {
    val colors = AdayTheme.colors
    val today = TimeSlotUtils.todayDateString()
    val isToday = selectedDate == today
    val currentSlot = if (isToday) TimeSlotUtils.currentSlotIndex() else -1

    val context = LocalContext.current
    val videoImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
    ) {
        // Minimalist top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onOpenLeftDrawer) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "打开日期目录",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = selectedDate,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    ),
                    color = colors.textPrimary
                )
                if (!isToday) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "回到今天",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .border(0.8.dp, colors.borderStrong, RoundedCornerShape(4.dp))
                            .clickable { onJumpToToday() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            IconButton(onClick = onOpenRightDrawer) {
                Icon(
                    imageVector = Icons.Outlined.ViewSidebar,
                    contentDescription = "打开当日总览",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = colors.border)

        // 48 half-hour slots (newest on top: 23:30-24:00 -> 00:00-00:30)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            items(slots, key = { "${it.date}_${it.slotIndex}" }) { slot ->
                TimelineSlotRow(
                    slot = slot,
                    isCurrentSlot = isToday && slot.slotIndex == currentSlot,
                    videoImageLoader = videoImageLoader,
                    onClickText = { onClickTextBox(slot.slotIndex) },
                    onClickMedia = { type -> onClickMediaBox(slot.slotIndex, type) }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = colors.border,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun TimelineSlotRow(
    slot: SlotUiModel,
    isCurrentSlot: Boolean,
    videoImageLoader: ImageLoader,
    onClickText: () -> Unit,
    onClickMedia: (MediaType) -> Unit
) {
    val colors = AdayTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = slot.timeRangeLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (isCurrentSlot) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isCurrentSlot) colors.textPrimary else colors.textSecondary
            )

            if (isCurrentSlot) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "当前",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. 文字方框
            SlotBoxContainer(
                label = "文字",
                hasContent = slot.textContent.isNotBlank(),
                onClick = onClickText,
                modifier = Modifier.weight(1f)
            ) {
                if (slot.textContent.isNotBlank()) {
                    Text(
                        text = slot.textContent,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
            }

            // 2. 图片方框
            SlotBoxContainer(
                label = "图片",
                hasContent = slot.images.isNotEmpty(),
                onClick = { onClickMedia(MediaType.IMAGE) },
                modifier = Modifier.weight(1f)
            ) {
                if (slot.images.isNotEmpty()) {
                    val first = slot.images.first()
                    AsyncImage(
                        model = File(first.filePath),
                        contentDescription = "图片预览",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (slot.images.size > 1) {
                        CountBadge(
                            text = "${slot.images.size}",
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        )
                    }
                }
            }

            // 3. 视频方框
            SlotBoxContainer(
                label = "视频",
                hasContent = slot.videos.isNotEmpty(),
                onClick = { onClickMedia(MediaType.VIDEO) },
                modifier = Modifier.weight(1f)
            ) {
                if (slot.videos.isNotEmpty()) {
                    val first = slot.videos.first()
                    AsyncImage(
                        model = File(first.filePath),
                        imageLoader = videoImageLoader,
                        contentDescription = "视频预览",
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
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (slot.videos.size > 1) {
                        CountBadge(
                            text = "${slot.videos.size}",
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        )
                    }
                }
            }

            // 4. 录音方框
            SlotBoxContainer(
                label = "录音",
                hasContent = slot.audios.isNotEmpty(),
                onClick = { onClickMedia(MediaType.AUDIO) },
                modifier = Modifier.weight(1f)
            ) {
                if (slot.audios.isNotEmpty()) {
                    val totalMs = slot.audios.sumOf { it.durationMs }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (slot.audios.size > 1) {
                                "${slot.audios.size}条"
                            } else {
                                TimeSlotUtils.formatDuration(totalMs)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotBoxContainer(
    label: String,
    hasContent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val colors = AdayTheme.colors
    val shape = RoundedCornerShape(8.dp)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(if (hasContent) colors.surface else colors.boxBackground)
                .border(
                    width = if (hasContent) 1.dp else 0.8.dp,
                    color = if (hasContent) colors.borderStrong else colors.border,
                    shape = shape
                )
                .clickable { onClick() },
            content = content
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (hasContent) colors.textPrimary else colors.textSecondary
        )
    }
}

@Composable
private fun CountBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            ),
            color = Color.White
        )
    }
}
