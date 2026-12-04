package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.MenuItem
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.model.SchemeDetailsRequest
import com.resb.agencyonline.model.SchemeDetailsResponse
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.ui.repository.master.MenuItemRepository
import com.resb.agencyonline.ui.repository.master.SchemeDetailsRepository
import com.resb.agencyonline.ui.repository.master.SchemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SchemeDetailsViewModel @Inject constructor(
    private val schemeDetailsRepository: SchemeDetailsRepository,
    private val schemeRepository: SchemeRepository,
    private val menuItemRepository: MenuItemRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _schemeDetails = MutableStateFlow<List<SchemeDetailsResponse>>(emptyList())
    val schemeDetails: StateFlow<List<SchemeDetailsResponse>> = _schemeDetails.asStateFlow()

    private val _schemes = MutableStateFlow<List<Scheme>>(emptyList())
    val schemes: StateFlow<List<Scheme>> = _schemes.asStateFlow()

    private val _menuItems = MutableStateFlow<List<TblMenuItemResponse>>(emptyList())
    val menuItems: StateFlow<List<TblMenuItemResponse>> = _menuItems.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val schemeDetails: List<SchemeDetailsResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadSchemeDetails(schemeId: String) {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val details = schemeDetailsRepository.getSchemeDetailsBySchemeId(schemeId)
                _schemeDetails.value = details
                _uiState.value = UiState.Success(details)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadSchemes() {
        viewModelScope.launch {
            try {
                val schemes = schemeRepository.getAllSchemes()
                _schemes.value = schemes
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun loadMenuItems() {
        viewModelScope.launch {
            try {
                menuItemRepository.getAllMenuItems().collect { items ->
                    _menuItems.value = items
                }
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun addSchemeDetails(request: SchemeDetailsRequest) {
        viewModelScope.launch {
            try {
                // Check if scheme details already exists for this scheme and item
                val checkResponse: ApiResponse<Boolean> = schemeDetailsRepository.checkSchemeDetailsExists(request.schemeId, request.itemId)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    schemeDetailsRepository.createSchemeDetails(request)
                    _successMessage.value = "Scheme Details added successfully"
                    loadSchemeDetails(request.schemeId)
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Scheme Details already exists for this scheme and item"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add scheme details"
            }
        }
    }

    fun updateSchemeDetails(request: SchemeDetailsRequest) {
        viewModelScope.launch {
            try {
                schemeDetailsRepository.updateSchemeDetails(request)
                _successMessage.value = "Scheme Details modified successfully"
                loadSchemeDetails(request.schemeId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify scheme details"
            }
        }
    }

    fun deleteSchemeDetails(id: Long) {
        viewModelScope.launch {
            try {
                schemeDetailsRepository.deleteSchemeDetails(id)
                _successMessage.value = "Scheme Details deleted successfully"
                // Reload will be triggered by the screen
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete scheme details"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // Real-time check if scheme details exists for scheme and item combination
    suspend fun checkSchemeDetailsExists(schemeId: String, itemId: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = schemeDetailsRepository.checkSchemeDetailsExists(schemeId, itemId)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}