package com.resb.agencyonline.ui.screens.settings.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.InvTransactionResponse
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
    navController: NavHostController,
    viewModel: InvTransactionViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Filter transactions based on search query
    val filteredTransactions = remember(transactions, searchQuery) {
        transactions.filter { transaction ->
            searchQuery.isBlank() ||
            (transaction.transactionName ?: "").lowercase().contains(searchQuery.lowercase()) ||
            (transaction.fullname ?: "").lowercase().contains(searchQuery.lowercase()) ||
            (transaction.transactionGroup?.voucher_name ?: "").lowercase().contains(searchQuery.lowercase()) ||
            (transaction.categoryGroup ?: "").lowercase().contains(searchQuery.lowercase()) ||
            (transaction.transactionId ?: "").lowercase().contains(searchQuery.lowercase())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadTransactions()
        viewModel.loadVoucherTypes()
    }

    LaunchedEffect(successMessage, errorMessage) {
        if (successMessage != null) {
            if (successMessage!!.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (errorMessage != null) {
            failed = true
        }
    }

    // Back handler with confirmation
    BackHandler {
        if (showBackConfirmation) {
            // Handled by dialog
        } else {
            navController.navigate("dashboard") {
                popUpTo("dashboard") { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Management", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            viewModel.loadTransactions()
                            viewModel.loadVoucherTypes()
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = SurfaceLight)
                    }
                    IconButton(onClick = {
                        if (searchMode) {
                            searchMode = false
                            searchQuery = ""
                        } else {
                            searchMode = true
                        }
                    }) {
                        Icon(
                            imageVector = if (searchMode) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    navController.navigate("inv_transaction_add_edit")
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        },
        bottomBar = {
            BottomAppBar(
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Total: ${filteredTransactions.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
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
                        if (searchMode) {
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester),
                                    placeholder = { Text("Search Transactions") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search Icon"
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                                )
                            }
                        }

                        items(filteredTransactions) { transaction ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${transaction.transactionId ?: ""} - ${transaction.transactionName ?: "No Name"}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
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
                                        navController.navigate("inv_transaction_add_edit/${transaction.transactionId}")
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

    if (success) {
        SuccessDialogWithButton(
            title = "Success",
            description = successMessage.toString(),
            onClick = {
                success = false
                viewModel.loadTransactions()
                viewModel.loadVoucherTypes()
                viewModel.clearMessages()
            },
            onDismiss = { success = false },
            isError = false
        )
    }

    if (failed) {
        SuccessDialogWithButton(
            title = "Failure",
            description = errorMessage.toString(),
            onClick = {
                failed = false
                viewModel.loadTransactions()
                viewModel.loadVoucherTypes()
                viewModel.clearMessages()
            },
            onDismiss = { failed = false },
            isError = true
        )
    }

    // Back confirmation dialog
    if (showBackConfirmation) {
        AlertDialog(
            onDismissRequest = { showBackConfirmation = false },
            title = { Text("Confirm Go Back") },
            text = { Text("Are you sure you want to go back? Any unsaved changes will be lost.") },
            confirmButton = {
                Button(onClick = {
                    showBackConfirmation = false
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }) {
                    Text("Yes, Go Back")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}