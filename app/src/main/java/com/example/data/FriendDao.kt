package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FriendDao {
  @Query("SELECT * FROM friends WHERE isFriend = 1 ORDER BY createdAt DESC")
  fun observeFriends(): Flow<List<FriendEntity>>

  @Query("SELECT * FROM friends WHERE isFriend = 0 ORDER BY name COLLATE NOCASE ASC")
  fun observeDiscoverablePeople(): Flow<List<FriendEntity>>

  @Query("SELECT COUNT(*) FROM friends")
  suspend fun countAllDirectoryRows(): Int

  @Query("SELECT * FROM friends WHERE LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun findByNameIgnoreCase(name: String): FriendEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFriend(friend: FriendEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(people: List<FriendEntity>)

  @Query("UPDATE friends SET isFriend = :isFriend, createdAt = :updatedAt WHERE id = :friendId")
  suspend fun setIsFriend(friendId: Long, isFriend: Boolean, updatedAt: Long)

  @Query("DELETE FROM friends WHERE id = :friendId")
  suspend fun deleteFriend(friendId: Long)

  @Query("SELECT * FROM chat_messages WHERE friendId = :friendId ORDER BY createdAt ASC")
  fun observeMessagesForFriend(friendId: Long): Flow<List<ChatMessageEntity>>

  @Query("SELECT * FROM chat_messages ORDER BY createdAt DESC")
  fun observeAllMessages(): Flow<List<ChatMessageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: ChatMessageEntity): Long

  @Query("DELETE FROM chat_messages WHERE friendId = :friendId")
  suspend fun deleteMessagesForFriend(friendId: Long)

  @Query("DELETE FROM chat_messages WHERE id = :messageId")
  suspend fun deleteMessage(messageId: Long)
}
