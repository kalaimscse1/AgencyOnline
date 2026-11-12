package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.model.TblSettings
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import kotlinx.coroutines.launch
import retrofit2.Response

private fun <T> Response<T>.failureMessage(): String =
    errorBody()?.string()?.takeIf { it.isNotBlank() } ?: message().ifBlank { "Request failed" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TblSettingsScreen(
    onBackPressed: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager
) {
    val tenantId = sessionManager.getCompanyCode().orEmpty()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var settingsList by remember { mutableStateOf<List<TblSettings>>(emptyList()) }
    var formNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedFormName by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var formPickerExpanded by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var settingToEdit by remember { mutableStateOf<TblSettings?>(null) }
    var settingToDelete by remember { mutableStateOf<TblSettings?>(null) }

    suspend fun fetchAllSettings() {
        isLoading = true
        loadError = null
        try {
            val response = apiService.getAllTblSettings(tenantId)
            if (response.isSuccessful) {
                val list = response.body().orEmpty().sortedWith(
                    compareBy<TblSettings> { it.formname }.thenBy { it.field }
                )
                settingsList = list
                formNames = list.map { it.formname }.distinct().sorted()
            } else {
                loadError = response.failureMessage()
            }
        } catch (e: Exception) {
            loadError = e.message ?: "Failed to connect to server"
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        fetchAllSettings()
    }

    BackHandler {
        onBackPressed()
    }

    val filteredSettings = remember(settingsList, selectedFormName, searchQuery) {
        settingsList.filter { item ->
            val matchesForm = selectedFormName == null || item.formname.equals(selectedFormName, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                item.formname.contains(searchQuery, ignoreCase = true) ||
                item.field.contains(searchQuery, ignoreCase = true) ||
                item.data.contains(searchQuery, ignoreCase = true)
            matchesForm && matchesQuery
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Form Settings Data", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch { fetchAllSettings() }
                        },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            settingToEdit = null
                            showEditor = true
                        },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Setting", tint = Color.White)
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Form Picker & Search Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Form Filter Box
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedCard(
                        onClick = { formPickerExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Form Filter", style = MaterialTheme.typography.labelSmall, color = PrimaryGreen)
                                Text(
                                    selectedFormName ?: "All Forms",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(Icons.Default.ExpandMore, contentDescription = null)
                        }
                    }

                    DropdownMenu(
                        expanded = formPickerExpanded,
                        onDismissRequest = { formPickerExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Forms", fontWeight = FontWeight.Bold) },
                            onClick = {
                                selectedFormName = null
                                formPickerExpanded = false
                            }
                        )
                        HorizontalDivider()
                        formNames.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    selectedFormName = name
                                    formPickerExpanded = false
                                }
                            )
                        }
                    }
                }

                // Search Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search field/data...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            } else if (loadError != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Error: $loadError", color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { scope.launch { fetchAllSettings() } }) {
                            Text("Retry")
                        }
                    }
                }
            } else if (filteredSettings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No settings entries found.", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSettings, key = { it.settings_id }) { setting ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = PrimaryGreen.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = setting.formname,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = setting.field,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Data: ${setting.data}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.Gray
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        settingToEdit = setting
                                        showEditor = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PrimaryGreen)
                                }

                                IconButton(
                                    onClick = {
                                        settingToDelete = setting
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TblSettingsEditorDialog(
            setting = settingToEdit,
            existingFormNames = formNames,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                showEditor = false
                scope.launch {
                    isBusy = true
                    try {
                        if (updated.settings_id == 0L) {
                            val response = apiService.createTblSettings(updated, tenantId)
                            if (response.isSuccessful) {
                                snackbarHostState.showSnackbar("Setting created successfully")
                                fetchAllSettings()
                            } else {
                                snackbarHostState.showSnackbar("Creation failed: ${response.failureMessage()}")
                            }
                        } else {
                            val response = apiService.updateTblSettings(updated.settings_id, updated, tenantId)
                            if (response.isSuccessful) {
                                snackbarHostState.showSnackbar("Setting updated successfully")
                                fetchAllSettings()
                            } else {
                                snackbarHostState.showSnackbar("Update failed: ${response.failureMessage()}")
                            }
                        }
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Error: ${e.message}")
                    } finally {
                        isBusy = false
                    }
                }
            }
        )
    }

    if (settingToDelete != null) {
        val target = settingToDelete!!
        AlertDialog(
            onDismissRequest = { settingToDelete = null },
            title = { Text("Delete Setting Entry") },
            text = { Text("Are you sure you want to delete field '${target.field}' for form '${target.formname}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        settingToDelete = null
                        scope.launch {
                            isBusy = true
                            try {
                                val response = apiService.deleteTblSettingsById(target.settings_id, tenantId)
                                if (response.isSuccessful) {
                                    snackbarHostState.showSnackbar("Setting deleted")
                                    fetchAllSettings()
                                } else {
                                    snackbarHostState.showSnackbar("Delete failed: ${response.failureMessage()}")
                                }
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("Error: ${e.message}")
                            } finally {
                                isBusy = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { settingToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TblSettingsEditorDialog(
    setting: TblSettings?,
    existingFormNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (TblSettings) -> Unit
) {
    var formNameInput by remember { mutableStateOf(setting?.formname.orEmpty()) }
    var fieldInput by remember { mutableStateOf(setting?.field.orEmpty()) }
    var dataInput by remember { mutableStateOf(setting?.data.orEmpty()) }
    var formMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (setting == null) "New Form Setting" else "Edit Form Setting", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Form Name
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = formNameInput,
                        onValueChange = { formNameInput = it },
                        label = { Text("Form Name *") },
                        placeholder = { Text("e.g. Item Sales, Item Purchase") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { formMenuExpanded = true }) {
                                Icon(Icons.Default.ExpandMore, contentDescription = null)
                            }
                        }
                    )

                    DropdownMenu(
                        expanded = formMenuExpanded,
                        onDismissRequest = { formMenuExpanded = false }
                    ) {
                        existingFormNames.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    formNameInput = name
                                    formMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Field
                OutlinedTextField(
                    value = fieldInput,
                    onValueChange = { fieldInput = it },
                    label = { Text("Field *") },
                    placeholder = { Text("e.g. DefaultGodown, AutoBarcode") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Data
                OutlinedTextField(
                    value = dataInput,
                    onValueChange = { dataInput = it },
                    label = { Text("Data *") },
                    placeholder = { Text("e.g. YES, Main Godown") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (formNameInput.isBlank() || fieldInput.isBlank()) return@Button
                    val result = TblSettings(
                        settings_id = setting?.settings_id ?: 0L,
                        formname = formNameInput.trim(),
                        field = fieldInput.trim(),
                        data = dataInput.trim()
                    )
                    onSave(result)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                enabled = formNameInput.isNotBlank() && fieldInput.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
