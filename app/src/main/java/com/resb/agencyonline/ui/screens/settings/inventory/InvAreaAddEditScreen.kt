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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblInvAreaGroup
import com.resb.agencyonline.model.TblInvAreaRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvAreaViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvAreaAddEditScreen(
    navController: NavHostController,
    areaId: String = "",
    viewModel: InvAreaViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val areaGroups by viewModel.areaGroups.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = areaId.isNotBlank()

    var editingArea by remember { mutableStateOf<TblInvAreaResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var areaName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var selectedAreaGroup by remember { mutableStateOf<TblInvAreaGroup?>(null) }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "areaName" to FocusRequester(),
            "fullName" to FocusRequester(),
            "order" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "areaGroup" to FocusRequester()
        )
    }

    // Dropdown expanded state
    var areaGroupExpanded by remember { mutableStateOf(false) }

    // Validation errors
    var areaNameError by remember { mutableStateOf<String?>(null) }
    var areaNameExistsError by remember { mutableStateOf<String?>(null) }
    var areaGroupError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    val initialAreaName by remember { mutableStateOf(areaName) }
    val initialFullName by remember { mutableStateOf(fullName) }
    val initialTamilText by remember { mutableStateOf(tamilText) }
    val initialDisplayOrder by remember { mutableStateOf(displayOrder) }
    val initialAreaGroup by remember { mutableStateOf(selectedAreaGroup) }
    val initialIsActive by remember { mutableStateOf(isActive) }

    // Load data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadAreas()
        viewModel.loadAreaGroups()
        focusRequesters["areaName"]?.requestFocus()
    }

    // Generate next code for new area
    LaunchedEffect(Unit) {
        if (areaId.isBlank() && id.isBlank()) {
            val nextCode = viewModel.getNextAreaCode()
            id = nextCode
        }
    }

    // Pre-fill form when editing an existing area
    LaunchedEffect(areas, areaGroups, areaId) {
        if (isEdit && areaId.isNotBlank()) {
            val found = areas.find { it.area_id == areaId }
            if (found != null) {
                if (editingArea == null) {
                    editingArea = found
                    id = found.area_id
                    areaName = found.area_name
                    fullName = found.fullname
                    displayOrder = found.order_by.toString()
                    tamilText = found.tamil_text
                    isActive = found.is_active
                }
                if (selectedAreaGroup == null) {
                    selectedAreaGroup = areaGroups.find { it.area_group_id == found.area_group.area_group_id }
                }
            }
        }
    }

    // Observe error/success messages
    LaunchedEffect(successMessage, errorMessage) {
        if (successMessage != null) {
            if (successMessage!!.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (errorMessage != null) {
            failed = true
        }
    }

    // Check exists function
    suspend fun checkAreaExists(areaName: String, areaGroupId: String): Boolean {
        try {
            val result = viewModel.checkAreaExists(areaName, areaGroupId)
            return !result
        } catch (e: Exception) {
            return false
        }
    }

    // Validate form
    fun validate(): String? {
        if (areaName.isBlank()) {
            areaNameError = "Area name is required"
            return "areaName"
        } else {
            areaNameError = null
        }

        if (selectedAreaGroup == null) {
            areaGroupError = "Please select area group"
            return "areaGroup"
        } else {
            areaGroupError = null
        }

        // Check if name already exists
        if (areaNameExistsError != null) {
            return "areaName"
        }

        return null
    }

    // Check name exists when name changes
    LaunchedEffect(areaName) {
        if (areaName.isNotEmpty() && areaName != initialAreaName && selectedAreaGroup != null) {
            scope.launch {
                val exists = checkAreaExists(areaName, selectedAreaGroup!!.area_group_id)
                areaNameExistsError = if (exists) "Area name already exists" else null
            }
        } else {
            areaNameExistsError = null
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
                title = { Text(if (isEdit) "Edit Area" else "Add Area", color = SurfaceLight) },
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
                value = areaName,
                onValueChange = { newName ->
                    areaName = newName
                    hasChanges = true
                },
                label = "Area Name *",
                focusRequester = focusRequesters["areaName"]!!,
                nextFocusRequester = focusRequesters["fullName"],
                isError = areaNameError != null || areaNameExistsError != null,
                errorMessage = areaNameError ?: areaNameExistsError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = fullName,
                onValueChange = { fullName = it; hasChanges = true },
                label = "Full Name",
                focusRequester = focusRequesters["fullName"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = displayOrder,
                onValueChange = { displayOrder = it; hasChanges = true },
                label = "Order By",
                focusRequester = focusRequesters["order"]!!,
                nextFocusRequester = focusRequesters["tamilText"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = tamilText,
                onValueChange = { tamilText = it; hasChanges = true },
                label = "Tamil Text",
                focusRequester = focusRequesters["tamilText"]!!,
                nextFocusRequester = focusRequesters["areaGroup"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )

            // Area Group Dropdown
            ExposedDropdownMenuBox(
                expanded = areaGroupExpanded,
                onExpandedChange = { areaGroupExpanded = it }
            ) {
                OutlinedTextField(
                    selectedAreaGroup?.area_group_name ?: "Select Area Group *",
                    {},
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["areaGroup"]!!)
                        .menuAnchor(),
                    readOnly = true,
                    label = { Text("Area Group *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaGroupExpanded) },
                    isError = areaGroupError != null
                )
                ExposedDropdownMenu(
                    expanded = areaGroupExpanded,
                    onDismissRequest = { areaGroupExpanded = false }
                ) {
                    areaGroups.forEach { group ->
                        DropdownMenuItem(
                            text = { Text(group.area_group_name) },
                            onClick = {
                                selectedAreaGroup = group
                                areaGroupExpanded = false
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
                Text("Active")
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
                            val request = TblInvAreaRequest(
                                area_id = id,
                                area_name = areaName.trim(),
                                fullname = fullName.trim(),
                                order_by = displayOrder.toLongOrNull() ?: 0L,
                                tamil_text = tamilText.trim(),
                                area_group_id = selectedAreaGroup!!.area_group_id,
                                is_active = isActive
                            )

                            if (isEdit) {
                                viewModel.updateArea(request)
                            } else {
                                viewModel.addArea(request)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = areaName.isNotBlank() && areaNameExistsError == null && selectedAreaGroup != null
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
                        viewModel.loadAreas()
                        viewModel.loadAreaGroups()
                        viewModel.clearMessages()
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
                        viewModel.loadAreas()
                        viewModel.loadAreaGroups()
                        viewModel.clearMessages()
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