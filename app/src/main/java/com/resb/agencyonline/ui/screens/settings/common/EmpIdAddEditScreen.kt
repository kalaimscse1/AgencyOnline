package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.EmpId
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.EmpIdSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmpIdAddEditScreen(
    viewModel: EmpIdSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    empId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = empId.isNotBlank()

    var empIdData by remember { mutableStateOf<EmpId?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "empId" to FocusRequester(),
            "empName" to FocusRequester(),
            "fullName" to FocusRequester(),
            "order" to FocusRequester(),
            "posting" to FocusRequester()
        )
    }

    var empIdCode by remember { mutableStateOf(empIdData?.emp_id ?: "") }
    var empName by remember { mutableStateOf(empIdData?.emp_name ?: "") }
    var fullName by remember { mutableStateOf(empIdData?.fullname ?: "") }
    var order by remember { mutableStateOf(empIdData?.order.toString() ?: "0") }
    var posting by remember { mutableStateOf(empIdData?.posting ?: "") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var orderError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(empIdData?.emp_name ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkEmpIdNameExists(inputName)
                nameExistsError = if (!result) {
                    "Employee name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    fun validate(): String? {
        if (empName.isBlank()) {
            nameError = "Employee Name is required"
            return "empName"
        } else nameError = null

        if (order.toIntOrNull() == null) {
            orderError = "Order must be a valid number"
            return "order"
        } else orderError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "empName"
        }

        return null
    }

    // Load empId data if editing
    LaunchedEffect(empId, uiState) {
        if (isEdit && empId.isNotBlank()) {
            val state = uiState
            if (state is EmpIdSettingsViewModel.UiState.Success) {
                val foundEmpId = state.empIds.find { it.emp_id == empId }
                if (foundEmpId != null) {
                    empIdData = foundEmpId
                    empIdCode = foundEmpId.emp_id
                    empName = foundEmpId.emp_name
                    fullName = foundEmpId.fullname
                    order = foundEmpId.order.toString()
                    posting = foundEmpId.posting
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["empName"]?.requestFocus()
    }

    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    LaunchedEffect(msg, errorMsg) {
        val m = msg
        val e = errorMsg
        if (m != null) {
            if (m.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (e != null) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Employee ID" else "Add Employee ID", color = SurfaceLight) },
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
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FormTextField(
                value = if (isEdit) empIdCode else "",
                onValueChange = {},
                label = "Employee ID",
                focusRequester = focusRequesters["empId"]!!,
                nextFocusRequester = focusRequesters["empName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = empName,
                onValueChange = { newName ->
                    empName = newName.uppercase()
                    checkNameExists(newName.uppercase())
                    hasChanges = true
                },
                label = "Employee Name *",
                focusRequester = focusRequesters["empName"]!!,
                nextFocusRequester = focusRequesters["fullName"],
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = fullName,
                onValueChange = { fullName = it.uppercase(); hasChanges = true },
                label = "Full Name",
                focusRequester = focusRequesters["fullName"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = order,
                onValueChange = { order = it.filter { it.isDigit() }; hasChanges = true },
                label = "Order *",
                focusRequester = focusRequesters["order"]!!,
                nextFocusRequester = focusRequesters["posting"],
                isError = orderError != null,
                errorMessage = orderError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = posting,
                onValueChange = { posting = it.uppercase(); hasChanges = true },
                label = "Posting",
                focusRequester = focusRequesters["posting"]!!,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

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
                            val newEmpId = EmpId(
                                emp_id = empIdCode,
                                emp_name = empName,
                                fullname = fullName,
                                order = order.toIntOrNull() ?: 0,
                                posting = posting
                            )
                            if (isEdit) {
                                viewModel.updateEmpId(newEmpId)
                            } else {
                                viewModel.addEmpId(newEmpId)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = empName.isNotBlank() && order.toIntOrNull() != null && nameExistsError == null
                ) {
                    Text(if (isEdit) "Update" else "Save")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg.toString(),
                    onClick = {
                        success = false
                        viewModel.loadEmpIds()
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
                    description = errorMsg.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadEmpIds()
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