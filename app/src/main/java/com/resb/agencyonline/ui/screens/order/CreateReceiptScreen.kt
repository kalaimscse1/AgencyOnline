package com.resb.agencyonline.ui.screens.order

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.BarcodeScannerButton
import com.resb.agencyonline.ui.components.ItemTableColumn
import com.resb.agencyonline.ui.components.ItemTableColumnKey
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SuccessGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.theme.grey
import com.resb.agencyonline.ui.viewModel.order.SaleOrderViewModel
import com.resb.agencyonline.ui.viewModel.order.SalesOrderItem
import com.resb.agencyonline.ui.viewModel.order.calculateGst
import com.resb.agencyonline.util.toSafeDouble
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

class ReceiptItemState(
    val item: InvItemMaster,
    initialBoxQty: Int,
    initialQty: Int,
    initialRate: Double,
    initialMrp: Double = 0.0,
    initialDiscount: Double = 0.0,
    initialBatch: String = "",
    initialBatchId: String=""
) {
    var boxQty by mutableStateOf(TextFieldValue(initialBoxQty.toString()))
    var qty by mutableStateOf(TextFieldValue(initialQty.toString()))
    var rate by mutableStateOf(TextFieldValue(initialRate.toString()))
    var mrp by mutableStateOf(TextFieldValue(initialMrp.toString()))
    var itemDiscount by mutableStateOf(TextFieldValue(initialDiscount.toString()))
    var selectedBatch by mutableStateOf(initialBatch)
    var selectedBatchId by mutableStateOf(initialBatchId)
    var productEntries by mutableStateOf<List<ProductEntry>>(emptyList())
}

fun getEffectiveRate(item: InvItemMaster, ledger: InvLedgerMaster?): Double {
    val ledgerRateType = ledger?.rateType ?: ""
    if (ledgerRateType.isEmpty()) return item.saleRate ?: 0.0
    val schemeRateByName = item.schemeRates?.find { it.schemeName.equals(ledgerRateType, ignoreCase = true) }?.rate
    if (schemeRateByName != null) return schemeRateByName
    val schemeRateById = item.schemeRates?.find { it.schemeId == ledgerRateType }?.rate
    if (schemeRateById != null) return schemeRateById
    return item.saleRate ?: 0.0
}

fun calculateRowAmount(boxQty: String, unitQty: String, rate: String, unitConversion: String?, discount: String = "0"): Double {
    val bQ = boxQty.toDoubleOrNull() ?: 0.0
    val uQ = unitQty.toDoubleOrNull() ?: 0.0
    val r = rate.toDoubleOrNull() ?: 0.0
    val d = discount.toDoubleOrNull() ?: 0.0
    val conv = unitConversion?.toDoubleOrNull() ?: 1.0
    val unitRate = if (conv > 0) r / conv else r
    return ((bQ * r) + (uQ * unitRate)) - d
}

