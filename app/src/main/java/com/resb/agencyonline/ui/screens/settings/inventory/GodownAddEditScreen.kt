package com.resb.agencyonline.ui.screens.settings.inventory

import android.util.Log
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GodownAddEditScreen(
    navController: NavHostController,
    apiService: ApiService,
    sessionManager: SessionManager,
    godownId: String = ""
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val tenantId = sessionManager.getCompanyCode() ?: ""
    var godowns by remember { mutableStateOf<List<TblGodown>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var editingGodown by remember { mutableStateOf<TblGodown?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }
    var isCheckingExists by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var underBy by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "name" to FocusRequester(),
            "fullName" to FocusRequester(),
            "order" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "underBy" to FocusRequester()
        )
    }

    // Dropdown expanded state
    var underByExpanded by remember { mutableStateOf(false) }

    // Validation errors
    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    var initialName by remember { mutableStateOf(name) }
    var initialFullName by remember { mutableStateOf(fullName) }
    var initialTamilText by remember { mutableStateOf(tamilText) }
    var initialDisplayOrder by remember { mutableStateOf(displayOrder) }
    var initialUnderBy by remember { mutableStateOf(underBy) }
    var initialIsActive by remember { mutableStateOf(isActive) }

    val isEdit = godownId.isNotBlank()

    // Load godowns for dropdown and editing
    suspend fun loadGodowns() {
        isLoading = true
        try {
            val response = apiService.getAllGodowns(tenantId)
            if (response.isSuccessful) {
                godowns = response.body() ?: emptyList()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error loading godowns: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    // Load godown for editing
    suspend fun loadGodownForEdit(godownIdParam: String) {
        isLoading = true
        try {
            val response = apiService.getGodownById(godownIdParam, tenantId)
            if (response.isSuccessful) {
                val godown = response.body()
                editingGodown = godown
                id = godown?.godown_id ?:""
                name = godown?.godown_name ?:""
                fullName = godown?.full_name ?:""
                displayOrder = godown?.order_by.toString()
                tamilText = godown?.tamil_text ?:""
                underBy = godown?.under_by ?:""
                isActive = godown?.is_active ?: true

                // Update initial values for change tracking in edit mode
                initialName = godown?.godown_name ?:""
                initialFullName = godown?.full_name ?:""
                initialTamilText = godown?.tamil_text ?:""
                initialDisplayOrder = godown?.order_by.toString()
                initialUnderBy = godown?.under_by ?:""
                initialIsActive = godown?.is_active ?: true
                hasChanges = false
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error loading godown: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        scope.launch { loadGodowns() }
    }
    LaunchedEffect(godownId) {
        if (isEdit) {
            scope.launch { loadGodownForEdit(godownId) }
        } else {
            focusRequesters["name"]?.requestFocus()
        }
    }

    // Generate next code for new godown
    LaunchedEffect(Unit) {
        if (!isEdit && id.isBlank() && editingGodown == null) {
            try {
                val codeRes = apiService.getNextGodownCode(tenantId)
                val nextCode = if (codeRes.isSuccessful) codeRes.body()?.get("nextCode") ?: "" else ""
                val orderRes = apiService.getMaxOrderByGodown(tenantId)
                val maxOrder = if (orderRes.isSuccessful) orderRes.body()?.get("order_by") ?: 0L else 0L
                id = nextCode
                displayOrder = (maxOrder + 1).toString()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Check exists function
    suspend fun checkGodownExists(godownName: String): Boolean {
        isCheckingExists = true
        try {
            val response = apiService.checkExistsOrNotGodown(godownName, tenantId)
            val exists = response.isSuccessful && (response.body()?.data == true)
            isCheckingExists = false
            return !exists
        } catch (e: Exception) {
            isCheckingExists = false
            return false
        }
    }

    // Validate form
    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Godown name is required"
            return "name"
        } else {
            nameError = null
        }

        // Check if name already exists
        if (nameExistsError != null) {
            return "name"
        }

        return null
    }

    // Check name exists when name changes
    LaunchedEffect(name) {
        if (name.isNotBlank() && name.trim() != initialName) {
            scope.launch {
                val exists = checkGodownExists(name)
                nameExistsError = if (exists) "Godown name already exists" else null
            }
        } else {
            nameExistsError = null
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
    fun saveGodown() {
        val errorField = validate()
        if (errorField != null) {
            focusRequesters[errorField]?.requestFocus()
            return
        }

        val request = TblGodown(
            godown_id = id,
            godown_name = name.trim(),
            full_name = fullName.trim(),
            order_by = displayOrder.toLongOrNull() ?: 0L,
            tamil_text = tamilText.trim(),
            under_by = underBy,
            is_active = isActive
        )

        scope.launch {
            try {
                val response = if (!isEdit) {
                    apiService.addGodown(request, tenantId)
                } else {
                    apiService.updateGodown(id, request, tenantId)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Godown" else "Add Godown", color = SurfaceLight) },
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
                    value = name,
                    onValueChange = { newName ->
                        name = newName
                        fullName = newName
                        hasChanges = true
                    },
                    label = "Godown Name *",
                    focusRequester = focusRequesters["name"]!!,
                    nextFocusRequester = focusRequesters["fullName"],
                    isError = nameError != null || nameExistsError != null,
                    errorMessage = nameError ?: nameExistsError,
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
                    nextFocusRequester = focusRequesters["underBy"],
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    scope = scope
                )

                // Under By Dropdown
                ExposedDropdownMenuBox(
                    expanded = underByExpanded,
                    onExpandedChange = { underByExpanded = it }
                ) {
                    val selectedParentName = if (underBy.isBlank()) "Primary" else godowns.find { it.godown_id == underBy }?.godown_name ?: "Primary"
                    OutlinedTextField(
                        selectedParentName,
                        {},
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequesters["underBy"]!!)
                            .menuAnchor(),
                        readOnly = true,
                        label = { Text("Under By") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = underByExpanded) }
                    )
                    ExposedDropdownMenu(
                        expanded = underByExpanded,
                        onDismissRequest = { underByExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Primary") },
                            onClick = {
                                underBy = ""
                                underByExpanded = false
                                hasChanges = true
                            }
                        )
                        // Filter out the godown currently being edited
                        godowns.filter { editingGodown == null || it.godown_id != editingGodown?.godown_id }.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.godown_name) },
                                onClick = {
                                    underBy = g.godown_id
                                    underByExpanded = false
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
                        onClick = { scope.launch { saveGodown() } },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        enabled = name.isNotBlank() && nameExistsError == null && !isCheckingExists
                    ) {
                        Text(if (isEdit) "Update" else "Add")
                    }
                }

                if (success) {
                    SuccessDialogWithButton(
                        title = "Success",
                        description = "Godown saved successfully",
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