package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CryptoTokenBox {
  private const val ANDROID_KEYSTORE = "AndroidKeyStore"
  private const val KEY_ALIAS = "answer_home_session_aes_key"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val PREFIX = "enc_v1:"
  private const val IV_BYTES = 12
  private const val TAG_BITS = 128

  fun encrypt(plain: String): String {
    if (plain.isEmpty()) return ""
    return runCatching {
      val key = getOrCreateKey() ?: return plain
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
      val combined = ByteArray(iv.size + ciphertext.size)
      System.arraycopy(iv, 0, combined, 0, iv.size)
      System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
      PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrElse { plain }
  }

  fun decrypt(stored: String): String {
    if (stored.isEmpty()) return ""
    if (!stored.startsWith(PREFIX)) return stored
    return runCatching {
      val key = getOrCreateKey() ?: return ""
      val combined = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
      if (combined.size <= IV_BYTES) return ""
      val iv = combined.copyOfRange(0, IV_BYTES)
      val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
      String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrElse { "" }
  }

  private fun getOrCreateKey(): SecretKey? {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec = KeyGenParameterSpec.Builder(
      KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    generator.init(spec)
    return generator.generateKey()
  }
}

class EphemeralSecretMask(raw: String) {
  @PublishedApi internal val mask: ByteArray
  @PublishedApi internal val masked: ByteArray

  init {
    val bytes = raw.toByteArray(Charsets.UTF_8)
    mask = ByteArray(bytes.size)
    if (bytes.isNotEmpty()) {
      SecureRandom().nextBytes(mask)
    }
    masked = ByteArray(bytes.size) { i -> (bytes[i].toInt() xor mask[i].toInt()).toByte() }
    bytes.fill(0)
  }

  val isEmpty: Boolean
    get() = masked.isEmpty()

  inline fun <T> withSecret(block: (String) -> T): T {
    val plain = ByteArray(masked.size) { i -> (masked[i].toInt() xor mask[i].toInt()).toByte() }
    val str = String(plain, Charsets.UTF_8)
    return try {
      block(str)
    } finally {
      plain.fill(0)
    }
  }
}
