package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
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
import com.resb.agencyonline.model.DebtorResponse
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.DebtorViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: DebtorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editingDebtor by remember { mutableStateOf<DebtorResponse?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Form states
    var selectedLedgerId by remember { mutableStateOf<String?>(null) }
    var selectedAreaId by remember { mutableStateOf<String?>(null) }
    var selectedSchemeId by remember { mutableStateOf<String?>(null) }
    var isActive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        viewModel.loadDebtors()
        viewModel.loadMasterData()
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

    // Get master data from viewModel
    val ledgers by viewModel.ledgers.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Debtor Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingDebtor = null
                    selectedLedgerId = null
                    selectedAreaId = null
                    selectedSchemeId = null
                    isActive = true
                    showDialog = true
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Debtor")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is DebtorViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is DebtorViewModel.UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(state.debtors) { debtor ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(debtor.ledger.ledger_name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("Area: ${debtor.area.area_name}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Scheme: ${debtor.scheme.scheme_name}", style = MaterialTheme.typography.bodyMedium, color = PrimaryGreen)
                                        Text("Status: ${if (debtor.is_active) "Active" else "Inactive"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = {
                                        editingDebtor = debtor
                                        selectedLedgerId = debtor.ledger.ledger_id
                                        selectedAreaId = debtor.area.area_id
                                        selectedSchemeId = debtor.scheme.scheme_id
                                        isActive = debtor.is_active
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            viewModel.deleteDebtor(debtor.debtor_id)
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
                is DebtorViewModel.UiState.Error -> {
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

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
                editingDebtor = null
                selectedLedgerId = null
                selectedAreaId = null
                selectedSchemeId = null
                isActive = true
            },
            title = { Text(if (editingDebtor == null) "Add Debtor" else "Edit Debtor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Ledger Dropdown
                    var ledgerExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = ledgerExpanded,
                        onExpandedChange = { ledgerExpanded = !ledgerExpanded }
                    ) {
                        OutlinedTextField(
                            value = ledgers.find { it.ledger_id == selectedLedgerId }?.ledger_name ?: "Select Ledger",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Ledger") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ledgerExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = ledgerExpanded,
                            onDismissRequest = { ledgerExpanded = false }
                        ) {
                            ledgers.forEach { ledger ->
                                DropdownMenuItem(
                                    text = { Text(ledger.ledger_name) },
                                    onClick = {
                                        selectedLedgerId = ledger.ledger_id
                                        ledgerExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Area Dropdown
                    var areaExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = areaExpanded,
                        onExpandedChange = { areaExpanded = !areaExpanded }
                    ) {
                        OutlinedTextField(
                            value = areas.find { it.area_id == selectedAreaId }?.area_name ?: "Select Area",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Area") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = areaExpanded,
                            onDismissRequest = { areaExpanded = false }
                        ) {
                            areas.forEach { area ->
                                DropdownMenuItem(
                                    text = { Text(area.area_name) },
                                    onClick = {
                                        selectedAreaId = area.area_id
                                        areaExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Scheme Dropdown
                    var schemeExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = schemeExpanded,
                        onExpandedChange = { schemeExpanded = !schemeExpanded }
                    ) {
                        OutlinedTextField(
                            value = schemes.find { it.scheme_id == selectedSchemeId }?.scheme_name ?: "Select Scheme",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Scheme") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = schemeExpanded,
                            onDismissRequest = { schemeExpanded = false }
                        ) {
                            schemes.forEach { scheme ->
                                DropdownMenuItem(
                                    text = { Text(scheme.scheme_name) },
                                    onClick = {
                                        selectedSchemeId = scheme.scheme_id
                                        schemeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedLedgerId == null || selectedAreaId == null || selectedSchemeId == null) {
                            Toast.makeText(context, "Please select all fields", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val request = com.resb.agencyonline.model.DebtorRequest(
                            debtor_id = editingDebtor?.debtor_id ?: 0L,
                            ledger_id = selectedLedgerId!!,
                            area_id = selectedAreaId!!,
                            scheme_id = selectedSchemeId!!,
                            is_active = isActive
                        )
                        if (editingDebtor == null) {
                            scope.launch { viewModel.addDebtor(request) }
                        } else {
                            scope.launch { viewModel.updateDebtor(request) }
                        }
                        showDialog = false
                        editingDebtor = null
                        selectedLedgerId = null
                        selectedAreaId = null
                        selectedSchemeId = null
                        isActive = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDialog = false
                    editingDebtor = null
                    selectedLedgerId = null
                    selectedAreaId = null
                    selectedSchemeId = null
                    isActive = true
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