@Composable
private fun ReceiptSummaryRow(
    label: String,
    amount: Double,
    amountColor: Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            "₹ " + String.format(Locale.getDefault(), "%.2f", amount),
            style = MaterialTheme.typography.bodyMedium,
            color = amountColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

private typealias ReceiptColumnKey = ItemTableColumnKey
private typealias ReceiptTableColumn = ItemTableColumn

private fun formAlignmentToTextAlign(alignment: String): TextAlign =
    when (alignment.trim().uppercase()) {
        "R", "RIGHT", "END" -> TextAlign.End
        "C", "CENTER" -> TextAlign.Center
        else -> TextAlign.Start
    }

private fun itemTableColumnKeyForHeading(heading: String, formName: String): ItemTableColumnKey {
    val normalizedHeading = heading.filter { it.isLetterOrDigit() }.uppercase()
    return when {
        normalizedHeading in setOf("SNO", "SERIAL", "SLNO", "S", "NO") -> ItemTableColumnKey.SERIAL
        normalizedHeading in setOf("ITEMCODE", "CODE") -> ItemTableColumnKey.ITEM_CODE
        normalizedHeading in setOf("ITEMNAME", "ITEM", "PARTICULARS", "DESCRIPTION") -> ItemTableColumnKey.ITEM_NAME
        normalizedHeading in setOf("UNIT", "PKG", "PACKAGE") -> ItemTableColumnKey.UNIT
        normalizedHeading in setOf("BATCH", "BATCHNO") -> ItemTableColumnKey.BATCH
        normalizedHeading in setOf("EXPIRY", "EXP", "EXPDATE") -> ItemTableColumnKey.EXPIRY
        normalizedHeading == "MRP" -> ItemTableColumnKey.MRP
        normalizedHeading in setOf("RATE", "PRICE", "UNITRATE", "SALESRATE") -> ItemTableColumnKey.RATE
        normalizedHeading in setOf("COSTRATE", "COST_RATE", "PURCHASERATE", "PURCHASE_RATE") -> ItemTableColumnKey.COST_RATE
        normalizedHeading in setOf("TAXRATE", "TAX", "TAXPER", "GSTPER", "GST") -> ItemTableColumnKey.TAX_RATE
        normalizedHeading in setOf("BOX", "BOXQTY", "BOXQUANTITY", "CASE", "CTN") -> ItemTableColumnKey.BOX
        normalizedHeading in setOf("CONV", "CONVERSION") -> ItemTableColumnKey.CONVERSION
        normalizedHeading in setOf("QTY", "QUANTITY", "UNITS") -> ItemTableColumnKey.QUANTITY
        normalizedHeading in setOf("TOTALQTY", "TOTALQUANTITY", "NETQTY") -> ItemTableColumnKey.TOTAL_QTY
        normalizedHeading in setOf("PCS", "PCSS", "PIECES") -> ItemTableColumnKey.PCS
        normalizedHeading in setOf("NOS", "BOXUNITS") -> ItemTableColumnKey.NOS
        normalizedHeading in setOf("WEIGHT", "WT") -> ItemTableColumnKey.WEIGHT
        normalizedHeading in setOf("DISC", "DISCOUNT", "DIS", "DISCPER", "DISPER") -> ItemTableColumnKey.DISCOUNT
        normalizedHeading in setOf("FREE", "FREEQTY") -> ItemTableColumnKey.FREE
        normalizedHeading in setOf("COMPLEMENT", "COMPLIMENT") -> ItemTableColumnKey.COMPLEMENT
        normalizedHeading in setOf("AMOUNT", "TOTAL", "NETAMOUNT", "TOTALAMOUNT", "AMT") -> ItemTableColumnKey.AMOUNT
        normalizedHeading in setOf("DISCAMOUNT", "DISCOUNTAMOUNT", "DISCAMT") -> ItemTableColumnKey.DISC_AMOUNT
        normalizedHeading in setOf("GSTAMOUNT", "GSTAMT", "TAXAMOUNT", "TAXAMT") -> ItemTableColumnKey.GST_AMOUNT
        normalizedHeading in setOf("SCHEMEPERCENT", "SCHEMEPER", "SCHEME") -> ItemTableColumnKey.SCHEME_PERCENT
        normalizedHeading in setOf("SCHEMEAMOUNT", "SCHEMEAMT") -> ItemTableColumnKey.SCHEME_AMOUNT
        normalizedHeading in setOf("ITEMID", "ITEM_ID") -> ItemTableColumnKey.ITEM_ID
        normalizedHeading in setOf("BATCHID", "BATCH_ID") -> ItemTableColumnKey.BATCH_ID
        normalizedHeading in setOf("PRODUCTCOST", "COST") -> ItemTableColumnKey.PRODUCT_COST
        normalizedHeading in setOf("PROFIT") -> ItemTableColumnKey.PROFIT
        normalizedHeading in setOf("TOTAL", "NETTOTAL", "GROSSTOTAL") -> ItemTableColumnKey.TOTAL
        normalizedHeading in setOf("CGSTPERCENT", "CGSTPER", "CGST") -> ItemTableColumnKey.CGST_PERCENT
        normalizedHeading in setOf("CGSTAMOUNT", "CGSTAMT") -> ItemTableColumnKey.CGST_AMOUNT
        normalizedHeading in setOf("SGSTPERCENT", "SGSTPER", "SGST") -> ItemTableColumnKey.SGST_PERCENT
        normalizedHeading in setOf("SGSTAMOUNT", "SGSTAMT") -> ItemTableColumnKey.SGST_AMOUNT
        normalizedHeading in setOf("IGSTPERCENT", "IGSTPER", "IGST") -> ItemTableColumnKey.IGST_PERCENT
        normalizedHeading in setOf("IGSTAMOUNT", "IGSTAMT") -> ItemTableColumnKey.IGST_AMOUNT
        normalizedHeading in setOf("HSN", "HSNCODE", "HSN_CODE") -> ItemTableColumnKey.HSN_CODE
        normalizedHeading in setOf("SPARE2", "SPARE_2") -> ItemTableColumnKey.SPARE_2
        normalizedHeading == "FULLNAME" -> ItemTableColumnKey.FULL_NAME
        else -> ItemTableColumnKey.CUSTOM
    }
}

private fun minimumItemTableColumnWidth(key: ItemTableColumnKey): androidx.compose.ui.unit.Dp =
    when (key) {
        ItemTableColumnKey.SERIAL -> 48.dp
        ItemTableColumnKey.ITEM_CODE -> 88.dp
        ItemTableColumnKey.ITEM_NAME -> 112.dp
        ItemTableColumnKey.FULL_NAME -> 112.dp
        ItemTableColumnKey.UNIT,
        ItemTableColumnKey.PCS,
        ItemTableColumnKey.NOS,
        ItemTableColumnKey.FREE -> 56.dp
        ItemTableColumnKey.BATCH,
        ItemTableColumnKey.EXPIRY,
        ItemTableColumnKey.TAX_RATE,
        ItemTableColumnKey.CONVERSION,
        ItemTableColumnKey.WEIGHT,
        ItemTableColumnKey.STOCK,
        ItemTableColumnKey.ACTUAL,
        ItemTableColumnKey.SALES,
        ItemTableColumnKey.TAX -> 68.dp
        ItemTableColumnKey.MRP,
        ItemTableColumnKey.RATE,
        ItemTableColumnKey.DISCOUNT,
        ItemTableColumnKey.BOX,
        ItemTableColumnKey.QUANTITY -> 72.dp
        ItemTableColumnKey.AMOUNT -> 88.dp
        ItemTableColumnKey.COST_RATE -> 72.dp
        ItemTableColumnKey.TOTAL_QTY -> 72.dp
        ItemTableColumnKey.COMPLEMENT -> 72.dp
        ItemTableColumnKey.DISC_AMOUNT -> 88.dp
        ItemTableColumnKey.GST_AMOUNT -> 88.dp
        ItemTableColumnKey.SCHEME_PERCENT -> 68.dp
        ItemTableColumnKey.SCHEME_AMOUNT -> 88.dp
        ItemTableColumnKey.ITEM_ID -> 88.dp
        ItemTableColumnKey.BATCH_ID -> 88.dp
        ItemTableColumnKey.PRODUCT_COST -> 88.dp
        ItemTableColumnKey.PROFIT -> 88.dp
        ItemTableColumnKey.TOTAL -> 88.dp
        ItemTableColumnKey.CGST_PERCENT -> 68.dp
        ItemTableColumnKey.CGST_AMOUNT -> 88.dp
        ItemTableColumnKey.SGST_PERCENT -> 68.dp
        ItemTableColumnKey.SGST_AMOUNT -> 88.dp
        ItemTableColumnKey.IGST_PERCENT -> 68.dp
        ItemTableColumnKey.IGST_AMOUNT -> 88.dp
        ItemTableColumnKey.HSN_CODE -> 88.dp
        ItemTableColumnKey.SPARE_2 -> 72.dp
        ItemTableColumnKey.CUSTOM -> 72.dp
    }

private fun salesReceiptColumns(settings: List<FormSettings>): List<ReceiptTableColumn> {
    return settings
        .filter { it.width > 0 }
        .sortedBy { it.order_by }
        .map { setting ->
            val key = itemTableColumnKeyForHeading(setting.heading, "SALES RECEIPT")
            ReceiptTableColumn(
                key = key,
                title = setting.heading,
                width = (setting.width * 10).dp,
                alignment = formAlignmentToTextAlign(setting.alignment)
            )
        }
}

private fun minimumReceiptColumnWidth(key: ReceiptColumnKey): androidx.compose.ui.unit.Dp =
    minimumItemTableColumnWidth(key)

private fun fitReceiptColumnsToRow(
    columns: List<ReceiptTableColumn>,
    rowWidth: androidx.compose.ui.unit.Dp
): List<ReceiptTableColumn> {
    if (columns.isEmpty()) return emptyList()
    // Reserve the row's horizontal padding and trailing delete/spacer area.
    val availableColumnWidth = (rowWidth - 16.dp - 48.dp).coerceAtLeast(1.dp)
    val minimumWidths = columns.map { minimumReceiptColumnWidth(it.key) }
    val requestedWidths = columns.mapIndexed { index, column ->
        maxOf(minimumWidths[index], column.width)
    }
    val requestedTotal = requestedWidths.fold(0.dp) { total, width -> total + width }

    if (requestedTotal <= availableColumnWidth) {
        val extraWidthPerColumn =
            (availableColumnWidth - requestedTotal) / columns.size.toFloat()
        return columns.mapIndexed { index, column ->
            column.copy(width = requestedWidths[index] + extraWidthPerColumn)
        }
    }

    val scale = availableColumnWidth.value / requestedTotal.value
    return columns.mapIndexed { index, column ->
        column.copy(width = maxOf(minimumWidths[index], requestedWidths[index] * scale))
    }
}

@Composable
private fun ReceiptTableColumnHeader(column: ReceiptTableColumn, confirmation: Boolean) {
    Text(
        text = column.title,
        modifier = Modifier.width(column.width),
        fontWeight = FontWeight.Bold,
        fontSize = if (confirmation) 11.sp else 12.sp,
        color = Color.White,
        textAlign = column.alignment,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ReceiptTableCell(
    column: ReceiptTableColumn,
    entry: ReceiptItemState,
    rowIndex: Int,
    rowAmount: Double,
    confirmation: Boolean,
    isBatchEnabled: Boolean,
    isBoxEnabled: Boolean,
    isQtyEnabled: Boolean,
    isRateLock: Boolean,
    showBatchUnderItemName: Boolean,
    scope: CoroutineScope,
    onBoxQtyChange: (TextFieldValue) -> Unit,
    onQtyChange: (TextFieldValue) -> Unit,
    onRateChange: (TextFieldValue) -> Unit,
    onDiscountChange: (TextFieldValue) -> Unit,
    onBatchClick: (() -> Unit)? = null
) {
    val fontSize = if (confirmation) 11.sp else 13.sp
    val textModifier = Modifier.width(column.width)
    val textStyle = TextStyle(fontSize = fontSize, textAlign = column.alignment)
    val valueMaxLines = if (confirmation) Int.MAX_VALUE else 1
    val valueOverflow = if (confirmation) TextOverflow.Clip else TextOverflow.Ellipsis
    val inputColors = TextFieldDefaults.colors(
        unfocusedContainerColor = Color.Transparent,
        focusedContainerColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent
    )
    val conversion = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
    val boxQty = entry.boxQty.text.toDoubleOrNull() ?: 0.0
    val qty = entry.qty.text.toDoubleOrNull() ?: 0.0
    val totalQty = boxQty * conversion + qty
    val rate = entry.rate.text.toDoubleOrNull() ?: 0.0
    val discount = entry.itemDiscount.text.toDoubleOrNull() ?: 0.0
    val mrp = entry.mrp.text.toDoubleOrNull() ?: 0.0
    val costRate = 0.0 // InvItemMaster doesn't have purchaseRate
    val productCost = costRate * totalQty
    val profit = rowAmount - productCost
    val total = rowAmount // Net amount after discount
    val taxPercent = 0.0 // InvItemMaster doesn't have taxPercentage
    val cgstPercent = taxPercent / 2
    val sgstPercent = taxPercent / 2
    val igstPercent = 0.0
    val cgstAmount = rowAmount * cgstPercent / 100.0
    val sgstAmount = rowAmount * sgstPercent / 100.0
    val igstAmount = rowAmount * igstPercent / 100.0
    val discAmount = discount
    val gstAmount = rowAmount * taxPercent / 100.0
    val schemePercent = 0.0
    val schemeAmount = 0.0
    val complement = 0.0

    when (column.key) {
        ReceiptColumnKey.SERIAL ->
            Text("${rowIndex + 1}", modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, textAlign = column.alignment)
        ReceiptColumnKey.ITEM_CODE ->
            Text(entry.item.itemCode.orEmpty(), modifier = textModifier, fontSize = fontSize, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = column.alignment)
        ReceiptColumnKey.ITEM_NAME -> {
            Column(modifier = textModifier) {
                Text(
                    entry.item.itemName.orEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = fontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = column.alignment
                )
                if (showBatchUnderItemName && isBatchEnabled) {
                    Text(
                        "Batch: ${entry.selectedBatch}",
                        fontSize = 10.sp,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth().clickable { onBatchClick?.invoke() },
                        textAlign = column.alignment
                    )
                }
            }
        }
        ReceiptColumnKey.UNIT ->
            Text(entry.item.pkg.orEmpty(), modifier = textModifier, fontSize = fontSize, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = column.alignment)
        ReceiptColumnKey.BATCH ->
            Text(
                entry.selectedBatch,
                modifier = textModifier.then(
                    onBatchClick?.let { Modifier.clickable(onClick = it) } ?: Modifier
                ),
                fontSize = fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = column.alignment
            )
        ReceiptColumnKey.EXPIRY ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.MRP ->
            Text(entry.mrp.text, modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
        ReceiptColumnKey.RATE ->
            TextField(
                value = entry.rate,
                onValueChange = onRateChange,
                enabled = isRateLock,
                modifier = textModifier.onFocusChanged {
                    if (it.isFocused) scope.launch {
                        delay(50.milliseconds)
                        entry.rate = entry.rate.copy(selection = TextRange(0, entry.rate.text.length))
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = textStyle,
                singleLine = true,
                colors = inputColors
            )
        ReceiptColumnKey.COST_RATE ->
            Text(costRate.toString(), modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
        ReceiptColumnKey.BOX -> {
            if (isBoxEnabled) {
                TextField(
                    value = entry.boxQty,
                    onValueChange = onBoxQtyChange,
                    modifier = textModifier.onFocusChanged {
                        if (it.isFocused) scope.launch {
                            delay(50.milliseconds)
                            entry.boxQty = entry.boxQty.copy(selection = TextRange(0, entry.boxQty.text.length))
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = textStyle,
                    singleLine = true,
                    colors = inputColors
                )
            } else {
                Text(entry.boxQty.text, modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
            }
        }
        ReceiptColumnKey.CONVERSION ->
            Text(entry.item.unitConversion.orEmpty(), modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
        ReceiptColumnKey.QUANTITY -> {
            if (isQtyEnabled) {
                TextField(
                    value = entry.qty,
                    onValueChange = onQtyChange,
                    modifier = textModifier.onFocusChanged {
                        if (it.isFocused) scope.launch {
                            delay(50.milliseconds)
                            entry.qty = entry.qty.copy(selection = TextRange(0, entry.qty.text.length))
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = textStyle,
                    singleLine = true,
                    colors = inputColors
                )
            } else {
                Text(entry.qty.text, modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
            }
        }
        ReceiptColumnKey.TOTAL_QTY ->
            Text(totalQty.toString(), modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
        ReceiptColumnKey.PCS ->
            Text(qty.toString(), modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
        ReceiptColumnKey.NOS ->
            Text((boxQty * conversion).toString(), modifier = textModifier, fontSize = fontSize, maxLines = valueMaxLines, overflow = valueOverflow, textAlign = column.alignment)
        ReceiptColumnKey.WEIGHT ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.DISCOUNT ->
            TextField(
                value = entry.itemDiscount,
                onValueChange = onDiscountChange,
                modifier = textModifier.onFocusChanged {
                    if (it.isFocused) scope.launch {
                        delay(50.milliseconds)
                        entry.itemDiscount = entry.itemDiscount.copy(selection = TextRange(0, entry.itemDiscount.text.length))
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = textStyle,
                singleLine = true,
                colors = inputColors
            )
        ReceiptColumnKey.FREE ->
            Text("0", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.COMPLEMENT ->
            Text(complement.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.TAX_RATE ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.AMOUNT ->
            Text(
                String.format(Locale.getDefault(), "%.2f", rowAmount),
                modifier = textModifier,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                maxLines = valueMaxLines,
                overflow = valueOverflow,
                textAlign = column.alignment
            )
        ReceiptColumnKey.DISC_AMOUNT ->
            Text(discAmount.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.GST_AMOUNT ->
            Text(gstAmount.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.SCHEME_PERCENT ->
            Text(schemePercent.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.SCHEME_AMOUNT ->
            Text(schemeAmount.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.ITEM_ID ->
            Text(entry.item.itemId ?: "", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.BATCH_ID ->
            Text(entry.selectedBatchId, modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.PRODUCT_COST ->
            Text(productCost.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.PROFIT ->
            Text(profit.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.TOTAL ->
            Text(total.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.CGST_PERCENT ->
            Text(cgstPercent.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.CGST_AMOUNT ->
            Text(cgstAmount.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.SGST_PERCENT ->
            Text(sgstPercent.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.SGST_AMOUNT ->
            Text(sgstAmount.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.IGST_PERCENT ->
            Text(igstPercent.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.IGST_AMOUNT ->
            Text(igstAmount.toString(), modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.HSN_CODE ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.SPARE_2 ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.CUSTOM ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        ReceiptColumnKey.STOCK, ReceiptColumnKey.ACTUAL, ReceiptColumnKey.SALES, ReceiptColumnKey.TAX, ReceiptColumnKey.FULL_NAME ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
        else ->
            Text("", modifier = textModifier, fontSize = fontSize, textAlign = column.alignment)
    }
}

@SuppressLint("DefaultLocale", "UnusedBoxWithConstraintsScope")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReceiptScreen(
    viewModel: SaleOrderViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onBack: () -> Unit,
    navController: NavHostController,
    sessionManager: SessionManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val allLedgers by viewModel.ledgerMasters.collectAsState()
    val allItems by viewModel.itemMasters.collectAsState()
    val areas by viewModel.distinctPlaces.collectAsState()
    val categories by viewModel.distinctCategories.collectAsState()
    val transactionSettings by viewModel.transactionSettings.collectAsState()
    val transactionValues by viewModel.transactionValues.collectAsState()
    val selectedTransactionSettingRows by viewModel.selectedTransactionSettingRows.collectAsState()
    val receiptTaxRatesByItem by viewModel.receiptTaxRatesByItem.collectAsState()
    val generalSettings by viewModel.generalSettings.collectAsState()
    val customers by viewModel.customersValue.collectAsState()
    val empid by viewModel.empValue.collectAsState()
    val availableTransactions by viewModel.availableTransactions.collectAsState()
    val selectedTransactionType by viewModel.selectedTransaction.collectAsState()
    val salesFormSettings by viewModel.salesFormSettings.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        var initialResumeReceived = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                initialResumeReceived = true
                viewModel.loadSalesFormSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (
            !initialResumeReceived &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            viewModel.loadSalesFormSettings()
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false
    val isProductEnabled = sessionManager.getInventorySetting()?.product ?: false
    val isBoxEnabled = true 
    val isQtyEnabled = true
    val isRateLock = true
    val configuredReceiptColumns = remember(salesFormSettings) {
        salesFormSettings?.takeIf { it.isNotEmpty() }?.let(::salesReceiptColumns)
    }
    val receiptTableColumns: List<ItemTableColumn> = configuredReceiptColumns.orEmpty()
    val confirmationTableColumns: List<ItemTableColumn> = configuredReceiptColumns.orEmpty()

    var selectedArea by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val filteredLedgers = remember(allLedgers, selectedArea) { if (selectedArea == null) allLedgers else allLedgers.filter { it.area == selectedArea } }
    val filteredItems = remember(allItems, selectedCategory) {
        val baseList = if (selectedCategory == null) allItems else allItems.filter { it.category == selectedCategory }
        baseList.filter { (it.stock ?: 0.0) > 0.0 }
    }

    var selectedLedger by remember { mutableStateOf<InvLedgerMaster?>(null) }
    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
    var boxQuantity by remember { mutableStateOf(TextFieldValue("")) }
    var quantity by remember { mutableStateOf(TextFieldValue("")) }
    var itemDiscountInput by remember { mutableStateOf(TextFieldValue("")) }
    var overallDiscount by remember { mutableStateOf(TextFieldValue("")) }

    val receiptItems = remember { mutableStateListOf<ReceiptItemState>() }
    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()
    val itemsVerticalScrollState = rememberScrollState()

    var showLedgerDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showAreaDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showBackDialog by remember { mutableStateOf(false) }
    var showDuplicateItemDialog by remember { mutableStateOf(false) }
    var showEmptyQtyDialog by remember { mutableStateOf(false) }
    var showBatchSelectionDialog by remember { mutableStateOf(false) }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var showTransactionTypeDialog by remember { mutableStateOf(false) }
    var showTransactionSettingsDialog by remember { mutableStateOf(false) }
    var isSavingReceipt by remember { mutableStateOf(false) }

    var ledgerSearchQuery by remember { mutableStateOf("") }
    var itemSearchQuery by remember { mutableStateOf("") }
    var areaSearchQuery by remember { mutableStateOf("") }
    var categorySearchQuery by remember { mutableStateOf("") }
    var transactionTypeSearch by remember { mutableStateOf("") }
    var selectedBatchForAdd by remember { mutableStateOf("") }
    var selectedBatchIdForAdd by remember { mutableStateOf("") }
    var pendingProductItem by remember { mutableStateOf<ReceiptItemState?>(null) }
    var pendingProductCount by remember { mutableStateOf(0) }

    val selectedReceiptSettings = remember(transactionSettings, selectedTransactionSettingRows) {
        transactionSettings.filter {
            it.row?.let { row -> row in selectedTransactionSettingRows } == true
        }
    }
    val availableReceiptSettings = remember(transactionSettings, selectedTransactionSettingRows) {
        transactionSettings.filter {
            it.row?.let { row -> row !in selectedTransactionSettingRows } == true
        }
    }
    val receiptTaxItemIds = receiptItems.mapNotNull { it.item.itemId }.distinct()
    val reservedQtys = remember { mutableStateMapOf<String, Double>() }

    fun commitReceiptItem(entry: ReceiptItemState, productEntries: List<ProductEntry> = emptyList()) {
        entry.productEntries = productEntries
        receiptItems.add(entry)
        val boxQty = entry.boxQty.text.toDoubleOrNull() ?: 0.0
        val qty = entry.qty.text.toDoubleOrNull() ?: 0.0
        val conversion = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
        entry.item.itemId?.let { itemId ->
            viewModel.syncTmpItem(
                itemId,
                (boxQty * conversion) + qty,
                batchId = entry.selectedBatch
            )
        }
        selectedItem = null
        selectedBatchForAdd = ""
        boxQuantity = TextFieldValue("")
        quantity = TextFieldValue("")
        itemDiscountInput = TextFieldValue("")
        scope.launch {
            itemsVerticalScrollState.animateScrollTo(itemsVerticalScrollState.maxValue)
        }
        showItemDialog = true
    }

    fun beginAddReceiptItem(item: InvItemMaster, batchId: String,batchNumber:String) {
        val boxQty = if (isBoxEnabled) boxQuantity.text.toIntOrNull() ?: 0 else 0
        val qty = if (isQtyEnabled) quantity.text.toIntOrNull() ?: 0 else if (!isBoxEnabled) 1 else 0
        val effectiveRate = getEffectiveRate(item, selectedLedger)
        val mrpForItem = if (isBatchEnabled) item.batchMrp ?: item.mrp ?: 0.0 else item.mrp ?: 0.0
        val discount = itemDiscountInput.text.toDoubleOrNull() ?: 0.0
        val entry = ReceiptItemState(
            item,
            boxQty,
            qty,
            effectiveRate,
            mrpForItem,
            discount,
            batchId,
            initialBatchId = batchNumber
        )
        val itemId = item.itemId
        if (!isProductEnabled || itemId.isNullOrBlank()) {
            commitReceiptItem(entry)
            return
        }
        scope.launch {
            try {
                if (!viewModel.requiresProductEntries(itemId)) {
                    commitReceiptItem(entry)
                    return@launch
                }
                val conversion = item.unitConversion?.toDoubleOrNull() ?: 1.0
                val totalUnits = (boxQty * conversion) + qty
                val productCount = totalUnits.toInt()
                if (
                    productCount <= 0 ||
                    (totalUnits - productCount.toDouble()) !in -0.000001..0.000001
                ) {
                    Toast.makeText(
                        context,
                        "Serialized product quantity must be a positive whole number",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
                pendingProductItem = entry
                pendingProductCount = productCount
                showProductEntryDialog = true
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.message ?: "Unable to load product settings",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Trigger dialog if multiple types exist and none is selected
    LaunchedEffect(availableTransactions, selectedTransactionType) {
        if (selectedTransactionType == null && availableTransactions.size > 1) {
            showTransactionTypeDialog = true
        }
    }

    BackHandler {
        if (receiptItems.isNotEmpty()) showBackDialog = true else { viewModel.clearTmpItems(); onBack() }
    }

    LaunchedEffect(selectedLedger) {
        receiptItems.forEach { entry -> entry.rate = TextFieldValue(getEffectiveRate(entry.item, selectedLedger).toString()) }
    }

    LaunchedEffect(receiptTaxItemIds) {
        viewModel.loadReceiptTaxRatesForItems(receiptTaxItemIds)
    }

    LaunchedEffect(showItemDialog) {
        if (showItemDialog) {
            allItems.forEach { item ->
                item.itemId?.let { id ->
                    val sum = viewModel.fetchReservedQty(id, batchId = item.batch?.firstOrNull()?.batchNumber?:"B1")
                    reservedQtys[id] = sum
                }
            }
        }
    }

    if (showTransactionTypeDialog) {
        AlertDialog(
            onDismissRequest = { if (selectedTransactionType != null) showTransactionTypeDialog = false },
            title = { Text("Select Transaction Type") },
            text = {
                Column {
                    OutlinedTextField(
                        value = transactionTypeSearch,
                        onValueChange = { transactionTypeSearch = it },
                        placeholder = { Text("Search type...") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            val filtered = availableTransactions.filter { 
                                it.transactionName?.contains(transactionTypeSearch, ignoreCase = true) == true 
                            }
                            items(filtered) { trans ->
                                ListItem(
                                    headlineContent = { Text(trans.transactionName ?: "") },
                                    supportingContent = { Text(trans.fullname ?: "", style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.clickable {
                                        viewModel.onTransactionSelected(trans)
                                        showTransactionTypeDialog = false
                                        transactionTypeSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { if (selectedTransactionType != null) TextButton(onClick = { showTransactionTypeDialog = false }) { Text("Close") } }
        )
    }

    if (showTransactionSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showTransactionSettingsDialog = false },
            title = { Text("Add Transaction Setting") },
            text = {
                if (availableReceiptSettings.isEmpty()) {
                    Text("No more visible transaction settings are available.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                        items(
                            items = availableReceiptSettings,
                            key = { it.row ?: it.id?.toString().orEmpty() }
                        ) { setting ->
                            ListItem(
                                headlineContent = {
                                    Text(setting.displayName?.takeIf { it.isNotBlank() }
                                        ?: setting.name.orEmpty())
                                },
                                supportingContent = {
                                    setting.tableName
                                        ?.takeIf { it.isNotBlank() }
                                        ?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                },
                                modifier = Modifier.clickable {
                                    setting.row?.let {
                                        viewModel.setTransactionSettingSelected(it, true)
                                    }
                                    showTransactionSettingsDialog = false
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTransactionSettingsDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Create Order", color = SurfaceLight)
                        selectedTransactionType?.let { Text(it.transactionName ?: "", fontSize = 11.sp, color = SurfaceLight.copy(0.8f)) }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (receiptItems.isNotEmpty()) showBackDialog = true else { viewModel.clearTmpItems(); onBack() } }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SurfaceLight)
                    }
                },
                actions = {
                    IconButton(onClick = { showTransactionTypeDialog = true }) { Icon(Icons.Default.SettingsApplications, contentDescription = "Type", tint = SurfaceLight) }
                    IconButton(onClick = { navController.navigate("sales_list") }) { Icon(Icons.Default.EditNote, contentDescription = "Edit", tint = SurfaceLight) }
                    IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when (val state = uiState) {
                is SaleOrderViewModel.UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PrimaryGreen) }
                is SaleOrderViewModel.UiState.Error -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Error, contentDescription = "Error", tint = Color.Red, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(state.message, textAlign = TextAlign.Center, color = Color.Gray)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { viewModel.loadDetails() }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) { Text("Retry") }
                    }
                }
                is SaleOrderViewModel.UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedCard(onClick = { showAreaDialog = true }, modifier = Modifier.weight(1f)) {
                                        Box(modifier = Modifier.padding(12.dp)) { Text(selectedArea ?: "All Areas", style = MaterialTheme.typography.bodyMedium) }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                OutlinedCard(onClick = { showLedgerDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row { Text("Customer ", style = MaterialTheme.typography.labelMedium); Text("*", color = Color.Red, style = MaterialTheme.typography.labelMedium) }
                                            Text(selectedLedger?.ledgerName ?: "Tap to Select Customer", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                            if (selectedLedger != null) {
                                                Text("Rate Type: ${selectedLedger?.rateType ?: "Default"}", style = MaterialTheme.typography.bodySmall)
                                                Text("Outstanding: ${selectedLedger?.outstanding ?: "0.00"}", style = MaterialTheme.typography.bodySmall, color = Color.Red)
                                            }
                                        }
                                        if (selectedLedger != null) Text(selectedLedger?.place ?: "", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedCard(onClick = { showCategoryDialog = true }, modifier = Modifier.weight(1f)) {
                                        Box(modifier = Modifier.padding(12.dp)) { Text(selectedCategory ?: "All Categories", style = MaterialTheme.typography.bodyMedium) }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { if (selectedLedger == null) Toast.makeText(context, "Select ledger before select item", Toast.LENGTH_SHORT).show() else showItemDialog = true },
                                        modifier = Modifier.weight(1f).height(60.dp),
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Row {
                                            val selectedItemLabel = when {
                                                selectedItem == null -> "Select Item"
                                                isBatchEnabled && selectedBatchForAdd.isNotBlank() ->
                                                    "${selectedItem?.itemName.orEmpty()} · Batch $selectedBatchForAdd"
                                                else -> selectedItem?.itemName.orEmpty()
                                            }
                                            Text(selectedItemLabel)
                                            if (selectedItem == null) Text(" *", color = Color.Red)
                                        }
                                    }
                                    BarcodeScannerButton(
                                        onBarcodeScanned = { code ->
                                            if (selectedLedger == null) {
                                                Toast.makeText(context, "Select ledger before scan item", Toast.LENGTH_SHORT).show()
                                                return@BarcodeScannerButton
                                            }
                                            val foundItem = allItems.find { it.itemCode?.equals(code, ignoreCase = true) == true }
                                            if (foundItem != null) {
                                                selectedItem = foundItem
                                                selectedBatchForAdd = ""
                                                if (isBatchEnabled) showBatchSelectionDialog = true
                                                Toast.makeText(context, "Item found: ${foundItem.itemName}", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Item not found for barcode: $code", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onError = { error -> Toast.makeText(context, error, Toast.LENGTH_SHORT).show() },
                                        tint = PrimaryGreen
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    if (isBoxEnabled) {
                                        OutlinedTextField(
                                            value = boxQuantity,
                                            onValueChange = { boxQuantity = it },
                                            label = { Text("Box") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) { scope.launch { delay(50); boxQuantity = boxQuantity.copy(selection = TextRange(0, boxQuantity.text.length)) } } },
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    if (isQtyEnabled) {
                                        OutlinedTextField(
                                            value = quantity,
                                            onValueChange = { quantity = it },
                                            label = { Text("Qty") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) { scope.launch { delay(50); quantity = quantity.copy(selection = TextRange(0, quantity.text.length)) } } },
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    OutlinedTextField(
                                        value = itemDiscountInput,
                                        onValueChange = { itemDiscountInput = it },
                                        label = { Text("Disc") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) { scope.launch { delay(50); itemDiscountInput = itemDiscountInput.copy(selection = TextRange(0, itemDiscountInput.text.length)) } } },
                                        singleLine = true
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            if (selectedLedger == null) { Toast.makeText(context, "Select ledger before select item", Toast.LENGTH_SHORT).show(); return@IconButton }
                                            if (boxQuantity.text == "" && quantity.text == "") { showEmptyQtyDialog = true; return@IconButton }
                                            val item = selectedItem
                                            if (item == null) { Toast.makeText(context, "Please select an item", Toast.LENGTH_SHORT).show(); return@IconButton }

                                            val existingItem = receiptItems.find { it.item.itemId == item.itemId }
                                            if (existingItem != null) {
                                                showDuplicateItemDialog = true
                                            } else if (isBatchEnabled) {
                                                if (selectedBatchForAdd.isBlank()) {
                                                    showBatchSelectionDialog = true
                                                } else {
                                                    beginAddReceiptItem(item, selectedBatchForAdd,selectedBatchIdForAdd)
                                                }
                                            } else {
                                                beginAddReceiptItem(item, "B1","B1")
                                            }
                                        },
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    ) { Icon(Icons.Default.Add, contentDescription = "Add Item", tint = SuccessGreen) }
                                }
                            }
                        }

                        // Table Header
                        item {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val rowColumns = remember(receiptTableColumns, maxWidth) {
                                    fitReceiptColumnsToRow(receiptTableColumns, maxWidth)
                                }
                                Surface(color = grey, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(horizontalScrollState).padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowColumns.forEach {
                                            ReceiptTableColumnHeader(it, confirmation = false)
                                        }
                                        Spacer(modifier = Modifier.width(48.dp))
                                    }
                                }
                            }
                        }

                        // Table Items
                        item {
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp)
                            ) {
                                val rowColumns = remember(receiptTableColumns, maxWidth) {
                                    fitReceiptColumnsToRow(receiptTableColumns, maxWidth)
                                }
                                Column(modifier = Modifier.verticalScroll(itemsVerticalScrollState)) {
                                    receiptItems.forEachIndexed { index, entry ->
                                        val amount = calculateRowAmount(if (isBoxEnabled) entry.boxQty.text else "0", if (isQtyEnabled) entry.qty.text else entry.qty.text, entry.rate.text, entry.item.unitConversion, entry.itemDiscount.text)
                                        val onBoxQtyChange: (TextFieldValue) -> Unit = { value ->
                                            entry.boxQty = value
                                            val bQ = value.text.toDoubleOrNull() ?: 0.0
                                            val q = entry.qty.text.toDoubleOrNull() ?: 0.0
                                            val conv = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
                                            viewModel.syncTmpItem(entry.item.itemId!!, (bQ * conv) + q, batchId = entry.selectedBatch)
                                        }
                                        val onQtyChange: (TextFieldValue) -> Unit = { value ->
                                            entry.qty = value
                                            val bQ = entry.boxQty.text.toDoubleOrNull() ?: 0.0
                                            val q = value.text.toDoubleOrNull() ?: 0.0
                                            val conv = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
                                            viewModel.syncTmpItem(entry.item.itemId!!, (bQ * conv) + q, batchId = entry.selectedBatch)
                                        }
                                        Column {
                                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(horizontalScrollState).padding(vertical = 4.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                rowColumns.forEach { column ->
                                                    ReceiptTableCell(
                                                        column = column,
                                                        entry = entry,
                                                        rowIndex = index,
                                                        rowAmount = amount,
                                                        confirmation = false,
                                                        isBatchEnabled = isBatchEnabled,
                                                        isBoxEnabled = isBoxEnabled,
                                                        isQtyEnabled = isQtyEnabled,
                                                        isRateLock = isRateLock,
                                                        showBatchUnderItemName = configuredReceiptColumns == null,
                                                        scope = scope,
                                                        onBoxQtyChange = onBoxQtyChange,
                                                        onQtyChange = onQtyChange,
                                                        onRateChange = { entry.rate = it },
                                                        onDiscountChange = { entry.itemDiscount = it },
                                                        onBatchClick = {
                                                            selectedItem = entry.item
                                                            selectedBatchForAdd = entry.selectedBatch
                                                            showBatchSelectionDialog = true
                                                        }
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.removeTmpItem(entry.item.itemId ?:""); receiptItems.remove(entry) }, modifier = Modifier.size(40.dp).padding(start = 8.dp)) { Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red, modifier = Modifier.size(18.dp)) }
                                            }
                                            HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray)
                                        }
                                    }
                                }
                            }
                        }

                        // Totals and Buttons
                        item {
                            val taxInclusive = generalSettings?.is_tax_included ?: false
                            val isInterstate = selectedLedger?.igstStatus == "YES"
                            val rowTaxResults = receiptItems.map { entry ->
                                val rowAmount = calculateRowAmount(
                                    if (isBoxEnabled) entry.boxQty.text else "0",
                                    entry.qty.text,
                                    entry.rate.text,
                                    entry.item.unitConversion,
                                    entry.itemDiscount.text
                                )
                                val tax = entry.item.itemId?.let { receiptTaxRatesByItem[it] }
                                calculateGst(
                                    amount = rowAmount,
                                    gstRate = tax?.tax_per ?: 0.0,
                                    isInclusive = taxInclusive,
                                    sgst = tax?.sgst_per ?: 0.0,
                                    cgst = tax?.cgst_per ?: 0.0
                                )
                            }
                            val totalAmount = rowTaxResults.sumOf { it.basePrice }
                            val totalTaxAmount = rowTaxResults.sumOf { it.gstAmount }
                            val cgstAmount = if (isInterstate) 0.0 else rowTaxResults.sumOf { it.cgst }
                            val sgstAmount = if (isInterstate) 0.0 else rowTaxResults.sumOf { it.sgst }
                            val igstAmount = if (isInterstate) totalTaxAmount else 0.0
                            val amountSettings = selectedReceiptSettings.filter {
                                viewModel.isAmountTransactionSetting(it)
                            }
                            val amountSettingValues = amountSettings.map { setting ->
                                setting to viewModel.transactionSettingAmount(setting, totalAmount)
                            }
                            val extraCharges = amountSettingValues.sumOf { it.second }
                            val overallDiscVal = overallDiscount.text.toDoubleOrNull() ?: 0.0
                            val outstandingAmt = selectedLedger?.outstanding.toSafeDouble()
                            val grandTotal =
                                totalAmount + totalTaxAmount + extraCharges + outstandingAmt - overallDiscVal
                            Column(modifier = Modifier.padding(16.dp)) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Order Summary",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = { showTransactionSettingsDialog = true },
                                                enabled = availableReceiptSettings.isNotEmpty()
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = "Add transaction setting",
                                                    tint = PrimaryGreen
                                                )
                                            }
                                        }
                                        ReceiptSummaryRow("Subtotal", totalAmount)
                                        ReceiptSummaryRow("CGST", cgstAmount)
                                        ReceiptSummaryRow("SGST", sgstAmount)
                                        ReceiptSummaryRow("IGST", igstAmount)
                                        amountSettingValues.forEach { (setting, amount) ->
                                            ReceiptSummaryRow(
                                                setting.displayName?.takeIf { it.isNotBlank() }
                                                    ?: setting.name.orEmpty(),
                                                amount
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Total Discount:", style = MaterialTheme.typography.titleSmall)
                                            OutlinedTextField(
                                                value = overallDiscount,
                                                onValueChange = { overallDiscount = it },
                                                modifier = Modifier.width(100.dp).height(50.dp),
                                                textStyle = TextStyle(
                                                    fontSize = 14.sp,
                                                    textAlign = TextAlign.End
                                                ),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number
                                                ),
                                                singleLine = true
                                            )
                                        }
                                        if (outstandingAmt != 0.0) {
                                            ReceiptSummaryRow("Outstanding", outstandingAmt, Color.Red)
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Total:",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "₹ " + String.format(Locale.getDefault(), "%.2f", grandTotal),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (selectedReceiptSettings.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        selectedReceiptSettings.forEach { setting ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    setting.displayName?.takeIf { it.isNotBlank() }
                                                        ?: setting.name.orEmpty(),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                IconButton(
                                                    onClick = {
                                                        setting.row?.let {
                                                            viewModel.setTransactionSettingSelected(it, false)
                                                        }
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove transaction setting",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        TransactionSettingsCard(
                                            settings = selectedReceiptSettings,
                                            values = transactionValues,
                                            onValueChange = viewModel::onTransactionValueChange,
                                            customers = customers,
                                            staff = empid,
                                            ledgers = allLedgers,
                                            partyLedger = selectedLedger,
                                            storeSelectedIdsForLookupTables = true
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = { showConfirmDialog = true }, enabled = selectedLedger != null && receiptItems.isNotEmpty() && selectedTransactionType != null, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) { Text("Confirm Order", style = MaterialTheme.typography.titleMedium) }
                                Spacer(modifier = Modifier.height(32.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchSelectionDialog) {
        AlertDialog(
            onDismissRequest = { showBatchSelectionDialog = false },
            title = { Text("Select Batch") },
            text = {
                Column {
                    val availableBatches = selectedItem?.batch.orEmpty()
                    if (availableBatches.isEmpty()) {
                        Text(
                            "No batches are available for this item.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        availableBatches.forEach { batch ->
                            ListItem(
                                headlineContent = { Text(batch.batchNumber) },
                                supportingContent = { Text("Stock: ${batch.stock}") },
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val existingEntry = receiptItems.find {
                                        it.item.itemId == selectedItem?.itemId
                                    }
                                    if (existingEntry != null) {
                                        existingEntry.selectedBatch = batch.batchNumber
                                        val boxQty =
                                            existingEntry.boxQty.text.toDoubleOrNull() ?: 0.0
                                        val qty = existingEntry.qty.text.toDoubleOrNull() ?: 0.0
                                        val conversion =
                                            existingEntry.item.unitConversion?.toDoubleOrNull()
                                                ?: 1.0
                                        existingEntry.item.itemId?.let { itemId ->
                                            viewModel.syncTmpItem(
                                                itemId,
                                                (boxQty * conversion) + qty,
                                                batchId = batch.batchNumber
                                            )
                                        }
                                        selectedItem = null
                                        selectedBatchForAdd = ""
                                    } else {
                                        selectedBatchForAdd = batch.batchNumber
                                        selectedBatchIdForAdd = batch.batchNo
                                    }
                                    showBatchSelectionDialog = false
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBatchSelectionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showProductEntryDialog && pendingProductItem != null) {
        val pendingEntry = pendingProductItem!!
        ProductEntryDialogs(
            itemName = pendingEntry.item.itemName.orEmpty(),
            count = pendingProductCount,
            initialEntries = pendingEntry.productEntries,
            onConfirm = { entries ->
                showProductEntryDialog = false
                pendingProductItem = null
                commitReceiptItem(pendingEntry, entries)
            },
            onDismiss = {
                showProductEntryDialog = false
                pendingProductItem = null
            }
        )
    }

    if (showDuplicateItemDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicateItemDialog = false },
            title = { Text("Item Already Added") },
            text = { Text("This item is already in the list. Do you want to add the current quantity to it?") },
            confirmButton = {
                Button(onClick = {
                    val bQToAdd = if (isBoxEnabled) (boxQuantity.text.toIntOrNull() ?: 0) else 0
                    val qToAdd = if (isQtyEnabled) (quantity.text.toIntOrNull() ?: 0) else 0
                    val discToAdd = itemDiscountInput.text.toDoubleOrNull() ?: 0.0
                    val existingEntry = receiptItems.find { it.item.itemId == selectedItem?.itemId }
                    existingEntry?.let { entry ->
                        val currentBox = entry.boxQty.text.toIntOrNull() ?: 0
                        val currentQty = entry.qty.text.toIntOrNull() ?: 0
                        val currentDisc = entry.itemDiscount.text.toDoubleOrNull() ?: 0.0
                        val newBoxVal = currentBox + bQToAdd; val newQtyVal = currentQty + qToAdd
                        entry.boxQty = TextFieldValue(newBoxVal.toString()); entry.qty = TextFieldValue(newQtyVal.toString()); entry.itemDiscount = TextFieldValue((currentDisc + discToAdd).toString())
                        val conv = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
                        viewModel.syncTmpItem(entry.item.itemId!!, (newBoxVal * conv) + newQtyVal, batchId = entry.selectedBatch)
                    }
                    selectedItem = null; boxQuantity = TextFieldValue(""); quantity = TextFieldValue(""); itemDiscountInput = TextFieldValue("")
                    showDuplicateItemDialog = false; Toast.makeText(context, "Quantity Updated", Toast.LENGTH_SHORT).show(); showItemDialog = true
                }) { Text("YES") }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateItemDialog = false; selectedItem = null; boxQuantity = TextFieldValue(""); quantity = TextFieldValue(""); itemDiscountInput = TextFieldValue("") }) { Text("CANCEL") }
            }
        )
    }

    if (showEmptyQtyDialog) AlertDialog(onDismissRequest = { showEmptyQtyDialog = false }, title = { Text("Empty Quantity") }, text = { Text("Please enter Box or Qty to add the item.") }, confirmButton = { Button(onClick = { showEmptyQtyDialog = false }) { Text("OK") } })

    if (showConfirmDialog) {
        val totalCount = receiptItems.size; val totalBoxQty = receiptItems.sumOf { it.boxQty.text.toIntOrNull() ?: 0 }; val totalUnitQty = receiptItems.sumOf { it.qty.text.toIntOrNull() ?: 0 }; val overallDiscVal = overallDiscount.text.toDoubleOrNull() ?: 0.0; val dialogScrollState = rememberScrollState()
        AlertDialog(
            onDismissRequest = { if (!isSavingReceipt) showConfirmDialog = false },
            title = { Text("Confirm Selected Items") },
            text = {
                Column {
                    Text("Customer: ${selectedLedger?.ledgerName}", fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.heightIn(max = 300.dp)) {
                        LazyColumn {
                            item {
                                Row(modifier = Modifier.background(grey).horizontalScroll(dialogScrollState).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    confirmationTableColumns.forEach { ReceiptTableColumnHeader(it, confirmation = true) }
                                    Spacer(modifier = Modifier.width(40.dp))
                                }
                            }
                            itemsIndexed(receiptItems) { index, entry ->
                                val rowAmount = calculateRowAmount(if (isBoxEnabled) entry.boxQty.text else "0", if (isQtyEnabled) entry.qty.text else entry.qty.text, entry.rate.text, entry.item.unitConversion, entry.itemDiscount.text)
                                val onBoxQtyChange: (TextFieldValue) -> Unit = { value ->
                                    entry.boxQty = value
                                    val bQ = value.text.toDoubleOrNull() ?: 0.0
                                    val q = entry.qty.text.toDoubleOrNull() ?: 0.0
                                    val conv = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
                                    viewModel.syncTmpItem(entry.item.itemId!!, (bQ * conv) + q, batchId = entry.selectedBatch)
                                }
                                val onQtyChange: (TextFieldValue) -> Unit = { value ->
                                    entry.qty = value
                                    val bQ = entry.boxQty.text.toDoubleOrNull() ?: 0.0
                                    val q = value.text.toDoubleOrNull() ?: 0.0
                                    val conv = entry.item.unitConversion?.toDoubleOrNull() ?: 1.0
                                    viewModel.syncTmpItem(entry.item.itemId!!, (bQ * conv) + q, batchId = entry.selectedBatch)
                                }
                                Row(modifier = Modifier.horizontalScroll(dialogScrollState).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    confirmationTableColumns.forEach { column ->
                                        ReceiptTableCell(
                                            column = column,
                                            entry = entry,
                                            rowIndex = index,
                                            rowAmount = rowAmount,
                                            confirmation = true,
                                            isBatchEnabled = isBatchEnabled,
                                            isBoxEnabled = isBoxEnabled,
                                            isQtyEnabled = isQtyEnabled,
                                            isRateLock = isRateLock,
                                            showBatchUnderItemName = false,
                                            scope = scope,
                                            onBoxQtyChange = onBoxQtyChange,
                                            onQtyChange = onQtyChange,
                                            onRateChange = { entry.rate = it },
                                            onDiscountChange = { entry.itemDiscount = it }
                                        )
                                    }
                                    IconButton(onClick = { viewModel.removeTmpItem(entry.item.itemId!!); receiptItems.remove(entry); if (receiptItems.isEmpty()) showConfirmDialog = false }, modifier = Modifier.size(32.dp).padding(start = 4.dp)) { Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red, modifier = Modifier.size(16.dp)) }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp)); Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Total Items: $totalCount", fontWeight = FontWeight.Bold, fontSize = 12.sp); if (isBoxEnabled) Text("Total Box: " + String.format("%.2f", totalBoxQty.toDouble()), fontWeight = FontWeight.Bold, fontSize = 12.sp); if (isQtyEnabled) Text("Total Qty: " + String.format("%.2f", totalUnitQty.toDouble()), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (isSavingReceipt) return@Button
                    selectedLedger?.let { ledger ->
                        isSavingReceipt = true
                        val itemsToSave = receiptItems.map { receiptItem ->
                            val boxQty = receiptItem.boxQty.text.toDoubleOrNull() ?: 0.0
                            val unitQty = receiptItem.qty.text.toDoubleOrNull() ?: 0.0
                            val conversion = receiptItem.item.unitConversion?.toDoubleOrNull() ?: 1.0
                            val totalQty = (boxQty * conversion) + unitQty
                            val discount =
                                receiptItem.itemDiscount.text.toDoubleOrNull() ?: 0.0
                            SalesOrderItem(
                                item = receiptItem.item,
                                boxQty = boxQty,
                                unitQty = unitQty,
                                rate = receiptItem.rate.text.toDoubleOrNull() ?: 0.0,
                                totalQty = totalQty,
                                mrp = receiptItem.mrp.text.toDoubleOrNull() ?: 0.0,
                                amount = calculateRowAmount(
                                    receiptItem.boxQty.text,
                                    receiptItem.qty.text,
                                    receiptItem.rate.text,
                                    receiptItem.item.unitConversion ?: "1",
                                    receiptItem.itemDiscount.text
                                ),
                                discount = discount,
                                batchId = receiptItem.selectedBatchId,
                                batchNumber = receiptItem.selectedBatch,
                                productEntries = receiptItem.productEntries
                            )
                        }
                        viewModel.saveNewSalesReceipt(
                            ledger = ledger,
                            items = itemsToSave,
                            overDiscount = overallDiscVal,
                            onSuccess = {
                                val prevTransaction = selectedTransactionType
                                isSavingReceipt = false
                                receiptItems.clear()
                                selectedItem = null
                                selectedLedger = null
                                boxQuantity = TextFieldValue("")
                                quantity = TextFieldValue("")
                                overallDiscount = TextFieldValue("")
                                reservedQtys.clear()
                                viewModel.resetTransactionSettingsAfterSave()
                                viewModel.loadDetails(prevTransaction)
                                showConfirmDialog = false
                                Toast.makeText(
                                    context,
                                    "Order Saved Successfully",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onFailure = { message ->
                                isSavingReceipt = false
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                }, enabled = !isSavingReceipt) {
                    Text(if (isSavingReceipt) "SAVING…" else "SAVE")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    enabled = !isSavingReceipt
                ) { Text("CANCEL") }
            }
        )
    }

    if (showBackDialog) AlertDialog(onDismissRequest = { showBackDialog = false }, title = { Text("Exit Screen?") }, text = { Text("You have unsaved items. Are you sure you want to go back?") }, confirmButton = { Button(onClick = { showBackDialog = false; viewModel.clearTmpItems(); onBack() }) { Text("YES") } }, dismissButton = { TextButton(onClick = { showBackDialog = false }) { Text("NO") } })

    if (showLedgerDialog) {
        val filteredBySearch = remember(filteredLedgers, ledgerSearchQuery) { filteredLedgers.filter { it.ledgerName?.contains(ledgerSearchQuery, ignoreCase = true) == true } }
        AlertDialog(
            onDismissRequest = { showLedgerDialog = false; ledgerSearchQuery = "" },
            title = { Text("Select Customer") },
            text = {
                Column {
                    OutlinedTextField(value = ledgerSearchQuery, onValueChange = { ledgerSearchQuery = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), placeholder = { Text("Search Customer") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, trailingIcon = { if (ledgerSearchQuery.isNotEmpty()) { IconButton(onClick = { ledgerSearchQuery = "" }) { Icon(Icons.Default.Close, contentDescription = null) } } }, singleLine = true)
                    Box(modifier = Modifier.heightIn(max = 400.dp)) { LazyColumn { items(filteredBySearch) { ledger -> ListItem(headlineContent = { Text(ledger.ledgerName ?: "") }, supportingContent = { Text("${ledger.place ?: ""} | Type: ${ledger.rateType ?: "Default"}") }, trailingContent = { Text("OutStanding: ${ledger.outstanding ?: "0"}") }, modifier = Modifier.fillMaxWidth().clickable { selectedLedger = ledger; showLedgerDialog = false; ledgerSearchQuery = "" }); HorizontalDivider() } } }
                }
            },
            confirmButton = { TextButton(onClick = { showLedgerDialog = false; ledgerSearchQuery = "" }) { Text("Cancel") } }
        )
    }

    if (showItemDialog) {
        val filteredBySearch = remember(filteredItems, itemSearchQuery) { filteredItems.filter { it.itemName?.contains(itemSearchQuery, ignoreCase = true) == true } }
        AlertDialog(
            onDismissRequest = { showItemDialog = false; itemSearchQuery = "" },
            title = { Text("Select Item") },
            text = {
                Column {
                    OutlinedTextField(value = itemSearchQuery, onValueChange = { itemSearchQuery = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), placeholder = { Text("Search Item") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, trailingIcon = { if (itemSearchQuery.isNotEmpty()) { IconButton(onClick = { itemSearchQuery = "" }) { Icon(Icons.Default.Close, contentDescription = null) } } }, singleLine = true)
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredBySearch) { item ->
                                val effectiveRate = getEffectiveRate(item, selectedLedger)
                                val isSelected = receiptItems.any { it.item.itemId == item.itemId }
                                val otherReserved = reservedQtys[item.itemId ?: ""] ?: 0.0
                                
                                ListItem(
                                    headlineContent = { Text(item.itemName ?: "", color = if (isSelected) SuccessGreen else Color.Black, fontWeight = FontWeight.Bold) },
                                    supportingContent = { 
                                        Column {
                                            Text("Stock: ${item.stock} | Conv: ${item.unitConversion}", color = if (isSelected) SuccessGreen else Color.Black)
                                            if (otherReserved > 0.0) {
                                                Text("Reserved by others: $otherReserved", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    trailingContent = { Row(verticalAlignment = Alignment.CenterVertically) { Text("₹$effectiveRate", color = if (isSelected) SuccessGreen else Color.Black); if (isSelected) { Spacer(modifier = Modifier.width(8.dp)); Icon(Icons.Default.CheckCircle, contentDescription = "Added", tint = SuccessGreen, modifier = Modifier.size(16.dp)) } } },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedItem = item
                                        selectedBatchForAdd = ""
                                        showItemDialog = false
                                        itemSearchQuery = ""
                                        if (isBatchEnabled) showBatchSelectionDialog = true
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showItemDialog = false; itemSearchQuery = "" }) { Text("Cancel") } }
        )
    }

    if (showAreaDialog) {
        val filteredBySearch = remember(areas, areaSearchQuery) { areas.filter { it.contains(areaSearchQuery, ignoreCase = true) } }
        AlertDialog(
            onDismissRequest = { showAreaDialog = false; areaSearchQuery = "" },
            title = { Text("Select Area") },
            text = {
                Column {
                    OutlinedTextField(value = areaSearchQuery, onValueChange = { areaSearchQuery = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), placeholder = { Text("Search Area") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, trailingIcon = { if (areaSearchQuery.isNotEmpty()) { IconButton(onClick = { areaSearchQuery = "" }) { Icon(Icons.Default.Close, contentDescription = null) } } }, singleLine = true)
                    Box(modifier = Modifier.heightIn(max = 400.dp)) { LazyColumn { if (areaSearchQuery.isEmpty()) { item { ListItem(headlineContent = { Text("All Areas") }, modifier = Modifier.fillMaxWidth().clickable { selectedArea = null; showAreaDialog = false; areaSearchQuery = "" }); HorizontalDivider() } }; items(filteredBySearch) { area -> ListItem(headlineContent = { Text(area) }, modifier = Modifier.fillMaxWidth().clickable { selectedArea = area; showAreaDialog = false; areaSearchQuery = ""; if (selectedLedger?.place != area) selectedLedger = null }); HorizontalDivider() } } }
                }
            },
            confirmButton = { TextButton(onClick = { showAreaDialog = false; areaSearchQuery = "" }) { Text("Cancel") } }
        )
    }

    if (showCategoryDialog) {
        val filteredBySearch = remember(categories, categorySearchQuery) { categories.filter { it.contains(categorySearchQuery, ignoreCase = true) } }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false; categorySearchQuery = "" },
            title = { Text("Select Category") },
            text = {
                Column {
                    OutlinedTextField(value = categorySearchQuery, onValueChange = { categorySearchQuery = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), placeholder = { Text("Search Category") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, trailingIcon = { if (categorySearchQuery.isNotEmpty()) { IconButton(onClick = { categorySearchQuery = "" }) { Icon(Icons.Default.Close, contentDescription = null) } } }, singleLine = true)
                    Box(modifier = Modifier.heightIn(max = 400.dp)) { LazyColumn { if (categorySearchQuery.isEmpty()) { item { ListItem(headlineContent = { Text("All Categories") }, modifier = Modifier.fillMaxWidth().clickable { selectedCategory = null; showCategoryDialog = false; categorySearchQuery = "" }); HorizontalDivider() } }; items(filteredBySearch) { category -> ListItem(headlineContent = { Text(category) }, modifier = Modifier.fillMaxWidth().clickable { selectedCategory = category; showCategoryDialog = false; categorySearchQuery = ""; if (selectedItem?.category != category) selectedItem = null }); HorizontalDivider() } } }
                }
            },
            confirmButton = { TextButton(onClick = { showCategoryDialog = false; categorySearchQuery = "" }) { Text("Cancel") } }
        )
    }
}
