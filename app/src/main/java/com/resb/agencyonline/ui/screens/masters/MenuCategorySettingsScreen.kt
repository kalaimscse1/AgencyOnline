package com.resb.agencyonline.ui.screens.masters

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.model.MenuCategoryRequest
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.MenuCategorySettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch
import com.resb.agencyonline.util.ReusableBottomSheet
import com.resb.agencyonline.util.TblInvItemCategoryGroupDropdown

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuCategorySettingsScreen(
    onBackPressed: () -> Unit,
    viewModel: MenuCategorySettingsViewModel = hiltViewModel(),
    drawerState: DrawerState,
    navController: NavHostController
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val order by viewModel.orderBy.collectAsStateWithLifecycle()
    val itemCategoryGroup by viewModel.itemCategoryGroup.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<MenuCategoryResponse?>(null) }
    var categoryToDelete by remember { mutableStateOf<MenuCategoryResponse?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    var sucess by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.getOrderBy()
        viewModel.loadCategories()
        viewModel.loadItemCategoryGroup()
    }
    BackHandler {
        navController.navigate("dashboard") {
            popUpTo("dashboard") { inclusive = true }
        }
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            if (errorMessage == "Item Category deleted successfully" || errorMessage == "Item Category updated successfully" || errorMessage == "Item Category added successfully") {
                sucess = true
            } else {
                failed = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item Category", color = SurfaceLight) },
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
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add ItemCategory",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomAppBar(
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val menuItems = when (val state = uiState) {
                    is MenuCategorySettingsViewModel.UiState.Success -> state.categories
                    else -> emptyList()
                }
                Text(
                    text = "Total: ${menuItems.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    ) { paddingValues ->

        when (val state = uiState) {
            is MenuCategorySettingsViewModel.UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is MenuCategorySettingsViewModel.UiState.Success -> {
                if (state.categories.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No categories found", style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        items(state.categories) { category ->
                            CategoryCard(
                                category = category,
                                onEdit = { editingCategory = it },
                                onDelete = {
                                    categoryToDelete = it
                                }
                            )
                        }
                    }
                }
            }

            is MenuCategorySettingsViewModel.UiState.Error -> {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }


        if (showAddDialog) {
            CategoryDialog(
                category = null,
                onDismiss = { showAddDialog = false },
                group = itemCategoryGroup,
                onConfirm = { category ->
                    scope.launch {
                        viewModel.addCategory(category)
                        showAddDialog = false
                    }
                },
                order = order
            )
        }

        editingCategory?.let { category ->
            CategoryDialog(
                category = category,
                group = itemCategoryGroup,
                onDismiss = { editingCategory = null },
                onConfirm = { category ->
                    scope.launch {
                        viewModel.updateCategory(category)
                        editingCategory = null
                    }
                },
                order = order
            )
        }

        categoryToDelete?.let { category ->
            AlertDialog(
                onDismissRequest = { categoryToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete the category '${category.item_cat_name}'?") },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch {
                                viewModel.deleteCategory(category.item_cat_id)
                            }
                            categoryToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { categoryToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (sucess) {
            SuccessDialogWithButton(
                title = "Success",
                description = errorMessage.toString(),
                paddingValues = paddingValues,
                onClick = {
                    sucess = false
                    viewModel.loadCategories()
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
                    viewModel.loadCategories()
                    viewModel.clearErrorMessage()
                }
            )
        }
    }
}

@Composable
fun CategoryCard(
    category: MenuCategoryResponse,
    onEdit: (MenuCategoryResponse) -> Unit,
    onDelete: (MenuCategoryResponse) -> Unit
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
                    text = category.item_cat_name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (category.is_active != false) "Active" else "Inactive",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (category.is_active != false) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            IconButton(onClick = { onEdit(category) }) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit",
                    tint = BluePrimary
                )
            }
            IconButton(onClick = { onDelete(category) }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@SuppressLint("AutoboxingStateCreation")
@Composable
fun CategoryDialog(
    category: MenuCategoryResponse?,
    onDismiss: () -> Unit,
    group: List<TblInvItemCategoryGroup>,
    onConfirm: (category: MenuCategoryRequest) -> Unit,
    order: String,
    viewModel: MenuCategorySettingsViewModel = hiltViewModel()
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Centralized Focus Requesters
    val focusRequesters = remember {
        mapOf(
            "name" to FocusRequester(),
            "fullname" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "order" to FocusRequester()
        )
    }

    // State
    var name by remember { mutableStateOf(category?.item_cat_name ?: "") }
    var fullname by remember { mutableStateOf(category?.fullname ?: "") }
    var tamilText by remember { mutableStateOf(category?.tamil_text ?: "") }
    var orderBy by remember { mutableStateOf(category?.order_by ?: order) }
    var groupId by remember { mutableStateOf(category?.item_cat_group?.item_cat_group_id ?: "1") }
    var isActive by remember { mutableStateOf(category?.is_active != false) }

    // Validation States
    var nameError by remember { mutableStateOf<String?>(null) }
    var orderError by remember { mutableStateOf<String?>(null) }

    // Check Exists States
    var showExistsDialog by remember { mutableStateOf(false) }
    val checkExistsResult by viewModel.checkExistsResult.collectAsStateWithLifecycle()
    val excludeId = category?.item_cat_id ?: ""

    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Category Name is required"
            return "name"
        } else nameError = null

        if (orderBy.isBlank()) {
            orderError = "Order is required"
            return "order"
        } else orderError = null

        return null
    }

    // Check if category exists when name or groupId changes
    LaunchedEffect(name, groupId) {
        if (name.isNotBlank() && groupId.isNotBlank()) {
            viewModel.checkItemCategoryExists(groupId, name, excludeId)
        }
    }

    // Show dialog when check result is true
    LaunchedEffect(checkExistsResult) {
        if (checkExistsResult == true) {
            showExistsDialog = true
            viewModel.clearCheckExistsResult()
        }
    }

    LaunchedEffect(Unit) {
        focusRequesters["name"]?.requestFocus()
    }

    ReusableBottomSheet(
        onDismiss = onDismiss,
        title = if (category == null) "Add Category" else "Edit Category",
        onSave = {
            val errorField = validate()
            if (errorField == null) {
                // Check exists before confirming
                if (name.isNotBlank() && groupId.isNotBlank()) {
                    viewModel.checkItemCategoryExists(groupId, name, excludeId)
                }
            } else {
                focusRequesters[errorField]?.requestFocus()
            }
        },
        isSaveEnabled = name.isNotBlank() && orderBy.isNotBlank(),
        buttonText = if (category == null) "Add" else "Update"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FormTextField(
                value = name,
                onValueChange = { name = it.uppercase() },
                label = "Category Name *",
                focusRequester = focusRequesters["name"]!!,
                nextFocusRequester = focusRequesters["fullname"],
                isError = nameError != null,
                errorMessage = nameError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = fullname,
                onValueChange = { fullname = it.uppercase() },
                label = "Full Name *",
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
                onValueChange = { tamilText = it.uppercase() },
                label = "Tamil Text *",
                focusRequester = focusRequesters["tamilText"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = orderBy,
                onValueChange = { orderBy = it.uppercase() },
                label = "Order *",
                focusRequester = focusRequesters["order"]!!,
                isError = orderError != null,
                errorMessage = orderError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Characters
                ),
                onImeAction = {
                    val errorField = validate()
                    if (errorField == null) {
                        onConfirm(MenuCategoryRequest(item_cat_id = "",item_cat_name = name, fullname=fullname, tamil_text=tamilText, order_by = orderBy, item_cat_group_id  = groupId, is_active = isActive))
                    } else {
                        focusRequesters[errorField]?.requestFocus()
                    }
                },
                scrollState = scrollState,
                scope = scope
            )

            TblInvItemCategoryGroupDropdown(
                menus = group,
                selectedMenuCategory = group.find { it.item_cat_group_id == groupId } ,
                onMenuCategorySelected = { groupId = it.item_cat_group_id },
                modifier = Modifier.fillMaxWidth()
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

    // Exists Dialog
    if (showExistsDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showExistsDialog = false },
            title = { Text("Duplicate Entry", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
            text = { Text("Category name '$name' already exists in this group. Please choose a different name.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = { showExistsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("OK", color = MaterialTheme.colorScheme.onPrimary)
                }
            },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
