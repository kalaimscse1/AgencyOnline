package com.resb.agencyonline.ui.screens.settings.inventory

import android.util.Log
import android.widget.Toast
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.DebtorRequest
import com.resb.agencyonline.model.DebtorResponse
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.DebtorViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorAddEditScreen(
    navController: NavHostController,
    debtorId: String = "",
    viewModel: DebtorViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    Log.d("debtor","$debtorId")
    val debtors by viewModel.debtors.collectAsStateWithLifecycle()
    val ledgers by viewModel.ledgers.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = debtorId.isNotBlank()

    var editingDebtor by remember { mutableStateOf<DebtorResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var selectedLedger by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var selectedArea by remember { mutableStateOf<TblInvAreaResponse?>(null) }
    var selectedScheme by remember { mutableStateOf<Scheme?>(null) }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters for keyboard navigation
    val focusRequesters = remember {
        mapOf(
            "ledger" to FocusRequester(),
            "area" to FocusRequester(),
            "scheme" to FocusRequester()
        )
    }

    // Validation errors
    var ledgerError by remember { mutableStateOf<String?>(null) }
    var areaError by remember { mutableStateOf<String?>(null) }
    var schemeError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    var initialLedger by remember { mutableStateOf(selectedLedger) }
    var initialArea by remember { mutableStateOf(selectedArea) }
    var initialScheme by remember { mutableStateOf(selectedScheme) }
    var initialIsActive by remember { mutableStateOf(isActive) }

    // Load data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadDebtors()
        viewModel.loadMasterData()
        focusRequesters["ledger"]?.requestFocus()
    }

    // Pre-fill form when editing an existing debtor
    LaunchedEffect(debtors, ledgers, areas, schemes, debtorId) {
        if (isEdit && debtorId.isNotBlank()) {
            val found = debtors.find { it.debtor_id == debtorId.toLong() }
            if (found != null && editingDebtor == null) {
                editingDebtor = found
                isActive = found.is_active
                selectedLedger = ledgers.find { it.ledger_id == found.ledger.ledger_id }
                selectedArea = areas.find { it.area_id == found.area.area_id }
                selectedScheme = schemes.find { it.scheme_id == found.scheme.scheme_id }

                // Update initial values for change tracking in edit mode
                initialLedger = ledgers.find { it.ledger_id == found.ledger.ledger_id }
                initialArea = areas.find { it.area_id == found.area.area_id }
                initialScheme = schemes.find { it.scheme_id == found.scheme.scheme_id }
                initialIsActive = found.is_active
                hasChanges = false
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

    // Back handler with confirmation for unsaved changes
    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    fun validate(): String? {
        if (selectedLedger == null) {
            ledgerError = "Please select a ledger"
            return "ledger"
        } else {
            ledgerError = null
        }

        if (selectedArea == null) {
            areaError = "Please select an area"
            return "area"
        } else {
            areaError = null
        }

        if (selectedScheme == null) {
            schemeError = "Please select a scheme"
            return "scheme"
        } else {
            schemeError = null
        }

        return null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Debtor" else "Add Debtor", color = SurfaceLight) },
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
            // Ledger Dropdown
            var ledgerExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = ledgerExpanded,
                onExpandedChange = { ledgerExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedLedger?.ledger_name ?: "Select Ledger *",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Ledger *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ledgerExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["ledger"]!!)
                        .menuAnchor(),
                    isError = ledgerError != null,
                    visualTransformation = VisualTransformation.None
                )
                ExposedDropdownMenu(
                    expanded = ledgerExpanded,
                    onDismissRequest = { ledgerExpanded = false }
                ) {
                    ledgers.forEach { ledger: TblLedgerDetails ->
                        DropdownMenuItem(
                            text = { Text(ledger.ledger_name) },
                            onClick = {
                                selectedLedger = ledger
                                ledgerExpanded = false
                                hasChanges = true
                            }
                        )
                    }
                }
            }

            // Area Dropdown
            var areaExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = areaExpanded,
                onExpandedChange = { areaExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedArea?.area_name ?: "Select Area *",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Area *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["area"]!!)
                        .menuAnchor(),
                    isError = areaError != null
                )
                ExposedDropdownMenu(
                    expanded = areaExpanded,
                    onDismissRequest = { areaExpanded = false }
                ) {
                    areas.forEach { area: TblInvAreaResponse ->
                        DropdownMenuItem(
                            text = { Text(area.area_name) },
                            onClick = {
                                selectedArea = area
                                areaExpanded = false
                                hasChanges = true
                            }
                        )
                    }
                }
            }

            // Scheme Dropdown
            var schemeExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = schemeExpanded,
                onExpandedChange = { schemeExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedScheme?.scheme_name ?: "Select Scheme *",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Scheme *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["scheme"]!!)
                        .menuAnchor(),
                    isError = schemeError != null
                )
                ExposedDropdownMenu(
                    expanded = schemeExpanded,
                    onDismissRequest = { schemeExpanded = false }
                ) {
                    schemes.forEach { scheme: Scheme ->
                        DropdownMenuItem(
                            text = { Text(scheme.scheme_name) },
                            onClick = {
                                selectedScheme = scheme
                                schemeExpanded = false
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

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        showBackConfirmation = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val errorField = validate()
                        if (errorField == null) {
                            val request = DebtorRequest(
                                debtor_id = debtorId.toLongOrNull() ?: 0L,
                                ledger_id = selectedLedger!!.ledger_id,
                                area_id = selectedArea!!.area_id,
                                scheme_id = selectedScheme!!.scheme_id,
                                is_active = isActive
                            )

                            if (isEdit) {
                                viewModel.updateDebtor(request)
                            } else {
                                viewModel.addDebtor(request)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = selectedLedger != null && selectedArea != null && selectedScheme != null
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
                        viewModel.loadDebtors()
                        viewModel.loadMasterData()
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
                        viewModel.loadDebtors()
                        viewModel.loadMasterData()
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