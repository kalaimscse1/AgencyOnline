package com.resb.agencyonline.ui.screens.settings.inventory

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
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
fun SchemeDetailsAddEditScreen(
    navController: NavHostController,
    detailId: Long = 0L,
    viewModel: SchemeDetailsViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val schemeDetails by viewModel.schemeDetails.collectAsStateWithLifecycle()
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = detailId != 0L

    var editingDetail by remember { mutableStateOf<SchemeDetailsResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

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

    // Focus requesters
    val focusRequesters = remember {
        mapOf(
            "scheme" to FocusRequester(),
            "item" to FocusRequester(),
            "boxRate" to FocusRequester(),
            "itemRate" to FocusRequester(),
            "discount" to FocusRequester(),
            "freeQty" to FocusRequester(),
            "freeItem" to FocusRequester(),
            "costPercent" to FocusRequester(),
            "mrpPercent" to FocusRequester()
        )
    }

    // Dropdown expanded states
    var schemeExpanded by remember { mutableStateOf(false) }
    var itemExpanded by remember { mutableStateOf(false) }
    var freeItemExpanded by remember { mutableStateOf(false) }

    // Validation errors
    var schemeError by remember { mutableStateOf<String?>(null) }
    var itemError by remember { mutableStateOf<String?>(null) }
    var duplicateError by remember { mutableStateOf<String?>(null) }

    // Track initial values for change detection
    val initialSelectedScheme by remember { mutableStateOf(selectedScheme) }
    val initialSelectedItem by remember { mutableStateOf(selectedItem) }
    val initialBoxRate by remember { mutableStateOf(boxRate) }
    val initialItemRate by remember { mutableStateOf(itemRate) }
    val initialDiscount by remember { mutableStateOf(discount) }
    val initialFreeQty by remember { mutableStateOf(freeQty) }
    val initialSelectedFreeItem by remember { mutableStateOf(selectedFreeItem) }
    val initialCostPercent by remember { mutableStateOf(costPercent) }
    val initialMrpPercent by remember { mutableStateOf(mrpPercent) }

    // Check exists function
    suspend fun checkSchemeDetailExists(schemeId: String, itemId: String): Boolean {
        try {
            val result = viewModel.checkSchemeDetailsExists(schemeId, itemId)
            return !result
        } catch (e: Exception) {
            return false
        }
    }

    // Load data for dropdowns
    LaunchedEffect(Unit) {
        viewModel.loadSchemes()
        viewModel.loadMenuItems()
        focusRequesters["scheme"]?.requestFocus()
    }

    // Pre-fill form when editing an existing scheme detail
    LaunchedEffect(schemeDetails, schemes, menuItems, detailId) {
        if (isEdit && detailId != 0L) {
            val found = schemeDetails.find { it.id == detailId }
            if (found != null && editingDetail == null) {
                editingDetail = found
                selectedScheme = schemes.find { it.scheme_id == found.scheme?.scheme_id }
                selectedItem = menuItems.find { it.menu_item_id == found.item?.menu_item_id }
                boxRate = found.boxRate.toString()
                itemRate = found.itemRate.toString()
                discount = found.discount.toString()
                freeQty = found.freeQty.toString()
                selectedFreeItem = menuItems.find { it.menu_item_id == found.freeId }
                costPercent = found.costPercent.toString()
                mrpPercent = found.mrpPercent.toString()
            }
        }
    }

    // Observe error/success messages
    LaunchedEffect(successMessage, errorMessage) {
        if (successMessage != null) {
            if (successMessage!!.contains("successfully")) {
                success = true
            } else {
                failed = true
            }
        } else if (errorMessage != null) {
            failed = true
        }
    }

    // Check for duplicate when scheme or item changes
    LaunchedEffect(selectedScheme, selectedItem) {
        if (!isEdit && selectedScheme != null && selectedItem != null &&
            selectedScheme != initialSelectedScheme && selectedItem != initialSelectedItem) {
            scope.launch {
                val exists = checkSchemeDetailExists(selectedScheme!!.scheme_id, selectedItem!!.menu_item_id)
                duplicateError = if (exists) "Scheme detail already exists for this scheme and item" else null
            }
        } else {
            duplicateError = null
        }
    }

    // Validate form
    fun validate(): String? {
        if (selectedScheme == null) {
            schemeError = "Please select scheme"
            return "scheme"
        } else {
            schemeError = null
        }

        if (selectedItem == null) {
            itemError = "Please select item"
            return "item"
        } else {
            itemError = null
        }

        // Check if duplicate exists
        if (duplicateError != null) {
            return "scheme"
        }

        return null
    }

    // Back handler with confirmation for unsaved changes
    BackHandler {
        if (hasChanges) {
            showBackConfirmation = true
        } else {
            navController.popBackStack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Scheme Detail" else "Add Scheme Detail", color = SurfaceLight) },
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
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Scheme Dropdown
            ExposedDropdownMenuBox(
                expanded = schemeExpanded,
                onExpandedChange = { schemeExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedScheme?.scheme_name ?: "Select Scheme *",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Scheme *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["scheme"]!!)
                        .menuAnchor(),
                    isError = schemeError != null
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
                                hasChanges = true
                            }
                        )
                    }
                }
            }

            // Item Dropdown
            ExposedDropdownMenuBox(
                expanded = itemExpanded,
                onExpandedChange = { itemExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedItem?.menu_item_name ?: "Select Item *",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Item *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["item"]!!)
                        .menuAnchor(),
                    isError = itemError != null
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
                                hasChanges = true
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = boxRate,
                onValueChange = { boxRate = it; hasChanges = true },
                label = { Text("Box Rate") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequesters["boxRate"]!!)
            )
            OutlinedTextField(
                value = itemRate,
                onValueChange = { itemRate = it; hasChanges = true },
                label = { Text("Item Rate") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequesters["itemRate"]!!)
            )
            OutlinedTextField(
                value = discount,
                onValueChange = { discount = it; hasChanges = true },
                label = { Text("Discount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequesters["discount"]!!)
            )
            OutlinedTextField(
                value = freeQty,
                onValueChange = { freeQty = it; hasChanges = true },
                label = { Text("Free Qty") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequesters["freeQty"]!!)
            )

            // Free Item Dropdown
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequesters["freeItem"]!!)
                        .menuAnchor()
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
                                hasChanges = true
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = costPercent,
                onValueChange = { costPercent = it; hasChanges = true },
                label = { Text("Cost %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequesters["costPercent"]!!)
            )
            OutlinedTextField(
                value = mrpPercent,
                onValueChange = { mrpPercent = it; hasChanges = true },
                label = { Text("MRP %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequesters["mrpPercent"]!!)
            )

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showBackConfirmation = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val errorField = validate()
                        if (errorField == null) {
                            val request = SchemeDetailsRequest(
                                id = if (isEdit) detailId else null,
                                schemeId = selectedScheme!!.scheme_id,
                                itemId = selectedItem!!.menu_item_id,
                                boxRate = boxRate.toDoubleOrNull() ?: 0.0,
                                itemRate = itemRate.toDoubleOrNull() ?: 0.0,
                                discount = discount.toDoubleOrNull() ?: 0.0,
                                freeQty = freeQty.toDoubleOrNull() ?: 0.0,
                                freeId = selectedFreeItem?.menu_item_id ?: "",
                                costPercent = costPercent.toDoubleOrNull() ?: 0.0,
                                mrpPercent = mrpPercent.toDoubleOrNull() ?: 0.0,
                                isActive = true
                            )

                            if (isEdit) {
                                viewModel.updateSchemeDetails(request)
                            } else {
                                viewModel.addSchemeDetails(request)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = selectedScheme != null && selectedItem != null && duplicateError == null
                ) {
                    Text(if (isEdit) "Update" else "Save")
                }
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = successMessage.toString(),
                    onClick = {
                        success = false
                        viewModel.loadSchemeDetails(selectedScheme!!.scheme_id)
                        viewModel.loadSchemes()
                        viewModel.loadMenuItems()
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
                    description = errorMessage.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadSchemeDetails(selectedScheme?.scheme_id ?: "")
                        viewModel.loadSchemes()
                        viewModel.loadMenuItems()
                        viewModel.clearMessages()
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