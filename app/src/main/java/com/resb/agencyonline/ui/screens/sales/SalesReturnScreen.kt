package com.resb.agencyonline.ui.screens.sales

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
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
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
    var successBillNo by remember { mutableStateOf("") }

    var customerSearch by remember { mutableStateOf("") }
    var masterSearch by remember { mutableStateOf("") }

    // Scroll state for the items table
    val tableScrollState = rememberScrollState()

    // Product entry states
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
        SalesSelectionDialog(
            title = "Select Customer",
            searchHint = "Search customer...",
            searchValue = customerSearch,
            onSearchChange = { customerSearch = it },
            onDismiss = { showCustomerDialog = false }
        ) {
            ledgers.filter {
                it.ledger_name.contains(customerSearch, ignoreCase = true) ||
                it.place.contains(customerSearch, ignoreCase = true)
            }.forEach { ledger ->
                ListItem(
                    headlineContent = { Text(ledger.ledger_name) },
                    supportingContent = { Text(ledger.place, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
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

    if (showMasterDialog) {
        SalesSelectionDialog(
            title = "Select Sales Invoice",
            searchHint = "Search invoice...",
            searchValue = masterSearch,
            onSearchChange = { masterSearch = it },
            onDismiss = { showMasterDialog = false }
        ) {
            salesMasters.filter {
                it.sales_master_id.contains(masterSearch, ignoreCase = true)
            }.forEach { master ->
                ListItem(
                    headlineContent = { Text(master.sales_master_id) },
                    supportingContent = {
                        Text(
                            "Date: ${master.sales_date} | ₹${master.net_amount}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    modifier = Modifier.clickable {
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
                title = { Text("Sales Return", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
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
                            onClick = { viewModel.loadLedgers() },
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
                                Text("Return Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)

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
                                    Text("Select Items to Return", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    Text("Enter return qty for each item", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(8.dp))

                                    salesDetails.forEach { detail ->
                                        val isAdded = cartItems.any { it.detail.sales_details_id == detail.sales_details_id }
                                        val currentCartItem = cartItems.find { it.detail.sales_details_id == detail.sales_details_id }

                                        SalesReturnItemRow(
                                            detail = detail,
                                            isProductEnabled = isProductEnabled,
                                            returnQty = returnQtyMap[detail.sales_details_id] ?: TextFieldValue("0"),
                                            returnBox = returnBoxMap[detail.sales_details_id] ?: TextFieldValue("0"),
                                            isAdded = isAdded,
                                            onReturnQtyChange = { new ->
                                                returnQtyMap = returnQtyMap.toMutableMap().also { it[detail.sales_details_id] = new }
                                                val newQtyVal = new.text.toDoubleOrNull() ?: 0.0
                                                if (isAdded && isProductEnabled && detail.menu_item.show_product && newQtyVal > 0 && newQtyVal.toInt() != currentCartItem?.productEntries?.size) {
                                                    activeProductEntryId = detail.sales_details_id
                                                    tempProductItem = detail.menu_item
                                                    tempProductQty = newQtyVal.toInt()
                                                    showProductEntryDialog = true
                                                }
                                            },
                                            onReturnBoxChange = { new ->
                                                returnBoxMap = returnBoxMap.toMutableMap().also { it[detail.sales_details_id] = new }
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
                                        HorizontalDivider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                                    }
                                }
                            }
                        }

                        if (cartItems.isNotEmpty()) {
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Return Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    Spacer(Modifier.height(8.dp))
                                    
                                    // Scrollable table section
                                    Column(modifier = Modifier.fillMaxWidth().horizontalScroll(tableScrollState)) {
                                        Row(
                                            modifier = Modifier
                                                .width(500.dp)
                                                .background(PrimaryGreen.copy(alpha = 0.1f))
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text("#", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(30.dp))
                                            Text("Item", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(180.dp))
                                            Text("Ret.Qty", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                            Text("Amount", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
                                            Spacer(Modifier.width(40.dp))
                                        }
                                        cartItems.forEachIndexed { index, ci ->
                                            Row(
                                                modifier = Modifier
                                                    .width(500.dp)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${index + 1}", fontSize = 11.sp, modifier = Modifier.width(30.dp))
                                                Text(
                                                    ci.detail.menu_item.menu_item_name,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.width(180.dp),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    String.format("%.1f", ci.returnQty),
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.width(70.dp),
                                                    textAlign = TextAlign.End
                                                )
                                                Text(
                                                    "₹${String.format("%.2f", ci.returnAmount)}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.width(90.dp),
                                                    textAlign = TextAlign.End
                                                )
                                                IconButton(
                                                    onClick = { cartItems = cartItems.toMutableList().also { it.removeAt(index) } },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "Remove",
                                                        modifier = Modifier.size(18.dp),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                            if (index < cartItems.size - 1) HorizontalDivider(thickness = 0.5.dp)
                                        }
                                    }
                                }
                            }
                        }

                        if (cartItems.isNotEmpty()) {
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Return Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    HorizontalDivider()
                                    SalesTotalRow("Taxable Amount", "₹${String.format("%.2f", totalReturnAmount)}")
                                    SalesTotalRow("Tax", "₹${String.format("%.2f", totalReturnTax)}")
                                    TransactionSettingsCard(
                                        settings = transactionSettings,
                                        values = transactionValues,
                                        onValueChange = viewModel::onTransactionValueChange
                                    )
                                    if (extraCharges != 0.0) {
                                        SalesTotalRow("Extra Charges", "₹${String.format("%.2f", extraCharges)}")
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
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                        )
                                    }
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(PrimaryGreen.copy(alpha = 0.08f)).padding(vertical = 8.dp, horizontal = 4.dp),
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
                    }

                    val isSaving = saveState is SalesReturnViewModel.SaveState.Saving
                    Button(
                        onClick = {
                            when {
                                selectedCustomer == null -> Toast.makeText(context, "Please select a customer", Toast.LENGTH_SHORT).show()
                                selectedMaster == null -> Toast.makeText(context, "Please select a sales invoice", Toast.LENGTH_SHORT).show()
                                cartItems.isEmpty() -> Toast.makeText(context, "Please add at least one item to return", Toast.LENGTH_SHORT).show()
                                else -> viewModel.saveSalesReturn(
                                    customer = selectedCustomer!!,
                                    selectedMaster = selectedMaster!!,
                                    cartItems = cartItems,
                                    invoiceNo = invoiceNo,
                                    invoiceDate = invoiceDate,
                                    overDiscount = discountVal,
                                    remarks = remarks
                                )
                            }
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
                            Text("Saving...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AssignmentReturn, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Return  ₹${String.format("%.2f", netReturnAmount)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun SalesReturnItemRow(
    detail: SalesDetailsResponse,
    isProductEnabled: Boolean,
    returnQty: TextFieldValue,
    returnBox: TextFieldValue,
    isAdded: Boolean,
    onReturnQtyChange: (TextFieldValue) -> Unit,
    onReturnBoxChange: (TextFieldValue) -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onShowProductEntries: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    detail.menu_item.menu_item_name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Batch: ${detail.batch_id} | Sold Qty: ${detail.qty} | Rate: ₹${detail.rate}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isAdded) {
                if (isProductEnabled && detail.menu_item.show_product) {
                    IconButton(onClick = onShowProductEntries, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.FormatListBulleted, contentDescription = "Product Entries", tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                    }
                }
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = returnQty,
                onValueChange = { new ->
                    if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) onReturnQtyChange(new)
                },
                label = { Text("Ret. Qty", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
            )
            OutlinedTextField(
                value = returnBox,
                onValueChange = { new ->
                    if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) onReturnBoxChange(new)
                },
                label = { Text("Ret. Box", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
            )
            val qty = returnQty.text.toDoubleOrNull() ?: 0.0
            val box = returnBox.text.toDoubleOrNull() ?: 0.0
            val lineAmt = (qty + box) * detail.rate
            Text(
                "₹${String.format("%.2f", lineAmt)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = PrimaryGreen,
                modifier = Modifier.width(60.dp),
                textAlign = TextAlign.End
            )
            if (isAdded) {
                TextButton(onClick = onRemove, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("Remove", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onAdd, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("Add", fontSize = 11.sp, color = PrimaryGreen)
                }
            }
        }
    }
}

@Composable
private fun SalesDropdownField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    icon: ImageVector
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.outline)
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, color = if (value.isNotEmpty()) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun SalesTotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SalesSelectionDialog(
    title: String,
    searchHint: String,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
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
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    item { content() }
                }
            }
        }
    }
}
