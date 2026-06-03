package com.resb.agencyonline.ui.viewModel.order

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.bill.BillRepository
import com.resb.agencyonline.ui.repository.order.OrderRepository
import com.resb.agencyonline.util.getCurrentDateModern
import com.resb.agencyonline.util.getCurrentTimeModern
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SaleOrderViewModel @Inject constructor(
    private val apiService: ApiService,
    val sessionManager: SessionManager,
    private val orderRepository: OrderRepository,
    private val billRepository: BillRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _generalSettings = MutableStateFlow<GeneralSettings?>(null)
    val generalSettings = _generalSettings.asStateFlow()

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

    fun loadDetails() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val companyCode = sessionManager.getCompanyCode() ?: ""
                val items = apiService.getActiveSchemesByItem(companyCode).body() ?: emptyList()
                val ledgers = apiService.findAllLedgerWithScheme(companyCode).body() ?: emptyList()

                val settingsResponse = apiService.getGeneralSettings(companyCode)
                if (settingsResponse.isSuccessful) {
                    _generalSettings.value = settingsResponse.body()?.firstOrNull()
                }

                _uiState.value = UiState.Success(items, ledgers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun saveNewSalesReceipt(ledger: InvLedgerMaster, items: List<SalesOrderItem>, overDiscount: Double) {
        viewModelScope.launch {
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val staffId = sessionManager.getUser()?.staff_id ?: 0L
                val counterId = sessionManager.getUser()?.counter_id ?: 0L
                val isTaxIncluded = _generalSettings.value?.is_tax_included ?: false

                val voucher = apiService.getVoucherByCounterId(
                    sessionManager.getUser()?.counter_id!!,
                    tenant,
                    "BILL"
                ).body()
                // 1. Get a unique Sales Master ID
                val orderNoMap = apiService.getOrderNo(tenant, counterId, "BILL")
                val salesMasterId = orderNoMap["order_master_id"] ?: "S-${System.currentTimeMillis()}"

                var totalTaxAmount = 0.0
                var totalAmount = 0.0
                var totalBox = 0.0
                var totalQtyCount = 0.0
                val detailsToSave = mutableListOf<SalesDetailsRequest>()

                // 2. Prepare detail requests with all fields
                for (salesItem in items) {
                    val batches = apiService.getAllBatches(salesItem.item.itemId?.toLong()?:0,sessionManager.getCompanyCode()?:"").body()!!
                    val menuRes = apiService.getMenuItemById(salesItem.item.itemId?.toLong() ?: 0L, tenant)
                    if (menuRes.isSuccessful) {
                        val menu = menuRes.body()!!
                        
                        // Fetch tax split for CGST/SGST breakdown
                        val taxSplits = apiService.getTaxSplit(menu.tax_id, tenant)
                        val cgstPer = taxSplits.getOrNull(0)?.tax_split_percentage?.toDouble() ?: 0.0
                        val sgstPer = taxSplits.getOrNull(1)?.tax_split_percentage?.toDouble() ?: 0.0
                        val totalTaxPer = menu.tax_percentage.toDoubleOrNull() ?: 0.0
                        
                        val gstResult = calculateGst(
                            amount = salesItem.amount,
                            gstRate = totalTaxPer,
                            isInclusive = isTaxIncluded,
                            sgst = sgstPer,
                            cgst = cgstPer
                        )

                        val baseAmount = gstResult.basePrice
                        val taxAmount = gstResult.gstAmount
                        val finalAmount = gstResult.totalPrice
                        val cgstAmt = gstResult.cgst
                        val sgstAmt = gstResult.sgst

                        detailsToSave.add(SalesDetailsRequest(
                            sales_master_id = salesMasterId,
                            menu_item_id = salesItem.item.itemId?.toLong() ?: 0L,
                            unit_id = menu.unit_id,
                            qty = salesItem.unitQty.toDouble(),
                            box = salesItem.boxQty,
                            rate = salesItem.rate,
                            amount = baseAmount,
                            discount = salesItem.discount,
                            batch_id = batches.getOrNull(0)?.batch_number ?: "",
                            tax_id = menu.tax_id,
                            tax_amount = taxAmount,
                            cgst_per = if(ledger.igstStatus == "YES")0.00 else cgstPer,
                            cgst_amt = if(ledger.igstStatus == "YES")0.00 else cgstAmt,
                            sgst_per = if(ledger.igstStatus == "YES")0.00 else sgstPer,
                            sgst_amt = if(ledger.igstStatus == "YES")0.00 else sgstAmt,
                            igst_per = if(ledger.igstStatus == "YES")totalTaxPer else 0.00,
                            igst_amt = if(ledger.igstStatus == "YES") taxAmount else 0.00,
                            profit_per = 0.0,
                            profit_amt = 0.0,
                            total = finalAmount,
                            is_active = true,
                            free_qty = 0.0
                        ))
                        
                        totalTaxAmount += taxAmount
                        totalAmount += baseAmount
                        totalBox += salesItem.boxQty.toDouble()
                        totalQtyCount += salesItem.unitQty.toDouble()
                    }
                }

                // 3. Create Sales Master Request with all fields
                val masterRequest = SalesMasterRequest(
                    sales_master_id = salesMasterId,
                    sales_date = getCurrentDateModern(),
                    sales_time = getCurrentTimeModern(),
                    ledger_id = ledger.ledgerId?.toLong() ?: 0L,
                    total_box = totalBox,
                    total_qty = totalQtyCount,
                    total_amount = totalAmount,
                    total_tax = totalTaxAmount,
                    discount = overDiscount,
                    net_amount = totalAmount + totalTaxAmount,
                    remarks = "",
                    godown_id = 1L,
                    is_active = true,
                    voucher_id = voucher?.voucher_id ?: 0L,
                    transaction_id = 25L
                )

                // 4. Save to API
                val masterResponse = apiService.createSalesMaster(masterRequest, tenant)
                if (masterResponse.isSuccessful) {
                    detailsToSave.forEach { detail ->
                        val unit = apiService.getUnitById(detail.unit_id.toInt(), tenant).body()!!
                        apiService.createSalesDetails(detail, tenant)
                        apiService.updateStockMinus(detail.menu_item_id,
                            detail.qty, tenant)
                        val batch  = apiService.getBatchByBatchNumber(detail.batch_id,tenant).body()!!
                        val qty = batch.stock_qty - (detail.qty + (unit.conversion * detail.box))
                        apiService.updateStockQtyByBatchNumber(detail.batch_id,qty,tenant)
                    }
                    val itemDetails = detailsToSave.map {
                        val unit = apiService.getUnitById(it.unit_id.toInt(), tenant).body()!!

                        TblItemDetailsRequest(
                            item_id = it.menu_item_id,
                            godown_id = 1, // Default godown
                            party_member = "${voucher?.voucher_id ?: 0L}",
                            party_id = "5",
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            member =ledger.ledgerId.toString(),
                            member_id = salesMasterId,
                            bag_per_amt = 0.0,
                            bag_in = 0.0,
                            bag_out = (it.qty + (unit.conversion * it.box)),
                            weight_in = 0.0,
                            weight_out = 0.0,
                            amount_in = it.total,
                            amount_out = 0.0
                        )
                    }
                    apiService.createBulkItemDetails(itemDetails, tenant)
                    // 5. Update Ledger Opening Balance
                    val balance = ledger.outstanding?.toDouble() ?: (0.0 + masterRequest.net_amount)
                    apiService.updateLedgerBalance(
                        id = ledger.ledgerId?.toLong() ?: 0L,
                        request = TblInvLedgerBalance(
                            ledger_id = ledger.ledgerId?.toLong() ?: 0L,
                            balance = balance
                        ),
                        tenantId = tenant
                    )

                    val ledgerDetails = listOf(
                        TblLedgerDetailIdRequest(
                            id = 5,
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = voucher?.voucher_name ?: "",
                            member = voucher?.voucher_id.toString(),
                            member_id = salesMasterId,
                            purpose = "",
                            amount_in = totalAmount + totalTaxAmount,
                            amount_out = 0.0,
                            party_id = ledger.ledgerId?.toLong() ?: 0L
                        ),
                        TblLedgerDetailIdRequest(
                            id = ledger.ledgerId?.toLong() ?: 0L,
                            bill_no = salesMasterId,
                            date = getCurrentDateModern(),
                            time = getCurrentTimeModern(),
                            party_member = voucher?.voucher_name ?: "",
                            member = voucher?.voucher_id.toString(),
                            member_id = salesMasterId,
                            purpose = "",
                            amount_in = 0.0,
                            amount_out = totalAmount +totalTaxAmount,
                            party_id = 5
                        )
                    )
                    apiService.insertSingleLedgerDetails(ledgerDetails, tenant)
                    apiService.createAuditing(
                        TblAuditingRequest(
                            id = 5,
                            modify_date = getCurrentDateModern(),
                            modify_time = getCurrentTimeModern(),
                            groups = "NEW",
                            counter_id = sessionManager.getUser()?.counter_id ?: 0,
                            user_id = sessionManager.getUser()?.staff_id ?: 0,
                            created_date = getCurrentDateModern(),
                            member = "${voucher?.voucher_id ?: 0L}",
                            member_id = salesMasterId,
                            narration = "BILL-${salesMasterId}",
                            credit = totalAmount + totalTaxAmount,
                            debit = 0.0
                        ),
                        sessionManager.getCompanyCode() ?: ""
                    )
                }
            } catch (e: Exception) {
                // Log error
            }
        }
    }
}

data class SalesOrderItem(
    val item: InvItemMaster,
    val boxQty: Int,
    val unitQty: Int,
    val rate: Double,
    val totalQty: Int,
    val mrp: Double,
    val amount: Double,
    val discount: Double = 0.0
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
