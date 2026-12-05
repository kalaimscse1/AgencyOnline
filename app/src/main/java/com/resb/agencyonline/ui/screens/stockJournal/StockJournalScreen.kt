package com.resb.agencyonline.ui.screens.stockJournal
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
import com.resb.agencyonline.ui.components.ProductEntryDialogs
import com.resb.agencyonline.ui.components.PurchaseTotalRow
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.stockJournal.StockJournalViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockJournalScreen(
    viewModel: StockJournalViewModel = hiltViewModel(),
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
    val menuItemResp by viewModel.selectedMenuItemResponse.collectAsState()
    val journalList by viewModel.journalList.collectAsState()
    val transactionEditorData by viewModel.transactionEditorData.collectAsState()
    val availableTransactions by viewModel.availableTransactions.collectAsState()
    val selectedTransaction by viewModel.selectedTransaction.collectAsState()

    val items = viewModel.itemMasters.collectAsState().value
    val godowns = viewModel.godowns.collectAsState().value

    // Header state
    var fromGodown by remember { mutableStateOf<TblGodown?>(null) }
    var toGodown by remember { mutableStateOf<TblGodown?>(null) }
    var remarks by remember { mutableStateOf("") }

    // Item entry state
    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
    var selectedMenuItemResp by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var selectedBatch by remember { mutableStateOf<TblBatchResponse?>(null) }
    var boxQty by remember { mutableStateOf(TextFieldValue("0")) }
    var nosQty by remember { mutableStateOf(TextFieldValue("0")) }

    // Cart
    var cartItems by remember { mutableStateOf<List<StockJournalCartItem>>(emptyList()) }

    // Dialog flags
    var showFromGodownDialog by remember { mutableStateOf(false) }
    var showToGodownDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showJournalListDialog by remember { mutableStateOf(false) }
    var showTransactionDialog by remember { mutableStateOf(false) }
    var transactionSearch by remember { mutableStateOf("") }
    var showProductEntryDialog by remember { mutableStateOf(false) }
    var successBillNo by remember { mutableStateOf("") }

    var godownSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }
    var journalSearch by remember { mutableStateOf("") }

    // Scroll state for the items table
    val tableScrollState = rememberScrollState()

    // Sync menu item response from VM
    LaunchedEffect(menuItemResp) { selectedMenuItemResp = menuItemResp }
    LaunchedEffect(availableTransactions, selectedTransaction) {
        if (selectedTransaction == null && availableTransactions.size > 1) {
            showTransactionDialog = true
        }
    }
    // Handle save result
    LaunchedEffect(saveState) {
        when (val s = saveState) {
            is StockJournalViewModel.SaveState.Success -> {
                successBillNo = s.billNo
                if (s.billNo != "DELETED") {
                    showSuccessDialog = true
                } else {
                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                }
                viewModel.resetSaveState()
            }
            is StockJournalViewModel.SaveState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                viewModel.resetSaveState()
            }
            else -> {}
        }
    }

    fun addItemToCart(productEntries: List<ProductEntry> = emptyList()) {
        val item = selectedItem
        if (item == null) {
            Toast.makeText(context, "Please select an item", Toast.LENGTH_SHORT).show()
            return
        }

        val menu = selectedMenuItemResp ?: TblMenuItemResponse(
            menu_item_id = item.itemId ?: "",
            menu_item_code = item.itemCode ?: "",
            menu_item_name = item.itemName ?: "",
            menu_item_name_tamil = "",
            menu_id = "",
            menu_name = "",
            item_cat_id = item.category ?: "",
            item_cat_name = "",
            image = "",
            rate = selectedBatch?.purchase_rate ?: item.mrp ?: 0.0,
            ac_rate = 0.0,
            parcel_rate = 0.0,
            parcel_charge = 0.0,
            tax_id = "1",
            tax_name = "",
            tax_percentage = "0",
            kitchen_cat_id = 0L,
            kitchen_cat_name = "",
            is_available = "YES",
            preparation_time = 0L,
            is_favourite = false,
            stock_maintain = "YES",
            rate_lock = "NO",
            unit_id = "1",
            unit_name = item.pkg ?: "PCS",
            min_stock = 0L,
            hsn_code = "",
            order_by = 0L,
            is_inventory = 1L,
            is_raw = "NO",
            cess_per = "0",
            cess_specific = 0.0,
            is_active = 1L,
            show_product = false,
            expiry_lock = false,
            mrp_rate = item.mrp ?: 0.0,
            item_specification = item.itemName?:"",
            food_cost = 0.0,
            weight = 0.0,
            purchase_rate = 0.0,
            discount = "",
            location = ""
        )

        val batchNo = if (!isBatchEnabled) "" else selectedBatch?.batch_number ?: ""
        if (isBatchEnabled && batchNo.isBlank()) {
            Toast.makeText(context, "Please select a batch", Toast.LENGTH_SHORT).show()
            return
        }
        val box = boxQty.text.toDoubleOrNull() ?: 0.0
        val nos = nosQty.text.toDoubleOrNull() ?: 0.0
        val totalQty = nos + box
        if (totalQty <= 0) {
            Toast.makeText(context, "Enter a valid quantity", Toast.LENGTH_SHORT).show()
            return
        }
        val rate = selectedBatch?.purchase_rate ?: item.mrp ?: 0.0
        val amount = totalQty * rate

        cartItems = cartItems + StockJournalCartItem(
            item = item,
            menuItemResponse = menu,
            batchNumber = batchNo,
            boxQty = box,
            nos = nos,
            totalQty = totalQty,
            rate = rate,
            amount = amount,
            productEntries = productEntries
        )

        selectedItem = null
        selectedMenuItemResp = null
        viewModel.clearSelectedMenuItem()
        selectedBatch = null
        boxQty = TextFieldValue("0")
        nosQty = TextFieldValue("0")
    }

    // ── Success Dialog ──────────────────────────────────────────────────────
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
                Text("Stock Journal Saved!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            },
            text = { Text("Bill No: $successBillNo", textAlign = TextAlign.Center) },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        cartItems = emptyList()
                        fromGodown = null
                        toGodown = null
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

    // ── Transaction Type Dialog ─────────────────────────────────────────────
    if (showTransactionDialog) {
        val filteredTransactions = remember(availableTransactions, transactionSearch) {
            if (transactionSearch.isBlank()) availableTransactions
            else availableTransactions.filter {
                it.transactionName?.contains(transactionSearch, ignoreCase = true) == true
            }
        }
        AlertDialog(
            onDismissRequest = { showTransactionDialog = false; transactionSearch = "" },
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
                TextButton(onClick = { showTransactionDialog = false; transactionSearch = "" }) {
                    Text("Close")
                }
            }
        )
    }

    // ── From / To Godown Dialogs ────────────────────────────────────────────
    if (showFromGodownDialog || showToGodownDialog) {
        val isFrom = showFromGodownDialog
        val filteredGodowns = remember(godowns, godownSearch) {
            if (godownSearch.isBlank()) godowns
            else godowns.filter {
                it.godown_name.contains(godownSearch, ignoreCase = true) ||
                it.full_name.contains(godownSearch, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showFromGodownDialog = false; showToGodownDialog = false; godownSearch = "" },
            title = { Text(if (isFrom) "Select From Godown" else "Select To Godown") },
            text = {
                Column {
                    OutlinedTextField(
                        value = godownSearch,
                        onValueChange = { godownSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search godown...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (godownSearch.isNotEmpty()) {
                                IconButton(onClick = { godownSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredGodowns, key = { it.godown_id }) { godown ->
                                ListItem(
                                    headlineContent = { Text(godown.godown_name, fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text(godown.full_name, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (isFrom) fromGodown = godown else toGodown = godown
                                        showFromGodownDialog = false
                                        showToGodownDialog = false
                                        godownSearch = ""
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFromGodownDialog = false; showToGodownDialog = false; godownSearch = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    // ── Item Dialog ─────────────────────────────────────────────────────────
    if (showItemDialog) {
        val filteredItems = remember(items, itemSearch) {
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
                            items(filteredItems, key = { it.itemId ?: it.hashCode() }) { item ->
                                val isSelected = cartItems.any { it.item.itemId == item.itemId }
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            item.itemName ?: "",
                                            color = if (isSelected) PrimaryGreen else Color.Black,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            "${item.itemCode ?: ""} | Stock: ${item.stock ?: 0.0}",
                                            color = if (isSelected) PrimaryGreen else Color.Black
                                        )
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "₹${item.mrp ?: item.saleRate ?: 0.0}",
                                                color = if (isSelected) PrimaryGreen else Color.Black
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

    // ── Batch Dialog ────────────────────────────────────────────────────────
    if (showBatchDialog) {
        PurchaseBatchDialog(
            batches = batchList,
            onSelectExisting = { batch -> selectedBatch = batch; showBatchDialog = false },
            onNewBatch = { showBatchDialog = false },
            onDismiss = { showBatchDialog = false }
        )
    }

    // ── Journal List Dialog ──────────────────────────────────────────────────
    if (showJournalListDialog) {
        CustomDialog(onDismissRequest = { showJournalListDialog = false }) {
            Card(shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(8.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Select Journal to Edit", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryGreen)
                    OutlinedTextField(
                        value = journalSearch,
                        onValueChange = { journalSearch = it },
                        placeholder = { Text("Search Bill No...") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                    LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        val filtered = journalList.filter {
                            it.member_id.contains(journalSearch, ignoreCase = true)
                        }
                        itemsIndexed(filtered) { _, journal ->
                            ListItem(
                                headlineContent = { Text("Bill: ${journal.member_id}") },
                                supportingContent = { Text("Date: ${journal.voucher_date} | Amt: ₹${journal.debit}") },
                                modifier = Modifier.clickable {
                                    showJournalListDialog = false
                                    navController.navigate("stock_journal_edit/${journal.member_id}")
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
        val qty = (nosQty.text.toDoubleOrNull() ?: 0.0) + (boxQty.text.toDoubleOrNull() ?: 0.0)
        ProductEntryDialogs(
            itemName = selectedItem?.itemName ?: "",
            count = qty.toInt(),
            onConfirm = { entries ->
                addItemToCart(entries)
                showProductEntryDialog = false
            },
            onDismiss = { showProductEntryDialog = false }
        )
    }

    // ── Main Scaffold ───────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stock Journal", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTransactionDialog = true }) { Icon(Icons.Default.SettingsApplications, contentDescription = "Type", tint = SurfaceLight) }
                    IconButton(onClick = { 
                        navController.navigate("stock_journal_list")
                    }) {
                        Icon(Icons.Default.EditNote, contentDescription = "Edit")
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
            is StockJournalViewModel.UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }
            is StockJournalViewModel.UiState.Error -> {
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
            is StockJournalViewModel.UiState.Success -> {
                Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        // ── Transfer Details ───────────────────────────────
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
//                                Text(
//                                    "Transfer Details",
//                                    fontWeight = FontWeight.SemiBold,
//                                    fontSize = 14.sp,
//                                    color = PrimaryGreen
//                                )
//
//                                if (availableTransactions.isNotEmpty()) {
//                                    PurchaseDropdownField(
//                                        label = "Transaction Type",
//                                        value = selectedTransaction?.transactionName ?: "Select Transaction",
//                                        placeholder = "Select Transaction",
//                                        onClick = { showTransactionDialog = true },
//                                        icon = Icons.Default.ReceiptLong
//                                    )
//                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // From godown
                                    Box(modifier = Modifier.weight(1f)) {
                                        PurchaseDropdownField(
                                            label = "From",
                                            value = fromGodown?.godown_name ?: "",
                                            placeholder = "Select From",
                                            onClick = { showFromGodownDialog = true },
                                            icon = Icons.Default.Warehouse
                                        )
                                    }
                                    // Arrow
                                    Icon(
                                        Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        tint = PrimaryGreen,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.CenterVertically)
                                    )
                                    // To godown
                                    Box(modifier = Modifier.weight(1f)) {
                                        PurchaseDropdownField(
                                            label = "To",
                                            value = toGodown?.godown_name ?: "",
                                            placeholder = "Select To",
                                            onClick = { showToGodownDialog = true },
                                            icon = Icons.Default.Warehouse
                                        )
                                    }
                                }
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

                                // Item picker
                                PurchaseDropdownField(
                                    label = "Select Item",
                                    value = selectedItem?.itemName ?: "",
                                    placeholder = "Select Item",
                                    onClick = { showItemDialog = true },
                                    icon = Icons.Default.Inventory2
                                )

                                if (selectedItem != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Batch
                                        if (isBatchEnabled) {
                                            OutlinedCard(
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .clickable { showBatchDialog = true },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            "Batch",
                                                            fontSize = 9.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            selectedBatch?.batch_number ?: "Select",
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = if (selectedBatch == null)
                                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f)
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

                                        // Box qty
                                        OutlinedTextField(
                                            value = boxQty,
                                            onValueChange = { new ->
                                                if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$")))
                                                    boxQty = new
                                            },
                                            label = { Text("Box", fontSize = 10.sp) },
                                            modifier = Modifier.weight(0.8f),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PrimaryGreen,
                                                focusedLabelColor = PrimaryGreen
                                            )
                                        )

                                        // Nos qty
                                        OutlinedTextField(
                                            value = nosQty,
                                            onValueChange = { new ->
                                                if (new.text.isEmpty() || new.text.matches(Regex("^\\d*\\.?\\d*$")))
                                                    nosQty = new
                                            },
                                            label = { Text("Nos", fontSize = 10.sp) },
                                            modifier = Modifier.weight(0.8f),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.End),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PrimaryGreen,
                                                focusedLabelColor = PrimaryGreen
                                            )
                                        )

                                        // Add button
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

                                    // Rate preview
                                    val rate = selectedBatch?.purchase_rate ?: selectedItem?.mrp ?: 0.0
                                    Text(
                                        "Rate: ₹${String.format("%.2f", rate)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // ── Items Table ────────────────────────────────────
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
                                    ConfiguredItemTableForForm(
                                        formName = "Stock Journal",
                                        rows = cartItems.mapIndexed { index, item ->
                                            itemTableValues(
                                                ItemTableColumnKey.SERIAL to (index + 1).toString(),
                                                ItemTableColumnKey.ITEM_CODE to item.item.itemCode,
                                                ItemTableColumnKey.ITEM_NAME to item.item.itemName,
                                                ItemTableColumnKey.UNIT to item.menuItemResponse.unit_name,
                                                ItemTableColumnKey.BATCH to item.batchNumber,
                                                ItemTableColumnKey.RATE to item.rate.toString(),
                                                ItemTableColumnKey.BOX to item.boxQty.toString(),
                                                ItemTableColumnKey.NOS to item.nos.toString(),
                                                ItemTableColumnKey.QUANTITY to item.totalQty.toString(),
                                                ItemTableColumnKey.AMOUNT to item.amount.toString()
                                            )
                                        }
                                    )
                                    Spacer(Modifier.height(8.dp))

                                    // Scrollable table section
                                    Column(modifier = Modifier.fillMaxWidth().horizontalScroll(tableScrollState)) {
                                        // Header
                                        Row(
                                            modifier = Modifier
                                                .width(600.dp) // Set fixed width for scrollable content
                                                .background(PrimaryGreen.copy(alpha = 0.1f))
                                                .padding(horizontal = 4.dp, vertical = 5.dp)
                                        ) {
                                            Text("#", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(25.dp))
                                            Text("Item Name", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(180.dp))
                                            Text("Unit", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(60.dp))
                                            if (isBatchEnabled) Text("Batch", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(100.dp))
                                            Text("Rate", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                            Text("Box", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(50.dp), textAlign = TextAlign.End)
                                            Text("Nos", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(50.dp), textAlign = TextAlign.End)
                                            Text("Amt", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
                                            Spacer(Modifier.width(40.dp))
                                        }

                                        // Rows
                                        cartItems.forEachIndexed { index, ci ->
                                            Row(
                                                modifier = Modifier
                                                    .width(600.dp)
                                                    .padding(horizontal = 4.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${index + 1}", fontSize = 10.sp, modifier = Modifier.width(25.dp))
                                                Text(
                                                    ci.item.itemName ?: "",
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.width(180.dp),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    ci.item.pkg ?: "",
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.width(60.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isBatchEnabled) Text(
                                                    ci.batchNumber,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.width(100.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    String.format("%.2f", ci.rate),
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.width(70.dp),
                                                    textAlign = TextAlign.End
                                                )
                                                Text(
                                                    String.format("%.0f", ci.boxQty),
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.width(50.dp),
                                                    textAlign = TextAlign.End
                                                )
                                                Text(
                                                    String.format("%.0f", ci.nos),
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.width(50.dp),
                                                    textAlign = TextAlign.End
                                                )
                                                Text(
                                                    String.format("%.2f", ci.amount),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.width(80.dp),
                                                    textAlign = TextAlign.End
                                                )
                                                IconButton(
                                                    onClick = {
                                                        cartItems = cartItems.toMutableList().also { it.removeAt(index) }
                                                    },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "Remove",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                            if (index < cartItems.size - 1) HorizontalDivider(thickness = 0.5.dp)
                                        }
                                    }
                                }
                            }

                            // ── Summary ────────────────────────────────────
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(2.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Summary", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryGreen)
                                    HorizontalDivider()
                                    PurchaseTotalRow("Total Items", "${cartItems.size}")
                                    PurchaseTotalRow("Total Qty", String.format("%.2f", cartItems.sumOf { it.totalQty }))
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(PrimaryGreen.copy(alpha = 0.08f))
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Total Amount", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(
                                            "₹${String.format("%.2f", cartItems.sumOf { it.amount })}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = PrimaryGreen
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(12.dp)) {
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

//                        // ── Remarks ────────────────────────────────────────
//                        OutlinedTextField(
//                            value = remarks,
//                            onValueChange = { remarks = it },
//                            label = { Text("Remarks") },
//                            modifier = Modifier.fillMaxWidth(),
//                            singleLine = false,
//                            minLines = 2,
//                            textStyle = TextStyle(fontSize = 13.sp),
//                            colors = OutlinedTextFieldDefaults.colors(
//                                focusedBorderColor = PrimaryGreen,
//                                focusedLabelColor = PrimaryGreen
//                            )
//                        )
                    }

                    // ── Save Button ────────────────────────────────────────
                    val isSaving = saveState is StockJournalViewModel.SaveState.Saving
                    Button(
                        onClick = {
                            if (fromGodown == null) {
                                Toast.makeText(context, "Please select From Godown", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (toGodown == null) {
                                Toast.makeText(context, "Please select To Godown", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (fromGodown?.godown_id == toGodown?.godown_id) {
                                Toast.makeText(context, "From and To godown cannot be the same", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (cartItems.isEmpty()) {
                                Toast.makeText(context, "Please add at least one item", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.saveStockJournal(
                                fromGodown = fromGodown!!,
                                toGodown = toGodown!!,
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
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Saving...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PurchaseDropdownField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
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
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
        }
    }
}

@Composable
fun PurchaseNumField(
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
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
    )
}

@Composable
fun PurchaseSelectionDialog(
    title: String,
    searchHint: String,
    searchValue: String,
    onSearchChange: (String) -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    CustomDialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 12.dp),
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
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                )
                LazyColumn(Modifier.weight(1f)) { item { content() } }
            }
        }
    }
}

@Composable
fun PurchaseBatchDialog(
    batches: List<TblBatchResponse>,
    onSelectExisting: (TblBatchResponse) -> Unit,
    onNewBatch: () -> Unit,
    onDismiss: () -> Unit
) {
    CustomDialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Batch", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().padding(12.dp).clickable { onNewBatch() },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PrimaryGreen)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AddBox, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create New Batch", fontWeight = FontWeight.SemiBold, color = PrimaryGreen)
                    }
                }
                if (batches.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No existing batches.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    Text("Existing Batches", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(Modifier.weight(1f)) {
                        itemsIndexed(batches) { _, batch ->
                            Column(modifier = Modifier.fillMaxWidth().clickable { onSelectExisting(batch) }.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(batch.batch_number, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                    Text("Stock: ${batch.stock_qty}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text("MRP: ₹${batch.mrp_rate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Buy: ₹${batch.purchase_rate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (batch.expiry_date.isNotBlank()) Text("Exp: ${batch.expiry_date}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
