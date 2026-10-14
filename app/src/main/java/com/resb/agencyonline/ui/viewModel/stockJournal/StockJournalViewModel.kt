package com.resb.agencyonline.ui.viewModel.stockJournal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.math.BigDecimal
import kotlin.collections.get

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

    sealed class ItemActionState {
        object Idle : ItemActionState()
        object Saving : ItemActionState()
        object Success : ItemActionState()
        data class Error(val message: String) : ItemActionState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _itemActionState = MutableStateFlow<ItemActionState>(ItemActionState.Idle)
    val itemActionState: StateFlow<ItemActionState> = _itemActionState.asStateFlow()

    private val _batches = MutableStateFlow<List<TblBatchResponse>>(emptyList())
    val batches: StateFlow<List<TblBatchResponse>> = _batches.asStateFlow()

    private val _selectedMenuItemResponse = MutableStateFlow<TblMenuItemResponse?>(null)
    val selectedMenuItemResponse: StateFlow<TblMenuItemResponse?> = _selectedMenuItemResponse.asStateFlow()

    private val _journalList = MutableStateFlow<List<TblVoucherDetailsResponse>>(emptyList())
    val journalList: StateFlow<List<TblVoucherDetailsResponse>> = _journalList.asStateFlow()

    // For editing
    private val _editingJournalItems = MutableStateFlow<List<TblItemDetailsResponse>>(emptyList())
    val editingJournalItems: StateFlow<List<TblItemDetailsResponse>> = _editingJournalItems.asStateFlow()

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

    val itemMasters = _uiState.map { s -> if (s is UiState.Success) s.items else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val godowns = _uiState.map { s -> if (s is UiState.Success) s.godowns else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { loadDetails() }

    fun loadDetails(billId: String? = null) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val items = apiService.getActiveSchemesByItem(tenant).body() ?: emptyList()
                val godowns = try {
                    apiService.getAllGodowns(tenant).body()?.filter { it.is_active } ?: emptyList()
                } catch (_: Exception) { emptyList() }

                val allTransactions = try {
                    apiService.getAllInvTransactions(tenant)
                } catch (_: Exception) { emptyList() }

                val filtered = allTransactions.filter { trans ->
                    trans.transactionGroup?.voucher_type?.contains("Stock Journal", ignoreCase = true) == true &&
                    trans.status == true
                }
                _availableTransactions.value = filtered

                val selected = filtered.firstOrNull() ?: allTransactions.find {
                    it.transactionName?.contains("STOCK JOURNAL", ignoreCase = true) == true
                }

                if (selected != null) {
                    selectTransaction(selected, billId)
                } else {
                    _transactionEditorData.value = loadTransactionEditorData(
                        apiService = apiService,
                        tenant = tenant,
                        transactionName = "Stock Journal",
                        fallbackTransactionId = "33L",
                        billId = billId
                    )
                }

                _uiState.value = UiState.Success(items, godowns)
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
                transactionName = "Stock Journal",
                fallbackTransactionId = "33L",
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

    fun loadJournalList() {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val resp = apiService.getAllVoucherDetails(tenant)
                if (resp.isSuccessful) {
                    // Filter by narration to find Stock Journals
                    _journalList.value = resp.body()?.filter { 
                        it.narration.contains("Stock Journal", ignoreCase = true)
                    }?.distinctBy { it.member_id } ?: emptyList()
                }
            } catch (_: Exception) {}
        }
    }

    fun loadJournalDetails(billNo: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                _editingJournalItems.value = emptyList()

                val response = apiService.getAllItemDetailsByMemberId(billNo, tenant)
                if (response.isSuccessful) {
                    _editingJournalItems.value = response.body().orEmpty()
                }
            } catch (_: Exception) {
                _editingJournalItems.value = emptyList()
            }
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
                    it.member_id == billNo &&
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
            } catch (_: Exception) { _batches.value = emptyList() }
        }
    }

    fun loadMenuItemForSelection(itemId: String) {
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

    fun resetItemActionState() { _itemActionState.value = ItemActionState.Idle }

    private fun itemDetailsRequest(item: TblItemDetailsResponse) =
        TblItemDetailsRequest(
            id = item.id,
            item_id = item.item.menu_item_id,
            godown_id = item.godown_id,
            party_member = item.party_member,
            party_id = item.party_id,
            bill_no = item.bill_no,
            date = item.date,
            member = item.member,
            member_id = item.member_id,
            bag_per_amt = item.bag_per_amt,
            bag_in = item.bag_in,
            bag_out = item.bag_out,
            weight_in = item.weight_in,
            weight_out = item.weight_out,
            amount_in = item.amount_in,
            amount_out = item.amount_out,
            transaction_id = _selectedTransaction.value?.transactionId?:""
        )

    fun deleteJournalItem(item: TblItemDetailsResponse) {
        viewModelScope.launch {
            _itemActionState.value = ItemActionState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.deleteItemDetails(item.id, tenant)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to delete item details")
                }
                _editingJournalItems.value =
                    _editingJournalItems.value.filterNot { it.id == item.id }
                _itemActionState.value = ItemActionState.Success
            } catch (e: Exception) {
                _itemActionState.value =
                    ItemActionState.Error(e.message ?: "Unable to delete item")
            }
        }
    }

    fun deleteJournalItemPair(billNo: String, itemId: String) {
        viewModelScope.launch {
            _itemActionState.value = ItemActionState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val matchingItems = _editingJournalItems.value.filter {
                    it.member_id == billNo && it.item.menu_item_id == itemId
                }
                matchingItems.forEach { item ->
                    val response = apiService.deleteItemDetails(item.id, tenant)
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Unable to delete item details")
                    }
                }
                _editingProductDetails.value
                    .filter { it.member_id == billNo && it.row == itemId && it.is_active }
                    .forEach { detail ->
                        apiService.updateInvProductDetailsByActive(
                            detail.product_details_id,
                            detail.productMaster.product_master_id,
                            tenant
                        )
                    }
                _editingProductDetails.value = _editingProductDetails.value.filterNot {
                    it.member_id == billNo && it.row == itemId
                }
                _editingJournalItems.value = _editingJournalItems.value.filterNot {
                    it.item.menu_item_id == itemId
                }
                _itemActionState.value = ItemActionState.Success
            } catch (e: Exception) {
                _itemActionState.value =
                    ItemActionState.Error(e.message ?: "Unable to delete item")
            }
        }
    }

    fun updateJournalItem(item: TblItemDetailsResponse) {
        viewModelScope.launch {
            _itemActionState.value = ItemActionState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.updateItemDetails(
                    item.id,
                    itemDetailsRequest(item),
                    tenant
                )
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to update item details")
                }
                _editingJournalItems.value = _editingJournalItems.value.map {
                    if (it.id == item.id) item else it
                }
                _itemActionState.value = ItemActionState.Success
            } catch (e: Exception) {
                _itemActionState.value =
                    ItemActionState.Error(e.message ?: "Unable to update item")
            }
        }
    }

    fun updateJournalItems(items: List<TblItemDetailsResponse>) {
        viewModelScope.launch {
            _itemActionState.value = ItemActionState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                items.forEach { item ->
                    val response = apiService.updateItemDetails(
                        item.id,
                        itemDetailsRequest(item),
                        tenant
                    )
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Unable to update item details")
                    }
                }
                _editingJournalItems.value = _editingJournalItems.value.map { current ->
                    items.firstOrNull { it.id == current.id } ?: current
                }
                _itemActionState.value = ItemActionState.Success
            } catch (e: Exception) {
                _itemActionState.value =
                    ItemActionState.Error(e.message ?: "Unable to update items")
            }
        }
    }

    /**
     * Updates the journal item rows and reconciles serialized-product
     * transaction rows for the same journal.
     *
     * Product masters are looked up by item and product number and are never
     * recreated or changed here. This method only adds missing movement rows
     * and soft-deletes rows that were removed from the edit dialog.
     */
    fun updateJournalItemsWithProductDetails(
        billNo: String,
        items: List<TblItemDetailsResponse>,
        productEntriesByItem: Map<String, List<ProductEntry>>,
        productItemIds: Set<String>,
        fromGodown: TblGodown?,
        toGodown: TblGodown?,
        date: String,
        member: String
    ) {
        viewModelScope.launch {
            _itemActionState.value = ItemActionState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                items.forEach { item ->
                    val response = apiService.updateItemDetails(
                        item.id,
                        itemDetailsRequest(item),
                        tenant
                    )
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Unable to update item details")
                    }
                }

                _editingJournalItems.value = _editingJournalItems.value.map { current ->
                    items.firstOrNull { it.id == current.id } ?: current
                }

                if (sessionManager.getInventorySetting()?.product == true &&
                    fromGodown != null &&
                    toGodown != null &&
                    productItemIds.isNotEmpty()
                ) {
                    reconcileJournalProductDetails(
                        billNo = billNo,
                        productEntriesByItem = productEntriesByItem,
                        productItemIds = productItemIds,
                        fromGodown = fromGodown,
                        toGodown = toGodown,
                        date = date,
                        member = member,
                        tenant = tenant
                    )
                }

                // Update Transaction Settings
                _transactionEditorData.value?.let { editorData ->
                    val settingDetails = editorData.settings.mapNotNull { setting ->
                        val value = editorData.values[setting.row]
                        if (value != null && setting.id != null) {
                            InvTransactionDetailsRequest(
                                transactionId = editorData.transactionId,
                                transactionDate = date,
                                member = member,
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

                // Update Voucher Details
                try {
                    val newTotalAmount = items.filter { it.amount_out > 0.0 }.sumOf { it.amount_out }.let {
                        if (it > 0.0) it else items.sumOf { item -> item.amount_in }
                    }
                    val existingVouchers = apiService.getAllVoucherDetails(tenant)
                        .body().orEmpty()
                        .filter { it.member_id == billNo || it.narration.contains(billNo) }

                    val staffId = sessionManager.getUser()?.staff_id ?: ""
                    val counterId = sessionManager.getUser()?.counter_id ?: ""
                    val now = getCurrentTimeModern()

                    if (existingVouchers.isNotEmpty()) {
                        val existing = existingVouchers.first()
                        val toGodownLedgerId = if (toGodown != null) {
                            try { apiService.getLedgerByName(toGodown.godown_name, tenant).body()?.ledger_id ?: existing.ledger.ledger_id } catch (_: Exception) { existing.ledger.ledger_id }
                        } else existing.ledger.ledger_id

                        val updateReq = TblVoucherDetailsRequest(
                            voucher_details_id = existing.voucher_details_id,
                            voucher_primary = existing.member.ifBlank { member },
                            voucher_date = date,
                            voucher_time = now,
                            id = toGodownLedgerId,
                            godown_id = fromGodown?.godown_id ?: existing.godown.godown_id,
                            counter_id = counterId.ifBlank { existing.counter.counter_id },
                            user_id = staffId.ifBlank { existing.user.staff_id },
                            member = member.ifBlank { existing.member },
                            member_id = billNo,
                            narration = existing.narration.ifBlank { "STOCK JOURNAL - $billNo" },
                            debit = newTotalAmount,
                            credit = 0.0
                        )
                        apiService.updateVoucherDetails(existing.voucher_details_id, updateReq, tenant)
                    } else {
                        val toGodownLedgerId = if (toGodown != null) {
                            try { apiService.getLedgerByName(toGodown.godown_name, tenant).body()?.ledger_id ?: "1" } catch (_: Exception) { "1" }
                        } else "1"

                        val createReq = TblVoucherDetailsRequest(
                            voucher_details_id = 0L,
                            voucher_primary = member,
                            voucher_date = date,
                            voucher_time = now,
                            id = toGodownLedgerId,
                            godown_id = fromGodown?.godown_id ?: "1",
                            counter_id = counterId,
                            user_id = staffId,
                            member = member,
                            member_id = billNo,
                            narration = "STOCK JOURNAL - $billNo",
                            debit = newTotalAmount,
                            credit = 0.0
                        )
                        apiService.createVoucherDetails(createReq, tenant)
                    }
                } catch (_: Exception) {}

                _itemActionState.value = ItemActionState.Success
            } catch (e: Exception) {
                _itemActionState.value =
                    ItemActionState.Error(e.message ?: "Unable to update items")
            }
        }
    }

    private suspend fun reconcileJournalProductDetails(
        billNo: String,
        productEntriesByItem: Map<String, List<ProductEntry>>,
        productItemIds: Set<String>,
        fromGodown: TblGodown,
        toGodown: TblGodown,
        date: String,
        member: String,
        tenant: String
    ) {
        val existing = apiService.getInvProductDetailsByMemberId(billNo, tenant)
            .body()
            .orEmpty()
            .filter { it.is_active && it.member_id == billNo }
        val desiredCodesByItem = productItemIds.associateWith { itemId ->
            productEntriesByItem[itemId]
                .orEmpty()
                .map { it.imeiOrSerial.trim() }
                .filter { it.isNotBlank() }
                .toSet()
        }

        // Remove only this journal's movement rows. The product master and
        // its product number remain intact for future transactions.
        existing
            .filter {
                it.row in productItemIds &&
                    it.productMaster.product_no !in desiredCodesByItem[it.row].orEmpty()
            }
            .forEach { detail ->
                apiService.updateInvProductDetailsByActive(
                    id = detail.product_details_id,
                    productMasterId = detail.productMaster.product_master_id,
                    tenantId = tenant
                )
            }

        val remaining = existing
            .filter {
                it.row in productItemIds &&
                    it.productMaster.product_no in desiredCodesByItem[it.row].orEmpty()
            }
            .groupBy { it.row to it.productMaster.product_master_id }

        val fromLedger = apiService.getLedgerByName(fromGodown.godown_name, tenant)
            .body() ?: return
        
        val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true

        for (itemId in productItemIds) {
            for (entry in productEntriesByItem[itemId].orEmpty()) {
                val productNo = entry.imeiOrSerial.trim()
                if (productNo.isBlank()) continue

                // Never create a master from the edit flow. A selected
                // product must already have its original master/code.
                val master = apiService
                    .getInvProductMasterByProductNo(productNo, tenant)
                    .body()
                    .orEmpty()
                    .firstOrNull {
                        it.productMaster.item.menu_item_id == itemId &&
                            it.productMaster.is_active
                    }
                    ?.productMaster ?: continue

                val movementRows = remaining[itemId to master.product_master_id].orEmpty()
                val hasOut = movementRows.any { it.purpose.contains("(OUT)", ignoreCase = true) }
                val hasIn = movementRows.any { it.purpose.contains("(IN)", ignoreCase = true) }
                val originalBatchId = movementRows.firstOrNull()?.batch?.batch_number ?: ""
                val effectiveBatchId = if (isBatchEnabled) originalBatchId else "B1"

                val common = InvProductDetailsRequest(
                    product_master_id = master.product_master_id,
                    ledger_id = fromLedger.ledger_id.toString(),
                    godown_id = fromGodown.godown_id.toString(),
                    product_date = date,
                    member = member,
                    member_id = billNo,
                    bill_no = billNo,
                    row = itemId,
                    batch_id = effectiveBatchId,
                    is_active = true
                )

                if (!hasOut) {
                    apiService.createInvProductDetails(
                        common.copy(
                            godown_id = fromGodown.godown_id.toString(),
                            purpose = "STOCK JOURNAL (OUT)",
                            bagin = 0.0,
                            bagout = 1.0
                        ),
                        tenant
                    )
                }
                if (!hasIn) {
                    apiService.createInvProductDetails(
                        common.copy(
                            godown_id = toGodown.godown_id.toString(),
                            purpose = "STOCK JOURNAL (IN)",
                            bagin = 1.0,
                            bagout = 0.0
                        ),
                        tenant
                    )
                }
            }
        }

        _editingProductDetails.value =
            apiService.getInvProductDetailsByMemberId(billNo, tenant).body().orEmpty()
    }

    fun addJournalItem(
        billNo: String,
        fromGodown: TblGodown,
        toGodown: TblGodown,
        menuItem: TblMenuItemResponse,
        quantity: Double,
        rate: Double,
        voucherPrimary: String,
        date: String
    ) {
        viewModelScope.launch {
            _itemActionState.value = ItemActionState.Saving
            try {
                val transactionId = _selectedTransaction.value?.transactionId?:""
                val tenant = sessionManager.getCompanyCode() ?: ""
                val amount = quantity * rate
                val requests = listOf(
                    TblItemDetailsRequest(
                        item_id = menuItem.menu_item_id,
                        godown_id = fromGodown.godown_id,
                        party_member = billNo,
                        party_id = fromGodown.godown_id,
                        bill_no = billNo,
                        date = date,
                        member = voucherPrimary,
                        member_id = billNo,
                        bag_per_amt = rate,
                        bag_in = 0.0,
                        bag_out = quantity,
                        weight_in = 0.0,
                        weight_out = 0.0,
                        amount_in = 0.0,
                        amount_out = amount,
                        transaction_id = transactionId
                    ),
                    TblItemDetailsRequest(
                        item_id = menuItem.menu_item_id,
                        godown_id = toGodown.godown_id,
                        party_member = billNo,
                        party_id = fromGodown.godown_id,
                        bill_no = billNo,
                        date = date,
                        member = voucherPrimary,
                        member_id = billNo,
                        bag_per_amt = rate,
                        bag_in = quantity,
                        bag_out = 0.0,
                        weight_in = 0.0,
                        weight_out = 0.0,
                        amount_in = amount,
                        amount_out = 0.0,
                        transaction_id = transactionId
                    )
                )
                val response = apiService.createBulkItemDetails(requests, tenant)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to add item details")
                }
                loadJournalDetails(billNo)
                _itemActionState.value = ItemActionState.Success
            } catch (e: Exception) {
                _itemActionState.value =
                    ItemActionState.Error(e.message ?: "Unable to add item")
            }
        }
    }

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
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?:""
                val isProductEnabled = sessionManager.getInventorySetting()?.product ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true

                val today = getCurrentDateModern()
                val now = getCurrentTimeModern()

                val billNo: String = _selectedTransaction.value?.transactionGroup?.voucher_prefix + _selectedTransaction.value?.transactionGroup?.starting_no
                val transactionId = _selectedTransaction.value?.transactionId?:""

//                val voucher = apiService.getVoucherByCounterId(sessionManager.getUser()?.counter_id?:"",sessionManager.getCompanyCode()?:"","STOCK_JOURNAL").body()!!
                val totalAmount = cartItems.sumOf { it.amount }
                val fromGodownLedger = apiService.getLedgerByName(fromGodown.godown_name, tenant).body()!!
                val toGodownLedger = apiService.getLedgerByName(toGodown.godown_name, tenant).body()!!
                
                val itemDetailRequests = cartItems.flatMap { ci ->
                    listOf(
                        TblItemDetailsRequest(
                            item_id      = ci.item.itemId ?: ci.menuItemResponse.menu_item_id,
                            godown_id    = fromGodown.godown_id,
                            party_member = billNo,
                            party_id     = fromGodownLedger.ledger_id,
                            bill_no      = billNo,
                            date         = today,
                            member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                            member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                            bag_per_amt  = 0.0,
                            bag_in       = 0.0,
                            bag_out      = ci.totalQty,
                            weight_in    = 0.0,
                            weight_out   = 0.0,
                            amount_in    = 0.0,
                            amount_out   = ci.amount,
                            transaction_id = transactionId
                        ),
                        TblItemDetailsRequest(
                            item_id      = ci.item.itemId ?: ci.menuItemResponse.menu_item_id,
                            godown_id    = toGodown.godown_id,
                            party_member = billNo,
                            party_id     = fromGodownLedger.ledger_id,
                            bill_no      = billNo,
                            date         = today,
                            member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                            member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                            bag_per_amt  = 0.0,
                            bag_in       = ci.totalQty,
                            bag_out      = 0.0,
                            weight_in    = 0.0,
                            weight_out   = 0.0,
                            amount_in    = ci.amount,
                            amount_out   = 0.0,
                            transaction_id = transactionId
                        )
                    )
                }
                apiService.createBulkItemDetails(itemDetailRequests, tenant)

                // Insert Product details for movements
                if (isProductEnabled) {
                    for (ci in cartItems) {
                        if (ci.menuItemResponse.show_product && ci.productEntries.isNotEmpty()) {
                            val effectiveBatchId = if (isBatchEnabled) ci.batchNumber else "B1"
                            for (entry in ci.productEntries) {
                                try {
                                    // We assume the master already exists for Stock Journal (Transfer).
                                    // If it doesn't, we'd need to fetch or create it.
                                    // Fetch by product_no
                                    val masterResponse = apiService.getInvProductMasterByProductNo(entry.imeiOrSerial, tenant)
                                     val itemId = ci.item.itemId ?: ci.menuItemResponse.menu_item_id
                                     val masterId = masterResponse.body()
                                         ?.firstOrNull {
                                              it.productMaster.item.menu_item_id == itemId &&
                                                 it.productMaster.is_active
                                         }
                                         ?.productMaster
                                         ?.product_master_id
                                          ?: ""

                                     if (masterId.isNotEmpty()) {
                                        // OUT from source
                                        apiService.createInvProductDetails(
                                            InvProductDetailsRequest(
                                                product_master_id = masterId,
                                                ledger_id = fromGodownLedger.ledger_id,
                                                godown_id = fromGodown.godown_id,
                                                product_date = today,
                                                member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                                                member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                                                bill_no = billNo,
                                                purpose = "STOCK JOURNAL (OUT)",
                                                bagin = 0.0,
                                                bagout = 1.0,
                                                is_active = true,
                                                batch_id = effectiveBatchId,
                                                row = itemId
                                            ), tenant
                                        )
                                        // IN to destination
                                        apiService.createInvProductDetails(
                                            InvProductDetailsRequest(
                                                product_master_id = masterId,
                                                ledger_id = fromGodownLedger.ledger_id,
                                                godown_id = toGodown.godown_id,
                                                product_date = today,
                                                member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                                                member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                                                bill_no = billNo,
                                                purpose = "STOCK JOURNAL (IN)",
                                                bagin = 1.0,
                                                bagout = 0.0,
                                                is_active = true,
                                                batch_id = effectiveBatchId,
                                                row = itemId
                                            ), tenant
                                        )
                                    }
                                } catch (_: Exception) {}
                            }
                        }
                    }
                }

                // Save Transaction Settings
                _transactionEditorData.value?.let { editorData ->
                    val settingDetails = editorData.settings.mapNotNull { setting ->
                        val value = editorData.values[setting.row]
                        if (value != null && setting.id != null) {
                            InvTransactionDetailsRequest(
                                transactionId = editorData.transactionId,
                                transactionDate = today,
                                member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                                memberId    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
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

                val voucherNarration = remarks.ifBlank { "STOCK JOURNAL - $billNo" }

                val voucherNameStr = _selectedTransaction.value?.transactionGroup?.voucher_name ?: "STOCK JOURNAL"

                apiService.createVoucherDetails(
                    TblVoucherDetailsRequest(
                        voucher_primary = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                        voucher_date    = today,
                        voucher_time    = now,
                        id              = toGodownLedger.ledger_id,
                        godown_id       = fromGodown.godown_id,
                        counter_id      = counterId,
                        user_id         = staffId,
                        member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                        member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                        narration       = voucherNarration,
                        debit           = totalAmount,
                        credit          = 0.0
                    ),
                    tenant
                )

                val settingLedgers = try { apiService.findAllLedgerWithScheme(tenant).body().orEmpty() } catch (_: Exception) { emptyList() }
                val configuredLedgerDetails = mutableListOf<TblLedgerDetailIdRequest>()
                
                _transactionEditorData.value?.settings?.forEach { setting ->
                    val settingTableName = setting.tableName?.trim()?.lowercase()?.filter(Char::isLetterOrDigit).orEmpty()
                    val settingName = setting.name?.trim().orEmpty()
                    val savedVal = _transactionEditorData.value?.values?.get(setting.row).orEmpty()

                    if (settingTableName in setOf("ledger", "ledgerid")) {
                        val isDashOrCash = settingName.equals("-", ignoreCase = true) || settingName.equals("cash", ignoreCase = true)
                        val targetLedgerId = if (isDashOrCash) {
                            toGodownLedger.ledger_id
                        } else {
                            val matched = settingLedgers.firstOrNull {
                                it.ledgerId?.equals(settingName, ignoreCase = true) == true ||
                                it.ledgerName?.equals(settingName, ignoreCase = true) == true ||
                                it.ledgerId?.equals(savedVal, ignoreCase = true) == true ||
                                it.ledgerName?.equals(savedVal, ignoreCase = true) == true
                            }
                            matched?.ledgerId.orEmpty()
                        }
                        val targetPartyId = if (isDashOrCash) fromGodownLedger.ledger_id.toString() else toGodownLedger.ledger_id.toString()

                        if (targetLedgerId.isNotBlank()) {
                            val amt = savedVal.toDoubleOrNull() ?: 0.0
                            val isDebit = setting.accounts?.trim()?.uppercase().orEmpty() in setOf("D", "DEBIT")
                            configuredLedgerDetails += TblLedgerDetailIdRequest(
                                id = targetLedgerId,
                                bill_no = billNo,
                                date = today,
                                time = now,
                                party_member = voucherNameStr,
                                member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                                member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                                purpose = setting.name ?: "BILL-$billNo",
                                amount_in = if (isDebit) 0.0 else amt,
                                amount_out = if (isDebit) amt else 0.0,
                                party_id = targetPartyId
                            )
                        }
                    }
                }

                val ledgerDetailsList = buildList {
                    addAll(configuredLedgerDetails)
                    add(
                        TblLedgerDetailIdRequest(
                            id           = toGodownLedger.ledger_id,
                            bill_no      = billNo,
                            date         = today,
                            time         = now,
                            party_member = billNo,
                            party_id     = fromGodownLedger.ledger_id,
                            member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                            member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                            purpose      = voucherNarration,
                            amount_in    = 0.0,
                            amount_out   = totalAmount
                        )
                    )
                }

                apiService.insertSingleLedgerDetails(ledgerDetailsList, tenant)

                apiService.createAuditing(
                    TblAuditingRequest(
                        id           = fromGodown.godown_id,
                        modify_date  = today,
                        modify_time  = now,
                        groups       = "NEW",
                        counter_id   = counterId,
                        user_id      = staffId,
                        created_date = today,
                        member       = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                        member_id    = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                        narration    = voucherNarration,
                        credit       = 0.0,
                        debit        = totalAmount
                    ),
                    tenant
                )
                
                try {
                    if (_selectedTransaction.value?.transactionGroup?.starting_no != null) {
                        val startingNo =
                            _selectedTransaction.value?.transactionGroup?.starting_no?.toLong()
                                ?.plus(1)
                        apiService.updateStartingNoByVoucherId(_selectedTransaction.value?.transactionGroup?.voucher_id?:"", startingNo.toString(), tenant)
                    }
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
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val today = getCurrentDateModern()
                val now = getCurrentTimeModern()

                // 1. Delete product details
                val productDetails = try {
                    apiService.getInvProductDetailsByMemberId(billNo, tenant).body().orEmpty()
                } catch (_: Exception) { emptyList() }
                productDetails
                    .filter { it.member_id == billNo && it.is_active }
                    .forEach { detail ->
                        try {
                            apiService.updateInvProductDetailsByActive(
                                id = detail.product_details_id,
                                productMasterId = detail.productMaster.product_master_id,
                                tenantId = tenant
                            )
                        } catch (_: Exception) {}
                    }

                // 2. Delete item details
                val itemDetails = try {
                    apiService.getAllItemDetailsByMemberId(billNo, tenant).body().orEmpty()
                } catch (_: Exception) { emptyList() }
                itemDetails.forEach { item ->
                    try {
                        apiService.deleteItemDetails(item.id, tenant)
                    } catch (_: Exception) {}
                }

                // 3. Delete voucher details
                val voucherDetails = try {
                    apiService.getAllVoucherDetails(tenant).body().orEmpty().filter { it.member_id == billNo || it.narration.contains(billNo) }
                } catch (_: Exception) { emptyList() }
                voucherDetails.forEach { v ->
                    try {
                        apiService.deleteVoucherDetails(v.voucher_details_id, tenant)
                    } catch (_: Exception) {}
                }

                // 4. Delete ledger details
                try {
                    apiService.deleteByEntryNo(billNo, tenant)
                } catch (_: Exception) {}

                // 5. Auditing
                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = "1",
                            modify_date = today,
                            modify_time = now,
                            groups = "DELETE",
                            counter_id = counterId,
                            user_id = staffId,
                            created_date = today,
                            member = "STOCK JOURNAL",
                            member_id = billNo,
                            narration = "DELETED STOCK JOURNAL - $billNo",
                            credit = 0.0,
                            debit = 0.0
                        ),
                        tenant
                    )
                } catch (_: Exception) {}

                _editingProductDetails.value = _editingProductDetails.value.filterNot { it.member_id == billNo }
                _editingJournalItems.value = emptyList()
                _saveState.value = SaveState.Success("DELETED")
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Delete failed")
            }
        }
    }
}
