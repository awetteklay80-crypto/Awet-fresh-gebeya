package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ImageUtils
import com.example.data.OrderStatus
import com.example.data.PaymentMethodCode
import com.example.data.PaymentStatus
import com.example.data.ProductCategory
import com.example.data.formatMoney
import com.example.ui.ReceiptData
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import androidx.compose.material3.minimumInteractiveComponentSize
import kotlin.math.abs

fun PaymentMethodCode.icon(): ImageVector = when (this) {
    PaymentMethodCode.CASH -> Icons.Filled.Payments
    PaymentMethodCode.CARD -> Icons.Filled.CreditCard
    PaymentMethodCode.BANK_TRANSFER -> Icons.Filled.AccountBalance
    PaymentMethodCode.TELEBIRR,
    PaymentMethodCode.CBE_BIRR,
    PaymentMethodCode.APOLLO,
    PaymentMethodCode.MPESA_ET,
    PaymentMethodCode.AWASH_BIRR,
    PaymentMethodCode.AMOLE,
    PaymentMethodCode.CHAPA -> Icons.Filled.PhoneAndroid
}

fun PaymentMethodCode.brandColor(): Color = when (this) {
    PaymentMethodCode.TELEBIRR -> Color(0xFF0088CC)
    PaymentMethodCode.CBE_BIRR -> Color(0xFF6B1D7B)
    PaymentMethodCode.APOLLO -> Color(0xFFB47D08)
    PaymentMethodCode.MPESA_ET -> Color(0xFF0E8A3A)
    PaymentMethodCode.AWASH_BIRR -> Color(0xFF1A4F8B)
    PaymentMethodCode.AMOLE -> Color(0xFF9B1C2E)
    PaymentMethodCode.CHAPA -> Color(0xFF0D8B6B)
    PaymentMethodCode.CASH -> Color(0xFF145A32)
    PaymentMethodCode.CARD -> Color(0xFF1B5E7A)
    PaymentMethodCode.BANK_TRANSFER -> Color(0xFF3E4C59)
}

@Composable
fun PaymentBrandBadge(
    code: PaymentMethodCode,
    modifier: Modifier = Modifier,
    sizeDp: Int = 40
) {
    val accent = code.brandColor()
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = code.shortBadge,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent,
            maxLines = 1
        )
    }
}

fun dialUssdCode(context: Context, ussdCode: String) {
    if (ussdCode.isBlank()) return
    val encoded = ussdCode.replace("#", "%23")
    val intent = Intent(Intent.ACTION_DIAL).apply {
        data = android.net.Uri.parse("tel:$encoded")
    }
    context.startActivity(intent)
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun PaymentStatusPill(status: PaymentStatus) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> StatusSuccessContainer to StatusSuccess
        PaymentStatus.PENDING -> StatusWarningContainer to StatusWarning
        PaymentStatus.REFUNDED -> StatusErrorContainer to StatusError
    }
    StatusPill(text = status.label, backgroundColor = bg, contentColor = fg)
}

@Composable
fun OrderStatusPill(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.PLACED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        OrderStatus.CONFIRMED -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
        OrderStatus.PACKING -> StatusWarningContainer to StatusWarning
        OrderStatus.OUT_FOR_DELIVERY -> Color(0xFFEDE9FE) to Color(0xFF6D28D9)
        OrderStatus.DELIVERED -> StatusSuccessContainer to StatusSuccess
        OrderStatus.CANCELLED -> StatusErrorContainer to StatusError
    }
    StatusPill(text = status.label, backgroundColor = bg, contentColor = fg)
}

