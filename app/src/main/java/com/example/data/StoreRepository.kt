package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing store records.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in account changed. Please reopen the app.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun productsCol(uid: String) = userDoc(uid).collection("products")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")
    private fun paymentMethodsCol(uid: String) = userDoc(uid).collection("payment_methods")
    private fun auditLogsCol(uid: String) = userDoc(uid).collection("audit_logs")
    private fun catalogCol() = db.collection("catalog")
    private fun customersCol() = db.collection("customers")
    private fun ordersCol() = db.collection("orders")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time Streams ---

    fun observeProfile(userId: String): Flow<StoreProfile?> = flow {
        val uid = requireUserId(userId)
        val path = userDoc(uid).path
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val uid = requireUserId(userId)
        val path = productsCol(uid).path
        emitAll(
            productsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase(Locale.getDefault()) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTransactions(userId: String): Flow<List<StoreTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = transactionsCol(uid).path
        emitAll(
            transactionsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(250)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoreTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePaymentMethods(userId: String): Flow<List<PaymentMethodConfig>> = flow {
        val uid = requireUserId(userId)
        val path = paymentMethodsCol(uid).path
        emitAll(
            paymentMethodsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentMethodConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.code != "MOBILE_MONEY" }
                        .sortedBy { it.codeEnum.ordinal }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        val uid = requireUserId(userId)
        val path = auditLogsCol(uid).path
        emitAll(
            auditLogsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCatalog(): Flow<List<CatalogProduct>> = flow {
        val uid = requireUserId()
        val path = catalogCol().path
        emitAll(
            catalogCol()
                .snapshots()
                .map { snap ->
                    snap.toObjects(CatalogProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<CatalogProduct> { it.isActuallyAvailable }.thenBy { it.name.lowercase(Locale.getDefault()) })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCustomerProfile(userId: String): Flow<CustomerProfile?> = flow {
        val uid = requireUserId(userId)
        val path = customersCol().document(uid).path
        emitAll(
            customersCol().document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CustomerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId(userId)
        val path = ordersCol().path
        emitAll(
            ordersCol()
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomerOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeIncomingOrders(adminUserId: String): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId(adminUserId)
        val path = ordersCol().path
        emitAll(
            ordersCol()
                .whereEqualTo("storeOwnerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomerOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Initial Bootstrap ---

    suspend fun ensureStoreInitialized(
        userId: String,
        managerName: String,
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "users/$userId") {
        val uid = requireUserId(userId)
        val profileRef = userDoc(uid)
        val existingProfile = profileRef.get().await()
        if (!existingProfile.exists()) {
            val safeName = managerName.trim().take(80)
            val payload = mapOf(
                "userId" to uid,
                "storeName" to "Awet ገበያ",
                "currencyCode" to "ETB",
                "currencySymbol" to "Br",
                "taxRatePercent" to 15.0,
                "defaultLowStock" to 10L,
                "managerName" to safeName,
                "pinEnabled" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileRef.set(payload).await()
            writeAuditLog(
                uid = uid,
                action = AuditAction.SECURITY,
                title = "Store Workspace Created",
                details = "Isolated cloud database initialized for ${actorEmail.take(100)}.",
                amount = 0.0,
                actorEmail = actorEmail
            )
        }

        // Seed all Ethiopian digital & standard payment platforms if missing
        val methodsSnap = paymentMethodsCol(uid).get().await()
        val existingCodes = methodsSnap.documents.map { it.id }.toSet()
        for (code in PaymentMethodCode.entries) {
            if (code.name !in existingCodes) {
                val methodPayload = mapOf(
                    "code" to code.name,
                    "displayName" to code.defaultDisplayName,
                    "enabled" to true,
                    "feePercent" to code.defaultFeePercent,
                    "merchantAccount" to "",
                    "instructions" to code.defaultInstructions,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                paymentMethodsCol(uid).document(code.name).set(methodPayload).await()
            }
        }
    }

    // --- Store Settings & Security ---

    suspend fun updateStoreProfile(
        userId: String,
        storeName: String,
        currency: CurrencyOption,
        taxRatePercent: Double,
        defaultLowStock: Long,
        managerName: String,
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.UPDATE, "users/$userId") {
        val uid = requireUserId(userId)
        val cleanStore = storeName.trim()
        require(cleanStore.length in 1..80) { "Store name must be between 1 and 80 characters." }
        require(taxRatePercent in 0.0..50.0) { "Tax rate must be between 0% and 50%." }
        require(defaultLowStock in 0L..10000L) { "Default low stock must be between 0 and 10,000." }

        userDoc(uid).update(
            mapOf(
                "storeName" to cleanStore,
                "currencyCode" to currency.code,
                "currencySymbol" to currency.symbol,
                "taxRatePercent" to roundMoney(taxRatePercent),
                "defaultLowStock" to defaultLowStock,
                "managerName" to managerName.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeAuditLog(
            uid = uid,
            action = AuditAction.SECURITY,
            title = "Store Settings Updated",
            details = "$cleanStore • ${currency.code} • Tax ${roundMoney(taxRatePercent)}%",
            amount = 0.0,
            actorEmail = actorEmail
        )
    }

    suspend fun setPinEnabled(
        userId: String,
        enabled: Boolean,
        actorEmail: String,
        detail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.UPDATE, "users/$userId") {
        val uid = requireUserId(userId)
        userDoc(uid).update(
            mapOf(
                "pinEnabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLog(
            uid = uid,
            action = AuditAction.SECURITY,
            title = if (enabled) "Manager PIN Enabled" else "Manager PIN Disabled",
            details = detail.take(300),
            amount = 0.0,
            actorEmail = actorEmail
        )
    }

    // --- Payment Platforms ---

    suspend fun savePaymentMethod(
        userId: String,
        config: PaymentMethodConfig,
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(
        OperationType.UPDATE,
        "users/$userId/payment_methods/${config.code}"
    ) {
        val uid = requireUserId(userId)
        val cleanName = config.displayName.trim()
        require(cleanName.length in 1..50) { "Display name must be between 1 and 50 characters." }
        require(config.feePercent in 0.0..25.0) { "Fee percentage must be between 0% and 25%." }
        val cleanMerchant = config.merchantAccount.trim().take(100)
        val cleanInstructions = config.instructions.trim().take(240)

        val ref = paymentMethodsCol(uid).document(config.code)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "enabled" to config.enabled,
                    "feePercent" to roundMoney(config.feePercent),
                    "merchantAccount" to cleanMerchant,
                    "instructions" to cleanInstructions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "code" to config.code,
                    "displayName" to cleanName,
                    "enabled" to config.enabled,
                    "feePercent" to roundMoney(config.feePercent),
                    "merchantAccount" to cleanMerchant,
                    "instructions" to cleanInstructions,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        writeAuditLog(
            uid = uid,
            action = AuditAction.PAYMENT_CONFIG,
            title = "Payment Method Updated",
            details = "$cleanName (${if (config.enabled) "Active" else "Disabled"}, fee ${roundMoney(config.feePercent)}%)",
            amount = 0.0,
            actorEmail = actorEmail
        )
    }

    // --- Inventory / Products ---

    suspend fun addProduct(
        userId: String,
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
        storeName: String = "Awet ገበያ",
        currencySymbol: String = "Br",
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.CREATE, "users/$userId/products") {
        val uid = requireUserId(userId)
        val cleanName = name.trim()
        val cleanUnit = unit.trim().ifBlank { "pcs" }
        val cleanMoq = minOrderQty.coerceIn(1L, 100_000L)
        val cleanImage = imageUrl.trim().take(140_000)
        require(cleanName.length in 1..100) { "Product name must be between 1 and 100 characters." }
        require(cleanUnit.length in 1..24) { "Unit must be between 1 and 24 characters." }
        require(costPrice in 0.0..1_000_000.0) { "Cost price must be between 0 and 1,000,000." }
        require(sellPrice in 0.0..1_000_000.0) { "Sell price must be between 0 and 1,000,000." }
        require(wholesalePrice in 0.0..1_000_000.0) { "Wholesale price must be between 0 and 1,000,000." }
        require(stockQty in 0L..10_000_000L) { "Stock quantity must be 0 or greater." }
        require(reorderLevel in 0L..1_000_000L) { "Reorder level must be 0 or greater." }

        val docRef = productsCol(uid).document()
        docRef.set(
            mapOf(
                "name" to cleanName,
                "sku" to sku.trim().take(40),
                "category" to category.name,
                "unit" to cleanUnit,
                "costPrice" to roundMoney(costPrice),
                "sellPrice" to roundMoney(sellPrice),
                "stockQty" to stockQty,
                "reorderLevel" to reorderLevel,
                "supplierName" to supplierName.trim().take(80),
                "productType" to productType.trim().take(60),
                "brand" to brand.trim().take(60),
                "origin" to origin.trim().take(60),
                "description" to description.trim().take(1000),
                "specifications" to specifications.trim().take(1000),
                "wholesalePrice" to roundMoney(wholesalePrice),
                "minOrderQty" to cleanMoq,
                "imageUrl" to cleanImage,
                "published" to published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (published) {
            upsertCatalogProduct(
                productId = docRef.id,
                ownerId = uid,
                storeName = storeName,
                currencySymbol = currencySymbol,
                name = cleanName,
                sku = sku,
                category = category,
                unit = cleanUnit,
                sellPrice = sellPrice,
                wholesalePrice = wholesalePrice,
                minOrderQty = cleanMoq,
                stockQty = stockQty,
                productType = productType,
                brand = brand,
                origin = origin,
                imageUrl = cleanImage,
                description = description,
                specifications = specifications
            )
        }

        writeAuditLog(
            uid = uid,
            action = AuditAction.PRODUCT_ADDED,
            title = "Added $cleanName",
            details = "${category.label} • Initial stock: $stockQty $cleanUnit",
            amount = roundMoney(stockQty * costPrice),
            actorEmail = actorEmail
        )
    }

    suspend fun updateProduct(
        userId: String,
        productId: String,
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
        storeName: String = "Awet ገበያ",
        currencySymbol: String = "Br",
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.UPDATE, "users/$userId/products/$productId") {
        val uid = requireUserId(userId)
        require(productId.isNotBlank()) { "Invalid product ID." }
        val cleanName = name.trim()
        val cleanUnit = unit.trim().ifBlank { "pcs" }
        val cleanMoq = minOrderQty.coerceIn(1L, 100_000L)
        val cleanImage = imageUrl.trim().take(140_000)
        require(cleanName.length in 1..100) { "Product name must be between 1 and 100 characters." }
        require(cleanUnit.length in 1..24) { "Unit must be between 1 and 24 characters." }
        require(costPrice in 0.0..1_000_000.0) { "Cost price is out of range." }
        require(sellPrice in 0.0..1_000_000.0) { "Sell price is out of range." }
        require(wholesalePrice in 0.0..1_000_000.0) { "Wholesale price is out of range." }
        require(stockQty in 0L..10_000_000L) { "Stock quantity must be 0 or greater." }
        require(reorderLevel in 0L..1_000_000L) { "Reorder level must be 0 or greater." }

        productsCol(uid).document(productId).update(
            mapOf(
                "name" to cleanName,
                "sku" to sku.trim().take(40),
                "category" to category.name,
                "unit" to cleanUnit,
                "costPrice" to roundMoney(costPrice),
                "sellPrice" to roundMoney(sellPrice),
                "stockQty" to stockQty,
                "reorderLevel" to reorderLevel,
                "supplierName" to supplierName.trim().take(80),
                "productType" to productType.trim().take(60),
                "brand" to brand.trim().take(60),
                "origin" to origin.trim().take(60),
                "description" to description.trim().take(1000),
                "specifications" to specifications.trim().take(1000),
                "wholesalePrice" to roundMoney(wholesalePrice),
                "minOrderQty" to cleanMoq,
                "imageUrl" to cleanImage,
                "published" to published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (published) {
            upsertCatalogProduct(
                productId = productId,
                ownerId = uid,
                storeName = storeName,
                currencySymbol = currencySymbol,
                name = cleanName,
                sku = sku,
                category = category,
                unit = cleanUnit,
                sellPrice = sellPrice,
                wholesalePrice = wholesalePrice,
                minOrderQty = cleanMoq,
                stockQty = stockQty,
                productType = productType,
                brand = brand,
                origin = origin,
                imageUrl = cleanImage,
                description = description,
                specifications = specifications
            )
        } else {
            runCatching { catalogCol().document(productId).delete().await() }
        }

        writeAuditLog(
            uid = uid,
            action = AuditAction.PRODUCT_UPDATED,
            title = "Updated $cleanName",
            details = "Qty: $stockQty $cleanUnit • Sell: ${roundMoney(sellPrice)}",
            amount = 0.0,
            actorEmail = actorEmail
        )
    }

    suspend fun deleteProduct(
        userId: String,
        product: Product,
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.DELETE, "users/$userId/products/${product.id}") {
        val uid = requireUserId(userId)
        require(product.id.isNotBlank()) { "Invalid product ID." }
        productsCol(uid).document(product.id).delete().await()
        runCatching { catalogCol().document(product.id).delete().await() }
        writeAuditLog(
            uid = uid,
            action = AuditAction.PRODUCT_DELETED,
            title = "Deleted ${product.name}",
            details = "SKU: ${product.sku.ifBlank { "N/A" }} • Remaining qty was ${product.stockQty}",
            amount = 0.0,
            actorEmail = actorEmail
        )
    }

    // --- Customer Profile & Online Orders ---

    suspend fun saveCustomerProfile(
        userId: String,
        username: String,
        fullName: String,
        phone: String,
        faydaIdRaw: String,
        city: String,
        subCity: String,
        woreda: String,
        houseNo: String,
        landmark: String,
        preferredLanguageCode: String,
        twoFactorEnabled: Boolean
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "customers/$userId") {
        val uid = requireUserId(userId)
        val cleanUser = username.trim()
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanCity = city.trim()
        require(cleanUser.length in 3..40) { "Username must be 3 to 40 characters." }
        require(cleanName.length in 1..80) { "Full name is required." }
        require(cleanPhone.length in 9..20) { "Enter a valid phone number." }
        require(cleanCity.length in 1..60) { "City / Region is required." }
        val lang = if (preferredLanguageCode in listOf("en", "am", "ti")) preferredLanguageCode else "en"
        val digitsOnly = faydaIdRaw.filter { it.isDigit() }
        val ref = customersCol().document(uid)
        val existing = ref.get().await()
        val existingLast4 = existing.getString("faydaLast4").orEmpty()
        val faydaLast4 = when {
            digitsOnly.length == 16 -> digitsOnly.takeLast(4)
            digitsOnly.isEmpty() -> existingLast4
            else -> throw IllegalArgumentException("Fayda ID must be exactly 16 digits.")
        }

        if (existing.exists()) {
            val keepUsed = existing.getBoolean("welcomeDiscountUsed") ?: false
            ref.update(
                mapOf(
                    "username" to cleanUser,
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "faydaLast4" to faydaLast4,
                    "city" to cleanCity,
                    "subCity" to subCity.trim().take(60),
                    "woreda" to woreda.trim().take(40),
                    "houseNo" to houseNo.trim().take(40),
                    "landmark" to landmark.trim().take(160),
                    "preferredLanguage" to lang,
                    "twoFactorEnabled" to twoFactorEnabled,
                    "welcomeDiscountUsed" to keepUsed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "username" to cleanUser,
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "faydaLast4" to faydaLast4,
                    "city" to cleanCity,
                    "subCity" to subCity.trim().take(60),
                    "woreda" to woreda.trim().take(40),
                    "houseNo" to houseNo.trim().take(40),
                    "landmark" to landmark.trim().take(160),
                    "preferredLanguage" to lang,
                    "twoFactorEnabled" to twoFactorEnabled,
                    "welcomeDiscountUsed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun placeCustomerOrder(
        userId: String,
        customerName: String,
        customerPhone: String,
        cartItems: List<CustomerCartItem>,
        deliveryAddress: String,
        deliveryLandmark: String,
        deliveryFee: Double,
        paymentMethod: PaymentMethodCode,
        paymentReference: String,
        applyWelcomeDiscount: Boolean,
        notes: String
    ): Result<String> = runFirestoreWrite(OperationType.CREATE, "orders") {
        val uid = requireUserId(userId)
        require(cartItems.isNotEmpty()) { "Your cart is empty." }
        val cleanName = customerName.trim()
        val cleanPhone = customerPhone.trim()
        val cleanAddress = deliveryAddress.trim()
        require(cleanName.length in 1..80) { "Recipient name is required." }
        require(cleanPhone.length in 9..20) { "Valid phone number is required." }
        require(cleanAddress.length in 5..300) { "Enter a detailed delivery address (min 5 characters)." }

        val storeOwnerId = cartItems.first().product.ownerId
        val currencySymbol = cartItems.first().product.currencySymbol.ifBlank { "Br" }
        val sameOwnerItems = cartItems.filter { it.product.ownerId == storeOwnerId }
        val orderNumber = generateOrderId("WEB")
        val subtotal = roundMoney(sameOwnerItems.sumOf { it.lineSubtotal })
        val totalUnits = sameOwnerItems.sumOf { it.quantity }.coerceAtLeast(1L)

        // Check live customer profile to avoid reusing 35% Welcome Deal
        val custRef = customersCol().document(uid)
        val custSnap = custRef.get().await()
        val alreadyUsed = custSnap.getBoolean("welcomeDiscountUsed") ?: false
        val grantDiscount = applyWelcomeDiscount && custSnap.exists() && !alreadyUsed
        val discountPercent = if (grantDiscount) 35.0 else 0.0
        val discountAmount = if (grantDiscount) roundMoney(subtotal * 0.35) else 0.0
        val safeFee = roundMoney(deliveryFee.coerceIn(0.0, 100_000.0))
        val grandTotal = roundMoney((subtotal - discountAmount).coerceAtLeast(0.0) + safeFee)
        val itemsSummary = sameOwnerItems.joinToString("; ") {
            "${it.product.name.take(40)} x${it.quantity} (${roundMoney(it.effectiveUnitPrice)})"
        }.take(1200)

        ordersCol().document().set(
            mapOf(
                "orderNumber" to orderNumber,
                "customerId" to uid,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "storeOwnerId" to storeOwnerId,
                "itemsSummary" to itemsSummary,
                "totalUnits" to totalUnits,
                "subtotal" to subtotal,
                "discountPercent" to discountPercent,
                "discountAmount" to discountAmount,
                "deliveryFee" to safeFee,
                "totalAmount" to grandTotal,
                "currencySymbol" to currencySymbol.take(5),
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to if (paymentReference.isNotBlank()) PaymentStatus.PAID.name else PaymentStatus.PENDING.name,
                "paymentReference" to paymentReference.trim().ifBlank { orderNumber }.take(80),
                "deliveryAddress" to cleanAddress,
                "deliveryLandmark" to deliveryLandmark.trim().take(160),
                "status" to OrderStatus.PLACED.name,
                "notes" to notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (grantDiscount) {
            custRef.update(
                mapOf(
                    "welcomeDiscountUsed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        orderNumber
    }

    suspend fun cancelCustomerOrder(order: CustomerOrder, reason: String): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "orders/${order.id}") {
            requireUserId(order.customerId)
            require(order.statusEnum == OrderStatus.PLACED) { "Only newly placed orders can be cancelled." }
            ordersCol().document(order.id).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "notes" to reason.trim().ifBlank { "Cancelled by customer" }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateOrderStatus(
        adminUserId: String,
        order: CustomerOrder,
        nextStatus: OrderStatus,
        paymentStatus: PaymentStatus,
        notes: String
    ): Result<Unit> = runFirestoreWrite(OperationType.UPDATE, "orders/${order.id}") {
        requireUserId(adminUserId)
        require(order.storeOwnerId == adminUserId) { "Only the store admin can manage this order." }
        ordersCol().document(order.id).update(
            mapOf(
                "status" to nextStatus.name,
                "paymentStatus" to paymentStatus.name,
                "notes" to notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun upsertCatalogProduct(
        productId: String,
        ownerId: String,
        storeName: String,
        currencySymbol: String,
        name: String,
        sku: String,
        category: ProductCategory,
        unit: String,
        sellPrice: Double,
        wholesalePrice: Double,
        minOrderQty: Long,
        stockQty: Long,
        productType: String,
        brand: String,
        origin: String,
        imageUrl: String,
        description: String,
        specifications: String
    ) {
        val catRef = catalogCol().document(productId)
        val existing = catRef.get().await()
        val fields = mutableMapOf<String, Any>(
            "storeName" to storeName.trim().ifBlank { "Awet ገበያ" }.take(80),
            "currencySymbol" to currencySymbol.trim().ifBlank { "Br" }.take(5),
            "name" to name.trim().take(100),
            "sku" to sku.trim().take(40),
            "productType" to productType.trim().take(60),
            "category" to category.name,
            "brand" to brand.trim().take(60),
            "origin" to origin.trim().take(60),
            "unit" to unit.trim().ifBlank { "pcs" }.take(24),
            "sellPrice" to roundMoney(sellPrice),
            "wholesalePrice" to roundMoney(wholesalePrice),
            "minOrderQty" to minOrderQty.coerceIn(1L, 100_000L),
            "stockQty" to stockQty.coerceIn(0L, 10_000_000L),
            "available" to (stockQty > 0L),
            "imageUrl" to imageUrl.trim().take(140_000),
            "description" to description.trim().take(1000),
            "specifications" to specifications.trim().take(1000),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existing.exists()) {
            catRef.update(fields).await()
        } else {
            fields["ownerId"] = ownerId
            fields["createdAt"] = FieldValue.serverTimestamp()
            catRef.set(fields).await()
        }
    }

    // --- Atomic Stock Income (Restock) ---

    suspend fun recordRestock(
        userId: String,
        productId: String,
        quantityAdded: Long,
        unitCost: Double,
        supplierName: String,
        paymentMethod: PaymentMethodCode,
        paymentReference: String,
        notes: String,
        actorEmail: String
    ): Result<String> = runFirestoreWrite(OperationType.WRITE, "users/$userId/transactions") {
        val uid = requireUserId(userId)
        require(productId.isNotBlank()) { "Please select a product." }
        require(quantityAdded in 1L..1_000_000L) { "Incoming quantity must be at least 1." }
        require(unitCost in 0.0..1_000_000.0) { "Unit cost must be 0 or greater." }

        val orderId = generateOrderId("STK")
        val cleanSupplier = supplierName.trim().take(80)
        val totalCost = roundMoney(quantityAdded * unitCost)
        val productRef = productsCol(uid).document(productId)
        val txRef = transactionsCol(uid).document()
        val auditRef = auditLogsCol(uid).document()

        db.runTransaction { transaction ->
            val productSnap = transaction.get(productRef)
            if (!productSnap.exists()) {
                throw IllegalStateException("Product no longer exists.")
            }
            val currentQty = productSnap.getLong("stockQty") ?: 0L
            val productName = productSnap.getString("name") ?: "Item"
            val sellPrice = productSnap.getDouble("sellPrice") ?: 0.0
            val newQty = currentQty + quantityAdded

            transaction.update(
                productRef,
                mapOf(
                    "stockQty" to newQty,
                    "costPrice" to roundMoney(unitCost),
                    "supplierName" to cleanSupplier.ifBlank { productSnap.getString("supplierName").orEmpty() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            transaction.set(
                txRef,
                mapOf(
                    "orderId" to orderId,
                    "type" to TransactionType.RESTOCK.name,
                    "productId" to productId,
                    "productName" to productName.take(100),
                    "quantity" to quantityAdded,
                    "unitPrice" to roundMoney(sellPrice),
                    "unitCost" to roundMoney(unitCost),
                    "subtotal" to totalCost,
                    "taxAmount" to 0.0,
                    "feeAmount" to 0.0,
                    "totalAmount" to totalCost,
                    "profitAmount" to 0.0,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "paymentReference" to paymentReference.trim().ifBlank { orderId }.take(80),
                    "amountTendered" to totalCost,
                    "changeGiven" to 0.0,
                    "notes" to notes.trim().ifBlank {
                        if (cleanSupplier.isNotBlank()) "Supplier: $cleanSupplier" else "Incoming stock delivery"
                    }.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            transaction.set(
                auditRef,
                mapOf(
                    "action" to AuditAction.RESTOCK.name,
                    "title" to "Restocked $productName",
                    "details" to "+$quantityAdded units • Ref: $orderId • ${paymentMethod.defaultDisplayName}",
                    "amount" to -totalCost,
                    "actorEmail" to actorEmail.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        // Keep public storefront availability in sync
        syncCatalogAvailability(productId)

        orderId
    }

    // --- Atomic Multi-Item POS Checkout ---

    suspend fun completeSale(
        userId: String,
        cartItems: List<CartItem>,
        taxRatePercent: Double,
        paymentMethod: PaymentMethodConfig,
        paymentStatus: PaymentStatus,
        paymentReference: String,
        amountTendered: Double,
        notes: String,
        actorEmail: String
    ): Result<String> = runFirestoreWrite(OperationType.WRITE, "users/$userId/transactions") {
        val uid = requireUserId(userId)
        require(cartItems.isNotEmpty()) { "Cart is empty. Add at least one item." }
        require(taxRatePercent in 0.0..50.0) { "Invalid tax rate." }

        val orderId = generateOrderId("ORD")
        val cleanRef = paymentReference.trim().ifBlank { orderId }.take(80)
        val cleanNotes = notes.trim().take(300)
        val cartSubtotal = roundMoney(cartItems.sumOf { it.lineSubtotal })
        val cartTax = roundMoney(cartSubtotal * (taxRatePercent / 100.0))
        val cartGrandTotal = roundMoney(cartSubtotal + cartTax)
        val cartFee = roundMoney(cartGrandTotal * (paymentMethod.feePercent / 100.0))
        val effectiveTendered = if (paymentStatus == PaymentStatus.PENDING) 0.0
        else if (paymentMethod.codeEnum == PaymentMethodCode.CASH) roundMoney(maxOf(amountTendered, cartGrandTotal))
        else cartGrandTotal
        val effectiveChange = if (paymentMethod.codeEnum == PaymentMethodCode.CASH && paymentStatus == PaymentStatus.PAID) {
            roundMoney(maxOf(0.0, effectiveTendered - cartGrandTotal))
        } else 0.0

        val txRefs = cartItems.map { transactionsCol(uid).document() }
        val auditRef = auditLogsCol(uid).document()

        db.runTransaction { transaction ->
            // Phase 1: ALL reads before writes
            val productSnaps = cartItems.map { item ->
                val ref = productsCol(uid).document(item.product.id)
                ref to transaction.get(ref)
            }

            // Phase 2: Validate stock levels atomically
            for (i in cartItems.indices) {
                val item = cartItems[i]
                val snap = productSnaps[i].second
                if (!snap.exists()) {
                    throw IllegalStateException("${item.product.name} is no longer in inventory.")
                }
                val liveStock = snap.getLong("stockQty") ?: 0L
                if (liveStock < item.quantity) {
                    throw IllegalStateException(
                        "Insufficient stock for ${item.product.name}: $liveStock available, ${item.quantity} requested."
                    )
                }
            }

            // Phase 3: ALL writes
            var remainingTax = cartTax
            var remainingFee = cartFee
            for (i in cartItems.indices) {
                val item = cartItems[i]
                val (prodRef, snap) = productSnaps[i]
                val liveStock = snap.getLong("stockQty") ?: 0L
                val livePrice = snap.getDouble("sellPrice") ?: item.product.sellPrice
                val liveCost = snap.getDouble("costPrice") ?: item.product.costPrice
                val lineSubtotal = roundMoney(livePrice * item.quantity)
                val isLast = i == cartItems.lastIndex
                val ratio = if (cartSubtotal > 0.0) lineSubtotal / cartSubtotal else 0.0
                val lineTax = if (isLast) roundMoney(remainingTax) else roundMoney(cartTax * ratio)
                val lineFee = if (isLast) roundMoney(remainingFee) else roundMoney(cartFee * ratio)
                remainingTax -= lineTax
                remainingFee -= lineFee

                val lineTotal = roundMoney(lineSubtotal + lineTax)
                val lineProfit = roundMoney(lineSubtotal - (liveCost * item.quantity) - lineFee)

                transaction.update(
                    prodRef,
                    mapOf(
                        "stockQty" to (liveStock - item.quantity),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    txRefs[i],
                    mapOf(
                        "orderId" to orderId,
                        "type" to TransactionType.SALE.name,
                        "productId" to item.product.id,
                        "productName" to item.product.name.take(100),
                        "quantity" to item.quantity,
                        "unitPrice" to roundMoney(livePrice),
                        "unitCost" to roundMoney(liveCost),
                        "subtotal" to lineSubtotal,
                        "taxAmount" to lineTax,
                        "feeAmount" to lineFee,
                        "totalAmount" to lineTotal,
                        "profitAmount" to lineProfit,
                        "paymentMethod" to paymentMethod.code,
                        "paymentStatus" to paymentStatus.name,
                        "paymentReference" to cleanRef,
                        "amountTendered" to if (i == 0) effectiveTendered else 0.0,
                        "changeGiven" to if (i == 0) effectiveChange else 0.0,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            transaction.set(
                auditRef,
                mapOf(
                    "action" to AuditAction.SALE.name,
                    "title" to "Sale $orderId",
                    "details" to "${cartItems.sumOf { it.quantity }} items • ${paymentMethod.displayName} • ${paymentStatus.label}",
                    "amount" to cartGrandTotal,
                    "actorEmail" to actorEmail.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        cartItems.forEach { syncCatalogAvailability(it.product.id) }

        orderId
    }

    // --- Settle Pending Payment ---

    suspend fun settlePendingTransaction(
        userId: String,
        tx: StoreTransaction,
        paymentReference: String,
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.UPDATE, "users/$userId/transactions/${tx.id}") {
        val uid = requireUserId(userId)
        require(tx.id.isNotBlank()) { "Invalid transaction ID." }
        val ref = paymentReference.trim().ifBlank { tx.paymentReference.ifBlank { tx.orderId } }.take(80)
        transactionsCol(uid).document(tx.id).update(
            mapOf(
                "paymentStatus" to PaymentStatus.PAID.name,
                "paymentReference" to ref,
                "amountTendered" to tx.totalAmount,
                "changeGiven" to 0.0,
                "notes" to (tx.notes.ifBlank { "Payment confirmed" }).take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeAuditLog(
            uid = uid,
            action = AuditAction.SALE,
            title = "Payment Confirmed ${tx.orderId}",
            details = "${tx.productName} • Ref: $ref",
            amount = tx.totalAmount,
            actorEmail = actorEmail
        )
    }

    // --- Atomic Refund (restores stock + terminal locks original sale) ---

    suspend fun refundTransaction(
        userId: String,
        tx: StoreTransaction,
        reason: String,
        actorEmail: String
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "users/$userId/transactions/${tx.id}") {
        val uid = requireUserId(userId)
        require(tx.id.isNotBlank()) { "Invalid transaction ID." }
        require(tx.typeEnum == TransactionType.SALE) { "Only sales can be refunded." }
        require(tx.paymentStatusEnum != PaymentStatus.REFUNDED) { "Transaction is already refunded." }

        val origRef = transactionsCol(uid).document(tx.id)
        val prodRef = productsCol(uid).document(tx.productId)
        val refundRef = transactionsCol(uid).document()
        val auditRef = auditLogsCol(uid).document()
        val cleanReason = reason.trim().ifBlank { "Customer refund" }.take(260)

        db.runTransaction { transaction ->
            val origSnap = transaction.get(origRef)
            if (!origSnap.exists()) throw IllegalStateException("Original transaction not found.")
            if (origSnap.getString("paymentStatus") == PaymentStatus.REFUNDED.name) {
                throw IllegalStateException("Transaction has already been refunded.")
            }
            val prodSnap = transaction.get(prodRef)

            if (prodSnap.exists()) {
                val currentStock = prodSnap.getLong("stockQty") ?: 0L
                transaction.update(
                    prodRef,
                    mapOf(
                        "stockQty" to (currentStock + tx.quantity),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            transaction.update(
                origRef,
                mapOf(
                    "paymentStatus" to PaymentStatus.REFUNDED.name,
                    "notes" to "Refunded: $cleanReason".take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            transaction.set(
                refundRef,
                mapOf(
                    "orderId" to tx.orderId,
                    "type" to TransactionType.REFUND.name,
                    "productId" to tx.productId,
                    "productName" to tx.productName.take(100),
                    "quantity" to tx.quantity,
                    "unitPrice" to tx.unitPrice,
                    "unitCost" to tx.unitCost,
                    "subtotal" to tx.subtotal,
                    "taxAmount" to tx.taxAmount,
                    "feeAmount" to 0.0,
                    "totalAmount" to tx.totalAmount,
                    "profitAmount" to -tx.profitAmount,
                    "paymentMethod" to tx.paymentMethod,
                    "paymentStatus" to PaymentStatus.REFUNDED.name,
                    "paymentReference" to tx.paymentReference.take(80),
                    "amountTendered" to 0.0,
                    "changeGiven" to 0.0,
                    "notes" to cleanReason,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            transaction.set(
                auditRef,
                mapOf(
                    "action" to AuditAction.REFUND.name,
                    "title" to "Refunded ${tx.productName}",
                    "details" to "Order ${tx.orderId} • Restored +${tx.quantity} units • $cleanReason",
                    "amount" to -tx.totalAmount,
                    "actorEmail" to actorEmail.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        syncCatalogAvailability(tx.productId)
    }

    private suspend fun syncCatalogAvailability(productId: String) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            val catRef = catalogCol().document(productId)
            val catSnap = catRef.get().await()
            if (!catSnap.exists() || catSnap.getString("ownerId") != uid) return
            val prodSnap = productsCol(uid).document(productId).get().await()
            if (!prodSnap.exists()) {
                catRef.delete().await()
                return
            }
            val liveQty = prodSnap.getLong("stockQty") ?: 0L
            catRef.update(
                mapOf(
                    "stockQty" to liveQty.coerceIn(0L, 10_000_000L),
                    "available" to (liveQty > 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- Helpers ---

    private suspend fun writeAuditLog(
        uid: String,
        action: AuditAction,
        title: String,
        details: String,
        amount: Double,
        actorEmail: String
    ) {
        auditLogsCol(uid).document().set(
            mapOf(
                "action" to action.name,
                "title" to title.trim().take(100),
                "details" to details.trim().take(300),
                "amount" to roundMoney(amount),
                "actorEmail" to actorEmail.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun <T> runFirestoreWrite(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun generateOrderId(prefix: String): String {
        val datePart = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val rand = UUID.randomUUID().toString().replace("-", "").take(5).uppercase(Locale.US)
        return "$prefix-$datePart-$rand"
    }

    companion object {
        fun buildCsvReport(
            storeName: String,
            currencyCode: String,
            transactions: List<StoreTransaction>
        ): String {
            fun esc(value: String): String = "\"${value.replace("\"", "\"\"")}\""
            val header = "Date,OrderID,Type,Product,Qty,UnitPrice,Subtotal,Tax,Fee,Total,Profit,PaymentMethod,Status,Reference,Notes"
            val rows = transactions.map { tx ->
                listOf(
                    esc(formatTimestamp(tx.createdAt, "yyyy-MM-dd HH:mm")),
                    esc(tx.orderId),
                    esc(tx.type),
                    esc(tx.productName),
                    tx.quantity.toString(),
                    String.format(Locale.US, "%.2f", tx.unitPrice),
                    String.format(Locale.US, "%.2f", tx.subtotal),
                    String.format(Locale.US, "%.2f", tx.taxAmount),
                    String.format(Locale.US, "%.2f", tx.feeAmount),
                    String.format(Locale.US, "%.2f", tx.totalAmount),
                    String.format(Locale.US, "%.2f", tx.profitAmount),
                    esc(tx.paymentMethod),
                    esc(tx.paymentStatus),
                    esc(tx.paymentReference),
                    esc(tx.notes)
                ).joinToString(",")
            }
            return buildString {
                appendLine("# ${esc(storeName)} Sales & Income Report ($currencyCode)")
                appendLine(header)
                rows.forEach { appendLine(it) }
            }
        }
    }
}
