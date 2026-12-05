package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.model.TblVoucherRequest
import com.resb.agencyonline.model.TblVoucherResponse
import com.resb.agencyonline.model.TblVoucherType
import com.resb.agencyonline.ui.repository.settings.CounterRepository
import com.resb.agencyonline.ui.repository.settings.VoucherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VoucherSettingsViewModel @Inject constructor(
    private val voucherRepository: VoucherRepository,
    private val counterRepository: CounterRepository,

    ) : ViewModel() {

    private val _uiState = MutableStateFlow<VoucherSettingsUiState>(
        VoucherSettingsUiState.Loading
    )
    val uiState: StateFlow<VoucherSettingsUiState> = _uiState.asStateFlow()

    private val _counter = MutableStateFlow<List<TblCounter>>(emptyList())
    val counters: StateFlow<List<TblCounter>> = _counter

    private val _voucherTypes = MutableStateFlow<List<TblVoucherType>>(emptyList())
    val voucherTypes: StateFlow<List<TblVoucherType>> = _voucherTypes

    // Separate state for all items and filtered items
    private val _vouchers = MutableStateFlow<List<TblVoucherResponse>>(emptyList())
    val vouchers: StateFlow<List<TblVoucherResponse>> = _vouchers.asStateFlow()

    private val _filteredVouchers = MutableStateFlow<List<TblVoucherResponse>>(emptyList())
    val filteredVouchers: StateFlow<List<TblVoucherResponse>> = _filteredVouchers.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()


    sealed class VoucherSettingsUiState {
        object Loading : VoucherSettingsUiState()
        data class Success(val vouchers: List<TblVoucherResponse>) : VoucherSettingsUiState()
        data class Error(val message: String) : VoucherSettingsUiState()
    }

    fun loadVouchers() {
        viewModelScope.launch {
            _uiState.value = VoucherSettingsUiState.Loading
            try {
                val counters = counterRepository.getAllCounters()
                val voucherTypes = voucherRepository.getAllVoucherTypes()
                val vouchers = voucherRepository.getAllVouchers()
                _counter.value = counters
                _voucherTypes.value = voucherTypes
                val filtered = vouchers.filter { it.voucher_name != "--" }.sortedBy { it.voucher_name }
                _vouchers.value = filtered
                _filteredVouchers.value = filtered
                _uiState.value = VoucherSettingsUiState.Success(filtered)
            } catch (e: Exception) {
                _uiState.value = VoucherSettingsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchVouchers(query: String) {
        val allItems = _vouchers.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.voucher_name.contains(query, ignoreCase = true)
                        || it.voucher_id.contains(query, ignoreCase = true)
                        || it.voucher_prefix.contains(query, ignoreCase = true)
            }
        }
        _filteredVouchers.value = filtered
    }

    suspend fun getNextVoucherCode(): String {
        return voucherRepository.getNextVoucherCode()
    }

    fun addVoucher(voucher: TblVoucherRequest) {
        viewModelScope.launch {
            try {
                // Check if voucher already exists
                val checkResponse: ApiResponse<Boolean> = voucherRepository.checkVoucherExists(
                    voucher.voucher_name,
                    voucher.counter_id.toString(),
                    voucher.voucher_type
                )
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = voucherRepository.getNextVoucherCode()
                    val newVoucher = voucherRepository.createVoucher(voucher.copy(voucher_id = nextCode))
                    if (newVoucher != null) {
                        _successMessage.value = "Voucher added successfully"
                        loadVouchers()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Voucher already exists for this counter and type"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add voucher"
            }
        }
    }

    fun updateVoucher(voucher: TblVoucherRequest) {
        viewModelScope.launch {
            try {
                val updatedVoucher = voucherRepository.updateVoucher(voucher)
                if (updatedVoucher != null) {
                    _successMessage.value = "Voucher updated successfully"
                    loadVouchers()
                } else {
                    _errorMessage.value = "Failed to update voucher"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update voucher"
            }
        }
    }

    fun deleteVoucher(id: String) {
        viewModelScope.launch {
            try {
                val success = voucherRepository.deleteVoucher(id)
                if (success) {
                    _successMessage.value = "Voucher deleted successfully"
                    loadVouchers()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete voucher"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // Real-time check if voucher name exists
    suspend fun checkVoucherNameExists(name: String, counterId: String, voucherType: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = voucherRepository.checkVoucherExists(name, counterId, voucherType)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}
