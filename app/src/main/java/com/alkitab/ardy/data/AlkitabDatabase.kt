package com.alkitab.ardy.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VerseEntity::class,
        MarkedVerseEntity::class,
        HistoryEntity::class,
        TranslationPackEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AlkitabDatabase : RoomDatabase() {

    abstract fun alkitabDao(): AlkitabDao

    companion object {
        @Volatile
        private var INSTANCE: AlkitabDatabase? = null

        fun getInstance(context: Context): AlkitabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlkitabDatabase::class.java,
                    "alkitab_offline.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
