package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.PaymentMethodCode
import com.example.data.PaymentMethodConfig
import com.example.data.PaymentStatus
import com.example.data.Product
import com.example.data.StoreProfile
import com.example.data.formatMoney
import com.example.data.roundMoney
import com.example.ui.components.EmptyArtState
import com.example.ui.components.PaymentBrandBadge
import com.example.ui.components.QrReferenceVisual
import com.example.ui.components.StatusPill
import com.example.ui.components.brandColor
import com.example.ui.components.copyToClipboard
import com.example.ui.components.dialUssdCode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    profile: StoreProfile,
    products: List<Product>,
    paymentMethods: List<PaymentMethodConfig>,
    cart: List<CartItem>,
    isBusy: Boolean,
    onAddToCart: (Product) -> Unit,
    onUpdateCartQty: (String, Long) -> Unit,
    onClearCart: () -> Unit,
    onCompleteSale: (
        paymentMethod: PaymentMethodConfig,
        paymentStatus: PaymentStatus,
        reference: String,
        amountTendered: Double,
        notes: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onGoToStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var showCheckout by remember { mutableStateOf(false) }

    val filtered = remember(products, search) {
        products.filter {
            search.isBlank() ||
                it.name.contains(search, ignoreCase = true) ||
                it.sku.contains(search, ignoreCase = true)
        }
    }
    val cartCount = remember(cart) { cart.sumOf { it.quantity } }
    val cartSubtotal = remember(cart) { roundMoney(cart.sumOf { it.lineSubtotal }) }
    val cartTax = remember(cartSubtotal, profile.taxRatePercent) {
        roundMoney(cartSubtotal * (profile.taxRatePercent / 100.0))
    }
    val cartTotal = roundMoney(cartSubtotal + cartTax)
    val currency = profile.currencySymbol

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Point of Sale", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Tap products to add to cart • Tax ${profile.taxRatePercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (cart.isNotEmpty()) {
                        TextButton(onClick = onClearCart) { Text("Clear") }
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search product or barcode/SKU") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("pos_search_input")
                )
            }

            if (filtered.isEmpty()) {
                EmptyArtState(
                    title = if (products.isEmpty()) "Add products before selling" else "No matching products",
                    subtitle = if (products.isEmpty())
                        "Your POS pulls live stock and pricing directly from your Inventory database."
                    else
                        "Try a different product name or SKU.",
                    actionLabel = if (products.isEmpty()) "Go to Stock" else "Reset Search",
                    onAction = {
                        if (products.isEmpty()) onGoToStock() else search = ""
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val inCart = cart.firstOrNull { it.product.id == prod.id }?.quantity ?: 0L
                        PosProductRow(
                            product = prod,
                            inCartQty = inCart,
                            currency = currency,
                            onAdd = { onAddToCart(prod) },
                            onDecrement = { onUpdateCartQty(prod.id, -1L) }
                        )
                    }
                }
            }
        }

        // Sticky Checkout Bar
        if (cart.isNotEmpty()) {
            Surface(
                onClick = { showCheckout = true },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(64.dp)
                    .testTag("open_checkout_bar")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$cartCount",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column {
                            Text("Checkout Cart", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${cart.size} line${if (cart.size == 1) "" else "s"} • Tap to pay",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            formatMoney(cartTotal, currency),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Icon(Icons.Filled.ShoppingCart, contentDescription = "Open checkout")
                    }
                }
            }
        }
    }

    if (showCheckout) {
        CheckoutBottomSheet(
            profile = profile,
            cart = cart,
            paymentMethods = paymentMethods.filter { it.enabled }.ifEmpty {
                listOf(
                    PaymentMethodConfig(
                        id = PaymentMethodCode.CASH.name,
                        code = PaymentMethodCode.CASH.name,
                        displayName = PaymentMethodCode.CASH.defaultDisplayName,
                        enabled = true,
                        feePercent = 0.0
                    )
                )
            },
            subtotal = cartSubtotal,
            taxAmount = cartTax,
            totalAmount = cartTotal,
            isBusy = isBusy,
            onDismiss = { showCheckout = false },
            onUpdateQty = onUpdateCartQty,
            onConfirm = { method, status, ref, tendered, notes ->
                onCompleteSale(method, status, ref, tendered, notes) {
                    showCheckout = false
                }
            }
        )
    }
}

