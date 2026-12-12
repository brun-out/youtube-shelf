package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityCryptoHelper {
  private const val SALT_BYTES = 16
  private const val ITERATIONS = 30_000
  private const val KEY_LENGTH_BITS = 256
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"

  private val secureRandom = SecureRandom()

  data class SaltedHash(val saltHex: String, val hashHex: String)

  fun createSaltedHash(secret: String): SaltedHash {
    val salt = ByteArray(SALT_BYTES)
    secureRandom.nextBytes(salt)
    val chars = secret.toCharArray()
    val hash = pbkdf2(chars, salt)
    chars.fill('\u0000')
    return SaltedHash(
      saltHex = salt.toHex(),
      hashHex = hash.toHex(),
    )
  }

  fun verifySecret(secret: String, saltHex: String, expectedHashHex: String): Boolean {
    if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
    return try {
      val salt = saltHex.fromHex()
      val expectedHash = expectedHashHex.fromHex()
      val chars = secret.toCharArray()
      val actualHash = pbkdf2(chars, salt)
      chars.fill('\u0000')
      MessageDigest.isEqual(actualHash, expectedHash)
    } catch (_: Exception) {
      false
    }
  }

  private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
  }

  private fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }

  private fun String.fromHex(): ByteArray {
    require(length % 2 == 0) { "Invalid hex length" }
    return ByteArray(length / 2) { index ->
      val hi = this[index * 2].digitToInt(16)
      val lo = this[index * 2 + 1].digitToInt(16)
      ((hi shl 4) or lo).toByte()
    }
  }
}
