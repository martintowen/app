package com.aday.app.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aday.app.data.local.AdayDatabase
import com.aday.app.data.local.MediaItemEntity
import com.aday.app.data.local.MediaStorageManager
import com.aday.app.data.repository.JournalRepository
import com.aday.app.media.AudioPlayerManager
import com.aday.app.media.AudioRecorderManager
import com.aday.app.model.DayOverviewUiModel
import com.aday.app.model.MediaType
import com.aday.app.model.SlotUiModel
import com.aday.app.model.TimeSlotUtils
import com.aday.app.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class AdayViewModel(application: Application) : AndroidViewModel(application) {

    val storageManager = MediaStorageManager(application)
    private val repository = JournalRepository(
        dao = AdayDatabase.getInstance(application).adayDao(),
        storageManager = storageManager
    )

    val audioRecorder = AudioRecorderManager(application, viewModelScope)
    val audioPlayer = AudioPlayerManager(viewModelScope)

    private val _selectedDate = MutableStateFlow(TimeSlotUtils.todayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    val availableDates: StateFlow<List<String>> = repository.observeAvailableDates()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = listOf(TimeSlotUtils.todayDateString())
        )

    val daySlots: StateFlow<List<SlotUiModel>> = _selectedDate
        .flatMapLatest { date -> repository.observeDaySlots(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val dayOverview: StateFlow<DayOverviewUiModel> = _selectedDate
        .flatMapLatest { date -> repository.observeDayOverview(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DayOverviewUiModel()
        )

    private val _activeTextSlotIndex = MutableStateFlow<Int?>(null)
    val activeTextSlotIndex: StateFlow<Int?> = _activeTextSlotIndex.asStateFlow()

    private val _activeMediaSlot = MutableStateFlow<Pair<Int, MediaType>?>(null)
    val activeMediaSlot: StateFlow<Pair<Int, MediaType>?> = _activeMediaSlot.asStateFlow()

    private val _previewImageItem = MutableStateFlow<MediaItemEntity?>(null)
    val previewImageItem: StateFlow<MediaItemEntity?> = _previewImageItem.asStateFlow()

    private val _previewVideoItem = MutableStateFlow<MediaItemEntity?>(null)
    val previewVideoItem: StateFlow<MediaItemEntity?> = _previewVideoItem.asStateFlow()

    private val _scrollToListIndexEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val scrollToListIndexEvent: SharedFlow<Int> = _scrollToListIndexEvent.asSharedFlow()

    private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    fun selectDate(date: String) {
        audioPlayer.stop()
        _selectedDate.value = date
        val targetSlot = if (date == TimeSlotUtils.todayDateString()) {
            TimeSlotUtils.currentSlotIndex()
        } else {
            TimeSlotUtils.TOTAL_SLOTS - 1
        }
        _scrollToListIndexEvent.tryEmit(TimeSlotUtils.toNewestFirstListIndex(targetSlot))
    }

    fun jumpToToday() {
        val today = TimeSlotUtils.todayDateString()
        audioPlayer.stop()
        _selectedDate.value = today
        val listIndex = TimeSlotUtils.toNewestFirstListIndex(TimeSlotUtils.currentSlotIndex())
        _scrollToListIndexEvent.tryEmit(listIndex)
    }

    fun scrollToSlot(slotIndex: Int) {
        _scrollToListIndexEvent.tryEmit(TimeSlotUtils.toNewestFirstListIndex(slotIndex))
    }

    fun cycleThemeMode() {
        _themeMode.value = when (_themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
    }

    fun openTextEditor(slotIndex: Int) {
        _activeTextSlotIndex.value = slotIndex
    }

    fun closeTextEditor() {
        _activeTextSlotIndex.value = null
    }

    fun openMediaBox(slotIndex: Int, type: MediaType) {
        _activeMediaSlot.value = slotIndex to type
    }

    fun closeMediaBox() {
        audioRecorder.cancel()
        audioPlayer.stop()
        _activeMediaSlot.value = null
    }

    fun openImagePreview(item: MediaItemEntity) {
        _previewImageItem.value = item
    }

    fun closeImagePreview() {
        _previewImageItem.value = null
    }

    fun openVideoPreview(item: MediaItemEntity) {
        audioPlayer.stop()
        _previewVideoItem.value = item
    }

    fun closeVideoPreview() {
        _previewVideoItem.value = null
    }

    fun saveText(slotIndex: Int, content: String) {
        val date = _selectedDate.value
        viewModelScope.launch {
            repository.saveText(date, slotIndex, content)
            _activeTextSlotIndex.value = null
        }
    }

    fun addMediaFromUris(slotIndex: Int, type: MediaType, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val date = _selectedDate.value
        viewModelScope.launch {
            var successCount = 0
            for (uri in uris) {
                if (repository.addMediaFromUri(date, slotIndex, type, uri)) {
                    successCount++
                }
            }
            if (successCount == 0) {
                _statusMessage.tryEmit("导入失败，请重试")
            }
        }
    }

    fun addCapturedMedia(slotIndex: Int, type: MediaType, tempFile: File) {
        val date = _selectedDate.value
        viewModelScope.launch {
            val ok = repository.addCapturedMedia(date, slotIndex, type, tempFile)
            if (!ok) {
                _statusMessage.tryEmit("保存失败，请重试")
            }
        }
    }

    fun startAudioRecording(): Boolean {
        audioPlayer.stop()
        val outputFile = storageManager.createAudioOutputFile()
        val started = audioRecorder.start(outputFile)
        if (!started) {
            _statusMessage.tryEmit("无法启动录音，请检查麦克风权限")
        }
        return started
    }

    fun stopAudioRecordingAndSave(slotIndex: Int) {
        val result = audioRecorder.stop() ?: return
        val (file, durationMs) = result
        val date = _selectedDate.value
        viewModelScope.launch {
            val ok = repository.addRecordedAudio(date, slotIndex, file, durationMs)
            if (!ok) {
                _statusMessage.tryEmit("录音保存失败")
            }
        }
    }

    fun deleteMedia(item: MediaItemEntity) {
        if (audioPlayer.activeItemId.value == item.id) {
            audioPlayer.stop()
        }
        viewModelScope.launch {
            repository.deleteMedia(item)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.cancel()
        audioPlayer.stop()
    }
}
