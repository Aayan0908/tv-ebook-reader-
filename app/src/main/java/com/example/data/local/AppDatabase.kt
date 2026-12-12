package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.concurrent.ConcurrentHashMap

@Database(
  entities = [
    BookmarkEntity::class,
    ReadingPositionEntity::class,
    LibraryBookEntity::class
  ],
  version = 4,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun bookmarkDao(): BookmarkDao
  abstract fun readingPositionDao(): ReadingPositionDao
  abstract fun libraryBookDao(): LibraryBookDao

  companion object {
    private val instances = ConcurrentHashMap<String, AppDatabase>()

    fun getInstance(context: Context, userId: String = ""): AppDatabase {
      val safeKey = userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
      val dbName = if (safeKey.isBlank()) {
        "tv_reader_bookmarks.db"
      } else {
        "tv_reader_user_${safeKey}.db"
      }
      return instances[dbName] ?: synchronized(this) {
        instances[dbName] ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          dbName
        )
          .fallbackToDestructiveMigration()
          .build().also { instances[dbName] = it }
      }
    }

    fun createInMemory(context: Context): AppDatabase {
      return Room.inMemoryDatabaseBuilder(
        context.applicationContext,
        AppDatabase::class.java
      )
        .allowMainThreadQueries()
        .build()
    }
  }
}
