package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CallLogEntity
import com.example.data.model.ContactEntity
import com.example.data.model.RecordingEntity

@Database(
    entities = [ContactEntity::class, CallLogEntity::class, RecordingEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AlapDatabase : RoomDatabase() {
    abstract fun alapDao(): AlapDao

    companion object {
        @Volatile
        private var INSTANCE: AlapDatabase? = null

        fun getInstance(context: Context): AlapDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlapDatabase::class.java,
                    "alap_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
