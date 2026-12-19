package com.resb.agencyonline.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import com.resb.agencyonline.model.FormSettings
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.TableFormSettingsViewModel

private val DECIMAL_REGEX = Regex("^\\d*\\.?\\d*$")

enum class ItemTableColumnKey {
    SERIAL,              // 0 - S.No
    ITEM_CODE,           // 1 - Item Code
    ITEM_NAME,           // 2 - Item Name
    UNIT,                // 3 - Unit
    BATCH,               // 4 - Batch
    EXPIRY,              // 5 - Expiry
    MRP,                 // 6 - MRP
    RATE,                // 7 - Rate
    COST_RATE,           // 8 - Cost Rate
    BOX,                 // 9 - Box
    CONVERSION,          // 10 - Conv
    QUANTITY,            // 11 - Qty
    TOTAL_QTY,           // 12 - Total Qty (Box + Qty)
    WEIGHT,              // 13 - Weight
    DISCOUNT,            // 14 - Disc
    FREE,                // 15 - Free
    COMPLEMENT,          // 16 - Complement
    TAX_RATE,            // 17 - Gst %
    AMOUNT,              // 18 - Amount
    DISC_AMOUNT,         // 19 - Disc Amount
    GST_AMOUNT,          // 20 - Gst Amount
    SCHEME_PERCENT,      // 21 - Scheme %
    SCHEME_AMOUNT,       // 22 - Scheme Amt
    ITEM_ID,             // 24 - Item id
    BATCH_ID,            // 25 - Batch id
    PRODUCT_COST,        // 27 - Product Cost
    TOTAL,              // 28 - Profit
    PROFIT,              // 29 - Total
    CGST_PERCENT,        // 30 - CGST %
    CGST_AMOUNT,         // 31 - CGST Amt
    SGST_PERCENT,        // 32 - SGST %
    SGST_AMOUNT,         // 33 - SGST Amt
    IGST_PERCENT,        // 34 - IGST %
    IGST_AMOUNT,         // 35 - IGST Amt
    HSN_CODE,            // 36 - HSN
    SPARE_2,             // 37 - Spare 2
    PCS,                 // Legacy
    NOS,                 // Legacy
    STOCK,               // Legacy
    ACTUAL,              // Legacy
    SALES,               // Legacy
    TAX,                 // Legacy
    CUSTOM,
    FULL_NAME
}

fun itemTableValues(
    vararg values: Pair<ItemTableColumnKey, String?>
): Map<ItemTableColumnKey, String> =
    values.mapNotNull { (key, value) -> value?.let { key to it } }.toMap()

fun getBaseFormName(formName: String): String {
    return when (formName.trim().uppercase()) {
        "PURCHASE EDIT" -> "Item Purchase"
        "SALES EDIT" -> "Item Sales"
        "PURCHASE RTU EDIT", "PURCHASE RETURN EDIT" -> "Item Purchase Return"
        "SALES RETURN EDIT" -> "Item Sales Return"
        "PHYSICAL STOCK EDIT" -> "Physical Stock"
        "STOCK JOURNAL EDIT" -> "Stock Journal"
        else -> formName
    }
}

@Composable
fun rememberTableFormSettings(formName: String): List<FormSettings>? {
    val viewModel: TableFormSettingsViewModel = hiltViewModel()
    val state = viewModel.state.collectAsState().value
    val targetForm = remember(formName) { getBaseFormName(formName) }
    LaunchedEffect(targetForm) {
        viewModel.load(targetForm, forceRefresh = false)
    }
    return state.settings.takeIf { state.formName == targetForm }
}

data class ItemTableColumn(
    val key: ItemTableColumnKey,
    val title: String,
    val width: Dp = minimumItemTableColumnWidth(key),
    val alignment: TextAlign = TextAlign.Start
)

