package com.resb.agencyonline.ui.screens.purchase
import com.resb.agencyonline.ui.components.*

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.InvItemMaster
import com.resb.agencyonline.model.InvProductDetailsResponse
import com.resb.agencyonline.model.ProductEntry
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.model.TblItemDetailsResponse
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.StockJournalViewModel
import com.resb.agencyonline.util.getCurrentDateModern
import kotlinx.coroutines.launch

private data class JournalItemEdit(
    val itemId: String,
    val itemName: String,
    val fromDetail: TblItemDetailsResponse?,
    val toDetail: TblItemDetailsResponse?,
    val quantity: Double,
    val rate: Double
) {
    val amount: Double
        get() = quantity * rate
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockJournalEditScreen(
    billNo: String,
    viewModel: StockJournalViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val journalList by viewModel.journalList.collectAsState()
    val journalItems by viewModel.editingJournalItems.collectAsState()
    val godowns by viewModel.godowns.collectAsState()
    val itemMasters by viewModel.itemMasters.collectAsState()
    val menuItemResponse by viewModel.selectedMenuItemResponse.collectAsState()
    val itemActionState by viewModel.itemActionState.collectAsState()
    val existingProductDetails by viewModel.editingProductDetails.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val transactionEditorData by viewModel.transactionEditorData.collectAsState()
    val isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product == true

    var journalHeader by remember { mutableStateOf<com.resb.agencyonline.model.TblVoucherDetailsResponse?>(null) }
    var remarks by remember { mutableStateOf("") }
    var fromGodown by remember { mutableStateOf<TblGodown?>(null) }
    var toGodown by remember { mutableStateOf<TblGodown?>(null) }
    var editableItems by remember { mutableStateOf<List<JournalItemEdit>>(emptyList()) }

    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
    var selectedMenuItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var quantity by remember { mutableStateOf(TextFieldValue("0")) }
    var rate by remember { mutableStateOf(TextFieldValue("0")) }
    var productEntriesByItem by remember { mutableStateOf<Map<String, List<ProductEntry>>>(emptyMap()) }

    var showFromGodownDialog by remember { mutableStateOf(false) }
    var showToGodownDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var activeProductItemId by remember { mutableStateOf<String?>(null) }
    var activeProductItemName by remember { mutableStateOf("") }
    var activeProductQuantity by remember { mutableStateOf(0) }
    var showDeleteItemDialog by remember { mutableStateOf<String?>(null) }
    var godownSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }

    LaunchedEffect(billNo) {
        viewModel.loadJournalList()
        viewModel.loadJournalDetails(billNo)
        if (isProductEnabled) viewModel.loadProductDetails(billNo)
        viewModel.loadDetails(billNo)
    }

    LaunchedEffect(existingProductDetails) {
        productEntriesByItem = existingProductDetails
            .groupBy { it.row }
            .mapValues { (_, details) ->
                details.distinctBy { it.productMaster.product_master_id }.map { detail ->
                    ProductEntry(
                        imeiOrSerial = detail.productMaster.product_no,
                        model = detail.productMaster.model,
                        description = detail.productMaster.description,
                        color = detail.productMaster.color
                    )
                }
            }
    }

    LaunchedEffect(journalList) {
        journalList.firstOrNull { it.member_id == billNo }?.let { found ->
            journalHeader = found
            remarks = found.narration
        }
    }

    LaunchedEffect(journalItems, godowns) {
        if (journalItems.isEmpty()) {
            editableItems = emptyList()
            return@LaunchedEffect
        }

        editableItems = journalItems
            .groupBy { it.item.menu_item_id }
            .map { (itemId, details) ->
                val from = details.firstOrNull { it.bag_out > 0.0 } ?: details.firstOrNull()
                val to = details.firstOrNull { it.bag_in > 0.0 && it.id != from?.id }
                val quantity = from?.bag_out ?: to?.bag_in ?: 0.0
                val amount = from?.amount_out ?: to?.amount_in ?: 0.0
                JournalItemEdit(
                    itemId = itemId,
                    itemName = details.first().item.menu_item_name,
                    fromDetail = from,
                    toDetail = to,
                    quantity = quantity,
                    rate = if (quantity > 0.0) amount / quantity else 0.0
                )
            }

        if (fromGodown == null) {
            journalItems.firstOrNull { it.bag_out > 0.0 }?.let { detail ->
                fromGodown = godowns.firstOrNull { it.godown_id == detail.godown_id }
            }
        }
        if (toGodown == null) {
            journalItems.firstOrNull { it.bag_in > 0.0 }?.let { detail ->
                toGodown = godowns.firstOrNull { it.godown_id == detail.godown_id }
            }
        }
    }

    LaunchedEffect(menuItemResponse) {
        selectedMenuItem = menuItemResponse
    }

    LaunchedEffect(itemActionState) {
        when (val state = itemActionState) {
            is StockJournalViewModel.ItemActionState.Success -> {
                Toast.makeText(context, "Item details saved", Toast.LENGTH_SHORT).show()
                viewModel.resetItemActionState()
            }
            is StockJournalViewModel.ItemActionState.Error -> {
                Toast.makeText(context, state.message, Toast.LENGTH_LONG).show()
                viewModel.resetItemActionState()
            }
            else -> Unit
        }
    }

    LaunchedEffect(saveState) {
        when (val state = saveState) {
            is StockJournalViewModel.SaveState.Success -> {
                Toast.makeText(context, "Stock Journal deleted", Toast.LENGTH_SHORT).show()
                viewModel.resetSaveState()
                onBack()
            }
            is StockJournalViewModel.SaveState.Error -> {
                Toast.makeText(context, state.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> Unit
        }
    }

    fun updateItem(itemId: String, quantityText: String, rateText: String) {
        editableItems = editableItems.map { item ->
            if (item.itemId == itemId) {
                item.copy(
                    quantity = quantityText.toDoubleOrNull() ?: 0.0,
                    rate = rateText.toDoubleOrNull() ?: 0.0
                )
            } else item
        }
    }

    fun saveItemEdits() {
        val updates = editableItems.flatMap { edited ->
            val from = edited.fromDetail
            val to = edited.toDetail
            val amount = edited.amount
            listOfNotNull(
                from?.copy(
                    bag_out = edited.quantity,
                    amount_out = amount,
                    bag_in = 0.0,
                    amount_in = 0.0,
                    bag_per_amt = edited.rate
                ),
                to?.copy(
                    bag_in = edited.quantity,
                    amount_in = amount,
                    bag_out = 0.0,
                    amount_out = 0.0,
                    bag_per_amt = edited.rate
                )
            )
        }
        if (updates.isNotEmpty()) {
            viewModel.updateJournalItemsWithProductDetails(
                billNo = billNo,
                items = updates,
                productEntriesByItem = productEntriesByItem,
                productItemIds = editableItems
                    .filter { it.fromDetail?.item?.show_product == true }
                    .map { it.itemId }
                    .toSet(),
                fromGodown = fromGodown,
                toGodown = toGodown,
                date = journalHeader?.voucher_date ?: getCurrentDateModern(),
                member = journalItems.firstOrNull()?.member ?: ""
            )
        }
    }

    fun openProductDialog(item: JournalItemEdit, quantity: Int = item.quantity.toInt()) {
        if (!isProductEnabled || item.fromDetail?.item?.show_product != true || quantity <= 0) return
        activeProductItemId = item.itemId
        activeProductItemName = item.itemName
        activeProductQuantity = quantity
        showProductEntryDialog = true
    }

    val isSaving = itemActionState is StockJournalViewModel.ItemActionState.Saving ||
        saveState is StockJournalViewModel.SaveState.Saving

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Stock Journal", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDeleteItemDialog = "-1L" },
                        enabled = !isSaving
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete journal", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Bill No: $billNo", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Date: ${journalHeader?.voucher_date ?: ""}", fontSize = 13.sp)
                            Text(
                                "Total Amount: ₹${String.format("%.2f", editableItems.sumOf { it.amount })}",
                                fontSize = 14.sp,
                                color = PrimaryGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Transfer Details", fontWeight = FontWeight.SemiBold, color = PrimaryGreen)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PurchaseDropdownField(
                                    label = "From",
                                    value = fromGodown?.godown_name ?: "",
                                    placeholder = "Select From",
                                    onClick = { showFromGodownDialog = true },
                                    icon = Icons.Default.Warehouse,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Default.ArrowForward,
                                    contentDescription = null,
                                    tint = PrimaryGreen,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                PurchaseDropdownField(
                                    label = "To",
                                    value = toGodown?.godown_name ?: "",
                                    placeholder = "Select To",
                                    onClick = { showToGodownDialog = true },
                                    icon = Icons.Default.Warehouse,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Add Item", fontWeight = FontWeight.SemiBold, color = PrimaryGreen)
                            PurchaseDropdownField(
                                label = "Select Item",
                                value = selectedItem?.itemName ?: "",
                                placeholder = "Select Item",
                                onClick = { showItemDialog = true },
                                icon = Icons.Default.Inventory2
                            )
                            if (selectedItem != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PurchaseNumField(
                                        label = "Qty",
                                        value = quantity,
                                        onValueChange = { quantity = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PurchaseNumField(
                                        label = "Rate",
                                        value = rate,
                                        onValueChange = { rate = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledIconButton(
                                        onClick = {
                                            val from = fromGodown
                                            val to = toGodown
                                            val menu = selectedMenuItem
                                            val qty = quantity.text.toDoubleOrNull() ?: 0.0
                                            val itemRate = rate.text.toDoubleOrNull() ?: 0.0
                                            if (from == null || to == null) {
                                                Toast.makeText(context, "Select From and To godowns", Toast.LENGTH_SHORT).show()
                                            } else if (from.godown_id == to.godown_id) {
                                                Toast.makeText(context, "From and To godown cannot be the same", Toast.LENGTH_SHORT).show()
                                            } else if (menu == null || qty <= 0.0) {
                                                Toast.makeText(context, "Enter a valid item and quantity", Toast.LENGTH_SHORT).show()
                                            } else {
                                                viewModel.addJournalItem(
                                                    billNo = billNo,
                                                    fromGodown = from,
                                                    toGodown = to,
                                                    menuItem = menu,
                                                    quantity = qty,
                                                    rate = itemRate,
                                                    voucherPrimary = journalItems.firstOrNull()?.member ?: "",
                                                    date = journalHeader?.voucher_date ?: getCurrentDateModern()
                                                )
                                                selectedItem = null
                                                selectedMenuItem = null
                                                viewModel.clearSelectedMenuItem()
                                                quantity = TextFieldValue("0")
                                                rate = TextFieldValue("0")
                                            }
                                        },
                                        enabled = !isSaving,
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = PrimaryGreen)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add item", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Items (${editableItems.size})",
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryGreen
                            )
                            ConfiguredItemTableForForm(
                                formName = "STOCK JOURNAL EDIT",
                                order = stockJournalItemColumnOrder,
                                rows = editableItems.mapIndexed { index, item ->
                                    itemTableValues(
                                        ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                        ItemTableColumnKey.ITEM_CODE to item.itemId.toString(),
                                        ItemTableColumnKey.ITEM_NAME to item.itemName,
                                        ItemTableColumnKey.UNIT to (
                                            item.fromDetail?.item?.unit_name
                                                ?: item.toDetail?.item?.unit_name
                                            ),
                                        ItemTableColumnKey.NOS to item.quantity.toString(),
                                        ItemTableColumnKey.RATE to item.rate.toString(),
                                        ItemTableColumnKey.AMOUNT to item.amount.toString()
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (editableItems.isEmpty()) {
                                Text(
                                    "No item details found for this bill.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(editableItems, key = { it.itemId }) { item ->
                    EditableJournalItemRow(
                        item = item,
                        isSaving = isSaving,
                        showProductButton = isProductEnabled &&
                            item.fromDetail?.item?.show_product == true,
                        onProductEntries = {
                            openProductDialog(
                                item,
                                item.quantity.toInt().coerceAtLeast(1)
                            )
                        },
                        onChange = { qty, itemRate -> updateItem(item.itemId, qty, itemRate) },
                        onQuantityChange = { quantityText ->
                            val quantity = quantityText.toDoubleOrNull()?.toInt() ?: 0
                            if (quantity > 0 &&
                                productEntriesByItem[item.itemId].orEmpty().size != quantity
                            ) {
                                openProductDialog(item, quantity)
                            }
                        },
                        onDelete = { showDeleteItemDialog = item.itemId }
                    )
                }

                item {
                    transactionEditorData?.let { editorData ->
                        TransactionSettingsPickerCard(
                            settings = editorData.settings,
                            values = editorData.values,
                            onValueChange = { id, value -> viewModel.updateTransactionSetting(id, value) },
                            tableItems = editableItems.map { item ->
                                item.itemId to item.itemName
                            }
                        )
                    }
                }

//                item {
//                    OutlinedTextField(
//                        value = remarks,
//                        onValueChange = { remarks = it },
//                        label = { Text("Remarks") },
//                        modifier = Modifier.fillMaxWidth(),
//                        minLines = 2
//                    )
//                }
            }

            Button(
                onClick = { saveItemEdits() },
                enabled = !isSaving && editableItems.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Update Journal", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showFromGodownDialog || showToGodownDialog) {
        val isFrom = showFromGodownDialog
        PurchaseSelectionDialog(
            title = if (isFrom) "Select From Godown" else "Select To Godown",
            searchHint = "Search godown...",
            searchValue = godownSearch,
            onSearchChange = { godownSearch = it },
            onDismiss = {
                showFromGodownDialog = false
                showToGodownDialog = false
                godownSearch = ""
            }
        ) {
            godowns.filter {
                it.godown_name.contains(godownSearch, ignoreCase = true) ||
                    it.full_name.contains(godownSearch, ignoreCase = true)
            }.forEach { godown ->
                ListItem(
                    headlineContent = { Text(godown.godown_name) },
                    supportingContent = { Text(godown.full_name) },
                    modifier = Modifier.clickable {
                        if (isFrom) fromGodown = godown else toGodown = godown
                        showFromGodownDialog = false
                        showToGodownDialog = false
                        godownSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showItemDialog) {
        PurchaseSelectionDialog(
            title = "Select Item",
            searchHint = "Search item...",
            searchValue = itemSearch,
            onSearchChange = { itemSearch = it },
            onDismiss = {
                showItemDialog = false
                itemSearch = ""
            }
        ) {
            itemMasters.filter {
                it.itemName?.contains(itemSearch, ignoreCase = true) == true ||
                    it.itemCode?.contains(itemSearch, ignoreCase = true) == true
            }.forEach { item ->
                ListItem(
                    headlineContent = { Text(item.itemName ?: "") },
                    supportingContent = {
                        Text("${item.itemCode ?: ""} | Stock: ${item.stock ?: 0.0}")
                    },
                    modifier = Modifier.clickable {
                        selectedItem = item
                        viewModel.loadMenuItemForSelection(item.itemId ?: "")
                        rate = TextFieldValue(String.format("%.2f", item.mrp ?: 0.0))
                        showItemDialog = false
                        itemSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showProductEntryDialog) {
        val itemId = activeProductItemId
        val existingEntries = productEntriesByItem[itemId].orEmpty()
        ProductEntryDialogs(
            itemName = activeProductItemName,
            count = activeProductQuantity,
            initialEntries = existingEntries,
            existingProductDetails = existingProductDetails.filter { it.row == itemId },
            onDeleteExisting = { detail ->
                viewModel.deleteProductEntry(billNo, detail.productMaster.product_master_id)
            },
            onConfirm = { entries ->
                if (itemId != null) {
                    productEntriesByItem = productEntriesByItem + (itemId to entries)
                }
                showProductEntryDialog = false
            },
            onDismiss = { showProductEntryDialog = false }
        )
    }

    showDeleteItemDialog?.let { itemId ->
        val isWholeJournalDelete = itemId == "-1L"
        AlertDialog(
            onDismissRequest = { showDeleteItemDialog = null },
            title = { Text(if (isWholeJournalDelete) "Delete Journal" else "Delete Item") },
            text = {
                Text(
                    if (isWholeJournalDelete) {
                        "Delete the complete stock journal entry ($billNo)?"
                    } else {
                        "Delete this item from the stock journal? Both transfer detail rows will be removed."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteItemDialog = null
                        if (isWholeJournalDelete) {
                            viewModel.deleteStockJournal(billNo)
                        } else {
                            viewModel.deleteJournalItemPair(billNo, itemId)
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteItemDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EditableJournalItemRow(
    item: JournalItemEdit,
    isSaving: Boolean,
    showProductButton: Boolean,
    onProductEntries: () -> Unit,
    onChange: (String, String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    var quantity by remember(item.itemId, item.quantity) {
        mutableStateOf(TextFieldValue(formatNumber(item.quantity)))
    }
    var rate by remember(item.itemId, item.rate) {
        mutableStateOf(TextFieldValue(formatNumber(item.rate)))
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.itemName, fontWeight = FontWeight.SemiBold)
                    Text(
                        "From ${item.fromDetail?.godown_id ?: "-"} → To ${item.toDetail?.godown_id ?: "-"}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showProductButton) {
                    IconButton(onClick = onProductEntries, enabled = !isSaving) {
                        Icon(
                            Icons.Default.FormatListBulleted,
                            contentDescription = "Product entries",
                            tint = PrimaryGreen
                        )
                    }
                }
                IconButton(onClick = onDelete, enabled = !isSaving) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete item",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PurchaseNumField(
                    label = "Qty",
                    value = quantity,
                    onValueChange = {
                        quantity = it
                        onChange(it.text, rate.text)
                        onQuantityChange(it.text)
                    },
                    modifier = Modifier.weight(1f)
                )
                PurchaseNumField(
                    label = "Rate",
                    value = rate,
                    onValueChange = {
                        rate = it
                        onChange(quantity.text, it.text)
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "₹${String.format("%.2f", item.amount)}",
                    modifier = Modifier.width(90.dp),
                    textAlign = TextAlign.End,
                    color = PrimaryGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun formatNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else String.format("%.2f", value)