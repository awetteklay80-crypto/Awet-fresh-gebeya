package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.CurrencyOption
import com.example.data.ImageUtils
import com.example.data.PaymentMethodConfig
import com.example.data.SUPPORTED_CURRENCIES
import com.example.data.StoreProfile
import com.example.data.formatMoney
import com.example.data.formatTimestamp
import com.example.ui.components.AdminAvatarCircle
import com.example.ui.components.LanguageSwitcherBar
import com.example.ui.components.PaymentBrandBadge
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.brandColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityPayScreen(
    profile: StoreProfile,
    userEmail: String,
    paymentMethods: List<PaymentMethodConfig>,
    auditLogs: List<AuditLog>,
    hasPin: Boolean,
    language: AppLanguage = AppLanguage.EN,
    strings: AppStrings = stringsFor(language),
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSwitchToCustomer: () -> Unit = {},
    onSaveStoreSettings: (String, CurrencyOption, Double, Long, String) -> Unit,
    onSavePaymentMethod: (PaymentMethodConfig, onDone: () -> Unit) -> Unit,
    onSetPin: (String, onDone: (Boolean) -> Unit) -> Unit,
    onDisablePin: () -> Unit,
    onLockAppNow: () -> Unit,
    onSignOut: () -> Unit,
    onRequirePin: (title: String, onVerified: () -> Unit) -> Unit,
    adminPhotoDataUrl: String = "",
    googlePhotoUrl: String? = null,
    onSaveAdminPhoto: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageUtils.compressUriToDataUrl(context, uri)
                }
                if (encoded != null) onSaveAdminPhoto(encoded)
            }
        }
    }

    var editingMethod by remember { mutableStateOf<PaymentMethodConfig?>(null) }
    var showStoreDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var pinDialogError by remember { mutableStateOf<String?>(null) }
    var showAllLogs by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Payments & Security", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Configure accepted payment platforms, store tax, and access security.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageSwitcherBar(current = language, onSelect = onSelectLanguage)
                    OutlinedButton(
                        onClick = onSwitchToCustomer,
                        modifier = Modifier.testTag("admin_switch_customer_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.customerMode, maxLines = 1)
                    }
                }
            }
        }

        // Cloud Security & Account Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            AdminAvatarCircle(
                                customPhotoDataUrl = adminPhotoDataUrl,
                                googlePhotoUrl = googlePhotoUrl,
                                displayName = profile.managerName.ifBlank { userEmail },
                                sizeDp = 52
                            )
                            Column {
                                Text(profile.managerName.ifBlank { "Store Manager" }, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.testTag("security_change_admin_photo")
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.changePhoto, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        StatusPill("Protected", StatusSuccessContainer, StatusSuccess)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(18.dp))
                        Text(
                            "Zero-trust isolated database • Atomic stock & ledger rules",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showStoreDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("edit_store_settings_btn")
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Store Info")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        // Manager PIN Security Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(
                                if (hasPin) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Manager PIN Lock", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (hasPin) "Salted SHA-256 hash active • Guards deletes, refunds & payments"
                                    else "Protect sensitive actions and lock the app with a 4-digit PIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (hasPin) {
                                    onRequirePin("Verify Current PIN") {
                                        firstPin = null
                                        pinDialogError = null
                                        showSetPinDialog = true
                                    }
                                } else {
                                    firstPin = null
                                    pinDialogError = null
                                    showSetPinDialog = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("setup_pin_button")
                        ) {
                            Text(if (hasPin) "Change PIN" else "Set 4-Digit PIN")
                        }
                        if (hasPin) {
                            OutlinedButton(
                                onClick = onLockAppNow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.8f).testTag("lock_now_button")
                            ) {
                                Text("Lock Now")
                            }
                            TextButton(
                                onClick = {
                                    onRequirePin("Disable Manager PIN") { onDisablePin() }
                                }
                            ) {
                                Text("Off", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Ethiopian Digital Payments Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ethiopian Digital Payments", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text(
                        "Telebirr, CBE Birr, Apollo, M-Pesa, AwashBirr, Amole & Chapa. Live API charging requires a backend gateway key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val ethiopianMethods = paymentMethods.filter { it.codeEnum.isEthiopianDigital }
        val standardMethods = paymentMethods.filterNot { it.codeEnum.isEthiopianDigital }

        items(ethiopianMethods, key = { it.code }) { method ->
            PaymentMethodSettingsCard(
                method = method,
                onEdit = { onRequirePin("Edit ${method.displayName}") { editingMethod = method } },
                onToggle = { enabled ->
                    onRequirePin("Toggle ${method.displayName}") {
                        onSavePaymentMethod(method.copy(enabled = enabled)) {}
                    }
                }
            )
        }

        item {
            Text(
                "Cash, Card & Bank Transfer",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(standardMethods, key = { it.code }) { method ->
            PaymentMethodSettingsCard(
                method = method,
                onEdit = { onRequirePin("Edit ${method.displayName}") { editingMethod = method } },
                onToggle = { enabled ->
                    onRequirePin("Toggle ${method.displayName}") {
                        onSavePaymentMethod(method.copy(enabled = enabled)) {}
                    }
                }
            )
        }

        // Tamper-Evident Audit Log Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Security & Audit Log (${auditLogs.size})", style = MaterialTheme.typography.titleMedium)
                }
                if (auditLogs.size > 5) {
                    TextButton(onClick = { showAllLogs = !showAllLogs }) {
                        Text(if (showAllLogs) "Show Less" else "View All")
                    }
                }
            }
        }

        val displayedLogs = if (showAllLogs) auditLogs else auditLogs.take(5)
        if (displayedLogs.isEmpty()) {
            item {
                Text(
                    "No security or inventory events recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(displayedLogs, key = { it.id }) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.title, style = MaterialTheme.typography.labelLarge)
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${log.actionEnum.label} • ${formatTimestamp(log.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (log.amount != 0.0) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                formatMoney(log.amount, profile.currencySymbol),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (log.amount > 0) StatusSuccess else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Store Info Editor Dialog
    if (showStoreDialog) {
        StoreSettingsDialog(
            profile = profile,
            onDismiss = { showStoreDialog = false },
            onSave = { name, currency, tax, lowStock, manager ->
                showStoreDialog = false
                onSaveStoreSettings(name, currency, tax, lowStock, manager)
            }
        )
    }

    // Payment Method Editor Dialog
    editingMethod?.let { method ->
        PaymentMethodEditorDialog(
            method = method,
            onDismiss = { editingMethod = null },
            onSave = { updated ->
                onSavePaymentMethod(updated) { editingMethod = null }
            }
        )
    }

    // Create/Confirm 4-digit PIN Dialog
    if (showSetPinDialog) {
        PinKeypadDialog(
            title = if (firstPin == null) "Create 4-Digit PIN" else "Confirm 4-Digit PIN",
            subtitle = if (firstPin == null) "Enter a new PIN to protect your store" else "Re-enter the same PIN to confirm",
            errorMessage = pinDialogError,
            onDismiss = { showSetPinDialog = false; firstPin = null; pinDialogError = null },
            onPinComplete = { pin ->
                if (firstPin == null) {
                    firstPin = pin
                    pinDialogError = null
                } else if (firstPin == pin) {
                    onSetPin(pin) { ok ->
                        if (ok) {
                            showSetPinDialog = false
                            firstPin = null
                        }
                    }
                } else {
                    pinDialogError = "PINs did not match. Try again."
                    firstPin = null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoreSettingsDialog(
    profile: StoreProfile,
    onDismiss: () -> Unit,
    onSave: (String, CurrencyOption, Double, Long, String) -> Unit
) {
    var storeName by remember { mutableStateOf(profile.storeName) }
    var managerName by remember { mutableStateOf(profile.managerName) }
    var selectedCurrency by remember {
        mutableStateOf(SUPPORTED_CURRENCIES.firstOrNull { it.code == profile.currencyCode } ?: SUPPORTED_CURRENCIES.first())
    }
    var currencyExpanded by remember { mutableStateOf(false) }
    var taxText by remember { mutableStateOf(profile.taxRatePercent.toString()) }
    var lowStockText by remember { mutableStateOf(profile.defaultLowStock.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Store Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Supermarket Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = managerName,
                    onValueChange = { managerName = it },
                    label = { Text("Manager Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = currencyExpanded,
                    onExpandedChange = { currencyExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCurrency.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Currency") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = currencyExpanded,
                        onDismissRequest = { currencyExpanded = false }
                    ) {
                        SUPPORTED_CURRENCIES.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { selectedCurrency = option; currencyExpanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = taxText,
                        onValueChange = { taxText = it },
                        label = { Text("Tax %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowStockText,
                        onValueChange = { lowStockText = it },
                        label = { Text("Low Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val tax = (taxText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
                val low = (lowStockText.toLongOrNull() ?: 10L).coerceIn(0L, 10000L)
                onSave(storeName.ifBlank { "My Supermarket" }, selectedCurrency, tax, low, managerName)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PaymentMethodSettingsCard(
    method: PaymentMethodConfig,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val accent = method.codeEnum.brandColor()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("payment_config_${method.code}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaymentBrandBadge(code = method.codeEnum, sizeDp = 44)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        method.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (method.codeEnum.ussdCode.isNotBlank()) {
                        StatusPill(
                            text = method.codeEnum.ussdCode,
                            backgroundColor = accent.copy(alpha = 0.12f),
                            contentColor = accent
                        )
                    }
                }
                Text(
                    "${method.codeEnum.providerName} • Fee ${method.feePercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (method.merchantAccount.isNotBlank()) {
                    Text(
                        method.merchantAccount,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (method.codeEnum.isEthiopianDigital) {
                    StatusPill(
                        text = "Add merchant #",
                        backgroundColor = StatusWarningContainer,
                        contentColor = StatusWarning
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Configure ${method.displayName}")
            }
            Switch(
                checked = method.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("toggle_payment_${method.code}")
            )
        }
    }
}

@Composable
private fun PaymentMethodEditorDialog(
    method: PaymentMethodConfig,
    onDismiss: () -> Unit,
    onSave: (PaymentMethodConfig) -> Unit
) {
    var displayName by remember { mutableStateOf(method.displayName) }
    var feeText by remember { mutableStateOf(method.feePercent.toString()) }
    var merchantAccount by remember { mutableStateOf(method.merchantAccount) }
    var instructions by remember { mutableStateOf(method.instructions) }
    var enabled by remember { mutableStateOf(method.enabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaymentBrandBadge(code = method.codeEnum, sizeDp = 36)
                Column {
                    Text(method.codeEnum.defaultDisplayName, style = MaterialTheme.typography.titleLarge)
                    Text(method.codeEnum.providerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchantAccount,
                    onValueChange = { merchantAccount = it },
                    label = { Text(method.codeEnum.accountPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = { Text("Processing Fee % (0–25)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Checkout Instructions") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enabled at POS Checkout", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                TextButton(
                    onClick = {
                        feeText = method.codeEnum.defaultFeePercent.toString()
                        instructions = method.codeEnum.defaultInstructions
                    }
                ) {
                    Text("Reset default fee & instructions")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val fee = (feeText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0)
                onSave(
                    method.copy(
                        displayName = displayName.ifBlank { method.codeEnum.defaultDisplayName },
                        feePercent = fee,
                        merchantAccount = merchantAccount,
                        instructions = instructions,
                        enabled = enabled
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
