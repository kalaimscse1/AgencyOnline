package com.resb.agencyonline.ui.viewModel.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import com.resb.agencyonline.util.loadTransactionEditorData
import com.resb.agencyonline.util.transactionDetailAmount
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SalesReturnCartItem(
    val detail: SalesDetailsResponse,
    val returnQty: Double,
    val returnBox: Double,
    val returnAmount: Double,
    val returnTotal: Double,
    val returnTaxAmount: Double,
    val productEntries: List<ProductEntry> = emptyList()
)

@HiltViewModel
class SalesReturnViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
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

    private val _salesMasters = MutableStateFlow<List<SalesMasterResponse>>(emptyList())
    val salesMasters: StateFlow<List<SalesMasterResponse>> = _salesMasters.asStateFlow()

    private val _salesDetails = MutableStateFlow<List<SalesDetailsResponse>>(emptyList())
    val salesDetails: StateFlow<List<SalesDetailsResponse>> = _salesDetails.asStateFlow()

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

    val extraCharges: StateFlow<Double> = combine(_allTransactionSettings, _transactionValues) { settings, values ->
        settings.sumOf { setting ->
            val value = (values[setting.row] ?: setting.defaultValue ?: "0.0").toDoubleOrNull() ?: 0.0
            if (setting.accounts?.uppercase() == "D") -value else value
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val ledgers = _uiState.map { s -> if (s is UiState.Success) s.ledgers else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _customersValues = MutableStateFlow<List<TblCustomer>>(emptyList())
    val customersValue: StateFlow<List<TblCustomer>> = _customersValues.asStateFlow()

    private val _empValues = MutableStateFlow<List<EmpId>>(emptyList())
    val empValue: StateFlow<List<EmpId>> = _empValues.asStateFlow()
    private val _tableItems = MutableStateFlow<List<TblMenuItemResponse>>(emptyList())
    val tableItems: StateFlow<List<TblMenuItemResponse>> = _tableItems.asStateFlow()

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val cusResponse = apiService.getAllCustomers(tenant).body()!!
                val empResponse = apiService.getAllEmpIds(tenant).body()!!
                // 1. Get main SALES RETURN voucher definition
                val voucherResponse = apiService.getVoucherByCounterId(counterId, tenant, "Item Sales Return")
                val srVoucherId = if (voucherResponse.isSuccessful) {
                    _voucher.value = voucherResponse.body()
                    _voucher.value?.voucher_id
                } else null

                // 2. Load available transaction definitions
                val allTransactions = try {
                    apiService.getAllInvTransactions(tenant)
                } catch (_: Exception) { emptyList() }
                
                val filtered = allTransactions.filter { trans ->
                    trans.transactionGroup?.voucher_type?.uppercase() == "ITEM SALES RETURN" && trans.status == true
                }
                _availableTransactions.value = filtered
                _customersValues.value = cusResponse
                _empValues.value = empResponse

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
                    it.group.group_name == "Customer" || it.group.group_name == "Cash"
                })
                
                // Auto-select first available transaction or fallback
                if (filtered.isNotEmpty()) {
                    onTransactionSelected(filtered.first())
                } else {
                    // Fallback
                    val fallbackData = loadTransactionEditorData(apiService, tenant, transactionName = "SALES RETURN", fallbackTransactionId = "35L")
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
                
                val reservedNames = listOf("SALES", "BILL", "TAX", "DISCOUNT PAID", "IGST", "SGST", "CGST")
                _allTransactionSettings.value = transSettings.filter { 
                    it.dataType != "CALCULATION" && 
                    it.name?.uppercase() !in reservedNames && 
                    it.isActive == true
                }
                _transactionValues.value = emptyMap()
            } catch (_: Exception) {}
        }
    }

    fun loadSalesByCustomer(ledgerId: String) {
        viewModelScope.launch {
            _salesMasters.value = emptyList()
            _salesDetails.value = emptyList()
            _existingProductDetails.value = emptyList()
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val result = try {
                    apiService.getSalesMastersByLedgerId(ledgerId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    apiService.getAllSalesMasters(tenant).body()
                        ?.filter { it.ledger.ledger_id == ledgerId } ?: emptyList()
                }
                _salesMasters.value = result
            } catch (_: Exception) {
                _salesMasters.value = emptyList()
            }
        }
    }

    fun loadSalesDetails(masterId: String) {
        viewModelScope.launch {
            _salesDetails.value = emptyList()
            _existingProductDetails.value = emptyList()
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val direct = try {
                    val response = apiService.getSalesDetailsByMasterId(masterId, tenant)
                    if (response.isSuccessful && !response.body().isNullOrEmpty()) {
                        response.body()
                    } else null
                } catch (_: Exception) { null }

                val result = if (!direct.isNullOrEmpty()) {
                    direct
                } else {
                    val allDetails = try {
                        val response = apiService.getAllSalesDetails(tenant)
                        if (response.isSuccessful) response.body() ?: emptyList() else emptyList()
                    } catch (_: Exception) { emptyList() }

                    allDetails.filter { detail ->
                        val sm = detail.sales_master
                        sm != null && (
                            sm.sales_master_id.equals(masterId, ignoreCase = true) ||
                            sm.member_id.equals(masterId, ignoreCase = true) ||
                            sm.member.equals(masterId, ignoreCase = true)
                        )
                    }
                }
                _salesDetails.value = result
                if (sessionManager.getInventorySetting()?.product == true) {
                    _existingProductDetails.value = try {
                        apiService.getInvProductDetailsByMemberId(masterId, tenant).body() ?: emptyList()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            } catch (_: Exception) {
                _salesDetails.value = emptyList()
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

    fun saveSalesReturn(
        customer: TblLedgerDetails,
        selectedMaster: SalesMasterResponse,
        cartItems: List<SalesReturnCartItem>,
        invoiceNo: String,
        invoiceDate: String,
        overDiscount: Double,
        remarks: String
    ) {
        val transactionId = _selectedTransaction.value?.transactionId ?: "35L"
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false
                val isVehicleEnabled = sessionManager.getInventorySetting()?.vehicle ?: false
                val transactions = apiService.getAllInvTransactions(tenant).find {  it.transactionGroup?.voucher_type == "Item Sales Return" && it.status == true }
                val orderNoMap: String = transactions?.transactionGroup?.voucher_prefix + transactions?.transactionGroup?.starting_no
                val returnMasterId = orderNoMap

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val detailsToSave = mutableListOf<SalesReturnDetailsRequest>()

                for (cartItem in cartItems) {
                    val detail = cartItem.detail
                    val menu = detail.menu_item
                    val isIgst = customer.igst_status == "YES"

                    val taxSplits =
                        apiService.getTaxById(menu.tax_id, tenant)

                    val cgstPer = taxSplits.cgst_per
                    val sgstPer = taxSplits.sgst_per
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0

                    val baseAmount = cartItem.returnAmount
                    val taxAmount = if (isTaxIncluded) {
                        baseAmount - baseAmount / (1 + totalTaxPer / 100)
                    } else {
                        baseAmount * totalTaxPer / 100
                    }
                    val taxableAmount = if (isTaxIncluded) baseAmount - taxAmount else baseAmount
                    val cgstAmt = if (!isIgst) taxAmount * cgstPer / (cgstPer + sgstPer).coerceAtLeast(0.01) else 0.0
                    val sgstAmt = if (!isIgst) taxAmount - cgstAmt else 0.0
                    val igstAmt = if (isIgst) taxAmount else 0.0

                    detailsToSave.add(
                        SalesReturnDetailsRequest(
                            sales_return_master_id = returnMasterId,
                            menu_item_id = menu.menu_item_id,
                            unit_id = detail.unit.unit_id,
                            qty = cartItem.returnQty,
                            box = cartItem.returnBox,
                            rate = detail.rate,
                            amount = taxableAmount,
                            discount = detail.discount,
                            batch_id = if (isBatchEnabled) detail.batch_id else "B1",
                            tax_id = menu.tax_id,
                            tax_amount = taxAmount,
                            cgst_per = if (isIgst) 0.0 else cgstPer,
                            cgst_amt = cgstAmt,
                            sgst_per = if (isIgst) 0.0 else sgstPer,
                            sgst_amt = sgstAmt,
                            igst_per = if (isIgst) totalTaxPer else 0.0,
                            igst_amt = igstAmt,
                            profit_per = 0.0,
                            profit_amt = 0.0,
                            total = taxableAmount + taxAmount,
                            is_active = true,
                            free_qty = 0.0,
                            sal_qty = detail.qty,
                            sal_box = detail.box
                        )
                    )

                    totalTaxAmount += taxAmount
                    totalAmount += taxableAmount
                    totalBox += cartItem.returnBox
                    totalQty += cartItem.returnQty
                }

                val currentExtraCharges = extraCharges.value
                val totalNetAmount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount

                val masterRequest = SalesReturnMasterRequest(
                    sales_return_master_id = returnMasterId,
                    sales_return_date = getCurrentDateModern(),
                    sales_return_time = getCurrentTimeModern(),
                    ledger_id = customer.ledger_id,
                    total_box = totalBox,
                    total_qty = totalQty,
                    total_amount = totalAmount + currentExtraCharges,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = sessionManager.getUser()?.godown?.godown_id ?:"1L",
                    is_active = true,
                    transaction_id = transactionId,
                    voucher_id = selectedMaster.voucher.voucher_id,
                    sales_master_id = selectedMaster.sales_master_id,
                    member = selectedMaster.member,
                    member_id = selectedMaster.member_id
                )

                val masterResponse = apiService.createSalesReturnMaster(masterRequest, tenant)
                if (masterResponse.isSuccessful) {
                    for (i in detailsToSave.indices) {
                        val reqDetail = detailsToSave[i]
                        val cartItem = cartItems[i]
                        apiService.createSalesReturnDetails(reqDetail, tenant)
                        apiService.updateStockPlus(reqDetail.menu_item_id, reqDetail.qty, tenant)
                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(reqDetail.batch_id, tenant).body()
                            if (existingBatch != null) {
                                val newStockQty = existingBatch.stock_qty + cartItem.returnQty
                                apiService.updateStockQtyByBatchNumber(reqDetail.batch_id, newStockQty, tenant)
                            }
                        } catch (_: Exception) { }
                    }

                    try {
                        val ledgerDetails = listOf(
                            TblLedgerDetailIdRequest(id = customer.ledger_id, bill_no = returnMasterId, date = getCurrentDateModern(), time = getCurrentTimeModern(), party_member = returnMasterId, member = returnMasterId, member_id = returnMasterId, purpose = "SALES RETURN - $returnMasterId", amount_in = totalNetAmount, amount_out = 0.0, party_id = "5L"),
                            TblLedgerDetailIdRequest(id = "5L", bill_no = returnMasterId, date = getCurrentDateModern(), time = getCurrentTimeModern(), party_member = returnMasterId, member = returnMasterId, member_id = returnMasterId, purpose = "SALES RETURN - $returnMasterId", amount_in = 0.0, amount_out = totalNetAmount, party_id = customer.ledger_id)
                        )
                        apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                    } catch (_: Exception) { }

                    _saveState.value = SaveState.Success(returnMasterId)
                } else {
                     _saveState.value = SaveState.Error("Failed to save sales return")
                }

                try {
                    val settings = apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                    val transactionDetails = settings.map { setting ->
                        InvTransactionDetailsRequest(
                            transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = customer.ledger_id.toString(),
                            memberId = returnMasterId,
                            billNo = setting.row,
                            name = setting.name,
                            percentage = setting.percentage?.let { java.math.BigDecimal.valueOf(it) },
                            amount = transactionDetailAmount(setting.name, totalAmount, totalTaxAmount, currentExtraCharges, overDiscount, customer.igst_status == "YES", _transactionValues.value[setting.row] ?: setting.defaultValue ?: "0.0"),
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
