package com.resb.agencyonline.ui.screens.purchase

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
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseEditCartItem
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseEditViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.graphics.vector.ImageVector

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
                    ledgers = state.ledgers,
                    saveState = saveState,
                    paddingValues = paddingValues,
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
    ledgers: List<TblLedgerDetails>,
    saveState: PurchaseEditViewModel.SaveState,
    paddingValues: PaddingValues,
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
            ledgers.find { it.ledger_id.toLong() == purchaseMaster.ledger.ledger_id.toLong() }
        )
    }
    var invoiceNo by remember { mutableStateOf(purchaseMaster.invoice_no) }
    var invoiceDate by remember { mutableStateOf(purchaseMaster.invoice_date) }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var overDiscount by remember { mutableStateOf(TextFieldValue(purchaseMaster.discount.toString())) }
    var remarks by remember { mutableStateOf(purchaseMaster.remarks) }

    // Build editable cart items from existing details
    var cartItems by remember {
        mutableStateOf(
            purchaseDetails.map { d ->
                PurchaseEditCartItem(
                    detailId = d.purchase_details_id,
                    menuItemResponse = d.menu_item,
                    batchNumber = d.batch_id,
                    expiryDate = "",
                    boxQty = d.box,
                    unitQty = d.qty,
                    rate = d.rate,
                    mrpRate = d.mrp_rate,
                    salesRate = d.sales_rate,
                    amount = d.amount,
                    discount = d.discount,
                    taxAmount = d.tax_amount,
                    total = d.total
                )
            }
        )
    }

    // Per-row editable TextFieldValue states keyed by purchase_details_id
    var editQtyMap by remember { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.qty.toString()) }) }
    var editBoxMap by remember { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.box.toString()) }) }
    var editRateMap by remember { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.rate.toString()) }) }
    var editMrpMap by remember { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.mrp_rate.toString()) }) }
    var editSaleRateMap by remember { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.sales_rate.toString()) }) }
    var editDiscountMap by remember { mutableStateOf(purchaseDetails.associate { it.purchase_details_id to TextFieldValue(it.discount.toString()) }) }

    var showSupplierDialog by remember { mutableStateOf(false) }
    var supplierSearch by remember { mutableStateOf("") }

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netAmount = totalAmount + totalTax - discountVal

    fun rebuildCartItem(detailId: Long, originalDetail: PurchaseDetailsResponse): PurchaseEditCartItem {
        val qty = editQtyMap[detailId]?.text?.toDoubleOrNull() ?: originalDetail.qty
        val box = editBoxMap[detailId]?.text?.toDoubleOrNull() ?: originalDetail.box
        val rate = editRateMap[detailId]?.text?.toDoubleOrNull() ?: originalDetail.rate
        val mrp = editMrpMap[detailId]?.text?.toDoubleOrNull() ?: originalDetail.mrp_rate
        val saleRate = editSaleRateMap[detailId]?.text?.toDoubleOrNull() ?: originalDetail.sales_rate
        val disc = editDiscountMap[detailId]?.text?.toDoubleOrNull() ?: originalDetail.discount
        val amount = (qty * rate) + (box * rate) - disc
        return PurchaseEditCartItem(
            detailId = detailId,
            menuItemResponse = originalDetail.menu_item,
            batchNumber = originalDetail.batch_id,
            expiryDate = "",
            boxQty = box,
            unitQty = qty,
            rate = rate,
            mrpRate = mrp,
            salesRate = saleRate,
            amount = amount,
            discount = disc,
            taxAmount = originalDetail.tax_amount,
            total = amount + originalDetail.tax_amount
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
                it.ledger_name.contains(supplierSearch, ignoreCase = true) ||
                it.place.contains(supplierSearch, ignoreCase = true)
            }.forEach { ledger ->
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
                    PurchaseDropdownField(
                        label = "Supplier *",
                        value = selectedSupplier?.ledger_name ?: purchaseMaster.ledger.ledger_name,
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

            // Items card
            if (cartItems.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                        Text("Edit quantities and rates for each item", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        cartItems.forEach { ci ->
                            val id = ci.detailId
                            val originalDetail = purchaseDetails.find { it.purchase_details_id == id } ?: return@forEach
                            HorizontalDivider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(ci.menuItemResponse.menu_item_name, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Batch: ${ci.batchNumber}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = {
                                            cartItems = cartItems.filter { it.detailId != id }
                                            editQtyMap = editQtyMap.toMutableMap().also { it.remove(id) }
                                            editBoxMap = editBoxMap.toMutableMap().also { it.remove(id) }
                                            editRateMap = editRateMap.toMutableMap().also { it.remove(id) }
                                            editMrpMap = editMrpMap.toMutableMap().also { it.remove(id) }
                                            editSaleRateMap = editSaleRateMap.toMutableMap().also { it.remove(id) }
                                            editDiscountMap = editDiscountMap.toMutableMap().also { it.remove(id) }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PurchaseNumField(
                                        label = "Box",
                                        value = editBoxMap[id] ?: TextFieldValue(ci.boxQty.toString()),
                                        onValueChange = { new ->
                                            editBoxMap = editBoxMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item -> if (item.detailId == id) rebuildCartItem(id, originalDetail) else item }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PurchaseNumField(
                                        label = "Qty",
                                        value = editQtyMap[id] ?: TextFieldValue(ci.unitQty.toString()),
                                        onValueChange = { new ->
                                            editQtyMap = editQtyMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item -> if (item.detailId == id) rebuildCartItem(id, originalDetail) else item }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PurchaseNumField(
                                        label = "Rate",
                                        value = editRateMap[id] ?: TextFieldValue(ci.rate.toString()),
                                        onValueChange = { new ->
                                            editRateMap = editRateMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item -> if (item.detailId == id) rebuildCartItem(id, originalDetail) else item }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PurchaseNumField(
                                        label = "MRP",
                                        value = editMrpMap[id] ?: TextFieldValue(ci.mrpRate.toString()),
                                        onValueChange = { new ->
                                            editMrpMap = editMrpMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item -> if (item.detailId == id) rebuildCartItem(id, originalDetail) else item }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PurchaseNumField(
                                        label = "Sale Rate",
                                        value = editSaleRateMap[id] ?: TextFieldValue(ci.salesRate.toString()),
                                        onValueChange = { new ->
                                            editSaleRateMap = editSaleRateMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item -> if (item.detailId == id) rebuildCartItem(id, originalDetail) else item }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PurchaseNumField(
                                        label = "Discount",
                                        value = editDiscountMap[id] ?: TextFieldValue(ci.discount.toString()),
                                        onValueChange = { new ->
                                            editDiscountMap = editDiscountMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item -> if (item.detailId == id) rebuildCartItem(id, originalDetail) else item }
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
            }

            // Totals card
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    HorizontalDivider()
                    PurchaseTotalRow("Taxable Amount", "₹${String.format("%.2f", totalAmount)}")
                    PurchaseTotalRow("Tax", "₹${String.format("%.2f", totalTax)}")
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

// --------------- Shared helper composables (duplicate or extract if preferred) ---------------

@Composable
private fun PurchaseDropdownField(label: String, value: String, placeholder: String, onClick: () -> Unit, icon: ImageVector) {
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
//
//@Composable
//private fun PurchaseNumField(label: String, value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier = Modifier) {
//    OutlinedTextField(value = value, onValueChange = { if (it.text.isEmpty() || it.text.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(it) },
//        label = { Text(label, fontSize = 10.sp) }, modifier = modifier, singleLine = true,
//        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
//        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
//}
//
//@Composable
//private fun PurchaseTotalRow(label: String, value: String) {
//    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
//        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
//        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
//    }
//}
//
//@Composable
//private fun PurchaseSelectionDialog(title: String, searchHint: String, searchValue: String, onSearchChange: (String) -> Unit, onDismiss: () -> Unit, content: @Composable () -> Unit) {
//    Dialog(onDismissRequest = onDismiss) {
//        Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
//            Column(modifier = Modifier.fillMaxWidth()) {
//                Row(modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
//                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
//                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White) }
//                }
//                OutlinedTextField(value = searchValue, onValueChange = onSearchChange, placeholder = { Text(searchHint, fontSize = 13.sp) },
//                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), singleLine = true,
//                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
//                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
//                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) { item { content() } }
//            }
//        }
//    }
//}
