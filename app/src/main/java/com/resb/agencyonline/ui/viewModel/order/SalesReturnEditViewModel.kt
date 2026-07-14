package com.resb.agencyonline.ui.viewModel.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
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
    val freeQty: Double = 0.0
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
            val ledgers: List<TblLedgerDetails>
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

    fun loadSalesReturn(returnMasterId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                val allMasters = apiService.getAllSalesReturnMasters(tenant).body() ?: emptyList()
                val master = allMasters.find { it.sales_return_master_id == returnMasterId }
                    ?: run {
                        _uiState.value = UiState.Error("Sales return not found: $returnMasterId")
                        return@launch
                    }

                val details = try {
                    apiService.getSalesReturnDetailsByMasterId(returnMasterId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }

                val ledgers = apiService.findByCustomer(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                _uiState.value = UiState.Success(master, details, ledgers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load sales return")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    fun updateSalesReturn(
        returnMasterId: String,
        customer: TblLedgerDetails,
        cartItems: List<SalesReturnEditCartItem>,
        originalMaster: SalesReturnMasterResponse,
        overDiscount: Double,
        remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isIgst = customer.igst_status == "YES"

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQty = 0.0

                val updatedDetails = mutableListOf<Pair<Long, SalesReturnDetailsRequest>>()

                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse

                    val taxSplits = try {
                        apiService.getTaxSplit(menu.tax_id, tenant)
                    } catch (_: Exception) { emptyList() }

                    val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                    val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0

                    val baseAmount = cartItem.amount
                    val taxAmount = if (isTaxIncluded) {
                        baseAmount - baseAmount / (1 + totalTaxPer / 100)
                    } else {
                        baseAmount * totalTaxPer / 100
                    }
                    val taxableAmount = if (isTaxIncluded) baseAmount - taxAmount else baseAmount
                    val cgstAmt = if (!isIgst) taxAmount * cgstPer / (cgstPer + sgstPer).coerceAtLeast(0.01) else 0.0
                    val sgstAmt = if (!isIgst) taxAmount - cgstAmt else 0.0
                    val igstAmt = if (isIgst) taxAmount else 0.0

                    updatedDetails.add(
                        cartItem.detailId to SalesReturnDetailsRequest(
                            sales_return_details_id = cartItem.detailId,
                            sales_return_master_id = returnMasterId,
                            menu_item_id = menu.menu_item_id,
                            unit_id = cartItem.unitId,
                            qty = cartItem.returnQty,
                            box = cartItem.returnBox,
                            rate = cartItem.rate,
                            amount = taxableAmount,
                            discount = cartItem.discount,
                            batch_id = cartItem.batchId,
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
                            free_qty = cartItem.freeQty,
                            sal_qty = cartItem.salQty,
                            sal_box = cartItem.salBox
                        )
                    )

                    totalTaxAmount += taxAmount
                    totalAmount += taxableAmount
                    totalBox += cartItem.returnBox
                    totalQty += cartItem.returnQty
                }

                val totalNetAmount = totalAmount + totalTaxAmount - overDiscount

                val masterRequest = SalesReturnMasterRequest(
                    sales_return_master_id = returnMasterId,
                    sales_return_date = originalMaster.sales_return_date,
                    sales_return_time = originalMaster.sales_return_time,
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
                    transaction_id = originalMaster.transaction.transactionId ?: 35L,
                    voucher_id = originalMaster.voucher.voucher_id,
                    vehicle_id = originalMaster.vehicle.vehicle_id,
                    customer_id = originalMaster.customer.customer_id,
                    sales_man_id = originalMaster.sales_man.staff_id,
                    sales_master_id = originalMaster.sales_master.sales_master_id
                )

                val masterResponse = apiService.updateSalesReturnMaster(returnMasterId, masterRequest, tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to update sales return master")
                    return@launch
                }

                for ((detailId, detailRequest) in updatedDetails) {
                    if (detailId > 0L) {
                        try {
                            apiService.updateSalesReturnDetails(detailId, detailRequest, tenant)
                        } catch (_: Exception) {
                            apiService.createSalesReturnDetails(detailRequest, tenant)
                        }
                    } else {
                        apiService.createSalesReturnDetails(detailRequest, tenant)
                    }
                }

                _saveState.value = SaveState.Success(returnMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
