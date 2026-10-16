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
import com.resb.agencyonline.util.isTransactionSettingAmountField
import com.resb.agencyonline.util.purchaseBatchId
import com.resb.agencyonline.util.purchaseProductMasterId
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.collections.get

data class PurchaseEditCartItem(
    val detailId: Long,
    val menuItemResponse: TblMenuItemResponse,
    val batchNumber: String,
    val batchId: String = "",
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
            val availableItems: List<TblMenuItemResponse> = emptyList(),
            val batchNumbersByDetailId: Map<Long, String> = emptyMap(),
            val transactionLedgers: List<TblLedgerDetails> = emptyList()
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
        settings.filter(::isTransactionSettingAmountField).sumOf { setting ->
            val valueStr = values[setting.id] ?: setting.defaultValue ?: "0.0"
            val value = valueStr.toDoubleOrNull() ?: 0.0
            val isCredit = setting.accounts?.trim()?.uppercase() in setOf("C", "CREDIT")
            if (isCredit) -value else value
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

                val ledgers = apiService.getAllLedgers(tenant).body() ?: emptyList()
                val transactionLedgers = apiService.getAllLedgers(tenant).body().orEmpty()
                val items = apiService.getAllMenuItems(tenant).body() ?: emptyList()

                val settings = apiService.getGeneralSettings(tenant)
                if (settings.isSuccessful) _generalSettings.value = settings.body()?.firstOrNull()

                val productMovements = if (sessionManager.getInventorySetting()?.product == true) {
                    apiService.getInvProductDetailsByMemberId(purchaseMasterId, tenant).body() ?: emptyList()
                } else emptyList()
                val batchNumbersByDetailId = if (sessionManager.getInventorySetting()?.batch == true) {
                    val batchesByItem = details
                        .map { it.menu_item.menu_item_id }
                        .distinct()
                        .associateWith { itemId ->
                            try {
                                apiService.getAllBatches(itemId, tenant).body().orEmpty()
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                    details.associate { detail ->
                        val matchingBatch = batchesByItem[detail.menu_item.menu_item_id]
                            .orEmpty()
                            .firstOrNull {
                                it.batch_id == detail.batch_id || it.batch_number == detail.batch_id
                            }
                        detail.purchase_details_id to (matchingBatch?.batch_number ?: detail.batch_id)
                    }
                } else {
                    emptyMap()
                }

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
                    val billDetails = allDetails.filter {
                        it.transactionId.transactionId == transactionId &&
                            it.memberId == purchaseMasterId
                    }
                    val valueMap = mutableMapOf<Long, String>()
                    _allTransactionSettings.value.forEach { setting ->
                        val detail = billDetails.find { it.name.equals(setting.name, ignoreCase = true) }
                        if (detail != null) {
                            valueMap[setting.id ?: 0L] = detail.amount ?: "0.0"
                        }
                    }
                    _transactionValues.value = valueMap
                } catch (_: Exception) {}

                _uiState.value = UiState.Success(
                    master,
                    details,
                    ledgers.filter {
                        it.group.group_name == "Suppliers" || it.group.group_name == "Cash"
                    },
                    productMovements,
                    items,
                    batchNumbersByDetailId,
                    transactionLedgers
                )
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

                if (isProductEnabled) {
                    val invalidProductItem = cartItems.firstOrNull { item ->
                        if (!item.menuItemResponse.show_product) {
                            false
                        } else {
                            val quantity = item.unitQty
                            val serialCount = quantity.toInt()
                            quantity <= 0 ||
                                quantity != serialCount.toDouble() ||
                                item.productEntries.size != serialCount ||
                                item.productEntries.any { it.imeiOrSerial.isBlank() } ||
                                item.productEntries
                                    .map { it.imeiOrSerial.trim().lowercase() }
                                    .distinct()
                                    .size != item.productEntries.size
                        }
                    }
                    if (invalidProductItem != null) {
                        throw IllegalStateException(
                            "Enter one unique IMEI / serial number for each whole product quantity"
                        )
                    }
                }

                // 1. Identify and Delete Removed Items
                val cartDetailIds = cartItems.map { it.detailId }.filter { it > 0 }.toSet()
                val removedDetails = originalDetails.filter { it.purchase_details_id !in cartDetailIds }
                val voucher = apiService.getVoucherByCounterId(
                    counterId,
                    tenant,
                    "PURCHASE"
                ).body()
                val batchesByItem = if (isBatchEnabled) {
                    (originalDetails.map { it.menu_item.menu_item_id } +
                        cartItems.map { it.menuItemResponse.menu_item_id })
                        .distinct()
                        .associateWith { itemId ->
                            try {
                                apiService.getAllBatches(itemId, tenant).body().orEmpty()
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                } else {
                    emptyMap()
                }
                val batchIdsByDetailId = cartItems.associate { item ->
                    item.detailId to if (isBatchEnabled) {
                        item.batchId.ifBlank {
                            purchaseBatchId(
                                item.menuItemResponse.menu_item_id,
                                purchaseMasterId,
                                counterId,
                                item.batchNumber
                            )
                        }
                    } else {
                        "B1"
                    }
                }
                for (removed in removedDetails) {
                    val deleteResponse = apiService.deletePurchaseDetails(removed.purchase_details_id, tenant)
                    if (!deleteResponse.isSuccessful) {
                        throw IllegalStateException("Could not remove a deleted purchase item")
                    }
                    val unitConversion = try {
                        apiService.getUnitById(removed.unit.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    val removedQty = removed.qty + (unitConversion * removed.box)
                    apiService.updateStockMinus(removed.menu_item.menu_item_id, removedQty, tenant)
                    
                    if (isBatchEnabled && removed.batch_id.isNotBlank()) {
                        val existingBatch = batchesByItem[removed.menu_item.menu_item_id]
                            .orEmpty()
                            .firstOrNull {
                                it.batch_id == removed.batch_id || it.batch_number == removed.batch_id
                            }
                        if (existingBatch != null) {
                            val revertedQty = (existingBatch.stock_qty - removedQty).coerceAtLeast(0.0)
                            apiService.updateStockQtyByBatchNumber(existingBatch.batch_number, revertedQty, tenant)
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

                    val detailId = cartItem.detailId
                    updatedDetails.add(
                        detailId to PurchaseDetailsRequest(
                            purchase_details_id = detailId.takeIf { it > 0L } ?: 0L,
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
                            batch_id = batchIdsByDetailId[cartItem.detailId] ?: "B1",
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
                    ledger_id = supplier.ledger_id,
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
                            val response = apiService.updatePurchaseDetails(detailId, detailRequest, tenant)
                            if (!response.isSuccessful) {
                                throw IllegalStateException("Could not update purchase item $detailId")
                            }
                        } else {
                            val response = apiService.createPurchaseDetails(detailRequest, tenant)
                            if (!response.isSuccessful) {
                                throw IllegalStateException("Could not add purchase item ${detailRequest.menu_item_id}")
                            }
                        }
                    }

                    // Reconcile on-hand and batch stock against the saved purchase rows.
                    for (cartItem in cartItems) {
                        val original = originalDetails.firstOrNull {
                            it.purchase_details_id == cartItem.detailId
                        }
                        val conversion = try {
                            apiService.getUnitById(cartItem.menuItemResponse.unit_id, tenant)
                                .body()?.conversion ?: 1L
                        } catch (_: Exception) {
                            1L
                        }
                        val newQty = cartItem.unitQty + cartItem.boxQty * conversion
                        val oldQty = if (original == null) 0.0 else {
                            val oldConversion = try {
                                apiService.getUnitById(original.unit.unit_id, tenant)
                                    .body()?.conversion ?: 1L
                            } catch (_: Exception) {
                                1L
                            }
                            original.qty + original.box * oldConversion
                        }
                        val quantityDelta = newQty - oldQty
                        if (original == null) {
                            val itemMaster = apiService.findByItemId(
                                cartItem.menuItemResponse.menu_item_id,
                                tenant
                            ).body()
                            if (itemMaster != null) {
                                apiService.updateStockPlus(
                                    cartItem.menuItemResponse.menu_item_id,
                                    newQty,
                                    tenant
                                )
                            } else {
                                apiService.createItemMaster(
                                    TblItemMasterRequest(
                                        item_id = cartItem.menuItemResponse.menu_item_id,
                                        box = cartItem.boxQty.toLong(),
                                        qty = cartItem.unitQty,
                                        cost_rate = cartItem.rate,
                                        purchase_rate = cartItem.rate
                                    ),
                                    tenant
                                )
                            }
                        } else if (quantityDelta > 0.0) {
                            apiService.updateStockPlus(
                                cartItem.menuItemResponse.menu_item_id,
                                quantityDelta,
                                tenant
                            )
                        } else if (quantityDelta < 0.0) {
                            apiService.updateStockMinus(
                                cartItem.menuItemResponse.menu_item_id,
                                -quantityDelta,
                                tenant
                            )
                        }

                        if (isBatchEnabled) {
                            val itemId = cartItem.menuItemResponse.menu_item_id
                            val targetBatchId = batchIdsByDetailId[cartItem.detailId].orEmpty()
                            val targetBatchNumber = cartItem.batchNumber
                            val oldBatch = original?.let { old ->
                                batchesByItem[old.menu_item.menu_item_id]
                                    .orEmpty()
                                    .firstOrNull {
                                        it.batch_id == old.batch_id || it.batch_number == old.batch_id
                                    }
                            }
                            val targetBatch = batchesByItem[itemId]
                                .orEmpty()
                                .firstOrNull {
                                    it.batch_id == targetBatchId ||
                                        it.batch_number == targetBatchNumber
                                }
                            if (oldBatch != null && oldBatch.batch_id == targetBatchId) {
                                val response = apiService.updateStockQtyByBatchNumber(
                                    oldBatch.batch_number,
                                    (oldBatch.stock_qty + quantityDelta).coerceAtLeast(0.0),
                                    tenant
                                )
                                if (!response.isSuccessful) {
                                    throw IllegalStateException("Could not update batch stock ${oldBatch.batch_number}")
                                }
                            } else {
                                if (oldBatch != null && original != null) {
                                    apiService.updateStockQtyByBatchNumber(
                                        oldBatch.batch_number,
                                        (oldBatch.stock_qty - oldQty).coerceAtLeast(0.0),
                                        tenant
                                    )
                                }
                                if (targetBatch != null) {
                                    apiService.updateStockQtyByBatchNumber(
                                        targetBatch.batch_number,
                                        targetBatch.stock_qty + newQty,
                                        tenant
                                    )
                                } else {
                                    val request = updatedDetails.first { it.first == cartItem.detailId }.second
                                    val response = apiService.createBatch(
                                        TblBatchRequest(
                                            batch_id = targetBatchId,
                                            item_id = itemId,
                                            batch_number = targetBatchNumber,
                                            expiry_date = cartItem.expiryDate,
                                            mrp_rate = cartItem.mrpRate,
                                            purchase_rate = cartItem.rate,
                                            cost_rate = cartItem.rate,
                                            sales_rate = cartItem.salesRate,
                                            purchase_tax = request.tax_amount,
                                            complement = "",
                                            design = 0.0,
                                            ledger_id = supplier.ledger_id,
                                            stock_qty = newQty
                                        ),
                                        tenant
                                    )
                                    if (!response.isSuccessful) {
                                        throw IllegalStateException("Could not create batch ${cartItem.batchNumber}")
                                    }
                                }
                            }
                        }
                    }

                    val voucherId = voucher?.voucher_id ?: originalMaster.member
                    val oldItemDetails = apiService.getAllItemDetailsByMemberId(
                        purchaseMasterId,
                        tenant
                    ).body().orEmpty()
                    for (oldRow in oldItemDetails) {
                        val response = apiService.deleteItemDetails(oldRow.id, tenant)
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Could not replace purchase inventory details")
                        }
                    }
                    val itemDetails = updatedDetails.mapIndexed { index, (_, detail) ->
                        val cartItem = cartItems[index]
                        val conversion = try {
                            apiService.getUnitById(cartItem.menuItemResponse.unit_id, tenant)
                                .body()?.conversion ?: 1L
                        } catch (_: Exception) {
                            1L
                        }
                        val quantity = detail.qty + conversion * detail.box
                        TblItemDetailsRequest(
                            item_id = detail.menu_item_id,
                            godown_id = originalMaster.godown_id,
                            party_member = purchaseMasterId,
                            party_id = supplier.ledger_id,
                            bill_no = purchaseMasterId,
                            date = getCurrentDateModern(),
                            member = voucherId,
                            member_id = purchaseMasterId,
                            bag_per_amt = 0.0,
                            bag_in = quantity,
                            bag_out = 0.0,
                            weight_in = quantity,
                            weight_out = 0.0,
                            amount_in = detail.total,
                            amount_out = 0.0,
                            transaction_id = masterRequest.transaction_id
                        )
                    }
                    if (itemDetails.isNotEmpty()) {
                        val itemDetailsResponse = apiService.createBulkItemDetails(itemDetails, tenant)
                        if (!itemDetailsResponse.isSuccessful) {
                            throw IllegalStateException("Could not save purchase inventory details")
                        }
                    }

                    val balanceDelta = totalNetAmount - originalMaster.net_amount
                    if (originalMaster.ledger.ledger_id == supplier.ledger_id) {
                        apiService.updateLedgerBalance(
                            id = supplier.ledger_id,
                            request = TblInvLedgerBalance(
                                ledger_id = supplier.ledger_id,
                                balance = supplier.opening_balance.toSafeDouble() + balanceDelta
                            ),
                            tenantId = tenant
                        )
                    } else {
                        apiService.updateLedgerBalance(
                            id = originalMaster.ledger.ledger_id,
                            request = TblInvLedgerBalance(
                                ledger_id = originalMaster.ledger.ledger_id,
                                balance = originalMaster.ledger.opening_balance.toSafeDouble() -
                                    originalMaster.net_amount
                            ),
                            tenantId = tenant
                        )
                        apiService.updateLedgerBalance(
                            id = supplier.ledger_id,
                            request = TblInvLedgerBalance(
                                ledger_id = supplier.ledger_id,
                                balance = supplier.opening_balance.toSafeDouble() + totalNetAmount
                            ),
                            tenantId = tenant
                        )
                    }

                    // Keep edit saves from inserting duplicate transaction-detail rows.
                    val transactionId = masterRequest.transaction_id
                    val allTransSettings = apiService.getInvTransactionSettingsByTransactionId(
                        transactionId,
                        tenant
                    )
                    val transDetailsRequests = allTransSettings.map { setting ->
                        val amountValue = when (setting.name?.uppercase()) {
                            "PURCHASE" -> (totalAmount + currentExtraCharges).toString()
                            "TAX" -> totalTaxAmount.toString()
                            "DISCOUNT RECEIVED" -> overDiscount.toString()
                            "IGST" -> if (supplier.igst_status == "YES") totalTaxAmount.toString() else ""
                            "SGST" -> if (supplier.igst_status == "YES") "" else (totalTaxAmount / 2).toString()
                            "CGST" -> if (supplier.igst_status == "YES") "" else (totalTaxAmount / 2).toString()
                            else -> _transactionValues.value[setting.id] ?: setting.defaultValue ?: "0.0"
                        }
                        InvTransactionDetailsRequest(
                            transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = voucherId,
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
                    val existingTransactionDetails =
                        apiService.getTranasctionDetailsByTransactionIdAndMemberId(
                            transactionId,
                            purchaseMasterId,
                            tenant
                        ).body().orEmpty()
                    if (existingTransactionDetails.isEmpty() && transDetailsRequests.isNotEmpty()) {
                        val response = apiService.addAllInvTransactionDetails(transDetailsRequests, tenant)
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Could not save purchase transaction details")
                        }
                    }

                    val ledgerDetails = mutableListOf(
                        TblLedgerDetailIdRequest(
                            id = "4",
                            bill_no = purchaseMasterId,
                            date = originalMaster.purchase_date,
                            time = getCurrentTimeModern(),
                            party_member = purchaseMasterId,
                            member = voucherId,
                            member_id = purchaseMasterId,
                            purpose = "PURCHASE - $purchaseMasterId",
                            amount_in = 0.0,
                            amount_out = totalNetAmount,
                            party_id = supplier.ledger_id
                        ),
                        TblLedgerDetailIdRequest(
                            id = supplier.ledger_id,
                            bill_no = purchaseMasterId,
                            date = originalMaster.purchase_date,
                            time = getCurrentTimeModern(),
                            party_member = purchaseMasterId,
                            member = voucherId,
                            member_id = purchaseMasterId,
                            purpose = "PURCHASE - $purchaseMasterId",
                            amount_in = totalNetAmount,
                            amount_out = 0.0,
                            party_id = "4"
                        )
                    )
                    ledgerDetails += allTransSettings.mapNotNull { setting ->
                        val tableName = setting.tableName.orEmpty()
                            .filter(Char::isLetterOrDigit)
                            .lowercase()
                        val name = setting.name.orEmpty()
                        if (
                            tableName != "ledgerid" ||
                            !(name.contains("-") || name.contains("cash", ignoreCase = true))
                        ) return@mapNotNull null
                        val selectedLedgerId = _transactionValues.value[setting.id]
                            ?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                        val isDebit = setting.accounts?.trim()?.uppercase() in setOf("D", "DEBIT")
                        TblLedgerDetailIdRequest(
                            id = selectedLedgerId,
                            bill_no = purchaseMasterId,
                            date = originalMaster.purchase_date,
                            time = getCurrentTimeModern(),
                            party_member = purchaseMasterId,
                            member = voucherId,
                            member_id = purchaseMasterId,
                            purpose = "PURCHASE - $purchaseMasterId",
                            amount_in = if (isDebit) 0.0 else totalNetAmount,
                            amount_out = if (isDebit) totalNetAmount else 0.0,
                            party_id = "4"
                        )
                    }
                    val existingLedgerDetails = apiService
                        .getLedgerDetailsByEntryNo(purchaseMasterId, tenant)
                        .body()
                        .orEmpty()
                        .filter { it.member_id == purchaseMasterId }
                    ledgerDetails.forEachIndexed { index, request ->
                        val existing = existingLedgerDetails.getOrNull(index)
                        if (existing == null) {
                            val response = apiService.addLedgerDetails(request, tenant)
                            if (!response.isSuccessful) {
                                throw IllegalStateException("Could not save a purchase ledger entry")
                            }
                        } else {
                            val response = apiService.updateLedgerDetails(
                                existing.ledger_details_id,
                                request,
                                tenant
                            )
                            if (!response.isSuccessful) {
                                throw IllegalStateException("Could not update a purchase ledger entry")
                            }
                        }
                    }
                    existingLedgerDetails.drop(ledgerDetails.size).forEach { extra ->
                        apiService.deleteLedgerDetails(extra.ledger_details_id, tenant)
                    }

                    val voucherRequest = TblVoucherDetailsRequest(
                        voucher_primary = voucherId,
                        voucher_date = originalMaster.purchase_date,
                        voucher_time = getCurrentTimeModern(),
                        id = supplier.ledger_id,
                        godown_id = originalMaster.godown_id,
                        counter_id = counterId,
                        user_id = sessionManager.getUser()?.staff_id.orEmpty(),
                        member = voucherId,
                        member_id = purchaseMasterId,
                        narration = "PURCHASE - $purchaseMasterId",
                        debit = totalAmount + currentExtraCharges,
                        credit = 0.0
                    )
                    val existingVoucher = voucherId.toLongOrNull()?.let { primaryId ->
                        apiService.getVoucherDetailsByPrimary(primaryId, tenant)
                            .body()
                            .orEmpty()
                            .firstOrNull { it.member_id == purchaseMasterId }
                    }
                    if (existingVoucher == null) {
                        val response = apiService.createVoucherDetails(voucherRequest, tenant)
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Could not save the purchase voucher entry")
                        }
                    } else {
                        val response = apiService.updateVoucherDetails(
                            existingVoucher.voucher_details_id,
                            voucherRequest.copy(voucher_details_id = existingVoucher.voucher_details_id),
                            tenant
                        )
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Could not update the purchase voucher entry")
                        }
                    }

                    val auditResponse = apiService.createAuditing(
                        TblAuditingRequest(
                            id = supplier.ledger_id,
                            modify_date = getCurrentDateModern(),
                            modify_time = getCurrentTimeModern(),
                            groups = "UPDATE",
                            counter_id = counterId,
                            user_id = sessionManager.getUser()?.staff_id.orEmpty(),
                            created_date = originalMaster.purchase_date,
                            member = voucherId,
                            member_id = purchaseMasterId,
                            narration = "PURCHASE UPDATED - $purchaseMasterId",
                            credit = 0.0,
                            debit = totalNetAmount
                        ),
                        tenant
                    )
                    if (!auditResponse.isSuccessful) {
                        throw IllegalStateException("Could not save the purchase audit record")
                    }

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

                        for ((cartRow, cartItem) in cartItems.withIndex()) {
                            if (!cartItem.menuItemResponse.show_product) continue

                            val existingProductNos = existingProductDetails
                                .filter { it.row == cartItem.menuItemResponse.menu_item_id }
                                .map { it.productMaster.product_no }
                                .toSet()

                            for (entry in cartItem.productEntries) {
                                if (entry.imeiOrSerial.isBlank() || entry.imeiOrSerial in existingProductNos) continue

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
                                val requestedProductMasterId = purchaseProductMasterId(
                                    voucherId,
                                    purchaseMasterId,
                                    getCurrentDateModern(),
                                    (cartRow + 1).toString(),
                                    entry.imeiOrSerial
                                )
                                val mResp = apiService.createInvProductMaster(
                                    InvProductMasterRequest(
                                        product_master_id = requestedProductMasterId,
                                        product_no = entry.imeiOrSerial,
                                        model = entry.model,
                                        color = entry.color,
                                        description = entry.description,
                                        item_id = cartItem.menuItemResponse.menu_item_id
                                    ),
                                    tenant
                                )
                                if (!mResp.isSuccessful) {
                                    throw IllegalStateException(
                                        "Could not save product master ${entry.imeiOrSerial}"
                                    )
                                }
                                val productMasterId = mResp.body()
                                    ?.product_master_id
                                    ?.takeIf(String::isNotBlank)
                                    ?: requestedProductMasterId
                                val response = apiService.createInvProductDetails(
                                    InvProductDetailsRequest(
                                        product_master_id = productMasterId,
                                        ledger_id = supplier.ledger_id,
                                        godown_id = originalMaster.godown_id,
                                        product_date = getCurrentDateModern(),
                                        member = voucherId,
                                        member_id = purchaseMasterId,
                                        row = cartItem.menuItemResponse.menu_item_id,
                                        bill_no = purchaseMasterId,
                                        purpose = "PURCHASE",
                                        bagin = 1.0,
                                        batch_id = batchIdsByDetailId[cartItem.detailId] ?: "B1"
                                    ),
                                    tenant
                                )
                                if (!response.isSuccessful) {
                                    throw IllegalStateException(
                                        "Could not link product ${entry.imeiOrSerial} to the purchase"
                                    )
                                }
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
