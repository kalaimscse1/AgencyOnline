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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.ui.viewModel.settings.inventory.GodownAddEditViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GodownAddEditScreen(
    navController: NavHostController,
    godownId: String = "",
    viewModel: GodownAddEditViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val isLoading by viewModel.loading.collectAsStateWithLifecycle()
    val godowns by viewModel.godowns.collectAsStateWithLifecycle()
    val editingGodown by viewModel.godown.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()
    val checkingExists by viewModel.checkingExists.collectAsStateWithLifecycle()

    var nextCode by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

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

    LaunchedEffect(Unit) {
        scope.launch { viewModel.loadGodowns() }
        if (!isEdit) {
            scope.launch {
                nextCode = viewModel.getNextGodownCode()
                val maxOrder = viewModel.getMaxOrderByGodown()
                id = nextCode
                displayOrder = (maxOrder + 1).toString()
            }
        }
    }

    LaunchedEffect(godownId) {
        if (isEdit) {
            scope.launch { viewModel.loadGodownForEdit(godownId) }
        } else {
            focusRequesters["name"]?.requestFocus()
        }
    }

    // Observe editingGodown to populate form fields
    LaunchedEffect(editingGodown) {
        if (isEdit && editingGodown != null) {
            val godown = editingGodown!!
            id = godown.godown_id ?:""
            name = godown.godown_name ?:""
            fullName = godown.full_name ?:""
            displayOrder = godown.order_by.toString()
            tamilText = godown.tamil_text ?:""
            underBy = godown.under_by ?:""
            isActive = godown.is_active ?: true

            // Update initial values for change tracking in edit mode
            initialName = godown.godown_name ?:""
            initialFullName = godown.full_name ?:""
            initialTamilText = godown.tamil_text ?:""
            initialDisplayOrder = godown.order_by.toString()
            initialUnderBy = godown.under_by ?:""
            initialIsActive = godown.is_active ?: true
            hasChanges = false
        }
    }

    // Check exists function
    suspend fun checkGodownExists(godownName: String): Boolean {
        return viewModel.checkGodownExists(godownName)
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
            val successResult = viewModel.saveGodown(request, isEdit)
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
                        onClick = { scope.launch { saveGodown() } },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        enabled = name.isNotBlank() && nameExistsError == null && !checkingExists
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