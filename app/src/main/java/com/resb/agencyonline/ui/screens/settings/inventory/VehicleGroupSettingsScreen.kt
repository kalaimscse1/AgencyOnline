package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsGroupRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleGroupSettingsScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tenantId = sessionManager.getCompanyCode() ?: ""

    var groups by remember { mutableStateOf<List<VehicleSettingsGroup>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<VehicleSettingsGroup?>(null) }
    var deleteCandidate by remember { mutableStateOf<VehicleSettingsGroup?>(null) }
    
    var groupId by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    suspend fun loadGroups() {
        isLoading = true
        try {
            val response = apiService.getVehicleSettingGroups(tenantId)
            if (response.isSuccessful) {
                groups = response.body().orEmpty()
            } else {
                Toast.makeText(context, "Failed to load vehicle groups", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error loading vehicle groups", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    fun openForm(group: VehicleSettingsGroup? = null, nextId: String = "") {
        editingGroup = group
        groupId = if (group == null) nextId else group.vehicle_group_id
        groupName = group?.group_name.orEmpty()
        fullName = group?.full_name.orEmpty()
        tamilText = group?.tamil_text.orEmpty()
        displayOrder = group?.display_order?.toString().orEmpty()
        isActive = group?.is_active ?: true
        showDialog = true
    }

    LaunchedEffect(Unit) { loadGroups() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vehicle Groups", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, "Menu", tint = SurfaceLight)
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
                            val response = apiService.getNextVehicleGroupCode(tenantId)
                            val nextId = if (response.isSuccessful) response.body()?.get("nextCode") ?: "" else ""
                            openForm(null, nextId)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) { Icon(Icons.Default.Add, "Add vehicle group") }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else if (groups.isEmpty()) {
                Text("No vehicle groups found", Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groups, key = { it.vehicle_group_id }) { group ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${group.vehicle_group_id} - ${group.group_name}", fontWeight = FontWeight.Bold)
                                    if (group.full_name.isNotBlank()) {
                                        Text(group.full_name, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        "Order: ${group.display_order} · ${if (group.is_active) "Active" else "Inactive"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { openForm(group) }) {
                                    Icon(Icons.Default.Edit, "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = { deleteCandidate = group }) {
                                    Icon(Icons.Default.Delete, "Delete", tint = Color.Red)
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
            title = { Text(if (editingGroup == null) "Add Vehicle Group" else "Edit Vehicle Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(groupId, {}, label = { Text("Group ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(groupName, { groupName = it }, label = { Text("Group Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tamilText, { tamilText = it }, label = { Text("Tamil Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        displayOrder, { displayOrder = it }, label = { Text("Display Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(isActive, { isActive = it })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = groupName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val request = VehicleSettingsGroupRequest(
                                vehicle_group_id = groupId,
                                group_name = groupName.trim(),
                                full_name = fullName.trim(),
                                tamil_text = tamilText.trim(),
                                display_order = displayOrder.toIntOrNull() ?: 0,
                                is_active = isActive
                            )
                            try {
                                val response = if (editingGroup == null) {
                                    apiService.createVehicleSettingGroup(request, tenantId)
                                } else {
                                    apiService.updateVehicleSettingGroup(groupId, request, tenantId)
                                }
                                if (response.isSuccessful) {
                                    showDialog = false
                                    loadGroups()
                                    Toast.makeText(context, "Vehicle group saved", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error saving vehicle group", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    deleteCandidate?.let { group ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Vehicle Group") },
            text = { Text("Delete \"${group.group_name}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            val response = apiService.deleteVehicleSettingGroup(group.vehicle_group_id, tenantId)
                            if (response.isSuccessful) {
                                deleteCandidate = null
                                loadGroups()
                                Toast.makeText(context, "Vehicle group deleted", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error deleting vehicle group", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}