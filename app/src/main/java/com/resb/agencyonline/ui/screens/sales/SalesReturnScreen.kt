package com.resb.agencyonline.ui.screens.sales
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.components.PurchaseTotalRow
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.order.SalesReturnCartItem
import com.resb.agencyonline.ui.viewModel.order.SalesReturnViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesReturnScreen(
    viewModel: SalesReturnViewModel = hiltViewModel(),
    drawerState: DrawerState,
    navController: NavHostController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val salesMasters by viewModel.salesMasters.collectAsState()
    val salesDetails by viewModel.salesDetails.collectAsState()
    val existingProductDetails by viewModel.existingProductDetails.collectAsState()
    val ledgers by viewModel.ledgers.collectAsState()
    val transactionSettings by viewModel.transactionSettings.collectAsState()
    val transactionValues by viewModel.transactionValues.collectAsState()
    val extraCharges by viewModel.extraCharges.collectAsState()
    val tableItems by viewModel.tableItems.collectAsState()
    
    val availableTransactions by viewModel.availableTransactions.collectAsState()
    val selectedTransactionType by viewModel.selectedTransaction.collectAsState()

    var selectedCustomer by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var selectedMaster by remember { mutableStateOf<SalesMasterResponse?>(null) }
    var invoiceNo by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf("") }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var overDiscount by remember { mutableStateOf(TextFieldValue("0")) }
    var remarks by remember { mutableStateOf("") }
    var cartItems by remember { mutableStateOf<List<SalesReturnCartItem>>(emptyList()) }

    var returnQtyMap by remember { mutableStateOf<Map<Long, TextFieldValue>>(emptyMap()) }
    var returnBoxMap by remember { mutableStateOf<Map<Long, TextFieldValue>>(emptyMap()) }

    var showCustomerDialog by remember { mutableStateOf(false) }
    var showMasterDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showTransactionTypeDialog by remember { mutableStateOf(false) }
    var successBillNo by remember { mutableStateOf("") }

    var customerSearch by remember { mutableStateOf("") }
    var masterSearch by remember { mutableStateOf("") }
    var transactionTypeSearch by remember { mutableStateOf("") }

    val tableScrollState = rememberScrollState()
    val customers by viewModel.customersValue.collectAsState()
    val empid by viewModel.empValue.collectAsState()
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var activeProductEntryId by remember { mutableStateOf<Long?>(null) }
    var tempProductItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var tempProductQty by remember { mutableIntStateOf(0) }
    var pendingDetailToAdd by remember { mutableStateOf<SalesDetailsResponse?>(null) }
    var deletedProductDetailIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val totalReturnAmount = cartItems.sumOf { it.returnAmount }
    val totalReturnTax = cartItems.sumOf { it.returnTaxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netReturnAmount = totalReturnAmount + totalReturnTax + extraCharges - discountVal

    // Trigger dialog if multiple types exist and none is selected
    LaunchedEffect(availableTransactions, selectedTransactionType) {
        if (selectedTransactionType == null && availableTransactions.size > 1) {
            showTransactionTypeDialog = true
        }
    }

    LaunchedEffect(salesDetails) {
        val newQtyMap = mutableMapOf<Long, TextFieldValue>()
        val newBoxMap = mutableMapOf<Long, TextFieldValue>()
        salesDetails.forEach { d ->
            newQtyMap[d.sales_details_id] = TextFieldValue("0")
            newBoxMap[d.sales_details_id] = TextFieldValue("0")
        }
        returnQtyMap = newQtyMap
        returnBoxMap = newBoxMap
        cartItems = emptyList()
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is SalesReturnViewModel.SaveState.Success -> {
                successBillNo = s.returnMasterId
                showSuccessDialog = true
                viewModel.resetSaveState()
            }
            is SalesReturnViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    fun addToCart(detail: SalesDetailsResponse, productEntries: List<ProductEntry> = emptyList()) {
        val retQty = returnQtyMap[detail.sales_details_id]?.text?.toDoubleOrNull() ?: 0.0
        val retBox = returnBoxMap[detail.sales_details_id]?.text?.toDoubleOrNull() ?: 0.0
        if (retQty <= 0.0 && retBox <= 0.0) {
            Toast.makeText(context, "Enter return qty or box", Toast.LENGTH_SHORT).show()
            return
        }
        if (retQty > detail.qty) {
            Toast.makeText(context, "Return qty cannot exceed sold qty (${detail.qty})", Toast.LENGTH_SHORT).show()
            return
        }
        val retAmount = (retQty * detail.rate) + (retBox * detail.rate)
        val retTax = retAmount * (detail.tax_amount / detail.amount.coerceAtLeast(0.01))
        val retTotal = retAmount + retTax

        val existingIndex = cartItems.indexOfFirst { it.detail.sales_details_id == detail.sales_details_id }
        val newItem = SalesReturnCartItem(
            detail = detail,
            returnQty = retQty,
            returnBox = retBox,
            returnAmount = retAmount,
            returnTotal = retTotal,
            returnTaxAmount = retTax,
            productEntries = productEntries
        )
        cartItems = if (existingIndex >= 0) {
            cartItems.toMutableList().also { it[existingIndex] = newItem }
        } else {
            cartItems + newItem
        }
    }

    fun updateReturnTableCell(index: Int, key: ItemTableColumnKey, rawValue: String) {
        val current = cartItems.getOrNull(index) ?: return
        val value = rawValue.toDoubleOrNull() ?: return
        val isQuantity = key in setOf(
            ItemTableColumnKey.QUANTITY,
            ItemTableColumnKey.NOS,
            ItemTableColumnKey.PCS
        )
        val qty = if (isQuantity) value else current.returnQty
        val box = if (key == ItemTableColumnKey.BOX) value else current.returnBox
        if (qty > current.detail.qty) {
            Toast.makeText(context, "Return qty cannot exceed sold qty (${current.detail.qty})", Toast.LENGTH_SHORT).show()
            return
        }
        if (
            isQuantity &&
            isProductEnabled &&
            current.detail.menu_item.show_product &&
            (qty <= 0.0 || qty != qty.toInt().toDouble())
        ) {
            Toast.makeText(context, "Product-tracked return quantity must be a positive whole number", Toast.LENGTH_LONG).show()
            return
        }
        if (isQuantity) {
            returnQtyMap = returnQtyMap + (current.detail.sales_details_id to TextFieldValue(rawValue))
        }
        if (key == ItemTableColumnKey.BOX) {
            returnBoxMap = returnBoxMap + (current.detail.sales_details_id to TextFieldValue(rawValue))
        }
        val amount = (qty * current.detail.rate) + (box * current.detail.rate)
        val tax = amount * (
            current.detail.tax_amount / current.detail.amount.coerceAtLeast(0.01)
        )
        cartItems = cartItems.mapIndexed { row, item ->
            if (row == index) {
                item.copy(
                    returnQty = qty,
                    returnBox = box,
                    returnAmount = amount,
                    returnTaxAmount = tax,
                    returnTotal = amount + tax
                )
            } else item
        }
        if (
            isQuantity &&
            isProductEnabled &&
            current.detail.menu_item.show_product &&
            qty.toInt() != current.productEntries.size
        ) {
            activeProductEntryId = current.detail.sales_details_id
            tempProductItem = current.detail.menu_item
            tempProductQty = qty.toInt()
            showProductEntryDialog = true
        }
    }

    if (showTransactionTypeDialog) {
        SalesSelectionDialog(
            title = "Select Transaction Type",
            searchHint = "Search type...",
            searchValue = transactionTypeSearch,
            onSearchChange = { transactionTypeSearch = it },
            onDismiss = { if (selectedTransactionType != null) showTransactionTypeDialog = false }
        ) {
            availableTransactions.filter {
                it.transactionName?.contains(transactionTypeSearch, ignoreCase = true) == true
            }.forEach { transaction ->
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

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(48.dp)) },
            title = { Text("Return Saved!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
            text = { Text("Return No: $successBillNo", textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        cartItems = emptyList()
                        selectedCustomer = null
                        selectedMaster = null
                        invoiceNo = ""
                        invoiceDate = ""
                        overDiscount = TextFieldValue("0")
                        remarks = ""
                        viewModel.loadInitialData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("New Return") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSuccessDialog = false; onBack() }) { Text("Close") }
            }
        )
    }

    if (showCustomerDialog) {
        val filteredCustomers = remember(ledgers, customerSearch) {
            if (customerSearch.isBlank()) ledgers
            else ledgers.filter {
                it.ledger_name.contains(customerSearch, ignoreCase = true) ||
                it.place.contains(customerSearch, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showCustomerDialog = false; customerSearch = "" },
            title = { Text("Select Customer") },
            text = {
                Column {
                    OutlinedTextField(
                        value = customerSearch,
                        onValueChange = { customerSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Customer") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (customerSearch.isNotEmpty()) {
                                IconButton(onClick = { customerSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredCustomers, key = { it.ledger_id }) { ledger ->
                                val isSelected = selectedCustomer?.ledger_id == ledger.ledger_id
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            ledger.ledger_name,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            if (ledger.place.isNotBlank()) ledger.place
                                            else ledger.group.group_name.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (ledger.opening_balance.isNotBlank()) {
                                                Text(
                                                    "Balance: ${ledger.opening_balance}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            if (isSelected) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedCustomer = ledger
                                        selectedMaster = null
                                        cartItems = emptyList()
                                        viewModel.loadSalesByCustomer(ledger.ledger_id.toLong())
                                        showCustomerDialog = false
                                        customerSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerDialog = false; customerSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showMasterDialog) {
        val filteredMasters = remember(salesMasters, masterSearch) {
            if (masterSearch.isBlank()) salesMasters
            else salesMasters.filter {
                it.sales_master_id.contains(masterSearch, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showMasterDialog = false; masterSearch = "" },
            title = { Text("Select Sales Invoice") },
            text = {
                Column {
                    OutlinedTextField(
                        value = masterSearch,
                        onValueChange = { masterSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Sales Invoice") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (masterSearch.isNotEmpty()) {
                                IconButton(onClick = { masterSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredMasters, key = { it.sales_master_id }) { master ->
                                val isSelected = selectedMaster?.sales_master_id == master.sales_master_id
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            master.sales_master_id,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            "Date: ${master.sales_date}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "₹${master.net_amount}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (isSelected) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedMaster = master
                                        viewModel.loadSalesDetails(master.sales_master_id)
                                        showMasterDialog = false
                                        masterSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMasterDialog = false; masterSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showProductEntryDialog) {
        val itemName = tempProductItem?.menu_item_name ?: ""
        val matchingExistingDetails = existingProductDetails
            .filter {
                (it.row == tempProductItem?.menu_item_id ||
                    it.productMaster.item.menu_item_id == tempProductItem?.menu_item_id) &&
                    it.product_details_id !in deletedProductDetailIds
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
        val initialEntries = cartItems.find { it.detail.sales_details_id == activeProductEntryId }
            ?.productEntries
            ?.ifEmpty { existingEntries }
            ?: existingEntries
        ProductEntryDialogs(
            itemName = itemName,
            count = tempProductQty,
            initialEntries = initialEntries,
            existingProductDetails = matchingExistingDetails,
            onDeleteExisting = { detail ->
                deletedProductDetailIds = deletedProductDetailIds + detail.product_details_id
            },
            onConfirm = { entries ->
                if (pendingDetailToAdd != null) {
                    addToCart(pendingDetailToAdd!!, entries)
                    pendingDetailToAdd = null
                } else {
                    cartItems = cartItems.map { ci ->
                        if (ci.detail.sales_details_id == activeProductEntryId) {
                            ci.copy(productEntries = entries)
                        } else ci
                    }
                }
                showProductEntryDialog = false
                activeProductEntryId = null
                tempProductItem = null
            },
            onDismiss = {
                showProductEntryDialog = false
                activeProductEntryId = null
                tempProductItem = null
                pendingDetailToAdd = null
            }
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
                title = { 
                    Column {
                        Text("Sales Return", fontWeight = FontWeight.Bold)
                        selectedTransactionType?.let { Text(it.transactionName ?: "", fontSize = 11.sp, color = Color.White.copy(0.8f)) }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTransactionTypeDialog = true }) { Icon(Icons.Default.SettingsApplications, "Type") }
                    IconButton(onClick = { navController.navigate("sales_return_list") }) { Icon(Icons.Default.EditNote, contentDescription = "Edit") }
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
            is SalesReturnViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is SalesReturnViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.loadInitialData() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) { Text("Retry") }
                    }
                }
            }
            else -> {
                Column(Modifier.fillMaxSize().padding(paddingValues)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Return Details", fontWeight = FontWeight.Bold, color = PrimaryGreen)

                                SalesDropdownField(
                                    label = "Customer *",
                                    value = selectedCustomer?.ledger_name ?: "",
                                    placeholder = "Select Customer",
                                    onClick = { showCustomerDialog = true },
                                    icon = Icons.Default.Person
                                )

                                SalesDropdownField(
                                    label = "Sales Invoice *",
                                    value = selectedMaster?.sales_master_id ?: "",
                                    placeholder = if (selectedCustomer == null) "Select customer first" else "Select Sales Invoice",
                                    onClick = {
                                        if (selectedCustomer != null) showMasterDialog = true
                                        else Toast.makeText(context, "Select customer first", Toast.LENGTH_SHORT).show()
                                    },
                                    icon = Icons.Default.Receipt
                                )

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
                                        value = invoiceDate,
                                        onValueChange = { invoiceDate = it },
                                        label = { Text("Return Date", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("yyyy-MM-dd", fontSize = 11.sp) },
                                        singleLine = true,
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

                        if (salesDetails.isNotEmpty()) {
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Select Items to Return", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    salesDetails.forEach { detail ->
                                        val isAdded = cartItems.any { it.detail.sales_details_id == detail.sales_details_id }

                                        SalesReturnItemRow(
                                            detail = detail,
                                            isProductEnabled = isProductEnabled,
                                            returnQty = returnQtyMap[detail.sales_details_id] ?: TextFieldValue("0"),
                                            returnBox = returnBoxMap[detail.sales_details_id] ?: TextFieldValue("0"),
                                            isAdded = isAdded,
                                            onReturnQtyChange = { new ->
                                                returnQtyMap = returnQtyMap + (detail.sales_details_id to new)
                                                val newQtyVal = new.text.toDoubleOrNull() ?: 0.0
                                                if (isAdded && isProductEnabled && detail.menu_item.show_product && newQtyVal > 0) {
                                                    activeProductEntryId = detail.sales_details_id
                                                    tempProductItem = detail.menu_item
                                                    tempProductQty = newQtyVal.toInt()
                                                    showProductEntryDialog = true
                                                }
                                            },
                                            onReturnBoxChange = { new ->
                                                returnBoxMap = returnBoxMap + (detail.sales_details_id to new)
                                            },
                                            onAdd = {
                                                val retQtyVal = returnQtyMap[detail.sales_details_id]?.text?.toDoubleOrNull() ?: 0.0
                                                if (isProductEnabled && detail.menu_item.show_product && retQtyVal > 0) {
                                                    activeProductEntryId = detail.sales_details_id
                                                    tempProductItem = detail.menu_item
                                                    tempProductQty = retQtyVal.toInt()
                                                    pendingDetailToAdd = detail
                                                    showProductEntryDialog = true
                                                } else {
                                                    addToCart(detail)
                                                }
                                            },
                                            onRemove = {
                                                cartItems = cartItems.filter { it.detail.sales_details_id != detail.sales_details_id }
                                            },
                                            onShowProductEntries = {
                                                activeProductEntryId = detail.sales_details_id
                                                tempProductItem = detail.menu_item
                                                tempProductQty = (returnQtyMap[detail.sales_details_id]?.text?.toDoubleOrNull() ?: 0.0).toInt()
                                                showProductEntryDialog = true
                                            }
                                        )
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }

                        if (cartItems.isNotEmpty()) {
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Summary", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    EditableConfiguredItemTableForForm(
                                        formName = "Item Sales Return",
                                        rows = cartItems.mapIndexed { index, item ->
                                            itemTableValues(
                                                ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                                ItemTableColumnKey.ITEM_CODE to item.detail.menu_item.menu_item_code,
                                                ItemTableColumnKey.ITEM_NAME to item.detail.menu_item.menu_item_name,
                                                ItemTableColumnKey.UNIT to item.detail.unit.unit_name,
                                                ItemTableColumnKey.BATCH to item.detail.batch_id,
                                                ItemTableColumnKey.BOX to item.returnBox.toString(),
                                                ItemTableColumnKey.QUANTITY to item.returnQty.toString(),
                                                ItemTableColumnKey.TAX_RATE to item.detail.menu_item.tax_percentage,
                                                ItemTableColumnKey.RATE to item.detail.rate.toString(),
                                                ItemTableColumnKey.DISCOUNT to item.detail.discount.toString(),
                                                ItemTableColumnKey.FREE to item.detail.free_qty.toString(),
                                                ItemTableColumnKey.AMOUNT to item.returnAmount.toString()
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
                                    PurchaseTotalRow("Sub Total", "₹${String.format("%.2f", totalReturnAmount)}")
                                    PurchaseTotalRow("Tax", "₹${String.format("%.2f", totalReturnTax)}")
                                    TransactionSettingsPickerCard(
                                        settings = transactionSettings,
                                        values = transactionValues,
                                        onValueChange = viewModel::onTransactionValueChange,
                                        customers = customers,
                                        staff = empid,
                                        tableItems = tableItems.map {
                                            it.menu_item_id to it.menu_item_name
                                        }
                                    )
                                    if (extraCharges != 0.0) {
                                        PurchaseTotalRow("Charges", "₹${String.format("%.2f", extraCharges)}")
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Discount", fontSize = 13.sp)
                                        OutlinedTextField(
                                            value = overDiscount,
                                            onValueChange = { if (it.text.isEmpty() || it.text.matches(Regex("^\\d*\\.?\\d*$"))) overDiscount = it },
                                            modifier = Modifier.width(100.dp).height(50.dp),
                                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                        )
                                    }
                                    HorizontalDivider()
                                    Row(Modifier.fillMaxWidth().background(PrimaryGreen.copy(0.1f)).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Net Total", fontWeight = FontWeight.Bold)
                                        Text("₹${String.format("%.2f", netReturnAmount)}", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.saveSalesReturn(selectedCustomer!!, selectedMaster!!, cartItems, invoiceNo, invoiceDate, discountVal, remarks) },
                        enabled = selectedTransactionType != null && selectedCustomer != null && cartItems.isNotEmpty() && !(saveState is SalesReturnViewModel.SaveState.Saving),
                        modifier = Modifier.fillMaxWidth().padding(12.dp).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (saveState is SalesReturnViewModel.SaveState.Saving) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.AssignmentReturn, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Return  ₹${String.format("%.2f", netReturnAmount)}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun SalesReturnItemRow(detail: SalesDetailsResponse, isProductEnabled: Boolean, returnQty: TextFieldValue, returnBox: TextFieldValue, isAdded: Boolean, onReturnQtyChange: (TextFieldValue) -> Unit, onReturnBoxChange: (TextFieldValue) -> Unit, onAdd: () -> Unit, onRemove: () -> Unit, onShowProductEntries: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(detail.menu_item.menu_item_name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("Sold: ${detail.qty} | Rate: ₹${detail.rate}", fontSize = 10.sp, color = Color.Gray)
            }
            if (isAdded) {
                if (isProductEnabled && detail.menu_item.show_product) IconButton(onClick = onShowProductEntries) { Icon(Icons.Default.FormatListBulleted, null, tint = PrimaryGreen) }
                Icon(Icons.Default.CheckCircle, null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
            }
        }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = returnQty, onValueChange = { if (it.text.isEmpty() || it.text.matches(Regex("^\\d*\\.?\\d*$"))) onReturnQtyChange(it) }, label = { Text("Qty", fontSize = 9.sp) }, modifier = Modifier.weight(1f), textStyle = TextStyle(fontSize = 12.sp, textAlign = TextAlign.End), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(value = returnBox, onValueChange = { if (it.text.isEmpty() || it.text.matches(Regex("^\\d*\\.?\\d*$"))) onReturnBoxChange(it) }, label = { Text("Box", fontSize = 9.sp) }, modifier = Modifier.weight(1f), textStyle = TextStyle(fontSize = 12.sp, textAlign = TextAlign.End), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            if (isAdded) TextButton(onClick = onRemove) { Text("Remove", color = Color.Red, fontSize = 11.sp) }
            else TextButton(onClick = onAdd) { Text("Add", color = PrimaryGreen, fontSize = 11.sp) }
        }
    }
}

@Composable
private fun SalesDropdownField(label: String, value: String, placeholder: String, onClick: () -> Unit, icon: ImageVector) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = PrimaryGreen, modifier = Modifier.size(16.dp))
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
            Icon(Icons.Default.ArrowDropDown, null, tint = PrimaryGreen)
        }
    }
}

@Composable
private fun SalesSelectionDialog(title: String, searchHint: String, searchValue: String, onSearchChange: (String) -> Unit, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    CustomDialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().background(PrimaryGreen).padding(16.dp)) { Text(title, color = Color.White, fontWeight = FontWeight.Bold) }
                OutlinedTextField(value = searchValue, onValueChange = onSearchChange, placeholder = { Text(searchHint) }, modifier = Modifier.fillMaxWidth().padding(12.dp), leadingIcon = { Icon(Icons.Default.Search, null) })
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp)) { item { content() } }
                TextButton(onClick = onDismiss, Modifier.align(Alignment.End)) { Text("Close") }
            }
        }
    }
}
