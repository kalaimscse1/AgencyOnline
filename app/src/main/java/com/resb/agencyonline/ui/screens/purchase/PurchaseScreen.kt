package com.resb.agencyonline.ui.screens.purchase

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
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.components.BarcodeScannerButton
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

    // Read batch/product settings from session inventory settings each recomposition so they stay current
    val isBatchEnabled = viewModel.sessionManager.getInventorySetting()?.batch ?: false
    val isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val batchList by viewModel.batches.collectAsState()
    val menuItemResponse by viewModel.selectedMenuItemResponse.collectAsState()
    val transactionSettings by viewModel.transactionSettings.collectAsState()
    val transactionValues by viewModel.transactionValues.collectAsState()
    val extraCharges by viewModel.extraCharges.collectAsState()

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
    var successBillNo by remember { mutableStateOf("") }

    var supplierSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }

    // Scroll state for the items table
    val tableScrollState = rememberScrollState()

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val totalBox = cartItems.sumOf { it.boxQty }
    val totalQty = cartItems.sumOf { it.unitQty }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    
    // extraCharges already calculated in ViewModel respecting Credit/Debit
    val netAmount = totalAmount + totalTax + extraCharges - discountVal

    LaunchedEffect(menuItemResponse) {
        selectedMenuItemResponse = menuItemResponse
        // Auto-populate purchase rate when item details load
        if (menuItemResponse != null) {
            // Always update rate if we cleared it on selection or if it's zero/empty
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
        val menu = selectedMenuItemResponse ?: run {
            Toast.makeText(context, "Item details not fully loaded", Toast.LENGTH_SHORT).show()
            return
        }
        val batchNo = if (!isBatchEnabled) "" else if (isNewBatch) newBatchNumber else (selectedBatch?.batch_number ?: "")
        if (isBatchEnabled && batchNo.isBlank()) {
            Toast.makeText(context, "Please select or enter a batch number", Toast.LENGTH_SHORT).show()
            return
        }
        val qty = purchaseQty.text.toDoubleOrNull() ?: 0.0
        // Fix: Only ignore box for serialised products if product setting is enabled
        val box = if (isProductEnabled && menu.show_product == true) 0.0 else purchaseBox.text.toDoubleOrNull() ?: 0.0
        val rate = purchaseRate.text.toDoubleOrNull() ?: 0.0
        val mrp = mrpRate.text.toDoubleOrNull() ?: 0.0
        val saleRt = salesRate.text.toDoubleOrNull() ?: 0.0
        val disc = itemDiscount.text.toDoubleOrNull() ?: 0.0
        
        if (qty <= 0 && box <= 0) {
            Toast.makeText(context, "Please enter quantity", Toast.LENGTH_SHORT).show()
            return
        }

        // Calculate amount based on conversion if box is provided
        val conversion = item.unitConversion?.toDoubleOrNull() ?: 1.0
        val totalQtyForCalc = qty + (box * conversion)
        val amount = (totalQtyForCalc * rate) - disc
        
        // Calculate tax for the row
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
        selectedBatch = null
        isNewBatch = false
        newBatchNumber = ""
        expiryDate = ""
        purchaseQty = TextFieldValue("1")
        purchaseBox = TextFieldValue("0")
        purchaseRate = TextFieldValue("0")
        mrpRate = TextFieldValue("0")
        salesRate = TextFieldValue("0")
        itemDiscount = TextFieldValue("0")
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(48.dp)) },
            title = { Text("Purchase Saved!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
            text = { Text("Bill No: $successBillNo", textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        cartItems = emptyList()
                        selectedSupplier = null
                        invoiceNo = ""
                        invoiceDate = ""
                        overDiscount = TextFieldValue("0")
                        remarks = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("New Purchase") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSuccessDialog = false; onBack() }) { Text("Close") }
            }
        )
    }

    if (showSupplierDialog) {
        PurchaseSelectionDialog(
            title = "Select Supplier",
            searchHint = "Search supplier...",
            searchValue = supplierSearch,
            onSearchChange = { supplierSearch = it },
            onDismiss = { showSupplierDialog = false }
        ) {
            ledgers.filter {
                it.ledger_name.contains(supplierSearch, ignoreCase = true) || it.place.contains(supplierSearch, ignoreCase = true)
            }.forEach { ledger ->
                ListItem(
                    headlineContent = { Text(ledger.ledger_name) },
                    supportingContent = { Text(ledger.place, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable { selectedSupplier = ledger; showSupplierDialog = false; supplierSearch = "" }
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
            onDismiss = { showItemDialog = false }
        ) {
            items.filter {
                it.itemName?.contains(itemSearch, ignoreCase = true) == true ||
                it.itemCode?.contains(itemSearch, ignoreCase = true) == true
            }.forEach { item ->
                ListItem(
                    headlineContent = { Text(item.itemName ?: "") },
                    supportingContent = { Text("${item.itemCode ?: ""} | Stock: ${item.stock ?: 0.0}", style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        selectedItem = item
                        // Clear previous selection metadata immediately
                        selectedMenuItemResponse = null
                        viewModel.clearSelectedMenuItemResponse()
                        purchaseRate = TextFieldValue("") // Clear to allow auto-population from LaunchedEffect

                        if (isBatchEnabled) {
                            viewModel.loadBatchesForItem(item.itemId?.toLong() ?: 0L)
                            // Generate next batch number automatically on item selection
                            newBatchNumber = viewModel.generateNextBarcode()
                            isNewBatch = true
                        }
                        viewModel.loadMenuItemForSelection(item.itemId?.toLong() ?: 0L)
                        mrpRate = TextFieldValue(item.mrp?.toString() ?: "0")
                        salesRate = TextFieldValue(item.saleRate?.toString() ?: "0")
                        showItemDialog = false
                        itemSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showBatchDialog) {
        PurchaseBatchDialog(
            batches = batchList,
            onSelectExisting = { batch ->
                selectedBatch = batch
                isNewBatch = false
                purchaseRate = TextFieldValue(batch.purchase_rate.toString())
                mrpRate = TextFieldValue(batch.mrp_rate.toString())
                salesRate = TextFieldValue(batch.sales_rate.toString())
                showBatchDialog = false
            },
            onNewBatch = { 
                isNewBatch = true; 
                selectedBatch = null; 
                // Generate a number if one isn't already set
                if (newBatchNumber.isEmpty()) {
                    newBatchNumber = viewModel.generateNextBarcode()
                }
                showBatchDialog = false 
            },
            onDismiss = { showBatchDialog = false }
        )
    }

    if (showProductEntryDialog) {
        val qtyCount = purchaseQty.text.toIntOrNull()?.coerceAtLeast(1) ?: 1
        ProductEntryDialog(
            itemName = selectedItem?.itemName ?: "",
            count = qtyCount,
            onConfirm = { entries ->
                addItemToCart(entries)
                showProductEntryDialog = false
            },
            onDismiss = { showProductEntryDialog = false }
        )
    }

    if (showInvoiceDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showInvoiceDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        invoiceDate = selected.toString()
                    }
                    showInvoiceDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showInvoiceDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Purchase Entry", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { navController.navigate("purchase_list") }) { Icon(Icons.Default.EditNote, contentDescription = "Edit") }
                    IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, contentDescription = "Menu") }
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
        when (val state = uiState) {
            is PurchaseViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is PurchaseViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadDetails() }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) { Text("Retry") }
                    }
                }
            }
            is PurchaseViewModel.UiState.Success -> {
                Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Header card
                        Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Purchase Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                PurchaseDropdownField(
                                    label = "Supplier *",
                                    value = selectedSupplier?.ledger_name ?: "",
                                    placeholder = "Select Supplier",
                                    onClick = { showSupplierDialog = true },
                                    icon = Icons.Default.Business
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = invoiceNo,
                                        onValueChange = { invoiceNo = it },
                                        label = { Text("Invoice No", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 13.sp),
                                        leadingIcon = { Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                    )
                                    OutlinedTextField(
                                        value = invoiceDate,
                                        onValueChange = { invoiceDate = it },
                                        label = { Text("Invoice Date", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        placeholder = { Text("yyyy-MM-dd", fontSize = 11.sp) },
                                        textStyle = TextStyle(fontSize = 13.sp),
                                        trailingIcon = {
                                            IconButton(onClick = { showInvoiceDatePicker = true }) {
                                                Icon(Icons.Default.CalendarMonth, contentDescription = "Select Date", modifier = Modifier.size(18.dp))
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                    )
                                }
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
                        }

                        // Add Item card
                        Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Item", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PurchaseDropdownField(
                                        label = "Item *",
                                        value = selectedItem?.itemName ?: "",
                                        placeholder = "Select Item",
                                        onClick = { showItemDialog = true },
                                        icon = Icons.Default.Inventory2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BarcodeScannerButton(
                                        onBarcodeScanned = { code ->
                                            val foundItem = items.find { it.itemCode?.equals(code, ignoreCase = true) == true }
                                            if (foundItem != null) {
                                                selectedItem = foundItem
                                                selectedMenuItemResponse = null
                                                viewModel.clearSelectedMenuItemResponse()
                                                purchaseRate = TextFieldValue("")
                                                if (isBatchEnabled) {
                                                    viewModel.loadBatchesForItem(foundItem.itemId?.toLong() ?: 0L)
                                                    newBatchNumber = viewModel.generateNextBarcode()
                                                    isNewBatch = true
                                                }
                                                viewModel.loadMenuItemForSelection(foundItem.itemId?.toLong() ?: 0L)
                                                mrpRate = TextFieldValue(foundItem.mrp?.toString() ?: "0")
                                                salesRate = TextFieldValue(foundItem.saleRate?.toString() ?: "0")
                                            } else {
                                                Toast.makeText(context, "Item not found for barcode: $code", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onError = { error -> Toast.makeText(context, error, Toast.LENGTH_SHORT).show() },
                                        tint = PrimaryGreen
                                    )
                                }
                                if (selectedItem != null) {
                                    // Show batch UI only when batch is enabled in inventory settings
                                    if (isBatchEnabled) {
                                        if (!isNewBatch && selectedBatch == null) {
                                            PurchaseDropdownField(
                                                label = "Batch",
                                                value = "",
                                                placeholder = "Select or Create Batch",
                                                onClick = { showBatchDialog = true },
                                                icon = Icons.Default.QrCode
                                            )
                                        } else if (isNewBatch) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = newBatchNumber,
                                                    onValueChange = { newBatchNumber = it },
                                                    label = { Text("Batch No *", fontSize = 11.sp) },
                                                    modifier = Modifier.weight(1f),
                                                    singleLine = true,
                                                    textStyle = TextStyle(fontSize = 13.sp),
                                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen),
                                                    trailingIcon = {
                                                        IconButton(onClick = { showBatchDialog = true }) {
                                                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                )
                                                OutlinedTextField(
                                                    value = expiryDate,
                                                    onValueChange = { expiryDate = it },
                                                    label = { Text("Expiry", fontSize = 11.sp) },
                                                    modifier = Modifier.weight(1f),
                                                    placeholder = { Text("yyyy-MM-dd", fontSize = 11.sp) },
                                                    singleLine = true,
                                                    textStyle = TextStyle(fontSize = 13.sp),
                                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                                )
                                            }
                                        } else {
                                            OutlinedCard(
                                                modifier = Modifier.fillMaxWidth().clickable { showBatchDialog = true },
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
                                            ) {
                                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                                                    Spacer(Modifier.width(8.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text("Batch", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        Text(selectedBatch?.batch_number ?: "", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                    }
                                                    Text("Stock: ${selectedBatch?.stock_qty ?: 0.0}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PurchaseNumField("Box", purchaseBox, { newVal ->
                                            purchaseBox = newVal
                                            val boxVal = newVal.text.toDoubleOrNull() ?: 0.0
                                            val conversion = selectedItem?.unitConversion?.toDoubleOrNull() ?: 1.0
                                            if (boxVal > 0) {
                                                val totalQty = boxVal * conversion
                                                purchaseQty = TextFieldValue(totalQty.toString())
                                            }
                                        }, Modifier.weight(1f))
                                        PurchaseNumField("Qty", purchaseQty, { purchaseQty = it }, Modifier.weight(1f))
                                        PurchaseNumField("Rate", purchaseRate, { purchaseRate = it }, Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PurchaseNumField("MRP", mrpRate, { mrpRate = it }, Modifier.weight(1f))
                                        PurchaseNumField("Sale Rate", salesRate, { salesRate = it }, Modifier.weight(1f))
                                        PurchaseNumField("Discount", itemDiscount, { itemDiscount = it }, Modifier.weight(1f))
                                    }

                                    val conversion = selectedItem?.unitConversion?.toDoubleOrNull() ?: 1.0
                                    val qty = purchaseQty.text.toDoubleOrNull() ?: 0.0
                                    val box = if (isProductEnabled && selectedMenuItemResponse?.show_product == true) 0.0 else purchaseBox.text.toDoubleOrNull() ?: 0.0
                                    val rate = purchaseRate.text.toDoubleOrNull() ?: 0.0
                                    val disc = itemDiscount.text.toDoubleOrNull() ?: 0.0
                                    
                                    val totalQtyForCalc = qty + (box * conversion)
                                    val rowAmount = (totalQtyForCalc * rate) - disc

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Amount: ₹${String.format("%.2f", rowAmount)}", fontWeight = FontWeight.SemiBold, color = PrimaryGreen, fontSize = 14.sp)
                                        Button(
                                            onClick = {
                                                if (isProductEnabled && selectedMenuItemResponse?.show_product == true) {
                                                    showProductEntryDialog = true
                                                } else {
                                                    addItemToCart()
                                                }
                                            },
                                            enabled = selectedMenuItemResponse != null,
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add", fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Items table
                        if (cartItems.isNotEmpty()) {
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    Spacer(Modifier.height(8.dp))

                                    // Scrollable table section
                                    Column(modifier = Modifier.fillMaxWidth().horizontalScroll(tableScrollState)) {
                                        Row(
                                            modifier = Modifier
                                                .width(600.dp) // Set fixed width for scrollable content
                                                .background(PrimaryGreen.copy(alpha = 0.1f))
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text("#", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(30.dp))
                                            Text("Item", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(180.dp))
                                            if (isBatchEnabled) Text("Batch", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(100.dp))
                                            Text("Qty", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                            Text("Box", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                            Text("Rate", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
                                            Text("Amt", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                                            Spacer(Modifier.width(40.dp))
                                        }
                                        cartItems.forEachIndexed { index, cartItem ->
                                            Row(
                                                modifier = Modifier
                                                    .width(600.dp)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${index + 1}", fontSize = 11.sp, modifier = Modifier.width(30.dp))
                                                Text(cartItem.item.itemName ?: "", fontSize = 11.sp, modifier = Modifier.width(180.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                if (isBatchEnabled) Text(cartItem.batchNumber, fontSize = 10.sp, modifier = Modifier.width(100.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(String.format("%.1f", cartItem.unitQty), fontSize = 11.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                                Text(String.format("%.1f", cartItem.boxQty), fontSize = 11.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                                Text(String.format("%.2f", cartItem.rate), fontSize = 11.sp, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
                                                Text(String.format("%.2f", cartItem.amount), fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                                                IconButton(onClick = { cartItems = cartItems.toMutableList().also { it.removeAt(index) } }, modifier = Modifier.size(40.dp)) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            if (index < cartItems.size - 1) HorizontalDivider(thickness = 0.5.dp)
                                        }
                                    }
                                }
                            }
                        }

                        // Transaction Settings card
                        // Filter out HIDE fields from being displayed in the screen
                        val visibleSettings = transactionSettings.filter { it.locked?.uppercase() != "HIDE" }
                        if (visibleSettings.isNotEmpty()) {
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Extra Charges / Adjustments", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    visibleSettings.forEach { setting ->
                                        val value = transactionValues[setting.id] ?: setting.defaultValue ?: "0.0"
                                        OutlinedTextField(
                                            value = value,
                                            onValueChange = { newVal ->
                                                if (newVal.isEmpty() || newVal.matches(Regex("^\\d*\\.?\\d*$"))) {
                                                    viewModel.onTransactionValueChange(setting.id ?: 0L, newVal)
                                                }
                                            },
                                            label = { Text(setting.displayName ?: setting.name ?: "", fontSize = 11.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                        )
                                    }
                                }
                            }
                        }

                        // Totals card
                        Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                HorizontalDivider()
                                PurchaseTotalRow("Total Qty", String.format("%.2f", totalQty))
                                PurchaseTotalRow("Total Box", String.format("%.2f", totalBox))
                                PurchaseTotalRow("Taxable Amount", "₹${String.format("%.2f", totalAmount)}")
                                PurchaseTotalRow("Tax", "₹${String.format("%.2f", totalTax)}")
                                if (extraCharges != 0.0) {
                                    PurchaseTotalRow("Extra Charges", "₹${String.format("%.2f", extraCharges)}")
                                }
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Discount", fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    OutlinedTextField(
                                        value = overDiscount,
                                        onValueChange = { new -> if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) overDiscount = new },
                                        modifier = Modifier.width(120.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                        prefix = { Text("₹", fontSize = 13.sp) },
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                    )
                                }
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth().background(PrimaryGreen.copy(alpha = 0.08f)).padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Net Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("₹${String.format("%.2f", netAmount)}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryGreen)
                                }
                            }
                        }
                    }

                    val isSaving = saveState is PurchaseViewModel.SaveState.Saving
                    Button(
                        onClick = {
                            if (selectedSupplier == null) { Toast.makeText(context, "Please select a supplier", Toast.LENGTH_SHORT).show(); return@Button }
                            if (cartItems.isEmpty()) { Toast.makeText(context, "Please add at least one item", Toast.LENGTH_SHORT).show(); return@Button }
                            viewModel.savePurchase(
                                supplier = selectedSupplier!!,
                                cartItems = cartItems,
                                invoiceNo = invoiceNo,
                                invoiceDate = invoiceDate,
                                overDiscount = discountVal,
                                remarks = remarks
                            )
                        },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth().padding(12.dp).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Saving...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Purchase  ₹${String.format("%.2f", netAmount)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PurchaseDropdownField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    value.ifEmpty { placeholder },
                    fontSize = 13.sp,
                    color = if (value.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
        }
    }
}

@Composable
fun PurchaseNumField(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { new ->
            if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(new)
        },
        label = { Text(label, fontSize = 10.sp) },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
    )
}

@Composable
fun PurchaseTotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PurchaseSelectionDialog(
    title: String,
    searchHint: String,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                OutlinedTextField(
                    value = searchValue,
                    onValueChange = onSearchChange,
                    placeholder = { Text(searchHint, fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                )
                LazyColumn(Modifier.weight(1f)) { item { content() } }
            }
        }
    }
}

/**
 * Dialog shown when an item with [show_product = true] is added to the purchase cart
 * and the product inventory setting is enabled. Collects IMEI / serial number, model,
 * and description for each unit in [count].
 */
@Composable
fun ProductEntryDialog(
    itemName: String,
    count: Int,
    onConfirm: (List<ProductEntry>) -> Unit,
    onDismiss: () -> Unit
) {
    // Separate mutable states per field per row so Compose tracks them independently
    val imeis = remember(count) { List(count) { mutableStateOf("") } }
    val models = remember(count) { List(count) { mutableStateOf("") } }
    val descriptions = remember(count) { List(count) { mutableStateOf("") } }
    var hasError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryGreen)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Product Details",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            "$itemName  ·  $count unit${if (count > 1) "s" else ""}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                if (hasError) {
                    Text(
                        "IMEI / Serial No is required for every entry",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // One card per unit
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(imeis.indices.toList()) { index ->
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Entry ${index + 1} of $count",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = PrimaryGreen
                                )
                                OutlinedTextField(
                                    value = imeis[index].value,
                                    onValueChange = { imeis[index].value = it },
                                    label = { Text("IMEI / Serial No *", fontSize = 10.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 13.sp),
                                    isError = hasError && imeis[index].value.isBlank(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryGreen,
                                        focusedLabelColor = PrimaryGreen
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = models[index].value,
                                        onValueChange = { models[index].value = it },
                                        label = { Text("Model", fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 13.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            focusedLabelColor = PrimaryGreen
                                        )
                                    )
                                    OutlinedTextField(
                                        value = descriptions[index].value,
                                        onValueChange = { descriptions[index].value = it },
                                        label = { Text("Description", fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 13.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            focusedLabelColor = PrimaryGreen
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (imeis.any { it.value.isBlank() }) {
                                hasError = true
                            } else {
                                onConfirm(
                                    List(count) { i ->
                                        ProductEntry(
                                            imeiOrSerial = imeis[i].value.trim(),
                                            model = models[i].value.trim(),
                                            description = descriptions[i].value.trim()
                                        )
                                    }
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
fun PurchaseBatchDialog(
    batches: List<TblBatchResponse>,
    onSelectExisting: (TblBatchResponse) -> Unit,
    onNewBatch: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Batch", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().padding(12.dp).clickable { onNewBatch() },
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AddBox, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create New Batch", fontWeight = FontWeight.SemiBold, color = PrimaryGreen)
                    }
                }
                if (batches.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No existing batches.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    Text("Existing Batches", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(Modifier.weight(1f)) {
                        itemsIndexed(batches) { _, batch ->
                            Column(modifier = Modifier.fillMaxWidth().clickable { onSelectExisting(batch) }.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(batch.batch_number, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                    Text("Stock: ${batch.stock_qty}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text("MRP: ₹${batch.mrp_rate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Buy: ₹${batch.purchase_rate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (batch.expiry_date.isNotBlank()) Text("Exp: ${batch.expiry_date}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}
