package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsRequest
import com.resb.agencyonline.model.VehicleSettingsResponse
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.ui.viewModel.settings.inventory.VehicleAddEditViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleAddEditScreen(
    navController: NavHostController,
    vehicleId: String = "",
    viewModel: VehicleAddEditViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val isLoading by viewModel.loading.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val editingVehicle by viewModel.vehicle.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()
    val checkingExists by viewModel.checkingExists.collectAsStateWithLifecycle()

    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var vehicleName by remember { mutableStateOf("") }
    var vehicleNo by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<VehicleSettingsGroup?>(null) }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "vehicleName" to FocusRequester(),
            "vehicleNo" to FocusRequester(),
            "group" to FocusRequester()
        )
    }

    // Dropdown expanded state
    var groupExpanded by remember { mutableStateOf(false) }

    // Validation errors
    var vehicleNameError by remember { mutableStateOf<String?>(null) }
    var vehicleNameExistsError by remember { mutableStateOf<String?>(null) }
    var groupError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    var initialVehicleName by remember { mutableStateOf(vehicleName) }
    var initialVehicleNo by remember { mutableStateOf(vehicleNo) }
    var initialSelectedGroup by remember { mutableStateOf(selectedGroup) }
    var initialIsActive by remember { mutableStateOf(isActive) }

    val isEdit = vehicleId.isNotBlank()

    LaunchedEffect(Unit) {
        scope.launch { viewModel.loadGroups() }
    }

    LaunchedEffect(vehicleId) {
        if (isEdit) {
            scope.launch { viewModel.loadVehicleForEdit(vehicleId) }
        } else {
            focusRequesters["vehicleName"]?.requestFocus()
        }
    }

    // Generate next code for new vehicle
    LaunchedEffect(Unit) {
        if (!isEdit && id.isBlank() && editingVehicle == null) {
            scope.launch {
                id = viewModel.getNextVehicleCode()
            }
        }
    }

    // Observe editingVehicle to populate form fields
    LaunchedEffect(editingVehicle) {
        if (isEdit && editingVehicle != null) {
            val vehicle = editingVehicle!!
            id = vehicle.vehicle_id ?:""
            vehicleName = vehicle.vehicle_name ?:""
            vehicleNo = vehicle.display_order.toString()
            selectedGroup = groups.find { g -> g.vehicle_group_id == vehicle.vehicle_group?.vehicle_group_id }
            isActive = vehicle.is_active ?: true

            // Update initial values for change tracking in edit mode
            initialVehicleName = vehicle.vehicle_name ?:""
            initialVehicleNo = vehicle.display_order.toString()
            initialSelectedGroup = groups.find { g -> g.vehicle_group_id == vehicle.vehicle_group?.vehicle_group_id }
            initialIsActive = vehicle.is_active ?: true
            hasChanges = false
        }
    }

    // Check exists function
    suspend fun checkVehicleExists(vehicleName: String, vehicleGroupId: String): Boolean {
        return viewModel.checkVehicleExists(vehicleName, vehicleGroupId)
    }

    // Validate form
    fun validate(): String? {
        if (vehicleName.isBlank()) {
            vehicleNameError = "Vehicle name is required"
            return "vehicleName"
        } else {
            vehicleNameError = null
        }

        if (selectedGroup == null) {
            groupError = "Please select vehicle group"
            return "group"
        } else {
            groupError = null
        }

        // Check if name already exists
        if (vehicleNameExistsError != null) {
            return "vehicleName"
        }

        return null
    }

    // Check name exists when name changes
    LaunchedEffect(vehicleName) {
        if (vehicleName.isNotBlank() && vehicleName != initialVehicleName && selectedGroup != null) {
            scope.launch {
                val exists = checkVehicleExists(vehicleName.trim(), selectedGroup!!.vehicle_group_id)
                vehicleNameExistsError = if (exists) "Vehicle with this name already exists" else null
            }
        } else {
            vehicleNameExistsError = null
        }
    }

    // Back handler with confirmation for unsaved changes
    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    // Save function
    fun saveVehicle() {
        val errorField = validate()
        if (errorField != null) {
            focusRequesters[errorField]?.requestFocus()
            return
        }

        // Check for duplicate

        val request = VehicleSettingsRequest(
            vehicle_id = id,
            vehicle_name = vehicleName.trim(),
            display_order = vehicleNo.toIntOrNull() ?: 0,
            vehicle_group_id = selectedGroup!!.vehicle_group_id,
            is_active = isActive
        )

        scope.launch {
            val successResult = viewModel.saveVehicle(request, isEdit)
            if (successResult) {
                success = true
            } else {
                failed = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Vehicle" else "Add Vehicle", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { showBackConfirmation = true }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryGreen)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormTextField(
                    value = vehicleName,
                    onValueChange = { newName ->
                        vehicleName = newName
                        hasChanges = true
                    },
                    label = "Vehicle Name *",
                    focusRequester = focusRequesters["vehicleName"]!!,
                    nextFocusRequester = focusRequesters["vehicleNo"],
                    isError = vehicleNameError != null || vehicleNameExistsError != null,
                    errorMessage = vehicleNameError ?: vehicleNameExistsError,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    scope = scope
                )
                FormTextField(
                    value = vehicleNo,
                    onValueChange = { vehicleNo = it; hasChanges = true },
                    label = "Display Order",
                    focusRequester = focusRequesters["vehicleNo"]!!,
                    nextFocusRequester = focusRequesters["group"],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    scope = scope
                )

                // Vehicle Group Dropdown
                ExposedDropdownMenuBox(
                    expanded = groupExpanded,
                    onExpandedChange = { groupExpanded = it }
                ) {
                    OutlinedTextField(
                        selectedGroup?.group_name ?: "Select Vehicle Group *",
                        {},
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequesters["group"]!!)
                            .menuAnchor(),
                        readOnly = true,
                        label = { Text("Vehicle Group *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                        isError = groupError != null
                    )
                    ExposedDropdownMenu(
                        expanded = groupExpanded,
                        onDismissRequest = { groupExpanded = false }
                    ) {
                        groups.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.group_name) },
                                onClick = {
                                    selectedGroup = group
                                    groupExpanded = false
                                    hasChanges = true
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it; hasChanges = true }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Active", fontSize = 16.sp)
                }

                if (checkingExists) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking for duplicates...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showBackConfirmation = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { scope.launch { saveVehicle() } },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        enabled = vehicleName.isNotBlank() && vehicleNameExistsError == null && selectedGroup != null && !checkingExists
                    ) {
                        Text(if (isEdit) "Update" else "Save")
                    }
                }

                if (success) {
                    SuccessDialogWithButton(
                        title = "Success",
                        description = successMessage.toString(),
                        onClick = {
                            success = false
                            navController.popBackStack()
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
                                hasChanges = false
                                navController.popBackStack()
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
            }
        }
    }
}