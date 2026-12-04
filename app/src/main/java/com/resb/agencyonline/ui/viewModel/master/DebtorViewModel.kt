package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.DebtorRequest
import com.resb.agencyonline.model.DebtorResponse
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.ui.repository.master.DebtorRepository
import com.resb.agencyonline.ui.repository.master.InvAreaRepository
import com.resb.agencyonline.ui.repository.master.SchemeRepository
import com.resb.agencyonline.ui.repository.master.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebtorViewModel @Inject constructor(
    private val debtorRepository: DebtorRepository,
    private val invAreaRepository: InvAreaRepository,
    private val schemeRepository: SchemeRepository,
    private val ledgerRepository: LedgerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _debtors = MutableStateFlow<List<DebtorResponse>>(emptyList())
    val debtors: StateFlow<List<DebtorResponse>> = _debtors.asStateFlow()

    private val _areas = MutableStateFlow<List<TblInvAreaResponse>>(emptyList())
    val areas: StateFlow<List<TblInvAreaResponse>> = _areas.asStateFlow()

    private val _schemes = MutableStateFlow<List<Scheme>>(emptyList())
    val schemes: StateFlow<List<Scheme>> = _schemes.asStateFlow()

    private val _ledgers = MutableStateFlow<List<TblLedgerDetails>>(emptyList())
    val ledgers: StateFlow<List<TblLedgerDetails>> = _ledgers.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val debtors: List<DebtorResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadDebtors() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val debtors = debtorRepository.getAllDebtors()
                _debtors.value = debtors
                _uiState.value = UiState.Success(debtors)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadMasterData() {
        viewModelScope.launch {
            try {
                val areas = invAreaRepository.getAllInvAreas()
                val schemes = schemeRepository.getAllSchemes()
                val ledgers = ledgerRepository.getLedgers() ?: emptyList()
                _areas.value = areas
                _schemes.value = schemes
                _ledgers.value = ledgers
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun addDebtor(request: DebtorRequest) {
        viewModelScope.launch {
            try {
                // Check if debtor already exists for this ledger, area, and scheme combination
                val checkResponse: ApiResponse<Boolean> = debtorRepository.checkDebtorExists(
                    request.ledger_id,
                    request.area_id,
                    request.scheme_id
                )
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    debtorRepository.createDebtor(request)
                    _successMessage.value = "Debtor added successfully"
                    loadDebtors()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Debtor already exists for this ledger, area, and scheme combination"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add debtor"
            }
        }
    }

    fun updateDebtor(request: DebtorRequest) {
        viewModelScope.launch {
            try {
                debtorRepository.updateDebtor(request)
                _successMessage.value = "Debtor modified successfully"
                loadDebtors()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify debtor"
            }
        }
    }

    fun deleteDebtor(id: Long) {
        viewModelScope.launch {
            try {
                debtorRepository.deleteDebtor(id)
                _successMessage.value = "Debtor deleted successfully"
                loadDebtors()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete debtor"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}