package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.InvTransactionResponse
import com.resb.agencyonline.model.InvTransactionSettingsRequest
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvTransactionSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvTransactionSettingsScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: InvTransactionSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var selectedTransaction by remember { mutableStateOf<InvTransactionResponse?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // localSettings holds the editable spreadsheet rows for the UI
    val localSettings = remember { mutableStateListOf<InvTransactionSettingsResponse>() }

    // Observe error message
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            showErrorDialog = true
        }
    }

    // Observe success message
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            showSuccessDialog = true
        }
    }

    // Load transactions and ledgers when screen starts
    LaunchedEffect(Unit) {
        viewModel.loadTransactions()
        viewModel.loadLedgers()
    }

    // Load settings when transaction selection changes
    LaunchedEffect(selectedTransaction) {
        if (selectedTransaction != null) {
            viewModel.loadSettings(selectedTransaction!!.transactionId ?: "")
        }
    }

    // Sync localSettings with viewModel settings
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    LaunchedEffect(settings) {
        localSettings.clear()
        localSettings.addAll(settings)
    }

    // Get ledgers from viewModel
    val ledgers by viewModel.ledgers.collectAsStateWithLifecycle()

    fun reorderSNo() {
        for (i in localSettings.indices) {
            localSettings[i] = localSettings[i].copy(row = (i + 1).toString())
        }
    }

    fun performBulkUpdate(silent: Boolean = false) {
        val currentTrans = selectedTransaction ?: return
        scope.launch {
            if (!silent) {
                // Show loading indicator
            }
            try {
                val deferreds = localSettings.map { setting ->
                    async {
                        val request = InvTransactionSettingsRequest(
                            transactionId = currentTrans.transactionId,
                            name = setting.name,
                            tableName = setting.tableName,
                            percentage = setting.percentage,
                            dataType = setting.dataType,
                            accounts = setting.accounts,
                            locked = setting.locked,
                            row = setting.row,
                            col_name = setting.col_name ?: "",
                            displayName = if (setting.displayName.isNullOrBlank()) setting.name else setting.displayName,
                            defaultValue = setting.defaultValue ?: "",
                            isActive = setting.isActive ?: true
                        )
                        if (setting.id != null) {
                            viewModel.updateSetting(request)
                        } else {
                            viewModel.addSetting(request)
                        }
                    }
                }
                val resultsList = deferreds.awaitAll()
                if (!silent) {
                    // Success message will be shown via viewModel
                }
                // Refresh data to sync with server IDs
                viewModel.loadSettings(currentTrans.transactionId ?: "")
            } catch (e: Exception) {
                if (!silent) Toast.makeText(context, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                if (!silent) {
                    // Hide loading indicator
                }
            }
        }
    }

    fun addRowBelow(index: Int) {
        val currentTrans = selectedTransaction ?: return
        val newItem = InvTransactionSettingsResponse(
            id = null,
            transactionId = currentTrans,
            name = "",
            tableName = "",
            col_name = "",
            percentage = 0.0,
            dataType = "N",
            displayName = "",
            defaultValue = "",
            accounts = "C",
            locked = "Y",
            row = "",
            isActive = true
        )
        if (index == -1) {
            localSettings.add(newItem)
        } else {
            localSettings.add(index + 1, newItem)
        }
        reorderSNo()
    }

    fun removeRow(index: Int) {
        val setting = localSettings[index]
        if (setting.id != null) {
            scope.launch {
                viewModel.deleteSetting(setting.id!!)
                localSettings.removeAt(index)
                reorderSNo()
                // Bulk update will be triggered by the screen to re-sync
            }
        } else {
            localSettings.removeAt(index)
            reorderSNo()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(Color(0xFFEDE4C4)) // Beige background
        ) {
            // Control row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Transaction: ", fontWeight = FontWeight.Bold)
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { expanded = true }) {
                            Text(selectedTransaction?.transactionName ?: "Select", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            (viewModel.transactions.collectAsStateWithLifecycle().value).forEach { trans ->
                                DropdownMenuItem(
                                    text = { Text(trans.transactionName ?: "") },
                                    onClick = {
                                        selectedTransaction = trans
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { performBulkUpdate() },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            when (val state = uiState) {
                is InvTransactionSettingsViewModel.UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryGreen)
                    }
                }
                is InvTransactionSettingsViewModel.UiState.Success -> {
                    // Spreadsheet-like Grid
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Column {
                            // Header Row
                            Row(modifier = Modifier.background(Color(0xFFDED6A9))) {
                                SpreadsheetHeaderCell("S.No", 50.dp)
                                SpreadsheetHeaderCell("Item Name", 200.dp)
                                SpreadsheetHeaderCell("Table", 150.dp)
                                SpreadsheetHeaderCell("Percentage", 100.dp)
                                SpreadsheetHeaderCell("Data Type", 100.dp)
                                SpreadsheetHeaderCell("Accounts", 100.dp)
                                SpreadsheetHeaderCell("Locked", 80.dp)
                                SpreadsheetHeaderCell("Actions", 100.dp)
                            }

                            // Data Rows
                            LazyColumn(modifier = Modifier.fillMaxHeight()) {
                                itemsIndexed(localSettings) { index, setting ->
                                    Row {
                                        SpreadsheetLabelCell(setting.row ?: "", 50.dp)

                                        // Item Name Cell: Dropdown if table is ledgerid, else text field
                                        if (setting.tableName?.lowercase() == "ledgerid") {
                                            SpreadsheetDropdownCell(
                                                value = setting.name ?: "",
                                                width = 200.dp,
                                                options = ledgers.map { it.ledger_name },
                                                onValueChange = { localSettings[index] = localSettings[index].copy(name = it) }
                                            )
                                        } else {
                                            SpreadsheetEditCell(setting.name ?: "", 200.dp) {
                                                localSettings[index] = localSettings[index].copy(name = it)
                                            }
                                        }

                                        // Table Cell: Dropdown with specific options + custom text entry
                                        SpreadsheetDropdownCell(
                                            value = setting.tableName ?: "",
                                            width = 150.dp,
                                            options = listOf("-","ledgerid", "empid", "customerid", "vehicleid", "billnoid", "quotationid"),
                                            onValueChange = { localSettings[index] = localSettings[index].copy(tableName = it) }
                                        )

                                        SpreadsheetEditCell(setting.percentage?.toString() ?: "", 100.dp, KeyboardType.Decimal) {
                                            localSettings[index] = localSettings[index].copy(percentage = it.toDoubleOrNull() ?: 0.0)
                                        }

                                        SpreadsheetEditCell(setting.dataType ?: "", 100.dp) {
                                            localSettings[index] = localSettings[index].copy(dataType = it)
                                        }

                                        SpreadsheetEditCell(setting.accounts ?: "", 100.dp) {
                                            localSettings[index] = localSettings[index].copy(accounts = it)
                                        }

                                        SpreadsheetEditCell(setting.locked ?: "", 80.dp) {
                                            localSettings[index] = localSettings[index].copy(locked = it)
                                        }

                                        // Action buttons
                                        Box(
                                            modifier = Modifier
                                                .width(100.dp)
                                                .height(35.dp)
                                                .border(0.5.dp, Color.Black),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { addRowBelow(index) }, modifier = Modifier.size(24.dp)) {
                                                    Icon(Icons.Default.Add, contentDescription = "Add Below", tint = PrimaryGreen)
                                                }
                                                Spacer(modifier = Modifier.width(28.dp))
                                                IconButton(onClick = { removeRow(index) }, modifier = Modifier.size(24.dp)) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Row", tint = Color.Red)
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    if (localSettings.isEmpty()) {
                                        Box(modifier = Modifier.padding(16.dp)) {
                                            Button(onClick = { addRowBelow(-1) }) {
                                                Text("Add First Row")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is InvTransactionSettingsViewModel.UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = state.message)
                    }
                }
            }
        }
    }

    // Error dialog
    if (showErrorDialog) {
        SuccessDialogWithButton(
            paddingValues = PaddingValues(16.dp),
            title = "Error",
            description = errorMessage ?: "An error occurred",
            onClick = {
                showErrorDialog = false
                viewModel.clearMessages()
            }
        )
    }

    // Success dialog
    if (showSuccessDialog) {
        SuccessDialogWithButton(
            paddingValues = PaddingValues(16.dp),
            title = "Success",
            description = successMessage ?: "Operation completed successfully",
            onClick = {
                showSuccessDialog = false
                viewModel.clearMessages()
            }
        )
    }
}

@Composable
private fun SpreadsheetHeaderCell(text: String, width: Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(35.dp)
            .border(0.5.dp, Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun SpreadsheetLabelCell(text: String, width: Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(35.dp)
            .border(0.5.dp, Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 12.sp)
    }
}

@Composable
private fun SpreadsheetEditCell(
    value: String,
    width: Dp,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(35.dp)
            .border(0.5.dp, Color.Black),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 12.sp, color = Color.Black),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true
        )
    }
}

@Composable
private fun SpreadsheetDropdownCell(
    value: String,
    width: Dp,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .width(width)
            .height(35.dp)
            .border(0.5.dp, Color.Black)
            .clickable { showDialog = true },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(fontSize = 12.sp, color = Color.Black),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
        }
    }

    if (showDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showDialog = false }) {
                    Text("Done")
                }
            },
            title = { Text("Select Option", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    androidx.compose.material3.OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search...") },
                        trailingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        val filteredOptions = options.filter { it.contains(searchText, ignoreCase = true) }
                        items(filteredOptions) { option ->
                            Text(
                                text = option,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onValueChange(option)
                                        showDialog = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                fontSize = 14.sp
                            )
                            androidx.compose.material.Divider(thickness = 0.5.dp, color = Color.Gray)
                        }
                    }
                }
            }
        )
    }
}