package com.resb.agencyonline.ui.viewModel.order

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.bill.BillRepository
import com.resb.agencyonline.ui.repository.bill.PaymentMethod
import com.resb.agencyonline.ui.repository.order.OrderRepository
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

    fun saveNewSalesReceipt(ledger: InvLedgerMaster, items: List<SalesOrderItem>) {
        viewModelScope.launch {
            try {
                // 1. Map InvLedgerMaster to TblCustomer for the BillRepository

                val customer = billRepository.getCustomerByNo(ledger.phone?:"")
                // 2. Determine Order/Bill parameters
                val totalAmount = items.sumOf { it.amount }
                
                // 3. Place the Order first
                orderRepository.placeOrUpdateOrder(
                    tableId = 1L, // Using a default/dummy table ID for direct sales
                    itemsToPlace = items,
                    tableStatus = "TAKEAWAY"
                ).collect { orderResult ->
                    orderResult.onSuccess { orderResponse ->
                        // 4. Create the Bill once order is successful
                        val paymentMethod = PaymentMethod("1", "CASH")

                        billRepository.bill(
                            orderMasterId = orderResponse.order_master_id,
                            paymentMethod = paymentMethod,
                            receivedAmt = totalAmount,
                            customer = customer,
                            billNo = "--",
                            voucherType = "BILL",
                            total = totalAmount
                        ).collect { billResult ->
                            billResult.onSuccess {
                                // Successfully saved order and bill
                            }.onFailure { e ->
                                // Handle billing failure
                            }
                        }
                    }.onFailure { e ->
                        // Handle order placement failure
                    }
                }
            } catch (e: Exception) {
                // Handle generic execution error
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
    val amount: Double
)
