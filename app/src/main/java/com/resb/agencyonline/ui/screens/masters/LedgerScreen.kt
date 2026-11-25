package com.resb.agencyonline.ui.screens.masters

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.IconButton
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.TblGroupDetails
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.model.TblLedgerRequest
import com.resb.agencyonline.ui.components.CountryStatePicker
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.LedgerViewModel
import com.resb.agencyonline.util.*
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    viewModel: LedgerViewModel = hiltViewModel(),
    drawerState: DrawerState,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<TblLedgerDetails?>(null) }
    var ledgerToDelete by remember { mutableStateOf<TblLedgerDetails?>(null) }
    val scope = rememberCoroutineScope()
    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val groups by viewModel.group.collectAsStateWithLifecycle()
    val order by viewModel.orderBy.collectAsStateWithLifecycle()
    val msg by viewModel.msg.collectAsStateWithLifecycle()
    var showAlert by remember { mutableStateOf(false) }
    
    var ledgerIdForNew by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadLedgers()
        viewModel.getGroups()
        viewModel.getOrderBy()
    }
    LaunchedEffect(msg) {
        if (msg.isNotEmpty()) {
            showAlert = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row {
                        Column {
                            androidx.compose.material3.Text(
                                "Ledger List",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceLight
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                actions = {
                    IconButton(onClick = { 
                        scope.launch {
                            ledgerIdForNew = viewModel.getNextLedgerCode()
                            editingGroup = null
                            showDialog = true 
                        }
                    }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add Ledger",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
    ) { paddingValues ->
        when (val state = ledgerState) {
            is LedgerViewModel.LedgerUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }

            is LedgerViewModel.LedgerUiState.Error -> {
                Text(
                    "Error: ${state.message}",
                    modifier = Modifier
                        .padding(paddingValues)
                        .padding(16.dp)
                )
            }

            is LedgerViewModel.LedgerUiState.Success -> {
                val ledgers = state.ledgers
                if (ledgers.isEmpty()) {
                    Text(
                        "No ledger details found.",
                        modifier = Modifier
                            .padding(paddingValues)
                            .padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .padding(paddingValues)
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {

                        items(ledgers) { group ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                elevation = CardDefaults.cardElevation(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "${group.ledger_id} - ${group.ledger_name} (${group.ledger_fullname})",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(group.group.group_name)
                                        Text(if (group.is_active) "Active" else "Inactive")
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(onClick = {
                                            editingGroup = group
                                            showDialog = true
                                        }) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = BluePrimary
                                            )
                                        }
                                        if (!group.is_default){
                                            IconButton(onClick = { ledgerToDelete = group }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }

                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showDialog) {
            LedgerDialog(
                ledger = editingGroup,
                nextId = ledgerIdForNew,
                onDismiss = {
                    showDialog = false
                },
                onSave = {
                    if (editingGroup == null)
                        viewModel.addLedger(it)
                    else
                        viewModel.updateLedger(it.ledger_id, it)
                    showDialog = false
                },
                group = groups,
                onBankDialog = {},
                order = order.toIntOrNull() ?: 0
            )
        }
        if (showAlert) {
            SuccessDialogWithButton(
                title = "Success",
                paddingValues = paddingValues,
                description = msg,
                onClick = {
                    showAlert = false
                    viewModel.loadLedgers()
                    viewModel.clearMsg()
                },
            )
        }

        ledgerToDelete?.let { ledger ->
            AlertDialog(
                onDismissRequest = { ledgerToDelete = null },
                title = { androidx.compose.material3.Text("Confirm Delete") },
                text = { androidx.compose.material3.Text("Are you sure you want to delete ledger '${ledger.ledger_name}'?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteLedger(ledger.ledger_id.toIntOrNull() ?: 0)
                            ledgerToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        androidx.compose.material3.Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { ledgerToDelete = null }) {
                        androidx.compose.material3.Text("Cancel")
                    }
                }
            )
        }
    }

}

@Composable
fun LedgerDialog(
    ledger: TblLedgerDetails?,
    nextId: String = "",
    onDismiss: () -> Unit,
    onSave: (TblLedgerRequest) -> Unit,
    group: List<TblGroupDetails>,
    onBankDialog: () -> Unit,
    order: Int
) {
    val options = listOf("YES", "NO")
    val openingOptions = listOf("0DR", "0CR")

    // Ledger Basic fields
    var ledgerName by remember { mutableStateOf(ledger?.ledger_name ?: "") }
    var ledgerFullName by remember { mutableStateOf(ledger?.ledger_fullname ?: "") }
    var orderBy by remember { mutableStateOf(ledger?.order_by ?: order) }
    var groupId by remember { mutableStateOf(ledger?.group?.group_id ?: "") }

    // Ledger Other Fields
    var address by remember { mutableStateOf(ledger?.address ?: "") }
    var address1 by remember { mutableStateOf(ledger?.address1 ?: "") }
    var place by remember { mutableStateOf(ledger?.place ?: "") }
    var distance by remember { mutableStateOf(ledger?.distance ?: 0.0) }
    var pincode by remember { mutableStateOf(ledger?.pincode ?: 0) }
    var country by remember { mutableStateOf(ledger?.country ?: "") }
    var stateCode by remember { mutableStateOf(ledger?.state_code ?: "") }
    var stateName by remember { mutableStateOf(ledger?.state_name ?: "") }
    var contact_no by remember { mutableStateOf(ledger?.contact_no ?: "") }
    var email by remember { mutableStateOf(ledger?.email ?: "") }
    var bankDetails by remember { mutableStateOf(ledger?.bank_details ?: options.first()) }
    var sacCode by remember { mutableStateOf(ledger?.sac_code ?: "") }
    var panNo by remember { mutableStateOf(ledger?.pan_no ?: "") }
    var gstNo by remember { mutableStateOf(ledger?.gst_no ?: "") }
    var igst_status by remember { mutableStateOf(ledger?.igst_status ?: options.first()) }
    var openingBalance by remember { mutableStateOf(ledger?.opening_balance ?: "0") }
    var tamilText by remember { mutableStateOf(ledger?.tamil_text ?: "") }
    var dueDate by remember { mutableStateOf(ledger?.due_date ?: getCurrentDateModern()) }
    var isDefault by remember { mutableStateOf(ledger?.is_default ?: false) }
    var isActive by remember { mutableStateOf(ledger?.is_active ?: true) }
    var transactionType by remember { mutableStateOf(ledger?.transaction_type ?: openingOptions.first()) }

    ReusableBottomSheet(
        onDismiss = onDismiss,
        title = if (ledger != null) "Edit Ledger" else "Add Ledger",
        onSave = {
            val request = TblLedgerRequest(
                ledger_id = ledger?.ledger_id ?: nextId,
                ledger_name = ledgerName,
                ledger_fullname = ledgerFullName,
                order_by = orderBy,
                group_id = groupId,
                address = address,
                address1 = address1,
                place = place,
                pincode = pincode,
                country = country,
                contact_no = contact_no,
                email = email,
                gst_no = gstNo,
                pan_no = panNo,
                state_code = stateCode,
                state_name = stateName,
                sac_code = sacCode,
                igst_status = igst_status,
                opening_balance = openingBalance,
                due_date = dueDate,
                bank_details = bankDetails,
                tamil_text = tamilText,
                distance = distance,
                is_active = isActive,
                is_default = isDefault,
                transaction_type = transactionType
            )
            onSave(request)
        },
        isSaveEnabled = ledgerName.isNotBlank(),
        buttonText = if (ledger != null) "Update" else "Add"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Basic Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            
            OutlinedTextField(
                value = if (ledger != null) ledger.ledger_id else nextId,
                onValueChange = {},
                readOnly = true,
                label = { Text("Ledger ID") },
                modifier = Modifier.fillMaxWidth()
            )
            
            OutlinedTextField(
                value = ledgerName,
                onValueChange = { ledgerName = it },
                label = { Text("Ledger Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ledgerFullName,
                onValueChange = { ledgerFullName = it },
                label = { Text("Ledger Full Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tamilText,
                onValueChange = { tamilText = it },
                label = { Text("Tamil Text") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = if (orderBy == 0) "" else orderBy.toString(),
                    onValueChange = { orderBy = it.toIntOrNull() ?: 0 },
                    label = { Text("Order") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

            }

            GroupDropdown(
                groups = group,
                selectedGroup = group.find { it.group_id == groupId },
                onGroupSelected = { groupId = it.group_id },
                modifier = Modifier.fillMaxWidth(),
                label = "Select Group"
            )

            Text("Address & Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address Line 1") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address1,
                onValueChange = { address1 = it },
                label = { Text("Address Line 2") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                label = { Text("Place") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = if (pincode == 0) "" else pincode.toString(),
                    onValueChange = { pincode = it.toIntOrNull() ?: 0 },
                    label = { Text("Pincode") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = distance.toString(),
                    onValueChange = { distance = it.toDoubleOrNull() ?: 0.0 },
                    label = { Text("Distance") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }

            CountryStatePicker(
                selectedCountry   = country,
                selectedState     = stateName,
                onCountrySelected = { name,code -> country = name },
                onStateSelected   = { name, code -> stateName = name; stateCode = code },
                modifier          = Modifier.fillMaxWidth()
            )

            Text("Contact Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = contact_no,
                onValueChange = { contact_no = it },
                label = { Text("Contact No") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            Text("Tax & Identification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = gstNo,
                onValueChange = { gstNo = it },
                label = { Text("GST No") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = panNo,
                onValueChange = { panNo = it },
                label = { Text("PAN No") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sacCode,
                onValueChange = { sacCode = it },
                label = { Text("SAC Code") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Financials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = openingBalance,
                onValueChange = { openingBalance = it },
                label = { Text("Opening Balance") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                    value = transactionType,
            onValueChange = { transactionType = it },
            label = { Text("Trans. Type") },
            modifier = Modifier.fillMaxWidth()
            )
            
//            OutlinedTextField(
//                value = dueDate,
//                onValueChange = { dueDate = it },
//                label = { Text("Due Date") },
//                modifier = Modifier.fillMaxWidth()
//            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("IGST Status", style = MaterialTheme.typography.labelMedium)
                    options.forEach { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.RadioButton(
                                selected = igst_status == option,
                                onClick = { igst_status = option }
                            )
                            Text(option)
                        }
                    }
                }
//                Column(Modifier.weight(1f)) {
//                    Text("Bank Details", style = MaterialTheme.typography.labelMedium)
//                    options.forEach { option ->
//                        Row(verticalAlignment = Alignment.CenterVertically) {
//                            androidx.compose.material3.RadioButton(
//                                selected = bankDetails == option,
//                                onClick = { bankDetails = option }
//                            )
//                            Text(option)
//                        }
//                    }
//                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Is Default")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("Is Active")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
