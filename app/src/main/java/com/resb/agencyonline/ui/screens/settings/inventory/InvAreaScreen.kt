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
import com.resb.agencyonline.model.TblInvAreaGroup
import com.resb.agencyonline.model.TblInvAreaRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvAreaScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var areas by remember { mutableStateOf<List<TblInvAreaResponse>>(emptyList()) }
    var areaGroups by remember { mutableStateOf<List<TblInvAreaGroup>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var editingArea by remember { mutableStateOf<TblInvAreaResponse?>(null) }

    // Form states
    var areaId by remember { mutableStateOf("") }
    var areaName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var selectedAreaGroupId by remember { mutableStateOf<String?>(null) }
    var isActive by remember { mutableStateOf(true) }

    val tenantId = sessionManager.getCompanyCode() ?: ""

    val fetchData = suspend {
        isLoading = true
        try {
            areas = apiService.getAllInvArea(tenantId)
            areaGroups = apiService.getAllInvAreaGroup(tenantId)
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
                title = { Text("Inventory Area", color = SurfaceLight) },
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
                            val codeRes = apiService.getNextAreaCode(tenantId)
                            val nextCode = if (codeRes.isSuccessful) codeRes.body()?.get("nextCode") ?: "" else ""
                            
                            editingArea = null
                            areaId = nextCode
                            areaName = ""
                            fullName = ""
                            displayOrder = ""
                            tamilText = ""
                            selectedAreaGroupId = null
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
                Icon(Icons.Default.Add, contentDescription = "Add Area")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(areas) { area ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${area.area_id} - ${area.area_name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text("Group: ${area.area_group.area_group_name}", style = MaterialTheme.typography.bodySmall)
                                    Text("Full Name: ${area.fullname}", style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = {
                                    editingArea = area
                                    areaId = area.area_id
                                    areaName = area.area_name
                                    fullName = area.fullname
                                    displayOrder = area.order_by.toString()
                                    tamilText = area.tamil_text
                                    selectedAreaGroupId = area.area_group.area_group_id
                                    isActive = area.is_active
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            apiService.deleteInvArea(area.area_id, tenantId)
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
            title = { Text(if (editingArea == null) "Add Area" else "Edit Area") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = areaId, onValueChange = {}, label = { Text("Area ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = areaName, onValueChange = { areaName = it }, label = { Text("Area Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Order By") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tamilText, onValueChange = { tamilText = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())
                    
                    // Area Group Dropdown
                    var groupExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = groupExpanded,
                        onExpandedChange = { groupExpanded = !groupExpanded }
                    ) {
                        OutlinedTextField(
                            value = areaGroups.find { it.area_group_id == selectedAreaGroupId }?.area_group_name ?: "Select Area Group",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Area Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = groupExpanded,
                            onDismissRequest = { groupExpanded = false }
                        ) {
                            areaGroups.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group.area_group_name) },
                                    onClick = {
                                        selectedAreaGroupId = group.area_group_id
                                        groupExpanded = false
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
                        if (selectedAreaGroupId == null) {
                            Toast.makeText(context, "Please select an area group", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        scope.launch {
                            val request = TblInvAreaRequest(
                                area_id = areaId,
                                area_name = areaName,
                                fullname = fullName,
                                order_by = displayOrder.toLongOrNull() ?: 0L,
                                tamil_text = tamilText,
                                area_group_id = selectedAreaGroupId!!,
                                is_active = isActive
                            )
                            try {
                                if (editingArea == null) {
                                    apiService.createInvArea(request, tenantId)
                                } else {
                                    apiService.updateInvArea(editingArea!!.area_id, request, tenantId)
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
