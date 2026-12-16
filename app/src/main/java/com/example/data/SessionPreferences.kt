package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.auth.UserSession
import com.example.security.CryptoTokenBox
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "answer_home_session")

class SessionPreferences(private val context: Context) {

  private object Keys {
    val EMAIL = stringPreferencesKey("email")
    val DISPLAY_NAME = stringPreferencesKey("display_name")
    val AVATAR_URL = stringPreferencesKey("avatar_url")
    val STUDENT_CLASS = stringPreferencesKey("student_class")
    val BIO = stringPreferencesKey("bio")
    val ACCESS_TOKEN = stringPreferencesKey("access_token")
    val AGE_VERIFIED_18_PLUS = booleanPreferencesKey("age_verified_18_plus")
    val IS_GUEST = booleanPreferencesKey("is_guest")
  }

  val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map { prefs ->
    UserSession(
      email = prefs[Keys.EMAIL].orEmpty(),
      displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
      avatarUrl = prefs[Keys.AVATAR_URL],
      studentClass = prefs[Keys.STUDENT_CLASS] ?: "Class 10",
      bio = prefs[Keys.BIO].orEmpty(),
      accessToken = CryptoTokenBox.decrypt(prefs[Keys.ACCESS_TOKEN].orEmpty()),
      ageVerified18Plus = prefs[Keys.AGE_VERIFIED_18_PLUS] ?: false,
      isGuest = prefs[Keys.IS_GUEST] ?: false,
    )
  }

  suspend fun saveSession(session: UserSession) {
    context.sessionDataStore.edit { prefs ->
      prefs[Keys.EMAIL] = session.email
      prefs[Keys.DISPLAY_NAME] = session.displayName
      if (session.avatarUrl != null) {
        prefs[Keys.AVATAR_URL] = session.avatarUrl
      } else {
        prefs.remove(Keys.AVATAR_URL)
      }
      prefs[Keys.STUDENT_CLASS] = session.studentClass
      prefs[Keys.BIO] = session.bio
      prefs[Keys.ACCESS_TOKEN] = CryptoTokenBox.encrypt(session.accessToken)
      prefs[Keys.AGE_VERIFIED_18_PLUS] = session.ageVerified18Plus
      prefs[Keys.IS_GUEST] = session.isGuest
    }
  }

  suspend fun updateProfile(
    displayName: String? = null,
    studentClass: String? = null,
    bio: String? = null,
    avatarUrl: String? = null,
  ) {
    context.sessionDataStore.edit { prefs ->
      if (displayName != null) prefs[Keys.DISPLAY_NAME] = displayName
      if (studentClass != null) prefs[Keys.STUDENT_CLASS] = studentClass
      if (bio != null) prefs[Keys.BIO] = bio
      if (avatarUrl != null) prefs[Keys.AVATAR_URL] = avatarUrl
    }
  }

  suspend fun clearSession() {
    context.sessionDataStore.edit { it.clear() }
  }
}
