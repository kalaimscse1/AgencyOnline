package com.resb.agencyonline.ui.viewModel.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class SalesEditCartItem(
    val detailId: Long,
    val menuItemResponse: TblMenuItemResponse,
    val unitId: Long,
    val batchId: String,
    val boxQty: Double,
    val unitQty: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val total: Double = 0.0,
    val freeQty: Double = 0.0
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
            val ledgers: List<TblLedgerDetails>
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

                val ledgers = apiService.findByCustomer(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                _uiState.value = UiState.Success(master, details, ledgers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load sales record")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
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
                val staffId = sessionManager.getUser()?.staff_id ?: 0L
                val counterId = sessionManager.getUser()?.counter_id ?: 0L
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val isIgst = customer.igst_status == "YES"
                val transactionId = originalMaster.transaction.transactionId ?: 34L

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val updatedDetails = mutableListOf<Pair<Long, SalesDetailsRequest>>()

                // ----------------------------------------------------------------
                // 1. Build updated sales details with recalculated GST
                // ----------------------------------------------------------------
                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse

                    val taxSplits = try {
                        apiService.getTaxSplit(menu.tax_id, tenant)
                    } catch (_: Exception) { emptyList() }

                    val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                    val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0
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
                            batch_id = cartItem.batchId,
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
                    totalQty += cartItem.unitQty
                }

                val totalNetAmount = totalAmount + totalTaxAmount - overDiscount

                // ----------------------------------------------------------------
                // 2. Update sales master
                // ----------------------------------------------------------------
                val masterRequest = SalesMasterRequest(
                    sales_master_id = salesMasterId,
                    sales_date = originalMaster.sales_date,
                    sales_time = originalMaster.sales_time,
                    ledger_id = customer.ledger_id.toLong(),
                    total_box = totalBox,
                    total_qty = totalQty,
                    total_amount = totalAmount,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = originalMaster.godown_id,
                    is_active = originalMaster.is_active,
                    transaction_id = transactionId,
                    voucher_id = originalMaster.voucher.voucher_id,
                    vehicle_id = originalMaster.vehicle.vehicle_id,
                    customer_id = originalMaster.customer.customer_id,
                    sales_man_id = originalMaster.sales_man.staff_id
                )

                val masterResponse = apiService.updateSalesMaster(salesMasterId, masterRequest, tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to update sales master")
                    return@launch
                }

                // ----------------------------------------------------------------
                // 3. Update sales details
                // ----------------------------------------------------------------
                for ((detailId, detailRequest) in updatedDetails) {
                    if (detailId > 0L) {
                        try {
                            apiService.updateSalesDetails(detailId, detailRequest, tenant)
                        } catch (_: Exception) {
                            apiService.createSalesDetails(detailRequest, tenant)
                        }
                    } else {
                        apiService.createSalesDetails(detailRequest, tenant)
                    }
                }

                // ----------------------------------------------------------------
                // 4. Stock delta update + batch stock
                // Sales = stock DECREASES (goods going out to customer)
                // ----------------------------------------------------------------
                for ((index, cartItem) in cartItems.withIndex()) {
                    val (_, detailRequest) = updatedDetails[index]
                    val menu = cartItem.menuItemResponse

                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }

                    val newTotalQty = cartItem.unitQty + (unitConversion * cartItem.boxQty)
                    val originalDetail = originalDetails.find { it.sales_details_id == cartItem.detailId }
                    val oldTotalQty = if (originalDetail != null)
                        originalDetail.qty + (unitConversion * originalDetail.box)
                    else 0.0

                    val qtyDelta = newTotalQty - oldTotalQty

                    // 4a. Adjust item master stock
                    try {
                        when {
                            qtyDelta > 0.0 -> apiService.updateStockMinus(menu.menu_item_id, qtyDelta, tenant)
                            qtyDelta < 0.0 -> apiService.updateStockPlus(menu.menu_item_id, -qtyDelta, tenant)
                        }
                    } catch (_: Exception) { }

                    // 4b. Adjust batch stock if enabled
                    if (isBatchEnabled && cartItem.batchId.isNotBlank()) {
                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(cartItem.batchId, tenant).body()
                            if (existingBatch != null) {
                                val newBatchQty = (existingBatch.stock_qty - qtyDelta).coerceAtLeast(0.0)
                                apiService.updateStockQtyByBatchNumber(cartItem.batchId, newBatchQty, tenant)
                            }
                        } catch (_: Exception) { }
                    }
                }

                // ----------------------------------------------------------------
                // 5. Item details (outward movement records for sales)
                // ----------------------------------------------------------------
                try {
                    val itemDetailsList = cartItems.mapIndexed { i, cartItem ->
                        val (_, detailRequest) = updatedDetails[i]
                        val unitConversion = try {
                            apiService.getUnitById(cartItem.menuItemResponse.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                        } catch (_: Exception) { 1L }
                        TblItemDetailsRequest(
                            item_id = detailRequest.menu_item_id,
                            godown_id = 1,
                            party_member = "${originalMaster.voucher.voucher_id}",
                            party_id = "5",
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            member = customer.ledger_id.toString(),
                            member_id = salesMasterId,
                            bag_per_amt = 0.0,
                            bag_in = 0.0,
                            bag_out = cartItem.unitQty + (unitConversion * cartItem.boxQty),
                            weight_in = 0.0,
                            weight_out = 0.0,
                            amount_in = detailRequest.total,
                            amount_out = 0.0
                        )
                    }
                    if (itemDetailsList.isNotEmpty()) {
                        apiService.createBulkItemDetails(itemDetailsList, tenant)
                    }
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 6. Transaction details (SALES / CGST / SGST / IGST / TAX / DISCOUNT PAID)
                // ----------------------------------------------------------------
                try {
                    val transSettings = apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                    val transDetailsRequests = transSettings.map { setting ->
                        InvTransactionDetailsRequest(
                            transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = customer.ledger_id.toString(),
                            memberId = salesMasterId,
                            billNo = salesMasterId,
                            name = setting.name,
                            percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                            amount = when (setting.name?.uppercase()) {
                                "SALES"          -> totalAmount.toString()
                                "CGST"           -> if (isIgst) "0.0" else (totalTaxAmount / 2).toString()
                                "SGST"           -> if (isIgst) "0.0" else (totalTaxAmount / 2).toString()
                                "IGST"           -> if (isIgst) totalTaxAmount.toString() else "0.0"
                                "TAX"            -> totalTaxAmount.toString()
                                "DISCOUNT PAID"  -> overDiscount.toString()
                                else             -> ""
                            },
                            dataType = setting.dataType,
                            locked = setting.locked,
                            tableName = setting.tableName,
                            accounts = setting.accounts,
                            col_name = setting.col_name,
                            isActive = true
                        )
                    }
                    if (transDetailsRequests.isNotEmpty()) {
                        apiService.addAllInvTransactionDetails(transDetailsRequests, tenant)
                    }
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 7. Ledger balance — adjust customer outstanding by net-amount delta
                // ----------------------------------------------------------------
                try {
                    val originalNetAmount = originalMaster.net_amount
                    val currentBalance = customer.opening_balance.toSafeDouble()
                    val balanceDelta = totalNetAmount - originalNetAmount
                    val newBalance = currentBalance + balanceDelta
                    apiService.updateLedgerBalance(
                        id = customer.ledger_id.toLong(),
                        request = TblInvLedgerBalance(
                            ledger_id = customer.ledger_id.toLong(),
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 8. Ledger details — dual-entry for sales
                // ----------------------------------------------------------------
                try {
                    val voucherName = originalMaster.voucher.voucher_name ?: ""
                    val voucherIdStr = originalMaster.voucher.voucher_id.toString()
                    val ledgerDetails = listOf(
                        TblLedgerDetailIdRequest(
                            id = 5L,
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = voucherName,
                            member = voucherIdStr,
                            member_id = salesMasterId,
                            purpose = "SALES EDIT - $salesMasterId",
                            amount_in = totalNetAmount,
                            amount_out = 0.0,
                            party_id = customer.ledger_id.toLong()
                        ),
                        TblLedgerDetailIdRequest(
                            id = customer.ledger_id.toLong(),
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = voucherName,
                            member = voucherIdStr,
                            member_id = salesMasterId,
                            purpose = "SALES EDIT - $salesMasterId",
                            amount_in = 0.0,
                            amount_out = totalNetAmount,
                            party_id = 5L
                        )
                    )
                    apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 9. Auditing — record this edit with groups = "MODIFIED"
                // ----------------------------------------------------------------
                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = 5L,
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

                _saveState.value = SaveState.Success(salesMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
