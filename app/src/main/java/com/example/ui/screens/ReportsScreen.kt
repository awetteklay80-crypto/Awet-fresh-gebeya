package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import com.example.data.CustomerOrder
import com.example.data.OrderStatus
import com.example.data.PaymentMethodConfig
import com.example.data.PaymentStatus
import com.example.data.StoreProfile
import com.example.data.StoreRepository
import com.example.data.StoreTransaction
import com.example.data.TransactionType
import com.example.data.formatMoney
import com.example.data.formatTimestamp
import com.example.ui.DailyBarPoint
import com.example.ui.ReceiptData
import com.example.ui.ReceiptLine
import com.example.ui.ReportPeriod
import com.example.ui.StoreViewModel
import com.example.ui.components.EmptyArtState
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PaymentBrandBadge
import com.example.ui.components.PaymentStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

private enum class LedgerFilter(val label: String) {
    ALL("All"),
    SALES("Sales"),
    RESTOCKS("Restocks"),
    REFUNDS("Refunds"),
    PENDING("Pending")
}

@Composable
fun ReportsScreen(
    profile: StoreProfile,
    transactions: List<StoreTransaction>,
    incomingOrders: List<CustomerOrder> = emptyList(),
    paymentMethods: List<PaymentMethodConfig>,
    onSettlePending: (StoreTransaction, String) -> Unit,
    onRefundSale: (StoreTransaction, String) -> Unit,
    onUpdateOrderStatus: (CustomerOrder, OrderStatus, PaymentStatus, String) -> Unit = { _, _, _, _ -> },
    onShowReceipt: (ReceiptData) -> Unit,
    onRequirePin: (title: String, onVerified: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showOrdersTab by remember { mutableStateOf(false) }
    var period by remember { mutableStateOf(ReportPeriod.WEEK) }
    var ledgerFilter by remember { mutableStateOf(LedgerFilter.ALL) }
    var selectedTx by remember { mutableStateOf<StoreTransaction?>(null) }
    var refundTarget by remember { mutableStateOf<StoreTransaction?>(null) }
    var settleTarget by remember { mutableStateOf<StoreTransaction?>(null) }

    val summary = remember(transactions, period, paymentMethods) {
        StoreViewModel.computeSummary(transactions, period, paymentMethods)
    }
    val currency = profile.currencySymbol

    val filteredTx = remember(transactions, ledgerFilter) {
        transactions.filter { tx ->
            when (ledgerFilter) {
                LedgerFilter.ALL -> true
                LedgerFilter.SALES -> tx.typeEnum == TransactionType.SALE
                LedgerFilter.RESTOCKS -> tx.typeEnum == TransactionType.RESTOCK
                LedgerFilter.REFUNDS -> tx.typeEnum == TransactionType.REFUND || tx.paymentStatusEnum == PaymentStatus.REFUNDED
                LedgerFilter.PENDING -> tx.paymentStatusEnum == PaymentStatus.PENDING
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Income & Reports", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${summary.saleOrdersCount} orders • ${summary.unitsSold} units sold",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        val csv = StoreRepository.buildCsvReport(profile.storeName, profile.currencyCode, transactions)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "${profile.storeName} Financial Report")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(intent, "Export CSV Report"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV")
                }
            }
        }

        item {
            val activeCount = incomingOrders.count { it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showOrdersTab,
                    onClick = { showOrdersTab = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("reports_tab_ledger")
                ) { Text("Ledger & Charts") }
                SegmentedButton(
                    selected = showOrdersTab,
                    onClick = { showOrdersTab = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("reports_tab_orders")
                ) { Text("Orders ($activeCount)") }
            }
        }

        if (showOrdersTab) {
            if (incomingOrders.isEmpty()) {
                item {
                    EmptyArtState(
                        title = "No online orders yet",
                        subtitle = "Customer orders placed from the Shop tab will appear here with full delivery address and payment reference."
                    )
                }
            } else {
                items(incomingOrders, key = { it.id }) { order ->
                    AdminIncomingOrderCard(
                        order = order,
                        onUpdateStatus = { nextStatus, nextPay ->
                            onUpdateOrderStatus(order, nextStatus, nextPay, order.notes)
                        }
                    )
                }
            }
        } else {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportPeriod.entries) { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    title = "Gross Sales",
                    value = formatMoney(summary.grossSales, currency),
                    subtitle = "${summary.saleOrdersCount} completed orders",
                    valueColor = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Stock Expenses",
                    value = formatMoney(summary.restockCost, currency),
                    subtitle = "Incoming deliveries",
                    valueColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    title = "Est. Gross Profit",
                    value = formatMoney(summary.grossProfit, currency),
                    subtitle = "After cost & ${formatMoney(summary.paymentFees, currency)} fees",
                    valueColor = if (summary.grossProfit >= 0) MaterialTheme.colorScheme.primary else StatusError,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Pending / Refunds",
                    value = formatMoney(summary.pendingAmount, currency),
                    subtitle = "Refunds: ${formatMoney(summary.refunds, currency)}",
                    valueColor = if (summary.pendingAmount > 0) StatusWarning else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-Day Sales vs Restock Canvas Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("7-Day Sales vs. Restocks", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot("Sales", MaterialTheme.colorScheme.primary)
                            LegendDot("Restock", MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SalesVsCostBarChart(points = summary.dailyBars)
                }
            }
        }

        // Payment Method Totals Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Settlement by Payment Platform", style = MaterialTheme.typography.titleMedium)
                    summary.paymentBreakdown.forEach { pb ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PaymentBrandBadge(code = pb.code, sizeDp = 34)
                                Column {
                                    Text(pb.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${pb.code.providerName} • ${pb.count} entries • Fees ${formatMoney(pb.fees, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                formatMoney(pb.totalAmount, currency),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        // Ledger Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transaction Ledger", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LedgerFilter.entries) { f ->
                        FilterChip(
                            selected = ledgerFilter == f,
                            onClick = { ledgerFilter = f },
                            label = { Text(f.label) }
                        )
                    }
                }
            }
        }

        if (filteredTx.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    EmptyArtState(
                        title = "No transactions found",
                        subtitle = "Sales, incoming stock restocks, and refunds recorded in the database will appear here."
                    )
                }
            }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    currency = currency,
                    onClick = { selectedTx = tx }
                )
            }
        }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Transaction Detail & Action Dialog
    selectedTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { selectedTx = null },
            title = { Text("${tx.typeEnum.label} • ${tx.orderId}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tx.productName, style = MaterialTheme.typography.titleSmall)
                    Text("Quantity: ${tx.quantity} @ ${formatMoney(if (tx.typeEnum == TransactionType.RESTOCK) tx.unitCost else tx.unitPrice, currency)}")
                    Text("Total: ${formatMoney(tx.totalAmount, currency)}", fontWeight = FontWeight.Bold)
                    if (tx.typeEnum == TransactionType.SALE) {
                        Text("Profit: ${formatMoney(tx.profitAmount, currency)} • Fee: ${formatMoney(tx.feeAmount, currency)}")
                    }
                    Text("Payment: ${tx.paymentMethodEnum.defaultDisplayName} (${tx.paymentStatusEnum.label})")
                    Text("Reference: ${tx.paymentReference}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    if (tx.notes.isNotBlank()) {
                        Text("Note: ${tx.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (tx.typeEnum == TransactionType.SALE) {
                        TextButton(
                            onClick = {
                                val related = transactions.filter {
                                    it.orderId == tx.orderId && it.typeEnum == TransactionType.SALE
                                }
                                selectedTx = null
                                onShowReceipt(
                                    ReceiptData(
                                        storeName = profile.storeName,
                                        currencySymbol = currency,
                                        orderId = tx.orderId,
                                        lines = related.map { ReceiptLine(it.productName, it.quantity, it.unitPrice, it.subtotal) },
                                        subtotal = related.sumOf { it.subtotal },
                                        taxAmount = related.sumOf { it.taxAmount },
                                        feeAmount = related.sumOf { it.feeAmount },
                                        totalAmount = related.sumOf { it.totalAmount },
                                        amountTendered = related.maxOfOrNull { it.amountTendered } ?: 0.0,
                                        changeGiven = related.maxOfOrNull { it.changeGiven } ?: 0.0,
                                        paymentMethodName = paymentMethods.firstOrNull { it.code == tx.paymentMethod }?.displayName
                                            ?: tx.paymentMethodEnum.defaultDisplayName,
                                        paymentStatus = tx.paymentStatusEnum,
                                        paymentReference = tx.paymentReference,
                                        notes = tx.notes
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Receipt")
                        }
                    }
                    if (tx.paymentStatusEnum == PaymentStatus.PENDING) {
                        Button(onClick = { settleTarget = tx; selectedTx = null }) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mark Paid")
                        }
                    } else if (tx.typeEnum == TransactionType.SALE && tx.paymentStatusEnum == PaymentStatus.PAID) {
                        OutlinedButton(onClick = { refundTarget = tx; selectedTx = null }) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Refund")
                        }
                    } else {
                        TextButton(onClick = { selectedTx = null }) { Text("Close") }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTx = null }) { Text("Dismiss") }
            }
        )
    }

    // Settle Pending Dialog
    settleTarget?.let { tx ->
        var ref by remember { mutableStateOf(tx.paymentReference) }
        AlertDialog(
            onDismissRequest = { settleTarget = null },
            title = { Text("Confirm Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mark ${formatMoney(tx.totalAmount, currency)} for ${tx.orderId} as Paid.")
                    OutlinedTextField(
                        value = ref,
                        onValueChange = { ref = it },
                        label = { Text("Payment Reference / Receipt #") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = tx
                    settleTarget = null
                    onSettlePending(target, ref)
                }) { Text("Confirm Paid") }
            },
            dismissButton = {
                TextButton(onClick = { settleTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Refund Dialog (PIN-guarded if enabled)
    refundTarget?.let { tx ->
        var reason by remember { mutableStateOf("Customer return") }
        AlertDialog(
            onDismissRequest = { refundTarget = null },
            title = { Text("Issue Refund?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Refund ${formatMoney(tx.totalAmount, currency)} for ${tx.productName} and restore +${tx.quantity} units to stock.")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Refund Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = tx
                    val cleanReason = reason
                    refundTarget = null
                    onRequirePin("Authorize Refund") {
                        onRefundSale(target, cleanReason)
                    }
                }) { Text("Authorize Refund") }
            },
            dismissButton = {
                TextButton(onClick = { refundTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SalesVsCostBarChart(points: List<DailyBarPoint>) {
    val salesColor = MaterialTheme.colorScheme.primary
    val costColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxVal = (points.maxOfOrNull { maxOf(it.sales, it.cost) } ?: 1.0).coerceAtLeast(1.0)

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.28f).coerceAtLeast(6f)
            val gap = 4f
            val baseLineY = size.height - 6f

            // Subtle baseline
            drawLine(
                color = trackColor,
                start = Offset(0f, baseLineY),
                end = Offset(size.width, baseLineY),
                strokeWidth = 2f
            )

            points.forEachIndexed { index, pt ->
                val centerX = index * groupWidth + groupWidth / 2f
                val salesH = ((pt.sales / maxVal) * (baseLineY - 10f)).toFloat().coerceAtLeast(4f)
                val costH = ((pt.cost / maxVal) * (baseLineY - 10f)).toFloat().coerceAtLeast(4f)

                drawRoundRect(
                    color = if (pt.sales > 0) salesColor else trackColor,
                    topLeft = Offset(centerX - barWidth - gap / 2f, baseLineY - salesH),
                    size = Size(barWidth, salesH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = if (pt.cost > 0) costColor else trackColor,
                    topLeft = Offset(centerX + gap / 2f, baseLineY - costH),
                    size = Size(barWidth, costH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AdminIncomingOrderCard(
    order: CustomerOrder,
    onUpdateStatus: (OrderStatus, PaymentStatus) -> Unit
) {
    val nextAction = when (order.statusEnum) {
        OrderStatus.PLACED -> OrderStatus.CONFIRMED to "Confirm Order"
        OrderStatus.CONFIRMED -> OrderStatus.PACKING to "Mark Packing"
        OrderStatus.PACKING -> OrderStatus.OUT_FOR_DELIVERY to "Send Delivery"
        OrderStatus.OUT_FOR_DELIVERY -> OrderStatus.DELIVERED to "Mark Delivered"
        else -> null
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("admin_order_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        order.orderNumber,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    )
                    Text(
                        "${order.customerName} • ${order.customerPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusPill(order.statusEnum)
            }

            Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    listOf(order.deliveryAddress, order.deliveryLandmark).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentBrandBadge(order.paymentMethodEnum, sizeDp = 30)
                    Column {
                        Text(order.paymentMethodEnum.defaultDisplayName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text("Ref: ${order.paymentReference}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatMoney(order.totalAmount, order.currencySymbol),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (order.discountPercent > 0.0) {
                        Text("Welcome -${order.discountPercent.toInt()}%", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentStatusPill(order.paymentStatusEnum)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.paymentStatusEnum == PaymentStatus.PENDING && order.statusEnum != OrderStatus.CANCELLED) {
                        OutlinedButton(onClick = { onUpdateStatus(order.statusEnum, PaymentStatus.PAID) }) {
                            Text("Verify Paid")
                        }
                    }
                    nextAction?.let { (nextSt, label) ->
                        Button(onClick = {
                            val paySt = if (nextSt == OrderStatus.DELIVERED) PaymentStatus.PAID else order.paymentStatusEnum
                            onUpdateStatus(nextSt, paySt)
                        }) { Text(label) }
                    }
                }
            }
            Text(
                formatTimestamp(order.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
