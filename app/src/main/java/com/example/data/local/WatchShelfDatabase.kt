package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FolderEntity::class, VideoEntity::class], version = 1, exportSchema = false)
abstract class WatchShelfDatabase : RoomDatabase() {
  abstract fun shelfDao(): ShelfDao

  companion object {
    @Volatile private var INSTANCE: WatchShelfDatabase? = null

    fun getInstance(context: Context): WatchShelfDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                WatchShelfDatabase::class.java,
                "watchshelf.db",
              )
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
