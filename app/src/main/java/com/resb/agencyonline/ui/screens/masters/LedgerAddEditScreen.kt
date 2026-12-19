package com.resb.agencyonline.ui.screens.masters

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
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
import com.resb.agencyonline.model.DebtorRequest
import com.resb.agencyonline.model.DebtorResponse
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.model.TblBankDetails
import com.resb.agencyonline.model.TblGroupRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.model.TblLedgerRequest
import com.resb.agencyonline.ui.components.CountryStatePicker
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.DebtorViewModel
import com.resb.agencyonline.ui.viewModel.master.LedgerViewModel
import com.resb.agencyonline.util.GroupDropdown
import com.resb.agencyonline.util.StringDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerAddEditScreen(
    viewModel: LedgerViewModel = hiltViewModel(),
    navController: NavHostController,
    ledgerId: String = ""
) {
    val ledgers by viewModel.ledgers.collectAsStateWithLifecycle()
    val groups by viewModel.group.collectAsStateWithLifecycle()
    val order by viewModel.orderBy.collectAsStateWithLifecycle()
    val msg by viewModel.msg.collectAsStateWithLifecycle()
    val groupAddSuccess by viewModel.groupAddSuccess.collectAsStateWithLifecycle()
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val isSchemeEnabled by viewModel.isSchemeEnabled.collectAsStateWithLifecycle()
    val createdLedger by viewModel.createdLedger.collectAsStateWithLifecycle()

    // DebtorViewModel for accessing debtor data
    val debtorViewModel: DebtorViewModel = hiltViewModel()
    val debtors by debtorViewModel.debtors.collectAsStateWithLifecycle()

    val isEdit = ledgerId.isNotBlank()

    var ledger by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    // Debtor insertion dialog state (shown when scheme is enabled after ledger creation)
    var showDebtorDialog by remember { mutableStateOf(false) }
    var selectedArea by remember { mutableStateOf<TblInvAreaResponse?>(null) }
    var selectedSchemeForDebtor by remember { mutableStateOf<Scheme?>(null) }
    var areaError by remember { mutableStateOf<String?>(null) }
    var schemeError by remember { mutableStateOf<String?>(null) }
    var debtorSaving by remember { mutableStateOf(false) }
    // Debtor update mode - when editing existing ledger with existing debtor
    var existingDebtor by remember { mutableStateOf<DebtorResponse?>(null) }
    var isDebtorUpdate by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val focusRequesters = remember {
        mapOf(
            "ledgerId" to FocusRequester(),
            "ledgerName" to FocusRequester(),
            "ledgerFullName" to FocusRequester(),
            "orderBy" to FocusRequester(),
            "groupId" to FocusRequester(),
            "address" to FocusRequester(),
            "address1" to FocusRequester(),
            "place" to FocusRequester(),
            "pincode" to FocusRequester(),
            "distance" to FocusRequester(),
            "country" to FocusRequester(),
            "stateName" to FocusRequester(),
            "contactNo" to FocusRequester(),
            "email" to FocusRequester(),
            "gstNo" to FocusRequester(),
            "panNo" to FocusRequester(),
            "sacCode" to FocusRequester(),
            "openingBalance" to FocusRequester(),
            "dueDate" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "groupName" to FocusRequester(),
            "groupFullname" to FocusRequester(),
            "groupNature" to FocusRequester(),
            "groupOrder" to FocusRequester(),
            "second" to FocusRequester(),
            "creditLimits" to FocusRequester(),
            "creditDays" to FocusRequester(),
            "scheme" to FocusRequester(),
            "bankName" to FocusRequester(),
            "accountNo" to FocusRequester(),
            "ifscCode" to FocusRequester(),
            "upiId" to FocusRequester()
        )
    }

    // Basic fields
    var ledgerCode by remember { mutableStateOf(ledger?.ledger_id ?: "") }
    var ledgerName by remember { mutableStateOf(ledger?.ledger_name ?: "") }
    var ledgerFullName by remember { mutableStateOf(ledger?.ledger_fullname ?: "") }
    var orderBy by remember { mutableStateOf(ledger?.order_by?.toString() ?: order) }
    var groupId by remember { mutableStateOf(ledger?.group?.group_id ?: "G1") }
    var tamilText by remember { mutableStateOf(ledger?.tamil_text ?: "") }

    // Address fields
    var address by remember { mutableStateOf(ledger?.address ?: "") }
    var address1 by remember { mutableStateOf(ledger?.address1 ?: "") }
    var place by remember { mutableStateOf(ledger?.place ?: "") }
    var pincode by remember { mutableStateOf(ledger?.pincode?.toString() ?: "") }
    var distance by remember { mutableStateOf(ledger?.distance?.toString() ?: "") }
    var country by remember { mutableStateOf(ledger?.country ?: "India") }
    var stateCode by remember { mutableStateOf(ledger?.state_code ?: "") }
    var stateName by remember { mutableStateOf(ledger?.state_name ?: "Tamil Nadu") }

    // Contact fields
    var contactNo by remember { mutableStateOf(ledger?.contact_no ?: "") }
    var email by remember { mutableStateOf(ledger?.email ?: "") }
    var secondaryContact by remember { mutableStateOf(ledger?.secondary_contact ?:"") }

    // Tax fields
    var gstNo by remember { mutableStateOf(ledger?.gst_no ?: "") }
    var panNo by remember { mutableStateOf(ledger?.pan_no ?: "") }
    var sacCode by remember { mutableStateOf(ledger?.sac_code ?: "") }

    // Financial fields
    var openingBalance by remember { mutableStateOf(ledger?.opening_balance ?: "") }
    var transactionType by remember { mutableStateOf(ledger?.transaction_type ?: "DR") }
    var creditLimits by remember { mutableStateOf(ledger?.credit_limit ?:"") }
    var creditDays by remember { mutableStateOf(ledger?.credit_days?.toString()?:"") }

    // Dropdown fields
    var igstStatus by remember { mutableStateOf(ledger?.igst_status ?: "NO") }
    var bankDetails by remember { mutableStateOf(ledger?.bank_details ?: "NO") }
    var scheme by remember { mutableStateOf(ledger?.scheme ?: "") }

    // Bank details fields (shown when bankDetails == "YES")
    var bankName by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }

    // Checkbox fields
    var isDefault by remember { mutableStateOf(ledger?.is_default ?: false) }
    var isActive by remember { mutableStateOf(ledger?.is_active ?: true) }

    // Due date
    var dueDate by remember { mutableStateOf(ledger?.due_date ?: LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialLedgerName by remember { mutableStateOf(ledger?.ledger_name ?: "") }

    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    // State for Add New Group dialog
    var showAddGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    var newGroupFullName by remember { mutableStateOf("") }
    var newGroupNature by remember { mutableStateOf("") }
    var newGroupOrder by remember { mutableStateOf("") }
    var newGroupNameError by remember { mutableStateOf<String?>(null) }
    var pendingGroupNameToSelect by remember { mutableStateOf<String?>(null) }

    // Expand/Collapse states for sections (default expanded)
    var isAddressExpanded by remember { mutableStateOf(false) }
    var isContactExpanded by remember { mutableStateOf(false) }
    var isTaxExpanded by remember { mutableStateOf(false) }
    var isFinancialsExpanded by remember { mutableStateOf(false) }

    fun validate(): String? {
        if (ledgerName.isBlank()) {
            nameError = "Ledger Name is required"
            return "ledgerName"
        } else nameError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "ledgerName"
        }

        return null
    }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialLedgerName) {
            scope.launch {
                val result = viewModel.checkLedgerExists(inputName)
                nameExistsError = if (!result) {
                    "Ledger name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    // Validate and add new group
    fun validateAndAddGroup(): Boolean {
        if (newGroupName.isBlank()) {
            newGroupNameError = "Group Name is required"
            return false
        } else {
            newGroupNameError = null
        }
        return true
    }

    fun addNewGroup() {
        if (validateAndAddGroup()) {
            val groupNameToAdd = newGroupName
            val newGroup = TblGroupRequest(
                group_id = "", // Will be set by repository
                group_name = newGroupName,
                group_fullname = newGroupFullName,
                group_order = newGroupOrder.toIntOrNull() ?: 0,
                sub_group = "",
                group_nature = newGroupNature,
                gross_profit = "",
                tamil_text = "",
                is_default = false,
                is_active = true,
                group_by = ""
            )
            viewModel.addGroup(newGroup)
            // Set pending group name to select after list refreshes
            pendingGroupNameToSelect = groupNameToAdd
            // Reset dialog state
            showAddGroupDialog = false
            newGroupName = ""
            newGroupFullName = ""
            newGroupNature = ""
            newGroupOrder = ""
        }
    }

    // Load ledger data if editing
    LaunchedEffect(ledgerId, ledgers) {
        if (isEdit && ledgerId.isNotBlank()) {
                val foundLedger = ledgers.find { it.ledger_id == ledgerId }
                if (foundLedger != null) {
                    ledger = foundLedger
                    ledgerCode = foundLedger.ledger_id
                    ledgerName = foundLedger.ledger_name
                    ledgerFullName = foundLedger.ledger_fullname
                    orderBy = foundLedger.order_by.toString()
                    groupId = foundLedger.group.group_id
                    tamilText = foundLedger.tamil_text
                    address = foundLedger.address
                    address1 = foundLedger.address1
                    place = foundLedger.place
                    pincode = foundLedger.pincode.toString()
                    distance = foundLedger.distance.toString()
                    country = foundLedger.country
                    stateCode = foundLedger.state_code
                    stateName = foundLedger.state_name
                    contactNo = foundLedger.contact_no
                    email = foundLedger.email
                    gstNo = foundLedger.gst_no
                    panNo = foundLedger.pan_no
                    sacCode = foundLedger.sac_code
                    openingBalance = foundLedger.opening_balance
                    transactionType = foundLedger.transaction_type
                    igstStatus = foundLedger.igst_status
                    bankDetails = foundLedger.bank_details
                    scheme = foundLedger.scheme
                    isDefault = foundLedger.is_default
                    isActive = foundLedger.is_active
                    dueDate = foundLedger.due_date
                    secondaryContact = foundLedger.secondary_contact
                    creditLimits = foundLedger.credit_limit
                    creditDays = foundLedger.credit_days.toString()
                    hasChanges = false

                    // Load bank details for this ledger
                    viewModel.getBankDetailsByLedgerName(foundLedger.ledger_name)
            }
        }
    }

    // Check for existing debtor when editing a ledger with scheme enabled
    LaunchedEffect(debtors, ledger, isSchemeEnabled) {
        val currentLedger = ledger
        if (isEdit && isSchemeEnabled && currentLedger != null) {
            // Find existing debtor for this ledger
            val foundDebtor = debtors.find { it.ledger.ledger_id == currentLedger.ledger_id }
            if (foundDebtor != null) {
                existingDebtor = foundDebtor
                isDebtorUpdate = true
                // Pre-fill the dialog with existing debtor's area and scheme
                selectedArea = areas.find { it.area_id == foundDebtor.area.area_id }
                selectedSchemeForDebtor = schemes.find { it.scheme_id == foundDebtor.scheme.scheme_id }
                // Clear any errors
                areaError = null
                schemeError = null
                // Show dialog for updating existing debtor
                showDebtorDialog = true
            } else {
                // No existing debtor - show dialog for new insertion
                isDebtorUpdate = false
                existingDebtor = null
                selectedArea = null
                selectedSchemeForDebtor = null
                areaError = null
                schemeError = null
                showDebtorDialog = true
            }
        }
    }

    // Load dropdown data when screen opens
    LaunchedEffect(Unit) {
        viewModel.getGroups()
        viewModel.loadLedgers()
        viewModel.getOrderBy()
        viewModel.getSchemes()
        viewModel.loadInventorySettings()
        viewModel.getAreas()
        focusRequesters["ledgerName"]?.requestFocus()
    }

    // Show debtor insertion dialog when new ledger is created and scheme is enabled
    // For existing ledger updates, the dialog is handled by the first LaunchedEffect above
    LaunchedEffect(createdLedger, isSchemeEnabled) {
        if (createdLedger != null && isSchemeEnabled && !isEdit) {
            // Clear any pending success message to prevent success dialog from showing
            viewModel.clearMsg()
            // Also reset success/failed states to ensure dialogs don't show
            success = false
            failed = false
            showDebtorDialog = true
            selectedArea = null
            selectedSchemeForDebtor = null
            areaError = null
            schemeError = null
            isDebtorUpdate = false
            existingDebtor = null
        }
    }

    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    LaunchedEffect(msg) {
        val m = msg
        if (m.isNotEmpty() && !showDebtorDialog) {
            if (m.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        }
    }

    LaunchedEffect(groupAddSuccess) {
        if (groupAddSuccess) {
            viewModel.resetGroupAddSuccess()
        }
    }

    // Auto-select newly added group when list refreshes
    LaunchedEffect(groups, pendingGroupNameToSelect) {
        if (pendingGroupNameToSelect != null && groups.isNotEmpty()) {
            val newGroup = groups.find { it.group_name == pendingGroupNameToSelect }
            if (newGroup != null) {
                groupId = newGroup.group_id
                hasChanges = true
                pendingGroupNameToSelect = null
            }
        }
    }

    // Observe bank details from view model
    val bankDetailsFromVm by viewModel.bankDetails.collectAsStateWithLifecycle()
    LaunchedEffect(bankDetailsFromVm) {
        val bd = bankDetailsFromVm
        if (bd != null) {
            bankName = bd.bank_name
            accountNo = bd.account_no
            ifscCode = bd.ifsc_code
            upiId = bd.upi_id
        }
    }

    // Reset scheme to empty when scheme is disabled in inventory settings
    LaunchedEffect(isSchemeEnabled) {
        if (!isSchemeEnabled) {
            scheme = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Ledger" else "Add Ledger", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { showBackConfirmation = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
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
            // Basic Details Section
            Text("Basic Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)


            FormTextField(
                value = ledgerName,
                onValueChange = { newName ->
                    ledgerName = newName
                    ledgerFullName = newName
                    checkNameExists(newName)
                    hasChanges = true
                },
                label = "Ledger Name *",
                focusRequester = focusRequesters["ledgerName"]!!,
                nextFocusRequester = focusRequesters["ledgerFullName"],
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = ledgerFullName,
                onValueChange = { ledgerFullName = it; hasChanges = true },
                label = "Ledger Full Name ",
                focusRequester = focusRequesters["ledgerFullName"]!!,
                nextFocusRequester = focusRequesters["orderBy"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = tamilText,
                onValueChange = { tamilText = it; hasChanges = true },
                label = "Tamil Text",
                focusRequester = focusRequesters["tamilText"]!!,
                nextFocusRequester = focusRequesters["orderBy"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = orderBy,
                onValueChange = { orderBy = it.filter { it.isDigit() }; hasChanges = true },
                label = "Order",
                focusRequester = focusRequesters["orderBy"]!!,
                nextFocusRequester = focusRequesters["address"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            GroupDropdown(
                groups = groups,
                selectedGroup = groups.find { it.group_id == groupId },
                onGroupSelected = { groupId = it.group_id; hasChanges = true },
                modifier = Modifier.fillMaxWidth(),
                label = "Select Group *",
                trailingIcon = {
                    IconButton(onClick = { showAddGroupDialog = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Group",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            // Scheme Dropdown (only shown if scheme is enabled in inventory settings)
            if (isSchemeEnabled) {
                val schemeOptions = schemes.map { it.scheme_name }
                StringDropdown(
                    options = schemeOptions,
                    selectedOption = schemeOptions.find { it == scheme },
                    onOptionSelected = { scheme = it; hasChanges = true },
                    label = "Scheme",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Address & Location Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Address & Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { isAddressExpanded = !isAddressExpanded }) {
                    Icon(
                        imageVector = if (isAddressExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isAddressExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isAddressExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        value = address,
                        onValueChange = { address = it; hasChanges = true },
                        label = "Address Line 1",
                        focusRequester = focusRequesters["address"]!!,
                        nextFocusRequester = focusRequesters["address1"],
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        scrollState = scrollState,
                        scope = scope
                    )

                    FormTextField(
                        value = address1,
                        onValueChange = { address1 = it; hasChanges = true },
                        label = "Address Line 2",
                        focusRequester = focusRequesters["address1"]!!,
                        nextFocusRequester = focusRequesters["place"],
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        scrollState = scrollState,
                        scope = scope
                    )

                    FormTextField(
                        value = place,
                        onValueChange = { place = it; hasChanges = true },
                        label = "Place",
                        focusRequester = focusRequesters["place"]!!,
                        nextFocusRequester = focusRequesters["pincode"],
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        scrollState = scrollState,
                        scope = scope
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FormTextField(
                            value = pincode,
                            onValueChange = { pincode = it.filter { it.isDigit() }; hasChanges = true },
                            label = "Pincode",
                            focusRequester = focusRequesters["pincode"]!!,
                            nextFocusRequester = focusRequesters["distance"],
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            scrollState = scrollState,
                            scope = scope,
                            modifier = Modifier.weight(1f)
                        )
                        FormTextField(
                            value = distance,
                            onValueChange = { distance = it; hasChanges = true },
                            label = "Distance",
                            focusRequester = focusRequesters["distance"]!!,
                            nextFocusRequester = focusRequesters["country"],
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            scrollState = scrollState,
                            scope = scope,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    CountryStatePicker(
                        selectedCountry = country,
                        selectedState = stateName,
                        onCountrySelected = { name, _ -> country = name; hasChanges = true },
                        onStateSelected = { name, code -> stateName = name; stateCode = code; hasChanges = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Contact Information Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Contact Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { isContactExpanded = !isContactExpanded }) {
                    Icon(
                        imageVector = if (isContactExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isContactExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isContactExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        value = contactNo,
                        onValueChange = { contactNo = it; hasChanges = true },
                        label = "Contact No",
                        focusRequester = focusRequesters["contactNo"]!!,
                        nextFocusRequester = focusRequesters["second"],
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )
                    FormTextField(
                        value = secondaryContact,
                        onValueChange = { secondaryContact = it; hasChanges = true },
                        label = "Secondary Contact No",
                        focusRequester = focusRequesters["second"]!!,
                        nextFocusRequester = focusRequesters["email"],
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
                        nextFocusRequester = focusRequesters["gstNo"],
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )
                }
            }

            // Tax & Identification Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tax & Identification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { isTaxExpanded = !isTaxExpanded }) {
                    Icon(
                        imageVector = if (isTaxExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isTaxExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isTaxExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        value = gstNo,
                        onValueChange = { gstNo = it.uppercase(); hasChanges = true },
                        label = "GST No",
                        focusRequester = focusRequesters["gstNo"]!!,
                        nextFocusRequester = focusRequesters["panNo"],
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )

                    FormTextField(
                        value = panNo,
                        onValueChange = { panNo = it.uppercase(); hasChanges = true },
                        label = "PAN No",
                        focusRequester = focusRequesters["panNo"]!!,
                        nextFocusRequester = focusRequesters["sacCode"],
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )

                    FormTextField(
                        value = sacCode,
                        onValueChange = { sacCode = it.uppercase(); hasChanges = true },
                        label = "SAC Code",
                        focusRequester = focusRequesters["sacCode"]!!,
                        nextFocusRequester = focusRequesters["openingBalance"],
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )
                }
            }

            // Financials Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Financials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { isFinancialsExpanded = !isFinancialsExpanded }) {
                    Icon(
                        imageVector = if (isFinancialsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isFinancialsExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isFinancialsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        value = openingBalance,
                        onValueChange = { openingBalance = it; hasChanges = true },
                        label = "Opening Balance",
                        focusRequester = focusRequesters["openingBalance"]!!,
                        nextFocusRequester = focusRequesters["creditLimits"],
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )

                    FormTextField(
                        value = creditLimits,
                        onValueChange = { creditLimits = it; hasChanges = true },
                        label = "Credit Limits",
                        focusRequester = focusRequesters["creditLimits"]!!,
                        nextFocusRequester = focusRequesters["creditDays"],
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )
                    FormTextField(
                        value = creditDays,
                        onValueChange = { creditDays = it; hasChanges = true },
                        label = "Credit Days",
                        focusRequester = focusRequesters["creditLimits"]!!,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        scrollState = scrollState,
                        scope = scope
                    )
                    StringDropdown(
                        options = listOf("DR", "CR"),
                        selectedOption = listOf("DR", "CR").find { it == transactionType },
                        onOptionSelected = { transactionType = it; hasChanges = true },
                        label = "Transaction Type",
                        modifier = Modifier.fillMaxWidth()
                    )

                    // IGST Status Radio Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("IGST Status", style = MaterialTheme.typography.labelMedium)
                            listOf("YES", "NO").forEach { option ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = igstStatus == option,
                                        onClick = { igstStatus = option; hasChanges = true }
                                    )
                                    Text(option)
                                }
                            }
                        }
                    }

                    // Bank Details Radio Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Bank Details", style = MaterialTheme.typography.labelMedium)
                            listOf("YES", "NO").forEach { option ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = bankDetails == option,
                                        onClick = { bankDetails = option; hasChanges = true }
                                    )
                                    Text(option)
                                }
                            }
                        }
                    }

                    // Bank Details Fields (shown when bankDetails == "YES")
                    AnimatedVisibility(visible = bankDetails == "YES") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormTextField(
                                value = bankName,
                                onValueChange = { bankName = it; hasChanges = true },
                                label = "Bank Name",
                                focusRequester = focusRequesters["bankName"]!!,
                                nextFocusRequester = focusRequesters["accountNo"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                scrollState = scrollState,
                                scope = scope
                            )
                            FormTextField(
                                value = accountNo,
                                onValueChange = { accountNo = it; hasChanges = true },
                                label = "Account Number",
                                focusRequester = focusRequesters["accountNo"]!!,
                                nextFocusRequester = focusRequesters["ifscCode"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                scrollState = scrollState,
                                scope = scope
                            )
                            FormTextField(
                                value = ifscCode,
                                onValueChange = { ifscCode = it.uppercase(); hasChanges = true },
                                label = "IFSC Code",
                                focusRequester = focusRequesters["ifscCode"]!!,
                                nextFocusRequester = focusRequesters["upiId"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                scrollState = scrollState,
                                scope = scope
                            )
                            FormTextField(
                                value = upiId,
                                onValueChange = { upiId = it; hasChanges = true },
                                label = "UPI ID",
                                focusRequester = focusRequesters["upiId"]!!,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                scrollState = scrollState,
                                scope = scope
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isDefault, onCheckedChange = { isDefault = it; hasChanges = true })
                            Text("Is Default")
                        }
                    }
                }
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
                            val newLedger = TblLedgerRequest(
                                ledger_id = ledgerCode,
                                ledger_name = ledgerName,
                                ledger_fullname = ledgerFullName,
                                order_by = orderBy.toIntOrNull() ?: 0,
                                group_id = groupId,
                                address = address,
                                address1 = address1,
                                place = place,
                                pincode = pincode.toIntOrNull() ?: 0,
                                country = country,
                                contact_no = contactNo,
                                email = email,
                                gst_no = gstNo,
                                pan_no = panNo,
                                state_code = stateCode,
                                state_name = stateName,
                                sac_code = sacCode,
                                igst_status = igstStatus,
                                opening_balance = openingBalance,
                                due_date = dueDate,
                                bank_details = bankDetails,
                                tamil_text = tamilText,
                                distance = distance.toDoubleOrNull() ?: 0.0,
                                is_active = isActive,
                                is_default = isDefault,
                                transaction_type = transactionType,
                                secondary_contact = secondaryContact,
                                credit_limit =  creditLimits,
                                credit_days = creditDays.toLongOrNull() ?:0,
                                scheme = scheme
                            )
                            scope.launch {
                                if (isEdit) {
                                    viewModel.updateLedger(ledgerCode, newLedger)
                                    // Wait a bit for the update to complete
                                    delay(500.milliseconds)

                                    // Save bank details if bankDetails is YES and ledger was saved
                                    if (bankDetails == "YES" && (bankName.isNotBlank() || accountNo.isNotBlank() || ifscCode.isNotBlank() || upiId.isNotBlank())) {
                                        val bankDetailsObj = TblBankDetails(
                                            ledger_id = ledgerCode,
                                            bank_name = bankName,
                                            account_no = accountNo,
                                            ifsc_code = ifscCode,
                                            upi_id = upiId
                                        )
                                        viewModel.updateBankDetails(bankDetailsObj)
                                    }
                                } else {
                                    val created = viewModel.addLedger(newLedger)
                                    // The created ledger will be observed via createdLedger state flow
                                    // Show debtor dialog if scheme is enabled (handled by LaunchedEffect)

                                    // Save bank details if bankDetails is YES and ledger was created
                                    if (created != null && bankDetails == "YES" && (bankName.isNotBlank() || accountNo.isNotBlank() || ifscCode.isNotBlank() || upiId.isNotBlank())) {
                                        val bankDetailsObj = TblBankDetails(
                                            ledger_id = created.ledger_id,
                                            bank_name = bankName,
                                            account_no = accountNo,
                                            ifsc_code = ifscCode,
                                            upi_id = upiId
                                        )
                                        viewModel.addBankDetails(bankDetailsObj)
                                    }
                                }
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = ledgerName.isNotBlank() && nameExistsError == null
                ) {
                    Text(if (isEdit) "Update" else "Save")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg,
                    onClick = {
                        success = false
                        viewModel.loadLedgers()
                        viewModel.clearMsg()
                        navController.popBackStack()
                    },
                    onDismiss = { success = false },
                    isError = false
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = msg,
                    onClick = {
                        failed = false
                        viewModel.loadLedgers()
                        viewModel.clearMsg()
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

            // Add New Group Dialog
            if (showAddGroupDialog) {
                AlertDialog(
                    onDismissRequest = { showAddGroupDialog = false },
                    title = { Text("Add New Group") },
                    text = {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            FormTextField(
                                value = newGroupName,
                                onValueChange = { newGroupName = it; newGroupFullName = it; newGroupNameError = null },
                                label = "Group Name *",
                                focusRequester = focusRequesters["groupName"]!!,
                                nextFocusRequester = focusRequesters["groupFullname"],
                                isError = newGroupNameError != null,
                                errorMessage = newGroupNameError,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newGroupFullName,
                                onValueChange = { newGroupFullName = it },
                                label = "Full Name",
                                focusRequester = focusRequesters["groupFullname"]!!,
                                nextFocusRequester = focusRequesters["groupNature"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newGroupNature,
                                onValueChange = { newGroupNature = it },
                                label = "Group Nature",
                                focusRequester = focusRequesters["groupNature"]!!,
                                nextFocusRequester = focusRequesters["groupOrder"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newGroupOrder,
                                onValueChange = { newGroupOrder = it },
                                label = "Order",
                                focusRequester = focusRequesters["groupOrder"]!!,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Number),
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { addNewGroup() }) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddGroupDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Debtor Insertion/Update Dialog (shown when scheme is enabled after ledger creation/update)
            // Determine which ledger to use: createdLedger for new ledgers, or ledger for existing ledgers
            val targetLedger = if (isEdit) ledger else createdLedger
            if (showDebtorDialog && targetLedger != null) {
                AlertDialog(
                    onDismissRequest = {
                        showDebtorDialog = false
                        // Only clear createdLedger for new ledger creation, not for edit
                        if (!isEdit) {
                            viewModel.clearCreatedLedger()
                        }
                        // Reset debtor update state
                        isDebtorUpdate = false
                        existingDebtor = null
                        navController.popBackStack()
                    },
                    title = { Text(if (isDebtorUpdate) "Update Debtor for Ledger: ${targetLedger.ledger_name}" else "Add Debtor for Ledger: ${targetLedger.ledger_name}") },
                    text = {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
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
                                                areaError = null
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Scheme Dropdown
                            var schemeExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = schemeExpanded,
                                onExpandedChange = { schemeExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedSchemeForDebtor?.scheme_name ?: "Select Scheme *",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Scheme *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                                selectedSchemeForDebtor = scheme
                                                schemeExpanded = false
                                                schemeError = null
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Ledger ID (read-only display)
                            Text(
                                "Ledger ID: ${targetLedger.ledger_id}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                // Validate selections
                                var hasError = false
                                if (selectedArea == null) {
                                    areaError = "Please select an area"
                                    hasError = true
                                }
                                if (selectedSchemeForDebtor == null) {
                                    schemeError = "Please select a scheme"
                                    hasError = true
                                }

                                if (!hasError) {
                                    debtorSaving = true
                                    scope.launch {
                                        val debtorRequest = DebtorRequest(
                                            debtor_id = if (isDebtorUpdate) existingDebtor!!.debtor_id else 0,
                                            ledger_id = targetLedger.ledger_id,
                                            area_id = selectedArea!!.area_id,
                                            scheme_id = selectedSchemeForDebtor!!.scheme_id,
                                            is_active = true
                                        )

                                        if (isDebtorUpdate) {
                                            // Update existing debtor
                                            debtorViewModel.updateDebtor(debtorRequest)
                                        } else {
                                            // Add new debtor
                                            debtorViewModel.addDebtor(debtorRequest)
                                        }

                                        // Wait a bit for the operation to complete
//                                        delay(500.milliseconds)

                                        debtorSaving = false
                                        showDebtorDialog = false
                                        // Only clear createdLedger for new ledger creation
                                        if (!isEdit) {
                                            viewModel.clearCreatedLedger()
                                        }
                                        // Reset debtor update state
                                        isDebtorUpdate = false
                                        existingDebtor = null
                                        navController.popBackStack()
                                    }
                                }
                            },
                            enabled = !debtorSaving
                        ) {
                            if (debtorSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SurfaceLight)
                            } else {
                                Text(if (isDebtorUpdate) "Update Debtor" else "Save Debtor")
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showDebtorDialog = false
                            // Only clear createdLedger for new ledger creation
                            if (!isEdit) {
                                viewModel.clearCreatedLedger()
                            }
                            // Reset debtor update state
                            isDebtorUpdate = false
                            existingDebtor = null
                            navController.popBackStack()
                        }) {
                            Text(if (isDebtorUpdate) "Cancel" else "Skip")
                        }
                    }
                )
            }
        }
    }
}