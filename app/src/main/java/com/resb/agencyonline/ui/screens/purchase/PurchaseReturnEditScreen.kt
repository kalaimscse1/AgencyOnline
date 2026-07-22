package com.resb.agencyonline.ui.screens.purchase

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.background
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
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReturnEditCartItem
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReturnEditViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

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
                    saveState = saveState,
                    paddingValues = paddingValues,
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
    saveState: PurchaseReturnEditViewModel.SaveState,
    paddingValues: PaddingValues,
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
    var overDiscount by remember { mutableStateOf(TextFieldValue(returnMaster.discount.toString())) }
    var remarks by remember { mutableStateOf(returnMaster.remarks) }

    // Build an editable return-qty map keyed by purchase_details_id
    // Map return detail → matched purchase detail for validation
    val detailMap: Map<Long, TblPurchaseReturnDetailsResponse> = remember(returnDetails) {
        returnDetails.associateBy { it.purchase_return_details_id }
    }

    // Use purchase_details from the original purchase as the base rows
    // fall back to what's in returnDetails if purchaseDetails is empty
    val baseRows: List<PurchaseDetailsResponse> = remember(purchaseDetails, returnDetails) {
        purchaseDetails.ifEmpty {
            returnDetails.map { rd ->
                // Synthesise a minimal PurchaseDetailsResponse from return detail
                PurchaseDetailsResponse(
                    purchase_details_id = if(rd.purchase_return_details_id!=0L) rd.purchase_return_details_id else 0L,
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

    // Pre-fill return qty/box from existing return details
    val initQtyMap: Map<Long, TextFieldValue> = remember(returnDetails, baseRows) {
        baseRows.associate { pd ->
            val matchedRd = returnDetails.find { it.menu_item.menu_item_id == pd.menu_item.menu_item_id }
            pd.purchase_details_id to TextFieldValue(matchedRd?.qty?.toString() ?: "0")
        }
    }
    val initBoxMap: Map<Long, TextFieldValue> = remember(returnDetails, baseRows) {
        baseRows.associate { pd ->
            val matchedRd = returnDetails.find { it.menu_item.menu_item_id == pd.menu_item.menu_item_id }
            pd.purchase_details_id to TextFieldValue(matchedRd?.box?.toString() ?: "0")
        }
    }
    val initDetailIdMap: Map<Long, Long> = remember(returnDetails, baseRows) {
        baseRows.associate { pd ->
            val matchedRd = returnDetails.find { it.menu_item.menu_item_id == pd.menu_item.menu_item_id }
            pd.purchase_details_id to (matchedRd?.purchase_return_details_id ?: 0L)
        }
    }

    var returnQtyMap by remember { mutableStateOf(initQtyMap) }
    var returnBoxMap by remember { mutableStateOf(initBoxMap) }

    // Cart of items to save
    var cartItems by remember {
        mutableStateOf(
            returnDetails.map { rd ->
                val matchedPd = baseRows.find { it.menu_item.menu_item_id == rd.menu_item.menu_item_id }
                    ?: baseRows.firstOrNull()
                PurchaseReturnEditCartItem(
                    returnDetailId = rd.purchase_return_details_id,
                    detail = matchedPd ?: PurchaseDetailsResponse(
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
                    ),
                    returnQty = rd.qty,
                    returnBox = rd.box,
                    returnAmount = rd.amount,
                    returnTotal = rd.total,
                    returnTaxAmount = rd.tax_amount
                )
            }
        )
    }

    fun rebuildCartFromRow(purchaseDetail: PurchaseDetailsResponse): PurchaseReturnEditCartItem? {
        val id = purchaseDetail.purchase_details_id
        val retQty = returnQtyMap[id]?.text?.toDoubleOrNull() ?: 0.0
        val retBox = returnBoxMap[id]?.text?.toDoubleOrNull() ?: 0.0
        if (retQty <= 0.0 && retBox <= 0.0) return null
        val retAmount = (retQty * purchaseDetail.rate) + (retBox * purchaseDetail.rate)
        val retTax = retAmount * ((purchaseDetail.tax_amount / (purchaseDetail.amount.coerceAtLeast(0.01))))
        val retTotal = retAmount + retTax
        val returnDetailId = initDetailIdMap[id] ?: 0L
        return PurchaseReturnEditCartItem(
            returnDetailId = returnDetailId,
            detail = purchaseDetail,
            returnQty = retQty,
            returnBox = retBox,
            returnAmount = retAmount,
            returnTotal = retTotal,
            returnTaxAmount = retTax
        )
    }

    val totalReturnAmount = cartItems.sumOf { it.returnAmount }
    val totalReturnTax = cartItems.sumOf { it.returnTaxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netReturnAmount = totalReturnAmount + totalReturnTax - discountVal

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

            // Return items card
            if (baseRows.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Return Items", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                        Text("Update return qty/box for each item", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        baseRows.forEach { pd ->
                            val id = pd.purchase_details_id
                            HorizontalDivider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(pd.menu_item.menu_item_name, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Batch: ${pd.batch_id} | Purch Qty: ${pd.qty} | Rate: ₹${pd.rate}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    val isIncluded = cartItems.any { it.detail.menu_item.menu_item_id == pd.menu_item.menu_item_id }
                                    if (isIncluded) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = returnQtyMap[id] ?: TextFieldValue("0"),
                                        onValueChange = { new ->
                                            if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) {
                                                returnQtyMap = returnQtyMap.toMutableMap().also { it[id] = new }
                                                val rebuilt = rebuildCartFromRow(pd)
                                                cartItems = if (rebuilt != null) {
                                                    val idx = cartItems.indexOfFirst { it.detail.menu_item.menu_item_id == pd.menu_item.menu_item_id }
                                                    if (idx >= 0) cartItems.toMutableList().also { it[idx] = rebuilt }
                                                    else cartItems + rebuilt
                                                } else {
                                                    cartItems.filter { it.detail.menu_item.menu_item_id != pd.menu_item.menu_item_id }
                                                }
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
                                        value = returnBoxMap[id] ?: TextFieldValue("0"),
                                        onValueChange = { new ->
                                            if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) {
                                                returnBoxMap = returnBoxMap.toMutableMap().also { it[id] = new }
                                                val rebuilt = rebuildCartFromRow(pd)
                                                cartItems = if (rebuilt != null) {
                                                    val idx = cartItems.indexOfFirst { it.detail.menu_item.menu_item_id == pd.menu_item.menu_item_id }
                                                    if (idx >= 0) cartItems.toMutableList().also { it[idx] = rebuilt }
                                                    else cartItems + rebuilt
                                                } else {
                                                    cartItems.filter { it.detail.menu_item.menu_item_id != pd.menu_item.menu_item_id }
                                                }
                                            }
                                        },
                                        label = { Text("Ret. Box", fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                    )
                                    val retQty = returnQtyMap[id]?.text?.toDoubleOrNull() ?: 0.0
                                    val retBox = returnBoxMap[id]?.text?.toDoubleOrNull() ?: 0.0
                                    val rowAmount = (retQty * pd.rate) + (retBox * pd.rate)
                                    Text(
                                        "₹${String.format("%.2f", rowAmount)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryGreen,
                                        modifier = Modifier.weight(0.8f),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Summary card
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Return Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                    HorizontalDivider()
                    PurchaseTotalRow("Taxable Amount", "₹${String.format("%.2f", totalReturnAmount)}")
                    PurchaseTotalRow("Tax", "₹${String.format("%.2f", totalReturnTax)}")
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
