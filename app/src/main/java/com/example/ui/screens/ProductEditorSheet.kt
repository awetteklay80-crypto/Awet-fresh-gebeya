package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ImageUtils
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.formatMoney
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class CategoryTemplate(
    val suggestedUnits: List<String>,
    val suggestedTypes: List<String>,
    val specTemplate: String,
    val skuPrefix: String,
    val accent: Color
)

fun ProductCategory.template(): CategoryTemplate = when (this) {
    ProductCategory.PRODUCE -> CategoryTemplate(
        suggestedUnits = listOf("kg", "g", "bunch", "crate", "bag"),
        suggestedTypes = listOf("Fresh Vegetable", "Seasonal Fruit", "Organic Greens", "Root Crop"),
        specTemplate = "Grade: Fresh A • Harvest: Local • Storage: Cool/Dry • Shelf Life: 5-7 days",
        skuPrefix = "PRD",
        accent = Color(0xFF16A34A)
    )
    ProductCategory.DAIRY -> CategoryTemplate(
        suggestedUnits = listOf("liter", "pack", "bottle", "kg", "pcs"),
        suggestedTypes = listOf("Fresh Milk", "Yogurt", "Cheese", "Butter", "Eggs"),
        specTemplate = "Volume: 1L • Fat: Full Cream • Storage: Keep Chilled 2-4°C • Halal: Yes",
        skuPrefix = "DRY",
        accent = Color(0xFF0284C7)
    )
    ProductCategory.BAKERY -> CategoryTemplate(
        suggestedUnits = listOf("loaf", "pack", "pcs", "box", "tray"),
        suggestedTypes = listOf("Bread", "Pastry", "Cake", "Biscuits", "Traditional Injera"),
        specTemplate = "Net Weight: 500g • Baked: Daily Fresh • Ingredients: Wheat Flour • Allergens: Gluten",
        skuPrefix = "BKR",
        accent = Color(0xFFD97706)
    )
    ProductCategory.BEVERAGES -> CategoryTemplate(
        suggestedUnits = listOf("bottle", "can", "pack", "carton", "liter"),
        suggestedTypes = listOf("Soft Drink", "Mineral Water", "Juice", "Coffee", "Tea"),
        specTemplate = "Volume: 500ml • Packaging: PET Bottle • Pack Size: 12 pcs/carton • Sugar: Regular",
        skuPrefix = "BEV",
        accent = Color(0xFF0D9488)
    )
    ProductCategory.PANTRY -> CategoryTemplate(
        suggestedUnits = listOf("kg", "liter", "pack", "sack", "tin"),
        suggestedTypes = listOf("Teff / Grain", "Cooking Oil", "Pasta", "Spices", "Sugar / Salt"),
        specTemplate = "Net Weight: 1kg • Grade: Premium • Packaging: Sealed Bag • Shelf Life: 12 months",
        skuPrefix = "PNT",
        accent = Color(0xFFB45309)
    )
    ProductCategory.SNACKS -> CategoryTemplate(
        suggestedUnits = listOf("pack", "box", "pcs", "bag", "carton"),
        suggestedTypes = listOf("Chips", "Chocolate", "Nuts", "Cookies", "Energy Bar"),
        specTemplate = "Net Weight: 150g • Flavor: Classic • Pack Count: 1 • Expiry: See pack",
        skuPrefix = "SNK",
        accent = Color(0xFFEA580C)
    )
    ProductCategory.HOUSEHOLD -> CategoryTemplate(
        suggestedUnits = listOf("bottle", "pack", "pcs", "box", "roll"),
        suggestedTypes = listOf("Detergent", "Soap", "Paper Towel", "Cleaning Spray", "Kitchen Tool"),
        specTemplate = "Size: 1L • Scent: Fresh Lemon • Surface: Multi-purpose • Safe for Homes: Yes",
        skuPrefix = "HSH",
        accent = Color(0xFF4F46E5)
    )
    ProductCategory.FROZEN -> CategoryTemplate(
        suggestedUnits = listOf("kg", "pack", "box", "pcs", "bag"),
        suggestedTypes = listOf("Frozen Meat", "Fish", "Vegetables", "Ice Cream", "Ready Meal"),
        specTemplate = "Net Weight: 1kg • Storage: -18°C Freezer • Thaw: Before cooking • Halal: Yes",
        skuPrefix = "FRZ",
        accent = Color(0xFF0EA5E9)
    )
    ProductCategory.PERSONAL_CARE -> CategoryTemplate(
        suggestedUnits = listOf("bottle", "pcs", "tube", "pack", "set"),
        suggestedTypes = listOf("Shampoo", "Skin Lotion", "Toothpaste", "Perfume", "Hygiene Kit"),
        specTemplate = "Volume: 400ml • Skin Type: All • Dermatologically Tested: Yes • Expiry: 24 months",
        skuPrefix = "PRC",
        accent = Color(0xFFDB2777)
    )
    ProductCategory.ELECTRONICS -> CategoryTemplate(
        suggestedUnits = listOf("pcs", "set", "box", "unit", "pair"),
        suggestedTypes = listOf("Smartphone", "Headphones", "Charger", "Home Appliance", "LED Light"),
        specTemplate = "Model: Standard • Voltage: 220V • Color: Black • Warranty: 12 months • Box Contents: Manual + Cable",
        skuPrefix = "ELC",
        accent = Color(0xFF2563EB)
    )
    ProductCategory.FASHION -> CategoryTemplate(
        suggestedUnits = listOf("pcs", "pair", "set", "pack", "box"),
        suggestedTypes = listOf("T-Shirt", "Shoes", "Traditional Habesha", "Jacket", "Accessory"),
        specTemplate = "Material: 100% Cotton • Sizes: S / M / L / XL • Color: Assorted • Care: Machine wash cold",
        skuPrefix = "FSH",
        accent = Color(0xFF9333EA)
    )
    ProductCategory.OTHER -> CategoryTemplate(
        suggestedUnits = listOf("pcs", "pack", "box", "set", "unit"),
        suggestedTypes = listOf("General Item", "Gift Pack", "Office Supply", "Bundle"),
        specTemplate = "Dimensions: Standard • Color: Assorted • Material: Durable • Warranty: None",
        skuPrefix = "GEN",
        accent = Color(0xFF475569)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorBottomSheet(
    initial: Product?,
    initialCategory: ProductCategory = ProductCategory.PANTRY,
    defaultLowStock: Long,
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String, sku: String, category: ProductCategory, unit: String,
        cost: Double, sell: Double, qty: Long, reorder: Long, supplier: String,
        productType: String, brand: String, origin: String, description: String,
        specifications: String, wholesalePrice: Double, minOrderQty: Long,
        imageUrl: String, published: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var currentStep by remember { mutableIntStateOf(0) } // 0=Essentials, 1=Pricing & Stock, 2=Specs & Publish

    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum ?: initialCategory) }
    var unit by remember { mutableStateOf(initial?.unit ?: initialCategory.template().suggestedUnits.first()) }
    var costText by remember { mutableStateOf(if ((initial?.costPrice ?: 0.0) > 0.0) initial?.costPrice.toString() else "") }
    var sellText by remember { mutableStateOf(if ((initial?.sellPrice ?: 0.0) > 0.0) initial?.sellPrice.toString() else "") }
    var qtyText by remember { mutableStateOf(initial?.stockQty?.toString() ?: "0") }
    var reorderText by remember { mutableStateOf((initial?.reorderLevel ?: defaultLowStock).toString()) }
    var supplier by remember { mutableStateOf(initial?.supplierName.orEmpty()) }
    var productType by remember { mutableStateOf(initial?.productType.orEmpty()) }
    var brand by remember { mutableStateOf(initial?.brand.orEmpty()) }
    var origin by remember { mutableStateOf(initial?.origin.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var specifications by remember { mutableStateOf(initial?.specifications.orEmpty()) }
    var wholesaleText by remember { mutableStateOf(if ((initial?.wholesalePrice ?: 0.0) > 0.0) initial?.wholesalePrice.toString() else "") }
    var moqText by remember { mutableStateOf((initial?.minOrderQty ?: 1L).toString()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    var isCompressingPhoto by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val template = remember(category) { category.template() }
    val costVal = costText.toDoubleOrNull() ?: 0.0
    val sellVal = sellText.toDoubleOrNull() ?: 0.0
    val wholesaleVal = wholesaleText.toDoubleOrNull() ?: 0.0
    val qtyVal = qtyText.toLongOrNull() ?: 0L
    val profitPerUnit = sellVal - costVal
    val marginPct = if (sellVal > 0.0) ((profitPerUnit / sellVal) * 100.0).coerceIn(-100.0, 100.0) else 0.0
    val animatedMarginRatio by animateFloatAsState(
        targetValue = (marginPct / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "margin_progress"
    )
    val animatedStepProgress by animateFloatAsState(
        targetValue = (currentStep + 1) / 3f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "step_progress"
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isCompressingPhoto = true
        formError = null
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                ImageUtils.compressUriToDataUrl(context, uri)
            }
            isCompressingPhoto = false
            if (encoded != null) {
                imageUrl = encoded
            } else {
                formError = "Image too large or unsupported. Choose another photo or paste an HTTPS URL."
            }
        }
    }

    fun submitProduct() {
        val cost = costText.toDoubleOrNull() ?: 0.0
        val sell = sellText.toDoubleOrNull()
        val wholesale = wholesaleText.toDoubleOrNull() ?: 0.0
        val moq = (moqText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
        val qty = qtyText.toLongOrNull() ?: 0L
        val reorder = reorderText.toLongOrNull() ?: defaultLowStock
        when {
            name.trim().isEmpty() -> {
                currentStep = 0
                formError = "Enter a product name."
            }
            sell == null || sell < 0.0 -> {
                currentStep = 1
                formError = "Enter a valid selling price."
            }
            cost < 0.0 -> {
                currentStep = 1
                formError = "Cost cannot be negative."
            }
            qty < 0L -> {
                currentStep = 1
                formError = "Stock quantity cannot be negative."
            }
            else -> onSave(
                name, sku, category, unit, cost, sell, qty, reorder, supplier,
                productType, brand, origin, description, specifications, wholesale, moq,
                imageUrl, published
            )
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            // Top Editor Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(template.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = category.categoryIcon(),
                            contentDescription = category.label,
                            tint = template.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (initial == null) "Add New Product" else "Edit ${initial.name}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${category.label} • Step ${currentStep + 1} of 3",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_product_editor")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close editor")
                }
            }

            // Interactive 3-Step Tab Bar + Animated Progress
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("1. Essentials", "2. Price & Stock", "3. Specs & Live").forEachIndexed { idx, label ->
                    val selected = currentStep == idx
                    val completed = idx < currentStep || (idx == 0 && name.isNotBlank()) || (idx == 1 && sellVal > 0.0)
                    val chipBg by animateColorAsState(
                        targetValue = when {
                            selected -> MaterialTheme.colorScheme.primary
                            completed -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = tween(220),
                        label = "step_bg_$idx"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = when {
                            selected -> MaterialTheme.colorScheme.onPrimary
                            completed -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(220),
                        label = "step_fg_$idx"
                    )
                    Surface(
                        onClick = { formError = null; currentStep = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = chipBg,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_step_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = chipFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { animatedStepProgress },
                color = template.accent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            // Animated Step Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        ) { width -> if (forward) width / 3 else -width / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(160)
                            ) { width -> if (forward) -width / 4 else width / 4 } + fadeOut(tween(140)))
                    },
                    label = "editor_step_content"
                ) { step ->
                    when (step) {
                        0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Photo Picker Hero Card
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        ProductImageThumbnail(
                                            imageUrl = imageUrl,
                                            category = category,
                                            contentDescription = "Product image preview",
                                            modifier = Modifier.size(84.dp)
                                        )
                                        if (isCompressingPhoto) {
                                            Box(
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color.Black.copy(alpha = 0.45f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedButton(
                                                onClick = {
                                                    photoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                enabled = !isCompressingPhoto,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("pick_product_image_button")
                                            ) {
                                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (imageUrl.isBlank()) "Pick Photo" else "Change")
                                            }
                                            if (imageUrl.isNotBlank()) {
                                                IconButton(
                                                    onClick = { imageUrl = "" },
                                                    modifier = Modifier.testTag("clear_product_image")
                                                ) {
                                                    Icon(Icons.Filled.Clear, contentDescription = "Clear image")
                                                }
                                            }
                                        }
                                        OutlinedTextField(
                                            value = if (imageUrl.startsWith("data:image")) "Uploaded local photo" else imageUrl,
                                            onValueChange = { if (!it.startsWith("Uploaded local photo")) imageUrl = it },
                                            label = { Text("Or HTTPS Image URL") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            // Visual Multi-Category Selector
                            Text(
                                "Product Category",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(ProductCategory.entries, key = { it.name }) { cat ->
                                    val catTemplate = cat.template()
                                    val selected = category == cat
                                    val scale by animateFloatAsState(
                                        targetValue = if (selected) 1.04f else 1f,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                        label = "cat_scale_${cat.name}"
                                    )
                                    Surface(
                                        onClick = {
                                            category = cat
                                            if (initial == null && unit !in catTemplate.suggestedUnits) {
                                                unit = catTemplate.suggestedUnits.first()
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) catTemplate.accent.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) catTemplate.accent
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .scale(scale)
                                            .heightIn(min = 72.dp)
                                            .width(92.dp)
                                            .testTag("editor_cat_${cat.name}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) catTemplate.accent else catTemplate.accent.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = cat.categoryIcon(),
                                                    contentDescription = cat.label,
                                                    tint = if (selected) Color.White else catTemplate.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) catTemplate.accent else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; formError = null },
                                label = { Text("Product Name *") },
                                trailingIcon = if (name.isNotEmpty()) {
                                    { IconButton(onClick = { name = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Clear name") } }
                                } else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                            )

                            // Smart Product Type Quick Chips tailored to selected Category
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = productType,
                                    onValueChange = { productType = it },
                                    label = { Text("Product Type (tailored for ${category.label})") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(template.suggestedTypes) { suggestion ->
                                        FilterChip(
                                            selected = productType.equals(suggestion, ignoreCase = true),
                                            onClick = { productType = suggestion },
                                            label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = brand,
                                    onValueChange = { brand = it },
                                    label = { Text("Brand") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = origin,
                                    onValueChange = { origin = it },
                                    label = { Text("Origin / Country") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = sku,
                                    onValueChange = { sku = it },
                                    label = { Text("SKU / Barcode") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val suffix = (1000..9999).random()
                                        sku = "${template.skuPrefix}-$suffix"
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 52.dp).testTag("auto_sku_button")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto")
                                }
                            }
                        }

                        1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Live Profit & Margin Preview Card
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(EmeraldPrimary, EmeraldBright)
                                        )
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Text("Live Profit Preview", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        }
                                        StatusPill(
                                            text = "${String.format(Locale.US, "%.1f", marginPct)}% Margin",
                                            backgroundColor = Color.White.copy(alpha = 0.22f),
                                            contentColor = Color.White
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("Profit / Unit", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                            Text(
                                                formatMoney(profitPerUnit, currency),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (profitPerUnit >= 0) Color.White else StatusErrorContainer
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Stock Retail Value", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                            Text(
                                                formatMoney(qtyVal * sellVal, currency),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { animatedMarginRatio },
                                        color = Color.White,
                                        trackColor = Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = costText,
                                    onValueChange = { costText = it; formError = null },
                                    label = { Text("Cost ($currency)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("product_cost_input")
                                )
                                OutlinedTextField(
                                    value = sellText,
                                    onValueChange = { sellText = it; formError = null },
                                    label = { Text("Sell Price ($currency) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("product_sell_input")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = wholesaleText,
                                    onValueChange = { wholesaleText = it },
                                    label = { Text("Wholesale ($currency)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = moqText,
                                    onValueChange = { moqText = it },
                                    label = { Text("Min Order (MOQ)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Quantity with animated +/- stepper controls
                            Text(
                                if (initial == null) "Opening Stock Quantity" else "Current Stock Quantity",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        val next = (qtyVal - 1L).coerceAtLeast(0L)
                                        qtyText = next.toString()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(52.dp).testTag("qty_minus_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                                    }
                                }
                                OutlinedTextField(
                                    value = qtyText,
                                    onValueChange = { qtyText = it.filter { c -> c.isDigit() }; formError = null },
                                    label = { Text("Qty ($unit)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("product_qty_input")
                                )
                                Surface(
                                    onClick = { qtyText = (qtyVal + 1L).toString() },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(52.dp).testTag("qty_plus_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = "Increase quantity",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            // Unit Quick-Pick Chips
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = unit,
                                    onValueChange = { unit = it },
                                    label = { Text("Unit") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(template.suggestedUnits) { u ->
                                        FilterChip(
                                            selected = unit.equals(u, ignoreCase = true),
                                            onClick = { unit = u },
                                            label = { Text(u) }
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = reorderText,
                                    onValueChange = { reorderText = it.filter { c -> c.isDigit() } },
                                    label = { Text("Low Stock Alert") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = supplier,
                                    onValueChange = { supplier = it },
                                    label = { Text("Supplier (Private)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                        }

                        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Customer Description") },
                                placeholder = { Text("Highlight quality, freshness, or usage benefits...") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Full Specifications", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    TextButton(
                                        onClick = { specifications = template.specTemplate },
                                        modifier = Modifier.testTag("fill_spec_template_button")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${category.label} template")
                                    }
                                }
                                OutlinedTextField(
                                    value = specifications,
                                    onValueChange = { specifications = it },
                                    label = { Text("Weight, Size, Color, Warranty...") },
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Publish Toggle Card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (published) StatusSuccessContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (published) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = null,
                                            tint = if (published) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column {
                                            Text(
                                                "Publish to Customer Shop",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                "Customers see full specs & price (even if stock is 0).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = published,
                                        onCheckedChange = { published = it },
                                        modifier = Modifier.testTag("toggle_publish_product")
                                    )
                                }
                            }

                            // Live Customer Card Preview
                            Text(
                                "Live Customer Preview",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductImageThumbnail(
                                        imageUrl = imageUrl,
                                        category = category,
                                        contentDescription = "Preview",
                                        dimmed = qtyVal <= 0L,
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = template.accent, modifier = Modifier.size(14.dp))
                                            Text(
                                                name.ifBlank { "Product Name" },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            buildString {
                                                append(productType.ifBlank { category.label })
                                                if (brand.isNotBlank()) append(" • $brand")
                                                if (origin.isNotBlank()) append(" • $origin")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatMoney(sellVal, currency),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            StatusPill(
                                                text = if (qtyVal <= 0L) "Out of Stock" else "$qtyVal $unit left",
                                                backgroundColor = if (qtyVal <= 0L) StatusErrorContainer else StatusSuccessContainer,
                                                contentColor = if (qtyVal <= 0L) StatusError else StatusSuccess
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Inline Error Banner
            AnimatedVisibility(
                visible = !formError.isNullOrBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = formError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))

            // Sticky Step Footer Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { formError = null; currentStep -= 1 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("editor_back_step")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back")
                    }
                }
                if (currentStep < 2) {
                    Button(
                        onClick = {
                            if (currentStep == 0 && name.trim().isEmpty()) {
                                formError = "Enter a product name first."
                            } else if (currentStep == 1 && (sellText.toDoubleOrNull() == null || (sellText.toDoubleOrNull() ?: -1.0) < 0.0)) {
                                formError = "Enter a valid selling price."
                            } else {
                                formError = null
                                currentStep += 1
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("editor_next_step")
                    ) {
                        Text(if (currentStep == 0) "Next: Price & Stock" else "Next: Specs & Preview")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = { submitProduct() },
                        enabled = !isBusy && !isCompressingPhoto,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("save_product_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (initial == null) "Add & Sync to Shop" else "Save & Sync Changes")
                    }
                }
            }
        }
    }
}
