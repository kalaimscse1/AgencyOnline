package com.resb.agencyonline.ui.viewModel.order

import android.util.Log
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import com.resb.agencyonline.util.loadTransactionEditorData
import com.resb.agencyonline.util.transactionDetailAmount
import com.resb.agencyonline.util.toSafeDouble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class SaleOrderViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager
) : ViewModel() {

    private val reservedTransactionSettingNames = setOf(
        "PURCHASE",
        "PURCHASE RETURN",
        "TAX PURCHASE",
        "TAX SALES",
        "SALES",
        "SALES RETURN",
        "BILL",
        "BILL NO",
        "TAX",
        "GST",
        "DISCOUNT",
        "DISCOUNT RECEIVED",
        "DISCOUNT PAID",
        "IGST",
        "SGST",
        "CGST",
        "-",
        "SUB TOTAL",
        "SUBTOTAL",
        "TOTAL"
    )

    private fun isReservedTransactionSetting(setting: InvTransactionSettingsResponse): Boolean {
        val name = setting.name?.trim()?.uppercase()
        val tableName = setting.tableName.orEmpty().trim().lowercase()
        return name != null &&
            name in reservedTransactionSettingNames &&
            !(name == "-" && tableName == "ledger")
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    val generalSettings = _generalSettings.asStateFlow()

    private val _salesFormSettings = MutableStateFlow<List<FormSettings>?>(null)
    val salesFormSettings: StateFlow<List<FormSettings>?> = _salesFormSettings.asStateFlow()

    private val _voucher = MutableStateFlow<TblVoucherResponse?>(null)

    private val _availableTransactions = MutableStateFlow<List<InvTransactionResponse>>(emptyList())
    val availableTransactions: StateFlow<List<InvTransactionResponse>> =
        _availableTransactions.asStateFlow()

    private val _selectedTransaction = MutableStateFlow<InvTransactionResponse?>(null)
    val selectedTransaction: StateFlow<InvTransactionResponse?> = _selectedTransaction.asStateFlow()

    private val _allTransactionSettings =
        MutableStateFlow<List<InvTransactionSettingsResponse>>(emptyList())
    val transactionSettings: StateFlow<List<InvTransactionSettingsResponse>> =
        _allTransactionSettings.map { list ->
            list.filter { setting ->
                setting.isActive == true &&
                    !setting.row.isNullOrBlank() &&
                    setting.locked?.trim()?.uppercase() !in setOf("H", "HIDE") &&
                    setting.dataType?.trim()?.uppercase() != "CALCULATION" &&
                    !isReservedTransactionSetting(setting)
            }
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _transactionValues = MutableStateFlow<Map<String, String>>(emptyMap())
    val transactionValues: StateFlow<Map<String, String>> = _transactionValues.asStateFlow()

    private val _selectedTransactionSettingRows = MutableStateFlow<Set<String>>(emptySet())
    val selectedTransactionSettingRows: StateFlow<Set<String>> =
        _selectedTransactionSettingRows.asStateFlow()

    private val _receiptTaxRatesByItem = MutableStateFlow<Map<String, Tax>>(emptyMap())
    val receiptTaxRatesByItem: StateFlow<Map<String, Tax>> =
        _receiptTaxRatesByItem.asStateFlow()

    private val _customersValues = MutableStateFlow<List<TblCustomer>>(emptyList())
    val customersValue: StateFlow<List<TblCustomer>> = _customersValues.asStateFlow()

    private val _empValues = MutableStateFlow<List<EmpId>>(emptyList())
    val empValue: StateFlow<List<EmpId>> = _empValues.asStateFlow()


    val extraCharges: StateFlow<Double> =
        combine(_allTransactionSettings, _transactionValues, _selectedTransactionSettingRows) {
                settings, values, selectedRows ->
            settings.filter {
                it.row?.let { row -> row in selectedRows } == true &&
                    isAmountTransactionSetting(it)
            }
                .sumOf { setting ->
                    val row = setting.row ?: return@sumOf 0.0
                    signedTransactionSettingAmount(
                        setting,
                        values[row] ?: setting.defaultValue ?: "0.0",
                        baseAmount = 0.0
                    )
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val _currentOrderId =
        MutableStateFlow("TMP-${System.currentTimeMillis()}-${(100..999).random()}")
    val currentOrderId = _currentOrderId.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(
            val items: List<InvItemMaster>,
            val ledgers: List<InvLedgerMaster>
        ) : UiState()

        data class Error(val message: String) : UiState()
    }

    val itemMasters = _uiState.map { state ->
        if (state is UiState.Success) state.items else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerMasters = _uiState.map { state ->
        if (state is UiState.Success) state.ledgers else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val distinctPlaces = ledgerMasters.map { ledgers ->
        ledgers.mapNotNull { it.area }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val distinctCategories = itemMasters.map { items ->
        items.mapNotNull { it.category }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadDetails()
    }

    fun loadSalesFormSettings() {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getAllFormSettings(tenant)
                if (response.isSuccessful) {
                    val settingsByFormName = response.body().orEmpty().groupBy { setting ->
                        setting.form_name.filter { it.isLetterOrDigit() }.uppercase()
                    }
                    val preferredFormNames = listOf(
                        "CREATERECEIPT",
                        "ITEMSALES",
                        "ITEMSALESENTRY",
                        "SALES",
                        "SALESENTRY",
                        "SALESORDER",
                        "SALESBILL",
                        "SALESINVOICE"
                    )
                    val exactMatch = preferredFormNames.firstNotNullOfOrNull { settingsByFormName[it] }
                    val relatedSalesMatch = settingsByFormName.entries
                        .filter { (formName, _) ->
                            (formName.contains("SALE") || formName.contains("RECEIPT")) &&
                                listOf("RETURN", "PURCHASE", "WHOLESALE", "SALESMAN", "REPORT")
                                    .none { blockedName -> formName.contains(blockedName) }
                        }
                        .maxByOrNull { (formName, _) ->
                            when {
                                formName == "CREATERECEIPT" || formName.contains("RECEIPT") -> 110
                                formName == "ITEMSALES" -> 100
                                formName.startsWith("ITEMSALES") -> 90
                                formName == "SALES" -> 85
                                formName.startsWith("SALES") -> 80
                                formName.startsWith("SALE") -> 70
                                else -> 60
                            }
                        }?.value
                    _salesFormSettings.value = (exactMatch ?: relatedSalesMatch)
                        ?.sortedBy { it.order_by }
                        .orEmpty()
                } else {
                    _salesFormSettings.value = emptyList()
                }
            } catch (_: Exception) {
                // Keep the receipt's existing table layout when form settings cannot be loaded.
                _salesFormSettings.value = emptyList()
            }
        }
    }

    fun loadDetails() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                // 2. Load available transaction definitions linked to Sales/Bill
                val allTransactions = try {
                    apiService.getAllInvTransactions(tenant)
                } catch (_: Exception) {
                    emptyList()
                }

                val filtered = allTransactions.filter { trans ->
                    trans.transactionGroup?.voucher_type?.uppercase() == "ITEM SALES" && trans.status == true
                }
                _availableTransactions.value = filtered
                val cusResponse = apiService.getAllCustomers(tenant).body()!!
                val empResponse = apiService.getAllEmpIds(tenant).body()!!

                // 3. Load base data
                val items = apiService.getActiveSchemesByItem(tenant).body() ?: emptyList()
                val ledgers = apiService.findAllLedgerWithScheme(tenant).body() ?: emptyList()
                val settingsResponse = apiService.getGeneralSettings(tenant)

                _customersValues.value = cusResponse
                _empValues.value = empResponse
                if (settingsResponse.isSuccessful) {
                    _generalSettings.value = settingsResponse.body()?.firstOrNull()
                }

                _uiState.value = UiState.Success(items, ledgers)

                // Auto-select if there is exactly one option
                if (filtered.size == 1) {
                    onTransactionSelected(filtered.first())
                } else if (filtered.isEmpty()) {
                    // Fallback to default if no specific linked found
                    val fallbackData = loadTransactionEditorData(
                        apiService,
                        tenant,
                        transactionName = "ITEM SALES",
                        fallbackTransactionId = "2L"
                    )
                    // If we need a selectedTransaction object, we'd have to find it in allTransactions
                    allTransactions.find { it.transactionId == fallbackData.transactionId }?.let {
                        onTransactionSelected(it)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun onTransactionSelected(transaction: InvTransactionResponse) {
        _selectedTransaction.value = transaction
        _allTransactionSettings.value = emptyList()
        _transactionValues.value = emptyMap()
        _selectedTransactionSettingRows.value = emptySet()
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val transactionId = transaction.transactionId ?: ""

                val transSettings = try {
                    apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
                } catch (_: Exception) {
                    emptyList()
                }

                _allTransactionSettings.value = transSettings.filter {
                            !isReservedTransactionSetting(it) &&
                            it.dataType?.trim()?.uppercase() != "CALCULATION" &&
                            it.isActive == true
                }
            } catch (_: Exception) {
            }
        }
    }

    fun setTransactionSettingSelected(row: String, selected: Boolean) {
        _selectedTransactionSettingRows.update { current ->
            if (selected) current + row else current - row
        }
    }

    fun resetTransactionSettingsAfterSave() {
        _selectedTransactionSettingRows.value = emptySet()
        _transactionValues.value = emptyMap()
    }

    fun isAmountTransactionSetting(setting: InvTransactionSettingsResponse): Boolean {
        val tableName = setting.tableName.orEmpty()
            .lowercase()
            .replace("_", "")
            .replace("-", "")
        if (tableName in setOf(
                "customer", "customerid", "empid", "billnoid", "billnoid1",
                "ledgerid", "vehicleid", "quotationid"
            )
        ) {
            return false
        }
        val dataType = setting.dataType.orEmpty().trim().uppercase()
        return dataType in setOf(
            "N", "NUMBER", "NUMERIC", "AMOUNT", "DECIMAL", "DOUBLE", "FLOAT",
            "P", "PCT", "PERCENT", "PERCENTAGE"
        ) || dataType.isBlank()
    }

    fun transactionSettingAmount(
        setting: InvTransactionSettingsResponse,
        baseAmount: Double
    ): Double {
        if (!isAmountTransactionSetting(setting)) return 0.0
        val row = setting.row ?: return 0.0
        val value = (_transactionValues.value[row] ?: setting.defaultValue ?: "0")
            .toDoubleOrNull() ?: 0.0
        return signedTransactionSettingAmount(setting, value.toString(), baseAmount)
    }

    fun calculateExtraCharges(baseAmount: Double): Double {
        val selectedRows = _selectedTransactionSettingRows.value
        val values = _transactionValues.value
        return _allTransactionSettings.value
            .filter {
                it.row?.let { row -> row in selectedRows } == true &&
                    isAmountTransactionSetting(it)
            }
            .sumOf { setting ->
                val row = setting.row ?: return@sumOf 0.0
                signedTransactionSettingAmount(
                    setting,
                    values[row] ?: setting.defaultValue ?: "0",
                    baseAmount
                )
            }
    }

    private fun signedTransactionSettingAmount(
        setting: InvTransactionSettingsResponse,
        rawValue: String,
        baseAmount: Double
    ): Double {
        val value = rawValue.toDoubleOrNull() ?: 0.0
        val dataType = setting.dataType.orEmpty().trim().uppercase()
        val amount = if (dataType in setOf("P", "PCT", "PERCENT", "PERCENTAGE")) {
            baseAmount * value / 100.0
        } else {
            value
        }
        return if (setting.accounts?.trim()?.uppercase() in setOf("D", "DEBIT")) {
            -amount
        } else {
            amount
        }
    }

    fun loadReceiptTaxRatesForItems(itemIds: List<String>) {
        viewModelScope.launch {
            val tenant = sessionManager.getCompanyCode() ?: return@launch
            itemIds.distinct().forEach { itemId ->
                if (_receiptTaxRatesByItem.value.containsKey(itemId)) return@forEach
                try {
                    val menuResponse = apiService.getMenuItemById(itemId, tenant)
                    val menu = menuResponse.body() ?: return@forEach
                    val tax = apiService.getTaxById(menu.tax_id, tenant)
                    _receiptTaxRatesByItem.update { current ->
                        if (itemId in current) current else current + (itemId to tax)
                    }
                } catch (_: Exception) {
                    // The receipt remains usable when a tax preview lookup fails.
                }
            }
        }
    }

    fun syncTmpItem(itemId: String, qty: Double, batchId: String) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val orderId = _currentOrderId.value

                // Try to find if record already exists to get its ID for a full update
                val existing = try {
                    apiService.getTmpItemByOrderAndItem(orderId, itemId, tenant)
                } catch (e: Exception) {
                    null
                }

                if (existing != null) {
                    apiService.updateTmpItemMaster(
                        existing.tmp_item_master_id,
                        TblTmpItemMasterRequest(
                            tmp_item_master_id = existing.tmp_item_master_id,
                            order_id = orderId,
                            item_id = itemId,
                            tmp_qty = qty,
                            batch_id = batchId
                        ),
                        tenant
                    )
                } else {
                    apiService.createTmpItemMaster(
                        TblTmpItemMasterRequest(
                            order_id = orderId,
                            item_id = itemId,
                            tmp_qty = qty,
                            batch_id = batchId
                        ),
                        tenant
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun fetchReservedQty(itemId: String, batchId: String = ""): Double {
        return try {
            val response = apiService.sumTmpQtyByItemIdAndBatchId(
                itemId,
                batchId = batchId,
                sessionManager.getCompanyCode() ?: ""
            )
            val values = response.body()
            values?.get("tmp-qty") ?: 0.0
        } catch (e: Exception) {
            0.0
        }
    }

    fun removeTmpItem(itemId: String) {
        viewModelScope.launch {
            try {
                apiService.deleteByOrderIdAndItemId(
                    _currentOrderId.value,
                    itemId,
                    sessionManager.getCompanyCode() ?: ""
                )
            } catch (_: Exception) {
            }
        }
    }

    fun clearTmpItems() {
        viewModelScope.launch {
            try {
                apiService.deleteByOrderId(
                    _currentOrderId.value,
                    sessionManager.getCompanyCode() ?: ""
                )
                _currentOrderId.value = "TMP-${System.currentTimeMillis()}-${(100..999).random()}"
            } catch (_: Exception) {
            }
        }
    }

    fun onTransactionValueChange(settingId: String, value: String) {
        _transactionValues.update { it + (settingId to value) }
    }

    suspend fun requiresProductEntries(itemId: String): Boolean {
        if (sessionManager.getInventorySetting()?.product != true) return false
        val tenant = sessionManager.getCompanyCode() ?: ""
        val response = apiService.getMenuItemById(itemId, tenant)
        check(response.isSuccessful) {
            "Unable to load product settings for item $itemId (HTTP ${response.code()})"
        }
        val menuItem = response.body()
            ?: throw IllegalStateException("Product settings were empty for item $itemId")
        return menuItem.show_product
    }

    fun saveNewSalesReceipt(
        ledger: InvLedgerMaster,
        items: List<SalesOrderItem>,
        overDiscount: Double,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val transactionId = _selectedTransaction.value?.transactionId ?: "2L"
        val transaction = _selectedTransaction.value
        viewModelScope.launch {
            var saveSucceeded = false
            var failureMessage = "Failed to save sales receipt"
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: ""
                val counterId = sessionManager.getUser()?.counter_id ?: ""
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false

                val salesMasterId =
                    transaction?.transactionGroup?.voucher_prefix + transaction?.transactionGroup?.starting_no

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQtyCount = 0.0
                val detailsToSave = mutableListOf<SalesDetailsRequest>()
                val salesLedgerResponse = apiService.getLedgerByName("Sales", tenant)
                val salesLedger = salesLedgerResponse.body()
                    ?: throw IllegalStateException(
                        "Sales ledger could not be loaded. HTTP ${salesLedgerResponse.code()}"
                    )

                val cgstLedgerResponse = apiService.getLedgerByName("CGST", tenant)
                val cgstLedger = cgstLedgerResponse.body()
                    ?: throw IllegalStateException(
                        "CGST ledger could not be loaded. HTTP ${cgstLedgerResponse.code()}"
                    )

                val sgstLedgerResponse = apiService.getLedgerByName("SGST", tenant)
                val sgstLedger = sgstLedgerResponse.body()
                    ?: throw IllegalStateException(
                        "SGST ledger could not be loaded. HTTP ${sgstLedgerResponse.code()}"
                    )

                val igstLedgerResponse = apiService.getLedgerByName("IGST", tenant)
                val igstLedger = igstLedgerResponse.body()
                    ?: throw IllegalStateException(
                        "IGST ledger could not be loaded. HTTP ${igstLedgerResponse.code()}"
                    )

                val inventorySettings = sessionManager.getInventorySetting()
                val isBatchEnabled = inventorySettings?.batch == true
                val isProductEnabled = inventorySettings?.product == true
                val productDetailsToSave = mutableListOf<InvProductDetailsRequest>()
                val seenProductNumbers = mutableSetOf<String>()

                for (salesItem in items) {
                    val itemId = salesItem.item.itemId
                        ?: throw IllegalStateException("A selected item is missing its item ID")
                    val batchId = if (isBatchEnabled) {
                        salesItem.batchId.trim().also {
                            check(it.isNotBlank()) {
                                "Select a batch for ${salesItem.item.itemName ?: "this item"}"
                            }
                        }
                    } else "B1"

                    val menuRes = apiService.getMenuItemById(itemId, tenant)
                    check(menuRes.isSuccessful) {
                        "Menu item $itemId could not be loaded. HTTP ${menuRes.code()}"
                    }
                    val menu = menuRes.body()
                        ?: throw IllegalStateException(
                            "Menu item $itemId returned an empty response body"
                        )

                    if (isProductEnabled && menu.show_product) {
                        val expectedProductCount = salesItem.totalQty.toInt()
                        check(
                            expectedProductCount > 0 &&
                                (salesItem.totalQty - expectedProductCount.toDouble()) in
                                -0.000001..0.000001
                        ) {
                            "Serialized product quantity must be a positive whole number for ${menu.menu_item_name}"
                        }
                        check(salesItem.productEntries.size == expectedProductCount) {
                            "Enter one existing serial/IMEI code for each unit of ${menu.menu_item_name}"
                        }

                        salesItem.productEntries.forEach { entry ->
                            val productNo = entry.imeiOrSerial.trim()
                            check(productNo.isNotBlank()) {
                                "A serial/IMEI code is required for ${menu.menu_item_name}"
                            }
                            check(seenProductNumbers.add(productNo.uppercase())) {
                                "Serial/IMEI code $productNo is entered more than once"
                            }
                            val productResponse =
                                apiService.getInvProductMasterByProductNo(productNo, tenant)
                            check(productResponse.isSuccessful) {
                                "Unable to look up product code $productNo. HTTP ${productResponse.code()}"
                            }
                            val productMaster = productResponse.body().orEmpty()
                                .asSequence()
                                .map { it.productMaster }
                                .firstOrNull {
                                    it.is_active &&
                                        it.item.menu_item_id == itemId &&
                                        it.product_no.equals(productNo, ignoreCase = true)
                                }
                                ?: throw IllegalStateException(
                                    "Existing product code $productNo was not found for ${menu.menu_item_name}; product masters are not created or changed by a sale"
                                )

                            productDetailsToSave += InvProductDetailsRequest(
                                product_master_id = productMaster.product_master_id,
                                ledger_id = ledger.ledgerId ?: "",
                                godown_id = (sessionManager.getUser()?.godown?.godown_id ?: 1L).toString(),
                                product_date = getCurrentDateModern(),
                                member = transaction?.transactionGroup?.voucher_id ?: "",
                                member_id = salesMasterId,
                                bill_no = salesMasterId,
                                purpose = "SALES",
                                bagin = 0.0,
                                bagout = 1.0,
                                row = "0L",
                                batch_id = batchId,
                                is_active = true
                            )
                        }
                    }

                    val taxSplits = apiService.getTaxById(menu.tax_id, tenant)
                    val cgstPer = taxSplits.cgst_per
                    val sgstPer = taxSplits.sgst_per
                    val totalTaxPer = taxSplits.tax_per

                    val gstResult = calculateGst(
                        amount = salesItem.amount,
                        gstRate = totalTaxPer,
                        isInclusive = isTaxIncluded,
                        sgst = sgstPer,
                        cgst = cgstPer
                    )

                    detailsToSave.add(
                        SalesDetailsRequest(
                            sales_master_id = salesMasterId,
                            menu_item_id = itemId,
                            unit_id = menu.unit_id,
                            qty = salesItem.unitQty.toDouble(),
                            box = salesItem.boxQty,
                            rate = salesItem.rate,
                            amount = gstResult.basePrice,
                            discount = salesItem.discount,
                            batch_id = batchId,
                            tax_id = menu.tax_id,
                            tax_amount = gstResult.gstAmount,
                            cgst_per = if (ledger.igstStatus == "YES") 0.00 else cgstPer,
                            cgst_amt = if (ledger.igstStatus == "YES") 0.00 else gstResult.cgst,
                            sgst_per = if (ledger.igstStatus == "YES") 0.00 else sgstPer,
                            sgst_amt = if (ledger.igstStatus == "YES") 0.00 else gstResult.sgst,
                            igst_per = if (ledger.igstStatus == "YES") totalTaxPer else 0.00,
                            igst_amt = if (ledger.igstStatus == "YES") gstResult.gstAmount else 0.00,
                            profit_per = 0.0,
                            profit_amt = 0.0,
                            total = gstResult.totalPrice,
                            is_active = true,
                            free_qty = 0.0
                        )
                    )

                    totalTaxAmount += gstResult.gstAmount
                    totalAmount += gstResult.basePrice
                    totalBox += salesItem.boxQty
                    totalQtyCount += salesItem.unitQty
                }

                val currentExtraCharges = calculateExtraCharges(totalAmount)
                val totalNetAmount =
                    (totalAmount + totalTaxAmount + currentExtraCharges - overDiscount)
                val masterRequest = SalesMasterRequest(
                    sales_master_id = salesMasterId,
                    sales_date = getCurrentDateModern(),
                    sales_time = getCurrentTimeModern(),
                    ledger_id = ledger.ledgerId ?: "",
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount + currentExtraCharges,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalNetAmount,
                    remarks = "",
                    godown_id = sessionManager.getUser()?.godown?.godown_id ?: "",
                    is_active = true,
                    voucher_id = transaction?.transactionGroup?.voucher_id ?: "",
                    transaction_id = transactionId,
                    member = transaction?.transactionGroup?.voucher_id ?: "",
                    member_id = transaction?.transactionGroup?.starting_no ?: ""
                )

                val masterResponse = apiService.createSalesMaster(masterRequest, tenant)
                if (masterResponse.isSuccessful) {
                    apiService.deleteByOrderId(_currentOrderId.value, tenant)
                    _currentOrderId.value =
                        "TMP-${System.currentTimeMillis()}-${(100..999).random()}"

                    detailsToSave.forEach { detail ->
                        val unitResponse = apiService.getUnitById(detail.unit_id, tenant)
                        val unit = unitResponse.body()
                            ?: throw IllegalStateException(
                                "Unit ${detail.unit_id} could not be loaded. HTTP ${unitResponse.code()}"
                            )
                        val salesDetailResponse = apiService.createSalesDetails(detail, tenant)
                        check(salesDetailResponse.isSuccessful) {
                            "Sales detail could not be saved for item ${detail.menu_item_id}"
                        }
                        val totalItemQty = detail.qty + (unit.conversion * detail.box)
                        val itemStockResponse =
                            apiService.updateStockMinus(detail.menu_item_id, totalItemQty, tenant)
                        check(itemStockResponse.isSuccessful) {
                            "Item stock could not be updated for item ${detail.menu_item_id}"
                        }
                        if (isBatchEnabled && detail.batch_id.isNotBlank()) {
                            val batchResponse =
                                apiService.getBatchByBatchNumber(detail.batch_id, tenant)
                            check(batchResponse.isSuccessful) {
                                "Batch ${detail.batch_id} could not be loaded"
                            }
                            val batch = batchResponse.body()
                                ?: throw IllegalStateException(
                                    "Batch ${detail.batch_id} returned an empty response body"
                                )
                            val newBatchQty =
                                batch.stock_qty - (detail.qty + (unit.conversion * detail.box))
                            val batchStockResponse =
                                apiService.updateStockQtyByBatchNumber(
                                    detail.batch_id,
                                    newBatchQty,
                                    tenant
                                )
                            check(batchStockResponse.isSuccessful) {
                                "Batch stock could not be updated for ${detail.batch_id}"
                            }
                        }
                    }
                    val itemDetails = detailsToSave.map {
                        val unitResponse = apiService.getUnitById(it.unit_id, tenant)
                        val unit = unitResponse.body()
                            ?: throw IllegalStateException(
                                "Unit ${it.unit_id} could not be loaded. HTTP ${unitResponse.code()}"
                            )

                        TblItemDetailsRequest(
                            item_id = it.menu_item_id,
                            godown_id = sessionManager.getUser()?.godown?.godown_id ?: "",
                            party_member = transaction?.transactionGroup?.voucher_id ?: "",
                            party_id = ledger.ledgerId ?: "",
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            member = ledger.ledgerId ?: "",
                            member_id = transaction?.transactionGroup?.starting_no ?: "",
                            bag_per_amt = it.rate,
                            bag_in = 0.0,
                            bag_out = (it.qty + (unit.conversion * it.box)),
                            weight_in = 0.0,
                            weight_out = 0.0,
                            amount_in = it.total,
                            amount_out = 0.0,
                            transaction_id = transactionId
                        )
                    }
                    val itemDetailsResponse =
                        apiService.createBulkItemDetails(itemDetails, tenant)
                    check(itemDetailsResponse.isSuccessful) {
                        "Item movement details could not be saved for bill $salesMasterId"
                    }

                    if (productDetailsToSave.isNotEmpty()) {
                        val productDetailsResponse =
                            apiService.createBulkInvProductDetails(productDetailsToSave, tenant)
                        check(productDetailsResponse.isSuccessful) {
                            "Product movement details could not be saved for bill $salesMasterId"
                        }
                    }

                    val configuredLedgerDetails = mutableListOf<TblLedgerDetailIdRequest>()
                    try {
                        val transSettings = apiService.getInvTransactionSettingsByTransactionId(
                            transactionId,
                            tenant
                        )
                        val selectedSettingRows = _selectedTransactionSettingRows.value
                        fun normalizedTableName(value: String?): String =
                            value.orEmpty().trim().lowercase().filter(Char::isLetterOrDigit)
                        fun isCustomerTableName(value: String?): Boolean =
                            normalizedTableName(value) in setOf("customer", "customerid")
                        fun isExplicitUserReferenceTable(value: String?): Boolean =
                            isCustomerTableName(value) ||
                                normalizedTableName(value) == "empid"

                        val needsLedgerLookup = transSettings.any { setting ->
                            val row = setting.row
                            val tableName = normalizedTableName(setting.tableName)
                            val name = setting.name?.trim()?.lowercase().orEmpty()
                            row != null &&
                                row in selectedSettingRows &&
                                (tableName in setOf("ledgerid", "ledger") && name !in setOf("-", "cash"))
                        }
                        val settingLedgers = if (needsLedgerLookup) {
                            val response = apiService.findAllLedgerWithScheme(tenant)
                            if (response.isSuccessful) response.body().orEmpty() else emptyList()
                        } else {
                            emptyList()
                        }

                        fun findLedgerInTable(value: String?): InvLedgerMaster? {
                            val normalized = value?.trim().orEmpty()
                            if (normalized.isBlank()) return null
                            return settingLedgers.firstOrNull {
                                it.ledgerId?.equals(normalized, ignoreCase = true) == true ||
                                    it.ledgerName?.equals(normalized, ignoreCase = true) == true
                            }
                        }

                        val transDetailsRequests = transSettings.mapNotNull { setting ->
                            val settingRow = setting.row
                            val settingTableName = normalizedTableName(setting.tableName)
                            val explicitlySelectedReference =
                                settingRow
                                    ?.let { _transactionValues.value[it] }
                                    ?.takeIf { it.isNotBlank() }
                            val missingExplicitReference =
                                isExplicitUserReferenceTable(settingTableName) &&
                                    (
                                        settingRow.isNullOrBlank() ||
                                            settingRow !in selectedSettingRows ||
                                            explicitlySelectedReference == null
                                        )
                            if (missingExplicitReference) {
                                null
                            } else when (setting.name?.uppercase()) {
                                "SALES", "BILL" -> {
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = (totalAmount + currentExtraCharges).toString(),
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                "CGST" -> {
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = if (ledger.igstStatus == "YES") 0.0.toString() else (totalTaxAmount / 2).toString(),
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                "SGST" -> {
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = if (ledger.igstStatus == "YES") 0.0.toString() else (totalTaxAmount / 2).toString(),
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                "IGST" -> {
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = if (ledger.igstStatus == "YES") totalTaxAmount.toString() else 0.0.toString(),
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                "TAX","TAX SALES" -> {
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = totalTaxAmount.toString(),
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                "DISCOUNT PAID" -> {
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = overDiscount.toString(),
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                "BILL NO" ->{
                                    InvTransactionDetailsRequest(
                                        transactionId = transactionId,
                                        transactionDate = getCurrentDateModern(),
                                        member = transaction?.transactionGroup?.voucher_id ?: "",
                                        memberId = transaction?.transactionGroup?.starting_no ?: "",
                                        billNo = setting.row,
                                        name = setting.name,
                                        percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                        amount = salesMasterId,
                                        dataType = setting.dataType,
                                        locked = setting.locked,
                                        tableName = setting.tableName,
                                        accounts = setting.accounts,
                                        col_name = setting.col_name,
                                        isActive = true
                                    )
                                }

                                else -> {
                                    if (setting.row?.let { it in selectedSettingRows } == true) {
                                        val row = setting.row.orEmpty()
                                        val tableName = normalizedTableName(setting.tableName)
                                        val userSelectedValue =
                                            _transactionValues.value[row]
                                                ?.takeIf { it.isNotBlank() }
                                        val rawValue = if (
                                            isExplicitUserReferenceTable(tableName)
                                        ) {
                                            userSelectedValue ?: return@mapNotNull null
                                        } else {
                                            userSelectedValue
                                                ?: setting.defaultValue
                                                ?: if (tableName in setOf("ledgerid", "ledger")) {
                                                    setting.name.orEmpty()
                                                } else {
                                                    "0.0"
                                                }
                                        }
                                        val enteredValue = if (tableName in setOf("ledgerid", "ledger")) {
                                            findLedgerInTable(rawValue)?.ledgerId ?: rawValue
                                        } else {
                                            rawValue
                                        }
                                        val isPercentageSetting =
                                            setting.dataType?.trim()?.uppercase() in
                                                setOf("P", "PCT", "PERCENT", "PERCENTAGE")
                                        val storedAmount = when {
                                            isPercentageSetting -> {
                                                val percentage =
                                                    enteredValue.toDoubleOrNull() ?: 0.0
                                                (totalAmount * percentage / 100.0).toString()
                                            }
                                            else -> enteredValue
                                        }
                                        InvTransactionDetailsRequest(
                                            transactionId = transactionId,
                                            transactionDate = getCurrentDateModern(),
                                            member = transaction?.transactionGroup?.voucher_id ?: "",
                                            memberId = transaction?.transactionGroup?.starting_no ?: "",
                                            billNo = setting.row,
                                            name = setting.name,
                                            percentage = setting.percentage?.let { BigDecimal.valueOf(it) },
                                            amount = storedAmount,
                                            dataType = setting.dataType,
                                            locked = setting.locked,
                                            tableName = setting.tableName,
                                            accounts = setting.accounts,
                                            col_name = setting.col_name,
                                            isActive = true
                                        )
                                    } else {
                                        null
                                    }
                                }
                            }
                        }
                        if (transDetailsRequests.isNotEmpty()) {
                            val transactionDetailsResponse =
                                apiService.addAllInvTransactionDetailsRaw(
                                    transDetailsRequests,
                                    tenant
                                )
                            check(transactionDetailsResponse.isSuccessful) {
                                "Transaction details could not be saved for bill $salesMasterId"
                            }
                        }
                        transSettings.filter {
                            it.row?.let { row -> row in selectedSettingRows } == true
                        }.forEach { setting ->
                            val row = setting.row ?: return@forEach
                            val tableName = normalizedTableName(setting.tableName)
                            val explicitlySelectedValue = _transactionValues.value[row]
                                ?.takeIf { it.isNotBlank() }
                            val savedValue = transDetailsRequests
                                .firstOrNull { it.billNo == row }
                                ?.amount
                                ?: explicitlySelectedValue
                                ?: setting.defaultValue
                                ?: ""
                            when (tableName) {
                                "customer", "customerid" -> {
                                    val selectedCustomerValue =
                                        explicitlySelectedValue ?: return@forEach
                                    val customer = _customersValues.value.find {
                                        it.customer_id == selectedCustomerValue ||
                                            it.customer_name.equals(
                                                selectedCustomerValue,
                                                ignoreCase = true
                                            )
                                    }
                                        ?: throw IllegalStateException(
                                            "Select a valid customer for transaction setting ${setting.name.orEmpty()}"
                                        )
                                    val response = apiService.createCustomerDetails(
                                        CustomerDetails(
                                            customer_id = customer.customer_id,
                                            ledger_id = ledger.ledgerId ?: "",
                                            date = getCurrentDateModern(),
                                            member = transaction?.transactionGroup?.voucher_id ?: "",
                                            member_id = transaction?.transactionGroup?.starting_no ?: "",
                                            bill_no = "0",
                                            purpose = "Bill No $salesMasterId",
                                            amount_in = (totalAmount + totalTaxAmount).toBigDecimal(),
                                            amount_out = 0.toBigDecimal()
                                        ),
                                        tenant
                                    )
                                    check(response.isSuccessful) {
                                        "Customer details could not be saved for bill $salesMasterId"
                                    }
                                }
                                "empid" -> {
                                    val selectedEmployeeValue =
                                        explicitlySelectedValue ?: return@forEach
                                    val employee = _empValues.value.find {
                                        it.emp_id == selectedEmployeeValue ||
                                            it.emp_name.equals(
                                                selectedEmployeeValue,
                                                ignoreCase = true
                                            )
                                    }
                                        ?: throw IllegalStateException(
                                            "Select a valid employee for transaction setting ${setting.name.orEmpty()}"
                                        )
                                    val response = apiService.createEmpDetails(
                                        EmpDetails(
                                            emp_id = employee.emp_id,
                                            ledger_id = ledger.ledgerId ?: "",
                                            date = getCurrentDateModern(),
                                            member = transaction?.transactionGroup?.voucher_id ?: "",
                                            member_id = transaction?.transactionGroup?.starting_no ?: "",
                                            bill_no = "",
                                            purpose = "Bill No $salesMasterId",
                                            amount_in = (totalAmount + totalTaxAmount).toBigDecimal(),
                                            amount_out = 0.toBigDecimal()
                                        ),
                                        tenant
                                    )
                                    check(response.isSuccessful) {
                                        "Employee details could not be saved for bill $salesMasterId"
                                    }
                                }
                                "ledgerid" -> {
                                    val settingName = setting.name?.trim().orEmpty()
                                    val isDashOrCash = settingName.equals("-", ignoreCase = true) ||
                                        settingName.equals("cash", ignoreCase = true)

                                    val targetLedgerId = if (isDashOrCash) {
                                        ledger.ledgerId.orEmpty()
                                    } else {
                                        val matched = findLedgerInTable(settingName) ?: findLedgerInTable(savedValue)
                                        matched?.ledgerId.orEmpty()
                                    }

                                    val targetPartyId = if (isDashOrCash) {
                                        salesLedger.ledger_id
                                    } else {
                                        ledger.ledgerId ?: ""
                                    }

                                    if (targetLedgerId.isNotBlank()) {
                                        val amount = savedValue.toDoubleOrNull() ?: 0.0
                                        val isDebit = setting.accounts?.trim()?.uppercase().orEmpty() in
                                            setOf("D", "DEBIT")
                                        configuredLedgerDetails += TblLedgerDetailIdRequest(
                                            id = targetLedgerId,
                                            bill_no = salesMasterId,
                                            date = getCurrentDateModern(),
                                            time = getCurrentTimeModern(),
                                            party_member = transaction?.transactionGroup?.voucher_name
                                                ?: "",
                                            member = transaction?.transactionGroup?.voucher_id ?: "",
                                            member_id = transaction?.transactionGroup?.starting_no ?: "",
                                            purpose = setting.name ?: "BILL-$salesMasterId",
                                            amount_in = if (isDebit) 0.0 else amount,
                                            amount_out = if (isDebit) amount else 0.0,
                                            party_id = targetPartyId
                                        )
                                    }
                                }
                                "billnoid", "billnoid1" -> {
                                    val response = apiService.createBillNoId(
                                        TblBillnoid(
                                            billnoid = "${transaction?.transactionGroup?.voucher_id ?: ""}-${transaction?.transactionGroup?.starting_no ?: ""}-${getCurrentDateModern()}",
                                            billno= salesMasterId,
                                            ledger_id = ledger.ledgerId ?: "",
                                            bill_date = getCurrentDateModern(),
                                            member = transaction?.transactionGroup?.voucher_id ?: "",
                                            member_id = salesMasterId,
                                            due_days= 0,
                                            amount= (totalAmount + totalTaxAmount),
                                            due_amount=(totalAmount + totalTaxAmount)
                                        ),
                                        tenant
                                    )
                                    check(response.isSuccessful) {
                                        "Bill number details could not be saved for bill $salesMasterId"
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        throw IllegalStateException(
                            "Transaction settings could not be saved for bill $salesMasterId: ${e.message}",
                            e
                        )
                    }

                    val currentOutstanding = ledger.outstanding.toSafeDouble()
                    val newBalance = currentOutstanding + totalNetAmount
                    apiService.updateLedgerBalance(
                        id = ledger.ledgerId ?: "",
                        request = TblInvLedgerBalance(
                            ledger_id = ledger.ledgerId ?: "",
                            balance = newBalance
                        ),
                        tenantId = tenant
                    )
                    val gst = detailsToSave.groupBy { it.tax_id }
                    gst.forEach { (gstId, gstDetails) ->
                        val taxSplits = apiService.getTaxById(gstId, tenant)
                        val cgstPer = taxSplits.cgst_per
                        val sgstPer = taxSplits.sgst_per
                        val igstPer = taxSplits.igst_per
                        val totalTaxPer = taxSplits.tax_per
                        val gstDetailsResponse = apiService.createGstDetails(
                            GstDetails(
                                gst_id = gstId,
                                gst_type_id = salesMasterId,
                                ledger_id = ledger.ledgerId?:"",
                                date = getCurrentDateModern(),
                                member = transaction?.transactionGroup?.voucher_id ?: "",
                                member_id = transaction?.transactionGroup?.starting_no ?: "",
                                bill_no = transaction?.transactionGroup?.starting_no ?: "",
                                amount = gstDetails.sumOf { it.amount }.toBigDecimal(),
                                cgst_per = cgstPer.toBigDecimal(),
                                cgst_amount = gstDetails.sumOf { it.cgst_amt }.toBigDecimal(),
                                sgst_per = sgstPer.toBigDecimal(),
                                sgst_amount = gstDetails.sumOf { it.sgst_amt }.toBigDecimal(),
                                igst_per = igstPer.toBigDecimal(),
                                igst_amount = gstDetails.sumOf { it.igst_amt }.toBigDecimal(),
                                gst_per = totalTaxPer.toBigDecimal(),
                                gst_amount = gstDetails.sumOf { it.tax_amount }.toBigDecimal(),
                                narration = ""
                            ),
                            tenant
                        )
                        check(gstDetailsResponse.isSuccessful) {
                            "GST details could not be saved for bill $salesMasterId"
                        }
                    }
                      Log.d("transledger","$configuredLedgerDetails")
                    val ledgerDetails = buildList {

                        // Configured transaction setting ledger details
                        addAll(configuredLedgerDetails)

                        // Sales ledger
                        add(
                            TblLedgerDetailIdRequest(
                                id = salesLedger.ledger_id,
                                bill_no = salesMasterId,
                                date = getCurrentDateModern(),
                                time = getCurrentTimeModern(),
                                party_member = transaction?.transactionGroup?.voucher_name ?: "",
                                member = transaction?.transactionGroup?.voucher_id ?: "",
                                member_id = transaction?.transactionGroup?.starting_no ?: "",
                                purpose = "",
                                amount_in = totalAmount,
                                amount_out = 0.0,
                                party_id = ledger.ledgerId ?: ""
                            )
                        )

                        // Tax ledger(s)
                        if (ledger.igstStatus == "NO") {

                            add(
                                TblLedgerDetailIdRequest(
                                    id = cgstLedger.ledger_id,
                                    bill_no = salesMasterId,
                                    date = getCurrentDateModern(),
                                    time = getCurrentTimeModern(),
                                    party_member = transaction?.transactionGroup?.voucher_name ?: "",
                                    member = transaction?.transactionGroup?.voucher_id ?: "",
                                    member_id = transaction?.transactionGroup?.starting_no ?: "",
                                    purpose = "",
                                    amount_in = totalTaxAmount / 2,
                                    amount_out = 0.0,
                                    party_id = ledger.ledgerId ?: ""
                                )
                            )

                            add(
                                TblLedgerDetailIdRequest(
                                    id = sgstLedger.ledger_id,
                                    bill_no = salesMasterId,
                                    date = getCurrentDateModern(),
                                    time = getCurrentTimeModern(),
                                    party_member = transaction?.transactionGroup?.voucher_name ?: "",
                                    member = transaction?.transactionGroup?.voucher_id ?: "",
                                    member_id = transaction?.transactionGroup?.starting_no ?: "",
                                    purpose = "",
                                    amount_in = totalTaxAmount / 2,
                                    amount_out = 0.0,
                                    party_id = ledger.ledgerId ?: ""
                                )
                            )

                        } else {

                            add(
                                TblLedgerDetailIdRequest(
                                    id = igstLedger.ledger_id,
                                    bill_no = salesMasterId,
                                    date = getCurrentDateModern(),
                                    time = getCurrentTimeModern(),
                                    party_member = transaction?.transactionGroup?.voucher_name ?: "",
                                    member = transaction?.transactionGroup?.voucher_id ?: "",
                                    member_id = transaction?.transactionGroup?.starting_no ?: "",
                                    purpose = "",
                                    amount_in = totalTaxAmount,
                                    amount_out = 0.0,
                                    party_id = ledger.ledgerId ?: ""
                                )
                            )
                        }
                        add(
                            TblLedgerDetailIdRequest(
                                id = ledger.ledgerId ?: "",
                                bill_no = salesMasterId,
                                date = getCurrentDateModern(),
                                time = getCurrentTimeModern(),
                                party_member = transaction?.transactionGroup?.voucher_name ?: "",
                                member = transaction?.transactionGroup?.voucher_id ?: "",
                                member_id = transaction?.transactionGroup?.starting_no ?: "",
                                purpose = "",
                                amount_in = 0.0,
                                amount_out = totalNetAmount,
                                party_id = salesLedger.ledger_id
                            )
                        )
                        }
                    val ledgerDetailsResponse =
                        apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                    check(ledgerDetailsResponse.isSuccessful) {
                        "Ledger details could not be saved for bill $salesMasterId"
                    }

                    val auditingResponse = apiService.createAuditing(
                        TblAuditingRequest(
                            id = ledger.ledgerId ?: "",
                            modify_date = getCurrentDateModern(),
                            modify_time = getCurrentTimeModern(),
                            groups = "NEW",
                            counter_id = counterId,
                            user_id = staffId,
                            created_date = getCurrentDateModern(),
                            member = transaction?.transactionGroup?.voucher_id ?: "",
                            member_id = transaction?.transactionGroup?.starting_no ?: "",
                            narration = "BILL-${salesMasterId}",
                            credit = totalNetAmount,
                            debit = 0.0
                        ),
                        tenant
                    )
                    check(auditingResponse.isSuccessful) {
                        "Audit details could not be saved for bill $salesMasterId"
                    }
                    val voucherDetailsResponse = apiService.createVoucherDetails(
                        TblVoucherDetailsRequest(
                            voucher_primary = transaction?.transactionGroup?.voucher_id ?: "",
                            voucher_date = getCurrentDateModern(),
                            voucher_time = getCurrentTimeModern(),
                            id = ledger.ledgerId ?: "",
                            godown_id = sessionManager.getUser()?.godown?.godown_id ?: "",
                            counter_id = counterId,
                            user_id = staffId,
                            member = transaction?.transactionGroup?.voucher_id ?: "",
                            member_id = transaction?.transactionGroup?.starting_no ?: "",
                            narration = "BILL-$salesMasterId",
                            debit = 0.0,
                            credit = totalNetAmount
                        ),
                        tenant
                    )
                    check(voucherDetailsResponse.isSuccessful) {
                        "Voucher details could not be saved for bill $salesMasterId"
                    }

                    if (sessionManager.getInventorySetting()?.vehicle == true) {
                        val vehicleDetailsResponse = apiService.createVehicleDetails(
                            VehicleDetailsRequest(
                                vehicle_id = "",
                                ledger_id = masterRequest.ledger_id,
                                trans_date = getCurrentDateModern(),
                                member_name = transaction?.transactionGroup?.voucher_id ?: "",
                                member_id = transaction?.transactionGroup?.starting_no ?: "",
                                bill_no = salesMasterId,
                                purpose = "BILL-$salesMasterId",
                                amount_in = totalNetAmount,
                                amount_out = 0.0,
                                is_active = true
                            ),
                            tenant
                        )
                        check(vehicleDetailsResponse.isSuccessful) {
                            "Vehicle details could not be saved for bill $salesMasterId"
                        }
                    }
                } else {
                    throw IllegalStateException(
                        "Sales master could not be saved for bill $salesMasterId (HTTP ${masterResponse.code()})"
                    )
                }
                saveSucceeded = true
            } catch (e: Exception) {
                failureMessage = e.message ?: failureMessage
                _uiState.value = UiState.Error(failureMessage)
            }
            if (saveSucceeded) onSuccess() else onFailure(failureMessage)
        }
    }
}

data class SalesOrderItem(
    val item: InvItemMaster,
    val boxQty: Double,
    val unitQty: Double,
    val rate: Double,
    val totalQty: Double,
    val mrp: Double,
    val amount: Double,
    val discount: Double = 0.0,
    val batchId: String = "",
    val productEntries: List<ProductEntry> = emptyList()
)

data class GstResult(
    val basePrice: Double,
    val gstAmount: Double,
    val totalPrice: Double,
    val cgst: Double,
    val sgst: Double
)

fun calculateGst(
    amount: Double,
    gstRate: Double,
    isInclusive: Boolean,
    sgst: Double,
    cgst: Double
): GstResult {
    return if (isInclusive) {
        val basePrice = amount / (1 + gstRate / 100)
        val gstAmount = basePrice * gstRate / 100
        val cgstAmount = basePrice * cgst / 100
        val sgstAmount = basePrice * sgst / 100
        val totalPrice = basePrice + gstAmount
        GstResult(basePrice, gstAmount, totalPrice, cgstAmount, sgstAmount)
    } else {
        val gstAmount = amount * gstRate / 100
        val cgstAmount = amount * cgst / 100
        val sgstAmount = amount * sgst / 100
        val totalPrice = amount + gstAmount
        GstResult(amount, gstAmount, totalPrice, cgstAmount, sgstAmount)
    }
}