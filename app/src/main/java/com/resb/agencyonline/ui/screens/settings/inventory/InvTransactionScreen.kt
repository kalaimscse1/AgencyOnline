package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.InvTransactionRequest
import com.resb.agencyonline.model.InvTransactionResponse
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblVoucherResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvTransactionViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvTransactionScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: InvTransactionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<InvTransactionResponse?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Form states
    var transactionId by remember { mutableStateOf("") }
    var transactionName by remember { mutableStateOf("") }
    var fullname by remember { mutableStateOf("") }
    var narration1 by remember { mutableStateOf("") }
    var narration2 by remember { mutableStateOf("") }
    var narration3 by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var printType by remember { mutableStateOf("Thermal") }
    var taxEnabled by remember { mutableStateOf(false) }
    var vatInclude by remember { mutableStateOf(false) }
    var categoryGroup by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(true) }
    var isActiveState by remember { mutableStateOf(true) }
    var selectedVoucherType by remember { mutableStateOf<TblVoucherResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadTransactions()
        viewModel.loadVoucherTypes()
    }

    // Observe error message
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            showErrorDialog = true
        }
    }

    // Observe success message
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            showSuccessDialog = true
        }
    }

    // Get voucher types from viewModel
    val voucherTypes by viewModel.voucherTypes.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Management", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = {
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(
                            Icons.Default.Menu, contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        try {
                            val nextCode = viewModel.getNextTransactionCode()

                            editingTransaction = null
                            transactionId = nextCode
                            transactionName = ""
                            fullname = ""
                            narration1 = ""
                            narration2 = ""
                            narration3 = ""
                            displayOrder = ""
                            printType = "Thermal"
                            taxEnabled = false
                            vatInclude = false
                            categoryGroup = ""
                            status = true
                            isActiveState = true
                            selectedVoucherType = null
                            showAddDialog = true
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error pre-filling data: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is InvTransactionViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is InvTransactionViewModel.UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(state.transactions) { transaction ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${transaction.transactionId ?: ""} - ${transaction.transactionName ?: "No Name"}", fontWeight = FontWeight.Bold)
                                        Text("Full Name: ${transaction.fullname ?: ""}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Group: ${transaction.transactionGroup?.voucher_name ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                                        Text("Category: ${transaction.categoryGroup ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                                        if (!transaction.narration1.isNullOrBlank()) Text("Nar1: ${transaction.narration1}", style = MaterialTheme.typography.bodySmall)
                                        if (!transaction.narration2.isNullOrBlank()) Text("Nar2: ${transaction.narration2}", style = MaterialTheme.typography.bodySmall)
                                        if (!transaction.narration3.isNullOrBlank()) Text("Nar3: ${transaction.narration3}", style = MaterialTheme.typography.bodySmall)
                                        Text("Order: ${transaction.displayOrder ?: 0} | Print: ${transaction.printType ?: "Thermal"}", style = MaterialTheme.typography.bodySmall)
                                        Text("Tax: ${if(transaction.tax == true) "Yes" else "No"} | VAT: ${if(transaction.vatInclude == true) "Yes" else "No"}", style = MaterialTheme.typography.bodySmall)
                                        Text("Status: ${if(transaction.status == true) "Active" else "Inactive"} | Active: ${if(transaction.isActive == true) "Yes" else "No"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = {
                                        editingTransaction = transaction
                                        transactionId = transaction.transactionId ?: ""
                                        transactionName = transaction.transactionName ?: ""
                                        fullname = transaction.fullname ?: ""
                                        narration1 = transaction.narration1 ?: ""
                                        narration2 = transaction.narration2 ?: ""
                                        narration3 = transaction.narration3 ?: ""
                                        displayOrder = transaction.displayOrder?.toString() ?: ""
                                        printType = transaction.printType ?: "Thermal"
                                        taxEnabled = transaction.tax ?: false
                                        vatInclude = transaction.vatInclude ?: false
                                        categoryGroup = transaction.categoryGroup ?: ""
                                        status = transaction.status ?: true
                                        isActiveState = transaction.isActive ?: true
                                        selectedVoucherType = transaction.transactionGroup
                                        showAddDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            viewModel.deleteTransaction(transaction.transactionId!!)
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
                is InvTransactionViewModel.UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = state.message)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingTransaction = null
                transactionId = ""
                transactionName = ""
                fullname = ""
                narration1 = ""
                narration2 = ""
                narration3 = ""
                displayOrder = ""
                printType = "Thermal"
                taxEnabled = false
                vatInclude = false
                categoryGroup = ""
                status = true
                isActiveState = true
                selectedVoucherType = null
            },
            title = { Text(if (editingTransaction == null) "Add Transaction" else "Edit Transaction") },
            text = {
                val scrollState = rememberScrollState()
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(scrollState), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = transactionId, onValueChange = {}, label = { Text("Transaction ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = transactionName, onValueChange = { transactionName = it }, label = { Text("Transaction Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullname, onValueChange = { fullname = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())

                    var groupExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = groupExpanded,
                        onExpandedChange = { groupExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedVoucherType?.voucher_name ?: "Select Transaction Group",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Transaction Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = groupExpanded,
                            onDismissRequest = { groupExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("None (Empty)") },
                                onClick = {
                                    selectedVoucherType = null
                                    groupExpanded = false
                                }
                            )
                            voucherTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.voucher_name) },
                                    onClick = {
                                        selectedVoucherType = type
                                        groupExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    var categoryExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = categoryGroup,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("None (Empty)") },
                                onClick = {
                                    categoryGroup = ""
                                    categoryExpanded = false
                                }
                            )
                        }
                    }

                    var printTypeExpanded by remember { mutableStateOf(false) }
                    val printOptions = listOf("Thermal", "Laser", "DotMatrix")
                    ExposedDropdownMenuBox(
                        expanded = printTypeExpanded,
                        onExpandedChange = { printTypeExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = printType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Print Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = printTypeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = printTypeExpanded,
                            onDismissRequest = { printTypeExpanded = false }
                        ) {
                            printOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        printType = option
                                        printTypeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(value = narration1, onValueChange = { narration1 = it }, label = { Text("Narration 1") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = narration2, onValueChange = { narration2 = it }, label = { Text("Narration 2") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = narration3, onValueChange = { narration3 = it }, label = { Text("Narration 3") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = displayOrder,
                        onValueChange = { displayOrder = it },
                        label = { Text("Display Order") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = taxEnabled, onCheckedChange = { taxEnabled = it })
                        Text("Tax Enabled")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = vatInclude, onCheckedChange = { vatInclude = it })
                        Text("VAT Included")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = status, onCheckedChange = { status = it })
                        Text("Status (Active)")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isActiveState, onCheckedChange = { isActiveState = it })
                        Text("Is Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val request = InvTransactionRequest(
                            transactionId = transactionId,
                            transactionName = transactionName,
                            fullname = fullname,
                            narration1 = narration1,
                            narration2 = narration2,
                            narration3 = narration3,
                            displayOrder = displayOrder.toIntOrNull() ?: 0,
                            printType = printType,
                            tax = taxEnabled,
                            vatInclude = vatInclude,
                            categoryGroup = categoryGroup,
                            status = status,
                            transactionGroupId = selectedVoucherType?.voucher_id ?: "",
                            isActive = isActiveState
                        )
                        if (editingTransaction == null) {
                            scope.launch { viewModel.addTransaction(request) }
                        } else {
                            scope.launch { viewModel.updateTransaction(request) }
                        }
                        showAddDialog = false
                        editingTransaction = null
                        transactionId = ""
                        transactionName = ""
                        fullname = ""
                        narration1 = ""
                        narration2 = ""
                        narration3 = ""
                        displayOrder = ""
                        printType = "Thermal"
                        taxEnabled = false
                        vatInclude = false
                        categoryGroup = ""
                        status = true
                        isActiveState = true
                        selectedVoucherType = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    editingTransaction = null
                    transactionId = ""
                    transactionName = ""
                    fullname = ""
                    narration1 = ""
                    narration2 = ""
                    narration3 = ""
                    displayOrder = ""
                    printType = "Thermal"
                    taxEnabled = false
                    vatInclude = false
                    categoryGroup = ""
                    status = true
                    isActiveState = true
                    selectedVoucherType = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Error dialog
    if (showErrorDialog) {
        SuccessDialogWithButton(
            paddingValues = PaddingValues(16.dp),
            title = "Error",
            description = errorMessage ?: "An error occurred",
            onClick = {
                showErrorDialog = false
                viewModel.clearMessages()
            }
        )
    }

    // Success dialog
    if (showSuccessDialog) {
        SuccessDialogWithButton(
            paddingValues = PaddingValues(16.dp),
            title = "Success",
            description = successMessage ?: "Operation completed successfully",
            onClick = {
                showSuccessDialog = false
                viewModel.clearMessages()
            }
        )
    }
}