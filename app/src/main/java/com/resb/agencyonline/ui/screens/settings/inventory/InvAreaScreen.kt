package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.TblInvAreaGroup
import com.resb.agencyonline.model.TblInvAreaRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvAreaViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvAreaScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: InvAreaViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editingArea by remember { mutableStateOf<TblInvAreaResponse?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Form states
    var areaId by remember { mutableStateOf("") }
    var areaName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var selectedAreaGroupId by remember { mutableStateOf<String?>(null) }
    var isActive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        viewModel.loadAreas()
        viewModel.loadAreaGroups()
    }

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

    // Get area groups from viewModel
    val areaGroups by viewModel.areaGroups.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory Area", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        try {
                            val nextCode = viewModel.getNextAreaCode()

                            editingArea = null
                            areaId = nextCode
                            areaName = ""
                            fullName = ""
                            displayOrder = ""
                            tamilText = ""
                            selectedAreaGroupId = null
                            isActive = true
                            showDialog = true
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error pre-filling data: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Area")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is InvAreaViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is InvAreaViewModel.UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(state.areas) { area ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${area.area_id} - ${area.area_name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("Group: ${area.area_group.area_group_name}", style = MaterialTheme.typography.bodySmall)
                                        Text("Full Name: ${area.fullname}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(onClick = {
                                        editingArea = area
                                        areaId = area.area_id
                                        areaName = area.area_name
                                        fullName = area.fullname
                                        displayOrder = area.order_by.toString()
                                        tamilText = area.tamil_text
                                        selectedAreaGroupId = area.area_group.area_group_id
                                        isActive = area.is_active
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            viewModel.deleteArea(area.area_id)
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
                is InvAreaViewModel.UiState.Error -> {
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

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
                editingArea = null
                areaId = ""
                areaName = ""
                fullName = ""
                displayOrder = ""
                tamilText = ""
                selectedAreaGroupId = null
                isActive = true
            },
            title = { Text(if (editingArea == null) "Add Area" else "Edit Area") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = areaId, onValueChange = {}, label = { Text("Area ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = areaName, onValueChange = { areaName = it }, label = { Text("Area Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Order By") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tamilText, onValueChange = { tamilText = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())

                    // Area Group Dropdown
                    var groupExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = groupExpanded,
                        onExpandedChange = { groupExpanded = !groupExpanded }
                    ) {
                        OutlinedTextField(
                            value = areaGroups.find { it.area_group_id == selectedAreaGroupId }?.area_group_name ?: "Select Area Group",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Area Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = groupExpanded,
                            onDismissRequest = { groupExpanded = false }
                        ) {
                            areaGroups.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group.area_group_name) },
                                    onClick = {
                                        selectedAreaGroupId = group.area_group_id
                                        groupExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedAreaGroupId == null) {
                            Toast.makeText(context, "Please select an area group", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val request = TblInvAreaRequest(
                            area_id = areaId,
                            area_name = areaName,
                            fullname = fullName,
                            order_by = displayOrder.toLongOrNull() ?: 0L,
                            tamil_text = tamilText,
                            area_group_id = selectedAreaGroupId!!,
                            is_active = isActive
                        )
                        if (editingArea == null) {
                            scope.launch { viewModel.addArea(request) }
                        } else {
                            scope.launch { viewModel.updateArea(request) }
                        }
                        showDialog = false
                        editingArea = null
                        areaId = ""
                        areaName = ""
                        fullName = ""
                        displayOrder = ""
                        tamilText = ""
                        selectedAreaGroupId = null
                        isActive = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDialog = false
                    editingArea = null
                    areaId = ""
                    areaName = ""
                    fullName = ""
                    displayOrder = ""
                    tamilText = ""
                    selectedAreaGroupId = null
                    isActive = true
                }) {
                    Text("Cancel")
                }
            }
        )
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