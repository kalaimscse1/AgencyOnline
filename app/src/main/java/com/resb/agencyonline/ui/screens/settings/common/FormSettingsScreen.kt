package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.FormSettings
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.FormSettingsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

private fun currentColumnCaption(heading: String?, orderBy: Int): String {
    return heading?.takeIf { it.isNotBlank() } ?: "Column $orderBy"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSettingsScreen(
    onBackPressed: () -> Unit,
    navController: NavHostController,
    viewModel: FormSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formNames by viewModel.formNames.collectAsStateWithLifecycle()
    val msg by viewModel.successMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    var selectedFormName by remember { mutableStateOf<String?>(null) }
    var formPickerExpanded by remember { mutableStateOf(false) }
    var actionsExpanded by remember { mutableStateOf(false) }
    var formSearchQuery by remember { mutableStateOf("") }
    var settingToDelete by remember { mutableStateOf<FormSettings?>(null) }
    var confirmDeleteForm by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val zeroBasedOrder = remember(uiState) {
        (uiState as? FormSettingsViewModel.UiState.Success)?.settings?.minOfOrNull { it.order_by } == 0
    }

    // Load settings on start
    LaunchedEffect(Unit) {
        viewModel.loadSettings()
    }
    BackHandler(onBack = onBackPressed)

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
                title = { Text("Form Layout Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = SurfaceLight)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            navController.navigate("form_settings_add_edit/${selectedFormName.orEmpty()}")
                        },
                        enabled = selectedFormName != null
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add column setting", tint = SurfaceLight)
                    }
                    Box {
                        IconButton(
                            onClick = { actionsExpanded = true },
                            enabled = selectedFormName != null
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More actions", tint = SurfaceLight)
                        }
                        DropdownMenu(
                            expanded = actionsExpanded,
                            onDismissRequest = { actionsExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Delete all columns in this form") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                onClick = {
                                    actionsExpanded = false
                                    confirmDeleteForm = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = {
                            formSearchQuery = ""
                            formPickerExpanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedFormName ?: "Select a form",
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Default.ExpandMore, contentDescription = "Choose form")
                    }
                    DropdownMenu(
                        expanded = formPickerExpanded,
                        onDismissRequest = {
                            formPickerExpanded = false
                            formSearchQuery = ""
                        },
                        modifier = Modifier.widthIn(min = 240.dp, max = 360.dp)
                    ) {
                        OutlinedTextField(
                            value = formSearchQuery,
                            onValueChange = { formSearchQuery = it },
                            label = { Text("Search forms") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        val matchingFormNames = formNames.filter {
                            it.contains(formSearchQuery.trim(), ignoreCase = true)
                        }
                        if (matchingFormNames.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No matching forms") },
                                onClick = {},
                                enabled = false
                            )
                        } else {
                            matchingFormNames.forEach { formName ->
                                DropdownMenuItem(
                                    text = { Text(formName) },
                                    onClick = {
                                        formPickerExpanded = false
                                        formSearchQuery = ""
                                        selectedFormName = formName
                                        viewModel.loadSettingsForForm(formName)
                                    }
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = {
                        viewModel.loadSettings()
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }

            Spacer(Modifier.height(10.dp))
            when (val state = uiState) {
                is FormSettingsViewModel.UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is FormSettingsViewModel.UiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        TextButton(
                            onClick = { viewModel.loadSettings() }
                        ) {
                            Text("Retry")
                        }
                    }
                }
                is FormSettingsViewModel.UiState.Success -> {
                    val settings = state.settings
                    if (selectedFormName == null && settings.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No form layouts yet. Select a form or tap + to add the first column setting.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else if (settings.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No column settings for this form. Tap + to add one.")
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column(modifier = Modifier.width(680.dp)) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    TableCell("Current Col Caption", 155.dp, isHeader = true)
                                    TableCell("Change Col Caption", 190.dp, isHeader = true)
                                    TableCell("Col Size", 78.dp, isHeader = true)
                                    TableCell("Col Alignment", 105.dp, isHeader = true)
                                    TableCell("Actions", 152.dp, isHeader = true)
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    items(settings.sortedBy { it.order_by }, key = { it.form_settings_id ?: it.hashCode().toLong() }) { setting ->
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            TableCell(setting.heading, 155.dp)
                                            TableCell(setting.heading, 190.dp)
                                            TableCell(setting.width.toString(), 78.dp, alignEnd = true)
                                            TableCell(setting.alignment, 105.dp)
                                            Row(
                                                modifier = Modifier
                                                    .width(152.dp)
                                                    .height(48.dp)
                                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                    .padding(horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        navController.navigate("form_settings_add_edit/${selectedFormName}/${setting.form_settings_id}")
                                                    },
                                                    enabled = true
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit ${setting.heading}")
                                                }
                                                IconButton(
                                                    onClick = { settingToDelete = setting },
                                                    enabled = true
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete ${setting.heading}",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    settingToDelete?.let { setting ->
        AlertDialog(
            onDismissRequest = { settingToDelete = null },
            title = { Text("Delete column setting?") },
            text = { Text("This will remove the \"${setting.heading}\" column setting from ${setting.form_name}.") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = setting.form_settings_id
                        if (id != null) {
                            viewModel.deleteSetting(id, setting.form_name)
                        }
                        settingToDelete = null
                    },
                    enabled = true,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { settingToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (confirmDeleteForm) {
        val formName = selectedFormName
        AlertDialog(
            onDismissRequest = { confirmDeleteForm = false },
            title = { Text("Delete this form layout?") },
            text = {
                Text("This permanently deletes every column setting for \"${formName.orEmpty()}\". This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (formName != null) {
                            viewModel.deleteForm(formName)
                            confirmDeleteForm = false
                        }
                    },
                    enabled = true,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete form")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteForm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (success) {
        SuccessDialogWithButton(
            title = "Success",
            description = msg.toString(),
            onClick = {
                success = false
                viewModel.loadSettings()
                viewModel.clearMessages()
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

@Composable
private fun TableCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    isHeader: Boolean = false,
    alignEnd: Boolean = false
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(if (isHeader) 40.dp else 48.dp)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .background(if (isHeader) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun alignmentLabel(value: String): String = when (value.uppercase()) {
    "L", "LEFT" -> "Left"
    "C", "CENTER", "CENTRE" -> "Center"
    "R", "RIGHT" -> "Right"
    else -> value
}