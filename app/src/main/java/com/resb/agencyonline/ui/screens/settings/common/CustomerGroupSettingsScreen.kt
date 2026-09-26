package com.resb.agencyonline.ui.screens.settings.common

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.model.CustomerGroup
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerGroupSettingsScreen(
    onBackPressed: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val tenantId = sessionManager.getCompanyCode() ?: ""

    var groups by remember { mutableStateOf<List<CustomerGroup>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var groupToDelete by remember { mutableStateOf<CustomerGroup?>(null) }
    var editingGroup by remember { mutableStateOf<CustomerGroup?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    suspend fun refreshGroups() {
        isLoading = true
        errorMessage = null
        try {
            val response = apiService.getAllCustomerGroups(tenantId)
            if (!response.isSuccessful) {
                throw IllegalStateException("Unable to load customer groups")
            }
            groups = response.body().orEmpty()
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unable to load customer groups"
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshGroups()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Customer Groups", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            try {
                                val response = apiService.getNextCustomerGroupCode(tenantId)
                                if (!response.isSuccessful) {
                                    throw IllegalStateException("Unable to get the next group code")
                                }
                                val nextCode = response.body()?.get("nextCode").orEmpty()
                                if (nextCode.isBlank()) {
                                    showMessage("The next customer group code was not returned")
                                } else {
                                    editingGroup = CustomerGroup(customer_group_id = nextCode)
                                    showDialog = true
                                }
                            } catch (e: Exception) {
                                showMessage(e.message ?: "Unable to get the next group code")
                            }
                        }
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Customer Group", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when {
                isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = PrimaryGreen
                )

                errorMessage != null -> Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { scope.launch { refreshGroups() } }) {
                        Text("Retry")
                    }
                }

                groups.isEmpty() -> Text(
                    text = "No customer groups found",
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groups, key = { it.customer_group_id }) { group ->
                        CustomerGroupCard(
                            group = group,
                            onEdit = {
                                editingGroup = group
                                showDialog = true
                            },
                            onDelete = { groupToDelete = group }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        CustomerGroupDialog(
            group = editingGroup,
            onDismiss = {
                showDialog = false
                editingGroup = null
            },
            onSave = { group ->
                scope.launch {
                    try {
                        val duplicateInList = groups.any {
                            it.customer_group_id != group.customer_group_id &&
                                it.group_name.equals(group.group_name, ignoreCase = true)
                        }
                        if (duplicateInList) {
                            showMessage("Customer group name already exists")
                            return@launch
                        }

                        val isUnchangedExistingName = groups.any {
                            it.customer_group_id == group.customer_group_id &&
                                it.group_name.equals(group.group_name, ignoreCase = true)
                        }
                        if (!isUnchangedExistingName) {
                            val existsResponse = apiService.checkCustomerGroupExists(
                                group.group_name,
                                tenantId
                            )
                            if (!existsResponse.isSuccessful || existsResponse.body()?.data == false) {
                                showMessage("Customer group name already exists")
                                return@launch
                            }
                        }

                        val response = if (groups.any {
                                it.customer_group_id == group.customer_group_id
                            }) {
                            apiService.updateCustomerGroup(
                                group.customer_group_id,
                                group,
                                tenantId
                            )
                        } else {
                            apiService.createCustomerGroup(group, tenantId)
                        }
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Unable to save customer group")
                        }
                        refreshGroups()
                        showDialog = false
                        editingGroup = null
                        showMessage("Customer group saved successfully")
                    } catch (e: Exception) {
                        showMessage(e.message ?: "Unable to save customer group")
                    }
                }
            }
        )
    }

    groupToDelete?.let { group ->
        AlertDialog(
            onDismissRequest = { groupToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Delete customer group '${group.group_name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val response = apiService.deleteCustomerGroup(
                                    group.customer_group_id,
                                    tenantId
                                )
                                if (!response.isSuccessful) {
                                    throw IllegalStateException("Unable to delete customer group")
                                }
                                refreshGroups()
                                showMessage("Customer group deleted")
                            } catch (e: Exception) {
                                showMessage(e.message ?: "Unable to delete customer group")
                            } finally {
                                groupToDelete = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { groupToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomerGroupCard(
    group: CustomerGroup,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MobileOptimizedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.group_name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${group.customer_group_id} • ${group.fullname.ifBlank { "No full name" }}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (group.tamiltext.isNotBlank()) {
                    Text(
                        text = group.tamiltext,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    text = "Order: ${group.order}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = BluePrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CustomerGroupDialog(
    group: CustomerGroup?,
    onDismiss: () -> Unit,
    onSave: (CustomerGroup) -> Unit
) {
    var groupName by remember(group) { mutableStateOf(group?.group_name.orEmpty()) }
    var fullName by remember(group) { mutableStateOf(group?.fullname.orEmpty()) }
    var tamilText by remember(group) { mutableStateOf(group?.tamiltext.orEmpty()) }
    var order by remember(group) { mutableStateOf(group?.order?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (group?.group_name.isNullOrBlank()) "Add Customer Group" else "Edit Customer Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = group?.customer_group_id.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Group Code") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tamilText,
                    onValueChange = { tamilText = it },
                    label = { Text("Tamil Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = order,
                    onValueChange = { order = it.filter(Char::isDigit) },
                    label = { Text("Order") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        CustomerGroup(
                            customer_group_id = group?.customer_group_id.orEmpty(),
                            group_name = groupName.trim(),
                            fullname = fullName.trim(),
                            tamiltext = tamilText.trim(),
                            order = order.toIntOrNull() ?: 0
                        )
                    )
                },
                enabled = groupName.isNotBlank() && group?.customer_group_id?.isNotBlank() == true
            ) {
                Text(if (group?.group_name.isNullOrBlank()) "Save" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}