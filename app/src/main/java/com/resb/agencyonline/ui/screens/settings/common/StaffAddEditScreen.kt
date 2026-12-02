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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.Area
import com.resb.agencyonline.model.Role
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.model.TblStaff
import com.resb.agencyonline.model.TblStaffRequest
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.StaffViewModel
import com.resb.agencyonline.util.AreaDropdown
import com.resb.agencyonline.util.CounterDropdown
import com.resb.agencyonline.util.GodownDropdown
import com.resb.agencyonline.util.RoleDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffAddEditScreen(
    viewModel: StaffViewModel = hiltViewModel(),
    navController: NavHostController,
    staffId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val counters by viewModel.counters.collectAsStateWithLifecycle()
    val godowns by viewModel.godowns.collectAsStateWithLifecycle()
    val roles by viewModel.roles.collectAsStateWithLifecycle()

    val isEdit = staffId.isNotBlank()

    var staff by remember { mutableStateOf<TblStaff?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "staffId" to FocusRequester(),
            "staffName" to FocusRequester(),
            "roleId" to FocusRequester(),
            "address" to FocusRequester(),
            "contactNo" to FocusRequester(),
            "userName" to FocusRequester(),
            "password" to FocusRequester(),
            "commission" to FocusRequester(),
            "counterId" to FocusRequester(),
            "areaId" to FocusRequester(),
            "godownId" to FocusRequester()
        )
    }

    var staffCode by remember { mutableStateOf(staff?.staff_id ?: "") }
    var staffName by remember { mutableStateOf(staff?.staff_name ?: "") }
    var roleId by remember { mutableStateOf(staff?.role_id ?: "") }
    var address by remember { mutableStateOf(staff?.address ?: "") }
    var contactNo by remember { mutableStateOf(staff?.contact_no ?: "") }
    var userName by remember { mutableStateOf(staff?.user_name ?: "") }
    var password by remember { mutableStateOf(staff?.password ?: "") }
    var commission by remember { mutableStateOf(staff?.commission.toString() ?: "") }
    var areaId by remember { mutableStateOf(staff?.area_id ?: 0L) }
    var counterId by remember { mutableStateOf(staff?.counter_id ?: "") }
    var isActive by remember { mutableStateOf(staff?.is_active == 1L) }
    var isBlock by remember { mutableStateOf(staff?.is_block ?: false) }
    var godownId by remember { mutableStateOf(staff?.godown?.godown_id ?: "") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var userNameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var roleError by remember { mutableStateOf<String?>(null) }
    var counterError by remember { mutableStateOf<String?>(null) }
    var godownError by remember { mutableStateOf<String?>(null) }
    var commissionError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(staff?.staff_name ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkStaffNameExists(inputName)
                nameExistsError = if (!result) {
                    "Staff name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    fun validate(): String? {
        if (staffName.isBlank()) {
            nameError = "Name is required"
            return "staffName"
        } else nameError = null

        if (contactNo.isBlank() || contactNo.length < 10) {
            phoneError = "Valid phone number required"
            return "contactNo"
        } else phoneError = null

        if (userName.isBlank()) {
            userNameError = "Username is required"
            return "userName"
        } else userNameError = null

        if (password.isBlank()) {
            passwordError = "Password is required"
            return "password"
        } else passwordError = null

        if (roleId.isBlank()) {
            roleError = "Role is required"
            return "roleId"
        } else roleError = null

        if (counterId.isBlank()) {
            counterError = "Counter is required"
            return "counterId"
        } else counterError = null

        if (godownId.isBlank()) {
            godownError = "Godown is required"
            return "godownId"
        } else godownError = null

        if (commission.isNotBlank() && commission.toDoubleOrNull() == null) {
            commissionError = "Invalid number"
            return "commission"
        } else commissionError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "staffName"
        }

        return null
    }

    // Load staff data if editing
    LaunchedEffect(staffId, uiState) {
        if (isEdit && staffId.isNotBlank()) {
            val state = uiState
            if (state is StaffViewModel.StaffUiState.Success) {
                val foundStaff = state.staff.find { it.staff_id == staffId }
                if (foundStaff != null) {
                    staff = foundStaff
                    staffCode = foundStaff.staff_id
                    staffName = foundStaff.staff_name
                    roleId = foundStaff.role_id
                    address = foundStaff.address
                    contactNo = foundStaff.contact_no
                    userName = foundStaff.user_name
                    password = foundStaff.password
                    commission = foundStaff.commission.toString()
                    areaId = foundStaff.area_id
                    counterId = foundStaff.counter_id
                    isActive = foundStaff.is_active == 1L
                    isBlock = foundStaff.is_block
                    godownId = foundStaff.godown.godown_id
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["staffName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Staff" else "Add Staff", color = SurfaceLight) },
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
                value = if (isEdit) staffCode else "",
                onValueChange = {},
                label = "Staff ID",
                focusRequester = focusRequesters["staffId"]!!,
                nextFocusRequester = focusRequesters["staffName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = staffName,
                onValueChange = { newName ->
                    staffName = newName
                    checkNameExists(newName)
                    hasChanges = true
                },
                label = "Name *",
                focusRequester = focusRequesters["staffName"]!!,
                nextFocusRequester = focusRequesters["roleId"],
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            RoleDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Role *",
                roles = roles,
                selectedRole = roles.find { it.role_id == roleId },
                onRoleSelected = { roleId = it.role_id; hasChanges = true }
            )

            FormTextField(
                value = address,
                onValueChange = { address = it; hasChanges = true },
                label = "Address",
                focusRequester = focusRequesters["address"]!!,
                nextFocusRequester = focusRequesters["contactNo"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = contactNo,
                onValueChange = {
                    contactNo = it
                    phoneError = if (it.length < 10 && it.isNotBlank()) "Invalid phone number" else null
                    hasChanges = true
                },
                label = "Phone *",
                focusRequester = focusRequesters["contactNo"]!!,
                nextFocusRequester = focusRequesters["userName"],
                isError = phoneError != null,
                errorMessage = phoneError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = userName,
                onValueChange = { userName = it; hasChanges = true },
                label = "UserName *",
                focusRequester = focusRequesters["userName"]!!,
                nextFocusRequester = focusRequesters["password"],
                isError = userNameError != null,
                errorMessage = userNameError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = password,
                onValueChange = { password = it; hasChanges = true },
                label = "Password *",
                focusRequester = focusRequesters["password"]!!,
                nextFocusRequester = focusRequesters["commission"],
                isError = passwordError != null,
                errorMessage = passwordError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = commission,
                onValueChange = {
                    commission = it
                    commissionError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    hasChanges = true
                },
                label = "Commission",
                focusRequester = focusRequesters["commission"]!!,
                nextFocusRequester = focusRequesters["counterId"],
                isError = commissionError != null,
                errorMessage = commissionError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            CounterDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Counter *",
                counters = counters,
                selectedCounter = counters.find { it.counter_id == counterId },
                onCounterSelected = { counterId = it.counter_id; hasChanges = true }
            )

            AreaDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Area",
                areas = areas,
                selectedArea = areas.find { it.area_id == areaId },
                onAreaSelected = { areaId = it.area_id; hasChanges = true }
            )

            GodownDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Godown *",
                counters = godowns,
                selectedCounter = godowns.find { it.godown_id == godownId },
                onCounterSelected = { godownId = it.godown_id; hasChanges = true }
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = isBlock,
                    onCheckedChange = { isBlock = it; hasChanges = true }
                )
                Spacer(Modifier.width(8.dp))
                Text("IsBlock")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                            val newStaff = TblStaffRequest(
                                staff_id = staffCode,
                                staff_name = staffName,
                                contact_no = contactNo,
                                address = address,
                                user_name = userName,
                                password = password,
                                role_id = roleId,
                                last_login = "",
                                is_block = isBlock,
                                counter_id = counterId,
                                is_active = if (isActive) 1L else 0L,
                                area_id = areaId,
                                godown_id = godownId,
                                commission = commission.toDoubleOrNull() ?: 0.0
                            )
                            if (isEdit) {
                                viewModel.updateStaff(newStaff)
                            } else {
                                viewModel.addStaff(newStaff)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = staffName.isNotBlank() &&
                            contactNo.isNotBlank() &&
                            userName.isNotBlank() &&
                            password.isNotBlank() &&
                            roleId.isNotBlank() &&
                            counterId.isNotBlank() &&
                            godownId.isNotBlank() &&
                            nameExistsError == null
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg.toString(),
                    onClick = {
                        success = false
                        viewModel.loadStaff()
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
                        viewModel.loadStaff()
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