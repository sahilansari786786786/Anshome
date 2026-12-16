package com.example.auth

import android.net.Uri
import com.example.BuildConfig
import com.example.ai.JsonSafeParser
import com.example.data.SessionPreferences
import com.squareup.moshi.Types
import java.net.URI
import java.net.URLDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class SupabaseAuthRepository(
  private val httpClient: OkHttpClient,
  private val sessionPreferences: SessionPreferences,
  private val supabaseUrlRaw: String = BuildConfig.VITE_SUPABASE_URL,
  private val supabaseAnonKeyRaw: String = BuildConfig.VITE_SUPABASE_ANON_KEY,
) {

  val sessionFlow: Flow<UserSession> = sessionPreferences.sessionFlow

  private val mapAdapter = JsonSafeParser.moshi.adapter<Map<String, Any?>>(
    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
  )

  data class SupabaseConfig(
    val url: String?,
    val anonKey: String?,
    val configError: String? = null,
  ) {
    val isReady: Boolean
      get() = !url.isNullOrBlank() && !anonKey.isNullOrBlank() && configError == null
  }

  fun getSupabaseConfig(): SupabaseConfig {
    return resolveSupabaseConfig(supabaseUrlRaw, supabaseAnonKeyRaw)
  }

  suspend fun checkGoogleReady(): GoogleReadyState = withContext(Dispatchers.IO) {
    val cfg = getSupabaseConfig()
    if (!cfg.isReady || cfg.url == null || cfg.anonKey == null) {
      return@withContext GoogleReadyState(
        isConfigured = false,
        googleEnabled = false,
        reason = cfg.configError ?: "Cloud sign-in is not configured yet. You can continue as Guest.",
      )
    }

    return@withContext try {
      val request = Request.Builder()
        .url("${cfg.url}/auth/v1/settings")
        .addHeader("apikey", cfg.anonKey)
        .get()
        .build()

      httpClient.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) {
          GoogleReadyState(
            isConfigured = true,
            googleEnabled = true,
            checkSkipped = true,
          )
        } else {
          val json = runCatching { mapAdapter.fromJson(resp.body?.string().orEmpty()) }.getOrNull()
          val external = json?.get("external") as? Map<*, *>
          val google = (external?.get("google") as? Boolean) ?: true
          GoogleReadyState(
            isConfigured = true,
            googleEnabled = google,
            reason = if (!google) "Google provider is disabled in Supabase Auth settings." else null,
          )
        }
      }
    } catch (_: Exception) {
      GoogleReadyState(
        isConfigured = true,
        googleEnabled = true,
        checkSkipped = true,
      )
    }
  }

  fun buildGoogleOAuthUri(): Uri? {
    val cfg = getSupabaseConfig()
    val url = cfg.url ?: return null
    if (!cfg.isReady || cfg.anonKey.isNullOrBlank()) return null
    return Uri.parse("$url/auth/v1/authorize")
      .buildUpon()
      .appendQueryParameter("provider", "google")
      .appendQueryParameter("redirect_to", OAUTH_REDIRECT_URI)
      .build()
  }

  suspend fun handleOAuthRedirect(
    uri: Uri,
    ageVerified18Plus: Boolean,
  ): AuthActionResult {
    if (!ageVerified18Plus) {
      return AuthActionResult.Error("18+ confirmation required before completing sign-in.")
    }
    val params = extractCallbackParams(uri)
    val errorDesc = params["error_description"] ?: params["error"]
    if (!errorDesc.isNullOrBlank()) {
      return AuthActionResult.Error(errorDesc)
    }
    val accessToken = params["access_token"]
    if (accessToken.isNullOrBlank()) {
      return AuthActionResult.Error("No access token returned in Supabase redirect.")
    }
    return verifyAndSaveSession(accessToken = accessToken, ageVerified18Plus = true)
  }

  suspend fun signInWithEmail(
    email: String,
    password: String,
    ageVerified18Plus: Boolean,
  ): AuthActionResult = withContext(Dispatchers.IO) {
    if (!ageVerified18Plus) {
      return@withContext AuthActionResult.Error("Please confirm you are 18 or older to sign in.")
    }
    val cfg = getSupabaseConfig()
    if (!cfg.isReady || cfg.url == null || cfg.anonKey == null) {
      return@withContext AuthActionResult.Error(
        cfg.configError ?: "Cloud sign-in is unavailable right now. Continue as Guest.",
      )
    }
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty() || password.isEmpty()) {
      return@withContext AuthActionResult.Error("Enter both your email and password.")
    }

    val payload = mapAdapter.toJson(mapOf("email" to trimmedEmail, "password" to password))
    val request = Request.Builder()
      .url("${cfg.url}/auth/v1/token?grant_type=password")
      .addHeader("apikey", cfg.anonKey)
      .addHeader("Content-Type", "application/json")
      .post(payload.toRequestBody(JSON_MEDIA_TYPE))
      .build()

    try {
      httpClient.newCall(request).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        val json = runCatching { mapAdapter.fromJson(raw) }.getOrNull()
        if (!resp.isSuccessful) {
          val msg = (json?.get("error_description") as? String)?.ifBlank { null }
            ?: (json?.get("msg") as? String)?.ifBlank { null }
            ?: (json?.get("error") as? String)?.ifBlank { null }
            ?: "Sign-in failed (HTTP ${resp.code})."
          return@withContext AuthActionResult.Error(msg)
        }
        val accessToken = (json?.get("access_token") as? String).orEmpty()
        if (accessToken.isBlank()) {
          return@withContext AuthActionResult.Error("Supabase did not return a session token.")
        }
        verifyAndSaveSession(accessToken = accessToken, ageVerified18Plus = true)
      }
    } catch (e: Exception) {
      AuthActionResult.Error(e.message ?: "Network error contacting Supabase.")
    }
  }

  suspend fun signUpWithEmail(
    email: String,
    password: String,
    fullName: String,
    ageVerified18Plus: Boolean,
  ): AuthActionResult = withContext(Dispatchers.IO) {
    if (!ageVerified18Plus) {
      return@withContext AuthActionResult.Error("Please confirm you are 18 or older to create an account.")
    }
    val cfg = getSupabaseConfig()
    if (!cfg.isReady || cfg.url == null || cfg.anonKey == null) {
      return@withContext AuthActionResult.Error(
        cfg.configError ?: "Cloud sign-in is unavailable right now. Continue as Guest.",
      )
    }
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty() || password.length < 6) {
      return@withContext AuthActionResult.Error("Enter a valid email and a password of at least 6 characters.")
    }

    val userMeta = if (fullName.isNotBlank()) mapOf("full_name" to fullName.trim()) else emptyMap()
    val payload = mapAdapter.toJson(
      mapOf(
        "email" to trimmedEmail,
        "password" to password,
        "data" to userMeta,
      ),
    )

    val request = Request.Builder()
      .url("${cfg.url}/auth/v1/signup")
      .addHeader("apikey", cfg.anonKey)
      .addHeader("Content-Type", "application/json")
      .post(payload.toRequestBody(JSON_MEDIA_TYPE))
      .build()

    try {
      httpClient.newCall(request).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        val json = runCatching { mapAdapter.fromJson(raw) }.getOrNull()
        if (!resp.isSuccessful) {
          val msg = (json?.get("msg") as? String)?.ifBlank { null }
            ?: (json?.get("error_description") as? String)?.ifBlank { null }
            ?: "Account creation failed (HTTP ${resp.code})."
          return@withContext AuthActionResult.Error(msg)
        }
        val accessToken = (json?.get("access_token") as? String).orEmpty()
        if (accessToken.isNotBlank()) {
          verifyAndSaveSession(accessToken = accessToken, ageVerified18Plus = true)
        } else {
          AuthActionResult.ConfirmationRequired(
            "Check $trimmedEmail for a confirmation link, then sign in.",
          )
        }
      }
    } catch (e: Exception) {
      AuthActionResult.Error(e.message ?: "Network error contacting Supabase.")
    }
  }

  suspend fun verifyAndSaveSession(
    accessToken: String,
    ageVerified18Plus: Boolean,
  ): AuthActionResult = withContext(Dispatchers.IO) {
    if (!ageVerified18Plus) {
      return@withContext AuthActionResult.Error("18+ confirmation required.")
    }
    val cfg = getSupabaseConfig()
    if (!cfg.isReady || cfg.url == null || cfg.anonKey == null) {
      return@withContext AuthActionResult.Error(cfg.configError ?: "Cloud sign-in is unavailable.")
    }

    val request = Request.Builder()
      .url("${cfg.url}/auth/v1/user")
      .addHeader("Authorization", "Bearer $accessToken")
      .addHeader("apikey", cfg.anonKey)
      .get()
      .build()

    try {
      httpClient.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) {
          return@withContext AuthActionResult.Error("Invalid or expired Supabase session.")
        }
        val supaUser = runCatching { mapAdapter.fromJson(resp.body?.string().orEmpty()) }.getOrNull()
        val email = (supaUser?.get("email") as? String)?.trim().orEmpty()
        if (email.isEmpty()) {
          return@withContext AuthActionResult.Error("No email on Supabase user.")
        }
        val meta = supaUser?.get("user_metadata") as? Map<*, *>
        val fullName = (meta?.get("full_name") as? String)?.trim().orEmpty()
          .ifEmpty { (meta?.get("name") as? String)?.trim().orEmpty() }
          .ifEmpty { email.substringBefore("@") }
        val avatarUrl = (meta?.get("avatar_url") as? String)?.trim()?.ifBlank { null }

        val session = UserSession(
          email = email,
          displayName = fullName,
          avatarUrl = avatarUrl,
          accessToken = accessToken,
          ageVerified18Plus = true,
          isGuest = false,
        )
        sessionPreferences.saveSession(session)
        AuthActionResult.Success(session)
      }
    } catch (e: Exception) {
      AuthActionResult.Error(e.message ?: "Unable to verify Supabase session.")
    }
  }

  suspend fun continueAsGuest(ageVerified18Plus: Boolean): AuthActionResult {
    if (!ageVerified18Plus) {
      return AuthActionResult.Error("Please confirm you are 18 or older to continue.")
    }
    val session = UserSession(
      email = "guest@answerhome.local",
      displayName = "Guest Explorer",
      avatarUrl = null,
      accessToken = "",
      ageVerified18Plus = true,
      isGuest = true,
    )
    sessionPreferences.saveSession(session)
    return AuthActionResult.Success(session)
  }

  suspend fun signOut(currentToken: String?) {
    val cfg = getSupabaseConfig()
    if (!currentToken.isNullOrBlank() && cfg.isReady && cfg.url != null && cfg.anonKey != null) {
      withContext(Dispatchers.IO) {
        runCatching {
          val request = Request.Builder()
            .url("${cfg.url}/auth/v1/logout")
            .addHeader("Authorization", "Bearer $currentToken")
            .addHeader("apikey", cfg.anonKey)
            .post("".toRequestBody(null))
            .build()
          httpClient.newCall(request).execute().close()
        }
      }
    }
    sessionPreferences.clearSession()
  }

  companion object {
    const val OAUTH_REDIRECT_URI = "answerhome://auth/callback"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    fun stripQuotes(raw: String?): String {
      return (raw ?: "")
        .trim { it.isWhitespace() || it == '"' || it == '\'' || it == '\\' }
    }

    fun looksLikeSupabaseKey(raw: String?): Boolean {
      val cleaned = stripQuotes(raw)
      return cleaned.startsWith("sb_publishable_", ignoreCase = true) ||
        cleaned.startsWith("sb_secret_", ignoreCase = true) ||
        cleaned.startsWith("eyJ")
    }

    fun resolveSupabaseConfig(urlRaw: String?, anonKeyRaw: String?): SupabaseConfig {
      val cleanedUrlInput = stripQuotes(urlRaw)
      val cleanedKeyInput = stripQuotes(anonKeyRaw)

      // Auto-recover if VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY were swapped
      val swapped = looksLikeSupabaseKey(cleanedUrlInput) && normalizeSupabaseUrl(cleanedKeyInput) != null
      val effectiveUrlRaw = if (swapped) cleanedKeyInput else cleanedUrlInput
      val effectiveKeyRaw = if (swapped) cleanedUrlInput else cleanedKeyInput

      if (looksLikeSupabaseKey(effectiveUrlRaw)) {
        return SupabaseConfig(
          url = null,
          anonKey = cleanAnonKey(effectiveKeyRaw),
          configError = "Cloud auth URL configuration is invalid. Please check your project URL.",
        )
      }

      val normalizedUrl = normalizeSupabaseUrl(effectiveUrlRaw)
      val cleanedKey = cleanAnonKey(effectiveKeyRaw)

      val error = when {
        effectiveUrlRaw.isNotEmpty() &&
          !effectiveUrlRaw.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
          normalizedUrl == null ->
          "Cloud auth URL configuration is invalid."
        else -> null
      }

      return SupabaseConfig(
        url = normalizedUrl,
        anonKey = cleanedKey,
        configError = error,
      )
    }

    fun normalizeSupabaseUrl(raw: String?): String? {
      var cleaned = stripQuotes(raw)
      if (cleaned.isEmpty() ||
        cleaned.contains("YOUR_PROJECT_REF", ignoreCase = true) ||
        looksLikeSupabaseKey(cleaned)
      ) {
        return null
      }
      if (!cleaned.startsWith("http://", ignoreCase = true) &&
        !cleaned.startsWith("https://", ignoreCase = true)
      ) {
        cleaned = "https://$cleaned"
      }
      return try {
        val parsed = URI(cleaned)
        val host = parsed.host?.trim().orEmpty()
        val scheme = parsed.scheme?.lowercase().orEmpty()
        if ((scheme != "http" && scheme != "https") ||
          host.isEmpty() ||
          (!host.contains('.') && !host.equals("localhost", ignoreCase = true)) ||
          host.any { it.isWhitespace() || it == '"' || it == '\'' }
        ) {
          null
        } else {
          val portPart = if (parsed.port != -1) ":${parsed.port}" else ""
          "$scheme://$host$portPart"
        }
      } catch (_: Exception) {
        null
      }
    }

    fun cleanAnonKey(raw: String?): String? {
      val cleaned = stripQuotes(raw)
      if (cleaned.isEmpty() || cleaned.startsWith("YOUR_", ignoreCase = true)) {
        return null
      }
      return cleaned
    }

    fun extractCallbackParams(uri: Uri): Map<String, String> {
      val map = mutableMapOf<String, String>()
      uri.queryParameterNames.forEach { name ->
        uri.getQueryParameter(name)?.let { map[name] = it }
      }
      val fragment = uri.encodedFragment
      if (!fragment.isNullOrBlank()) {
        fragment.split("&").forEach { pair ->
          val parts = pair.split("=", limit = 2)
          if (parts.size == 2) {
            val k = URLDecoder.decode(parts[0], "UTF-8")
            val v = URLDecoder.decode(parts[1], "UTF-8")
            map[k] = v
          }
        }
      }
      return map
    }
  }
}
