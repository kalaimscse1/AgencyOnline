package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblSettings
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.TblSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TblSettingsAddEditScreen(
    viewModel: TblSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    settingsId: Long = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formNames by viewModel.formNames.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = settingsId != 0L

    var settingData by remember { mutableStateOf<TblSettings?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "formName" to FocusRequester(),
            "field" to FocusRequester(),
            "data" to FocusRequester()
        )
    }

    // Text fields
    var formName by remember { mutableStateOf(settingData?.formname ?: "") }
    var field by remember { mutableStateOf(settingData?.field ?: "") }
    var dataValue by remember { mutableStateOf(settingData?.data ?: "") }
    var formNameExpanded by remember { mutableStateOf(false) }

    var formNameError by remember { mutableStateOf<String?>(null) }
    var fieldError by remember { mutableStateOf<String?>(null) }
    var dataError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (formName.isBlank()) {
            formNameError = "Select a form name."
            return "formName"
        } else formNameError = null

        if (field.isBlank()) {
            fieldError = "Enter a field name."
            return "field"
        } else fieldError = null

        if (dataValue.isBlank()) {
            dataError = "Enter data value."
            return "data"
        } else dataError = null

        return null
    }

    // Load setting data if editing
    LaunchedEffect(settingsId, uiState) {
        if (isEdit && settingsId != 0L) {
            val state = uiState
            if (state is TblSettingsViewModel.UiState.Success) {
                val foundSetting = state.settings.find { it.settings_id == settingsId }
                if (foundSetting != null) {
                    settingData = foundSetting
                    formName = foundSetting.formname
                    field = foundSetting.field
                    dataValue = foundSetting.data
                }
            }
        }
    }

    // Focus on form name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["formName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Table Setting" else "Add Table Setting", color = SurfaceLight) },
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
            Box {
                OutlinedButton(
                    onClick = { formNameExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Form Name: ${formName.ifBlank { "Select Form" }}", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, contentDescription = null)
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = formNameExpanded,
                    onDismissRequest = { formNameExpanded = false }
                ) {
                    formNames.forEach { name ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                formName = name
                                formNameExpanded = false
                            }
                        )
                    }
                }
            }

            FormTextField(
                value = field,
                onValueChange = { field = it },
                label = "Field Name *",
                focusRequester = focusRequesters["field"]!!,
                nextFocusRequester = focusRequesters["data"],
                isError = fieldError != null,
                errorMessage = fieldError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = dataValue,
                onValueChange = { dataValue = it },
                label = "Data Value *",
                focusRequester = focusRequesters["data"]!!,
                isError = dataError != null,
                errorMessage = dataError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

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
                            val updatedSetting = TblSettings(
                                settings_id = if (isEdit) settingsId else 0L,
                                formname = formName.trim(),
                                field = field.trim(),
                                data = dataValue.trim()
                            )
                            if (isEdit) {
                                viewModel.updateSetting(settingsId, updatedSetting)
                            } else {
                                viewModel.addSetting(updatedSetting)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = formName.isNotBlank() && field.isNotBlank() && dataValue.isNotBlank()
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
                        viewModel.loadSettings()
                        viewModel.clearMessages()
                        navController.popBackStack()
                    },
                    onDismiss = { success = false },
                    isError = false
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMsg.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadSettings()
                        viewModel.clearMessages()
                    },
                    onDismiss = { failed = false },
                    isError = true
                )
            }
        }
    }
}
