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
            val existingProductDetails: List<InvProductDetailsResponse> = emptyList()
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

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(purchaseMasterId, tenant).body() ?: emptyList()
                } else emptyList()

                _uiState.value = UiState.Success(master, details, ledgers, productMovements)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load purchase")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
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

                // ----------------------------------------------------------------
                // 1. Identify and Delete Removed Items
                // ----------------------------------------------------------------
                val cartDetailIds = cartItems.map { it.detailId }.toSet()
                val removedDetails = originalDetails.filter { it.purchase_details_id !in cartDetailIds }
                
                for (removed in removedDetails) {
                    apiService.deletePurchaseDetails(removed.purchase_details_id, tenant)
                    
                    // Revert stock (Purchase = In, so Deleting Purchase = Out)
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

                // ----------------------------------------------------------------
                // 2. Build updated purchase details
                // ----------------------------------------------------------------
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
                            batch_id = cartItem.batchNumber,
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

                // ----------------------------------------------------------------
                // 3. Update purchase master
                // ----------------------------------------------------------------
                val transactionId = try {
                    val allTransactions = apiService.getAllInvTransactions(tenant)
                    allTransactions.find { it.transactionName?.contains("PURCHASE", ignoreCase = true) == true }
                        ?.transactionId ?: 33L
                } catch (_: Exception) { 33L }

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
                    transaction_id = transactionId,
                    is_active = 1L
                )

                val masterResponse = apiService.updatePurchaseMaster(purchaseMasterId, masterRequest, tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to update purchase master")
                    return@launch
                }

                // Product movements reset
                if (isProductEnabled) {
                    try {
                        val existing = apiService.getInvProductDetailsByMemberId(purchaseMasterId, tenant).body() ?: emptyList()
                        for (p in existing) {
                            apiService.updateInvProductDetailsByActive(p.product_details_id, p.productMaster.product_master_id, tenant)
                        }
                    } catch (_: Exception) {}
                }

                // ----------------------------------------------------------------
                // 4. Update details & handle stock delta
                // ----------------------------------------------------------------
                for ((index, detailPair) in updatedDetails.withIndex()) {
                    val (detailId, detailRequest) = detailPair
                    val cartItem = cartItems[index]
                    
                    if (detailId > 0L) {
                        try {
                            apiService.updatePurchaseDetails(detailId, detailRequest, tenant)
                        } catch (_: Exception) {
                            apiService.createPurchaseDetails(detailRequest, tenant)
                        }
                    } else {
                        apiService.createPurchaseDetails(detailRequest, tenant)
                    }

                    // Stock delta update
                    val menu = cartItem.menuItemResponse
                    val originalDetail = originalDetails.find { it.purchase_details_id == detailId }
                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }

                    val newTotalQty = cartItem.unitQty + (unitConversion * cartItem.boxQty)
                    val oldTotalQty = if (originalDetail != null)
                        originalDetail.qty + (unitConversion * originalDetail.box)
                    else 0.0

                    val qtyDelta = newTotalQty - oldTotalQty
                    try {
                        when {
                            qtyDelta > 0.0 -> apiService.updateStockPlus(menu.menu_item_id, qtyDelta, tenant)
                            qtyDelta < 0.0 -> apiService.updateStockMinus(menu.menu_item_id, -qtyDelta, tenant)
                        }
                    } catch (_: Exception) { }

                    if (isBatchEnabled) {
                        try {
                            val existingBatch = apiService.getBatchByBatchNumber(cartItem.batchNumber, tenant).body()
                            if (existingBatch != null) {
                                val newBatchQty = (existingBatch.stock_qty + qtyDelta).coerceAtLeast(0.0)
                                apiService.updateStockQtyByBatchNumber(cartItem.batchNumber, newBatchQty, tenant)
                            }
                        } catch (_: Exception) { }
                    }

                    // Item master rates
                    try {
                        apiService.updateMenuItem(menu.menu_item_id, TblMenuItemRequest(
                            menu_item_id = menu.menu_item_id, menu_item_code = menu.menu_item_code,
                            menu_item_name = menu.menu_item_name, menu_item_name_tamil = menu.menu_item_name_tamil,
                            menu_id = menu.menu_id, item_cat_id = menu.item_cat_id, image = menu.image,
                            rate = cartItem.rate, ac_rate = menu.ac_rate, parcel_rate = menu.parcel_rate,
                            parcel_charge = menu.parcel_charge, tax_id = menu.tax_id, kitchen_cat_id = menu.kitchen_cat_id,
                            is_available = menu.is_available, is_favourite = menu.is_favourite,
                            stock_maintain = menu.stock_maintain, preparation_time = menu.preparation_time,
                            rate_lock = menu.rate_lock, unit_id = menu.unit_id, min_stock = menu.min_stock,
                            hsn_code = menu.hsn_code, order_by = menu.order_by, is_inventory = menu.is_inventory,
                            is_raw = menu.is_raw, cess_specific = menu.cess_specific, is_active = menu.is_active,
                            show_product = menu.show_product
                        ), tenant)
                    } catch (_: Exception) {}

                    // Re-create product movements
                    if (isProductEnabled && cartItem.productEntries.isNotEmpty()) {
                        val productDetailsRequests = cartItem.productEntries.mapNotNull { entry ->
                            val masters = apiService.getInvProductMasterByProductNo(entry.imeiOrSerial, tenant).body()
                            val productMaster = masters?.firstOrNull { it.productMaster.item.menu_item_id == menu.menu_item_id }?.productMaster
                            productMaster?.let { m ->
                                InvProductDetailsRequest(
                                    product_master_id = m.product_master_id, ledger_id = supplier.ledger_id?.toLong() ?: 0L,
                                    godown_id = 1L, product_date = originalMaster.purchase_date,
                                    member = supplier.ledger_name, member_id = purchaseMasterId, bill_no = purchaseMasterId,
                                    purpose = "PURCHASE (EDITED)", bagin = 1.0, bagout = 0.0, is_active = true
                                )
                            }
                        }
                        if (productDetailsRequests.isNotEmpty()) apiService.createBulkInvProductDetails(productDetailsRequests, tenant)
                    }
                }

                // ----------------------------------------------------------------
                // 5. Update Ledger & Auditing
                // ----------------------------------------------------------------
                try {
                    val originalNetAmount = originalMaster.net_amount
                    val currentBalance = supplier.opening_balance.toSafeDouble()
                    val balanceDelta = totalNetAmount - originalNetAmount
                    val newBalance = currentBalance + balanceDelta

                    apiService.updateLedgerBalance(
                        id = supplier.ledger_id?.toLong() ?: 0L,
                        request = TblInvLedgerBalance(ledger_id = supplier.ledger_id?.toLong() ?: 0L, balance = newBalance),
                        tenantId = tenant
                    )
                } catch (_: Exception) { }

                try {
                    val ledgerDetails = listOf(
                        TblLedgerDetailIdRequest(
                            id = 4L, bill_no = purchaseMasterId, date = originalMaster.purchase_date,
                            time = originalMaster.purchase_time, party_member = purchaseMasterId, member = purchaseMasterId,
                            member_id = purchaseMasterId, purpose = "PURCHASE EDIT - $purchaseMasterId",
                            amount_in = 0.0, amount_out = totalNetAmount, party_id = supplier.ledger_id?.toLong() ?: 0L
                        ),
                        TblLedgerDetailIdRequest(
                            id = supplier.ledger_id?.toLong() ?: 0L, bill_no = purchaseMasterId, date = originalMaster.purchase_date,
                            time = originalMaster.purchase_time, party_member = purchaseMasterId, member = purchaseMasterId,
                            member_id = purchaseMasterId, purpose = "PURCHASE EDIT - $purchaseMasterId",
                            amount_in = totalNetAmount, amount_out = 0.0, party_id = 4L
                        )
                    )
                    apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                } catch (_: Exception) { }

                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = 4L, modify_date = getCurrentDateModern(), modify_time = getCurrentTimeModern(),
                            groups = "MODIFIED", counter_id = counterId, user_id = staffId,
                            created_date = originalMaster.purchase_date, member = purchaseMasterId, member_id = purchaseMasterId,
                            narration = "PURCHASE EDIT - $purchaseMasterId", credit = 0.0, debit = totalNetAmount
                        ),
                        tenant
                    )
                } catch (_: Exception) { }

                _saveState.value = SaveState.Success(purchaseMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
