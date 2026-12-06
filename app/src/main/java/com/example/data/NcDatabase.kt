package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NcProgramEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NcDatabase : RoomDatabase() {
    abstract fun ncProgramDao(): NcProgramDao

    companion object {
        @Volatile
        private var INSTANCE: NcDatabase? = null

        fun getInstance(context: Context): NcDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NcDatabase::class.java,
                    "cnc_simpro.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
