package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class DerivedHash(
  val hashBase64: String,
  val saltBase64: String,
  val iterations: Int,
)

object PinHasher {
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"
  const val DEFAULT_ITERATIONS = 120_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private val secureRandom = SecureRandom()

  fun generateSalt(): ByteArray {
    return ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
  }

  fun hashSecret(
    secret: CharArray,
    salt: ByteArray = generateSalt(),
    iterations: Int = DEFAULT_ITERATIONS,
  ): DerivedHash {
    val spec = PBEKeySpec(secret, salt, iterations, KEY_LENGTH_BITS)
    val factory = SecretKeyFactory.getInstance(ALGORITHM)
    val derivedBytes = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return try {
      DerivedHash(
        hashBase64 = Base64.encodeToString(derivedBytes, Base64.NO_WRAP),
        saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
        iterations = iterations,
      )
    } finally {
      derivedBytes.fill(0)
    }
  }

  fun verifySecret(
    candidate: CharArray,
    expectedHashBase64: String,
    saltBase64: String,
    iterations: Int = DEFAULT_ITERATIONS,
  ): Boolean {
    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
    val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
    val spec = PBEKeySpec(candidate, salt, iterations, KEY_LENGTH_BITS)
    val factory = SecretKeyFactory.getInstance(ALGORITHM)
    val actual = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return try {
      MessageDigest.isEqual(actual, expected)
    } finally {
      actual.fill(0)
      expected.fill(0)
    }
  }

  fun generateRecoveryCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val groups = (0 until 4).map {
      buildString {
        repeat(4) {
          append(alphabet[secureRandom.nextInt(alphabet.length)])
        }
      }
    }
    return groups.joinToString("-")
  }
}
