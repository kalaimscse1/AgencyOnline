package com.resb.agencyonline.ui.screens.purchase
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import com.resb.agencyonline.util.CustomDialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PhysicalStockViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicalStockEditScreen(
    billNo: String,
    viewModel: PhysicalStockViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isBatchEnabled = viewModel.sessionManager.getInventorySetting()?.batch ?: false
    val isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val physicalStockList by viewModel.physicalStockList.collectAsState()
    val existingProductDetails by viewModel.editingProductDetails.collectAsState()
    val transactionEditorData by viewModel.transactionEditorData.collectAsState()
    
    val items = viewModel.itemMasters.collectAsState().value
    val ledgers = viewModel.ledgerMasters.collectAsState().value

    // Header state
    var selectedLedger by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var remarks by remember { mutableStateOf("") }

    // Cart (loaded from billNo)
    var cartItems by remember { mutableStateOf<List<PhysicalStockCartItem>>(emptyList()) }
    var productEntriesByItem by remember { mutableStateOf<Map<String, List<ProductEntry>>>(emptyMap()) }

    // Share scroll state between header and rows
    val tableScrollState = rememberScrollState()

    // Dialog flags
    var showLedgerDialog by remember { mutableStateOf(false) }
    var ledgerSearch by remember { mutableStateOf("") }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var activeProductItemId by remember { mutableStateOf<String?>(null) }
    var activeProductItemName by remember { mutableStateOf("") }
    var activeProductQuantity by remember { mutableStateOf(0) }

    // Load existing data
    LaunchedEffect(billNo, uiState) {
        if (uiState is PhysicalStockViewModel.UiState.Success) {
            viewModel.loadPhysicalStockList()
            if (isProductEnabled) viewModel.loadProductDetails(billNo)
            viewModel.loadDetails(billNo)
        }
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

    LaunchedEffect(physicalStockList, productEntriesByItem) {
        val stockEntries = physicalStockList.filter { it.member_id == billNo }
        if (stockEntries.isNotEmpty()) {
            val first = stockEntries.first()
            selectedLedger = ledgers.find { it.ledger_id == first.party.ledger_id }
            remarks = first.purpose
            
            cartItems = stockEntries.map { entry ->
                val master = items.find { it.itemId == entry.item.menu_item_id }
                PhysicalStockCartItem(
                    physicalStockId = entry.physical_stock_id,
                    item = master ?: InvItemMaster(
                        itemId = entry.item.menu_item_id,
                        itemCode = null,
                        itemName = entry.item.menu_item_name,
                        pkg = null,
                        category = null,
                        mrp = null,
                        batchMrp = null,
                        saleRate = null,
                        schemeRates = null,
                        stock = null,
                        offer = null,
                        unitConversion = null,
                        stockLock = null,
                        rateLock = null,
                        batch = null
                    ),
                    menuItemResponse = entry.item,
                    batchId = entry.batch.batch_id ?: "",
                    batchNumber = entry.batch.batch_number,
                    actualQty = entry.actual,
                    stockQty = entry.stock,
                    rate = entry.rate,
                    salesRate = entry.sales,
                    taxAmount = entry.tax,
                    amount = entry.amount,
                    productEntries = productEntriesByItem[entry.item.menu_item_id].orEmpty()
                )
            }
        }
    }

    fun openProductDialog(item: PhysicalStockCartItem, quantity: Int = item.actualQty.toInt()) {
        if (!isProductEnabled || !item.menuItemResponse.show_product || quantity <= 0) return
        activeProductItemId = item.menuItemResponse.menu_item_id
        activeProductItemName = item.menuItemResponse.menu_item_name
        activeProductQuantity = quantity
        showProductEntryDialog = true
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is PhysicalStockViewModel.SaveState.Success -> {
                Toast.makeText(context, "Physical Stock Updated Successfully", Toast.LENGTH_SHORT).show()
                onBack()
                viewModel.resetSaveState()
            }
            is PhysicalStockViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    if (showLedgerDialog) {
        CustomDialog(onDismissRequest = { showLedgerDialog = false }) {
            Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Select Ledger", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryGreen)
                    OutlinedTextField(
                        value = ledgerSearch,
                        onValueChange = { ledgerSearch = it },
                        placeholder = { Text("Search ledger...") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                    LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        val filtered = ledgers.filter {
                            it.ledger_name.contains(ledgerSearch, ignoreCase = true) ||
                            it.place.contains(ledgerSearch, ignoreCase = true)
                        }
                        itemsIndexed(filtered) { _, ledger ->
                            ListItem(
                                headlineContent = { Text(ledger.ledger_name) },
                                supportingContent = { Text(ledger.place, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.clickable {
                                    selectedLedger = ledger
                                    showLedgerDialog = false
                                    ledgerSearch = ""
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    if (showProductEntryDialog) {
        val itemId = activeProductItemId
        ProductEntryDialogs(
            itemName = activeProductItemName,
            count = activeProductQuantity,
            initialEntries = productEntriesByItem[itemId].orEmpty(),
            existingProductDetails = existingProductDetails.filter { it.row == itemId },
            onDeleteExisting = { detail ->
                viewModel.deleteProductEntry(billNo, detail.productMaster.product_master_id)
            },
            onConfirm = { entries ->
                if (itemId != null) {
                    productEntriesByItem = productEntriesByItem + (itemId to entries)
                    cartItems = cartItems.map { cartItem ->
                        if (cartItem.menuItemResponse.menu_item_id == itemId) {
                            cartItem.copy(productEntries = entries)
                        } else {
                            cartItem
                        }
                    }
                }
                showProductEntryDialog = false
            },
            onDismiss = { showProductEntryDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Physical Stock", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Physical Stock Details - $billNo", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth().clickable { showLedgerDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Ledger", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            selectedLedger?.ledger_name ?: "Select Ledger",
                                            fontSize = 13.sp,
                                            color = if (selectedLedger == null) MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f) else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
                                }
                            }
                        }
                    }
                }

                if (cartItems.isNotEmpty()) {
                    item {
                        Text("Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen, modifier = Modifier.padding(top = 4.dp))
                    }

                    item {
                        ConfiguredItemTableForForm(
                            formName = "PHYSICAL STOCK EDIT",
                            order = physicalStockItemColumnOrder,
                            rows = cartItems.mapIndexed { index, item ->
                                itemTableValues(
                                    ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                    ItemTableColumnKey.ITEM_CODE to item.item.itemCode,
                                    ItemTableColumnKey.ITEM_NAME to item.menuItemResponse.menu_item_name,
                                    ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                    ItemTableColumnKey.BATCH to item.batchNumber,
                                    ItemTableColumnKey.RATE to item.rate.toString(),
                                    ItemTableColumnKey.STOCK to item.stockQty.toString(),
                                    ItemTableColumnKey.ACTUAL to item.actualQty.toString(),
                                    ItemTableColumnKey.AMOUNT to item.amount.toString()
                                )
                            }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(tableScrollState)
                                .background(PrimaryGreen.copy(alpha = 0.1f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            Text("Name", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(150.dp))
                            if (isBatchEnabled) Text("Batch", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(100.dp))
                            Text("Rate", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                            Text("Stock", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                            Text("Actual", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                            Text("Amt", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
                            if (isProductEnabled) {
                                Spacer(Modifier.width(42.dp))
                            }
                        }
                    }

                    itemsIndexed(cartItems) { index, ci ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(tableScrollState)
                                .background(Color.White)
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ci.item.itemName ?: "", fontSize = 10.sp, modifier = Modifier.width(150.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (isBatchEnabled) Text(ci.batchNumber, fontSize = 10.sp, modifier = Modifier.width(100.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(String.format("%.2f", ci.rate), fontSize = 10.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                            Text(String.format("%.2f", ci.stockQty), fontSize = 10.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                            
                            Box(modifier = Modifier.width(90.dp).padding(horizontal = 4.dp)) {
                                OutlinedTextField(
                                    value = ci.actualQty.toString(),
                                    onValueChange = { newVal ->
                                        if (newVal.isEmpty() || newVal.matches(Regex("^\\d*\\.?\\d*$"))) {
                                            val qty = newVal.toDoubleOrNull() ?: 0.0
                                            val salesRate = ci.stockQty - qty
                                            val baseAmount = qty * salesRate
                                            val taxPer = ci.menuItemResponse.tax_percentage.toDoubleOrNull() ?: 0.0
                                            val taxAmount = baseAmount * taxPer / 100.0
                                            
                                            cartItems = cartItems.toMutableList().also {
                                                it[index] = ci.copy(actualQty = qty, salesRate = salesRate, amount = baseAmount, taxAmount = taxAmount)
                                            }
                                             if (
                                                 isProductEnabled &&
                                                 ci.menuItemResponse.show_product &&
                                                 qty > 0.0 &&
                                                 productEntriesByItem[ci.menuItemResponse.menu_item_id].orEmpty().size != qty.toInt()
                                             ) {
                                                 openProductDialog(ci.copy(actualQty = qty), qty.toInt())
                                             }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    textStyle = TextStyle(fontSize = 10.sp, textAlign = TextAlign.End),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, unfocusedBorderColor = Color.Gray.copy(0.3f))
                                )
                            }
                            Text(String.format("%.2f", ci.amount), fontSize = 10.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
                            if (isProductEnabled && ci.menuItemResponse.show_product) {
                                IconButton(
                                    onClick = { openProductDialog(ci) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.FormatListBulleted,
                                        contentDescription = "Product Entries",
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (index < cartItems.size - 1) HorizontalDivider(thickness = 0.5.dp)
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                            HorizontalDivider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Actual Qty", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format("%.2f", cartItems.sumOf { it.actualQty }), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Net Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("₹${String.format("%.2f", cartItems.sumOf { it.amount + it.taxAmount })}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryGreen)
                            }
                        }
                    }
                }
                
                item {
                    transactionEditorData?.let { editorData ->
                        TransactionSettingsPickerCard(
                            settings = editorData.settings,
                            values = editorData.values,
                            onValueChange = { id, value -> viewModel.updateTransactionSetting(id, value) },
                            tableItems = items.mapNotNull { item ->
                                val id = item.itemId ?: return@mapNotNull null
                                val name = item.itemName ?: return@mapNotNull null
                                id to name
                            }
                        )
                    }
                }

                item{
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Remarks", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                }

                item {
                    val isSaving = saveState is PhysicalStockViewModel.SaveState.Saving
                    Button(
                        onClick = {
                            if (selectedLedger == null) {
                                Toast.makeText(context, "Please select a ledger", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.updatePhysicalStock(billNo = billNo, ledger = selectedLedger, cartItems = cartItems, remarks = remarks)
                        },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            Text(" Updating...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Update, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Update Physical Stock", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
