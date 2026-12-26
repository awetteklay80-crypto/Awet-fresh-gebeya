package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditLog
import com.example.data.CartItem
import com.example.data.CatalogProduct
import com.example.data.CurrencyOption
import com.example.data.CustomerCartItem
import com.example.data.CustomerOrder
import com.example.data.CustomerProfile
import com.example.data.CustomerSecurityManager
import com.example.data.OrderStatus
import com.example.data.PaymentMethodCode
import com.example.data.PaymentMethodConfig
import com.example.data.PaymentStatus
import com.example.data.PinSecurityManager
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StoreProfile
import com.example.data.StoreRepository
import com.example.data.StoreTransaction
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.data.friendlyFirestoreMessage
import com.example.data.roundMoney
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ReportPeriod(val label: String) {
    TODAY("Today"),
    WEEK("7 Days"),
    MONTH("30 Days"),
    ALL("All Time")
}

data class DailyBarPoint(
    val label: String,
    val sales: Double,
    val cost: Double
)

data class PaymentBreakdown(
    val code: PaymentMethodCode,
    val displayName: String,
    val totalAmount: Double,
    val fees: Double,
    val count: Int
)

data class FinancialSummary(
    val grossSales: Double = 0.0,
    val restockCost: Double = 0.0,
    val refunds: Double = 0.0,
    val paymentFees: Double = 0.0,
    val grossProfit: Double = 0.0,
    val netCashFlow: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val saleOrdersCount: Int = 0,
    val unitsSold: Long = 0L,
    val paymentBreakdown: List<PaymentBreakdown> = emptyList(),
    val dailyBars: List<DailyBarPoint> = emptyList()
)

