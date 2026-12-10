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
import com.resb.agencyonline.model.InvTransactionRequest
import com.resb.agencyonline.model.InvTransactionResponse
import com.resb.agencyonline.model.TblVoucherResponse
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvTransactionViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvTransactionAddEditScreen(
    navController: NavHostController,
    transactionId: String = "",
    viewModel: InvTransactionViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val voucherTypes by viewModel.voucherTypes.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = transactionId.isNotBlank()

    var editingTransaction by remember { mutableStateOf<InvTransactionResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // Form states
    var id by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var narration1 by remember { mutableStateOf("") }
    var narration2 by remember { mutableStateOf("") }
    var narration3 by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var printType by remember { mutableStateOf("") }
    var categoryGroup by remember { mutableStateOf("") }
    var isTax by remember { mutableStateOf(false) }
    var isVatInclude by remember { mutableStateOf(false) }
    var selectedVoucherType by remember { mutableStateOf<TblVoucherResponse?>(null) }
    var isActive by remember { mutableStateOf(true) }

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "name" to FocusRequester(),
            "fullName" to FocusRequester(),
            "narration1" to FocusRequester(),
            "narration2" to FocusRequester(),
            "narration3" to FocusRequester(),
            "order" to FocusRequester(),
            "voucherType" to FocusRequester()
        )
    }

    // Dropdown expanded state
    var voucherExpanded by remember { mutableStateOf(false) }

    // Validation errors
    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    val initialName by remember { mutableStateOf(name) }
    val initialFullName by remember { mutableStateOf(fullName) }
    val initialNarration1 by remember { mutableStateOf(narration1) }
    val initialNarration2 by remember { mutableStateOf(narration2) }
    val initialNarration3 by remember { mutableStateOf(narration3) }
    val initialDisplayOrder by remember { mutableStateOf(displayOrder) }
    val initialPrintType by remember { mutableStateOf(printType) }
    val initialCategoryGroup by remember { mutableStateOf(categoryGroup) }
    val initialIsTax by remember { mutableStateOf(isTax) }
    val initialIsVatInclude by remember { mutableStateOf(isVatInclude) }
    val initialVoucherType by remember { mutableStateOf(selectedVoucherType) }
    val initialIsActive by remember { mutableStateOf(isActive) }

    // Load data
    LaunchedEffect(Unit) {
        viewModel.loadTransactions()
        viewModel.loadVoucherTypes()
        focusRequesters["name"]?.requestFocus()
    }

    // Generate next code for new transaction
    LaunchedEffect(Unit) {
        if (transactionId.isBlank() && id.isBlank()) {
            val nextCode = viewModel.getNextTransactionCode()
            id = nextCode
        }
    }

    // Pre-fill form when editing an existing transaction
    LaunchedEffect(transactions, voucherTypes, transactionId) {
        if (isEdit && transactionId.isNotBlank()) {
            val found = transactions.find { it.transactionId == transactionId }
            if (found != null && editingTransaction == null) {
                editingTransaction = found
                id = found.transactionId ?: ""
                name = found.transactionName ?: ""
                fullName = found.fullname ?: ""
                narration1 = found.narration1 ?: ""
                narration2 = found.narration2 ?: ""
                narration3 = found.narration3 ?: ""
                displayOrder = found.displayOrder?.toString() ?: ""
                printType = found.printType ?: ""
                categoryGroup = found.categoryGroup ?: ""
                isTax = found.tax == true
                isVatInclude = found.vatInclude == true
                selectedVoucherType = voucherTypes.find { it.voucher_id == found.transactionGroup?.voucher_id }
                isActive = found.isActive == true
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
    suspend fun checkTransactionExists(transactionName: String): Boolean {
        try {
            val result = viewModel.checkTransactionExists(transactionName)
            return !result
        } catch (e: Exception) {
            return false
        }
    }

    // Validate form
    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Transaction name is required"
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
        if (name.isNotBlank() && name != initialName) {
            scope.launch {
                val exists = checkTransactionExists(name)
                nameExistsError = if (exists) "Transaction name already exists" else null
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
                title = { Text(if (isEdit) "Edit Inv Transaction" else "Add Inv Transaction", color = SurfaceLight) },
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
                label = "Transaction Name *",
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
                nextFocusRequester = focusRequesters["narration1"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )

            // Voucher Type Dropdown
            ExposedDropdownMenuBox(
                expanded = voucherExpanded,
                onExpandedChange = { voucherExpanded = it }
            ) {
                OutlinedTextField(
                    selectedVoucherType?.voucher_name ?: "Select Voucher Group",
                    {},
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["voucherType"]!!)
                        .menuAnchor(),
                    readOnly = true,
                    label = { Text("Voucher Group") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voucherExpanded) }
                )
                ExposedDropdownMenu(
                    expanded = voucherExpanded,
                    onDismissRequest = { voucherExpanded = false }
                ) {
                    voucherTypes.forEach { voucher ->
                        DropdownMenuItem(
                            text = { Text(voucher.voucher_name) },
                            onClick = {
                                selectedVoucherType = voucher
                                voucherExpanded = false
                                hasChanges = true
                            }
                        )
                    }
                }
            }

            FormTextField(
                value = narration1,
                onValueChange = { narration1 = it; hasChanges = true },
                label = "Narration 1",
                focusRequester = focusRequesters["narration1"]!!,
                nextFocusRequester = focusRequesters["narration2"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = narration2,
                onValueChange = { narration2 = it; hasChanges = true },
                label = "Narration 2",
                focusRequester = focusRequesters["narration2"]!!,
                nextFocusRequester = focusRequesters["narration3"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = narration3,
                onValueChange = { narration3 = it; hasChanges = true },
                label = "Narration 3",
                focusRequester = focusRequesters["narration3"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = displayOrder,
                onValueChange = { displayOrder = it; hasChanges = true },
                label = "Display Order",
                focusRequester = focusRequesters["order"]!!,
                nextFocusRequester = focusRequesters["voucherType"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = printType,
                onValueChange = { printType = it; hasChanges = true },
                label = "Print Type",
                focusRequester = focusRequesters["voucherType"]!!,
                nextFocusRequester = FocusRequester(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scope = scope
            )
            FormTextField(
                value = categoryGroup,
                onValueChange = { categoryGroup = it; hasChanges = true },
                label = "Category Group",
                focusRequester = FocusRequester(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                scope = scope
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = isTax,
                    onCheckedChange = { isTax = it; hasChanges = true }
                )
                Text("Tax", fontSize = 16.sp)
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = isVatInclude,
                    onCheckedChange = { isVatInclude = it; hasChanges = true }
                )
                Text("VAT Include", fontSize = 16.sp)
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
                    onClick = { showBackConfirmation = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val errorField = validate()
                        if (errorField == null) {
                            val request = InvTransactionRequest(
                                transactionId = id,
                                transactionName = name.trim(),
                                fullname = fullName.trim(),
                                narration1 = narration1.trim(),
                                narration2 = narration2.trim(),
                                narration3 = narration3.trim(),
                                displayOrder = displayOrder.toIntOrNull() ?: 0,
                                printType = printType.trim(),
                                tax = isTax,
                                vatInclude = isVatInclude,
                                categoryGroup = categoryGroup.trim(),
                                status = true,
                                transactionGroupId = selectedVoucherType?.voucher_id,
                                isActive = isActive
                            )

                            if (isEdit) {
                                viewModel.updateTransaction(request)
                            } else {
                                viewModel.addTransaction(request)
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
                        viewModel.loadTransactions()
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
                    description = errorMessage.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadTransactions()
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