private fun itemTableColumnKeyForHeading(
    heading: String,
    formName: String
): ItemTableColumnKey {
    val normalized = heading.filter(Char::isLetterOrDigit).uppercase()
    return when (normalized) {
        "SNO", "SLNO", "SRNO", "SERIAL", "SERIALNO", "NO" ->
            ItemTableColumnKey.SERIAL
        "ITEMCODE", "CODE", "SKU", "PRODUCTCODE" ->
            ItemTableColumnKey.ITEM_CODE
        "ITEMNAME", "ITEM", "PARTICULARS", "DESCRIPTION", "PRODUCTNAME", "NAME" ->
            ItemTableColumnKey.ITEM_NAME
        "UNIT", "PKG", "PACKAGE", "UOM" ->
            ItemTableColumnKey.UNIT
        "BATCH", "BATCHNO", "BATCHNUMBER", "LOT", "LOTNO" ->
            ItemTableColumnKey.BATCH
        "EXPIRY", "EXP", "EXPDATE", "EXPIRYDATE" ->
            ItemTableColumnKey.EXPIRY
        "MRP" -> ItemTableColumnKey.MRP
        "RATE", "PRICE", "UNITRATE", "PURCHASERATE", "UNITPRICE" ->
            ItemTableColumnKey.RATE
        "COSTRATE", "COST" ->
            ItemTableColumnKey.COST_RATE
        "TAXRATE", "TAXPER", "TAXPERCENT", "GSTPER", "GSTRATE", "GSTPERCENT" ->
            ItemTableColumnKey.TAX_RATE
        "TAX" ->
            if (formName.equals("Physical Stock", ignoreCase = true)) {
                ItemTableColumnKey.TAX
            } else {
                ItemTableColumnKey.TAX_RATE
            }
        "BOX", "BOXQTY", "BOXQUANTITY", "CASE", "CTN", "CARTON" ->
            ItemTableColumnKey.BOX
        "CONV", "CONVERSION", "UNITCONVERSION" ->
            ItemTableColumnKey.CONVERSION
        "PCS", "PCSS", "PIECES" ->
            ItemTableColumnKey.PCS
        "NOS", "TOTALQTY", "NETQTY" ->
            ItemTableColumnKey.NOS
        "WEIGHT", "WT" ->
            ItemTableColumnKey.WEIGHT
        "DISC", "DISCOUNT", "DIS", "DISCPER", "DISPER" ->
            ItemTableColumnKey.DISCOUNT
        "FREE", "FREEQTY" ->
            ItemTableColumnKey.FREE
        "COMPLEMENT", "COMPL" ->
            ItemTableColumnKey.COMPLEMENT
        "AMOUNT", "TOTAL", "NETAMOUNT", "TOTALAMOUNT", "AMT" ->
            ItemTableColumnKey.AMOUNT
        "DISCAMOUNT", "DISCOUNTAMOUNT", "DISCAMT" ->
            ItemTableColumnKey.DISC_AMOUNT
        "GSTAMOUNT", "GSTAMT", "TAXAMOUNT", "TAXAMT" ->
            ItemTableColumnKey.GST_AMOUNT
        "SCHEMEPERCENT", "SCHEMEPER", "SCHEME" ->
            ItemTableColumnKey.SCHEME_PERCENT
        "SCHEMEAMOUNT", "SCHEMEAMT" ->
            ItemTableColumnKey.SCHEME_AMOUNT
        "QTY", "QUANTITY", "UNITS", "UNITQTY", "RETURNQTY" ->
            ItemTableColumnKey.QUANTITY
        "TOTALQTY", "TOTALQUANTITY", "NETQTY" ->
            ItemTableColumnKey.TOTAL_QTY
        "STOCK", "STOCKQTY", "BALANCE" ->
            ItemTableColumnKey.STOCK
        "ACTUAL", "ACTUALQTY", "COUNTED" ->
            ItemTableColumnKey.ACTUAL
        "SALES" ->
            ItemTableColumnKey.SALES
        "SALESRATE" -> ItemTableColumnKey.SALES
        "ITEMID", "ITEM_ID" ->
            ItemTableColumnKey.ITEM_ID
        "BATCHID", "BATCH_ID" ->
            ItemTableColumnKey.BATCH_ID
        "PRODUCTCOST", "COST" ->
            ItemTableColumnKey.PRODUCT_COST
        "PROFIT" ->
            ItemTableColumnKey.PROFIT
        "TOTAL", "NETTOTAL", "GROSSTOTAL" ->
            ItemTableColumnKey.TOTAL
        "CGSTPERCENT", "CGSTPER", "CGST" ->
            ItemTableColumnKey.CGST_PERCENT
        "CGSTAMOUNT", "CGSTAMT" ->
            ItemTableColumnKey.CGST_AMOUNT
        "SGSTPERCENT", "SGSTPER", "SGST" ->
            ItemTableColumnKey.SGST_PERCENT
        "SGSTAMOUNT", "SGSTAMT" ->
            ItemTableColumnKey.SGST_AMOUNT
        "IGSTPERCENT", "IGSTPER", "IGST" ->
            ItemTableColumnKey.IGST_PERCENT
        "IGSTAMOUNT", "IGSTAMT" ->
            ItemTableColumnKey.IGST_AMOUNT
        "HSN", "HSNCODE", "HSN_CODE" ->
            ItemTableColumnKey.HSN_CODE
        "SPARE2", "SPARE_2" ->
            ItemTableColumnKey.SPARE_2
        "FULLNAME" -> ItemTableColumnKey.FULL_NAME
        else -> ItemTableColumnKey.CUSTOM
    }
}

