package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private val Context.customerAuthStore by preferencesDataStore(name = "stockpulse_customer_sec")

/**
 * Provides genuine on-device cryptographic password hashing (salted SHA-256)
 * and RFC-6238 TOTP Two-Factor Authentication compatible with Google Authenticator / Authy.
 */
class CustomerSecurityManager(private val context: Context) {

    private fun pwdHashKey(uid: String) = stringPreferencesKey("cust_pwd_hash_$uid")
    private fun pwdSaltKey(uid: String) = stringPreferencesKey("cust_pwd_salt_$uid")
    private fun totpSecretKey(uid: String) = stringPreferencesKey("cust_totp_secret_$uid")

    fun hasTotpFlow(uid: String): Flow<Boolean> =
        context.customerAuthStore.data.map { !it[totpSecretKey(uid)].isNullOrBlank() }

    suspend fun getTotpSecret(uid: String): String? =
        context.customerAuthStore.data.first()[totpSecretKey(uid)]

    suspend fun savePassword(uid: String, password: String) {
        require(password.length == 4 && password.all { it.isDigit() }) {
            "Password must be exactly 4 digits."
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltStr = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashStr = hashWithSalt(password, salt)
        context.customerAuthStore.edit { prefs ->
            prefs[pwdSaltKey(uid)] = saltStr
            prefs[pwdHashKey(uid)] = hashStr
        }
    }

    suspend fun verifyPassword(uid: String, password: String): Boolean {
        val prefs = context.customerAuthStore.data.first()
        val saltStr = prefs[pwdSaltKey(uid)] ?: return false
        val hashStr = prefs[pwdHashKey(uid)] ?: return false
        val computed = hashWithSalt(password, Base64.decode(saltStr, Base64.NO_WRAP))
        return MessageDigest.isEqual(
            hashStr.toByteArray(Charsets.UTF_8),
            computed.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun generateAndStageTotpSecret(): String {
        val bytes = ByteArray(20).also { SecureRandom().nextBytes(it) }
        return encodeBase32(bytes)
    }

    suspend fun activateTotpSecret(uid: String, base32Secret: String) {
        context.customerAuthStore.edit { prefs ->
            prefs[totpSecretKey(uid)] = base32Secret
        }
    }

    suspend fun disableTotp(uid: String) {
        context.customerAuthStore.edit { prefs ->
            prefs.remove(totpSecretKey(uid))
        }
    }

    fun buildOtpAuthUri(accountLabel: String, secret: String): String {
        val issuer = android.net.Uri.encode("Awet ገበያ")
        return "otpauth://totp/$issuer:${android.net.Uri.encode(accountLabel)}?secret=$secret&issuer=$issuer&digits=6&period=30"
    }

    fun computeTotpCode(base32Secret: String, timeMillis: Long = System.currentTimeMillis()): String {
        val key = decodeBase32(base32Secret)
        val step = timeMillis / 30_000L
        val msg = ByteBuffer.allocate(8).putLong(step).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        val hash = mac.doFinal(msg)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 1_000_000
        return "%06d".format(otp)
    }

    fun verifyTotpCode(base32Secret: String, enteredCode: String): Boolean {
        val clean = enteredCode.trim()
        if (clean.length != 6 || !clean.all { it.isDigit() }) return false
        val now = System.currentTimeMillis()
        // Allow ±1 step (30s skew window)
        return (-1..1).any { delta ->
            computeTotpCode(base32Secret, now + delta * 30_000L) == clean
        }
    }

    private fun hashWithSalt(value: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        var bytes = digest.digest(value.toByteArray(Charsets.UTF_8))
        repeat(2000) {
            digest.reset()
            digest.update(salt)
            bytes = digest.digest(bytes)
        }
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun encodeBase32(data: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val sb = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                sb.append(alphabet[index])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            sb.append(alphabet[index])
        }
        return sb.toString()
    }

    private fun decodeBase32(secret: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val clean = secret.uppercase().replace("=", "").replace(" ", "")
        val out = ArrayList<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val value = alphabet.indexOf(c)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}
