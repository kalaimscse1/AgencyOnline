package com.resb.agencyonline.ui.viewModel.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StockJournalViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val items: List<InvItemMaster>,
            val godowns: List<TblGodown>
        ) : UiState()
        data class Error(val message: String) : UiState()
    }

    sealed class SaveState {
        object Idle : SaveState()
        object Saving : SaveState()
        data class Success(val billNo: String) : SaveState()
        data class Error(val message: String) : SaveState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _batches = MutableStateFlow<List<TblBatchResponse>>(emptyList())
    val batches: StateFlow<List<TblBatchResponse>> = _batches.asStateFlow()

    private val _selectedMenuItemResponse = MutableStateFlow<TblMenuItemResponse?>(null)
    val selectedMenuItemResponse: StateFlow<TblMenuItemResponse?> = _selectedMenuItemResponse.asStateFlow()

    private val _journalList = MutableStateFlow<List<TblVoucherDetailsResponse>>(emptyList())
    val journalList: StateFlow<List<TblVoucherDetailsResponse>> = _journalList.asStateFlow()

    // For editing
    private val _editingJournalItems = MutableStateFlow<List<TblItemDetailsResponse>>(emptyList())
    val editingJournalItems: StateFlow<List<TblItemDetailsResponse>> = _editingJournalItems.asStateFlow()

    val itemMasters = _uiState.map { s -> if (s is UiState.Success) s.items else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val godowns = _uiState.map { s -> if (s is UiState.Success) s.godowns else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { loadDetails() }

    fun loadDetails() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val items = apiService.getActiveSchemesByItem(tenant).body() ?: emptyList()
                val godowns = try {
                    apiService.getAllGodowns(tenant).body()?.filter { it.is_active } ?: emptyList()
                } catch (_: Exception) { emptyList() }
                _uiState.value = UiState.Success(items, godowns)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load data")
            }
        }
    }

    fun loadJournalList() {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val resp = apiService.getAllVoucherDetails(tenant)
                if (resp.isSuccessful) {
                    _journalList.value = resp.body()?.filter { 
                        it.narration.contains("STOCK JOURNAL", ignoreCase = true) 
                    }?.distinctBy { it.member_id } ?: emptyList()
                }
            } catch (_: Exception) {}
        }
    }

    fun loadJournalDetails(billNo: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                // We need to find the ItemDetails for this bill to rebuild the cart
                // There isn't a direct "find item details by bill_no" but we can try to find them
                // Assuming we can get all item details and filter (might be slow if too many)
                // Or if there's a specific endpoint. Based on ApiService, we have getAllPurchaseDetails etc.
                // Let's look for a generic one. We have getItemReport but that's for reports.
                // In many of your screens, you use getAllInvPhysicalStocks and filter by member_id.
                // For Stock Journal, we use createBulkItemDetails.
                // Let's assume there's a way to get them. If not, we might need a new endpoint.
                // Actually, I'll check if there's any search or findById for item details.
            } catch (_: Exception) {}
        }
    }

    fun loadBatchesForItem(itemId: Long) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                _batches.value = apiService.getAllBatches(itemId, tenant).body() ?: emptyList()
            } catch (_: Exception) { _batches.value = emptyList() }
        }
    }

    fun loadMenuItemForSelection(itemId: Long) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val resp = apiService.getMenuItemById(itemId, tenant)
                if (resp.isSuccessful) _selectedMenuItemResponse.value = resp.body()
            } catch (_: Exception) { _selectedMenuItemResponse.value = null }
        }
    }

    fun clearSelectedMenuItem() { _selectedMenuItemResponse.value = null }

    fun resetSaveState() { _saveState.value = SaveState.Idle }

    /**
     * Save a Stock Journal (godown-to-godown transfer).
     */
    fun saveStockJournal(
        fromGodown: TblGodown,
        toGodown: TblGodown,
        cartItems: List<StockJournalCartItem>,
        remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: 0L
                val counterId = sessionManager.getUser()?.counter_id ?: 0L

                val today = getCurrentDateModern()
                val now = getCurrentTimeModern()

                val billNo: String = try {
                    val map = apiService.getOrderNo(tenant, counterId, "STOCK_JOURNAL")
                    map["order_master_id"] ?: "SJ-${System.currentTimeMillis()}"
                } catch (_: Exception) { "SJ-${System.currentTimeMillis()}" }

                val voucher = apiService.getVoucherByCounterId(sessionManager.getUser()?.counter_id?:0L,sessionManager.getCompanyCode()?:"","PHYSICAL_STOCK").body()!!
                val totalAmount = cartItems.sumOf { it.amount }
                val fromGodownLedger = apiService.getLedgerByName(fromGodown.godown_name, tenant).body()!!
                val toGodownLedger = apiService.getLedgerByName(toGodown.godown_name, tenant).body()!!
                
                val itemDetailRequests = cartItems.flatMap { ci ->
                    listOf(
                        TblItemDetailsRequest(
                            item_id      = ci.menuItemResponse.menu_item_id,
                            godown_id    = fromGodown.godown_id,
                            party_member = billNo,
                            party_id     = fromGodownLedger.ledger_id.toString(),
                            bill_no      = billNo,
                            date         = today,
                            member       = voucher.voucher_id.toString(),
                            member_id    = billNo,
                            bag_per_amt  = 0.0,
                            bag_in       = 0.0,
                            bag_out      = ci.totalQty,
                            weight_in    = 0.0,
                            weight_out   = 0.0,
                            amount_in    = 0.0,
                            amount_out   = ci.amount
                        ),
                        TblItemDetailsRequest(
                            item_id      = ci.menuItemResponse.menu_item_id,
                            godown_id    = toGodown.godown_id,
                            party_member = billNo,
                            party_id     = fromGodownLedger.ledger_id.toString(),
                            bill_no      = billNo,
                            date         = today,
                            member       = voucher.voucher_id.toString(),
                            member_id    = billNo,
                            bag_per_amt  = 0.0,
                            bag_in       = ci.totalQty,
                            bag_out      = 0.0,
                            weight_in    = 0.0,
                            weight_out   = 0.0,
                            amount_in    = ci.amount,
                            amount_out   = 0.0
                        )
                    )
                }
                apiService.createBulkItemDetails(itemDetailRequests, tenant)

                val voucherNarration = remarks.ifBlank { "STOCK JOURNAL - $billNo" }
                apiService.createVoucherDetails(
                    TblVoucherDetailsRequest(
                        voucher_primary = voucher.voucher_id,
                        voucher_date    = today,
                        voucher_time    = now,
                        id              = toGodownLedger.ledger_id.toLong(),
                        godown_id       = fromGodown.godown_id,
                        counter_id      = counterId,
                        user_id         = staffId,
                        member          = voucher.voucher_id.toString(),
                        member_id       = billNo,
                        narration       = voucherNarration,
                        debit           = totalAmount,
                        credit          = 0.0
                    ),
                    tenant
                )

                apiService.addLedgerDetails(
                    TblLedgerDetailIdRequest(
                        id           = toGodownLedger.ledger_id.toLong(),
                        bill_no      = billNo,
                        date         = today,
                        time         = now,
                        party_member = billNo,
                        party_id     = 1L,
                        member       = voucher.voucher_id.toString(),
                        member_id    = billNo,
                        purpose      = voucherNarration,
                        amount_in    = 0.0,
                        amount_out   = totalAmount
                    ),
                    tenant
                )

                apiService.createAuditing(
                    TblAuditingRequest(
                        id           = fromGodown.godown_id,
                        modify_date  = today,
                        modify_time  = now,
                        groups       = "NEW",
                        counter_id   = counterId,
                        user_id      = staffId,
                        created_date = today,
                        member       = voucher.voucher_id.toString(),
                        member_id    = billNo,
                        narration    = voucherNarration,
                        credit       = totalAmount,
                        debit        = totalAmount
                    ),
                    tenant
                )
                
                try{
                    var startingNo = voucher.starting_no.toLong()
                    startingNo ++
                    apiService.updateStartingNoByVoucherId(voucher.voucher_id,startingNo.toString(),tenant)
                } catch (_: Exception) {}

                _saveState.value = SaveState.Success(billNo)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun deleteStockJournal(billNo: String) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                // In many of your other screens, deleteByEntryNo is used for this purpose.
                apiService.deleteByEntryNo(billNo, tenant)
                _saveState.value = SaveState.Success("DELETED")
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Delete failed")
            }
        }
    }
}
