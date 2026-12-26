package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CatalogProduct
import com.example.data.CustomerCartItem
import com.example.data.CustomerProfile
import com.example.data.PaymentMethodCode
import com.example.data.ProductCategory
import com.example.data.formatMoney
import com.example.data.roundMoney
import com.example.ui.components.EmptyArtState
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.ETHIOPIAN_CITIES
import com.example.ui.components.LanguageSwitcherBar
import com.example.ui.components.PaymentBrandBadge
import com.example.ui.components.ProductImageThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.components.WOREDA_OPTIONS
import com.example.ui.components.subCitiesForCity
import com.example.ui.components.dialUssdCode
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerShopScreen(
    catalog: List<CatalogProduct>,
    customerProfile: CustomerProfile?,
    customerCart: List<CustomerCartItem>,
    language: AppLanguage,
    strings: AppStrings,
    isBusy: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSwitchToAdmin: () -> Unit,
    onGoToAccount: () -> Unit,
    onAddToCart: (CatalogProduct) -> Unit,
    onUpdateCartQty: (String, Long) -> Unit,
    onClearCart: () -> Unit,
    onPlaceOrder: (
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
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var includeUnavailable by remember { mutableStateOf(true) }
    var selectedProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }

    val welcomeEligible = customerProfile != null && !customerProfile.welcomeDiscountUsed
    val cartCount = customerCart.sumOf { it.quantity }.toInt()

    val filtered = remember(catalog, searchQuery, selectedCategory, includeUnavailable) {
        catalog.filter { item ->
            val catOk = selectedCategory == null || item.categoryEnum == selectedCategory
            val availOk = includeUnavailable || item.isActuallyAvailable
            val q = searchQuery.trim().lowercase()
            val qOk = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.brand.lowercase().contains(q) ||
                item.productType.lowercase().contains(q) ||
                item.origin.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
            catOk && availOk && qOk
        }
    }

    val rows = remember(filtered) { filtered.chunked(2) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar with mode switcher, language pills, and cart button
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.customerMode,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Browse • Specs • Online Delivery",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showCartSheet = true },
                            modifier = Modifier.testTag("open_customer_cart")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge { Text(cartCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = strings.cartTitle)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageSwitcherBar(current = language, onSelect = onSelectLanguage)
                        OutlinedButton(
                            onClick = onSwitchToAdmin,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("switch_to_admin_button")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.adminMode, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }

            // 35% Welcome Deal Banner
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0E4D2B), Color(0xFF1E7E46), Color(0xFF0F766E))
                            )
                        )
                        .clickable {
                            if (customerProfile == null) onGoToAccount()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalOffer,
                                contentDescription = "35% Welcome Deal",
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.welcomeBannerTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = when {
                                    customerProfile == null -> strings.welcomeBannerSubtitle
                                    welcomeEligible -> "Unlocked for @${customerProfile.username} — applied at checkout."
                                    else -> "Welcome discount already redeemed on your first order."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        if (customerProfile == null) {
                            StatusPill(
                                text = "Join",
                                backgroundColor = Color(0xFFFFD54F),
                                contentColor = Color(0xFF1C291F)
                            )
                        } else if (welcomeEligible) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Active",
                                tint = Color(0xFFFFD54F)
                            )
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchProducts) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("customer_search_input")
                )
            }

            // Category chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(strings.allCategories) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(ProductCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Include Unavailable toggle (defaults ON so customers always see full details of out-of-stock products)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filtered.size} items (${filtered.count { !it.isActuallyAvailable }} ${strings.outOfStock.lowercase()})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.showAllIncludingOut,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = includeUnavailable,
                            onCheckedChange = { includeUnavailable = it },
                            modifier = Modifier.testTag("toggle_include_unavailable")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyArtState(
                        title = "No products published yet",
                        subtitle = "Store Admin can add products with images, prices, wholesale MOQ, and full specs in Admin Console → Stock.",
                        actionLabel = strings.adminMode,
                        onAction = onSwitchToAdmin
                    )
                }
            } else {
                items(rows, key = { pair -> pair.joinToString("-") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { product ->
                            CatalogProductCard(
                                product = product,
                                strings = strings,
                                showWelcomeDiscount = welcomeEligible,
                                onOpenDetails = { selectedProduct = product },
                                onAddToCart = { onAddToCart(product) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Sticky floating checkout bar when cart has items
        if (cartCount > 0) {
            val cartSubtotal = customerCart.sumOf { it.lineSubtotal }
            val sym = customerCart.firstOrNull()?.product?.currencySymbol ?: "Br"
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth()
                    .clickable { showCartSheet = true }
                    .testTag("floating_cart_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$cartCount items • ${formatMoney(cartSubtotal, sym)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        text = if (welcomeEligible) "-35% →" else "Checkout →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFFD54F)
                    )
                }
            }
        }
    }

    // Full Product Detail Sheet (works for both Available AND Unavailable items!)
    selectedProduct?.let { prod ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedProduct = null },
            sheetState = sheetState
        ) {
            ProductDetailSheetContent(
                product = prod,
                strings = strings,
                welcomeEligible = welcomeEligible,
                onAddToCart = {
                    onAddToCart(prod)
                    selectedProduct = null
                },
                onClose = { selectedProduct = null }
            )
        }
    }

    // Cart & Detailed Delivery Address Checkout Sheet
    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState
        ) {
            CustomerCheckoutSheetContent(
                cartItems = customerCart,
                customerProfile = customerProfile,
                strings = strings,
                isBusy = isBusy,
                onUpdateQty = onUpdateCartQty,
                onClearCart = onClearCart,
                onGoToAccount = {
                    showCartSheet = false
                    onGoToAccount()
                },
                onSubmitOrder = { name, phone, address, landmark, fee, method, ref, applyDiscount, notes ->
                    onPlaceOrder(name, phone, address, landmark, fee, method, ref, applyDiscount, notes) {
                        showCartSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun CatalogProductCard(
    product: CatalogProduct,
    strings: AppStrings,
    showWelcomeDiscount: Boolean,
    onOpenDetails: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discounted = roundMoney(product.sellPrice * 0.65)
    Card(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            1.dp,
            if (product.isActuallyAvailable) MaterialTheme.colorScheme.outlineVariant
            else StatusError.copy(alpha = 0.35f)
        ),
        modifier = modifier.testTag("catalog_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.1f)) {
                ProductImageThumbnail(
                    imageUrl = product.imageUrl,
                    category = product.categoryEnum,
                    contentDescription = product.name,
                    dimmed = !product.isActuallyAvailable,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    if (product.isActuallyAvailable) {
                        StatusPill(
                            text = "${product.stockQty} ${product.unit}",
                            backgroundColor = StatusSuccessContainer.copy(alpha = 0.95f),
                            contentColor = StatusSuccess
                        )
                    } else {
                        StatusPill(
                            text = strings.outOfStock,
                            backgroundColor = StatusErrorContainer.copy(alpha = 0.96f),
                            contentColor = StatusError
                        )
                    }
                }
                if (showWelcomeDiscount && product.isActuallyAvailable) {
                    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                        StatusPill(
                            text = "-35%",
                            backgroundColor = Color(0xFFB45309),
                            contentColor = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            val meta = listOf(product.productType, product.brand).filter { it.isNotBlank() }.joinToString(" • ")
            Text(
                text = meta.ifBlank { product.categoryEnum.label },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatMoney(if (showWelcomeDiscount) discounted else product.sellPrice, product.currencySymbol),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (showWelcomeDiscount) {
                        Text(
                            text = formatMoney(product.sellPrice, product.currencySymbol),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (product.wholesalePrice > 0.0) {
                        Text(
                            text = "MOQ ${product.minOrderQty}: ${formatMoney(product.wholesalePrice, product.currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = { if (product.isActuallyAvailable) onAddToCart() else onOpenDetails() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (product.isActuallyAvailable) Icons.Filled.AddShoppingCart else Icons.Filled.Info,
                        contentDescription = if (product.isActuallyAvailable) strings.addToCart else strings.productDetails,
                        tint = if (product.isActuallyAvailable) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductDetailSheetContent(
    product: CatalogProduct,
    strings: AppStrings,
    welcomeEligible: Boolean,
    onAddToCart: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.productDetails, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
            }
        }

        ProductImageThumbnail(
            imageUrl = product.imageUrl,
            category = product.categoryEnum,
            contentDescription = product.name,
            dimmed = !product.isActuallyAvailable,
            modifier = Modifier.fillMaxWidth().height(210.dp)
        )

        if (!product.isActuallyAvailable) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StatusErrorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = StatusError)
                    Column {
                        Text(
                            strings.currentlyUnavailable,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = StatusError
                        )
                        Text(
                            strings.unavailableNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError
                        )
                    }
                }
            }
        }

        Text(product.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                product.storeName.ifBlank { "FreshMart Supermarket" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            StatusPill(
                text = if (product.isActuallyAvailable) "${strings.inStock}: ${product.stockQty} ${product.unit}" else "${strings.outOfStock} (0)",
                backgroundColor = if (product.isActuallyAvailable) StatusSuccessContainer else StatusErrorContainer,
                contentColor = if (product.isActuallyAvailable) StatusSuccess else StatusError
            )
        }

        // Price block
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = formatMoney(if (welcomeEligible) roundMoney(product.sellPrice * 0.65) else product.sellPrice, product.currencySymbol),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.primary
            )
            if (welcomeEligible) {
                Text(
                    text = formatMoney(product.sellPrice, product.currencySymbol),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Full Alibaba/AliExpress style specification table
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SpecRow(strings.productType, product.productType.ifBlank { product.categoryEnum.label })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpecRow(strings.brand, product.brand.ifBlank { "Store Standard" })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpecRow(strings.origin, product.origin.ifBlank { "Ethiopia / Local" })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpecRow("SKU", product.sku.ifBlank { "—" })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpecRow(strings.availability, "${product.stockQty} ${product.unit}")
                if (product.wholesalePrice > 0.0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SpecRow(
                        strings.wholesaleMoq,
                        "${formatMoney(product.wholesalePrice, product.currencySymbol)} (min ${product.minOrderQty} ${product.unit})"
                    )
                }
            }
        }

        if (product.description.isNotBlank()) {
            Text("Description", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(product.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (product.specifications.isNotBlank()) {
            Text(strings.specifications, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    product.specifications,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onAddToCart,
            enabled = product.isActuallyAvailable,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("detail_add_to_cart")
        ) {
            Icon(
                if (product.isActuallyAvailable) Icons.Filled.AddShoppingCart else Icons.Filled.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(if (product.isActuallyAvailable) strings.addToCart else strings.currentlyUnavailable)
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CustomerCheckoutSheetContent(
    cartItems: List<CustomerCartItem>,
    customerProfile: CustomerProfile?,
    strings: AppStrings,
    isBusy: Boolean,
    onUpdateQty: (String, Long) -> Unit,
    onClearCart: () -> Unit,
    onGoToAccount: () -> Unit,
    onSubmitOrder: (
        name: String,
        phone: String,
        address: String,
        landmark: String,
        deliveryFee: Double,
        method: PaymentMethodCode,
        ref: String,
        applyWelcome: Boolean,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember(customerProfile) { mutableStateOf(customerProfile?.fullName.orEmpty()) }
    var phone by remember(customerProfile) { mutableStateOf(customerProfile?.phone.orEmpty()) }
    var city by remember(customerProfile) { mutableStateOf(customerProfile?.city ?: "Addis Ababa") }
    var subCity by remember(customerProfile) { mutableStateOf(customerProfile?.subCity.orEmpty()) }
    var woreda by remember(customerProfile) { mutableStateOf(customerProfile?.woreda.orEmpty()) }
    var houseNo by remember(customerProfile) { mutableStateOf(customerProfile?.houseNo.orEmpty()) }
    var landmark by remember(customerProfile) { mutableStateOf(customerProfile?.landmark.orEmpty()) }
    var selectedPayment by remember { mutableStateOf(PaymentMethodCode.TELEBIRR) }
    var paymentRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val sym = cartItems.firstOrNull()?.product?.currencySymbol ?: "Br"
    val subtotal = roundMoney(cartItems.sumOf { it.lineSubtotal })
    val welcomeEligible = customerProfile != null && !customerProfile.welcomeDiscountUsed
    val discount = if (welcomeEligible) roundMoney(subtotal * 0.35) else 0.0
    val deliveryFee = if (cartItems.isEmpty()) 0.0 else 100.0
    val grandTotal = roundMoney((subtotal - discount).coerceAtLeast(0.0) + deliveryFee)
    val composedAddress = listOf(city.trim(), subCity.trim(), woreda.trim().takeIf { it.isNotBlank() }?.let { "Woreda $it" }.orEmpty(), houseNo.trim().takeIf { it.isNotBlank() }?.let { "House $it" }.orEmpty())
        .filter { it.isNotBlank() }
        .joinToString(", ")

    val canSubmit = cartItems.isNotEmpty() &&
        fullName.isNotBlank() &&
        phone.trim().length >= 9 &&
        composedAddress.length >= 5 &&
        !isBusy

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.cartTitle, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            if (cartItems.isNotEmpty()) {
                TextButton(onClick = onClearCart) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear")
                }
            }
        }

        if (cartItems.isEmpty()) {
            Text("Your cart is empty. Browse products and tap + to add available items.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return
        }

        // Cart lines
        cartItems.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProductImageThumbnail(
                    imageUrl = item.product.imageUrl,
                    category = item.product.categoryEnum,
                    contentDescription = item.product.name,
                    modifier = Modifier.size(48.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.product.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${formatMoney(item.effectiveUnitPrice, sym)} × ${item.quantity}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onUpdateQty(item.product.id, -1) }) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                }
                Text(item.quantity.toString(), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                IconButton(onClick = { onUpdateQty(item.product.id, 1) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                }
            }
        }

        if (customerProfile == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth().clickable { onGoToAccount() }
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Register in Account first to unlock 35% OFF this order!",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    Text("Register →", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(strings.deliveryAddressTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        }

        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(strings.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("checkout_name"))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phoneNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("checkout_phone"))
        val checkoutSubCities = remember(city) { subCitiesForCity(city) }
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
                modifier = Modifier.weight(1f).testTag("checkout_city")
            )
            DropdownSelectorField(
                value = subCity,
                options = checkoutSubCities,
                label = strings.subCity,
                onValueSelected = { subCity = it },
                modifier = Modifier.weight(1f).testTag("checkout_sub_city")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownSelectorField(
                value = woreda,
                options = WOREDA_OPTIONS,
                label = strings.woreda,
                onValueSelected = { woreda = it },
                modifier = Modifier.weight(1f).testTag("checkout_woreda")
            )
            OutlinedTextField(
                value = houseNo,
                onValueChange = { houseNo = it },
                label = { Text(strings.houseNo) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("checkout_house_no")
            )
        }
        OutlinedTextField(
            value = landmark,
            onValueChange = { landmark = it },
            label = { Text(strings.landmark) },
            supportingText = { Text("Optional") },
            modifier = Modifier.fillMaxWidth().testTag("checkout_landmark")
        )

        HorizontalDivider()
        Text(strings.paymentMethod, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PaymentMethodCode.defaultEthiopianRails + PaymentMethodCode.CASH) { method ->
                val selected = selectedPayment == method
                FilterChip(
                    selected = selected,
                    onClick = { selectedPayment = method },
                    leadingIcon = { PaymentBrandBadge(method, sizeDp = 24) },
                    label = { Text(method.defaultDisplayName) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        if (selectedPayment.ussdCode.isNotBlank()) {
            OutlinedButton(
                onClick = { dialUssdCode(context, selectedPayment.ussdCode) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Dial ${selectedPayment.defaultDisplayName} (${selectedPayment.ussdCode})")
            }
        }
        OutlinedTextField(
            value = paymentRef,
            onValueChange = { paymentRef = it },
            label = { Text(selectedPayment.refPlaceholder) },
            supportingText = { Text("Enter SMS transaction ID after paying, or leave blank for Pending verification.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("checkout_payment_ref")
        )
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Delivery notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        // Totals summary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SpecRow("Subtotal", formatMoney(subtotal, sym))
                if (welcomeEligible) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.welcomeDiscountLabel, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = StatusSuccess)
                        Text("-${formatMoney(discount, sym)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily), color = StatusSuccess)
                    }
                }
                SpecRow(strings.deliveryFee, formatMoney(deliveryFee, sym))
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        formatMoney(grandTotal, sym),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Button(
            onClick = {
                onSubmitOrder(
                    fullName.trim(),
                    phone.trim(),
                    composedAddress,
                    landmark.trim(),
                    deliveryFee,
                    selectedPayment,
                    paymentRef.trim(),
                    welcomeEligible,
                    notes.trim()
                )
            },
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("place_order_button")
        ) {
            Text(if (isBusy) "Placing Order..." else "${strings.placeOrder} • ${formatMoney(grandTotal, sym)}")
        }
    }
}
