package com.resb.agencyonline.ui.screens.purchase

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.background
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
import com.resb.agencyonline.ui.viewModel.purchase.PhysicalStockViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicalStockScreen(
    viewModel: PhysicalStockViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isBatchEnabled = viewModel.sessionManager.getInventorySetting()?.batch ?: false

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val batchList by viewModel.batches.collectAsState()
    val menuItemResponse by viewModel.selectedMenuItemResponse.collectAsState()

    val items = viewModel.itemMasters.collectAsState().value
    val ledgers = viewModel.ledgerMasters.collectAsState().value

    // Header state
    var selectedLedger by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var showAll by remember { mutableStateOf(false) }
    var remarks by remember { mutableStateOf("") }

    // Item entry state
    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
    var selectedMenuItemResp by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var selectedBatch by remember { mutableStateOf<TblBatchResponse?>(null) }
    var actualQty by remember { mutableStateOf(TextFieldValue("0")) }

    // Cart
    var cartItems by remember { mutableStateOf<List<PhysicalStockCartItem>>(emptyList()) }

    // Dialog flags
    var showLedgerDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successBillNo by remember { mutableStateOf("") }

    var ledgerSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }

    // Keep selectedMenuItemResp in sync with ViewModel flow
    LaunchedEffect(menuItemResponse) {
        selectedMenuItemResp = menuItemResponse
    }

    // Handle save result
    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is PhysicalStockViewModel.SaveState.Success -> {
                successBillNo = s.billNo
                showSuccessDialog = true
                viewModel.resetSaveState()
            }
            is PhysicalStockViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    fun addItemToCart() {
        val item = selectedItem ?: return
        val menu = selectedMenuItemResp ?: return
        val batchNo = if (!isBatchEnabled) "" else selectedBatch?.batch_number ?: ""
        if (isBatchEnabled && batchNo.isBlank()) {
            Toast.makeText(context, "Please select a batch", Toast.LENGTH_SHORT).show()
            return
        }
        val actual = actualQty.text.toDoubleOrNull() ?: 0.0
        val stockQty = item.stock ?: 0.0
        val rate = selectedBatch?.purchase_rate ?: item.mrp ?: 0.0
        val salesRate = selectedBatch?.sales_rate ?: item.saleRate ?: 0.0
        val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
        val baseAmount = actual * rate
        val taxAmount = baseAmount * taxPer / 100.0
        val totalAmount = baseAmount + taxAmount

        cartItems = cartItems + PhysicalStockCartItem(
            item = item,
            menuItemResponse = menu,
            batchId = selectedBatch?.batch_id?.toLongOrNull() ?: 0L,
            batchNumber = batchNo,
            actualQty = actual,
            stockQty = stockQty,
            rate = rate,
            salesRate = salesRate,
            taxAmount = taxAmount,
            amount = baseAmount
        )

        // Reset item entry fields
        selectedItem = null
        selectedMenuItemResp = null
        viewModel.clearSelectedMenuItemResponse()
        selectedBatch = null
        actualQty = TextFieldValue("0")
    }

    // ── Success dialog ──────────────────────────────────────────────────────
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    "Physical Stock Saved!",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = { Text("Bill No: $successBillNo", textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        cartItems = emptyList()
                        selectedLedger = null
                        remarks = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("New Entry") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSuccessDialog = false; onBack() }) { Text("Close") }
            }
        )
    }

    // ── Ledger dialog ───────────────────────────────────────────────────────
    if (showLedgerDialog) {
        PurchaseSelectionDialog(
            title = "Select Ledger",
            searchHint = "Search ledger...",
            searchValue = ledgerSearch,
            onSearchChange = { ledgerSearch = it },
            onDismiss = { showLedgerDialog = false }
        ) {
            ledgers.filter {
                it.ledger_name.contains(ledgerSearch, ignoreCase = true) ||
                it.place.contains(ledgerSearch, ignoreCase = true)
            }.forEach { ledger ->
                ListItem(
                    headlineContent = { Text(ledger.ledger_name) },
                    supportingContent = {
                        Text(
                            ledger.place,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    modifier = Modifier.clickable {
                        selectedLedger = ledger
                        showLedgerDialog = false
                        ledgerSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    // ── Item dialog ─────────────────────────────────────────────────────────
    if (showItemDialog) {
        PurchaseSelectionDialog(
            title = "Select Item",
            searchHint = "Search item...",
            searchValue = itemSearch,
            onSearchChange = { itemSearch = it },
            onDismiss = { showItemDialog = false }
        ) {
            items.filter {
                it.itemName?.contains(itemSearch, ignoreCase = true) == true ||
                it.itemCode?.contains(itemSearch, ignoreCase = true) == true
            }.forEach { item ->
                ListItem(
                    headlineContent = { Text(item.itemName ?: "") },
                    supportingContent = {
                        Text(
                            "${item.itemCode ?: ""} | Stock: ${item.stock ?: 0.0}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    modifier = Modifier.clickable {
                        selectedItem = item
                        if (isBatchEnabled) viewModel.loadBatchesForItem(item.itemId?.toLong() ?: 0L)
                        viewModel.loadMenuItemForSelection(item.itemId?.toLong() ?: 0L)
                        showItemDialog = false
                        itemSearch = ""
                    }
                )
                HorizontalDivider()
            }
        }
    }

    // ── Batch dialog ────────────────────────────────────────────────────────
    if (showBatchDialog) {
        PurchaseBatchDialog(
            batches = batchList,
            onSelectExisting = { batch ->
                selectedBatch = batch
                showBatchDialog = false
            },
            onNewBatch = { showBatchDialog = false },
            onDismiss = { showBatchDialog = false }
        )
    }

    // ── Main scaffold ───────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Physical Stock", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { /* filter action */ }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter")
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
            is PhysicalStockViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is PhysicalStockViewModel.UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.loadDetails() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) { Text("Retry") }
                    }
                }
            }
            is PhysicalStockViewModel.UiState.Success -> {
                Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        // ── Ledger + Show All ──────────────────────────────
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Physical Stock Details",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = PrimaryGreen
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        PurchaseDropdownField(
                                            label = "Ledger",
                                            value = selectedLedger?.ledger_name ?: "",
                                            placeholder = if (showAll) "All Ledgers" else "Select Ledger",
                                            onClick = { if (!showAll) showLedgerDialog = true },
                                            icon = Icons.Default.AccountBalanceWallet
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Show All",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Checkbox(
                                            checked = showAll,
                                            onCheckedChange = {
                                                showAll = it
                                                if (it) selectedLedger = null
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = PrimaryGreen
                                            )
                                        )
                                    }
                                }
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

                        // ── Item Entry ─────────────────────────────────────
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Add Item",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = PrimaryGreen
                                )

                                // Select Item
                                PurchaseDropdownField(
                                    label = "Select Item",
                                    value = selectedItem?.itemName ?: "",
                                    placeholder = "Select Item",
                                    onClick = { showItemDialog = true },
                                    icon = Icons.Default.Inventory2
                                )

                                if (selectedItem != null) {
                                    // Batch | Actual | Stock | +
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Batch dropdown (only when batch enabled)
                                        if (isBatchEnabled) {
                                            Box(modifier = Modifier.weight(1.5f)) {
                                                OutlinedCard(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { showBatchDialog = true },
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(
                                                            horizontal = 8.dp,
                                                            vertical = 10.dp
                                                        ),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            Text(
                                                                "Batch",
                                                                fontSize = 9.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                selectedBatch?.batch_number
                                                                    ?: "Select",
                                                                fontSize = 12.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                color = if (selectedBatch == null)
                                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                                        0.5f
                                                                    )
                                                                else MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                        Icon(
                                                            Icons.Default.ArrowDropDown,
                                                            contentDescription = null,
                                                            tint = PrimaryGreen,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Actual qty
                                        OutlinedTextField(
                                            value = actualQty,
                                            onValueChange = { new ->
                                                if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$")))
                                                    actualQty = new
                                            },
                                            label = { Text("Actual", fontSize = 10.sp) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PrimaryGreen,
                                                focusedLabelColor = PrimaryGreen
                                            )
                                        )

                                        // Stock (read-only display)
                                        OutlinedTextField(
                                            value = TextFieldValue(
                                                String.format("%.2f", selectedItem?.stock ?: 0.0)
                                            ),
                                            onValueChange = {},
                                            label = { Text("Stock", fontSize = 10.sp) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            readOnly = true,
                                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PrimaryGreen,
                                                focusedLabelColor = PrimaryGreen,
                                                disabledBorderColor = MaterialTheme.colorScheme.outline.copy(
                                                    0.4f
                                                )
                                            )
                                        )

                                        // Add button
                                        FilledIconButton(
                                            onClick = { addItemToCart() },
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = PrimaryGreen
                                            ),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Add",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ── Items table ────────────────────────────────────
                        if (cartItems.isNotEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(2.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "Items (${cartItems.size})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = PrimaryGreen
                                    )
                                    Spacer(Modifier.height(8.dp))

                                    // Header row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(PrimaryGreen.copy(alpha = 0.1f))
                                            .padding(horizontal = 6.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            "Name",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(1.6f)
                                        )
                                        if (isBatchEnabled) Text(
                                            "Batch",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "Rate",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(0.8f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            "Stock",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(0.8f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            "Actual",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(0.8f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            "Sales",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(0.8f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            "Tax",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(0.7f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            "Amt",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.weight(0.8f),
                                            textAlign = TextAlign.End
                                        )
                                        Spacer(Modifier.width(24.dp))
                                    }

                                    // Data rows
                                    cartItems.forEachIndexed { index, ci ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                ci.item.itemName ?: "",
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(1.6f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isBatchEnabled) Text(
                                                ci.batchNumber,
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                String.format("%.2f", ci.rate),
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(0.8f),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                String.format("%.2f", ci.stockQty),
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(0.8f),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                String.format("%.2f", ci.actualQty),
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(0.8f),
                                                textAlign = TextAlign.End,
                                                color = when {
                                                    ci.actualQty > ci.stockQty -> Color(0xFF388E3C)
                                                    ci.actualQty < ci.stockQty -> MaterialTheme.colorScheme.error
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Text(
                                                String.format("%.2f", ci.salesRate),
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(0.8f),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                String.format("%.2f", ci.taxAmount),
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(0.7f),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                String.format("%.2f", ci.amount),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(0.8f),
                                                textAlign = TextAlign.End
                                            )
                                            IconButton(
                                                onClick = {
                                                    cartItems = cartItems.toMutableList()
                                                        .also { it.removeAt(index) }
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "Remove",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        if (index < cartItems.size - 1)
                                            HorizontalDivider(thickness = 0.5.dp)
                                    }
                                }
                            }

                            // ── Summary card ───────────────────────────────
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(2.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Summary",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = PrimaryGreen
                                    )
                                    HorizontalDivider()
                                    PurchaseTotalRow(
                                        "Total Items",
                                        "${cartItems.size}"
                                    )
                                    PurchaseTotalRow(
                                        "Total Actual Qty",
                                        String.format("%.2f", cartItems.sumOf { it.actualQty })
                                    )
                                    PurchaseTotalRow(
                                        "Total Amount",
                                        "₹${String.format("%.2f", cartItems.sumOf { it.amount })}"
                                    )
                                    PurchaseTotalRow(
                                        "Total Tax",
                                        "₹${String.format("%.2f", cartItems.sumOf { it.taxAmount })}"
                                    )
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(PrimaryGreen.copy(alpha = 0.08f))
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Net Amount",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            "₹${
                                                String.format(
                                                    "%.2f",
                                                    cartItems.sumOf { it.amount + it.taxAmount }
                                                )
                                            }",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = PrimaryGreen
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── Save button ────────────────────────────────────────
                    val isSaving = saveState is PhysicalStockViewModel.SaveState.Saving
                    Button(
                        onClick = {
                            if (!showAll && selectedLedger == null) {
                                Toast.makeText(
                                    context,
                                    "Please select a ledger or enable Show All",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            if (cartItems.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    "Please add at least one item",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            viewModel.savePhysicalStock(
                                ledger = selectedLedger,
                                cartItems = cartItems,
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
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Saving...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Physical Stock", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
