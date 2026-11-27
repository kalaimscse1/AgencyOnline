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
                _uiState.value =
                    UiState.Success(voucherTypes.filter { it.voucher_type_name != "--" })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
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
                // Check if voucher type already exists (excluding current)
                val checkResponse: ApiResponse<Boolean> = voucherTypeRepository.checkVoucherTypeExists(voucherType.voucher_type_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with update
                    val updatedVoucherType = voucherTypeRepository.updateVoucherType(voucherType)
                    if (updatedVoucherType != null) {
                        _successMessage.value = "Voucher Type updated successfully"
                        loadVoucherTypes()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Voucher Type already exists"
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

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