fun defaultItemTableColumns(formName: String): List<ItemTableColumn> {
    return listOf(
        ItemTableColumn(ItemTableColumnKey.SERIAL, "#", 48.dp, TextAlign.Center),
        ItemTableColumn(ItemTableColumnKey.ITEM_CODE, "Code", 88.dp, TextAlign.Start),
        ItemTableColumn(ItemTableColumnKey.ITEM_NAME, "Item Name", 140.dp, TextAlign.Start),
        ItemTableColumn(ItemTableColumnKey.UNIT, "Unit", 56.dp, TextAlign.Start),
        ItemTableColumn(ItemTableColumnKey.BATCH, "Batch", 72.dp, TextAlign.Start),
        ItemTableColumn(ItemTableColumnKey.BOX, "Box", 64.dp, TextAlign.End),
        ItemTableColumn(ItemTableColumnKey.QUANTITY, "Qty", 64.dp, TextAlign.End),
        ItemTableColumn(ItemTableColumnKey.RATE, "Rate", 72.dp, TextAlign.End),
        ItemTableColumn(ItemTableColumnKey.TAX_RATE, "Tax %", 64.dp, TextAlign.End),
        ItemTableColumn(ItemTableColumnKey.DISCOUNT, "Disc", 64.dp, TextAlign.End),
        ItemTableColumn(ItemTableColumnKey.AMOUNT, "Amount", 88.dp, TextAlign.End)
    )
}

fun configuredItemTableColumns(
    settings: List<FormSettings>?,
    formName: String
): List<ItemTableColumn> {
    if (!settings.isNullOrEmpty()) {
        val filtered = settings.filter { it.width > 0 }
        if (filtered.isNotEmpty()) {
            return filtered
                .sortedBy { it.order_by }
                .map { setting ->
                    val key = itemTableColumnKeyForHeading(setting.heading, formName)
                    ItemTableColumn(
                        key = key,
                        title = setting.heading,
                        width = (setting.width * 10).dp,
                        alignment = when (setting.alignment.trim().uppercase()) {
                            "R", "RIGHT", "END" -> TextAlign.End
                            "C", "CENTER" -> TextAlign.Center
                            else -> TextAlign.Start
                        }
                    )
                }
        }
    }
    return defaultItemTableColumns(formName)
}

