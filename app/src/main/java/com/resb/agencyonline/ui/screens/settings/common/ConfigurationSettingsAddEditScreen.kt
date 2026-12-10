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
import com.resb.agencyonline.model.TblConfiguration
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.ConfigurationSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationSettingsAddEditScreen(
    viewModel: ConfigurationSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    configId: Long = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formNames by viewModel.formNames.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = configId != 0L

    var configData by remember { mutableStateOf<TblConfiguration?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "formName" to FocusRequester(),
            "field" to FocusRequester(),
            "caption" to FocusRequester(),
            "order" to FocusRequester()
        )
    }

    // Text fields
    var formName by remember { mutableStateOf(configData?.formname ?: "") }
    var caption by remember { mutableStateOf(configData?.caption ?: "") }
    var orderText by remember { mutableStateOf(configData?.order.toString() ?: "1") }
    var ans by remember { mutableStateOf(configData?.ans ?: false) }
    var formNameExpanded by remember { mutableStateOf(false) }

    var formNameError by remember { mutableStateOf<String?>(null) }
    var fieldError by remember { mutableStateOf<String?>(null) }
    var captionError by remember { mutableStateOf<String?>(null) }
    var orderError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (formName.isBlank()) {
            formNameError = "Select a form name."
            return "formName"
        } else formNameError = null

        if (caption.isBlank()) {
            captionError = "Enter a caption."
            return "caption"
        } else captionError = null

        val order = orderText.toIntOrNull()
        if (order == null || order < 0) {
            orderError = "Order must be zero or greater."
            return "order"
        } else orderError = null

        return null
    }

    // Load config data if editing
    LaunchedEffect(configId, uiState) {
        if (isEdit && configId != 0L) {
            val state = uiState
            if (state is ConfigurationSettingsViewModel.UiState.Success) {
                val foundConfig = state.configurations.find { it.config_id == configId }
                if (foundConfig != null) {
                    configData = foundConfig
                    formName = foundConfig.formname
                    caption = foundConfig.caption
                    orderText = foundConfig.order.toString()
                    ans = foundConfig.ans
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
                title = { Text(if (isEdit) "Edit Configuration" else "Add Configuration", color = SurfaceLight) },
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
                value = caption,
                onValueChange = { caption = it },
                label = "Caption *",
                focusRequester = focusRequesters["caption"]!!,
                nextFocusRequester = focusRequesters["order"],
                isError = captionError != null,
                errorMessage = captionError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = orderText,
                onValueChange = { orderText = it.filter { it.isDigit() } },
                label = "Order *",
                focusRequester = focusRequesters["order"]!!,
                isError = orderError != null,
                errorMessage = orderError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Number
                ),
                scrollState = scrollState,
                scope = scope
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Active (Ans)")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = ans,
                    onCheckedChange = { ans = it }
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
                            val order = orderText.toIntOrNull() ?: 1
                            val updatedConfig = TblConfiguration(
                                config_id = if (isEdit) configId else 0,
                                formname = formName.trim(),
                                caption = caption.trim(),
                                order = order.toLong(),
                                ans = ans
                            )
                            if (isEdit) {
                                viewModel.updateConfiguration(configId, updatedConfig)
                            } else {
                                viewModel.addConfiguration(updatedConfig)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = formName.isNotBlank()  && caption.isNotBlank()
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
                        viewModel.loadConfigurations()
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
                        viewModel.loadConfigurations()
                        viewModel.clearMessages()
                    },
                    onDismiss = { failed = false },
                    isError = true
                )
            }
        }
    }
}