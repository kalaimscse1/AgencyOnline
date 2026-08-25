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
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var debtors by remember { mutableStateOf<List<DebtorResponse>>(emptyList()) }
    var ledgers by remember { mutableStateOf<List<TblLedgerDetails>>(emptyList()) }
    var areas by remember { mutableStateOf<List<TblInvAreaResponse>>(emptyList()) }
    var schemes by remember { mutableStateOf<List<Scheme>>(emptyList()) }
    
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var editingDebtor by remember { mutableStateOf<DebtorResponse?>(null) }

    // Form states
    var selectedLedgerId by remember { mutableStateOf<Long?>(null) }
    var selectedAreaId by remember { mutableStateOf<Long?>(null) }
    var selectedSchemeId by remember { mutableStateOf<Long?>(null) }
    var isActive by remember { mutableStateOf(true) }

    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchData = suspend {
        isLoading = true
        try {
            debtors = apiService.getAllDebtors(tenantId)
            ledgers = apiService.getAllLedgers(tenantId).body() ?: emptyList()
            areas = apiService.getAllInvArea(tenantId)
            schemes = apiService.getAllSchemes(tenantId).body() ?: emptyList()
        } catch (e: Exception) {
            Toast.makeText(context, "Error fetching data: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        fetchData()
    }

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
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(debtors) { debtor ->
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
                                    selectedLedgerId = debtor.ledger.ledger_id.toLong()
                                    selectedAreaId = debtor.area.area_id
                                    selectedSchemeId = debtor.scheme.scheme_id
                                    isActive = debtor.is_active
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            apiService.deleteDebtor(debtor.debtor_id, tenantId)
                                            fetchData()
                                            Toast.makeText(context, "Deleted successfully", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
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
                            value = ledgers.find { it.ledger_id.toLong() == selectedLedgerId }?.ledger_name ?: "Select Ledger",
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
                                        selectedLedgerId = ledger.ledger_id.toLong()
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
                        scope.launch {
                            val request = DebtorRequest(
                                debtor_id = editingDebtor?.debtor_id ?: 0L,
                                ledger_id = selectedLedgerId!!,
                                area_id = selectedAreaId!!,
                                scheme_id = selectedSchemeId!!,
                                is_active = isActive
                            )
                            try {
                                if (editingDebtor == null) {
                                    apiService.createDebtor(request, tenantId)
                                } else {
                                    apiService.updateDebtor(editingDebtor!!.debtor_id, request, tenantId)
                                }
                                fetchData()
                                showDialog = false
                                Toast.makeText(context, "Saved successfully", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
