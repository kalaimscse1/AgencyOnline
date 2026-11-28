package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.ui.repository.master.MenuCategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.resb.agencyonline.model.MenuCategoryRequest
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup

@HiltViewModel
class MenuCategorySettingsViewModel @Inject constructor(
    private val categoryRepository: MenuCategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _orderBy = MutableStateFlow<String>("")
    val orderBy: StateFlow<String> = _orderBy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _itemCategoryGroup = MutableStateFlow<List<TblInvItemCategoryGroup>>(emptyList())
    val itemCategoryGroup: StateFlow<List<TblInvItemCategoryGroup>> = _itemCategoryGroup.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val categories: List<MenuCategoryResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadCategories() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val categories = categoryRepository.getAllCategories()
                _uiState.value = UiState.Success(categories.filter { it.item_cat_name != "--" })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadItemCategoryGroup() {
        viewModelScope.launch{
            try {
                _itemCategoryGroup.value = categoryRepository.getItemCategoryByIsActive()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    fun addCategory(menuCategoryRequest: MenuCategoryRequest) {
        viewModelScope.launch {
            try {
                // Check if category already exists in this group
                val checkResponse = categoryRepository.checkItemCategoryExists(
                    menuCategoryRequest.item_cat_group_id,
                    menuCategoryRequest.item_cat_name
                )
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = categoryRepository.getNextCategoryCode()

                    val categoryToInsert = if (menuCategoryRequest.item_cat_id.isBlank()) {
                        menuCategoryRequest.copy(item_cat_id = nextCode)
                    } else menuCategoryRequest

                    categoryRepository.insertCategory(categoryToInsert)
                    _errorMessage.value = "Item Category added successfully"
                    loadCategories()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Category already exists in this group"
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to add Item Category")
            }
        }
    }

    fun updateCategory(menuCategoryRequest: MenuCategoryRequest) {
        viewModelScope.launch {
            try {
                categoryRepository.updateCategory(menuCategoryRequest)
                _errorMessage.value = "Item Category updated successfully"
                loadCategories()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to update Item Category")
            }
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            try {
               val response= categoryRepository.deleteCategory(id)
                when(response.code()){
                    in 200..299 ->{
                        loadCategories()
                        _errorMessage.value = "Item Category deleted successfully"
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
                _uiState.value = UiState.Error(e.message ?: "Failed to delete Item Category")
            }
        }
    }

    fun getOrderBy() {
        viewModelScope.launch {
            try {
                val response = categoryRepository.getOrderBy()
                _orderBy.value = response["maxOrderBy"].toString()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to getOrderBy")
            }
        }
    }
}
