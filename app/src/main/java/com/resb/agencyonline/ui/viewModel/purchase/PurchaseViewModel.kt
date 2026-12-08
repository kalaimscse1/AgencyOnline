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
import com.resb.agencyonline.util.isTransactionSettingAmountField
import com.resb.agencyonline.util.purchaseBatchId
import com.resb.agencyonline.util.purchaseProductMasterId
import com.resb.agencyonline.util.signedTransactionSettingAmountForPurchase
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
            val items: List<TblMenuItemResponse>,
            val ledgers: List<TblLedgerDetails>,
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

    private val _batches = MutableStateFlow<List<TblBatchResponse>>(emptyList())
    val batches: StateFlow<List<TblBatchResponse>> = _batches.asStateFlow()

    private val _selectedMenuItemResponse = MutableStateFlow<TblMenuItemResponse?>(null)
    val selectedMenuItemResponse: StateFlow<TblMenuItemResponse?> = _selectedMenuItemResponse.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    private val _voucher = MutableStateFlow<TblVoucherResponse?>(null)

    // Available transaction types (Definitions) linked to Purchase
    private val _availableTransactions = MutableStateFlow<List<InvTransactionResponse>>(emptyList())
    val availableTransactions: StateFlow<List<InvTransactionResponse>> = _availableTransactions.asStateFlow()

    private val _selectedTransaction = MutableStateFlow<InvTransactionResponse?>(null)
    val selectedTransaction: StateFlow<InvTransactionResponse?> = _selectedTransaction.asStateFlow()

    // Holds all applicable transaction settings for the selected type
    private val _allTransactionSettings = MutableStateFlow<List<InvTransactionSettingsResponse>>(emptyList())
    
    // Exposed for UI - filters out HIDE fields
    val transactionSettings: StateFlow<List<InvTransactionSettingsResponse>> = _allTransactionSettings.map { list ->
        list.filter { it.locked?.uppercase() != "H" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _transactionValues = MutableStateFlow<Map<String, String>>(emptyMap())
    val transactionValues: StateFlow<Map<String, String>> = _transactionValues.asStateFlow()

    /**
     * Calculated extra charges based on all applicable transaction settings.
     * Respects the Credit/Debit logic:
     * - Credit: Adds to the taxable amount (positive)
     * - Debit: Subtracts from the taxable amount (negative)
     */
    fun calculateExtraCharges(baseAmount: Double, values: Map<String, String>): Double {
        return _allTransactionSettings.value
            .filter(::isTransactionSettingAmountField)
            .sumOf { setting ->
                val valueStr = setting.row?.let { values[it] }
                    ?: setting.id?.let { values[it.toString()] }
                    ?: setting.defaultValue
                    ?: "0.0"
                signedTransactionSettingAmountForPurchase(setting, valueStr, baseAmount)
            }
    }

    val extraCharges: StateFlow<Double> = combine(_allTransactionSettings, _transactionValues) { settings, values ->
        settings.filter(::isTransactionSettingAmountField).sumOf { setting ->
            val valueStr = setting.row?.let { values[it] }
                ?: setting.id?.let { values[it.toString()] }
                ?: setting.defaultValue
                ?: "0.0"
            signedTransactionSettingAmountForPurchase(setting, valueStr, 0.0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    var newBatchNumber = MutableStateFlow<String>("")

    val itemMasters = _uiState.map { state ->
        if (state is UiState.Success) state.items else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerMasters = _uiState.map { state ->
        if (state is UiState.Success) state.ledgers else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactionLedgerMasters = _uiState.map { state ->
        if (state is UiState.Success) state.transactionLedgers else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var startingno = 1

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                // 2. Load all available transaction definitions
                val allTransactions = try {
                    apiService.getAllInvTransactions(tenant)
                } catch (_: Exception) { emptyList() }
                
                // 3. Filter definitions linked to Purchase but not Return
                val filtered = allTransactions.filter { trans ->
                    trans.transactionGroup?.voucher_type?.uppercase() == "ITEM PURCHASE" && trans.status == true
                }
                _availableTransactions.value = filtered

                // 4. Load base data
                val items = apiService.getAllMenuItems(tenant).body() ?: emptyList()
                val ledgers = apiService.getAllLedgers(tenant).body() ?: emptyList()
                val settingsResponse = apiService.getGeneralSettings(tenant)
                
                if (settingsResponse.isSuccessful) {
                    _generalSettings.value = settingsResponse.body()?.firstOrNull()
                }
                
                _uiState.value = UiState.Success(
                    items,
                    ledgers.filter {
                        it.group.group_name == "Suppliers" || it.group.group_name == "Cash"
                    },
                    ledgers
                )
                
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load initial data")
            }
        }
    }

    fun onTransactionSelected(transaction: InvTransactionResponse) {
        _selectedTransaction.value = transaction
        _voucher.value = transaction.transactionGroup
        startingno = transaction.transactionGroup?.barcode_starting_no?.toIntOrNull() ?: startingno
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val transactionId = transaction.transactionId ?: ""
                
                val transSettings = try {
                    apiService.getInvTransactionSettingsByTransactionId(transactionId , tenant)
                } catch (_: Exception) { emptyList() }
                
                val reservedNames = listOf("PURCHASE","TAX PURCHASE" ,"TAX", "DISCOUNT RECEIVED", "IGST", "SGST", "CGST")
                _allTransactionSettings.value = transSettings.filter { 
                    it.dataType != "CALCULATION" && 
                    it.name?.uppercase() !in reservedNames && 
                    it.isActive == true
                }
                _transactionValues.value = emptyMap()
            } catch (_: Exception) {}
        }
    }

    fun addMissingMenuItem(
        name: String,
        rate: Double = 0.0,
        onSuccess: (TblMenuItemResponse) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val currentItems = (uiState.value as? UiState.Success)?.items ?: emptyList()
                val nextId = (currentItems.size + 1).toString()
                
                val req = TblMenuItemRequest(
                    menu_item_id = "0",
                    menu_item_code = "ITEM$nextId",
                    menu_item_name = name,
                    menu_item_name_tamil = "",
                    menu_id = "1",
                    item_cat_id = "1",
                    image = "",
                    rate = rate,
                    ac_rate = rate,
                    parcel_rate = rate,
                    parcel_charge = 0.0,
                    tax_id = "1",
                    kitchen_cat_id = 1L,
                    is_available = "YES",
                    is_favourite = false,
                    stock_maintain = "YES",
                    preparation_time = 0L,
                    rate_lock = "NO",
                    unit_id = "1",
                    min_stock = 0L,
                    hsn_code = "",
                    order_by = 1L,
                    is_inventory = 1L,
                    is_raw = "NO",
                    cess_specific = 0.0,
                    is_active = 1L,
                    show_product = false,
                    expiry_lock = false,
                    mrp_rate = rate,
                    item_specification =name,
                    weight = 0.0,
                    food_cost = 0.0,
                    purchase_rate = 0.0,
                    discount = "",
                    location = ""
                )
                val res = apiService.createMenuItem(req, tenant)
                val newMenuItem = if (res.isSuccessful && res.body() != null) {
                    res.body()!!
                } else {
                    TblMenuItemResponse(
                        menu_item_id = nextId,
                        menu_item_code = "ITEM$nextId",
                        menu_item_name = name,
                        menu_item_name_tamil = "",
                        menu_id = "1",
                        menu_name = "General",
                        item_cat_id = "1",
                        item_cat_name = "General",
                        image = "",
                        rate = rate,
                        ac_rate = rate,
                        parcel_rate = rate,
                        parcel_charge = 0.0,
                        tax_id = "1",
                        tax_name = "GST",
                        tax_percentage = "0.0",
                        kitchen_cat_id = 1L,
                        kitchen_cat_name = "General",
                        is_available = "YES",
                        preparation_time = 0L,
                        is_favourite = false,
                        stock_maintain = "YES",
                        rate_lock = "NO",
                        unit_id = "1",
                        unit_name = "Pcs",
                        min_stock = 0L,
                        hsn_code = "",
                        order_by = 1L,
                        is_inventory = 1L,
                        is_raw = "NO",
                        cess_per = "0.0",
                        cess_specific = 0.0,
                        is_active = 1L,
                        qty = 0,
                        actual_rate = rate,
                        show_product = false,
                        expiry_lock = false,
                        mrp_rate = rate,
                        item_specification ="",
                        food_cost = 0.0,
                        weight = 0.0,
                        purchase_rate = 0.0,
                        discount = "",
                        location = ""
                    )
                }

                val state = _uiState.value
                if (state is UiState.Success) {
                    val updatedItems = state.items + newMenuItem
                    _uiState.value = state.copy(items = updatedItems)
                }
                onSuccess(newMenuItem)
            } catch (_: Exception) {
                val fallbackItem = TblMenuItemResponse(
                    menu_item_id = System.currentTimeMillis().toString(),
                    menu_item_code = "ITEM",
                    menu_item_name = name,
                    menu_item_name_tamil = "",
                    menu_id = "1",
                    menu_name = "General",
                    item_cat_id = "1",
                    item_cat_name = "General",
                    image = "",
                    rate = rate,
                    ac_rate = rate,
                    parcel_rate = rate,
                    parcel_charge = 0.0,
                    tax_id = "1",
                    tax_name = "GST",
                    tax_percentage = "0.0",
                    kitchen_cat_id = 1L,
                    kitchen_cat_name = "General",
                    is_available = "YES",
                    preparation_time = 0L,
                    is_favourite = false,
                    stock_maintain = "YES",
                    rate_lock = "NO",
                    unit_id = "1",
                    unit_name = "Pcs",
                    min_stock = 0L,
                    hsn_code = "",
                    order_by = 1L,
                    is_inventory = 1L,
                    is_raw = "NO",
                    cess_per = "0.0",
                    cess_specific = 0.0,
                    is_active = 1L,
                    qty = 0,
                    actual_rate = rate,
                    show_product = false,
                    expiry_lock = false,
                    mrp_rate = rate,
                    item_specification ="",
                    food_cost = 0.0,
                    weight = 0.0,
                    purchase_rate = 0.0,
                    discount = "",
                    location = ""
                )
                val state = _uiState.value
                if (state is UiState.Success) {
                    _uiState.value = state.copy(items = state.items + fallbackItem)
                }
                onSuccess(fallbackItem)
            }
        }
    }

    fun addMissingSupplier(
        supplierName: String,
        onSuccess: (TblLedgerDetails) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val currentLedgers = (uiState.value as? UiState.Success)?.ledgers ?: emptyList()
                val nextId = (currentLedgers.size + 1).toString()
                val supplierGroup = TblGroupDetails("1", "Suppliers", "Suppliers", 1, "0", "Cr", "NO", "", false, true, "0")

                val req = TblLedgerRequest(
                    ledger_id = "0",
                    ledger_name = supplierName,
                    ledger_fullname = supplierName,
                    order_by = 1,
                    group_id = "1",
                    address = "",
                    address1 = "",
                    place = "",
                    pincode = 0,
                    country = "India",
                    contact_no = "",
                    email = "",
                    gst_no = "",
                    pan_no = "",
                    state_code = "33",
                    state_name = "Tamil Nadu",
                    sac_code = "",
                    igst_status = "NO",
                    opening_balance = "0.0",
                    due_date = "",
                    bank_details = "",
                    tamil_text = "",
                    distance = 0.0,
                    is_default = false,
                    is_active = true,
                    transaction_type = "PURCHASE",
                    secondary_contact = "",
                    credit_limit = "",
                    credit_days = 0,
                    scheme = ""
                )
                val res = apiService.createLedger(req, tenant)
                val newSupplier = if (res.isSuccessful && res.body() != null) {
                    res.body()!!
                } else {
                    TblLedgerDetails(
                        ledger_id = nextId,
                        ledger_name = supplierName,
                        ledger_fullname = supplierName,
                        order_by = 1,
                        group = supplierGroup,
                        address = "",
                        address1 = "",
                        place = "",
                        pincode = 0,
                        country = "India",
                        contact_no = "",
                        email = "",
                        gst_no = "",
                        pan_no = "",
                        state_code = "33",
                        state_name = "Tamil Nadu",
                        sac_code = "",
                        igst_status = "NO",
                        opening_balance = "0.0",
                        due_date = "",
                        bank_details = "",
                        tamil_text = "",
                        distance = 0.0,
                        is_default = false,
                        is_active = true,
                        transaction_type = "PURCHASE",
                        secondary_contact = "",
                        credit_limit = "",
                        credit_days = 0,
                        scheme = ""
                    )
                }

                val state = _uiState.value
                if (state is UiState.Success) {
                    val updatedLedgers = state.ledgers + newSupplier
                    val updatedTxLedgers = state.transactionLedgers + newSupplier
                    _uiState.value = state.copy(ledgers = updatedLedgers, transactionLedgers = updatedTxLedgers)
                }
                onSuccess(newSupplier)
            } catch (_: Exception) {
                val supplierGroup = TblGroupDetails("1", "Suppliers", "Suppliers", 1, "0", "Cr", "NO", "", false, true, "0")
                val fallbackSupplier = TblLedgerDetails(
                    ledger_id = System.currentTimeMillis().toString(),
                    ledger_name = supplierName,
                    ledger_fullname = supplierName,
                    order_by = 1,
                    group = supplierGroup,
                    address = "",
                    address1 = "",
                    place = "",
                    pincode = 0,
                    country = "India",
                    contact_no = "",
                    email = "",
                    gst_no = "",
                    pan_no = "",
                    state_code = "33",
                    state_name = "Tamil Nadu",
                    sac_code = "",
                    igst_status = "NO",
                    opening_balance = "0.0",
                    due_date = "",
                    bank_details = "",
                    tamil_text = "",
                    distance = 0.0,
                    is_default = false,
                    is_active = true,
                    transaction_type = "PURCHASE",
                    secondary_contact = "",
                    credit_limit = "",
                    credit_days = 0,
                    scheme = ""
                )
                val state = _uiState.value
                if (state is UiState.Success) {
                    _uiState.value = state.copy(
                        ledgers = state.ledgers + fallbackSupplier,
                        transactionLedgers = state.transactionLedgers + fallbackSupplier
                    )
                }
                onSuccess(fallbackSupplier)
            }
        }
    }

    fun onTransactionValueChange(settingId: String, value: String) {
        _transactionValues.update { it + (settingId to value) }
    }

    fun onTransactionValueChange(settingId: Long, value: String) {
        onTransactionValueChange(settingId.toString(), value)
    }

    fun loadBatchesForItem(itemId: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                _batches.value = apiService.getAllBatches(itemId, tenant).body() ?: emptyList()
            } catch (_: Exception) {
                _batches.value = emptyList()
            }
        }
    }

    fun loadMenuItemForSelection(itemId: String) {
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
        val nextNumberStr = numericPart.toString().padStart(_selectedTransaction.value?.transactionGroup?.barcode_size?.toInt()?:7, '0')
        startingno++
        return "${_selectedTransaction.value?.transactionGroup?.barcode_prefix}$nextNumberStr"
    }

    fun savePurchase(
        supplier: TblLedgerDetails,
        cartItems: List<PurchaseCartItem>,
        invoiceNo: String,
        invoiceDate: String,
        overDiscount: Double,
        remarks: String
    ) {
        val transactionId = _selectedTransaction.value?.transactionId ?: ""
        if (transactionId.isBlank()) {
            _saveState.value = SaveState.Error("Please select a transaction type")
            return
        }

        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?:""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false
                val isBatchEnabled = sessionManager.getInventorySetting()?.batch ?: false
                val voucher = _voucher.value
                val voucherId = _selectedTransaction.value?.transactionGroup?.voucher_id?:""
                val purchaseMasterId = (voucher?.voucher_prefix.orEmpty() + voucher?.starting_no.orEmpty())
                if (purchaseMasterId.isBlank()) {
                    _saveState.value = SaveState.Error("The selected purchase transaction has no voucher number configured")
                    return@launch
                }

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQtyCount = 0.0

                val detailsToSave = mutableListOf<PurchaseDetailsRequest>()

                for (cartItem in cartItems) {
                    val menu = cartItem.menuItemResponse
                    val taxSplits =
                        apiService.getTaxById(menu.tax_id, tenant)

                    val cgstPer = taxSplits.cgst_per
                    val sgstPer = taxSplits.sgst_per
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
                            batch_id = if (isBatchEnabled) {
                                cartItem.batchId.ifBlank {
                                    purchaseBatchId(
                                        menu.menu_item_id,
                                        _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                                        counterId,
                                        cartItem.batchNumber
                                    )
                                }
                            } else "B1",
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
                    
                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    totalQtyCount += cartItem.unitQty + (cartItem.boxQty * unitConversion)
                }

                // Use the latest extra charges (sum of adjustments respecting Credit/Debit)
                val currentExtraCharges = extraCharges.value
                val totalNetAmount = totalAmount + totalTaxAmount + currentExtraCharges - overDiscount

                val masterRequest = PurchaseMasterRequest(
                    purchase_master_id = purchaseMasterId,
                    purchase_date = getCurrentDateModern(),
                    purchase_time = getCurrentTimeModern(),
                    ledger_id = supplier.ledger_id,
                    invoice_no = invoiceNo,
                    invoice_date = invoiceDate.ifBlank { getCurrentDateModern() },
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount + currentExtraCharges, // Adjusted Taxable Amount
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = remarks,
                    godown_id = sessionManager.getUser()?.godown?.godown_id ?: "1L",
                    transaction_id = transactionId,
                    is_active = 1L,
                    member = _selectedTransaction.value?.transactionGroup?.voucher_id?:"",
                    member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:""
                )

                val masterResponse = apiService.createPurchaseMaster(masterRequest, tenant)
                if (!masterResponse.isSuccessful) {
                    _saveState.value = SaveState.Error("Failed to save purchase master")
                    return@launch
                }

                for (i in detailsToSave.indices) {
                    val detail = detailsToSave[i]
                    val cartItem = cartItems[i]
                    val menu = cartItem.menuItemResponse

                    val purchaseDetailResponse = apiService.createPurchaseDetails(detail, tenant)
                    if (!purchaseDetailResponse.isSuccessful) {
                        throw IllegalStateException("Purchase saved, but a purchase item could not be saved")
                    }
                    val stock = apiService.findByItemId(detail.menu_item_id, tenant).body()
                    if (stock.isNotNull())
                        apiService.updateStockPlus(detail.menu_item_id, detail.qty + (detail.box * (apiService.getUnitById(menu.unit_id, tenant).body()?.conversion ?: 1L)), tenant)
                    else
                        apiService.createItemMaster(TblItemMasterRequest(
                            item_id = detail.menu_item_id,
                            box = detail.box.toLong() ,
                            qty =detail.qty,
                            cost_rate = detail.cost,
                            purchase_rate = detail.rate
                        ),tenant)

                    val unitConversion = try {
                        apiService.getUnitById(menu.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    val totalPurchasedQty = detail.qty + (unitConversion * detail.box)

                    if (isBatchEnabled) {
                        val existingBatch = try {
                            apiService.getBatchByBatchNumber(cartItem.batchNumber, tenant).body()
                        } catch (_: Exception) { null }

                        if (existingBatch != null && !cartItem.isNewBatch) {
                            val newStockQty = existingBatch.stock_qty + totalPurchasedQty
                            val batchUpdate = apiService.updateStockQtyByBatchNumber(
                                cartItem.batchNumber,
                                newStockQty,
                                tenant
                            )
                            if (!batchUpdate.isSuccessful) {
                                throw IllegalStateException("Purchase saved, but batch stock could not be updated")
                            }
                        } else {
                            val batchResponse = apiService.createBatch(
                                TblBatchRequest(
                                    batch_id = detail.batch_id,
                                    item_id = detail.menu_item_id,
                                    batch_number = cartItem.batchNumber,
                                    expiry_date = cartItem.expiryDate,
                                    mrp_rate = cartItem.mrpRate,
                                    purchase_rate = cartItem.rate,
                                    cost_rate = cartItem.rate,
                                    sales_rate = cartItem.salesRate,
                                    purchase_tax = detail.tax_amount,
                                    complement = "",
                                    design = 0.0,
                                    ledger_id = supplier.ledger_id,
                                    stock_qty = totalPurchasedQty,
                                    is_active = true
                                )
                                ,
                                tenant
                            )
                            if (!batchResponse.isSuccessful) {
                                throw IllegalStateException("Purchase saved, but the new batch could not be created")
                            }
                        }
                    }
                }
                val purchaseLedgerResponse = apiService.getLedgerByName("Purchase", tenant)
                val purchaseLedger = purchaseLedgerResponse.body()
                    ?: throw IllegalStateException(
                        "Sales ledger could not be loaded. HTTP ${purchaseLedgerResponse.code()}"
                    )


                val itemDetailsList = detailsToSave.mapIndexed { i, detail ->
                    val cartItem = cartItems[i]
                    val unitConversion = try {
                        apiService.getUnitById(cartItem.menuItemResponse.unit_id, tenant).body()?.conversion ?: 1L
                    } catch (_: Exception) { 1L }
                    val totalQty = detail.qty + (unitConversion * detail.box)
                    TblItemDetailsRequest(
                        item_id = detail.menu_item_id,
                        godown_id = (sessionManager.getUser()?.godown?.godown_id?:1L).toString(),
                        party_member = purchaseMasterId,
                        party_id = supplier.ledger_id,
                        bill_no = purchaseMasterId,
                        date = getCurrentDateModern(),
                        member = voucherId,
                        member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                        bag_per_amt = detail.amount,
                        bag_in = totalQty,
                        bag_out = 0.0,
                        weight_in = totalQty,
                        weight_out = 0.0,
                        amount_in = detail.total,
                        amount_out = 0.0,
                        transaction_id = transactionId
                    )
                }
                val itemDetailsResponse = apiService.createBulkItemDetails(itemDetailsList, tenant)
                if (!itemDetailsResponse.isSuccessful) {
                    throw IllegalStateException("Purchase saved, but inventory item details could not be saved")
                }

                try {
                    val allTransSettings = apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                    val transDetailsRequests = allTransSettings.map { setting ->
                        val amount = when (setting.name?.uppercase()) {
                            "PURCHASE" -> (totalAmount + currentExtraCharges).toString()
                            "TAX" -> totalTaxAmount.toString()
                            "DISCOUNT RECEIVED" -> overDiscount.toString()
                            "IGST" -> if(supplier.igst_status =="YES") totalTaxAmount.toString() else ""
                            "SGST"-> if(supplier.igst_status =="YES") "" else (totalTaxAmount/2).toString()
                            "CGST"-> if(supplier.igst_status =="YES") "" else (totalTaxAmount/2).toString()
                            else -> setting.row?.let { _transactionValues.value[it] }
                                ?: setting.id?.let { _transactionValues.value[it.toString()] }
                                ?: setting.defaultValue
                                ?: "0.0"
                        }
                        
                        InvTransactionDetailsRequest(
                            transactionId = transactionId,
                            transactionDate = getCurrentDateModern(),
                            member = _voucher.value?.voucher_id ?:"",
                            memberId = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                            billNo = setting.row,
                            name = setting.name,
                            percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                            amount = amount,
                            dataType = setting.dataType,
                            locked = setting.locked,
                            tableName = setting.tableName,
                            accounts = setting.accounts,
                            col_name = setting.col_name,
                            isActive = true
                        )
                    }
                    if (transDetailsRequests.isNotEmpty()) {
                        val response = apiService.addAllInvTransactionDetailsRaw(transDetailsRequests, tenant)
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Purchase saved, but transaction details could not be saved")
                        }
                    }
                } catch (e: Exception) {
                    throw IllegalStateException(
                        e.message ?: "Purchase saved, but transaction details could not be saved",
                        e
                    )
                }

                try {
                    val newBalance = supplier.opening_balance.toSafeDouble() + totalNetAmount
                    apiService.updateLedgerBalance(
                        id = supplier.ledger_id,
                        request = TblInvLedgerBalance(ledger_id = supplier.ledger_id, balance = newBalance),
                        tenantId = tenant
                    )
                } catch (_: Exception) { }

                try {
                    val ledgerDetails = mutableListOf(
                        TblLedgerDetailIdRequest(id = purchaseLedger.ledger_id, bill_no = purchaseMasterId, date = getCurrentDateModern(), time = getCurrentTimeModern(), party_member = purchaseMasterId, member = voucherId, member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"", purpose = "PURCHASE - $purchaseMasterId", amount_in = 0.0, amount_out = totalAmount, party_id = supplier.ledger_id),
                        TblLedgerDetailIdRequest(id = supplier.ledger_id, bill_no = purchaseMasterId, date = getCurrentDateModern(), time = getCurrentTimeModern(), party_member = purchaseMasterId, member = voucherId, member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"", purpose = "PURCHASE - $purchaseMasterId", amount_in = totalNetAmount, amount_out = 0.0, party_id = purchaseLedger.ledger_id)
                    )
                    val selectedLedgers = _allTransactionSettings.value.mapNotNull { setting ->
                        val tableName = setting.tableName.orEmpty()
                            .filter(Char::isLetterOrDigit)
                            .lowercase()
                        val settingName = setting.name.orEmpty()
                        if (
                            tableName != "ledgerid" ||
                            !(settingName.contains("-") || settingName.contains("cash", ignoreCase = true))
                        ) return@mapNotNull null

                        val selectedLedgerId = apiService.getLedgerByName(settingName,tenant).body()!!
                        val isDebit = setting.accounts?.trim()?.uppercase() in setOf("D", "DEBIT")
                        TblLedgerDetailIdRequest(
                            id = selectedLedgerId.ledger_id,
                            bill_no = purchaseMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = purchaseMasterId,
                            member = voucherId,
                            member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                            purpose = "PURCHASE - $purchaseMasterId",
                            amount_in = if (isDebit) 0.0 else totalNetAmount,
                            amount_out = if (isDebit) totalNetAmount else 0.0,
                            party_id = supplier.ledger_id
                        )
                    }
                    ledgerDetails += selectedLedgers
                    val response = apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Purchase saved, but ledger details could not be saved")
                    }
                } catch (e: Exception) {
                    throw IllegalStateException(
                        e.message ?: "Purchase saved, but ledger details could not be saved",
                        e
                    )
                }

                val auditResponse = apiService.createAuditing(
                    TblAuditingRequest(
                        id = purchaseLedger.ledger_id,
                        modify_date = getCurrentDateModern(),
                        modify_time = getCurrentTimeModern(),
                        groups = "NEW",
                        counter_id = counterId,
                        user_id = staffId,
                        created_date = getCurrentDateModern(),
                        member = voucherId,
                        member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                        narration = "PURCHASE-$purchaseMasterId",
                        credit = 0.0,
                        debit = totalNetAmount
                    ),
                    tenant
                )
                if (!auditResponse.isSuccessful) {
                    throw IllegalStateException("Purchase saved, but its audit record could not be saved")
                }
                
                try {
                    apiService.updateBarcodeStartingNo(voucherId, startingno.toString(), tenant)
                    val nextStartingNo = voucher?.starting_no?.toLongOrNull()?.plus(1)
                    if (nextStartingNo != null) {
                        apiService.updateStartingNoByVoucherId(
                            voucherId,
                            nextStartingNo.toString(),
                            tenant
                        )
                    }
                } catch (_: Exception) {}

                val voucherDetailResponse = apiService.createVoucherDetails(
                    TblVoucherDetailsRequest(
                        voucher_primary = voucherId,
                        voucher_date = getCurrentDateModern(),
                        voucher_time = getCurrentTimeModern(),
                        id = supplier.ledger_id,
                        godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                        counter_id = counterId,
                        user_id = staffId,
                        member = voucherId,
                        member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                        narration = "PURCHASE - $purchaseMasterId",
                        debit = totalAmount + currentExtraCharges,
                        credit = 0.0
                    ),
                    tenant
                )
                if (!voucherDetailResponse.isSuccessful) {
                    throw IllegalStateException("Purchase saved, but its voucher record could not be saved")
                }

                if (sessionManager.getInventorySetting()?.product == true) {
                    for (i in detailsToSave.indices) {
                        val detail = detailsToSave[i]
                        val cartItem = cartItems[i]
                        if (cartItem.menuItemResponse.show_product && cartItem.productEntries.isNotEmpty()) {
                            for (entry in cartItem.productEntries) {

                                val productMasterId = purchaseProductMasterId(
                                    voucherId,
                                    _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                                    getCurrentDateModern(),
                                    (i + 1).toString(),
                                    entry.imeiOrSerial
                                )
                                val masterResp = apiService.createInvProductMaster(
                                    InvProductMasterRequest(
                                        product_master_id = productMasterId,
                                        product_no = entry.imeiOrSerial,
                                        model = entry.model,
                                        description = entry.description,
                                        color = entry.color,
                                        item_id = cartItem.menuItemResponse.menu_item_id
                                    ),
                                    tenant
                                )
                                if (!masterResp.isSuccessful) {
                                    throw IllegalStateException(
                                        "Purchase saved, but product master ${entry.imeiOrSerial} could not be saved"
                                    )
                                }
                                val savedProductMasterId = masterResp.body()
                                    ?.product_master_id
                                    ?.takeIf(String::isNotBlank)
                                    ?: productMasterId
                                val productDetailResponse = apiService.createInvProductDetails(
                                    InvProductDetailsRequest(
                                        product_master_id = savedProductMasterId,
                                        ledger_id = supplier.ledger_id,
                                        godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                                        product_date = getCurrentDateModern(),
                                        member = voucherId,
                                        member_id = _selectedTransaction.value?.transactionGroup?.starting_no?:"",
                                        bill_no = purchaseMasterId,
                                        purpose = "PURCHASE",
                                        bagin = 1.0,
                                        bagout = 0.0,
                                        is_active = true,
                                        batch_id = detail.batch_id,
                                        row = cartItem.menuItemResponse.menu_item_id
                                    ),
                                    tenant
                                )
                                if (!productDetailResponse.isSuccessful) {
                                    throw IllegalStateException(
                                        "Purchase saved, but product ${entry.imeiOrSerial} could not be linked"
                                    )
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
