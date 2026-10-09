package com.resb.agencyonline.ui.screens.purchase
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.resb.agencyonline.ui.components.TransactionTableItemDropdown
import com.resb.agencyonline.ui.components.isItemTableTransactionSetting
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.components.*
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseScreen(
    viewModel: PurchaseViewModel = hiltViewModel(),
    drawerState: DrawerState,
    navController: NavHostController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isBatchEnabled = viewModel.sessionManager.getInventorySetting()?.batch ?: false
    val isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val batchList by viewModel.batches.collectAsState()
    val menuItemResponse by viewModel.selectedMenuItemResponse.collectAsState()
    val transactionSettings by viewModel.transactionSettings.collectAsState()
    val transactionValues by viewModel.transactionValues.collectAsState()
    val extraCharges by viewModel.extraCharges.collectAsState()
    
    val availableTransactions by viewModel.availableTransactions.collectAsState()
    val selectedTransactionType by viewModel.selectedTransaction.collectAsState()

    val items = viewModel.itemMasters.collectAsState().value
    val ledgers = viewModel.ledgerMasters.collectAsState().value

    var selectedSupplier by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var invoiceNo by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf("") }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var overDiscount by remember { mutableStateOf(TextFieldValue("0")) }
    var remarks by remember { mutableStateOf("") }
    var cartItems by remember { mutableStateOf<List<PurchaseCartItem>>(emptyList()) }

    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
    var selectedMenuItemResponse by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var selectedBatch by remember { mutableStateOf<TblBatchResponse?>(null) }
    var isNewBatch by remember { mutableStateOf(false) }
    var newBatchNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }
    var purchaseQty by remember { mutableStateOf(TextFieldValue("1")) }
    var purchaseBox by remember { mutableStateOf(TextFieldValue("0")) }
    var purchaseRate by remember { mutableStateOf(TextFieldValue("0")) }
    var mrpRate by remember { mutableStateOf(TextFieldValue("0")) }
    var salesRate by remember { mutableStateOf(TextFieldValue("0")) }
    var itemDiscount by remember { mutableStateOf(TextFieldValue("0")) }

    var showSupplierDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var showTransactionTypeDialog by remember { mutableStateOf(false) }
    var successBillNo by remember { mutableStateOf("") }

    var supplierSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }
    var transactionTypeSearch by remember { mutableStateOf("") }

    val tableScrollState = rememberScrollState()

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val totalBox = cartItems.sumOf { it.boxQty }
    val totalQty = cartItems.sumOf { it.unitQty }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netAmount = totalAmount + totalTax + extraCharges - discountVal

    // Show transaction selection dialog if multiple types are available and none selected
    LaunchedEffect(availableTransactions, selectedTransactionType) {
        if (selectedTransactionType == null && availableTransactions.size > 1) {
            showTransactionTypeDialog = true
        }
    }

    LaunchedEffect(menuItemResponse) {
        selectedMenuItemResponse = menuItemResponse
        if (menuItemResponse != null) {
            if (purchaseRate.text == "0" || purchaseRate.text.isEmpty() || selectedMenuItemResponse?.menu_item_id == menuItemResponse?.menu_item_id) {
                purchaseRate = TextFieldValue(menuItemResponse!!.rate.toString())
            }
        }
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is PurchaseViewModel.SaveState.Success -> {
                successBillNo = s.purchaseMasterId
                showSuccessDialog = true
                viewModel.resetSaveState()
            }
            is PurchaseViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    fun addItemToCart(productEntries: List<ProductEntry> = emptyList()) {
        val item = selectedItem ?: return
        val menu = selectedMenuItemResponse ?: return
        val batchNo = if (!isBatchEnabled) "" else if (isNewBatch) newBatchNumber else (selectedBatch?.batch_number ?: "")
        val qty = purchaseQty.text.toDoubleOrNull() ?: 0.0
        val box = if (isProductEnabled && menu.show_product) 0.0 else purchaseBox.text.toDoubleOrNull() ?: 0.0
        val rate = purchaseRate.text.toDoubleOrNull() ?: 0.0
        val mrp = mrpRate.text.toDoubleOrNull() ?: 0.0
        val saleRt = salesRate.text.toDoubleOrNull() ?: 0.0
        val disc = itemDiscount.text.toDoubleOrNull() ?: 0.0
        
        if (qty <= 0 && box <= 0) {
            Toast.makeText(context, "Please enter quantity", Toast.LENGTH_SHORT).show()
            return
        }

        val conversion = item.unitConversion?.toDoubleOrNull() ?: 1.0
        val totalQtyForCalc = qty + (box * conversion)
        val amount = (totalQtyForCalc * rate) - disc
        val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
        val taxAmount = amount * taxPer / 100.0

        cartItems = cartItems + PurchaseCartItem(
            item = item,
            menuItemResponse = menu,
            batchNumber = batchNo,
            expiryDate = expiryDate,
            boxQty = box,
            unitQty = qty,
            rate = rate,
            mrpRate = mrp,
            salesRate = saleRt,
            amount = amount,
            discount = disc,
            taxAmount = taxAmount,
            total = amount + taxAmount,
            isNewBatch = isNewBatch,
            productEntries = productEntries
        )
        selectedItem = null
        selectedMenuItemResponse = null
        viewModel.clearSelectedMenuItemResponse()
        purchaseQty = TextFieldValue("1")
        purchaseBox = TextFieldValue("0")
        purchaseRate = TextFieldValue("0")
        itemDiscount = TextFieldValue("0")
    }

    if (showTransactionTypeDialog) {
        PurchaseSelectionDialog(
            title = "Select Transaction Type",
            searchHint = "Search type...",
            searchValue = transactionTypeSearch,
            onSearchChange = { transactionTypeSearch = it },
            onDismiss = { if (selectedTransactionType != null) showTransactionTypeDialog = false }
        ) {
            val filtered = availableTransactions.filter {
                it.transactionName?.contains(transactionTypeSearch, ignoreCase = true) == true
            }
            filtered.forEach { transaction ->
                ListItem(
                    headlineContent = { Text(transaction.transactionName ?: "") },
                    supportingContent = { Text(transaction.fullname ?: "", style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        viewModel.onTransactionSelected(transaction)
                        showTransactionTypeDialog = false
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showSupplierDialog) {
        PurchaseSelectionDialog(title = "Select Supplier", searchHint = "Search...", searchValue = supplierSearch, onSearchChange = { supplierSearch = it }, onDismiss = { showSupplierDialog = false }) {
            val filtered = ledgers.filter { it.ledger_name.contains(supplierSearch, ignoreCase = true) }
            filtered.forEach { ledger ->
                ListItem(headlineContent = { Text(ledger.ledger_name) }, modifier = Modifier.clickable { selectedSupplier = ledger; showSupplierDialog = false })
                HorizontalDivider()
            }
        }
    }

    if (showItemDialog) {
        PurchaseSelectionDialog(title = "Select Item", searchHint = "Search...", searchValue = itemSearch, onSearchChange = { itemSearch = it }, onDismiss = { showItemDialog = false }) {
            val filtered = items.filter { it.itemName?.contains(itemSearch, ignoreCase = true) == true }
            filtered.forEach { item ->
                ListItem(headlineContent = { Text(item.itemName ?: "") }, modifier = Modifier.clickable {
                    selectedItem = item
                    selectedMenuItemResponse = null
                    viewModel.clearSelectedMenuItemResponse()
                    if (isBatchEnabled) {
                        viewModel.loadBatchesForItem(item.itemId ?: "")
                        newBatchNumber = viewModel.generateNextBarcode()
                        isNewBatch = true
                    }
                    viewModel.loadMenuItemForSelection(item.itemId ?: "")
                    mrpRate = TextFieldValue(item.mrp?.toString() ?: "0")
                    salesRate = TextFieldValue(item.saleRate?.toString() ?: "0")
                    showItemDialog = false
                })
                HorizontalDivider()
            }
        }
    }

    if (showBatchDialog) {
        PurchaseBatchDialog(batches = batchList, onSelectExisting = { batch ->
            selectedBatch = batch; isNewBatch = false; purchaseRate = TextFieldValue(batch.purchase_rate.toString())
            mrpRate = TextFieldValue(batch.mrp_rate.toString()); salesRate = TextFieldValue(batch.sales_rate.toString())
            showBatchDialog = false
        }, onNewBatch = { isNewBatch = true; if (newBatchNumber.isEmpty()) newBatchNumber = viewModel.generateNextBarcode(); showBatchDialog = false }, onDismiss = { showBatchDialog = false })
    }

    if (showProductEntryDialog) {
        ProductEntryDialog(itemName = selectedItem?.itemName ?: "", count = purchaseQty.text.toIntOrNull() ?: 1, onConfirm = { addItemToCart(it); showProductEntryDialog = false }, onDismiss = { showProductEntryDialog = false })
    }

    if (showInvoiceDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(onDismissRequest = { showInvoiceDatePicker = false }, confirmButton = {
            TextButton(onClick = { datePickerState.selectedDateMillis?.let { invoiceDate = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString() }; showInvoiceDatePicker = false }) { Text("OK") }
        }) { DatePicker(state = datePickerState) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Purchase Entry", fontWeight = FontWeight.Bold)
                        if (selectedTransactionType != null) {
                            Text(selectedTransactionType?.transactionName ?: "", fontSize = 11.sp, color = Color.White.copy(0.8f))
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { showTransactionTypeDialog = true }) { Icon(Icons.Default.SettingsApplications, "Transaction Type") }
                    IconButton(onClick = { navController.navigate("purchase_list") }) { Icon(Icons.Default.EditNote, "Edit") }
                    IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, "Menu") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White)
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is PurchaseViewModel.UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PrimaryGreen) }
            is PurchaseViewModel.UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(state.message, color = Color.Red) }
            is PurchaseViewModel.UiState.Success -> {
                Column(Modifier.fillMaxSize().padding(paddingValues)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Purchase Header", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                PurchaseDropdownField("Supplier *", selectedSupplier?.ledger_name ?: "", "Select Supplier", { showSupplierDialog = true }, Icons.Default.Business)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = invoiceNo, onValueChange = { invoiceNo = it }, label = { Text("Inv No") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = invoiceDate, onValueChange = { invoiceDate = it }, label = { Text("Inv Date") }, modifier = Modifier.weight(1f), trailingIcon = { IconButton(onClick = { showInvoiceDatePicker = true }) { Icon(Icons.Default.CalendarMonth, null) } })
                                }
                                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
                            }
                        }

                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Item", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PurchaseDropdownField("Item *", selectedItem?.itemName ?: "", "Select Item", { showItemDialog = true }, Icons.Default.Inventory2, Modifier.weight(1f))
                                }
                                if (selectedItem != null) {
                                    if (isBatchEnabled) {
                                        if (isNewBatch) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(value = newBatchNumber, onValueChange = { newBatchNumber = it }, label = { Text("Batch *") }, modifier = Modifier.weight(1f), trailingIcon = { IconButton(onClick = { showBatchDialog = true }) { Icon(Icons.Default.SwapHoriz, null) } })
                                                OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("Expiry") }, modifier = Modifier.weight(1f))
                                            }
                                        } else {
                                            OutlinedCard(Modifier.fillMaxWidth().clickable { showBatchDialog = true }) {
                                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.QrCode, null, tint = PrimaryGreen)
                                                    Text(selectedBatch?.batch_number ?: "Select Batch", Modifier.padding(start = 8.dp).weight(1f))
                                                    Icon(Icons.Default.ArrowDropDown, null)
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PurchaseNumField("Box", purchaseBox, { purchaseBox = it }, Modifier.weight(1f))
                                        PurchaseNumField("Qty", purchaseQty, { purchaseQty = it }, Modifier.weight(1f))
                                        PurchaseNumField("Rate", purchaseRate, { purchaseRate = it }, Modifier.weight(1f))
                                    }
                                    Button(onClick = { if (isProductEnabled && selectedMenuItemResponse?.show_product == true) showProductEntryDialog = true else addItemToCart() }, Modifier.align(Alignment.End), colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) { Text("Add Item") }
                                }
                            }
                        }

                        if (cartItems.isNotEmpty()) {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Cart Items", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    ConfiguredItemTableForForm(
                                        formName = "Item Purchase",
                                        order = defaultTransactionItemColumnOrder,
                                        rows = cartItems.mapIndexed { index, item ->
                                            itemTableValues(
                                                ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                                ItemTableColumnKey.ITEM_CODE to item.menuItemResponse.menu_item_code,
                                                ItemTableColumnKey.ITEM_NAME to item.menuItemResponse.menu_item_name,
                                                ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                                ItemTableColumnKey.BATCH to item.batchNumber,
                                                ItemTableColumnKey.EXPIRY to item.expiryDate,
                                                ItemTableColumnKey.BOX to item.boxQty.toString(),
                                                ItemTableColumnKey.QUANTITY to item.unitQty.toString(),
                                                ItemTableColumnKey.MRP to item.mrpRate.toString(),
                                                ItemTableColumnKey.RATE to item.rate.toString(),
                                                ItemTableColumnKey.TAX_RATE to item.menuItemResponse.tax_percentage,
                                                ItemTableColumnKey.DISCOUNT to item.discount.toString(),
                                                ItemTableColumnKey.AMOUNT to item.total.toString()
                                            )
                                        }
                                    )
