package com.resb.agencyonline.ui.screens.order

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.TransactionSettingsCard
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SuccessGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.theme.grey
import com.resb.agencyonline.ui.viewModel.order.SaleOrderViewModel
import com.resb.agencyonline.ui.viewModel.order.SalesOrderItem
import com.resb.agencyonline.util.toSafeDouble
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class ReceiptItemState(
    val item: InvItemMaster,
    initialBoxQty: Int,
    initialQty: Int,
    initialRate: Double,
    initialMrp: Double = 0.0,
    initialDiscount: Double = 0.0
) {
    var boxQty by mutableStateOf(TextFieldValue(initialBoxQty.toString()))
    var qty by mutableStateOf(TextFieldValue(initialQty.toString()))
    var rate by mutableStateOf(TextFieldValue(initialRate.toString()))
    var mrp by mutableStateOf(TextFieldValue(initialMrp.toString()))
    var itemDiscount by mutableStateOf(TextFieldValue(initialDiscount.toString()))
}

fun getEffectiveRate(item: InvItemMaster, ledger: InvLedgerMaster?): Double {
    val ledgerRateType = ledger?.rateType ?: ""
    if (ledgerRateType.isEmpty()) return item.saleRate ?: 0.0

    // 1. Try to find a matching scheme rate by name (Case-insensitive)
    val schemeRateByName = item.schemeRates?.find { 
        it.schemeName.equals(ledgerRateType, ignoreCase = true) 
    }?.rate
    
    if (schemeRateByName != null) return schemeRateByName

    // 2. Try to match by schemeId if the rateType is numeric
    val rateId = ledgerRateType.toIntOrNull()
    if (rateId != null) {
        val schemeRateById = item.schemeRates?.find { it.schemeId == rateId }?.rate
        if (schemeRateById != null) return schemeRateById
    }
    
    return item.saleRate ?: 0.0
}

