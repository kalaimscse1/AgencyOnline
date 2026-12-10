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
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.model.MenuCategoryRequest
import com.resb.agencyonline.model.TblUnit
import com.resb.agencyonline.model.TblInvItemCategoryGroup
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
import com.resb.agencyonline.util.TblInvItemCategoryGroupDropdown
import com.resb.agencyonline.util.UnitDropdown
import androidx.compose.material.icons.filled.Add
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
    val itemCategoryGroups by viewModel.itemCategoryGroups.collectAsStateWithLifecycle()
    val kitchenCategories by viewModel.kitchenCategories.collectAsStateWithLifecycle()
    val taxes by viewModel.taxes.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val orderBy = viewModel.orderBy.collectAsStateWithLifecycle().value
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()
    val unitAddSuccess by viewModel.unitAddSuccess.collectAsStateWithLifecycle()
    val menuAddSuccess by viewModel.menuAddSuccess.collectAsStateWithLifecycle()
    val menuCategoryAddSuccess by viewModel.menuCategoryAddSuccess.collectAsStateWithLifecycle()
    val itemCategoryGroupAddSuccess by viewModel.itemCategoryGroupAddSuccess.collectAsStateWithLifecycle()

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
            "weight" to FocusRequester(),
            "itemSpecification" to FocusRequester(),
            "unitName" to FocusRequester(),
            "unitFullname" to FocusRequester(),
            "unitTamilText" to FocusRequester(),
            "unitOrder" to FocusRequester(),
            "menuName" to FocusRequester(),
            "menuFullname" to FocusRequester(),
            "menuTamilText" to FocusRequester(),
            "menuOrder" to FocusRequester(),
            "menuCategoryName" to FocusRequester(),
            "menuCategoryFullname" to FocusRequester(),
            "menuCategoryTamilText" to FocusRequester(),
            "menuCategoryOrder" to FocusRequester(),
            "itemCatGroupName" to FocusRequester(),
            "itemCatGroupFullname" to FocusRequester(),
            "itemCatGroupTamilText" to FocusRequester(),
            "itemCatGroupOrder" to FocusRequester(),
            "purchaseRate" to FocusRequester(),
            "discount" to FocusRequester(),
            "location" to FocusRequester()
        )
    }

    // Form States
    var name by remember { mutableStateOf(menuItem?.menu_item_name ?: "") }
    var nameTamil by remember { mutableStateOf(menuItem?.menu_item_name_tamil ?: "") }
    var menuId by remember { mutableStateOf(menuItem?.menu_id ?: "") }
    var menuItemCatId by remember { mutableStateOf(menuItem?.item_cat_id ?: "") }
    var itemCatGroupId by remember { mutableStateOf(menuItem?.item_cat_group?.item_cat_group_id ?: "") }
    var kitchenCatId by remember { mutableLongStateOf(menuItem?.kitchen_cat_id ?: 1L) }
    var isAvailable by remember { mutableStateOf(menuItem?.is_available ?: "YES") }
    var taxId by remember { mutableStateOf(menuItem?.tax_id ?: "G1") }
    var rate by remember { mutableStateOf(menuItem?.rate?.toString() ?: "") }
    var purchaseRate by remember { mutableStateOf(menuItem?.purchase_rate?.toString() ?:"") }
    var rateLock by remember { mutableStateOf(menuItem?.rate_lock ?: "NO") }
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
    var stockMaintain by remember { mutableStateOf(menuItem?.stock_maintain ?: "YES") }
    var unitId by remember { mutableStateOf(menuItem?.unit_id ?:"U1") }
    var isActive by remember { mutableLongStateOf(menuItem?.is_active ?: 1L) }
    var barcode by remember { mutableStateOf(menuItem?.menu_item_code ?: "") }
    var showProduct by remember { mutableStateOf(menuItem?.show_product == true) }
    var mrpRate by remember { mutableStateOf(menuItem?.mrp_rate?.toString() ?: "") }
    var expiryLock by remember { mutableStateOf(menuItem?.expiry_lock == true) }
    var weight by remember { mutableStateOf(menuItem?.weight?.toString() ?:"") }
    var discount by remember{ mutableStateOf(menuItem?.discount ?:"")}
    var location by remember { mutableStateOf(menuItem?.location ?:"") }
    var itemSpecification by remember { mutableStateOf(menuItem?.item_specification ?:"") }

    // Validation States
    var nameError by remember { mutableStateOf<String?>(null) }
    var rateError by remember { mutableStateOf<String?>(null) }
    var parcelRateError by remember { mutableStateOf<String?>(null) }
    var nameExistsError by remember { mutableStateOf<String?>(null) }

    // State for Add New Unit dialog
    var showAddUnitDialog by remember { mutableStateOf(false) }
    var newUnitName by remember { mutableStateOf("") }
    var newUnitFullname by remember { mutableStateOf("") }
    var newUnitTamilText by remember { mutableStateOf("") }
    var newUnitOrder by remember { mutableStateOf("") }
    var newUnitNameError by remember { mutableStateOf<String?>(null) }
    var pendingUnitNameToSelect by remember { mutableStateOf<String?>(null) }

    // State for Add New Menu dialog
    var showAddMenuDialog by remember { mutableStateOf(false) }
    var newMenuName by remember { mutableStateOf("") }
    var newMenuFullname by remember { mutableStateOf("") }
    var newMenuTamilText by remember { mutableStateOf("") }
    var newMenuOrder by remember { mutableStateOf("") }
    var newMenuNameError by remember { mutableStateOf<String?>(null) }
    var pendingMenuNameToSelect by remember { mutableStateOf<String?>(null) }

    // State for Add New Menu Category dialog
    var showAddMenuCategoryDialog by remember { mutableStateOf(false) }
    var newMenuCategoryName by remember { mutableStateOf("") }
    var newMenuCategoryFullname by remember { mutableStateOf("") }
    var newMenuCategoryTamilText by remember { mutableStateOf("") }
    var newMenuCategoryOrder by remember { mutableStateOf("") }
    var newMenuCategoryNameError by remember { mutableStateOf<String?>(null) }
    var pendingMenuCategoryNameToSelect by remember { mutableStateOf<String?>(null) }

    // State for Add New Item Category Group dialog
    var showAddItemCategoryGroupDialog by remember { mutableStateOf(false) }
    var newItemCatGroupName by remember { mutableStateOf("") }
    var newItemCatGroupFullname by remember { mutableStateOf("") }
    var newItemCatGroupTamilText by remember { mutableStateOf("") }
    var newItemCatGroupOrder by remember { mutableStateOf("") }
    var newItemCatGroupNameError by remember { mutableStateOf<String?>(null) }
    var pendingItemCatGroupNameToSelect by remember { mutableStateOf<String?>(null) }

    // Track if user has made any changes
    val initialName by remember { mutableStateOf(menuItem?.menu_item_name ?: "") }
    var hasChanges by remember { mutableStateOf(false) }
    var showBackConfirmation by remember { mutableStateOf(false) }

    fun checkNameExists(inputName: String) {
        if (inputName.isNotBlank() && inputName != initialName) {
            scope.launch {
                val result = viewModel.checkMenuItemExists(inputName)
                nameExistsError = if (!result) {
                    "Menu item name already exists"
                } else {
                    null
                }
            }
        } else {
            nameExistsError = null
        }
    }

    fun validate(): String? {
        // Top to bottom validation logic
        if (name.isBlank()) {
            nameError = "Name is required"
            return "name"
        } else nameError = null

        // Check if name already exists
        if (nameExistsError != null) {
            return "name"
        }

        return null
    }

    // Validate and add new Unit
    fun validateAndAddUnit(): Boolean {
        if (newUnitName.isBlank()) {
            newUnitNameError = "Unit Name is required"
            return false
        } else {
            newUnitNameError = null
        }
        return true
    }

    fun addNewUnit() {
        if (validateAndAddUnit()) {
            val unitNameToAdd = newUnitName
            val newUnit = TblUnit(
                unit_id = "", // Will be set by repository
                unit_name = newUnitName,
                fullname = newUnitFullname,
                first_unit = 0L,
                second_unit = 0L,
                conversion = 1L,
                tamil_text = newUnitTamilText,
                order_by = newUnitOrder.toLongOrNull() ?: 0L,
                is_active = 1L
            )
            viewModel.addUnit(newUnit)
            pendingUnitNameToSelect = unitNameToAdd
            showAddUnitDialog = false
            newUnitName = ""
            newUnitFullname = ""
            newUnitTamilText = ""
            newUnitOrder = ""
        }
    }

    // Validate and add new Menu
    fun validateAndAddMenu(): Boolean {
        if (newMenuName.isBlank()) {
            newMenuNameError = "Menu Name is required"
            return false
        } else {
            newMenuNameError = null
        }
        return true
    }

    fun addNewMenu() {
        if (validateAndAddMenu()) {
            val menuNameToAdd = newMenuName
            val newMenu = Menu(
                menu_id = "", // Will be set by repository
                menu_name = newMenuName,
                order_by = newMenuOrder,
                start_time = 0f,
                end_time = 0f,
                is_active = true,
                fullname = newMenuFullname,
                tamil_text = newMenuTamilText,
                group_by = ""
            )
            viewModel.addMenu(newMenu)
            pendingMenuNameToSelect = menuNameToAdd
            showAddMenuDialog = false
            newMenuName = ""
            newMenuFullname = ""
            newMenuTamilText = ""
            newMenuOrder = ""
        }
    }

    // Validate and add new Menu Category
    fun validateAndAddMenuCategory(): Boolean {
        if (newMenuCategoryName.isBlank()) {
            newMenuCategoryNameError = "Category Name is required"
            return false
        } else {
            newMenuCategoryNameError = null
        }
        return true
    }

    fun addNewMenuCategory() {
        if (validateAndAddMenuCategory()) {
            val categoryNameToAdd = newMenuCategoryName
            val newCategory = MenuCategoryRequest(
                item_cat_id = "", // Will be set by repository
                item_cat_name = newMenuCategoryName,
                order_by = newMenuCategoryOrder,
                fullname = newMenuCategoryFullname,
                tamil_text = newMenuCategoryTamilText,
                item_cat_group_id = itemCatGroupId, // Default group
                is_active = true
            )
            viewModel.addMenuCategory(newCategory)
            pendingMenuCategoryNameToSelect = categoryNameToAdd
            showAddMenuCategoryDialog = false
            newMenuCategoryName = ""
            newMenuCategoryFullname = ""
            newMenuCategoryTamilText = ""
            newMenuCategoryOrder = ""
        }
    }

    // Validate and add new Item Category Group
    fun validateAndAddItemCategoryGroup(): Boolean {
        if (newItemCatGroupName.isBlank()) {
            newItemCatGroupNameError = "Category Group Name is required"
            return false
        } else {
            newItemCatGroupNameError = null
        }
        return true
    }

    fun addNewItemCategoryGroup() {
        if (validateAndAddItemCategoryGroup()) {
            val groupNameToAdd = newItemCatGroupName
            val newGroup = TblInvItemCategoryGroup(
                item_cat_group_id = "", // Will be set by repository
                item_cat_group_name = newItemCatGroupName,
                order_by = newItemCatGroupOrder.toLongOrNull() ?: 0L,
                fullname = newItemCatGroupFullname,
                tamil_text = newItemCatGroupTamilText,
                is_active = true
            )
            viewModel.addItemCategoryGroup(newGroup)
            pendingItemCatGroupNameToSelect = groupNameToAdd
            showAddItemCategoryGroupDialog = false
            newItemCatGroupName = ""
            newItemCatGroupFullname = ""
            newItemCatGroupTamilText = ""
            newItemCatGroupOrder = ""
        }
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
                    itemSpecification = foundMenuItem.item_specification
                    purchaseRate = foundMenuItem.purchase_rate.toString()
                    discount = foundMenuItem.discount
                    location = foundMenuItem.location
                }
            }
        }
    }

    // Load dropdown data when screen opens
    LaunchedEffect(Unit) {
        viewModel.loadMenuItems()
        focusRequesters["name"]?.requestFocus()
    }

    LaunchedEffect(unitAddSuccess) {
        if (unitAddSuccess) {
            viewModel.resetUnitAddSuccess()
        }
    }

    LaunchedEffect(menuAddSuccess) {
        if (menuAddSuccess) {
            viewModel.resetMenuAddSuccess()
        }
    }

    LaunchedEffect(menuCategoryAddSuccess) {
        if (menuCategoryAddSuccess) {
            viewModel.resetMenuCategoryAddSuccess()
        }
    }

    LaunchedEffect(itemCategoryGroupAddSuccess) {
        if (itemCategoryGroupAddSuccess) {
            viewModel.resetItemCategoryGroupAddSuccess()
        }
    }

    // Auto-select newly added unit when list refreshes
    LaunchedEffect(units, pendingUnitNameToSelect) {
        if (pendingUnitNameToSelect != null && units.isNotEmpty()) {
            val newUnit = units.find { it.unit_name == pendingUnitNameToSelect }
            if (newUnit != null) {
                unitId = newUnit.unit_id
                hasChanges = true
                pendingUnitNameToSelect = null
            }
        }
    }

    // Auto-select newly added menu when list refreshes
    LaunchedEffect(menus, pendingMenuNameToSelect) {
        if (pendingMenuNameToSelect != null && menus.isNotEmpty()) {
            val newMenu = menus.find { it.menu_name == pendingMenuNameToSelect }
            if (newMenu != null) {
                menuId = newMenu.menu_id
                hasChanges = true
                pendingMenuNameToSelect = null
            }
        }
    }

    // Auto-select newly added menu category when list refreshes
    LaunchedEffect(menuCategories, pendingMenuCategoryNameToSelect) {
        if (pendingMenuCategoryNameToSelect != null && menuCategories.isNotEmpty()) {
            val newCategory = menuCategories.find { it.item_cat_name == pendingMenuCategoryNameToSelect }
            if (newCategory != null) {
                menuItemCatId = newCategory.item_cat_id
                hasChanges = true
                pendingMenuCategoryNameToSelect = null
            }
        }
    }

    // Auto-select newly added item category group when list refreshes
    LaunchedEffect(itemCategoryGroups, pendingItemCatGroupNameToSelect) {
        if (pendingItemCatGroupNameToSelect != null && itemCategoryGroups.isNotEmpty()) {
            val newGroup = itemCategoryGroups.find { it.item_cat_group_name == pendingItemCatGroupNameToSelect }
            if (newGroup != null) {
                itemCatGroupId = newGroup.item_cat_group_id
                hasChanges = true
                pendingItemCatGroupNameToSelect = null
            }
        }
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
                title = { Text(if (isEdit) "Edit Item" else "Add Item", color = SurfaceLight) },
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
            BarcodeInputField(
                value = barcode,
                onValueChange = { barcode = it },
                onBarcodeScanned = { barcode = it },
                onCameraClick = { showScanner = true }
            )

            FormTextField(
                value = name,
                onValueChange = { newName ->
                    name = newName
                    itemSpecification = newName
                    checkNameExists(newName)
                    hasChanges = true
                },
                label = "Name *",
                focusRequester = focusRequesters["name"]!!,
                nextFocusRequester = focusRequesters["itemSpecification"],
                isError = nameError != null || nameExistsError != null,
                errorMessage = nameError ?: nameExistsError,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = itemSpecification,
                onValueChange = { itemSpecification = it },
                label = "Item Specification",
                focusRequester = focusRequesters["itemSpecification"]!!,
                nextFocusRequester = focusRequesters["nameTamil"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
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
                nextFocusRequester = focusRequesters["purchaseRate"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = purchaseRate,
                onValueChange = { purchaseRate = it },
                label = "Purchase Rate",
                focusRequester = focusRequesters["purchaseRate"]!!,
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
                label = "Rate",
                focusRequester = focusRequesters["rate"]!!,
                nextFocusRequester = focusRequesters["hsnCode"],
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
                nextFocusRequester = focusRequesters["weight"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            UnitDropdown(
                menus = units,
                onUnitSelected = { unitId = it.unit_id; hasChanges = true },
                label = "Select Unit",
                modifier = Modifier.fillMaxWidth(),
                selectedUnit = units.find { it.unit_id == unitId },
                trailingIcon = {
                    IconButton(onClick = { showAddUnitDialog = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Unit",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            StringDropdown(
                options = listOf("NO", "YES"),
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
                onMenuSelected = { menuId = it.menu_id; hasChanges = true },
                label = "Select Item Group*",
                modifier = Modifier.fillMaxWidth(),
                selectedMenu = menus.find { it.menu_id == menuId },
                trailingIcon = {
                    IconButton(onClick = { showAddMenuDialog = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Menu",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )



            MenuCategoryDropdown(
                menus = menuCategories,
                onMenuCategorySelected = { menuItemCatId = it.item_cat_id; hasChanges = true },
                label = "Select Item Category *",
                modifier = Modifier.fillMaxWidth(),
                selectedMenuCategory = menuCategories.find { it.item_cat_id == menuItemCatId },
                trailingIcon = {
                    IconButton(onClick = { showAddMenuCategoryDialog = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Menu Category",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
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
            StringDropdown(
                options = listOf("1", "0"),
                selectedOption = isActive.toString(),
                onOptionSelected = { isActive = it.toLongOrNull() ?: 1L },
                label = "Is Active",
                modifier = Modifier.fillMaxWidth()
            )

            FormTextField(
                value = weight,
                onValueChange = { weight = it },
                label = "Weight",
                focusRequester = focusRequesters["weight"]!!,
                nextFocusRequester = focusRequesters["discount"],
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = discount,
                onValueChange = { discount = it },
                label = "Discount",
                focusRequester = focusRequesters["discount"]!!,
                nextFocusRequester = focusRequesters["location"],
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                onImeAction = { focusManager.clearFocus() },
                scrollState = scrollState,
                scope = scope
            )

            FormTextField(
                value = location,
                onValueChange = { location = it },
                label = "Location",
                focusRequester = focusRequesters["location"]!!,
                keyboardOptions = KeyboardOptions(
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
                                item_specification = itemSpecification,
                                weight = weight.toDoubleOrNull() ?:0.0,
                                food_cost = 0.0,
                                purchase_rate = purchaseRate.toDoubleOrNull() ?: 0.0,
                                discount = discount,
                                location = location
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
                    enabled = name.isNotBlank() && menuItemCatId.isNotEmpty() && menuId.isNotEmpty() && taxId.isNotEmpty() && nameExistsError == null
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

            // Add New Unit Dialog
            if (showAddUnitDialog) {
                AlertDialog(
                    onDismissRequest = { showAddUnitDialog = false },
                    title = { Text("Add New Unit") },
                    text = {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            FormTextField(
                                value = newUnitName,
                                onValueChange = { newUnitName = it; newUnitFullname = it; newUnitNameError = null },
                                label = "Unit Name *",
                                focusRequester = focusRequesters["unitName"]!!,
                                nextFocusRequester = focusRequesters["unitFullname"],
                                isError = newUnitNameError != null,
                                errorMessage = newUnitNameError,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newUnitFullname,
                                onValueChange = { newUnitFullname = it },
                                label = "Full Name",
                                focusRequester = focusRequesters["unitFullname"]!!,
                                nextFocusRequester = focusRequesters["unitTamilText"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newUnitTamilText,
                                onValueChange = { newUnitTamilText = it },
                                label = "Tamil Text",
                                focusRequester = focusRequesters["unitTamilText"]!!,
                                nextFocusRequester = focusRequesters["unitOrder"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newUnitOrder,
                                onValueChange = { newUnitOrder = it },
                                label = "Order",
                                focusRequester = focusRequesters["unitOrder"]!!,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Number),
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { addNewUnit() }) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddUnitDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Add New Menu Dialog
            if (showAddMenuDialog) {
                AlertDialog(
                    onDismissRequest = { showAddMenuDialog = false },
                    title = { Text("Add New Menu") },
                    text = {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            FormTextField(
                                value = newMenuName,
                                onValueChange = { newMenuName = it; newMenuFullname = it; newMenuNameError = null },
                                label = "Menu Name *",
                                focusRequester = focusRequesters["menuName"]!!,
                                nextFocusRequester = focusRequesters["menuFullname"],
                                isError = newMenuNameError != null,
                                errorMessage = newMenuNameError,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newMenuFullname,
                                onValueChange = { newMenuFullname = it },
                                label = "Full Name",
                                focusRequester = focusRequesters["menuFullname"]!!,
                                nextFocusRequester = focusRequesters["menuTamilText"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newMenuTamilText,
                                onValueChange = { newMenuTamilText = it },
                                label = "Tamil Text",
                                focusRequester = focusRequesters["menuTamilText"]!!,
                                nextFocusRequester = focusRequesters["menuOrder"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newMenuOrder,
                                onValueChange = { newMenuOrder = it },
                                label = "Order",
                                focusRequester = focusRequesters["menuOrder"]!!,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Number),
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { addNewMenu() }) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddMenuDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Add New Menu Category Dialog
            if (showAddMenuCategoryDialog) {
                AlertDialog(
                    onDismissRequest = { showAddMenuCategoryDialog = false },
                    title = { Text("Add New Menu Category") },
                    text = {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            FormTextField(
                                value = newMenuCategoryName,
                                onValueChange = { newMenuCategoryName = it; newMenuCategoryFullname = it; newMenuCategoryNameError = null },
                                label = "Category Name *",
                                focusRequester = focusRequesters["menuCategoryName"]!!,
                                nextFocusRequester = focusRequesters["menuCategoryFullname"],
                                isError = newMenuCategoryNameError != null,
                                errorMessage = newMenuCategoryNameError,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newMenuCategoryFullname,
                                onValueChange = { newMenuCategoryFullname = it },
                                label = "Full Name",
                                focusRequester = focusRequesters["menuCategoryFullname"]!!,
                                nextFocusRequester = focusRequesters["menuCategoryTamilText"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newMenuCategoryTamilText,
                                onValueChange = { newMenuCategoryTamilText = it },
                                label = "Tamil Text",
                                focusRequester = focusRequesters["menuCategoryTamilText"]!!,
                                nextFocusRequester = focusRequesters["menuCategoryOrder"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newMenuCategoryOrder,
                                onValueChange = { newMenuCategoryOrder = it },
                                label = "Order",
                                focusRequester = focusRequesters["menuCategoryOrder"]!!,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Number),
                            )
                            Spacer(Modifier.height(8.dp))
                            TblInvItemCategoryGroupDropdown(
                                menus = itemCategoryGroups,
                                selectedMenuCategory = itemCategoryGroups.find { it.item_cat_group_id == itemCatGroupId },
                                onMenuCategorySelected = { itemCatGroupId = it.item_cat_group_id; hasChanges = true },
                                modifier = Modifier.fillMaxWidth(),
                                label = "Select Item Category Group *",
                                trailingIcon = {
                                    IconButton(onClick = { showAddItemCategoryGroupDialog = true }) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Add Category Group",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { addNewMenuCategory() }) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddMenuCategoryDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Add New Item Category Group Dialog
            if (showAddItemCategoryGroupDialog) {
                AlertDialog(
                    onDismissRequest = { showAddItemCategoryGroupDialog = false },
                    title = { Text("Add New Item Category Group") },
                    text = {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            FormTextField(
                                value = newItemCatGroupName,
                                onValueChange = { newItemCatGroupName = it; newItemCatGroupFullname = it; newItemCatGroupNameError = null },
                                label = "Category Group Name *",
                                focusRequester = focusRequesters["itemCatGroupName"]!!,
                                nextFocusRequester = focusRequesters["itemCatGroupFullname"],
                                isError = newItemCatGroupNameError != null,
                                errorMessage = newItemCatGroupNameError,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newItemCatGroupFullname,
                                onValueChange = { newItemCatGroupFullname = it },
                                label = "Full Name",
                                focusRequester = focusRequesters["itemCatGroupFullname"]!!,
                                nextFocusRequester = focusRequesters["itemCatGroupTamilText"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newItemCatGroupTamilText,
                                onValueChange = { newItemCatGroupTamilText = it },
                                label = "Tamil Text",
                                focusRequester = focusRequesters["itemCatGroupTamilText"]!!,
                                nextFocusRequester = focusRequesters["itemCatGroupOrder"],
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(8.dp))
                            FormTextField(
                                value = newItemCatGroupOrder,
                                onValueChange = { newItemCatGroupOrder = it },
                                label = "Order",
                                focusRequester = focusRequesters["itemCatGroupOrder"]!!,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Number),
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { addNewItemCategoryGroup() }) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddItemCategoryGroupDialog = false }) {
                            Text("Cancel")
                        }
                    }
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

}

