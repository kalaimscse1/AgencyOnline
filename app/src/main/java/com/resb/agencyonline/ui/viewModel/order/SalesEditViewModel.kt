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
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.collections.filter

data class SalesEditCartItem(
    val detailId: Long,
    val menuItemResponse: TblMenuItemResponse,
    val unitId: String,
    val batchId: String,
    val boxQty: Double,
    val unitQty: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val total: Double = 0.0,
    val freeQty: Double = 0.0,
    val productEntries: List<ProductEntry> = emptyList() // Added for product tracking
)

@HiltViewModel
class SalesEditViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val salesMaster: SalesMasterResponse,
            val salesDetails: List<SalesDetailsResponse>,
            val ledgers: List<TblLedgerDetails>,
            val existingProductDetails: List<InvProductDetailsResponse> = emptyList(), // Added existing product links
            val availableItems: List<TblMenuItemResponse> = emptyList()
        ) : UiState()
        data class Error(val message: String) : UiState()
    }

    sealed class SaveState {
        object Idle : SaveState()
        object Saving : SaveState()
        data class Success(val salesMasterId: String) : SaveState()
        data class Error(val message: String) : SaveState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    private val _transactionId = MutableStateFlow("34L")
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

    fun loadSales(salesMasterId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                val masters = apiService.getAllSalesMasters(tenant).body() ?: emptyList()
                val master = masters.find { it.sales_master_id == salesMasterId }
                    ?: run {
                        _uiState.value = UiState.Error("Sales record not found: $salesMasterId")
                        return@launch
                    }

                val details = try {
                    apiService.getSalesDetailsByMasterId(salesMasterId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    apiService.getAllSalesDetails(tenant).body()
                        ?.filter { it.sales_master.sales_master_id == salesMasterId } ?: emptyList()
                }

                val ledgers = apiService.getAllLedgers(tenant).body() ?: emptyList()
                
                // Fixed: use getAllMenuItems
                val items = apiService.getAllMenuItems(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                // Fetch existing product movements for this sale
                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(salesMasterId, tenant).body() ?: emptyList()
                } else emptyList()

                val transactionData = loadTransactionEditorData(
                    apiService = apiService,
                    tenant = tenant,
                    transactionId = master.transaction.transactionId,
                    transactionName = "ITEM SALES",
                    fallbackTransactionId = "34L",
                    billId = salesMasterId,
                    member = master.member_id
                )
                _transactionId.value = transactionData.transactionId
                _allTransactionSettings.value = transactionData.settings
                _transactionValues.value = transactionData.values

                _uiState.value = UiState.Success(master, details, ledgers.filter { it.group.group_name == "Customer"|| it.group.group_name == "Customers" || it.group.group_name == "Cash" }, productMovements, items)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load sales record")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    fun onTransactionValueChange(settingId: String, value: String) {
        _transactionValues.update { it + (settingId to value) }
    }

    fun updateSales(
        salesMasterId: String,
        customer: TblLedgerDetails,
        cartItems: List<SalesEditCartItem>,
        originalMaster: SalesMasterResponse,
        originalDetails: List<SalesDetailsResponse>,
        overDiscount: Double,
        remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val isProductEnabled = sessionManager.getInventorySetting()?.product == true
                val isVehicleEnabled = sessionManager.getInventorySetting()?.vehicle == true
                val isIgst = customer.igst_status == "YES"
                val transactionId = _transactionId.value

                // ----------------------------------------------------------------
                // 1. Identify and Delete Removed Items
                // ----------------------------------------------------------------
                val cartDetailIds = cartItems.map { it.detailId }.filter { it > 0 }.toSet()
                val removedDetails = originalDetails.filter { it.sales_details_id !in cartDetailIds }
                
                for (removed in removedDetails) {
                    apiService.deleteSalesDetails(removed.sales_details_id, tenant)
                    
                    // Revert stock (Sale = Out, so Deleting Sale = In)
                    val unitConversion = try {
                        apiService.getUnitById(removed.unit.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    val removedQty = removed.qty + (unitConversion * removed.box)
                    apiService.updateStockPlus(removed.menu_item.menu_item_id, removedQty, tenant)
                    
                    if (isBatchEnabled && removed.batch_id.isNotBlank()) {
                        val existingBatch = apiService.getBatchByBatchNumber(removed.batch_id, tenant).body()
                        if (existingBatch != null) {
                            val revertedQty = existingBatch.stock_qty + removedQty
                            apiService.updateStockQtyByBatchNumber(removed.batch_id, revertedQty, tenant)
                        }
                    }
                }

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQtyCount = 0.0

                val updatedDetails = mutableListOf<Pair<Long, SalesDetailsRequest>>()

                // ----------------------------------------------------------------
                // 2. Build updated sales details
                // ----------------------------------------------------------------
                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse

                    val taxSplits =
                        apiService.getTaxById(menu.tax_id, tenant)


                    val cgstPer = taxSplits.cgst_per
                    val sgstPer = taxSplits.sgst_per
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0

                    val gstResult = calculateGst(
                        amount = cartItem.amount,
                        gstRate = totalTaxPer,
                        isInclusive = isTaxIncluded,
                        sgst = sgstPer,
                        cgst = cgstPer
                    )

                    updatedDetails.add(
                        cartItem.detailId to SalesDetailsRequest(
                            sales_details_id = cartItem.detailId,
                            sales_master_id = salesMasterId,
                            menu_item_id = menu.menu_item_id,
                            unit_id = cartItem.unitId,
                            qty = cartItem.unitQty,
                            box = cartItem.boxQty,
                            rate = cartItem.rate,
                            amount = gstResult.basePrice,
                            discount = cartItem.discount,
                            batch_id = if (isBatchEnabled) cartItem.batchId else "B1",
                            tax_id = menu.tax_id,
                            tax_amount = gstResult.gstAmount,
                            cgst_per = if (isIgst) 0.0 else cgstPer,
                            cgst_amt = if (isIgst) 0.0 else gstResult.cgst,
                            sgst_per = if (isIgst) 0.0 else sgstPer,
                            sgst_amt = if (isIgst) 0.0 else gstResult.sgst,
                            igst_per = if (isIgst) totalTaxPer else 0.0,
                            igst_amt = if (isIgst) gstResult.gstAmount else 0.0,
                            profit_per = 0.0,
                            profit_amt = 0.0,
                            total = gstResult.totalPrice,
                            is_active = true,
                            free_qty = cartItem.freeQty
                        )
                    )

                    totalTaxAmount += gstResult.gstAmount
                    totalAmount += gstResult.basePrice
                    totalBox += cartItem.boxQty
                    totalQtyCount += cartItem.unitQty
                }

                val currentExtraCharges = extraCharges.value
                val totalNetAmount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount

                // ----------------------------------------------------------------
                // 3. Update sales master
                // ----------------------------------------------------------------
                val masterRequest = SalesMasterRequest(
                    sales_master_id = salesMasterId,
                    sales_date = originalMaster.sales_date,
                    sales_time = originalMaster.sales_time,
                    ledger_id = customer.ledger_id,
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount + currentExtraCharges,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = originalMaster.godown_id,
                    is_active = true,
                    transaction_id = transactionId.toString(),
                    voucher_id = originalMaster.voucher.voucher_id,
                    member =  originalMaster.member,
                    member_id =  originalMaster.member_id
                )

                val masterResponse = apiService.updateSalesMaster(salesMasterId, masterRequest, tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to update sales master")
                    return@launch
                }

                // Product movements reset
                if (isProductEnabled) {
                    try {
                        val existing = apiService.getInvProductDetailsByMemberId(salesMasterId, tenant).body() ?: emptyList()
                        for (p in existing) {
                            apiService.updateInvProductDetailsByActive(p.product_details_id, p.productMaster.product_master_id, tenant)
                        }
                    } catch (_: Exception) {}
                }

                // ----------------------------------------------------------------
                // 4. Update sales details & handle stock delta
                // ----------------------------------------------------------------
                for ((index, detailPair) in updatedDetails.withIndex()) {
                    val (detailId, detailRequest) = detailPair
                    val cartItem = cartItems[index]
                    
                    if (detailId > 0L) {
                        try {
                            apiService.updateSalesDetails(detailId, detailRequest, tenant)
                        } catch (_: Exception) {
                            apiService.createSalesDetails(detailRequest, tenant)
                        }
                    } else {
                        apiService.createSalesDetails(detailRequest, tenant)
                    }

                    // Stock delta update
                    val menu = cartItem.menuItemResponse
                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }

                    val newTotalQty = cartItem.unitQty + (unitConversion * cartItem.boxQty)
                    val originalDetail = originalDetails.find { it.sales_details_id == detailId }
                    val oldTotalQty = if (originalDetail != null)
                        originalDetail.qty + (unitConversion * originalDetail.box)
                    else 0.0

                    val qtyDelta = newTotalQty - oldTotalQty
                    try {
                        when {
                            qtyDelta > 0.0 -> apiService.updateStockMinus(menu.menu_item_id, qtyDelta, tenant)
                            qtyDelta < 0.0 -> apiService.updateStockPlus(menu.menu_item_id, -qtyDelta, tenant)
                        }
                    } catch (_: Exception) { }

                    if (isBatchEnabled && cartItem.batchId.isNotBlank()) {
                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(cartItem.batchId, tenant).body()
                            if (existingBatch != null) {
                                val newBatchQty = (existingBatch.stock_qty - qtyDelta).coerceAtLeast(0.0)
                                apiService.updateStockQtyByBatchNumber(cartItem.batchId, newBatchQty, tenant)
                            }
                        } catch (_: Exception) { }
                    }

                    // Re-create product movements
                    if (isProductEnabled && cartItem.productEntries.isNotEmpty()) {
                        val productDetailsRequests = cartItem.productEntries.mapNotNull { entry ->
                            val masters = apiService.getInvProductMasterByProductNo(entry.imeiOrSerial, tenant).body()
                            val productMaster = masters?.firstOrNull { it.productMaster.item.menu_item_id == menu.menu_item_id }?.productMaster
                            
                            productMaster?.let { m ->
                                InvProductDetailsRequest(
                                    product_master_id = m.product_master_id,
                                    ledger_id = customer.ledger_id,
                                    godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                                    product_date = getCurrentDateModern(),
                                    member = customer.ledger_name,
                                    member_id = salesMasterId,
                                    bill_no = salesMasterId,
                                    purpose = "SALES (EDITED)",
                                    bagin = 0.0,
                                    bagout = 1.0,
                                    row = "0L",
                                    batch_id = if (isBatchEnabled) cartItem.batchId else "B1",
                                    is_active = true
                                )
                            }
                        }
                        if (productDetailsRequests.isNotEmpty()) {
                            apiService.createBulkInvProductDetails(productDetailsRequests, tenant)
                        }
                    }
                }

                // ----------------------------------------------------------------
                // 5. Update Ledger & Auditing
                // ----------------------------------------------------------------
                try {
                    val originalNetAmount = originalMaster.net_amount
                    val currentBalance = customer.opening_balance.toSafeDouble()
                    val balanceDelta = totalNetAmount - originalNetAmount
                    val newBalance = currentBalance + balanceDelta
                    apiService.updateLedgerBalance(
                        id = customer.ledger_id,
                        request = TblInvLedgerBalance(
                            ledger_id = customer.ledger_id,
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                } catch (_: Exception) { }

                try {
                    val voucherName = originalMaster.voucher.voucher_name ?: ""
                    val voucherIdStr = originalMaster.voucher.voucher_id.toString()
                    val ledgerDetails = listOf(
                        TblLedgerDetailIdRequest(
                            id = "5L",
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = voucherName,
                            member = voucherIdStr,
                            member_id = salesMasterId,
                            purpose = "SALES EDIT - $salesMasterId",
                            amount_in = totalNetAmount,
                            amount_out = 0.0,
                            party_id = customer.ledger_id
                        ),
                        TblLedgerDetailIdRequest(
                            id = customer.ledger_id,
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = voucherName,
                            member = voucherIdStr,
                            member_id = salesMasterId,
                            purpose = "SALES EDIT - $salesMasterId",
                            amount_in = 0.0,
                            amount_out = totalNetAmount,
                            party_id = "5L"
                        )
                    )
                    apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                } catch (_: Exception) { }

                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = "5L",
                            modify_date = getCurrentDateModern(),
                            modify_time = getCurrentTimeModern(),
                            groups = "MODIFIED",
                            counter_id = counterId,
                            user_id = staffId,
                            created_date = getCurrentDateModern(),
                            member = "${originalMaster.voucher.voucher_id}",
                            member_id = salesMasterId,
                            narration = "SALES EDIT - $salesMasterId",
                            credit = totalNetAmount,
                            debit = 0.0
                        ),
                        tenant
                    )
                } catch (_: Exception) { }

                try {
                    val transactionSettings = _allTransactionSettings.value
                    val transactionDetails = transactionSettings.map { setting ->
                        val rawValue = _transactionValues.value[setting.row] ?: setting.defaultValue ?: "0.0"
                        val isPercentageSetting = setting.dataType?.trim()?.uppercase() in setOf("P", "PCT", "PERCENT", "PERCENTAGE")
                        val storedAmount = if (isPercentageSetting) {
                            val percentage = rawValue.toDoubleOrNull() ?: 0.0
                            (totalAmount * percentage / 100.0).toString()
                        } else {
                            transactionDetailAmount(
                                setting.name,
                                totalAmount,
                                totalTaxAmount,
                                currentExtraCharges,
                                overDiscount,
                                customer.igst_status == "YES",
                                rawValue
                            )
                        }
                        InvTransactionDetailsRequest(
                            transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = customer.ledger_id,
                            memberId = salesMasterId,
                            billNo = setting.row,
                            name = setting.name,
                            percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                            amount = storedAmount,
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

                _saveState.value = SaveState.Success(salesMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }

    fun cancelSales(
        salesMasterId: String,
        originalMaster: SalesMasterResponse,
        originalDetails: List<SalesDetailsResponse>
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val isProductEnabled = sessionManager.getInventorySetting()?.product == true

                // 1. Mark Master as inactive
                val masterRequest = SalesMasterRequest(
                    sales_master_id = originalMaster.sales_master_id,
                    sales_date = originalMaster.sales_date,
                    sales_time = originalMaster.sales_time,
                    ledger_id = originalMaster.ledger.ledger_id,
                    total_box = originalMaster.total_box,
                    total_qty = originalMaster.total_qty,
                    total_amount = originalMaster.total_amount,
                    total_tax = originalMaster.total_tax,
                    discount = originalMaster.discount,
                    net_amount = originalMaster.net_amount,
                    remarks = "CANCELLED: ${originalMaster.remarks}",
                    godown_id = originalMaster.godown_id,
                    is_active = false,
                    transaction_id = originalMaster.transaction.transactionId ?: "34L",
                    voucher_id = originalMaster.voucher.voucher_id,
                    member =  originalMaster.member,
                    member_id =  originalMaster.member_id
                )
                
                apiService.updateSalesMaster(salesMasterId, masterRequest, tenant)

                // 2. Revert Stock for all details
                for (detail in originalDetails) {
                    val unitConversion = try {
                        apiService.getUnitById(detail.unit.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    
                    val qtyToRevert = detail.qty + (unitConversion * detail.box)
                    apiService.updateStockPlus(detail.menu_item.menu_item_id, qtyToRevert, tenant)
                    
                    if (isBatchEnabled && detail.batch_id.isNotBlank()) {
                        val existingBatch = apiService.getBatchByBatchNumber(detail.batch_id, tenant).body()
                        if (existingBatch != null) {
                            val revertedQty = existingBatch.stock_qty + qtyToRevert
                            apiService.updateStockQtyByBatchNumber(detail.batch_id, revertedQty, tenant)
                        }
                    }
                    
                    // Update details to be inactive
                    val detailRequest = SalesDetailsRequest(
                        sales_master_id = salesMasterId,
                        menu_item_id = detail.menu_item.menu_item_id,
                        unit_id = detail.unit.unit_id,
                        qty = detail.qty,
                        box = detail.box,
                        rate = detail.rate,
                        amount = detail.amount,
                        discount = detail.discount,
                        batch_id = detail.batch_id,
                        tax_id = detail.tax.tax_id,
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
                        sales_details_id = detail.sales_details_id,
                        free_qty = detail.free_qty
                    )
                    apiService.updateSalesDetails(detail.sales_details_id, detailRequest, tenant)
                }

                // 3. Reset product movements
                if (isProductEnabled) {
                    try {
                        val existing = apiService.getInvProductDetailsByMemberId(salesMasterId, tenant).body() ?: emptyList()
                        for (p in existing) {
                            apiService.updateInvProductDetailsByActive(p.product_details_id, p.productMaster.product_master_id, tenant)
                        }
                    } catch (_: Exception) {}
                }

                // 4. Revert Ledger Balance
                try {
                    val customer = originalMaster.ledger
                    val newBalance = customer.opening_balance.toSafeDouble() - originalMaster.net_amount
                    apiService.updateLedgerBalance(
                        id = customer.ledger_id,
                        request = TblInvLedgerBalance(
                            ledger_id = customer.ledger_id,
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                } catch (_: Exception) {}

                _saveState.value = SaveState.Success(salesMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Failed to cancel sale")
            }
        }
    }
}
