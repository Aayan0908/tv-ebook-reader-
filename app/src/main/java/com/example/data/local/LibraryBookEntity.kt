package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.BookSourceType

@Entity(
  tableName = "library_books",
  indices = [
    Index(value = ["file_path"]),
    Index(value = ["title"])
  ]
)
data class LibraryBookEntity(
  @PrimaryKey
  val id: String,

  val title: String,

  val author: String,

  val format: String,

  @ColumnInfo(name = "file_path")
  val filePath: String,

  @ColumnInfo(name = "file_uri")
  val fileUri: String = filePath,

  @ColumnInfo(name = "file_size")
  val fileSize: Long = 0L,

  @ColumnInfo(name = "cover_color_hex")
  val coverColorHex: String = "#1E293B",

  @ColumnInfo(name = "last_read_position")
  val lastReadPosition: Int = 1,

  @ColumnInfo(name = "current_page")
  val currentPage: Int = lastReadPosition,

  @ColumnInfo(name = "total_pages")
  val totalPages: Int = 1,

  val progress: Float = 0f,

  @ColumnInfo(name = "last_read_timestamp")
  val lastReadTimestamp: Long = System.currentTimeMillis(),

  val source: String = "LOCAL",

  @ColumnInfo(name = "source_details")
  val sourceDetails: String = "",

  val synopsis: String = "",

  val series: String = "",

  @ColumnInfo(name = "series_index")
  val seriesIndex: Int = 0,

  val genres: String = ""
)

/**
 * Combined Room relation pairing local ebook metadata with its persisted ReadingPositionEntity.
 */
data class LocalEbookWithPosition(
  @Embedded val ebook: LibraryBookEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "book_id"
  )
  val readingPosition: ReadingPositionEntity?
)

fun LibraryBookEntity.toDomainModel(): Book {
  val resolvedPage = maxOf(lastReadPosition, currentPage).coerceAtLeast(1)
  val resolvedPath = filePath.ifBlank { fileUri }
  return Book(
    id = id,
    title = title,
    author = author,
    format = runCatching { BookFormat.valueOf(format) }.getOrDefault(BookFormat.EPUB),
    fileUri = resolvedPath,
    fileSize = fileSize,
    coverColorHex = coverColorHex,
    currentPage = resolvedPage,
    totalPages = totalPages,
    progress = progress,
    lastReadTimestamp = lastReadTimestamp,
    source = runCatching { BookSourceType.valueOf(source) }.getOrDefault(BookSourceType.LOCAL),
    sourceDetails = sourceDetails,
    synopsis = synopsis,
    series = series,
    seriesIndex = seriesIndex,
    genres = genres.split(",").map { it.trim() }.filter { it.isNotEmpty() }
  )
}

fun Book.toEntity(): LibraryBookEntity {
  return LibraryBookEntity(
    id = id,
    title = title,
    author = author,
    format = format.name,
    filePath = fileUri,
    fileUri = fileUri,
    fileSize = fileSize,
    coverColorHex = coverColorHex,
    lastReadPosition = currentPage,
    currentPage = currentPage,
    totalPages = totalPages,
    progress = progress,
    lastReadTimestamp = lastReadTimestamp,
    source = source.name,
    sourceDetails = sourceDetails,
    synopsis = synopsis,
    series = series,
    seriesIndex = seriesIndex,
    genres = genres.joinToString(",")
  )
}
