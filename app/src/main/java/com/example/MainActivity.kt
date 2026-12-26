package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.CustomerSecurityManager
import com.example.data.LoginRole
import com.example.data.PinSecurityManager
import com.example.data.Product
import com.example.data.SessionPrefsManager
import com.example.data.StoreProfile
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.ui.StoreViewModel
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.ReceiptDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LanguageManager
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AdminVerifiedScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerAccountScreen
import com.example.ui.screens.CustomerOrdersScreen
import com.example.ui.screens.CustomerShopScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SecurityPayScreen
import com.example.ui.screens.StockScreen
import com.example.ui.theme.StockPulseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppMode { CUSTOMER, ADMIN }

enum class AppDestination(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW(Icons.Filled.Home, Icons.Outlined.Home),
    STOCK(Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    POS(Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale),
    REPORTS(Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SECURITY_PAY(Icons.Filled.Shield, Icons.Outlined.Shield);

    fun label(strings: AppStrings): String = when (this) {
        OVERVIEW -> strings.navOverview
        STOCK -> strings.navStock
        POS -> strings.navPos
        REPORTS -> strings.navReports
        SECURITY_PAY -> strings.navPayLock
    }
}

enum class CustomerDestination(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SHOP(Icons.Filled.Storefront, Icons.Outlined.Storefront),
    ORDERS(Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    ACCOUNT(Icons.Filled.Person, Icons.Outlined.Person);

    fun label(strings: AppStrings): String = when (this) {
        SHOP -> strings.navShop
        ORDERS -> strings.navOrders
        ACCOUNT -> strings.navAccount
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StockPulseTheme {
                StockPulseApp()
            }
        }
    }
}

@Composable
private fun StockPulseApp() {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Commit the first lightweight frame before touching Firebase, DataStore, or Play Services.
        withFrameNanos { }
        withFrameNanos { }
        ready = true
    }

    if (!ready) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Awet ገበያ",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val languageManager = remember { LanguageManager(context.applicationContext) }
    val sessionPrefs = remember { SessionPrefsManager(context.applicationContext) }
    val language by languageManager.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val selectedRole by sessionPrefs.selectedRoleFlow.collectAsStateWithLifecycle(initialValue = LoginRole.CUSTOMER)
    val pendingPhone by sessionPrefs.pendingPhoneFlow.collectAsStateWithLifecycle(initialValue = "")
    val pendingFaydaLast4 by sessionPrefs.pendingFaydaLast4Flow.collectAsStateWithLifecycle(initialValue = "")
    var showAdminVerifiedGate by rememberSaveable { mutableStateOf(false) }

    val strings = remember(language) { stringsFor(language) }
    val onSelectLanguage: (AppLanguage) -> Unit = { lang ->
        scope.launch { languageManager.setLanguage(lang) }
    }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            selectedRole = selectedRole,
            onSelectRole = { role -> scope.launch { sessionPrefs.setSelectedRole(role) } },
            onStageCustomerIdentity = { phone, faydaRaw ->
                scope.launch { sessionPrefs.savePendingCustomerIdentity(phone, faydaRaw) }
            },
            language = language,
            strings = strings,
            onSelectLanguage = onSelectLanguage,
            onAuthSuccess = { role ->
                if (role == LoginRole.ADMIN) {
                    showAdminVerifiedGate = true
                }
            }
        )
    } else {
        val adminPhotoDataUrl by sessionPrefs.adminPhotoFlow(user.uid).collectAsStateWithLifecycle(initialValue = "")
        key(user.uid) {
            AuthenticatedWorkspace(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty(),
                googlePhotoUrl = user.photoUrl?.toString(),
                adminPhotoDataUrl = adminPhotoDataUrl,
                initialRole = selectedRole,
                showAdminVerifiedGate = showAdminVerifiedGate,
                prefillPhone = pendingPhone,
                prefillFaydaLast4 = pendingFaydaLast4,
                language = language,
                strings = strings,
                onSelectLanguage = onSelectLanguage,
                onDismissAdminVerifiedGate = { showAdminVerifiedGate = false },
                onPersistRole = { role -> scope.launch { sessionPrefs.setSelectedRole(role) } },
                onSaveAdminPhoto = { dataUrl ->
                    scope.launch { sessionPrefs.saveAdminPhotoDataUrl(user.uid, dataUrl) }
                },
                onClearPendingIdentity = {
                    scope.launch { sessionPrefs.clearPendingCustomerIdentity() }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    googlePhotoUrl: String?,
    adminPhotoDataUrl: String,
    initialRole: LoginRole,
    showAdminVerifiedGate: Boolean,
    prefillPhone: String,
    prefillFaydaLast4: String,
    language: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismissAdminVerifiedGate: () -> Unit,
    onPersistRole: (LoginRole) -> Unit,
    onSaveAdminPhoto: (String) -> Unit,
    onClearPendingIdentity: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager by remember { lazy { CredentialManager.create(context) } }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    repository = StoreRepository(db),
                    pinManager = PinSecurityManager(app),
                    customerSecurity = CustomerSecurityManager(app),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val customerProfileState by viewModel.customerProfileState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()

    val hasPin by viewModel.hasLocalPin.collectAsStateWithLifecycle()
    val hasTotp by viewModel.hasTotp.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val customerCart by viewModel.customerCart.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastReceipt.collectAsStateWithLifecycle()

    var appMode by rememberSaveable(currentUserId) {
        mutableStateOf(if (initialRole == LoginRole.ADMIN) AppMode.ADMIN else AppMode.CUSTOMER)
    }
    var currentAdminTab by rememberSaveable { mutableStateOf(AppDestination.OVERVIEW) }
    var currentCustomerTab by rememberSaveable { mutableStateOf(CustomerDestination.SHOP) }
    var quickRestockProduct by remember { mutableStateOf<Product?>(null) }

    if (showAdminVerifiedGate) {
        AdminVerifiedScreen(
            displayName = userDisplayName,
            email = userEmail,
            adminPhotoDataUrl = adminPhotoDataUrl,
            googlePhotoUrl = googlePhotoUrl,
            language = language,
            strings = strings,
            onSelectLanguage = onSelectLanguage,
            onSaveAdminPhoto = onSaveAdminPhoto,
            onContinueToAdmin = {
                onPersistRole(LoginRole.ADMIN)
                appMode = AppMode.ADMIN
                onDismissAdminVerifiedGate()
            },
            onSwitchToCustomer = {
                onPersistRole(LoginRole.CUSTOMER)
                appMode = AppMode.CUSTOMER
                onDismissAdminVerifiedGate()
            },
            onSignOut = {
                onDismissAdminVerifiedGate()
                signOut(credentialManager = credentialManager, scope = scope)
            }
        )
        return
    }

    LaunchedEffect(appMode) {
        if (appMode == AppMode.ADMIN) {
            viewModel.ensureAdminInitialized()
        }
    }

    val profileState: UiState<StoreProfile?> = if (appMode == AppMode.ADMIN) {
        viewModel.profileState.collectAsStateWithLifecycle().value
    } else UiState.Success(null)
    val productsState: UiState<List<Product>> = if (appMode == AppMode.ADMIN) {
        viewModel.productsState.collectAsStateWithLifecycle().value
    } else UiState.Success(emptyList())
    val transactionsState: UiState<List<com.example.data.StoreTransaction>> = if (appMode == AppMode.ADMIN) {
        viewModel.transactionsState.collectAsStateWithLifecycle().value
    } else UiState.Success(emptyList())
    val paymentMethodsState: UiState<List<com.example.data.PaymentMethodConfig>> = if (appMode == AppMode.ADMIN) {
        viewModel.paymentMethodsState.collectAsStateWithLifecycle().value
    } else UiState.Success(emptyList())
    val auditLogsState: UiState<List<com.example.data.AuditLog>> = if (appMode == AppMode.ADMIN) {
        viewModel.auditLogsState.collectAsStateWithLifecycle().value
    } else UiState.Success(emptyList())
    val incomingOrdersState: UiState<List<com.example.data.CustomerOrder>> = if (appMode == AppMode.ADMIN) {
        viewModel.incomingOrdersState.collectAsStateWithLifecycle().value
    } else UiState.Success(emptyList())

    // PIN Guard for sensitive actions & switching to Admin Console
    var pendingPinTitle by remember { mutableStateOf<String?>(null) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinGuardError by remember { mutableStateOf<String?>(null) }
    var appUnlockError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        if (!feedback.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedback.orEmpty())
            viewModel.clearFeedback()
        }
    }

    // Back from secondary tabs returns to home tab of current mode
    BackHandler(
        enabled = !isAppLocked && (
            (appMode == AppMode.ADMIN && currentAdminTab != AppDestination.OVERVIEW) ||
                (appMode == AppMode.CUSTOMER && currentCustomerTab != CustomerDestination.SHOP)
            )
    ) {
        if (appMode == AppMode.ADMIN) currentAdminTab = AppDestination.OVERVIEW
        else currentCustomerTab = CustomerDestination.SHOP
    }

    fun requirePin(title: String, action: () -> Unit) {
        if (!hasPin) {
            action()
        } else {
            pinGuardError = null
            pendingPinTitle = title
            pendingPinAction = action
        }
    }

    val profile = (profileState as? UiState.Success)?.data ?: StoreProfile(
        userId = currentUserId,
        managerName = userDisplayName
    )
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val paymentMethods = (paymentMethodsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val catalog = (catalogState as? UiState.Success)?.data.orEmpty()
    val customerProfile = (customerProfileState as? UiState.Success)?.data
    val myOrders = (myOrdersState as? UiState.Success)?.data.orEmpty()
    val incomingOrders = (incomingOrdersState as? UiState.Success)?.data.orEmpty()

    val isInitialLoading = appMode == AppMode.ADMIN &&
        profileState is UiState.Loading && productsState is UiState.Loading

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        if (appMode == AppMode.CUSTOMER) {
                            CustomerDestination.entries.forEach { dest ->
                                val selected = currentCustomerTab == dest
                                val label = dest.label(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentCustomerTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("cnav_${dest.name.lowercase()}")
                                )
                            }
                        } else {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentAdminTab == dest
                                val label = dest.label(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentAdminTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        if (appMode == AppMode.CUSTOMER) {
                            CustomerDestination.entries.forEach { dest ->
                                val selected = currentCustomerTab == dest
                                val label = dest.label(strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentCustomerTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        } else {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentAdminTab == dest
                                val label = dest.label(strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentAdminTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isInitialLoading) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp))
                            Text(
                                "Loading your supermarket...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    } else {
                        val contentModifier = Modifier.fillMaxSize().widthIn(max = 880.dp)
                        if (appMode == AppMode.CUSTOMER) {
                            when (currentCustomerTab) {
                                CustomerDestination.SHOP -> CustomerShopScreen(
                                    catalog = catalog,
                                    customerProfile = customerProfile,
                                    customerCart = customerCart,
                                    language = language,
                                    strings = strings,
                                    isBusy = isBusy,
                                    onSelectLanguage = onSelectLanguage,
                                    onSwitchToAdmin = {
                                        requirePin("Admin Console Access") {
                                            onPersistRole(LoginRole.ADMIN)
                                            appMode = AppMode.ADMIN
                                        }
                                    },
                                    onGoToAccount = { currentCustomerTab = CustomerDestination.ACCOUNT },
                                    onAddToCart = { viewModel.addToCustomerCart(it) },
                                    onUpdateCartQty = { id, delta -> viewModel.updateCustomerCartQty(id, delta) },
                                    onClearCart = { viewModel.clearCustomerCart() },
                                    onPlaceOrder = { name, phone, addr, landmark, fee, method, ref, applyWelcome, notes, onSuccess ->
                                        viewModel.placeCustomerOrder(
                                            name, phone, addr, landmark, fee, method, ref, applyWelcome, notes
                                        ) { orderNo ->
                                            currentCustomerTab = CustomerDestination.ORDERS
                                            onSuccess(orderNo)
                                        }
                                    },
                                    modifier = contentModifier
                                )

                                CustomerDestination.ORDERS -> CustomerOrdersScreen(
                                    orders = myOrders,
                                    strings = strings,
                                    onGoToShop = { currentCustomerTab = CustomerDestination.SHOP },
                                    onCancelOrder = { order, reason -> viewModel.cancelCustomerOrder(order, reason) },
                                    modifier = contentModifier
                                )

                                CustomerDestination.ACCOUNT -> CustomerAccountScreen(
                                    userEmail = userEmail,
                                    customerProfile = customerProfile,
                                    hasTotp = hasTotp,
                                    language = language,
                                    strings = strings,
                                    isBusy = isBusy,
                                    onSelectLanguage = onSelectLanguage,
                                    onSaveRegistration = { user, full, ph, fayda, pwd, city, sub, wor, house, land, langCode, onDone ->
                                        viewModel.saveCustomerRegistration(
                                            user, full, ph, fayda, pwd, city, sub, wor, house, land, langCode
                                        ) {
                                            onClearPendingIdentity()
                                            onDone()
                                        }
                                    },
                                    onGenerateTotpSecret = { viewModel.generateTotpSecret() },
                                    onPreviewTotpCode = { secret -> viewModel.previewTotpCode(secret) },
                                    onVerifyAndEnableTotp = { secret, code, prof, langCode, onRes ->
                                        viewModel.verifyAndEnableTotp(secret, code, prof, langCode, onRes)
                                    },
                                    onDisableTotp = { prof, langCode -> viewModel.disableTotp(prof, langCode) },
                                    onSwitchToAdmin = {
                                        requirePin("Admin Console Access") {
                                            onPersistRole(LoginRole.ADMIN)
                                            appMode = AppMode.ADMIN
                                        }
                                    },
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    onBack = { currentCustomerTab = CustomerDestination.SHOP },
                                    prefillPhone = prefillPhone,
                                    prefillFaydaLast4 = prefillFaydaLast4,
                                    modifier = contentModifier
                                )
                            }
                        } else {
                            when (currentAdminTab) {
                                AppDestination.OVERVIEW -> DashboardScreen(
                                    profile = profile,
                                    products = products,
                                    transactions = transactions,
                                    paymentMethods = paymentMethods,
                                    hasPin = hasPin,
                                    onNavigateToPos = { currentAdminTab = AppDestination.POS },
                                    onNavigateToStock = { currentAdminTab = AppDestination.STOCK },
                                    onNavigateToReports = { currentAdminTab = AppDestination.REPORTS },
                                    onNavigateToPayLock = { currentAdminTab = AppDestination.SECURITY_PAY },
                                    onLockApp = { viewModel.lockAppNow() },
                                    onQuickRestock = { prod ->
                                        quickRestockProduct = prod
                                        currentAdminTab = AppDestination.STOCK
                                    },
                                    adminPhotoDataUrl = adminPhotoDataUrl,
                                    googlePhotoUrl = googlePhotoUrl,
                                    modifier = contentModifier
                                )

                                AppDestination.STOCK -> StockScreen(
                                    profile = profile,
                                    products = products,
                                    isBusy = isBusy,
                                    initialRestockProduct = quickRestockProduct,
                                    onConsumeInitialRestock = { quickRestockProduct = null },
                                    onSaveProduct = { editingId, name, sku, category, unit, cost, sell, qty, reorder, supplier, type, brand, origin, desc, specs, wholesale, moq, imageUrl, published, onDone ->
                                        viewModel.saveProduct(
                                            editingId = editingId,
                                            name = name,
                                            sku = sku,
                                            category = category,
                                            unit = unit,
                                            costPrice = cost,
                                            sellPrice = sell,
                                            stockQty = qty,
                                            reorderLevel = reorder,
                                            supplierName = supplier,
                                            productType = type,
                                            brand = brand,
                                            origin = origin,
                                            description = desc,
                                            specifications = specs,
                                            wholesalePrice = wholesale,
                                            minOrderQty = moq,
                                            imageUrl = imageUrl,
                                            published = published,
                                            storeName = profile.storeName,
                                            currencySymbol = profile.currencySymbol,
                                            onSuccess = onDone
                                        )
                                    },
                                    onDeleteProduct = { viewModel.deleteProduct(it) },
                                    onRecordRestock = { prodId, qty, cost, supplier, method, ref, notes, onDone ->
                                        viewModel.recordRestock(prodId, qty, cost, supplier, method, ref, notes, onDone)
                                    },
                                    onRequirePin = { title, action -> requirePin(title, action) },
                                    modifier = contentModifier
                                )

                                AppDestination.POS -> PosScreen(
                                    profile = profile,
                                    products = products,
                                    paymentMethods = paymentMethods,
                                    cart = cart,
                                    isBusy = isBusy,
                                    onAddToCart = { viewModel.addToCart(it) },
                                    onUpdateCartQty = { id, delta -> viewModel.updateCartQty(id, delta) },
                                    onClearCart = { viewModel.clearCart() },
                                    onCompleteSale = { method, status, ref, tendered, notes, onSuccess ->
                                        viewModel.completeSale(
                                            taxRatePercent = profile.taxRatePercent,
                                            paymentMethod = method,
                                            paymentStatus = status,
                                            paymentReference = ref,
                                            amountTendered = tendered,
                                            notes = notes,
                                            storeName = profile.storeName,
                                            currencySymbol = profile.currencySymbol,
                                            onSuccess = onSuccess
                                        )
                                    },
                                    onGoToStock = { currentAdminTab = AppDestination.STOCK },
                                    modifier = contentModifier
                                )

                                AppDestination.REPORTS -> ReportsScreen(
                                    profile = profile,
                                    transactions = transactions,
                                    incomingOrders = incomingOrders,
                                    paymentMethods = paymentMethods,
                                    onSettlePending = { tx, ref -> viewModel.settlePending(tx, ref) },
                                    onRefundSale = { tx, reason -> viewModel.refundTransaction(tx, reason) },
                                    onUpdateOrderStatus = { order, nextStatus, nextPay, notes ->
                                        viewModel.updateOrderStatus(order, nextStatus, nextPay, notes)
                                    },
                                    onShowReceipt = { viewModel.showReceipt(it) },
                                    onRequirePin = { title, action -> requirePin(title, action) },
                                    modifier = contentModifier
                                )

                                AppDestination.SECURITY_PAY -> SecurityPayScreen(
                                    profile = profile,
                                    userEmail = userEmail,
                                    paymentMethods = paymentMethods,
                                    auditLogs = auditLogs,
                                    hasPin = hasPin,
                                    language = language,
                                    strings = strings,
                                    onSelectLanguage = onSelectLanguage,
                                    onSwitchToCustomer = {
                                        onPersistRole(LoginRole.CUSTOMER)
                                        appMode = AppMode.CUSTOMER
                                    },
                                    onSaveStoreSettings = { name, currency, tax, lowStock, manager ->
                                        viewModel.updateStoreSettings(name, currency, tax, lowStock, manager)
                                    },
                                    onSavePaymentMethod = { cfg, onDone -> viewModel.savePaymentMethod(cfg, onDone) },
                                    onSetPin = { pin, onDone -> viewModel.setManagerPin(pin, onDone) },
                                    onDisablePin = { viewModel.disableManagerPin() },
                                    onLockAppNow = { viewModel.lockAppNow() },
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    onRequirePin = { title, action -> requirePin(title, action) },
                                    adminPhotoDataUrl = adminPhotoDataUrl,
                                    googlePhotoUrl = googlePhotoUrl,
                                    onSaveAdminPhoto = onSaveAdminPhoto,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Receipt Dialog
    lastReceipt?.let { receipt ->
        ReceiptDialog(receipt = receipt, onDismiss = { viewModel.dismissReceipt() })
    }

    // Sensitive Action PIN Guard Dialog
    if (pendingPinTitle != null && pendingPinAction != null) {
        PinKeypadDialog(
            title = pendingPinTitle.orEmpty(),
            subtitle = "Enter your 4-digit Manager PIN to continue",
            errorMessage = pinGuardError,
            onDismiss = {
                pendingPinTitle = null
                pendingPinAction = null
                pinGuardError = null
            },
            onPinComplete = { pin ->
                scope.launch {
                    val ok = viewModel.verifyPin(pin)
                    if (ok) {
                        val action = pendingPinAction
                        pendingPinTitle = null
                        pendingPinAction = null
                        pinGuardError = null
                        action?.invoke()
                    } else {
                        pinGuardError = "Incorrect PIN. Try again."
                    }
                }
            }
        )
    }

    // Full App Lock Overlay
    if (isAppLocked) {
        PinKeypadDialog(
            title = "${profile.storeName} Locked",
            subtitle = "Enter your 4-digit Manager PIN to unlock",
            errorMessage = appUnlockError,
            dismissible = false,
            onPinComplete = { pin ->
                viewModel.unlockWithPin(pin) { ok ->
                    appUnlockError = if (ok) null else "Incorrect PIN. Please try again."
                }
            }
        )
    }
}
