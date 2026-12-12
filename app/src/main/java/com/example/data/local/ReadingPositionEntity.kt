package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "reading_positions",
  indices = [Index(value = ["file_path"])]
)
data class ReadingPositionEntity(
  @PrimaryKey
  @ColumnInfo(name = "book_id")
  val bookId: String,

  @ColumnInfo(name = "file_path")
  val filePath: String,

  @ColumnInfo(name = "last_page")
  val lastPage: Int,

  @ColumnInfo(name = "total_pages")
  val totalPages: Int,

  @ColumnInfo(name = "progress_percentage")
  val progressPercentage: Float,

  @ColumnInfo(name = "last_read_timestamp")
  val lastReadTimestamp: Long = System.currentTimeMillis(),

  @ColumnInfo(name = "is_finished")
  val isFinished: Boolean = false
)
