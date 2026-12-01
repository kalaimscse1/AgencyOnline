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
import com.resb.agencyonline.model.CustomerGroup
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.CustomerGroupSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerGroupAddEditScreen(
    viewModel: CustomerGroupSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    groupId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val isEdit = groupId.isNotBlank()

    var groupData by remember { mutableStateOf<CustomerGroup?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "groupId" to FocusRequester(),
            "groupName" to FocusRequester(),
            "fullName" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "order" to FocusRequester()
        )
    }

    var groupCode by remember { mutableStateOf(groupData?.customer_group_id ?: "") }
    var groupName by remember { mutableStateOf(groupData?.group_name ?: "") }
    var fullName by remember { mutableStateOf(groupData?.fullname ?: "") }
    var tamilText by remember { mutableStateOf(groupData?.tamiltext ?: "") }
    var order by remember { mutableStateOf(groupData?.order.toString() ?: "0") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var orderError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (groupName.isBlank()) {
            nameError = "Group Name is required"
            return "groupName"
        } else nameError = null

        if (order.toIntOrNull() == null) {
            orderError = "Order must be a valid number"
            return "order"
        } else orderError = null

        return null
    }

    // Load group data if editing
    LaunchedEffect(groupId, uiState) {
        if (isEdit && groupId.isNotBlank()) {
            val state = uiState
            if (state is CustomerGroupSettingsViewModel.UiState.Success) {
                val foundGroup = state.customerGroups.find { it.customer_group_id == groupId }
                if (foundGroup != null) {
                    groupData = foundGroup
                    groupCode = foundGroup.customer_group_id
                    groupName = foundGroup.group_name
                    fullName = foundGroup.fullname
                    tamilText = foundGroup.tamiltext
                    order = foundGroup.order.toString()
                }
            }
        }
    }

    // Focus on name field when screen opens
    LaunchedEffect(Unit) {
        focusRequesters["groupName"]?.requestFocus()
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
                title = { Text(if (isEdit) "Edit Customer Group" else "Add Customer Group", color = SurfaceLight) },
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
                value = if (isEdit) groupCode else "",
                onValueChange = {},
                label = "Group Code",
                focusRequester = focusRequesters["groupId"]!!,
                nextFocusRequester = focusRequesters["groupName"],
                readOnly = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = groupName,
                onValueChange = { groupName = it.uppercase() },
                label = "Group Name *",
                focusRequester = focusRequesters["groupName"]!!,
                nextFocusRequester = focusRequesters["fullName"],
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
                value = fullName,
                onValueChange = { fullName = it.uppercase() },
                label = "Full Name",
                focusRequester = focusRequesters["fullName"]!!,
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
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.Characters
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = order,
                onValueChange = { order = it.filter { it.isDigit() } },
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
                            val newGroup = CustomerGroup(
                                customer_group_id = groupCode,
                                group_name = groupName,
                                fullname = fullName,
                                tamiltext = tamilText,
                                order = order.toIntOrNull() ?: 0
                            )
                            if (isEdit) {
                                viewModel.updateCustomerGroup(newGroup)
                            } else {
                                viewModel.addCustomerGroup(newGroup)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = groupName.isNotBlank() && order.toIntOrNull() != null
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
                        viewModel.loadCustomerGroups()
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
                        viewModel.loadCustomerGroups()
                        viewModel.clearMessages()
                    }
                )
            }
        }
    }
}