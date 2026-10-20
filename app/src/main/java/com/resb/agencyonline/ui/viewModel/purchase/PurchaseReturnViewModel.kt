package com.resb.agencyonline.ui.viewModel.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.viewModel.order.calculateGst
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import com.resb.agencyonline.util.loadTransactionEditorData
import com.resb.agencyonline.util.transactionDetailAmount
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.collections.filter

data class PurchaseReturnCartItem(
    val detail: PurchaseDetailsResponse,
    val returnQty: Double,
    val returnBox: Double,
    val returnAmount: Double,
    val returnTotal: Double,
    val returnTaxAmount: Double,
    val productEntries: List<ProductEntry> = emptyList()
)

@HiltViewModel
class PurchaseReturnViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val ledgers: List<TblLedgerDetails>) : UiState()
        data class Error(val message: String) : UiState()
    }

    sealed class SaveState {
        object Idle : SaveState()
        object Saving : SaveState()
        data class Success(val returnMasterId: String) : SaveState()
        data class Error(val message: String) : SaveState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _purchaseMasters = MutableStateFlow<List<PurchaseMasterResponse>>(emptyList())
    val purchaseMasters: StateFlow<List<PurchaseMasterResponse>> = _purchaseMasters.asStateFlow()

    private val _purchaseDetails = MutableStateFlow<List<PurchaseDetailsResponse>>(emptyList())
    val purchaseDetails: StateFlow<List<PurchaseDetailsResponse>> = _purchaseDetails.asStateFlow()

    private val _existingProductDetails = MutableStateFlow<List<InvProductDetailsResponse>>(emptyList())
    val existingProductDetails: StateFlow<List<InvProductDetailsResponse>> =
        _existingProductDetails.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    private val _voucher = MutableStateFlow<TblVoucherResponse?>(null)

    private val _availableTransactions = MutableStateFlow<List<InvTransactionResponse>>(emptyList())
    val availableTransactions: StateFlow<List<InvTransactionResponse>> = _availableTransactions.asStateFlow()

    private val _selectedTransaction = MutableStateFlow<InvTransactionResponse?>(null)
    val selectedTransaction: StateFlow<InvTransactionResponse?> = _selectedTransaction.asStateFlow()

    private val _allTransactionSettings = MutableStateFlow<List<InvTransactionSettingsResponse>>(emptyList())
    val transactionSettings: StateFlow<List<InvTransactionSettingsResponse>> =
        _allTransactionSettings.map { list -> list.filter { it.locked?.uppercase() != "HIDE" } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _transactionValues = MutableStateFlow<Map<String, String>>(emptyMap())
    val transactionValues: StateFlow<Map<String, String>> = _transactionValues.asStateFlow()
    private val _tableItems = MutableStateFlow<List<TblMenuItemResponse>>(emptyList())
    val tableItems: StateFlow<List<TblMenuItemResponse>> = _tableItems.asStateFlow()

    val extraCharges: StateFlow<Double> = combine(_allTransactionSettings, _transactionValues) { settings, values ->
        settings.sumOf { setting ->
            val value = (values[setting.row] ?: setting.defaultValue ?: "0.0").toDoubleOrNull() ?: 0.0
            if (setting.accounts?.uppercase() == "D") -value else value
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val ledgers = _uiState.map { s -> if (s is UiState.Success) s.ledgers else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                
                // 1. Get main PURCHASE RETURN voucher definition
                val voucherResponse = apiService.getVoucherByCounterId(counterId, tenant, "PURCHASE RETURN")
                val prVoucherId = if (voucherResponse.isSuccessful) {
                    _voucher.value = voucherResponse.body()
                    _voucher.value?.voucher_id
                } else null

                // 2. Load available transaction definitions
                val allTransactions = try {
                    apiService.getAllInvTransactions(tenant)
                } catch (_: Exception) { emptyList() }
                
                val filtered = allTransactions.filter { trans ->
                    trans.transactionGroup?.voucher_type?.uppercase() == "ITEM PURCHASE RETURN" && trans.status == true
                }
                _availableTransactions.value = filtered

                // 3. Load base data
                val ledgerList = apiService.getAllLedgers(tenant).body() ?: emptyList()
                _tableItems.value = try {
                    apiService.getAllMenuItems(tenant).body().orEmpty()
                } catch (_: Exception) {
                    emptyList()
                }
                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()
                
                _uiState.value = UiState.Success(ledgerList.filter {
                    it.group.group_name == "Suppliers" || it.group.group_name == "Cash"
                })
                
                // Auto-select first available transaction or fallback
                if (filtered.isNotEmpty()) {
                    onTransactionSelected(filtered.first())
                } else {
                    // Fallback to default
                    val fallbackData = loadTransactionEditorData(apiService, tenant, transactionName = "PURCHASE RETURN", fallbackTransactionId = "34L")
                    allTransactions.find { it.transactionId == fallbackData.transactionId }?.let {
                        onTransactionSelected(it)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load")
            }
        }
    }

    fun onTransactionSelected(transaction: InvTransactionResponse) {
        _selectedTransaction.value = transaction
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val transactionId = transaction.transactionId ?: ""
                val transSettings = try {
                    apiService.getInvTransactionSettingsByTransactionId(transactionId , tenant)
                } catch (_: Exception) { emptyList() }
                
                val reservedNames = listOf("PURCHASE", "TAX", "DISCOUNT RECEIVED", "IGST", "SGST", "CGST")
                _allTransactionSettings.value = transSettings.filter { 
                    it.dataType != "CALCULATION" && 
                    it.name?.uppercase() !in reservedNames && 
                    it.isActive == true
                }
                _transactionValues.value = emptyMap()
            } catch (_: Exception) {}
        }
    }

    fun loadPurchasesBySupplier(ledgerId: String) {
        viewModelScope.launch {
            _purchaseMasters.value = emptyList()
            _purchaseDetails.value = emptyList()
            _existingProductDetails.value = emptyList()
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val result = try {
                    apiService.getPurchaseMastersByLedgerId(ledgerId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    apiService.getAllPurchaseMasters(tenant).body()
                        ?.filter { it.ledger.ledger_id == ledgerId } ?: emptyList()
                }
                _purchaseMasters.value = result
            } catch (_: Exception) {
                _purchaseMasters.value = emptyList()
            }
        }
    }

    fun loadPurchaseDetails(masterId: String) {
        viewModelScope.launch {
            _purchaseDetails.value = emptyList()
            _existingProductDetails.value = emptyList()
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val direct = try {
                    val response = apiService.getPurchaseDetailsByMasterId(masterId, tenant)
                    if (response.isSuccessful && !response.body().isNullOrEmpty()) {
                        response.body()
                    } else null
                } catch (_: Exception) { null }

                val result = if (!direct.isNullOrEmpty()) {
                    direct
                } else {
                    val allDetails = try {
                        val response = apiService.getAllPurchaseDetails(tenant)
                        if (response.isSuccessful) response.body() ?: emptyList() else emptyList()
                    } catch (_: Exception) { emptyList() }

                    allDetails.filter { detail ->
                        val pm = detail.purchase_master
                        pm != null && (
                            pm.purchase_master_id.equals(masterId, ignoreCase = true) ||
                            pm.invoice_no.equals(masterId, ignoreCase = true) ||
                            pm.member_id.equals(masterId, ignoreCase = true) ||
                            pm.member.equals(masterId, ignoreCase = true)
                        )
                    }
                }
                _purchaseDetails.value = result
                if (sessionManager.getInventorySetting()?.product == true) {
                    _existingProductDetails.value = try {
                        apiService.getInvProductDetailsByMemberId(masterId, tenant).body() ?: emptyList()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            } catch (_: Exception) {
                _purchaseDetails.value = emptyList()
                _existingProductDetails.value = emptyList()
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    fun onTransactionValueChange(settingId: String, value: String) {
        _transactionValues.update { it + (settingId to value) }
    }

    fun savePurchaseReturn(
        supplier: TblLedgerDetails,
        selectedMaster: PurchaseMasterResponse,
        cartItems: List<PurchaseReturnCartItem>,
        invoiceNo: String,
        invoiceDate: String,
        overDiscount: Double,
        remarks: String
    ) {
        val transactionId = _selectedTransaction.value?.transactionId ?: "34L"
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false

                val returnMasterId = _selectedTransaction.value?.transactionGroup?.voucher_prefix + _selectedTransaction.value?.transactionGroup?.starting_no

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val detailsToSave = mutableListOf<TblPurchaseReturnDetailsRequest>()

                for (cartItem in cartItems) {
                    val detail = cartItem.detail
                    val menu = detail.menu_item
                    val isIgst = supplier.igst_status == "YES"

                    val taxSplits =
                        apiService.getTaxById(menu.tax_id, tenant)

                    val cgstPer = taxSplits.cgst_per
                    val sgstPer = taxSplits.sgst_per
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0

                    val gstResult = calculateGst(
                        amount = cartItem.returnAmount,
                        gstRate = totalTaxPer,
                        isInclusive = isTaxIncluded,
                        sgst = sgstPer,
                        cgst = cgstPer
                    )

                    detailsToSave.add(
                        TblPurchaseReturnDetailsRequest(
                            purchase_return_master_id = returnMasterId,
                            menu_item_id = menu.menu_item_id,
                            unit_id = detail.unit.unit_id,
                            qty = cartItem.returnQty,
                            box = cartItem.returnBox,
                            free_qty = 0.0,
                            mrp_rate = detail.mrp_rate,
                            rate = detail.rate,
                            cost = detail.cost,
                            sales_rate = detail.sales_rate,
                            amount = gstResult.basePrice,
                            discount = detail.discount,
                            batch_id = if (isBatchEnabled) detail.batch_id else "B1",
                            tax_id = menu.tax_id,
                            tax_amount = gstResult.gstAmount,
                            cgst_per = if (isIgst) "0" else cgstPer.toString(),
                            cgst_amt = if (isIgst) 0.0 else gstResult.cgst,
                            sgst_per = if (isIgst) "0" else sgstPer.toString(),
                            sgst_amt = if (isIgst) 0.0 else gstResult.sgst,
                            igst_per = if (isIgst) totalTaxPer.toString() else "0",
                            igst_amt = if (isIgst) gstResult.gstAmount else 0.0,
                            profit_per = 0.0,
                            profit_amt = 0.0,
                            total = gstResult.totalPrice,
                            is_active = 1L,
                            pur_qty = detail.qty,
                            pur_box = detail.box
                        )
                    )

                    totalTaxAmount += gstResult.gstAmount
                    totalAmount += gstResult.basePrice
                    totalBox += cartItem.returnBox
                    totalQty += cartItem.returnQty
                }

                val currentExtraCharges = extraCharges.value
                val totalNetAmount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount

                val masterRequest = TblPurchaseReturnMasterRequest(
                    purchase_return_master_id = returnMasterId,
                    purchase_return_date = getCurrentDateModern(),
                    purchase_return_time = getCurrentTimeModern(),
                     ledger_id = supplier.ledger_id,
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { getCurrentDateModern() },
                    total_qty = totalQty,
                    total_amount = totalAmount + currentExtraCharges,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                     godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                     transaction_id = transactionId,
                    total_box = totalBox,
                    is_active = 1L,
                    purchase_master_id = selectedMaster.purchase_master_id,
                    member =  selectedMaster.member,
                    member_id = selectedMaster.member_id
                )

                val masterResponse = apiService.createPurchaseReturnMaster(masterRequest, tenant)
                if (masterResponse.isSuccessful) {
                    for (i in detailsToSave.indices) {
                        val reqDetail = detailsToSave[i]
                        val cartItem = cartItems[i]
                        apiService.createPurchaseReturnDetails(reqDetail, tenant)
                        apiService.updateStockMinus(reqDetail.menu_item_id, reqDetail.qty, tenant)
                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(reqDetail.batch_id, tenant).body()
                            if (existingBatch != null) {
                                val newStockQty = (existingBatch.stock_qty - cartItem.returnQty).coerceAtLeast(0.0)
                                apiService.updateStockQtyByBatchNumber(reqDetail.batch_id, newStockQty, tenant)
                            }
                        } catch (_: Exception) { }
                    }

                    val itemDetailsList = detailsToSave.map { reqDetail ->
                        TblItemDetailsRequest(
                            item_id = reqDetail.menu_item_id,
                             godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                            party_member = returnMasterId,
                            party_id = supplier.ledger_id,
                            bill_no = returnMasterId,
                            date = getCurrentDateModern(),
                            member = supplier.ledger_id,
                            member_id = returnMasterId,
                            bag_per_amt = 0.0,
                            bag_in = 0.0,
                            bag_out = reqDetail.qty,
                            weight_in = 0.0,
                            weight_out = reqDetail.qty,
                            amount_in = 0.0,
                            amount_out = reqDetail.total,
                             transaction_id = transactionId
                        )
                    }
                    try { apiService.createBulkItemDetails(itemDetailsList, tenant) } catch (_: Exception) { }

                    try {
                        val currentOutstanding = supplier.opening_balance.toSafeDouble()
                        val newBalance = (currentOutstanding - totalNetAmount).coerceAtLeast(0.0)
                        apiService.updateLedgerBalance(id = supplier.ledger_id, request = TblInvLedgerBalance(ledger_id = supplier.ledger_id.toString(), balance = newBalance), tenantId = tenant)
                    } catch (_: Exception) { }

                    try {
                        val ledgerDetails = listOf(
                            TblLedgerDetailIdRequest(id = "6", bill_no = returnMasterId, date = getCurrentDateModern(), time = getCurrentTimeModern(), party_member = returnMasterId, member = returnMasterId, member_id = returnMasterId, purpose = "PURCHASE RETURN - $returnMasterId", amount_in = totalNetAmount, amount_out = 0.0, party_id = supplier.ledger_id.toString()),
                            TblLedgerDetailIdRequest(id = supplier.ledger_id, bill_no = returnMasterId, date = getCurrentDateModern(), time = getCurrentTimeModern(), party_member = returnMasterId, member = returnMasterId, member_id = returnMasterId, purpose = "PURCHASE RETURN - $returnMasterId", amount_in = 0.0, amount_out = totalNetAmount, party_id = "6")
                        )
                        apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                    } catch (_: Exception) { }

                    try {
                        apiService.createAuditing(TblAuditingRequest(id = "4L", modify_date = getCurrentDateModern(), modify_time = getCurrentTimeModern(), groups = "NEW", counter_id = counterId, user_id = staffId, created_date = getCurrentDateModern(), member = returnMasterId, member_id = returnMasterId, narration = "PURCHASE RETURN-$returnMasterId", credit = totalNetAmount, debit = 0.0), tenant)
                    } catch (_: Exception) { }

                    _saveState.value = SaveState.Success(returnMasterId)
                } else {
                     _saveState.value = SaveState.Error("Failed to save purchase return master")
                }

                try {
                    val settings = apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                    val transactionDetails = settings.map { setting ->
                        InvTransactionDetailsRequest(
                                 transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = supplier.ledger_id,
                            memberId = returnMasterId,
                            billNo = setting.row,
                            name = setting.name,
                            percentage = setting.percentage?.let { java.math.BigDecimal.valueOf(it) },
                            amount = transactionDetailAmount(
                                setting.name,
                                totalAmount,
                                totalTaxAmount,
                                currentExtraCharges,
                                overDiscount,
                                supplier.igst_status == "YES",
                                _transactionValues.value[setting.row] ?: setting.defaultValue ?: "0.0"
                            ),
                            dataType = setting.dataType,
                            locked = setting.locked,
                            tableName = setting.tableName,
                            accounts = setting.accounts,
                            col_name = setting.col_name,
                            isActive = true
                        )
                    }
                    if (transactionDetails.isNotEmpty()) {
                        apiService.addAllInvTransactionDetails(transactionDetails, tenant)
                    }
                } catch (_: Exception) { }
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
