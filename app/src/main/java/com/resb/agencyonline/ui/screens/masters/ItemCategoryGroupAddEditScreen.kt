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
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.ItemCategoryGroupViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemCategoryGroupAddEditScreen(
    viewModel: ItemCategoryGroupViewModel = hiltViewModel(),
    navController: NavHostController,
    groupId: String = ""
) {
    val itemCategories by viewModel.itemCategories.collectAsStateWithLifecycle()
    val itemCategoryGroups by viewModel.itemCategoryGroups.collectAsStateWithLifecycle()
    val orderBy = viewModel.orderBy.collectAsStateWithLifecycle().value
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = groupId.isNotBlank()

    var group by remember { mutableStateOf<TblInvItemCategoryGroup?>(null) }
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

    var name by remember { mutableStateOf(group?.item_cat_group_name ?: "") }
    var fullname by remember { mutableStateOf(group?.fullname ?: "") }
    var tamilText by remember { mutableStateOf(group?.tamil_text ?: "") }
    var orderByValue by remember { mutableStateOf(group?.order_by?.toString() ?: orderBy.toString()) }
    var isActive by remember { mutableStateOf(group?.is_active ?: true) }
    var nextCode by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(group?.item_cat_group_name ?: "") }
    val initialFullname by remember { mutableStateOf(group?.fullname ?: "") }
    val initialTamilText by remember { mutableStateOf(group?.tamil_text ?: "") }
    val initialOrderByValue by remember { mutableStateOf(group?.order_by?.toString() ?: orderBy.toString()) }
    val initialIsActive by remember { mutableStateOf(group?.is_active ?: true) }

    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Group Name is required"
            return "name"
        } else nameError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "name"
        }

        return null
    }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkItemCategoryGroupExists(inputName)
                nameExistsError = if (!result) {
                    "Item Category Group name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    // Load group data if editing
    LaunchedEffect(groupId, itemCategoryGroups) {
        if (isEdit && groupId.isNotBlank()) {
            val foundGroup = itemCategoryGroups.find { it.item_cat_group_id == groupId }
            if (foundGroup != null) {
                group = foundGroup
                name = foundGroup.item_cat_group_name
                fullname = foundGroup.fullname ?: ""
                tamilText = foundGroup.tamil_text ?: ""
                orderByValue = foundGroup.order_by.toString()
                isActive = foundGroup.is_active
            }
        }
    }

    // Load dropdown data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadItemCategoryGroups()
        viewModel.loadItemCategories()
        viewModel.getMaxOrderBy()
        focusRequesters["name"]?.requestFocus()
    }

    LaunchedEffect(Unit) {
        nextCode = viewModel.getNextCategoryGroupCode()
    }

    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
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
                title = { Text(if (isEdit) "Edit Item Category Group" else "Add Item Category Group", color = SurfaceLight) },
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
//            OutlinedTextField(
//                value = group?.item_cat_group_id ?: nextCode,
//                onValueChange = {},
//                readOnly = true,
//                label = { Text("Group ID") },
//                modifier = Modifier.fillMaxWidth()
//            )

            FormTextField(
                value = name,
                onValueChange = { newName ->
                    name = newName
                    fullname = newName
                    checkNameExists(newName)
                    hasChanges = true
                },
                label = "Item Category Group Name *",
                focusRequester = focusRequesters["name"]!!,
                nextFocusRequester = focusRequesters["fullname"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                ),
                scrollState = scrollState,
                scope = scope,
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError
            )

            FormTextField(
                value = fullname,
                onValueChange = { fullname = it; hasChanges = true },
                label = "Full Name",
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
                value = orderByValue,
                onValueChange = { orderByValue = it; hasChanges = true },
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
                            val newGroup = TblInvItemCategoryGroup(
                                item_cat_group_id = group?.item_cat_group_id ?: groupId,
                                item_cat_group_name = name,
                                fullname = fullname,
                                tamil_text = tamilText,
                                order_by = orderByValue.toLongOrNull() ?: 0L,
                                is_active = isActive
                            )
                            if (isEdit) {
                                viewModel.updateItemCategoryGroup(newGroup)
                            } else {
                                viewModel.addItemCategoryGroup(newGroup)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = name.isNotBlank() && nameExistsError == null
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
                        viewModel.loadItemCategoryGroups()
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
                        viewModel.loadItemCategoryGroups()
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