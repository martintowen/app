package com.aday.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TextSlotEntity::class, MediaItemEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AdayDatabase : RoomDatabase() {
    abstract fun adayDao(): AdayDao

    companion object {
        @Volatile
        private var instance: AdayDatabase? = null

        fun getInstance(context: Context): AdayDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AdayDatabase::class.java,
                    "aday.db"
                ).build().also { instance = it }
            }
        }
    }
}
