package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Bill
import com.example.data.PaymentMethod
import com.example.data.RestaurantSettings
import com.example.data.formatDateKeyDisplay
import com.example.data.formatGstPercent
import com.example.data.formatRupees
import com.example.data.formatRupeesPlain
import com.example.data.parseRupeesToPaise
import com.example.ui.theme.JetBrainsMono
import com.example.util.ReceiptPrinter
import com.example.util.ThermalPrinterManager
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.rounded.Bluetooth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentBottomSheet(
    totalPaise: Long,
    itemCount: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmPayment: (PaymentMethod, Long, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashInput by remember(totalPaise) { mutableStateOf(formatRupeesPlain(totalPaise)) }
    var upiRefInput by remember { mutableStateOf("") }

    val cashReceivedPaise = parseRupeesToPaise(cashInput) ?: 0L
    val balancePaise = cashReceivedPaise - totalPaise
    val canConfirm = when (selectedMethod) {
        PaymentMethod.CASH -> cashReceivedPaise >= totalPaise && totalPaise > 0L
        PaymentMethod.UPI -> totalPaise > 0L
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.completePayment,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, enabled = !isSaving) {
                    Icon(Icons.Outlined.Close, contentDescription = strings.closePaymentCd)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bill Amount Banner
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.billAmount,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = strings.itemsCount(itemCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = formatRupees(totalPaise),
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = strings.selectPaymentMethod,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PaymentMethodOption(
                    modifier = Modifier.weight(1f),
                    title = strings.cashPayment,
                    icon = Icons.Outlined.AccountBalanceWallet,
                    selected = selectedMethod == PaymentMethod.CASH,
                    selectedColor = MaterialTheme.colorScheme.primary,
                    selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = { selectedMethod = PaymentMethod.CASH },
                    tag = "payment_method_cash"
                )
                PaymentMethodOption(
                    modifier = Modifier.weight(1f),
                    title = strings.upi,
                    icon = Icons.Outlined.QrCode2,
                    selected = selectedMethod == PaymentMethod.UPI,
                    selectedColor = MaterialTheme.colorScheme.tertiary,
                    selectedContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = { selectedMethod = PaymentMethod.UPI },
                    tag = "payment_method_upi"
                )
            }

            Spacer(Modifier.height(18.dp))

            if (selectedMethod == PaymentMethod.CASH) {
                Text(
                    text = strings.cashReceivedLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cashInput,
                    onValueChange = { next ->
                        if (next.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            cashInput = next
                        }
                    },
                    prefix = {
                        Text(
                            text = "₹ ",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cash_received_input")
                )

                Spacer(Modifier.height(10.dp))

                // Quick cash tender buttons
                val quickAmounts = remember(totalPaise) {
                    buildList {
                        add(totalPaise)
                        val candidates = listOf(10000L, 20000L, 50000L, 100000L, 200000L)
                        for (c in candidates) {
                            if (c > totalPaise && !contains(c)) add(c)
                        }
                    }.take(5)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickAmounts.forEachIndexed { idx, amtPaise ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable { cashInput = formatRupeesPlain(amtPaise) }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (idx == 0) strings.exact else formatRupees(amtPaise),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Balance to Return Card
                val insufficient = balancePaise < 0
                Surface(
                    color = if (insufficient) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (insufficient) strings.shortBy else strings.balanceToReturn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (insufficient) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = formatRupees(if (insufficient) -balancePaise else balancePaise),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = if (insufficient) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else {
                // GPay / UPI section
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = strings.upiPaymentTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = strings.upiConfirmNote(formatRupees(totalPaise)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = upiRefInput,
                    onValueChange = { if (it.length <= 60) upiRefInput = it },
                    label = { Text(strings.upiRefLabel) },
                    placeholder = { Text(strings.upiRefPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upi_reference_input")
                )
            }

            Spacer(Modifier.height(22.dp))

            com.example.ui.components.Button3D(
                text = if (isSaving) {
                    strings.savingBill
                } else if (selectedMethod == PaymentMethod.CASH) {
                    strings.markPaidCash(formatRupees(totalPaise))
                } else {
                    strings.markPaidUpi(formatRupees(totalPaise))
                },
                icon = Icons.Outlined.CheckCircle,
                palette = if (selectedMethod == PaymentMethod.CASH) com.example.ui.components.TactilePalettes.Emerald
                else com.example.ui.components.TactilePalettes.UpiTeal,
                enabled = canConfirm && !isSaving,
                height = 54.dp,
                depth = 5.dp,
                onClick = {
                    onConfirmPayment(
                        selectedMethod,
                        if (selectedMethod == PaymentMethod.CASH) cashReceivedPaise else 0L,
                        upiRefInput
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "confirm_payment_button"
            )
        }
    }
}

@Composable
private fun PaymentMethodOption(
    modifier: Modifier,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedColor: Color,
    selectedContainer: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = if (selected) selectedContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(82.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) selectedColor else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) selectedColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ReceiptDialog(
    bill: Bill,
    settings: RestaurantSettings,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var isThermalPrinting by remember { mutableStateOf(false) }
    val isCash = bill.method == PaymentMethod.CASH

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Paid badge header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${strings.paid} • ${strings.paymentMethodLabel(bill.method)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.closeReceiptCd)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Authentic thermal-style receipt card
                Surface(
                    color = Color(0xFFFAFBF9),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = settings.restaurantName.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (settings.address.isNotBlank()) {
                            Text(
                                text = settings.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (settings.phone.isNotBlank()) {
                            Text(
                                text = strings.phoneShort(settings.phone),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (bill.gstEnabled && bill.gstNumber.isNotBlank()) {
                            Text(
                                text = "GSTIN: ${bill.gstNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ReceiptDashedDivider(Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.billNo}: ${bill.billCode}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bill.displayTime,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.dateLabel}: ${formatDateKeyDisplay(bill.dateKey)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.itemsCount(bill.itemCount.toInt()),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ReceiptDashedDivider(Modifier.padding(vertical = 12.dp))

                        // Table header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                strings.itemCol,
                                modifier = Modifier.weight(1.8f),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                strings.qtyCol,
                                modifier = Modifier.weight(0.6f),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End
                            )
                            Text(
                                strings.rateCol,
                                modifier = Modifier.weight(0.85f),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End
                            )
                            Text(
                                strings.amtCol,
                                modifier = Modifier.weight(0.9f),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End
                            )
                        }
                        Spacer(Modifier.height(8.dp))

                        bill.items.forEach { line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.foodName(line.name),
                                    modifier = Modifier.weight(1.8f),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "x${line.quantity}",
                                    modifier = Modifier.weight(0.6f),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = formatRupees(line.unitPricePaise),
                                    modifier = Modifier.weight(0.85f),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = formatRupees(line.lineTotalPaise),
                                    modifier = Modifier.weight(0.9f),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End
                                )
                            }
                        }

                        ReceiptDashedDivider(Modifier.padding(vertical = 12.dp))

                        if (bill.gstEnabled && bill.taxPaise > 0L) {
                            val halfPct = formatGstPercent(bill.gstPercent / 2.0)
                            ReceiptInfoLine(strings.subtotal, formatRupees(bill.subtotalPaise))
                            ReceiptInfoLine(strings.cgstLabel(halfPct), formatRupees(bill.cgstPaise))
                            ReceiptInfoLine(strings.sgstLabel(halfPct), formatRupees(bill.sgstPaise))
                            Spacer(Modifier.height(4.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.grandTotalUpper,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatRupees(bill.grandTotalPaise),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        ReceiptInfoLine(strings.paymentMode, strings.paymentMethodLabel(bill.method))
                        if (isCash) {
                            ReceiptInfoLine(strings.cashReceived, formatRupees(bill.cashReceivedPaise))
                            ReceiptInfoLine(
                                strings.balanceReturned,
                                formatRupees(bill.balanceReturnedPaise),
                                bold = true
                            )
                        } else if (bill.upiReference.isNotBlank()) {
                            ReceiptInfoLine(strings.upiReference, bill.upiReference)
                        }

                        if (settings.receiptFooter.isNotBlank()) {
                            ReceiptDashedDivider(Modifier.padding(vertical = 12.dp))
                            Text(
                                text = strings.defaultFooterDisplay(settings.receiptFooter),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.components.Button3D(
                        text = strings.share,
                        icon = Icons.Outlined.Share,
                        palette = com.example.ui.components.TactilePalettes.RoyalBlue,
                        height = 46.dp,
                        depth = 4.dp,
                        onClick = { ReceiptPrinter.shareReceiptText(context, bill, settings, strings) },
                        modifier = Modifier.weight(1f),
                        testTag = "share_receipt_button"
                    )
                    com.example.ui.components.Button3D(
                        text = strings.printBill,
                        icon = Icons.Outlined.Print,
                        palette = com.example.ui.components.TactilePalettes.Emerald,
                        height = 46.dp,
                        depth = 4.dp,
                        onClick = { ReceiptPrinter.printReceipt(context, bill, settings, strings) },
                        modifier = Modifier.weight(1.2f),
                        testTag = "print_receipt_button"
                    )
                }

                Spacer(Modifier.height(8.dp))

                com.example.ui.components.Button3D(
                    text = if (isThermalPrinting) strings.printingThermal
                    else "${strings.thermalPrintButton} (${settings.thermalPaperWidthMm}mm)",
                    icon = Icons.Rounded.Bluetooth,
                    palette = com.example.ui.components.TactilePalettes.Saffron,
                    enabled = !isThermalPrinting,
                    height = 46.dp,
                    depth = 4.dp,
                    onClick = {
                        scope.launch {
                            isThermalPrinting = true
                            val res = ThermalPrinterManager.printBill(context, bill, settings)
                            isThermalPrinting = false
                            res.onSuccess { onShowToast(strings.thermalPrintSuccess) }
                                .onFailure { e -> onShowToast(e.localizedMessage ?: "Thermal print failed") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "thermal_print_receipt_button"
                )

                Spacer(Modifier.height(10.dp))

                com.example.ui.components.Button3D(
                    text = strings.done,
                    palette = com.example.ui.components.TactilePalettes.Neutral,
                    height = 46.dp,
                    depth = 3.dp,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "close_receipt_done_button"
                )
            }
        }
    }
}

@Composable
private fun ReceiptInfoLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ReceiptDashedDivider(modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.outline
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = lineColor,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}
