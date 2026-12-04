package com.resb.agencyonline.ui.screens.masters

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import com.resb.agencyonline.ui.theme.BluePrimary
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.MenuItemSettingsViewModel
import com.resb.agencyonline.util.MenuDropdown
import com.resb.agencyonline.util.MenuCategoryDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch
import com.resb.agencyonline.util.StringDropdown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuItemSettingsScreen(
    onBackPressed: () -> Unit,
    viewModel: MenuItemSettingsViewModel = hiltViewModel(),
    drawerState: DrawerState,
    navController: NavHostController
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredMenuItems by viewModel.filteredMenuItems.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var menuItemToDelete by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()
    var sucess by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var searchMode by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    // Import Excel state
    var showImportDialog by remember { mutableStateOf(false) }
    var importFileUri by remember { mutableStateOf<Uri?>(null) }
    var importFileName by remember { mutableStateOf("") }
    var importProgress by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            importFileUri = selectedUri
            importFileName = selectedUri.lastPathSegment ?: "selected_file"
            showImportDialog = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.getOrderBy()
        viewModel.loadMenuItems()
    }
    BackHandler {
        navController.navigate("dashboard") {
            popUpTo("dashboard") { inclusive = true }
        }
    }

    LaunchedEffect(successMessage, errorMessage) {
        val sm = successMessage
        val em = errorMessage
        if (sm != null) {
            if (sm.contains("successfully")) {
                sucess = true
            } else {
                failed = true
            }
        } else if (em != null) {
            failed = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                drawerState.open()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                actions = {
                    IconButton(onClick = { navController.navigate("menu_item_add_edit") }) {
                        Icon(
                            Icons.Default.Add, contentDescription = "Add MenuItem",
                            tint = SurfaceLight
                        )
                    }
                    IconButton(onClick = {
                        importLauncher.launch(arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // .xlsx
                            "application/vnd.ms-excel", // .xls
                            "application/vnd.ms-excel.sheet.macroEnabled.12", // .xlsm
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.template", // .xltx
                            "application/vnd.ms-excel.template.macroEnabled.12" // .xltm
                        ))
                    }) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Import", tint = SurfaceLight)
                    }
                    IconButton(onClick = {
                        viewModel.loadMenuItems()
                    }) {
                        Icon(
                            Icons.Default.Refresh, contentDescription = "Refresh",
                            tint = SurfaceLight
                        )
                    }
                    IconButton(onClick = {
                        if (searchMode) {
                            searchMode = false
                            searchQuery = ""
                            viewModel.searchMenuItems("")
                        } else {
                            searchMode = true
                        }
                    }) {
                        Icon(
                            imageVector = if (searchMode) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search",
                            tint = SurfaceLight
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomAppBar(
                modifier = Modifier.height(30.dp),
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Total: ${filteredMenuItems.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    ) { paddingValues ->

            when (val state = uiState) {
                is MenuItemSettingsUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is MenuItemSettingsUiState.Success -> {
                    if (state.menuItems.isEmpty() || filteredMenuItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matching items found" else "No menu items found",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (searchMode) {
                                item {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = {
                                            searchQuery = it
                                            viewModel.searchMenuItems(it)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester),
                                        placeholder = { Text("Search Menu Items") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Search Icon"
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                                    )
                                }
                            }

                            items(filteredMenuItems) { menuItem ->
                                MenuItemCard(
                                    menuItem = menuItem,
                                    onEdit = { navController.navigate("menu_item_add_edit/${menuItem.menu_item_id}") },
                                    onDelete = {
                                        menuItemToDelete = menuItem
                                    }
                                )
                            }
                        }
                    }
                }

                is MenuItemSettingsUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            menuItemToDelete?.let { menuItem ->
                AlertDialog(
                    onDismissRequest = { menuItemToDelete = null },
                    title = { Text("Confirm Delete") },
                    text = { Text("Are you sure you want to delete '${menuItem.menu_item_name}'?") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                menuItemToDelete?.let {
                                    scope.launch {
                                        viewModel.deleteMenuItem(it.menu_item_id)
                                    }
                                }
                                menuItemToDelete = null
                            }
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { menuItemToDelete = null }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            if (sucess) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = successMessage.toString(),
                    onClick = {
                        sucess = false
                        viewModel.loadMenuItems()
                        viewModel.clearErrorMessage()
                    }
                )
            }

            if (failed) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMessage.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadMenuItems()
                        viewModel.clearErrorMessage()
                    }
                )
            }
            // Import Excel Dialog
            if (showImportDialog) {
                ImportExcelDialog(
                    fileName = importFileName,
                    onDismiss = {
                        showImportDialog = false
                        importFileUri = null
                        importFileName = ""
                        importProgress = false
                    },
                    onImport = {
                        val uri = importFileUri
                        if (uri != null) {
                            importProgress = true
                            importExcelFile(uri, context, viewModel, scope) {
                                importProgress = false
                            }
                        }
                    },
                    isLoading = importProgress
                )
            }
        }
    }

@Composable
fun MenuItemCard(
    menuItem: TblMenuItemResponse,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MobileOptimizedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = menuItem.menu_item_name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = com.resb.agencyonline.util.CurrencySettings.format(menuItem.rate),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (menuItem.menu_item_name_tamil.isNotEmpty()) {
                    Text(
                        text = menuItem.menu_item_name_tamil,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = BluePrimary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun ImportExcelDialog(
    fileName: String,
    onDismiss: () -> Unit,
    onImport: () -> Unit,
    isLoading: Boolean
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Menu Items") },
        text = {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("File: $fileName")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "This will import menu items from the selected Excel file. Please ensure the file has the correct format.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isLoading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (!isLoading) {
                TextButton(onClick = onImport) {
                    Text("Import", color = PrimaryGreen)
                }
            }
        },
        dismissButton = {
            if (!isLoading) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

fun importExcelFile(
    uri: Uri,
    context: Context,
    viewModel: MenuItemSettingsViewModel,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    val contentResolver = context.contentResolver
    val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
    val inputStream = contentResolver.openInputStream(uri) ?: return

    val requestBody = inputStream.readBytes().toRequestBody(mimeType.toMediaTypeOrNull())
    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "xlsx"
    val filePart = MultipartBody.Part.createFormData("file", "menu_items.$extension", requestBody)

    scope.launch(Dispatchers.IO) {
        try {
            viewModel.importMenuItems(filePart)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }
}
sealed class MenuItemSettingsUiState {
    object Loading : MenuItemSettingsUiState()
    data class Success(val menuItems: List<TblMenuItemResponse>) : MenuItemSettingsUiState()
    data class Error(val message: String) : MenuItemSettingsUiState()
}