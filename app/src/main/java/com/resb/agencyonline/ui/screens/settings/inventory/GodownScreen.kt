package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GodownScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var godowns by remember { mutableStateOf<List<TblGodown>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var editingGodown by remember { mutableStateOf<TblGodown?>(null) }

    // Form states
    var godownId by remember { mutableStateOf("") }
    var godownName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var underBy by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchData = suspend {
        isLoading = true
        try {
            val response = apiService.getAllGodowns(tenantId)
            if (response.isSuccessful) {
                godowns = response.body() ?: emptyList()
            }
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
                title = { Text("Godown Setting", color = SurfaceLight) },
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
                    scope.launch {
                        try {
                            val codeRes = apiService.getNextGodownCode(tenantId)
                            val nextCode = if (codeRes.isSuccessful) codeRes.body()?.get("nextCode") ?: "" else ""
                            
                            val orderRes = apiService.getMaxOrderByGodown(tenantId)
                            val maxOrder = if (orderRes.isSuccessful) orderRes.body()?.get("order_by") ?: 0L else 0L
                            
                            editingGodown = null
                            godownId = nextCode
                            godownName = ""
                            fullName = ""
                            displayOrder = (maxOrder + 1).toString()
                            tamilText = ""
                            underBy = ""
                            isActive = true
                            showDialog = true
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error pre-filling data: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Godown")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(godowns) { godown ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${godown.godown_id} - ${godown.godown_name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text("Full Name: ${godown.full_name}", style = MaterialTheme.typography.bodyMedium)
                                    Text(if (godown.is_active) "Active" else "Inactive", color = if (godown.is_active) Color.DarkGray else Color.Red, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = {
                                    editingGodown = godown
                                    godownId = godown.godown_id
                                    godownName = godown.godown_name
                                    fullName = godown.full_name
                                    displayOrder = godown.order_by.toString()
                                    tamilText = godown.tamil_text
                                    underBy = godown.under_by
                                    isActive = godown.is_active
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            val response = apiService.deleteGodown(godown.godown_id, tenantId)
                                            if (response.isSuccessful) {
                                                fetchData()
                                                Toast.makeText(context, "Deleted successfully", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
                                            }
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
        var underByExpanded by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingGodown == null) "Add Godown" else "Edit Godown") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = godownId, onValueChange = {}, label = { Text("Godown ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = godownName, onValueChange = { godownName = it }, label = { Text("Godown Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Order By") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tamilText, onValueChange = { tamilText = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())
                    
                    // Under By Dropdown
                    ExposedDropdownMenuBox(
                        expanded = underByExpanded,
                        onExpandedChange = { underByExpanded = !underByExpanded }
                    ) {
                        val selectedParentName = if (underBy == "") "Primary" else godowns.find { it.godown_id == underBy }?.godown_name ?: "Primary"
                        OutlinedTextField(
                            value = selectedParentName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Under By") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = underByExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = underByExpanded,
                            onDismissRequest = { underByExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Primary") },
                                onClick = {
                                    underBy = ""
                                    underByExpanded = false
                                }
                            )
                            // Filter out the godown currently being edited
                            godowns.filter { editingGodown == null || it.godown_id != editingGodown?.godown_id }.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text(g.godown_name) },
                                    onClick = {
                                        underBy = g.godown_id
                                        underByExpanded = false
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
                        if (godownName.isBlank()) {
                            Toast.makeText(context, "Please enter godown name", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        scope.launch {
                            val request = TblGodown(
                                godown_id = godownId,
                                godown_name = godownName,
                                full_name = fullName,
                                order_by = displayOrder.toLongOrNull() ?: 0L,
                                tamil_text = tamilText,
                                under_by = underBy,
                                is_active = isActive
                            )
                            try {
                                val response = if (editingGodown == null) {
                                    apiService.addGodown(request, tenantId)
                                } else {
                                    apiService.updateGodown(godownId, request, tenantId)
                                }
                                
                                if (response.isSuccessful) {
                                    fetchData()
                                    showDialog = false
                                    Toast.makeText(context, "Saved successfully", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                                }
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
