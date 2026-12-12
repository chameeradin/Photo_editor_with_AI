package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class, ExportRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WaveDatabase : RoomDatabase() {
    abstract fun waveDao(): WaveDao

    companion object {
        @Volatile
        private var INSTANCE: WaveDatabase? = null

        fun getInstance(context: Context): WaveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WaveDatabase::class.java,
                    "wave_photo_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
