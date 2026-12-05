package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.ui.repository.master.MenuRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MenuSettingsViewModel @Inject constructor(
    private val menuRepository: MenuRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _orderBy = MutableStateFlow<String>("")
    val orderBy: StateFlow<String> = _orderBy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _menus = MutableStateFlow<List<Menu>>(emptyList())
    val menus: StateFlow<List<Menu>> = _menus.asStateFlow()

    // ✅ Separate state for all items and filtered items
    private val _filteredMenus = MutableStateFlow<List<Menu>>(emptyList())
    val filteredMenus: StateFlow<List<Menu>> = _filteredMenus.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val menus: List<Menu>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadMenus() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val menus = menuRepository.getAllMenus()
                _menus.value =  menus.sortedBy { menu-> menu.menu_name }
                _filteredMenus.value =  menus.sortedBy { menu-> menu.menu_name } // Default view = all items
                _uiState.value = UiState.Success( menus.sortedBy { menu-> menu.menu_name })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // ✅ Improved search using full list reference
    fun searchMenus(query: String) {
        val allItems = _menus.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.menu_name.contains(query, ignoreCase = true)
            }
        }
        _filteredMenus.value = filtered
    }


    fun clearErrorMessage() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun addMenu(
        menu : Menu
    ) {
        viewModelScope.launch {
            try {
                // Check if menu already exists
                val checkResponse: ApiResponse<Boolean> = menuRepository.checkMenuExists(menu.menu_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = menuRepository.getNextMenuCode()
                    val menuToInsert = if (menu.menu_id.isBlank()) {
                        menu.copy(menu_id = nextCode)
                    } else menu

                    menuRepository.insertMenu(menuToInsert)
                    _successMessage.value = "Item Group added successfully"
                    loadMenus()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Item Group already exists"
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to add Item Group")
            }
        }
    }

    fun updateMenu(
        menu : Menu
    ) {
        viewModelScope.launch {
            try {
                    // Does not exist, proceed with update
                    menuRepository.updateMenu(menu)
                    _successMessage.value = "Item Group modified successfully"
                    loadMenus()

            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to modify Item Group")
            }
        }
    }

    fun deleteMenu(id: String) {
        viewModelScope.launch {
            try {
                val response= menuRepository.deleteMenu(id)

                when(response.code()){
                    in 200..299 ->{
                        loadMenus()
                        _successMessage.value = "Item Group deleted successfully"
                    }
                    400 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    401 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    409 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    404 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    500 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    else -> {
                        _uiState.value = UiState.Error("${response.code()} : ${response.message()}")
                    }
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to delete Item Group")
            }
        }
    }

    fun getOrderBy() {
        viewModelScope.launch {
            try {
                val response = menuRepository.getOrderBy()
                _orderBy.value = response["order_by"].toString()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to getOrderBy")
            }
        }
    }

    // Real-time check if menu name exists
    suspend fun checkMenuExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = menuRepository.checkMenuExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}
