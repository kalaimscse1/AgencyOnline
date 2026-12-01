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
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.MenuSettingsViewModel
import com.resb.agencyonline.util.MenuDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuAddEditScreen(
    viewModel: MenuSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    menuId: String = ""
) {
    val menusState by viewModel.uiState.collectAsStateWithLifecycle()
    val menusList by viewModel.menus.collectAsStateWithLifecycle()
    val orderBy = viewModel.orderBy.collectAsStateWithLifecycle().value
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = menuId.isNotBlank()

    var menu by remember { mutableStateOf<Menu?>(null) }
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
            "description" to FocusRequester(),
            "startTime" to FocusRequester(),
            "endTime" to FocusRequester()
        )
    }

    var name by remember { mutableStateOf(menu?.menu_name ?: "") }
    var description by remember { mutableStateOf(menu?.order_by ?: orderBy) }
    var startTime by remember { mutableStateOf(menu?.start_time?.toString() ?: "") }
    var endTime by remember { mutableStateOf(menu?.end_time?.toString() ?: "") }
    var isActive by remember { mutableStateOf(menu?.is_active ?: true) }
    var fullname by remember { mutableStateOf(menu?.fullname ?: "") }
    var tamilText by remember { mutableStateOf(menu?.tamil_text ?: "") }
    var groupBy by remember { mutableStateOf(menu?.group_by ?: "") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (name.isBlank()) {
            nameError = "Name is required"
            return "name"
        } else nameError = null

        if (description.isBlank()) {
            descriptionError = "Order By is required"
            return "description"
        } else descriptionError = null

        return null
    }

    // Load menu data if editing
    LaunchedEffect(menuId, menusState) {
        if (isEdit && menuId.isNotBlank()) {
            val state = menusState
            if (state is MenuSettingsViewModel.UiState.Success) {
                val foundMenu = state.menus.find { it.menu_id == menuId }
                if (foundMenu != null) {
                    menu = foundMenu
                    name = foundMenu.menu_name
                    description = foundMenu.order_by
                    startTime = foundMenu.start_time.toString()
                    endTime = foundMenu.end_time.toString()
                    isActive = foundMenu.is_active
                    fullname = foundMenu.fullname ?: ""
                    tamilText = foundMenu.tamil_text ?: ""
                    groupBy = foundMenu.group_by ?: ""
                }
            }
        }
    }

    // Load dropdown data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadMenus()
        viewModel.getOrderBy()
        focusRequesters["name"]?.requestFocus()
    }

    BackHandler {
        navController.popBackStack()
    }

    LaunchedEffect(successMessage, errorMessage) {
        if (successMessage != null) {
            if (successMessage!!.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (errorMessage != null) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Item Group" else "Add Item Group", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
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
                onValueChange = { name = it.uppercase() },
                label = "Name *",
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
                nextFocusRequester = focusRequesters["description"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = description,
                onValueChange = { description = it.uppercase() },
                label = "Order By *",
                focusRequester = focusRequesters["description"]!!,
                nextFocusRequester = focusRequesters["startTime"],
                isError = descriptionError != null,
                errorMessage = descriptionError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            MenuDropdown(
                menus = menusList.filter { it.menu_name != "--" },
                label = "Select Group",
                selectedMenu = menusList.find { it.group_by == groupBy },
                onMenuSelected = { groupBy = it.group_by },
                modifier = Modifier.fillMaxWidth()
            )

            FormTextField(
                value = startTime,
                onValueChange = { startTime = it },
                label = "Start Time",
                focusRequester = focusRequesters["startTime"]!!,
                nextFocusRequester = focusRequesters["endTime"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = endTime,
                onValueChange = { endTime = it },
                label = "End Time",
                focusRequester = focusRequesters["endTime"]!!,
                isError = false,
                errorMessage = null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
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
                            val newMenu = Menu(
                                menu_id = menu?.menu_id ?: "",
                                menu_name = name,
                                order_by = description,
                                start_time = startTime.toFloatOrNull() ?: 0f,
                                end_time = endTime.toFloatOrNull() ?: 0f,
                                is_active = isActive,
                                fullname = fullname,
                                tamil_text = tamilText,
                                group_by = groupBy
                            )
                            if (isEdit) {
                                viewModel.updateMenu(newMenu)
                            } else {
                                viewModel.addMenu(newMenu)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = name.isNotBlank() && description.isNotBlank()
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = successMessage.toString(),
                    onClick = {
                        success = false
                        viewModel.loadMenus()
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
                        viewModel.loadMenus()
                        viewModel.clearErrorMessage()
                    },
                    onDismiss = { failed = false },
                    isError = true
                )
            }
        }
    }
}