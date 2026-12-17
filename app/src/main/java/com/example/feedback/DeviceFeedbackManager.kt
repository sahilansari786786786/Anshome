package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class DeviceBrandProfile(
  val displayName: String,
  val subtitle: String,
  val tapDurationMs: Long,
  val tapAmplitude: Int,
  val confirmTimingsMs: LongArray,
  val confirmAmplitudes: IntArray,
  val baseFreqHz: Double,
  val harmonicFreqHz: Double,
  val toneDurationMs: Int,
) {
  AUTO(
    displayName = "Auto (Detect)",
    subtitle = "Automatically matches your phone hardware",
    tapDurationMs = 18L,
    tapAmplitude = 180,
    confirmTimingsMs = longArrayOf(0, 16, 45, 22),
    confirmAmplitudes = intArrayOf(0, 175, 0, 220),
    baseFreqHz = 1040.0,
    harmonicFreqHz = 1560.0,
    toneDurationMs = 45,
  ),
  APPLE(
    displayName = "Apple",
    subtitle = "Taptic micro-impulse · Crystal high-clarity tick",
    tapDurationMs = 12L,
    tapAmplitude = 170,
    confirmTimingsMs = longArrayOf(0, 10, 38, 14),
    confirmAmplitudes = intArrayOf(0, 165, 0, 210),
    baseFreqHz = 1420.0,
    harmonicFreqHz = 2130.0,
    toneDurationMs = 34,
  ),
  SAMSUNG(
    displayName = "Samsung",
    subtitle = "One UI linear actuator · Warm rounded chime",
    tapDurationMs = 18L,
    tapAmplitude = 185,
    confirmTimingsMs = longArrayOf(0, 16, 46, 22),
    confirmAmplitudes = intArrayOf(0, 180, 0, 225),
    baseFreqHz = 980.0,
    harmonicFreqHz = 1470.0,
    toneDurationMs = 48,
  ),
  OPPO(
    displayName = "OPPO",
    subtitle = "O-Haptics textured click · Crisp glass pop",
    tapDurationMs = 22L,
    tapAmplitude = 195,
    confirmTimingsMs = longArrayOf(0, 18, 42, 24),
    confirmAmplitudes = intArrayOf(0, 190, 0, 235),
    baseFreqHz = 1150.0,
    harmonicFreqHz = 1725.0,
    toneDurationMs = 42,
  ),
  REDMI(
    displayName = "Redmi",
    subtitle = "HyperOS Z-axis kick · Punchy dual ping",
    tapDurationMs = 28L,
    tapAmplitude = 220,
    confirmTimingsMs = longArrayOf(0, 24, 48, 30),
    confirmAmplitudes = intArrayOf(0, 210, 0, 245),
    baseFreqHz = 1080.0,
    harmonicFreqHz = 1620.0,
    toneDurationMs = 50,
  ),
  REALME(
    displayName = "realme",
    subtitle = "Tactile Engine snappy tap · Clean chime",
    tapDurationMs = 20L,
    tapAmplitude = 190,
    confirmTimingsMs = longArrayOf(0, 16, 40, 22),
    confirmAmplitudes = intArrayOf(0, 185, 0, 230),
    baseFreqHz = 1220.0,
    harmonicFreqHz = 1830.0,
    toneDurationMs = 40,
  ),
  VIVO(
    displayName = "vivo",
    subtitle = "OriginOS 4D smooth pulse · Soft marimba tone",
    tapDurationMs = 24L,
    tapAmplitude = 180,
    confirmTimingsMs = longArrayOf(0, 20, 50, 26),
    confirmAmplitudes = intArrayOf(0, 175, 0, 215),
    baseFreqHz = 920.0,
    harmonicFreqHz = 1380.0,
    toneDurationMs = 52,
  ),
  POCO(
    displayName = "POCO",
    subtitle = "X-axis gaming trigger · Sharp synth click",
    tapDurationMs = 16L,
    tapAmplitude = 215,
    confirmTimingsMs = longArrayOf(0, 14, 34, 18, 34, 22),
    confirmAmplitudes = intArrayOf(0, 200, 0, 225, 0, 250),
    baseFreqHz = 1320.0,
    harmonicFreqHz = 1980.0,
    toneDurationMs = 38,
  ),
  INFINIX(
    displayName = "Infinix",
    subtitle = "XOS ERM boost curve · Bright boosted chime",
    tapDurationMs = 35L,
    tapAmplitude = 245,
    confirmTimingsMs = longArrayOf(0, 32, 52, 40),
    confirmAmplitudes = intArrayOf(0, 235, 0, 255),
    baseFreqHz = 1040.0,
    harmonicFreqHz = 2080.0,
    toneDurationMs = 56,
  ),
}

