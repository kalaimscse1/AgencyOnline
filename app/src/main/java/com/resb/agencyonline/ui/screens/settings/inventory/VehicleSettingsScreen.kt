package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsRequest
import com.resb.agencyonline.model.VehicleSettingsResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleSettingsScreen(
    onBack: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager,
    drawerState: DrawerState,
    navController: NavHostController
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
    var hasChanges by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var vehicleId by remember { mutableStateOf("") }
    var vehicleName by remember { mutableStateOf("") }
    var vehicleNo by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var isActive by remember { mutableStateOf(true) }

    // Filter vehicles based on search query
    val filteredVehicles = remember(vehicles, searchQuery) {
        vehicles.filter { vehicle ->
            searchQuery.isBlank() ||
            vehicle.vehicle_name.lowercase().contains(searchQuery.lowercase()) ||
            vehicle.vehicle_id.lowercase().contains(searchQuery.lowercase()) ||
            (vehicle.vehicle_group?.group_name ?: "").lowercase().contains(searchQuery.lowercase())
        }
    }

    suspend fun loadData() {
        isLoading = true
        try {
            val vehicleResponse = apiService.getVehicleSettings(tenantId)
            val groupResponse = apiService.getVehicleSettingGroups(tenantId)
            if (vehicleResponse.isSuccessful) vehicles = vehicleResponse.body().orEmpty().sortedBy { it.vehicle_name }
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
        vehicleNo = vehicle?.display_order.toString()
        selectedGroupId = vehicle?.vehicle_group?.vehicle_group_id
        isActive = vehicle?.is_active ?: true
        hasChanges = false
        showDialog = true
    }

    LaunchedEffect(Unit) { loadData() }

    LaunchedEffect(successMessage, errorMessage) {
        if (successMessage != null) {
            if (successMessage!!.contains("successfully") || successMessage!!.contains("saved")) {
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
                title = { Text("Vehicles", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                actions = {
                    IconButton(onClick = {
                        scope.launch { loadData() }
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
                    navController.navigate("vehicle_add_edit")
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) { Icon(Icons.Default.Add, contentDescription = "Add vehicle") }
        },
        bottomBar = {
            BottomAppBar(
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Total: ${filteredVehicles.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = PrimaryGreen)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                placeholder = { Text("Search Vehicles") },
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

                    items(filteredVehicles, key = { it.vehicle_id }) { vehicle ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${vehicle.vehicle_id} ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    if (vehicle.vehicle_name.isNotBlank()) {
                                        Text(vehicle.vehicle_name, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        "${vehicle.vehicle_group?.group_name ?: "No group"} · ${if (vehicle.is_active) "Active" else "Inactive"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                        navController.navigate("vehicle_add_edit/${vehicle.vehicle_id}")
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                    }
                                IconButton(onClick = { deleteCandidate = vehicle }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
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
                scope.launch {
                    loadData()
                }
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
                scope.launch {
                    loadData()
                }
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

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                if (hasChanges) {
                    // Show confirmation dialog for unsaved changes
                }
                showDialog = false
                editingVehicle = null
                vehicleId = ""
                vehicleName = ""
                vehicleNo = ""
                selectedGroupId = null
                isActive = true
                hasChanges = false
            },
            title = { Text(if (editingVehicle == null) "Add Vehicle" else "Edit Vehicle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(vehicleId, {}, label = { Text("Vehicle ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(vehicleName, { vehicleName = it; hasChanges = true }, label = { Text("Vehicle Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(vehicleNo, { vehicleNo = it; hasChanges = true }, label = { Text("Display Order") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                                        hasChanges = true
                                    }
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(isActive, { isActive = it; hasChanges = true })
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
                                display_order = vehicleNo.toIntOrNull() ?: 0,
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
                                    successMessage = "Vehicle saved"
                                    showSuccessDialog = true
                                } else {
                                    errorMessage = "Save failed"
                                    showErrorDialog = true
                                }
                            } catch (e: Exception) {
                                errorMessage = "Error saving vehicle"
                                showErrorDialog = true
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = {
                showDialog = false
                editingVehicle = null
                vehicleId = ""
                vehicleName = ""
                vehicleNo = ""
                selectedGroupId = null
                isActive = true
                hasChanges = false
            }) { Text("Cancel") } }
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
                            }
                        } catch (e: Exception) {
                            // Error handled by error dialog
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}