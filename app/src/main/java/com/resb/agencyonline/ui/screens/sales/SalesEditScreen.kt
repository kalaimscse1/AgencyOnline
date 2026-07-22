package com.resb.agencyonline.ui.screens.sales

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import com.resb.agencyonline.model.*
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

    LaunchedEffect(salesMasterId) {
        viewModel.loadSales(salesMasterId)
    }

    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is SalesEditViewModel.SaveState.Success -> {
                Toast.makeText(context, "Sales updated successfully!", Toast.LENGTH_LONG).show()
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
                    saveState = saveState,
                    paddingValues = paddingValues,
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
    saveState: SalesEditViewModel.SaveState,
    paddingValues: PaddingValues,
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
            ledgers.find { it.ledger_id.toLong() == salesMaster.ledger.ledger_id.toLong() }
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

    // Per-row editable TextFieldValue states keyed by sales_details_id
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
    var customerSearch by remember { mutableStateOf("") }

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netAmount = totalAmount + totalTax - discountVal

    fun rebuildCartItem(detailId: Long, detail: SalesDetailsResponse): SalesEditCartItem {
        val qty = editQtyMap[detailId]?.text?.toDoubleOrNull() ?: detail.qty
        val box = editBoxMap[detailId]?.text?.toDoubleOrNull() ?: detail.box
        val rate = editRateMap[detailId]?.text?.toDoubleOrNull() ?: detail.rate
        val disc = editDiscountMap[detailId]?.text?.toDoubleOrNull() ?: detail.discount
        val amount = (qty * rate) + (box * rate) - disc
        return SalesEditCartItem(
            detailId = detailId,
            menuItemResponse = detail.menu_item,
            unitId = detail.unit.unit_id,
            batchId = detail.batch_id,
            boxQty = box,
            unitQty = qty,
            rate = rate,
            amount = amount,
            discount = disc,
            taxAmount = detail.tax_amount,
            total = amount + detail.tax_amount,
            freeQty = detail.free_qty
        )
    }

    if (showCustomerDialog) {
        SalesEditSelectionDialog(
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
                        showCustomerDialog = false
                        customerSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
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
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                    SalesEditDropdownField(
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
            if (cartItems.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(2.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Items (${cartItems.size})",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = PrimaryGreen
                        )
                        Text(
                            "Edit quantities and rates for each item",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        cartItems.forEach { ci ->
                            val id = ci.detailId
                            val originalDetail = salesDetails.find { it.sales_details_id == id } ?: return@forEach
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
                                        Text(
                                            "Batch: ${ci.batchId}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
                                    SalesEditNumField(
                                        label = "Box",
                                        value = editBoxMap[id] ?: TextFieldValue(ci.boxQty.toString()),
                                        onValueChange = { new ->
                                            editBoxMap = editBoxMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item ->
                                                if (item.detailId == id) rebuildCartItem(id, originalDetail) else item
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SalesEditNumField(
                                        label = "Qty",
                                        value = editQtyMap[id] ?: TextFieldValue(ci.unitQty.toString()),
                                        onValueChange = { new ->
                                            editQtyMap = editQtyMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item ->
                                                if (item.detailId == id) rebuildCartItem(id, originalDetail) else item
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SalesEditNumField(
                                        label = "Rate",
                                        value = editRateMap[id] ?: TextFieldValue(ci.rate.toString()),
                                        onValueChange = { new ->
                                            editRateMap = editRateMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item ->
                                                if (item.detailId == id) rebuildCartItem(id, originalDetail) else item
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SalesEditNumField(
                                        label = "Discount",
                                        value = editDiscountMap[id] ?: TextFieldValue(ci.discount.toString()),
                                        onValueChange = { new ->
                                            editDiscountMap = editDiscountMap.toMutableMap().also { it[id] = new }
                                            cartItems = cartItems.map { item ->
                                                if (item.detailId == id) rebuildCartItem(id, originalDetail) else item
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
                    SalesEditTotalRow("Taxable Amount", "₹${String.format("%.2f", totalAmount)}")
                    SalesEditTotalRow("Tax", "₹${String.format("%.2f", totalTax)}")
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
                val customer = selectedCustomer ?: run {
                    Toast.makeText(context, "Please select a customer", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (cartItems.isEmpty()) {
                    Toast.makeText(context, "No items in cart", Toast.LENGTH_SHORT).show()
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
private fun SalesEditDropdownField(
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
private fun SalesEditNumField(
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
private fun SalesEditTotalRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SalesEditSelectionDialog(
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
