package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.auth.UserSession
import com.example.feedback.DeviceBrandProfile
import com.example.feedback.FeedbackSettings
import com.example.feedback.VibrationStrength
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

    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val SOUND_VOLUME = floatPreferencesKey("sound_volume")
    val VIBRATION_STRENGTH = stringPreferencesKey("vibration_strength")
    val DEVICE_BRAND_PROFILE = stringPreferencesKey("device_brand_profile")
    val CLICK_SOUND_ENABLED = booleanPreferencesKey("click_sound_enabled")
    val ANSWER_CHIME_ENABLED = booleanPreferencesKey("answer_chime_enabled")
    val MESSAGE_TONE_ENABLED = booleanPreferencesKey("message_tone_enabled")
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

  val feedbackSettingsFlow: Flow<FeedbackSettings> = context.sessionDataStore.data.map { prefs ->
    val brandName = prefs[Keys.DEVICE_BRAND_PROFILE]
    val brand = DeviceBrandProfile.entries.firstOrNull { it.name == brandName } ?: DeviceBrandProfile.AUTO
    val strengthName = prefs[Keys.VIBRATION_STRENGTH]
    val strength = VibrationStrength.entries.firstOrNull { it.name == strengthName } ?: VibrationStrength.MEDIUM
    FeedbackSettings(
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
      soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.78f).coerceIn(0f, 1f),
      vibrationStrength = strength,
      brandProfile = brand,
      clickSoundEnabled = prefs[Keys.CLICK_SOUND_ENABLED] ?: true,
      answerChimeEnabled = prefs[Keys.ANSWER_CHIME_ENABLED] ?: true,
      messageToneEnabled = prefs[Keys.MESSAGE_TONE_ENABLED] ?: true,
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

  suspend fun updateFeedbackSettings(settings: FeedbackSettings) {
    context.sessionDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
      prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
      prefs[Keys.SOUND_VOLUME] = settings.soundVolume.coerceIn(0f, 1f)
      prefs[Keys.VIBRATION_STRENGTH] = settings.vibrationStrength.name
      prefs[Keys.DEVICE_BRAND_PROFILE] = settings.brandProfile.name
      prefs[Keys.CLICK_SOUND_ENABLED] = settings.clickSoundEnabled
      prefs[Keys.ANSWER_CHIME_ENABLED] = settings.answerChimeEnabled
      prefs[Keys.MESSAGE_TONE_ENABLED] = settings.messageToneEnabled
    }
  }

  suspend fun clearSession() {
    context.sessionDataStore.edit { prefs ->
      prefs.remove(Keys.EMAIL)
      prefs.remove(Keys.DISPLAY_NAME)
      prefs.remove(Keys.AVATAR_URL)
      prefs.remove(Keys.STUDENT_CLASS)
      prefs.remove(Keys.BIO)
      prefs.remove(Keys.ACCESS_TOKEN)
      prefs.remove(Keys.AGE_VERIFIED_18_PLUS)
      prefs.remove(Keys.IS_GUEST)
    }
  }
}
