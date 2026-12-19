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
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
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
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReturnEditCartItem
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReturnEditViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import androidx.compose.foundation.lazy.LazyColumn
import com.resb.agencyonline.util.CustomDialog
import com.resb.agencyonline.ui.components.ProductEntryDialogs

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseReturnEditScreen(
    returnMasterId: String,
    viewModel: PurchaseReturnEditViewModel = hiltViewModel(),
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

    LaunchedEffect(returnMasterId) {
        viewModel.loadPurchaseReturn(returnMasterId)
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is PurchaseReturnEditViewModel.SaveState.Success -> {
                Toast.makeText(context, "Purchase return updated successfully!", Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
                onBack()
            }
            is PurchaseReturnEditViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Purchase Return", fontWeight = FontWeight.Bold) },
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
            is PurchaseReturnEditViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is PurchaseReturnEditViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.loadPurchaseReturn(returnMasterId) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) { Text("Retry") }
                    }
                }
            }
            is PurchaseReturnEditViewModel.UiState.Success -> {
                PurchaseReturnEditContent(
                    returnMaster = state.returnMaster,
                    returnDetails = state.returnDetails,
                    purchaseDetails = state.purchaseDetails,
                    availableItems = state.availableItems,
                    existingProductDetails = state.existingProductDetails,
                    isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false,
                    saveState = saveState,
                    paddingValues = paddingValues,
                    transactionSettings = transactionSettings,
                    transactionValues = transactionValues,
                    extraCharges = extraCharges,
                    onTransactionValueChange = viewModel::onTransactionValueChange,
                    onDeleteProductEntry = { detail ->
                        viewModel.deleteProductEntry(returnMasterId, detail)
                    },
                    onSave = { cartItems, invoiceNo, invoiceDate, discount, remarks ->
                        viewModel.updatePurchaseReturn(
                            returnMasterId = returnMasterId,
                            originalMaster = state.returnMaster,
                            cartItems = cartItems,
                            invoiceNo = invoiceNo,
                            invoiceDate = invoiceDate,
                            overDiscount = discount,
                            remarks = remarks,
                            originalReturnDetails = state.returnDetails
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
private fun PurchaseReturnEditContent(
    returnMaster: TblPurchaseReturnMasterResponse,
    returnDetails: List<TblPurchaseReturnDetailsResponse>,
    purchaseDetails: List<PurchaseDetailsResponse>,
    availableItems: List<TblMenuItemResponse>,
    existingProductDetails: List<InvProductDetailsResponse>,
    isProductEnabled: Boolean,
    saveState: PurchaseReturnEditViewModel.SaveState,
    paddingValues: PaddingValues,
    transactionSettings: List<InvTransactionSettingsResponse>,
    transactionValues: Map<String, String>,
    extraCharges: Double,
    onTransactionValueChange: (String, String) -> Unit,
    onDeleteProductEntry: (InvProductDetailsResponse) -> Unit,
    onSave: (
        cartItems: List<PurchaseReturnEditCartItem>,
        invoiceNo: String,
        invoiceDate: String,
        discount: Double,
        remarks: String
    ) -> Unit
) {
    val context = LocalContext.current

    var invoiceNo by remember { mutableStateOf(returnMaster.invoice_no) }
    var returnDate by remember { mutableStateOf(returnMaster.invoice_date) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showItemSelectionDialog by remember { mutableStateOf(false) }
    var itemSearch by remember { mutableStateOf("") }
    var overDiscount by remember { mutableStateOf(TextFieldValue(returnMaster.discount.toString())) }
    var remarks by remember { mutableStateOf(returnMaster.remarks) }
    var deletedProductDetailIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Use purchase_details from the original purchase as the base rows
    val baseRows: List<PurchaseDetailsResponse> = remember(purchaseDetails, returnDetails) {
        purchaseDetails.ifEmpty {
            returnDetails.map { rd ->
                PurchaseDetailsResponse(
                    purchase_details_id = 0L,
                    purchase_master = returnMaster.purchase_master,
                    menu_item = rd.menu_item,
                    unit = rd.unit,
                    qty = rd.pur_qty,
                    box = rd.pur_box,
                    free_qty = 0.0,
                    mrp_rate = rd.mrp_rate,
                    rate = rd.rate,
                    cost = rd.cost,
                    sales_rate = rd.sales_rate,
                    amount = rd.amount,
                    discount = rd.discount,
                    batch_id = rd.batch_id,
                    tax = rd.tax,
                    tax_amount = rd.tax_amount,
                    cgst_per = rd.cgst_per,
                    cgst_amt = rd.cgst_amt,
                    sgst_per = rd.sgst_per,
                    sgst_amt = rd.sgst_amt,
                    igst_per = rd.igst_per,
                    igst_amt = rd.igst_amt,
                    profit_per = rd.profit_per,
                    profit_amt = rd.profit_amt,
                    total = rd.total,
                    is_active = rd.is_active
                )
            }
        }
    }

    val initDetailIdMap: Map<Long, Long> = remember(returnDetails, baseRows) {
        baseRows.associate { pd ->
            val matchedRd = returnDetails.find { it.menu_item.menu_item_id == pd.menu_item.menu_item_id }
            pd.purchase_details_id to (matchedRd?.purchase_return_details_id ?: 0L)
        }
    }

    val existingEntriesByItem = remember(existingProductDetails, deletedProductDetailIds) {
        existingProductDetails
            .filter {
                it.is_active &&
                    it.productMaster.product_master_id !in deletedProductDetailIds
            }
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

    var returnQtyMap by remember { 
        mutableStateOf(baseRows.associate { pd -> 
            val matchedRd = returnDetails.find { it.menu_item.menu_item_id == pd.menu_item.menu_item_id }
            pd.purchase_details_id to TextFieldValue(matchedRd?.qty?.toString() ?: "0")
        }) 
    }
    var returnBoxMap by remember { 
        mutableStateOf(baseRows.associate { pd -> 
            val matchedRd = returnDetails.find { it.menu_item.menu_item_id == pd.menu_item.menu_item_id }
            pd.purchase_details_id to TextFieldValue(matchedRd?.box?.toString() ?: "0")
        }) 
    }

    // Cart of items to save
    var cartItems by remember {
        mutableStateOf(
            returnDetails.map { rd ->
                val matchedPd = baseRows.find { it.menu_item.menu_item_id == rd.menu_item.menu_item_id }
                PurchaseReturnEditCartItem(
                    returnDetailId = rd.purchase_return_details_id,
                    menuItemResponse = rd.menu_item,
                    returnQty = rd.qty,
                    returnBox = rd.box,
                    returnAmount = rd.amount,
                    returnTotal = rd.total,
                    returnTaxAmount = rd.tax_amount,
                    batchId = rd.batch_id,
                    unitId = rd.unit.unit_id,
                    rate = rd.rate,
                    mrpRate = rd.mrp_rate,
                    salesRate = rd.sales_rate,
                    discount = rd.discount,
                    purQty = rd.pur_qty,
                    purBox = rd.pur_box,
                    productEntries = existingEntriesByItem[rd.menu_item.menu_item_id].orEmpty()
                )
            }
        )
    }

    // Product entry states
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var activeProductEntryId by remember { mutableStateOf<Long?>(null) }
    var tempProductItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var tempProductQty by remember { mutableIntStateOf(0) }
    var isAddingNewItem by remember { mutableStateOf(false) }

    fun rebuildCartFromRow(id: Long, item: TblMenuItemResponse, existing: PurchaseReturnEditCartItem?): PurchaseReturnEditCartItem? {
        val retQty = returnQtyMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val retBox = returnBoxMap[id]?.text?.toDoubleOrNull() ?: 0.0
        if (retQty <= 0.0 && retBox <= 0.0) return null
        
        val rate = existing?.rate ?: item.rate
        val retAmount = (retQty * rate) + (retBox * rate)
        
        // Calculate tax for UI
        val taxPer = item.tax_percentage.toDoubleOrNull() ?: 0.0
        val retTax = retAmount * taxPer / 100.0
        val retTotal = retAmount + retTax
        
        return PurchaseReturnEditCartItem(
            returnDetailId = existing?.returnDetailId ?: 0L,
            menuItemResponse = item,
            returnQty = retQty,
            returnBox = retBox,
            returnAmount = retAmount,
            returnTotal = retTotal,
            returnTaxAmount = retTax,
            batchId = existing?.batchId ?: "",
            unitId = existing?.unitId ?: item.unit_id,
            rate = rate,
            mrpRate = existing?.mrpRate ?: rate,
            salesRate = existing?.salesRate ?: rate,
            discount = existing?.discount ?: 0.0,
            purQty = existing?.purQty ?: 0.0,
            purBox = existing?.purBox ?: 0.0,
            productEntries = existing?.productEntries ?: emptyList()
        )
    }

    fun updateReturnTableCell(index: Int, key: ItemTableColumnKey, rawValue: String) {
        val current = cartItems.getOrNull(index) ?: return
        val value = rawValue.toDoubleOrNull() ?: return
        val isQuantity = key in setOf(
            ItemTableColumnKey.QUANTITY,
            ItemTableColumnKey.NOS,
            ItemTableColumnKey.PCS
        )
        if (!isQuantity && key != ItemTableColumnKey.BOX) return
        val qty = if (isQuantity) value else current.returnQty
        val box = if (key == ItemTableColumnKey.BOX) value else current.returnBox
        val totalQty = qty + box
        if (
            isProductEnabled &&
            current.menuItemResponse.show_product &&
            (totalQty <= 0.0 || totalQty != totalQty.toInt().toDouble())
        ) {
            Toast.makeText(context, "Product-tracked quantity must be a positive whole number", Toast.LENGTH_LONG).show()
            return
        }
        val matchingPurchaseDetail = baseRows.firstOrNull {
            it.menu_item.menu_item_id == current.menuItemResponse.menu_item_id
        }
        matchingPurchaseDetail?.let { detail ->
            if (isQuantity) {
                returnQtyMap = returnQtyMap + (detail.purchase_details_id to TextFieldValue(rawValue))
            } else {
                returnBoxMap = returnBoxMap + (detail.purchase_details_id to TextFieldValue(rawValue))
            }
        }
        val amount = (qty * current.rate) + (box * current.rate)
        val tax = amount * (current.menuItemResponse.tax_percentage.toDoubleOrNull() ?: 0.0) / 100.0
        val updated = current.copy(
            returnQty = qty,
            returnBox = box,
            returnAmount = amount,
            returnTaxAmount = tax,
            returnTotal = amount + tax
        )
        cartItems = cartItems.toMutableList().also { it[index] = updated }
        if (
            isProductEnabled &&
            current.menuItemResponse.show_product &&
            totalQty.toInt() != current.productEntries.size
        ) {
            activeProductEntryId = current.returnDetailId
            tempProductItem = current.menuItemResponse
            tempProductQty = totalQty.toInt()
            isAddingNewItem = false
            showProductEntryDialog = true
        }
    }

    val totalReturnAmount = cartItems.sumOf { it.returnAmount }
    val totalReturnTax = cartItems.sumOf { it.returnTaxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netReturnAmount = totalReturnAmount + totalReturnTax + extraCharges - discountVal

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                        returnDate = selected.toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = datePickerState) }
    }

    if (showItemSelectionDialog) {
        PurchaseReturnSelectionDialog(
            title = "Add Item to Return",
            searchHint = "Search item...",
            searchValue = itemSearch,
            onSearchChange = { itemSearch = it },
            onDismiss = { showItemSelectionDialog = false }
        ) {
            val filtered = availableItems.filter {
                it.menu_item_name.contains(itemSearch, ignoreCase = true) ||
                it.menu_item_code.contains(itemSearch, ignoreCase = true)
            }
            for (item in filtered) {
                ListItem(
                    headlineContent = { Text(item.menu_item_name) },
                    supportingContent = { Text("Code: ${item.menu_item_code} | Rate: ₹${item.rate}", style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        val newId = -(System.currentTimeMillis() % 1000000)
                        if (isProductEnabled && item.show_product) {
                            activeProductEntryId = newId
                            tempProductItem = item
                            tempProductQty = 1
                            isAddingNewItem = true
                            showProductEntryDialog = true
                        } else {
                            val newCartItem = PurchaseReturnEditCartItem(
                                returnDetailId = 0L,
                                menuItemResponse = item,
                                returnQty = 1.0,
                                returnBox = 0.0,
                                returnAmount = item.rate,
                                returnTotal = item.rate * 1.1, // Approximate with tax for UI
                                returnTaxAmount = item.rate * 0.1,
                                unitId = item.unit_id,
                                rate = item.rate,
                                mrpRate = item.rate,
                                salesRate = item.rate
                            )
                            cartItems = cartItems + newCartItem
                            returnQtyMap = returnQtyMap + (newId to TextFieldValue("1.0"))
                            returnBoxMap = returnBoxMap + (newId to TextFieldValue("0.0"))
                        }
                        showItemSelectionDialog = false
                        itemSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showProductEntryDialog) {
        val itemName = tempProductItem?.menu_item_name ?: ""
        val itemId = tempProductItem?.menu_item_id
        val matchingExistingDetails = existingProductDetails.filter {
            (it.row == itemId || it.productMaster.item.menu_item_id == itemId) &&
                it.is_active &&
                it.productMaster.product_master_id !in deletedProductDetailIds
        }
        val existingEntries = matchingExistingDetails
            .distinctBy { it.productMaster.product_master_id }
            .map {
                ProductEntry(
                    imeiOrSerial = it.productMaster.product_no,
                    model = it.productMaster.model,
                    description = it.productMaster.description,
                    color = it.productMaster.color
                )
            }
        val initialEntries = cartItems.find { it.menuItemResponse.menu_item_id == itemId }
            ?.productEntries
            ?.ifEmpty { existingEntries }
            ?: existingEntries
        ProductEntryDialogs(
            itemName = itemName,
            count = tempProductQty,
            initialEntries = initialEntries,
            existingProductDetails = matchingExistingDetails,
            onDeleteExisting = { detail ->
                deletedProductDetailIds = deletedProductDetailIds + detail.productMaster.product_master_id
                onDeleteProductEntry(detail)
            },
            onConfirm = { entries ->
                if (isAddingNewItem) {
                    val item = tempProductItem!!
                    val newId = activeProductEntryId!!
                    val newCartItem = PurchaseReturnEditCartItem(
                        returnDetailId = 0L,
                        menuItemResponse = item,
                        returnQty = tempProductQty.toDouble(),
                        returnBox = 0.0,
                        returnAmount = item.rate * tempProductQty,
                        returnTotal = item.rate * tempProductQty * 1.1,
                        returnTaxAmount = item.rate * tempProductQty * 0.1,
                        unitId = item.unit_id,
                        rate = item.rate,
                        mrpRate = item.rate,
                        salesRate = item.rate,
                        productEntries = entries
                    )
                    cartItems = cartItems + newCartItem
                    returnQtyMap = returnQtyMap + (newId to TextFieldValue(tempProductQty.toString()))
                    returnBoxMap = returnBoxMap + (newId to TextFieldValue("0.0"))
                } else {
                    cartItems = cartItems.map { ci ->
                        if (ci.menuItemResponse.menu_item_id == tempProductItem?.menu_item_id) {
                            ci.copy(productEntries = entries)
                        } else ci
                    }
                }
                showProductEntryDialog = false
                isAddingNewItem = false
                activeProductEntryId = null
                tempProductItem = null
            },
            onDismiss = {
                showProductEntryDialog = false
                isAddingNewItem = false
                activeProductEntryId = null
                tempProductItem = null
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Return Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Return No: ${returnMaster.purchase_return_master_id}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Supplier: ${returnMaster.ledger.ledger_name}", fontSize = 13.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Original Bill: ${returnMaster.purchase_master.purchase_master_id}", fontSize = 13.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = invoiceNo,
                            onValueChange = { invoiceNo = it },
                            label = { Text("Return Invoice No", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                        )
                        OutlinedTextField(
                            value = returnDate,
                            onValueChange = { returnDate = it },
                            label = { Text("Return Date", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text("yyyy-MM-dd", fontSize = 11.sp) },
                            textStyle = TextStyle(fontSize = 13.sp),
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker = true }) {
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

            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Return Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                        TextButton(onClick = { showItemSelectionDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }
                    Text("Update return qty/box for each item", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    EditableConfiguredItemTableForForm(
                        formName = "PURCHASE RTU EDIT",
                        rows = cartItems.mapIndexed { index, item ->
                            val totalQty = item.returnBox + item.returnQty
                            val costRate = item.rate
                            val productCost = costRate * totalQty
                            val profit = (item.salesRate - costRate) * totalQty
                            val total = item.returnTotal
                            val taxPercent = item.menuItemResponse.tax_percentage.toDoubleOrNull() ?: 0.0
                            val cgstPercent = taxPercent / 2
                            val sgstPercent = taxPercent / 2
                            val igstPercent = 0.0
                            val cgstAmount = item.returnAmount * cgstPercent / 100.0
                            val sgstAmount = item.returnAmount * sgstPercent / 100.0
                            val igstAmount = item.returnAmount * igstPercent / 100.0
                            val discAmount = item.discount
                            val gstAmount = item.returnTaxAmount
                            val schemePercent = 0.0
                            val schemeAmount = 0.0
                            val complement = 0.0

                            itemTableValues(
                                ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                ItemTableColumnKey.ITEM_CODE to item.menuItemResponse.menu_item_code,
                                ItemTableColumnKey.ITEM_NAME to item.menuItemResponse.menu_item_name,
                                ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                ItemTableColumnKey.BATCH to item.batchId,
                                ItemTableColumnKey.EXPIRY to "", // Not available
                                ItemTableColumnKey.MRP to item.mrpRate.toString(),
                                ItemTableColumnKey.RATE to item.rate.toString(),
                                ItemTableColumnKey.COST_RATE to costRate.toString(),
                                ItemTableColumnKey.BOX to item.returnBox.toString(),
                                ItemTableColumnKey.CONVERSION to item.menuItemResponse.unit_name,
                                ItemTableColumnKey.QUANTITY to item.returnQty.toString(),
                                ItemTableColumnKey.TOTAL_QTY to totalQty.toString(),
                                ItemTableColumnKey.WEIGHT to item.menuItemResponse.weight.toString(),
                                ItemTableColumnKey.DISCOUNT to item.discount.toString(),
                                ItemTableColumnKey.FREE to "0",
                                ItemTableColumnKey.COMPLEMENT to complement.toString(),
                                ItemTableColumnKey.TAX_RATE to item.menuItemResponse.tax_percentage,
                                ItemTableColumnKey.AMOUNT to item.returnAmount.toString(),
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
                        editableKeys = setOf(
                            ItemTableColumnKey.BOX,
                            ItemTableColumnKey.QUANTITY,
                            ItemTableColumnKey.NOS,
                            ItemTableColumnKey.PCS
                        ),
                        onValueChange = ::updateReturnTableCell
                    )

                    if (cartItems.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No items. Tap 'Add Item' to start.", color = Color.Gray, fontSize = 13.sp)
                        }
                    }

                    // Render both original baseRows (if in cart) and new items in cart
                    val cartItemsToShow = cartItems.toMutableList()

                    cartItemsToShow.forEach { ci ->
                        val matchedPd = baseRows.find { it.menu_item.menu_item_id == ci.menuItemResponse.menu_item_id }
                        val id = matchedPd?.purchase_details_id ?: (cartItems.indexOf(ci).toLong() * -1 - 1000)
                        
                        HorizontalDivider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ci.menuItemResponse.menu_item_name, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val info = if (matchedPd != null) "Batch: ${matchedPd.batch_id} | Purch Qty: ${matchedPd.qty} | Rate: ₹${matchedPd.rate}" 
                                               else "Rate: ₹${ci.rate}"
                                    Text(info, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isProductEnabled && ci.menuItemResponse.show_product) {
                                    IconButton(
                                        onClick = {
                                            activeProductEntryId = id
                                            tempProductItem = ci.menuItemResponse
                                            tempProductQty = ci.returnQty.toInt()
                                            isAddingNewItem = false
                                            showProductEntryDialog = true
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.FormatListBulleted, contentDescription = "Product Entries", tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        cartItems = cartItems.filter { it.menuItemResponse.menu_item_id != ci.menuItemResponse.menu_item_id }
                                        if (matchedPd != null) {
                                            returnQtyMap = returnQtyMap.toMutableMap().also { it[matchedPd.purchase_details_id] = TextFieldValue("0") }
                                            returnBoxMap = returnBoxMap.toMutableMap().also { it[matchedPd.purchase_details_id] = TextFieldValue("0") }
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val fieldId = matchedPd?.purchase_details_id ?: id
                                OutlinedTextField(
                                    value = returnQtyMap[fieldId] ?: TextFieldValue(ci.returnQty.toString()),
                                    onValueChange = { new ->
                                        if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) {
                                            returnQtyMap = returnQtyMap.toMutableMap().also { it[fieldId] = new }
                                            val newQtyVal = new.text.toDoubleOrNull() ?: 0.0
                                            if (isProductEnabled && ci.menuItemResponse.show_product && newQtyVal > 0 && newQtyVal.toInt() != ci.productEntries.size) {
                                                activeProductEntryId = fieldId
                                                tempProductItem = ci.menuItemResponse
                                                tempProductQty = newQtyVal.toInt()
                                                isAddingNewItem = false
                                                showProductEntryDialog = true
                                            }
                                            val rebuilt = rebuildCartFromRow(fieldId, ci.menuItemResponse, ci)
                                            cartItems = if (rebuilt != null) {
                                                val idx = cartItems.indexOfFirst { it.menuItemResponse.menu_item_id == ci.menuItemResponse.menu_item_id }
                                                if (idx >= 0) cartItems.toMutableList().also { it[idx] = rebuilt } else cartItems + rebuilt
                                            } else cartItems.filter { it.menuItemResponse.menu_item_id != ci.menuItemResponse.menu_item_id }
                                        }
                                    },
                                    label = { Text("Ret. Qty", fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                )
                                OutlinedTextField(
                                    value = returnBoxMap[fieldId] ?: TextFieldValue(ci.returnBox.toString()),
                                    onValueChange = { new ->
                                        if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) {
                                            returnBoxMap = returnBoxMap.toMutableMap().also { it[fieldId] = new }
                                            val rebuilt = rebuildCartFromRow(fieldId, ci.menuItemResponse, ci)
                                            cartItems = if (rebuilt != null) {
                                                val idx = cartItems.indexOfFirst { it.menuItemResponse.menu_item_id == ci.menuItemResponse.menu_item_id }
                                                if (idx >= 0) cartItems.toMutableList().also { it[idx] = rebuilt } else cartItems + rebuilt
                                            } else cartItems.filter { it.menuItemResponse.menu_item_id != ci.menuItemResponse.menu_item_id }
                                        }
                                    },
                                    label = { Text("Ret. Box", fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                )
                                Text("₹${String.format("%.2f", ci.returnAmount)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PrimaryGreen, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                            }
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Return Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    HorizontalDivider()
                    PurchaseReturnTotalRow("Taxable Amount", "₹${String.format("%.2f", totalReturnAmount)}")
                    PurchaseReturnTotalRow("Tax", "₹${String.format("%.2f", totalReturnTax)}")
                    TransactionSettingsPickerCard(
                        settings = transactionSettings,
                        values = transactionValues,
                        onValueChange = onTransactionValueChange,
                        tableItems = availableItems.map {
                            it.menu_item_id to it.menu_item_name
                        }
                    )
                    if (extraCharges != 0.0) {
                        PurchaseReturnTotalRow("Extra Charges", "₹${String.format("%.2f", extraCharges)}")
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
                        Text("Net Return Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("₹${String.format("%.2f", netReturnAmount)}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryGreen)
                    }
                }
            }
        }

        val isSaving = saveState is PurchaseReturnEditViewModel.SaveState.Saving
        Button(
            onClick = {
                if (cartItems.isEmpty()) {
                    Toast.makeText(context, "No return items to update", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                onSave(cartItems, invoiceNo, returnDate, discountVal, remarks)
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
                Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Update Return  ₹${String.format("%.2f", netReturnAmount)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PurchaseReturnTotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PurchaseReturnSelectionDialog(title: String, searchHint: String, searchValue: String, onSearchChange: (String) -> Unit, onDismiss: () -> Unit, content: @Composable () -> Unit) {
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
