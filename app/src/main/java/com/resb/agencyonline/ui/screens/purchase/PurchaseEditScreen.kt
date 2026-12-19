package com.resb.agencyonline.ui.screens.purchase
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.components.BarcodeScannerButton
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseEditCartItem
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseEditViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.graphics.vector.ImageVector
import com.resb.agencyonline.util.CustomDialog
import com.resb.agencyonline.util.purchaseBatchId

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseEditScreen(
    purchaseMasterId: String,
    viewModel: PurchaseEditViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val transactionSettings by viewModel.transactionSettings.collectAsState()
    val transactionValues by viewModel.transactionValues.collectAsState()
    val extraCharges by viewModel.extraCharges.collectAsState()

    LaunchedEffect(purchaseMasterId) {
        viewModel.loadPurchase(purchaseMasterId)
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is PurchaseEditViewModel.SaveState.Success -> {
                Toast.makeText(context, "Purchase updated successfully!", Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
                onBack()
            }
            is PurchaseEditViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Purchase", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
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
        when (val state = uiState) {
            is PurchaseEditViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is PurchaseEditViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.loadPurchase(purchaseMasterId) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) { Text("Retry") }
                    }
                }
            }
            is PurchaseEditViewModel.UiState.Success -> {
                PurchaseEditContent(
                    purchaseMaster = state.purchaseMaster,
                    purchaseDetails = state.purchaseDetails,
                    existingProductDetails = state.existingProductDetails,
                    ledgers = state.ledgers,
                    transactionLedgers = state.transactionLedgers,
                    availableItems = state.availableItems,
                    batchNumbersByDetailId = state.batchNumbersByDetailId,
                    isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product == true,
                    isBatchEnabled = viewModel.sessionManager.getInventorySetting()?.batch == true,
                    counterId = viewModel.sessionManager.getUser()?.counter_id.orEmpty(),
                    saveState = saveState,
                    paddingValues = paddingValues,
                    transactionSettings = transactionSettings,
                    transactionValues = transactionValues,
                    extraCharges = extraCharges,
                    onTransactionValueChange = { id, value -> viewModel.onTransactionValueChange(id, value) },
                    onDeleteProductEntry = { detail ->
                        viewModel.deleteProductEntry(purchaseMasterId, detail)
                    },
                    onSave = { supplier, cartItems, invoiceNo, invoiceDate, discount, remarks ->
                        viewModel.updatePurchase(
                            purchaseMasterId = purchaseMasterId,
                            supplier = supplier,
                            cartItems = cartItems,
                            originalDetails = state.purchaseDetails,
                            invoiceNo = invoiceNo,
                            invoiceDate = invoiceDate,
                            overDiscount = discount,
                            remarks = remarks,
                            originalMaster = state.purchaseMaster
                        )
                    }
                )
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseEditContent(
    purchaseMaster: PurchaseMasterResponse,
    purchaseDetails: List<PurchaseDetailsResponse>,
    existingProductDetails: List<InvProductDetailsResponse>,
    ledgers: List<TblLedgerDetails>,
    transactionLedgers: List<TblLedgerDetails>,
    availableItems: List<TblMenuItemResponse>,
    batchNumbersByDetailId: Map<Long, String>,
    isProductEnabled: Boolean,
    isBatchEnabled: Boolean,
    counterId: String,
    saveState: PurchaseEditViewModel.SaveState,
    paddingValues: PaddingValues,
    transactionSettings: List<InvTransactionSettingsResponse>,
    transactionValues: Map<Long, String>,
    extraCharges: Double,
    onTransactionValueChange: (Long, String) -> Unit,
    onDeleteProductEntry: (InvProductDetailsResponse) -> Unit,
    onSave: (
        supplier: TblLedgerDetails,
        cartItems: List<PurchaseEditCartItem>,
        invoiceNo: String,
        invoiceDate: String,
        discount: Double,
        remarks: String
    ) -> Unit
) {
    val context = LocalContext.current

    // Initialise from existing master
    var selectedSupplier by remember {
        mutableStateOf<TblLedgerDetails?>(
            ledgers.find { it.ledger_id == purchaseMaster.ledger.ledger_id }
        )
    }
    var invoiceNo by remember { mutableStateOf(purchaseMaster.invoice_no) }
    var invoiceDate by remember { mutableStateOf(purchaseMaster.invoice_date) }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var overDiscount by remember { mutableStateOf(TextFieldValue(purchaseMaster.discount.toString())) }
    var remarks by remember { mutableStateOf(purchaseMaster.remarks) }
    var deletedProductMasterIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val existingEntriesByItemAndBatch = remember(existingProductDetails, deletedProductMasterIds) {
        existingProductDetails
            .filter { it.is_active && it.productMaster.product_master_id !in deletedProductMasterIds }
            .groupBy { it.row to it.batch.batch_id }
            .mapValues { (_, details) ->
                details.distinctBy { it.productMaster.product_master_id }.map {
                    ProductEntry(
                        imeiOrSerial = it.productMaster.product_no,
                        model = it.productMaster.model,
                        description = it.productMaster.description,
                        color = it.productMaster.color
                    )
                }
            }
    }

    // Build editable cart items from existing details
    var cartItems by remember(purchaseDetails) {
        mutableStateOf(
            purchaseDetails.map { d ->
                val batchNo = (batchNumbersByDetailId[d.purchase_details_id] ?: d.batch_id)
                    .ifBlank {
                        if (isBatchEnabled) {
                            "${purchaseMaster.purchase_master_id}-${d.menu_item.menu_item_code}-${d.purchase_details_id}"
                        } else ""
                    }
                PurchaseEditCartItem(
                    detailId = d.purchase_details_id,
                    menuItemResponse = d.menu_item,
                    batchNumber = batchNo,
                    batchId = d.batch_id.ifBlank {
                        if (isBatchEnabled) {
                            purchaseBatchId(
                                d.menu_item.menu_item_id,
                                purchaseMaster.purchase_master_id,
                                counterId,
                                batchNo
                            )
                        } else ""
                    },
                    expiryDate = "",
                    boxQty = d.box,
                    unitQty = d.qty,
                    rate = d.rate,
                    mrpRate = d.mrp_rate,
                    salesRate = d.sales_rate,
                    amount = d.amount,
                    discount = d.discount,
                    taxAmount = d.tax_amount,
                    total = d.total,
                    productEntries = existingEntriesByItemAndBatch[
                        d.menu_item.menu_item_id to d.batch_id
                    ].orEmpty()
                )
            }
        )
    }

    // Scroll state for horizontal scroll
    val tableScrollState = rememberScrollState()

    // Per-row editable TextFieldValue states keyed by detailId (or negative timestamp for new items)
    var editQtyMap by remember(purchaseDetails) { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.qty.toString()) }) }
    var editBoxMap by remember(purchaseDetails) { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.box.toString()) }) }
    var editRateMap by remember(purchaseDetails) { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.rate.toString()) }) }
    var editMrpMap by remember(purchaseDetails) { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.mrp_rate.toString()) }) }
    var editSaleRateMap by remember(purchaseDetails) { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.sales_rate.toString()) }) }
    var editDiscountMap by remember(purchaseDetails) { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.discount.toString()) }) }

    var showSupplierDialog by remember { mutableStateOf(false) }
    var showItemSelectionDialog by remember { mutableStateOf(false) }
    var supplierSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var activeProductDetailId by remember { mutableStateOf<Long?>(null) }
    var activeProductItemName by remember { mutableStateOf("") }
    var activeProductQuantity by remember { mutableIntStateOf(0) }

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    
    // Calculate Net Amount including extra charges from transaction settings
    val netAmount = totalAmount + totalTax + extraCharges - discountVal

    fun rebuildCartItem(id: Long, item: TblMenuItemResponse, existing: PurchaseEditCartItem?): PurchaseEditCartItem {
        val qty = editQtyMap[id]?.text?.toDoubleOrNull() ?: 1.0
        val box = if (isProductEnabled) 0.0 else editBoxMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val rate = editRateMap[id]?.text?.toDoubleOrNull() ?: item.rate
        val mrp = editMrpMap[id]?.text?.toDoubleOrNull() ?: item.rate
        val saleRate = editSaleRateMap[id]?.text?.toDoubleOrNull() ?: item.rate
        val disc = editDiscountMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val amount = (qty * rate) + (box * rate) - disc
        
        // Calculate tax for new item or use existing tax if possible
        val taxPer = item.tax_percentage.toDoubleOrNull() ?: 0.0
        val taxAmt = amount * taxPer / 100.0 // Simple calculation for UI, backend does splits
        
        return PurchaseEditCartItem(
            detailId = id,
            menuItemResponse = item,
            batchNumber = existing?.batchNumber ?: "",
                batchId = existing?.batchId.orEmpty(),
            expiryDate = "",
            boxQty = box,
            unitQty = qty,
            rate = rate,
            mrpRate = mrp,
            salesRate = saleRate,
            amount = amount,
            discount = disc,
            taxAmount = taxAmt,
            total = amount + taxAmt,
            productEntries = existing?.productEntries.orEmpty()
        )
    }

    fun openProductDialog(item: PurchaseEditCartItem, quantity: Int) {
        if (!isProductEnabled || !item.menuItemResponse.show_product || quantity <= 0) return
        if (item.unitQty != quantity.toDouble()) {
            Toast.makeText(
                context,
                "Product-tracked quantity must be a positive whole number",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        activeProductDetailId = item.detailId
        activeProductItemName = item.menuItemResponse.menu_item_name
        activeProductQuantity = quantity
        showProductEntryDialog = true
    }

    fun updateEditCell(index: Int, key: ItemTableColumnKey, rawValue: String) {
        val current = cartItems.getOrNull(index) ?: return
        val id = current.detailId
        if (
            key in setOf(ItemTableColumnKey.QUANTITY, ItemTableColumnKey.NOS, ItemTableColumnKey.PCS) &&
            isProductEnabled &&
            current.menuItemResponse.show_product &&
            rawValue.toDoubleOrNull()?.let { it <= 0 || it != it.toInt().toDouble() } == true
        ) {
            Toast.makeText(
                context,
                "Product-tracked quantity must be a positive whole number",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val newValue = TextFieldValue(rawValue)
        when (key) {
            ItemTableColumnKey.BOX -> editBoxMap = editBoxMap + (id to newValue)
            ItemTableColumnKey.QUANTITY,
            ItemTableColumnKey.NOS,
            ItemTableColumnKey.PCS -> editQtyMap = editQtyMap + (id to newValue)
            ItemTableColumnKey.RATE -> editRateMap = editRateMap + (id to newValue)
            ItemTableColumnKey.MRP -> editMrpMap = editMrpMap + (id to newValue)
            ItemTableColumnKey.SALES -> editSaleRateMap = editSaleRateMap + (id to newValue)
            ItemTableColumnKey.DISCOUNT -> editDiscountMap = editDiscountMap + (id to newValue)
            else -> return
        }
        cartItems = cartItems.map { item ->
            if (item.detailId == id) rebuildCartItem(id, item.menuItemResponse, item) else item
        }
        if (key in setOf(ItemTableColumnKey.QUANTITY, ItemTableColumnKey.NOS, ItemTableColumnKey.PCS)) {
            val newQty = rawValue.toDoubleOrNull()?.toInt() ?: 0
            val currentProductCount = cartItems.firstOrNull { it.detailId == id }?.productEntries?.size ?: 0
            if (
                isProductEnabled &&
                current.menuItemResponse.show_product &&
                newQty > 0 &&
                newQty != currentProductCount
            ) {
                cartItems.firstOrNull { it.detailId == id }?.let {
                    openProductDialog(it, newQty)
                }
            }
        }
    }

    if (showSupplierDialog) {
        PE_SelectionDialog(
            title = "Select Supplier",
            searchHint = "Search supplier...",
            searchValue = supplierSearch,
            onSearchChange = { s -> supplierSearch = s },
            onDismiss = { showSupplierDialog = false }
        ) {
            val filtered = ledgers.filter { l ->
                l.ledger_name.contains(supplierSearch, ignoreCase = true) ||
                l.place.contains(supplierSearch, ignoreCase = true)
            }
            for (ledger in filtered) {
                ListItem(
                    headlineContent = { Text(ledger.ledger_name) },
                    supportingContent = { Text(ledger.place, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        selectedSupplier = ledger
                        showSupplierDialog = false
                        supplierSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showItemSelectionDialog) {
        PE_SelectionDialog(
            title = "Add Item",
            searchHint = "Search item...",
            searchValue = itemSearch,
            onSearchChange = { s -> itemSearch = s },
            onDismiss = { showItemSelectionDialog = false }
        ) {
            val filtered = availableItems.filter { i ->
                i.menu_item_name.contains(itemSearch, ignoreCase = true) ||
                i.menu_item_code.contains(itemSearch, ignoreCase = true)
            }
            for (item in filtered) {
                ListItem(
                    headlineContent = { Text(item.menu_item_name) },
                    supportingContent = { Text("Code: ${item.menu_item_code} | Rate: ₹${item.rate}", style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        val newId = -(System.currentTimeMillis() % 1000000) // Unique negative ID for new items
                        val batchNo = if (isBatchEnabled) {
                            "${purchaseMaster.purchase_master_id}-${item.menu_item_code}-${System.currentTimeMillis()}"
                        } else ""
                        val newCartItem = PurchaseEditCartItem(
                            detailId = newId,
                            menuItemResponse = item,
                            batchNumber = batchNo,
                            batchId = if (isBatchEnabled) {
                                purchaseBatchId(
                                    item.menu_item_id,
                                    purchaseMaster.purchase_master_id,
                                    counterId,
                                    batchNo
                                )
                            } else "",
                            expiryDate = "",
                            boxQty = 0.0,
                            unitQty = 1.0,
                            rate = item.rate,
                            mrpRate = item.rate,
                            salesRate = item.rate,
                            amount = item.rate,
                            discount = 0.0,
                            taxAmount = 0.0,
                            total = item.rate,
                            productEntries = emptyList()
                        )
                        cartItems = cartItems + newCartItem
                        editQtyMap = editQtyMap + (newId to TextFieldValue("1.0"))
                        editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
                        editRateMap = editRateMap + (newId to TextFieldValue(item.rate.toString()))
                        editMrpMap = editMrpMap + (newId to TextFieldValue(item.rate.toString()))
                        editSaleRateMap = editSaleRateMap + (newId to TextFieldValue(item.rate.toString()))
                        editDiscountMap = editDiscountMap + (newId to TextFieldValue("0.0"))
                        
                        showItemSelectionDialog = false
                        itemSearch = ""
                        openProductDialog(newCartItem, 1)
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showProductEntryDialog) {
        val activeItem = cartItems.firstOrNull { it.detailId == activeProductDetailId }
        if (activeItem != null) {
            val existingDetailsForActiveItem = existingProductDetails.filter {
                it.is_active &&
                    it.row == activeItem.menuItemResponse.menu_item_id &&
                    (
                        !isBatchEnabled ||
                            activeItem.batchId.isBlank() ||
                            it.batch.batch_id == activeItem.batchId
                        ) &&
                    it.productMaster.product_master_id !in deletedProductMasterIds
            }
            ProductEntryDialogs(
                itemName = activeProductItemName,
                count = activeProductQuantity,
                initialEntries = activeItem.productEntries,
                existingProductDetails = existingDetailsForActiveItem,
                onDeleteExisting = { detail ->
                    deletedProductMasterIds = deletedProductMasterIds + detail.productMaster.product_master_id
                    onDeleteProductEntry(detail)
                    cartItems = cartItems.map { item ->
                        if (item.detailId == activeItem.detailId) {
                            item.copy(
                                productEntries = item.productEntries.filterNot {
                                    it.imeiOrSerial == detail.productMaster.product_no
                                }
                            )
                        } else {
                            item
                        }
                    }
                },
                onConfirm = { entries ->
                    val serialNumbers = entries.map { it.imeiOrSerial.trim().lowercase() }
                    if (serialNumbers.distinct().size != serialNumbers.size) {
                        Toast.makeText(
                            context,
                            "Each product must have a unique IMEI / serial number",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        cartItems = cartItems.map { item ->
                            if (item.detailId == activeItem.detailId) {
                                item.copy(productEntries = entries)
                            } else {
                                item
                            }
                        }
                        showProductEntryDialog = false
                        activeProductDetailId = null
                    }
                },
                onDismiss = {
                    showProductEntryDialog = false
                    activeProductDetailId = null
                }
            )
        }
    }

    if (showInvoiceDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showInvoiceDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                        invoiceDate = selected.toString()
                    }
                    showInvoiceDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showInvoiceDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header card
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Purchase Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Bill No: ${purchaseMaster.purchase_master_id}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    PE_DropdownField(
                        label = "Supplier *",
                        value = selectedSupplier?.ledger_name ?: purchaseMaster.ledger.ledger_name,
                        placeholder = "Select Supplier",
                        onClick = { showSupplierDialog = true },
                        icon = Icons.Default.Business
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = invoiceNo,
                            onValueChange = { s -> invoiceNo = s },
                            label = { Text("Invoice No", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp),
                            leadingIcon = { Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                        )
                        OutlinedTextField(
                            value = invoiceDate,
                            onValueChange = { s -> invoiceDate = s },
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
                        onValueChange = { s -> remarks = s },
                        label = { Text("Remarks", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                }
            }

            // Items card
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BarcodeScannerButton(
                                onBarcodeScanned = { code ->
                                    val item = availableItems.find { it.menu_item_code.equals(code, ignoreCase = true) }
                                    if (item != null) {
                                        val newId = -(System.currentTimeMillis() % 1000000)
                                        val batchNo = if (isBatchEnabled) {
                                            "${purchaseMaster.purchase_master_id}-${item.menu_item_code}-${System.currentTimeMillis()}"
                                        } else ""
                                        val newCartItem = PurchaseEditCartItem(
                                            detailId = newId,
                                            menuItemResponse = item,
                                            batchNumber = batchNo,
                                            batchId = if (isBatchEnabled) {
                                                purchaseBatchId(
                                                    item.menu_item_id,
                                                    purchaseMaster.purchase_master_id,
                                                    counterId,
                                                    batchNo
                                                )
                                            } else "",
                                            expiryDate = "",
                                            boxQty = 0.0,
                                            unitQty = 1.0,
                                            rate = item.rate,
                                            mrpRate = item.rate,
                                            salesRate = item.rate,
                                            amount = item.rate,
                                            discount = 0.0,
                                            taxAmount = 0.0,
                                            total = item.rate,
                                            productEntries = emptyList()
                                        )
                                        cartItems = cartItems + newCartItem
                                        editQtyMap = editQtyMap + (newId to TextFieldValue("1.0"))
                                        editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
                                        editRateMap = editRateMap + (newId to TextFieldValue(item.rate.toString()))
                                        editMrpMap = editMrpMap + (newId to TextFieldValue(item.rate.toString()))
                                        editSaleRateMap = editSaleRateMap + (newId to TextFieldValue(item.rate.toString()))
                                        editDiscountMap = editDiscountMap + (newId to TextFieldValue("0.0"))
                                        openProductDialog(newCartItem, 1)
                                        Toast.makeText(context, "Item added: ${item.menu_item_name}", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Item not found for barcode: $code", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
                                tint = PrimaryGreen
                            )
                            TextButton(onClick = { showItemSelectionDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Item")
                            }
                        }
                    }
                    if (cartItems.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No items. Tap 'Add Item' to start.", color = Color.Gray, fontSize = 13.sp)
                        }
                    } else {
                        EditableConfiguredItemTableForForm(
                            formName = "PURCHASE EDIT",
                            editableKeys = buildSet {
                                if (!isProductEnabled) add(ItemTableColumnKey.BOX)
                                addAll(
                                    setOf(
                                        ItemTableColumnKey.QUANTITY,
                                        ItemTableColumnKey.NOS,
                                        ItemTableColumnKey.PCS,
                                        ItemTableColumnKey.MRP,
                                        ItemTableColumnKey.RATE,
                                        ItemTableColumnKey.SALES,
                                        ItemTableColumnKey.DISCOUNT
                                    )
                                )
                            },
                            rows = cartItems.mapIndexed { index, item ->
                                val totalQty = item.boxQty + item.unitQty
                                val costRate = item.menuItemResponse.purchase_rate // Purchase rate is the cost rate
                                val productCost = costRate * totalQty
                                val profit = (item.salesRate - costRate) * totalQty
                                val total = item.amount + item.taxAmount
                                val taxPercent = item.menuItemResponse.tax_percentage.toDoubleOrNull() ?: 0.0
                                val cgstPercent = taxPercent / 2
                                val sgstPercent = taxPercent / 2
                                val igstPercent = 0.0
                                val cgstAmount = item.amount * cgstPercent / 100.0
                                val sgstAmount = item.amount * sgstPercent / 100.0
                                val igstAmount = item.amount * igstPercent / 100.0
                                val discAmount = item.discount
                                val gstAmount = item.taxAmount
                                val schemePercent = 0.0
                                val schemeAmount = 0.0
                                val complement = 0.0 // Not available in PurchaseEditCartItem

                                itemTableValues(
                                    ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                    ItemTableColumnKey.ITEM_CODE to item.menuItemResponse.menu_item_code,
                                    ItemTableColumnKey.ITEM_NAME to item.menuItemResponse.menu_item_name,
                                    ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                    ItemTableColumnKey.BATCH to item.batchNumber,
                                    ItemTableColumnKey.EXPIRY to item.expiryDate,
                                    ItemTableColumnKey.MRP to item.mrpRate.toString(),
                                    ItemTableColumnKey.RATE to item.rate.toString(),
                                    ItemTableColumnKey.COST_RATE to costRate.toString(),
                                    ItemTableColumnKey.BOX to item.boxQty.toString(),
                                    ItemTableColumnKey.CONVERSION to item.menuItemResponse.unit_name,
                                    ItemTableColumnKey.QUANTITY to item.unitQty.toString(),
                                    ItemTableColumnKey.TOTAL_QTY to totalQty.toString(),
                                    ItemTableColumnKey.WEIGHT to item.menuItemResponse.weight.toString(),
                                    ItemTableColumnKey.DISCOUNT to item.discount.toString(),
                                    ItemTableColumnKey.FREE to "0", // Not available in PurchaseEditCartItem
                                    ItemTableColumnKey.COMPLEMENT to complement.toString(),
                                    ItemTableColumnKey.TAX_RATE to item.menuItemResponse.tax_percentage,
                                    ItemTableColumnKey.AMOUNT to item.amount.toString(),
                                    ItemTableColumnKey.DISC_AMOUNT to discAmount.toString(),
                                    ItemTableColumnKey.GST_AMOUNT to gstAmount.toString(),
                                    ItemTableColumnKey.SCHEME_PERCENT to schemePercent.toString(),
                                    ItemTableColumnKey.SCHEME_AMOUNT to schemeAmount.toString(),
                                    ItemTableColumnKey.ITEM_ID to item.menuItemResponse.menu_item_id,
                                    ItemTableColumnKey.BATCH_ID to item.batchId,
                                    ItemTableColumnKey.PRODUCT_COST to productCost.toString(),
                                    ItemTableColumnKey.PROFIT to profit.toString(),
                                    ItemTableColumnKey.TOTAL to total.toString(),
                                    ItemTableColumnKey.CGST_PERCENT to cgstPercent.toString(),
                                    ItemTableColumnKey.CGST_AMOUNT to cgstAmount.toString(),
                                    ItemTableColumnKey.SGST_PERCENT to sgstPercent.toString(),
                                    ItemTableColumnKey.SGST_AMOUNT to sgstAmount.toString(),
                                    ItemTableColumnKey.IGST_PERCENT to igstPercent.toString(),
                                    ItemTableColumnKey.IGST_AMOUNT to igstAmount.toString(),
                                    ItemTableColumnKey.HSN_CODE to item.menuItemResponse.hsn_code,
                                    ItemTableColumnKey.SPARE_2 to ""
                                )
                            },
                            onValueChange = ::updateEditCell,
                            onEditProducts = if (
                                isProductEnabled &&
                                    cartItems.any { it.menuItemResponse.show_product }
                            ) {
                                { index ->
                                    cartItems.getOrNull(index)?.let { item ->
                                        openProductDialog(item, item.unitQty.toInt())
                                    }
                                }
                            } else null,
                            canEditProductsForRow = { index ->
                                isProductEnabled &&
                                    cartItems.getOrNull(index)?.menuItemResponse?.show_product == true
                            },
                            onRemoveRow = { index ->
                                val id = cartItems.getOrNull(index)?.detailId ?: return@EditableConfiguredItemTableForForm
                                cartItems = cartItems.filterNot { it.detailId == id }
                                editQtyMap = editQtyMap - id
                                editBoxMap = editBoxMap - id
                                editRateMap = editRateMap - id
                                editMrpMap = editMrpMap - id
                                editSaleRateMap = editSaleRateMap - id
                                editDiscountMap = editDiscountMap - id
                            }
                        )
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
                        onTransactionValueChange(it, value)
                    }
                },
                title = "Extra Charges / Adjustments",
                emptyValue = "0.0",
                tableItems = availableItems.map { it.menu_item_id to it.menu_item_name },
                storeSelectedIdsForLookupTables = true,
                ledgerOptions = transactionLedgers.mapNotNull { ledger ->
                    val id = ledger.ledger_id
                    val name = ledger.ledger_name
                    if (id.isNotBlank() && name.isNotBlank()) id to name else null
                }
            )

            // Totals card
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    HorizontalDivider()
                    PE_TotalRow("Taxable Amount", "₹${String.format("%.2f", totalAmount)}")
                    PE_TotalRow("Tax", "₹${String.format("%.2f", totalTax)}")
                    if (extraCharges != 0.0) {
                        PE_TotalRow("Extra Charges", "₹${String.format("%.2f", extraCharges)}")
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

        val isSaving = saveState is PurchaseEditViewModel.SaveState.Saving
        Button(
            onClick = {
                val supplier = selectedSupplier
                    ?: run {
                        Toast.makeText(context, "Please select a supplier", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                if (cartItems.isEmpty()) {
                    Toast.makeText(context, "No items in cart", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                onSave(supplier, cartItems, invoiceNo, invoiceDate, discountVal, remarks)
            },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth().padding(12.dp).height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(10.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Updating...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Update Purchase  ₹${String.format("%.2f", netAmount)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --------------- Shared helper composables (unique names for this screen) ---------------

@Composable
private fun PE_DropdownField(label: String, value: String, placeholder: String, onClick: () -> Unit, icon: ImageVector) {
    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.outline)) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, color = if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = value.ifEmpty { placeholder }, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
        }
    }
}

@Composable
private fun PE_NumField(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.text.isEmpty() || v.text.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(v) },
        modifier = modifier.height(48.dp),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = TextStyle(fontSize = 12.sp, textAlign = TextAlign.End),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen, unfocusedBorderColor = Color.Gray.copy(0.3f))
    )
}

@Composable
private fun PE_TotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PE_SelectionDialog(title: String, searchHint: String, searchValue: String, onSearchChange: (String) -> Unit, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    CustomDialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White) }
                }
                OutlinedTextField(value = searchValue, onValueChange = onSearchChange, placeholder = { Text(searchHint, fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) { item { content() } }
            }
        }
    }
}
