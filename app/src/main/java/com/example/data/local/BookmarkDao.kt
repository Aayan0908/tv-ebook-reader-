package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
  @Query("SELECT * FROM bookmarks ORDER BY created_at DESC")
  fun getAllBookmarks(): Flow<List<BookmarkEntity>>

  @Query("SELECT * FROM bookmarks WHERE book_id = :bookId ORDER BY page ASC")
  fun getBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>>

  @Query("SELECT * FROM bookmarks WHERE book_id = :bookId AND page = :page LIMIT 1")
  suspend fun getBookmarkByBookAndPage(bookId: String, page: Int): BookmarkEntity?

  @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE book_id = :bookId AND page = :page)")
  fun isPageBookmarkedFlow(bookId: String, page: Int): Flow<Boolean>

  @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE book_id = :bookId AND page = :page)")
  suspend fun isPageBookmarked(bookId: String, page: Int): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(bookmark: BookmarkEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

  @Query("DELETE FROM bookmarks WHERE id = :id")
  suspend fun deleteBookmarkById(id: String)

  @Query("DELETE FROM bookmarks WHERE book_id = :bookId AND page = :page")
  suspend fun deleteBookmarkByBookAndPage(bookId: String, page: Int)

  @Query("DELETE FROM bookmarks WHERE book_id = :bookId")
  suspend fun deleteBookmarksForBook(bookId: String)

  @Query("UPDATE bookmarks SET note = :note WHERE id = :id")
  suspend fun updateBookmarkNote(id: String, note: String)

  @Query("DELETE FROM bookmarks")
  suspend fun clearAll()
}
