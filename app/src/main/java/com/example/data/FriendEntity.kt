package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "friends")
data class FriendEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val handleOrEmail: String,
  val studentClass: String = "General",
  val subject: String = "All Subjects",
  val avatarUriString: String? = null,
  val isFriend: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val friendId: Long,
  val senderIsMe: Boolean = true,
  val text: String,
  val imageUriString: String? = null,
  val replyToMessageId: Long? = null,
  val replyToPreview: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)
