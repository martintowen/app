package com.aday.app.model

import com.aday.app.data.local.MediaItemEntity
import com.aday.app.data.local.TextSlotEntity
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

enum class MediaType {
    IMAGE,
    VIDEO,
    AUDIO
}

data class SlotUiModel(
    val date: String,
    val slotIndex: Int,
    val timeRangeLabel: String,
    val startTimeLabel: String,
    val textContent: String,
    val images: List<MediaItemEntity>,
    val videos: List<MediaItemEntity>,
    val audios: List<MediaItemEntity>
) {
    val hasAnyContent: Boolean
        get() = textContent.isNotBlank() || images.isNotEmpty() || videos.isNotEmpty() || audios.isNotEmpty()
}

data class TextOverviewItem(
    val slotIndex: Int,
    val startTimeLabel: String,
    val content: String
)

data class DayOverviewUiModel(
    val texts: List<TextOverviewItem> = emptyList(),
    val images: List<MediaItemEntity> = emptyList(),
    val videos: List<MediaItemEntity> = emptyList(),
    val audios: List<MediaItemEntity> = emptyList()
)

object TimeSlotUtils {
    const val TOTAL_SLOTS = 48

    fun todayDateString(): String = LocalDate.now().toString()

    fun currentSlotIndex(): Int {
        val now = LocalTime.now()
        return (now.hour * 2) + if (now.minute >= 30) 1 else 0
    }

    /**
     * Converts a chronological slotIndex (0..47) into the display list index
     * where newest slots are placed at the top (47 downTo 0).
     */
    fun toNewestFirstListIndex(slotIndex: Int): Int {
        return (TOTAL_SLOTS - 1 - slotIndex).coerceIn(0, TOTAL_SLOTS - 1)
    }

    fun slotStartLabel(slotIndex: Int): String {
        val totalMinutes = slotIndex.coerceIn(0, TOTAL_SLOTS - 1) * 30
        val hour = totalMinutes / 60
        val minute = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    fun slotRangeLabel(slotIndex: Int): String {
        val clamped = slotIndex.coerceIn(0, TOTAL_SLOTS - 1)
        val startMin = clamped * 30
        val endMin = startMin + 30
        val startH = startMin / 60
        val startM = startMin % 60
        val endH = endMin / 60
        val endM = endMin % 60
        return String.format(Locale.US, "%02d:%02d - %02d:%02d", startH, startM, endH, endM)
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun buildEmptySlot(date: String, slotIndex: Int): SlotUiModel = SlotUiModel(
    date = date,
    slotIndex = slotIndex,
    timeRangeLabel = TimeSlotUtils.slotRangeLabel(slotIndex),
    startTimeLabel = TimeSlotUtils.slotStartLabel(slotIndex),
    textContent = "",
    images = emptyList(),
    videos = emptyList(),
    audios = emptyList()
)

fun TextSlotEntity.toOverviewItem(): TextOverviewItem = TextOverviewItem(
    slotIndex = slotIndex,
    startTimeLabel = TimeSlotUtils.slotStartLabel(slotIndex),
    content = content
)
