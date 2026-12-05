package com.resb.agencyonline.ui.viewModel.master

import android.annotation.SuppressLint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.model.MenuCategoryRequest
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.Tax
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.model.TblMenuItemRequest
import com.resb.agencyonline.model.TblUnit
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.master.*
import com.resb.agencyonline.ui.repository.master.ItemCategoryGroupRepository
import com.resb.agencyonline.ui.repository.settings.UnitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.ui.screens.masters.MenuItemSettingsUiState
import com.resb.agencyonline.util.CurrencySettings
import okhttp3.MultipartBody

@HiltViewModel
class MenuItemSettingsViewModel @Inject constructor(
    private val menuItemRepository: MenuItemRepository,
    private val menuRepository: MenuRepository,
    private val menuCategoryRepository: MenuCategoryRepository,
    private val taxRepository: TaxRepository,
    private val unitRepository: UnitRepository,
    private val itemCategoryGroupRepository: ItemCategoryGroupRepository,
    private val sessionManager: SessionManager,
//    private val printerHelper: PrinterHelper,
) : ViewModel() {

    // UI state
    private val _uiState = MutableStateFlow<MenuItemSettingsUiState>(MenuItemSettingsUiState.Loading)
    val uiState: StateFlow<MenuItemSettingsUiState> = _uiState.asStateFlow()

    // Master data
    private val _menus = MutableStateFlow<List<Menu>>(emptyList())
    val menus: StateFlow<List<Menu>> = _menus.asStateFlow()

    private val _menuCategories = MutableStateFlow<List<MenuCategoryResponse>>(emptyList())
    val menuCategories: StateFlow<List<MenuCategoryResponse>> = _menuCategories.asStateFlow()

    private val _kitchenCategories = MutableStateFlow<List<KitchenCategory>>(emptyList())
    val kitchenCategories: StateFlow<List<KitchenCategory>> = _kitchenCategories.asStateFlow()

    private val _taxes = MutableStateFlow<List<Tax>>(emptyList())
    val taxes: StateFlow<List<Tax>> = _taxes.asStateFlow()

    private val _units = MutableStateFlow<List<TblUnit>>(emptyList())
    val units: StateFlow<List<TblUnit>> = _units.asStateFlow()

    private val _itemCategoryGroups = MutableStateFlow<List<TblInvItemCategoryGroup>>(emptyList())
    val itemCategoryGroups: StateFlow<List<TblInvItemCategoryGroup>> = _itemCategoryGroups.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Separate states for Unit, Menu, MenuCategory addition to avoid triggering success dialog in MenuItemAddEditScreen
    private val _unitAddSuccess = MutableStateFlow<Boolean>(false)
    val unitAddSuccess: StateFlow<Boolean> = _unitAddSuccess.asStateFlow()

    private val _menuAddSuccess = MutableStateFlow<Boolean>(false)
    val menuAddSuccess: StateFlow<Boolean> = _menuAddSuccess.asStateFlow()

    private val _menuCategoryAddSuccess = MutableStateFlow<Boolean>(false)
    val menuCategoryAddSuccess: StateFlow<Boolean> = _menuCategoryAddSuccess.asStateFlow()

    // Separate state for ItemCategoryGroup addition
    private val _itemCategoryGroupAddSuccess = MutableStateFlow<Boolean>(false)
    val itemCategoryGroupAddSuccess: StateFlow<Boolean> = _itemCategoryGroupAddSuccess.asStateFlow()

    // ✅ Separate state for all items and filtered items
    private val _menuItems = MutableStateFlow<List<TblMenuItemResponse>>(emptyList())
    val menuItems: StateFlow<List<TblMenuItemResponse>> = _menuItems.asStateFlow()

    private val _orderBy = MutableStateFlow<String>("")
    val orderBy: StateFlow<String> = _orderBy.asStateFlow()

    private val _filteredMenuItems = MutableStateFlow<List<TblMenuItemResponse>>(emptyList())
    val filteredMenuItems: StateFlow<List<TblMenuItemResponse>> = _filteredMenuItems.asStateFlow()

    init {
        CurrencySettings.update(
            symbol = sessionManager.getRestaurantProfile()?.currency ?: "",
            decimals = sessionManager.getRestaurantProfile()?.decimal_point?.toInt() ?: 2
        )
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // ✅ Improved search using full list reference
    fun searchMenuItems(query: String) {
        val allItems = _menuItems.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.menu_item_name.contains(query, ignoreCase = true)
                        || it.menu_item_name_tamil.contains(query, ignoreCase = true)
            }
        }
        _filteredMenuItems.value = filtered
    }

    // ✅ Load all menu items and supporting data
    fun loadMenuItems() {
        viewModelScope.launch {
            try {
                _uiState.value = MenuItemSettingsUiState.Loading

                // Run all API calls concurrently
                val menusDeferred = async { menuRepository.getAllMenus() }
                val menuCategoriesDeferred = async { menuCategoryRepository.getAllCategories() }
                val taxesDeferred = async { taxRepository.getAllTaxes() }
                val kitchenCategoriesDeferred = async { menuCategoryRepository.getAllKitchenCategories() }
                val unitsDeferred = async { menuCategoryRepository.getAllUnits() }
                val itemCategoryGroupsDeferred = async { menuCategoryRepository.getItemCategoryByIsActive() }

                // Await results
                val menus = menusDeferred.await()
                val menuCategories = menuCategoriesDeferred.await()
                val taxes = taxesDeferred.await()
                val kitchenCategories = kitchenCategoriesDeferred.await()
                val units = unitsDeferred.await()
                val itemCategoryGroups = itemCategoryGroupsDeferred.await()

                // Update master data
                _menus.value = menus
                _menuCategories.value = menuCategories
                _taxes.value = taxes
                _kitchenCategories.value = kitchenCategories
                _units.value = units
                _itemCategoryGroups.value = itemCategoryGroups

                // Collect menu items last
                menuItemRepository.getAllMenuItems().collect { items ->

                    _menuItems.value = items.sortedBy { item-> item.menu_item_name }
                    _filteredMenuItems.value = items.sortedBy { item-> item.menu_item_name } // Default view = all items
                    _uiState.value = MenuItemSettingsUiState.Success(items.sortedBy { item-> item.menu_item_name })
                }

            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.value = MenuItemSettingsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // ✅ Add item
    fun addMenuItem(menuItem: TblMenuItemRequest) {
        viewModelScope.launch {
            try {
                // Check if menu item already exists in this menu
                val checkResponse: ApiResponse<Boolean> = menuItemRepository.checkMenuItemExists(
                    menuItem.menu_item_name
                )
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextcode = menuItemRepository.getNextMenuItemCode()
                    val itemToInsert = menuItem.copy(
                        menu_item_id = menuItem.menu_item_id.ifBlank { nextcode }
                    )
                    menuItemRepository.insertMenuItem(itemToInsert)
                    _successMessage.value = "Item added successfully"
                    loadMenuItems()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Menu item already exists in this menu"
                }
            } catch (e: Exception) {
                _uiState.value =
                    MenuItemSettingsUiState.Error(e.message ?: "Failed to add menu item")
            }
        }
    }

    // ✅ Update item
    fun updateMenuItem(menuItem: TblMenuItemRequest) {
        viewModelScope.launch {
            try {

                    // Does not exist, proceed with update
                    menuItemRepository.updateMenuItem(menuItem)
                    _successMessage.value = "Item modified successfully"
                    loadMenuItems()
            } catch (e: Exception) {
                _uiState.value =
                    MenuItemSettingsUiState.Error(e.message ?: "Failed to modify menu item")
            }
        }
    }

    fun getOrderBy() {
        viewModelScope.launch {
            try {
                val response = menuItemRepository.getOrderBy()
                _orderBy.value = response["order_by"].toString()
            } catch (e: Exception) {
                _uiState.value = MenuItemSettingsUiState.Error(e.message ?: "Failed to getOrderBy")
            }
        }
    }
    // ✅ Delete item
    fun deleteMenuItem(menuItemId: String) {
        viewModelScope.launch {
            try {
                if (sessionManager.getInventorySetting()?.batch==true){
                    val response = menuItemRepository.deleteMenuItem(menuItemId)
                    when (response.code()) {
                        in 200..299 -> {
                            loadMenuItems()
                            _successMessage.value = "Item deleted successfully"
                        }
                        else -> {
                            _errorMessage.value = response.errorBody()?.string()
                        }
                    }
                }
                else{
                    val response = menuItemRepository.deleteMenuItemForBatch(menuItemId)
                    if (response.isSuccessful)
                    {
                        loadMenuItems()
                        _successMessage.value = "Item deleted successfully"
                    }else{
                        _errorMessage.value = response.errorBody()?.string()
                    }
                }

            } catch (e: Exception) {
                _uiState.value =
                    MenuItemSettingsUiState.Error(e.message ?: "Failed to delete Item")
            }
        }
    }

    fun importMenuItems(file: MultipartBody.Part) {
        viewModelScope.launch {
            try {
                _uiState.value = MenuItemSettingsUiState.Loading
                val result = menuItemRepository.importMenuItems(file)
                _successMessage.value = result
                loadMenuItems()
            } catch (e: Exception) {
                _uiState.value = MenuItemSettingsUiState.Error(e.message ?: "Failed to import menu items")
            }
        }
    }
//    @SuppressLint("DefaultLocale")
//    fun printMenuItems(menuItems:List<TblMenuItemResponse>, paperWidth:Int) {
//        viewModelScope.launch {
//            try {
//                val data = menuItemRepository.printMenuItemsReport(menuItems, paperWidth)
//                val ip = orderRepository.getIpAddress("COUNTER")
//                printerHelper.printViaTcp(ip, data=data.body()?.bytes()!!){
//                    success, message ->
//                    if (!success) {
//                        Timber.e("Print failed: $message")
//                    }
//                }
//            } catch (e: Exception) {
//                _uiState.value =
//                    MenuItemSettingsUiState.Error(e.message ?: "Failed to print menu items")
//            }
//        }
//    // Real-time check if menu item name exists
    suspend fun
        checkMenuItemExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = menuItemRepository.checkMenuItemExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

    // Add new Unit
    fun addUnit(unit: TblUnit) {
        viewModelScope.launch {
            try {
                val response = unitRepository.createUnit(unit)
                if (response != null) {
                    _unitAddSuccess.value = true
                    loadMenuItems() // Reload to get updated units list
                } else {
                    _errorMessage.value = "Failed to add Unit"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add Unit"
            }
        }
    }

    fun resetUnitAddSuccess() {
        _unitAddSuccess.value = false
    }

    // Add new Menu
    fun addMenu(menu: Menu) {
        viewModelScope.launch {
            try {
                val response = menuRepository.insertMenu(menu)
                if (response != null) {
                    _menuAddSuccess.value = true
                    loadMenuItems() // Reload to get updated menus list
                } else {
                    _errorMessage.value = "Failed to add Menu"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add Menu"
            }
        }
    }

    fun resetMenuAddSuccess() {
        _menuAddSuccess.value = false
    }

    // Add new Menu Category
    fun addMenuCategory(category: MenuCategoryRequest) {
        viewModelScope.launch {
            try {
                val response = menuCategoryRepository.insertCategory(category)
                if (response != null) {
                    _menuCategoryAddSuccess.value = true
                    loadMenuItems() // Reload to get updated categories list
                } else {
                    _errorMessage.value = "Failed to add Menu Category"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add Menu Category"
            }
        }
    }

    fun resetMenuCategoryAddSuccess() {
        _menuCategoryAddSuccess.value = false
    }

    // Add new Item Category Group
    fun addItemCategoryGroup(group: TblInvItemCategoryGroup) {
        viewModelScope.launch {
            try {
                val response = itemCategoryGroupRepository.createItemCategoryGroup(group)
                if (response.isSuccessful && response.body() != null) {
                    _itemCategoryGroupAddSuccess.value = true
                    loadMenuItems() // Reload to get updated list
                } else {
                    _errorMessage.value = "Failed to add Item Category Group"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add Item Category Group"
            }
        }
    }

    fun resetItemCategoryGroupAddSuccess() {
        _itemCategoryGroupAddSuccess.value = false
    }
}
