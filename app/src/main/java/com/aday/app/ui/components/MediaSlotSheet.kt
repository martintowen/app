package com.aday.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.aday.app.data.local.MediaItemEntity
import com.aday.app.data.local.MediaStorageManager
import com.aday.app.model.MediaType
import com.aday.app.model.SlotUiModel
import com.aday.app.model.TimeSlotUtils
import com.aday.app.ui.theme.AdayTheme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaSlotSheet(
    slot: SlotUiModel,
    mediaType: MediaType,
    storageManager: MediaStorageManager,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    activeAudioId: Long?,
    isAudioPlaying: Boolean,
    audioPositionMs: Long,
    audioDurationMs: Long,
    onDismiss: () -> Unit,
    onAddUris: (List<Uri>) -> Unit,
    onAddCapturedFile: (File) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onToggleAudioPlay: (MediaItemEntity) -> Unit,
    onSeekAudio: (Long, Long) -> Unit,
    onPreviewImage: (MediaItemEntity) -> Unit,
    onPreviewVideo: (MediaItemEntity) -> Unit,
    onDeleteMedia: (MediaItemEntity) -> Unit
) {
    val colors = AdayTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val videoImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }

    // Photo capture launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (success && file != null) {
            onAddCapturedFile(file)
        } else {
            file?.delete()
        }
    }

    // Video capture launcher
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (success && file != null) {
            onAddCapturedFile(file)
        } else {
            file?.delete()
        }
    }

    fun launchCameraCapture() {
        when (mediaType) {
            MediaType.IMAGE -> {
                val file = storageManager.createTempCaptureFile("cap_img", "jpg")
                pendingCaptureFile = file
                takePictureLauncher.launch(storageManager.getUriForFile(file))
            }
            MediaType.VIDEO -> {
                val file = storageManager.createTempCaptureFile("cap_vid", "mp4")
                pendingCaptureFile = file
                captureVideoLauncher.launch(storageManager.getUriForFile(file))
            }
            MediaType.AUDIO -> Unit
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(context, "需要相机权限才能拍摄", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            Toast.makeText(context, "需要麦克风权限才能录音", Toast.LENGTH_SHORT).show()
        }
    }

    val pickVisualLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddUris(uris)
        }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddUris(uris)
        }
    }

    val title = when (mediaType) {
        MediaType.IMAGE -> "图片"
        MediaType.VIDEO -> "视频"
        MediaType.AUDIO -> "录音"
    }

    val itemsList = when (mediaType) {
        MediaType.IMAGE -> slot.images
        MediaType.VIDEO -> slot.videos
        MediaType.AUDIO -> slot.audios
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 340.dp, max = 640.dp)
        ) {
            // Sheet header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "$title · ${itemsList.size} 项",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${slot.date}  ·  ${slot.timeRangeLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "关闭",
                        tint = colors.textSecondary
                    )
                }
            }

            HorizontalDivider(thickness = 0.6.dp, color = colors.border)

            // Action strip: capture / record OR upload
            if (mediaType == MediaType.AUDIO && isRecording) {
                RecordingBar(
                    elapsedMs = recordingElapsedMs,
                    onStopAndSave = onStopRecording,
                    onCancel = onCancelRecording
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (mediaType) {
                        MediaType.IMAGE -> {
                            SheetActionButton(
                                icon = Icons.Outlined.PhotoCamera,
                                label = "拍照",
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchCameraCapture()
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SheetActionButton(
                                icon = Icons.Outlined.PhotoLibrary,
                                label = "从相册上传",
                                onClick = {
                                    pickVisualLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        MediaType.VIDEO -> {
                            SheetActionButton(
                                icon = Icons.Outlined.Videocam,
                                label = "拍摄视频",
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchCameraCapture()
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SheetActionButton(
                                icon = Icons.Outlined.PhotoLibrary,
                                label = "从相册上传",
                                onClick = {
                                    pickVisualLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        MediaType.AUDIO -> {
                            SheetActionButton(
                                icon = Icons.Outlined.Mic,
                                label = "开始录音",
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onStartRecording()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SheetActionButton(
                                icon = Icons.Outlined.AudioFile,
                                label = "上传音频",
                                onClick = {
                                    pickAudioLauncher.launch(arrayOf("audio/*"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.border)

            // Content list / grid
            if (itemsList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "当前时段还没有$title，点击上方按钮添加",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            } else {
                when (mediaType) {
                    MediaType.IMAGE -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(itemsList.chunked(3)) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { image ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, colors.border, RoundedCornerShape(8.dp))
                                                .clickable { onPreviewImage(image) }
                                        ) {
                                            AsyncImage(
                                                model = File(image.filePath),
                                                contentDescription = "图片",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.55f))
                                                    .clickable { onDeleteMedia(image) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "删除",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    MediaType.VIDEO -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(itemsList, key = { it.id }) { video ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(0.8.dp, colors.border, RoundedCornerShape(8.dp))
                                        .background(colors.boxBackground)
                                        .clickable { onPreviewVideo(video) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.1f))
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
                                                .background(Color.Black.copy(alpha = 0.28f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PlayArrow,
                                                contentDescription = "播放视频",
                                                tint = Color.White,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "点击全屏播放",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary
                                        )
                                        if (video.durationMs > 0L) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "时长 ${TimeSlotUtils.formatDuration(video.durationMs)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textMuted
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteMedia(video) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "删除",
                                            tint = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MediaType.AUDIO -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(itemsList, key = { it.id }) { audio ->
                                val isCurrent = activeAudioId == audio.id
                                val totalMs = if (isCurrent && audioDurationMs > 0L) audioDurationMs else audio.durationMs
                                val posMs = if (isCurrent) audioPositionMs else 0L

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(0.8.dp, colors.border, RoundedCornerShape(8.dp))
                                        .background(colors.boxBackground)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onToggleAudioPlay(audio) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(colors.surface)
                                                .border(0.8.dp, colors.borderStrong, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isCurrent && isAudioPlaying) {
                                                    Icons.Outlined.Pause
                                                } else {
                                                    Icons.Outlined.PlayArrow
                                                },
                                                contentDescription = "播放/暂停",
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${TimeSlotUtils.formatDuration(posMs)} / ${TimeSlotUtils.formatDuration(totalMs)}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp
                                                ),
                                                color = colors.textPrimary
                                            )
                                        }

                                        IconButton(onClick = { onDeleteMedia(audio) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "删除",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (isCurrent && totalMs > 0L) {
                                        Slider(
                                            value = posMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                                            onValueChange = { onSeekAudio(audio.id, it.toLong()) },
                                            valueRange = 0f..totalMs.toFloat(),
                                            colors = SliderDefaults.colors(
                                                thumbColor = colors.textPrimary,
                                                activeTrackColor = colors.textPrimary,
                                                inactiveTrackColor = colors.border
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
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

@Composable
private fun SheetActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AdayTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(0.8.dp, colors.borderStrong, RoundedCornerShape(8.dp))
            .background(colors.boxBackground)
            .clickable { onClick() }
            .padding(vertical = 11.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary
        )
    }
}

@Composable
private fun RecordingBar(
    elapsedMs: Long,
    onStopAndSave: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = AdayTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, colors.danger.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .background(colors.boxBackground)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.danger)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "正在录音  ${TimeSlotUtils.formatDuration(elapsedMs)}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "取消",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onCancel() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.textPrimary)
                    .clickable { onStopAndSave() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Stop,
                    contentDescription = null,
                    tint = colors.surface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "完成",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.surface
                )
            }
        }
    }
}
