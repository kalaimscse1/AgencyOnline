package com.resb.agencyonline.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

enum class ItemTableColumnKey {
    SERIAL,
    ITEM_CODE,
    ITEM_NAME,
    UNIT,
    BATCH,
    EXPIRY,
    MRP,
    RATE,
    TAX_RATE,
    BOX,
    CONVERSION,
    PCS,
    NOS,
    WEIGHT,
    DISCOUNT,
    FREE,
    AMOUNT,
    QUANTITY,
    STOCK,
    ACTUAL,
    SALES,
    TAX
}

val defaultTransactionItemColumnOrder = listOf(
    ItemTableColumnKey.SERIAL,
    ItemTableColumnKey.ITEM_CODE,
    ItemTableColumnKey.ITEM_NAME,
    ItemTableColumnKey.UNIT,
    ItemTableColumnKey.BATCH,
    ItemTableColumnKey.EXPIRY,
    ItemTableColumnKey.MRP,
    ItemTableColumnKey.RATE,
    ItemTableColumnKey.TAX_RATE,
    ItemTableColumnKey.BOX,
    ItemTableColumnKey.CONVERSION,
    ItemTableColumnKey.PCS,
    ItemTableColumnKey.NOS,
    ItemTableColumnKey.WEIGHT,
    ItemTableColumnKey.DISCOUNT,
    ItemTableColumnKey.FREE,
    ItemTableColumnKey.AMOUNT,
    ItemTableColumnKey.QUANTITY
)

val stockJournalItemColumnOrder = listOf(
    ItemTableColumnKey.SERIAL,
    ItemTableColumnKey.ITEM_NAME,
    ItemTableColumnKey.UNIT,
    ItemTableColumnKey.BATCH,
    ItemTableColumnKey.RATE,
    ItemTableColumnKey.BOX,
    ItemTableColumnKey.NOS,
    ItemTableColumnKey.AMOUNT
)

val physicalStockItemColumnOrder = listOf(
    ItemTableColumnKey.SERIAL,
    ItemTableColumnKey.ITEM_NAME,
    ItemTableColumnKey.BATCH,
    ItemTableColumnKey.RATE,
    ItemTableColumnKey.STOCK,
    ItemTableColumnKey.ACTUAL,
    ItemTableColumnKey.SALES,
    ItemTableColumnKey.TAX,
    ItemTableColumnKey.AMOUNT
)

fun itemTableValues(
    vararg values: Pair<ItemTableColumnKey, String?>
): Map<ItemTableColumnKey, String> =
    values.mapNotNull { (key, value) -> value?.let { key to it } }.toMap()

@Composable
fun rememberTableFormSettings(formName: String): List<FormSettings>? {
    val viewModel: TableFormSettingsViewModel = hiltViewModel()
    val state = viewModel.state.collectAsState().value
    LaunchedEffect(formName) {
        viewModel.load(formName)
    }
    return state.settings.takeIf { state.formName == formName }
}

data class ItemTableColumn(
    val key: ItemTableColumnKey,
    val title: String,
    val width: Dp = minimumItemTableColumnWidth(key),
    val alignment: TextAlign = defaultItemTableAlignment(key)
)

fun configuredItemTableColumns(
    settings: List<FormSettings>?,
    order: List<ItemTableColumnKey>
): List<ItemTableColumn>? {
    if (settings.isNullOrEmpty()) return null
    val zeroBasedOrder = settings.any { it.order_by == 0 }
    return settings
        .filter { it.width > 0 }
        .sortedBy { it.order_by }
        .mapNotNull { setting ->
            val index = if (zeroBasedOrder) setting.order_by else setting.order_by - 1
            val key = order.getOrNull(index) ?: return@mapNotNull null
            ItemTableColumn(
                key = key,
                title = setting.heading.ifBlank { key.defaultTitle() },
                width = (setting.width * 10).dp,
                alignment = when (setting.alignment.trim().uppercase()) {
                    "R", "RIGHT", "END" -> TextAlign.End
                    "C", "CENTER" -> TextAlign.Center
                    else -> TextAlign.Start
                }
            )
        }
}

fun fitItemTableColumns(
    columns: List<ItemTableColumn>,
    rowWidth: Dp,
    trailingWidth: Dp = 0.dp,
    horizontalPadding: Dp = 6.dp
): List<ItemTableColumn> {
    if (columns.isEmpty()) return emptyList()
    val availableWidth =
        (rowWidth - horizontalPadding * 2 - trailingWidth).coerceAtLeast(1.dp)
    val minimumWidths = columns.map { minimumItemTableColumnWidth(it.key) }
    val requestedWidths = columns.mapIndexed { index, column ->
        maxOf(minimumWidths[index], column.width)
    }
    val requestedTotal = requestedWidths.fold(0.dp) { total, width -> total + width }

    if (requestedTotal <= availableWidth) {
        val extraPerColumn = (availableWidth - requestedTotal) / columns.size.toFloat()
        return columns.mapIndexed { index, column ->
            column.copy(width = requestedWidths[index] + extraPerColumn)
        }
    }

    val scale = availableWidth.value / requestedTotal.value
    return columns.mapIndexed { index, column ->
        column.copy(width = maxOf(minimumWidths[index], requestedWidths[index] * scale))
    }
}

