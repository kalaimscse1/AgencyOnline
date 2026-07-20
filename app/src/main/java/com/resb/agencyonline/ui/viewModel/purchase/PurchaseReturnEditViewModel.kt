package com.resb.agencyonline.ui.viewModel.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.viewModel.order.calculateGst
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PurchaseReturnEditCartItem(
    val returnDetailId: Long,
    val detail: PurchaseDetailsResponse,
    val returnQty: Double,
    val returnBox: Double,
    val returnAmount: Double,
    val returnTotal: Double,
    val returnTaxAmount: Double
)

@HiltViewModel
class PurchaseReturnEditViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val returnMaster: TblPurchaseReturnMasterResponse,
            val returnDetails: List<TblPurchaseReturnDetailsResponse>,
            val purchaseDetails: List<PurchaseDetailsResponse>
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

    fun loadPurchaseReturn(returnMasterId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                val allReturnMasters = apiService.getAllPurchaseReturnMasters(tenant).body() ?: emptyList()
                val returnMaster = allReturnMasters.find { it.purchase_return_master_id == returnMasterId }
                    ?: run {
                        _uiState.value = UiState.Error("Purchase return not found: $returnMasterId")
                        return@launch
                    }

                val returnDetails = try {
                    apiService.getPurchaseReturnDetailsByMasterId(returnMasterId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    apiService.getAllPurchaseReturnDetails(tenant).body()
                        ?.filter { it.purchase_return_master.purchase_return_master_id == returnMasterId } ?: emptyList()
                }

                val purchaseDetails = try {
                    apiService.getPurchaseDetailsByMasterId(
                        returnMaster.purchase_master.purchase_master_id, tenant
                    ).body() ?: emptyList()
                } catch (_: Exception) { emptyList() }

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                _uiState.value = UiState.Success(returnMaster, returnDetails, purchaseDetails)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load purchase return")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    fun updatePurchaseReturn(
        returnMasterId: String,
        originalMaster: TblPurchaseReturnMasterResponse,
        cartItems: List<PurchaseReturnEditCartItem>,
        originalReturnDetails: List<TblPurchaseReturnDetailsResponse>,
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
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val supplier = originalMaster.ledger

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val updatedDetails = mutableListOf<Pair<Long, TblPurchaseReturnDetailsRequest>>()

                // ----------------------------------------------------------------
                // 1. Build updated purchase return details with recalculated GST
                // ----------------------------------------------------------------
                for (cartItem in cartItems) {
                    val detail = cartItem.detail
                    val menu = detail.menu_item
                    val isIgst = supplier.igst_status == "YES"

                    val taxSplits = try {
                        apiService.getTaxSplit(menu.tax_id, tenant)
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

                    updatedDetails.add(
                        cartItem.returnDetailId to TblPurchaseReturnDetailsRequest(
                            purchase_return_details_id = cartItem.returnDetailId,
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
                            batch_id = detail.batch_id,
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

                val totalNetAmount = totalAmount + totalTaxAmount - overDiscount

                // ----------------------------------------------------------------
                // 2. Update purchase return master
                // ----------------------------------------------------------------
                val masterRequest = TblPurchaseReturnMasterRequest(
                    purchase_return_master_id = returnMasterId,
                    purchase_return_date = originalMaster.purchase_return_date,
                    purchase_return_time = originalMaster.purchase_return_time,
                    ledger_id = supplier.ledger_id.toLong(),
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { getCurrentDateModern() },
                    total_qty = totalQty,
                    total_amount = totalAmount,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = originalMaster.godown_id,
                    transaction_id = originalMaster.transaction.transactionId ?: 34L,
                    total_box = totalBox,
                    is_active = 1L,
                    purchase_master_id = originalMaster.purchase_master.purchase_master_id
                )

                val masterResponse = apiService.updatePurchaseReturnMaster(returnMasterId, masterRequest, tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to update purchase return master")
                    return@launch
                }

                // ----------------------------------------------------------------
                // 3. Update purchase return details
                // ----------------------------------------------------------------
                for ((detailId, detailRequest) in updatedDetails) {
                    if (detailId > 0L) {
                        try {
                            apiService.updatePurchaseReturnDetails(detailId, detailRequest, tenant)
                        } catch (_: Exception) {
                            apiService.createPurchaseReturnDetails(detailRequest, tenant)
                        }
                    } else {
                        apiService.createPurchaseReturnDetails(detailRequest, tenant)
                    }
                }

                // ----------------------------------------------------------------
                // 4. Stock delta update + batch stock
                // Purchase return = returning goods to supplier = stock DECREASES
                // ----------------------------------------------------------------
                for ((index, cartItem) in cartItems.withIndex()) {
                    val (_, detailRequest) = updatedDetails[index]
                    val menu = cartItem.detail.menu_item

                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }

                    val newTotalQty = cartItem.returnQty + (unitConversion * cartItem.returnBox)
                    val originalReturnDetail = originalReturnDetails.find { it.purchase_return_details_id == cartItem.returnDetailId }
                    val oldTotalQty = if (originalReturnDetail != null)
                        originalReturnDetail.qty + (unitConversion * originalReturnDetail.box)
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
                    if (isBatchEnabled) {
                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(detailRequest.batch_id, tenant).body()
                            if (existingBatch != null) {
                                val newBatchQty = (existingBatch.stock_qty - qtyDelta).coerceAtLeast(0.0)
                                apiService.updateStockQtyByBatchNumber(detailRequest.batch_id, newBatchQty, tenant)
                            }
                        } catch (_: Exception) { }
                    }
                }

                // ----------------------------------------------------------------
                // 5. Item details (outward movement records for return)
                // ----------------------------------------------------------------
                try {
                    val itemDetailsList = updatedDetails.map { (_, detailRequest) ->
                        TblItemDetailsRequest(
                            item_id = detailRequest.menu_item_id,
                            godown_id = 1,
                            party_member = returnMasterId,
                            party_id = "${supplier.ledger_id}",
                            bill_no = returnMasterId,
                            date = getCurrentDateModern(),
                            member = supplier.ledger_id.toString(),
                            member_id = returnMasterId,
                            bag_per_amt = 0.0,
                            bag_in = 0.0,
                            bag_out = detailRequest.qty,
                            weight_in = 0.0,
                            weight_out = detailRequest.qty,
                            amount_in = 0.0,
                            amount_out = detailRequest.total
                        )
                    }
                    if (itemDetailsList.isNotEmpty()) {
                        apiService.createBulkItemDetails(itemDetailsList, tenant)
                    }
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 6. Ledger balance — adjust by net-amount delta (return reduces liability)
                // ----------------------------------------------------------------
                try {
                    val originalNetAmount = originalMaster.net_amount
                    val currentBalance = supplier.opening_balance.toSafeDouble()
                    val balanceDelta = totalNetAmount - originalNetAmount
                    val newBalance = (currentBalance - balanceDelta).coerceAtLeast(0.0)
                    apiService.updateLedgerBalance(
                        id = supplier.ledger_id.toLong(),
                        request = TblInvLedgerBalance(
                            ledger_id = supplier.ledger_id.toLong(),
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 7. Ledger details — reverse-of-purchase entries
                // ----------------------------------------------------------------
                try {
                    val ledgerDetails = listOf(
                        TblLedgerDetailIdRequest(
                            id = 6L,
                            bill_no = returnMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = returnMasterId,
                            member = returnMasterId,
                            member_id = returnMasterId,
                            purpose = "PURCHASE RETURN EDIT - $returnMasterId",
                            amount_in = totalNetAmount,
                            amount_out = 0.0,
                            party_id = supplier.ledger_id.toLong()
                        ),
                        TblLedgerDetailIdRequest(
                            id = supplier.ledger_id.toLong(),
                            bill_no = returnMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = returnMasterId,
                            member = returnMasterId,
                            member_id = returnMasterId,
                            purpose = "PURCHASE RETURN EDIT - $returnMasterId",
                            amount_in = 0.0,
                            amount_out = totalNetAmount,
                            party_id = 6L
                        )
                    )
                    apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                } catch (_: Exception) { }

                // ----------------------------------------------------------------
                // 8. Auditing — record this edit with groups = "MODIFIED"
                // ----------------------------------------------------------------
                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = 4L,
                            modify_date = getCurrentDateModern(),
                            modify_time = getCurrentTimeModern(),
                            groups = "MODIFIED",
                            counter_id = counterId,
                            user_id = staffId,
                            created_date = getCurrentDateModern(),
                            member = returnMasterId,
                            member_id = returnMasterId,
                            narration = "PURCHASE RETURN EDIT - $returnMasterId",
                            credit = totalNetAmount,
                            debit = 0.0
                        ),
                        tenant
                    )
                } catch (_: Exception) { }

                _saveState.value = SaveState.Success(returnMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
