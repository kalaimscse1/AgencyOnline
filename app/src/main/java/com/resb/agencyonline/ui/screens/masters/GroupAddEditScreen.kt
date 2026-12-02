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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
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
import com.resb.agencyonline.model.TblGroupDetails
import com.resb.agencyonline.model.TblGroupNature
import com.resb.agencyonline.model.TblGroupRequest
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.GroupDetailsViewModel
import com.resb.agencyonline.util.GroupDropdown
import com.resb.agencyonline.util.GroupNatureDropdown
import com.resb.agencyonline.util.StringDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupAddEditScreen(
    viewModel: GroupDetailsViewModel = hiltViewModel(),
    navController: NavHostController,
    groupId: String = ""
) {
    val uiState by viewModel.groupState.collectAsStateWithLifecycle()
    val groupNatures by viewModel.groupNatures.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val order by viewModel.orderBy.collectAsStateWithLifecycle()
    val errorMessage by viewModel.msg.collectAsStateWithLifecycle()
    val successMessage by viewModel.msg.collectAsStateWithLifecycle()

    val isEdit = groupId.isNotBlank()

    var group by remember { mutableStateOf<TblGroupDetails?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val focusRequesters = remember {
        mapOf(
            "groupId" to FocusRequester(),
            "groupName" to FocusRequester(),
            "groupFullName" to FocusRequester(),
            "groupOrder" to FocusRequester(),
            "subGroup" to FocusRequester(),
            "grossProfit" to FocusRequester(),
            "tamilText" to FocusRequester(),
            "groupBy" to FocusRequester()
        )
    }

    var groupCode by remember { mutableStateOf(group?.group_id ?: "") }
    var groupName by remember { mutableStateOf(group?.group_name ?: "") }
    var groupFullName by remember { mutableStateOf(group?.group_fullname ?: "") }
    var groupOrder by remember { mutableStateOf(group?.group_order?.toString() ?: order) }
    var subGroup by remember { mutableStateOf(group?.sub_group ?: "") }
    var groupNature by remember { mutableStateOf(group?.group_nature ?: "") }
    var grossProfit by remember { mutableStateOf(group?.gross_profit ?: "") }
    var tamilText by remember { mutableStateOf(group?.tamil_text ?: "") }
    var groupBy by remember { mutableStateOf(group?.group_by ?: "") }
    var isDefault by remember { mutableStateOf(group?.is_default ?: false) }
    var isActive by remember { mutableStateOf(group?.is_active ?: true) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialGroupName by remember { mutableStateOf(group?.group_name ?: "") }
    val initialGroupFullName by remember { mutableStateOf(group?.group_fullname ?: "") }
    val initialGroupOrder by remember { mutableStateOf(group?.group_order?.toString() ?: order) }
    val initialSubGroup by remember { mutableStateOf(group?.sub_group ?: "") }
    val initialGroupNature by remember { mutableStateOf(group?.group_nature ?: "") }
    val initialGrossProfit by remember { mutableStateOf(group?.gross_profit ?: "") }
    val initialTamilText by remember { mutableStateOf(group?.tamil_text ?: "") }
    val initialGroupBy by remember { mutableStateOf(group?.group_by ?: "") }
    val initialIsDefault by remember { mutableStateOf(group?.is_default ?: false) }
    val initialIsActive by remember { mutableStateOf(group?.is_active ?: true) }

    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun validate(): String? {
        if (groupName.isBlank()) {
            nameError = "Group Name is required"
            return "groupName"
        } else nameError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "groupName"
        }

        return null
    }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialGroupName) {
            scope.launch {
                val result = viewModel.checkGroupExists(inputName)
                nameExistsError = if (!result) {
                    "Group name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    // Load group data if editing
    LaunchedEffect(groupId, uiState) {
        if (isEdit && groupId.isNotBlank()) {
            val state = uiState
            if (state is GroupDetailsViewModel.GroupUiState.Success) {
                val foundGroup = state.groups.find { it.group_id == groupId }
                if (foundGroup != null) {
                    group = foundGroup
                    groupCode = foundGroup.group_id
                    groupName = foundGroup.group_name
                    groupFullName = foundGroup.group_fullname
                    groupOrder = foundGroup.group_order.toString()
                    subGroup = foundGroup.sub_group
                    groupNature = foundGroup.group_nature
                    grossProfit = foundGroup.gross_profit
                    tamilText = foundGroup.tamil_text
                    groupBy = foundGroup.group_by
                    isDefault = foundGroup.is_default
                    isActive = foundGroup.is_active
                }
            }
        }
    }

    // Load dropdown data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadGroups()
        viewModel.loadGroupNature()
        viewModel.getOrderBy()
        focusRequesters["groupName"]?.requestFocus()
    }

    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    LaunchedEffect(successMessage, errorMessage) {
        val sm = successMessage
        val em = errorMessage
        if (sm.isNotEmpty()) {
            if (sm.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (em.isNotEmpty()) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Group" else "Add Group", color = SurfaceLight) },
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
                value = groupName,
                onValueChange = { newName ->
                    groupName = newName
                    groupFullName=newName
                    checkNameExists(newName.uppercase())
                    hasChanges = true
                },
                label = "Group Name *",
                focusRequester = focusRequesters["groupName"]!!,
                nextFocusRequester = focusRequesters["groupFullName"],
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = groupFullName,
                onValueChange = { groupFullName = it.uppercase(); hasChanges = true },
                label = "Group Description ",
                focusRequester = focusRequesters["groupFullName"]!!,
                nextFocusRequester = focusRequesters["groupOrder"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = groupOrder,
                onValueChange = { groupOrder = it.filter { it.isDigit() }; hasChanges = true },
                label = "Order",
                focusRequester = focusRequesters["groupOrder"]!!,
                nextFocusRequester = focusRequesters["subGroup"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = listOf("YES", "NO").find { it == subGroup },
                onOptionSelected = { subGroup = it; hasChanges = true },
                label = "Sub Group",
                modifier = Modifier.fillMaxWidth()
            )

            GroupNatureDropdown(
                groupNatures = groupNatures,
                selectedGroupNature = groupNatures.find { it.g_nature_name == groupNature },
                onGroupNatureSelected = { groupNature = it.g_nature_name; hasChanges = true },
                modifier = Modifier.fillMaxWidth(),
                label = "Group Nature *"
            )

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = listOf("YES", "NO").find { it == grossProfit },
                onOptionSelected = { grossProfit = it; hasChanges = true },
                label = "Gross Profit Effect",
                modifier = Modifier.fillMaxWidth()
            )

            FormTextField(
                value = tamilText,
                onValueChange = { tamilText = it; hasChanges = true },
                label = "Tamil Text",
                focusRequester = focusRequesters["tamilText"]!!,
                nextFocusRequester = focusRequesters["groupBy"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            GroupDropdown(
                groups = groups,
                selectedGroup = groups.find { it.group_id == groupBy },
                onGroupSelected = { groupBy = it.group_id; hasChanges = true },
                modifier = Modifier.fillMaxWidth(),
                label = "Select Group *"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Is Default")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = isDefault,
                    onCheckedChange = { isDefault = it; hasChanges = true }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Active")
                Spacer(Modifier.width(16.dp))
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it; hasChanges = true }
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
                            val newGroup = TblGroupRequest(
                                group_id = groupCode,
                                group_name = groupName,
                                group_fullname = groupFullName,
                                group_order = groupOrder.toIntOrNull() ?: 0,
                                sub_group = subGroup,
                                group_nature = groupNature,
                                gross_profit = grossProfit,
                                tamil_text = tamilText,
                                is_default = isDefault,
                                is_active = isActive,
                                group_by = groupBy
                            )
                            if (isEdit) {
                                viewModel.updateGroup(groupCode, newGroup)
                            } else {
                                viewModel.addGroup(newGroup)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = groupName.isNotBlank() && groupNature.isNotBlank() && groupBy.isNotBlank() && nameExistsError == null
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = successMessage,
                    onClick = {
                        success = false
                        viewModel.loadGroups()
                        viewModel.clearMsg()
                        navController.popBackStack()
                    },
                    onDismiss = { success = false },
                    isError = false
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMessage,
                    onClick = {
                        failed = false
                        viewModel.loadGroups()
                        viewModel.clearMsg()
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