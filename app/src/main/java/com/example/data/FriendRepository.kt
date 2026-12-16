package com.example.data

import android.content.Context
import android.net.Uri
import com.example.ai.JsonSafeParser
import com.example.auth.SupabaseAuthRepository
import com.squareup.moshi.Types
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class FriendRepository(
  private val context: Context,
  private val friendDao: FriendDao,
  private val httpClient: OkHttpClient? = null,
  private val authRepository: SupabaseAuthRepository? = null,
) {
  val friendsFlow: Flow<List<FriendEntity>> = friendDao.observeFriends()
  val discoverablePeopleFlow: Flow<List<FriendEntity>> = friendDao.observeDiscoverablePeople()
  val allMessagesFlow: Flow<List<ChatMessageEntity>> = friendDao.observeAllMessages()

  private val listMapAdapter = JsonSafeParser.moshi.adapter<List<Map<String, Any?>>>(
    Types.newParameterizedType(
      List::class.java,
      Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    ),
  )

  fun observeMessages(friendId: Long): Flow<List<ChatMessageEntity>> {
    return friendDao.observeMessagesForFriend(friendId)
  }

  suspend fun ensureDirectorySeeded() {
    if (friendDao.countAllDirectoryRows() > 0) return
    val baseTs = System.currentTimeMillis()
    val seed = DEFAULT_STUDY_PEERS.mapIndexed { index, (name, cls, subj) ->
      FriendEntity(
        name = name,
        handleOrEmail = "",
        studentClass = cls,
        subject = subj,
        avatarUriString = null,
        isFriend = false,
        createdAt = baseTs - index * 1000L,
      )
    }
    friendDao.insertAllIgnore(seed)
  }

  suspend fun searchCloudProfiles(query: String): List<FriendEntity> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    val cfg = authRepository?.getSupabaseConfig()
    val client = httpClient
    if (trimmed.isEmpty() || client == null || cfg == null || !cfg.isReady || cfg.url == null || cfg.anonKey == null) {
      return@withContext emptyList()
    }
    runCatching {
      val encoded = URLEncoder.encode(trimmed, "UTF-8")
      val url = "${cfg.url}/rest/v1/profiles?select=display_name,student_class,subject,avatar_url&display_name=ilike.*$encoded*&limit=20"
      val request = Request.Builder()
        .url(url)
        .addHeader("apikey", cfg.anonKey)
        .addHeader("Authorization", "Bearer ${cfg.anonKey}")
        .get()
        .build()

      client.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) return@use emptyList()
        val rows = listMapAdapter.fromJson(resp.body?.string().orEmpty()).orEmpty()
        rows.mapIndexedNotNull { idx, row ->
          val displayName = (row["display_name"] as? String)?.trim().orEmpty()
          if (displayName.isEmpty()) return@mapIndexedNotNull null
          FriendEntity(
            id = -10_000L - idx,
            name = displayName,
            handleOrEmail = "",
            studentClass = (row["student_class"] as? String)?.trim()?.ifBlank { "General" } ?: "General",
            subject = (row["subject"] as? String)?.trim()?.ifBlank { "All Subjects" } ?: "All Subjects",
            avatarUriString = (row["avatar_url"] as? String)?.trim()?.ifBlank { null },
            isFriend = false,
          )
        }
      }
    }.getOrElse { emptyList() }
  }

  suspend fun addFriend(
    name: String,
    handleOrEmail: String,
    studentClass: String,
    subject: String,
    avatarUri: Uri?,
  ): Long {
    val cleanName = name.trim()
    val existing = friendDao.findByNameIgnoreCase(cleanName)
    if (existing != null) {
      friendDao.setIsFriend(existing.id, isFriend = true, updatedAt = System.currentTimeMillis())
      return existing.id
    }

    val savedAvatar = if (avatarUri != null) {
      AnswerRepository.persistImageLocally(context, avatarUri, "friend_avatars") ?: avatarUri.toString()
    } else {
      null
    }
    return friendDao.insertFriend(
      FriendEntity(
        name = cleanName,
        handleOrEmail = handleOrEmail.trim(),
        studentClass = studentClass,
        subject = subject,
        avatarUriString = savedAvatar,
        isFriend = true,
      ),
    )
  }

  suspend fun promoteToFriend(person: FriendEntity): Long {
    if (person.id > 0L) {
      friendDao.setIsFriend(person.id, isFriend = true, updatedAt = System.currentTimeMillis())
      return person.id
    }
    return addFriend(
      name = person.name,
      handleOrEmail = person.handleOrEmail,
      studentClass = person.studentClass,
      subject = person.subject,
      avatarUri = null,
    )
  }

  suspend fun deleteFriend(friendId: Long) {
    friendDao.deleteMessagesForFriend(friendId)
    friendDao.setIsFriend(friendId, isFriend = false, updatedAt = System.currentTimeMillis())
  }

  suspend fun sendMessage(
    friendId: Long,
    text: String,
    imageUri: Uri?,
    replyToMessageId: Long?,
    replyToPreview: String?,
  ) {
    val savedPhoto = if (imageUri != null) {
      AnswerRepository.persistImageLocally(context, imageUri, "chat_photos") ?: imageUri.toString()
    } else {
      null
    }
    friendDao.insertMessage(
      ChatMessageEntity(
        friendId = friendId,
        senderIsMe = true,
        text = text.trim(),
        imageUriString = savedPhoto,
        replyToMessageId = replyToMessageId,
        replyToPreview = replyToPreview,
      ),
    )
  }

  suspend fun deleteMessage(messageId: Long) {
    friendDao.deleteMessage(messageId)
  }

  companion object {
    private val DEFAULT_STUDY_PEERS = listOf(
      Triple("Aarav Sharma", "Class 10", "Math"),
      Triple("Aanya Verma", "Class 11", "Physics"),
      Triple("Alex Rivera", "Class 12", "Computer Science"),
      Triple("Ananya Patel", "Class 10", "Chemistry"),
      Triple("Arjun Nair", "College", "Economics"),
      Triple("Bhavya Singh", "Class 9", "Biology"),
      Triple("Chloe Kim", "Class 11", "Math"),
      Triple("Dev Kapoor", "Class 12", "Physics"),
      Triple("Elena Ross", "College", "English"),
      Triple("Farhan Ali", "Class 10", "History"),
      Triple("Grace Lin", "Class 11", "Chemistry"),
      Triple("Harsh Mehta", "Class 12", "Math"),
      Triple("Ira Joshi", "Class 8", "Biology"),
      Triple("Jayden Cole", "Class 10", "Computer Science"),
      Triple("Kavya Rao", "Class 11", "Economics"),
      Triple("Liam Brooks", "Class 9", "Math"),
      Triple("Maya Iyer", "Class 12", "Biology"),
      Triple("Nikhil Sen", "College", "Computer Science"),
      Triple("Olivia Grant", "Class 10", "English"),
      Triple("Pranav Kulkarni", "Class 11", "Math"),
      Triple("Riya Das", "Class 10", "Physics"),
      Triple("Rohan Malhotra", "Class 12", "Chemistry"),
      Triple("Sana Sheikh", "Class 9", "History"),
      Triple("Tanvi Kulkarni", "Class 11", "Biology"),
      Triple("Varun Desai", "Class 10", "Math"),
      Triple("Zoya Khan", "Class 12", "English"),
    )

    fun filterAndSortPeople(
      people: List<FriendEntity>,
      query: String,
      excludeNamesLower: Set<String> = emptySet(),
    ): List<FriendEntity> {
      val q = query.trim().lowercase()
      return people
        .asSequence()
        .filter { person -> person.name.trim().lowercase() !in excludeNamesLower }
        .filter { person -> q.isEmpty() || person.name.lowercase().contains(q) }
        .sortedWith(
          compareByDescending<FriendEntity> {
            q.isNotEmpty() && it.name.lowercase().startsWith(q)
          }.thenBy { it.name.lowercase() },
        )
        .toList()
    }
  }
}
