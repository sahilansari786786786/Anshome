package com.example.auth

data class UserSession(
  val email: String = "",
  val displayName: String = "",
  val avatarUrl: String? = null,
  val studentClass: String = "Class 10",
  val bio: String = "",
  val accessToken: String = "",
  val ageVerified18Plus: Boolean = false,
  val isGuest: Boolean = false,
) {
  val isAuthenticated: Boolean
    get() = ageVerified18Plus && (isGuest || (accessToken.isNotBlank() && email.isNotBlank()))
}

data class GoogleReadyState(
  val isConfigured: Boolean = false,
  val googleEnabled: Boolean = false,
  val checkSkipped: Boolean = false,
  val reason: String? = null,
)

sealed class AuthActionResult {
  data class Success(val session: UserSession) : AuthActionResult()
  data class ConfirmationRequired(val message: String) : AuthActionResult()
  data class Error(val message: String) : AuthActionResult()
}
