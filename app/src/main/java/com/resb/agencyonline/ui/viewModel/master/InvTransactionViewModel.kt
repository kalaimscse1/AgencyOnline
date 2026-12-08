package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.InvTransactionRequest
import com.resb.agencyonline.model.InvTransactionResponse
import com.resb.agencyonline.model.TblVoucherResponse
import com.resb.agencyonline.ui.repository.master.InvTransactionRepository
import com.resb.agencyonline.ui.repository.settings.VoucherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvTransactionViewModel @Inject constructor(
    private val invTransactionRepository: InvTransactionRepository,
    private val voucherRepository: VoucherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _transactions = MutableStateFlow<List<InvTransactionResponse>>(emptyList())
    val transactions: StateFlow<List<InvTransactionResponse>> = _transactions.asStateFlow()

    private val _voucherTypes = MutableStateFlow<List<TblVoucherResponse>>(emptyList())
    val voucherTypes: StateFlow<List<TblVoucherResponse>> = _voucherTypes.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val transactions: List<InvTransactionResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadTransactions() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val transactions = invTransactionRepository.getAllInvTransactions().sortedBy { it.transactionName }
                _transactions.value = transactions
                _uiState.value = UiState.Success(transactions)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadVoucherTypes() {
        viewModelScope.launch {
            try {
                val types = voucherRepository.getAllVouchers()
                _voucherTypes.value = types
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    suspend fun getNextTransactionCode(): String {
        return invTransactionRepository.getNextTransactionCode()
    }

    fun addTransaction(request: InvTransactionRequest) {
        viewModelScope.launch {
            try {
                // Check if transaction already exists
                val checkResponse: ApiResponse<Boolean> = invTransactionRepository.checkInvTransactionExists(request.transactionName ?: "")
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = invTransactionRepository.getNextTransactionCode()
                    val transactionToInsert = if (request.transactionId.isNullOrBlank()) {
                        request.copy(transactionId = nextCode)
                    } else request

                    invTransactionRepository.createInvTransaction(transactionToInsert)
                    _successMessage.value = "Transaction added successfully"
                    loadTransactions()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Transaction already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add transaction"
            }
        }
    }

    fun updateTransaction(request: InvTransactionRequest) {
        viewModelScope.launch {
            try {
                invTransactionRepository.updateInvTransaction(request)
                _successMessage.value = "Transaction modified successfully"
                loadTransactions()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify transaction"
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            try {
                val response=  invTransactionRepository.deleteInvTransaction(id)
                when(response.code()){
                    in 200..299 ->{
                        loadTransactions()
                        _errorMessage.value = "Transaction deleted successfully"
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
                _errorMessage.value = e.message ?: "Failed to delete transaction"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // Real-time check if transaction name exists
    suspend fun checkTransactionExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = invTransactionRepository.checkInvTransactionExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}