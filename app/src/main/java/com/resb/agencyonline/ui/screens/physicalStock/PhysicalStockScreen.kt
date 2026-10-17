package com.resb.agencyonline.ui.screens.physicalStock
import com.resb.agencyonline.ui.components.*

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.resb.agencyonline.util.CustomDialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.physicalstock.PhysicalStockViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicalStockScreen(
    viewModel: PhysicalStockViewModel = hiltViewModel(),
    navController: NavHostController,
    drawerState: DrawerState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isBatchEnabled = viewModel.sessionManager.getInventorySetting()?.batch ?: false
    val isProductEnabled = viewModel.sessionManager.getInventorySetting()?.product ?: false

    val uiState by viewModel.uiState.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val batchList by viewModel.batches.collectAsState()
    val menuItemResponse by viewModel.selectedMenuItemResponse.collectAsState()
    val physicalStockList by viewModel.physicalStockList.collectAsState()
    val transactionEditorData by viewModel.transactionEditorData.collectAsState()
    val availableTransactions by viewModel.availableTransactions.collectAsState()
    val selectedTransaction by viewModel.selectedTransaction.collectAsState()

    var showTransactionDialog by remember { mutableStateOf(false) }
    var transactionSearch by remember { mutableStateOf("") }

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

    // Map to track in-place edits for Actual Qty when showAll is true. Key: "${itemId}_${batchNo}"
    var actualQtyMap by remember { mutableStateOf(emptyMap<String, String>()) }

    // Cart (manually added items)
    var cartItems by remember { mutableStateOf<List<PhysicalStockCartItem>>(emptyList()) }

    var showAllSearch by remember { mutableStateOf("") }
    var showAllLimit by remember { mutableIntStateOf(50) }

    LaunchedEffect(showAll, showAllSearch) {
        showAllLimit = 50
    }

    val menuMap = remember(uiState) {
        val successState = uiState as? PhysicalStockViewModel.UiState.Success
        successState?.allMenuItems?.associateBy { it.menu_item_id } ?: emptyMap()
    }

    // Derived list for display and totals
    val displayData = remember(showAll, cartItems, actualQtyMap, uiState, items, menuMap) {
        val successState = uiState as? PhysicalStockViewModel.UiState.Success
        if (!showAll || successState == null) {
            cartItems
        } else {
            val list = ArrayList<PhysicalStockCartItem>(items.size)
            items.forEach { master ->
                val menu = menuMap[master.itemId ?: ""]
                if (menu != null) {
                    if (!master.batch.isNullOrEmpty()) {
                        master.batch.forEach { b ->
                            val key = "${master.itemId}_${b.batchNo}"
                            val inputStr = actualQtyMap[key] ?: ""
                            val inputQty = inputStr.toDoubleOrNull() ?: 0.0

                            val stockQty = b.stock
                            val salesDiff = stockQty - inputQty
                            val rate = master.saleRate ?: menu.rate
                            val salesRateVal = if (inputStr.isNotEmpty()) salesDiff else 0.0
                            val rowAmount = rate * salesRateVal

                            val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
                            val taxAmt = rowAmount * taxPer / 100.0

                            list.add(PhysicalStockCartItem(
                                item = master,
                                menuItemResponse = menu,
                                batchId = b.batchNo,
                                batchNumber = b.batchNo,
                                actualQty = inputQty,
                                stockQty = stockQty,
                                rate = rate,
                                salesRate = salesRateVal,
                                taxAmount = taxAmt,
                                amount = rowAmount
                            ))
                        }
                    } else {
                        val key = "${master.itemId}_"
                        val inputStr = actualQtyMap[key] ?: ""
                        val inputQty = inputStr.toDoubleOrNull() ?: 0.0

                        val stockQty = master.stock ?: 0.0
                        val salesDiff = stockQty - inputQty
                        val rate = master.saleRate ?: menu.rate
                        val salesRateVal = if (inputStr.isNotEmpty()) salesDiff else 0.0
                        val rowAmount = rate * salesRateVal

                        val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
                        val taxAmt = rowAmount * taxPer / 100.0

                        list.add(PhysicalStockCartItem(
                            item = master,
                            menuItemResponse = menu,
                            batchId = "",
                            batchNumber = "",
                            actualQty = inputQty,
                            stockQty = stockQty,
                            rate = rate,
                            salesRate = salesRateVal,
                            taxAmount = taxAmt,
                            amount = rowAmount
                        ))
                    }
                }
            }
            list
        }
    }

    val filteredDisplayData = remember(displayData, showAll, showAllSearch) {
        if (!showAll || showAllSearch.isBlank()) {
            displayData
        } else {
            val q = showAllSearch.trim()
            displayData.filter {
                it.item.itemName?.contains(q, ignoreCase = true) == true ||
                it.item.itemCode?.contains(q, ignoreCase = true) == true ||
                it.batchNumber.contains(q, ignoreCase = true)
            }
        }
    }

    val visibleDisplayData = remember(filteredDisplayData, showAll, showAllLimit) {
        if (!showAll || filteredDisplayData.size <= showAllLimit) {
            filteredDisplayData
        } else {
            filteredDisplayData.take(showAllLimit)
        }
    }

    // Dialog flags
    var showLedgerDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showEditBillDialog by remember { mutableStateOf(false) }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var successBillNo by remember { mutableStateOf("") }

    var ledgerSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }
    var billSearch by remember { mutableStateOf("") }

    LaunchedEffect(menuItemResponse) {
        selectedMenuItemResp = menuItemResponse
    }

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

    fun addItemToCart(productEntries: List<ProductEntry> = emptyList()) {
        val item = selectedItem ?: return
        val menu = selectedMenuItemResp ?: return
        val batchNo = if (!isBatchEnabled) "" else selectedBatch?.batch_number ?: ""
        if (isBatchEnabled && batchNo.isBlank()) {
            Toast.makeText(context, "Please select a batch", Toast.LENGTH_SHORT).show()
            return
        }
        val actual = actualQty.text.toDoubleOrNull() ?: 0.0
        val stockQty = selectedBatch?.stock_qty ?:item.stock ?: 0.0
        val rate = selectedBatch?.sales_rate ?: item.saleRate ?: 0.0
        val salesRate = stockQty - actual
        val taxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
        val baseAmount = actual * salesRate
        val taxAmount = baseAmount * taxPer / 100.0

        cartItems = cartItems + PhysicalStockCartItem(
            item = item,
            menuItemResponse = menu,
            batchId = selectedBatch?.batch_id ?: "",
            batchNumber = batchNo,
            actualQty = actual,
            stockQty = stockQty,
            rate = rate,
            salesRate = salesRate,
            taxAmount = taxAmount,
            amount = baseAmount,
            productEntries = productEntries
        )

        selectedItem = null
        selectedMenuItemResp = null
        viewModel.clearSelectedMenuItemResponse()
        selectedBatch = null
        actualQty = TextFieldValue("0")
    }

    if (showTransactionDialog) {
        val filteredTransactions = remember(availableTransactions, transactionSearch) {
            if (transactionSearch.isBlank()) availableTransactions
            else availableTransactions.filter {
                it.transactionName?.contains(transactionSearch, ignoreCase = true) == true
            }
        }
        AlertDialog(
            onDismissRequest = { if (selectedTransaction != null) { showTransactionDialog = false; transactionSearch = "" } },
            title = { Text("Select Transaction Type") },
            text = {
                Column {
                    OutlinedTextField(
                        value = transactionSearch,
                        onValueChange = { transactionSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search type...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (transactionSearch.isNotEmpty()) {
                                IconButton(onClick = { transactionSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredTransactions, key = { it.transactionId ?: it.hashCode() }) { trans ->
                                ListItem(
                                    headlineContent = { Text(trans.transactionName ?: "", fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text(trans.fullname ?: "", style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.selectTransaction(trans)
                                        showTransactionDialog = false
                                        transactionSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (selectedTransaction != null) {
                    TextButton(onClick = { showTransactionDialog = false; transactionSearch = "" }) {
                        Text("Close")
                    }
                }
            }
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(48.dp)) },
            title = { Text("Physical Stock Saved!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
            text = { Text("Bill No: $successBillNo", textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        cartItems = emptyList()
                        actualQtyMap = emptyMap()
                        selectedLedger = null
                        remarks = ""
                        viewModel.loadDetails()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("New Entry") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSuccessDialog = false; onBack() }) { Text("Close") }
            }
        )
    }

    if (showLedgerDialog) {
        val filteredBySearch = remember(ledgers, ledgerSearch) {
            if (ledgerSearch.isBlank()) ledgers
            else ledgers.filter {
                it.ledger_name.contains(ledgerSearch, ignoreCase = true) ||
                it.place.contains(ledgerSearch, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showLedgerDialog = false; ledgerSearch = "" },
            title = { Text("Select Ledger") },
            text = {
                Column {
                    OutlinedTextField(
                        value = ledgerSearch,
                        onValueChange = { ledgerSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Ledger") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (ledgerSearch.isNotEmpty()) {
                                IconButton(onClick = { ledgerSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredBySearch, key = { it.ledger_id }) { ledger ->
                                val isSelected = selectedLedger?.ledger_id == ledger.ledger_id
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
                                        selectedLedger = ledger
                                        showLedgerDialog = false
                                        ledgerSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLedgerDialog = false; ledgerSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showItemDialog) {
        val filteredBySearch = remember(items, itemSearch) {
            if (itemSearch.isBlank()) items
            else items.filter {
                it.itemName?.contains(itemSearch, ignoreCase = true) == true ||
                it.itemCode?.contains(itemSearch, ignoreCase = true) == true
            }
        }
        AlertDialog(
            onDismissRequest = { showItemDialog = false; itemSearch = "" },
            title = { Text("Select Item") },
            text = {
                Column {
                    OutlinedTextField(
                        value = itemSearch,
                        onValueChange = { itemSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Item") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (itemSearch.isNotEmpty()) {
                                IconButton(onClick = { itemSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredBySearch, key = { it.itemId ?: it.hashCode() }) { item ->
                                val isSelected = cartItems.any { it.item.itemId == item.itemId } || selectedItem?.itemId == item.itemId
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            item.itemName ?: "",
                                            color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    supportingContent = {
                                        Column {
                                            Text(
                                                "${item.itemCode ?: ""} | Stock: ${item.stock ?: 0.0}",
                                                color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "₹${item.saleRate ?: 0.0}",
                                                color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "Added",
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedItem = item
                                        if (isBatchEnabled) viewModel.loadBatchesForItem(item.itemId ?: "")
                                        viewModel.loadMenuItemForSelection(item.itemId ?: "")
                                        showItemDialog = false
                                        itemSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showItemDialog = false; itemSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBatchDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            title = { Text("Select Batch") },
            text = {
                Box(modifier = Modifier.heightIn(max = 400.dp)) {
                    LazyColumn {
                        itemsIndexed(batchList) { _, batch ->
                            val isSelected = selectedBatch?.batch_id == batch.batch_id
                            ListItem(
                                headlineContent = {
                                    Text(
                                        batch.batch_number,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                supportingContent = { Text("Stock: ${batch.stock_qty}", style = MaterialTheme.typography.bodySmall) },
                                trailingContent = {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = PrimaryGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedBatch = batch
                                    showBatchDialog = false
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEditBillDialog) {
        CustomDialog(onDismissRequest = { showEditBillDialog = false }) {
            Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Select Physical Stock to Edit", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryGreen)
                    OutlinedTextField(
                        value = billSearch,
                        onValueChange = { billSearch = it },
                        placeholder = { Text("Search Bill No...") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                    LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        val uniqueBills = physicalStockList.distinctBy { it.member_id }.filter {
                            it.member_id.contains(billSearch, ignoreCase = true)
                        }
                        itemsIndexed(uniqueBills) { _, stock ->
                            ListItem(
                                headlineContent = { Text("Bill: ${stock.member_id}") },
                                supportingContent = { Text("Date: ${stock.physical_date} | Party: ${stock.party.ledger_name}") },
                                modifier = Modifier.clickable {
                                    showEditBillDialog = false
                                    navController.navigate("physical_stock_edit/${stock.member_id}")
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    if (showProductEntryDialog) {
        val qty = actualQty.text.toDoubleOrNull()?.toInt() ?: 0
        ProductEntryDialogs(
            itemName = selectedItem?.itemName ?: "",
            count = qty,
            onConfirm = { entries ->
                addItemToCart(entries)
                showProductEntryDialog = false
            },
            onDismiss = { showProductEntryDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Physical Stock", fontWeight = FontWeight.Bold)
                        if (selectedTransaction != null) {
                            Text(selectedTransaction?.transactionName ?: "", fontSize = 11.sp, color = Color.White.copy(0.8f))
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTransactionDialog = true }) {
                        Icon(Icons.Default.SettingsApplications, contentDescription = "Transaction Type", tint = Color.White)
                    }
                    IconButton(onClick = { 
                        viewModel.loadPhysicalStockList()
                        showEditBillDialog = true 
                    }) {
                        Icon(Icons.Default.EditNote, contentDescription = "Edit") }
                    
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
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(2.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Physical Stock Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            OutlinedCard(
                                                modifier = Modifier.fillMaxWidth().clickable { showLedgerDialog = true },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                            ) {
                                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                                                    Spacer(Modifier.width(8.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Row {
                                                            Text("Ledger", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            if (selectedLedger == null) {
                                                                Text(" *", color = Color.Red, fontSize = 10.sp)
                                                            }
                                                        }
                                                        Text(
                                                            selectedLedger?.ledger_name ?: "Tap to Select Ledger",
                                                            fontSize = 13.sp,
                                                            fontWeight = if (selectedLedger != null) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (selectedLedger == null) MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f) else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (selectedLedger != null && selectedLedger?.place?.isNotBlank() == true) {
                                                            Text(
                                                                selectedLedger?.place ?: "",
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
                                                }
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Show All", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Checkbox(
                                                checked = showAll,
                                                onCheckedChange = {
                                                    showAll = it
                                                    if (it) {
                                                        cartItems = emptyList()
                                                        showAllSearch = ""
                                                        showAllLimit = 50
                                                    }
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = PrimaryGreen)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!showAll) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    elevation = CardDefaults.cardElevation(2.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Add Item", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                        OutlinedCard(
                                            modifier = Modifier.fillMaxWidth().clickable { showItemDialog = true },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                                                Spacer(Modifier.width(8.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Row {
                                                        Text("Item", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        if (selectedItem == null) {
                                                            Text(" *", color = Color.Red, fontSize = 10.sp)
                                                        }
                                                    }
                                                    Text(
                                                        selectedItem?.itemName ?: "Tap to Select Item",
                                                        fontSize = 13.sp,
                                                        fontWeight = if (selectedItem != null) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (selectedItem == null) MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f) else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (selectedItem != null) {
                                                        Text(
                                                            "${selectedItem?.itemCode ?: ""} | Stock: ${selectedItem?.stock ?: 0.0}",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
                                            }
                                        }

                                        if (selectedItem != null) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (isBatchEnabled) {
                                                    Box(modifier = Modifier.weight(1.5f)) {
                                                        OutlinedCard(
                                                            modifier = Modifier.fillMaxWidth().clickable { showBatchDialog = true },
                                                            shape = RoundedCornerShape(8.dp),
                                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                                        ) {
                                                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                                Column(Modifier.weight(1f)) {
                                                                    Text("Batch", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                    Text(selectedBatch?.batch_number ?: "Select", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                }
                                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = TextFieldValue(String.format("%.2f",if(selectedBatch != null) selectedBatch?.stock_qty else selectedItem?.stock ?: 0.0)),
                                                    onValueChange = {},
                                                    label = { Text("Stock", fontSize = 10.sp) },
                                                    modifier = Modifier.weight(1f),
                                                    singleLine = true,
                                                    readOnly = true,
                                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                                    colors = OutlinedTextFieldDefaults.colors(disabledBorderColor = MaterialTheme.colorScheme.outline.copy(0.4f))
                                                )
                                                OutlinedTextField(
                                                    value = actualQty,
                                                    onValueChange = { new -> if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$"))) actualQty = new },
                                                    label = { Text("Actual", fontSize = 10.sp) },
                                                    modifier = Modifier.weight(1f),
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                                                )

                                                FilledIconButton(
                                                    onClick = { 
                                                        if (isProductEnabled && selectedMenuItemResp?.show_product == true) {
                                                            showProductEntryDialog = true
                                                        } else {
                                                            addItemToCart()
                                                        }
                                                    },
                                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = PrimaryGreen),
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (displayData.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (showAll && filteredDisplayData.size != displayData.size)
                                            "Items (${filteredDisplayData.size} of ${displayData.size})"
                                        else
                                            "Items (${displayData.size})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = PrimaryGreen
                                    )
                                    if (showAll && actualQtyMap.isNotEmpty()) {
                                        Text(
                                            "Counted: ${actualQtyMap.size}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = PrimaryGreen
                                        )
                                    }
                                }
                            }

                            if (showAll) {
                                item {
                                    OutlinedTextField(
                                        value = showAllSearch,
                                        onValueChange = { showAllSearch = it },
                                        placeholder = { Text("Search items by name, code, batch...", fontSize = 12.sp) },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryGreen, modifier = Modifier.size(18.dp)) },
                                        trailingIcon = {
                                            if (showAllSearch.isNotEmpty()) {
                                                IconButton(onClick = { showAllSearch = "" }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 12.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                            }

                            item {
                                fun updatePhysicalStockCell(index: Int, key: ItemTableColumnKey, rawValue: String) {
                                    val ci = visibleDisplayData.getOrNull(index) ?: return
                                    if (key == ItemTableColumnKey.ACTUAL) {
                                        val rowKey = "${ci.item.itemId}_${ci.batchNumber}"
                                        actualQtyMap = actualQtyMap + (rowKey to rawValue)
                                        if (!showAll && index < cartItems.size) {
                                            cartItems = cartItems.mapIndexed { i, c ->
                                                if (i == index) c.copy(actualQty = rawValue.toDoubleOrNull() ?: c.actualQty)
                                                else c
                                            }
                                        }
                                    } else if (key == ItemTableColumnKey.RATE) {
                                        val rateVal = rawValue.toDoubleOrNull() ?: ci.rate
                                        if (!showAll && index < cartItems.size) {
                                            cartItems = cartItems.mapIndexed { i, c ->
                                                if (i == index) c.copy(rate = rateVal) else c
                                            }
                                        }
                                    }
                                }

                                EditableConfiguredItemTableForForm(
                                    formName = "Physical Stock",
                                    editableKeys = remember(showAll) {
                                        if (showAll) {
                                            setOf(ItemTableColumnKey.ACTUAL)
                                        } else {
                                            setOf(ItemTableColumnKey.ACTUAL, ItemTableColumnKey.RATE)
                                        }
                                    },
                                    rows = remember(visibleDisplayData) {
                                        visibleDisplayData.mapIndexed { index, item ->
                                            itemTableValues(
                                                ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                                ItemTableColumnKey.ITEM_CODE to item.item.itemCode,
                                                ItemTableColumnKey.FULL_NAME to item.menuItemResponse.menu_item_name,
                                                ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                                ItemTableColumnKey.BATCH to item.batchNumber,
                                                ItemTableColumnKey.RATE to item.rate.toString(),
                                                ItemTableColumnKey.STOCK to item.stockQty.toString(),
                                                ItemTableColumnKey.ACTUAL to item.actualQty.toString(),
                                                ItemTableColumnKey.SALES to item.salesRate.toString(),
                                                ItemTableColumnKey.TAX to item.taxAmount.toString(),
                                                ItemTableColumnKey.AMOUNT to item.amount.toString()
                                            )
                                        }
                                    },
                                    onValueChange = ::updatePhysicalStockCell,
                                    onRemoveRow = if (!showAll) {
                                        { index ->
                                            cartItems = cartItems.toMutableList().also { if (index < it.size) it.removeAt(index) }
                                        }
                                    } else null
                                )

                                if (showAll && filteredDisplayData.size > visibleDisplayData.size) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        TextButton(
                                            onClick = { showAllLimit += 50 }
                                        ) {
                                            Text(
                                                "Showing ${visibleDisplayData.size} of ${filteredDisplayData.size}. Load more…",
                                                fontSize = 12.sp,
                                                color = PrimaryGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(2.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    HorizontalDivider()
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Items", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${displayData.count { it.actualQty > 0 || actualQtyMap.containsKey("${it.item.itemId}_${it.batchNumber}") }}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Actual Qty", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(String.format("%.2f", displayData.sumOf { it.actualQty }), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Amount", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("₹${String.format("%.2f", displayData.sumOf { it.amount })}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Tax", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("₹${String.format("%.2f", displayData.sumOf { it.taxAmount })}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth().background(PrimaryGreen.copy(alpha = 0.08f)).padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Net Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("₹${String.format("%.2f", displayData.sumOf { it.amount + it.taxAmount })}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryGreen)
                                    }
                                }
                            }
                        }
                        
                        item {
                            transactionEditorData?.let { editorData ->
                                TransactionSettingsPickerCard(
                                    settings = editorData.settings,
                                    values = editorData.values,
                                    onValueChange = { id, value -> viewModel.updateTransactionSetting(id, value) },
                                    tableItems = items.mapNotNull { item ->
                                        val id = item.itemId ?: return@mapNotNull null
                                        val name = item.itemName ?: return@mapNotNull null
                                        id to name
                                    }
                                )
                            }
                        }

                        item{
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

                        item {
                            val isSaving = saveState is PhysicalStockViewModel.SaveState.Saving
                            Button(
                                onClick = {
                                    if ( selectedLedger == null) {
                                        Toast.makeText(context, "Please select a ledger or enable Show All", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val finalCart = if (showAll) displayData.filter { it.actualQty > 0 || actualQtyMap.containsKey("${it.item.itemId}_${it.batchNumber}") } else cartItems
                                    if (finalCart.isEmpty()) {
                                        Toast.makeText(context, "Please add at least one item", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    viewModel.savePhysicalStock(ledger = selectedLedger, cartItems = finalCart, remarks = remarks)
                                },
                                enabled = !isSaving,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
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
    }
}
