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
        invoiceNo: String,
        invoiceDate: String,
        overDiscount: Double,
        remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val supplier = originalMaster.ledger

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val updatedDetails = mutableListOf<Pair<Long, TblPurchaseReturnDetailsRequest>>()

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

                _saveState.value = SaveState.Success(returnMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
