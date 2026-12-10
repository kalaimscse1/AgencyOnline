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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.FormSettings
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.FormSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSettingsAddEditScreen(
    viewModel: FormSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    formName: String = "",
    settingId: Long = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formNames by viewModel.formNames.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = settingId != 0L

    var settingData by remember { mutableStateOf<FormSettings?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "formName" to FocusRequester(),
            "heading" to FocusRequester(),
            "width" to FocusRequester()
        )
    }

    // Text fields
    var formNameInput by remember { mutableStateOf(settingData?.form_name ?: formName) }
    var heading by remember { mutableStateOf(settingData?.heading ?: "") }
    var widthText by remember { mutableStateOf(settingData?.width.toString() ?: "5") }
    var alignment by remember { mutableStateOf(settingData?.alignment ?: "L") }
    var alignmentExpanded by remember { mutableStateOf(false) }

    var formNameError by remember { mutableStateOf<String?>(null) }
    var headingError by remember { mutableStateOf<String?>(null) }
    var widthError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (formNameInput.isBlank()) {
            formNameError = "Enter a form name."
            return "formName"
        } else formNameError = null

        if (heading.isBlank()) {
            headingError = "Enter a column caption."
            return "heading"
        } else headingError = null

        val width = widthText.toIntOrNull()
        if (width == null || width < 0) {
            widthError = "Column size must be zero or greater."
            return "width"
        } else widthError = null

        return null
    }

    // Load setting data if editing
    LaunchedEffect(settingId, uiState) {
        if (isEdit && settingId != 0L) {
            val state = uiState
            if (state is FormSettingsViewModel.UiState.Success) {
                val foundSetting = state.settings.find { it.form_settings_id == settingId }
                if (foundSetting != null) {
                    settingData = foundSetting
                    formNameInput = foundSetting.form_name
                    heading = foundSetting.heading
                    widthText = foundSetting.width.toString()
                    alignment = foundSetting.alignment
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
                title = { Text(if (isEdit) "Edit Column Setting" else "Add Column Setting", color = SurfaceLight) },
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
                value = formNameInput,
                onValueChange = { formNameInput = it },
                label = "Form Name *",
                focusRequester = focusRequesters["formName"]!!,
                nextFocusRequester = focusRequesters["heading"],
                isError = formNameError != null,
                errorMessage = formNameError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = heading,
                onValueChange = { heading = it },
                label = "Change Column Caption *",
                focusRequester = focusRequesters["heading"]!!,
                nextFocusRequester = focusRequesters["width"],
                isError = headingError != null,
                errorMessage = headingError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = widthText,
                onValueChange = { widthText = it.filter { it.isDigit() } },
                label = "Column Size *",
                focusRequester = focusRequesters["width"]!!,
                isError = widthError != null,
                errorMessage = widthError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Number
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            Box {
                OutlinedButton(
                    onClick = { alignmentExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Alignment: ${alignmentLabel(alignment)}", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, contentDescription = null)
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = alignmentExpanded,
                    onDismissRequest = { alignmentExpanded = false }
                ) {
                    listOf("L" to "Left", "C" to "Center", "R" to "Right").forEach { (code, label) ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                alignment = code
                                alignmentExpanded = false
                            }
                        )
                    }
                }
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
                            val width = widthText.toIntOrNull() ?: 5
                            val updatedSetting = FormSettings(
                                form_settings_id = if (isEdit) settingId else null,
                                form_name = formNameInput.trim(),
                                heading = heading.trim(),
                                order_by = settingData?.order_by ?: 1,
                                width = width,
                                alignment = alignment
                            )
                            if (isEdit) {
                                viewModel.updateSetting(settingId, updatedSetting)
                            } else {
                                viewModel.addSetting(updatedSetting)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = formNameInput.isNotBlank() && heading.isNotBlank()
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
                    }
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
                    }
                )
            }
        }
    }
}

private fun alignmentLabel(value: String): String = when (value.uppercase()) {
    "L", "LEFT" -> "Left"
    "C", "CENTER", "CENTRE" -> "Center"
    "R", "RIGHT" -> "Right"
    else -> value
}