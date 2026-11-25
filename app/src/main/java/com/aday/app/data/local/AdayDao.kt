package com.aday.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AdayDao {

    @Query("SELECT * FROM text_slots WHERE date = :date ORDER BY slotIndex DESC")
    fun observeTextSlotsForDate(date: String): Flow<List<TextSlotEntity>>

    @Query("SELECT * FROM media_items WHERE date = :date ORDER BY slotIndex DESC, createdAt DESC")
    fun observeMediaForDate(date: String): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT DISTINCT date FROM text_slots WHERE TRIM(content) != ''
        UNION
        SELECT DISTINCT date FROM media_items
        ORDER BY date ASC
        """
    )
    fun observeRecordedDates(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTextSlot(entity: TextSlotEntity)

    @Query("DELETE FROM text_slots WHERE date = :date AND slotIndex = :slotIndex")
    suspend fun deleteTextSlot(date: String, slotIndex: Int)

    @Insert
    suspend fun insertMediaItem(entity: MediaItemEntity): Long

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteMediaItemById(id: Long)
}
