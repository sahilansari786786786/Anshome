package com.example.ai

import com.example.BuildConfig
import com.example.auth.SupabaseAuthRepository
import com.example.security.EphemeralSecretMask
import com.squareup.moshi.Types
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class AiRouterException(
  message: String,
  val statusCode: Int,
) : Exception(message)

class RotatingAiRouter(
  private val httpClient: OkHttpClient,
  private val configProvider: ProviderConfigSource = BuildConfigProviderSource,
) {

  interface ProviderConfigSource {
    val groqApiKey: String
    val openRouterApiKey: String
    val cloudflareApiToken: String
    val cloudflareAccountId: String
    val geminiApiKey: String
      get() = ""
    val supabaseUrl: String
      get() = ""
    val supabaseAnonKey: String
      get() = ""
  }

  object BuildConfigProviderSource : ProviderConfigSource {
    override val groqApiKey: String
      get() = BuildConfig.GROQ_API_KEY

    override val openRouterApiKey: String
      get() = BuildConfig.OPENROUTER_API_KEY

    override val cloudflareApiToken: String
      get() = BuildConfig.CLOUDFLARE_API_TOKEN

    override val cloudflareAccountId: String
      get() = BuildConfig.CLOUDFLARE_ACCOUNT_ID

    override val geminiApiKey: String
      get() = BuildConfig.GEMINI_API_KEY

    override val supabaseUrl: String
      get() = BuildConfig.VITE_SUPABASE_URL

    override val supabaseAnonKey: String
      get() = BuildConfig.VITE_SUPABASE_ANON_KEY
  }

  private val mutex = Mutex()
  private var rotationCursor = 0
  private var proxyNotDeployed = false
  private val cooldownUntil = mutableMapOf<AiProviderId, Long>()
  private val successCounts = mutableMapOf<AiProviderId, Int>()
  private val errorCounts = mutableMapOf<AiProviderId, Int>()
  private val lastErrors = mutableMapOf<AiProviderId, String?>()
  private val observedLatencyMs = mutableMapOf<AiProviderId, Long>()

  private val _statuses = MutableStateFlow(buildStatuses())
  val statuses: StateFlow<List<ProviderStatus>> = _statuses.asStateFlow()

  private val _nextProviderIndex = MutableStateFlow(0)
  val nextProviderIndex: StateFlow<Int> = _nextProviderIndex.asStateFlow()

  private val mapAdapter = JsonSafeParser.moshi.adapter<Map<String, Any?>>(
    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
  )

  private var discoveredGroqTextModel: String? = null
  private var discoveredGroqVisionModel: String? = null

  private val aiClient: OkHttpClient by lazy {
    httpClient.newBuilder()
      .callTimeout(20, TimeUnit.SECONDS)
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(18, TimeUnit.SECONDS)
      .build()
  }

  fun refreshStatuses() {
    _statuses.value = buildStatuses()
  }

  suspend fun clearCooldowns() {
    mutex.withLock {
      cooldownUntil.clear()
      lastErrors.clear()
      proxyNotDeployed = false
      _statuses.value = buildStatuses()
    }
  }

  fun getActiveProviders(): List<AiProviderId> {
    val active = mutableListOf<AiProviderId>()
    if (!getGroqMask().isEmpty) active.add(AiProviderId.GROQ)
    if (!getGeminiMask().isEmpty) active.add(AiProviderId.GEMINI)
    if (getCloudflareMasks() != null) active.add(AiProviderId.CLOUDFLARE)
    if (!getOpenRouterMask().isEmpty) active.add(AiProviderId.OPENROUTER)
    return active
  }

  private fun hasServerProxyConfigured(): Boolean {
    return !proxyNotDeployed && getSupabaseProxyConfig() != null
  }

  suspend fun runRotatingAi(
    options: AiCallOptions,
    onTryingProvider: (AiProviderId) -> Unit = {},
  ): AiCallResult {
    // 1. Prefer server-side proxy first so API keys never reside on the client device
    val proxyCfg = if (!proxyNotDeployed) getSupabaseProxyConfig() else null
    if (proxyCfg != null) {
      val startedAt = System.currentTimeMillis()
      val proxyText = tryCallServerProxy(proxyCfg.first, proxyCfg.second, options)
      if (!proxyText.isNullOrBlank()) {
        val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        val providerUsed = options.preferredProvider ?: AiProviderId.GROQ
        mutex.withLock {
          observedLatencyMs[providerUsed] = latency
          successCounts[providerUsed] = (successCounts[providerUsed] ?: 0) + 1
          _statuses.value = buildStatuses()
        }
        return AiCallResult(
          text = proxyText,
          provider = providerUsed,
          latencyMs = latency,
          modelUsed = "protected",
        )
      }
    }

    val active = getActiveProviders()
    if (active.isEmpty()) {
      throw AiRouterException(
        "AI service is not ready yet. Please configure your server proxy or secrets and try again.",
        503,
      )
    }

    val ordered: List<AiProviderId> = mutex.withLock {
      val now = System.currentTimeMillis()
      rotationCursor = (rotationCursor + 1) % 1_000_000
      _nextProviderIndex.value = rotationCursor % active.size

      val preferred = options.preferredProvider?.takeIf { it in active }
      val ready = active
        .filter { !isCoolingDown(cooldownUntil[it], now) }
        .sortedBy { observedLatencyMs[it] ?: defaultLatencyPrior(it) }
      val cooling = active
        .filter { isCoolingDown(cooldownUntil[it], now) }
        .sortedBy { cooldownUntil[it] ?: Long.MAX_VALUE }
      val combined = ready + cooling
      if (preferred != null) {
        listOf(preferred) + combined.filter { it != preferred }
      } else {
        combined
      }
    }

    var sawRateLimit = false
    for (provider in ordered) {
      onTryingProvider(provider)
      val startedAt = System.currentTimeMillis()
      try {
        val (text, modelUsed) = callProvider(provider, options)
        val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        mutex.withLock {
          cooldownUntil.remove(provider)
          lastErrors[provider] = null
          observedLatencyMs[provider] = latency
          successCounts[provider] = (successCounts[provider] ?: 0) + 1
          _statuses.value = buildStatuses()
        }
        return AiCallResult(
          text = text,
          provider = provider,
          latencyMs = latency,
          modelUsed = modelUsed,
        )
      } catch (err: Exception) {
        val msg = err.message ?: err.javaClass.simpleName
        if (RATE_LIMIT_REGEX.containsMatchIn(msg)) sawRateLimit = true
        val cooldownMs = getCooldownMs(msg)
        mutex.withLock {
          cooldownUntil[provider] = System.currentTimeMillis() + cooldownMs
          errorCounts[provider] = (errorCounts[provider] ?: 0) + 1
          lastErrors[provider] = "Service temporarily unavailable"
          _statuses.value = buildStatuses()
        }
      }
    }

    val code = if (sawRateLimit) 429 else 502
    val safeMessage = if (sawRateLimit) {
      "Answer engine is busy right now. Please try again in a moment."
    } else {
      "Unable to reach the answer engine right now. Please try again."
    }
    throw AiRouterException(safeMessage, code)
  }

  private fun defaultLatencyPrior(provider: AiProviderId): Long {
    return when (provider) {
      AiProviderId.GROQ -> 220L
      AiProviderId.GEMINI -> 240L
      AiProviderId.CLOUDFLARE -> 450L
      AiProviderId.OPENROUTER -> 800L
    }
  }

  private suspend fun callProvider(
    provider: AiProviderId,
    options: AiCallOptions,
  ): Pair<String, String> {
    return when (provider) {
      AiProviderId.GROQ -> {
        val mask = getGroqMask()
        if (mask.isEmpty) throw IllegalStateException("Unavailable")
        mask.withSecret { key ->
          callGroqWithFallback(apiKey = key, options = options)
        }
      }

      AiProviderId.GEMINI -> {
        val mask = getGeminiMask()
        if (mask.isEmpty) throw IllegalStateException("Unavailable")
        val model = if (!options.imageBase64.isNullOrBlank()) {
          provider.defaultVisionModel
        } else {
          provider.defaultTextModel
        }
        val text = mask.withSecret { key ->
          callGemini(
            apiKey = key,
            model = model,
            options = options,
          )
        }
        text to model
      }

      AiProviderId.OPENROUTER -> {
        val mask = getOpenRouterMask()
        if (mask.isEmpty) throw IllegalStateException("Unavailable")
        val model = provider.defaultTextModel
        val text = mask.withSecret { key ->
          callOpenAICompatible(
            endpoint = "https://openrouter.ai/api/v1/chat/completions",
            apiKey = key,
            model = model,
            extraHeaders = mapOf(
              "HTTP-Referer" to "https://answerhome.app",
              "X-Title" to "Answer Home",
            ),
            options = options,
            supportsJsonObject = options.imageBase64.isNullOrBlank(),
          )
        }
        text to model
      }

      AiProviderId.CLOUDFLARE -> {
        val masks = getCloudflareMasks() ?: throw IllegalStateException("Unavailable")
        val model = if (!options.imageBase64.isNullOrBlank()) {
          provider.defaultVisionModel
        } else {
          provider.defaultTextModel
        }
        val text = masks.first.withSecret { accountId ->
          masks.second.withSecret { token ->
            callCloudflare(
              accountId = accountId,
              token = token,
              model = model,
              options = options,
            )
          }
        }
        text to model
      }
    }
  }

  private suspend fun tryCallServerProxy(
    supabaseUrl: String,
    supabaseAnonKey: String,
    options: AiCallOptions,
  ): String? = withContext(Dispatchers.IO) {
    runCatching {
      val payloadMap = mutableMapOf<String, Any?>(
        "prompt" to options.prompt,
        "expectStructuredJson" to options.expectStructuredJson,
        "maxTokens" to options.maxTokens,
      )
      val sysText = buildSystemPrompt(options)
      if (!sysText.isNullOrBlank()) {
        payloadMap["systemInstruction"] = sysText
      }
      if (!options.imageBase64.isNullOrBlank()) {
        payloadMap["imageBase64"] = options.imageBase64
        payloadMap["imageMimeType"] = options.imageMimeType ?: "image/jpeg"
      }
      options.preferredProvider?.let { payloadMap["preferredProvider"] = it.wireId }

      val request = Request.Builder()
        .url("$supabaseUrl/functions/v1/ai-proxy")
        .addHeader("Content-Type", "application/json")
        .addHeader("apikey", supabaseAnonKey)
        .addHeader("Authorization", "Bearer $supabaseAnonKey")
        .post(mapAdapter.toJson(payloadMap).toRequestBody(JSON_MEDIA_TYPE))
        .build()

      aiClient.newCall(request).execute().use { resp ->
        if (resp.code == 404 || resp.code == 501) {
          proxyNotDeployed = true
          return@use null
        }
        if (!resp.isSuccessful) {
          return@use null
        }
        val data = mapAdapter.fromJson(resp.body?.string().orEmpty())
        (data?.get("text") as? String)?.trim()?.ifBlank { null }
      }
    }.getOrNull()
  }

  private suspend fun callGroqWithFallback(
    apiKey: String,
    options: AiCallOptions,
  ): Pair<String, String> {
    val isVision = !options.imageBase64.isNullOrBlank()
    val primaryModel = if (isVision) {
      discoveredGroqVisionModel ?: AiProviderId.GROQ.defaultVisionModel
    } else {
      discoveredGroqTextModel ?: AiProviderId.GROQ.defaultTextModel
    }

    return try {
      val text = callOpenAICompatible(
        endpoint = "https://api.groq.com/openai/v1/chat/completions",
        apiKey = apiKey,
        model = primaryModel,
        extraHeaders = emptyMap(),
        options = options,
        supportsJsonObject = !isVision,
      )
      text to primaryModel
    } catch (err: Exception) {
      val msg = err.message.orEmpty()
      val isModelOrParamError = msg.contains("HTTP 404") ||
        msg.contains("HTTP 400") ||
        msg.contains("model_not_found", ignoreCase = true) ||
        msg.contains("decommissioned", ignoreCase = true) ||
        msg.contains("Empty response", ignoreCase = true)
      if (!isModelOrParamError) throw err

      val discovered = discoverActiveGroqModel(
        apiKey = apiKey,
        needsVision = isVision,
        excludeModel = primaryModel,
      ) ?: throw err

      if (isVision) {
        discoveredGroqVisionModel = discovered
      } else {
        discoveredGroqTextModel = discovered
      }

      val retryText = callOpenAICompatible(
        endpoint = "https://api.groq.com/openai/v1/chat/completions",
        apiKey = apiKey,
        model = discovered,
        extraHeaders = emptyMap(),
        options = options,
        supportsJsonObject = !isVision,
      )
      retryText to discovered
    }
  }

  private suspend fun discoverActiveGroqModel(
    apiKey: String,
    needsVision: Boolean,
    excludeModel: String,
  ): String? = withContext(Dispatchers.IO) {
    runCatching {
      val request = Request.Builder()
        .url("https://api.groq.com/openai/v1/models")
        .addHeader("Authorization", "Bearer $apiKey")
        .get()
        .build()

      aiClient.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val data = mapAdapter.fromJson(resp.body?.string().orEmpty())
        val rawList = data?.get("data") as? List<*> ?: return@use null
        val ids = rawList.mapNotNull { (it as? Map<*, *>)?.get("id") as? String }
          .filter { id ->
            id != excludeModel &&
              !id.contains("whisper", ignoreCase = true) &&
              !id.contains("tts", ignoreCase = true) &&
              !id.contains("orpheus", ignoreCase = true) &&
              !id.contains("guard", ignoreCase = true) &&
              !id.contains("safeguard", ignoreCase = true)
          }
        if (ids.isEmpty()) return@use null

        val priority = if (needsVision) {
          listOf("qwen/qwen3.8-27b", "qwen", "vision", "muse")
        } else {
          listOf(
            "openai/gpt-oss-120b",
            "openai/gpt-oss-20b",
            "qwen/qwen3.8-27b",
            "llama-3.1-8b-instant",
            "llama",
            "qwen",
            "gpt-oss",
          )
        }
        for (needle in priority) {
          val match = ids.firstOrNull { it.equals(needle, ignoreCase = true) }
            ?: ids.firstOrNull { it.contains(needle, ignoreCase = true) }
          if (match != null) return@use match
        }
        ids.firstOrNull()
      }
    }.getOrNull()
  }

  private suspend fun callOpenAICompatible(
    endpoint: String,
    apiKey: String,
    model: String,
    extraHeaders: Map<String, String>,
    options: AiCallOptions,
    supportsJsonObject: Boolean,
  ): String = withContext(Dispatchers.IO) {
    val sysText = buildSystemPrompt(options)
    val messages = mutableListOf<Map<String, Any?>>()
    if (!sysText.isNullOrBlank()) {
      messages.add(mapOf("role" to "system", "content" to sysText))
    }
    messages.add(mapOf("role" to "user", "content" to buildUserContent(options)))

    val isGroqReasoningModel = endpoint.contains("api.groq.com") &&
      (model.contains("gpt-oss", ignoreCase = true) || model.contains("qwen", ignoreCase = true))

    val effectiveMaxTokens = if (isGroqReasoningModel) {
      maxOf(options.maxTokens, 768)
    } else {
      options.maxTokens
    }

    val bodyMap = mutableMapOf<String, Any?>(
      "model" to model,
      "messages" to messages,
      "temperature" to 0.15,
      "max_tokens" to effectiveMaxTokens,
    )
    if (isGroqReasoningModel) {
      bodyMap["reasoning_effort"] = "low"
    }
    if (options.expectStructuredJson && supportsJsonObject && !options.expectJsonArray) {
      bodyMap["response_format"] = mapOf("type" to "json_object")
    }

    val requestBuilder = Request.Builder()
      .url(endpoint)
      .addHeader("Content-Type", "application/json")
      .addHeader("Authorization", "Bearer $apiKey")

    extraHeaders.forEach { (k, v) -> requestBuilder.addHeader(k, v) }

    val request = requestBuilder
      .post(mapAdapter.toJson(bodyMap).toRequestBody(JSON_MEDIA_TYPE))
      .build()

    aiClient.newCall(request).execute().use { resp ->
      val rawBody = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}: ${rawBody.take(160)}")
      }
      val data = mapAdapter.fromJson(rawBody)
      val choices = data?.get("choices") as? List<*>
      val firstChoice = choices?.firstOrNull() as? Map<*, *>
      val message = firstChoice?.get("message") as? Map<*, *>
      val contentRaw = message?.get("content")
      val text = when (contentRaw) {
        is String -> contentRaw.trim()
        is List<*> -> contentRaw
          .mapNotNull { (it as? Map<*, *>)?.get("text") as? String }
          .joinToString("\n")
          .trim()
        else -> ""
      }
      if (text.isEmpty()) {
        throw IOException("Empty response")
      }
      text
    }
  }

  private suspend fun callCloudflare(
    accountId: String,
    token: String,
    model: String,
    options: AiCallOptions,
  ): String = withContext(Dispatchers.IO) {
    val sysText = buildSystemPrompt(options)
    val messages = mutableListOf<Map<String, Any?>>()
    if (!sysText.isNullOrBlank()) {
      messages.add(mapOf("role" to "system", "content" to sysText))
    }
    messages.add(mapOf("role" to "user", "content" to buildUserContent(options)))

    val bodyMap = mapOf(
      "messages" to messages,
      "max_tokens" to options.maxTokens,
    )
    val endpoint = "https://api.cloudflare.com/client/v4/accounts/$accountId/ai/run/$model"

    val request = Request.Builder()
      .url(endpoint)
      .addHeader("Content-Type", "application/json")
      .addHeader("Authorization", "Bearer $token")
      .post(mapAdapter.toJson(bodyMap).toRequestBody(JSON_MEDIA_TYPE))
      .build()

    aiClient.newCall(request).execute().use { resp ->
      val rawBody = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}: ${rawBody.take(120)}")
      }
      val data = mapAdapter.fromJson(rawBody)
      if (data?.get("success") == false) {
        throw IOException("Upstream error")
      }
      val result = data?.get("result") as? Map<*, *>
      val directResponse = (result?.get("response") as? String)?.trim().orEmpty()
      val choices = result?.get("choices") as? List<*>
      val firstChoice = choices?.firstOrNull() as? Map<*, *>
      val message = firstChoice?.get("message") as? Map<*, *>
      val choiceContent = (message?.get("content") as? String)?.trim().orEmpty()
      val text = directResponse.ifEmpty { choiceContent }
      if (text.isEmpty()) {
        throw IOException("Empty response")
      }
      text
    }
  }

  private suspend fun callGemini(
    apiKey: String,
    model: String,
    options: AiCallOptions,
  ): String = withContext(Dispatchers.IO) {
    val parts = mutableListOf<Map<String, Any?>>(
      mapOf("text" to options.prompt),
    )
    val imgBase64 = options.imageBase64
    if (!imgBase64.isNullOrBlank()) {
      val mime = options.imageMimeType?.ifBlank { "image/jpeg" } ?: "image/jpeg"
      parts.add(
        mapOf(
          "inlineData" to mapOf(
            "mimeType" to mime,
            "data" to imgBase64,
          ),
        ),
      )
    }

    val generationConfig = mutableMapOf<String, Any?>(
      "temperature" to 0.15,
      "maxOutputTokens" to options.maxTokens,
    )
    if (options.expectStructuredJson && !options.expectJsonArray) {
      generationConfig["responseMimeType"] = "application/json"
    }

    val bodyMap = mutableMapOf<String, Any?>(
      "contents" to listOf(
        mapOf(
          "role" to "user",
          "parts" to parts,
        ),
      ),
      "generationConfig" to generationConfig,
    )
    val sysText = buildSystemPrompt(options)
    if (!sysText.isNullOrBlank()) {
      bodyMap["systemInstruction"] = mapOf(
        "parts" to listOf(mapOf("text" to sysText)),
      )
    }

    val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
    val request = Request.Builder()
      .url(endpoint)
      .addHeader("Content-Type", "application/json")
      .addHeader("x-goog-api-key", apiKey)
      .post(mapAdapter.toJson(bodyMap).toRequestBody(JSON_MEDIA_TYPE))
      .build()

    aiClient.newCall(request).execute().use { resp ->
      val rawBody = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}: ${rawBody.take(120)}")
      }
      val data = mapAdapter.fromJson(rawBody)
      val candidates = data?.get("candidates") as? List<*>
      val firstCandidate = candidates?.firstOrNull() as? Map<*, *>
      val content = firstCandidate?.get("content") as? Map<*, *>
      val respParts = content?.get("parts") as? List<*>
      val text = respParts
        ?.mapNotNull { (it as? Map<*, *>)?.get("text") as? String }
        ?.joinToString("\n")
        ?.trim()
        .orEmpty()
      if (text.isEmpty()) {
        throw IOException("Empty response")
      }
      text
    }
  }

  private fun buildSystemPrompt(options: AiCallOptions): String? {
    return if (options.expectStructuredJson) {
      val base = options.systemInstruction.orEmpty()
      val jsonRule =
        "Return ONLY valid JSON (${if (options.expectJsonArray) "a JSON array" else "a JSON object"}) with no markdown fences."
      listOf(base, jsonRule).filter { it.isNotBlank() }.joinToString("\n")
    } else {
      options.systemInstruction
    }
  }

  private fun buildUserContent(options: AiCallOptions): Any {
    val imgBase64 = options.imageBase64
    if (imgBase64.isNullOrBlank()) {
      return options.prompt
    }
    val mime = options.imageMimeType?.ifBlank { "image/jpeg" } ?: "image/jpeg"
    return listOf(
      mapOf("type" to "text", "text" to options.prompt),
      mapOf("type" to "image_url", "image_url" to mapOf("url" to "data:$mime;base64,$imgBase64")),
    )
  }

  private fun buildStatuses(): List<ProviderStatus> {
    val now = System.currentTimeMillis()
    val proxyReady = hasServerProxyConfigured()
    return AiProviderId.entries.map { id ->
      val configured = proxyReady || when (id) {
        AiProviderId.GROQ -> !getGroqMask().isEmpty
        AiProviderId.GEMINI -> !getGeminiMask().isEmpty
        AiProviderId.OPENROUTER -> !getOpenRouterMask().isEmpty
        AiProviderId.CLOUDFLARE -> getCloudflareMasks() != null
      }
      val until = cooldownUntil[id]
      val cooling = isCoolingDown(until, now)
      val remainingSec = if (cooling && until != null) {
        ceil((until - now) / 1000.0).toInt().coerceAtLeast(1)
      } else {
        0
      }
      ProviderStatus(
        id = id,
        configured = configured,
        coolingDown = cooling,
        cooldownRemainingSeconds = remainingSec,
        successCount = successCounts[id] ?: 0,
        errorCount = errorCounts[id] ?: 0,
        lastError = lastErrors[id],
      )
    }
  }

  private fun getGroqMask(): EphemeralSecretMask = EphemeralSecretMask(cleanSecret(configProvider.groqApiKey))

  private fun getGeminiMask(): EphemeralSecretMask = EphemeralSecretMask(cleanSecret(configProvider.geminiApiKey))

  private fun getOpenRouterMask(): EphemeralSecretMask = EphemeralSecretMask(cleanSecret(configProvider.openRouterApiKey))

  private fun getCloudflareMasks(): Pair<EphemeralSecretMask, EphemeralSecretMask>? {
    val token = cleanSecret(configProvider.cloudflareApiToken)
    val accountId = cleanSecret(configProvider.cloudflareAccountId)
    return if (token.isNotEmpty() && accountId.isNotEmpty()) {
      EphemeralSecretMask(accountId) to EphemeralSecretMask(token)
    } else {
      null
    }
  }

  private fun getSupabaseProxyConfig(): Pair<String, String>? {
    val resolved = SupabaseAuthRepository.resolveSupabaseConfig(
      urlRaw = configProvider.supabaseUrl,
      anonKeyRaw = configProvider.supabaseAnonKey,
    )
    val url = resolved.url
    val key = resolved.anonKey
    return if (resolved.isReady && !url.isNullOrBlank() && !key.isNullOrBlank()) {
      url to key
    } else {
      null
    }
  }

  companion object {
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val BILLING_REGEX = Regex("billing|payment|402|credit|insufficient|API_KEY_INVALID|PERMISSION_DENIED", RegexOption.IGNORE_CASE)
    private val RATE_LIMIT_REGEX = Regex("429|RESOURCE_EXHAUSTED|quota|rate.?limit|too many requests|limit exceeded", RegexOption.IGNORE_CASE)

    fun stripQuotes(value: String?): String {
      return (value ?: "").trim { it.isWhitespace() || it == '"' || it == '\'' || it == '\\' }
    }

    fun cleanSecret(value: String?): String {
      val stripped = stripQuotes(value)
      if (stripped.isEmpty()) return ""
      if (stripped.startsWith("YOUR_", ignoreCase = true)) return ""
      return stripped
    }

    fun getCooldownMs(errorMessage: String): Long {
      return when {
        BILLING_REGEX.containsMatchIn(errorMessage) -> 5 * 60 * 1000L
        RATE_LIMIT_REGEX.containsMatchIn(errorMessage) -> 60 * 1000L
        else -> 15 * 1000L
      }
    }

    private fun isCoolingDown(until: Long?, now: Long): Boolean {
      return until != null && until > now
    }
  }
}
