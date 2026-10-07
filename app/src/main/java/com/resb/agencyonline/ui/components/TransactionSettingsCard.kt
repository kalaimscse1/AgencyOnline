package com.resb.agencyonline.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import com.resb.agencyonline.model.EmpId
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
    tableItems: List<Pair<String, String>> = emptyList()
) {
    if (settings.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = PrimaryGreen
            )
            HorizontalDivider()
            settings.forEach { setting ->
                val settingId = setting.row ?: return@forEach
                val value = values[settingId] ?: setting.defaultValue ?: ""
                val tableName = setting.tableName?.lowercase()

                Row(modifier = Modifier.fillMaxWidth()) {
                    if (isItemTableTransactionSetting(tableName) && tableItems.isNotEmpty()) {
                        TransactionTableItemDropdown(
                            label = setting.name ?: "Item",
                            value = value,
                            tableItems = tableItems,
                            onSelected = { selected -> onValueChange(settingId, selected) }
                        )
                    } else if (tableName == "customerid") {
                        val selectedCustomer = customers.find { it.customer_name == value }
                        TransactionDropdownField(
                            label = setting.name ?: "Customer",
                            value = selectedCustomer?.customer_name ?: value,
                            onSearch = { query ->
                                customers.filter { 
                                    it.customer_name.contains(query, ignoreCase = true) || 
                                    it.customer_id.contains(query, ignoreCase = true) 
                                }.map { it.customer_id to it.customer_name }
                            },
                            onSelected = { id -> onValueChange(settingId, id) }
                        )
                    } else if (tableName == "empid") {
                        val selectedStaff = staff.find { it.emp_name == value }
                        TransactionDropdownField(
                            label = setting.name ?: "Employee",
                            value = selectedStaff?.emp_name ?: value,
                            onSearch = { query ->
                                staff.filter { 
                                    it.emp_name.contains(query, ignoreCase = true) ||
                                    it.emp_name.contains(query, ignoreCase = true)
                                }.map { it.emp_id to it.emp_name }
                            },
                            onSelected = { id -> onValueChange(settingId, id) }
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
        onSelected = onSelected
    )
}

@Composable
private fun TransactionDropdownField(
    label: String,
    value: String,
    onSearch: (String) -> List<Pair<String, String>>,
    onSelected: (String) -> Unit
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
        Dialog(onDismissRequest = { showDialog = false }) {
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
                                    onSelected(name)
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
