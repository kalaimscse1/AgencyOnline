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
fun InvTransactionScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var transactions by remember { mutableStateOf<List<InvTransactionResponse>>(emptyList()) }
    var voucherTypes by remember { mutableStateOf<List<TblVoucherType>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<InvTransactionResponse?>(null) }

    // Form states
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
    var selectedVoucherType by remember { mutableStateOf<TblVoucherType?>(null) }

    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchData = suspend {
        isLoading = true
        try {
            transactions = apiService.getAllInvTransactions(tenantId)
            voucherTypes = apiService.getVoucherTypes(tenantId)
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
                    editingTransaction = null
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
                    selectedVoucherType = null
                    showAddDialog = true
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(transactions) { transaction ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(transaction.transactionName ?: "No Name", fontWeight = FontWeight.Bold)
                                    Text("Full Name: ${transaction.fullname ?: ""}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Group: ${transaction.transactionGroup?.voucher_type_name ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = {
                                    editingTransaction = transaction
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
                                    selectedVoucherType = transaction.transactionGroup
                                    showAddDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            apiService.deleteInvTransaction(transaction.transactionId!!, tenantId)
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
            title = { Text(if (editingTransaction == null) "Add Transaction" else "Edit Transaction") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        OutlinedTextField(value = transactionName, onValueChange = { transactionName = it }, label = { Text("Transaction Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = fullname, onValueChange = { fullname = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                        
                        var groupExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = groupExpanded,
                            onExpandedChange = { groupExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedVoucherType?.voucher_type_name ?: "Select Group",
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
                                voucherTypes.forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type.voucher_type_name) },
                                        onClick = {
                                            selectedVoucherType = type
                                            groupExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = narration1, onValueChange = { narration1 = it }, label = { Text("Narration 1") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Display Order") }, modifier = Modifier.fillMaxWidth())
                        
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
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val request = InvTransactionRequest(
                                transactionId = editingTransaction?.transactionId,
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
                                transactionGroupId = selectedVoucherType?.voucher_Type_id,
                                isActive = true
                            )
                            try {
                                val response = if (editingTransaction == null) {
                                    apiService.addInvTransaction(request, tenantId)
                                } else {
                                    apiService.updateInvTransaction(editingTransaction!!.transactionId!!, request, tenantId)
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
