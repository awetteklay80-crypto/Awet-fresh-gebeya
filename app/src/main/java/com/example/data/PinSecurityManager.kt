package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.securityDataStore by preferencesDataStore(name = "stockpulse_security")

/**
 * Stores a salted SHA-256 hash of the optional 4-digit Manager PIN per user account.
 * Plaintext PINs are never persisted to disk or sent to the cloud database.
 */
class PinSecurityManager(private val context: Context) {

    private fun hashKey(uid: String) = stringPreferencesKey("pin_hash_$uid")
    private fun saltKey(uid: String) = stringPreferencesKey("pin_salt_$uid")

    fun hasPinFlow(uid: String): Flow<Boolean> =
        context.securityDataStore.data.map { prefs ->
            !prefs[hashKey(uid)].isNullOrBlank() && !prefs[saltKey(uid)].isNullOrBlank()
        }

    suspend fun hasPin(uid: String): Boolean = hasPinFlow(uid).first()

    suspend fun setPin(uid: String, pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be exactly 4 digits." }
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val saltEncoded = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashEncoded = sha256Hex(pin, saltBytes)
        context.securityDataStore.edit { prefs ->
            prefs[saltKey(uid)] = saltEncoded
            prefs[hashKey(uid)] = hashEncoded
        }
    }

    suspend fun verifyPin(uid: String, pin: String): Boolean {
        val prefs = context.securityDataStore.data.first()
        val storedSalt = prefs[saltKey(uid)] ?: return false
        val storedHash = prefs[hashKey(uid)] ?: return false
        val saltBytes = Base64.decode(storedSalt, Base64.NO_WRAP)
        val computedHash = sha256Hex(pin, saltBytes)
        return MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            computedHash.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun clearPin(uid: String) {
        context.securityDataStore.edit { prefs ->
            prefs.remove(saltKey(uid))
            prefs.remove(hashKey(uid))
        }
    }

    private fun sha256Hex(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        // Multiple rounds for modest brute-force resistance on a 4-digit PIN
        var bytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
        repeat(1000) {
            digest.reset()
            digest.update(salt)
            bytes = digest.digest(bytes)
        }
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
