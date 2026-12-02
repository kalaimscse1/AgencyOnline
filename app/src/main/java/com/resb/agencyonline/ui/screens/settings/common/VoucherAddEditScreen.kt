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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.model.TblVoucherRequest
import com.resb.agencyonline.model.TblVoucherResponse
import com.resb.agencyonline.model.TblVoucherType
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.VoucherSettingsViewModel
import com.resb.agencyonline.util.CounterDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.util.VoucherTypeDropdown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherAddEditScreen(
    viewModel: VoucherSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    voucherId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val counters by viewModel.counters.collectAsStateWithLifecycle()
    val voucherTypes by viewModel.voucherTypes.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = voucherId.isNotBlank()

    var voucherData by remember { mutableStateOf<TblVoucherResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "voucherId" to FocusRequester(),
            "voucherName" to FocusRequester(),
            "voucherPrefix" to FocusRequester(),
            "voucherSuffix" to FocusRequester(),
            "startingNo" to FocusRequester(),
            "barcodePrefix" to FocusRequester(),
            "barcodeStartingNo" to FocusRequester(),
            "barcodeSize" to FocusRequester(),
            "counter" to FocusRequester(),
            "voucherType" to FocusRequester()
        )
    }

    // Text fields
    var voucherCode by remember { mutableStateOf(voucherData?.voucher_id ?: "") }
    var voucherName by remember { mutableStateOf(voucherData?.voucher_name ?: "") }
    var voucherPrefix by remember { mutableStateOf(voucherData?.voucher_prefix ?: "") }
    var voucherSuffix by remember { mutableStateOf(voucherData?.voucher_suffix ?: "") }
    var startingNo by remember { mutableStateOf(voucherData?.starting_no ?: "1") }
    var barcodePrefix by remember { mutableStateOf(voucherData?.barcode_prefix ?: "") }
    var barcodeStartingNo by remember { mutableStateOf(voucherData?.barcode_starting_no ?: "") }
    var barcodeSize by remember { mutableStateOf(voucherData?.barcode_size.toString() ?: "0") }

    // Dropdowns and Switch
    var counterId by remember { mutableStateOf(voucherData?.counter?.counter_id ?: "0") }
    var voucherTypeId by remember { mutableStateOf(voucherData?.voucher_type ?: "") }
    var isActive by remember { mutableStateOf(voucherData?.is_active ?: true) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var counterError by remember { mutableStateOf<String?>(null) }
    var typeError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(voucherData?.voucher_name ?: "") }
    val initialCounterId by remember { mutableStateOf(voucherData?.counter?.counter_id ?: "0") }
    val initialVoucherTypeId by remember { mutableStateOf(voucherData?.voucher_type ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkNameExists(inputName: String, counter: String, vType: String) {
        if (inputName.isNotBlank() && (inputName != initialName || counter != initialCounterId || vType != initialVoucherTypeId)) {
            scope.launch {
                val result = viewModel.checkVoucherNameExists(inputName, counter, vType)
                nameExistsError = if (!result) {
                    "Voucher name already exists for this counter and type"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    fun validate(): String? {
        if (voucherName.isBlank()) {
            nameError = "Voucher Name is required"
            return "voucherName"
        } else nameError = null

        if (counterId == "0" || counterId.isBlank()) {
            counterError = "Counter is required"
            return "counter"
        } else counterError = null

        if (voucherTypeId.isBlank()) {
            typeError = "Voucher Type is required"
            return "voucherType"
        } else typeError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "voucherName"
        }

        return null
    }

    // Load voucher data if editing
    LaunchedEffect(voucherId, uiState) {
        if (isEdit && voucherId.isNotBlank()) {
            val state = uiState
            if (state is VoucherSettingsViewModel.VoucherSettingsUiState.Success) {
                val foundVoucher = state.vouchers.find { it.voucher_id == voucherId }
                if (foundVoucher != null) {
                    voucherData = foundVoucher
                    voucherCode = foundVoucher.voucher_id
                    voucherName = foundVoucher.voucher_name
                    voucherPrefix = foundVoucher.voucher_prefix
                    voucherSuffix = foundVoucher.voucher_suffix
                    startingNo = foundVoucher.starting_no
                    isActive = foundVoucher.is_active
                    counterId = foundVoucher.counter?.counter_id ?: "0"
                    voucherTypeId = foundVoucher.voucher_type
                    barcodePrefix = foundVoucher.barcode_prefix
                    barcodeStartingNo = foundVoucher.barcode_starting_no
                    barcodeSize = foundVoucher.barcode_size.toString()
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["voucherName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Voucher" else "Add Voucher", color = SurfaceLight) },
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
                value = if (isEdit) voucherCode else "",
                onValueChange = {},
                label = "Voucher ID",
                focusRequester = focusRequesters["voucherId"]!!,
                nextFocusRequester = focusRequesters["voucherName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = voucherName,
                onValueChange = { newName ->
                    voucherName = newName
                    checkNameExists(newName, counterId, voucherTypeId)
                    hasChanges = true
                },
                label = "Voucher Name *",
                focusRequester = focusRequesters["voucherName"]!!,
                nextFocusRequester = focusRequesters["voucherPrefix"],
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = voucherPrefix,
                onValueChange = { voucherPrefix = it; hasChanges = true },
                label = "Prefix",
                focusRequester = focusRequesters["voucherPrefix"]!!,
                nextFocusRequester = focusRequesters["voucherSuffix"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = voucherSuffix,
                onValueChange = { voucherSuffix = it; hasChanges = true },
                label = "Suffix",
                focusRequester = focusRequesters["voucherSuffix"]!!,
                nextFocusRequester = focusRequesters["startingNo"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = startingNo,
                onValueChange = { startingNo = it; hasChanges = true },
                label = "Starting No",
                focusRequester = focusRequesters["startingNo"]!!,
                nextFocusRequester = focusRequesters["barcodePrefix"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = barcodePrefix,
                onValueChange = { barcodePrefix = it; hasChanges = true },
                label = "Barcode Prefix",
                focusRequester = focusRequesters["barcodePrefix"]!!,
                nextFocusRequester = focusRequesters["barcodeStartingNo"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = barcodeStartingNo,
                onValueChange = { barcodeStartingNo = it; hasChanges = true },
                label = "Barcode Starting No",
                focusRequester = focusRequesters["barcodeStartingNo"]!!,
                nextFocusRequester = focusRequesters["barcodeSize"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = barcodeSize,
                onValueChange = { barcodeSize = it.filter { it.isDigit() }; hasChanges = true },
                label = "Barcode Size",
                focusRequester = focusRequesters["barcodeSize"]!!,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            CounterDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Counter *",
                counters = counters,
                selectedCounter = counters.find { it.counter_id == counterId },
                onCounterSelected = {
                    counterId = it.counter_id
                    checkNameExists(voucherName, counterId, voucherTypeId)
                    hasChanges = true
                },
            )

            VoucherTypeDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Voucher Type *",
                voucherTypes = voucherTypes,
                selectedVoucherType = voucherTypes.find { it.voucher_type_name == voucherTypeId },
                onVoucherTypeSelected = {
                    voucherTypeId = it.voucher_type_name
                    checkNameExists(voucherName, counterId, voucherTypeId)
                    hasChanges = true
                },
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
                            val updatedVoucher = TblVoucherRequest(
                                voucher_name = voucherName,
                                voucher_prefix = voucherPrefix,
                                voucher_suffix = voucherSuffix,
                                starting_no = startingNo,
                                voucher_id = if (isEdit) voucherCode else "0",
                                counter_id = counterId,
                                is_active = isActive,
                                voucher_type = voucherTypeId,
                                barcode_prefix = barcodePrefix,
                                barcode_starting_no = barcodeStartingNo,
                                barcode_size = barcodeSize.toLongOrNull() ?: 0L
                            )
                            if (isEdit) {
                                viewModel.updateVoucher(updatedVoucher)
                            } else {
                                viewModel.addVoucher(updatedVoucher)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = voucherName.isNotBlank() && counterId != "0" && voucherTypeId.isNotBlank() && nameExistsError == null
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
                        viewModel.loadVouchers()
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
                        viewModel.loadVouchers()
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