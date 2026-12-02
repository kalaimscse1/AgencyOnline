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
import com.resb.agencyonline.model.Tax
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.TaxSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaxAddEditScreen(
    viewModel: TaxSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    taxId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = taxId.isNotBlank()

    var tax by remember { mutableStateOf<Tax?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "taxId" to FocusRequester(),
            "taxName" to FocusRequester(),
            "taxPercentage" to FocusRequester(),
            "cgstPercentage" to FocusRequester(),
            "sgstPercentage" to FocusRequester(),
            "igstPercentage" to FocusRequester()
        )
    }

    var taxCode by remember { mutableStateOf(tax?.tax_id ?: "") }
    var taxName by remember { mutableStateOf(tax?.tax_name ?: "") }
    var taxPercentage by remember { mutableStateOf(tax?.tax_per?.toString() ?: "") }
    var cgstPercentage by remember { mutableStateOf(tax?.cgst_per?.toString() ?: "") }
    var sgstPercentage by remember { mutableStateOf(tax?.sgst_per?.toString() ?: "") }
    var igstPercentage by remember { mutableStateOf(tax?.igst_per?.toString() ?: "") }
    var isActive by remember { mutableStateOf(tax?.is_active ?: true) }

    var taxNameError by remember { mutableStateOf<String?>(null) }
    var taxPercentageError by remember { mutableStateOf<String?>(null) }
    var cgstPercentageError by remember { mutableStateOf<String?>(null) }
    var sgstPercentageError by remember { mutableStateOf<String?>(null) }
    var igstPercentageError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(tax?.tax_name ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkTaxNameExists(inputName)
                nameExistsError = if (!result) {
                    "Tax name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    fun validate(): String? {
        if (taxName.isBlank()) {
            taxNameError = "Tax Name is required"
            return "taxName"
        } else taxNameError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "taxName"
        }

        if (taxPercentage.isBlank()) {
            taxPercentageError = "Tax Percentage is required"
            return "taxPercentage"
        } else if (taxPercentage.toDoubleOrNull() == null) {
            taxPercentageError = "Invalid number"
            return "taxPercentage"
        } else taxPercentageError = null

        if (cgstPercentage.isBlank()) {
            cgstPercentageError = "CGST Percentage is required"
            return "cgstPercentage"
        } else if (cgstPercentage.toDoubleOrNull() == null) {
            cgstPercentageError = "Invalid number"
            return "cgstPercentage"
        } else cgstPercentageError = null

        if (sgstPercentage.isBlank()) {
            sgstPercentageError = "SGST Percentage is required"
            return "sgstPercentage"
        } else if (sgstPercentage.toDoubleOrNull() == null) {
            sgstPercentageError = "Invalid number"
            return "sgstPercentage"
        } else sgstPercentageError = null

        if (igstPercentage.isBlank()) {
            igstPercentageError = "IGST Percentage is required"
            return "igstPercentage"
        } else if (igstPercentage.toDoubleOrNull() == null) {
            igstPercentageError = "Invalid number"
            return "igstPercentage"
        } else igstPercentageError = null

        return null
    }

    // Load tax data if editing
    LaunchedEffect(taxId, uiState) {
        if (isEdit && taxId.isNotBlank()) {
            val state = uiState
            if (state is TaxSettingsViewModel.UiState.Success) {
                val foundTax = state.taxes.find { it.tax_id == taxId }
                if (foundTax != null) {
                    tax = foundTax
                    taxCode = foundTax.tax_id
                    taxName = foundTax.tax_name
                    taxPercentage = foundTax.tax_per.toString()
                    cgstPercentage = foundTax.cgst_per.toString()
                    sgstPercentage = foundTax.sgst_per.toString()
                    igstPercentage = foundTax.igst_per.toString()
                    isActive = foundTax.is_active
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["taxName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Tax" else "Add Tax", color = SurfaceLight) },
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
                value = if (isEdit) taxCode else "",
                onValueChange = {},
                label = "Tax ID",
                focusRequester = focusRequesters["taxId"]!!,
                nextFocusRequester = focusRequesters["taxName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = taxName,
                onValueChange = { newName ->
                    taxName = newName
                    checkNameExists(newName)
                    hasChanges = true
                },
                label = "Tax Name *",
                focusRequester = focusRequesters["taxName"]!!,
                nextFocusRequester = focusRequesters["taxPercentage"],
                isError = taxNameError != null || nameExistsError != null,
                errorMessage = taxNameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = taxPercentage,
                onValueChange = {
                    taxPercentage = it
                    taxPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    hasChanges = true
                },
                label = "Tax Percentage *",
                focusRequester = focusRequesters["taxPercentage"]!!,
                nextFocusRequester = focusRequesters["cgstPercentage"],
                isError = taxPercentageError != null,
                errorMessage = taxPercentageError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = cgstPercentage,
                onValueChange = {
                    cgstPercentage = it
                    cgstPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    hasChanges = true
                },
                label = "CGST Percentage *",
                focusRequester = focusRequesters["cgstPercentage"]!!,
                nextFocusRequester = focusRequesters["sgstPercentage"],
                isError = cgstPercentageError != null,
                errorMessage = cgstPercentageError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = sgstPercentage,
                onValueChange = {
                    sgstPercentage = it
                    sgstPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    hasChanges = true
                },
                label = "SGST Percentage *",
                focusRequester = focusRequesters["sgstPercentage"]!!,
                nextFocusRequester = focusRequesters["igstPercentage"],
                isError = sgstPercentageError != null,
                errorMessage = sgstPercentageError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = igstPercentage,
                onValueChange = {
                    igstPercentage = it
                    igstPercentageError = if (it.toDoubleOrNull() == null && it.isNotBlank()) "Invalid number" else null
                    hasChanges = true
                },
                label = "IGST Percentage *",
                focusRequester = focusRequesters["igstPercentage"]!!,
                isError = igstPercentageError != null,
                errorMessage = igstPercentageError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Active")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it }
                )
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
                            val newTax = Tax(
                                tax_id = taxCode,
                                tax_name = taxName,
                                fullname = taxName,
                                tax_per = taxPercentage.toDoubleOrNull() ?: 0.0,
                                sgst_per = sgstPercentage.toDoubleOrNull() ?: 0.0,
                                cgst_per = cgstPercentage.toDoubleOrNull() ?: 0.0,
                                igst_per = igstPercentage.toDoubleOrNull() ?: 0.0,
                                order_by = tax?.order_by ?: 0L,
                                is_active = isActive
                            )
                            if (isEdit) {
                                viewModel.updateTax(newTax)
                            } else {
                                viewModel.addTax(newTax)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = taxName.isNotBlank() && taxPercentage.isNotBlank() &&
                            taxPercentage.toDoubleOrNull() != null && cgstPercentage.toDoubleOrNull() != null &&
                            sgstPercentage.toDoubleOrNull() != null && igstPercentage.toDoubleOrNull() != null && nameExistsError == null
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
                        viewModel.loadTaxes()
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
                        viewModel.loadTaxes()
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