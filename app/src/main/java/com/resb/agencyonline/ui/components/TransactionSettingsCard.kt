package com.resb.agencyonline.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.util.CustomDialog
import com.resb.agencyonline.model.EmpId
import com.resb.agencyonline.model.InvLedgerMaster
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.model.TblCustomer
import com.resb.agencyonline.model.TblStaff
import com.resb.agencyonline.ui.theme.PrimaryGreen

/**
 * Shared transaction-settings editor used by purchase, sales, and return forms.
 *
 * The card intentionally only renders settings supplied by the screen's
 * ViewModel. Reserved calculated rows (PURCHASE, SALES, TAX, GST splits, etc.)
 * remain transaction-detail rows and are not made editable here.
 */
@Composable
fun TransactionSettingsCard(
    settings: List<InvTransactionSettingsResponse>,
    values: Map<String, String>,
    onValueChange: (String, String) -> Unit,
    title: String = "Transaction Settings",
    customers: List<TblCustomer> = emptyList(),
    staff: List<EmpId> = emptyList(),
    tableItems: List<Pair<String, String>> = emptyList(),
    onAddSettingClick: (() -> Unit)? = null,
    onRemoveSettingClick: ((String) -> Unit)? = null,
    emptyMessage: String = "No transaction settings selected.",
    emptyValue: String = "",
    ledgers: List<InvLedgerMaster> = emptyList(),
    partyLedger: InvLedgerMaster? = null,
    storeSelectedIdsForLookupTables: Boolean = false,
    ledgerOptions: List<Pair<String, String>> = emptyList()
) {
    if (settings.isEmpty() && onAddSettingClick == null) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = PrimaryGreen
                )
                if (onAddSettingClick != null) {
                    IconButton(onClick = onAddSettingClick) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add transaction setting",
                            tint = PrimaryGreen
                        )
                    }
                }
            }
            HorizontalDivider()
            if (settings.isEmpty()) {
                Text(
                    emptyMessage,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            settings.forEach { setting ->
                val settingId = setting.row ?: return@forEach
                val tableKey = setting.tableName.orEmpty().lowercase().filter(Char::isLetterOrDigit)
                val selectsTransactionLedger =
                    tableKey == "ledgerid" &&
                        (setting.name?.contains("-") == true ||
                            setting.name?.contains("cash", ignoreCase = true) == true)
                val requiresExplicitLookupSelection =
                    storeSelectedIdsForLookupTables &&
                        (tableKey in setOf("customer", "customerid", "empid") ||
                            selectsTransactionLedger)
                val value = values[settingId]
                    ?: if (requiresExplicitLookupSelection) {
                        ""
                    } else {
                        setting.defaultValue
                            ?: if (tableKey == "ledgerid") setting.name.orEmpty() else emptyValue
                    }
                val usesPartyLedger = partyLedger != null && tableKey == "ledger" &&
                    setting.name?.trim()?.lowercase().orEmpty() in setOf("-", "cash")

                if (onRemoveSettingClick != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            setting.displayName?.takeIf { it.isNotBlank() }
                                ?: setting.name.orEmpty(),
                            style = MaterialTheme.typography.labelMedium
                        )
                        IconButton(
                            onClick = { onRemoveSettingClick(settingId) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove transaction setting",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    if (isItemTableTransactionSetting(setting) && tableItems.isNotEmpty()) {
                        TransactionTableItemDropdown(
                            label = setting.name ?: "Item",
                            value = value,
                            tableItems = tableItems,
                            onSelected = { selected -> onValueChange(settingId, selected) }
                        )
                    } else if (selectsTransactionLedger && ledgerOptions.isNotEmpty()) {
                        val selectedLedger = ledgerOptions.firstOrNull {
                            it.first == value || it.second.equals(value, ignoreCase = true)
                        }
                        TransactionDropdownField(
                            label = setting.displayName?.takeIf { it.isNotBlank() }
                                ?: setting.name ?: "Ledger",
                            value = selectedLedger?.second ?: value,
                            onSearch = { query ->
                                ledgerOptions.filter { (id, name) ->
                                    id.contains(query, ignoreCase = true) ||
                                        name.contains(query, ignoreCase = true)
                                }
                            },
                            onSelected = { id, name ->
                                onValueChange(
                                    settingId,
                                    if (storeSelectedIdsForLookupTables) id else name
                                )
                            }
                        )
                    } else if (usesPartyLedger) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Ledger: ${partyLedger?.ledgerName ?: "Select the transaction ledger first"}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = value,
                                onValueChange = { newValue ->
                                    if (
                                        newValue.isEmpty() ||
                                        newValue.matches(Regex("^\\d*\\.?\\d*$"))
                                    ) {
                                        onValueChange(settingId, newValue)
                                    }
                                },
                                label = { Text("${setting.name ?: "Ledger"} Amount", fontSize = 11.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal
                                ),
                                suffix = {
                                    if (!setting.accounts.isNullOrBlank()) {
                                        Text(setting.accounts.orEmpty(), fontSize = 10.sp)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryGreen,
                                    focusedLabelColor = PrimaryGreen
                                )
                            )
                        }
                    } else if (tableKey in setOf("customer", "customerid")) {
                        val selectedCustomer = customers.find {
                            it.customer_id == value || it.customer_name == value
                        }
                        TransactionDropdownField(
                            label = setting.name ?: "Customer",
                            value = selectedCustomer?.customer_name ?: value,
                            onSearch = { query ->
                                customers.filter { 
                                    it.customer_name.contains(query, ignoreCase = true) || 
                                    it.customer_id.contains(query, ignoreCase = true) 
                                }.map { it.customer_id to it.customer_name }
                            },
                            onSelected = { id, name ->
                                onValueChange(
                                    settingId,
                                    if (storeSelectedIdsForLookupTables) id else name
                                )
                            }
                        )
                    } else if (tableKey == "empid") {
                        val selectedStaff = staff.find {
                            it.emp_id == value || it.emp_name == value
                        }
                        TransactionDropdownField(
                            label = setting.name ?: "Employee",
                            value = selectedStaff?.emp_name ?: value,
                            onSearch = { query ->
                                staff.filter { 
                                    it.emp_name.contains(query, ignoreCase = true) ||
                                    it.emp_id.contains(query, ignoreCase = true)
                                }.map { it.emp_id to it.emp_name }
                            },
                            onSelected = { id, name ->
                                onValueChange(
                                    settingId,
                                    if (storeSelectedIdsForLookupTables) id else name
                                )
                            }
                        )
                    } else if (tableKey == "ledgerid" && ledgers.isNotEmpty()) {
                        val selectedSettingLedger = ledgers.find {
                            it.ledgerId == value || it.ledgerName == value
                        }
                        TransactionDropdownField(
                            label = setting.name ?: "Ledger",
                            value = selectedSettingLedger?.ledgerName ?: value,
                            onSearch = { query ->
                                ledgers.filter {
                                    it.ledgerName?.contains(query, ignoreCase = true) == true ||
                                        it.ledgerId?.contains(query, ignoreCase = true) == true
                                }.mapNotNull { ledger ->
                                    val id = ledger.ledgerId
                                    val name = ledger.ledgerName
                                    if (id != null && name != null) id to name else null
                                }
                            },
                            onSelected = { id, name ->
                                onValueChange(
                                    settingId,
                                    if (storeSelectedIdsForLookupTables) id else name
                                )
                            }
                        )
                    } else {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { newValue ->
                                if (
                                    newValue.isEmpty() ||
                                    newValue.matches(Regex("^\\d*\\.?\\d*$"))
                                ) {
                                    onValueChange(settingId, newValue)
                                }
                            },
                            label = {
                                Text(
                                    setting.name ?: "Value",
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            ),
                            suffix = {
                                if (!setting.accounts.isNullOrBlank()) {
                                    Text(setting.accounts.orEmpty(), fontSize = 10.sp)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                focusedLabelColor = PrimaryGreen
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
fun TransactionSettingsPickerCard(
    settings: List<InvTransactionSettingsResponse>,
    values: Map<String, String>,
    onValueChange: (String, String) -> Unit,
    title: String = "Transaction Settings",
    customers: List<TblCustomer> = emptyList(),
    staff: List<EmpId> = emptyList(),
    tableItems: List<Pair<String, String>> = emptyList(),
    emptyValue: String = "",
    storeSelectedIdsForLookupTables: Boolean = false,
    ledgerOptions: List<Pair<String, String>> = emptyList()
) {
    val availableSettings = remember(settings) {
        settings.filter { setting ->
            !setting.row.isNullOrBlank() &&
                setting.isActive != false &&
                (setting.locked?.trim()?.uppercase() ?: "") !in setOf("H", "HIDE") &&
                setting.dataType?.trim()?.uppercase() != "CALCULATION"
        }
    }
    var selectedRows by remember(availableSettings) {
        mutableStateOf(
            availableSettings.mapNotNull { setting ->
                setting.row?.takeIf { !values[it].isNullOrBlank() }
            }.toSet()
        )
    }
    var selectionTouched by remember(availableSettings) { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(availableSettings, values.keys, selectionTouched) {
        if (!selectionTouched) {
            selectedRows = availableSettings.mapNotNull { setting ->
                setting.row?.takeIf { !values[it].isNullOrBlank() }
            }.toSet()
        }
    }

    val selectedSettings = availableSettings.filter { it.row?.let(selectedRows::contains) == true }
    val unselectedSettings = availableSettings.filter { it.row?.let(selectedRows::contains) != true }

    TransactionSettingsCard(
        settings = selectedSettings,
        values = values,
        onValueChange = onValueChange,
        title = title,
        customers = customers,
        staff = staff,
        tableItems = tableItems,
        emptyValue = emptyValue,
        storeSelectedIdsForLookupTables = storeSelectedIdsForLookupTables,
        ledgerOptions = ledgerOptions,
        onAddSettingClick = { showPicker = true },
        onRemoveSettingClick = { row ->
            selectionTouched = true
            selectedRows = selectedRows - row
            onValueChange(row, "")
        }
    )

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Add Transaction Setting") },
            text = {
                if (unselectedSettings.isEmpty()) {
                    Text("No more visible transaction settings are available.")
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp)
                    ) {
                        items(
                            items = unselectedSettings,
                            key = { it.row ?: it.id?.toString().orEmpty() }
                        ) { setting ->
                            ListItem(
                                headlineContent = {
                                    Text(
                                        setting.displayName?.takeIf { it.isNotBlank() }
                                            ?: setting.name.orEmpty()
                                    )
                                },
                                supportingContent = {
                                    setting.tableName
                                        ?.takeIf { it.isNotBlank() }
                                        ?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                },
                                modifier = Modifier.clickable {
                                    setting.row?.let {
                                        selectionTouched = true
                                        selectedRows = selectedRows + it
                                    }
                                    showPicker = false
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Close")
                }
            }
        )
    }
}

fun isItemTableTransactionSetting(setting: InvTransactionSettingsResponse): Boolean {
    val dataType = setting.dataType.orEmpty().trim().uppercase()
    val isAmountType = dataType in setOf(
        "N", "NUMBER", "NUMERIC", "AMOUNT", "DECIMAL", "DOUBLE", "FLOAT",
        "P", "PCT", "PERCENT", "PERCENTAGE"
    ) || dataType.isBlank()
    if (isAmountType) return false
    return isItemTableTransactionSetting(setting.tableName)
}

fun isItemTableTransactionSetting(tableName: String?): Boolean {
    val normalized = tableName.orEmpty()
        .filter(Char::isLetterOrDigit)
        .lowercase()
    return normalized in setOf(
        "item",
        "items",
        "itemid",
        "itemmaster",
        "itemmasterid",
        "tblitem",
        "tblitems",
        "tblitemmaster",
        "menuitem",
        "menuitemid",
        "tblmenuitem"
    ) || normalized.contains("item") && normalized.endsWith("id")
}

@Composable
fun TransactionTableItemDropdown(
    label: String,
    value: String,
    tableItems: List<Pair<String, String>>,
    onSelected: (String) -> Unit
) {
    val displayValue = tableItems.firstOrNull { (id, name) ->
        id == value || name.equals(value, ignoreCase = true)
    }?.second ?: value

    TransactionDropdownField(
        label = label,
        value = displayValue,
        onSearch = { query ->
            tableItems.filter { (id, name) ->
                id.contains(query, ignoreCase = true) ||
                    name.contains(query, ignoreCase = true)
            }
        },
        onSelected = { _, name -> onSelected(name) }
    )
}

@Composable
private fun TransactionDropdownField(
    label: String,
    value: String,
    onSearch: (String) -> List<Pair<String, String>>,
    onSelected: (String, String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }

    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label, fontSize = 11.sp) },
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true },
        enabled = false,
        trailingIcon = {
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryGreen)
        },
        colors = OutlinedTextFieldDefaults.colors(
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledBorderColor = MaterialTheme.colorScheme.outline,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingIconColor = PrimaryGreen
        )
    )

    if (showDialog) {
        CustomDialog(onDismissRequest = { showDialog = false }) {
            Card(
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Select $label", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        IconButton(onClick = { showDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text("Search...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    val items = onSearch(searchText)
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(items) { (id, name) ->
                            ListItem(
                                headlineContent = { Text(name) },
                                supportingContent = { Text(id, fontSize = 12.sp) },
                                modifier = Modifier.clickable {
                                    onSelected(id, name)
                                    showDialog = false
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}
