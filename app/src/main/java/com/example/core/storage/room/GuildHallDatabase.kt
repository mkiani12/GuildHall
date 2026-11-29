package com.example.core.storage.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalProfileEntity::class,
        LocalMatchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GuildHallDatabase : RoomDatabase() {
    abstract fun localProfileDao(): LocalProfileDao
    abstract fun localMatchHistoryDao(): LocalMatchHistoryDao

    companion object {
        private const val DATABASE_NAME = "guildhall_local.db"

        @Volatile
        private var INSTANCE: GuildHallDatabase? = null

        fun getInstance(context: Context): GuildHallDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GuildHallDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
