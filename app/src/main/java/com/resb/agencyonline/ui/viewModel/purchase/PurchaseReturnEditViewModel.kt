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

data class PurchaseReturnEditCartItem(
    val returnDetailId: Long,
    val menuItemResponse: TblMenuItemResponse,
    val returnQty: Double,
    val returnBox: Double,
    val returnAmount: Double,
    val returnTotal: Double,
    val returnTaxAmount: Double,
    val batchId: String = "",
    val unitId: String = "",
    val rate: Double = 0.0,
    val mrpRate: Double = 0.0,
    val salesRate: Double = 0.0,
    val discount: Double = 0.0,
    val purQty: Double = 0.0,
    val purBox: Double = 0.0,
    val productEntries: List<ProductEntry> = emptyList()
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
            val purchaseDetails: List<PurchaseDetailsResponse>,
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

    fun loadPurchaseReturn(returnMasterId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val allReturnMasters = apiService.getAllPurchaseReturnMasters(tenant).body() ?: emptyList()
                val returnMaster = allReturnMasters.find { it.purchase_return_master_id == returnMasterId }
                    ?: run { _uiState.value = UiState.Error("Purchase return not found"); return@launch }

                val returnDetails = try { apiService.getPurchaseReturnDetailsByMasterId(returnMasterId, tenant).body() ?: emptyList() } catch (_: Exception) { emptyList() }
                val purchaseDetails = try { apiService.getPurchaseDetailsByMasterId(returnMaster.purchase_master.purchase_master_id, tenant).body() ?: emptyList() } catch (_: Exception) { emptyList() }
                
                val availableItems = apiService.getAllMenuItems(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()
                val transactionData = loadTransactionEditorData(
                    apiService,
                    tenant,
                    transactionId = returnMaster.transaction.transactionId?:"","PURCHASE RETURN",
                    returnMaster.transaction.transactionId ?: "34L",
                    returnMasterId
                )
                _transactionId.value = transactionData.transactionId
                _allTransactionSettings.value = transactionData.settings
                _transactionValues.value = transactionData.values

                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(returnMasterId, tenant).body() ?: emptyList()
                } else emptyList()

                _uiState.value = UiState.Success(returnMaster, returnDetails, purchaseDetails, productMovements, availableItems)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load purchase return")
            }
        }
    }

    fun resetSaveState() { _saveState.value = SaveState.Idle }

    fun onTransactionValueChange(settingId: String, value: String) {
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

    fun updatePurchaseReturn(
        returnMasterId: String, originalMaster: TblPurchaseReturnMasterResponse,
        cartItems: List<PurchaseReturnEditCartItem>, originalReturnDetails: List<TblPurchaseReturnDetailsResponse>,
        invoiceNo: String, invoiceDate: String, overDiscount: Double, remarks: String
    ) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val supplier = originalMaster.ledger

                val cartDetailIds = cartItems.map { it.returnDetailId }.filter { it > 0 }.toSet()
                val removedDetails = originalReturnDetails.filter { it.purchase_return_details_id !in cartDetailIds }

                for (removed in removedDetails) {
                    apiService.deletePurchaseReturnDetails(removed.purchase_return_details_id, tenant)
                    val unitConversion = try { apiService.getUnitById(removed.unit.unit_id.toInt(), tenant).body()?.conversion ?: 1L } catch (_: Exception) { 1L }
                    apiService.updateStockPlus(removed.menu_item.menu_item_id, removed.qty + (unitConversion * removed.box), tenant)
                }

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBoxCount = 0.0
                var totalQtyCount = 0.0
                val updatedDetails = mutableListOf<Pair<Long, TblPurchaseReturnDetailsRequest>>()

                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse
                    val isIgst = supplier.igst_status == "YES"
                    val taxSplits = try { apiService.getTaxSplit(menu.tax_id, tenant) } catch (_: Exception) { emptyList() }
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
                    val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                    val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0

                    val gstResult = calculateGst(amount = cartItem.returnAmount, gstRate = totalTaxPer, isInclusive = isTaxIncluded, 
                        sgst = sgstPer, 
                        cgst = cgstPer)

                    updatedDetails.add(
                        cartItem.returnDetailId to TblPurchaseReturnDetailsRequest(
                            purchase_return_details_id = cartItem.returnDetailId,
                            purchase_return_master_id = returnMasterId,
                            menu_item_id = menu.menu_item_id,
                             unit_id = cartItem.unitId.toString(),
                            qty = cartItem.returnQty,
                            box = cartItem.returnBox,
                            free_qty = 0.0,
                            mrp_rate = cartItem.mrpRate,
                            rate = cartItem.rate,
                            cost = cartItem.rate,
                            sales_rate = cartItem.salesRate,
                            amount = gstResult.basePrice,
                            discount = cartItem.discount,
                            batch_id = cartItem.batchId,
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
                            pur_qty = cartItem.purQty,
                            pur_box = cartItem.purBox
                        )
                    )
                    totalTaxAmount += gstResult.gstAmount
                    totalAmount += gstResult.basePrice
                    totalBoxCount += cartItem.returnBox
                    totalQtyCount += cartItem.returnQty
                }

                val currentExtraCharges = extraCharges.value
                val masterRequest = TblPurchaseReturnMasterRequest(
                    purchase_return_master_id = returnMasterId, purchase_return_date = originalMaster.purchase_return_date,
                     purchase_return_time = originalMaster.purchase_return_time, ledger_id = supplier.ledger_id.toString(),
                    invoice_no = invoiceNo, invoice_date = invoiceDate.ifBlank { originalMaster.invoice_date },
                    total_qty = totalQtyCount, total_amount = totalAmount + currentExtraCharges, total_tax = totalTaxAmount,
                    discount = overDiscount, net_amount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount,
                     remarks = remarks, godown_id = originalMaster.godown_id, transaction_id = _transactionId.value.toString(), total_box = totalBoxCount,
                    is_active = 1L, purchase_master_id = originalMaster.purchase_master.purchase_master_id, member = originalMaster.member, member_id = originalMaster.member_id
                )

                if (apiService.updatePurchaseReturnMaster(returnMasterId, masterRequest, tenant).isSuccessful) {
                    for ((detailId, detailReq) in updatedDetails) {
                        if (detailId > 0) apiService.updatePurchaseReturnDetails(detailId, detailReq, tenant) else apiService.createPurchaseReturnDetails(detailReq, tenant)
                    }
                    try {
                        val transactionSettings = apiService.getInvTransactionSettingsByTransactionId(_transactionId.value, tenant)
                        val transactionDetails = transactionSettings.map { setting ->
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
                    _saveState.value = SaveState.Success(returnMasterId)
                } else {
                    _saveState.value = SaveState.Error("Update failed")
                }
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