class StoreViewModel(
    private val repository: StoreRepository,
    private val pinManager: PinSecurityManager,
    private val customerSecurity: CustomerSecurityManager,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("StoreVM", "Error observing $tag", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<StoreProfile?>> =
        repository.observeProfile(currentUserId).asUiState("profile")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts(currentUserId).asUiState("products")

    val transactionsState: StateFlow<UiState<List<StoreTransaction>>> =
        repository.observeTransactions(currentUserId).asUiState("transactions")

    val paymentMethodsState: StateFlow<UiState<List<PaymentMethodConfig>>> =
        repository.observePaymentMethods(currentUserId).asUiState("payment_methods")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).asUiState("audit_logs")

    val catalogState: StateFlow<UiState<List<CatalogProduct>>> =
        repository.observeCatalog().asUiState("catalog")

    val customerProfileState: StateFlow<UiState<CustomerProfile?>> =
        repository.observeCustomerProfile(currentUserId).asUiState("customer_profile")

    val myOrdersState: StateFlow<UiState<List<CustomerOrder>>> =
        repository.observeCustomerOrders(currentUserId).asUiState("my_orders")

    val incomingOrdersState: StateFlow<UiState<List<CustomerOrder>>> =
        repository.observeIncomingOrders(currentUserId).asUiState("incoming_orders")

    val hasLocalPin: StateFlow<Boolean> =
        pinManager.hasPinFlow(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val hasTotp: StateFlow<Boolean> =
        customerSecurity.hasTotpFlow(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _customerCart = MutableStateFlow<List<CustomerCartItem>>(emptyList())
    val customerCart: StateFlow<List<CustomerCartItem>> = _customerCart.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastReceipt = MutableStateFlow<ReceiptData?>(null)
    val lastReceipt: StateFlow<ReceiptData?> = _lastReceipt.asStateFlow()

    private var adminInitStarted = false

    init {
        viewModelScope.launch {
            if (pinManager.hasPin(currentUserId)) {
                _isAppLocked.value = true
            }
        }
    }

    fun ensureAdminInitialized() {
        if (adminInitStarted) return
        adminInitStarted = true
        viewModelScope.launch {
            repository.ensureStoreInitialized(
                userId = currentUserId,
                managerName = userDisplayName,
                actorEmail = userEmail
            ).onFailure { err ->
                adminInitStarted = false
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun dismissReceipt() {
        _lastReceipt.value = null
    }

    fun showReceipt(receipt: ReceiptData) {
        _lastReceipt.value = receipt
    }

    fun lockAppNow() {
        if (hasLocalPin.value) {
            _isAppLocked.value = true
        } else {
            _feedbackMessage.value = "Set a 4-digit Manager PIN in Pay & Lock first."
        }
    }

    suspend fun verifyPin(pin: String): Boolean = pinManager.verifyPin(currentUserId, pin)

    fun unlockWithPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = pinManager.verifyPin(currentUserId, pin)
            if (ok) _isAppLocked.value = false
            onResult(ok)
        }
    }

    fun setManagerPin(pin: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                pinManager.setPin(currentUserId, pin)
                repository.setPinEnabled(
                    userId = currentUserId,
                    enabled = true,
                    actorEmail = userEmail,
                    detail = "4-digit Manager PIN configured with salted SHA-256 hash on device."
                ).onSuccess {
                    _feedbackMessage.value = "Manager PIN enabled."
                    onDone(true)
                }.onFailure { err ->
                    _feedbackMessage.value = friendlyFirestoreMessage(err)
                    onDone(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _feedbackMessage.value = e.message ?: "Failed to save PIN."
                onDone(false)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun disableManagerPin() {
        viewModelScope.launch {
            _isBusy.value = true
            pinManager.clearPin(currentUserId)
            _isAppLocked.value = false
            repository.setPinEnabled(
                userId = currentUserId,
                enabled = false,
                actorEmail = userEmail,
                detail = "Manager PIN lock removed."
            ).onSuccess {
                _feedbackMessage.value = "Manager PIN removed."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
            _isBusy.value = false
        }
    }

    // --- Cart Operations ---

    fun addToCart(product: Product) {
        if (product.stockQty <= 0L) {
            _feedbackMessage.value = "${product.name} is out of stock."
            return
        }
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = current[idx]
            if (existing.quantity >= product.stockQty) {
                _feedbackMessage.value = "Max available stock (${product.stockQty}) reached for ${product.name}."
                return
            }
            current[idx] = existing.copy(product = product, quantity = existing.quantity + 1L)
        } else {
            current.add(CartItem(product = product, quantity = 1L))
        }
        _cart.value = current
    }

    fun updateCartQty(productId: String, delta: Long) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        val existing = current[idx]
        val nextQty = existing.quantity + delta
        when {
            nextQty <= 0L -> current.removeAt(idx)
            nextQty > existing.product.stockQty -> {
                _feedbackMessage.value = "Only ${existing.product.stockQty} in stock for ${existing.product.name}."
                return
            }
            else -> current[idx] = existing.copy(quantity = nextQty)
        }
        _cart.value = current
    }

    fun removeFromCart(productId: String) {
        _cart.value = _cart.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    // --- Mutations ---

    fun saveProduct(
        editingId: String?,
        name: String,
        sku: String,
        category: ProductCategory,
        unit: String,
        costPrice: Double,
        sellPrice: Double,
        stockQty: Long,
        reorderLevel: Long,
        supplierName: String,
        productType: String = "",
        brand: String = "",
        origin: String = "",
        description: String = "",
        specifications: String = "",
        wholesalePrice: Double = 0.0,
        minOrderQty: Long = 1L,
        imageUrl: String = "",
        published: Boolean = true,
        storeName: String = "FreshMart Supermarket",
        currencySymbol: String = "Br",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (editingId == null) {
                repository.addProduct(
                    userId = currentUserId,
                    name = name,
                    sku = sku,
                    category = category,
                    unit = unit,
                    costPrice = costPrice,
                    sellPrice = sellPrice,
                    stockQty = stockQty,
                    reorderLevel = reorderLevel,
                    supplierName = supplierName,
                    productType = productType,
                    brand = brand,
                    origin = origin,
                    description = description,
                    specifications = specifications,
                    wholesalePrice = wholesalePrice,
                    minOrderQty = minOrderQty,
                    imageUrl = imageUrl,
                    published = published,
                    storeName = storeName,
                    currencySymbol = currencySymbol,
                    actorEmail = userEmail
                )
            } else {
                repository.updateProduct(
                    userId = currentUserId,
                    productId = editingId,
                    name = name,
                    sku = sku,
                    category = category,
                    unit = unit,
                    costPrice = costPrice,
                    sellPrice = sellPrice,
                    stockQty = stockQty,
                    reorderLevel = reorderLevel,
                    supplierName = supplierName,
                    productType = productType,
                    brand = brand,
                    origin = origin,
                    description = description,
                    specifications = specifications,
                    wholesalePrice = wholesalePrice,
                    minOrderQty = minOrderQty,
                    imageUrl = imageUrl,
                    published = published,
                    storeName = storeName,
                    currencySymbol = currencySymbol,
                    actorEmail = userEmail
                )
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (editingId == null) "Product added & synced to storefront." else "Product updated & synced."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    // --- Customer Storefront Cart & Orders ---

    fun addToCustomerCart(product: CatalogProduct) {
        if (!product.isActuallyAvailable) {
            _feedbackMessage.value = "${product.name} is currently out of stock."
            return
        }
        val current = _customerCart.value.toMutableList()
        if (current.isNotEmpty() && current.first().product.ownerId != product.ownerId) {
            _feedbackMessage.value = "Cart cleared for items from ${product.storeName}."
            current.clear()
        }
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = current[idx]
            if (existing.quantity >= product.stockQty) {
                _feedbackMessage.value = "Max available stock (${product.stockQty}) reached."
                return
            }
            current[idx] = existing.copy(product = product, quantity = existing.quantity + 1L)
        } else {
            current.add(CustomerCartItem(product = product, quantity = 1L))
        }
        _customerCart.value = current
        _feedbackMessage.value = "${product.name} added to cart."
    }

    fun updateCustomerCartQty(productId: String, delta: Long) {
        val current = _customerCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        val existing = current[idx]
        val next = existing.quantity + delta
        when {
            next <= 0L -> current.removeAt(idx)
            next > existing.product.stockQty -> {
                _feedbackMessage.value = "Only ${existing.product.stockQty} available."
                return
            }
            else -> current[idx] = existing.copy(quantity = next)
        }
        _customerCart.value = current
    }

    fun clearCustomerCart() {
        _customerCart.value = emptyList()
    }

    fun placeCustomerOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryLandmark: String,
        deliveryFee: Double,
        paymentMethod: PaymentMethodCode,
        paymentReference: String,
        applyWelcomeDiscount: Boolean,
        notes: String,
        onSuccess: (String) -> Unit
    ) {
        val items = _customerCart.value
        if (items.isEmpty()) {
            _feedbackMessage.value = "Add at least one available product to your cart."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.placeCustomerOrder(
                userId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                cartItems = items,
                deliveryAddress = deliveryAddress,
                deliveryLandmark = deliveryLandmark,
                deliveryFee = deliveryFee,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                applyWelcomeDiscount = applyWelcomeDiscount,
                notes = notes
            ).onSuccess { orderNo ->
                _customerCart.value = emptyList()
                _feedbackMessage.value = "Order $orderNo placed!"
                onSuccess(orderNo)
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
            _isBusy.value = false
        }
    }

    fun cancelCustomerOrder(order: CustomerOrder, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.cancelCustomerOrder(order, reason)
                .onSuccess { _feedbackMessage.value = "Order ${order.orderNumber} cancelled." }
                .onFailure { err -> _feedbackMessage.value = friendlyFirestoreMessage(err) }
            _isBusy.value = false
        }
    }

    fun updateOrderStatus(
        order: CustomerOrder,
        nextStatus: OrderStatus,
        paymentStatus: PaymentStatus,
        notes: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOrderStatus(currentUserId, order, nextStatus, paymentStatus, notes)
                .onSuccess { _feedbackMessage.value = "Order ${order.orderNumber} → ${nextStatus.label}" }
                .onFailure { err -> _feedbackMessage.value = friendlyFirestoreMessage(err) }
            _isBusy.value = false
        }
    }

    // --- Customer Registration & Real TOTP 2FA ---

    fun saveCustomerRegistration(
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
        preferredLanguageCode: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                if (password.isNotBlank()) {
                    customerSecurity.savePassword(currentUserId, password)
                }
                val totpActive = hasTotp.value
                repository.saveCustomerProfile(
                    userId = currentUserId,
                    username = username,
                    fullName = fullName,
                    phone = phone,
                    faydaIdRaw = faydaIdRaw,
                    city = city,
                    subCity = subCity,
                    woreda = woreda,
                    houseNo = houseNo,
                    landmark = landmark,
                    preferredLanguageCode = preferredLanguageCode,
                    twoFactorEnabled = totpActive
                ).onSuccess {
                    _feedbackMessage.value = "Customer profile saved. 35% Welcome Deal unlocked!"
                    onDone()
                }.onFailure { err ->
                    _feedbackMessage.value = friendlyFirestoreMessage(err)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _feedbackMessage.value = e.message ?: "Could not save registration."
            } finally {
                _isBusy.value = false
            }
        }
    }

    suspend fun generateTotpSecret(): String = customerSecurity.generateAndStageTotpSecret()

    fun buildOtpAuthUri(accountLabel: String, secret: String): String =
        customerSecurity.buildOtpAuthUri(accountLabel, secret)

    fun previewTotpCode(secret: String): String =
        customerSecurity.computeTotpCode(secret)

    fun verifyAndEnableTotp(
        secret: String,
        enteredCode: String,
        profile: CustomerProfile?,
        languageCode: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val ok = customerSecurity.verifyTotpCode(secret, enteredCode)
            if (ok) {
                customerSecurity.activateTotpSecret(currentUserId, secret)
                if (profile != null) {
                    repository.saveCustomerProfile(
                        userId = currentUserId,
                        username = profile.username,
                        fullName = profile.fullName,
                        phone = profile.phone,
                        faydaIdRaw = "",
                        city = profile.city,
                        subCity = profile.subCity,
                        woreda = profile.woreda,
                        houseNo = profile.houseNo,
                        landmark = profile.landmark,
                        preferredLanguageCode = languageCode,
                        twoFactorEnabled = true
                    )
                }
                _feedbackMessage.value = "2FA Authenticator enabled!"
            }
            onResult(ok)
        }
    }

    fun disableTotp(profile: CustomerProfile?, languageCode: String) {
        viewModelScope.launch {
            customerSecurity.disableTotp(currentUserId)
            if (profile != null) {
                repository.saveCustomerProfile(
                    userId = currentUserId,
                    username = profile.username,
                    fullName = profile.fullName,
                    phone = profile.phone,
                    faydaIdRaw = "",
                    city = profile.city,
                    subCity = profile.subCity,
                    woreda = profile.woreda,
                    houseNo = profile.houseNo,
                    landmark = profile.landmark,
                    preferredLanguageCode = languageCode,
                    twoFactorEnabled = false
                )
            }
            _feedbackMessage.value = "2FA disabled."
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteProduct(currentUserId, product, userEmail)
                .onSuccess {
                    _cart.value = _cart.value.filterNot { it.product.id == product.id }
                    _feedbackMessage.value = "${product.name} removed."
                }
                .onFailure { err -> _feedbackMessage.value = friendlyFirestoreMessage(err) }
            _isBusy.value = false
        }
    }

    fun recordRestock(
        productId: String,
        quantityAdded: Long,
        unitCost: Double,
        supplierName: String,
        paymentMethod: PaymentMethodCode,
        paymentReference: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordRestock(
                userId = currentUserId,
                productId = productId,
                quantityAdded = quantityAdded,
                unitCost = unitCost,
                supplierName = supplierName,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                notes = notes,
                actorEmail = userEmail
            ).onSuccess { ref ->
                _feedbackMessage.value = "Stock delivery recorded ($ref)."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
            _isBusy.value = false
        }
    }

    fun completeSale(
        taxRatePercent: Double,
        paymentMethod: PaymentMethodConfig,
        paymentStatus: PaymentStatus,
        paymentReference: String,
        amountTendered: Double,
        notes: String,
        storeName: String,
        currencySymbol: String,
        onSuccess: () -> Unit
    ) {
        val itemsSnapshot = _cart.value
        if (itemsSnapshot.isEmpty()) {
            _feedbackMessage.value = "Add at least one product to checkout."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.completeSale(
                userId = currentUserId,
                cartItems = itemsSnapshot,
                taxRatePercent = taxRatePercent,
                paymentMethod = paymentMethod,
                paymentStatus = paymentStatus,
                paymentReference = paymentReference,
                amountTendered = amountTendered,
                notes = notes,
                actorEmail = userEmail
            ).onSuccess { orderId ->
                val subtotal = roundMoney(itemsSnapshot.sumOf { it.lineSubtotal })
                val tax = roundMoney(subtotal * (taxRatePercent / 100.0))
                val total = roundMoney(subtotal + tax)
                val fee = roundMoney(total * (paymentMethod.feePercent / 100.0))
                val tendered = if (paymentStatus == PaymentStatus.PENDING) 0.0
                else if (paymentMethod.codeEnum == PaymentMethodCode.CASH) maxOf(amountTendered, total)
                else total
                val change = if (paymentMethod.codeEnum == PaymentMethodCode.CASH && paymentStatus == PaymentStatus.PAID) {
                    roundMoney(maxOf(0.0, tendered - total))
                } else 0.0

                _lastReceipt.value = ReceiptData(
                    storeName = storeName,
                    currencySymbol = currencySymbol,
                    orderId = orderId,
                    lines = itemsSnapshot.map {
                        ReceiptLine(it.product.name, it.quantity, it.product.sellPrice, it.lineSubtotal)
                    },
                    subtotal = subtotal,
                    taxAmount = tax,
                    feeAmount = fee,
                    totalAmount = total,
                    amountTendered = tendered,
                    changeGiven = change,
                    paymentMethodName = paymentMethod.displayName,
                    paymentStatus = paymentStatus,
                    paymentReference = paymentReference.ifBlank { orderId },
                    notes = notes
                )
                _cart.value = emptyList()
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
            _isBusy.value = false
        }
    }

    fun settlePending(tx: StoreTransaction, reference: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.settlePendingTransaction(currentUserId, tx, reference, userEmail)
                .onSuccess { _feedbackMessage.value = "Payment confirmed for ${tx.orderId}." }
                .onFailure { err -> _feedbackMessage.value = friendlyFirestoreMessage(err) }
            _isBusy.value = false
        }
    }

    fun refundTransaction(tx: StoreTransaction, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.refundTransaction(currentUserId, tx, reason, userEmail)
                .onSuccess { _feedbackMessage.value = "Refund issued and stock restored (+${tx.quantity})." }
                .onFailure { err -> _feedbackMessage.value = friendlyFirestoreMessage(err) }
            _isBusy.value = false
        }
    }

    fun savePaymentMethod(config: PaymentMethodConfig, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.savePaymentMethod(currentUserId, config, userEmail)
                .onSuccess {
                    _feedbackMessage.value = "${config.displayName} saved."
                    onSuccess()
                }
                .onFailure { err -> _feedbackMessage.value = friendlyFirestoreMessage(err) }
            _isBusy.value = false
        }
    }

    fun updateStoreSettings(
        storeName: String,
        currency: CurrencyOption,
        taxRatePercent: Double,
        defaultLowStock: Long,
        managerName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateStoreProfile(
                userId = currentUserId,
                storeName = storeName,
                currency = currency,
                taxRatePercent = taxRatePercent,
                defaultLowStock = defaultLowStock,
                managerName = managerName,
                actorEmail = userEmail
            ).onSuccess {
                _feedbackMessage.value = "Store settings saved."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err)
            }
            _isBusy.value = false
        }
    }

    companion object {
        fun computeSummary(
            transactions: List<StoreTransaction>,
            period: ReportPeriod,
            methods: List<PaymentMethodConfig>
        ): FinancialSummary {
            val cutoffMs = when (period) {
                ReportPeriod.TODAY -> startOfDayOffset(0)
                ReportPeriod.WEEK -> startOfDayOffset(-6)
                ReportPeriod.MONTH -> startOfDayOffset(-29)
                ReportPeriod.ALL -> 0L
            }
            val filtered = transactions.filter { tx ->
                val time = tx.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                time >= cutoffMs
            }

            var grossSales = 0.0
            var restockCost = 0.0
            var refunds = 0.0
            var fees = 0.0
            var profit = 0.0
            var pending = 0.0
            var unitsSold = 0L
            val saleOrderIds = mutableSetOf<String>()
            val methodTotals = mutableMapOf<PaymentMethodCode, Triple<Double, Double, Int>>()

            for (tx in filtered) {
                when (tx.typeEnum) {
                    TransactionType.SALE -> {
                        if (tx.paymentStatusEnum != PaymentStatus.REFUNDED) {
                            grossSales += tx.totalAmount
                            fees += tx.feeAmount
                            profit += tx.profitAmount
                            unitsSold += tx.quantity
                            saleOrderIds.add(tx.orderId)
                            if (tx.paymentStatusEnum == PaymentStatus.PENDING) {
                                pending += tx.totalAmount
                            }
                            val code = tx.paymentMethodEnum
                            val prev = methodTotals[code] ?: Triple(0.0, 0.0, 0)
                            methodTotals[code] = Triple(prev.first + tx.totalAmount, prev.second + tx.feeAmount, prev.third + 1)
                        }
                    }
                    TransactionType.RESTOCK -> {
                        restockCost += tx.totalAmount
                    }
                    TransactionType.REFUND -> {
                        refunds += tx.totalAmount
                    }
                }
            }

            val breakdown = PaymentMethodCode.entries.map { code ->
                val label = methods.firstOrNull { it.codeEnum == code }?.displayName ?: code.defaultDisplayName
                val agg = methodTotals[code] ?: Triple(0.0, 0.0, 0)
                PaymentBreakdown(code, label, roundMoney(agg.first), roundMoney(agg.second), agg.third)
            }.sortedByDescending { it.totalAmount }

            // Build 7-day sales vs cost bars for visual trend chart
            val bars = (-6..0).map { offset ->
                val calStart = startOfDayOffset(offset)
                val calEnd = calStart + 86_400_000L
                val dayCal = Calendar.getInstance().apply { timeInMillis = calStart }
                val dayLabel = when (dayCal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> "Mon"
                    Calendar.TUESDAY -> "Tue"
                    Calendar.WEDNESDAY -> "Wed"
                    Calendar.THURSDAY -> "Thu"
                    Calendar.FRIDAY -> "Fri"
                    Calendar.SATURDAY -> "Sat"
                    else -> "Sun"
                }
                val dayTx = transactions.filter { tx ->
                    val t = tx.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    t in calStart until calEnd
                }
                val s = dayTx.filter { it.typeEnum == TransactionType.SALE && it.paymentStatusEnum != PaymentStatus.REFUNDED }
                    .sumOf { it.totalAmount }
                val c = dayTx.filter { it.typeEnum == TransactionType.RESTOCK }.sumOf { it.totalAmount }
                DailyBarPoint(dayLabel, roundMoney(s), roundMoney(c))
            }

            return FinancialSummary(
                grossSales = roundMoney(grossSales),
                restockCost = roundMoney(restockCost),
                refunds = roundMoney(refunds),
                paymentFees = roundMoney(fees),
                grossProfit = roundMoney(profit),
                netCashFlow = roundMoney(grossSales - restockCost - refunds - fees),
                pendingAmount = roundMoney(pending),
                saleOrdersCount = saleOrderIds.size,
                unitsSold = unitsSold,
                paymentBreakdown = breakdown,
                dailyBars = bars
            )
        }

        private fun startOfDayOffset(dayOffset: Int): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.DAY_OF_YEAR, dayOffset)
            return cal.timeInMillis
        }
    }
}

data class ReceiptLine(
    val name: String,
    val qty: Long,
    val unitPrice: Double,
    val lineTotal: Double
)

data class ReceiptData(
    val storeName: String,
    val currencySymbol: String,
    val orderId: String,
    val lines: List<ReceiptLine>,
    val subtotal: Double,
    val taxAmount: Double,
    val feeAmount: Double,
    val totalAmount: Double,
    val amountTendered: Double,
    val changeGiven: Double,
    val paymentMethodName: String,
    val paymentStatus: PaymentStatus,
    val paymentReference: String,
    val notes: String
)
