package com.resb.agencyonline.ui.screens.settings.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.StaffViewModel
import com.resb.agencyonline.util.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffSettingsScreen(
    onBackPressed: () -> Unit,
    viewModel: StaffViewModel = hiltViewModel(),
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<TblStaffRequest?>(null) }
    var staffToDelete by remember { mutableStateOf<TblStaff?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val counters by viewModel.counters.collectAsStateWithLifecycle()
    val godowns by viewModel.godowns.collectAsStateWithLifecycle()
    val roles by viewModel.roles.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    
    // Handle messages
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Staff Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack, contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        val nextCode = viewModel.getNextStaffCode()
                        editingStaff = TblStaffRequest(
                            staff_id = nextCode,
                            staff_name = "",
                            contact_no = "",
                            address = "",
                            user_name = "",
                            password = "",
                            role_id = "",
                            last_login = "",
                            is_block = false,
                            counter_id = "",
                            is_active = 1L,
                            area_id = 0L,
                            godown_id = "",
                            commission = 0.0
                        )
                        showAddDialog = true
                    }
                },
                containerColor = PrimaryGreen,
            ) {
                Icon(
                    Icons.Default.Add, contentDescription = "Add Staff",
                    tint = SurfaceLight
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.staff) { staff ->
                    StaffCard(
                        staff = staff,
                        onEdit = {
                            editingStaff = TblStaffRequest(
                                staff_id = staff.staff_id,
                                staff_name = staff.staff_name,
                                contact_no = staff.contact_no,
                                address = staff.address,
                                user_name = staff.user_name,
                                password = staff.password,
                                role_id = staff.role_id,
                                last_login = "",
                                is_block = staff.is_block,
                                counter_id = staff.counter_id,
                                is_active = staff.is_active,
                                area_id = staff.area_id,
                                godown_id = staff.godown.godown_id,
                                commission = staff.commission
                            )
                            showAddDialog = true
                        },
                        onDelete = { staffToDelete = staff }
                    )
                }
            }
        }
    }

    if (showAddDialog && editingStaff != null) {
        val isEdit = uiState.staff.any { it.staff_id == editingStaff?.staff_id }
        StaffDialog(
            staffRequest = editingStaff!!,
            isEdit = isEdit,
            onDismiss = { showAddDialog = false; editingStaff = null },
            onConfirm = { staff ->
                if (!isEdit) {
                    viewModel.addStaff(staff)
                } else {
                    viewModel.updateStaff(staff)
                }
                showAddDialog = false
                editingStaff = null
            },
            areas = areas,
            counters = counters,
            godowns = godowns,
            roles = roles
        )
    }

    staffToDelete?.let { staff ->
        AlertDialog(
            onDismissRequest = { staffToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Are you sure you want to delete staff '${staff.staff_name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStaff(staff.staff_id)
                        staffToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { staffToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StaffCard(
    staff: TblStaff,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MobileOptimizedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${staff.staff_id} - ${staff.staff_name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = staff.role,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = staff.address,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = staff.contact_no,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row{
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = BluePrimary)
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun StaffDialog(
    staffRequest: TblStaffRequest,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (TblStaffRequest) -> Unit,
    areas: List<Area>,
    counters: List<TblCounter>,
    godowns: List<TblGodown>,
    roles: List<Role>
) {
    var name by remember { mutableStateOf(staffRequest.staff_name) }
    var role by remember { mutableStateOf(staffRequest.role_id) }
    var phone by remember { mutableStateOf(staffRequest.contact_no) }
    var address by remember { mutableStateOf(staffRequest.address) }
    var userName by remember { mutableStateOf(staffRequest.user_name) }
    var password by remember { mutableStateOf(staffRequest.password) }
    var commission by remember { mutableStateOf(staffRequest.commission.toString()) }
    var areaId by remember { mutableStateOf(staffRequest.area_id) }
    var counterId by remember { mutableStateOf(staffRequest.counter_id) }
    var isActive by remember { mutableStateOf(staffRequest.is_active) }
    var isBlock by remember { mutableStateOf(staffRequest.is_block) }
    var godownId by remember { mutableStateOf(staffRequest.godown_id) }

    var phoneError by remember { mutableStateOf<String?>(null) }
    var commissionError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEdit) "Add Staff" else "Edit Staff") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = staffRequest.staff_id,
                    onValueChange = {},
                    label = { Text("Staff ID") },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                RoleDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "Select Role",
                    roles = roles,
                    selectedRole = roles.find { it.role_id == role },
                    onRoleSelected = { role = it.role_id },
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { 
                        phone = it
                        phoneError = if (it.length < 10 && it.isNotBlank()) "Invalid phone number" else null
                    },
                    label = { Text("Phone") },
                    isError = phoneError != null,
                    supportingText = { phoneError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    )
                )
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("UserName") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    )
                )
                OutlinedTextField(
                    value = commission,
                    onValueChange = { 
                        commission = it
                        commissionError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    },
                    label = { Text("Commission") },
                    isError = commissionError != null,
                    supportingText = { commissionError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                CounterDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "Select Counter",
                    counters = counters,
                    selectedCounter = counters.find { it.counter_id == counterId },
                    onCounterSelected = { counterId = it.counter_id },
                )
                AreaDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "Select Area",
                    areas = areas,
                    selectedArea = areas.find { it.area_id == areaId },
                    onAreaSelected = { areaId = it.area_id },
                )
                GodownDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = "Select Godown",
                    counters = godowns,
                    selectedCounter = godowns.find { it.godown_id == godownId },
                    onCounterSelected = { godownId = it.godown_id },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = isBlock,
                        onCheckedChange = { isBlock = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("IsBlock")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = isActive == 1L,
                        onCheckedChange = { isActive = if (it) 1L else 0L }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Active")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        TblStaffRequest(
                            staff_id = staffRequest.staff_id,
                            staff_name = name,
                            contact_no = phone,
                            address = address,
                            user_name = userName,
                            password = password,
                            role_id = role,
                            last_login = "",
                            is_block = isBlock,
                            counter_id = counterId,
                            is_active = isActive,
                            area_id = areaId,
                            godown_id = godownId,
                            commission = commission.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                enabled = name.isNotBlank() &&
                        phone.isNotBlank() &&
                        userName.isNotBlank() &&
                        password.isNotBlank() &&
                        role != "" &&
                        counterId.isNotBlank() &&
                        godownId.isNotBlank()
            ) {
                Text(if (!isEdit) "Add" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
