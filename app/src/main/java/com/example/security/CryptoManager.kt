package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecretKeyProvider {
    fun getOrCreateKey(): SecretKey
    fun wipeKey()
}

interface VaultCrypto {
    fun encrypt(plaintext: String): String
    fun decrypt(encoded: String): String
    fun wipeKey()
}

class VaultCryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)

class AndroidKeystoreKeyProvider(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) : SecretKeyProvider {

    private val lock = Any()

    override fun getOrCreateKey(): SecretKey = synchronized(lock) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) {
            return existing
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun wipeKey() = synchronized(lock) {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }
        }
        Unit
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "sonnet_vault_master_aes_key"
    }
}

class AesGcmVaultCrypto(
    private val keyProvider: SecretKeyProvider = AndroidKeystoreKeyProvider(),
) : VaultCrypto {

    override fun encrypt(plaintext: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
            val iv = cipher.iv ?: throw VaultCryptoException("Missing cipher IV")
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            "$FORMAT_VERSION:$ivB64:$dataB64"
        } catch (e: VaultCryptoException) {
            throw e
        } catch (e: Exception) {
            throw VaultCryptoException("Failed to encrypt vault record", e)
        }
    }

    override fun decrypt(encoded: String): String {
        return try {
            val parts = encoded.split(':', limit = 3)
            if (parts.size != 3 || parts[0] != FORMAT_VERSION) {
                throw VaultCryptoException("Unsupported encrypted payload format")
            }
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, keyProvider.getOrCreateKey(), spec)
            val plaintextBytes = cipher.doFinal(ciphertext)
            String(plaintextBytes, Charsets.UTF_8)
        } catch (e: VaultCryptoException) {
            throw e
        } catch (e: Exception) {
            throw VaultCryptoException("Failed to decrypt vault record", e)
        }
    }

    override fun wipeKey() {
        keyProvider.wipeKey()
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val FORMAT_VERSION = "v1"
    }
}
