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
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.SchemeViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemeAddEditScreen(
    navController: NavHostController,
    schemeId: String = "",
    viewModel: SchemeViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val schemes by viewModel.schemes.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = schemeId.isNotBlank()

    var editingScheme by remember { mutableStateOf<Scheme?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var profit by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "name" to FocusRequester(),
            "fullName" to FocusRequester(),
            "profit" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "order" to FocusRequester()
        )
    }

    // Validation errors
    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    val initialName by remember { mutableStateOf(name) }
    val initialFullName by remember { mutableStateOf(fullName) }
    val initialProfit by remember { mutableStateOf(profit) }
    val initialTamilText by remember { mutableStateOf(tamilText) }
    val initialDisplayOrder by remember { mutableStateOf(displayOrder) }
    val initialIsActive by remember { mutableStateOf(isActive) }

    // Load schemes
    LaunchedEffect(Unit) {
        viewModel.loadSchemes()
        focusRequesters["name"]?.requestFocus()
    }

    // Generate next code for new scheme
    LaunchedEffect(Unit) {
        if (schemeId.isBlank() && id.isBlank()) {
            val nextCode = viewModel.getNextSchemeCode()
            id = nextCode
        }
    }

    // Pre-fill form when editing an existing scheme
    LaunchedEffect(schemes, schemeId) {
        if (isEdit && schemeId.isNotBlank()) {
            val found = schemes.find { it.scheme_id == schemeId }
            if (found != null && editingScheme == null) {
                editingScheme = found
                id = found.scheme_id
                name = found.scheme_name
                fullName = found.full_name
                profit = found.profit.toString()
                tamilText = found.tamil_text
                displayOrder = found.display_order.toString()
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
    suspend fun checkSchemeExists(schemeName: String): Boolean {
        try {
            val result = viewModel.checkSchemeExists(schemeName)
            return !result
        } catch (e: Exception) {
            return false
        }
    }

    // Validate form
    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Scheme name is required"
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
        if (name.isNotEmpty() && name != initialName) {
            scope.launch {
                val exists = checkSchemeExists(name)
                nameExistsError = if (exists) "Scheme name already exists" else null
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Scheme" else "Add Scheme", color = SurfaceLight) },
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
                value = name,
                onValueChange = { newName ->
                    name = newName
                    fullName = newName
                    hasChanges = true
                },
                label = "Scheme Name *",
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
                nextFocusRequester = focusRequesters["profit"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = profit,
                onValueChange = { profit = it; hasChanges = true },
                label = "Profit %",
                focusRequester = focusRequesters["profit"]!!,
                nextFocusRequester = focusRequesters["tamilText"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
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
                            val scheme = Scheme(
                                scheme_id = id,
                                scheme_name = name.trim(),
                                full_name = fullName.trim(),
                                profit = profit.toDoubleOrNull() ?: 0.0,
                                tamil_text = tamilText.trim(),
                                display_order = displayOrder.toIntOrNull() ?: 0,
                                is_active = isActive
                            )

                            if (isEdit) {
                                viewModel.updateScheme(scheme)
                            } else {
                                viewModel.addScheme(scheme)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = name.isNotBlank() && nameExistsError == null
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
                        viewModel.loadSchemes()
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
                        viewModel.loadSchemes()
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