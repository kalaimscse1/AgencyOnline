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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.model.EmpId
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmpIdSettingsScreen(
    onBackPressed: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tenantId = sessionManager.getCompanyCode().orEmpty()

    var empIds by remember { mutableStateOf<List<EmpId>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editingEmpId by remember { mutableStateOf<EmpId?>(null) }
    var empIdToDelete by remember { mutableStateOf<EmpId?>(null) }

    fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    suspend fun refreshEmpIds() {
        isLoading = true
        errorMessage = null
        try {
            val response = apiService.getAllEmpIds(tenantId)
            if (!response.isSuccessful) {
                throw IllegalStateException("Unable to load employee IDs")
            }
            empIds = response.body().orEmpty()
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unable to load employee IDs"
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshEmpIds()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Employee IDs", color = SurfaceLight) },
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
                                val response = apiService.getNextEmpCode(tenantId)
                                if (response.isSuccessful) {
                                    val nextCode = response.body()?.get("nextCode") ?: ""
                                    editingEmpId = EmpId(emp_id = nextCode, emp_name = "", fullname = "", order = 0, posting = "")
                                    showDialog = true
                                } else {
                                    showMessage("Failed to get next employee code")
                                }
                            } catch (e: Exception) {
                                showMessage("Error: ${e.message}")
                            }
                        }
                    }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Employee ID",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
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
                    Text(errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { scope.launch { refreshEmpIds() } }) {
                        Text("Retry")
                    }
                }

                empIds.isEmpty() -> Text(
                    text = "No employee IDs found",
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(empIds, key = { it.emp_id }) { item ->
                        EmpIdCard(
                            empId = item,
                            onEdit = {
                                editingEmpId = item
                                showDialog = true
                            },
                            onDelete = { empIdToDelete = item }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        EmpIdDialog(
            empId = editingEmpId,
            isEdit = empIds.any { it.emp_id == editingEmpId?.emp_id },
            onDismiss = {
                showDialog = false
                editingEmpId = null
            },
            onSave = { value ->
                scope.launch {
                    try {
                        val isUpdate = empIds.any { it.emp_id == value.emp_id }
                        val response = if (!isUpdate) {
                            apiService.createEmpId(value, tenantId)
                        } else {
                            apiService.updateEmpId(
                                value.emp_id,
                                value,
                                tenantId
                            )
                        }
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Unable to save employee ID")
                        }
                        refreshEmpIds()
                        showDialog = false
                        editingEmpId = null
                        showMessage("Employee ID saved successfully")
                    } catch (e: Exception) {
                        showMessage(e.message ?: "Unable to save employee ID")
                    }
                }
            }
        )
    }

    empIdToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { empIdToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Delete employee ID '${item.emp_id}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val response = apiService.deleteEmpId(item.emp_id, tenantId)
                                if (!response.isSuccessful) {
                                    throw IllegalStateException("Unable to delete employee ID")
                                }
                                refreshEmpIds()
                                showMessage("Employee ID deleted")
                            } catch (e: Exception) {
                                showMessage(e.message ?: "Unable to delete employee ID")
                            } finally {
                                empIdToDelete = null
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
                TextButton(onClick = { empIdToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EmpIdCard(
    empId: EmpId,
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
                    text = empId.emp_id,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(empId.emp_name, style = MaterialTheme.typography.bodyMedium)
                if (empId.fullname.isNotBlank()) {
                    Text(empId.fullname, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "Order: ${empId.order} • Posting: ${empId.posting}",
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
private fun EmpIdDialog(
    empId: EmpId?,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (EmpId) -> Unit
) {
    var id by remember(empId) { mutableStateOf(empId?.emp_id.orEmpty()) }
    var name by remember(empId) { mutableStateOf(empId?.emp_name.orEmpty()) }
    var fullname by remember(empId) { mutableStateOf(empId?.fullname.orEmpty()) }
    var order by remember(empId) { mutableStateOf(empId?.order?.toString() ?: "0") }
    var posting by remember(empId) { mutableStateOf(empId?.posting.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEdit) "Add Employee ID" else "Edit Employee ID") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text("Employee ID") },
                    readOnly = true, // ID is pre-filled or fixed during edit
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Employee Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullname,
                    onValueChange = { fullname = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = order,
                    onValueChange = { order = it.filter(Char::isDigit) },
                    label = { Text("Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = posting,
                    onValueChange = { posting = it },
                    label = { Text("Posting") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        EmpId(
                            emp_id = id.trim(),
                            emp_name = name.trim(),
                            fullname = fullname.trim(),
                            order = order.toIntOrNull() ?: 0,
                            posting = posting.trim()
                        )
                    )
                },
                enabled = id.isNotBlank() && name.isNotBlank()
            ) {
                Text(if (!isEdit) "Save" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}