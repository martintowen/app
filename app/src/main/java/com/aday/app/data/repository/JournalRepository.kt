package com.aday.app.data.repository

import android.net.Uri
import com.aday.app.data.local.AdayDao
import com.aday.app.data.local.MediaItemEntity
import com.aday.app.data.local.MediaStorageManager
import com.aday.app.data.local.TextSlotEntity
import com.aday.app.model.DayOverviewUiModel
import com.aday.app.model.MediaType
import com.aday.app.model.SlotUiModel
import com.aday.app.model.TimeSlotUtils
import com.aday.app.model.toOverviewItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class JournalRepository(
    private val dao: AdayDao,
    private val storageManager: MediaStorageManager
) {

    fun observeAvailableDates(): Flow<List<String>> {
        return dao.observeRecordedDates().map { recorded ->
            val today = TimeSlotUtils.todayDateString()
            (recorded + today).distinct().sorted()
        }
    }

    fun observeDaySlots(date: String): Flow<List<SlotUiModel>> {
        return combine(
            dao.observeTextSlotsForDate(date),
            dao.observeMediaForDate(date)
        ) { texts, media ->
            val textMap = texts.associateBy { it.slotIndex }
            val mediaBySlot = media.groupBy { it.slotIndex }

            // Build newest-first list: 47 (23:30 - 24:00) down to 0 (00:00 - 00:30)
            (TimeSlotUtils.TOTAL_SLOTS - 1 downTo 0).map { slotIndex ->
                val slotMedia = mediaBySlot[slotIndex].orEmpty()
                SlotUiModel(
                    date = date,
                    slotIndex = slotIndex,
                    timeRangeLabel = TimeSlotUtils.slotRangeLabel(slotIndex),
                    startTimeLabel = TimeSlotUtils.slotStartLabel(slotIndex),
                    textContent = textMap[slotIndex]?.content.orEmpty(),
                    images = slotMedia.filter { it.type == MediaType.IMAGE },
                    videos = slotMedia.filter { it.type == MediaType.VIDEO },
                    audios = slotMedia.filter { it.type == MediaType.AUDIO }
                )
            }
        }
    }

    fun observeDayOverview(date: String): Flow<DayOverviewUiModel> {
        return combine(
            dao.observeTextSlotsForDate(date),
            dao.observeMediaForDate(date)
        ) { texts, media ->
            DayOverviewUiModel(
                texts = texts
                    .filter { it.content.isNotBlank() }
                    .sortedByDescending { it.slotIndex }
                    .map { it.toOverviewItem() },
                images = media.filter { it.type == MediaType.IMAGE },
                videos = media.filter { it.type == MediaType.VIDEO },
                audios = media.filter { it.type == MediaType.AUDIO }
            )
        }
    }

    suspend fun saveText(date: String, slotIndex: Int, content: String) {
        withContext(Dispatchers.IO) {
            if (content.isBlank()) {
                dao.deleteTextSlot(date, slotIndex)
            } else {
                dao.upsertTextSlot(
                    TextSlotEntity(
                        date = date,
                        slotIndex = slotIndex,
                        content = content.trimEnd(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun addMediaFromUri(date: String, slotIndex: Int, type: MediaType, uri: Uri): Boolean {
        val stored = storageManager.importFromUri(uri, type) ?: return false
        dao.insertMediaItem(
            MediaItemEntity(
                date = date,
                slotIndex = slotIndex,
                type = type,
                filePath = stored.filePath,
                durationMs = stored.durationMs
            )
        )
        return true
    }

    suspend fun addCapturedMedia(date: String, slotIndex: Int, type: MediaType, file: File): Boolean {
        val stored = storageManager.importCapturedFile(file, type) ?: return false
        dao.insertMediaItem(
            MediaItemEntity(
                date = date,
                slotIndex = slotIndex,
                type = type,
                filePath = stored.filePath,
                durationMs = stored.durationMs
            )
        )
        return true
    }

    suspend fun addRecordedAudio(date: String, slotIndex: Int, file: File, fallbackDurationMs: Long): Boolean {
        if (!file.exists() || file.length() == 0L) {
            file.delete()
            return false
        }
        val measured = storageManager.extractDurationMs(file.absolutePath)
        val finalDuration = if (measured > 0L) measured else fallbackDurationMs
        dao.insertMediaItem(
            MediaItemEntity(
                date = date,
                slotIndex = slotIndex,
                type = MediaType.AUDIO,
                filePath = file.absolutePath,
                durationMs = finalDuration
            )
        )
        return true
    }

    suspend fun deleteMedia(item: MediaItemEntity) {
        withContext(Dispatchers.IO) {
            dao.deleteMediaItemById(item.id)
            storageManager.deleteFile(item.filePath)
        }
    }
}
