package com.aday.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aday.app.model.MediaType

@Entity(
    tableName = "text_slots",
    primaryKeys = ["date", "slotIndex"]
)
data class TextSlotEntity(
    val date: String,
    val slotIndex: Int,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["date"]),
        Index(value = ["date", "slotIndex"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val date: String,
    val slotIndex: Int,
    val type: MediaType,
    val filePath: String,
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
