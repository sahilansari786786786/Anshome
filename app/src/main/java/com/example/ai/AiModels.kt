package com.example.ai

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class AiProviderId(
  val wireId: String,
  val displayName: String,
  val defaultTextModel: String,
  val defaultVisionModel: String,
) {
  GROQ(
    wireId = "groq",
    displayName = "Groq",
    defaultTextModel = "openai/gpt-oss-120b",
    defaultVisionModel = "qwen/qwen3.8-27b",
  ),
  OPENROUTER(
    wireId = "openrouter",
    displayName = "OpenRouter",
    defaultTextModel = "openrouter/auto",
    defaultVisionModel = "openrouter/auto",
  ),
  CLOUDFLARE(
    wireId = "cloudflare",
    displayName = "Cloudflare",
    defaultTextModel = "@cf/meta/llama-3.1-8b-instruct-fast",
    defaultVisionModel = "@cf/meta/llama-3.2-11b-vision-instruct",
  ),
  GEMINI(
    wireId = "gemini",
    displayName = "Gemini",
    defaultTextModel = "gemini-2.5-flash",
    defaultVisionModel = "gemini-2.5-flash",
  ),
}

enum class AiEnginePreference(
  val label: String,
  val providerId: AiProviderId?,
) {
  AUTO("Fast Mix", null),
  GEMINI("Gemini", AiProviderId.GEMINI),
  CLOUDFLARE("Cloudflare", AiProviderId.CLOUDFLARE),
  OPENROUTER("OpenRouter", AiProviderId.OPENROUTER),
}

enum class AnswerRewriteMode(
  val label: String,
  val maxTokens: Int,
  val instruction: String,
) {
  ONE_SENTENCE(
    label = "1 Sentence",
    maxTokens = 160,
    instruction = "Rewrite the answer into exactly ONE clear, complete sentence.",
  ),
  SMALLER(
    label = "Smaller",
    maxTokens = 240,
    instruction = "Make the answer much smaller: ultra-brief, 2 to 3 short lines only.",
  ),
  SMALL(
    label = "Small",
    maxTokens = 380,
    instruction = "Make the answer small and concise while keeping the core facts.",
  ),
  BIG(
    label = "Big",
    maxTokens = 1000,
    instruction = "Make the answer bigger with thorough explanation and a clear example.",
  ),
  BIGGER(
    label = "Bigger",
    maxTokens = 1600,
    instruction = "Make the answer much bigger: deep-dive step-by-step breakdown, examples, and key nuances.",
  ),
}

data class AiCallOptions(
  val prompt: String,
  val systemInstruction: String? = null,
  val imageBase64: String? = null,
  val imageMimeType: String? = null,
  val expectStructuredJson: Boolean = false,
  val expectJsonArray: Boolean = false,
  val maxTokens: Int = 900,
  val preferredProvider: AiProviderId? = null,
)

data class AiCallResult(
  val text: String,
  val provider: AiProviderId,
  val latencyMs: Long,
  val modelUsed: String,
)

data class ProviderStatus(
  val id: AiProviderId,
  val configured: Boolean,
  val coolingDown: Boolean,
  val cooldownRemainingSeconds: Int,
  val successCount: Int,
  val errorCount: Int,
  val lastError: String?,
)

data class StructuredAnswer(
  val topic: String,
  val summary: String,
  val directAnswer: String,
  val takeaways: List<String>,
  val followUps: List<String>,
)

object JsonSafeParser {

  val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val mapType = Types.newParameterizedType(
    Map::class.java,
    String::class.java,
    Any::class.java,
  )
  private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)

  fun stripMarkdownFences(raw: String): String {
    var s = raw.trim()
    if (s.startsWith("```")) {
      val firstNewline = s.indexOf('\n')
      s = if (firstNewline != -1) s.substring(firstNewline + 1) else s.removePrefix("```json").removePrefix("```")
    }
    if (s.endsWith("```")) {
      s = s.removeSuffix("```")
    }
    return s.trim()
  }

  fun extractJsonMap(raw: String): Map<String, Any?>? {
    val trimmed = stripMarkdownFences(raw)
    try {
      return mapAdapter.fromJson(trimmed)
    } catch (_: Exception) {
      val start = trimmed.indexOf('{')
      val end = trimmed.lastIndexOf('}')
      if (start != -1 && end > start) {
        return try {
          mapAdapter.fromJson(trimmed.substring(start, end + 1))
        } catch (_: Exception) {
          null
        }
      }
    }
    return null
  }

  fun parseStructuredAnswer(raw: String): StructuredAnswer? {
    val map = extractJsonMap(raw) ?: return null
    val summary = (map["summary"] as? String)?.trim().orEmpty()
    val directAnswer = (map["directAnswer"] as? String)?.trim().orEmpty()
      .ifEmpty { (map["answer"] as? String)?.trim().orEmpty() }
    if (summary.isEmpty() && directAnswer.isEmpty()) return null

    val topic = (map["topic"] as? String)?.trim().orEmpty().ifEmpty { "General" }
    val takeaways = parseStringList(map["takeaways"])
    val followUps = parseStringList(map["followUps"])

    return StructuredAnswer(
      topic = topic,
      summary = summary.ifEmpty { directAnswer.take(140) },
      directAnswer = directAnswer.ifEmpty { summary },
      takeaways = takeaways,
      followUps = followUps,
    )
  }

  fun cleanFallbackAnswerText(raw: String): String {
    val cleaned = stripMarkdownFences(raw)
    if (!cleaned.trimStart().startsWith("{")) return cleaned
    val directMatch = Regex("\"directAnswer\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
      .find(cleaned)
      ?.groupValues
      ?.getOrNull(1)
    if (!directMatch.isNullOrBlank()) {
      return directMatch
        .replace("\\n", "\n")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
        .trim()
    }
    val summaryMatch = Regex("\"summary\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
      .find(cleaned)
      ?.groupValues
      ?.getOrNull(1)
    if (!summaryMatch.isNullOrBlank()) {
      return summaryMatch
        .replace("\\n", "\n")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
        .trim()
    }
    return cleaned
  }

  private fun parseStringList(raw: Any?): List<String> {
    val list = raw as? List<*> ?: return emptyList()
    return list.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
  }
}
