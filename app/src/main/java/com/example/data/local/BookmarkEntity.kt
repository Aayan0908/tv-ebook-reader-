package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.Bookmark
import java.util.UUID

@Entity(
  tableName = "bookmarks",
  indices = [
    Index(value = ["book_id", "page"], unique = true)
  ]
)
data class BookmarkEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String = UUID.randomUUID().toString(),

  @ColumnInfo(name = "book_id")
  val bookId: String,

  @ColumnInfo(name = "page")
  val page: Int,

  @ColumnInfo(name = "title")
  val title: String,

  @ColumnInfo(name = "preview_snippet")
  val previewSnippet: String,

  @ColumnInfo(name = "note")
  val note: String = "",

  @ColumnInfo(name = "created_at")
  val createdAt: Long = System.currentTimeMillis()
)

fun BookmarkEntity.toDomainModel(): Bookmark = Bookmark(
  id = id,
  bookId = bookId,
  page = page,
  title = title,
  previewSnippet = previewSnippet,
  note = note,
  timestamp = createdAt
)

fun Bookmark.toEntity(): BookmarkEntity = BookmarkEntity(
  id = id,
  bookId = bookId,
  page = page,
  title = title,
  previewSnippet = previewSnippet,
  note = note,
  createdAt = timestamp
)