enum class VibrationStrength(val label: String, val scale: Float) {
  LIGHT("Light", 0.58f),
  MEDIUM("Medium", 0.82f),
  STRONG("Strong", 1.0f),
}

data class FeedbackSettings(
  val soundEnabled: Boolean = true,
  val vibrationEnabled: Boolean = true,
  val soundVolume: Float = 0.78f,
  val vibrationStrength: VibrationStrength = VibrationStrength.MEDIUM,
  val brandProfile: DeviceBrandProfile = DeviceBrandProfile.AUTO,
  val clickSoundEnabled: Boolean = true,
  val answerChimeEnabled: Boolean = true,
  val messageToneEnabled: Boolean = true,
) {
  fun effectiveBrand(
    manufacturer: String = Build.MANUFACTURER.orEmpty(),
    brand: String = Build.BRAND.orEmpty(),
    model: String = Build.MODEL.orEmpty(),
  ): DeviceBrandProfile {
    return if (brandProfile == DeviceBrandProfile.AUTO) {
      DeviceFeedbackManager.detectBrandProfile(manufacturer, brand, model)
    } else {
      brandProfile
    }
  }
}

class DeviceFeedbackManager(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile
  private var settings: FeedbackSettings = FeedbackSettings()

  private val vibrator: Vibrator? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      manager?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
  }

  private val audioManager: AudioManager? by lazy {
    context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  }

  fun updateSettings(newSettings: FeedbackSettings) {
    settings = newSettings
  }

  fun currentDetectedBrand(): DeviceBrandProfile {
    return detectBrandProfile(
      manufacturer = Build.MANUFACTURER.orEmpty(),
      brand = Build.BRAND.orEmpty(),
      model = Build.MODEL.orEmpty(),
    )
  }

  fun playTapFeedback(overrideSettings: FeedbackSettings = settings) {
    val profile = overrideSettings.effectiveBrand()
    if (overrideSettings.vibrationEnabled) {
      vibrateOneShot(
        durationMs = profile.tapDurationMs,
        amplitude = scaleAmplitude(profile.tapAmplitude, overrideSettings.vibrationStrength.scale),
      )
    }
    if (overrideSettings.soundEnabled && overrideSettings.clickSoundEnabled) {
      playSynthesizedTone(
        baseHz = profile.baseFreqHz,
        harmonicHz = profile.harmonicFreqHz,
        durationMs = profile.toneDurationMs,
        volume = overrideSettings.soundVolume * 0.72f,
        isDualChime = false,
      )
    }
  }

  fun playAnswerReadyFeedback(overrideSettings: FeedbackSettings = settings) {
    val profile = overrideSettings.effectiveBrand()
    if (overrideSettings.vibrationEnabled) {
      val scaledAmps = profile.confirmAmplitudes.map { amp ->
        if (amp == 0) 0 else scaleAmplitude(amp, overrideSettings.vibrationStrength.scale)
      }.toIntArray()
      vibrateWaveform(profile.confirmTimingsMs, scaledAmps)
    }
    if (overrideSettings.soundEnabled && overrideSettings.answerChimeEnabled) {
      playSynthesizedTone(
        baseHz = profile.baseFreqHz,
        harmonicHz = profile.harmonicFreqHz,
        durationMs = profile.toneDurationMs + 28,
        volume = overrideSettings.soundVolume,
        isDualChime = true,
      )
    }
  }

  fun playMessageFeedback(overrideSettings: FeedbackSettings = settings) {
    val profile = overrideSettings.effectiveBrand()
    if (overrideSettings.vibrationEnabled) {
      vibrateOneShot(
        durationMs = (profile.tapDurationMs * 1.25f).toLong(),
        amplitude = scaleAmplitude(profile.tapAmplitude, overrideSettings.vibrationStrength.scale),
      )
    }
    if (overrideSettings.soundEnabled && overrideSettings.messageToneEnabled) {
      playSynthesizedTone(
        baseHz = profile.baseFreqHz * 1.12,
        harmonicHz = profile.harmonicFreqHz * 1.12,
        durationMs = profile.toneDurationMs + 14,
        volume = overrideSettings.soundVolume * 0.85f,
        isDualChime = false,
      )
    }
  }

  fun playTestDemo(overrideSettings: FeedbackSettings = settings) {
    playAnswerReadyFeedback(overrideSettings)
  }

  private fun scaleAmplitude(base: Int, scale: Float): Int {
    return (base * scale).toInt().coerceIn(25, 255)
  }

  private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
    runCatching {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val amp = if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(durationMs)
      }
    }
  }

  private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
    runCatching {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (vib.hasAmplitudeControl()) {
          vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
          vib.vibrate(VibrationEffect.createWaveform(timings, -1))
        }
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(timings, -1)
      }
    }
  }

  private fun playSynthesizedTone(
    baseHz: Double,
    harmonicHz: Double,
    durationMs: Int,
    volume: Float,
    isDualChime: Boolean,
  ) {
    val clampedVol = volume.coerceIn(0f, 1f)
    if (clampedVol <= 0.01f) return
    val ringer = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
    if (ringer == AudioManager.RINGER_MODE_SILENT) return

    scope.launch {
      runCatching {
        val sampleRate = 22050
        val totalMs = if (isDualChime) durationMs + 75 else durationMs
        val sampleCount = (sampleRate * totalMs) / 1000
        if (sampleCount <= 0) return@runCatching
        val samples = ShortArray(sampleCount)
        val firstNoteSamples = (sampleRate * durationMs) / 1000
        val secondNoteStart = if (isDualChime) (sampleRate * 55) / 1000 else Int.MAX_VALUE

        for (i in 0 until sampleCount) {
          var value = 0.0
          if (i < firstNoteSamples) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * (i.toDouble() / firstNoteSamples)).coerceAtLeast(0.0) * exp(-t * 28.0)
            value += (0.72 * sin(2.0 * PI * baseHz * t) + 0.28 * sin(2.0 * PI * harmonicHz * t)) * env
          }
          if (isDualChime && i >= secondNoteStart) {
            val j = i - secondNoteStart
            val secondLen = sampleCount - secondNoteStart
            val t2 = j.toDouble() / sampleRate
            val env2 = sin(PI * (j.toDouble() / secondLen)).coerceAtLeast(0.0) * exp(-t2 * 24.0)
            value += (0.72 * sin(2.0 * PI * (baseHz * 1.25) * t2) +
              0.28 * sin(2.0 * PI * (harmonicHz * 1.25) * t2)) * env2
          }
          val scaled = (value * Short.MAX_VALUE * 0.45 * clampedVol).toInt()
          samples[i] = scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        track.write(samples, 0, samples.size)
        track.play()
        kotlinx.coroutines.delay(totalMs.toLong() + 40L)
        track.stop()
        track.release()
      }
    }
  }

  companion object {
    fun detectBrandProfile(
      manufacturer: String,
      brand: String,
      model: String = "",
    ): DeviceBrandProfile {
      val combined = "$manufacturer $brand $model".lowercase()
      return when {
        "poco" in combined -> DeviceBrandProfile.POCO
        "redmi" in combined -> DeviceBrandProfile.REDMI
        "realme" in combined -> DeviceBrandProfile.REALME
        "oppo" in combined || "oneplus" in combined -> DeviceBrandProfile.OPPO
        "vivo" in combined || "iqoo" in combined -> DeviceBrandProfile.VIVO
        "infinix" in combined || "tecno" in combined || "itel" in combined -> DeviceBrandProfile.INFINIX
        "samsung" in combined -> DeviceBrandProfile.SAMSUNG
        "apple" in combined || "iphone" in combined -> DeviceBrandProfile.APPLE
        "xiaomi" in combined -> DeviceBrandProfile.REDMI
        else -> DeviceBrandProfile.SAMSUNG
      }
    }
  }
}
