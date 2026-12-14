package com.resb.agencyonline.ui.screens.purchase
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.util.isTransactionSettingAmountField
import com.resb.agencyonline.util.signedTransactionSettingAmountForPurchase
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.screens.stockJournal.PurchaseBatchDialog
import com.resb.agencyonline.ui.screens.stockJournal.PurchaseDropdownField
import com.resb.agencyonline.ui.screens.stockJournal.PurchaseNumField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseViewModel
import kotlinx.coroutines.launch
import java.time.Instant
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
    
    val availableTransactions by viewModel.availableTransactions.collectAsState()
    val selectedTransactionType by viewModel.selectedTransaction.collectAsState()

    val items = viewModel.itemMasters.collectAsState().value
    val ledgers = viewModel.ledgerMasters.collectAsState().value
    val transactionLedgers = viewModel.transactionLedgerMasters.collectAsState().value

    var selectedSupplier by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var invoiceNo by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf("") }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var overDiscount by remember { mutableStateOf(TextFieldValue("0")) }
    var remarks by remember { mutableStateOf("") }
    var cartItems by remember { mutableStateOf<List<PurchaseCartItem>>(emptyList()) }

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

    var isScanningInvoice by remember { mutableStateOf(false) }
    var showScanSourceDialog by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun processCapturedImage(imageUri: Uri) {
        isScanningInvoice = true
        val stateSuccess = uiState as? PurchaseViewModel.UiState.Success
        val availableMenu = stateSuccess?.items ?: emptyList()
        com.resb.agencyonline.util.InvoiceOcrParser.processInvoiceImage(
            context = context,
            imageUri = imageUri,
            availableMenuItems = availableMenu,
            onSuccess = { result ->
                isScanningInvoice = false
                if (!result.invoiceNo.isNullOrBlank() && invoiceNo.isBlank()) {
                    invoiceNo = result.invoiceNo
                }
                if (!result.invoiceDate.isNullOrBlank() && invoiceDate.isBlank()) {
                    invoiceDate = result.invoiceDate
                }
                // Auto-select or create supplier if found in image
                if (!result.supplierName.isNullOrBlank() && selectedSupplier == null) {
                    val existingSup = ledgers.find { it.ledger_name.contains(result.supplierName, ignoreCase = true) }
                    if (existingSup != null) {
                        selectedSupplier = existingSup
                    } else {
                        viewModel.addMissingSupplier(result.supplierName) { newSupplier ->
                            selectedSupplier = newSupplier
                        }
                    }
                }

                // Process matched items
                if (result.matches.isNotEmpty()) {
                    val newItems = result.matches.map { match ->
                        val menu = match.menuItem
                        val invItem = InvItemMaster(
                            itemId = menu.menu_item_id,
                            itemCode = menu.menu_item_code,
                            itemName = menu.menu_item_name,
                            pkg = menu.unit_name,
                            category = menu.item_cat_name,
                            mrp = menu.mrp_rate,
                            batchMrp = menu.mrp_rate,
                            saleRate = menu.rate,
                            schemeRates = emptyList(),
                            stock = 0.0,
                            offer = "",
                            unitConversion = "1",
                            stockLock = "NO",
                            rateLock = menu.rate_lock,
                            batch = emptyList()
                        )
                        val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
                        val amt = match.quantity * match.rate
                        val taxAmt = amt * taxPer / 100.0

                        PurchaseCartItem(
                            item = invItem,
                            menuItemResponse = menu,
                            batchNumber = "B1",
                            batchId = "B1",
                            expiryDate = "1990-01-01",
                            boxQty = 0.0,
                            unitQty = match.quantity,
                            rate = menu.purchase_rate,
                            mrpRate = menu.mrp_rate,
                            salesRate = menu.rate,
                            amount = amt,
                            discount = 0.0,
                            taxAmount = taxAmt
                        )
                    }
                    cartItems = cartItems + newItems
                }

                // Process unmatched items -> auto create in DB and add to cart
                if (result.unmatchedItems.isNotEmpty()) {
                    result.unmatchedItems.forEach { unmatched ->
                        viewModel.addMissingMenuItem(unmatched.itemName, unmatched.rate) { newMenu ->
                            val invItem = InvItemMaster(
                                itemId = newMenu.menu_item_id,
                                itemCode = newMenu.menu_item_code,
                                itemName = newMenu.menu_item_name,
                                pkg = newMenu.unit_name,
                                category = newMenu.item_cat_name,
                                mrp = newMenu.mrp_rate,
                                batchMrp = newMenu.mrp_rate,
                                saleRate = newMenu.rate,
                                schemeRates = emptyList(),
                                stock = 0.0,
                                offer = "",
                                unitConversion = "1",
                                stockLock = "NO",
                                rateLock = newMenu.rate_lock,
                                batch = emptyList()
                            )
                            val amt = unmatched.quantity * unmatched.rate
                            val newCartItem = PurchaseCartItem(
                                item = invItem,
                                menuItemResponse = newMenu,
                                batchNumber = "B1",
                                batchId = "B1",
                                expiryDate = "1990-01-01",
                                boxQty = 0.0,
                                unitQty = unmatched.quantity,
                                rate = unmatched.rate,
                                mrpRate = newMenu.mrp_rate,
                                salesRate = newMenu.rate,
                                amount = amt,
                                discount = 0.0,
                                taxAmount = 0.0
                            )
                            cartItems = cartItems + newCartItem
                        }
                    }
                }

                val count = result.matches.size + result.unmatchedItems.size
                if (count > 0) {
                    Toast.makeText(context, "Loaded $count item(s) from invoice image!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Invoice scanned. No items detected.", Toast.LENGTH_LONG).show()
                }
            },
            onError = { err ->
                isScanningInvoice = false
                Toast.makeText(context, "OCR Scan Error: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempCameraUri?.let { processCapturedImage(it) }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { processCapturedImage(it) }
    }

    val tableScrollState = rememberScrollState()

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val totalBox = cartItems.sumOf { it.boxQty }
    val totalQty = cartItems.sumOf { it.unitQty }

    val isInterstate = selectedSupplier?.igst_status == "YES"
    val cgstAmount = if (isInterstate) 0.0 else totalTax / 2.0
    val sgstAmount = if (isInterstate) 0.0 else totalTax / 2.0
    val igstAmount = if (isInterstate) totalTax else 0.0

    var selectedTransactionSettingRows by remember { mutableStateOf(setOf<String>()) }
    var showTransactionSettingsDialog by remember { mutableStateOf(false) }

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

    val extraCharges = remember(transactionSettings, transactionValues, totalAmount) {
        viewModel.calculateExtraCharges(totalAmount, transactionValues)
    }

    val amountSettingValues = remember(selectedReceiptSettings, transactionValues, totalAmount) {
        selectedReceiptSettings.filter(::isTransactionSettingAmountField).map { setting ->
            val valueStr = setting.row?.let { transactionValues[it] }
                ?: setting.id?.let { transactionValues[it.toString()] }
                ?: setting.defaultValue
                ?: "0.0"
            setting to signedTransactionSettingAmountForPurchase(setting, valueStr, totalAmount)
        }
    }

    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netAmount = totalAmount + totalTax + extraCharges - discountVal

    // Always choose the applicable transaction before entering Purchase, including when there is one choice.
    LaunchedEffect(uiState, selectedTransactionType) {
        if (uiState is PurchaseViewModel.UiState.Success && selectedTransactionType == null) {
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
        val menu = selectedMenuItemResponse
        if (menu == null) {
            Toast.makeText(context, "Please select an item", Toast.LENGTH_SHORT).show()
            return
        }



        val batchNo = if (!isBatchEnabled) "" else if (isNewBatch) newBatchNumber.trim() else (selectedBatch?.batch_number?.trim() ?: "")
        if (isBatchEnabled && batchNo.isBlank()) {
            Toast.makeText(context, "Please enter or select a batch number", Toast.LENGTH_SHORT).show()
            return
        }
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
        if (isProductEnabled && menu.show_product) {
            val serialCount = qty.toInt()
            if (
                qty <= 0 ||
                qty != serialCount.toDouble() ||
                productEntries.size != serialCount ||
                productEntries.any { it.imeiOrSerial.isBlank() } ||
                productEntries.map { it.imeiOrSerial.trim().lowercase() }.distinct().size != productEntries.size
            ) {
                Toast.makeText(
                    context,
                    "Enter one unique IMEI / serial number for each whole product quantity",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val conversion = 1.0
        val totalQtyForCalc = qty + (box * conversion)
        val amount = (totalQtyForCalc * rate) - disc
        val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
        val taxAmount = amount * taxPer / 100.0

        val invItemMaster = InvItemMaster(
            itemId = menu.menu_item_id,
            itemCode = menu.menu_item_code,
            itemName = menu.menu_item_name,
            pkg = menu.unit_name,
            category = menu.item_cat_name,
            mrp = menu.mrp_rate,
            batchMrp = menu.mrp_rate,
            saleRate = menu.rate,
            schemeRates = emptyList(),
            stock = 0.0,
            offer = "",
            unitConversion = "1",
            stockLock = "NO",
            rateLock = menu.rate_lock,
            batch = emptyList()
        )

        cartItems = cartItems + PurchaseCartItem(
            item = invItemMaster,
            menuItemResponse = menu,
            batchNumber = batchNo,
            batchId = if (isBatchEnabled && !isNewBatch) selectedBatch?.batch_id.orEmpty() else "",
            expiryDate = expiryDate.ifEmpty { "1990-01-01" },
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
        selectedMenuItemResponse = null
        selectedBatch = null
        isNewBatch = false
        newBatchNumber = ""
        expiryDate = ""
        viewModel.clearSelectedMenuItemResponse()
        purchaseQty = TextFieldValue("1")
        purchaseBox = TextFieldValue("0")
        purchaseRate = TextFieldValue("0")
        itemDiscount = TextFieldValue("0")
    }

    fun addSelectedItem() {
        val menu = selectedMenuItemResponse
        if (menu == null) {
            Toast.makeText(context, "Please select an item", Toast.LENGTH_SHORT).show()
            return
        }
        Log.d("selected item","$menu")
        val qty = purchaseQty.text.toDoubleOrNull() ?: 0.0
        val batchNo = if (isNewBatch) newBatchNumber.trim() else selectedBatch?.batch_number.orEmpty().trim()
        if (isBatchEnabled && batchNo.isBlank()) {
            Toast.makeText(context, "Please enter or select a batch number", Toast.LENGTH_SHORT).show()
            return
        }
        if (isProductEnabled && menu.show_product) {
            if (qty <= 0 || qty != qty.toInt().toDouble()) {
                Toast.makeText(
                    context,
                    "Product-tracked quantity must be a positive whole number",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            showProductEntryDialog = true
        } else {
            addItemToCart()
        }
    }

    fun updateCartCell(index: Int, key: ItemTableColumnKey, rawValue: String) {
        val value = rawValue.toDoubleOrNull() ?: return
        cartItems = cartItems.mapIndexed { row, current ->
            if (row != index) return@mapIndexed current
            val box = if (key == ItemTableColumnKey.BOX) value else current.boxQty
            val qty = if (key in setOf(ItemTableColumnKey.QUANTITY, ItemTableColumnKey.NOS, ItemTableColumnKey.PCS)) value else current.unitQty
            val rate = if (key == ItemTableColumnKey.RATE) value else current.rate
            val mrp = if (key == ItemTableColumnKey.MRP) value else current.mrpRate
            val salesRate = if (key == ItemTableColumnKey.SALES) value else current.salesRate
            val discount = if (key == ItemTableColumnKey.DISCOUNT) value else current.discount
            val amount = (qty + box) * rate - discount
            val taxRate = current.menuItemResponse.tax_percentage.toDoubleOrNull() ?: 0.0
            val tax = amount * taxRate / 100.0
            current.copy(
                boxQty = box,
                unitQty = qty,
                rate = rate,
                mrpRate = mrp,
                salesRate = salesRate,
                discount = discount,
                amount = amount,
                taxAmount = tax,
                total = amount + tax
            )
        }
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
                        val prevTrans = selectedTransactionType
                        showSuccessDialog = false
                        cartItems = emptyList()
                        selectedSupplier = null
                        selectedMenuItemResponse = null
                        purchaseQty = TextFieldValue("0")
                        purchaseBox = TextFieldValue("0")
                        purchaseRate = TextFieldValue("0")
                        mrpRate = TextFieldValue("0")
                        salesRate = TextFieldValue("0")
                        itemDiscount = TextFieldValue("0")
                        overDiscount = TextFieldValue("0")
                        remarks = ""
                        invoiceNo = ""
                        invoiceDate = ""
                        selectedTransactionSettingRows = emptySet()
                        if (prevTrans != null) {
                            viewModel.onTransactionSelected(prevTrans)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("New Purchase") }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    showSuccessDialog = false
                    onBack()
                }) { Text("Close") }
            }
        )
    }

    if (showTransactionTypeDialog) {
        val filteredTransactions = remember(availableTransactions, transactionTypeSearch) {
            if (transactionTypeSearch.isBlank()) availableTransactions
            else availableTransactions.filter {
                it.transactionName?.contains(transactionTypeSearch, ignoreCase = true) == true
            }
        }
        AlertDialog(
            onDismissRequest = { if (selectedTransactionType != null) { showTransactionTypeDialog = false; transactionTypeSearch = "" } },
            title = { Text("Select Transaction Type") },
            text = {
                Column {
                    OutlinedTextField(
                        value = transactionTypeSearch,
                        onValueChange = { transactionTypeSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search type...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (transactionTypeSearch.isNotEmpty()) {
                                IconButton(onClick = { transactionTypeSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        if (filteredTransactions.isEmpty()) {
                            Text(
                                "No active Item Purchase transactions are configured.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn {
                                items(filteredTransactions, key = { it.transactionId ?: it.hashCode() }) { trans ->
                                    ListItem(
                                        headlineContent = { Text(trans.transactionName ?: "", fontWeight = FontWeight.Bold) },
                                        supportingContent = { Text(trans.fullname ?: "", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.fillMaxWidth().clickable {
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
                }
            },
            confirmButton = {
                TextButton(onClick = { showTransactionTypeDialog = false; transactionTypeSearch = "" }) {
                    Text("Close")
                }
            }
        )
    }

    if (showSupplierDialog) {
        val filteredSuppliers = remember(ledgers, supplierSearch) {
            if (supplierSearch.isBlank()) ledgers
            else ledgers.filter { it.ledger_name.contains(supplierSearch, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showSupplierDialog = false; supplierSearch = "" },
            title = { Text("Select Supplier") },
            text = {
                Column {
                    OutlinedTextField(
                        value = supplierSearch,
                        onValueChange = { supplierSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Supplier") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (supplierSearch.isNotEmpty()) {
                                IconButton(onClick = { supplierSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredSuppliers, key = { it.ledger_id }) { ledger ->
                                ListItem(
                                    headlineContent = { Text(ledger.ledger_name, fontWeight = FontWeight.Bold) },
                                    supportingContent = {
                                        if (ledger.place.isNotBlank()) {
                                            Text("Place: ${ledger.place}")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedSupplier = ledger
                                        showSupplierDialog = false
                                        supplierSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSupplierDialog = false; supplierSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showTransactionSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showTransactionSettingsDialog = false },
            title = { Text("Select Transaction Setting") },
            text = {
                Column {
                    if (availableReceiptSettings.isEmpty()) {
                        Text("No additional settings available.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                            items(availableReceiptSettings, key = { it.id ?: it.hashCode() }) { setting ->
                                ListItem(
                                    headlineContent = {
                                        Text(setting.displayName?.takeIf { it.isNotBlank() } ?: setting.name.orEmpty())
                                    },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        setting.row?.let { row ->
                                            selectedTransactionSettingRows = selectedTransactionSettingRows + row
                                        }
                                        showTransactionSettingsDialog = false
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTransactionSettingsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showItemDialog) {
        val filteredItems = remember(items, itemSearch) {
            if (itemSearch.isBlank()) items
            else items.filter { it.menu_item_name.contains(itemSearch, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showItemDialog = false; itemSearch = "" },
            title = { Text("Select Item") },
            text = {
                Column {
                    OutlinedTextField(
                        value = itemSearch,
                        onValueChange = { itemSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Item") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (itemSearch.isNotEmpty()) {
                                IconButton(onClick = { itemSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredItems, key = { it.menu_item_id ?: it.hashCode() }) { item ->
                                val isSelected = cartItems.any { it.item.itemId == item.menu_item_id }
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            item.menu_item_name ?: "",
                                            color = if (isSelected) PrimaryGreen else Color.Black,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            "Unit: ${item.unit_name ?: "PCS"}",
                                            color = if (isSelected) PrimaryGreen else Color.Black
                                        )
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "₹${item.rate}",
                                                color = if (isSelected) PrimaryGreen else Color.Black
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "Added",
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedMenuItemResponse = item
                                        selectedBatch = null
                                        viewModel.clearSelectedMenuItemResponse()
                                        if (isBatchEnabled) {
                                            viewModel.loadBatchesForItem(item.menu_item_id)
                                            newBatchNumber = viewModel.generateNextBarcode()
                                            isNewBatch = true
                                        }
                                        viewModel.loadMenuItemForSelection(item.menu_item_id)
                                        mrpRate = TextFieldValue(item.mrp_rate.toString())
                                        salesRate = TextFieldValue(item.rate.toString())
                                        showItemDialog = false
                                        itemSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showItemDialog = false; itemSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showScanSourceDialog) {
        AlertDialog(
            onDismissRequest = { showScanSourceDialog = false },
            title = { Text("Scan Purchase Invoice", fontWeight = FontWeight.Bold) },
            text = { Text("Choose how you would like to scan your purchase bill/invoice:") },
            confirmButton = {
                Button(
                    onClick = {
                        showScanSourceDialog = false
                        try {
                            val tempFile = java.io.File.createTempFile("invoice_scan_", ".jpg", context.cacheDir)
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                tempFile
                            )
                            tempCameraUri = uri
                            cameraLauncher.launch(uri)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Photo")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showScanSourceDialog = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Image")
                }
            }
        )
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
                        Text("Purchase", fontWeight = FontWeight.Bold)
                        if (selectedTransactionType != null) {
                            Text(selectedTransactionType?.transactionName ?: "", fontSize = 11.sp, color = Color.White.copy(0.8f))
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(
                        onClick = { showScanSourceDialog = true },
                        enabled = !isScanningInvoice
                    ) {
                        if (isScanningInvoice) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.DocumentScanner, contentDescription = "Scan Invoice Image")
                        }
                    }
                    IconButton(onClick = { showTransactionTypeDialog = true }) { Icon(Icons.Default.SettingsApplications, "Transaction Type") }
                    IconButton(onClick = { navController.navigate("purchase_list") }) { Icon(Icons.Default.EditNote, "Edit") }
                    IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, "Menu") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
                windowInsets = WindowInsets(0.dp)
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
                                PurchaseDropdownField(
                                    "Supplier *",
                                    selectedSupplier?.ledger_name ?: "",
                                    "Select Supplier",
                                    { showSupplierDialog = true },
                                    Icons.Default.Business
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = invoiceNo, onValueChange = { invoiceNo = it }, label = { Text("Inv No") }, modifier = Modifier.weight(0.8f))
                                    OutlinedTextField(value = invoiceDate, onValueChange = { invoiceDate = it }, label = { Text("Inv Date") }, modifier = Modifier.weight(1f), trailingIcon = { IconButton(onClick = { showInvoiceDatePicker = true }) { Icon(Icons.Default.CalendarMonth, null) } })
                                }
//                                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
                            }
                        }

                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Item", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PurchaseDropdownField(
                                        "Item *",
                                        selectedMenuItemResponse?.menu_item_name ?: "",
                                        "Select Item",
                                        { showItemDialog = true },
                                        Icons.Default.Inventory2,
                                        Modifier.weight(1f)
                                    )
                                }
                                if (selectedMenuItemResponse != null) {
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
                                        PurchaseNumField(
                                            "Box",
                                            purchaseBox,
                                            { purchaseBox = it },
                                            Modifier.weight(1f)
                                        )
                                        PurchaseNumField(
                                            "Qty",
                                            purchaseQty,
                                            { purchaseQty = it },
                                            Modifier.weight(1f)
                                        )
                                        PurchaseNumField(
                                            "Rate",
                                            purchaseRate,
                                            { purchaseRate = it },
                                            Modifier.weight(1f)
                                        )
                                    }
                                    Button(
                                        onClick = { addSelectedItem() },
                                        modifier = Modifier.align(Alignment.End),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                                    ) { Text("Add Item") }
                                }
                            }
                        }

        if (cartItems.isNotEmpty()) {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Cart Items", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    EditableConfiguredItemTableForForm(
                                        formName = "Item Purchase",
                                        editableKeys = setOf(
                                            ItemTableColumnKey.BOX,
                                            ItemTableColumnKey.QUANTITY,
                                            ItemTableColumnKey.NOS,
                                            ItemTableColumnKey.PCS,
                                            ItemTableColumnKey.MRP,
                                            ItemTableColumnKey.RATE,
                                            ItemTableColumnKey.SALES,
                                            ItemTableColumnKey.DISCOUNT
                                        ),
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
                                                ItemTableColumnKey.SALES to item.salesRate.toString(),
                                                ItemTableColumnKey.DISCOUNT to item.discount.toString(),
                                                ItemTableColumnKey.AMOUNT to item.total.toString()
                                            )
                                        },
                                        onValueChange = ::updateCartCell,
                                        onRemoveRow = { row -> cartItems = cartItems.filterIndexed { i, _ -> i != row } }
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
                        
                        if (cartItems.isNotEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Summary",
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
                                            setting.displayName?.takeIf { it.isNotBlank() } ?: setting.name.orEmpty(),
                                            amount
                                        )
                                    }
//                                    Row(
//                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
//                                        horizontalArrangement = Arrangement.SpaceBetween,
//                                        verticalAlignment = Alignment.CenterVertically
//                                    ) {
//                                        Text("Total Discount:", style = MaterialTheme.typography.titleSmall)
//                                        OutlinedTextField(
//                                            value = overDiscount,
//                                            onValueChange = { overDiscount = it },
//                                            modifier = Modifier.width(100.dp).height(50.dp),
//                                            textStyle = TextStyle(
//                                                fontSize = 14.sp,
//                                                textAlign = TextAlign.End
//                                            ),
//                                            keyboardOptions = KeyboardOptions(
//                                                keyboardType = KeyboardType.Number
//                                            ),
//                                            singleLine = true
//                                        )
//                                    }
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
                                            "₹ " + String.format(java.util.Locale.getDefault(), "%.2f", netAmount),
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
                                                setting.displayName?.takeIf { it.isNotBlank() } ?: setting.name.orEmpty(),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            IconButton(
                                                onClick = {
                                                    setting.row?.let { row ->
                                                        selectedTransactionSettingRows = selectedTransactionSettingRows - row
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
                                        onValueChange = { settingIdStr, value ->
                                            viewModel.onTransactionValueChange(settingIdStr, value)
                                        },
                                        customers = emptyList(),
                                        staff = emptyList(),
                                        ledgers = emptyList(),
                                        partyLedger = null,
                                        storeSelectedIdsForLookupTables = true,
                                        ledgerOptions = transactionLedgers.mapNotNull { ledger ->
                                            val id = ledger.ledger_id
                                            val name = ledger.ledger_name
                                            if (id.isNotBlank() && name.isNotBlank()) id to name else null
                                        }
                                    )
                                }
                            }
                        }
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

    // These custom overlays must be composed after the Scaffold so it cannot
    // paint over them and make the batch/product-entry flow appear stuck.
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
                isNewBatch = true
                if (newBatchNumber.isEmpty()) {
                    newBatchNumber = viewModel.generateNextBarcode()
                }
                showBatchDialog = false
            },
            onDismiss = { showBatchDialog = false }
        )
    }

    if (showProductEntryDialog) {
        ProductEntryDialogs(
            itemName = selectedMenuItemResponse?.menu_item_name.orEmpty(),
            count = purchaseQty.text.toDoubleOrNull()?.toInt() ?: 0,
            onConfirm = { entries ->
                addItemToCart(entries)
                if (selectedMenuItemResponse == null) showProductEntryDialog = false
            },
            onDismiss = { showProductEntryDialog = false }
        )
    }
}

@Composable
private fun ReceiptSummaryRow(label: String, amount: Double, color: Color = Color.Unspecified) {
    val formattedAmount = if (amount < 0) {
        "- ₹ " + String.format(java.util.Locale.getDefault(), "%.2f", kotlin.math.abs(amount))
    } else {
        "₹ " + String.format(java.util.Locale.getDefault(), "%.2f", amount)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = color)
        Text(
            formattedAmount,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

