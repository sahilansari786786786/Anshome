package com.example

import com.example.ai.AiCallOptions
import com.example.ai.AiProviderId
import com.example.ai.JsonSafeParser
import com.example.ai.RotatingAiRouter
import com.example.auth.SupabaseAuthRepository
import com.example.data.AnswerRepository
import com.example.data.FriendEntity
import com.example.data.FriendRepository
import com.example.feedback.DeviceBrandProfile
import com.example.feedback.DeviceFeedbackManager
import com.example.feedback.FeedbackSettings
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerHomeLogicTest {

  @Test
  fun `jsonSafeParser strips markdown fences and parses structured answer`() {
    val raw = """
      ```json
      {
        "topic": "Systems",
        "summary": "Round-robin rotation balances traffic.",
        "directAnswer": "By rotating providers per call and tracking cooldowns, rate limits are avoided.",
        "takeaways": ["Round-robin cursor", "Per-provider cooldown"],
        "followUps": ["How long are rate-limit cooldowns?"]
      }
      ```
    """.trimIndent()

    val parsed = JsonSafeParser.parseStructuredAnswer(raw)
    assertNotNull(parsed)
    assertEquals("Systems", parsed?.topic)
    assertEquals(2, parsed?.takeaways?.size)
    assertEquals(1, parsed?.followUps?.size)
  }

  @Test
  fun `cooldown classification matches answer home bundle rules`() {
    assertEquals(300_000L, RotatingAiRouter.getCooldownMs("HTTP 402: Payment required"))
    assertEquals(300_000L, RotatingAiRouter.getCooldownMs("API_KEY_INVALID"))
    assertEquals(60_000L, RotatingAiRouter.getCooldownMs("HTTP 429: Too Many Requests"))
    assertEquals(15_000L, RotatingAiRouter.getCooldownMs("HTTP 500: Internal error"))
  }

  @Test
  fun `placeholder secrets are ignored`() {
    assertEquals("", RotatingAiRouter.cleanSecret("YOUR_GROQ_API_KEY"))
    assertEquals("gsk_real_123", RotatingAiRouter.cleanSecret("\"gsk_real_123\""))
  }

  @Test
  fun `supabase url normalization handles missing scheme, keys, and placeholders`() {
    assertNull(SupabaseAuthRepository.normalizeSupabaseUrl("https://YOUR_PROJECT_REF.supabase.co"))
    assertNull(SupabaseAuthRepository.normalizeSupabaseUrl("sb_publishable_omz9wqgiqy-lyOzllld9pq_twjig2nn\""))
    assertNull(SupabaseAuthRepository.normalizeSupabaseUrl("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
    assertEquals(
      "https://abcxyz.supabase.co",
      SupabaseAuthRepository.normalizeSupabaseUrl("  \"abcxyz.supabase.co/auth/v1\" "),
    )
  }

  @Test
  fun `supabase config auto-recovers swapped url and publishable key`() {
    val cfg = SupabaseAuthRepository.resolveSupabaseConfig(
      urlRaw = "sb_publishable_omz9wqgiqy-lyOzllld9pq_twjig2nn\"",
      anonKeyRaw = "\"https://myproj.supabase.co\"",
    )
    assertTrue(cfg.isReady)
    assertEquals("https://myproj.supabase.co", cfg.url)
    assertEquals("sb_publishable_omz9wqgiqy-lyOzllld9pq_twjig2nn", cfg.anonKey)

    val invalid = SupabaseAuthRepository.resolveSupabaseConfig(
      urlRaw = "sb_publishable_omz9wqgiqy-lyOzllld9pq_twjig2nn\"",
      anonKeyRaw = "sb_publishable_omz9wqgiqy-lyOzllld9pq_twjig2nn",
    )
    assertTrue(!invalid.isReady)
    assertNotNull(invalid.configError)
  }

  @Test
  fun `rotating router fails over on 429 and rotates cursor`() = runTest {
    val calledHosts = mutableListOf<String>()
    val client = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val req = chain.request()
        val host = req.url.host
        calledHosts.add(host)
        if (host == "api.groq.com") {
          Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(429)
            .message("Too Many Requests")
            .body("""{"error":"rate limit"}""".toResponseBody("application/json".toMediaType()))
            .build()
        } else {
          Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(
              """{"choices":[{"message":{"content":"Answer from fallback"}}]}"""
                .toResponseBody("application/json".toMediaType()),
            )
            .build()
        }
      }
      .build()

    val router = RotatingAiRouter(
      httpClient = client,
      configProvider = object : RotatingAiRouter.ProviderConfigSource {
        override val groqApiKey = "gsk_test"
        override val openRouterApiKey = "sk-or-test"
        override val cloudflareApiToken = ""
        override val cloudflareAccountId = ""
      },
    )

    val result = router.runRotatingAi(AiCallOptions(prompt = "Hello"))
    assertEquals(AiProviderId.OPENROUTER, result.provider)
    assertEquals("Answer from fallback", result.text)
    assertEquals(listOf("api.groq.com", "openrouter.ai"), calledHosts)
    assertTrue(router.statuses.value.first { it.id == AiProviderId.GROQ }.coolingDown)
  }

  @Test
  fun `ai router errors stay sanitized without leaking provider or secret names`() = runTest {
    val unconfigured = RotatingAiRouter(
      httpClient = OkHttpClient(),
      configProvider = object : RotatingAiRouter.ProviderConfigSource {
        override val groqApiKey = ""
        override val openRouterApiKey = ""
        override val cloudflareApiToken = ""
        override val cloudflareAccountId = ""
      },
    )
    var thrownMessage = ""
    try {
      unconfigured.runRotatingAi(AiCallOptions(prompt = "Test"))
    } catch (e: Exception) {
      thrownMessage = e.message.orEmpty()
    }
    assertTrue(!thrownMessage.contains("GROQ", ignoreCase = true))
    assertTrue(!thrownMessage.contains("OPENROUTER", ignoreCase = true))
    assertTrue(!thrownMessage.contains("CLOUDFLARE", ignoreCase = true))
    assertTrue(!thrownMessage.contains("GEMINI", ignoreCase = true))
  }

  @Test
  fun `gemini preferred option routes to gemini endpoint first and parses response`() = runTest {
    val calledHosts = mutableListOf<String>()
    val client = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val req = chain.request()
        calledHosts.add(req.url.host)
        Response.Builder()
          .request(req)
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body(
            """{"candidates":[{"content":{"parts":[{"text":"Step 1: 2x = 6\nStep 2: x = 3\nFinal Answer: 3"}]}}]}"""
              .toResponseBody("application/json".toMediaType()),
          )
          .build()
      }
      .build()

    val router = RotatingAiRouter(
      httpClient = client,
      configProvider = object : RotatingAiRouter.ProviderConfigSource {
        override val groqApiKey = "gsk_test"
        override val openRouterApiKey = ""
        override val cloudflareApiToken = ""
        override val cloudflareAccountId = ""
        override val geminiApiKey = "AIzaTestKey"
      },
    )

    val result = router.runRotatingAi(
      AiCallOptions(
        prompt = "Solve 2x = 6",
        preferredProvider = AiProviderId.GEMINI,
      ),
    )
    assertEquals(AiProviderId.GEMINI, result.provider)
    assertEquals(listOf("generativelanguage.googleapis.com"), calledHosts)
    assertTrue(result.text.contains("Step 1"))
  }

  @Test
  fun `fallback answer cleaner extracts readable answer from truncated json`() {
    val truncated = """{"topic":"Math","summary":"x = 3","directAnswer":"Step 1: 2x = 6\nStep 2: x = 3","takeaways":["Divide by 2"""
    assertEquals("Step 1: 2x = 6\nStep 2: x = 3", JsonSafeParser.cleanFallbackAnswerText(truncated))
  }

  @Test
  fun `math question detector triggers stepwise equations rule`() {
    assertTrue(AnswerRepository.isMathQuestion("Solve 3x + 5 = 20"))
    assertTrue(AnswerRepository.isMathQuestion("Find derivative of x^2"))
    assertTrue(!AnswerRepository.isMathQuestion("Who wrote Hamlet?"))
  }

  @Test
  fun `groq auto-discovers active model on 404 model_not_found and succeeds`() = runTest {
    val calledPaths = mutableListOf<String>()
    val client = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val req = chain.request()
        val path = req.url.encodedPath
        calledPaths.add(path)
        when {
          path.endsWith("/models") -> Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("""{"data":[{"id":"whisper-large-v3"},{"id":"openai/gpt-oss-20b"}]}""".toResponseBody("application/json".toMediaType()))
            .build()
          calledPaths.count { it.endsWith("/chat/completions") } == 1 -> Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(404)
            .message("Not Found")
            .body("""{"error":{"code":"model_not_found"}}""".toResponseBody("application/json".toMediaType()))
            .build()
          else -> Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("""{"choices":[{"message":{"content":"Step 1: x = 4"}}]}""".toResponseBody("application/json".toMediaType()))
            .build()
        }
      }
      .build()

    val router = RotatingAiRouter(
      httpClient = client,
      configProvider = object : RotatingAiRouter.ProviderConfigSource {
        override val groqApiKey = "gsk_test"
        override val openRouterApiKey = ""
        override val cloudflareApiToken = ""
        override val cloudflareAccountId = ""
      },
    )

    val result = router.runRotatingAi(AiCallOptions(prompt = "Solve x"))
    assertEquals(AiProviderId.GROQ, result.provider)
    assertEquals("openai/gpt-oss-20b", result.modelUsed)
    assertEquals("Step 1: x = 4", result.text)
  }

  @Test
  fun `non-friend search shows prefix matches first and excludes existing friends`() {
    val people = listOf(
      FriendEntity(id = 1, name = "Rohan", handleOrEmail = "", isFriend = false),
      FriendEntity(id = 2, name = "Aarav", handleOrEmail = "", isFriend = false),
      FriendEntity(id = 3, name = "Maya", handleOrEmail = "", isFriend = false),
      FriendEntity(id = 4, name = "Ananya", handleOrEmail = "", isFriend = false),
    )
    val results = FriendRepository.filterAndSortPeople(
      people = people,
      query = "a",
      excludeNamesLower = setOf("ananya"),
    )
    assertEquals(listOf("Aarav", "Maya", "Rohan"), results.map { it.name })
  }

  @Test
  fun `server proxy works with zero client ai keys in apk`() = runTest {
    val calledUrls = mutableListOf<String>()
    val client = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val req = chain.request()
        calledUrls.add(req.url.toString())
        Response.Builder()
          .request(req)
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body("""{"text":"Proxy answer","provider":"proxy","model":"protected"}""".toResponseBody("application/json".toMediaType()))
          .build()
      }
      .build()

    val router = RotatingAiRouter(
      httpClient = client,
      configProvider = object : RotatingAiRouter.ProviderConfigSource {
        override val groqApiKey = ""
        override val openRouterApiKey = ""
        override val cloudflareApiToken = ""
        override val cloudflareAccountId = ""
        override val geminiApiKey = ""
        override val supabaseUrl = "https://myproj.supabase.co"
        override val supabaseAnonKey = "sb_publishable_demo"
      },
    )

    val result = router.runRotatingAi(AiCallOptions(prompt = "2+2"))
    assertEquals("Proxy answer", result.text)
    assertEquals("protected", result.modelUsed)
    assertEquals(listOf("https://myproj.supabase.co/functions/v1/ai-proxy"), calledUrls)
  }

  @Test
  fun `undeployed proxy 404 falls back cleanly without breaking requests`() = runTest {
    val calledHosts = mutableListOf<String>()
    val client = OkHttpClient.Builder()
      .addInterceptor { chain ->
        val req = chain.request()
        calledHosts.add(req.url.host)
        if (req.url.encodedPath.endsWith("/ai-proxy")) {
          Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(404)
            .message("Not Found")
            .body("""{"error":"Function not found"}""".toResponseBody("application/json".toMediaType()))
            .build()
        } else {
          Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("""{"choices":[{"message":{"content":"Direct fallback ok"}}]}""".toResponseBody("application/json".toMediaType()))
            .build()
        }
      }
      .build()

    val router = RotatingAiRouter(
      httpClient = client,
      configProvider = object : RotatingAiRouter.ProviderConfigSource {
        override val groqApiKey = "gsk_test"
        override val openRouterApiKey = ""
        override val cloudflareApiToken = ""
        override val cloudflareAccountId = ""
        override val supabaseUrl = "https://myproj.supabase.co"
        override val supabaseAnonKey = "sb_publishable_demo"
      },
    )

    val first = router.runRotatingAi(AiCallOptions(prompt = "First"))
    val second = router.runRotatingAi(AiCallOptions(prompt = "Second"))
    assertEquals("Direct fallback ok", first.text)
    assertEquals("Direct fallback ok", second.text)
    // Second call skips proxy after 404
    assertEquals(listOf("myproj.supabase.co", "api.groq.com", "api.groq.com"), calledHosts)
  }

  @Test
  fun `device feedback manager detects all supported brands accurately`() {
    assertEquals(DeviceBrandProfile.APPLE, DeviceFeedbackManager.detectBrandProfile("Apple", "iPhone"))
    assertEquals(DeviceBrandProfile.SAMSUNG, DeviceFeedbackManager.detectBrandProfile("samsung", "samsung", "SM-S928B"))
    assertEquals(DeviceBrandProfile.OPPO, DeviceFeedbackManager.detectBrandProfile("OPPO", "OPPO", "CPH2581"))
    assertEquals(DeviceBrandProfile.REDMI, DeviceFeedbackManager.detectBrandProfile("Xiaomi", "Redmi", "Redmi Note 13"))
    assertEquals(DeviceBrandProfile.REALME, DeviceFeedbackManager.detectBrandProfile("realme", "realme", "RMX3890"))
    assertEquals(DeviceBrandProfile.VIVO, DeviceFeedbackManager.detectBrandProfile("vivo", "vivo", "V2307"))
    assertEquals(DeviceBrandProfile.POCO, DeviceFeedbackManager.detectBrandProfile("Xiaomi", "POCO", "POCO X6 Pro"))
    assertEquals(DeviceBrandProfile.INFINIX, DeviceFeedbackManager.detectBrandProfile("INFINIX", "Infinix", "Infinix GT 20"))
  }

  @Test
  fun `manual brand profile overrides auto detection in feedback settings`() {
    val custom = FeedbackSettings(brandProfile = DeviceBrandProfile.POCO)
    assertEquals(
      DeviceBrandProfile.POCO,
      custom.effectiveBrand(manufacturer = "samsung", brand = "samsung", model = "Galaxy"),
    )
    val auto = FeedbackSettings(brandProfile = DeviceBrandProfile.AUTO)
    assertEquals(
      DeviceBrandProfile.INFINIX,
      auto.effectiveBrand(manufacturer = "Infinix", brand = "Infinix", model = "Zero 30"),
    )
  }
}
