package com.resb.agencyonline.ui.screens.masters

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.MenuCategoryRequest
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.MenuCategorySettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.util.TblInvItemCategoryGroupDropdown
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuCategoryAddEditScreen(
    viewModel: MenuCategorySettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    categoryId: String = ""
) {
    val categories by viewModel.uiState.collectAsStateWithLifecycle()
    val itemCategoryGroups by viewModel.itemCategoryGroup.collectAsStateWithLifecycle()
    val orderBy = viewModel.orderBy.collectAsStateWithLifecycle().value
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = categoryId.isNotBlank()

    var category by remember { mutableStateOf<MenuCategoryResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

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

    var name by remember { mutableStateOf(category?.item_cat_name ?: "") }
    var fullname by remember { mutableStateOf(category?.fullname ?: "") }
    var tamilText by remember { mutableStateOf(category?.tamil_text ?: "") }
    var orderByValue by remember { mutableStateOf(category?.order_by ?: orderBy) }
    var groupId by remember { mutableStateOf(category?.item_cat_group?.item_cat_group_id ?: "1") }
    var isActive by remember { mutableStateOf(category?.is_active != false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var orderError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(category?.item_cat_name ?: "") }
    val initialFullname by remember { mutableStateOf(category?.fullname ?: "") }
    val initialTamilText by remember { mutableStateOf(category?.tamil_text ?: "") }
    val initialOrderByValue by remember { mutableStateOf(category?.order_by ?: orderBy) }
    val initialGroupId by remember { mutableStateOf(category?.item_cat_group?.item_cat_group_id ?: "1") }
    val initialIsActive by remember { mutableStateOf(category?.is_active != false) }

    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Category Name is required"
            return "name"
        } else nameError = null

        if (orderByValue.isBlank()) {
            orderError = "Order is required"
            return "order"
        } else orderError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "name"
        }

        return null
    }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkCategoryExists(inputName)
                nameExistsError = if (!result) {
                    "Category name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    // Load category data, groups, and order by on start
    LaunchedEffect(Unit) {
        viewModel.loadCategories()
        viewModel.loadItemCategoryGroup()
        viewModel.getOrderBy()
        focusRequesters["name"]?.requestFocus()
    }

    LaunchedEffect(categoryId, categories) {
        if (isEdit && categoryId.isNotBlank()) {
            val state = categories
            if (state is MenuCategorySettingsViewModel.UiState.Success) {
                val foundCategory = state.categories.find { it.item_cat_id == categoryId }
                if (foundCategory != null) {
                    category = foundCategory
                    name = foundCategory.item_cat_name
                    fullname = foundCategory.fullname ?: ""
                    tamilText = foundCategory.tamil_text ?: ""
                    orderByValue = foundCategory.order_by
                    groupId = foundCategory.item_cat_group?.item_cat_group_id ?: "1"
                    isActive = foundCategory.is_active
                }
            }
        }
    }

    LaunchedEffect(orderBy) {
        if (!isEdit && orderByValue.isBlank() && orderBy.isNotBlank()) {
            orderByValue = orderBy
        }
    }

    LaunchedEffect(itemCategoryGroups) {
        if (groupId == "1" && itemCategoryGroups.isNotEmpty() && category?.item_cat_group == null) {
            groupId = itemCategoryGroups.first().item_cat_group_id
        }
    }

    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            if (it.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Item Category" else "Add Item Category", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { showBackConfirmation = true }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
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
                .padding(16.dp)
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FormTextField(
                value = name,
                onValueChange = { newName ->
                    name = newName
                    fullname = newName
                    checkNameExists(newName)
                    hasChanges = true
                },
                label = "Category Name *",
                focusRequester = focusRequesters["name"]!!,
                nextFocusRequester = focusRequesters["fullname"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope,
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError
            )

            FormTextField(
                value = fullname,
                onValueChange = { fullname = it; hasChanges = true },
                label = "Full Name *",
                focusRequester = focusRequesters["fullname"]!!,
                nextFocusRequester = focusRequesters["tamilText"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = tamilText,
                onValueChange = { tamilText = it; hasChanges = true },
                label = "Tamil Text ",
                focusRequester = focusRequesters["tamilText"]!!,
                nextFocusRequester = focusRequesters["order"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = orderByValue,
                onValueChange = { orderByValue = it; hasChanges = true },
                label = "Order ",
                focusRequester = focusRequesters["order"]!!,
                isError = orderError != null,
                errorMessage = orderError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            TblInvItemCategoryGroupDropdown(
                menus = itemCategoryGroups,
                selectedMenuCategory = itemCategoryGroups.find { it.item_cat_group_id == groupId },
                onMenuCategorySelected = { groupId = it.item_cat_group_id; hasChanges = true },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it; hasChanges = true }
                )
                Spacer(Modifier.width(8.dp))
                Text("Active")
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val errorField = validate()
                        if (errorField == null) {
                            val newCategory = MenuCategoryRequest(
                                item_cat_id = category?.item_cat_id?.takeIf { it.isNotBlank() } ?: categoryId,
                                item_cat_name = name,
                                fullname = fullname,
                                tamil_text = tamilText,
                                order_by = orderByValue,
                                item_cat_group_id = groupId,
                                is_active = isActive
                            )
                            if (isEdit) {
                                viewModel.updateCategory(newCategory)
                            } else {
                                viewModel.addCategory(newCategory)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = name.isNotBlank() && groupId.isNotBlank() && nameExistsError == null
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = errorMessage.toString(),
                    onClick = {
                        success = false
                        viewModel.loadCategories()
                        viewModel.clearErrorMessage()
                        navController.popBackStack()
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
                        viewModel.loadCategories()
                        viewModel.clearErrorMessage()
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
                            hasChanges = false
                            navController.popBackStack()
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
        }
    }
}