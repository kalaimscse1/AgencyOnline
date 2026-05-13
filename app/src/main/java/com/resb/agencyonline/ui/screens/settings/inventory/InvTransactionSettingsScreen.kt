package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvTransactionSettingsScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settingsList by remember { mutableStateOf<List<InvTransactionSettingsResponse>>(emptyList()) }
    var transactions by remember { mutableStateOf<List<InvTransactionResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSetting by remember { mutableStateOf<InvTransactionSettingsResponse?>(null) }

    // Form states
    var selectedTransaction by remember { mutableStateOf<InvTransactionResponse?>(null) }
    var name by remember { mutableStateOf("") }
    var tableName by remember { mutableStateOf("") }
    var percentage by remember { mutableStateOf("") }
    var dataType by remember { mutableStateOf("") }
    var accounts by remember { mutableStateOf("") }
    var locked by remember { mutableStateOf(false) }
    var row by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchData = suspend {
        isLoading = true
        try {
            settingsList = apiService.getAllInvTransactionSettings(tenantId)
            transactions = apiService.getAllInvTransactions(tenantId)
        } catch (e: Exception) {
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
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
                title = { Text("Transaction Settings", color = SurfaceLight) },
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
                    editingSetting = null
                    selectedTransaction = null
                    name = ""
                    tableName = ""
                    percentage = ""
                    dataType = ""
                    accounts = ""
                    locked = false
                    row = ""
                    isActive = true
                    showAddDialog = true
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Setting")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(settingsList) { setting ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(setting.name ?: "No Name", fontWeight = FontWeight.Bold)
                                    Text("Transaction: ${setting.transactionId.transactionName ?: "N/A"}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Table: ${setting.tableName ?: ""} | Row: ${setting.row ?: ""}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = {
                                    editingSetting = setting
                                    selectedTransaction = setting.transactionId
                                    name = setting.name ?: ""
                                    tableName = setting.tableName ?: ""
                                    percentage = setting.percentage?.toString() ?: ""
                                    dataType = setting.dataType ?: ""
                                    accounts = setting.accounts ?: ""
                                    locked = setting.locked ?: false
                                    row = setting.row ?: ""
                                    isActive = setting.isActive ?: true
                                    showAddDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            apiService.deleteInvTransactionSetting(setting.id!!, tenantId)
                                            fetchData()
                                            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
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

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingSetting == null) "Add Transaction Setting" else "Edit Transaction Setting") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        var transactionExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = transactionExpanded,
                            onExpandedChange = { transactionExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedTransaction?.transactionName ?: "Select Transaction",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Transaction") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = transactionExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = transactionExpanded,
                                onDismissRequest = { transactionExpanded = false }
                            ) {
                                transactions.forEach { trans ->
                                    DropdownMenuItem(
                                        text = { Text(trans.transactionName ?: "") },
                                        onClick = {
                                            selectedTransaction = trans
                                            transactionExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = tableName, onValueChange = { tableName = it }, label = { Text("Table Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = percentage, onValueChange = { percentage = it }, label = { Text("Percentage") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = dataType, onValueChange = { dataType = it }, label = { Text("Data Type") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = accounts, onValueChange = { accounts = it }, label = { Text("Accounts") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = row, onValueChange = { row = it }, label = { Text("Row") }, modifier = Modifier.fillMaxWidth())

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = locked, onCheckedChange = { locked = it })
                            Text("Locked")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                            Text("Active")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val request = InvTransactionSettingsRequest(
                                transactionId = selectedTransaction?.transactionId,
                                name = name,
                                tableName = tableName,
                                percentage = percentage.toDoubleOrNull() ?: 0.0,
                                dataType = dataType,
                                accounts = accounts,
                                locked = locked,
                                row = row,
                                isActive = isActive
                            )
                            try {
                                val response = if (editingSetting == null) {
                                    apiService.addInvTransactionSetting(request, tenantId)
                                } else {
                                    apiService.updateInvTransactionSetting(editingSetting!!.id!!, request, tenantId)
                                }
                                if (response.isSuccessful) {
                                    fetchData()
                                    showAddDialog = false
                                } else {
                                    Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
