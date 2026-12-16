package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.ai.AiCallOptions
import com.example.ai.AiProviderId
import com.example.ai.AnswerRewriteMode
import com.example.ai.JsonSafeParser
import com.example.ai.RotatingAiRouter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AnswerRepository(
  private val context: Context,
  private val aiRouter: RotatingAiRouter,
  private val answerDao: AnswerDao,
) {

  val answersFlow: Flow<List<AnswerEntity>> = answerDao.observeAll()

  suspend fun askQuestion(
    question: String,
    imageUri: Uri?,
    structuredMode: Boolean,
    studentClass: String,
    subject: String,
    replyToSnippet: String?,
    preferredProvider: AiProviderId? = null,
    onTryingProvider: (AiProviderId) -> Unit,
  ): Result<AnswerEntity> {
    return try {
      val trimmedQuestion = question.trim()
      val effectivePrompt = if (trimmedQuestion.isEmpty() && imageUri != null) {
        "Analyze this image and explain what is shown clearly."
      } else {
        trimmedQuestion
      }

      val promptWithContext = if (!replyToSnippet.isNullOrBlank()) {
        "Replying to earlier context:\n\"$replyToSnippet\"\n\nQuestion:\n$effectivePrompt"
      } else {
        effectivePrompt
      }

      val encodedImage = if (imageUri != null) {
        encodeImageToBase64(imageUri)
      } else {
        null
      }

      val savedImagePath = if (imageUri != null) {
        persistImageLocally(context, imageUri, "answer_images") ?: imageUri.toString()
      } else {
        null
      }

      val academicContext = "Tailor depth, examples, and clarity for $studentClass ($subject)."
      val mathStepRule = if (subject.equals("Math", ignoreCase = true) || isMathQuestion(effectivePrompt)) {
        "MATH RULE: Solve strictly step-by-step using equations, formulas, and numbers (Step 1:, Step 2:, ..., Final Answer:). Minimize words and do NOT explain in prose paragraphs."
      } else {
        "If the question involves math or calculations, show step-by-step equations and numbers (Step 1:, Step 2:, ..., Final Answer:) instead of long prose."
      }

      val systemPrompt = if (structuredMode) {
        """
        You are Answer Home, a fast, accurate editorial tutor. $academicContext
        $mathStepRule
        Respond ONLY with a valid JSON object matching this schema:
        {
          "topic": "Short 1-3 word category label",
          "summary": "One crisp 1-2 sentence executive takeaway (or Final Answer for math)",
          "directAnswer": "Clear, accurate explanation (use Step 1 / Step 2 equations on new lines for math)",
          "takeaways": ["2 to 4 concise key steps or formulas"],
          "followUps": ["2 short natural follow-up questions"]
        }
        """.trimIndent()
      } else {
        "You are Answer Home, a fast, clear, and accurate tutor. $academicContext $mathStepRule Give direct, well-structured answers."
      }

      val result = aiRouter.runRotatingAi(
        options = AiCallOptions(
          prompt = promptWithContext,
          systemInstruction = systemPrompt,
          imageBase64 = encodedImage,
          imageMimeType = if (encodedImage != null) "image/jpeg" else null,
          expectStructuredJson = structuredMode,
          maxTokens = if (structuredMode) 1024 else 720,
          preferredProvider = preferredProvider,
        ),
        onTryingProvider = onTryingProvider,
      )

      val structured = if (structuredMode) {
        JsonSafeParser.parseStructuredAnswer(result.text)
      } else {
        null
      }

      val entity = AnswerEntity(
        question = effectivePrompt,
        answerText = structured?.directAnswer ?: JsonSafeParser.cleanFallbackAnswerText(result.text),
        summary = structured?.summary.orEmpty(),
        takeawaysJson = AnswerEntity.encodeJsonList(structured?.takeaways.orEmpty()),
        followUpsJson = AnswerEntity.encodeJsonList(structured?.followUps.orEmpty()),
        topic = structured?.topic ?: subject,
        studentClass = studentClass,
        subject = subject,
        replyToSnippet = replyToSnippet,
        providerId = "ai",
        modelUsed = "protected",
        latencyMs = result.latencyMs,
        imageUriString = savedImagePath,
        isStructured = structured != null,
      )

      val insertedId = answerDao.insert(entity)
      Result.success(entity.copy(id = insertedId))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun rewriteAnswer(
    answerId: Long,
    mode: AnswerRewriteMode,
    preferredProvider: AiProviderId? = null,
    onTryingProvider: (AiProviderId) -> Unit,
  ): Result<AnswerEntity> {
    return try {
      val existing = answerDao.getById(answerId)
        ?: return Result.failure(IllegalStateException("Answer not found."))

      val mathStepRule = if (mode != AnswerRewriteMode.ONE_SENTENCE &&
        (existing.subject.equals("Math", ignoreCase = true) || isMathQuestion(existing.question))
      ) {
        "For math, format strictly step-by-step with equations and numbers (Step 1:, Step 2:, ..., Final Answer:) rather than wordy text."
      } else {
        ""
      }

      val systemPrompt =
        "You are Answer Home. Adjust the answer length accurately for ${existing.studentClass} (${existing.subject}). ${mode.instruction} $mathStepRule Return plain text only without markdown code fences."

      val prompt = """
        Original Question: ${existing.question}
        Current Answer: ${existing.answerText}
        
        Task: ${mode.instruction}
      """.trimIndent()

      val result = aiRouter.runRotatingAi(
        options = AiCallOptions(
          prompt = prompt,
          systemInstruction = systemPrompt,
          expectStructuredJson = false,
          maxTokens = mode.maxTokens,
          preferredProvider = preferredProvider,
        ),
        onTryingProvider = onTryingProvider,
      )

      val updated = existing.copy(
        answerText = result.text.trim(),
        summary = if (mode == AnswerRewriteMode.ONE_SENTENCE || mode == AnswerRewriteMode.SMALLER) {
          ""
        } else {
          existing.summary
        },
        takeawaysJson = if (mode == AnswerRewriteMode.ONE_SENTENCE || mode == AnswerRewriteMode.SMALLER) {
          "[]"
        } else {
          existing.takeawaysJson
        },
        providerId = "ai",
        modelUsed = "protected",
        latencyMs = result.latencyMs,
      )

      answerDao.update(updated)
      Result.success(updated)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun toggleBookmark(id: Long) {
    answerDao.toggleBookmark(id)
  }

  suspend fun deleteAnswer(id: Long) {
    answerDao.deleteById(id)
  }

  private suspend fun encodeImageToBase64(uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      val maxDim = 960
      var sampleSize = 1
      while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return@withContext null

      val scaled = scaleBitmapIfNeeded(bitmap, maxDim)
      val out = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
      if (scaled !== bitmap) scaled.recycle()
      bitmap.recycle()
      Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
  }

  private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }

  companion object {
    private val MATH_SIGNAL_REGEX = Regex(
      "\\d\\s*[+\\-*/^=]\\s*\\d|\\b(solve|simplify|factor|integrate|differentiate|derivative|integral|equation|quadratic|algebra|geometry|trigonometry|calculus|polynomial|fraction|ratio|percent|matrix|area|volume|perimeter|radius|hypotenuse|sin|cos|tan|log|sqrt)\\b",
      RegexOption.IGNORE_CASE,
    )

    fun isMathQuestion(prompt: String): Boolean = MATH_SIGNAL_REGEX.containsMatchIn(prompt)

    suspend fun persistImageLocally(
      context: Context,
      uri: Uri,
      folderName: String,
    ): String? = withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, folderName).apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(file).use { output ->
            input.copyTo(output)
          }
        }
        Uri.fromFile(file).toString()
      }.getOrNull()
    }
  }
}
