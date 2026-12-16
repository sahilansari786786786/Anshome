package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ai.JsonSafeParser
import com.squareup.moshi.Types

@Entity(tableName = "answers")
data class AnswerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val question: String,
  val answerText: String,
  val summary: String,
  val takeawaysJson: String,
  val followUpsJson: String,
  val topic: String,
  val studentClass: String = "General",
  val subject: String = "All Subjects",
  val replyToSnippet: String? = null,
  val providerId: String,
  val modelUsed: String,
  val latencyMs: Long,
  val imageUriString: String?,
  val isStructured: Boolean,
  val isBookmarked: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
) {
  fun takeawaysList(): List<String> = decodeJsonList(takeawaysJson)

  fun followUpsList(): List<String> = decodeJsonList(followUpsJson)

  companion object {
    private val listAdapter = JsonSafeParser.moshi.adapter<List<String>>(
      Types.newParameterizedType(List::class.java, String::class.java),
    )

    fun encodeJsonList(items: List<String>): String {
      return listAdapter.toJson(items)
    }

    fun decodeJsonList(json: String): List<String> {
      if (json.isBlank()) return emptyList()
      return try {
        listAdapter.fromJson(json)?.filter { it.isNotBlank() }.orEmpty()
      } catch (_: Exception) {
        emptyList()
      }
    }
  }
}
