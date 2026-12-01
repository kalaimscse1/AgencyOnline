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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblUnit
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.UnitSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitAddEditScreen(
    viewModel: UnitSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    unitId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = unitId.isNotBlank()

    var unit by remember { mutableStateOf<TblUnit?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "unitId" to FocusRequester(),
            "unitName" to FocusRequester()
        )
    }

    var unitCode by remember { mutableStateOf(unit?.unit_id ?: "") }
    var unitName by remember { mutableStateOf(unit?.unit_name ?: "") }
    var isActive by remember { mutableStateOf((unit?.is_active ?: 1L) == 1L) }

    var nameError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (unitName.isBlank()) {
            nameError = "Unit Name is required"
            return "unitName"
        } else nameError = null

        return null
    }

    // Load unit data if editing
    LaunchedEffect(unitId, uiState) {
        if (isEdit && unitId.isNotBlank()) {
            val state = uiState
            if (state is UnitSettingsViewModel.UiState.Success) {
                val foundUnit = state.units.find { it.unit_id == unitId }
                if (foundUnit != null) {
                    unit = foundUnit
                    unitCode = foundUnit.unit_id
                    unitName = foundUnit.unit_name
                    isActive = foundUnit.is_active == 1L
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["unitName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Unit" else "Add Unit", color = SurfaceLight) },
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
                value = if (isEdit) unitCode else "",
                onValueChange = {},
                label = "Unit ID",
                focusRequester = focusRequesters["unitId"]!!,
                nextFocusRequester = focusRequesters["unitName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = unitName,
                onValueChange = { unitName = it.uppercase() },
                label = "Unit Name *",
                focusRequester = focusRequesters["unitName"]!!,
                isError = nameError != null,
                errorMessage = nameError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    capitalization = KeyboardCapitalization.Characters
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
                            val newUnit = TblUnit(
                                unit_id = unitCode,
                                unit_name = unitName,
                                is_active = if (isActive) 1L else 0L
                            )
                            if (isEdit) {
                                viewModel.updateUnit(newUnit)
                            } else {
                                viewModel.addUnit(newUnit)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = unitName.isNotBlank()
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = msg.toString(),
                    onClick = {
                        success = false
                        viewModel.loadUnits()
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
                        viewModel.loadUnits()
                        viewModel.clearMessages()
                    },
                    onDismiss = { failed = false },
                    isError = true
                )
            }
        }
    }
}