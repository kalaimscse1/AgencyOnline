package com.resb.agencyonline.ui.screens.settings.common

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.KitchenCategorySettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenCategoryAddEditScreen(
    viewModel: KitchenCategorySettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    categoryId: Long = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = categoryId != 0L

    var kitchenCategory by remember { mutableStateOf<KitchenCategory?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "categoryId" to FocusRequester(),
            "categoryName" to FocusRequester()
        )
    }

    var categoryCode by remember { mutableStateOf(kitchenCategory?.kitchen_cat_id.toString() ?: "") }
    var categoryName by remember { mutableStateOf(kitchenCategory?.kitchen_cat_name ?: "") }
    var isActive by remember { mutableStateOf(kitchenCategory?.is_active == 1L) }

    var nameError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (categoryName.isBlank()) {
            nameError = "Category Name is required"
            return "categoryName"
        } else nameError = null

        return null
    }

    // Load kitchen category data if editing
    LaunchedEffect(categoryId, uiState) {
        if (isEdit && categoryId != 0L) {
            val state = uiState
            if (state is KitchenCategorySettingsViewModel.UiState.Success) {
                val foundCategory = state.kitchenCategories.find { it.kitchen_cat_id == categoryId }
                if (foundCategory != null) {
                    kitchenCategory = foundCategory
                    categoryCode = foundCategory.kitchen_cat_id.toString()
                    categoryName = foundCategory.kitchen_cat_name
                    isActive = foundCategory.is_active == 1L
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["categoryName"]?.requestFocus()
    }

    BackHandler {
        navController.popBackStack()
    }

    LaunchedEffect(msg, errorMsg) {
        val m = msg
        val e = errorMsg
        if (m != null) {
            if (m.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (e != null) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Kitchen Category" else "Add Kitchen Category", color = SurfaceLight) },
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
                value = if (isEdit) categoryCode else "",
                onValueChange = {},
                label = "Category ID",
                focusRequester = focusRequesters["categoryId"]!!,
                nextFocusRequester = focusRequesters["categoryName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = categoryName,
                onValueChange = { categoryName = it.uppercase() },
                label = "Kitchen Category Name *",
                focusRequester = focusRequesters["categoryName"]!!,
                isError = nameError != null,
                errorMessage = nameError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Active")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it }
                )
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
                            val newCategory = KitchenCategory(
                                kitchen_cat_id = categoryCode.toLongOrNull() ?: 0L,
                                kitchen_cat_name = categoryName,
                                is_active = if (isActive) 1L else 0L
                            )
                            if (isEdit) {
                                viewModel.updateKitchenCategory(newCategory)
                            } else {
                                viewModel.addKitchenCategory(newCategory)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = categoryName.isNotBlank()
                ) {
                    Text(if (isEdit) "Update" else "Save")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg.toString(),
                    onClick = {
                        success = false
                        viewModel.loadKitchenCategories()
                        viewModel.clearMessages()
                        navController.popBackStack()
                    }
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMsg.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadKitchenCategories()
                        viewModel.clearMessages()
                    }
                )
            }
        }
    }
}