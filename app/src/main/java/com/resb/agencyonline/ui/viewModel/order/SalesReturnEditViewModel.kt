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

data class SalesReturnEditCartItem(
    val detailId: Long,
    val menuItemResponse: TblMenuItemResponse,
    val unitId: Long,
    val batchId: String,
    val returnQty: Double,
    val returnBox: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val total: Double = 0.0,
    val salQty: Double = 0.0,
    val salBox: Double = 0.0,
    val freeQty: Double = 0.0,
    val productEntries: List<ProductEntry> = emptyList()
)

@HiltViewModel
class SalesReturnEditViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val returnMaster: SalesReturnMasterResponse,
            val returnDetails: List<SalesReturnDetailsResponse>,
            val ledgers: List<TblLedgerDetails>,
            val existingProductDetails: List<InvProductDetailsResponse> = emptyList(),
            val availableItems: List<TblMenuItemResponse> = emptyList()
        ) : UiState()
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

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    private val _transactionId = MutableStateFlow(35L)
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

    fun loadSalesReturn(returnMasterId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val allMasters = apiService.getAllSalesReturnMasters(tenant).body() ?: emptyList()
                val master = allMasters.find { it.sales_return_master_id == returnMasterId }
                    ?: run { _uiState.value = UiState.Error("Sales return not found"); return@launch }

                val details = try { apiService.getSalesReturnDetailsByMasterId(returnMasterId, tenant).body() ?: emptyList() } catch (_: Exception) { emptyList() }
                val ledgers = apiService.findByCustomer(tenant).body() ?: emptyList()
                
                val items = apiService.getAllMenuItems(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(returnMasterId, tenant).body() ?: emptyList()
                } else emptyList()

                val transactionData = loadTransactionEditorData(
                    apiService, tenant, "SALES RETURN",
                    master.transaction.transactionId ?: 35L, returnMasterId
                )
                _transactionId.value = transactionData.transactionId
                _allTransactionSettings.value = transactionData.settings
                _transactionValues.value = transactionData.values

                _uiState.value = UiState.Success(master, details, ledgers, productMovements, items)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load sales return")
            }
        }
    }

    fun resetSaveState() { _saveState.value = SaveState.Idle }

    fun onTransactionValueChange(settingId: Long, value: String) {
        _transactionValues.update { it + (settingId to value) }
    }

    fun deleteProductEntry(returnMasterId: String, detail: InvProductDetailsResponse) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                apiService.updateInvProductDetailsByActive(
                    id = detail.product_details_id,
                    productMasterId = detail.productMaster.product_master_id,
                    tenantId = tenant
                )
            } catch (_: Exception) {
                // Keep the edit flow usable if product-entry cleanup fails.
            }
        }
    }

    fun updateSalesReturn(
        returnMasterId: String, customer: TblLedgerDetails, cartItems: List<SalesReturnEditCartItem>,
        originalMaster: SalesReturnMasterResponse, originalReturnDetails: List<SalesReturnDetailsResponse>,
        overDiscount: Double, remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: 0L
                val counterId = sessionManager.getUser()?.counter_id ?: 0L
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val isProductEnabled = sessionManager.getInventorySetting()?.product == true
                val isVehicleEnabled = sessionManager.getInventorySetting()?.vehicle == true
                val isIgst = customer.igst_status == "YES"

                val cartDetailIds = cartItems.map { it.detailId }.filter { it > 0 }.toSet()
                val removedDetails = originalReturnDetails.filter { it.sales_return_details_id !in cartDetailIds }

                for (removed in removedDetails) {
                    apiService.deleteSalesReturnDetails(removed.sales_return_details_id, tenant)
                    val unitConversion = try { apiService.getUnitById(removed.unit.unit_id.toInt(), tenant).body()?.conversion ?: 1L } catch (_: Exception) { 1L }
                    val removedQty = removed.qty + (unitConversion * removed.box)
                    apiService.updateStockMinus(removed.menu_item.menu_item_id.toLong(), removedQty, tenant)
                    if (isBatchEnabled && removed.batch_id.isNotBlank()) {
                        val existingBatch = apiService.getBatchByBatchNumber(removed.batch_id, tenant).body()
                        if (existingBatch != null) {
                            val revertedQty = (existingBatch.stock_qty - removedQty).coerceAtLeast(0.0)
                            apiService.updateStockQtyByBatchNumber(removed.batch_id, revertedQty, tenant)
                        }
                    }
                }

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBoxCount = 0.0
                var totalQtyCount = 0.0
                val updatedDetails = mutableListOf<Pair<Long, SalesReturnDetailsRequest>>()

                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse
                    val taxSplits = try { apiService.getTaxSplit(menu.tax_id.toLong(), tenant) } catch (_: Exception) { emptyList() }
                    val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                    val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0

                    val baseAmount = cartItem.amount
                    val taxAmount = if (isTaxIncluded) baseAmount - baseAmount / (1 + totalTaxPer / 100) else baseAmount * totalTaxPer / 100
                    val taxableAmount = if (isTaxIncluded) baseAmount - taxAmount else baseAmount
                    val cgstAmt = if (!isIgst) taxAmount * cgstPer / (cgstPer + sgstPer).coerceAtLeast(0.01) else 0.0
                    val sgstAmt = if (!isIgst) taxAmount - cgstAmt else 0.0
                    val igstAmt = if (isIgst) taxAmount else 0.0

                    updatedDetails.add(
                        cartItem.detailId to SalesReturnDetailsRequest(
                            sales_return_details_id = cartItem.detailId, sales_return_master_id = returnMasterId,
                            menu_item_id = menu.menu_item_id.toLong(), unit_id = cartItem.unitId, qty = cartItem.returnQty,
                            box = cartItem.returnBox, rate = cartItem.rate, amount = taxableAmount, discount = cartItem.discount,
                            batch_id = if (isBatchEnabled) cartItem.batchId else "B1", tax_id = menu.tax_id.toLong(), tax_amount = taxAmount,
                            cgst_per = if (isIgst) 0.0 else cgstPer, cgst_amt = cgstAmt, sgst_per = if (isIgst) 0.0 else sgstPer,
                            sgst_amt = sgstAmt, igst_per = if (isIgst) totalTaxPer else 0.0, igst_amt = igstAmt,
                            profit_per = 0.0, profit_amt = 0.0, total = taxableAmount + taxAmount, is_active = true,
                            free_qty = cartItem.freeQty, sal_qty = cartItem.salQty, sal_box = cartItem.salBox
                        )
                    )
                    totalTaxAmount += taxAmount
                    totalAmount += taxableAmount
                    totalBoxCount += cartItem.returnBox
                    totalQtyCount += cartItem.returnQty
                }

                val currentExtraCharges = extraCharges.value
                val totalNetAmount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount
                val masterRequest = SalesReturnMasterRequest(
                    sales_return_master_id = returnMasterId, sales_return_date = originalMaster.sales_return_date,
                    sales_return_time = originalMaster.sales_return_time, ledger_id = customer.ledger_id.toLong(),
                    total_box = totalBoxCount, total_qty = totalQtyCount, total_amount = totalAmount + currentExtraCharges, total_tax = totalTaxAmount,
                    discount = overDiscount, net_amount = totalNetAmount, remarks = remarks, godown_id = originalMaster.godown_id,
                    is_active = true, transaction_id = _transactionId.value,
                    voucher_id = originalMaster.voucher.voucher_id.toLong(), vehicle_id = if (isVehicleEnabled) originalMaster.vehicle.vehicle_id.toLong() else 1L,
                    customer_id = originalMaster.customer.customer_id, sales_man_id = originalMaster.sales_man.staff_id,
                    sales_master_id = originalMaster.sales_master.sales_master_id
                )

                if (apiService.updateSalesReturnMaster(returnMasterId, masterRequest, tenant).isSuccessful) {
                    for ((detailId, detailRequest) in updatedDetails) {
                        if (detailId > 0) apiService.updateSalesReturnDetails(detailId, detailRequest, tenant) else apiService.createSalesReturnDetails(detailRequest, tenant)
                    }
                    try {
                        val transactionSettings = apiService.getInvTransactionSettingsByTransactionId(_transactionId.value, tenant)
                        val transactionDetails = transactionSettings.map { setting ->
                            InvTransactionDetailsRequest(
                                transactionId = _transactionId.value,
                                transactionDate = getCurrentDateModern(),
                                member = customer.ledger_id.toString(),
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
                                    customer.igst_status == "YES",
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
                    _saveState.value = SaveState.Success(returnMasterId)
                } else {
                    _saveState.value = SaveState.Error("Failed to update master")
                }
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Error occurred")
            }
        }
    }

    fun cancelSalesReturn(
        returnMasterId: String,
        originalMaster: SalesReturnMasterResponse,
        originalReturnDetails: List<SalesReturnDetailsResponse>
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val isProductEnabled = sessionManager.getInventorySetting()?.product == true

                // 1. Mark Master as inactive
                val masterRequest = SalesReturnMasterRequest(
                    sales_return_master_id = originalMaster.sales_return_master_id,
                    sales_return_date = originalMaster.sales_return_date,
                    sales_return_time = originalMaster.sales_return_time,
                    ledger_id = originalMaster.ledger.ledger_id.toLong(),
                    total_box = originalMaster.total_box,
                    total_qty = originalMaster.total_qty,
                    total_amount = originalMaster.total_amount,
                    total_tax = originalMaster.total_tax,
                    discount = originalMaster.discount,
                    net_amount = originalMaster.net_amount,
                    remarks = "CANCELLED: ${originalMaster.remarks}",
                    godown_id = originalMaster.godown_id,
                    is_active = false,
                    transaction_id = originalMaster.transaction.transactionId ?: 35L,
                    voucher_id = originalMaster.voucher.voucher_id,
                    vehicle_id = originalMaster.vehicle.vehicle_id,
                    customer_id = originalMaster.customer.customer_id,
                    sales_man_id = originalMaster.sales_man.staff_id,
                    sales_master_id = originalMaster.sales_master.sales_master_id
                )
                
                apiService.updateSalesReturnMaster(returnMasterId, masterRequest, tenant)

                // 2. Revert Stock for all details (Sales Return = IN, Cancel = OUT)
                for (detail in originalReturnDetails) {
                    val unitConversion = try {
                        apiService.getUnitById(detail.unit.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    
                    val qtyToRevert = detail.qty + (unitConversion * detail.box)
                    apiService.updateStockMinus(detail.menu_item.menu_item_id.toLong(), qtyToRevert, tenant)
                    
                    if (isBatchEnabled && detail.batch_id.isNotBlank()) {
                        val existingBatch = apiService.getBatchByBatchNumber(detail.batch_id, tenant).body()
                        if (existingBatch != null) {
                            val revertedQty = (existingBatch.stock_qty - qtyToRevert).coerceAtLeast(0.0)
                            apiService.updateStockQtyByBatchNumber(detail.batch_id, revertedQty, tenant)
                        }
                    }
                    
                    // Update details to be inactive
                    val detailRequest = SalesReturnDetailsRequest(
                        sales_return_details_id = detail.sales_return_details_id,
                        sales_return_master_id = returnMasterId,
                        menu_item_id = detail.menu_item.menu_item_id.toLong(),
                        unit_id = detail.unit.unit_id,
                        qty = detail.qty,
                        box = detail.box,
                        rate = detail.rate,
                        amount = detail.amount,
                        discount = detail.discount,
                        batch_id = detail.batch_id,
                        tax_id = detail.tax.tax_id.toLong(),
                        tax_amount = detail.tax_amount,
                        cgst_per = detail.cgst_per,
                        cgst_amt = detail.cgst_amt,
                        sgst_per = detail.sgst_per,
                        sgst_amt = detail.sgst_amt,
                        igst_per = detail.igst_per,
                        igst_amt = detail.igst_amt,
                        profit_per = detail.profit_per,
                        profit_amt = detail.profit_amt,
                        total = detail.total,
                        is_active = false,
                        free_qty = detail.free_qty,
                        sal_qty = detail.sal_qty,
                        sal_box = detail.sal_box
                    )
                    apiService.updateSalesReturnDetails(detail.sales_return_details_id, detailRequest, tenant)
                }

                // 3. Reset product movements
                if (isProductEnabled) {
                    try {
                        val existing = apiService.getInvProductDetailsByMemberId(returnMasterId, tenant).body() ?: emptyList()
                        for (p in existing) {
                            apiService.updateInvProductDetailsByActive(p.product_details_id, p.productMaster.product_master_id, tenant)
                        }
                    } catch (_: Exception) {}
                }

                // 4. Revert Ledger Balance (Sales Return reduces outstanding, Cancel increases it back)
                try {
                    val customer = originalMaster.ledger
                    val newBalance = customer.opening_balance.toSafeDouble() + originalMaster.net_amount
                    apiService.updateLedgerBalance(
                        id = customer.ledger_id.toLong(),
                        request = TblInvLedgerBalance(
                            ledger_id = customer.ledger_id.toLong(),
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                } catch (_: Exception) {}

                _saveState.value = SaveState.Success(returnMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Failed to cancel sales return")
            }
        }
    }
}
