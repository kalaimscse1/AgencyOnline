package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.ui.repository.master.ItemCategoryGroupRepository
import com.resb.agencyonline.ui.repository.master.MenuCategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ItemCategoryGroupViewModel @Inject constructor(
    private val repository: ItemCategoryGroupRepository,
    private val categoryRepository: MenuCategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ItemCategoryGroupUiState>(ItemCategoryGroupUiState.Loading)
    val uiState: StateFlow<ItemCategoryGroupUiState> = _uiState.asStateFlow()

    private val _itemCategoryGroups = MutableStateFlow<List<TblInvItemCategoryGroup>>(emptyList())
    val itemCategoryGroups: StateFlow<List<TblInvItemCategoryGroup>> = _itemCategoryGroups.asStateFlow()

    private val _filteredGroups = MutableStateFlow<List<TblInvItemCategoryGroup>>(emptyList())
    val filteredGroups: StateFlow<List<TblInvItemCategoryGroup>> = _filteredGroups.asStateFlow()

    private val _itemCategories = MutableStateFlow<List<MenuCategoryResponse>>(emptyList())
    val itemCategories: StateFlow<List<MenuCategoryResponse>> = _itemCategories.asStateFlow()

    private val _orderBy = MutableStateFlow<Long>(1L)
    val orderBy: StateFlow<Long> = _orderBy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadItemCategoryGroups()
        loadItemCategories()
        getMaxOrderBy()
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun loadItemCategoryGroups() {
        viewModelScope.launch {
            try {
                _uiState.value = ItemCategoryGroupUiState.Loading
                val response = repository.getItemCategoryByIsActive()
                if (response.isSuccessful) {
                    val groups = response.body() ?: emptyList()

                    _itemCategoryGroups.value = groups.sortedBy { groups->  groups.item_cat_group_name }
                    _filteredGroups.value = groups.sortedBy { groups->  groups.item_cat_group_name }
                    _uiState.value = ItemCategoryGroupUiState.Success(groups.sortedBy { groups->  groups.item_cat_group_name })
                } else {
                    _uiState.value = ItemCategoryGroupUiState.Error("Failed to load groups: ${response.message()}")
                }
            } catch (e: Exception) {
                _uiState.value = ItemCategoryGroupUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadItemCategories() {
        viewModelScope.launch {
            try {
                val categories = categoryRepository.getAllCategories()
                _itemCategories.value = categories
            } catch (e: Exception) {
                // Silently fail or handle error
            }
        }
    }

    suspend fun getNextCategoryGroupCode(): String {
        return repository.getNextCategoryGroupCode()
    }

    fun searchGroups(query: String) {
        val allGroups = _itemCategoryGroups.value
        val filtered = if (query.isBlank()) {
            allGroups
        } else {
            allGroups.filter {
                it.item_cat_group_name.contains(query, ignoreCase = true) ||
                        it.fullname.contains(query, ignoreCase = true)
            }
        }
        _filteredGroups.value = filtered
    }

    fun addItemCategoryGroup(group: TblInvItemCategoryGroup) {
        viewModelScope.launch {
            try {
                val nextCode = repository.getNextCategoryGroupCode()
                val response = repository.createItemCategoryGroup(group.copy(item_cat_group_id = nextCode))
                if (response.isSuccessful) {
                    _errorMessage.value = "Item Category Group added successfully"
                    loadItemCategoryGroups()
                    getMaxOrderBy()
                } else {
                    _errorMessage.value = "Failed to add Item Category Group: ${response.message()}"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add Item Category Group"
            }
        }
    }

    fun updateItemCategoryGroup(group: TblInvItemCategoryGroup) {
        viewModelScope.launch {
            try {
                val response = repository.updateItemCategory(group.item_cat_group_id, group)
                if (response.isSuccessful) {
                    _errorMessage.value = "Item Category Group modified successfully"
                    loadItemCategoryGroups()
                } else {
                    _errorMessage.value = "Failed to modify Item Category Group: ${response.message()}"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify Item Category Group"
            }
        }
    }

    fun deleteItemCategoryGroup(id: String) {
        viewModelScope.launch {
            try {
                val response= repository.deleteItemCategory(id)
                when(response.code()){
                    in 200..299 ->{
                        loadItemCategoryGroups()
                        _errorMessage.value = "Item Category Group deleted successfully"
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
                        _errorMessage.value = "${response.code()} : ${response.message()}"
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete Item Category Group"
            }
        }
    }

    fun getMaxOrderBy() {
        viewModelScope.launch {
            try {
                val response = repository.getMaxOrderBy()
                if (response.isSuccessful) {
                    _orderBy.value = response.body()?.get("maxOrderBy") ?: 1L
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    // Real-time check if item category group name exists
    suspend fun checkItemCategoryGroupExists(name: String): Boolean {
        try {
            val checkResponse = repository.checkExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}

sealed class ItemCategoryGroupUiState {
    object Loading : ItemCategoryGroupUiState()
    data class Success(val groups: List<TblInvItemCategoryGroup>) : ItemCategoryGroupUiState()
    data class Error(val message: String) : ItemCategoryGroupUiState()
}
