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
import com.resb.agencyonline.model.TblVoucherType
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.VoucherTypeSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherTypeAddEditScreen(
    viewModel: VoucherTypeSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    voucherTypeId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = voucherTypeId.isNotBlank()

    var voucherType by remember { mutableStateOf<TblVoucherType?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "voucherTypeId" to FocusRequester(),
            "voucherTypeName" to FocusRequester()
        )
    }

    var voucherTypeCode by remember { mutableStateOf(voucherType?.voucher_Type_id ?: "") }
    var voucherTypeName by remember { mutableStateOf(voucherType?.voucher_type_name ?: "") }
    var isActive by remember { mutableStateOf(voucherType?.is_active ?: true) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(voucherType?.voucher_type_name ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkVoucherTypeNameExists(inputName)
                nameExistsError = if (!result) {
                    "Voucher type name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    fun validate(): String? {
        if (voucherTypeName.isBlank()) {
            nameError = "Voucher Type Name is required"
            return "voucherTypeName"
        } else nameError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "voucherTypeName"
        }

        return null
    }

    // Load voucher type data if editing
    LaunchedEffect(voucherTypeId, uiState) {
        if (isEdit && voucherTypeId.isNotBlank()) {
            val state = uiState
            if (state is VoucherTypeSettingsViewModel.UiState.Success) {
                val foundVoucherType = state.voucherTypes.find { it.voucher_Type_id == voucherTypeId }
                if (foundVoucherType != null) {
                    voucherType = foundVoucherType
                    voucherTypeCode = foundVoucherType.voucher_Type_id
                    voucherTypeName = foundVoucherType.voucher_type_name
                    isActive = foundVoucherType.is_active
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["voucherTypeName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Voucher Type" else "Add Voucher Type", color = SurfaceLight) },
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
                value = if (isEdit) voucherTypeCode else "",
                onValueChange = {},
                label = "Voucher Type ID",
                focusRequester = focusRequesters["voucherTypeId"]!!,
                nextFocusRequester = focusRequesters["voucherTypeName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = voucherTypeName,
                onValueChange = { newName ->
                    voucherTypeName = newName.uppercase()
                    checkNameExists(newName.uppercase())
                    hasChanges = true
                },
                label = "Voucher Type Name *",
                focusRequester = focusRequesters["voucherTypeName"]!!,
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Characters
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
                    onCheckedChange = { isActive = it; hasChanges = true }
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
                            val newVoucherType = TblVoucherType(
                                voucher_Type_id = voucherTypeCode,
                                voucher_type_name = voucherTypeName,
                                is_active = isActive
                            )
                            if (isEdit) {
                                viewModel.updateVoucherType(newVoucherType)
                            } else {
                                viewModel.addVoucherType(newVoucherType)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = voucherTypeName.isNotBlank() && nameExistsError == null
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
                        viewModel.loadVoucherTypes()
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
                        viewModel.loadVoucherTypes()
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