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
import java.math.BigDecimal
import javax.inject.Inject

data class PurchaseEditCartItem(
    val detailId: Long,
    val menuItemResponse: TblMenuItemResponse,
    val batchNumber: String,
    val expiryDate: String,
    val boxQty: Double,
    val unitQty: Double,
    val rate: Double,
    val mrpRate: Double,
    val salesRate: Double,
    val amount: Double,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val total: Double = 0.0,
    val productEntries: List<ProductEntry> = emptyList() // For serialized product tracking
)

@HiltViewModel
class PurchaseEditViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val purchaseMaster: PurchaseMasterResponse,
            val purchaseDetails: List<PurchaseDetailsResponse>,
            val ledgers: List<TblLedgerDetails>,
            val existingProductDetails: List<InvProductDetailsResponse> = emptyList(),
            val availableItems: List<TblMenuItemResponse> = emptyList()
        ) : UiState()
        data class Error(val message: String) : UiState()
    }

    sealed class SaveState {
        object Idle : SaveState()
        object Saving : SaveState()
        data class Success(val purchaseMasterId: String) : SaveState()
        data class Error(val message: String) : SaveState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)

    fun loadPurchase(purchaseMasterId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                val masters = apiService.getAllPurchaseMasters(tenant).body() ?: emptyList()
                val master = masters.find { it.purchase_master_id == purchaseMasterId }
                    ?: run {
                        _uiState.value = UiState.Error("Purchase not found: $purchaseMasterId")
                        return@launch
                    }

                val details = try {
                    apiService.getPurchaseDetailsByMasterId(purchaseMasterId, tenant).body() ?: emptyList()
                } catch (_: Exception) {
                    apiService.getAllPurchaseDetails(tenant).body()
                        ?.filter { it.purchase_master.purchase_master_id == purchaseMasterId } ?: emptyList()
                }

                val ledgers = apiService.findBySupplier(tenant).body() ?: emptyList()
                
                // Fixed: use getAllMenuItems
                val items = apiService.getAllMenuItems(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(purchaseMasterId, tenant).body() ?: emptyList()
                } else emptyList()

                _uiState.value = UiState.Success(master, details, ledgers, productMovements, items)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load purchase")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    fun deleteProductEntry(purchaseMasterId: String, detail: InvProductDetailsResponse) {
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

    fun updatePurchase(
        purchaseMasterId: String,
        supplier: TblLedgerDetails,
        cartItems: List<PurchaseEditCartItem>,
        originalMaster: PurchaseMasterResponse,
        originalDetails: List<PurchaseDetailsResponse>,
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
                val isProductEnabled = sessionManager.getInventorySetting()?.product == true

                // 1. Identify and Delete Removed Items
                val cartDetailIds = cartItems.map { it.detailId }.filter { it > 0 }.toSet()
                val removedDetails = originalDetails.filter { it.purchase_details_id !in cartDetailIds }
                
                for (removed in removedDetails) {
                    apiService.deletePurchaseDetails(removed.purchase_details_id, tenant)
                    val unitConversion = try {
                        apiService.getUnitById(removed.unit.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    val removedQty = removed.qty + (unitConversion * removed.box)
                    apiService.updateStockMinus(removed.menu_item.menu_item_id, removedQty, tenant)
                    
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
                var totalBox = 0.0
                var totalQtyCount = 0.0

                val updatedDetails = mutableListOf<Pair<Long, PurchaseDetailsRequest>>()

                // 2. Build updated purchase details
                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse
                    val isIgst = supplier.igst_status == "YES"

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

                    val detailId = cartItem.detailId
                    updatedDetails.add(
                        detailId to PurchaseDetailsRequest(
                            purchase_details_id = detailId,
                            purchase_master_id = purchaseMasterId,
                            menu_item_id = menu.menu_item_id,
                            unit_id = menu.unit_id,
                            qty = cartItem.unitQty,
                            box = cartItem.boxQty,
                            free_qty = 0.0,
                            mrp_rate = cartItem.mrpRate,
                            rate = cartItem.rate,
                            cost = cartItem.rate,
                            sales_rate = cartItem.salesRate,
                            amount = gstResult.basePrice,
                            discount = cartItem.discount,
                            batch_id = if (isBatchEnabled) cartItem.batchNumber else "B1",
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
                            is_active = 1L
                        )
                    )
                    totalTaxAmount += gstResult.gstAmount
                    totalAmount += gstResult.basePrice
                    totalBox += cartItem.boxQty
                    totalQtyCount += cartItem.unitQty
                }

                val totalNetAmount = totalAmount + totalTaxAmount - overDiscount
                val masterRequest = PurchaseMasterRequest(
                    purchase_master_id = purchaseMasterId,
                    purchase_date = originalMaster.purchase_date,
                    purchase_time = originalMaster.purchase_time,
                    ledger_id = supplier.ledger_id?.toLong() ?: 0L,
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { originalMaster.invoice_date },
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = 1L,
                    transaction_id = 33L,
                    is_active = 1L
                )

                val masterResponse = apiService.updatePurchaseMaster(purchaseMasterId, masterRequest, tenant)
                if (masterResponse.isSuccessful) {
                    for (detailPair in updatedDetails) {
                        val (detailId, detailRequest) = detailPair
                        if (detailId > 0L) {
                            apiService.updatePurchaseDetails(detailId, detailRequest, tenant)
                        } else {
                            apiService.createPurchaseDetails(detailRequest, tenant)
                        }
                    }

                    // Product-enabled rows keep existing product codes untouched. Only
                    // entries that are new in the edit dialog are staged and persisted.
                    if (isProductEnabled) {
                        val existingProductDetails = try {
                            apiService.getInvProductDetailsByMemberId(purchaseMasterId, tenant)
                                .body()
                                .orEmpty()
                                .filter { it.is_active }
                        } catch (_: Exception) {
                            emptyList()
                        }

                        for (cartItem in cartItems) {
                            if (!cartItem.menuItemResponse.show_product) continue

                            val existingProductNos = existingProductDetails
                                .filter { it.row == cartItem.menuItemResponse.menu_item_id }
                                .map { it.productMaster.product_no }
                                .toSet()

                            for (entry in cartItem.productEntries) {
                                if (entry.imeiOrSerial.isBlank() || entry.imeiOrSerial in existingProductNos) continue

                                try {
                                    apiService.createTmpProduct(
                                        TmpProductRequest(
                                            purchase_master_id = purchaseMasterId,
                                            menu_item_id = cartItem.menuItemResponse.menu_item_id,
                                            product_no = entry.imeiOrSerial,
                                            model = entry.model,
                                            description = entry.description
                                        ),
                                        tenant
                                    )

                                    val masterResponse = apiService.createInvProductMaster(
                                        InvProductMasterRequest(
                                            product_no = entry.imeiOrSerial,
                                            model = entry.model,
                                            color = entry.color,
                                            description = entry.description,
                                            item_id = cartItem.menuItemResponse.menu_item_id
                                        ),
                                        tenant
                                    )

                                    val productMasterId = if (masterResponse.isSuccessful) {
                                        masterResponse.body()?.product_master_id ?: 0L
                                    } else {
                                        0L
                                    }

                                    if (productMasterId > 0L) {
                                        apiService.createInvProductDetails(
                                            InvProductDetailsRequest(
                                                product_master_id = productMasterId,
                                                ledger_id = supplier.ledger_id.toLong(),
                                                godown_id = originalMaster.godown_id,
                                                product_date = getCurrentDateModern(),
                                                member = originalMaster.transaction.transactionId?.toString() ?: "",
                                                member_id = purchaseMasterId,
                                                row = cartItem.menuItemResponse.menu_item_id,
                                                bill_no = purchaseMasterId,
                                                purpose = "PURCHASE",
                                                bagin = 1.0,
                                                batch_id = if (isBatchEnabled) cartItem.batchNumber else "B1"
                                            ),
                                            tenant
                                        )
                                    }
                                } catch (_: Exception) {
                                    // Product tracking must not invalidate the purchase update.
                                }
                            }
                        }

                        try {
                            apiService.deleteTmpProductsByPurchaseMasterId(purchaseMasterId, tenant)
                        } catch (_: Exception) {
                            // Best-effort staging cleanup.
                        }
                    }

                    _saveState.value = SaveState.Success(purchaseMasterId)
                } else {
                    _saveState.value = SaveState.Error("Failed to update purchase master")
                }
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
