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
import com.resb.agencyonline.ui.components.BarcodeScannerButton
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.order.SalesEditCartItem
import com.resb.agencyonline.ui.viewModel.order.SalesEditViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesEditScreen(
    salesMasterId: String,
    viewModel: SalesEditViewModel = hiltViewModel(),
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

    LaunchedEffect(salesMasterId) {
        viewModel.loadSales(salesMasterId)
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is SalesEditViewModel.SaveState.Success -> {
                Toast.makeText(context, "Action completed successfully!", Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
                onBack()
            }
            is SalesEditViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Sale", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (uiState is SalesEditViewModel.UiState.Success) {
                        IconButton(onClick = { showCancelConfirmDialog = true }) {
                            Icon(Icons.Default.Cancel, contentDescription = "Cancel Sale", tint = Color.White)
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
            is SalesEditViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is SalesEditViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.loadSales(salesMasterId) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) { Text("Retry") }
                    }
                }
            }
            is SalesEditViewModel.UiState.Success -> {
                SalesEditContent(
                    salesMaster = state.salesMaster,
                    salesDetails = state.salesDetails,
                    ledgers = state.ledgers,
                    availableItems = state.availableItems,
                    isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false,
                    saveState = saveState,
                    paddingValues = paddingValues,
                    transactionSettings = transactionSettings,
                    transactionValues = transactionValues,
                    extraCharges = extraCharges,
                    onTransactionValueChange = viewModel::onTransactionValueChange,
                    onSave = { customer, cartItems, discount, remarks ->
                        viewModel.updateSales(
                            salesMasterId = salesMasterId,
                            customer = customer,
                            cartItems = cartItems,
                            originalMaster = state.salesMaster,
                            overDiscount = discount,
                            remarks = remarks,
                            originalDetails = state.salesDetails
                        )
                    }
                )

                if (showCancelConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showCancelConfirmDialog = false },
                        title = { Text("Cancel Sale") },
                        text = { Text("Are you sure you want to cancel this entire sale? This will revert stock and ledger balances.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showCancelConfirmDialog = false
                                    viewModel.cancelSales(salesMasterId, state.salesMaster, state.salesDetails)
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
private fun SalesEditContent(
    salesMaster: SalesMasterResponse,
    salesDetails: List<SalesDetailsResponse>,
    ledgers: List<TblLedgerDetails>,
    availableItems: List<TblMenuItemResponse>,
    isProductEnabled: Boolean,
    saveState: SalesEditViewModel.SaveState,
    paddingValues: PaddingValues,
    transactionSettings: List<InvTransactionSettingsResponse>,
    transactionValues: Map<String, String>,
    extraCharges: Double,
    onTransactionValueChange: (String, String) -> Unit,
    onSave: (
        customer: TblLedgerDetails,
        cartItems: List<SalesEditCartItem>,
        discount: Double,
        remarks: String
    ) -> Unit
) {
    val context = LocalContext.current

    // Pre-fill from existing master
    var selectedCustomer by remember {
        mutableStateOf<TblLedgerDetails?>(
            ledgers.find { it.ledger_id == salesMaster.ledger.ledger_id }
        )
    }
    var overDiscount by remember { mutableStateOf(TextFieldValue(salesMaster.discount.toString())) }
    var remarks by remember { mutableStateOf(salesMaster.remarks) }

    // Build editable cart items from existing details
    var cartItems by remember {
        mutableStateOf(
            salesDetails.map { d ->
                SalesEditCartItem(
                    detailId = d.sales_details_id,
                    menuItemResponse = d.menu_item,
                    unitId = d.unit.unit_id,
                    batchId = d.batch_id,
                    boxQty = d.box,
                    unitQty = d.qty,
                    rate = d.rate,
                    amount = d.amount,
                    discount = d.discount,
                    taxAmount = d.tax_amount,
                    total = d.total,
                    freeQty = d.free_qty
                )
            }
        )
    }

    // Per-row editable TextFieldValue states keyed by detailId (or negative timestamp for new items)
    var editQtyMap by remember {
        mutableStateOf(salesDetails.associate { it.sales_details_id to TextFieldValue(it.qty.toString()) })
    }
    var editBoxMap by remember {
        mutableStateOf(salesDetails.associate { it.sales_details_id to TextFieldValue(it.box.toString()) })
    }
    var editRateMap by remember {
        mutableStateOf(salesDetails.associate { it.sales_details_id to TextFieldValue(it.rate.toString()) })
    }
    var editDiscountMap by remember {
        mutableStateOf(salesDetails.associate { it.sales_details_id to TextFieldValue(it.discount.toString()) })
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

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netAmount = totalAmount + totalTax  - discountVal

    fun rebuildCartItem(id: Long, item: TblMenuItemResponse, existing: SalesEditCartItem?): SalesEditCartItem {
        val qty = editQtyMap[id]?.text?.toDoubleOrNull() ?: 1.0
        val box = editBoxMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val rate = editRateMap[id]?.text?.toDoubleOrNull() ?: item.rate
        val disc = editDiscountMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val amount = (qty * rate) + (box * rate) - disc
        
        val taxPer = item.tax_percentage.toDoubleOrNull() ?: 0.0
        val taxAmt = amount * taxPer / 100.0
        
        return SalesEditCartItem(
            detailId = id,
            menuItemResponse = item,
            unitId = existing?.unitId ?: item.unit_id,
            batchId = existing?.batchId ?: "",
            boxQty = box,
            unitQty = qty,
            rate = rate,
            amount = amount,
            discount = disc,
            taxAmount = taxAmt,
            total = amount + taxAmt,
            freeQty = existing?.freeQty ?: 0.0,
            productEntries = existing?.productEntries ?: emptyList()
        )
    }

    fun updateSalesTableCell(index: Int, key: ItemTableColumnKey, rawValue: String) {
        val current = cartItems.getOrNull(index) ?: return
        if (rawValue.toDoubleOrNull() == null) return
        val fieldValue = TextFieldValue(rawValue)
        val isQuantity = key in setOf(
            ItemTableColumnKey.QUANTITY,
            ItemTableColumnKey.NOS,
            ItemTableColumnKey.PCS
        )
        when {
            key == ItemTableColumnKey.BOX ->
                editBoxMap = editBoxMap + (current.detailId to fieldValue)
            isQuantity ->
                editQtyMap = editQtyMap + (current.detailId to fieldValue)
            key == ItemTableColumnKey.RATE ->
                editRateMap = editRateMap + (current.detailId to fieldValue)
            key == ItemTableColumnKey.DISCOUNT ->
                editDiscountMap = editDiscountMap + (current.detailId to fieldValue)
            else -> return
        }
        val updated = rebuildCartItem(
            current.detailId,
            current.menuItemResponse,
            current
        )
        cartItems = cartItems.toMutableList().also { it[index] = updated }
        val newQty = updated.unitQty + updated.boxQty
        if (
            isQuantity &&
            isProductEnabled &&
            current.menuItemResponse.show_product &&
            newQty > 0.0 &&
            newQty == newQty.toInt().toDouble() &&
            updated.productEntries.size != newQty.toInt()
        ) {
            activeProductEntryId = current.detailId
            tempProductItem = current.menuItemResponse
            tempProductQty = newQty.toInt()
            isAddingNewItem = false
            showProductEntryDialog = true
        }
    }

    if (showCustomerDialog) {
        LocalSalesEditSelectionDialog(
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
        LocalSalesEditSelectionDialog(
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
                            val newCartItem = SalesEditCartItem(
                                detailId = newId, menuItemResponse = item, unitId = item.unit_id,
                                batchId = "", boxQty = 0.0, unitQty = 1.0, rate = item.rate,
                                amount = item.rate, discount = 0.0, taxAmount = 0.0, total = item.rate, freeQty = 0.0
                            )
                            cartItems = cartItems + newCartItem
                            editQtyMap = editQtyMap + (newId to TextFieldValue("1.0"))
                            editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
                            editRateMap = editRateMap + (newId to TextFieldValue(item.rate.toString()))
                            editDiscountMap = editDiscountMap + (newId to TextFieldValue("0.0"))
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
        val initialEntries = cartItems.find { it.detailId == activeProductEntryId }?.productEntries ?: emptyList()
        ProductEntryDialogs(
            itemName = itemName,
            count = tempProductQty,
            initialEntries = initialEntries,
            onConfirm = { entries ->
                if (isAddingNewItem) {
                    val item = tempProductItem!!
                    val newId = activeProductEntryId!!
                    val newCartItem = SalesEditCartItem(
                        detailId = newId, menuItemResponse = item, unitId = item.unit_id,
                        batchId = "", boxQty = 0.0, unitQty = tempProductQty.toDouble(), rate = item.rate,
                        amount = item.rate * tempProductQty, discount = 0.0, taxAmount = 0.0, 
                        total = item.rate * tempProductQty, freeQty = 0.0, productEntries = entries
                    )
                    cartItems = cartItems + newCartItem
                    editQtyMap = editQtyMap + (newId to TextFieldValue(tempProductQty.toString()))
                    editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
                    editRateMap = editRateMap + (newId to TextFieldValue(item.rate.toString()))
                    editDiscountMap = editDiscountMap + (newId to TextFieldValue("0.0"))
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
                    Text("Sale Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Bill No: ${salesMaster.sales_master_id}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Date: ${salesMaster.sales_date}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LocalSalesEditDropdownField(
                        label = "Customer *",
                        value = selectedCustomer?.ledger_name ?: salesMaster.ledger.ledger_name,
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

            // Items card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BarcodeScannerButton(
                                onBarcodeScanned = { code ->
                                    val item = availableItems.find { it.menu_item_code.equals(code, ignoreCase = true) }
                                    if (item != null) {
                                        val newId = -(System.currentTimeMillis() % 1000000)
                                        if (isProductEnabled && item.show_product) {
                                            activeProductEntryId = newId
                                            tempProductItem = item
                                            tempProductQty = 1
                                            isAddingNewItem = true
                                            showProductEntryDialog = true
                                        } else {
                                            val newCartItem = SalesEditCartItem(
                                                detailId = newId, menuItemResponse = item, unitId = item.unit_id,
                                                batchId = "", boxQty = 0.0, unitQty = 1.0, rate = item.rate,
                                                amount = item.rate, discount = 0.0, taxAmount = 0.0, total = item.rate, freeQty = 0.0
                                            )
                                            cartItems = cartItems + newCartItem
                                            editQtyMap = editQtyMap + (newId to TextFieldValue("1.0"))
                                            editBoxMap = editBoxMap + (newId to TextFieldValue("0.0"))
                                            editRateMap = editRateMap + (newId to TextFieldValue(item.rate.toString()))
                                            editDiscountMap = editDiscountMap + (newId to TextFieldValue("0.0"))
                                        }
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
                    
                    EditableConfiguredItemTableForForm(
                        formName = "SALES EDIT",
                        rows = cartItems.mapIndexed { index, item ->
                            val totalQty = item.boxQty + item.unitQty
                            val costRate = item.menuItemResponse.purchase_rate
                            val productCost = costRate * totalQty
                            val profit = item.amount - productCost
                            val total = item.amount + item.taxAmount
                            val taxPercent = item.menuItemResponse.tax_percentage.toDoubleOrNull() ?: 0.0
                            // Calculate CGST/SGST/IGST based on tax type (assuming intra-state for now)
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
                                ItemTableColumnKey.EXPIRY to "", // Not available in SalesEditCartItem
                                ItemTableColumnKey.MRP to item.menuItemResponse.mrp_rate.toString(),
                                ItemTableColumnKey.RATE to item.rate.toString(),
                                ItemTableColumnKey.COST_RATE to costRate.toString(),
                                ItemTableColumnKey.BOX to item.boxQty.toString(),
                                ItemTableColumnKey.CONVERSION to item.menuItemResponse.unit_name, // Unit conversion not directly available
                                ItemTableColumnKey.QUANTITY to item.unitQty.toString(),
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
                            ItemTableColumnKey.PCS,
                            ItemTableColumnKey.RATE,
                            ItemTableColumnKey.DISCOUNT
                        ),
                        onValueChange = ::updateSalesTableCell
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
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        ci.menuItemResponse.menu_item_name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ci.batchId.isNotBlank()) {
                                        Text(
                                            "Batch: ${ci.batchId}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isProductEnabled && ci.menuItemResponse.show_product) {
                                    IconButton(
                                        onClick = {
                                            activeProductEntryId = id
                                            tempProductItem = ci.menuItemResponse
                                            tempProductQty = ci.unitQty.toInt()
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
                                        editRateMap = editRateMap.toMutableMap().also { it.remove(id) }
                                        editDiscountMap = editDiscountMap.toMutableMap().also { it.remove(id) }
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LocalSalesEditInternalNumField(
                                    label = "Box",
                                    value = editBoxMap[id] ?: TextFieldValue(ci.boxQty.toString()),
                                    onValueChange = { new: TextFieldValue ->
                                        editBoxMap = editBoxMap.toMutableMap().also { it[id] = new }
                                        cartItems = cartItems.map { item ->
                                            if (item.detailId == id) rebuildCartItem(id, item.menuItemResponse, item) else item
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                LocalSalesEditInternalNumField(
                                    label = "Qty",
                                    value = editQtyMap[id] ?: TextFieldValue(ci.unitQty.toString()),
                                    onValueChange = { new: TextFieldValue ->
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
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                LocalSalesEditInternalNumField(
                                    label = "Rate",
                                    value = editRateMap[id] ?: TextFieldValue(ci.rate.toString()),
                                    onValueChange = { new: TextFieldValue ->
                                        editRateMap = editRateMap.toMutableMap().also { it[id] = new }
                                        cartItems = cartItems.map { item ->
                                            if (item.detailId == id) rebuildCartItem(id, item.menuItemResponse, item) else item
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                LocalSalesEditInternalNumField(
                                    label = "Discount",
                                    value = editDiscountMap[id] ?: TextFieldValue(ci.discount.toString()),
                                    onValueChange = { new: TextFieldValue ->
                                        editDiscountMap = editDiscountMap.toMutableMap().also { it[id] = new }
                                        cartItems = cartItems.map { item ->
                                            if (item.detailId == id) rebuildCartItem(id, item.menuItemResponse, item) else item
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "Amount: ₹${String.format("%.2f", ci.amount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryGreen
                            )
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
                    Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    HorizontalDivider()
                    LocalSalesEditInternalTotalRow("Taxable Amount", "₹${String.format("%.2f", totalAmount)}")
                    LocalSalesEditInternalTotalRow("Tax", "₹${String.format("%.2f", totalTax)}")
                    TransactionSettingsPickerCard(
                        settings = transactionSettings,
                        values = transactionValues,
                        onValueChange = onTransactionValueChange,
                        title = "Extra Charges / Adjustments",
                        emptyValue = "0.0",
                        tableItems = availableItems.map {
                            it.menu_item_id to it.menu_item_name
                        }
                    )
//                        if (extraCharges != 0.0) {
//                            LocalSalesEditInternalTotalRow("Extra Charges", "₹${String.format("%.2f", extraCharges)}")
//                        }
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
                        Text("Net Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "₹${String.format("%.2f", netAmount)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = PrimaryGreen
                        )
                    }
                }
            }
        }

        val isSaving = saveState is SalesEditViewModel.SaveState.Saving
        Button(
            onClick = {
                val customer = selectedCustomer ?: run { Toast.makeText(context, "Please select a customer", Toast.LENGTH_SHORT).show(); return@Button }
                if (cartItems.isEmpty()) { Toast.makeText(context, "No items in cart", Toast.LENGTH_SHORT).show(); return@Button }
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
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Update Sale  ₹${String.format("%.2f", netAmount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// --------------- Private shared composables ---------------

@Composable
private fun LocalSalesEditDropdownField(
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
private fun LocalSalesEditInternalNumField(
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
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryGreen,
            focusedLabelColor = PrimaryGreen
        )
    )
}

@Composable
private fun LocalSalesEditInternalTotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LocalSalesEditSelectionDialog(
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
