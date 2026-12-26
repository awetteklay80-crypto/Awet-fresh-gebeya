package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProductCategory(val label: String) {
    PRODUCE("Produce"),
    DAIRY("Dairy"),
    BAKERY("Bakery"),
    BEVERAGES("Beverages"),
    PANTRY("Pantry"),
    SNACKS("Snacks"),
    HOUSEHOLD("Household"),
    FROZEN("Frozen"),
    PERSONAL_CARE("Personal Care"),
    ELECTRONICS("Electronics"),
    FASHION("Fashion"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class TransactionType(val label: String) {
    SALE("Sale"),
    RESTOCK("Restock"),
    REFUND("Refund");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

enum class PaymentMethodCode(
    val defaultDisplayName: String,
    val providerName: String,
    val shortBadge: String,
    val ussdCode: String,
    val isEthiopianDigital: Boolean,
    val defaultFeePercent: Double,
    val accountPlaceholder: String,
    val refPlaceholder: String,
    val defaultInstructions: String
) {
    TELEBIRR(
        defaultDisplayName = "Telebirr",
        providerName = "Ethio Telecom",
        shortBadge = "TB",
        ussdCode = "*127#",
        isEthiopianDigital = true,
        defaultFeePercent = 1.0,
        accountPlaceholder = "Merchant phone or short code",
        refPlaceholder = "Telebirr Tx ID (e.g. BL91K...)",
        defaultInstructions = "Pay via Telebirr app, QR, or dial *127#. Confirm Ethio Telecom SMS before releasing goods."
    ),
    CBE_BIRR(
        defaultDisplayName = "CBE Birr",
        providerName = "Commercial Bank of Ethiopia",
        shortBadge = "CBE",
        ussdCode = "*847#",
        isEthiopianDigital = true,
        defaultFeePercent = 0.5,
        accountPlaceholder = "CBE Birr phone or agent till",
        refPlaceholder = "CBE Birr Ref / FT number",
        defaultInstructions = "Transfer via CBE Birr app or dial *847#. Verify confirmation SMS reference."
    ),
    APOLLO(
        defaultDisplayName = "Apollo",
        providerName = "Bank of Abyssinia",
        shortBadge = "APL",
        ussdCode = "",
        isEthiopianDigital = true,
        defaultFeePercent = 0.0,
        accountPlaceholder = "Apollo phone or account #",
        refPlaceholder = "Apollo / BoA Transfer Ref",
        defaultInstructions = "Send via Bank of Abyssinia Apollo app or QR. Confirm instant credit alert."
    ),
    MPESA_ET(
        defaultDisplayName = "M-Pesa",
        providerName = "Safaricom Ethiopia",
        shortBadge = "MP",
        ussdCode = "*733#",
        isEthiopianDigital = true,
        defaultFeePercent = 1.0,
        accountPlaceholder = "M-Pesa till or 07xx number",
        refPlaceholder = "M-Pesa Receipt Code",
        defaultInstructions = "Pay via M-Pesa Ethiopia app or dial *733#. Verify Safaricom confirmation SMS."
    ),
    AWASH_BIRR(
        defaultDisplayName = "AwashBirr",
        providerName = "Awash Bank",
        shortBadge = "AW",
        ussdCode = "*901#",
        isEthiopianDigital = true,
        defaultFeePercent = 0.5,
        accountPlaceholder = "AwashBirr phone or wallet ID",
        refPlaceholder = "AwashBirr Transaction Ref",
        defaultInstructions = "Pay via AwashBirr Pro app or dial *901#. Confirm SMS receipt before handover."
    ),
    AMOLE(
        defaultDisplayName = "Amole",
        providerName = "Dashen Bank",
        shortBadge = "AM",
        ussdCode = "*996#",
        isEthiopianDigital = true,
        defaultFeePercent = 0.5,
        accountPlaceholder = "Amole merchant ID or phone",
        refPlaceholder = "Amole Approval / Ref Code",
        defaultInstructions = "Pay using Dashen Amole wallet or dial *996#. Verify payment approval code."
    ),
    CHAPA(
        defaultDisplayName = "Chapa Pay",
        providerName = "Chapa Checkout",
        shortBadge = "CH",
        ussdCode = "",
        isEthiopianDigital = true,
        defaultFeePercent = 2.5,
        accountPlaceholder = "Chapa merchant / checkout link",
        refPlaceholder = "Chapa tx_ref confirmation",
        defaultInstructions = "Collect via Chapa hosted link (Telebirr, CBE Birr, cards). Live API charging requires a backend secret key."
    ),
    CASH(
        defaultDisplayName = "Cash",
        providerName = "Store Register",
        shortBadge = "ETB",
        ussdCode = "",
        isEthiopianDigital = false,
        defaultFeePercent = 0.0,
        accountPlaceholder = "Register / Drawer label",
        refPlaceholder = "Receipt note",
        defaultInstructions = "Accept physical cash notes and verify change before closing the drawer."
    ),
    CARD(
        defaultDisplayName = "Card Terminal",
        providerName = "EthSwitch / Visa / MC",
        shortBadge = "POS",
        ussdCode = "",
        isEthiopianDigital = false,
        defaultFeePercent = 2.4,
        accountPlaceholder = "POS Terminal ID (TID)",
        refPlaceholder = "POS Approval / Auth Code",
        defaultInstructions = "Swipe, chip, or tap on store POS terminal. Record the receipt approval code."
    ),
    BANK_TRANSFER(
        defaultDisplayName = "Bank Transfer",
        providerName = "CBE / BoA / Awash / Dashen",
        shortBadge = "BNK",
        ussdCode = "",
        isEthiopianDigital = false,
        defaultFeePercent = 0.0,
        accountPlaceholder = "Bank name & Account #",
        refPlaceholder = "Bank FT / Slip Number",
        defaultInstructions = "Verify instant bank transfer FT reference against store SMS/app notification."
    );

    companion object {
        fun fromRaw(raw: String): PaymentMethodCode = when (raw) {
            "MOBILE_MONEY" -> TELEBIRR
            else -> entries.firstOrNull { it.name == raw } ?: CASH
        }

        val defaultEthiopianRails: List<PaymentMethodCode>
            get() = entries.filter { it.isEthiopianDigital }

        val standardRails: List<PaymentMethodCode>
            get() = entries.filterNot { it.isEthiopianDigital }
    }
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class AuditAction(val label: String) {
    SALE("Sale Recorded"),
    RESTOCK("Stock Received"),
    PRODUCT_ADDED("Product Added"),
    PRODUCT_UPDATED("Product Updated"),
    PRODUCT_DELETED("Product Deleted"),
    REFUND("Sale Refunded"),
    PAYMENT_CONFIG("Payment Setup"),
    SECURITY("Security Event");

    companion object {
        fun fromRaw(raw: String): AuditAction =
            entries.firstOrNull { it.name == raw } ?: SECURITY
    }
}

data class CurrencyOption(val code: String, val symbol: String, val label: String)

val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("USD", "$", "US Dollar ($)"),
    CurrencyOption("EUR", "€", "Euro (€)"),
    CurrencyOption("GBP", "£", "British Pound (£)"),
    CurrencyOption("ETB", "Br", "Ethiopian Birr (Br)"),
    CurrencyOption("KES", "KSh", "Kenyan Shilling (KSh)"),
    CurrencyOption("NGN", "₦", "Nigerian Naira (₦)"),
    CurrencyOption("ZAR", "R", "South African Rand (R)"),
    CurrencyOption("INR", "₹", "Indian Rupee (₹)"),
    CurrencyOption("AED", "AED", "UAE Dirham (AED)"),
    CurrencyOption("CAD", "C$", "Canadian Dollar (C$)")
)

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeName: String = "My Supermarket",
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val taxRatePercent: Double = 0.0,
    val defaultLowStock: Long = 10L,
    val managerName: String = "",
    val pinEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = ProductCategory.OTHER.name,
    val unit: String = "pcs",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stockQty: Long = 0L,
    val reorderLevel: Long = 10L,
    val supplierName: String = "",
    val productType: String = "",
    val brand: String = "",
    val origin: String = "",
    val description: String = "",
    val specifications: String = "",
    val wholesalePrice: Double = 0.0,
    val minOrderQty: Long = 1L,
    val imageUrl: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ProductCategory get() = ProductCategory.fromRaw(category)
    val isLowStock: Boolean get() = stockQty in 1..reorderLevel
    val isOutOfStock: Boolean get() = stockQty <= 0L
    val marginPercent: Double
        get() = if (sellPrice > 0.0) ((sellPrice - costPrice) / sellPrice) * 100.0 else 0.0
    val stockValueAtCost: Double get() = stockQty * costPrice
    val stockValueAtRetail: Double get() = stockQty * sellPrice
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Placed", 0),
    CONFIRMED("Confirmed", 1),
    PACKING("Packing", 2),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

@Keep
@IgnoreExtraProperties
data class CatalogProduct(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val storeName: String = "",
    val currencySymbol: String = "Br",
    val name: String = "",
    val sku: String = "",
    val productType: String = "",
    val category: String = ProductCategory.OTHER.name,
    val brand: String = "",
    val origin: String = "",
    val unit: String = "pcs",
    val sellPrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val minOrderQty: Long = 1L,
    val stockQty: Long = 0L,
    val available: Boolean = true,
    val imageUrl: String = "",
    val description: String = "",
    val specifications: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ProductCategory get() = ProductCategory.fromRaw(category)
    val isActuallyAvailable: Boolean get() = available && stockQty > 0L
}

@Keep
@IgnoreExtraProperties
data class CustomerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val fullName: String = "",
    val phone: String = "",
    val faydaLast4: String = "",
    val city: String = "Addis Ababa",
    val subCity: String = "",
    val woreda: String = "",
    val houseNo: String = "",
    val landmark: String = "",
    val preferredLanguage: String = "en",
    val twoFactorEnabled: Boolean = false,
    val welcomeDiscountUsed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formattedAddress: String
        get() = listOf(city, subCity, woreda.takeIf { it.isNotBlank() }?.let { "Woreda $it" }.orEmpty(), houseNo.takeIf { it.isNotBlank() }?.let { "House $it" }.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val storeOwnerId: String = "",
    val itemsSummary: String = "",
    val totalUnits: Long = 1L,
    val subtotal: Double = 0.0,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val currencySymbol: String = "Br",
    val paymentMethod: String = PaymentMethodCode.TELEBIRR.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val deliveryAddress: String = "",
    val deliveryLandmark: String = "",
    val status: String = OrderStatus.PLACED.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethodCode get() = PaymentMethodCode.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

data class CustomerCartItem(
    val product: CatalogProduct,
    val quantity: Long
) {
    val effectiveUnitPrice: Double
        get() = if (product.wholesalePrice > 0.0 && quantity >= product.minOrderQty && product.minOrderQty > 1L) {
            product.wholesalePrice
        } else {
            product.sellPrice
        }
    val lineSubtotal: Double get() = effectiveUnitPrice * quantity
}

@Keep
@IgnoreExtraProperties
data class StoreTransaction(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val type: String = TransactionType.SALE.name,
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 0L,
    val unitPrice: Double = 0.0,
    val unitCost: Double = 0.0,
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val feeAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val profitAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethodCode.CASH.name,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val paymentReference: String = "",
    val amountTendered: Double = 0.0,
    val changeGiven: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(type)
    val paymentMethodEnum: PaymentMethodCode get() = PaymentMethodCode.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class PaymentMethodConfig(
    @DocumentId val id: String = "",
    val code: String = PaymentMethodCode.CASH.name,
    val displayName: String = "",
    val enabled: Boolean = true,
    val feePercent: Double = 0.0,
    val merchantAccount: String = "",
    val instructions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val codeEnum: PaymentMethodCode get() = PaymentMethodCode.fromRaw(code)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val action: String = AuditAction.SECURITY.name,
    val title: String = "",
    val details: String = "",
    val amount: Double = 0.0,
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val actionEnum: AuditAction get() = AuditAction.fromRaw(action)
}

data class CartItem(
    val product: Product,
    val quantity: Long
) {
    val lineSubtotal: Double get() = product.sellPrice * quantity
    val lineCost: Double get() = product.costPrice * quantity
}

fun formatMoney(amount: Double, symbol: String): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val sign = if (amount < -0.004) "-" else ""
    val formatted = formatter.format(abs(amount))
    return if (symbol.length > 1 && symbol.all { it.isLetter() }) {
        "$sign$symbol $formatted"
    } else {
        "$sign$symbol$formatted"
    }
}

fun formatTimestamp(timestamp: Timestamp?, pattern: String = "MMM d, h:mm a"): String {
    val date: Date = timestamp?.toDate() ?: return "Just now"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

fun roundMoney(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0
