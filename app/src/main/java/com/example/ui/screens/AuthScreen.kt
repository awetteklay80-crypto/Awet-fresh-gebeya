package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.CustomerLoginMethod
import com.example.data.LoginRole
import com.example.ui.components.LanguageSwitcherBar
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    selectedRole: LoginRole = LoginRole.CUSTOMER,
    onSelectRole: (LoginRole) -> Unit = {},
    onStageCustomerIdentity: (phone: String, faydaRaw: String) -> Unit = { _, _ -> },
    language: AppLanguage = AppLanguage.EN,
    strings: AppStrings = stringsFor(language),
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onAuthSuccess: (LoginRole) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager by remember { lazy { CredentialManager.create(context) } }

    var customerMethod by rememberSaveable { mutableStateOf(CustomerLoginMethod.GOOGLE) }
    var phoneInput by rememberSaveable { mutableStateOf("+2519") }
    var faydaInput by rememberSaveable { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var isAutoChecking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val phoneDigits = remember(phoneInput) { phoneInput.filter { it.isDigit() } }
    val phoneValid = phoneDigits.length >= 9
    val faydaDigits = remember(faydaInput) { faydaInput.filter { it.isDigit() } }
    val faydaValid = faydaDigits.length == 16

    val customerActionEnabled = when {
        isLoading -> false
        customerMethod == CustomerLoginMethod.GOOGLE -> true
        customerMethod == CustomerLoginMethod.PHONE_OTP -> phoneValid
        customerMethod == CustomerLoginMethod.FAYDA_OTP -> faydaValid && phoneValid
        else -> true
    }

    val canNavigateBack = selectedRole == LoginRole.ADMIN || customerMethod != CustomerLoginMethod.GOOGLE
    BackHandler(enabled = canNavigateBack) {
        errorMessage = null
        if (selectedRole == LoginRole.CUSTOMER && customerMethod != CustomerLoginMethod.GOOGLE) {
            customerMethod = CustomerLoginMethod.GOOGLE
        } else if (selectedRole == LoginRole.ADMIN) {
            onSelectRole(LoginRole.CUSTOMER)
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(1500L)
        if (!isLoading) {
            isAutoChecking = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    isAutoChecking = false
                    onAuthSuccess(selectedRole)
                },
                onUnauthenticated = {
                    isAutoChecking = false
                }
            )
        }
    }

    fun launchGoogleSignIn(role: LoginRole) {
        errorMessage = null
        if (role == LoginRole.CUSTOMER) {
            when (customerMethod) {
                CustomerLoginMethod.PHONE_OTP -> onStageCustomerIdentity(phoneInput, "")
                CustomerLoginMethod.FAYDA_OTP -> onStageCustomerIdentity(phoneInput, faydaDigits)
                CustomerLoginMethod.GOOGLE -> Unit
            }
        }
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess(role)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoading = false
                errorMessage = "Sign-in was cancelled. Tap below to choose a Google account."
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Editorial Banner with gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_market_hero),
                    contentDescription = "Modern supermarket aisle",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.25f),
                                    EmeraldPrimary.copy(alpha = 0.72f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.20f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "AWET ገበያ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        LanguageSwitcherBar(current = language, onSelect = onSelectLanguage)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (selectedRole == LoginRole.CUSTOMER)
                            "Shop fresh groceries & save 35% on your first order."
                        else
                            "Manage stock, POS sales & Ethiopian payments.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Differentiated Customer vs Admin Role Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoleChoiceCard(
                        title = strings.customerLoginTab,
                        subtitle = "35% Welcome Deal",
                        icon = Icons.Filled.ShoppingBag,
                        selected = selectedRole == LoginRole.CUSTOMER,
                        accent = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        onClick = {
                            errorMessage = null
                            onSelectRole(LoginRole.CUSTOMER)
                        },
                        testTag = "role_customer_card",
                        modifier = Modifier.weight(1f)
                    )
                    RoleChoiceCard(
                        title = strings.adminLoginTab,
                        subtitle = "Stock • POS • PIN",
                        icon = Icons.Filled.AdminPanelSettings,
                        selected = selectedRole == LoginRole.ADMIN,
                        accent = MaterialTheme.colorScheme.secondary,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = {
                            errorMessage = null
                            onSelectRole(LoginRole.ADMIN)
                        },
                        testTag = "role_admin_card",
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedContent(
                    targetState = selectedRole,
                    label = "login_role_content"
                ) { role ->
                    if (role == LoginRole.CUSTOMER) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Customer login method selector: Google | Phone + OTP | Fayda + OTP
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (customerMethod != CustomerLoginMethod.GOOGLE) {
                                                IconButton(
                                                    onClick = {
                                                        errorMessage = null
                                                        customerMethod = CustomerLoginMethod.GOOGLE
                                                    },
                                                    modifier = Modifier.testTag("customer_login_back_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = strings.backToLoginMethods
                                                    )
                                                }
                                            }
                                            Text(
                                                text = when (customerMethod) {
                                                    CustomerLoginMethod.PHONE_OTP -> strings.loginWithPhoneOtp
                                                    CustomerLoginMethod.FAYDA_OTP -> strings.loginWithFaydaOtp
                                                    CustomerLoginMethod.GOOGLE -> strings.customerLoginTab
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        StatusPill(
                                            text = "35% OFF",
                                            backgroundColor = StatusSuccessContainer,
                                            contentColor = StatusSuccess
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CustomerMethodChip(
                                            label = strings.loginWithGoogle,
                                            icon = Icons.Filled.VerifiedUser,
                                            selected = customerMethod == CustomerLoginMethod.GOOGLE,
                                            onClick = {
                                                errorMessage = null
                                                customerMethod = CustomerLoginMethod.GOOGLE
                                            },
                                            testTag = "customer_method_google",
                                            modifier = Modifier.weight(1f)
                                        )
                                        CustomerMethodChip(
                                            label = strings.loginWithPhoneOtp,
                                            icon = Icons.Filled.PhoneAndroid,
                                            selected = customerMethod == CustomerLoginMethod.PHONE_OTP,
                                            onClick = {
                                                errorMessage = null
                                                customerMethod = CustomerLoginMethod.PHONE_OTP
                                            },
                                            testTag = "customer_method_phone",
                                            modifier = Modifier.weight(1f)
                                        )
                                        CustomerMethodChip(
                                            label = strings.loginWithFaydaOtp,
                                            icon = Icons.Filled.Badge,
                                            selected = customerMethod == CustomerLoginMethod.FAYDA_OTP,
                                            onClick = {
                                                errorMessage = null
                                                customerMethod = CustomerLoginMethod.FAYDA_OTP
                                            },
                                            testTag = "customer_method_fayda",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (customerMethod == CustomerLoginMethod.PHONE_OTP || customerMethod == CustomerLoginMethod.FAYDA_OTP) {
                                        if (customerMethod == CustomerLoginMethod.FAYDA_OTP) {
                                            OutlinedTextField(
                                                value = faydaInput,
                                                onValueChange = { raw ->
                                                    faydaInput = raw.filter { it.isDigit() }.take(16)
                                                },
                                                label = { Text(strings.faydaId) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Badge, contentDescription = null)
                                                },
                                                trailingIcon = if (faydaInput.isNotEmpty()) {
                                                    {
                                                        IconButton(
                                                            onClick = { faydaInput = "" },
                                                            modifier = Modifier.testTag("clear_fayda_input")
                                                        ) {
                                                            Icon(Icons.Filled.Clear, contentDescription = "Clear Fayda ID")
                                                        }
                                                    }
                                                } else null,
                                                supportingText = {
                                                    Text(
                                                        if (faydaInput.isEmpty() || faydaValid)
                                                            "Only the last 4 digits are saved for privacy."
                                                        else
                                                            "Enter exactly 16 digits (${faydaDigits.length}/16)."
                                                    )
                                                },
                                                isError = faydaInput.isNotEmpty() && !faydaValid,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("login_fayda_input")
                                            )
                                        }

                                        OutlinedTextField(
                                            value = phoneInput,
                                            onValueChange = { raw ->
                                                phoneInput = raw.filter { it.isDigit() || it == '+' }.take(16)
                                            },
                                            label = { Text(strings.phoneNumber) },
                                            leadingIcon = {
                                                Icon(Icons.Filled.PhoneAndroid, contentDescription = null)
                                            },
                                            trailingIcon = if (phoneInput.isNotEmpty()) {
                                                {
                                                    IconButton(
                                                        onClick = { phoneInput = "+2519" },
                                                        modifier = Modifier.testTag("clear_phone_input")
                                                    ) {
                                                        Icon(Icons.Filled.Clear, contentDescription = "Clear phone number")
                                                    }
                                                }
                                            } else null,
                                            supportingText = {
                                                Text(
                                                    if (phoneValid) "Ethiopian phone format validated."
                                                    else "Enter at least 9 digits (e.g., +251911223344)."
                                                )
                                            },
                                            isError = phoneInput.length > 5 && !phoneValid,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_phone_input")
                                        )

                                        // Transparent gateway disclosure (never fakes SMS OTP or Fayda eKYC)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    Icons.Filled.Info,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = strings.otpGatewayNotice,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    } else {
                                        FeatureHighlightRow(
                                            icon = Icons.Filled.LocalOffer,
                                            title = strings.welcomeBannerTitle,
                                            subtitle = strings.welcomeBannerSubtitle
                                        )
                                        FeatureHighlightRow(
                                            icon = Icons.Filled.AccountBalanceWallet,
                                            title = "Telebirr, CBE Birr, Apollo & More",
                                            subtitle = "Order with detailed delivery address and track live order status."
                                        )
                                    }
                                }
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                ErrorBanner(
                                    message = errorMessage.orEmpty(),
                                    onDismiss = { errorMessage = null }
                                )
                            }

                            Button(
                                onClick = { launchGoogleSignIn(LoginRole.CUSTOMER) },
                                enabled = customerActionEnabled,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isLoading || isAutoChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(if (isAutoChecking && !isLoading) "Checking session..." else "Signing in...")
                                } else {
                                    Text(
                                        text = if (customerMethod == CustomerLoginMethod.GOOGLE)
                                            strings.signInWithGoogle
                                        else
                                            strings.verifyAndContinueGoogle,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    } else {
                        // Dedicated Admin Login View
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    errorMessage = null
                                                    onSelectRole(LoginRole.CUSTOMER)
                                                },
                                                modifier = Modifier.testTag("admin_login_back_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = strings.back
                                                )
                                            }
                                            Text(
                                                strings.adminLoginTab,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        StatusPill(
                                            text = "VERIFIED PHOTO",
                                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    FeatureHighlightRow(
                                        icon = Icons.Filled.Inventory2,
                                        title = "Inventory, Restock & POS",
                                        subtitle = "Upload product photos, set full specs, wholesale MOQ & track live income."
                                    )
                                    FeatureHighlightRow(
                                        icon = Icons.Filled.AccountBalanceWallet,
                                        title = "Ethiopian Payment Console",
                                        subtitle = "Manage Telebirr, CBE Birr, Apollo, M-Pesa, AwashBirr, Amole & Chapa."
                                    )
                                    FeatureHighlightRow(
                                        icon = Icons.Filled.Security,
                                        title = "Admin Photo & PIN Protection",
                                        subtitle = "After Google verification, confirm your admin profile photo before entering the console."
                                    )
                                }
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                ErrorBanner(
                                    message = errorMessage.orEmpty(),
                                    onDismiss = { errorMessage = null }
                                )
                            }

                            Button(
                                onClick = { launchGoogleSignIn(LoginRole.ADMIN) },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("admin_google_sign_in_button")
                            ) {
                                if (isLoading || isAutoChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(if (isAutoChecking && !isLoading) "Checking session..." else "Verifying admin...")
                                } else {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Sign in as Admin with Google",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Your cloud session is secured with Google Sign-In. Store inventory, sales, and customer orders stay isolated in your private database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RoleChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) container else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 76.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (selected) accent else MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CustomerMethodChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    )
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f).padding(vertical = 6.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_error_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = "Dismiss error",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
