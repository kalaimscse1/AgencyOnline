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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.CustomerGroup
import com.resb.agencyonline.model.TblCustomer
import com.resb.agencyonline.model.TblCustomerInfoRequest
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.CustomerSettingsViewModel
import com.resb.agencyonline.util.CustomerGroupDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerAddEditScreen(
    viewModel: CustomerSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    customerId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val customerGroups by viewModel.customerGroups.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = customerId.isNotBlank()

    var customer by remember { mutableStateOf<TblCustomer?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "customerId" to FocusRequester(),
            "name" to FocusRequester(),
            "contact" to FocusRequester(),
            "email" to FocusRequester(),
            "address" to FocusRequester(),
            "gstNo" to FocusRequester(),
            "place" to FocusRequester(),
            "order" to FocusRequester(),
            "tamiltext" to FocusRequester()
        )
    }

    var customerCode by remember { mutableStateOf(customer?.customer_id ?: "") }
    var name by remember { mutableStateOf(customer?.customer_name ?: "") }
    var contact by remember { mutableStateOf(customer?.contact_no ?: "") }
    var email by remember { mutableStateOf(customer?.email_address ?: "") }
    var address by remember { mutableStateOf(customer?.address ?: "") }
    var gstNo by remember { mutableStateOf(customer?.gst_no ?: "") }
    var isIgst by remember { mutableStateOf(customer?.igst_status ?: false) }
    var isActive by remember { mutableStateOf(customer?.is_active ?: true) }
    var place by remember { mutableStateOf(customer?.place ?: "") }
    var order by remember { mutableStateOf(customer?.order?.toString() ?: "") }
    var tamiltext by remember { mutableStateOf(customer?.tamiltext ?: "") }
    var customerGroupId by remember { mutableStateOf(customer?.customer_group_id ?: "") }
    var additionalInfoList by remember { mutableStateOf(listOf<TblCustomerInfoRequest>()) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var contactError by remember { mutableStateOf<String?>(null) }
    var contactExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialContact by remember { mutableStateOf(customer?.contact_no ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkContactExists(inputContact: String) {
        if (inputContact.isNotBlank() && inputContact != initialContact) {
            scope.launch {
                val result = viewModel.checkCustomerExists(inputContact)
                contactExistsError = if (!result) {
                    "Contact number already exists"
                } else {
                    null
                }
            }
        } else {
            contactExistsError = null
        }
    }

    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Name is required"
            return "name"
        } else nameError = null

        if (contact.isBlank()) {
            contactError = "Contact is required"
            return "contact"
        } else contactError = null

        // Check if contact already exists
        if (contactExistsError != null) {
            return "contact"
        }

        return null
    }

    // Load customer data if editing
    LaunchedEffect(customerId, uiState) {
        if (isEdit && customerId.isNotBlank()) {
            val state = uiState
            if (state is CustomerSettingsViewModel.UiState.Success) {
                val foundCustomer = state.customers.find { it.customer_id == customerId }
                if (foundCustomer != null) {
                    customer = foundCustomer
                    customerCode = foundCustomer.customer_id
                    name = foundCustomer.customer_name
                    contact = foundCustomer.contact_no
                    email = foundCustomer.email_address
                    address = foundCustomer.address
                    gstNo = foundCustomer.gst_no
                    isIgst = foundCustomer.igst_status
                    isActive = foundCustomer.is_active
                    place = foundCustomer.place
                    order = foundCustomer.order.toString()
                    tamiltext = foundCustomer.tamiltext
                    customerGroupId = foundCustomer.customer_group_id
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["name"]?.requestFocus()
    }

    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    LaunchedEffect(successMessage, errorMessage) {
        val sm = successMessage
        val em = errorMessage
        if (sm != null) {
            if (sm.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (em != null) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Customer" else "Add Customer", color = SurfaceLight) },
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
                value = if (isEdit) customerCode else "",
                onValueChange = {},
                label = "Customer Code",
                focusRequester = focusRequesters["customerId"]!!,
                nextFocusRequester = focusRequesters["name"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = name,
                onValueChange = { newName ->
                    name = newName.uppercase()
                    hasChanges = true
                },
                label = "Name *",
                focusRequester = focusRequesters["name"]!!,
                nextFocusRequester = focusRequesters["contact"],
                isError = nameError != null,
                errorMessage = nameError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = contact,
                onValueChange = { newContact ->
                    contact = newContact
                    checkContactExists(newContact)
                    hasChanges = true
                },
                label = "Contact No *",
                focusRequester = focusRequesters["contact"]!!,
                nextFocusRequester = focusRequesters["email"],
                isError = contactError != null || contactExistsError != null,
                errorMessage = contactError ?: contactExistsError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = email,
                onValueChange = { email = it; hasChanges = true },
                label = "Email",
                focusRequester = focusRequesters["email"]!!,
                nextFocusRequester = focusRequesters["address"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = address,
                onValueChange = { address = it; hasChanges = true },
                label = "Address",
                focusRequester = focusRequesters["address"]!!,
                nextFocusRequester = focusRequesters["gstNo"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = gstNo,
                onValueChange = { gstNo = it.uppercase(); hasChanges = true },
                label = "GST No",
                focusRequester = focusRequesters["gstNo"]!!,
                nextFocusRequester = focusRequesters["place"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            CustomerGroupDropdown(
                customerGroups = customerGroups,
                selectedCustomerGroup = customerGroups.find { it.customer_group_id == customerGroupId },
                onCustomerGroupSelected = { customerGroupId = it.customer_group_id; hasChanges = true },
                modifier = Modifier.fillMaxWidth(),
                label = "Customer Group"
            )

            FormTextField(
                value = place,
                onValueChange = { place = it; hasChanges = true },
                label = "Place",
                focusRequester = focusRequesters["place"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = order,
                onValueChange = { order = it.filter(Char::isDigit); hasChanges = true },
                label = "Order",
                focusRequester = focusRequesters["order"]!!,
                nextFocusRequester = focusRequesters["tamiltext"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = tamiltext,
                onValueChange = { tamiltext = it; hasChanges = true },
                label = "Tamil Text",
                focusRequester = focusRequesters["tamiltext"]!!,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("IGST Status")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = isIgst,
                    onCheckedChange = { isIgst = it; hasChanges = true }
                )
            }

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
                            val newCustomer = TblCustomer(
                                customer_id = customerCode,
                                customer_name = name,
                                contact_no = contact,
                                email_address = email,
                                address = address,
                                gst_no = gstNo,
                                igst_status = isIgst,
                                is_active = isActive,
                                place = place,
                                tamiltext = tamiltext,
                                order = order.toIntOrNull() ?: 0,
                                customer_group_id = customerGroupId
                            )
                            if (isEdit) {
                                viewModel.updateCustomer(newCustomer)
                            } else {
                                viewModel.saveCustomer(newCustomer, additionalInfoList)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = name.isNotBlank() && contact.isNotBlank() && contactExistsError == null
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = successMessage.toString(),
                    onClick = {
                        success = false
                        viewModel.loadCustomers()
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
                        viewModel.loadCustomers()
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