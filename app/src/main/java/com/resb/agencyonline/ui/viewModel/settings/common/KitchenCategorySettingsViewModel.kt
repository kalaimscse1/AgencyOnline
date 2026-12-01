package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.ui.repository.settings.KitchenCategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class KitchenCategorySettingsViewModel @Inject constructor(
    private val kitchenCategoryRepository: KitchenCategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val kitchenCategories: List<KitchenCategory>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun loadKitchenCategories() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val kitchenCategories = kitchenCategoryRepository.getAllKitchenCategories()
                _uiState.value =
                    UiState.Success(kitchenCategories.filter { it.kitchen_cat_name != "--" })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun addKitchenCategory(kitchenCategory: KitchenCategory) {
        viewModelScope.launch {
            try {
                val newKitchenCategory =
                    kitchenCategoryRepository.createKitchenCategory(kitchenCategory)
                if (newKitchenCategory != null) {
                    _successMessage.value = "Kitchen category added successfully"
                    loadKitchenCategories()
                } else {
                    _errorMessage.value = "Failed to add kitchen category"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add kitchen category"
            }
        }
    }

    fun updateKitchenCategory(kitchenCategory: KitchenCategory) {
        viewModelScope.launch {
            try {
                val updatedKitchenCategory =
                    kitchenCategoryRepository.updateKitchenCategory(kitchenCategory)
                if (updatedKitchenCategory != null) {
                    _successMessage.value = "Kitchen category updated successfully"
                    loadKitchenCategories()
                } else {
                    _errorMessage.value = "Failed to update kitchen category"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update kitchen category"
            }
        }
    }

    fun deleteKitchenCategory(id: Long) {
        viewModelScope.launch {
            try {
                val success = kitchenCategoryRepository.deleteKitchenCategory(id)
                if (success) {
                    _successMessage.value = "Kitchen category deleted successfully"
                    loadKitchenCategories()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete kitchen category"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}