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

                val updatedDetails = mutableListOf<Pair<Long, SalesDetailsRequest>>()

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
                    transaction_id = originalMaster.transaction.transactionId ?: 34L,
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

                _saveState.value = SaveState.Success(salesMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