//                                    Column(Modifier.horizontalScroll(rememberScrollState())) {
//                                        cartItems.forEachIndexed { i, item ->
//                                            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
//                                                Text("${i + 1}. ${item.item.itemName}", Modifier.width(150.dp), maxLines = 1)
//                                                Text("Qty: ${item.unitQty}", Modifier.width(80.dp), textAlign = TextAlign.End)
//                                                Text("Rate: ${item.rate}", Modifier.width(80.dp), textAlign = TextAlign.End)
//                                                Text("Total: ${item.total}", Modifier.width(100.dp), textAlign = TextAlign.End)
//                                                IconButton(onClick = { cartItems = cartItems.toMutableList().apply { removeAt(i) } }) { Icon(Icons.Default.Delete, null, tint = Color.Red) }
//                                            }
//                                        }
//                                    }
                                }
                            }
                        }
                        
                        TransactionSettingsPickerCard(
                            settings = transactionSettings,
                            values = transactionSettings.mapNotNull { setting ->
                                val row = setting.row ?: return@mapNotNull null
                                val id = setting.id ?: return@mapNotNull null
                                transactionValues[id]?.let { row to it }
                            }.toMap(),
                            onValueChange = { row, value ->
                                transactionSettings.firstOrNull { it.row == row }?.id?.let {
                                    viewModel.onTransactionValueChange(it, value)
                                }
                            },
                            title = "Extra Charges",
                            emptyValue = "0.0",
                            tableItems = items.mapNotNull { item ->
                                val id = item.itemId ?: return@mapNotNull null
                                val name = item.itemName ?: return@mapNotNull null
                                id to name
                            }
                        )
                    }
                    Button(
                        onClick = { viewModel.savePurchase(selectedSupplier!!, cartItems, invoiceNo, invoiceDate, discountVal, remarks) }, 
                        modifier = Modifier.fillMaxWidth().padding(12.dp).height(50.dp), 
                        enabled = selectedTransactionType != null && selectedSupplier != null,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) { 
                        Text("Save Purchase (₹${String.format("%.2f", netAmount)})") 
                    }
                }
            }
        }
    }
}

@Composable
fun ProductEntryDialog(itemName: String, count: Int, onConfirm: (List<ProductEntry>) -> Unit, onDismiss: () -> Unit) { 
    val imeis = remember(count) { List(count) { mutableStateOf("") } }
    CustomDialog(onDismissRequest = onDismiss) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Product Details - $itemName", fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.weight(1f, false).heightIn(max = 400.dp)) {
                    items(count) { i ->
                        OutlinedTextField(value = imeis[i].value, onValueChange = { imeis[i].value = it }, label = { Text("IMEI ${i+1}") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onConfirm(imeis.map { ProductEntry(it.value, "", "") }) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) { Text("Done") }
                }
            }
        }
    }
}
