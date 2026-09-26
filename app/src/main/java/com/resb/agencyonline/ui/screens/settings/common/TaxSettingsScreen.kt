package com.resb.agencyonline.ui.screens.settings.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.Tax
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.TaxSettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaxSettingsScreen(
    viewModel: TaxSettingsViewModel = hiltViewModel(),
    onBackPressed: () -> Unit,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTax by remember { mutableStateOf<Tax?>(null) }
    var taxToDelete by remember { mutableStateOf<Tax?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(Unit) {
        viewModel.loadTaxes()
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Tax Settings",
                        color = SurfaceLight
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                actions = {
                    IconButton(onClick = { 
                        scope.launch {
                            val nextCode = viewModel.getNextTaxCode()
                            editingTax = Tax(
                                tax_id = nextCode,
                                tax_name = "",
                                fullname = "",
                                tax_per = 0.0,
                                sgst_per = 0.0,
                                cgst_per = 0.0,
                                igst_per = 0.0,
                                order_by = 0,
                                is_active = true
                            )
                            showAddDialog = true
                        }
                    }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add Tax",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        when (val state = uiState) {
            is TaxSettingsViewModel.UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is TaxSettingsViewModel.UiState.Success -> {
                if (state.taxes.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No Taxes available", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.taxes) { tax ->
                            TaxItem(
                                tax = tax,
                                onEdit = {
                                    editingTax = tax
                                    showAddDialog = true
                                },
                                onDelete = {
                                    taxToDelete = tax
                                }
                            )
                        }
                    }
                }
            }

            is TaxSettingsViewModel.UiState.Error -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center

                ) {

                    Text(
                        text = "Error: ${state.message}",
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { viewModel.loadTaxes() },
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        if (showAddDialog && editingTax != null) {
            TaxDialog(
                tax = editingTax,
                isEdit = uiState.let { if (it is TaxSettingsViewModel.UiState.Success) it.taxes.any { t -> t.tax_id == editingTax?.tax_id } else false },
                onDismiss = {
                    showAddDialog = false
                    editingTax = null
                },
                onSave = { tax ->
                    val isEdit = uiState.let { if (it is TaxSettingsViewModel.UiState.Success) it.taxes.any { t -> t.tax_id == tax.tax_id } else false }
                    if (!isEdit) {
                        viewModel.addTax(tax)
                    } else {
                        viewModel.updateTax(tax)
                    }
                    showAddDialog = false
                    editingTax = null
                }
            )
        }

        taxToDelete?.let { tax ->
            AlertDialog(
                onDismissRequest = { taxToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete the tax '${tax.tax_name}'?") },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch {
                                viewModel.deleteTax(tax.tax_id)
                                snackbarHostState.showSnackbar("Tax deleted")
                            }
                            taxToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { taxToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun TaxItem(
    tax: Tax,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MobileOptimizedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tax.tax_id} - ${tax.tax_name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Tax % : ${tax.tax_per} ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = BluePrimary)
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun TaxDialog(
    tax: Tax?,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (Tax) -> Unit
) {
    var taxName by remember { mutableStateOf(tax?.tax_name ?: "") }
    var taxPercentage by remember { mutableStateOf(tax?.tax_per?.toString() ?: "") }
    var cgstPercentage by remember { mutableStateOf(tax?.cgst_per?.toString() ?: "") }
    var sgstPercentage by remember { mutableStateOf(tax?.sgst_per?.toString() ?: "") }
    var igstPercentage by remember { mutableStateOf(tax?.igst_per?.toString() ?: "") }
    var isActive by remember { mutableStateOf(tax?.is_active ?: true) }
    
    val focusManager = LocalFocusManager.current
    val nameFocus = remember { FocusRequester() }
    val taxFocus = remember { FocusRequester() }
    val cgstFocus = remember { FocusRequester() }
    val sgstFocus = remember { FocusRequester() }
    val igstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocus.requestFocus()
    }

    var taxPercentageError by remember { mutableStateOf<String?>(null) }
    var cgstPercentageError by remember { mutableStateOf<String?>(null) }
    var sgstPercentageError by remember { mutableStateOf<String?>(null) }
    var igstPercentageError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Tax" else "Add Tax") },
        text = {
            Column {
                OutlinedTextField(
                    value = tax?.tax_id ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tax ID") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = taxName,
                    onValueChange = { taxName = it },
                    label = { Text("Tax Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { taxFocus.requestFocus() })
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = taxPercentage,
                    onValueChange = { 
                        taxPercentage = it
                        taxPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    },
                    label = { Text("Tax Percentage") },
                    isError = taxPercentageError != null,
                    supportingText = { taxPercentageError?.let { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(taxFocus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { cgstFocus.requestFocus() })
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = cgstPercentage,
                    onValueChange = { 
                        cgstPercentage = it
                        cgstPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    },
                    label = { Text("CGST Percentage") },
                    isError = cgstPercentageError != null,
                    supportingText = { cgstPercentageError?.let { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(cgstFocus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { sgstFocus.requestFocus() })
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sgstPercentage,
                    onValueChange = {
                        sgstPercentage = it
                        sgstPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    },
                    label = { Text("SGST Percentage") },
                    isError = sgstPercentageError != null,
                    supportingText = { sgstPercentageError?.let { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(sgstFocus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { igstFocus.requestFocus() })
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = igstPercentage,
                    onValueChange = {
                        igstPercentage = it
                        igstPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    },
                    label = { Text("IGST Percentage") },
                    isError = igstPercentageError != null,
                    supportingText = { igstPercentageError?.let { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(igstFocus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Active")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val newTax = Tax(
                        tax_id = tax?.tax_id ?: "0",
                        tax_name = taxName,
                        fullname = taxName,
                        tax_per = taxPercentage.toDoubleOrNull() ?: 0.0,
                        sgst_per = sgstPercentage.toDoubleOrNull() ?: 0.0,
                        cgst_per = cgstPercentage.toDoubleOrNull() ?: 0.0,
                        igst_per = igstPercentage.toDoubleOrNull() ?: 0.0,
                        order_by = tax?.order_by ?: 0L,
                        is_active = isActive
                    )
                    onSave(newTax)
                },
                enabled = taxName.isNotBlank() && taxPercentage.isNotBlank() &&
                        taxPercentage.toDoubleOrNull() != null && sgstPercentage.toDoubleOrNull() != null&&
                        cgstPercentage.toDoubleOrNull() != null && igstPercentage.toDoubleOrNull() != null
            ) {
                Text(if (isEdit) "Update" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