@Composable
fun ConfiguredItemTablePreview(
    settings: List<FormSettings>?,
    order: List<ItemTableColumnKey>,
    rows: List<Map<ItemTableColumnKey, String>>,
    modifier: Modifier = Modifier
) {
    val columns = configuredItemTableColumns(settings, order) ?: return
    if (columns.isEmpty() || rows.isEmpty()) return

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

@Composable
fun ConfiguredItemTableForForm(
    formName: String,
    order: List<ItemTableColumnKey>,
    rows: List<Map<ItemTableColumnKey, String>>,
    modifier: Modifier = Modifier
) {
    val settings = rememberTableFormSettings(formName)
    ConfiguredItemTablePreview(
        settings = settings,
        order = order,
        rows = rows,
        modifier = modifier
    )
}

@Composable
fun EditableConfiguredItemTableForForm(
    formName: String,
    order: List<ItemTableColumnKey>,
    rows: List<Map<ItemTableColumnKey, String>>,
    editableKeys: Set<ItemTableColumnKey>,
    onValueChange: (Int, ItemTableColumnKey, String) -> Unit,
    onRemoveRow: ((Int) -> Unit)? = null,
    onEditProducts: ((Int) -> Unit)? = null,
    canEditProductsForRow: (Int) -> Boolean = { true },
    modifier: Modifier = Modifier
) {
    val settings = rememberTableFormSettings(formName)
    val configuredColumns = configuredItemTableColumns(settings, order)
    val columns = when {
        settings.isNullOrEmpty() ->
            order.map { key ->
                ItemTableColumn(
                    key = key,
                    title = key.defaultTitle(),
                    width = minimumItemTableColumnWidth(key),
                    alignment = defaultItemTableAlignment(key)
                )
            }
        else -> configuredColumns.orEmpty()
    }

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
    var draftValues by remember(formName, rows.size) {
        mutableStateOf<Map<Pair<Int, ItemTableColumnKey>, String>>(emptyMap())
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
                val cellKey = rowIndex to column.key
                val value = draftValues[cellKey] ?: row[column.key].orEmpty()
                if (column.key in editableKeys) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { newValue ->
                            if (
                                newValue.isEmpty() ||
                                newValue.matches(Regex("^\\d*\\.?\\d*$"))
                            ) {
                                draftValues = draftValues + (cellKey to newValue)
                                onValueChange(rowIndex, column.key, newValue)
                            }
                        },
                        modifier = Modifier
                            .width(column.width)
                            .height(48.dp)
                            .padding(horizontal = 2.dp),
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 11.sp,
                            textAlign = column.alignment
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        )
                    )
                } else {
                    Text(
                        text = value,
                        modifier = Modifier.width(column.width),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = column.alignment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (rowIndex < rows.lastIndex) {
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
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
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fittedColumns = remember(
            columns,
            maxWidth,
            trailingWidth,
            horizontalPadding
        ) {
            fitItemTableColumns(columns, maxWidth, trailingWidth, horizontalPadding)
        }
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = verticalAlignment
        ) {
            for (column in fittedColumns) {
                cellContent(column)
            }
            endContent()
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
    }

private fun defaultItemTableAlignment(key: ItemTableColumnKey): TextAlign =
    when (key) {
        ItemTableColumnKey.SERIAL -> TextAlign.Start
        ItemTableColumnKey.AMOUNT,
        ItemTableColumnKey.RATE,
        ItemTableColumnKey.MRP,
        ItemTableColumnKey.TAX,
        ItemTableColumnKey.TAX_RATE,
        ItemTableColumnKey.STOCK,
        ItemTableColumnKey.ACTUAL,
        ItemTableColumnKey.SALES,
        ItemTableColumnKey.NOS,
        ItemTableColumnKey.PCS,
        ItemTableColumnKey.BOX,
        ItemTableColumnKey.QUANTITY,
        ItemTableColumnKey.DISCOUNT,
        ItemTableColumnKey.WEIGHT -> TextAlign.End
        else -> TextAlign.Start
    }

private fun ItemTableColumnKey.defaultTitle(): String =
    when (this) {
        ItemTableColumnKey.SERIAL -> "SNo"
        ItemTableColumnKey.ITEM_CODE -> "Item Code"
        ItemTableColumnKey.ITEM_NAME -> "Item Name"
        ItemTableColumnKey.UNIT -> "Unit"
        ItemTableColumnKey.BATCH -> "Batch"
        ItemTableColumnKey.EXPIRY -> "Expiry"
        ItemTableColumnKey.MRP -> "MRP"
        ItemTableColumnKey.RATE -> "Rate"
        ItemTableColumnKey.TAX_RATE -> "Tax %"
        ItemTableColumnKey.BOX -> "Box"
        ItemTableColumnKey.CONVERSION -> "Conversion"
        ItemTableColumnKey.PCS -> "Pcs"
        ItemTableColumnKey.NOS -> "Nos"
        ItemTableColumnKey.WEIGHT -> "Weight"
        ItemTableColumnKey.DISCOUNT -> "Disc"
        ItemTableColumnKey.FREE -> "Free"
        ItemTableColumnKey.AMOUNT -> "Amount"
        ItemTableColumnKey.QUANTITY -> "Qty"
        ItemTableColumnKey.STOCK -> "Stock"
        ItemTableColumnKey.ACTUAL -> "Actual"
        ItemTableColumnKey.SALES -> "Sales"
        ItemTableColumnKey.TAX -> "Tax"
    }
