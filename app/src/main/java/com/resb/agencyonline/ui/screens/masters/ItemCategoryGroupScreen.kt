package com.resb.agencyonline.ui.screens.masters

import android.annotation.SuppressLint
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.ItemCategoryGroupViewModel
import com.resb.agencyonline.ui.viewModel.master.ItemCategoryGroupUiState
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.util.ReusableBottomSheet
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

    var showAddDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<TblInvItemCategoryGroup?>(null) }
    var groupToDelete by remember { mutableStateOf<TblInvItemCategoryGroup?>(null) }
    
    val scope = rememberCoroutineScope()
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    
    var groupIdForNew by remember { mutableStateOf("") }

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
                        scope.launch {
                            groupIdForNew = viewModel.getNextCategoryGroupCode()
                            editingGroup = null
                            showAddDialog = true 
                        }
                    }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add Group",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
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
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No groups found", style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredGroups) { group ->
                            ItemCategoryGroupCard(
                                group = group,
                                onEdit = { editingGroup = it; showAddDialog = true },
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

        if (showAddDialog && (editingGroup != null || !groupIdForNew.isBlank())) {
            ItemCategoryGroupDialog(
                group = editingGroup,
                nextId = groupIdForNew,
                itemCategories = itemCategories,
                onDismiss = { showAddDialog = false; editingGroup = null; groupIdForNew = "" },
                onConfirm = { group ->
                    if (editingGroup == null) {
                        viewModel.addItemCategoryGroup(group)
                    } else {
                        viewModel.updateItemCategoryGroup(group)
                    }
                    showAddDialog = false
                    editingGroup = null
                    groupIdForNew = ""
                },
                defaultOrderBy = order
            )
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
                paddingValues = paddingValues,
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
                paddingValues = paddingValues,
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
                    text = "${group.item_cat_group_id} - ${group.item_cat_group_name}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (group.is_active) "Active" else "Inactive",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (group.is_active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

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

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("AutoboxingStateCreation")
@Composable
fun ItemCategoryGroupDialog(
    group: TblInvItemCategoryGroup?,
    nextId: String = "",
    itemCategories: List<MenuCategoryResponse>,
    onDismiss: () -> Unit,
    onConfirm: (TblInvItemCategoryGroup) -> Unit,
    defaultOrderBy: Long
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "name" to FocusRequester(),
            "fullname" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "order" to FocusRequester()
        )
    }

    var name by remember { mutableStateOf(group?.item_cat_group_name ?: "") }
    var fullname by remember { mutableStateOf(group?.fullname ?: "") }
    var tamilText by remember { mutableStateOf(group?.tamil_text ?: "") }
    var orderBy by remember { mutableStateOf(group?.order_by?.toString() ?: defaultOrderBy.toString()) }
    var isActive by remember { mutableStateOf(group?.is_active ?: true) }

    var nameError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Group Name is required"
            return "name"
        } else nameError = null
        return null
    }

    ReusableBottomSheet(
        onDismiss = onDismiss,
        title = if (group == null) "Add Item Group" else "Edit Item Group",
        onSave = {
            val errorField = validate()
            if (errorField == null) {
                onConfirm(
                    TblInvItemCategoryGroup(
                        item_cat_group_id = group?.item_cat_group_id ?: nextId,
                        item_cat_group_name = name,
                        fullname = fullname,
                        tamil_text = tamilText,
                        order_by = orderBy.toLongOrNull() ?: 0L,
                        is_active = isActive
                    )
                )
            } else {
                focusRequesters[errorField]?.requestFocus()
            }
        },
        isSaveEnabled = name.isNotBlank(),
        buttonText = if (group == null) "Add" else "Update"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 450.dp)
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = if (group != null) group.item_cat_group_id else nextId,
                onValueChange = {},
                readOnly = true,
                label = { Text("Group ID") },
                modifier = Modifier.fillMaxWidth()
            )

            var catExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = catExpanded,
                onExpandedChange = { catExpanded = it }
            ) {
                OutlinedTextField(
                    value = name.ifBlank { "Select Name from Item Category" },
                    onValueChange = { name = it },
                    label = { Text("Item Category Group Name *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth().focusRequester(focusRequesters["name"]!!),
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = { nameError?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next,
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusRequesters["fullname"]?.requestFocus() })
                )
                ExposedDropdownMenu(
                    expanded = catExpanded,
                    onDismissRequest = { catExpanded = false }
                ) {
                    itemCategories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.item_cat_name) },
                            onClick = {
                                name = category.item_cat_name
                                if (fullname.isBlank()) fullname = category.fullname
                                if (tamilText.isBlank()) tamilText = category.tamil_text
                                catExpanded = false
                            }
                        )
                    }
                }
            }

            FormTextField(
                value = fullname,
                onValueChange = { fullname = it.uppercase() },
                label = "Full Name",
                focusRequester = focusRequesters["fullname"]!!,
                nextFocusRequester = focusRequesters["tamilText"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = tamilText,
                onValueChange = { tamilText = it },
                label = "Tamil Text",
                focusRequester = focusRequesters["tamilText"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = orderBy,
                onValueChange = { orderBy = it },
                label = "Order By",
                focusRequester = focusRequesters["order"]!!,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Number
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it }
                )
                Spacer(Modifier.width(8.dp))
                Text("Active")
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