@Composable
fun ConfiguredItemTablePreview(
    settings: List<FormSettings>?,
    formName: String,
    rows: List<Map<ItemTableColumnKey, String>>,
    modifier: Modifier = Modifier
) {
    val columns = configuredItemTableColumns(settings, formName)
    if (columns.isEmpty()) {
        Text(
            text = if (settings == null) "Loading item columns…" else "No visible item columns are configured.",
            modifier = modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        return
    }
    if (rows.isEmpty()) return

    val scrollState = rememberScrollState()
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Configured item columns",
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = PrimaryGreen,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        ConfiguredItemTableHeader(
            columns = columns,
            scrollState = scrollState,
            backgroundColor = PrimaryGreen.copy(alpha = 0.08f)
        )
        rows.forEachIndexed { index, row ->
            key(index) {
                ConfiguredItemTableRow(
                    columns = columns,
                    scrollState = scrollState,
                    verticalPadding = 4.dp
                ) { column ->
                    Text(
                        text = row[column.key].orEmpty(),
                        modifier = Modifier.width(column.width),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = column.alignment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
fun ConfiguredItemTableForForm(
    formName: String,
    rows: List<Map<ItemTableColumnKey, String>>,
    modifier: Modifier = Modifier
) {
    val settings = rememberTableFormSettings(formName)
    ConfiguredItemTablePreview(
        settings = settings,
        formName = formName,
        rows = rows,
        modifier = modifier
    )
}

@Composable
fun EditableConfiguredItemTableForForm(
    formName: String,
    rows: List<Map<ItemTableColumnKey, String>>,
    editableKeys: Set<ItemTableColumnKey>,
    onValueChange: (Int, ItemTableColumnKey, String) -> Unit,
    onRemoveRow: ((Int) -> Unit)? = null,
    onEditProducts: ((Int) -> Unit)? = null,
    canEditProductsForRow: (Int) -> Boolean = { true },
    canEditCell: ((Int, ItemTableColumnKey) -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    val settings = rememberTableFormSettings(formName)
    val columns = configuredItemTableColumns(settings, formName)

    if (columns.isEmpty()) {
        Text(
            text = "No item columns are enabled for this form.",
            modifier = modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        return
    }

    val scrollState = rememberScrollState()
    val draftValues = remember(formName, rows.size) {
        mutableStateMapOf<Pair<Int, ItemTableColumnKey>, String>()
    }
    val trailingWidth =
        (if (onRemoveRow == null) 0.dp else 40.dp) +
            (if (onEditProducts == null) 0.dp else 40.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        ConfiguredItemTableHeader(
            columns = columns,
            scrollState = scrollState,
            backgroundColor = PrimaryGreen.copy(alpha = 0.08f),
            trailingWidth = trailingWidth
        )
        rows.forEachIndexed { rowIndex, row ->
            val rowKey = row[ItemTableColumnKey.SERIAL]
                ?: row[ItemTableColumnKey.ITEM_CODE]?.let { "$it-${row[ItemTableColumnKey.BATCH]}" }
                ?: rowIndex.toString()
            key(rowKey) {
                ConfiguredItemTableRow(
                    columns = columns,
                    scrollState = scrollState,
                    trailingWidth = trailingWidth,
                    verticalPadding = 3.dp,
                    endContent = {
                        if (onEditProducts != null && canEditProductsForRow(rowIndex)) {
                            IconButton(
                                onClick = { onEditProducts(rowIndex) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit product entries",
                                    tint = PrimaryGreen
                                )
                            }
                        }
                        if (onRemoveRow != null) {
                            IconButton(
                                onClick = { onRemoveRow(rowIndex) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Remove item",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                ) { column ->
                    val isEditable = column.key in editableKeys &&
                        (canEditCell?.invoke(rowIndex, column.key) ?: true)
                    val externalValue = row[column.key].orEmpty()
                    TableCell(
                        rowIndex = rowIndex,
                        column = column,
                        externalValue = externalValue,
                        draftValues = draftValues,
                        isEditable = isEditable,
                        onValueChange = onValueChange
                    )
                }
                if (rowIndex < rows.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    rowIndex: Int,
    column: ItemTableColumn,
    externalValue: String,
    draftValues: SnapshotStateMap<Pair<Int, ItemTableColumnKey>, String>,
    isEditable: Boolean,
    onValueChange: (Int, ItemTableColumnKey, String) -> Unit
) {
    if (isEditable) {
        val cellKey = remember(rowIndex, column.key) { rowIndex to column.key }
        val displayValue = draftValues[cellKey] ?: externalValue

        LaunchedEffect(externalValue) {
            val draft = draftValues[cellKey]
            if (draft != null) {
                if (draft == externalValue ||
                    (draft.toDoubleOrNull() == externalValue.toDoubleOrNull() && !draft.endsWith("."))
                ) {
                    draftValues.remove(cellKey)
                }
            }
        }

        val textStyle = remember(column.alignment) {
            TextStyle(
                fontSize = 11.sp,
                textAlign = column.alignment
            )
        }
        val textColor = MaterialTheme.colorScheme.onSurface

        Box(
            modifier = Modifier
                .width(column.width)
                .height(28.dp)
                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = displayValue,
                onValueChange = { newValue ->
                    if (newValue.isEmpty() || DECIMAL_REGEX.matches(newValue)) {
                        draftValues[cellKey] = newValue
                        onValueChange(rowIndex, column.key, newValue)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = textStyle.copy(color = textColor),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                )
            )
        }
    } else {
        Text(
            text = externalValue,
            modifier = Modifier.width(column.width),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = column.alignment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ConfiguredItemTableRow(
    columns: List<ItemTableColumn>,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    trailingWidth: Dp = 0.dp,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 5.dp,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    endContent: @Composable RowScope.() -> Unit = {},
    cellContent: @Composable RowScope.(ItemTableColumn) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = verticalAlignment
    ) {
        for (column in columns) {
            key(column.key) {
                cellContent(column)
            }
        }
        endContent()
        if (trailingWidth > 0.dp) {
            Spacer(Modifier.width(trailingWidth))
        }
    }
}

@Composable
fun ConfiguredItemTableHeader(
    columns: List<ItemTableColumn>,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    trailingWidth: Dp = 0.dp,
    horizontalPadding: Dp = 6.dp
) {
    ConfiguredItemTableRow(
        columns = columns,
        scrollState = scrollState,
        modifier = modifier,
        trailingWidth = trailingWidth,
        horizontalPadding = horizontalPadding,
        verticalPadding = 5.dp,
        endContent = {
            if (trailingWidth > 0.dp) Spacer(Modifier.width(trailingWidth))
        }
    ) { column ->
        Text(
            text = column.title,
            modifier = Modifier.width(column.width),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (backgroundColor == Color.Transparent) Color.Unspecified else Color.Black,
            textAlign = column.alignment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun minimumItemTableColumnWidth(key: ItemTableColumnKey): Dp =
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
