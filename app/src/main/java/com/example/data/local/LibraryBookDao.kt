package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryBookDao {
  @Query("SELECT * FROM library_books ORDER BY last_read_timestamp DESC")
  fun getAllBooks(): Flow<List<LibraryBookEntity>>

  @Transaction
  @Query("SELECT * FROM library_books ORDER BY last_read_timestamp DESC")
  fun getBooksWithReadingPositions(): Flow<List<LocalEbookWithPosition>>

  @Query("""
    SELECT * FROM library_books 
    WHERE title LIKE '%' || :query || '%' 
       OR file_path LIKE '%' || :query || '%' 
       OR file_uri LIKE '%' || :query || '%' 
       OR author LIKE '%' || :query || '%'
    ORDER BY last_read_timestamp DESC
  """)
  fun searchBooks(query: String): Flow<List<LibraryBookEntity>>

  @Query("SELECT * FROM library_books WHERE id = :bookId LIMIT 1")
  suspend fun getBookById(bookId: String): LibraryBookEntity?

  @Query("SELECT * FROM library_books WHERE file_path = :filePath OR file_uri = :filePath LIMIT 1")
  suspend fun getBookByFilePath(filePath: String): LibraryBookEntity?

  @Query("""
    UPDATE library_books
    SET last_read_position = :position,
        current_page = :position,
        total_pages = :totalPages,
        progress = :progress,
        last_read_timestamp = :timestamp
    WHERE id = :bookId
  """)
  suspend fun updateLastReadPosition(
    bookId: String,
    position: Int,
    totalPages: Int,
    progress: Float,
    timestamp: Long = System.currentTimeMillis()
  )

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBook(book: LibraryBookEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBooks(books: List<LibraryBookEntity>)

  @Query("DELETE FROM library_books WHERE id = :bookId")
  suspend fun deleteBookById(bookId: String)

  @Query("DELETE FROM library_books")
  suspend fun deleteAllBooks()

  @Query("SELECT COUNT(*) FROM library_books")
  suspend fun getBookCount(): Int
}
