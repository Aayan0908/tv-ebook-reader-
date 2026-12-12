package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingPositionDao {
  @Query("SELECT * FROM reading_positions ORDER BY last_read_timestamp DESC")
  fun getAllReadingPositions(): Flow<List<ReadingPositionEntity>>

  @Query("SELECT * FROM reading_positions WHERE book_id = :bookId LIMIT 1")
  suspend fun getReadingPosition(bookId: String): ReadingPositionEntity?

  @Query("SELECT * FROM reading_positions WHERE file_path = :filePath LIMIT 1")
  suspend fun getReadingPositionByFilePath(filePath: String): ReadingPositionEntity?

  @Query("SELECT * FROM reading_positions WHERE book_id = :bookId LIMIT 1")
  fun getReadingPositionFlow(bookId: String): Flow<ReadingPositionEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveReadingPosition(position: ReadingPositionEntity)

  @Query("DELETE FROM reading_positions WHERE book_id = :bookId")
  suspend fun deleteReadingPosition(bookId: String)
}
