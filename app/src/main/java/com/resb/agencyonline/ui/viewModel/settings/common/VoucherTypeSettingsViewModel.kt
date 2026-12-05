package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblVoucherType
import com.resb.agencyonline.ui.repository.settings.VoucherTypeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VoucherTypeSettingsViewModel @Inject constructor(
    private val voucherTypeRepository: VoucherTypeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _voucherTypes = MutableStateFlow<List<TblVoucherType>>(emptyList())
    val voucherTypes: StateFlow<List<TblVoucherType>> = _voucherTypes.asStateFlow()

    private val _filteredVoucherTypes = MutableStateFlow<List<TblVoucherType>>(emptyList())
    val filteredVoucherTypes: StateFlow<List<TblVoucherType>> = _filteredVoucherTypes.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val voucherTypes: List<TblVoucherType>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadVoucherTypes() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val voucherTypes = voucherTypeRepository.getAllVoucherTypes()
                val filtered = voucherTypes.filter { it.voucher_type_name != "--" }.sortedBy { it.voucher_type_name }
                _voucherTypes.value = filtered
                _filteredVoucherTypes.value = filtered
                _uiState.value = UiState.Success(filtered)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchVoucherTypes(query: String) {
        val allItems = _voucherTypes.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.voucher_type_name.contains(query, ignoreCase = true)
                        || it.voucher_Type_id.contains(query, ignoreCase = true)
            }
        }
        _filteredVoucherTypes.value = filtered
    }

    suspend fun getNextVoucherTypeCode(): String {
        return voucherTypeRepository.getNextVoucherTypeCode()
    }

    fun addVoucherType(voucherType: TblVoucherType) {
        viewModelScope.launch {
            try {
                // Check if voucher type already exists
                val checkResponse: ApiResponse<Boolean> = voucherTypeRepository.checkVoucherTypeExists(voucherType.voucher_type_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val newVoucherType = voucherTypeRepository.createVoucherType(voucherType)
                    if (newVoucherType != null) {
                        _successMessage.value = "Voucher Type added successfully"
                        loadVoucherTypes()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Voucher Type already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add voucher type"
            }
        }
    }

    fun updateVoucherType(voucherType: TblVoucherType) {
        viewModelScope.launch {
            try {
                val updatedVoucherType = voucherTypeRepository.updateVoucherType(voucherType)
                if (updatedVoucherType != null) {
                    _successMessage.value = "Voucher Type updated successfully"
                    loadVoucherTypes()
                } else {
                    _errorMessage.value = "Failed to update voucher type"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update voucher type"
            }
        }
    }

    fun deleteVoucherType(id: Long) {
        viewModelScope.launch {
            try {
                val success = voucherTypeRepository.deleteVoucherType(id)
                if (success) {
                    _successMessage.value = "Voucher Type deleted successfully"
                    loadVoucherTypes()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete voucher type"
            }
        }
    }

    // Real-time check if voucher type name exists
    suspend fun checkVoucherTypeNameExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = voucherTypeRepository.checkVoucherTypeExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
