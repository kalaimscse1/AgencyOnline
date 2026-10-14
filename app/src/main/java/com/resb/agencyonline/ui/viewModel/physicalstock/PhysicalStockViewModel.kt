package com.resb.agencyonline.ui.viewModel.physicalstock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.collections.get

@HiltViewModel
class PhysicalStockViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val items: List<InvItemMaster>,
            val ledgers: List<TblLedgerDetails>,
            val allMenuItems: List<TblMenuItemResponse>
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

    private val _physicalStockList = MutableStateFlow<List<InvPhysicalStockResponse>>(emptyList())
    val physicalStockList: StateFlow<List<InvPhysicalStockResponse>> = _physicalStockList.asStateFlow()

    private val _editingProductDetails =
        MutableStateFlow<List<InvProductDetailsResponse>>(emptyList())
    val editingProductDetails: StateFlow<List<InvProductDetailsResponse>> =
        _editingProductDetails.asStateFlow()

    private val _transactionEditorData = MutableStateFlow<TransactionEditorData?>(null)
    val transactionEditorData: StateFlow<TransactionEditorData?> = _transactionEditorData.asStateFlow()

    private val _availableTransactions = MutableStateFlow<List<InvTransactionResponse>>(emptyList())
    val availableTransactions: StateFlow<List<InvTransactionResponse>> = _availableTransactions.asStateFlow()

    private val _selectedTransaction = MutableStateFlow<InvTransactionResponse?>(null)
    val selectedTransaction: StateFlow<InvTransactionResponse?> = _selectedTransaction.asStateFlow()

    val itemMasters = _uiState.map { state ->
        if (state is UiState.Success) state.items else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerMasters = _uiState.map { state ->
        if (state is UiState.Success) state.ledgers else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadDetails()
    }

    fun loadDetails(billId: String? = null) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val items = apiService.getActiveSchemesByItem(tenant).body() ?: emptyList()
                val ledgers = try {
                    apiService.getAllLedgers(tenant).body() ?: emptyList()
                } catch (_: Exception) { emptyList() }
                
                val allMenuItems = try {
                    apiService.getMenuItemByIsInventory(tenant).body() ?: emptyList()
                } catch (_: Exception) { emptyList() }

                val allTransactions = try {
                    apiService.getAllInvTransactions(tenant)
                } catch (_: Exception) { emptyList() }

                val filtered = allTransactions.filter { trans ->
                    trans.transactionGroup?.voucher_type?.contains("Physical Stock", ignoreCase = true) == true &&
                    trans.status == true
                }
                _availableTransactions.value = filtered

                val selected = filtered.firstOrNull() ?: allTransactions.find {
                    it.transactionName?.contains("PHYSICAL STOCK", ignoreCase = true) == true
                }

                if (selected != null) {
                    selectTransaction(selected, billId)
                } else {
                    _transactionEditorData.value = loadTransactionEditorData(
                        apiService = apiService,
                        tenant = tenant,
                        transactionName = "Physical Stock",
                        fallbackTransactionId = "0L",
                        billId = billId
                    )
                }

                _uiState.value = UiState.Success(items, ledgers, allMenuItems)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load data")
            }
        }
    }

    fun selectTransaction(transaction: InvTransactionResponse, billId: String? = null) {
        _selectedTransaction.value = transaction
        viewModelScope.launch {
            val tenant = sessionManager.getCompanyCode() ?: ""
            _transactionEditorData.value = loadTransactionEditorData(
                apiService = apiService,
                tenant = tenant,
                transactionId = transaction.transactionId,
                transactionName = "Physical Stock",
                fallbackTransactionId = "0L",
                billId = billId
            )
        }
    }

    fun updateTransactionSetting(settingId: String, value: String) {
        val current = _transactionEditorData.value ?: return
        _transactionEditorData.value = current.copy(
            values = current.values + (settingId to value)
        )
    }

    fun loadPhysicalStockList() {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getAllInvPhysicalStocks(tenant)
                if (response.isSuccessful) {
                    _physicalStockList.value = response.body() ?: emptyList()
                }
            } catch (_: Exception) {}
        }
    }

    fun loadProductDetails(billNo: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getInvProductDetailsByMemberId(billNo, tenant)
                _editingProductDetails.value =
                    if (response.isSuccessful) response.body().orEmpty() else emptyList()
            } catch (_: Exception) {
                _editingProductDetails.value = emptyList()
            }
        }
    }

    fun deleteProductEntry(billNo: String, productMasterId: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val matching = _editingProductDetails.value.filter {
                    it.member_id == billNo &&
                        it.productMaster.product_master_id == productMasterId
                }
                matching.forEach { detail ->
                    apiService.updateInvProductDetailsByActive(
                        detail.product_details_id,
                        productMasterId,
                        tenant
                    )
                }
                _editingProductDetails.value = _editingProductDetails.value.filterNot {
                    it.productMaster.product_master_id == productMasterId
                }
            } catch (_: Exception) {
                // Keep the existing edit screen state if the soft-delete request fails.
            }
        }
    }

    fun loadBatchesForItem(itemId: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                _batches.value = apiService.getAllBatches(itemId, tenant).body() ?: emptyList()
            } catch (_: Exception) {
                _batches.value = emptyList()
            }
        }
    }

    fun loadMenuItemForSelection(itemId: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getMenuItemById(itemId, tenant)
                if (response.isSuccessful) {
                    _selectedMenuItemResponse.value = response.body()
                }
            } catch (_: Exception) {
                _selectedMenuItemResponse.value = null
            }
        }
    }

    fun clearSelectedMenuItemResponse() {
        _selectedMenuItemResponse.value = null
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    /**
     * Save a Physical Stock session.
     */
    fun savePhysicalStock(
        ledger: TblLedgerDetails?,
        cartItems: List<PhysicalStockCartItem>,
        remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false
                val isProductEnabled = sessionManager.getInventorySetting()?.product ?: false

                // ── 1. Generate bill number ────────────────────────────────
                val billNo: String = try {
                    val map = apiService.getOrderNo(tenant, counterId, "Physical Stock")
                    map["order_master_id"] ?: "PS-${System.currentTimeMillis()}"
                } catch (_: Exception) {
                    "PS-${System.currentTimeMillis()}"
                }
                val voucher = apiService.getVoucherByCounterId(sessionManager.getUser()?.counter_id?:"",sessionManager.getCompanyCode()?:"","PHYSICAL_STOCK").body()!!

                // ── 2. Resolve PHYSICAL_STOCK transaction ID ───────────────
                val transactionId: Long = try {
                    apiService.getAllInvTransactions(tenant)
                        .find { it.transactionGroup?.voucher_type?.uppercase() == "Physical Stock" && it.status == true }
                        ?.transactionId?.toLongOrNull() ?: 0L
                } catch (_: Exception) { 0L }

                val partyId = ledger?.ledger_id ?:""
                val today = getCurrentDateModern()
                val now = getCurrentTimeModern()

                // ── 3. Post each line item ─────────────────────────────────
                cartItems.forEachIndexed { index, cartItem ->
                    val sno = (index + 1).toString()
                    val menu = cartItem.menuItemResponse
                    val itemId = menu.menu_item_id
                    val effectiveBatchId = if (isBatchEnabled) cartItem.batchId else "B1"

                    // 3a. Physical stock line record
                    try {
                         apiService.addInvPhysicalStock(
                            InvPhysicalStockRequest(
                                item_id       = itemId,
                                batch_id      = effectiveBatchId,
                                godown_id     = sessionManager.getUser()?.godown?.godown_id ?: "",
                                party_id      = partyId,
                                transaction_id = transactionId.toString(),
                                physical_date = today,
                                member        = voucher.voucher_id,
                                member_id     = billNo,
                                bill          = sno,
                                purpose       = remarks.ifBlank { "PHYSICAL STOCK" },
                                rate          = cartItem.rate,
                                stock         = cartItem.stockQty,
                                actual        = cartItem.actualQty,
                                sales         = cartItem.salesRate,
                                stock_weight  = 0.0,
                                actual_weight = 0.0,
                                sales_weight  = 0.0,
                                tax           = cartItem.taxAmount,
                                amount        = cartItem.amount,
                                is_active     = true
                            ),
                            tenant
                        )
                    } catch (_: Exception) { }

                    // 3b. Handle Serialized Products (IMEI/Serial No)
                    if (isProductEnabled && menu.show_product && cartItem.productEntries.isNotEmpty()) {
                        for (entry in cartItem.productEntries) {
                            try {
                                // Insert into product master (defines the unique item)
                                val masterResp = apiService.createInvProductMaster(
                                    InvProductMasterRequest(
                                        product_master_id = "",
                                        product_no = entry.imeiOrSerial,
                                        model = entry.model,
                                        color = entry.color,
                                        description = entry.description,
                                        item_id = itemId,
                                        is_active = true
                                    ), tenant
                                )
                                
                                 val productMasterId = if (masterResp.isSuccessful) masterResp.body()?.product_master_id ?: "" else ""
                                
                                 if (productMasterId.isNotEmpty()) {
                                    // Insert into product details (records the movement/session)
                                    apiService.createInvProductDetails(
                                        InvProductDetailsRequest(
                                            product_master_id = productMasterId,
                                            ledger_id = partyId,
                                            godown_id = sessionManager.getUser()?.godown?.godown_id ?: "",
                                            product_date = today,
                                            member = voucher.voucher_name,
                                            member_id = billNo,
                                            bill_no = billNo,
                                            purpose = "PHYSICAL STOCK",
                                            bagin = 1.0, // Treat as addition to stock
                                            bagout = 0.0,
                                            is_active = true,
                                            batch_id = effectiveBatchId,
                                            row = itemId
                                        ), tenant
                                    )
                                }
                            } catch (_: Exception) { }
                        }
                    }

                    // 3c. Adjust item master stock (actual - book)
                    val stockDiff = cartItem.actualQty - cartItem.stockQty
                    try {
                        if (stockDiff > 0) {
                            apiService.updateStockPlus(itemId, stockDiff, tenant)
                        } else if (stockDiff < 0) {
                            apiService.updateStockMinus(itemId, -stockDiff, tenant)
                        }
                    } catch (_: Exception) { }

                    // 3d. Update batch stock if batch enabled
                    if (isBatchEnabled && cartItem.batchNumber.isNotBlank()) {
                        try {
                            apiService.updateStockQtyByBatchNumber(
                                cartItem.batchNumber,
                                cartItem.actualQty,
                                tenant
                            )
                        } catch (_: Exception) { }
                    }

                    // 3e. Item details movement record
                    try {
                        apiService.createBulkItemDetails(
                            listOf(
                                TblItemDetailsRequest(
                                    item_id      = itemId,
                                    godown_id    = sessionManager.getUser()?.godown?.godown_id ?:"",
                                    party_member = billNo,
                                    party_id     = partyId,
                                    bill_no      = billNo,
                                    date         = today,
                                    member       = voucher.voucher_id,
                                    member_id    = billNo,
                                    bag_per_amt  = 0.0,
                                    bag_in       = if (stockDiff > 0) stockDiff else 0.0,
                                    bag_out      = if (stockDiff < 0) stockDiff else 0.0,
                                    weight_in    = if (stockDiff > 0) stockDiff else 0.0,
                                    weight_out   = if (stockDiff < 0) stockDiff else 0.0,
                                    amount_in    = if (stockDiff > 0) cartItem.amount else 0.0,
                                    amount_out   = if (stockDiff < 0) cartItem.amount else 0.0,
                                    transaction_id = transactionId.toString()
                                )
                            ),
                            tenant
                        )
                    } catch (_: Exception) { }
                }

                val totalNetAmount = cartItems.sumOf { it.amount + it.taxAmount }

                // ── 4. Save Transaction Settings ───────────────────────────
                _transactionEditorData.value?.let { editorData ->
                    val settingDetails = editorData.settings.mapNotNull { setting ->
                        val value = editorData.values[setting.row]
                        if (value != null && setting.id != null) {
                            InvTransactionDetailsRequest(
                                transactionId = editorData.transactionId,
                                transactionDate = today,
                                member = voucher.voucher_name,
                                memberId = billNo,
                                billNo = billNo,
                                name = setting.name,
                                percentage = BigDecimal.ZERO,
                                amount = value,
                                dataType = setting.dataType,
                                locked = setting.locked,
                                tableName = setting.tableName,
                                accounts = setting.accounts,
                                col_name = setting.col_name,
                                isActive = true
                            )
                        } else null
                    }
                    if (settingDetails.isNotEmpty()) {
                        apiService.addAllInvTransactionDetails(settingDetails, tenant)
                    }
                }

                // ── 5. Ledger details ──────────────────────────────────────
                if (ledger != null) {
                    // ── 6. Update ledger balance ───────────────────────────
                    try {
                        val currentBalance = ledger.opening_balance.toSafeDouble()
                        apiService.updateLedgerBalance(
                            id      = partyId,
                            request = TblInvLedgerBalance(
                                 ledger_id = partyId,
                                 balance   = currentBalance + totalNetAmount
                            ),
                            tenantId = tenant
                        )
                    } catch (_: Exception) { }
                }

                // ── 7. Auditing ────────────────────────────────────────────
                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id           = partyId,
                            modify_date  = today,
                            modify_time  = now,
                            groups       = "NEW",
                            counter_id   = counterId,
                            user_id      = staffId,
                            created_date = today,
                            member       = voucher.voucher_id,
                            member_id    = billNo,
                            narration    = "PHYSICAL STOCK - $billNo",
                            credit       = 0.0,
                            debit        = totalNetAmount
                        ),
                        tenant
                    )
                } catch (_: Exception) { }

                _saveState.value = SaveState.Success(billNo)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }

    /**
     * Update a Physical Stock session.
     */
    fun updatePhysicalStock(
        billNo: String,
        ledger: TblLedgerDetails?,
        cartItems: List<PhysicalStockCartItem>,
        remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false

                val transactionId: Long = try {
                    apiService.getAllInvTransactions(tenant)
                        .find { it.transactionName?.contains("Physical Stock", ignoreCase = true) == true }
                        ?.transactionId?.toLongOrNull() ?: 0L
                } catch (_: Exception) { 0L }

                val partyId = ledger?.ledger_id?.toLong() ?: 0L
                val today = getCurrentDateModern()
                val voucher = apiService.getVoucherByCounterId(sessionManager.getUser()?.counter_id?:"",sessionManager.getCompanyCode()?:"","PHYSICAL_STOCK").body()!!

                // Fetch original records to calculate stock differences
                val originalEntries = apiService.getAllInvPhysicalStocks(tenant).body()?.filter { it.member_id == billNo } ?: emptyList()

                for (indexedValue in cartItems.withIndex()) {
                    val index = indexedValue.index
                    val cartItem = indexedValue.value
                    val sno = (index + 1).toString()
                    val menu = cartItem.menuItemResponse
                    val itemId = menu.menu_item_id
                    val originalEntry = originalEntries.find { it.physical_stock_id == cartItem.physicalStockId }
                    val effectiveBatchId = if (isBatchEnabled) cartItem.batchId else "B1"

                    // 1. Update Physical stock line record
                    try {
                        val request = InvPhysicalStockRequest(
                            physical_stock_id = cartItem.physicalStockId,
                            item_id       = itemId,
                            batch_id      = effectiveBatchId,
                            godown_id     = (sessionManager.getUser()?.godown?.godown_id ?:1L).toString(),
                            party_id      = partyId.toString(),
                            transaction_id = transactionId.toString(),
                            physical_date = today,
                            member        = originalEntry?.member ?: "1",
                            member_id     = billNo,
                            bill          = sno,
                            purpose       = remarks.ifBlank { "PHYSICAL STOCK" },
                            rate          = cartItem.rate,
                            stock         = cartItem.stockQty,
                            actual        = cartItem.actualQty,
                            sales         = cartItem.salesRate,
                            stock_weight  = 0.0,
                            actual_weight = 0.0,
                            sales_weight  = 0.0,
                            tax           = cartItem.taxAmount,
                            amount        = cartItem.amount,
                            is_active     = true
                        )
                        
                        if (cartItem.physicalStockId != 0L) {
                            apiService.updateInvPhysicalStock(cartItem.physicalStockId, request, tenant)
                        } else {
                            apiService.addInvPhysicalStock(request, tenant)
                        }
                    } catch (_: Exception) { }

                    // 2. Adjust item master stock based on ACTUAL change
                    if (originalEntry != null) {
                        val actualDiff = cartItem.actualQty - originalEntry.actual
                        if (actualDiff != 0.0) {
                            try {
                                if (actualDiff > 0) {
                                     apiService.updateStockPlus(itemId, actualDiff, tenant)
                                } else {
                                     apiService.updateStockMinus(itemId, -actualDiff, tenant)
                                }
                            } catch (_: Exception) { }
                            
                            // Update batch stock if applicable
                            if (isBatchEnabled && cartItem.batchNumber.isNotBlank()) {
                                try {
                                    // Note: updateStockQtyByBatchNumber seems to set absolute qty, not relative.
                                    // If it sets absolute, then it's just:
                                    apiService.updateStockQtyByBatchNumber(cartItem.batchNumber, cartItem.actualQty, tenant)
                                } catch (_: Exception) { }
                            }
                        }
                    }
                }

                // Update Transaction Settings
                _transactionEditorData.value?.let { editorData ->
                    val settingDetails = editorData.settings.mapNotNull { setting ->
                        val value = editorData.values[setting.row]
                        if (value != null && setting.id != null) {
                            InvTransactionDetailsRequest(
                                transactionId = editorData.transactionId,
                                transactionDate = today,
                                member = voucher.voucher_name,
                                memberId = billNo,
                                billNo = billNo,
                                name = setting.name,
                                percentage = BigDecimal.ZERO,
                                amount = value,
                                dataType = setting.dataType,
                                locked = setting.locked,
                                tableName = setting.tableName,
                                accounts = setting.accounts,
                                col_name = setting.col_name,
                                isActive = true
                            )
                        } else null
                    }
                    if (settingDetails.isNotEmpty()) {
                        apiService.addAllInvTransactionDetails(settingDetails, tenant)
                    }
                }

                _saveState.value = SaveState.Success(billNo)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}

private fun InvPhysicalStockResponse.toRequest(): InvPhysicalStockRequest {
    return InvPhysicalStockRequest(
        physical_stock_id = physical_stock_id,
        item_id = item.menu_item_id,
        batch_id = batch.batch_id,
        godown_id = godown.godown_id,
        party_id = party.ledger_id,
        transaction_id = transaction.transactionId ?: "0",
        physical_date = physical_date,
        member = member,
        member_id = member_id,
        bill = bill,
        purpose = purpose,
        rate = rate,
        stock = stock,
        actual = actual,
        sales = sales,
        stock_weight = stock_weight,
        actual_weight = actual_weight,
        sales_weight = sales_weight,
        tax = tax,
        amount = amount,
        is_active = is_active
    )
}
