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
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvAreaGroupViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvAreaGroupAddEditScreen(
    navController: NavHostController,
    groupId: String = "",
    viewModel: InvAreaGroupViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val areaGroups by viewModel.areaGroups.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = groupId.isNotBlank()

    var editingGroup by remember { mutableStateOf<TblInvAreaGroup?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "groupName" to FocusRequester(),
            "fullName" to FocusRequester(),
            "order" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "type" to FocusRequester()
        )
    }

    // Validation errors
    var groupNameError by remember { mutableStateOf<String?>(null) }
    var groupNameExistsError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    val initialGroupName by remember { mutableStateOf(groupName) }
    val initialFullName by remember { mutableStateOf(fullName) }
    val initialTamilText by remember { mutableStateOf(tamilText) }
    val initialDisplayOrder by remember { mutableStateOf(displayOrder) }
    val initialType by remember { mutableStateOf(type) }
    val initialIsActive by remember { mutableStateOf(isActive) }

    // Load data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadAreaGroups()
        focusRequesters["groupName"]?.requestFocus()
    }

    // Generate next code for new group
    LaunchedEffect(Unit) {
        if (groupId.isBlank() && id.isBlank()) {
            val nextCode = viewModel.getNextAreaGroupCode()
            id = nextCode
        }
    }

    // Pre-fill form when editing an existing area group
    LaunchedEffect(areaGroups, groupId) {
        if (isEdit && groupId.isNotBlank() && editingGroup == null) {
            val found = areaGroups.find { it.area_group_id == groupId }
            if (found != null) {
                editingGroup = found
                id = found.area_group_id
                groupName = found.area_group_name
                fullName = found.fullname
                displayOrder = found.order_by.toString()
                tamilText = found.tamil_text
                type = found.type
                isActive = found.is_active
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
    suspend fun checkAreaGroupExists(groupName: String): Boolean {
        try {
            val result = viewModel.checkAreaGroupExists(groupName)
            return !result
        } catch (e: Exception) {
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
        if (groupName.isNotEmpty() && groupName.trim() != initialGroupName.trim()) {
            scope.launch {
                val exists = checkAreaGroupExists(groupName)
                groupNameExistsError = if (exists) "Area group name already exists" else null
            }
        } else {
            groupNameExistsError = null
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
                title = { Text(if (isEdit) "Edit Area Group" else "Add Area Group", color = SurfaceLight) },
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
                nextFocusRequester = focusRequesters["type"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = type,
                onValueChange = { type = it; hasChanges = true },
                label = "Type",
                focusRequester = focusRequesters["type"]!!,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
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
                            val group = TblInvAreaGroup(
                                area_group_id = id,
                                area_group_name = groupName.trim(),
                                fullname = fullName.trim(),
                                order_by = displayOrder.toLongOrNull() ?: 0L,
                                tamil_text = tamilText.trim(),
                                type = type.trim(),
                                is_active = isActive
                            )

                            if (isEdit) {
                                viewModel.updateAreaGroup(group)
                            } else {
                                viewModel.addAreaGroup(group)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = groupName.isNotBlank() && groupNameExistsError == null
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