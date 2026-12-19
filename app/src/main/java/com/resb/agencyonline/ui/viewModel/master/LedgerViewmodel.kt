package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.ui.repository.master.GroupRepository
import com.resb.agencyonline.ui.repository.master.InvAreaRepository
import com.resb.agencyonline.ui.repository.master.LedgerRepository
import com.resb.agencyonline.ui.repository.master.SchemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.resb.agencyonline.model.InventorySettings
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.model.TblBankDetails
import com.resb.agencyonline.model.TblGroupDetails
import com.resb.agencyonline.model.TblGroupRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.model.TblLedgerRequest
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.toSafeDouble



@HiltViewModel
class LedgerViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository,
    private val groupRepository: GroupRepository,
    private val schemeRepository: SchemeRepository,
    private val invAreaRepository: InvAreaRepository,
    private val sessionManager: SessionManager
) : ViewModel(){

    sealed class LedgerUiState {
        object Loading : LedgerUiState()
        data class Success(val ledgers: List<TblLedgerDetails>) : LedgerUiState()
        data class Error(val message: String) : LedgerUiState()
    }

    private val _legerState = MutableStateFlow<LedgerUiState>(LedgerUiState.Loading)
    val ledgerState: StateFlow<LedgerUiState> = _legerState.asStateFlow()

    private val _msg = MutableStateFlow<String>("")
    val msg: StateFlow<String> = _msg.asStateFlow()

    private val _groups = MutableStateFlow< List<TblGroupDetails>>(emptyList())
    val group : StateFlow<List<TblGroupDetails>> = _groups.asStateFlow()

    // Separate state for group addition to avoid triggering success dialog in LedgerAddEditScreen
    private val _groupAddSuccess = MutableStateFlow<Boolean>(false)
    val groupAddSuccess: StateFlow<Boolean> = _groupAddSuccess.asStateFlow()

    private val _ledgers = MutableStateFlow<List<TblLedgerDetails>>(emptyList())
    val ledgers: StateFlow<List<TblLedgerDetails>> = _ledgers.asStateFlow()

    // ✅ Separate state for all items and filtered items
    private val _filteredLedgers = MutableStateFlow<List<TblLedgerDetails>>(emptyList())
    val filteredLedgers: StateFlow<List<TblLedgerDetails>> = _filteredLedgers.asStateFlow()

    private val _orderBy = MutableStateFlow<String>("")
    val orderBy: StateFlow<String> = _orderBy.asStateFlow()

    // Schemes state
    private val _schemes = MutableStateFlow<List<Scheme>>(emptyList())
    val schemes: StateFlow<List<Scheme>> = _schemes.asStateFlow()

    // Areas state
    private val _areas = MutableStateFlow<List<TblInvAreaResponse>>(emptyList())
    val areas: StateFlow<List<TblInvAreaResponse>> = _areas.asStateFlow()

    // Bank details state
    private val _bankDetails = MutableStateFlow<TblBankDetails?>(null)
    val bankDetails: StateFlow<TblBankDetails?> = _bankDetails.asStateFlow()

    // Inventory settings - scheme enabled
    private val _isSchemeEnabled = MutableStateFlow<Boolean>(false)
    val isSchemeEnabled: StateFlow<Boolean> = _isSchemeEnabled.asStateFlow()

    // Newly created ledger ID (for debtor insertion dialog)
    private val _createdLedger = MutableStateFlow<TblLedgerDetails?>(null)
    val createdLedger: StateFlow<TblLedgerDetails?> = _createdLedger.asStateFlow()

    fun loadLedgers() {
        viewModelScope.launch {
            val ledgers = ledgerRepository.getLedgers() ?: emptyList()
            _ledgers.value = ledgers.sortedBy { ledger-> ledger.ledger_name }
            _filteredLedgers.value = ledgers.sortedBy { ledger-> ledger.ledger_name } // Default view = all items
            _legerState.value = LedgerUiState.Success(ledgers.sortedBy { ledger-> ledger.ledger_name })
        }
    }

    // ✅ Improved search using full list reference
    fun searchLedgers(query: String) {
        val allItems = _ledgers.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.ledger_name.contains(query, ignoreCase = true) ||
                it.ledger_fullname.contains(query, ignoreCase = true)
            }
        }
        _filteredLedgers.value = filtered
    }

    suspend fun getNextLedgerCode(): String {
        return ledgerRepository.getNextLedgerCode()
    }

    suspend fun addLedger(ledger: TblLedgerRequest): TblLedgerDetails? {
        val res = ledgerRepository.checkexists(ledger.ledger_name)
        if (res.data == true) {
            val nextcode = getNextLedgerCode()
            val newLedger = ledgerRepository.createLedger(ledger.copy(ledger_id = nextcode))
            if (newLedger != null) {
                val ledgerBalance = ledgerRepository.createLedgerBalance(
                    com.resb.agencyonline.model.TblInvLedgerBalance(
                        ledger_id = newLedger.ledger_id,
                        balance = (newLedger.opening_balance).toSafeDouble(),
                ))

                _createdLedger.value = newLedger
                _msg.value = "Ledger added successfully"
                loadLedgers()
                return newLedger
            }
        } else {
            val msg = res.message
            _msg.value = msg
        }
        loadLedgers()
        return null
    }

    fun updateLedger(ledgerId: String, ledger: TblLedgerRequest) {
        viewModelScope.launch {
           val res =  ledgerRepository.updateLedger(ledgerId, ledger)
            if (res!=null) {
                ledgerRepository.updateLedgerBalance(
                    com.resb.agencyonline.model.TblInvLedgerBalance(
                        ledger_id = ledgerId,
                        balance = (ledger.opening_balance).toSafeDouble(),
                    )
                )
                _msg.value = "Ledger updated successfully"
            }
        }
    }

    fun getOrderBy() {
        viewModelScope.launch {
            try {
                val response = ledgerRepository.getOrderBy()
                _orderBy.value = response["order_by"].toString()
            } catch (e: Exception) {
                _legerState.value = LedgerUiState.Error(e.message ?: "Failed to getOrderBy")
            }
        }
    }
    fun deleteLedger(ledgerId: String) {
        viewModelScope.launch {
            try {
                val response=  ledgerRepository.deleteLedger(ledgerId)
                when(response.code()){
                    in 200..299 ->{
                        loadLedgers()
                        _msg.value = "Ledger deleted successfully"
                    }
                    400 -> {
                        _msg.value = response.errorBody()?.string().toString()
                    }
                    401 -> {
                        _msg.value = response.errorBody()?.string().toString()
                    }
                    409 -> {
                        _msg.value = response.errorBody()?.string().toString()
                    }
                    404 -> {
                        _msg.value = response.errorBody()?.string().toString()
                    }
                    500 -> {
                        _msg.value = response.errorBody()?.string().toString()
                    }
                    else -> {
                        _msg.value = "${response.code()} : ${response.message()}"
                    }
                }
            } catch (e: Exception) {
                _msg.value = e.message ?: "Failed to delete Ledger"
            }
        }
    }

    fun clearMsg(){
        _msg.value = ""
    }
    fun getBankDetails() {
        viewModelScope.launch {
            val bankDetails = ledgerRepository.getBankDetails()
            // Handle bank details as needed
        }
    }

    fun getGroups(){
        viewModelScope.launch {
           val groups = groupRepository.getGroups()
            if (groups != null) {
                _groups.value = groups
            }
        }
    }

    fun getSchemes() {
        viewModelScope.launch {
            val schemes = schemeRepository.getAllSchemes()
            _schemes.value = schemes
        }
    }

    fun getAreas() {
        viewModelScope.launch {
            val areas = invAreaRepository.getAllInvAreas()
            _areas.value = areas
        }
    }

    fun loadInventorySettings() {
        viewModelScope.launch {
            val settings = sessionManager.getInventorySetting()
            _isSchemeEnabled.value = settings?.scheme ?: false
        }
    }

    fun getBankDetailsByLedgerName(ledgerName: String) {
        viewModelScope.launch {
            val bankDetails = ledgerRepository.getBankDetailsById(ledgerName)
            _bankDetails.value = bankDetails
        }
    }

    suspend fun addBankDetails(bankDetails: TblBankDetails) {
        viewModelScope.launch {
            val result = ledgerRepository.createBankDetails(bankDetails)
            if (result != null) {
                _bankDetails.value = result
            }
        }
    }

    suspend fun updateBankDetails(bankDetails: TblBankDetails) {
        viewModelScope.launch {
            val result = ledgerRepository.updateBankDetails(bankDetails.ledger_id, bankDetails)
            if (result != null && result > 0) {
                _bankDetails.value = bankDetails
            }
        }
    }

    fun checkExists(ledgerName: String) {
        viewModelScope.launch {
            try {
                val res = ledgerRepository.checkexists(ledgerName)
                if (res.success) {

                }
            }catch (e: Exception){

            }
        }
    }

    // Real-time check if ledger name exists (synchronous for real-time validation)
    suspend fun checkLedgerExists(name: String): Boolean {
        try {
            val checkResponse = ledgerRepository.checkexists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

    // Add new Group
    fun addGroup(group: TblGroupRequest) {
        viewModelScope.launch {
            try {
                val response = groupRepository.createGroup(group)
                if (response != null) {
                    _groupAddSuccess.value = true
                    getGroups()
                } else {
                    _msg.value = "Failed to add Group"
                }
            } catch (e: Exception) {
                _msg.value = e.message ?: "Failed to add Group"
            }
        }
    }

    fun resetGroupAddSuccess() {
        _groupAddSuccess.value = false
    }

    fun clearCreatedLedger() {
        _createdLedger.value = null
    }
}
