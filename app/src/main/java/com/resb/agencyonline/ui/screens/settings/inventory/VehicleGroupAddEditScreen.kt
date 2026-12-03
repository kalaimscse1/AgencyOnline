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
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsGroupRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleGroupAddEditScreen(
    navController: NavHostController,
    apiService: ApiService,
    sessionManager: SessionManager,
    groupId: String = ""
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val tenantId = sessionManager.getCompanyCode() ?: ""

    var isLoading by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<VehicleSettingsGroup?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }
    var isCheckingExists by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "groupName" to FocusRequester(),
            "fullName" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "order" to FocusRequester()
        )
    }

    // Validation errors
    var groupNameError by remember { mutableStateOf<String?>(null) }
    var groupNameExistsError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    var initialGroupName by remember { mutableStateOf(groupName) }
    var initialFullName by remember { mutableStateOf(fullName) }
    var initialTamilText by remember { mutableStateOf(tamilText) }
    var initialDisplayOrder by remember { mutableStateOf(displayOrder) }
    var initialIsActive by remember { mutableStateOf(isActive) }

    val isEdit = groupId.isNotBlank()

    // Load group for editing
    suspend fun loadGroupForEdit(groupIdParam: String) {
        isLoading = true
        try {
            val response = apiService.getVehicleSettingGroupById(groupIdParam, tenantId)
            if (response.isSuccessful) {
                val group = response.body()
                editingGroup = group
                id = group?.vehicle_group_id ?:""
                groupName = group?.group_name ?:""
                fullName = group?.full_name ?:""
                tamilText = group?.tamil_text ?:""
                displayOrder = group?.display_order.toString()
                isActive = group?.is_active ?: true

                // Update initial values for change tracking in edit mode
                initialGroupName = group?.group_name ?:""
                initialFullName = group?.full_name ?:""
                initialTamilText = group?.tamil_text ?:""
                initialDisplayOrder = group?.display_order.toString()
                initialIsActive = group?.is_active ?: true
                hasChanges = false
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error loading group: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (isEdit) {
            scope.launch { loadGroupForEdit(groupId) }
        } else {
            focusRequesters["groupName"]?.requestFocus()
        }
    }

    // Generate next code for new group
    LaunchedEffect(Unit) {
        if (!isEdit && id.isBlank() && editingGroup == null) {
            try {
                val response = apiService.getNextVehicleGroupCode(tenantId)
                val nextId = if (response.isSuccessful) response.body()?.get("nextCode") ?: "" else ""
                id = nextId
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Check exists function
    suspend fun checkVehicleGroupExists(groupName: String): Boolean {
        isCheckingExists = true
        try {
            val response = apiService.checkVehicleGroupExists(groupName, tenantId)
            val exists = response.isSuccessful && response.body()?.data == true
            isCheckingExists = false
            return !exists
        } catch (e: Exception) {
            isCheckingExists = false
            return false
        }
    }

    // Validate form
    fun validate(): String? {
        if (groupName.isBlank()) {
            groupNameError = "Group name is required"
            return "groupName"
        } else {
            groupNameError = null
        }

        // Check if name already exists
        if (groupNameExistsError != null) {
            return "groupName"
        }

        return null
    }

    // Check name exists when name changes
    LaunchedEffect(groupName) {
        if (groupName.isNotBlank() && groupName != initialGroupName) {
            scope.launch {
                val exists = checkVehicleGroupExists(groupName)
                groupNameExistsError = if (exists) "Vehicle Group with this name already exists" else null
            }
        } else {
            groupNameExistsError = null
        }
    }

    // Save function
    fun saveGroup() {
        if (groupName.trim().isBlank()) {
            Toast.makeText(context, "Please enter group name", Toast.LENGTH_SHORT).show()
            return
        }

        val request = VehicleSettingsGroupRequest(
            vehicle_group_id = id,
            group_name = groupName.trim(),
            full_name = fullName.trim(),
            tamil_text = tamilText.trim(),
            display_order = displayOrder.toIntOrNull() ?: 0,
            is_active = isActive
        )

        scope.launch {
            try {
                val response = if (!isEdit) {
                    apiService.createVehicleSettingGroup(request, tenantId)
                } else {
                    apiService.updateVehicleSettingGroup(id, request, tenantId)
                }

                if (response.isSuccessful) {
                    success = true
                } else {
                    failed = true
                }
            } catch (e: Exception) {
                failed = true
            }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Vehicle Group" else "Add Vehicle Group", color = SurfaceLight) },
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
                    value = groupName,
                    onValueChange = { newName ->
                        groupName = newName
                        fullName = newName
                        hasChanges = true
                    },
                    label = "Group Name *",
                    focusRequester = focusRequesters["groupName"]!!,
                    nextFocusRequester = focusRequesters["fullName"],
                    isError = groupNameError != null || groupNameExistsError != null,
                    errorMessage = groupNameError ?: groupNameExistsError,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    scope = scope
                )
                FormTextField(
                    value = fullName,
                    onValueChange = { fullName = it; hasChanges = true },
                    label = "Full Name",
                    focusRequester = focusRequesters["fullName"]!!,
                    nextFocusRequester = focusRequesters["tamilText"],
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    scope = scope
                )
                FormTextField(
                    value = tamilText,
                    onValueChange = { tamilText = it; hasChanges = true },
                    label = "Tamil Text",
                    focusRequester = focusRequesters["tamilText"]!!,
                    nextFocusRequester = focusRequesters["order"],
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    scope = scope
                )
                FormTextField(
                    value = displayOrder,
                    onValueChange = { displayOrder = it; hasChanges = true },
                    label = "Display Order",
                    focusRequester = focusRequesters["order"]!!,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    scope = scope
                )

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

                if (isCheckingExists) {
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
                        onClick = {
                            val errorField = validate()
                            if (errorField == null) {
                                scope.launch { saveGroup() }
                            } else {
                                focusRequesters[errorField]?.requestFocus()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        enabled = groupName.isNotBlank() && groupNameExistsError == null && !isCheckingExists
                    ) {
                        Text(if (isEdit) "Update" else "Add")
                    }
                }

                if (success) {
                    SuccessDialogWithButton(
                        title = "Success",
                        description = "Vehicle group saved successfully",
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
                        description = "Save failed",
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