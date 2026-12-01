package com.resb.agencyonline.ui.screens.masters

//noinspection UsingMaterialAndMaterial3Libraries
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.resb.agencyonline.model.TblMenuItemRequest
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.ui.components.BarcodeInputField
import com.resb.agencyonline.ui.components.CameraBarcodeScanner
import com.resb.agencyonline.ui.components.FormTextField
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.master.MenuItemSettingsViewModel
import com.resb.agencyonline.util.MenuCategoryDropdown
import com.resb.agencyonline.util.MenuDropdown
import com.resb.agencyonline.util.StringDropdown
import com.resb.agencyonline.util.SuccessDialogWithButton
import com.resb.agencyonline.util.TaxDropdown
import com.resb.agencyonline.util.UnitDropdown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuItemAddEditScreen(
    viewModel: MenuItemSettingsViewModel = hiltViewModel(),
    navController: NavHostController,
    menuItemId: String = ""
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val menus by viewModel.menus.collectAsStateWithLifecycle()
    val menuCategories by viewModel.menuCategories.collectAsStateWithLifecycle()
    val kitchenCategories by viewModel.kitchenCategories.collectAsStateWithLifecycle()
    val taxes by viewModel.taxes.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val orderBy = viewModel.orderBy.collectAsStateWithLifecycle().value
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val isEdit = menuItemId.isNotBlank()

    var menuItem by remember { mutableStateOf<TblMenuItemResponse?>(null) }
    var success by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var importFileUri by remember { mutableStateOf<Uri?>(null) }
    var importFileName by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importProgress by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    val focusRequesters = remember {
        mapOf(
            "name" to FocusRequester(),
            "nameTamil" to FocusRequester(),
            "mrpRate" to FocusRequester(),
            "rate" to FocusRequester(),
            "acRate" to FocusRequester(),
            "parcelRate" to FocusRequester(),
            "parcelCharge" to FocusRequester(),
            "preparationTime" to FocusRequester(),
            "minStock" to FocusRequester(),
            "orderBy" to FocusRequester(),
            "hsnCode" to FocusRequester(),
            "barcode" to FocusRequester(),
            "weight" to FocusRequester()
        )
    }

    // Form States
    var name by remember { mutableStateOf(menuItem?.menu_item_name ?: "") }
    var nameTamil by remember { mutableStateOf(menuItem?.menu_item_name_tamil ?: "") }
    var menuId by remember { mutableStateOf(menuItem?.menu_id ?: "") }
    var menuItemCatId by remember { mutableStateOf(menuItem?.item_cat_id ?: "") }
    var kitchenCatId by remember { mutableLongStateOf(menuItem?.kitchen_cat_id ?: 1L) }
    var isAvailable by remember { mutableStateOf(menuItem?.is_available ?: "YES") }
    var taxId by remember { mutableStateOf(menuItem?.tax_id ?: "G1") }
    var rate by remember { mutableStateOf(menuItem?.rate?.toString() ?: "") }
    var rateLock by remember { mutableStateOf(menuItem?.rate_lock ?: "YES") }
    var orderByValue by remember { mutableLongStateOf(menuItem?.order_by ?: orderBy.toLongOrNull() ?: 0L) }
    var acRate by remember { mutableStateOf(menuItem?.ac_rate?.toString() ?: "") }
    var parcelRate by remember { mutableStateOf(menuItem?.parcel_rate?.toString() ?: "") }
    var parcelCharge by remember { mutableStateOf(0.0) }
    var preparationTime by remember { mutableStateOf(menuItem?.preparation_time?.toString() ?: "") }
    var isFavourite by remember { mutableStateOf(menuItem?.is_favourite == true) }

    // Inventory fields
    var isInventory by remember { mutableLongStateOf(menuItem?.is_inventory ?: 1L) }
    var hsnCode by remember { mutableStateOf(menuItem?.hsn_code ?: "") }
    var minStock by remember { mutableStateOf(menuItem?.min_stock?.toString() ?: "") }
    var isRaw by remember { mutableStateOf(menuItem?.is_raw ?: "NO") }
    var stockMaintain by remember { mutableStateOf(menuItem?.stock_maintain ?: "NO") }
    var unitId by remember { mutableStateOf(menuItem?.unit_id ?:"U1") }
    var isActive by remember { mutableLongStateOf(menuItem?.is_active ?: 1L) }
    var barcode by remember { mutableStateOf(menuItem?.menu_item_code ?: "") }
    var showProduct by remember { mutableStateOf(menuItem?.show_product == true) }
    var mrpRate by remember { mutableStateOf(menuItem?.mrp_rate?.toString() ?: "") }
    var expiryLock by remember { mutableStateOf(menuItem?.expiry_lock == true) }
    var weight by remember { mutableStateOf(menuItem?.weight?.toString() ?:"") }

    // Validation States
    var nameError by remember { mutableStateOf<String?>(null) }
    var rateError by remember { mutableStateOf<String?>(null) }
    var parcelRateError by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        // Top to bottom validation logic
        if (name.isBlank()) {
            nameError = "Name is required"
            return "name"
        } else nameError = null

        if (rate.isBlank() || rate.toDoubleOrNull() == null) {
            rateError = "Valid Rate is required"
            return "rate"
        } else rateError = null

        return null
    }

    // Load menu item data if editing
    LaunchedEffect(menuItemId, uiState) {
        if (isEdit && menuItemId.isNotBlank()) {
            val state = uiState
            if (state is MenuItemSettingsUiState.Success) {
                val foundMenuItem = state.menuItems.find { it.menu_item_id == menuItemId }
                if (foundMenuItem != null) {
                    menuItem = foundMenuItem
                    name = foundMenuItem.menu_item_name
                    nameTamil = foundMenuItem.menu_item_name_tamil ?: ""
                    menuId = foundMenuItem.menu_id ?: ""
                    menuItemCatId = foundMenuItem.item_cat_id ?: ""
                    kitchenCatId = foundMenuItem.kitchen_cat_id
                    isAvailable = foundMenuItem.is_available ?: "YES"
                    taxId = foundMenuItem.tax_id ?: "G1"
                    rate = foundMenuItem.rate?.toString() ?: ""
                    rateLock = foundMenuItem.rate_lock ?: "YES"
                    orderByValue = foundMenuItem.order_by
                    acRate = foundMenuItem.ac_rate?.toString() ?: ""
                    parcelRate = foundMenuItem.parcel_rate?.toString() ?: ""
                    preparationTime = foundMenuItem.preparation_time?.toString() ?: ""
                    isFavourite = foundMenuItem.is_favourite == true
                    isInventory = foundMenuItem.is_inventory
                    hsnCode = foundMenuItem.hsn_code ?: ""
                    minStock = foundMenuItem.min_stock?.toString() ?: ""
                    isRaw = foundMenuItem.is_raw ?: "NO"
                    stockMaintain = foundMenuItem.stock_maintain ?: "NO"
                    unitId = foundMenuItem.unit_id ?: "U1"
                    isActive = foundMenuItem.is_active
                    barcode = foundMenuItem.menu_item_code ?: ""
                    showProduct = foundMenuItem.show_product == true
                    mrpRate = foundMenuItem.mrp_rate?.toString() ?: ""
                    expiryLock = foundMenuItem.expiry_lock == true
                    weight = foundMenuItem.weight.toString() ?: ""
                }
            }
        }
    }

    // Load dropdown data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadMenuItems()
        focusRequesters["name"]?.requestFocus()
    }

    BackHandler {
        navController.popBackStack()
    }

    LaunchedEffect(successMessage, errorMessage) {
        val sm = successMessage
        val em = errorMessage
        if (sm != null) {
            if (sm.contains("successfully")) {
                success = true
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
                title = { Text(if (isEdit) "Edit Menu Item" else "Add Menu Item", color = SurfaceLight) },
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
            BarcodeInputField(
                value = barcode,
                onValueChange = { barcode = it },
                onBarcodeScanned = { barcode = it },
                onCameraClick = { showScanner = true }
            )

            FormTextField(
                value = name,
                onValueChange = { name = it.uppercase() },
                label = "Name *",
                focusRequester = focusRequesters["name"]!!,
                nextFocusRequester = focusRequesters["nameTamil"],
                isError = nameError != null,
                errorMessage = nameError,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = nameTamil,
                onValueChange = { nameTamil = it },
                label = "Name (Tamil)",
                focusRequester = focusRequesters["nameTamil"]!!,
                nextFocusRequester = focusRequesters["mrpRate"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = mrpRate,
                onValueChange = { mrpRate = it },
                label = "MRP Rate",
                focusRequester = focusRequesters["mrpRate"]!!,
                nextFocusRequester = focusRequesters["rate"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = rate,
                onValueChange = { rate = it },
                label = "Rate *",
                focusRequester = focusRequesters["rate"]!!,
                nextFocusRequester = focusRequesters["hsnCode"],
                isError = rateError != null,
                errorMessage = rateError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = hsnCode,
                onValueChange = { hsnCode = it },
                label = "HSN Code",
                focusRequester = focusRequesters["hsnCode"]!!,
                nextFocusRequester = focusRequesters["minStock"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = minStock,
                onValueChange = { minStock = it },
                label = "Min Stock",
                focusRequester = focusRequesters["minStock"]!!,
                nextFocusRequester = focusRequesters["orderBy"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = orderByValue.toString(),
                onValueChange = { orderByValue = it.toLongOrNull() ?: 0L },
                label = "Order By",
                focusRequester = focusRequesters["orderBy"]!!,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            UnitDropdown(
                menus = units,
                onUnitSelected = { unitId = it.unit_id },
                label = "Select Unit",
                modifier = Modifier.fillMaxWidth(),
                selectedUnit = units.find { it.unit_id == unitId }
            )

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = rateLock,
                onOptionSelected = { rateLock = it },
                label = "Rate Lock",
                modifier = Modifier.fillMaxWidth()
            )

            TaxDropdown(
                taxes = taxes,
                onTaxSelected = { taxId = it.tax_id },
                label = "Select Tax *",
                modifier = Modifier.fillMaxWidth(),
                selectedTax = taxes.find { it.tax_id == taxId }
            )

            MenuDropdown(
                menus = menus,
                onMenuSelected = { menuId = it.menu_id },
                label = "Select Item Group*",
                modifier = Modifier.fillMaxWidth(),
                selectedMenu = menus.find { it.menu_id == menuId }
            )

            MenuCategoryDropdown(
                menus = menuCategories,
                onMenuCategorySelected = { menuItemCatId = it.item_cat_id },
                label = "Select Item Category *",
                modifier = Modifier.fillMaxWidth(),
                selectedMenuCategory = menuCategories.find { it.item_cat_id == menuItemCatId }
            )

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = stockMaintain,
                onOptionSelected = { stockMaintain = it },
                label = "Stock Maintain",
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(checked = showProduct, onCheckedChange = { showProduct = it })
                Spacer(modifier = Modifier.width(8.dp))
                Text("Show Product")
            }

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = isAvailable,
                onOptionSelected = { isAvailable = it },
                label = "Is Available",
                modifier = Modifier.fillMaxWidth()
            )

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = isRaw,
                onOptionSelected = { isRaw = it },
                label = "Is Raw",
                modifier = Modifier.fillMaxWidth()
            )

//            KitchenGroupDropdown(
//                menus = kitchenCategories,
//                selectedKitchenCategory = kitchenCategories.find { it.kitchen_cat_id == kitchenCatId },
//                onKitchenCategorySelected = { kitchenCatId = it.kitchen_cat_id },
//                modifier = Modifier.fillMaxWidth(),
//                label = "Select Kitchen Category"
//            )
//
//            StringDropdown(
//                options = listOf("YES", "NO"),
//                selectedOption = isFavourite.toString(),
//                onOptionSelected = { isFavourite = it == "YES" },
//                label = "Is Favourite",
//                modifier = Modifier.fillMaxWidth()
//            )

            StringDropdown(
                options = listOf("1", "0"),
                selectedOption = isActive.toString(),
                onOptionSelected = { isActive = it.toLongOrNull() ?: 1L },
                label = "Is Active",
                modifier = Modifier.fillMaxWidth()
            )

//            FormTextField(
//                value = acRate,
//                onValueChange = { acRate = it },
//                label = "AC Rate",
//                focusRequester = focusRequesters["acRate"]!!,
//                nextFocusRequester = focusRequesters["parcelRate"],
//                keyboardOptions = KeyboardOptions(
//                    keyboardType = KeyboardType.Decimal,
//                    imeAction = ImeAction.Next
//                ),
//                scrollState = scrollState,
//                scope = scope
//            )
//
//            FormTextField(
//                value = parcelRate,
//                onValueChange = { parcelRate = it },
//                label = "Parcel Rate",
//                focusRequester = focusRequesters["parcelRate"]!!,
//                nextFocusRequester = focusRequesters["parcelCharge"],
//                isError = parcelRateError != null,
//                errorMessage = parcelRateError,
//                keyboardOptions = KeyboardOptions(
//                    keyboardType = KeyboardType.Decimal,
//                    imeAction = ImeAction.Next
//                ),
//                scrollState = scrollState,
//                scope = scope
//            )
//
//            FormTextField(
//                value = parcelCharge.toString(),
//                onValueChange = { parcelCharge = it.toDoubleOrNull() ?: 0.0 },
//                label = "Parcel Charge",
//                focusRequester = focusRequesters["parcelCharge"]!!,
//                nextFocusRequester = focusRequesters["preparationTime"],
//                keyboardOptions = KeyboardOptions(
//                    keyboardType = KeyboardType.Decimal,
//                    imeAction = ImeAction.Next
//                ),
//                scrollState = scrollState,
//                scope = scope
//            )
//
            FormTextField(
                value = weight,
                onValueChange = { weight = it },
                label = "Weight",
                focusRequester = focusRequesters["weight"]!!,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            StringDropdown(
                options = listOf("YES", "NO"),
                selectedOption = expiryLock.toString(),
                onOptionSelected = { expiryLock = it == "YES" },
                label = "Expiry Lock",
                modifier = Modifier.fillMaxWidth()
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
                            val newMenuItem = TblMenuItemRequest(
                                menu_item_id = menuItem?.menu_item_id ?: "",
                                menu_item_name = name,
                                menu_item_name_tamil = nameTamil,
                                item_cat_id = menuItemCatId,
                                rate = rate.toDoubleOrNull() ?: 0.0,
                                ac_rate = acRate.toDoubleOrNull() ?: 0.0,
                                parcel_rate = parcelRate.toDoubleOrNull() ?: 0.0,
                                parcel_charge = parcelCharge,
                                tax_id = taxId,
                                cess_specific = 0.0,
                                kitchen_cat_id = kitchenCatId,
                                stock_maintain = stockMaintain,
                                rate_lock = rateLock,
                                unit_id = unitId,
                                min_stock = minStock.toLongOrNull() ?: 0L,
                                hsn_code = hsnCode,
                                order_by = orderByValue,
                                is_inventory = isInventory,
                                is_raw = isRaw,
                                is_available = isAvailable,
                                menu_item_code = barcode,
                                menu_id = menuId,
                                is_favourite = isFavourite,
                                is_active = isActive,
                                image = "",
                                preparation_time = preparationTime.toLongOrNull() ?: 0L,
                                show_product = showProduct,
                                mrp_rate = mrpRate.toDoubleOrNull() ?: 0.0,
                                expiry_lock = expiryLock,
                                item_specification = menuItem?.menu_item_id ?: "",
                                weight = weight.toDoubleOrNull() ?:0.0,
                                food_cost = 0.0
                            )
                            if (isEdit) {
                                viewModel.updateMenuItem(newMenuItem)
                            } else {
                                viewModel.addMenuItem(newMenuItem)
                            }
                        } else {
                            focusRequesters[errorField]?.requestFocus()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    enabled = name.isNotBlank() && rate.isNotBlank() && menuItemCatId.isNotEmpty() && menuId.isNotEmpty() && taxId.isNotEmpty()
                ) {
                    Text(if (isEdit) "Update" else "Add")
                }
            }

            // Import Excel Button
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Text("Import from Excel")
            }

            if (success) {
                SuccessDialogWithButton(
                    title = "Success",
                    description = successMessage.toString(),
                    onClick = {
                        success = false
                        viewModel.loadMenuItems()
                        viewModel.clearErrorMessage()
                        navController.popBackStack()
                    },
                    onDismiss = { success = false },
                    isError = false
                )
            }

            if (failed == true) {
                SuccessDialogWithButton(
                    title = "Failure",
                    description = errorMessage.toString(),
                    onClick = {
                        failed = false
                        viewModel.loadMenuItems()
                        viewModel.clearErrorMessage()
                    },
                    onDismiss = { failed = false },
                    isError = true
                )
            }
        }
    }

    // Camera Barcode Scanner Dialog
    if (showScanner) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            )
            CameraBarcodeScanner(
                onResult = { barcode = it },
                onClose = { showScanner = false }
            )
        }
    }

    // Import Excel Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                importFileUri = null
                importFileName = ""
                importProgress = false
            },
            title = { Text("Import Menu Items") },
            text = {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("File: $importFileName")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "This will import menu items from the selected Excel file. Please ensure the file has the correct format.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (importProgress) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                if (!importProgress) {
                    TextButton(onClick = {
                        val uri = importFileUri
                        if (uri != null) {
                            importProgress = true
                            importExcelFile(uri, context, viewModel, scope) {
                                importProgress = false
                            }
                        }
                    }) {
                        Text("Import", color = PrimaryGreen)
                    }
                }
            },
            dismissButton = {
                if (!importProgress) {
                    TextButton(onClick = { showImportDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

// Helper function to import Excel file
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