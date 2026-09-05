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

data class PurchaseReturnCartItem(
    val detail: PurchaseDetailsResponse,
    val returnQty: Double,
    val returnBox: Double,
    val returnAmount: Double,
    val returnTotal: Double,
    val returnTaxAmount: Double,
    val productEntries: List<ProductEntry> = emptyList() // Added for product tracking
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
    private val _transactionId = MutableStateFlow(34L)
    private val _allTransactionSettings = MutableStateFlow<List<InvTransactionSettingsResponse>>(emptyList())
    val transactionSettings: StateFlow<List<InvTransactionSettingsResponse>> =
        _allTransactionSettings.map { list -> list.filter { it.locked?.uppercase() != "HIDE" } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _transactionValues = MutableStateFlow<Map<Long, String>>(emptyMap())
    val transactionValues: StateFlow<Map<Long, String>> = _transactionValues.asStateFlow()
    val extraCharges: StateFlow<Double> = combine(_allTransactionSettings, _transactionValues) { settings, values ->
        settings.sumOf { setting ->
            val value = (values[setting.id] ?: setting.defaultValue ?: "0.0").toDoubleOrNull() ?: 0.0
            if (setting.accounts?.uppercase() == "DEBIT") -value else value
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val ledgers = _uiState.map { s -> if (s is UiState.Success) s.ledgers else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadLedgers()
    }

    fun loadLedgers() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val ledgerList = apiService.findBySupplier(tenant).body() ?: emptyList()
                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()
                val transactionData = loadTransactionEditorData(
                    apiService, tenant, "PURCHASE RETURN", 34L
                )
                _transactionId.value = transactionData.transactionId
                _allTransactionSettings.value = transactionData.settings
                _transactionValues.value = transactionData.values
                _uiState.value = UiState.Success(ledgerList)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load")
            }
        }
    }

    fun loadPurchasesBySupplier(ledgerId: Long) {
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
                        ?.filter { it.ledger.ledger_id.toLong() == ledgerId } ?: emptyList()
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
                val result = try {
                    apiService.getPurchaseDetailsByMasterId(masterId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    apiService.getAllPurchaseDetails(tenant).body()
                        ?.filter { it.purchase_master.purchase_master_id == masterId } ?: emptyList()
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

    fun onTransactionValueChange(settingId: Long, value: String) {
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
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: 0L
                val counterId = sessionManager.getUser()?.counter_id ?: 0L
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false

                val orderNoMap = try {
                    apiService.getOrderNo(tenant, counterId, "PURCHASE RETURN")
                } catch (_: Exception) { emptyMap() }
                val returnMasterId = orderNoMap["order_master_id"]
                    ?: "PR-${System.currentTimeMillis()}"

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val detailsToSave = mutableListOf<TblPurchaseReturnDetailsRequest>()

                for (cartItem in cartItems) {
                    val detail = cartItem.detail
                    val menu = detail.menu_item
                    val isIgst = supplier.igst_status == "YES"

                    val taxSplits = try {
                        apiService.getTaxSplit(menu.tax_id.toLong(), tenant)
                    } catch (_: Exception) { emptyList() }
                    val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                    val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0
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
                             unit_id = detail.unit.unit_id.toString(),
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

                val transactionId = try {
                    val allTransactions = apiService.getAllInvTransactions(tenant)
                    allTransactions.find { it.transactionName?.contains("PURCHASE RETURN", ignoreCase = true) == true }
                        ?.transactionId?.toLongOrNull() ?: 34L
                } catch (_: Exception) { 34L }

                val masterRequest = TblPurchaseReturnMasterRequest(
                    purchase_return_master_id = returnMasterId,
                    purchase_return_date = getCurrentDateModern(),
                    purchase_return_time = getCurrentTimeModern(),
                     ledger_id = supplier.ledger_id.toString(),
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { getCurrentDateModern() },
                    total_qty = totalQty,
                    total_amount = totalAmount + currentExtraCharges,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                     godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                     transaction_id = transactionId.toString(),
                    total_box = totalBox,
                    is_active = 1L,
                    purchase_master_id = selectedMaster.purchase_master_id
                )

                val masterResponse = apiService.createPurchaseReturnMaster(masterRequest, tenant)
                if (masterResponse.isSuccessful) {
                    for (i in detailsToSave.indices) {
                        val reqDetail = detailsToSave[i]
                        val cartItem = cartItems[i]

                        apiService.createPurchaseReturnDetails(reqDetail, tenant)
                        apiService.updateStockMinus(reqDetail.menu_item_id.toLong(), reqDetail.qty, tenant)

                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(reqDetail.batch_id, tenant).body()
                            if (existingBatch != null) {
                                val newStockQty = (existingBatch.stock_qty - cartItem.returnQty).coerceAtLeast(0.0)
                                apiService.updateStockQtyByBatchNumber(reqDetail.batch_id, newStockQty, tenant)
                            }
                        } catch (_: Exception) { }

                        // Product movement tracking if enabled
                        if (sessionManager.getInventorySetting()?.product == true && cartItem.productEntries.isNotEmpty()) {
                            val productDetailsRequests = cartItem.productEntries.mapNotNull { entry ->
                                val masters = apiService.getInvProductMasterByProductNo(entry.imeiOrSerial, tenant).body()
                                val productMaster = masters?.firstOrNull { it.productMaster.item.menu_item_id == reqDetail.menu_item_id }?.productMaster
                                
                                productMaster?.let { master ->
                                    InvProductDetailsRequest(
                                        product_master_id = master.product_master_id,
                                         ledger_id = supplier.ledger_id.toString(),
                                         godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                                        product_date = getCurrentDateModern(),
                                        member = supplier.ledger_name,
                                        member_id = returnMasterId,
                                         row = reqDetail.menu_item_id.toLong(),
                                        bill_no = returnMasterId,
                                        purpose = "PURCHASE RETURN",
                                        bagin = 0.0,
                                        bagout = 1.0, // Stock goes out on purchase return
                                        is_active = true,
                                        batch_id = reqDetail.batch_id
                                    )
                                }
                            }
                            if (productDetailsRequests.isNotEmpty()) {
                                apiService.createBulkInvProductDetails(productDetailsRequests, tenant)
                            }
                        }
                    }

                    val itemDetailsList = detailsToSave.map { reqDetail ->
                        TblItemDetailsRequest(
                            item_id = reqDetail.menu_item_id,
                             godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                            party_member = returnMasterId,
                            party_id = "${supplier.ledger_id}",
                            bill_no = returnMasterId,
                            date = getCurrentDateModern(),
                            member = supplier.ledger_id.toString(),
                            member_id = returnMasterId,
                            bag_per_amt = 0.0,
                            bag_in = 0.0,
                            bag_out = reqDetail.qty,
                            weight_in = 0.0,
                            weight_out = reqDetail.qty,
                            amount_in = 0.0,
                            amount_out = reqDetail.total,
                             transaction_id = transactionId.toString()
                        )
                    }
                    try { apiService.createBulkItemDetails(itemDetailsList, tenant) } catch (_: Exception) { }

                    try {
                        val currentOutstanding = supplier.opening_balance.toSafeDouble()
                        val newBalance = (currentOutstanding - totalNetAmount).coerceAtLeast(0.0)
                        apiService.updateLedgerBalance(
                            id = supplier.ledger_id.toLong(),
                            request = TblInvLedgerBalance(
                             ledger_id = supplier.ledger_id.toString(),
                                balance = newBalance
                            ),
                            tenantId = tenant
                        )
                    } catch (_: Exception) { }

                    try {
                        val ledgerDetails = listOf(
                            TblLedgerDetailIdRequest(
                                id = "6",
                                bill_no = returnMasterId,
                                date = getCurrentDateModern(),
                                time = getCurrentTimeModern(),
                                party_member = returnMasterId,
                                member = returnMasterId,
                                member_id = returnMasterId,
                                purpose = "PURCHASE RETURN - $returnMasterId",
                                amount_in = totalNetAmount,
                                amount_out = 0.0,
                                 party_id = supplier.ledger_id.toString()
                            ),
                            TblLedgerDetailIdRequest(
                                 id = supplier.ledger_id.toString(),
                                bill_no = returnMasterId,
                                date = getCurrentDateModern(),
                                time = getCurrentTimeModern(),
                                party_member = returnMasterId,
                                member = returnMasterId,
                                member_id = returnMasterId,
                                purpose = "PURCHASE RETURN - $returnMasterId",
                                amount_in = 0.0,
                                amount_out = totalNetAmount,
                                 party_id = "6"
                            )
                        )
                        apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                    } catch (_: Exception) { }

                    try {
                        apiService.createAuditing(
                            TblAuditingRequest(
                                id = 4L,
                                modify_date = getCurrentDateModern(),
                                modify_time = getCurrentTimeModern(),
                                groups = "NEW",
                                counter_id = counterId,
                                user_id = staffId,
                                created_date = getCurrentDateModern(),
                                member = returnMasterId,
                                member_id = returnMasterId,
                                narration = "PURCHASE RETURN-$returnMasterId",
                                credit = totalNetAmount,
                                debit = 0.0
                            ),
                            tenant
                        )
                    } catch (_: Exception) { }

                    _saveState.value = SaveState.Success(returnMasterId)
                } else {
                     _saveState.value = SaveState.Error("Failed to save purchase return master")
                }

                try {
                    val settings = apiService.getInvTransactionSettingsByTransactionId(_transactionId.value, tenant)
                    val transactionDetails = settings.map { setting ->
                        InvTransactionDetailsRequest(
                                 transactionId = _transactionId.value.toString(),
                            transactionDate = getCurrentDateModern(),
                            member = supplier.ledger_id.toString(),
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
                                _transactionValues.value[setting.id] ?: setting.defaultValue ?: "0.0"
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
