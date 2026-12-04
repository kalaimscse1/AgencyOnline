package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.InvTransactionResponse
import com.resb.agencyonline.model.InvTransactionSettingsRequest
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.ui.repository.master.InvTransactionRepository
import com.resb.agencyonline.ui.repository.master.InvTransactionSettingsRepository
import com.resb.agencyonline.ui.repository.master.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvTransactionSettingsViewModel @Inject constructor(
    private val invTransactionSettingsRepository: InvTransactionSettingsRepository,
    private val invTransactionRepository: InvTransactionRepository,
    private val ledgerRepository: LedgerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow<List<InvTransactionSettingsResponse>>(emptyList())
    val settings: StateFlow<List<InvTransactionSettingsResponse>> = _settings.asStateFlow()

    private val _transactions = MutableStateFlow<List<InvTransactionResponse>>(emptyList())
    val transactions: StateFlow<List<InvTransactionResponse>> = _transactions.asStateFlow()

    private val _ledgers = MutableStateFlow<List<TblLedgerDetails>>(emptyList())
    val ledgers: StateFlow<List<TblLedgerDetails>> = _ledgers.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val settings: List<InvTransactionSettingsResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadSettings(transactionId: String) {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val settings = invTransactionSettingsRepository.getInvTransactionSettingsByTransactionId(transactionId)
                _settings.value = settings
                _uiState.value = UiState.Success(settings)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadTransactions() {
        viewModelScope.launch {
            try {
                val transactions = invTransactionRepository.getAllInvTransactions()
                _transactions.value = transactions
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun loadLedgers() {
        viewModelScope.launch {
            try {
                val ledgers = ledgerRepository.getLedgers() ?: emptyList()
                _ledgers.value = ledgers
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun addSetting(request: InvTransactionSettingsRequest) {
        viewModelScope.launch {
            try {
                // Check if setting already exists for this transaction and name
                val checkResponse: ApiResponse<Boolean> = invTransactionSettingsRepository.checkInvTransactionSettingExists(
                    request.transactionId ?: "",
                    request.name ?: ""
                )
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    invTransactionSettingsRepository.createInvTransactionSetting(request)
                    _successMessage.value = "Transaction Setting added successfully"
                    loadSettings(request.transactionId ?: "")
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Transaction Setting already exists for this transaction"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add transaction setting"
            }
        }
    }

    fun updateSetting(request: InvTransactionSettingsRequest) {
        viewModelScope.launch {
            try {
                invTransactionSettingsRepository.updateInvTransactionSetting(request)
                _successMessage.value = "Transaction Setting modified successfully"
                loadSettings(request.transactionId ?: "")
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify transaction setting"
            }
        }
    }

    fun deleteSetting(id: Long) {
        viewModelScope.launch {
            try {
                invTransactionSettingsRepository.deleteInvTransactionSetting(id)
                _successMessage.value = "Transaction Setting deleted successfully"
                // Reload will be triggered by the screen
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete transaction setting"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}