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
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsRequest
import com.resb.agencyonline.model.VehicleSettingsResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleSettingsScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tenantId = sessionManager.getCompanyCode() ?: ""

    var vehicles by remember { mutableStateOf<List<VehicleSettingsResponse>>(emptyList()) }
    var groups by remember { mutableStateOf<List<VehicleSettingsGroup>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleSettingsResponse?>(null) }
    var deleteCandidate by remember { mutableStateOf<VehicleSettingsResponse?>(null) }
    
    var vehicleId by remember { mutableStateOf("") }
    var vehicleName by remember { mutableStateOf("") }
    var vehicleNo by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var isActive by remember { mutableStateOf(true) }
    var groupMenuExpanded by remember { mutableStateOf(false) }

    suspend fun loadData() {
        isLoading = true
        try {
            val vehicleResponse = apiService.getVehicleSettings(tenantId)
            val groupResponse = apiService.getVehicleSettingGroups(tenantId)
            if (vehicleResponse.isSuccessful) vehicles = vehicleResponse.body().orEmpty()
            if (groupResponse.isSuccessful) groups = groupResponse.body().orEmpty()
            if (!vehicleResponse.isSuccessful || !groupResponse.isSuccessful) {
                Toast.makeText(context, "Failed to load vehicle settings", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error loading vehicle settings", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    fun openForm(vehicle: VehicleSettingsResponse? = null, nextId: String = "") {
        editingVehicle = vehicle
        vehicleId = if (vehicle == null) nextId else vehicle.vehicle_id
        vehicleName = vehicle?.vehicle_name.orEmpty()
        vehicleNo = vehicle?.vehicle_no.orEmpty()
        selectedGroupId = vehicle?.vehicle_group?.vehicle_group_id
        isActive = vehicle?.is_active ?: true
        showDialog = true
    }

    LaunchedEffect(Unit) { loadData() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vehicles", color = SurfaceLight) },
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
                            val response = apiService.getNextVehicleCode(tenantId)
                            val nextId = if (response.isSuccessful) response.body()?.get("nextCode") ?: "" else ""
                            openForm(null, nextId)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) { Icon(Icons.Default.Add, "Add vehicle") }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else if (vehicles.isEmpty()) {
                Text("No vehicles found", Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(vehicles, key = { it.vehicle_id }) { vehicle ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${vehicle.vehicle_id} - ${vehicle.vehicle_name}", fontWeight = FontWeight.Bold)
                                    if (vehicle.vehicle_no.isNotBlank()) {
                                        Text(vehicle.vehicle_no, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        "${vehicle.vehicle_group?.group_name ?: "No group"} · ${if (vehicle.is_active) "Active" else "Inactive"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { openForm(vehicle) }) {
                                    Icon(Icons.Default.Edit, "Edit", tint = Color.Gray)
                                }
                                IconButton(onClick = { deleteCandidate = vehicle }) {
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
            title = { Text(if (editingVehicle == null) "Add Vehicle" else "Edit Vehicle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(vehicleId, {}, label = { Text("Vehicle ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(vehicleName, { vehicleName = it }, label = { Text("Vehicle Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(vehicleNo, { vehicleNo = it }, label = { Text("Vehicle Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(
                        expanded = groupMenuExpanded,
                        onExpandedChange = { groupMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = groups.firstOrNull { it.vehicle_group_id == selectedGroupId }?.group_name
                                ?: "Select Vehicle Group",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Vehicle Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(groupMenuExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = groupMenuExpanded,
                            onDismissRequest = { groupMenuExpanded = false }
                        ) {
                            groups.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group.group_name) },
                                    onClick = {
                                        selectedGroupId = group.vehicle_group_id
                                        groupMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(isActive, { isActive = it })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = vehicleName.isNotBlank() && selectedGroupId != null,
                    onClick = {
                        scope.launch {
                            val request = VehicleSettingsRequest(
                                vehicle_id = vehicleId,
                                vehicle_name = vehicleName.trim(),
                                vehicle_no = vehicleNo.trim(),
                                vehicle_group_id = selectedGroupId ?: "",
                                is_active = isActive
                            )
                            try {
                                val response = if (editingVehicle == null) {
                                    apiService.createVehicleSetting(request, tenantId)
                                } else {
                                    apiService.updateVehicleSetting(vehicleId, request, tenantId)
                                }
                                if (response.isSuccessful) {
                                    showDialog = false
                                    loadData()
                                    Toast.makeText(context, "Vehicle saved", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error saving vehicle", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    deleteCandidate?.let { vehicle ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Vehicle") },
            text = { Text("Delete \"${vehicle.vehicle_name}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            val response = apiService.deleteVehicleSetting(vehicle.vehicle_id, tenantId)
                            if (response.isSuccessful) {
                                deleteCandidate = null
                                loadData()
                                Toast.makeText(context, "Vehicle deleted", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error deleting vehicle", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}