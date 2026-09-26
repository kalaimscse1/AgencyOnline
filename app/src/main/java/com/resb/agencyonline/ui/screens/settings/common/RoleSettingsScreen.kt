package com.resb.agencyonline.ui.screens.settings.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.Role
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.RoleSettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSettingsScreen(
    viewModel: RoleSettingsViewModel = hiltViewModel(),
    onBackPressed: () -> Unit,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRole by remember { mutableStateOf<Role?>(null) }
    var roleToDelete by remember { mutableStateOf<Role?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadRoles()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Role",
                        color = SurfaceLight
                    )
                },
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
                                val nextCode = viewModel.getNextRoleCode()
                                editingRole = Role(
                                    role_id = nextCode,
                                    role = "",
                                    is_active = true
                                )
                                showAddDialog = true
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("Failed to get next role code")
                            }
                        }
                    }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Role",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                windowInsets = WindowInsets(0.dp)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.roles) { role ->
                    RoleCard(
                        role = role,
                        onEdit = { 
                            editingRole = role
                            showAddDialog = true
                        },
                        onDelete = {
                            roleToDelete = role
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog && editingRole != null) {
        val isEdit = uiState.roles.any { it.role_id == editingRole?.role_id }
        RoleDialog(
            role = editingRole,
            isEdit = isEdit,
            onDismiss = { 
                showAddDialog = false 
                editingRole = null
            },
            onSave = { role ->
                if (!isEdit) {
                    viewModel.addRole(role)
                } else {
                    viewModel.updateRole(role)
                }
                showAddDialog = false
                editingRole = null
            }
        )
    }

    roleToDelete?.let { role ->
        AlertDialog(
            onDismissRequest = { roleToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Are you sure you want to delete the role '${role.role}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.deleteRole(role.role_id)
                            snackbarHostState.showSnackbar("Role deleted")
                        }
                        roleToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { roleToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    uiState.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
        }
    }
}

@Composable
fun RoleCard(
    role: Role,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MobileOptimizedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${role.role_id} - ${role.role}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (role.is_active) "ACTIVE" else "INACTIVE",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (role.is_active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleDialog(
    role: Role?,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (Role) -> Unit
) {
    var name by remember { mutableStateOf(role?.role ?: "") }
    var isActive by remember { mutableStateOf(role?.is_active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEdit) "Add Role" else "Edit Role") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = role?.role_id?.toString() ?: "",
                    onValueChange = {},
                    label = { Text("Role ID") },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Role Name") },
                    modifier = Modifier.fillMaxWidth()
                )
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
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val newRole = Role(
                        role_id = role?.role_id?:"",
                        role = name,
                        is_active = isActive
                    )
                    onSave(newRole)
                },
                enabled = name.isNotBlank()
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
