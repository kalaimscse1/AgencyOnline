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
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.InvAreaGroupViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvAreaGroupScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: InvAreaGroupViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<TblInvAreaGroup?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Form states
    var groupId by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var displayOrder by remember { mutableStateOf("") }
    var tamilText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory Area Group", color = SurfaceLight) },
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
                            val nextCode = viewModel.getNextAreaGroupCode()

                            editingGroup = null
                            groupId = nextCode
                            groupName = ""
                            fullName = ""
                            displayOrder = ""
                            tamilText = ""
                            type = ""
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
                Icon(Icons.Default.Add, contentDescription = "Add Area Group")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is InvAreaGroupViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is InvAreaGroupViewModel.UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(state.areaGroups) { group ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${group.area_group_id} - ${group.area_group_name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text(group.fullname, style = MaterialTheme.typography.bodySmall)
                                        Text("Type: ${group.type}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(onClick = {
                                        editingGroup = group
                                        groupId = group.area_group_id
                                        groupName = group.area_group_name
                                        fullName = group.fullname
                                        displayOrder = group.order_by.toString()
                                        tamilText = group.tamil_text
                                        type = group.type
                                        isActive = group.is_active
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            viewModel.deleteAreaGroup(group.area_group_id)
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
                is InvAreaGroupViewModel.UiState.Error -> {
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
                editingGroup = null
                groupId = ""
                groupName = ""
                fullName = ""
                displayOrder = ""
                tamilText = ""
                type = ""
                isActive = true
            },
            title = { Text(if (editingGroup == null) "Add Area Group" else "Edit Area Group") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = groupId, onValueChange = {}, label = { Text("Group ID") }, readOnly = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("Group Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayOrder, onValueChange = { displayOrder = it }, label = { Text("Order By") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tamilText, onValueChange = { tamilText = it }, label = { Text("Tamil Text") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Type") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val group = TblInvAreaGroup(
                            area_group_id = groupId,
                            area_group_name = groupName,
                            fullname = fullName,
                            order_by = displayOrder.toLongOrNull() ?: 0L,
                            tamil_text = tamilText,
                            type = type,
                            is_active = isActive
                        )
                        if (editingGroup == null) {
                            scope.launch { viewModel.addAreaGroup(group) }
                        } else {
                            scope.launch { viewModel.updateAreaGroup(group) }
                        }
                        showDialog = false
                        editingGroup = null
                        groupId = ""
                        groupName = ""
                        fullName = ""
                        displayOrder = ""
                        tamilText = ""
                        type = ""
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
                    editingGroup = null
                    groupId = ""
                    groupName = ""
                    fullName = ""
                    displayOrder = ""
                    tamilText = ""
                    type = ""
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