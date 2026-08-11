package com.resb.agencyonline.ui.viewModel.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.yml.charts.common.extensions.isNotNull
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

@HiltViewModel
class PurchaseViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val items: List<InvItemMaster>,
            val ledgers: List<TblLedgerDetails>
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

    private val _batches = MutableStateFlow<List<TblBatchResponse>>(emptyList())
    val batches: StateFlow<List<TblBatchResponse>> = _batches.asStateFlow()

    private val _selectedMenuItemResponse = MutableStateFlow<TblMenuItemResponse?>(null)
    val selectedMenuItemResponse: StateFlow<TblMenuItemResponse?> = _selectedMenuItemResponse.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    private val _voucher = MutableStateFlow<TblVoucherResponse?>(null)

    var newBatchNumber = MutableStateFlow<String>("")

    val itemMasters = _uiState.map { state ->
        if (state is UiState.Success) state.items else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerMasters = _uiState.map { state ->
        if (state is UiState.Success) state.ledgers else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var startingno = 1

    init {
        loadDetails()
    }

    fun loadDetails() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val items = apiService.getActiveSchemesByItem(tenant).body() ?: emptyList()
                val ledgers = apiService.findBySupplier(tenant).body() ?: emptyList()
                val settingsResponse = apiService.getGeneralSettings(tenant)
                val voucherResponse = apiService.getVoucherByCounterId(sessionManager.getUser()?.counter_id ?: 0L, tenant, "PURCHASE")
                if (settingsResponse.isSuccessful) {
                    _generalSettings.value = settingsResponse.body()?.firstOrNull()
                }
                if (voucherResponse.isSuccessful) {
                    _voucher.value = voucherResponse.body()!!
                }
                startingno = _voucher.value?.barcode_starting_no?.toInt()?:0
                _uiState.value = UiState.Success(items, ledgers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load data")
            }
        }
    }

    fun loadBatchesForItem(itemId: Long) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                _batches.value = apiService.getAllBatches(itemId, tenant).body() ?: emptyList()
            } catch (_: Exception) {
                _batches.value = emptyList()
            }
        }
    }

    fun loadMenuItemForSelection(itemId: Long) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getMenuItemById(itemId, tenant)
                if (response.isSuccessful) {
                    _selectedMenuItemResponse.value = response.body()
                }
            } catch (_: Exception) {
                _selectedMenuItemResponse.value = null
            }
        }
    }

    fun clearSelectedMenuItemResponse() {
        _selectedMenuItemResponse.value = null
    }

    fun resetSaveState() {
        _saveState.value = SaveState.Idle
    }

    fun generateNextBarcode(): String {
        val numericPart = startingno
        val nextNumberStr = numericPart.toString().padStart(_voucher.value?.barcode_size?.toInt()?:7, '0')
        startingno++
        return "${_voucher.value?.barcode_prefix}$nextNumberStr"
    }

    fun savePurchase(
        supplier: TblLedgerDetails,
        cartItems: List<PurchaseCartItem>,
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

                val voucher = apiService.getVoucherByCounterId(
                    counterId,
                    tenant,
                    "PURCHASE"
                ).body()
                val orderNoMap = try {
                    apiService.getOrderNo(tenant, counterId, "PURCHASE")
                } catch (_: Exception) { emptyMap() }
                val purchaseMasterId = orderNoMap["order_master_id"]
                    ?: "P-${System.currentTimeMillis()}"

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQtyCount = 0.0

                val detailsToSave = mutableListOf<PurchaseDetailsRequest>()

                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse
                    val taxSplits = try {
                        apiService.getTaxSplit(menu.tax_id, tenant)
                    } catch (_: Exception) { emptyList() }

                    val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                    val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0
                    val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
                    val isIgst = supplier.igst_status == "YES"

                    val gstResult = calculateGst(
                        amount = cartItem.amount,
                        gstRate = totalTaxPer,
                        isInclusive = isTaxIncluded,
                        sgst = sgstPer,
                        cgst = cgstPer
                    )

                    detailsToSave.add(
                        PurchaseDetailsRequest(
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

                val transactionId = try {
                    val allTransactions = apiService.getAllInvTransactions(tenant)
                    allTransactions.find { it.transactionName?.contains("PURCHASE", ignoreCase = true) == true }
                        ?.transactionId ?: 33L
                } catch (_: Exception) { 33L }

                val masterRequest = PurchaseMasterRequest(
                    purchase_master_id = purchaseMasterId,
                    purchase_date = getCurrentDateModern(),
                    purchase_time = getCurrentTimeModern(),
                    ledger_id = supplier.ledger_id?.toLong() ?: 0L,
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { getCurrentDateModern() },
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = sessionManager.getUser()?.godown?.godown_id ?:1L,
                    transaction_id = transactionId,
                    is_active = 1L
                )

                val masterResponse = apiService.createPurchaseMaster(masterRequest,sessionManager.getUser()?.counter_id?:0L,"PURCHASE", tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to save purchase master")
                    return@launch
                }

                for (i in detailsToSave.indices) {
                    val detail = detailsToSave[i]
                    val cartItem = cartItems[i]
                    val menu = cartItem.menuItemResponse

                    apiService.createPurchaseDetails(detail, tenant)
                    val stock = apiService.findByItemId(detail.menu_item_id, tenant).body()
                    if (stock.isNotNull())
                    apiService.updateStockPlus(detail.menu_item_id, detail.qty, tenant)
                    else
                        apiService.createItemMaster(TblItemMasterRequest(
                            item_id = detail.menu_item_id,
                            box = detail.box.toLong() ,
                            qty =detail.qty,
                            cost_rate = detail.cost,
                            purchase_rate = detail.rate
                        ),tenant)


                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    val totalPurchasedQty = detail.qty + (unitConversion * detail.box)

                    // Only perform batch create/update if batch is enabled in inventory settings
                    if (sessionManager.getInventorySetting()?.batch == true) {
                        val existingBatch = try {
                            apiService.getBatchByBatchNumber(detail.batch_id, tenant).body()
                        } catch (_: Exception) { null }

                        if (existingBatch != null && !cartItem.isNewBatch) {
                            val newStockQty = existingBatch.stock_qty + totalPurchasedQty
                            apiService.updateStockQtyByBatchNumber(detail.batch_id, newStockQty, tenant)
                        } else {
                            try {
                                apiService.createBatch(
                                    TblBatchRequest(
                                        batch_id = detail.batch_id,
                                        item_id = detail.menu_item_id,
                                        batch_number = detail.batch_id,
                                        expiry_date = cartItem.expiryDate,
                                        mrp_rate = cartItem.mrpRate,
                                        purchase_rate = cartItem.rate,
                                        cost_rate = cartItem.rate,
                                        sales_rate = cartItem.salesRate,
                                        purchase_tax = detail.tax_amount,
                                        complement = "",
                                        design = 0.0,
                                        ledger_id = supplier.ledger_id?.toLong() ?: 0L,
                                        stock_qty = totalPurchasedQty,
                                        is_active = true
                                    ),
                                    tenant
                                )
                            } catch (_: Exception) { }
                        }
                    }
                }

                val itemDetailsList = detailsToSave.mapIndexed { i, detail ->
                    val cartItem = cartItems[i]
                    val unitConversion = try {
                        apiService.getUnitById(cartItem.menuItemResponse.unit_id.toInt(), tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    TblItemDetailsRequest(
                        item_id = detail.menu_item_id,
                        godown_id = sessionManager.getUser()?.godown?.godown_id?:1L,
                        party_member = purchaseMasterId,
                        party_id = "${supplier.ledger_id ?: 0}",
                        bill_no = purchaseMasterId,
                        date = getCurrentDateModern(),
                        member = voucher?.voucher_id.toString(),
                        member_id = purchaseMasterId,
                        bag_per_amt = 0.0,
                        bag_in = detail.qty + (unitConversion * detail.box),
                        bag_out = 0.0,
                        weight_in = detail.qty + (unitConversion * detail.box),
                        weight_out = 0.0,
                        amount_in = detail.total,
                        amount_out = 0.0,
                        transaction_id = transactionId
                    )
                }
                try { apiService.createBulkItemDetails(itemDetailsList, tenant) } catch (_: Exception) { }

                try {
                    val transSettings = apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                    val transDetailsRequests = transSettings.map { setting ->
                        InvTransactionDetailsRequest(
                            transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = voucher?.voucher_id.toString(),
                            memberId = purchaseMasterId,
                            billNo = setting.row,
                            name = setting.name,
                            percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                            amount = when (setting.name?.uppercase()) {
                                "PURCHASE" -> totalAmount.toString()
                                "TAX" -> totalTaxAmount.toString()
                                "DISCOUNT RECEIVED" -> overDiscount.toString()
                                "IGST" -> if(supplier.igst_status =="YES") totalTaxAmount.toString() else ""
                                "SGST"-> if(supplier.igst_status =="YES") "" else (totalTaxAmount/2).toString()
                                "CGST"-> if(supplier.igst_status =="YES") "" else (totalTaxAmount/2).toString()
                                else -> "0.0"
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

                try {
                    val currentOutstanding = supplier.opening_balance.toSafeDouble()
                    val newBalance = currentOutstanding + totalNetAmount
                    apiService.updateLedgerBalance(
                        id = supplier.ledger_id?.toLong() ?: 0L,
                        request = TblInvLedgerBalance(
                            ledger_id = supplier.ledger_id?.toLong() ?: 0L,
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                } catch (_: Exception) { }

                try {
                    val ledgerDetails = listOf(
                        TblLedgerDetailIdRequest(
                            id = 4L,
                            bill_no = purchaseMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = purchaseMasterId,
                            member = voucher?.voucher_id.toString(),
                            member_id = purchaseMasterId,
                            purpose = "PURCHASE - $purchaseMasterId",
                            amount_in = 0.0,
                            amount_out = totalNetAmount,
                            party_id = supplier.ledger_id?.toLong() ?: 0L
                        ),
                        TblLedgerDetailIdRequest(
                            id = supplier.ledger_id?.toLong() ?: 0L,
                            bill_no = purchaseMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = purchaseMasterId,
                            member = voucher?.voucher_id.toString(),
                            member_id = purchaseMasterId,
                            purpose = "PURCHASE - $purchaseMasterId",
                            amount_in = totalNetAmount,
                            amount_out = 0.0,
                            party_id = 4L
                        )
                    )
                    apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                } catch (_: Exception) { }

                try {
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = 4L,
                            modify_date = getCurrentDateModern(),
                            modify_time = getCurrentTimeModern(),
                            groups = "NEW",
                            counter_id = counterId,
                            user_id = staffId,
                            created_date = getCurrentDateModern(),
                            member = voucher?.voucher_id.toString(),
                            member_id = purchaseMasterId,
                            narration = "PURCHASE-$purchaseMasterId",
                            credit = 0.0,
                            debit = totalNetAmount
                        ),
                        tenant
                    )
                } catch (_: Exception) { }
                try{
                    apiService.updateBarcodeStartingNo(voucher?.voucher_id ?:0L,startingno.toString(),tenant)
                }catch (_:Exception){}

                try{
                    val today = getCurrentDateModern()
                    val now = getCurrentTimeModern()
                    apiService.createVoucherDetails(
                        TblVoucherDetailsRequest(
                            voucher_primary = voucher?.voucher_id ?:1L,
                            voucher_date    = today,
                            voucher_time    = now,
                            id              = supplier.ledger_id.toLong(),
                            godown_id       = sessionManager.getUser()?.godown?.godown_id?:1L,
                            counter_id      = counterId,
                            user_id         = staffId,
                            member          = voucher?.voucher_id.toString(),
                            member_id       = purchaseMasterId,
                            narration       = "PURCHASE - $purchaseMasterId",
                            debit           = totalAmount,
                            credit          = 0.0
                        ),
                        tenant
                    )
                }catch (_:Exception){}

                // Save product master/details for items with show_product = true (product setting enabled)
                if (sessionManager.getInventorySetting()?.product == true) {
                    for (detail in detailsToSave) {
                        for (cartItem in cartItems) {
                            if (cartItem.menuItemResponse.show_product && cartItem.productEntries.isNotEmpty()) {
                                for (entry in cartItem.productEntries) {
                                    try {
                                        // 1. Stage in tmp_product
                                        apiService.createTmpProduct(
                                            TmpProductRequest(
                                                purchase_master_id = purchaseMasterId,
                                                menu_item_id = cartItem.menuItemResponse.menu_item_id,
                                                product_no = entry.imeiOrSerial,
                                                model = entry.model,
                                                description = entry.description
                                            ), tenant
                                        )
                                        // 2. Promote to permanent product_master
                                        val masterResp = apiService.createInvProductMaster(
                                            InvProductMasterRequest(
                                                product_no = entry.imeiOrSerial,
                                                model = entry.model,
                                                description = entry.description,
                                                color = entry.color,
                                                item_id = cartItem.menuItemResponse.menu_item_id
                                            ), tenant
                                        )
                                        // 3. Link product_master to this purchase via product_details
                                        val productMasterId = if (masterResp.isSuccessful) {
                                            masterResp.body()?.product_master_id ?: 0L
                                        } else {
                                            0L
                                        }

                                        if (productMasterId > 0L) {
                                            apiService.createInvProductDetails(
                                                InvProductDetailsRequest(
                                                    product_master_id = productMasterId,
                                                    ledger_id = supplier.ledger_id?.toLong() ?: 0L,
                                                    godown_id = sessionManager.getUser()?.godown?.godown_id ?:1L,
                                                    product_date = getCurrentDateModern(),
                                                    member = voucher?.voucher_id.toString(),
                                                    member_id = purchaseMasterId,
                                                    bill_no = purchaseMasterId,
                                                    purpose = "PURCHASE",
                                                    bagin = 1.0,
                                                    bagout = 0.0,
                                                    is_active = true,
                                                    batch_id = detail.batch_id,
                                                    row = cartItem.menuItemResponse.menu_item_id
                                                ), tenant
                                            )
                                        }
                                    } catch (_: Exception) {
                                    }
                                }
                                // 4. Clean up tmp_product for this purchase
                                try {
                                    apiService.deleteTmpProductsByPurchaseMasterId(
                                        purchaseMasterId,
                                        tenant
                                    )
                                } catch (_: Exception) {
                                }
                            }
                        }
                    }
                }

                _saveState.value = SaveState.Success(purchaseMasterId)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
