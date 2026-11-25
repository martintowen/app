package com.aday.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.aday.app.model.TimeSlotUtils
import com.aday.app.model.buildEmptySlot
import com.aday.app.ui.components.BiDirectionalDrawerLayout
import com.aday.app.ui.components.DrawerPosition
import com.aday.app.ui.components.FullScreenImageDialog
import com.aday.app.ui.components.FullScreenVideoDialog
import com.aday.app.ui.components.LeftDateDrawer
import com.aday.app.ui.components.MediaSlotSheet
import com.aday.app.ui.components.RightOverviewDrawer
import com.aday.app.ui.components.TextSlotDialog
import com.aday.app.ui.components.TimelineMainScreen
import com.aday.app.ui.state.AdayViewModel
import com.aday.app.ui.theme.AdayTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AdayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdayApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun AdayApp(viewModel: AdayViewModel) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val availableDates by viewModel.availableDates.collectAsState()
    val daySlots by viewModel.daySlots.collectAsState()
    val dayOverview by viewModel.dayOverview.collectAsState()

    val activeTextSlotIndex by viewModel.activeTextSlotIndex.collectAsState()
    val activeMediaSlot by viewModel.activeMediaSlot.collectAsState()
    val previewImageItem by viewModel.previewImageItem.collectAsState()
    val previewVideoItem by viewModel.previewVideoItem.collectAsState()

    val isRecording by viewModel.audioRecorder.isRecording.collectAsState()
    val recordingElapsedMs by viewModel.audioRecorder.elapsedMs.collectAsState()
    val activeAudioId by viewModel.audioPlayer.activeItemId.collectAsState()
    val isAudioPlaying by viewModel.audioPlayer.isPlaying.collectAsState()
    val audioPositionMs by viewModel.audioPlayer.positionMs.collectAsState()
    val audioDurationMs by viewModel.audioPlayer.durationMs.collectAsState()

    var drawerPosition by remember { mutableStateOf(DrawerPosition.CLOSED) }
    val timelineListState = rememberLazyListState()
    var initialScrollDone by rememberSaveable { mutableStateOf(false) }

    // Scroll to today's current half-hour slot on first load
    LaunchedEffect(daySlots.isNotEmpty()) {
        if (daySlots.isNotEmpty() && !initialScrollDone) {
            initialScrollDone = true
            val initialIndex = TimeSlotUtils.toNewestFirstListIndex(TimeSlotUtils.currentSlotIndex())
            timelineListState.scrollToItem(initialIndex)
        }
    }

    // Scroll when switching dates or jumping from right overview
    LaunchedEffect(Unit) {
        viewModel.scrollToListIndexEvent.collect { targetListIndex ->
            timelineListState.animateScrollToItem(targetListIndex)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.statusMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    AdayTheme(themeMode = themeMode) {
        BiDirectionalDrawerLayout(
            drawerPosition = drawerPosition,
            onDrawerPositionChange = { drawerPosition = it },
            leftDrawerContent = {
                LeftDateDrawer(
                    dates = availableDates,
                    selectedDate = selectedDate,
                    themeMode = themeMode,
                    onSelectDate = { date ->
                        viewModel.selectDate(date)
                        drawerPosition = DrawerPosition.CLOSED
                    },
                    onCycleThemeMode = { viewModel.cycleThemeMode() }
                )
            },
            rightDrawerContent = {
                RightOverviewDrawer(
                    selectedDate = selectedDate,
                    overview = dayOverview,
                    activeAudioId = activeAudioId,
                    isAudioPlaying = isAudioPlaying,
                    onToggleAudio = { item -> viewModel.audioPlayer.togglePlay(item) },
                    onOpenTextSlot = { slotIndex ->
                        drawerPosition = DrawerPosition.CLOSED
                        viewModel.scrollToSlot(slotIndex)
                        viewModel.openTextEditor(slotIndex)
                    },
                    onPreviewImage = { item -> viewModel.openImagePreview(item) },
                    onPreviewVideo = { item -> viewModel.openVideoPreview(item) },
                    onJumpToSlot = { slotIndex ->
                        drawerPosition = DrawerPosition.CLOSED
                        viewModel.scrollToSlot(slotIndex)
                    }
                )
            }
        ) {
            TimelineMainScreen(
                selectedDate = selectedDate,
                slots = daySlots,
                listState = timelineListState,
                onOpenLeftDrawer = { drawerPosition = DrawerPosition.LEFT_OPEN },
                onOpenRightDrawer = { drawerPosition = DrawerPosition.RIGHT_OPEN },
                onJumpToToday = { viewModel.jumpToToday() },
                onClickTextBox = { slotIndex -> viewModel.openTextEditor(slotIndex) },
                onClickMediaBox = { slotIndex, type -> viewModel.openMediaBox(slotIndex, type) }
            )
        }

        // Text editor dialog
        activeTextSlotIndex?.let { slotIndex ->
            val slot = daySlots.firstOrNull { it.slotIndex == slotIndex }
                ?: buildEmptySlot(selectedDate, slotIndex)
            TextSlotDialog(
                slot = slot,
                onDismiss = { viewModel.closeTextEditor() },
                onSave = { content -> viewModel.saveText(slotIndex, content) }
            )
        }

        // Media management / capture / upload / audio player sheet
        activeMediaSlot?.let { (slotIndex, mediaType) ->
            val slot = daySlots.firstOrNull { it.slotIndex == slotIndex }
                ?: buildEmptySlot(selectedDate, slotIndex)
            MediaSlotSheet(
                slot = slot,
                mediaType = mediaType,
                storageManager = viewModel.storageManager,
                isRecording = isRecording,
                recordingElapsedMs = recordingElapsedMs,
                activeAudioId = activeAudioId,
                isAudioPlaying = isAudioPlaying,
                audioPositionMs = audioPositionMs,
                audioDurationMs = audioDurationMs,
                onDismiss = { viewModel.closeMediaBox() },
                onAddUris = { uris -> viewModel.addMediaFromUris(slotIndex, mediaType, uris) },
                onAddCapturedFile = { file -> viewModel.addCapturedMedia(slotIndex, mediaType, file) },
                onStartRecording = { viewModel.startAudioRecording() },
                onStopRecording = { viewModel.stopAudioRecordingAndSave(slotIndex) },
                onCancelRecording = { viewModel.audioRecorder.cancel() },
                onToggleAudioPlay = { item -> viewModel.audioPlayer.togglePlay(item) },
                onSeekAudio = { id, pos -> viewModel.audioPlayer.seekTo(id, pos) },
                onPreviewImage = { item -> viewModel.openImagePreview(item) },
                onPreviewVideo = { item -> viewModel.openVideoPreview(item) },
                onDeleteMedia = { item -> viewModel.deleteMedia(item) }
            )
        }

        // Full-screen image preview
        previewImageItem?.let { image ->
            FullScreenImageDialog(
                item = image,
                onDismiss = { viewModel.closeImagePreview() }
            )
        }

        // Full-screen video player
        previewVideoItem?.let { video ->
            FullScreenVideoDialog(
                item = video,
                onDismiss = { viewModel.closeVideoPreview() }
            )
        }
    }
}
