package com.resb.agencyonline.ui.screens.sales
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.order.SalesReturnEditCartItem
import com.resb.agencyonline.ui.viewModel.order.SalesReturnEditViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesReturnEditScreen(
    returnMasterId: String,
    viewModel: SalesReturnEditViewModel = hiltViewModel(),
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

    var showCancelConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(returnMasterId) {
        viewModel.loadSalesReturn(returnMasterId)
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is SalesReturnEditViewModel.SaveState.Success -> {
                Toast.makeText(context, "Action completed successfully!", Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
                onBack()
            }
            is SalesReturnEditViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Sales Return", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (uiState is SalesReturnEditViewModel.UiState.Success) {
                        IconButton(onClick = { showCancelConfirmDialog = true }) {
                            Icon(Icons.Default.Cancel, contentDescription = "Cancel Return", tint = Color.White)
                        }
                    }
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
            is SalesReturnEditViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is SalesReturnEditViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.loadSalesReturn(returnMasterId) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) { Text("Retry") }
                    }
                }
            }
            is SalesReturnEditViewModel.UiState.Success -> {
                SalesReturnEditContent(
                    returnMaster = state.returnMaster,
                    returnDetails = state.returnDetails,
                    ledgers = state.ledgers,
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
                    onSave = { customer, cartItems, discount, remarks ->
                        viewModel.updateSalesReturn(
                            returnMasterId = returnMasterId,
                            customer = customer,
                            cartItems = cartItems,
                            originalMaster = state.returnMaster,
                            overDiscount = discount,
                            remarks = remarks,
                            originalReturnDetails = state.returnDetails
                        )
                    }
                )

                if (showCancelConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showCancelConfirmDialog = false },
                        title = { Text("Cancel Sales Return") },
                        text = { Text("Are you sure you want to cancel this entire sales return? This will revert stock and ledger balances.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showCancelConfirmDialog = false
                                    viewModel.cancelSalesReturn(returnMasterId, state.returnMaster, state.returnDetails)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("Yes, Cancel") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCancelConfirmDialog = false }) { Text("No") }
                        }
                    )
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SalesReturnEditContent(
    returnMaster: SalesReturnMasterResponse,
    returnDetails: List<SalesReturnDetailsResponse>,
    ledgers: List<TblLedgerDetails>,
    availableItems: List<TblMenuItemResponse>,
    existingProductDetails: List<InvProductDetailsResponse>,
    isProductEnabled: Boolean,
    saveState: SalesReturnEditViewModel.SaveState,
    paddingValues: PaddingValues,
    transactionSettings: List<InvTransactionSettingsResponse>,
    transactionValues: Map<String, String>,
    extraCharges: Double,
    onTransactionValueChange: (String, String) -> Unit,
    onDeleteProductEntry: (InvProductDetailsResponse) -> Unit,
    onSave: (
        customer: TblLedgerDetails,
        cartItems: List<SalesReturnEditCartItem>,
        discount: Double,
        remarks: String
    ) -> Unit
) {
    val context = LocalContext.current

    var selectedCustomer by remember {
        mutableStateOf<TblLedgerDetails?>(
            ledgers.find { it.ledger_id == returnMaster.ledger.ledger_id }
        )
    }
    var overDiscount by remember { mutableStateOf(TextFieldValue(returnMaster.discount.toString())) }
    var remarks by remember { mutableStateOf(returnMaster.remarks) }
    var deletedProductDetailIds by remember { mutableStateOf<Set<String>>(emptySet()) }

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

    // Build editable cart items from existing return details
    var cartItems by remember {
        mutableStateOf(
            returnDetails.map { d ->
                SalesReturnEditCartItem(
                    detailId = d.sales_return_details_id,
                    menuItemResponse = d.menu_item,
                    unitId = d.unit.unit_id,
                    batchId = d.batch_id,
                    returnQty = d.qty,
                    returnBox = d.box,
                    rate = d.rate,
                    amount = d.amount,
                    discount = d.discount,
                    taxAmount = d.tax_amount,
                    total = d.total,
                    salQty = d.sal_qty,
                    salBox = d.sal_box,
                    freeQty = d.free_qty,
                    productEntries = existingEntriesByItem[d.menu_item.menu_item_id].orEmpty()
                )
            }
        )
    }

    // Per-row editable states keyed by detailId (existing) or negative timestamp (new)
    var editQtyMap by remember {
        mutableStateOf(returnDetails.associate { it.sales_return_details_id to TextFieldValue(it.qty.toString()) })
    }
    var editBoxMap by remember {
        mutableStateOf(returnDetails.associate { it.sales_return_details_id to TextFieldValue(it.box.toString()) })
    }

    var showCustomerDialog by remember { mutableStateOf(false) }
    var showItemSelectionDialog by remember { mutableStateOf(false) }
    var customerSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }

    // Product entry states
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var activeProductEntryId by remember { mutableStateOf<Long?>(null) }
    var tempProductItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var tempProductQty by remember { mutableIntStateOf(0) }
    var isAddingNewItem by remember { mutableStateOf(false) }

    val totalReturnAmount = cartItems.sumOf { it.amount }
    val totalReturnTax = cartItems.sumOf { it.taxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netReturnAmount = totalReturnAmount + totalReturnTax + extraCharges - discountVal

    fun rebuildCartItem(id: Long, item: TblMenuItemResponse, existing: SalesReturnEditCartItem?): SalesReturnEditCartItem {
        val qty = editQtyMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val box = editBoxMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val rate = existing?.rate ?: item.rate
        val amount = (qty + box) * rate
        
        val taxPer = item.tax_percentage.toDoubleOrNull() ?: 0.0
        val taxAmt = amount * taxPer / 100.0
        
        return SalesReturnEditCartItem(
            detailId = id,
            menuItemResponse = item,
            unitId = existing?.unitId ?: item.unit_id,
            batchId = existing?.batchId ?: "",
            returnQty = qty,
            returnBox = box,
            rate = rate,
            amount = amount,
            discount = existing?.discount ?: 0.0,
            taxAmount = taxAmt,
            total = amount + taxAmt,
            salQty = existing?.salQty ?: 0.0,
            salBox = existing?.salBox ?: 0.0,
            freeQty = existing?.freeQty ?: 0.0,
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
        if (isQuantity) {
            val totalQty = value + current.returnBox
            if (
                isProductEnabled &&
                current.menuItemResponse.show_product &&
                (totalQty <= 0.0 || totalQty != totalQty.toInt().toDouble())
            ) {
                Toast.makeText(context, "Product-tracked quantity must be a positive whole number", Toast.LENGTH_LONG).show()
                return
            }
            editQtyMap = editQtyMap + (current.detailId to TextFieldValue(rawValue))
        } else if (key == ItemTableColumnKey.BOX) {
            editBoxMap = editBoxMap + (current.detailId to TextFieldValue(rawValue))
        } else {
            return
        }
        val updated = rebuildCartItem(
            current.detailId,
            current.menuItemResponse,
            current
        )
        cartItems = cartItems.toMutableList().also { it[index] = updated }
        val totalQty = updated.returnQty + updated.returnBox
        if (
            isQuantity &&
            isProductEnabled &&
            current.menuItemResponse.show_product &&
            current.productEntries.size != totalQty.toInt()
        ) {
            activeProductEntryId = current.detailId
            tempProductItem = current.menuItemResponse
            tempProductQty = totalQty.toInt()
            isAddingNewItem = false
            showProductEntryDialog = true
        }
    }

    if (showCustomerDialog) {
        SalesReturnEditSelectionDialog(
            title = "Select Customer",
            searchHint = "Search customer...",
            searchValue = customerSearch,
            onSearchChange = { customerSearch = it },
            onDismiss = { showCustomerDialog = false }
        ) {
            val filteredLedgers = ledgers.filter {
                it.ledger_name.contains(customerSearch, ignoreCase = true) ||
                it.place.contains(customerSearch, ignoreCase = true)
            }
            for (ledger in filteredLedgers) {
                ListItem(
                    headlineContent = { Text(ledger.ledger_name) },
                    supportingContent = { Text(ledger.place, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        selectedCustomer = ledger
                        showCustomerDialog = false
                        customerSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showItemSelectionDialog) {
        SalesReturnEditSelectionDialog(
            title = "Add Item",
            searchHint = "Search item...",
            searchValue = itemSearch,
            onSearchChange = { itemSearch = it },
            onDismiss = { showItemSelectionDialog = false }
        ) {
            val filteredItems = availableItems.filter {
                it.menu_item_name.contains(itemSearch, ignoreCase = true) ||
                it.menu_item_code.contains(itemSearch, ignoreCase = true)
            }
            for (item in filteredItems) {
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
                            val newCartItem = SalesReturnEditCartItem(
                                detailId = newId,
                                menuItemResponse = item,
                                unitId = item.unit_id,
                                batchId = "",
                                returnQty = 1.0,
                                returnBox = 0.0,
                                rate = item.rate,
                                amount = item.rate,
                                discount = 0.0,
                                taxAmount = 0.0,
                                total = item.rate,
                                salQty = 0.0,
                                salBox = 0.0,
                                freeQty = 0.0
                            )
                            cartItems = cartItems + newCartItem
                            editQtyMap = editQtyMap + (newId to TextFieldValue("1.0"))
                            editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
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
        val initialEntries = cartItems.find { it.detailId == activeProductEntryId }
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
                    val newCartItem = SalesReturnEditCartItem(
                        detailId = newId, menuItemResponse = item, unitId = item.unit_id,
                        batchId = "", returnQty = tempProductQty.toDouble(), returnBox = 0.0,
                        rate = item.rate, amount = item.rate * tempProductQty, discount = 0.0,
                        taxAmount = 0.0, total = item.rate * tempProductQty, productEntries = entries
                    )
                    cartItems = cartItems + newCartItem
                    editQtyMap = editQtyMap + (newId to TextFieldValue(tempProductQty.toString()))
                    editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
                } else {
                    cartItems = cartItems.map { ci ->
                        if (ci.detailId == activeProductEntryId) {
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
            // Header card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Return Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Return No: ${returnMaster.sales_return_master_id}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Original Bill: ${returnMaster.sales_master.sales_master_id}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Date: ${returnMaster.sales_return_date}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SalesReturnEditDropdownField(
                        label = "Customer *",
                        value = selectedCustomer?.ledger_name ?: returnMaster.ledger.ledger_name,
                        placeholder = "Select Customer",
                        onClick = { showCustomerDialog = true },
                        icon = Icons.Default.Person
                    )
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Remarks", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            focusedLabelColor = PrimaryGreen
                        )
                    )
                }
            }

            // Return items card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Return Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                        TextButton(onClick = { showItemSelectionDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }
                    
                    EditableConfiguredItemTableForForm(
                        formName = "SALES RETURN EDIT",
                        rows = cartItems.mapIndexed { index, item ->
                            val totalQty = item.returnBox + item.returnQty
                            val costRate = item.menuItemResponse.purchase_rate
                            val productCost = costRate * totalQty
                            val profit = item.amount - productCost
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
                            val complement = item.freeQty

                            itemTableValues(
                                ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                ItemTableColumnKey.ITEM_CODE to item.menuItemResponse.menu_item_code,
                                ItemTableColumnKey.ITEM_NAME to item.menuItemResponse.menu_item_name,
                                ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                ItemTableColumnKey.BATCH to item.batchId,
                                ItemTableColumnKey.EXPIRY to "", // Not available
                                ItemTableColumnKey.MRP to item.menuItemResponse.mrp_rate.toString(),
                                ItemTableColumnKey.RATE to item.rate.toString(),
                                ItemTableColumnKey.COST_RATE to costRate.toString(),
                                ItemTableColumnKey.BOX to item.returnBox.toString(),
                                ItemTableColumnKey.CONVERSION to item.menuItemResponse.unit_name,
                                ItemTableColumnKey.QUANTITY to item.returnQty.toString(),
                                ItemTableColumnKey.TOTAL_QTY to totalQty.toString(),
                                ItemTableColumnKey.WEIGHT to item.menuItemResponse.weight.toString(),
                                ItemTableColumnKey.DISCOUNT to item.discount.toString(),
                                ItemTableColumnKey.FREE to item.freeQty.toString(),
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

                    for (ci in cartItems) {
                        val id = ci.detailId
                        HorizontalDivider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ci.menuItemResponse.menu_item_name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Batch: ${ci.batchId} | Rate: ₹${ci.rate}${if(ci.salQty > 0) " | Original Qty: ${ci.salQty}" else ""}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                        cartItems = cartItems.filter { it.detailId != id }
                                        editQtyMap = editQtyMap.toMutableMap().also { it.remove(id) }
                                        editBoxMap = editBoxMap.toMutableMap().also { it.remove(id) }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Remove Item",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = editQtyMap[id] ?: TextFieldValue(ci.returnQty.toString()),
                                    onValueChange = { new ->
                                        if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) {
                                            editQtyMap = editQtyMap.toMutableMap().also { it[id] = new }
                                            val newQtyVal = new.text.toDoubleOrNull() ?: 0.0
                                            if (isProductEnabled && ci.menuItemResponse.show_product && newQtyVal > 0 && newQtyVal.toInt() != ci.productEntries.size) {
                                                activeProductEntryId = id
                                                tempProductItem = ci.menuItemResponse
                                                tempProductQty = newQtyVal.toInt()
                                                isAddingNewItem = false
                                                showProductEntryDialog = true
                                            }
                                            cartItems = cartItems.map { item ->
                                                if (item.detailId == id) rebuildCartItem(id, item.menuItemResponse, item) else item
                                            }
                                        }
                                    },
                                    label = { Text("Ret. Qty", fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryGreen,
                                        focusedLabelColor = PrimaryGreen
                                    )
                                )
                                OutlinedTextField(
                                    value = editBoxMap[id] ?: TextFieldValue(ci.returnBox.toString()),
                                    onValueChange = { new ->
                                        if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) {
                                            editBoxMap = editBoxMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item ->
                                                if (item.detailId == id) rebuildCartItem(id, item.menuItemResponse, item) else item
                                            }
                                        }
                                    },
                                    label = { Text("Ret. Box", fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryGreen,
                                        focusedLabelColor = PrimaryGreen
                                    )
                                )
                                Text(
                                    "₹${String.format("%.2f", ci.amount)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryGreen,
                                    modifier = Modifier.width(68.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }
            }

            // Summary card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Return Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    HorizontalDivider()
                    SalesReturnEditTotalRow("Taxable Amount", "₹${String.format("%.2f", totalReturnAmount)}")
                    SalesReturnEditTotalRow("Tax", "₹${String.format("%.2f", totalReturnTax)}")
                    TransactionSettingsPickerCard(
                        settings = transactionSettings,
                        values = transactionValues,
                        onValueChange = onTransactionValueChange,
                        tableItems = availableItems.map {
                            it.menu_item_id to it.menu_item_name
                        }
                    )
                    if (extraCharges != 0.0) {
                        SalesReturnEditTotalRow("Extra Charges", "₹${String.format("%.2f", extraCharges)}")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Discount", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = overDiscount,
                            onValueChange = { new ->
                                if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$")))
                                    overDiscount = new
                            },
                            modifier = Modifier.width(120.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                            prefix = { Text("₹", fontSize = 13.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                focusedLabelColor = PrimaryGreen
                            )
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PrimaryGreen.copy(alpha = 0.08f))
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Net Return Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "₹${String.format("%.2f", netReturnAmount)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = PrimaryGreen
                        )
                    }
                }
            }
        }

        val isSaving = saveState is SalesReturnEditViewModel.SaveState.Saving
        Button(
            onClick = {
                val customer = selectedCustomer ?: run {
                    Toast.makeText(context, "Please select a customer", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (cartItems.isEmpty()) {
                    Toast.makeText(context, "No items in return", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                onSave(customer, cartItems, discountVal, remarks)
            },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(10.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Updating...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Default.AssignmentReturn, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Update Return  ₹${String.format("%.2f", netReturnAmount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// --------------- Private shared composables ---------------

@Composable
private fun SalesReturnEditDropdownField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    icon: ImageVector
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    fontSize = 10.sp,
                    color = if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value.ifEmpty { placeholder },
                    fontSize = 13.sp,
                    color = if (value.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
        }
    }
}

@Composable
private fun SalesReturnEditTotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SalesReturnEditSelectionDialog(
    title: String,
    searchHint: String,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    CustomDialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryGreen)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                OutlinedTextField(
                    value = searchValue,
                    onValueChange = onSearchChange,
                    placeholder = { Text(searchHint, fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    item { content() }
                }
            }
        }
    }
}
