package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.MenuItem
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.model.SchemeDetailsRequest
import com.resb.agencyonline.model.SchemeDetailsResponse
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.SchemeDetailsViewModel
import com.resb.agencyonline.util.SuccessDialogWithButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemeDetailsScreen(
    onBack: () -> Unit,
    drawerState: DrawerState,
    viewModel: SchemeDetailsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingDetail by remember { mutableStateOf<SchemeDetailsResponse?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Form states
    var selectedScheme by remember { mutableStateOf<Scheme?>(null) }
    var selectedItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var boxRate by remember { mutableStateOf("") }
    var itemRate by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("") }
    var freeQty by remember { mutableStateOf("") }
    var selectedFreeItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var costPercent by remember { mutableStateOf("") }
    var mrpPercent by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadSchemes()
        viewModel.loadMenuItems()
    }

    // Observe error message
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            showErrorDialog = true
        }
    }

    // Observe success message
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            showSuccessDialog = true
        }
    }

    // Get schemes and menu items from viewModel
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()

    // Scheme selector state - declared early so LaunchedEffect can use it
    var selectedSchemeId by remember { mutableStateOf("") }

    // Initialize selectedSchemeId when schemes load
    LaunchedEffect(schemes) {
        if (schemes.isNotEmpty() && selectedSchemeId.isBlank()) {
            selectedSchemeId = schemes.first().scheme_id
        }
    }

    // Load scheme details when selectedSchemeId changes (including initial load)
    LaunchedEffect(selectedSchemeId) {
        if (selectedSchemeId.isNotBlank()) {
            scope.launch { viewModel.loadSchemeDetails(selectedSchemeId) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scheme Details", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = {
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(
                            Icons.Default.Menu, contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingDetail = null
                    selectedScheme = null
                    selectedItem = null
                    boxRate = ""
                    itemRate = ""
                    discount = ""
                    freeQty = ""
                    selectedFreeItem = null
                    costPercent = ""
                    mrpPercent = ""
                    showAddDialog = true
                },
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Detail")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column {
                // Scheme Selector
                if (schemes.isNotEmpty()) {
                    var schemeExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = schemeExpanded,
                        onExpandedChange = { schemeExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = schemes.find { it.scheme_id == selectedSchemeId }?.scheme_name ?: "Select Scheme",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Scheme") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = schemeExpanded,
                            onDismissRequest = { schemeExpanded = false }
                        ) {
                            schemes.forEach { scheme ->
                                DropdownMenuItem(
                                    text = { Text(scheme.scheme_name) },
                                    onClick = {
                                        selectedSchemeId = scheme.scheme_id
                                        schemeExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Content
                when (val state = uiState) {
                    is SchemeDetailsViewModel.UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PrimaryGreen)
                        }
                    }
                    is SchemeDetailsViewModel.UiState.Success -> {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            items(state.schemeDetails) { detail ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val schemeName = schemes.find { it.scheme_id == detail.scheme?.scheme_id }?.scheme_name ?: "Unknown Scheme"
                                            Text("Scheme: $schemeName", fontWeight = FontWeight.Bold)
                                            Text("Item: ${detail.item?.menu_item_name ?: "Unknown Item"}", style = MaterialTheme.typography.bodyMedium)
                                            Text("Rate: ${detail.itemRate} | Box Rate: ${detail.boxRate}", style = MaterialTheme.typography.bodySmall)
                                            Text("Disc: ${detail.discount} | Free Qty: ${detail.freeQty}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = {
                                            editingDetail = detail
                                            selectedScheme = schemes.find { it.scheme_id == detail.scheme?.scheme_id }
                                            selectedItem = menuItems.find { it.menu_item_id == detail.item?.menu_item_id }
                                            boxRate = detail.boxRate.toString()
                                            itemRate = detail.itemRate.toString()
                                            discount = detail.discount.toString()
                                            freeQty = detail.freeQty.toString()
                                            selectedFreeItem = menuItems.find { it.menu_item_id == detail.freeId }
                                            costPercent = detail.costPercent.toString()
                                            mrpPercent = detail.mrpPercent.toString()
                                            showAddDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                viewModel.deleteSchemeDetails(detail.id)
                                            }
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is SchemeDetailsViewModel.UiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = state.message)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingDetail = null
                selectedScheme = null
                selectedItem = null
                boxRate = ""
                itemRate = ""
                discount = ""
                freeQty = ""
                selectedFreeItem = null
                costPercent = ""
                mrpPercent = ""
            },
            title = { Text(if (editingDetail == null) "Add Scheme Detail" else "Edit Scheme Detail") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        var schemeExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = schemeExpanded,
                            onExpandedChange = { schemeExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedScheme?.scheme_name ?: "Select Scheme",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Scheme") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = schemeExpanded,
                                onDismissRequest = { schemeExpanded = false }
                            ) {
                                schemes.forEach { scheme ->
                                    DropdownMenuItem(
                                        text = { Text(scheme.scheme_name) },
                                        onClick = {
                                            selectedScheme = scheme
                                            schemeExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))

                        var itemExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = itemExpanded,
                            onExpandedChange = { itemExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedItem?.menu_item_name ?: "Select Item",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Item") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = itemExpanded,
                                onDismissRequest = { itemExpanded = false }
                            ) {
                                menuItems.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item.menu_item_name) },
                                        onClick = {
                                            selectedItem = item
                                            itemExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = boxRate, onValueChange = { boxRate = it }, label = { Text("Box Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = itemRate, onValueChange = { itemRate = it }, label = { Text("Item Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = freeQty, onValueChange = { freeQty = it }, label = { Text("Free Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                        var freeItemExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = freeItemExpanded,
                            onExpandedChange = { freeItemExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedFreeItem?.menu_item_name ?: "Select Free Item",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Free Item") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = freeItemExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = freeItemExpanded,
                                onDismissRequest = { freeItemExpanded = false }
                            ) {
                                menuItems.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item.menu_item_name) },
                                        onClick = {
                                            selectedFreeItem = item
                                            freeItemExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = costPercent, onValueChange = { costPercent = it }, label = { Text("Cost %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mrpPercent, onValueChange = { mrpPercent = it }, label = { Text("MRP %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val request = SchemeDetailsRequest(
                            id = editingDetail?.id,
                            schemeId = selectedScheme?.scheme_id ?: "",
                            itemId = selectedItem?.menu_item_id ?: "",
                            boxRate = boxRate.toDoubleOrNull() ?: 0.0,
                            itemRate = itemRate.toDoubleOrNull() ?: 0.0,
                            discount = discount.toDoubleOrNull() ?: 0.0,
                            freeQty = freeQty.toDoubleOrNull() ?: 0.0,
                            freeId = selectedFreeItem?.menu_item_id ?: "",
                            costPercent = costPercent.toDoubleOrNull() ?: 0.0,
                            mrpPercent = mrpPercent.toDoubleOrNull() ?: 0.0,
                            isActive = true
                        )
                        if (editingDetail == null) {
                            scope.launch { viewModel.addSchemeDetails(request) }
                        } else {
                            scope.launch { viewModel.updateSchemeDetails(request) }
                        }
                        showAddDialog = false
                        editingDetail = null
                        selectedScheme = null
                        selectedItem = null
                        boxRate = ""
                        itemRate = ""
                        discount = ""
                        freeQty = ""
                        selectedFreeItem = null
                        costPercent = ""
                        mrpPercent = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    editingDetail = null
                    selectedScheme = null
                    selectedItem = null
                    boxRate = ""
                    itemRate = ""
                    discount = ""
                    freeQty = ""
                    selectedFreeItem = null
                    costPercent = ""
                    mrpPercent = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Error dialog
    if (showErrorDialog) {
        SuccessDialogWithButton(
            title = "Error",
            description = errorMessage ?: "An error occurred",
            onClick = {
                showErrorDialog = false
                viewModel.clearMessages()
            }
        )
    }

    // Success dialog
    if (showSuccessDialog) {
        SuccessDialogWithButton(
            title = "Success",
            description = successMessage ?: "Operation completed successfully",
            onClick = {
                showSuccessDialog = false
                viewModel.clearMessages()
            }
        )
    }
}