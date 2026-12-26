package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionPrefsStore by preferencesDataStore(name = "stockpulse_session_prefs")

enum class LoginRole { CUSTOMER, ADMIN }

enum class CustomerLoginMethod { GOOGLE, PHONE_OTP, FAYDA_OTP }

/**
 * Stores non-sensitive role selection, pre-login verified phone / masked Fayda last-4
 * to carry into customer profile registration, and optional custom admin avatar photo.
 */
class SessionPrefsManager(private val context: Context) {

    private val roleKey = stringPreferencesKey("selected_login_role")
    private val pendingPhoneKey = stringPreferencesKey("pending_phone")
    private val pendingFaydaLast4Key = stringPreferencesKey("pending_fayda_last4")
    private fun adminPhotoKey(uid: String) = stringPreferencesKey("admin_photo_data_url_$uid")

    val selectedRoleFlow: Flow<LoginRole> = context.sessionPrefsStore.data.map { prefs ->
        if (prefs[roleKey] == LoginRole.ADMIN.name) LoginRole.ADMIN else LoginRole.CUSTOMER
    }

    val pendingPhoneFlow: Flow<String> = context.sessionPrefsStore.data.map { prefs ->
        prefs[pendingPhoneKey].orEmpty()
    }

    val pendingFaydaLast4Flow: Flow<String> = context.sessionPrefsStore.data.map { prefs ->
        prefs[pendingFaydaLast4Key].orEmpty()
    }

    fun adminPhotoFlow(uid: String): Flow<String> = context.sessionPrefsStore.data.map { prefs ->
        prefs[adminPhotoKey(uid)].orEmpty()
    }

    suspend fun setSelectedRole(role: LoginRole) {
        context.sessionPrefsStore.edit { prefs -> prefs[roleKey] = role.name }
    }

    suspend fun savePendingCustomerIdentity(phone: String, faydaRaw: String) {
        val cleanPhone = phone.trim().take(20)
        val digits = faydaRaw.filter { it.isDigit() }
        val last4 = if (digits.length == 16) digits.takeLast(4) else ""
        context.sessionPrefsStore.edit { prefs ->
            if (cleanPhone.length >= 9) prefs[pendingPhoneKey] = cleanPhone
            if (last4.isNotEmpty()) prefs[pendingFaydaLast4Key] = last4
        }
    }

    suspend fun clearPendingCustomerIdentity() {
        context.sessionPrefsStore.edit { prefs ->
            prefs.remove(pendingPhoneKey)
            prefs.remove(pendingFaydaLast4Key)
        }
    }

    suspend fun saveAdminPhotoDataUrl(uid: String, dataUrl: String) {
        context.sessionPrefsStore.edit { prefs ->
            if (dataUrl.isBlank()) prefs.remove(adminPhotoKey(uid))
            else prefs[adminPhotoKey(uid)] = dataUrl.take(140_000)
        }
    }
}
