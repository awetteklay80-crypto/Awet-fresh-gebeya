package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PaymentMethodCode
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StoreProfile
import com.example.data.formatMoney
import com.example.ui.components.EmptyArtState
import com.example.ui.components.ProductImageThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.components.categoryIcon
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    profile: StoreProfile,
    products: List<Product>,
    isBusy: Boolean,
    initialRestockProduct: Product? = null,
    onConsumeInitialRestock: () -> Unit = {},
    onSaveProduct: (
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
        productType: String,
        brand: String,
        origin: String,
        description: String,
        specifications: String,
        wholesalePrice: Double,
        minOrderQty: Long,
        imageUrl: String,
        published: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onRecordRestock: (
        productId: String,
        qtyAdded: Long,
        unitCost: Double,
        supplier: String,
        paymentMethod: PaymentMethodCode,
        reference: String,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onRequirePin: (title: String, onVerified: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var showLowStockOnly by remember { mutableStateOf(false) }
    var showQuickAddStrip by remember { mutableStateOf(true) }

    var showProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var quickAddCategory by remember { mutableStateOf(ProductCategory.PANTRY) }
    var restockTarget by remember { mutableStateOf<Product?>(null) }
    var deleteCandidate by remember { mutableStateOf<Product?>(null) }

    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 60 }
    }

    LaunchedEffect(initialRestockProduct) {
        if (initialRestockProduct != null) {
            restockTarget = initialRestockProduct
            onConsumeInitialRestock()
        }
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory, showLowStockOnly) {
        products.filter { prod ->
            val matchesQuery = searchQuery.isBlank() ||
                prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.sku.contains(searchQuery, ignoreCase = true) ||
                prod.brand.contains(searchQuery, ignoreCase = true) ||
                prod.productType.contains(searchQuery, ignoreCase = true) ||
                prod.supplierName.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == null || prod.categoryEnum == selectedCategory
            val matchesLow = !showLowStockOnly || prod.stockQty <= prod.reorderLevel
            matchesQuery && matchesCat && matchesLow
        }
    }

    val totalUnits = remember(products) { products.sumOf { it.stockQty } }
    val lowCount = remember(products) { products.count { it.stockQty <= it.reorderLevel } }
    val retailValue = remember(products) { products.sumOf { it.stockValueAtRetail } }
    val currency = profile.currencySymbol

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Emerald Hero Summary Card
            item(key = "stock_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(colors = listOf(EmeraldPrimary, EmeraldBright)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Inventory & Stock",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = Color.White.copy(alpha = 0.20f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.CloudDone,
                                                contentDescription = "Synced to Cloud Firestore",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                "Cloud DB",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Live Cloud Firestore • Add any product type with specs & photos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                onClick = { showLowStockOnly = !showLowStockOnly },
                                shape = RoundedCornerShape(50.dp),
                                color = if (showLowStockOnly) Color.White else Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.testTag("filter_low_stock_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = "Filter low stock",
                                        tint = if (showLowStockOnly) StatusWarning else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Low ($lowCount)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (showLowStockOnly) StatusWarning else Color.White
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StockHeroStat("Products", "${products.size}", Modifier.weight(0.8f))
                            StockHeroStat("Total Units", "$totalUnits", Modifier.weight(0.9f))
                            StockHeroStat("Retail Value", formatMoney(retailValue, currency), Modifier.weight(1.3f))
                        }
                    }
                }
            }

            // Quick Add by Product Type Strip
            item(key = "quick_add_types") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Quick Add by Product Type",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        TextButton(onClick = { showQuickAddStrip = !showQuickAddStrip }) {
                            Text(if (showQuickAddStrip) "Hide" else "Show")
                            Icon(
                                if (showQuickAddStrip) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showQuickAddStrip,
                        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ProductCategory.entries, key = { "qa_${it.name}" }) { cat ->
                                val t = cat.template()
                                Surface(
                                    onClick = {
                                        editingProduct = null
                                        quickAddCategory = cat
                                        showProductSheet = true
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = t.accent.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.heightIn(min = 56.dp).testTag("quick_add_${cat.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(t.accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = cat.categoryIcon(),
                                                contentDescription = "Add ${cat.label}",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                "+ ${cat.label}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = t.accent,
                                                maxLines = 1
                                            )
                                            Text(
                                                t.suggestedTypes.first(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search & Category Filters
            item(key = "stock_search_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search name, brand, type, SKU, or supplier") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("stock_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${products.size})") }
                            )
                        }
                        items(ProductCategory.entries, key = { "fc_${it.name}" }) { cat ->
                            val count = products.count { it.categoryEnum == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                leadingIcon = {
                                    Icon(cat.categoryIcon(), contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(if (count > 0) "${cat.label} ($count)" else cat.label) }
                            )
                        }
                    }
                }
            }

            if (filteredProducts.isEmpty()) {
                item(key = "empty_stock_state") {
                    EmptyArtState(
                        title = if (products.isEmpty()) "No products in stock yet" else "No matching products",
                        subtitle = if (products.isEmpty())
                            "Pick a product type above or tap Add Product to launch your first listing with photo, pricing, and specs."
                        else
                            "Try clearing your search or category filter.",
                        actionLabel = if (products.isEmpty()) "Add Product" else "Clear Filters",
                        onAction = {
                            if (products.isEmpty()) {
                                editingProduct = null
                                quickAddCategory = ProductCategory.PANTRY
                                showProductSheet = true
                            } else {
                                searchQuery = ""
                                selectedCategory = null
                                showLowStockOnly = false
                            }
                        }
                    )
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    ProductInventoryCard(
                        product = product,
                        currency = currency,
                        onRestock = { restockTarget = product },
                        onEdit = {
                            editingProduct = product
                            quickAddCategory = product.categoryEnum
                            showProductSheet = true
                        },
                        onDelete = { deleteCandidate = product },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                        )
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            expanded = fabExpanded,
            onClick = {
                editingProduct = null
                quickAddCategory = selectedCategory ?: ProductCategory.PANTRY
                showProductSheet = true
            },
            icon = { Icon(Icons.Filled.Add, contentDescription = "Add product") },
            text = { Text("Add Product", fontWeight = FontWeight.Bold) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_product_fab")
        )
    }

    if (showProductSheet) {
        ProductEditorBottomSheet(
            initial = editingProduct,
            initialCategory = quickAddCategory,
            defaultLowStock = profile.defaultLowStock,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { showProductSheet = false },
            onSave = { name, sku, category, unit, cost, sell, qty, reorder, supplier, type, brand, origin, desc, specs, wholesale, moq, imageUrl, published ->
                onSaveProduct(
                    editingProduct?.id,
                    name, sku, category, unit, cost, sell, qty, reorder, supplier,
                    type, brand, origin, desc, specs, wholesale, moq, imageUrl, published
                ) {
                    showProductSheet = false
                }
            }
        )
    }

    restockTarget?.let { target ->
        RestockBottomSheet(
            product = target,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { restockTarget = null },
            onConfirm = { qty, unitCost, supplier, method, ref, notes ->
                onRecordRestock(target.id, qty, unitCost, supplier, method, ref, notes) {
                    restockTarget = null
                }
            }
        )
    }

    deleteCandidate?.let { prod ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete ${prod.name}?") },
            text = { Text("This removes the product from inventory. Past sales and restocks stay safely in the ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = prod
                        deleteCandidate = null
                        onRequirePin("Confirm Product Delete") {
                            onDeleteProduct(toDelete)
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_product")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StockHeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProductInventoryCard(
    product: Product,
    currency: String,
    onRestock: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val catTemplate = remember(product.categoryEnum) { product.categoryEnum.template() }
    val (badgeBg, badgeFg, badgeText) = when {
        product.isOutOfStock -> Triple(StatusErrorContainer, StatusError, "Out of Stock")
        product.isLowStock -> Triple(StatusWarningContainer, StatusWarning, "Low: ${product.stockQty} ${product.unit}")
        else -> Triple(StatusSuccessContainer, StatusSuccess, "${product.stockQty} ${product.unit}")
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = when {
            product.isOutOfStock -> BorderStroke(1.dp, StatusError.copy(alpha = 0.35f))
            product.isLowStock -> BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f))
            else -> null
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 3.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
            .clickable { expanded = !expanded }
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProductImageThumbnail(
                    imageUrl = product.imageUrl,
                    category = product.categoryEnum,
                    contentDescription = product.name,
                    dimmed = product.isOutOfStock,
                    modifier = Modifier.size(60.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = product.categoryEnum.label,
                            backgroundColor = catTemplate.accent.copy(alpha = 0.12f),
                            contentColor = catTemplate.accent
                        )
                        if (!product.published) {
                            Icon(
                                Icons.Filled.VisibilityOff,
                                contentDescription = "Hidden from shop",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        product.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        buildString {
                            append(product.productType.ifBlank { product.categoryEnum.label })
                            if (product.brand.isNotBlank()) append(" • ${product.brand}")
                            if (product.sku.isNotBlank()) append(" • ${product.sku}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPill(badgeText, badgeBg, badgeFg)
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse details" else "Expand details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Cost ${formatMoney(product.costPrice, currency)} → Sell ${formatMoney(product.sellPrice, currency)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Margin ${String.format(Locale.US, "%.1f", product.marginPercent)}% • Retail Value ${formatMoney(product.stockValueAtRetail, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (product.description.isNotBlank()) {
                            Text(product.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (product.specifications.isNotBlank()) {
                            Text(
                                "Specs: ${product.specifications}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val meta = buildString {
                            if (product.wholesalePrice > 0.0) append("Wholesale ${formatMoney(product.wholesalePrice, currency)} (MOQ ${product.minOrderQty})")
                            if (product.origin.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("Origin: ${product.origin}")
                            }
                            if (product.supplierName.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("Supplier: ${product.supplierName}")
                            }
                        }
                        if (meta.isNotBlank()) {
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (product.description.isBlank() && product.specifications.isBlank() && meta.isBlank()) {
                            Text(
                                "Tap Edit to add product specs, origin, wholesale price, and customer description.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRestock,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("restock_btn_${product.id}")
                ) {
                    Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Receive Stock")
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_btn_${product.id}")) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${product.name}")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_btn_${product.id}")) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete ${product.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestockBottomSheet(
    product: Product,
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        qty: Long, unitCost: Double, supplier: String,
        method: PaymentMethodCode, reference: String, notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qtyText by remember { mutableStateOf("10") }
    var costText by remember { mutableStateOf(if (product.costPrice > 0) product.costPrice.toString() else "") }
    var supplier by remember { mutableStateOf(product.supplierName) }
    var selectedMethod by remember { mutableStateOf(PaymentMethodCode.BANK_TRANSFER) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val qtyPreview = qtyText.toLongOrNull() ?: 0L
    val costPreview = costText.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Receive Stock Income", style = MaterialTheme.typography.headlineSmall)
            Text(
                "${product.name} • Current stock: ${product.stockQty} ${product.unit}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; error = null },
                    label = { Text("Qty Added *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("restock_qty_input")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it; error = null },
                    label = { Text("Unit Cost ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("restock_cost_input")
                )
            }

            OutlinedTextField(
                value = supplier,
                onValueChange = { supplier = it },
                label = { Text("Supplier / Distributor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Paid Supplier Via", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaymentMethodCode.entries) { code ->
                    FilterChip(
                        selected = selectedMethod == code,
                        onClick = { selectedMethod = code },
                        label = { Text(code.defaultDisplayName) }
                    )
                }
            }

            OutlinedTextField(
                value = reference,
                onValueChange = { reference = it },
                label = { Text("Invoice / Payment Ref") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Delivery Notes (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (qtyPreview > 0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "New Stock: ${product.stockQty + qtyPreview} ${product.unit}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Total: ${formatMoney(qtyPreview * costPreview, currency)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (!error.isNullOrBlank()) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val qty = qtyText.toLongOrNull()
                    val unitCost = costText.toDoubleOrNull() ?: 0.0
                    when {
                        qty == null || qty < 1L -> error = "Enter a quantity of at least 1."
                        unitCost < 0.0 -> error = "Unit cost cannot be negative."
                        else -> onConfirm(qty, unitCost, supplier, selectedMethod, reference, notes)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_restock_button")
            ) {
                Text("Confirm Stock Receipt")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
