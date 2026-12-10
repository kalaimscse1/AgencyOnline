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
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.model.Printer
import com.resb.agencyonline.model.TblPrinterResponse
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.PrinterSettingsViewModel
import com.resb.agencyonline.util.KitchenGroupDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterAddEditScreen(
    viewModel: PrinterSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    printerId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val kitchenCategories by viewModel.kitchenCategories.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = printerId.isNotBlank()

    var printerData by remember { mutableStateOf<TblPrinterResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "printerName" to FocusRequester(),
            "ipAddress" to FocusRequester()
        )
    }

    // Text fields
    var printerName by remember { mutableStateOf(printerData?.printer_name ?: "") }
    var ipAddress by remember { mutableStateOf(printerData?.ip_address ?: "") }

    // Dropdown and Switch
    var kitchenCatId by remember { mutableStateOf(printerData?.kitchen_cat?.kitchen_cat_id.toString() ?: "1") }
    var isActive by remember { mutableStateOf(printerData?.is_active ?: 1) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var ipError by remember { mutableStateOf<String?>(null) }
    var kitchenError by remember { mutableStateOf<String?>(null) }

    val ipRegex = "^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$".toRegex()

    fun validate(): String? {
        if (printerName.isBlank()) {
            nameError = "Printer Name is required"
            return "printerName"
        } else nameError = null

        if (ipAddress.isBlank()) {
            ipError = "IP Address is required"
            return "ipAddress"
        } else if (!ipRegex.matches(ipAddress)) {
            ipError = "Invalid IP Address"
            return "ipAddress"
        } else ipError = null

        if (kitchenCatId.isBlank() || kitchenCatId == "0") {
            kitchenError = "Kitchen Category is required"
            return "kitchenCategory"
        } else kitchenError = null

        return null
    }

    // Load printer data if editing
    LaunchedEffect(printerId, uiState) {
        if (isEdit && printerId.isNotBlank()) {
            val state = uiState
            if (state is PrinterSettingsViewModel.PrinterSettingsUiState.Success) {
                val foundPrinter = state.printers.find { it.printer_id.toString() == printerId }
                if (foundPrinter != null) {
                    printerData = foundPrinter
                    printerName = foundPrinter.printer_name
                    ipAddress = foundPrinter.ip_address
                    isActive = foundPrinter.is_active
                    kitchenCatId = foundPrinter.kitchen_cat.kitchen_cat_id.toString()
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["printerName"]?.requestFocus()
    }

    BackHandler {
        navController.popBackStack()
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
                title = { Text(if (isEdit) "Edit Printer" else "Add Printer", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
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
                value = printerName,
                onValueChange = { printerName = it },
                label = "Printer Name *",
                focusRequester = focusRequesters["printerName"]!!,
                nextFocusRequester = focusRequesters["ipAddress"],
                isError = nameError != null,
                errorMessage = nameError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = ipAddress,
                onValueChange = {
                    ipAddress = it
                    ipError = if (!ipRegex.matches(it) && it.isNotBlank()) "Invalid IP Address" else null
                },
                label = "IP Address *",
                focusRequester = focusRequesters["ipAddress"]!!,
                isError = ipError != null,
                errorMessage = ipError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            KitchenGroupDropdown(
                modifier = Modifier.fillMaxWidth(),
                label = "Select Kitchen Category *",
                menus = kitchenCategories,
                onKitchenCategorySelected = { kitchenCatId = it.kitchen_cat_id.toString() },
                selectedKitchenCategory = kitchenCategories.find { it.kitchen_cat_id.toString() == kitchenCatId }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Active")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = isActive.toInt() == 1,
                    onCheckedChange = { isActive = if (it) 1 else 0 }
                )
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val errorField = validate()
                        if (errorField == null) {
                            val newPrinter = Printer(
                                printer_id = if (isEdit) printerData?.printer_id ?: 0 else 0,
                                printer_name = printerName,
                                kitchen_cat_id = kitchenCatId.toLongOrNull() ?: 1,
                                ip_address = ipAddress,
                                is_active = isActive
                            )
                            if (isEdit) {
                                viewModel.updatePrinter(newPrinter)
                            } else {
                                viewModel.addPrinter(newPrinter)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = printerName.isNotBlank() && ipAddress.isNotBlank() && kitchenCatId != "0"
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
                        viewModel.loadPrinters()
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
                        viewModel.loadPrinters()
                        viewModel.clearMessages()
                    },
                    onDismiss = { failed = false },
                    isError = true
                )
            }
        }
    }
}