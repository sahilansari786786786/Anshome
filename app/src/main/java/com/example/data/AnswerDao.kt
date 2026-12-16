package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AnswerDao {
  @Query("SELECT * FROM answers ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<AnswerEntity>>

  @Query("SELECT * FROM answers WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): AnswerEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: AnswerEntity): Long

  @Update
  suspend fun update(entity: AnswerEntity)

  @Query("UPDATE answers SET isBookmarked = NOT isBookmarked WHERE id = :id")
  suspend fun toggleBookmark(id: Long)

  @Query("DELETE FROM answers WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM answers")
  suspend fun deleteAll()
}
