package com.example.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface DeviceKeyProtector {
  fun encryptSecret(plainBytes: ByteArray): String
  fun decryptSecret(wrappedPayload: String): ByteArray
}

class KeystoreCryptoManager(
  private val keyAlias: String = "RayaCompanyDeviceMasterKey",
) : DeviceKeyProtector {

  private val keyStoreType = "AndroidKeyStore"
  private val transformation = "AES/GCM/NoPadding"

  private fun getOrCreateKey(): SecretKey {
    val keyStore = KeyStore.getInstance(keyStoreType).apply { load(null) }
    val existing = keyStore.getKey(keyAlias, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, keyStoreType)
    val spec = KeyGenParameterSpec.Builder(
      keyAlias,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  override fun encryptSecret(plainBytes: ByteArray): String {
    val cipher = Cipher.getInstance(transformation)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
    val iv = cipher.iv
    val ciphertext = cipher.doFinal(plainBytes)
    val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
    val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    return "$ivB64:$ctB64"
  }

  override fun decryptSecret(wrappedPayload: String): ByteArray {
    val parts = wrappedPayload.split(":")
    require(parts.size == 2) { "Invalid wrapped payload format" }
    val iv = Base64.decode(parts[0], Base64.NO_WRAP)
    val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
    val cipher = Cipher.getInstance(transformation)
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
    return cipher.doFinal(ciphertext)
  }
}
