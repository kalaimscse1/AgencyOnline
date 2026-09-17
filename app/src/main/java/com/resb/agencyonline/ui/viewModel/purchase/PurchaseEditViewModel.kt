package com.resb.agencyonline.ui.viewModel.purchase

import android.annotation.SuppressLint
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

    // Holds all applicable transaction settings
    private val _allTransactionSettings = MutableStateFlow<List<InvTransactionSettingsResponse>>(emptyList())
    
    // Exposed for UI - filters out HIDE fields
    val transactionSettings: StateFlow<List<InvTransactionSettingsResponse>> = _allTransactionSettings.map { list ->
        list.filter { it.locked?.uppercase() != "HIDE" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _transactionValues = MutableStateFlow<Map<Long, String>>(emptyMap())
    val transactionValues: StateFlow<Map<Long, String>> = _transactionValues.asStateFlow()

    /**
     * Calculated extra charges based on all applicable transaction settings.
     * Respects the Credit/Debit logic:
     * - Credit: Adds to the taxable amount (positive)
     * - Debit: Subtracts from the taxable amount (negative)
     */
    val extraCharges: StateFlow<Double> = combine(_allTransactionSettings, _transactionValues) { settings, values ->
        settings.sumOf { setting ->
            val valueStr = values[setting.id] ?: setting.defaultValue ?: "0.0"
            val value = valueStr.toDoubleOrNull() ?: 0.0
            if (setting.accounts?.uppercase() == "DEBIT") -value else value
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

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
                val items = apiService.getAllMenuItems(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(purchaseMasterId, tenant).body() ?: emptyList()
                } else emptyList()

                // 1. Load Transaction Settings for PURCHASE
                val transactionId = master.transaction.transactionId ?: "33L"
                val transSettings = try {
                    apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                } catch (_: Exception) { emptyList() }

                val reservedNames = listOf("PURCHASE", "TAX", "DISCOUNT RECEIVED", "IGST", "SGST", "CGST")
                _allTransactionSettings.value = transSettings.filter { 
                    it.dataType != "CALCULATION" && 
                    it.name?.uppercase() !in reservedNames && 
                    it.isActive == true
                }

                // 2. Load existing transaction detail values for this bill
                try {
                    val allDetails = apiService.getAllInvTransactionDetails(tenant).body() ?: emptyList()
                    val billDetails = allDetails.filter { it.transactionId.transactionId == transactionId }
                    val valueMap = mutableMapOf<Long, String>()
                    _allTransactionSettings.value.forEach { setting ->
                        val detail = billDetails.find { it.name?.uppercase() == setting.name?.uppercase() }
                        if (detail != null) {
                            valueMap[setting.id ?: 0L] = detail.amount ?: "0.0"
                        }
                    }
                    _transactionValues.value = valueMap
                } catch (_: Exception) {}

                _uiState.value = UiState.Success(master, details, ledgers, productMovements, items)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load purchase")
            }
        }
    }

    fun onTransactionValueChange(settingId: Long, value: String) {
        _transactionValues.update { it + (settingId to value) }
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

    @SuppressLint("SuspiciousIndentation")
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
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch == true
                val isProductEnabled = sessionManager.getInventorySetting()?.product == true

                // 1. Identify and Delete Removed Items
                val cartDetailIds = cartItems.map { it.detailId }.filter { it > 0 }.toSet()
                val removedDetails = originalDetails.filter { it.purchase_details_id !in cartDetailIds }
                val voucher = apiService.getVoucherByCounterId(
                    counterId,
                    tenant,
                    "PURCHASE"
                ).body()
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

                // 3. Handle Transaction Details and Extra Charges
                val currentExtraCharges = extraCharges.value
                val totalNetAmount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount
                
                val masterRequest = PurchaseMasterRequest(
                    purchase_master_id = purchaseMasterId,
                    purchase_date = originalMaster.purchase_date,
                    purchase_time = originalMaster.purchase_time,
                    ledger_id = supplier.ledger_id.toString(),
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { originalMaster.invoice_date },
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount + currentExtraCharges, // Store adjusted taxable amount
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = originalMaster.godown_id,
                    transaction_id = originalMaster.transaction.transactionId ?: "33",
                    is_active = 1L,
                    member = originalMaster.member,
                    member_id =  originalMaster.member_id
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

                    // Update Transaction Details
                    try {
                        val transactionId = masterRequest.transaction_id
                        val allTransSettings = apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                        
                        val transDetailsRequests = allTransSettings.map { setting ->
                            val amountValue = when (setting.name?.uppercase()) {
                                "PURCHASE" -> (totalAmount + currentExtraCharges).toString()
                                "TAX" -> totalTaxAmount.toString()
                                "DISCOUNT RECEIVED" -> overDiscount.toString()
                                "IGST" -> if(supplier.igst_status =="YES") totalTaxAmount.toString() else ""
                                "SGST"-> if(supplier.igst_status =="YES") "" else (totalTaxAmount/2).toString()
                                "CGST"-> if(supplier.igst_status =="YES") "" else (totalTaxAmount/2).toString()
                                else -> _transactionValues.value[setting.id] ?: setting.defaultValue ?: "0.0"
                            }
                            
                            InvTransactionDetailsRequest(
                                transactionId = transactionId.toString(),
                                transactionDate = getCurrentDateModern(),
                                member = voucher?.voucher_id.toString(),
                                memberId = purchaseMasterId,
                                billNo = setting.row,
                                name = setting.name,
                                percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                amount = amountValue,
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
                    } catch (_: Exception) {}

                    // Product movements update if enabled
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

                                    val mResp = apiService.createInvProductMaster(
                                        InvProductMasterRequest(
                                            product_master_id = "",
                                            product_no = entry.imeiOrSerial,
                                            model = entry.model,
                                            color = entry.color,
                                            description = entry.description,
                                            item_id = cartItem.menuItemResponse.menu_item_id
                                        ),
                                        tenant
                                    )

                                    val productMasterId = if (mResp.isSuccessful) {
                                        mResp.body()?.product_master_id ?: ""
                                    } else {
                                       "0L"
                                    }

                                    if (productMasterId.isNotEmpty()) {
                                        apiService.createInvProductDetails(
                                            InvProductDetailsRequest(
                                                 product_master_id = productMasterId.toString(),
                                                 ledger_id = supplier.ledger_id.toString(),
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
                                } catch (_: Exception) {}
                            }
                        }

                        try {
                            apiService.deleteTmpProductsByPurchaseMasterId(purchaseMasterId, tenant)
                        } catch (_: Exception) {}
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