fun calculateRowAmount(
    boxQty: String,
    unitQty: String,
    rate: String,
    unitConversion: String?,
    discount: String = "0"
): Double {
    val bQ = boxQty.toDoubleOrNull() ?: 0.0
    val uQ = unitQty.toDoubleOrNull() ?: 0.0
    val r = rate.toDoubleOrNull() ?: 0.0
    val d = discount.toDoubleOrNull() ?: 0.0
    val conv = unitConversion?.toDoubleOrNull() ?: 1.0
    val unitRate = if (conv > 0) r / conv else r
    return ((bQ * r) + (uQ * unitRate)) - d
}

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReceiptScreen(
    viewModel: SaleOrderViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onBack: () -> Unit,
    navController: NavHostController,
    sessionManager: SessionManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val allLedgers by viewModel.ledgerMasters.collectAsState()
    val allItems by viewModel.itemMasters.collectAsState()
    val areas by viewModel.distinctPlaces.collectAsState()
    val categories by viewModel.distinctCategories.collectAsState()
    val generalSettings by viewModel.generalSettings.collectAsState()
    val transactionSettings by viewModel.transactionSettings.collectAsState()
    val transactionValues by viewModel.transactionValues.collectAsState()
    val extraCharges by viewModel.extraCharges.collectAsState()

    // Read batch setting from session inventory settings each recomposition so it stays current
    val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false

    // Assuming default true if settings not present in GeneralSettings model
    val isBoxEnabled = true 
    val isQtyEnabled = true
    val isRateLock = true

    var selectedArea by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filteredLedgers = remember(allLedgers, selectedArea) {
        if (selectedArea == null) allLedgers else allLedgers.filter { it.area == selectedArea }
    }

    val filteredItems = remember(allItems, selectedCategory) {
        val baseList =
            if (selectedCategory == null) allItems else allItems.filter { it.category == selectedCategory }
        baseList.filter { (it.stock ?: 0.0) > 0.0 }
    }

    var selectedLedger by remember { mutableStateOf<InvLedgerMaster?>(null) }
    var selectedItem by remember { mutableStateOf<InvItemMaster?>(null) }
    var boxQuantity by remember { mutableStateOf(TextFieldValue("")) }
    var quantity by remember { mutableStateOf(TextFieldValue("")) }
    var itemDiscountInput by remember { mutableStateOf(TextFieldValue("")) }
    var overallDiscount by remember { mutableStateOf(TextFieldValue("")) }

    val receiptItems = remember { mutableStateListOf<ReceiptItemState>() }
    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()
    val itemsVerticalScrollState = rememberScrollState()

    var showLedgerDialog by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showAreaDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showBackDialog by remember { mutableStateOf(false) }
    var showDuplicateItemDialog by remember { mutableStateOf(false) }
    var showEmptyQtyDialog by remember { mutableStateOf(false) }

    // Search queries
    var areaSearchQuery by remember { mutableStateOf("") }
    var ledgerSearchQuery by remember { mutableStateOf("") }
    var categorySearchQuery by remember { mutableStateOf("") }
    var itemSearchQuery by remember { mutableStateOf("") }

    // Handle Hardware Back Press
    BackHandler {
        if (receiptItems.isNotEmpty()) {
            showBackDialog = true
        } else {
            onBack()
        }
    }

    // Update existing items if ledger (and thus rateType) changes
    LaunchedEffect(selectedLedger) {
        receiptItems.forEach { entry ->
            entry.rate = TextFieldValue(getEffectiveRate(entry.item, selectedLedger).toString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Order", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { 
                        if (receiptItems.isNotEmpty()) {
                            showBackDialog = true
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SurfaceLight)
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate("sales_list") }) { Icon(Icons.Default.EditNote, contentDescription = "Edit", tint = SurfaceLight) }
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)) {
            
            when (val state = uiState) {
                is SaleOrderViewModel.UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryGreen)
                    }
                }
                is SaleOrderViewModel.UiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Error, contentDescription = "Error", tint = Color.Red, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(state.message, textAlign = TextAlign.Center, color = Color.Gray)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { viewModel.loadDetails() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) {
                            Text("Retry")
                        }
                    }
                }
                is SaleOrderViewModel.UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState
                    ) {
                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Filters Row
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedCard(
                                        onClick = { showAreaDialog = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.padding(12.dp)) {
                                            Text(selectedArea ?: "All Areas", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Ledger (Customer) Selection
                                OutlinedCard(
                                    onClick = { showLedgerDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row {
                                                Text("Customer ", style = MaterialTheme.typography.labelMedium)
                                                Text("*", color = Color.Red, style = MaterialTheme.typography.labelMedium)
                                            }
                                            Text(
                                                selectedLedger?.ledgerName ?: "Tap to Select Customer",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (selectedLedger != null) {
                                                Text(
                                                    "Rate Type: ${selectedLedger?.rateType ?: "Default"}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    "Outstanding: ${selectedLedger?.outstanding ?: "0.00"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.Red
                                                )
                                            }
                                        }
                                        if (selectedLedger != null) {
                                            Text(selectedLedger?.place ?: "", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedCard(
                                        onClick = { showCategoryDialog = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.padding(12.dp)) {
                                            Text(selectedCategory ?: "All Categories", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Item Selection and Quantity
                                        OutlinedButton(
                                            onClick = {
                                                if (selectedLedger == null) {
                                                    Toast.makeText(
                                                        context,
                                                        "Select ledger before select item",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    showItemDialog = true
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(60.dp),
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Row {
                                                Text(selectedItem?.itemName ?: "Select Item")
                                                if (selectedItem == null) {
                                                    Text(" *", color = Color.Red)
                                                }
                                            }
                                        }

                                Spacer(modifier = Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    if (isBoxEnabled) {
                                        OutlinedTextField(
                                            value = boxQuantity,
                                            onValueChange = { boxQuantity = it },
                                            label = { Text("Box") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .weight(1f)
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        scope.launch {
                                                            delay(50)
                                                            boxQuantity = boxQuantity.copy(selection = TextRange(0, boxQuantity.text.length))
                                                        }
                                                    }
                                                },
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    if (isQtyEnabled) {
                                        OutlinedTextField(
                                            value = quantity,
                                            onValueChange = { quantity = it },
                                            label = { Text("Qty") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .weight(1f)
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        scope.launch {
                                                            delay(50)
                                                            quantity = quantity.copy(selection = TextRange(0, quantity.text.length))
                                                        }
                                                    }
                                                },
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                    }
                                    
                                    OutlinedTextField(
                                        value = itemDiscountInput,
                                        onValueChange = { itemDiscountInput = it },
                                        label = { Text("Disc") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    scope.launch {
                                                        delay(50)
                                                        itemDiscountInput = itemDiscountInput.copy(selection = TextRange(0, itemDiscountInput.text.length))
                                                    }
                                                }
                                            },
                                        singleLine = true
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))

                                    IconButton(
                                        onClick = {
                                            if (selectedLedger == null) {
                                                Toast.makeText(context, "Select ledger before select item", Toast.LENGTH_SHORT).show()
                                                return@IconButton
                                            }
                                            val bQ = if (isBoxEnabled) (boxQuantity.text.toIntOrNull() ?: 0) else 0
                                            val q = if (isQtyEnabled) (quantity.text.toIntOrNull() ?: 0) else (if (!isBoxEnabled) 1 else 0)
                                            val disc = itemDiscountInput.text.toDoubleOrNull() ?: 0.0

                                            if (boxQuantity.text == "" && quantity.text == "") {
                                                showEmptyQtyDialog = true
                                                return@IconButton
                                            }
                                            if (selectedItem == null) {
                                                Toast.makeText(context, "Please select an item", Toast.LENGTH_SHORT).show()
                                                return@IconButton
                                            }
                                            
                                            val existingItem = receiptItems.find { it.item.itemId == selectedItem?.itemId }
                                            if (existingItem != null) {
                                                showDuplicateItemDialog = true
                                            } else {
                                                selectedItem?.let { item ->
                                                    val effectiveRate = getEffectiveRate(item, selectedLedger)
                                                    // Use batchMrp only if batch is enabled; otherwise fall back to item mrp
                                                    val mrpForItem = if (isBatchEnabled) (item.batchMrp ?: item.mrp ?: 0.0) else (item.mrp ?: 0.0)
                                                    receiptItems.add(ReceiptItemState(item, bQ, q, effectiveRate, mrpForItem, disc))
                                                    selectedItem = null
                                                    boxQuantity = TextFieldValue("")
                                                    quantity = TextFieldValue("")
                                                    itemDiscountInput = TextFieldValue("")
                                                    scope.launch {
                                                        if (receiptItems.isNotEmpty()) {
                                                            itemsVerticalScrollState.animateScrollTo(itemsVerticalScrollState.maxValue)
                                                        }
                                                    }
                                                    // Open Item Selection Dialog again
                                                    showItemDialog = true
                                                }
                                            }
                                        },
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add Item", tint = SuccessGreen)
                                    }
                                }
                            }
                        }

                        // Table Header
                        item {
                            Surface(
                                color = grey,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(horizontalScrollState)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Item Name", modifier = Modifier.width(150.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                    if (isBoxEnabled) {
                                        Text("Box", modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center)
                                    }
                                    if (isQtyEnabled) {
                                        Text("Qty", modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center)
                                    }
                                    Text("Rate", modifier = Modifier.width(80.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center)
                                    Text("Disc", modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center)
                                    Text("Amount", modifier = Modifier.width(90.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.End)
                                    Spacer(modifier = Modifier.width(48.dp))
                                }
                            }
                        }

                        // Table Items
                        item {
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 250.dp)
                            ) {
                                Column(modifier = Modifier.verticalScroll(itemsVerticalScrollState)) {
                                    receiptItems.forEach { entry ->
                                        val item = entry.item
                                        val amount = calculateRowAmount(
                                            if (isBoxEnabled) entry.boxQty.text else "0",
                                            if (isQtyEnabled) entry.qty.text else (if (!isBoxEnabled) entry.qty.text else "0"),
                                            entry.rate.text,
                                            item.unitConversion,
                                            entry.itemDiscount.text
                                        )

                                        Column {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(horizontalScrollState)
                                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    item.itemName ?: "",
                                                    modifier = Modifier.width(150.dp),
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                if (isBoxEnabled) {
                                                    TextField(
                                                        value = entry.boxQty,
                                                        onValueChange = { entry.boxQty = it },
                                                        modifier = Modifier
                                                            .width(60.dp)
                                                            .padding(horizontal = 1.dp)
                                                            .onFocusChanged { focusState ->
                                                                if (focusState.isFocused) {
                                                                    scope.launch {
                                                                        delay(50)
                                                                        entry.boxQty = entry.boxQty.copy(selection = TextRange(0, entry.boxQty.text.length))
                                                                    }
                                                                }
                                                            },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.Center),
                                                        singleLine = true,
                                                        colors = TextFieldDefaults.colors(
                                                            unfocusedContainerColor = Color.Transparent,
                                                            focusedContainerColor = Color.Transparent,
                                                            unfocusedIndicatorColor = Color.Transparent,
                                                            focusedIndicatorColor = Color.Transparent
                                                        )
                                                    )
                                                }

                                                if (isQtyEnabled) {
                                                    TextField(
                                                        value = entry.qty,
                                                        onValueChange = { entry.qty = it },
                                                        modifier = Modifier
                                                            .width(60.dp)
                                                            .padding(horizontal = 1.dp)
                                                            .onFocusChanged { focusState ->
                                                                if (focusState.isFocused) {
                                                                    scope.launch {
                                                                        delay(50)
                                                                        entry.qty = entry.qty.copy(selection = TextRange(0, entry.qty.text.length))
                                                                    }
                                                                }
                                                            },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.Center),
                                                        singleLine = true,
                                                        colors = TextFieldDefaults.colors(
                                                            unfocusedContainerColor = Color.Transparent,
                                                            focusedContainerColor = Color.Transparent,
                                                            unfocusedIndicatorColor = Color.Transparent,
                                                            focusedIndicatorColor = Color.Transparent
                                                        )
                                                    )
                                                }

                                                TextField(
                                                    value = entry.rate,
                                                    onValueChange = { entry.rate = it },
                                                    enabled = isRateLock,
                                                    modifier = Modifier
                                                        .width(80.dp)
                                                        .padding(horizontal = 1.dp)
                                                        .onFocusChanged { focusState ->
                                                            if (focusState.isFocused) {
                                                                scope.launch {
                                                                    delay(50)
                                                                    entry.rate = entry.rate.copy(selection = TextRange(0, entry.rate.text.length))
                                                                }
                                                            }
                                                        },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.Center),
                                                    singleLine = true,
                                                    colors = TextFieldDefaults.colors(
                                                        unfocusedContainerColor = Color.Transparent,
                                                        focusedContainerColor = Color.Transparent,
                                                        unfocusedIndicatorColor = Color.Transparent,
                                                        focusedIndicatorColor = Color.Transparent,
                                                        disabledIndicatorColor = Color.Transparent
                                                    )
                                                )

                                                TextField(
                                                    value = entry.itemDiscount,
                                                    onValueChange = { entry.itemDiscount = it },
                                                    modifier = Modifier
                                                        .width(60.dp)
                                                        .padding(horizontal = 1.dp)
                                                        .onFocusChanged { focusState ->
                                                            if (focusState.isFocused) {
                                                                scope.launch {
                                                                    delay(50)
                                                                    entry.itemDiscount = entry.itemDiscount.copy(selection = TextRange(0, entry.itemDiscount.text.length))
                                                                }
                                                            }
                                                        },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    textStyle = TextStyle(fontSize = 13.sp, textAlign = TextAlign.Center),
                                                    singleLine = true,
                                                    colors = TextFieldDefaults.colors(
                                                        unfocusedContainerColor = Color.Transparent,
                                                        focusedContainerColor = Color.Transparent,
                                                        unfocusedIndicatorColor = Color.Transparent,
                                                        focusedIndicatorColor = Color.Transparent
                                                    )
                                                )

                                                Text(
                                                    String.format(Locale.getDefault(), "%.2f", amount),
                                                    modifier = Modifier.width(90.dp),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.End
                                                )

                                                IconButton(
                                                    onClick = { receiptItems.remove(entry) },
                                                    modifier = Modifier.size(40.dp).padding(start = 8.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Remove",
                                                        tint = Color.Red,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray)
                                        }
                                    }
                                }
                            }
                        }

                        // Totals and Buttons
                        item {
                            val totalAmount = receiptItems.sumOf {
                                calculateRowAmount(
                                    if (isBoxEnabled) it.boxQty.text else "0",
                                    if (isQtyEnabled) it.qty.text else (if (!isBoxEnabled) it.qty.text else "0"),
                                    it.rate.text,
                                    it.item.unitConversion,
                                    it.itemDiscount.text
                                )
                            }
                            val overallDiscVal = overallDiscount.text.toDoubleOrNull() ?: 0.0
                            val outstandingAmt = selectedLedger?.outstanding.toSafeDouble()
                            val grandTotal = totalAmount + extraCharges + outstandingAmt - overallDiscVal

                            Column(modifier = Modifier.padding(16.dp)) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Sub Total:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("₹ " + String.format(Locale.getDefault(), "%.2f", totalAmount), style = MaterialTheme.typography.titleSmall)
                                        }
                                        TransactionSettingsCard(
                                            settings = transactionSettings,
                                            values = transactionValues,
                                            onValueChange = viewModel::onTransactionValueChange
                                        )
                                        if (extraCharges != 0.0) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Extra Charges:", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "₹ " + String.format(Locale.getDefault(), "%.2f", extraCharges),
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                            }
                                        }
                                        
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Total Discount:", style = MaterialTheme.typography.titleSmall)
                                            OutlinedTextField(
                                                value = overallDiscount,
                                                onValueChange = { overallDiscount = it },
                                                modifier = Modifier.width(100.dp).height(50.dp),
                                                textStyle = TextStyle(fontSize = 14.sp, textAlign = TextAlign.End),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true
                                            )
                                        }

                                        if (outstandingAmt != 0.0) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Outstanding:", style = MaterialTheme.typography.titleSmall, color = Color.Red)
                                                Text("₹ " + String.format(Locale.getDefault(), "%.2f", outstandingAmt), style = MaterialTheme.typography.titleSmall, color = Color.Red)
                                            }
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Grand Total:", style = MaterialTheme.typography.titleSmall )
                                            Text("₹ " + String.format(Locale.getDefault(), "%.2f", grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { showConfirmDialog = true },
                                    enabled = selectedLedger != null && receiptItems.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Text("Confirm Order", style = MaterialTheme.typography.titleMedium)
                                }
                                
                                Spacer(modifier = Modifier.height(32.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Duplicate Item Confirmation Dialog
    if (showDuplicateItemDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicateItemDialog = false },
            title = { Text("Item Already Added") },
            text = { Text("This item is already in the list. Do you want to add the current quantity to it?") },
            confirmButton = {
                Button(onClick = {
                    val bQToAdd = if (isBoxEnabled) (boxQuantity.text.toIntOrNull() ?: 0) else 0
                    val qToAdd = if (isQtyEnabled) (quantity.text.toIntOrNull() ?: 0) else (if (!isBoxEnabled) 1 else 0)
                    val discToAdd = itemDiscountInput.text.toDoubleOrNull() ?: 0.0
                    
                    val existingEntry = receiptItems.find { it.item.itemId == selectedItem?.itemId }
                    existingEntry?.let { entry ->
                        val currentBox = entry.boxQty.text.toIntOrNull() ?: 0
                        val currentQty = entry.qty.text.toIntOrNull() ?: 0
                        val currentDisc = entry.itemDiscount.text.toDoubleOrNull() ?: 0.0
                        entry.boxQty = TextFieldValue((currentBox + bQToAdd).toString())
                        entry.qty = TextFieldValue((currentQty + qToAdd).toString())
                        entry.itemDiscount = TextFieldValue((currentDisc + discToAdd).toString())
                    }
                    
                    selectedItem = null
                    boxQuantity = TextFieldValue("")
                    quantity = TextFieldValue("")
                    itemDiscountInput = TextFieldValue("")
                    showDuplicateItemDialog = false
                    Toast.makeText(context, "Quantity Updated", Toast.LENGTH_SHORT).show()
                    showItemDialog = true
                }) {
                    Text("YES")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDuplicateItemDialog = false
                    selectedItem = null
                    boxQuantity = TextFieldValue("")
                    quantity = TextFieldValue("")
                    itemDiscountInput = TextFieldValue("")
                }) {
                    Text("CANCEL")
                }
            }
        )
    }

    // Empty Qty Warning Dialog
    if (showEmptyQtyDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyQtyDialog = false },
            title = { Text("Empty Quantity") },
            text = { Text("Please enter Box or Qty to add the item.") },
            confirmButton = {
                Button(onClick = { showEmptyQtyDialog = false }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyQtyDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }

    // Confirm Order Dialog
    if (showConfirmDialog) {
        val totalCount = receiptItems.size
        val totalBoxQty = receiptItems.sumOf { it.boxQty.text.toIntOrNull() ?: 0 }
        val totalUnitQty = receiptItems.sumOf { it.qty.text.toIntOrNull() ?: 0 }
        val overallDiscVal = overallDiscount.text.toDoubleOrNull() ?: 0.0
        val dialogScrollState = rememberScrollState()

        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Selected Items") },
            text = {
                Column {
                    Text("Customer: ${selectedLedger?.ledgerName}", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.heightIn(max = 300.dp)) {
                        LazyColumn {
                            item {
                                Row(
                                    modifier = Modifier.background(grey)
                                        .horizontalScroll(dialogScrollState)
                                        .padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("SNo", modifier = Modifier.width(35.dp), color = Color.White, fontSize = 11.sp)
                                    Text("Item", modifier = Modifier.width(120.dp), color = Color.White, fontSize = 11.sp)
                                    if (isBoxEnabled) {
                                        Text("Box", modifier = Modifier.width(55.dp), color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }
                                    if (isQtyEnabled) {
                                        Text("Qty", modifier = Modifier.width(55.dp), color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
                                    }
                                    Text("Rate", modifier = Modifier.width(70.dp), color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
                                    Text("Disc", modifier = Modifier.width(55.dp), color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
                                    Text("Amount", modifier = Modifier.width(80.dp), color = Color.White, fontSize = 11.sp, textAlign = TextAlign.End)
                                    Spacer(modifier = Modifier.width(40.dp))
                                }
                            }
                            itemsIndexed(receiptItems) { index, entry ->
                                val rowAmount = calculateRowAmount(
                                    if (isBoxEnabled) entry.boxQty.text else "0",
                                    if (isQtyEnabled) entry.qty.text else (if (!isBoxEnabled) entry.qty.text else "0"),
                                    entry.rate.text,
                                    entry.item.unitConversion,
                                    entry.itemDiscount.text
                                )
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(dialogScrollState)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${index + 1}", modifier = Modifier.width(35.dp), fontSize = 11.sp)
                                    Text(
                                        entry.item.itemName ?: "", 
                                        modifier = Modifier.width(120.dp), 
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    
                                    if (isBoxEnabled) {
                                        TextField(
                                            value = entry.boxQty,
                                            onValueChange = { entry.boxQty = it },
                                            modifier = Modifier
                                                .width(55.dp)
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        scope.launch {
                                                            delay(50)
                                                            entry.boxQty = entry.boxQty.copy(selection = TextRange(0, entry.boxQty.text.length))
                                                        }
                                                    }
                                                },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(fontSize = 11.sp, textAlign = TextAlign.Center),
                                            colors = TextFieldDefaults.colors(
                                                unfocusedContainerColor = Color.Transparent,
                                                focusedContainerColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent,
                                                focusedIndicatorColor = Color.Transparent
                                            )
                                        )
                                    }
                                    
                                    if (isQtyEnabled) {
                                        TextField(
                                            value = entry.qty,
                                            onValueChange = { entry.qty = it },
                                            modifier = Modifier
                                                .width(55.dp)
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        scope.launch {
                                                            delay(50)
                                                            entry.qty = entry.qty.copy(selection = TextRange(0, entry.qty.text.length))
                                                        }
                                                    }
                                                },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(fontSize = 11.sp, textAlign = TextAlign.Center),
                                            colors = TextFieldDefaults.colors(
                                                unfocusedContainerColor = Color.Transparent,
                                                focusedContainerColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent,
                                                focusedIndicatorColor = Color.Transparent
                                            )
                                        )
                                    }

                                    TextField(
                                        value = entry.rate,
                                        onValueChange = { entry.rate = it },
                                        enabled = isRateLock,
                                        modifier = Modifier
                                            .width(70.dp)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    scope.launch {
                                                        delay(50)
                                                        entry.rate = entry.rate.copy(selection = TextRange(0, entry.rate.text.length))
                                                    }
                                                }
                                            },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(fontSize = 11.sp, textAlign = TextAlign.Center),
                                        colors = TextFieldDefaults.colors(
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent
                                        )
                                    )

                                    TextField(
                                        value = entry.itemDiscount,
                                        onValueChange = { entry.itemDiscount = it },
                                        modifier = Modifier
                                            .width(55.dp)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    scope.launch {
                                                        delay(50)
                                                        entry.itemDiscount = entry.itemDiscount.copy(selection = TextRange(0, entry.itemDiscount.text.length))
                                                    }
                                                }
                                            },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(fontSize = 11.sp, textAlign = TextAlign.Center),
                                        colors = TextFieldDefaults.colors(
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent
                                        )
                                    )

                                    Text(
                                        String.format(Locale.getDefault(), "%.2f", rowAmount),
                                        modifier = Modifier.width(80.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End
                                    )

                                    IconButton(
                                        onClick = { 
                                            receiptItems.remove(entry) 
                                            if (receiptItems.isEmpty()) showConfirmDialog = false
                                        },
                                        modifier = Modifier.size(32.dp).padding(start = 4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Remove",
                                            tint = Color.Red,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Items: $totalCount", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        if (isBoxEnabled) {
                            Text("Total Box: " + String.format("%.2f", totalBoxQty.toDouble()), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (isQtyEnabled) {
                            Text("Total Qty: " + String.format("%.2f", totalUnitQty.toDouble()), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedLedger?.let { ledger ->
                            val itemsToSave = receiptItems.map {
                                val bQ = it.boxQty.text.toDoubleOrNull() ?: 0.00
                                val uQ = it.qty.text.toDoubleOrNull() ?: 0.00
                                val conv = it.item.unitConversion?.toIntOrNull() ?: 1
                                val totalQty = (bQ * conv) + uQ
                                val disc = it.itemDiscount.text.toDoubleOrNull() ?: 0.0

                                SalesOrderItem(
                                    item = it.item,
                                    boxQty = bQ,
                                    unitQty = uQ,
                                    rate = it.rate.text.toDoubleOrNull() ?: 0.0,
                                    totalQty = totalQty,
                                    mrp = it.mrp.text.toDoubleOrNull() ?: 0.0,
                                    amount = calculateRowAmount(it.boxQty.text, it.qty.text, it.rate.text, it.item.unitConversion ?: "1", it.itemDiscount.text),
                                    discount = disc
                                )
                            }
                            viewModel.saveNewSalesReceipt(ledger, itemsToSave, overallDiscVal)

                            
                            receiptItems.clear()
                            selectedItem = null
                            selectedLedger = null
                            boxQuantity = TextFieldValue("")
                            quantity = TextFieldValue("")
                            overallDiscount = TextFieldValue("")
                            viewModel.loadDetails()
                            showConfirmDialog = false
                            Toast.makeText(context, "Order Saved Successfully", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("SAVE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }

    // Back Confirmation Dialog
    if (showBackDialog) {
        AlertDialog(
            onDismissRequest = { showBackDialog = false },
            title = { Text("Exit Screen?") },
            text = { Text("You have unsaved items. Are you sure you want to go back?") },
            confirmButton = {
                Button(onClick = {
                    showBackDialog = false
                    onBack()
                }) {
                    Text("YES")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackDialog = false }) {
                    Text("NO")
                }
            }
        )
    }

    // Ledger Selection Dialog
    if (showLedgerDialog) {
        val filteredBySearch = remember(filteredLedgers, ledgerSearchQuery) {
            filteredLedgers.filter { it.ledgerName?.contains(ledgerSearchQuery, ignoreCase = true) == true }
        }
        AlertDialog(
            onDismissRequest = { 
                showLedgerDialog = false 
                ledgerSearchQuery = ""
            },
            title = { Text("Select Customer") },
            text = {
                Column {
                    OutlinedTextField(
                        value = ledgerSearchQuery,
                        onValueChange = { ledgerSearchQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Customer") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (ledgerSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { ledgerSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredBySearch) { ledger ->
                                ListItem(
                                    headlineContent = { Text(ledger.ledgerName ?: "") },
                                    supportingContent = { Text("${ledger.place ?: ""} | Type: ${ledger.rateType ?: "Default"}") },
                                    trailingContent = { Text("OutStanding: ${ledger.outstanding ?: "0"}") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedLedger = ledger
                                            showLedgerDialog = false
                                            ledgerSearchQuery = ""
                                        }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showLedgerDialog = false
                    ledgerSearchQuery = ""
                }) { Text("Cancel") }
            }
        )
    }

    // Item Selection Dialog
    if (showItemDialog) {
        val filteredBySearch = remember(filteredItems, itemSearchQuery) {
            filteredItems.filter { it.itemName?.contains(itemSearchQuery, ignoreCase = true) == true }
        }
        AlertDialog(
            onDismissRequest = { 
                showItemDialog = false 
                itemSearchQuery = ""
            },
            title = { Text("Select Item") },
            text = {
                Column {
                    OutlinedTextField(
                        value = itemSearchQuery,
                        onValueChange = { itemSearchQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Item") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (itemSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { itemSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            items(filteredBySearch) { item ->
                                val effectiveRate = getEffectiveRate(item, selectedLedger)
                                val isSelected = receiptItems.any { it.item.itemId == item.itemId }
                                ListItem(
                                    headlineContent = {
                                            Text(item.itemName ?: "",color = if (isSelected) SuccessGreen else Color.Black,fontWeight = FontWeight.Bold )
                                    },
                                    supportingContent = { Text("Stock: ${item.stock} | Conv: ${item.unitConversion}",color = if (isSelected) SuccessGreen else Color.Black) },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "₹$effectiveRate",
                                                color = if (isSelected) SuccessGreen else Color.Black
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(Icons.Default.CheckCircle, contentDescription = "Added", tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                                      },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedItem = item
                                            showItemDialog = false
                                            itemSearchQuery = ""
                                        }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { 
                TextButton(onClick = { 
                    showItemDialog = false 
                    itemSearchQuery = ""
                }) { Text("Cancel") } 
            }
        )
    }

    // Area Selection Dialog
    if (showAreaDialog) {
        val filteredBySearch = remember(areas, areaSearchQuery) {
            areas.filter { it.contains(areaSearchQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { 
                showAreaDialog = false 
                areaSearchQuery = ""
            },
            title = { Text("Select Area") },
            text = {
                Column {
                    OutlinedTextField(
                        value = areaSearchQuery,
                        onValueChange = { areaSearchQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Area") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (areaSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { areaSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            if (areaSearchQuery.isEmpty()) {
                                item {
                                    ListItem(
                                        headlineContent = { Text("All Areas") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedArea = null
                                                showAreaDialog = false
                                                areaSearchQuery = ""
                                            }
                                    )
                                    HorizontalDivider()
                                }
                            }
                            items(filteredBySearch) { area ->
                                ListItem(
                                    headlineContent = { Text(area) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedArea = area
                                            showAreaDialog = false
                                            areaSearchQuery = ""
                                            if (selectedLedger?.place != area) selectedLedger = null
                                        }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { 
                TextButton(onClick = { 
                    showAreaDialog = false 
                    areaSearchQuery = ""
                }) { Text("Cancel") } 
            }
        )
    }

    // Category Selection Dialog
    if (showCategoryDialog) {
        val filteredBySearch = remember(categories, categorySearchQuery) {
            categories.filter { it.contains(categorySearchQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { 
                showCategoryDialog = false 
                categorySearchQuery = ""
            },
            title = { Text("Select Category") },
            text = {
                Column {
                    OutlinedTextField(
                        value = categorySearchQuery,
                        onValueChange = { categorySearchQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        placeholder = { Text("Search Category") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (categorySearchQuery.isNotEmpty()) {
                                IconButton(onClick = { categorySearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true
                    )
                    Box(modifier = Modifier.heightIn(max = 400.dp)) {
                        LazyColumn {
                            if (categorySearchQuery.isEmpty()) {
                                item {
                                    ListItem(
                                        headlineContent = { Text("All Categories") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedCategory = null
                                                showCategoryDialog = false
                                                categorySearchQuery = ""
                                            }
                                    )
                                    HorizontalDivider()
                                }
                            }
                            items(filteredBySearch) { category ->
                                ListItem(
                                    headlineContent = { Text(category) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedCategory = category
                                            showCategoryDialog = false
                                            categorySearchQuery = ""
                                            if (selectedItem?.category != category) selectedItem = null
                                        }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { 
                TextButton(onClick = { 
                    showCategoryDialog = false 
                    categorySearchQuery = ""
                }) { Text("Cancel") }
            }
        )
    }
}
