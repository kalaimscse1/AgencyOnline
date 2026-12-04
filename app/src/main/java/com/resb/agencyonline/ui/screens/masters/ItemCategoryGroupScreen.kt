package com.resb.agencyonline.ui.screens.masters

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.ItemCategoryGroupViewModel
import com.resb.agencyonline.ui.viewModel.master.ItemCategoryGroupUiState
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemCategoryGroupScreen(
    onBackPressed: () -> Unit,
    viewModel: ItemCategoryGroupViewModel = hiltViewModel(),
    drawerState: DrawerState,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val order by viewModel.orderBy.collectAsStateWithLifecycle()
    val filteredGroups by viewModel.filteredGroups.collectAsStateWithLifecycle()
    val itemCategories by viewModel.itemCategories.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    var groupToDelete by remember { mutableStateOf<TblInvItemCategoryGroup?>(null) }

    val scope = rememberCoroutineScope()
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        viewModel.loadItemCategoryGroups()
    }

    BackHandler {
        navController.navigate("dashboard") {
            popUpTo("dashboard") { inclusive = true }
        }
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            if (errorMessage!!.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item Category Group", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                actions = {
                    IconButton(onClick = {
                        navController.navigate("item_category_group_add_edit")
                    }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add Group",
                            tint = SurfaceLight
                        )
                    }
                    IconButton(onClick = {
                        viewModel.loadItemCategoryGroups()
                    }) {
                        Icon(
                            Icons.Default.Refresh, contentDescription = "Refresh",
                            tint = SurfaceLight
                        )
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
        bottomBar = {
            BottomAppBar(
                modifier = Modifier.height(30.dp),
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Total: ${filteredGroups.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    ) { paddingValues ->

            when (val state = uiState) {
                is ItemCategoryGroupUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is ItemCategoryGroupUiState.Success -> {
                    if (filteredGroups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matching groups found" else "No groups found",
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
                                            .focusRequester(focusRequester),
                                        placeholder = { Text("Search Groups") },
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

                            items(filteredGroups) { group ->
                                ItemCategoryGroupCard(
                                    group = group,
                                    onEdit = {
                                        if (it.item_cat_group_id.isNotBlank()) {
                                            navController.navigate("item_category_group_add_edit/${it.item_cat_group_id}")
                                        } else {
                                            navController.navigate("item_category_group_add_edit")
                                        }
                                    },
                                    onDelete = { groupToDelete = it }
                                )
                            }
                        }
                    }
                }

                is ItemCategoryGroupUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            groupToDelete?.let { group ->
                AlertDialog(
                    onDismissRequest = { groupToDelete = null },
                    title = { Text("Confirm Delete") },
                    text = { Text("Are you sure you want to delete group '${group.item_cat_group_name}'?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteItemCategoryGroup(group.item_cat_group_id)
                                groupToDelete = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Confirm")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { groupToDelete = null }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = errorMessage.toString(),
                    onClick = {
                        success = false
                        viewModel.loadItemCategoryGroups()
                        viewModel.clearErrorMessage()
                    }
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMessage.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadItemCategoryGroups()
                        viewModel.clearErrorMessage()
                    }
                )
            }
        }
    }

@Composable
fun ItemCategoryGroupCard(
    group: TblInvItemCategoryGroup,
    onEdit: (TblInvItemCategoryGroup) -> Unit,
    onDelete: (TblInvItemCategoryGroup) -> Unit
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
                    text = group.item_cat_group_name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (group.is_active) "Active" else "Inactive",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (group.is_active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            if (group.item_cat_group_name != "Primary"){
                IconButton(onClick = { onEdit(group) }) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = BluePrimary
                    )
                }
                IconButton(onClick = { onDelete(group) }) {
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