@Composable
fun LanguageSwitcherBar(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = current == lang
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(lang) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("lang_${lang.code}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.shortCode,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

fun ProductCategory.categoryIcon(): ImageVector = when (this) {
    ProductCategory.ELECTRONICS -> Icons.Filled.Devices
    ProductCategory.FASHION -> Icons.Filled.Checkroom
    ProductCategory.BEVERAGES -> Icons.Filled.LocalDrink
    ProductCategory.SNACKS, ProductCategory.BAKERY -> Icons.Filled.Fastfood
    ProductCategory.PRODUCE, ProductCategory.DAIRY, ProductCategory.PANTRY -> Icons.Filled.LocalGroceryStore
    else -> Icons.Filled.Inventory2
}

@Composable
fun ProductImageThumbnail(
    imageUrl: String,
    category: ProductCategory,
    contentDescription: String,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false
) {
    val decodedBitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = imageUrl
    ) {
        value = if (imageUrl.startsWith("data:image")) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                ImageUtils.decodeDataUrlToBitmap(imageUrl)?.asImageBitmap()
            }
        } else null
    }
    val overlayAlpha = if (dimmed) 0.45f else 0f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        val bmp = decodedBitmap
        when {
            bmp != null -> {
                Image(
                    bitmap = bmp,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            imageUrl.startsWith("http://") || imageUrl.startsWith("https://") -> {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            else -> {
                Icon(
                    imageVector = category.categoryIcon(),
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        if (overlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = overlayAlpha))
            )
        }
    }
}

@Composable
fun AdminAvatarCircle(
    customPhotoDataUrl: String,
    googlePhotoUrl: String?,
    displayName: String,
    sizeDp: Int = 44,
    defaultDrawableRes: Int? = R.drawable.img_admin_default,
    modifier: Modifier = Modifier
) {
    val decodedBitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = customPhotoDataUrl
    ) {
        value = if (customPhotoDataUrl.startsWith("data:image")) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                ImageUtils.decodeDataUrlToBitmap(customPhotoDataUrl)?.asImageBitmap()
            }
        } else null
    }
    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "AD" }
    }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = decodedBitmap
        when {
            bmp != null -> {
                Image(
                    bitmap = bmp,
                    contentDescription = "Verified admin photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            defaultDrawableRes != null -> {
                Image(
                    painter = painterResource(defaultDrawableRes),
                    contentDescription = "Verified admin photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            !googlePhotoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = googlePhotoUrl,
                    contentDescription = "Verified admin photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            else -> {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun EmptyArtState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.img_empty_stock),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, modifier = Modifier.testTag("empty_state_action")) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun QrReferenceVisual(reference: String, modifier: Modifier = Modifier) {
    val darkColor = MaterialTheme.colorScheme.onSurface
    val lightColor = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .size(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(lightColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            val grid = 15
            val cell = size.width / grid
            var seed = abs(reference.hashCode()).toLong() + 1337L

            fun drawFinder(startX: Int, startY: Int) {
                for (r in 0 until 5) {
                    for (c in 0 until 5) {
                        val isBorder = r == 0 || r == 4 || c == 0 || c == 4
                        val isCenter = r == 2 && c == 2
                        if (isBorder || isCenter) {
                            drawRect(
                                color = darkColor,
                                topLeft = Offset((startX + c) * cell, (startY + r) * cell),
                                size = Size(cell * 0.96f, cell * 0.96f)
                            )
                        }
                    }
                }
            }

            drawFinder(0, 0)
            drawFinder(grid - 5, 0)
            drawFinder(0, grid - 5)

            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inTopLeft = r < 6 && c < 6
                    val inTopRight = r < 6 && c >= grid - 6
                    val inBottomLeft = r >= grid - 6 && c < 6
                    if (inTopLeft || inTopRight || inBottomLeft) continue
                    seed = (seed * 6364136223846793005L + 1442695040888963407L) and Long.MAX_VALUE
                    if ((seed % 3L) != 0L) {
                        drawRect(
                            color = darkColor,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.92f, cell * 0.92f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptDialog(
    receipt: ReceiptData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = "Receipt",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = receipt.storeName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = receipt.orderId,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                PaymentStatusPill(receipt.paymentStatus)

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                receipt.lines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "${line.qty} × ${formatMoney(line.unitPrice, receipt.currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            formatMoney(line.lineTotal, receipt.currencySymbol),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))

                ReceiptRow("Subtotal", formatMoney(receipt.subtotal, receipt.currencySymbol))
                if (receipt.taxAmount > 0.0) {
                    ReceiptRow("Tax", formatMoney(receipt.taxAmount, receipt.currencySymbol))
                }
                if (receipt.feeAmount > 0.0) {
                    ReceiptRow("Processing Fee (Store)", formatMoney(receipt.feeAmount, receipt.currencySymbol))
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        formatMoney(receipt.totalAmount, receipt.currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(8.dp))
                ReceiptRow("Payment", receipt.paymentMethodName)
                ReceiptRow("Ref", receipt.paymentReference)
                if (receipt.amountTendered > 0.0) {
                    ReceiptRow("Tendered", formatMoney(receipt.amountTendered, receipt.currencySymbol))
                }
                if (receipt.changeGiven > 0.0) {
                    ReceiptRow("Change", formatMoney(receipt.changeGiven, receipt.currencySymbol))
                }
                if (receipt.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = receipt.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(14.dp))
                QrReferenceVisual(reference = "${receipt.orderId}|${receipt.paymentReference}")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Receipt verification code",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { shareReceiptText(context, receipt) },
                        modifier = Modifier.weight(1f).testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).testTag("close_receipt_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun shareReceiptText(context: Context, receipt: ReceiptData) {
    val body = buildString {
        appendLine(receipt.storeName)
        appendLine("Order: ${receipt.orderId}")
        appendLine("Status: ${receipt.paymentStatus.label}")
        appendLine("------------------------------")
        receipt.lines.forEach { line ->
            appendLine("${line.name} x${line.qty}  ${formatMoney(line.lineTotal, receipt.currencySymbol)}")
        }
        appendLine("------------------------------")
        appendLine("Subtotal: ${formatMoney(receipt.subtotal, receipt.currencySymbol)}")
        if (receipt.taxAmount > 0) appendLine("Tax: ${formatMoney(receipt.taxAmount, receipt.currencySymbol)}")
        appendLine("TOTAL: ${formatMoney(receipt.totalAmount, receipt.currencySymbol)}")
        appendLine("Method: ${receipt.paymentMethodName}")
        appendLine("Ref: ${receipt.paymentReference}")
        if (receipt.changeGiven > 0) appendLine("Change: ${formatMoney(receipt.changeGiven, receipt.currencySymbol)}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Receipt ${receipt.orderId} - ${receipt.storeName}")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share Receipt"))
}

@Composable
fun PinKeypadDialog(
    title: String,
    subtitle: String,
    errorMessage: String? = null,
    dismissible: Boolean = true,
    onDismiss: () -> Unit = {},
    onPinComplete: (String) -> Unit
) {
    var entered by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (dismissible) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Security PIN",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                // 4 PIN dots
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { index ->
                        val filled = index < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(20.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "<")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            if (key == "<") {
                                IconButton(
                                    onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete digit")
                                }
                            } else if (key == "C") {
                                TextButton(
                                    onClick = { entered = "" },
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Text("Clr", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                Surface(
                                    onClick = {
                                        if (entered.length < 4) {
                                            val next = entered + key
                                            entered = next
                                            if (next.length == 4) {
                                                onPinComplete(next)
                                                entered = ""
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(60.dp).testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (dismissible) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

val ETHIOPIAN_CITIES: List<String> = listOf(
    "Addis Ababa",
    "Mekelle",
    "Bahir Dar",
    "Adama",
    "Hawassa",
    "Dire Dawa",
    "Gondar",
    "Jimma",
    "Dessie",
    "Jigjiga",
    "Harar",
    "Axum",
    "Adigrat",
    "Shire",
    "Shashamane",
    "Debre Birhan"
)

fun subCitiesForCity(city: String): List<String> = when (city.trim().lowercase()) {
    "addis ababa" -> listOf(
        "Bole", "Yeka", "Kirkos", "Arada", "Lideta", "Addis Ketema",
        "Gullele", "Nifas Silk-Lafto", "Akaky Kaliti", "Kolfe Keranio", "Lemi Kura"
    )
    "mekelle" -> listOf(
        "Hawelti", "Ayder", "Kedamay Weyane", "Adi Haki", "Semien", "Hadnet", "Quiha"
    )
    "bahir dar" -> listOf("Belay Zeleke", "Tana", "Fasil", "Gish Abay", "Hidase", "Shumabo")
    "hawassa" -> listOf("Tabor", "Misrak", "Menaharia", "Haik Dar", "Addis Ketema", "Tula")
    "adama" -> listOf("Bole", "Dabe", "Geda", "Lugo", "Denkaka", "Boku")
    "dire dawa" -> listOf("Kezira", "Megala", "Sabian", "Gende Kore", "Lege Hare")
    else -> listOf("Central", "North Zone", "South Zone", "East Zone", "West Zone", "Industrial")
}

val WOREDA_OPTIONS: List<String> =
    (1..15).map { "Woreda %02d".format(it) } + (1..5).map { "Kebele %02d".format(it) }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelectorField(
    value: String,
    options: List<String>,
    label: String,
    onValueSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowCustomTyping: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    androidx.compose.material3.ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = value,
            onValueChange = { if (allowCustomTyping) onValueSelected(it) },
            readOnly = !allowCustomTyping,
            label = { Text(label, maxLines = 1) },
            trailingIcon = {
                androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    if (allowCustomTyping) {
                        androidx.compose.material3.MenuAnchorType.PrimaryEditable
                    } else {
                        androidx.compose.material3.MenuAnchorType.PrimaryNotEditable
                    }
                )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

