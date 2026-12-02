package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {

    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val ITERATIONS = 120_000
    private const val PRIMARY_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val FALLBACK_ALGORITHM = "PBKDF2WithHmacSHA1"

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length in 4..6 && pin.all { it in '0'..'9' }
    }

    fun hashPin(pin: String): String {
        require(isValidPinFormat(pin)) { "PIN must be 4 to 6 digits." }
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val (algorithm, derived) = deriveKey(pin.toCharArray(), salt, ITERATIONS, null)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$algorithm:$ITERATIONS:$saltB64:$hashB64"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (!isValidPinFormat(pin) || storedHash.isBlank()) return false
        val parts = storedHash.split(':', limit = 4)
        if (parts.size != 4) return false

        val algorithm = parts[0]
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations <= 0) return false

        return try {
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[3], Base64.NO_WRAP)
            val (_, candidate) = deriveKey(pin.toCharArray(), salt, iterations, algorithm)
            MessageDigest.isEqual(expectedHash, candidate)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(
        chars: CharArray,
        salt: ByteArray,
        iterations: Int,
        explicitAlgorithm: String?,
    ): Pair<String, ByteArray> {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        try {
            val chosenAlg = explicitAlgorithm ?: PRIMARY_ALGORITHM
            val factory = try {
                SecretKeyFactory.getInstance(chosenAlg) to chosenAlg
            } catch (e: NoSuchAlgorithmException) {
                if (explicitAlgorithm != null) throw e
                SecretKeyFactory.getInstance(FALLBACK_ALGORITHM) to FALLBACK_ALGORITHM
            }
            return factory.second to factory.first.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
