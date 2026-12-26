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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PaymentMethodConfig
import com.example.data.Product
import com.example.data.StoreProfile
import com.example.data.StoreTransaction
import com.example.data.TransactionType
import com.example.data.formatMoney
import com.example.data.formatTimestamp
import com.example.ui.ReportPeriod
import com.example.ui.StoreViewModel
import com.example.ui.components.AdminAvatarCircle
import com.example.ui.components.EmptyArtState
import com.example.ui.components.PaymentBrandBadge
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.brandColor
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@Composable
fun DashboardScreen(
    profile: StoreProfile,
    products: List<Product>,
    transactions: List<StoreTransaction>,
    paymentMethods: List<PaymentMethodConfig>,
    hasPin: Boolean,
    onNavigateToPos: () -> Unit,
    onNavigateToStock: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToPayLock: () -> Unit,
    onLockApp: () -> Unit,
    onQuickRestock: (Product) -> Unit,
    adminPhotoDataUrl: String = "",
    googlePhotoUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val todaySummary = remember(transactions, paymentMethods) {
        StoreViewModel.computeSummary(transactions, ReportPeriod.TODAY, paymentMethods)
    }
    val allSummary = remember(transactions, paymentMethods) {
        StoreViewModel.computeSummary(transactions, ReportPeriod.ALL, paymentMethods)
    }
    val lowStockProducts = remember(products) {
        products.filter { it.stockQty <= it.reorderLevel }.sortedBy { it.stockQty }
    }
    val inventoryRetailValue = remember(products) { products.sumOf { it.stockValueAtRetail } }
    val inventoryCostValue = remember(products) { products.sumOf { it.stockValueAtCost } }
    val totalUnits = remember(products) { products.sumOf { it.stockQty } }
    val currency = profile.currencySymbol

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Emerald Gradient Dashboard Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EmeraldPrimary, EmeraldBright)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateToPayLock() }
                                .testTag("dashboard_admin_avatar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AdminAvatarCircle(
                                customPhotoDataUrl = adminPhotoDataUrl,
                                googlePhotoUrl = googlePhotoUrl,
                                displayName = profile.managerName.ifBlank { profile.storeName },
                                sizeDp = 44
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.storeName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Encrypted Cloud • ${paymentMethods.count { it.enabled }} Pay Channels",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                        Surface(
                            onClick = { if (hasPin) onLockApp() else onNavigateToPayLock() },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.testTag("dashboard_security_chip")
                        ) {
                            IconButton(onClick = { if (hasPin) onLockApp() else onNavigateToPayLock() }) {
                                Icon(
                                    imageVector = if (hasPin) Icons.Filled.Lock else Icons.Filled.Shield,
                                    contentDescription = if (hasPin) "Lock app" else "Security settings",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Today's Gross Sales",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatMoney(todaySummary.grossSales, currency),
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color.White
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMiniStat(
                            label = "Net Profit",
                            value = formatMoney(todaySummary.grossProfit, currency),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniStat(
                            label = "Restock Spend",
                            value = formatMoney(todaySummary.restockCost, currency),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniStat(
                            label = "Orders",
                            value = "${todaySummary.saleOrdersCount}",
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.PointOfSale,
                    label = "New Sale",
                    tint = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onNavigateToPos,
                    testTag = "quick_new_sale",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.AddBox,
                    label = "Add Stock",
                    tint = MaterialTheme.colorScheme.secondary,
                    bg = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = onNavigateToStock,
                    testTag = "quick_add_stock",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.CreditCard,
                    label = "Payments",
                    tint = MaterialTheme.colorScheme.tertiary,
                    bg = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onNavigateToPayLock,
                    testTag = "quick_payments",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Inventory Valuation Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Stock Value (Retail)",
                    value = formatMoney(inventoryRetailValue, currency),
                    subtitle = "$totalUnits units • Cost ${formatMoney(inventoryCostValue, currency)}",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "All-Time Net Flow",
                    value = formatMoney(allSummary.netCashFlow, currency),
                    subtitle = "Fees ${formatMoney(allSummary.paymentFees, currency)}",
                    valueColor = if (allSummary.netCashFlow >= 0) StatusSuccess else StatusError,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Low Stock Alert Strip
        if (lowStockProducts.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusWarningContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                            Text(
                                "${lowStockProducts.size} item${if (lowStockProducts.size == 1) "" else "s"} low or out of stock",
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusWarning
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        lowStockProducts.take(3).forEach { prod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onQuickRestock(prod) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    prod.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "${prod.stockQty} ${prod.unit}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (prod.isOutOfStock) StatusError else StatusWarning
                                    )
                                    Icon(
                                        Icons.Filled.LocalShipping,
                                        contentDescription = "Restock ${prod.name}",
                                        tint = StatusWarning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Payment Method Revenue Breakdown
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
                        Text("Payment Channels (All Time)", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onNavigateToReports) {
                            Text("Reports")
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                    val totalAll = allSummary.paymentBreakdown.sumOf { it.totalAmount }.coerceAtLeast(0.01)
                    val shownChannels = allSummary.paymentBreakdown
                        .filter { it.totalAmount > 0.0 }
                        .ifEmpty { allSummary.paymentBreakdown.take(5) }
                    shownChannels.forEach { item ->
                        val ratio = (item.totalAmount / totalAll).toFloat().coerceIn(0f, 1f)
                        val accent = item.code.brandColor()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PaymentBrandBadge(code = item.code, sizeDp = 30)
                                    Column {
                                        Text(item.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(item.code.providerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    formatMoney(item.totalAmount, currency),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Activity", style = MaterialTheme.typography.titleMedium)
                if (transactions.isNotEmpty()) {
                    TextButton(onClick = onNavigateToReports) { Text("View Ledger") }
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EmptyArtState(
                        title = if (products.isEmpty()) "Start your supermarket catalog" else "No sales or deliveries yet",
                        subtitle = if (products.isEmpty())
                            "Add your first products in Stock, then record incoming deliveries and checkout sales."
                        else
                            "Ring up your first customer sale in POS or log incoming stock to see live income metrics.",
                        actionLabel = if (products.isEmpty()) "Add First Product" else "Open POS",
                        onAction = if (products.isEmpty()) onNavigateToStock else onNavigateToPos
                    )
                }
            }
        } else {
            items(transactions.take(6), key = { it.id }) { tx ->
                TransactionRowCard(tx = tx, currency = currency)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.14f))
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
            style = MaterialTheme.typography.labelLarge.copy(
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
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.height(82.dp).testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: StoreTransaction,
    currency: String,
    onClick: (() -> Unit)? = null
) {
    val (icon, bg, fg, prefix) = when (tx.typeEnum) {
        TransactionType.SALE -> Quad(Icons.Filled.ArrowUpward, StatusSuccessContainer, StatusSuccess, "+")
        TransactionType.RESTOCK -> Quad(Icons.Filled.ArrowDownward, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, "-")
        TransactionType.REFUND -> Quad(Icons.Filled.Refresh, StatusErrorContainer, StatusError, "-")
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = tx.typeEnum.label, tint = fg, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tx.productName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${tx.typeEnum.label} • ${tx.quantity} units • ${tx.paymentMethodEnum.defaultDisplayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${tx.orderId} • ${formatTimestamp(tx.createdAt)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "$prefix${formatMoney(tx.totalAmount, currency)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = fg
                )
                PaymentStatusPill(tx.paymentStatusEnum)
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
