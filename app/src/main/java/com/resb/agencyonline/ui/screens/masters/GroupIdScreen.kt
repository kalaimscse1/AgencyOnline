package com.resb.agencyonline.ui.screens.masters

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.resb.agencyonline.model.TblGroupDetails
import com.resb.agencyonline.model.TblGroupNature
import com.resb.agencyonline.model.TblGroupRequest
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.GroupDetailsViewModel
import com.resb.agencyonline.util.*
import kotlinx.coroutines.launch
import kotlin.collections.find
import com.resb.agencyonline.ui.components.MobileOptimizedCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    viewModel: GroupDetailsViewModel = hiltViewModel(),
    drawerState: DrawerState,
    navController: NavHostController
) {
    val uiSate by viewModel.groupState.collectAsStateWithLifecycle()
    val groupNature by viewModel.groupNatures.collectAsStateWithLifecycle()
    val filteredGroups by viewModel.filteredGroups.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val order by viewModel.orderBy.collectAsStateWithLifecycle()
    val msg by viewModel.msg.collectAsStateWithLifecycle()
    var groupToDelete by remember { mutableStateOf<TblGroupDetails?>(null) }
    val scope = rememberCoroutineScope()
    var showAlert by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        viewModel.loadGroupNature()
        viewModel.loadGroups()
        viewModel.getOrderBy()
    }

    LaunchedEffect(msg) {
        if (msg.isNotEmpty()) {
            showAlert = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row {
                        Column {
                            Text(
                                "Group List",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceLight
                            )
                        }
                    }
                },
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
                    IconButton(onClick = { navController.navigate("group_add_edit") }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add Group",
                            tint = SurfaceLight
                        )
                    }
                    IconButton(onClick = {
                        viewModel.loadGroups()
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
    ) { padding ->

            when (val state = uiSate) {
                is GroupDetailsViewModel.GroupUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is GroupDetailsViewModel.GroupUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Error: ${state.message}",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is GroupDetailsViewModel.GroupUiState.Success -> {
                    if (filteredGroups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(padding)
                                .padding(16.dp)
                                .fillMaxSize(),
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
                                .padding(padding)
                                .fillMaxSize()
                                .padding(8.dp),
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

                            items(filteredGroups) { groupItem ->
                                GroupCard(
                                    group = groupItem,
                                    onEdit = { navController.navigate("group_add_edit/${groupItem.group_id}") },
                                    onDelete = { groupToDelete = groupItem },
                                    allGroups = groups
                                )
                            }
                        }
                    }
                }
            }

            if (showAlert) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg,
                    onClick = {
                        showAlert = false
                        viewModel.loadGroups()
                        viewModel.clearMsg()
                    },
                )
            }

            groupToDelete?.let { group ->
                AlertDialog(
                    onDismissRequest = { groupToDelete = null },
                    title = { androidx.compose.material3.Text("Confirm Delete") },
                    text = { androidx.compose.material3.Text("Are you sure you want to delete the group '${group.group_name}'?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteGroup(group.group_id)
                                groupToDelete = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            androidx.compose.material3.Text("Confirm")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { groupToDelete = null }) {
                            androidx.compose.material3.Text("Cancel")
                        }
                    }
                )
            }
        }
    }
    @Composable
    fun GroupCard(
        group: TblGroupDetails,
        onEdit: () -> Unit,
        onDelete: () -> Unit,
        allGroups: List<TblGroupDetails>
    ) {
        MobileOptimizedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${group.group_name} ",
                        fontWeight = FontWeight.Bold
                    )
                    Text("Nature: ${group.group_nature}")
                    Text("Active: ${if (group.is_active) "Yes" else "No"}")
                    Text("Group:${allGroups.find { it.group_id == group.group_by }?.group_name}")
                }
                if (group.group_name != "Primary"){
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = BluePrimary
                            )
                        }
                        if (!group.is_default) {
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
        }
    }