@Composable
private fun PosProductRow(
    product: Product,
    inCartQty: Long,
    currency: String,
    onAdd: () -> Unit,
    onDecrement: () -> Unit
) {
    val outOfStock = product.stockQty <= 0L
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (outOfStock) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!outOfStock) Modifier.clickable(onClick = onAdd) else Modifier)
            .testTag("pos_item_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (outOfStock) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        formatMoney(product.sellPrice, currency),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusPill(
                        text = if (outOfStock) "Out" else "${product.stockQty} left",
                        backgroundColor = if (outOfStock) StatusErrorContainer else StatusSuccessContainer,
                        contentColor = if (outOfStock) StatusError else StatusSuccess
                    )
                }
            }

            if (inCartQty > 0L) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecrement) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        "$inCartQty",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                    }
                }
            } else {
                IconButton(
                    onClick = onAdd,
                    enabled = !outOfStock
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Add ${product.name}",
                        tint = if (outOfStock) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    profile: StoreProfile,
    cart: List<CartItem>,
    paymentMethods: List<PaymentMethodConfig>,
    subtotal: Double,
    taxAmount: Double,
    totalAmount: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUpdateQty: (String, Long) -> Unit,
    onConfirm: (
        method: PaymentMethodConfig,
        status: PaymentStatus,
        reference: String,
        tendered: Double,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMethod by remember(paymentMethods) { mutableStateOf(paymentMethods.first()) }
    var paymentStatus by remember { mutableStateOf(PaymentStatus.PAID) }
    var tenderedText by remember(totalAmount) { mutableStateOf(String.format(java.util.Locale.US, "%.2f", totalAmount)) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val currency = profile.currencySymbol
    val feeAmount = roundMoney(totalAmount * (selectedMethod.feePercent / 100.0))
    val tenderedVal = tenderedText.toDoubleOrNull() ?: 0.0
    val changeDue = if (selectedMethod.codeEnum == PaymentMethodCode.CASH && paymentStatus == PaymentStatus.PAID) {
        roundMoney(maxOf(0.0, tenderedVal - totalAmount))
    } else 0.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Complete Checkout", style = MaterialTheme.typography.headlineSmall)

            // Cart items
            cart.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.product.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${formatMoney(item.product.sellPrice, currency)} each",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUpdateQty(item.product.id, -1L) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Remove one")
                        }
                        Text("${item.quantity}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                        IconButton(onClick = { onUpdateQty(item.product.id, 1L) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Add one")
                        }
                    }
                    Text(
                        formatMoney(item.lineSubtotal, currency),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMoney(subtotal, currency), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
            }
            if (taxAmount > 0.0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tax (${profile.taxRatePercent}%)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(taxAmount, currency), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Amount Due", style = MaterialTheme.typography.titleLarge)
                Text(
                    formatMoney(totalAmount, currency),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Payment Method Platform Picker (Ethiopian digital rails + Cash/Card/Bank)
            val context = LocalContext.current
            var copiedToast by remember { mutableStateOf(false) }
            Text("Payment Method", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods, key = { it.code }) { method ->
                    val isSelected = selectedMethod.code == method.code
                    val brand = method.codeEnum.brandColor()
                    Surface(
                        onClick = {
                            selectedMethod = method
                            copiedToast = false
                            error = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) brand.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) brand else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("pay_method_${method.code}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentBrandBadge(code = method.codeEnum, sizeDp = 32)
                            Column {
                                Text(
                                    method.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) brand else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    buildString {
                                        append(method.codeEnum.providerName.split(" ").first())
                                        if (method.codeEnum.ussdCode.isNotBlank()) append(" • ${method.codeEnum.ussdCode}")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Provider Payment Slip & Quick Actions
            val accent = selectedMethod.codeEnum.brandColor()
            Card(
                colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            PaymentBrandBadge(code = selectedMethod.codeEnum, sizeDp = 34)
                            Column {
                                Text(selectedMethod.displayName, style = MaterialTheme.typography.titleSmall, color = accent)
                                Text(
                                    selectedMethod.codeEnum.providerName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            "Fee ${selectedMethod.feePercent}%\n${formatMoney(feeAmount, currency)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = accent,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }

                    if (selectedMethod.merchantAccount.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Pay To", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        selectedMethod.merchantAccount,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, selectedMethod.displayName, selectedMethod.merchantAccount)
                                        copiedToast = true
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy merchant number", tint = accent)
                                }
                            }
                        }
                        if (copiedToast) {
                            Text("Copied merchant account!", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                    }

                    if (selectedMethod.instructions.isNotBlank()) {
                        Text(
                            selectedMethod.instructions,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (selectedMethod.codeEnum.isEthiopianDigital) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QrReferenceVisual(
                                reference = "${selectedMethod.code}|${selectedMethod.merchantAccount.ifBlank { profile.storeName }}|$totalAmount",
                                modifier = Modifier.size(84.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Show QR or transfer ${formatMoney(totalAmount, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                if (selectedMethod.codeEnum.ussdCode.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { dialUssdCode(context, selectedMethod.codeEnum.ussdCode) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("dial_ussd_${selectedMethod.code}")
                                    ) {
                                        Icon(Icons.Filled.Dialpad, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Dial ${selectedMethod.codeEnum.ussdCode}", color = accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Payment Status
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = paymentStatus == PaymentStatus.PAID,
                    onClick = { paymentStatus = PaymentStatus.PAID },
                    label = { Text("Paid Now") }
                )
                FilterChip(
                    selected = paymentStatus == PaymentStatus.PENDING,
                    onClick = { paymentStatus = PaymentStatus.PENDING },
                    label = { Text("Mark Pending / Tab") }
                )
            }

            if (paymentStatus == PaymentStatus.PAID && selectedMethod.codeEnum == PaymentMethodCode.CASH) {
                OutlinedTextField(
                    value = tenderedText,
                    onValueChange = { tenderedText = it; error = null },
                    label = { Text("Cash Tendered ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cash_tendered_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(totalAmount, kotlin.math.ceil(totalAmount / 10.0) * 10.0, kotlin.math.ceil(totalAmount / 50.0) * 50.0)
                        .distinct()
                        .forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = { tenderedText = String.format(java.util.Locale.US, "%.2f", preset) },
                                label = { Text(formatMoney(preset, currency)) }
                            )
                        }
                }
                Text(
                    "Change Due: ${formatMoney(changeDue, currency)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = StatusSuccess
                )
            } else {
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text(selectedMethod.codeEnum.refPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_ref_input")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Customer / Receipt Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!error.isNullOrBlank()) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (selectedMethod.codeEnum == PaymentMethodCode.CASH &&
                        paymentStatus == PaymentStatus.PAID &&
                        tenderedVal + 0.001 < totalAmount
                    ) {
                        error = "Cash tendered must cover the total amount (${formatMoney(totalAmount, currency)})."
                        return@Button
                    }
                    onConfirm(selectedMethod, paymentStatus, reference, tenderedVal, notes)
                },
                enabled = !isBusy && cart.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("complete_sale_button")
            ) {
                Text("Complete Sale • ${formatMoney(totalAmount, currency)}")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
