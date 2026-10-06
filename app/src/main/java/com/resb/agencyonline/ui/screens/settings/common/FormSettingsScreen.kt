package com.resb.agencyonline.ui.screens.settings.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.model.FormSettings
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch
import retrofit2.Response

private val defaultColumnCaptions = listOf(
    "S.No", "Item Code", "Item Name", "Unit", "Batch", "Expiry", "MRP",
    "Rate", "Tax Rate", "Box", "Conv", "Pcss", "Nos", "Weight", "Dis%", "Free"
)

private fun currentColumnCaption(orderBy: Int, zeroBasedOrder: Boolean = false): String {
    val index = if (zeroBasedOrder) orderBy else orderBy - 1
    return defaultColumnCaptions.getOrNull(index) ?: "Column $orderBy"
}

private fun <T> Response<T>.failureMessage(): String =
    errorBody()?.string()?.takeIf { it.isNotBlank() } ?: message().ifBlank { "Request failed" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSettingsScreen(
    onBackPressed: () -> Unit,
    apiService: ApiService,
    sessionManager: SessionManager
) {
    val tenantId = sessionManager.getCompanyCode().orEmpty()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var formNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedFormName by remember { mutableStateOf<String?>(null) }
    var settings by remember { mutableStateOf<List<FormSettings>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var formPickerExpanded by remember { mutableStateOf(false) }
    var actionsExpanded by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var settingToEdit by remember { mutableStateOf<FormSettings?>(null) }
    var settingToDelete by remember { mutableStateOf<FormSettings?>(null) }
    var confirmDeleteForm by remember { mutableStateOf(false) }
    val zeroBasedOrder = settings.minOfOrNull { it.order_by } == 0
    var formSearchQuery by remember { mutableStateOf("") }

    suspend fun getAllSettings(): List<FormSettings> {
        val response = apiService.getAllFormSettings(tenantId)
        if (!response.isSuccessful) {
            throw IllegalStateException(response.failureMessage())
        }
        return response.body().orEmpty()
    }

    suspend fun getSettingsForForm(formName: String): List<FormSettings> {
        val response = apiService.getFormSettingsByFormName(formName, tenantId)
        if (response.code() == 404) return emptyList()
        if (!response.isSuccessful) {
            throw IllegalStateException(response.failureMessage())
        }
        return response.body().orEmpty()
    }

    suspend fun refreshSettings() {
        val allSettings = getAllSettings()
        val names = allSettings.map { it.form_name }.filter { it.isNotBlank() }.distinct().sorted()
        val activeName = selectedFormName?.takeIf { it in names } ?: names.firstOrNull()
        formNames = names
        selectedFormName = activeName
        settings = activeName?.let { getSettingsForForm(it) }.orEmpty()
    }

    LaunchedEffect(tenantId) {
        if (tenantId.isBlank()) {
            loadError = "No company is selected. Sign in again and retry."
            isLoading = false
        } else {
            try {
                refreshSettings()
                loadError = null
            } catch (error: Exception) {
                loadError = error.message ?: "Could not load form settings"
            } finally {
                isLoading = false
            }
        }
    }

    BackHandler(onBack = onBackPressed)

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
                            settingToEdit = null
                            showEditor = true
                        },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add column setting", tint = SurfaceLight)
                    }
                    Box {
                        IconButton(
                            onClick = { actionsExpanded = true },
                            enabled = !isBusy && selectedFormName != null && settings.isNotEmpty()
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
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
                    ExposedDropdownMenuBox(
                        expanded = formPickerExpanded,
                        onExpandedChange = { expanded ->
                            formPickerExpanded = expanded
                            if (expanded) formSearchQuery = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = if (formPickerExpanded) formSearchQuery else selectedFormName.orEmpty(),
                            onValueChange = { query ->
                                formSearchQuery = query
                                formPickerExpanded = true
                            },
                            label = { Text("Form") },
                            placeholder = { Text("Search forms") },
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = formPickerExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = formPickerExpanded,
                            onDismissRequest = {
                                formPickerExpanded = false
                                formSearchQuery = ""
                            }
                        ) {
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
                                            isLoading = true
                                            loadError = null
                                            scope.launch {
                                                try {
                                                    settings = getSettingsForForm(formName)
                                                } catch (error: Exception) {
                                                    loadError = error.message ?: "Could not load this form"
                                                } finally {
                                                    isLoading = false
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                IconButton(
                    onClick = {
                        isLoading = true
                        loadError = null
                        scope.launch {
                            try {
                                refreshSettings()
                            } catch (error: Exception) {
                                loadError = error.message ?: "Could not refresh form settings"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    enabled = !isBusy
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }

            Spacer(Modifier.height(10.dp))
            if (isLoading && settings.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (loadError != null && settings.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(loadError.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton(
                        onClick = {
                            isLoading = true
                            loadError = null
                            scope.launch {
                                try {
                                    refreshSettings()
                                } catch (error: Exception) {
                                    loadError = error.message ?: "Could not load form settings"
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    ) {
                        Text("Retry")
                    }
                }
            } else if (selectedFormName == null && settings.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No form layouts yet. Tap + to add the first column setting.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                if (isLoading) {
                    LinearProgressIndicatorCompat()
                }
                if (loadError != null) {
                    Text(
                        text = loadError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
                if (settings.isEmpty()) {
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
                                        TableCell(currentColumnCaption(setting.order_by, zeroBasedOrder), 155.dp)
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
                                                    settingToEdit = setting
                                                    showEditor = true
                                                },
                                                enabled = !isBusy
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit ${setting.heading}")
                                            }
                                            IconButton(
                                                onClick = { settingToDelete = setting },
                                                enabled = !isBusy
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

    if (showEditor) {
        FormSettingsEditorDialog(
            setting = settingToEdit,
            selectedFormName = selectedFormName,
            nextOrder = (settings.maxOfOrNull { it.order_by } ?: 0) + 1,
            zeroBasedOrder = zeroBasedOrder,
            isSaving = isBusy,
            onDismiss = {
                showEditor = false
                settingToEdit = null
            },
            onSave = { updated ->
                scope.launch {
                    isBusy = true
                    try {
                        val response = if (settingToEdit?.form_settings_id == null) {
                            apiService.createFormSettings(updated, tenantId)
                        } else {
                            apiService.updateFormSettings(
                                settingToEdit!!.form_settings_id!!,
                                updated,
                                tenantId
                            )
                        }
                        if (!response.isSuccessful) {
                            throw IllegalStateException(response.failureMessage())
                        }
                        showEditor = false
                        settingToEdit = null
                        selectedFormName = updated.form_name
                        refreshSettings()
                        snackbarHostState.showSnackbar(
                            if (updated.form_settings_id == null) "Column setting added" else "Column setting updated"
                        )
                        loadError = null
                    } catch (error: Exception) {
                        snackbarHostState.showSnackbar(error.message ?: "Could not save the column setting")
                    } finally {
                        isBusy = false
                    }
                }
            }
        )
    }

    settingToDelete?.let { setting ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) settingToDelete = null },
            title = { Text("Delete column setting?") },
            text = { Text("This will remove the “${setting.heading}” column setting from ${setting.form_name}.") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = setting.form_settings_id
                        if (id == null) {
                            scope.launch { snackbarHostState.showSnackbar("This row has no server ID and cannot be deleted.") }
                            settingToDelete = null
                        } else {
                            scope.launch {
                                isBusy = true
                                try {
                                    val response = apiService.deleteFormSettingsById(id, tenantId)
                                    if (!response.isSuccessful) {
                                        throw IllegalStateException(response.failureMessage())
                                    }
                                    settingToDelete = null
                                    refreshSettings()
                                    snackbarHostState.showSnackbar("Column setting deleted")
                                    loadError = null
                                } catch (error: Exception) {
                                    snackbarHostState.showSnackbar(error.message ?: "Could not delete the column setting")
                                } finally {
                                    isBusy = false
                                }
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { settingToDelete = null }, enabled = !isBusy) {
                    Text("Cancel")
                }
            }
        )
    }

    if (confirmDeleteForm) {
        val formName = selectedFormName
        AlertDialog(
            onDismissRequest = { if (!isBusy) confirmDeleteForm = false },
            title = { Text("Delete this form layout?") },
            text = {
                Text("This permanently deletes every column setting for “${formName.orEmpty()}”. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (formName != null) {
                            scope.launch {
                                isBusy = true
                                try {
                                    val response = apiService.deleteFormSettingsByFormName(formName, tenantId)
                                    if (!response.isSuccessful) {
                                        throw IllegalStateException(response.failureMessage())
                                    }
                                    confirmDeleteForm = false
                                    refreshSettings()
                                    snackbarHostState.showSnackbar("Form layout deleted")
                                    loadError = null
                                } catch (error: Exception) {
                                    snackbarHostState.showSnackbar(error.message ?: "Could not delete this form layout")
                                } finally {
                                    isBusy = false
                                }
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete form")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteForm = false }, enabled = !isBusy) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LinearProgressIndicatorCompat() {
    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormSettingsEditorDialog(
    setting: FormSettings?,
    selectedFormName: String?,
    nextOrder: Int,
    zeroBasedOrder: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (FormSettings) -> Unit
) {
    var formName by remember(setting, selectedFormName) {
        mutableStateOf(setting?.form_name ?: selectedFormName.orEmpty())
    }
    var heading by remember(setting, nextOrder, zeroBasedOrder) {
        mutableStateOf(setting?.heading ?: currentColumnCaption(nextOrder, zeroBasedOrder))
    }
    var widthText by remember(setting) { mutableStateOf(setting?.width?.toString() ?: "5") }
    var alignment by remember(setting) { mutableStateOf(setting?.alignment ?: "L") }
    var alignmentExpanded by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (setting == null) "Add column setting" else "Edit column setting") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = formName,
                    onValueChange = { formName = it },
                    label = { Text("Form name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Current column: ${currentColumnCaption(setting?.order_by ?: nextOrder, zeroBasedOrder)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = heading,
                    onValueChange = { heading = it },
                    label = { Text("Change column caption") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { value -> widthText = value.filter { it.isDigit() } },
                    label = { Text("Column size") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(
                        onClick = { alignmentExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Alignment: ${alignmentLabel(alignment)}", modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ExpandMore, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = alignmentExpanded,
                        onDismissRequest = { alignmentExpanded = false }
                    ) {
                        listOf("L" to "Left", "C" to "Center", "R" to "Right").forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    alignment = code
                                    alignmentExpanded = false
                                }
                            )
                        }
                    }
                }
                validationMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val width = widthText.toIntOrNull()
                    if (formName.isBlank()) {
                        validationMessage = "Enter a form name."
                    } else if (heading.isBlank()) {
                        validationMessage = "Enter a column caption."
                    } else if (width == null || width < 0) {
                        validationMessage = "Column size must be zero or greater."
                    } else {
                        validationMessage = null
                        onSave(
                            FormSettings(
                                form_settings_id = setting?.form_settings_id,
                                form_name = formName.trim(),
                                heading = heading.trim(),
                                order_by = setting?.order_by ?: nextOrder,
                                width = width,
                                alignment = alignment
                            )
                        )
                    }
                },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving…" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

private fun alignmentLabel(value: String): String = when (value.uppercase()) {
    "L", "LEFT" -> "Left"
    "C", "CENTER", "CENTRE" -> "Center"
    "R", "RIGHT" -> "Right"
    else -> value
}
