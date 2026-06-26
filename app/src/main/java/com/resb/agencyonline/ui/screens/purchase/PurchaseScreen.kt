package com.resb.agencyonline.ui.screens.purchase

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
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
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseScreen(
    viewModel: PurchaseViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val batchList by viewModel.batches.collectAsState()

    val items = viewModel.itemMasters.collectAsState().value
    val ledgers = viewModel.ledgerMasters.collectAsState().value
    val vehicles = viewModel.vehicles.collectAsState().value
    val staffList = viewModel.staffList.collectAsState().value

    var selectedSupplier by remember { mutableStateOf<InvLedgerMaster?>(null) }
    var selectedVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var selectedSalesman by remember { mutableStateOf<TblStaff?>(null) }
    var overDiscount by remember { mutableStateOf(TextFieldValue("0")) }
    var remarks by remember { mutableStateOf("") }

    var cartItems by remember { mutableStateOf<List<PurchaseCartItem>>(emptyList()) }

    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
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
    var showVehicleDialog by remember { mutableStateOf(false) }
    var showSalesmanDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successBillNo by remember { mutableStateOf("") }

    var supplierSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }
    var vehicleSearch by remember { mutableStateOf("") }
    var salesmanSearch by remember { mutableStateOf("") }

    val totalAmount = cartItems.sumOf { it.amount }
    val totalTax = cartItems.sumOf { it.taxAmount }
    val totalBox = cartItems.sumOf { it.boxQty }
    val totalQty = cartItems.sumOf { it.unitQty }
    val discountVal = overDiscount.text.toDoubleOrNull() ?: 0.0
    val netAmount = totalAmount + totalTax - discountVal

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

    fun addItemToCart() {
        val item = selectedItem ?: return
        val menu = selectedMenuItemResponse ?: return
        val batchNo = if (isNewBatch) newBatchNumber else (selectedBatch?.batch_number ?: "")
        if (batchNo.isBlank()) {
            Toast.makeText(context, "Please select or enter a batch number", Toast.LENGTH_SHORT).show()
            return
        }
        val qty = purchaseQty.text.toDoubleOrNull() ?: 0.0
        val box = purchaseBox.text.toDoubleOrNull() ?: 0.0
        val rate = purchaseRate.text.toDoubleOrNull() ?: 0.0
        val mrp = mrpRate.text.toDoubleOrNull() ?: 0.0
        val saleRt = salesRate.text.toDoubleOrNull() ?: 0.0
        val disc = itemDiscount.text.toDoubleOrNull() ?: 0.0
        val amount = (qty * rate) + (box * rate) - disc

        val newCartItem = PurchaseCartItem(
            item = item,
            menuItemResponse = menu,
            batchNumber = batchNo,
            expiryDate = expiryDate,
            boxQty = box,
            unitQty = qty,
            rate = rate,
            mrpRate = mrp,
            salesRate = saleRt,
            amount = amount,
            discount = disc,
            total = amount,
            isNewBatch = isNewBatch
        )
        cartItems = cartItems + newCartItem

        selectedItem = null
        selectedMenuItemResponse = null
        selectedBatch = null
        isNewBatch = false
        newBatchNumber = ""
        expiryDate = ""
        purchaseQty = TextFieldValue("1")
        purchaseBox = TextFieldValue("0")
        purchaseRate = TextFieldValue("0")
        mrpRate = TextFieldValue("0")
        salesRate = TextFieldValue("0")
        itemDiscount = TextFieldValue("0")
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(48.dp)) },
            title = { Text("Purchase Saved!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
            text = {
                Text(
                    "Purchase has been saved successfully.\nBill No: $successBillNo",
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        cartItems = emptyList()
                        selectedSupplier = null
                        selectedVehicle = null
                        selectedSalesman = null
                        overDiscount = TextFieldValue("0")
                        remarks = ""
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

    if (showSupplierDialog) {
        SelectionDialog(
            title = "Select Supplier",
            searchHint = "Search supplier...",
            searchValue = supplierSearch,
            onSearchChange = { supplierSearch = it },
            onDismiss = { showSupplierDialog = false }
        ) {
            val filtered = ledgers.filter {
                it.ledgerName?.contains(supplierSearch, ignoreCase = true) == true ||
                it.place?.contains(supplierSearch, ignoreCase = true) == true
            }
            filtered.forEach { ledger ->
                ListItem(
                    headlineContent = { Text(ledger.ledgerName ?: "") },
                    supportingContent = { Text(ledger.place ?: "", style = MaterialTheme.typography.bodySmall) },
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

    if (showVehicleDialog) {
        SelectionDialog(
            title = "Select Vehicle",
            searchHint = "Search vehicle...",
            searchValue = vehicleSearch,
            onSearchChange = { vehicleSearch = it },
            onDismiss = { showVehicleDialog = false }
        ) {
            val filtered = vehicles.filter {
                it.vehicle_name.contains(vehicleSearch, ignoreCase = true)
            }
            filtered.forEach { vehicle ->
                ListItem(
                    headlineContent = { Text(vehicle.vehicle_name) },
                    supportingContent = { Text(vehicle.full_name, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        selectedVehicle = vehicle
                        showVehicleDialog = false
                        vehicleSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showSalesmanDialog) {
        SelectionDialog(
            title = "Select Salesman",
            searchHint = "Search salesman...",
            searchValue = salesmanSearch,
            onSearchChange = { salesmanSearch = it },
            onDismiss = { showSalesmanDialog = false }
        ) {
            val filtered = staffList.filter {
                it.staff_name.contains(salesmanSearch, ignoreCase = true)
            }
            filtered.forEach { staff ->
                ListItem(
                    headlineContent = { Text(staff.staff_name) },
                    supportingContent = { Text(staff.role, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.clickable {
                        selectedSalesman = staff
                        showSalesmanDialog = false
                        salesmanSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showItemDialog) {
        SelectionDialog(
            title = "Select Item",
            searchHint = "Search item...",
            searchValue = itemSearch,
            onSearchChange = { itemSearch = it },
            onDismiss = { showItemDialog = false }
        ) {
            val filtered = items.filter {
                it.itemName?.contains(itemSearch, ignoreCase = true) == true ||
                it.itemCode?.contains(itemSearch, ignoreCase = true) == true
            }
            filtered.forEach { item ->
                ListItem(
                    headlineContent = { Text(item.itemName ?: "") },
                    supportingContent = {
                        Text("${item.itemCode ?: ""} | Stock: ${item.stock ?: 0.0}",
                            style = MaterialTheme.typography.bodySmall)
                    },
                    modifier = Modifier.clickable {
                        selectedItem = item
                        viewModel.loadBatchesForItem(item.itemId?.toLong() ?: 0L)
                        purchaseRate = TextFieldValue("0")
                        mrpRate = TextFieldValue(item.mrp?.toString() ?: "0")
                        salesRate = TextFieldValue(item.saleRate?.toString() ?: "0")
                        showItemDialog = false
                        itemSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showBatchDialog) {
        BatchSelectionDialog(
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
                selectedBatch = null
                showBatchDialog = false
            },
            onDismiss = { showBatchDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Purchase Entry", fontWeight = FontWeight.Bold) },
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
                )
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is PurchaseViewModel.UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is PurchaseViewModel.UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadDetails() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) {
                            Text("Retry")
                        }
                    }
                }
            }
            is PurchaseViewModel.UiState.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        PurchaseHeaderCard(
                            selectedSupplier = selectedSupplier,
                            selectedVehicle = selectedVehicle,
                            selectedSalesman = selectedSalesman,
                            remarks = remarks,
                            onRemarksChange = { remarks = it },
                            onSupplierClick = { showSupplierDialog = true },
                            onVehicleClick = { showVehicleDialog = true },
                            onSalesmanClick = { showSalesmanDialog = true }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        AddItemCard(
                            selectedItem = selectedItem,
                            selectedBatch = selectedBatch,
                            isNewBatch = isNewBatch,
                            newBatchNumber = newBatchNumber,
                            expiryDate = expiryDate,
                            purchaseQty = purchaseQty,
                            purchaseBox = purchaseBox,
                            purchaseRate = purchaseRate,
                            mrpRate = mrpRate,
                            salesRate = salesRate,
                            itemDiscount = itemDiscount,
                            onItemClick = { showItemDialog = true },
                            onBatchClick = { if (selectedItem != null) showBatchDialog = true },
                            onNewBatchNumberChange = { newBatchNumber = it },
                            onExpiryDateChange = { expiryDate = it },
                            onQtyChange = { purchaseQty = it },
                            onBoxChange = { purchaseBox = it },
                            onRateChange = { purchaseRate = it },
                            onMrpRateChange = { mrpRate = it },
                            onSalesRateChange = { salesRate = it },
                            onDiscountChange = { itemDiscount = it },
                            onAddItem = { addItemToCart() }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (cartItems.isNotEmpty()) {
                            PurchaseItemsTable(
                                cartItems = cartItems,
                                onRemove = { index -> cartItems = cartItems.toMutableList().also { it.removeAt(index) } }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        PurchaseTotalsCard(
                            totalAmount = totalAmount,
                            totalTax = totalTax,
                            totalBox = totalBox,
                            totalQty = totalQty,
                            discountValue = overDiscount,
                            netAmount = netAmount,
                            onDiscountChange = { overDiscount = it }
                        )
                    }

                    val isSaving = saveState is PurchaseViewModel.SaveState.Saving
                    Button(
                        onClick = {
                            if (selectedSupplier == null) {
                                Toast.makeText(context, "Please select a supplier", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (cartItems.isEmpty()) {
                                Toast.makeText(context, "Please add at least one item", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.savePurchase(
                                supplier = selectedSupplier!!,
                                cartItems = cartItems,
                                selectedVehicle = selectedVehicle,
                                selectedSalesman = selectedSalesman,
                                overDiscount = discountVal,
                                remarks = remarks
                            )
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
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Purchase  ₹${String.format("%.2f", netAmount)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseHeaderCard(
    selectedSupplier: InvLedgerMaster?,
    selectedVehicle: Vehicle?,
    selectedSalesman: TblStaff?,
    remarks: String,
    onRemarksChange: (String) -> Unit,
    onSupplierClick: () -> Unit,
    onVehicleClick: () -> Unit,
    onSalesmanClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Purchase Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)

            DropdownField(
                label = "Supplier *",
                value = selectedSupplier?.ledgerName ?: "",
                placeholder = "Select Supplier",
                onClick = onSupplierClick,
                icon = Icons.Default.Business
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownField(
                    label = "Vehicle",
                    value = selectedVehicle?.vehicle_name ?: "",
                    placeholder = "Select Vehicle",
                    onClick = onVehicleClick,
                    icon = Icons.Default.DirectionsCar,
                    modifier = Modifier.weight(1f)
                )
                DropdownField(
                    label = "Salesman",
                    value = selectedSalesman?.staff_name ?: "",
                    placeholder = "Select Salesman",
                    onClick = onSalesmanClick,
                    icon = Icons.Default.Person,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = remarks,
                onValueChange = onRemarksChange,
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
}

@Composable
private fun DropdownField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (value.isEmpty()) placeholder else value,
                    fontSize = 13.sp,
                    color = if (value.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
        }
    }
}

@Composable
private fun AddItemCard(
    selectedItem: InvItemMaster?,
    selectedBatch: TblBatchResponse?,
    isNewBatch: Boolean,
    newBatchNumber: String,
    expiryDate: String,
    purchaseQty: TextFieldValue,
    purchaseBox: TextFieldValue,
    purchaseRate: TextFieldValue,
    mrpRate: TextFieldValue,
    salesRate: TextFieldValue,
    itemDiscount: TextFieldValue,
    onItemClick: () -> Unit,
    onBatchClick: () -> Unit,
    onNewBatchNumberChange: (String) -> Unit,
    onExpiryDateChange: (String) -> Unit,
    onQtyChange: (TextFieldValue) -> Unit,
    onBoxChange: (TextFieldValue) -> Unit,
    onRateChange: (TextFieldValue) -> Unit,
    onMrpRateChange: (TextFieldValue) -> Unit,
    onSalesRateChange: (TextFieldValue) -> Unit,
    onDiscountChange: (TextFieldValue) -> Unit,
    onAddItem: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add Item", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)

            DropdownField(
                label = "Item *",
                value = selectedItem?.itemName ?: "",
                placeholder = "Select Item",
                onClick = onItemClick,
                icon = Icons.Default.Inventory2
            )

            if (selectedItem != null) {
                if (!isNewBatch && selectedBatch == null) {
                    DropdownField(
                        label = "Batch",
                        value = "",
                        placeholder = "Select or Create Batch",
                        onClick = onBatchClick,
                        icon = Icons.Default.QrCode
                    )
                } else if (isNewBatch) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newBatchNumber,
                            onValueChange = onNewBatchNumberChange,
                            label = { Text("Batch No *", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen),
                            trailingIcon = {
                                IconButton(onClick = onBatchClick) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        )
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = onExpiryDateChange,
                            label = { Text("Expiry", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("yyyy-MM-dd", fontSize = 11.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                        )
                    }
                } else {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onBatchClick),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Batch", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(selectedBatch?.batch_number ?: "", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Text("Stock: ${selectedBatch?.stock_qty ?: 0.0}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallNumericField("Qty", purchaseQty, onQtyChange, Modifier.weight(1f))
                    SmallNumericField("Box", purchaseBox, onBoxChange, Modifier.weight(1f))
                    SmallNumericField("Rate", purchaseRate, onRateChange, Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallNumericField("MRP", mrpRate, onMrpRateChange, Modifier.weight(1f))
                    SmallNumericField("Sale Rate", salesRate, onSalesRateChange, Modifier.weight(1f))
                    SmallNumericField("Discount", itemDiscount, onDiscountChange, Modifier.weight(1f))
                }

                val qty = purchaseQty.text.toDoubleOrNull() ?: 0.0
                val box = purchaseBox.text.toDoubleOrNull() ?: 0.0
                val rate = purchaseRate.text.toDoubleOrNull() ?: 0.0
                val disc = itemDiscount.text.toDoubleOrNull() ?: 0.0
                val rowAmount = (qty * rate) + (box * rate) - disc

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Amount: ₹${String.format("%.2f", rowAmount)}",
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryGreen,
                        fontSize = 14.sp
                    )
                    Button(
                        onClick = onAddItem,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallNumericField(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { new ->
            val text = new.text
            if (text.isEmpty() || text.matches(Regex("^\\d*\\.?\\d*$"))) {
                onValueChange(new)
            }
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
private fun PurchaseItemsTable(
    cartItems: List<PurchaseCartItem>,
    onRemove: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Items (${cartItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryGreen.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("#", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(24.dp))
                Text("Item", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.8f))
                Text("Batch", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.2f))
                Text("Qty", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.7f), textAlign = TextAlign.End)
                Text("Rate", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                Text("Amt", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                Spacer(modifier = Modifier.width(28.dp))
            }

            cartItems.forEachIndexed { index, cartItem ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${index + 1}", fontSize = 11.sp, modifier = Modifier.width(24.dp))
                    Text(
                        cartItem.item.itemName ?: "",
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        cartItem.batchNumber,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1.2f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        String.format("%.1f", cartItem.unitQty),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(0.7f),
                        textAlign = TextAlign.End
                    )
                    Text(
                        String.format("%.2f", cartItem.rate),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(0.8f),
                        textAlign = TextAlign.End
                    )
                    Text(
                        String.format("%.2f", cartItem.amount),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(0.9f),
                        textAlign = TextAlign.End
                    )
                    IconButton(
                        onClick = { onRemove(index) },
                        modifier = Modifier.size(28.dp)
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

@Composable
private fun PurchaseTotalsCard(
    totalAmount: Double,
    totalTax: Double,
    totalBox: Double,
    totalQty: Double,
    discountValue: TextFieldValue,
    netAmount: Double,
    onDiscountChange: (TextFieldValue) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
            HorizontalDivider()

            TotalRow("Total Qty", String.format("%.2f", totalQty))
            TotalRow("Total Box", String.format("%.2f", totalBox))
            TotalRow("Total Amount", "₹${String.format("%.2f", totalAmount)}")
            TotalRow("Tax", "₹${String.format("%.2f", totalTax)}")

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Discount", fontSize = 13.sp, modifier = Modifier.weight(1f))
                OutlinedTextField(
                    value = discountValue,
                    onValueChange = { new ->
                        val text = new.text
                        if (text.isEmpty() || text.matches(Regex("^\\d*\\.?\\d*$"))) {
                            onDiscountChange(new)
                        }
                    },
                    modifier = Modifier.width(120.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    ),
                    prefix = { Text("₹", fontSize = 13.sp) }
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

@Composable
private fun TotalRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SelectionDialog(
    title: String,
    searchHint: String,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryGreen)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                OutlinedTextField(
                    value = searchValue,
                    onValueChange = onSearchChange,
                    placeholder = { Text(searchHint, fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item { content() }
                }
            }
        }
    }
}

@Composable
private fun BatchSelectionDialog(
    batches: List<TblBatchResponse>,
    onSelectExisting: (TblBatchResponse) -> Unit,
    onNewBatch: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryGreen)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Batch", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clickable { onNewBatch() },
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AddBox, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New Batch", fontWeight = FontWeight.SemiBold, color = PrimaryGreen)
                    }
                }

                if (batches.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No existing batches. Create a new batch.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    Text(
                        "Existing Batches",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(batches) { _, batch ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectExisting(batch) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(batch.batch_number, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                    Text("Stock: ${batch.stock_qty}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Text("MRP: ₹${batch.mrp_rate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Purchase: ₹${batch.purchase_rate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (batch.expiry_date.isNotBlank()) {
                                        Text("Exp: ${batch.expiry_date}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}
