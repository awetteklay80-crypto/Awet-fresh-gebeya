package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.CustomerProfile
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.ETHIOPIAN_CITIES
import com.example.ui.components.LanguageSwitcherBar
import com.example.ui.components.StatusPill
import com.example.ui.components.WOREDA_OPTIONS
import com.example.ui.components.copyToClipboard
import com.example.ui.components.subCitiesForCity
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import kotlinx.coroutines.launch

@Composable
fun CustomerAccountScreen(
    userEmail: String,
    customerProfile: CustomerProfile?,
    hasTotp: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    isBusy: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveRegistration: (
        username: String,
        fullName: String,
        phone: String,
        faydaIdRaw: String,
        password: String,
        city: String,
        subCity: String,
        woreda: String,
        houseNo: String,
        landmark: String,
        langCode: String,
        onDone: () -> Unit
    ) -> Unit,
    onGenerateTotpSecret: suspend () -> String,
    onPreviewTotpCode: (String) -> String,
    onVerifyAndEnableTotp: (secret: String, code: String, profile: CustomerProfile?, langCode: String, onResult: (Boolean) -> Unit) -> Unit,
    onDisableTotp: (profile: CustomerProfile?, langCode: String) -> Unit,
    onSwitchToAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit = {},
    prefillPhone: String = "",
    prefillFaydaLast4: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BackHandler { onBack() }

    var username by remember(customerProfile) { mutableStateOf(customerProfile?.username.orEmpty()) }
    var fullName by remember(customerProfile) { mutableStateOf(customerProfile?.fullName.orEmpty()) }
    var phone by remember(customerProfile, prefillPhone) {
        mutableStateOf(customerProfile?.phone?.ifBlank { null } ?: prefillPhone.ifBlank { "+2519" })
    }
    var faydaInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var city by remember(customerProfile) { mutableStateOf(customerProfile?.city ?: "Addis Ababa") }
    var subCity by remember(customerProfile) { mutableStateOf(customerProfile?.subCity.orEmpty()) }
    var woreda by remember(customerProfile) { mutableStateOf(customerProfile?.woreda.orEmpty()) }
    var houseNo by remember(customerProfile) { mutableStateOf(customerProfile?.houseNo.orEmpty()) }
    var landmark by remember(customerProfile) { mutableStateOf(customerProfile?.landmark.orEmpty()) }

    var stagedSecret by remember { mutableStateOf<String?>(null) }
    var totpCodeInput by remember { mutableStateOf("") }
    var totpStatusMsg by remember { mutableStateOf<String?>(null) }

    val faydaValid = faydaInput.isBlank() || faydaInput.filter { it.isDigit() }.length == 16
    val passwordValid = password.isBlank() || (password.length == 4 && password.all { it.isDigit() })

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("customer_account_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.registerTitle, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                LanguageSwitcherBar(current = language, onSelect = onSelectLanguage)
            }
        }

        // Honest gateway notice
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.integrationNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Registration Form Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (customerProfile == null) "Unlock 35% Welcome Deal" else "Verified Profile • @${customerProfile.username}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (customerProfile != null && !customerProfile.welcomeDiscountUsed) {
                            StatusPill(text = "35% READY", backgroundColor = StatusSuccessContainer, contentColor = StatusSuccess)
                        }
                    }
                    Text(strings.registerSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(strings.username) },
                        trailingIcon = if (username.isNotEmpty()) {
                            {
                                IconButton(onClick = { username = "" }, modifier = Modifier.testTag("clear_reg_username")) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear username")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_username")
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(strings.fullName) },
                        trailingIcon = if (fullName.isNotEmpty()) {
                            {
                                IconButton(onClick = { fullName = "" }, modifier = Modifier.testTag("clear_reg_full_name")) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear full name")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_full_name")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.phoneNumber) },
                        trailingIcon = if (phone.isNotEmpty()) {
                            {
                                IconButton(onClick = { phone = "+2519" }, modifier = Modifier.testTag("clear_reg_phone")) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear phone")
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_phone")
                    )
                    OutlinedTextField(
                        value = faydaInput,
                        onValueChange = { input -> faydaInput = input.filter { it.isDigit() }.take(16) },
                        label = {
                            val last4 = customerProfile?.faydaLast4?.ifBlank { null } ?: prefillFaydaLast4
                            Text(
                                if (last4.isNotBlank())
                                    "${strings.faydaId} (Saved: ••••$last4)"
                                else strings.faydaId
                            )
                        },
                        trailingIcon = if (faydaInput.isNotEmpty()) {
                            {
                                IconButton(onClick = { faydaInput = "" }, modifier = Modifier.testTag("clear_reg_fayda")) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear Fayda ID")
                                }
                            }
                        } else null,
                        supportingText = {
                            Text(
                                if (faydaInput.isEmpty() || faydaValid)
                                    "Only the last 4 digits are stored for privacy. Full 16-digit Fayda ID is never saved in plaintext."
                                else
                                    "Enter exactly 16 digits (${faydaInput.length}/16)."
                            )
                        },
                        isError = !faydaValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_fayda")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { raw -> password = raw.filter { it.isDigit() }.take(4) },
                        label = { Text(strings.password) },
                        trailingIcon = if (password.isNotEmpty()) {
                            {
                                IconButton(onClick = { password = "" }, modifier = Modifier.testTag("clear_reg_password")) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear password")
                                }
                            }
                        } else null,
                        supportingText = {
                            Text(
                                if (password.isEmpty() || passwordValid)
                                    "4-digit numeric password stored locally using salted SHA-256 hash."
                                else
                                    "Enter exactly 4 digits (${password.length}/4)."
                            )
                        },
                        isError = !passwordValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_password")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(strings.deliveryAddressTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))

                    val subCityOptions = remember(city) { subCitiesForCity(city) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelectorField(
                            value = city,
                            options = ETHIOPIAN_CITIES,
                            label = strings.city,
                            onValueSelected = { picked ->
                                if (picked != city) {
                                    city = picked
                                    subCity = ""
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("reg_city")
                        )
                        DropdownSelectorField(
                            value = subCity,
                            options = subCityOptions,
                            label = strings.subCity,
                            onValueSelected = { subCity = it },
                            modifier = Modifier.weight(1f).testTag("reg_sub_city")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelectorField(
                            value = woreda,
                            options = WOREDA_OPTIONS,
                            label = strings.woreda,
                            onValueSelected = { woreda = it },
                            modifier = Modifier.weight(1f).testTag("reg_woreda")
                        )
                        OutlinedTextField(
                            value = houseNo,
                            onValueChange = { houseNo = it },
                            label = { Text(strings.houseNo) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("reg_house_no")
                        )
                    }
                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text(strings.landmark) },
                        supportingText = { Text("Optional — helps delivery riders locate you faster.") },
                        modifier = Modifier.fillMaxWidth().testTag("reg_landmark")
                    )

                    Button(
                        onClick = {
                            onSaveRegistration(
                                username, fullName, phone, faydaInput, password,
                                city, subCity, woreda, houseNo, landmark, language.code
                            ) {
                                faydaInput = ""
                                password = ""
                            }
                        },
                        enabled = !isBusy && username.trim().length >= 3 && fullName.isNotBlank() && phone.trim().length >= 9 && faydaValid && passwordValid,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_customer_profile_button")
                    ) {
                        Text(if (isBusy) "Saving..." else strings.saveProfile)
                    }
                }
            }
        }

        // Real RFC-6238 TOTP Two-Factor Authentication Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.twoFactorTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        if (hasTotp) {
                            StatusPill(text = "Active", backgroundColor = StatusSuccessContainer, contentColor = StatusSuccess)
                        }
                    }
                    Text(
                        "Works with Google Authenticator, Authy, or any RFC-6238 TOTP app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (hasTotp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = StatusSuccess)
                            Text("Two-Factor Authentication is enabled.", style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                        }
                        OutlinedButton(
                            onClick = { onDisableTotp(customerProfile, language.code) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Disable 2FA")
                        }
                    } else if (stagedSecret == null) {
                        Button(
                            onClick = {
                                scope.launch {
                                    stagedSecret = onGenerateTotpSecret()
                                    totpStatusMsg = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("setup_totp_button")
                        ) {
                            Text(strings.enableTwoFactor)
                        }
                    } else {
                        val secret = stagedSecret.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Secret Key (Add to Authenticator App)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        secret,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                IconButton(onClick = { copyToClipboard(context, "Awet ገበያ 2FA Secret", secret) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy 2FA secret")
                                }
                            }
                        }
                        TextButton(
                            onClick = { totpCodeInput = onPreviewTotpCode(secret) }
                        ) {
                            Text("Preview current local code (for testing)")
                        }
                        OutlinedTextField(
                            value = totpCodeInput,
                            onValueChange = { totpCodeInput = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(strings.verifyCode) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("totp_code_input")
                        )
                        totpStatusMsg?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { stagedSecret = null; totpCodeInput = "" },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Cancel") }
                            Button(
                                onClick = {
                                    onVerifyAndEnableTotp(secret, totpCodeInput, customerProfile, language.code) { ok ->
                                        if (ok) {
                                            stagedSecret = null
                                            totpCodeInput = ""
                                            totpStatusMsg = null
                                        } else {
                                            totpStatusMsg = "Invalid 6-digit code. Check your authenticator clock."
                                        }
                                    }
                                },
                                enabled = totpCodeInput.length == 6,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("verify_totp_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Verify")
                            }
                        }
                    }
                }
            }
        }

        // Mode switch & sign out
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSwitchToAdmin,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("account_switch_admin")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminMode)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("customer_edit_login_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.editLogin)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("customer_sign_out")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut)
                }
            }
        }
    }
}
