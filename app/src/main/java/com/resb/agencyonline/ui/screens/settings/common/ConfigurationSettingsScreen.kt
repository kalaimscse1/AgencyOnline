package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.model.TblConfiguration
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch
import retrofit2.Response

private fun <T> Response<T>.failureMessage(): String =
    errorBody()?.string()?.takeIf { it.isNotBlank() } ?: message().ifBlank { "Request failed" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationSettingsScreen(
    onBackPressed: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager
) {
    val tenantId = sessionManager.getCompanyCode().orEmpty()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var configurations by remember { mutableStateOf<List<TblConfiguration>>(emptyList()) }
    var formNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedFormName by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var formPickerExpanded by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var configToEdit by remember { mutableStateOf<TblConfiguration?>(null) }
    var configToDelete by remember { mutableStateOf<TblConfiguration?>(null) }

    suspend fun fetchAllConfigurations() {
        isLoading = true
        loadError = null
        try {
            val response = apiService.getAllConfigurations(tenantId)
            if (response.isSuccessful) {
                val list = response.body().orEmpty().sortedWith(
                    compareBy<TblConfiguration> { it.formname }.thenBy { it.order }
                )
                configurations = list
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
        fetchAllConfigurations()
    }

    BackHandler {
        onBackPressed()
    }

    val filteredConfigurations = remember(configurations, selectedFormName, searchQuery) {
        configurations.filter { item ->
            val matchesForm = selectedFormName == null || item.formname.equals(selectedFormName, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                item.formname.contains(searchQuery, ignoreCase = true) ||
                item.caption.contains(searchQuery, ignoreCase = true)
            matchesForm && matchesQuery
        }
    }

    fun handleToggleAns(config: TblConfiguration, newAns: Boolean) {
        scope.launch {
            isBusy = true
            try {
                val updated = config.copy(ans = newAns)
                val response = apiService.updateConfiguration(config.config_id, updated, tenantId)
                if (response.isSuccessful) {
                    configurations = configurations.map {
                        if (it.config_id == config.config_id) updated else it
                    }
                    snackbarHostState.showSnackbar("Configuration updated")
                } else {
                    snackbarHostState.showSnackbar("Failed: ${response.failureMessage()}")
                }
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Error: ${e.message}")
            } finally {
                isBusy = false
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Configuration Settings", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch { fetchAllConfigurations() }
                        },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            configToEdit = null
                            showEditor = true
                        },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Configuration", tint = Color.White)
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
                    placeholder = { Text("Search caption...") },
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
                        Button(onClick = { scope.launch { fetchAllConfigurations() } }) {
                            Text("Retry")
                        }
                    }
                }
            } else if (filteredConfigurations.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No configuration items found.", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredConfigurations, key = { it.config_id }) { config ->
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = PrimaryGreen.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = config.formname,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Order: ${config.order}",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = config.caption,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Switch(
                                    checked = config.ans,
                                    onCheckedChange = { newAns ->
                                        handleToggleAns(config, newAns)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = PrimaryGreen, checkedTrackColor = PrimaryGreen.copy(0.3f))
                                )

                                IconButton(
                                    onClick = {
                                        configToEdit = config
                                        showEditor = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PrimaryGreen)
                                }

                                IconButton(
                                    onClick = {
                                        configToDelete = config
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
        ConfigurationEditorDialog(
            config = configToEdit,
            existingFormNames = formNames,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                showEditor = false
                scope.launch {
                    isBusy = true
                    try {
                        if (updated.config_id == 0L) {
                            val response = apiService.createConfiguration(updated, tenantId)
                            if (response.isSuccessful) {
                                snackbarHostState.showSnackbar("Configuration created successfully")
                                fetchAllConfigurations()
                            } else {
                                snackbarHostState.showSnackbar("Creation failed: ${response.failureMessage()}")
                            }
                        } else {
                            val response = apiService.updateConfiguration(updated.config_id, updated, tenantId)
                            if (response.isSuccessful) {
                                snackbarHostState.showSnackbar("Configuration updated successfully")
                                fetchAllConfigurations()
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

    if (configToDelete != null) {
        val target = configToDelete!!
        AlertDialog(
            onDismissRequest = { configToDelete = null },
            title = { Text("Delete Configuration") },
            text = { Text("Are you sure you want to delete '${target.caption}' for form '${target.formname}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        configToDelete = null
                        scope.launch {
                            isBusy = true
                            try {
                                val response = apiService.deleteConfigurationById(target.config_id, tenantId)
                                if (response.isSuccessful) {
                                    snackbarHostState.showSnackbar("Configuration deleted")
                                    fetchAllConfigurations()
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
                TextButton(onClick = { configToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ConfigurationEditorDialog(
    config: TblConfiguration?,
    existingFormNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (TblConfiguration) -> Unit
) {
    var formNameInput by remember { mutableStateOf(config?.formname.orEmpty()) }
    var captionInput by remember { mutableStateOf(config?.caption.orEmpty()) }
    var orderInput by remember { mutableStateOf(config?.order?.toString() ?: "1") }
    var ansInput by remember { mutableStateOf(config?.ans ?: false) }
    var formMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (config == null) "New Configuration" else "Edit Configuration", fontWeight = FontWeight.Bold) },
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

                // Caption
                OutlinedTextField(
                    value = captionInput,
                    onValueChange = { captionInput = it },
                    label = { Text("Caption *") },
                    placeholder = { Text("e.g. Allow Discount, Show Tax") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Order
                OutlinedTextField(
                    value = orderInput,
                    onValueChange = { orderInput = it },
                    label = { Text("Order *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Ans / Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Option (Ans)", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = ansInput,
                        onCheckedChange = { ansInput = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryGreen)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (formNameInput.isBlank() || captionInput.isBlank()) return@Button
                    val orderVal = orderInput.toLongOrNull() ?: 1L
                    val result = TblConfiguration(
                        config_id = config?.config_id ?: 0L,
                        formname = formNameInput.trim(),
                        caption = captionInput.trim(),
                        order = orderVal,
                        ans = ansInput
                    )
                    onSave(result)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                enabled = formNameInput.isNotBlank() && captionInput.isNotBlank()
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
