package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsGroupRequest
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.ui.viewModel.settings.inventory.VehicleGroupViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleGroupSettingsScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    navController: NavHostController,
    viewModel: VehicleGroupViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredGroups by viewModel.filteredGroups.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var showBackConfirmation by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    // Dialog states
    var showDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<VehicleSettingsGroup?>(null) }
    var deleteCandidate by remember { mutableStateOf<VehicleSettingsGroup?>(null) }
    var hasChanges by remember { mutableStateOf(false) }

    // Form states
    var groupId by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        viewModel.loadGroups()
    }

    LaunchedEffect(successMessage, errorMessage) {
        if (successMessage != null) {
            if (successMessage!!.contains("successfully") || successMessage!!.contains("saved")) {
                success = true
            } else {
                failed = true
            }
        } else if (errorMessage != null) {
            failed = true
        }
    }

    // Back handler with confirmation
    BackHandler {
        if (showBackConfirmation) {
            // Handled by dialog
        } else {
            navController.navigate("dashboard") {
                popUpTo("dashboard") { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vehicle Groups", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                actions = {
                    IconButton(onClick = {
                        scope.launch { viewModel.loadGroups() }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = SurfaceLight)
                    }
                    IconButton(onClick = {
                        if (searchMode) {
                            searchMode = false
                            searchQuery = ""
                            viewModel.searchGroups("")
                        } else {
                            searchMode = true
                        }
                    }) {
                        Icon(
                            imageVector = if (searchMode) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    navController.navigate("vehicle_group_add_edit")
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) { Icon(Icons.Default.Add, contentDescription = "Add vehicle group") }
        },
        bottomBar = {
            BottomAppBar(
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Total: ${filteredGroups.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is VehicleGroupViewModel.UiState.Loading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is VehicleGroupViewModel.UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (searchMode) {
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        viewModel.searchGroups(it)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester),
                                    placeholder = { Text("Search Vehicle Groups") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search Icon"
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                                )
                            }
                        }

                        items(filteredGroups, key = { it.vehicle_group_id }) { group ->
                            Card(Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${group.vehicle_group_id} - ${group.group_name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        if (group.full_name.isNotBlank()) {
                                            Text(group.full_name, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            "Order: ${group.display_order} · ${if (group.is_active) "Active" else "Inactive"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        navController.navigate("vehicle_group_add_edit/${group.vehicle_group_id}")
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                    }
                                    IconButton(onClick = { deleteCandidate = group }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
                is VehicleGroupViewModel.UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }

    if (success) {
        SuccessDialogWithButton(
            title = "Success",
            description = successMessage.toString(),
            onClick = {
                success = false
                scope.launch {
                    viewModel.loadGroups()
                }
            },
            onDismiss = { success = false },
            isError = false
        )
    }

    if (failed) {
        SuccessDialogWithButton(
            title = "Failure",
            description = errorMessage.toString(),
            onClick = {
                failed = false
                scope.launch {
                    viewModel.loadGroups()
                }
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
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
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

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                if (hasChanges) {
                    // Show confirmation dialog for unsaved changes
                }
                showDialog = false
                editingGroup = null
                groupId = ""
                groupName = ""
                fullName = ""
                tamilText = ""
                displayOrder = ""
                isActive = true
                hasChanges = false
            },
            title = { Text(if (editingGroup == null) "Add Vehicle Group" else "Edit Vehicle Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(groupId, {}, label = { Text("Group ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(groupName, { groupName = it; hasChanges = true }, label = { Text("Group Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(fullName, { fullName = it; hasChanges = true }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tamilText, { tamilText = it; hasChanges = true }, label = { Text("Tamil Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        displayOrder, { displayOrder = it; hasChanges = true }, label = { Text("Display Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(isActive, { isActive = it; hasChanges = true })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = groupName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val request = VehicleSettingsGroupRequest(
                                vehicle_group_id = groupId,
                                group_name = groupName.trim(),
                                full_name = fullName.trim(),
                                tamil_text = tamilText.trim(),
                                display_order = displayOrder.toIntOrNull() ?: 0,
                                is_active = isActive
                            )
                            if (editingGroup == null) {
                                viewModel.addVehicleGroup(request)
                            } else {
                                viewModel.updateVehicleGroup(groupId, request)
                            }
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = {
                showDialog = false
                editingGroup = null
                groupId = ""
                groupName = ""
                fullName = ""
                tamilText = ""
                displayOrder = ""
                isActive = true
                hasChanges = false
            }) { Text("Cancel") } }
        )
    }

    deleteCandidate?.let { group ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Vehicle Group") },
            text = { Text("Delete \"${group.group_name}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val response = viewModel.deleteVehicleGroup(group.vehicle_group_id)
                        deleteCandidate = null
                        viewModel.loadGroups()
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}