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
     *
     * Inserts:
     *  1. Item Details (bag_out from source godown, bag_in to dest godown per item)
     *  2. Voucher Details (debit + credit journal entries)
     *  3. Ledger Details (standard ledger debit/credit)
     *  4. Auditing record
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
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false

                val today = getCurrentDateModern()
                val now = getCurrentTimeModern()

                // ── 1. Bill number ─────────────────────────────────────────
                val billNo: String = try {
                    val map = apiService.getOrderNo(tenant, counterId, "STOCK_JOURNAL")
                    map["order_master_id"] ?: "SJ-${System.currentTimeMillis()}"
                } catch (_: Exception) { "SJ-${System.currentTimeMillis()}" }

                val voucherPrimary: Long = billNo.toLongOrNull() ?: (System.currentTimeMillis() / 1000)
                val totalAmount = cartItems.sumOf { it.amount }

                // ── 2. Item details (one pair per cart item) ───────────────
                val itemDetailRequests = cartItems.flatMap { ci ->
                    listOf(
                        // OUT from source godown
                        TblItemDetailsRequest(
                            item_id      = ci.menuItemResponse.menu_item_id,
                            godown_id    = fromGodown.godown_id,
                            party_member = billNo,
                            party_id     = toGodown.godown_id.toString(),
                            bill_no      = billNo,
                            date         = today,
                            member       = toGodown.godown_id.toString(),
                            member_id    = billNo,
                            bag_per_amt  = 0.0,
                            bag_in       = 0.0,
                            bag_out      = ci.totalQty,
                            weight_in    = 0.0,
                            weight_out   = ci.totalQty,
                            amount_in    = 0.0,
                            amount_out   = ci.amount
                        ),
                        // IN to destination godown
                        TblItemDetailsRequest(
                            item_id      = ci.menuItemResponse.menu_item_id,
                            godown_id    = toGodown.godown_id,
                            party_member = billNo,
                            party_id     = fromGodown.godown_id.toString(),
                            bill_no      = billNo,
                            date         = today,
                            member       = fromGodown.godown_id.toString(),
                            member_id    = billNo,
                            bag_per_amt  = 0.0,
                            bag_in       = ci.totalQty,
                            bag_out      = 0.0,
                            weight_in    = ci.totalQty,
                            weight_out   = 0.0,
                            amount_in    = ci.amount,
                            amount_out   = 0.0
                        )
                    )
                }
                try { apiService.createBulkItemDetails(itemDetailRequests, tenant) } catch (_: Exception) {}

                // ── 3. Voucher details (debit from-godown, credit to-godown) ──
                val voucherNarration = remarks.ifBlank { "STOCK JOURNAL - $billNo" }
                try {
                    apiService.createVoucherDetails(
                        TblVoucherDetailsRequest(
                            voucher_primary = voucherPrimary,
                            date            = today,
                            time            = now,
                            id              = fromGodown.godown_id,
                            godown_id       = fromGodown.godown_id,
                            counter_id      = counterId,
                            user_id         = staffId,
                            member          = billNo,
                            member_id       = billNo,
                            narration       = voucherNarration,
                            debit           = totalAmount,
                            credit          = 0.0
                        ),
                        tenant
                    )
                } catch (_: Exception) {}
                try {
                    apiService.createVoucherDetails(
                        TblVoucherDetailsRequest(
                            voucher_primary = voucherPrimary,
                            date            = today,
                            time            = now,
                            id              = toGodown.godown_id,
                            godown_id       = toGodown.godown_id,
                            counter_id      = counterId,
                            user_id         = staffId,
                            member          = billNo,
                            member_id       = billNo,
                            narration       = voucherNarration,
                            debit           = 0.0,
                            credit          = totalAmount
                        ),
                        tenant
                    )
                } catch (_: Exception) {}

                // ── 4. Ledger details (using godown IDs as ledger proxies) ───
                try {
                    apiService.insertSingleLedgerDetails(
                        listOf(
                            TblLedgerDetailIdRequest(
                                id           = fromGodown.godown_id,
                                bill_no      = billNo,
                                date         = today,
                                time         = now,
                                party_member = billNo,
                                party_id     = toGodown.godown_id,
                                member       = billNo,
                                member_id    = billNo,
                                purpose      = voucherNarration,
                                amount_in    = 0.0,
                                amount_out   = totalAmount
                            ),
                            TblLedgerDetailIdRequest(
                                id           = toGodown.godown_id,
                                bill_no      = billNo,
                                date         = today,
                                time         = now,
                                party_member = billNo,
                                party_id     = fromGodown.godown_id,
                                member       = billNo,
                                member_id    = billNo,
                                purpose      = voucherNarration,
                                amount_in    = totalAmount,
                                amount_out   = 0.0
                            )
                        ),
                        tenant
                    )
                } catch (_: Exception) {}

                // ── 5. Batch stock update (if batch enabled) ───────────────
                if (isBatchEnabled) {
                    for (ci in cartItems) {
                        if (ci.batchNumber.isNotBlank()) {
                            try {
                                apiService.updateStockQtyByBatchNumber(
                                    ci.batchNumber, ci.totalQty, tenant
                                )
                            } catch (_: Exception) {}
                        }
                    }
                }

                // ── 6. Auditing ────────────────────────────────────────────
                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id           = fromGodown.godown_id,
                            modify_date  = today,
                            modify_time  = now,
                            groups       = "NEW",
                            counter_id   = counterId,
                            user_id      = staffId,
                            created_date = today,
                            member       = billNo,
                            member_id    = billNo,
                            narration    = voucherNarration,
                            credit       = totalAmount,
                            debit        = totalAmount
                        ),
                        tenant
                    )
                } catch (_: Exception) {}

                _saveState.value = SaveState.Success(billNo)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
