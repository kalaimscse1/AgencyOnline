package com.resb.agencyonline.ui.screens.settings.common

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.ui.viewModel.settings.common.CounterSettingsViewModel
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.util.ReusableBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterSettingsScreen(
    viewModel: CounterSettingsViewModel = hiltViewModel(),
    onBackPressed: () -> Unit,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCounter by remember { mutableStateOf<TblCounter?>(null) }
    var counterToDelete by remember { mutableStateOf<TblCounter?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadCounters()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Counter ", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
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
                            val nextCode = viewModel.getNextCounterCode()
                            editingCounter = TblCounter(
                                counter_id = nextCode,
                                counter_name = "",
                                ip_address = "",
                                is_active = true
                            )
                            showAddDialog = true
                        }
                    }) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Add Counter",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->

        when (val state = uiState) {
            is CounterSettingsViewModel.UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is CounterSettingsViewModel.UiState.Success -> {
                if (state.counters.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No counters available",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.counters) { counter ->
                            CounterItem(
                                counter = counter,
                                onEdit = {
                                    editingCounter = counter
                                    showAddDialog = true
                                },
                                onDelete = {
                                    counterToDelete = counter
                                }
                            )
                        }
                    }
                }
            }

            is CounterSettingsViewModel.UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = state.message)
                }
            }
        }

        if (showAddDialog && editingCounter != null) {
            AddEditCounterDialog(
                counter = editingCounter,
                isEdit = uiState.let { if (it is CounterSettingsViewModel.UiState.Success) it.counters.any { c -> c.counter_id == editingCounter?.counter_id } else false },
                onDismissRequest = {
                    showAddDialog = false
                    editingCounter = null
                },
                onSave = { newCounter ->
                    val isEdit = uiState.let { if (it is CounterSettingsViewModel.UiState.Success) it.counters.any { c -> c.counter_id == newCounter.counter_id } else false }
                    if (!isEdit) {
                        scope.launch {
                            viewModel.addCounter(newCounter)
                            snackbarHostState.showSnackbar("Counter added successfully")
                        }
                    } else {
                        scope.launch {
                            viewModel.updateCounter(newCounter)
                            snackbarHostState.showSnackbar("Counter updated successfully")
                        }
                    }
                    showAddDialog = false
                    editingCounter = null
                }
            )
        }

        counterToDelete?.let { counter ->
            AlertDialog(
                onDismissRequest = { counterToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete the counter '${counter.counter_name}'?") },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = viewModel.deleteCounter(counter.counter_id.toLongOrNull() ?: 0L)
                                snackbarHostState.showSnackbar(res)
                            }
                            counterToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { counterToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

    }
}

@Composable
fun AddEditCounterDialog(
    counter: TblCounter?,
    isEdit: Boolean,
    onDismissRequest: () -> Unit,
    onSave: (TblCounter) -> Unit
) {
    var counterName by remember { mutableStateOf(counter?.counter_name ?: "") }
    var ipAddress by remember { mutableStateOf(counter?.ip_address ?: "") }
    var isActive by remember { mutableStateOf(counter?.is_active ?: true) }
    
    val focusManager = LocalFocusManager.current
    val nameFocus = remember { FocusRequester() }
    val ipFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocus.requestFocus()
    }

    var ipError by remember { mutableStateOf<String?>(null) }
    val ipRegex = "^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$".toRegex()

    ReusableBottomSheet(
        title = if (isEdit) "Edit Counter" else "Add Counter",
        onDismiss = onDismissRequest,
        onSave = {
            val newCounter = TblCounter(
                counter_id = counter?.counter_id ?: "0",
                counter_name = counterName,
                ip_address = ipAddress,
                is_active = isActive
            )
            onSave(newCounter)
        },
        isSaveEnabled = counterName.isNotBlank() && ipAddress.isNotBlank() && ipError == null,
        buttonText = if (isEdit) "Update" else "Add"
    ) {
        Column {
            OutlinedTextField(
                value = counter?.counter_id ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Counter ID") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = counterName,
                onValueChange = { counterName = it.uppercase() },
                label = { Text("Counter Name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocus),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                keyboardActions = KeyboardActions(onNext = { ipFocus.requestFocus() })
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = ipAddress,
                onValueChange = { 
                    ipAddress = it
                    ipError = if (!ipRegex.matches(it) && it.isNotBlank()) "Invalid IP Address" else null
                },
                label = { Text("IP Address") },
                isError = ipError != null,
                supportingText = { ipError?.let { Text(it) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(ipFocus),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Active")
            }
        }
    }
}

@Composable
fun CounterItem(
    counter: TblCounter,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MobileOptimizedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${counter.counter_id} - ${counter.counter_name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = counter.ip_address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = BluePrimary)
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
}
