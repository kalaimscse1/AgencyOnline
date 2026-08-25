package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.RestaurantProfile
import com.resb.agencyonline.model.SalesMasterResponse
import com.resb.agencyonline.ui.repository.order.SalesReportRepository
import com.resb.agencyonline.ui.repository.settings.RestaurantProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class SalesReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class SalesReportUiState {
        object Loading : SalesReportUiState()
        data class Success(val sales: List<SalesMasterResponse>) : SalesReportUiState()
        data class Error(val message: String) : SalesReportUiState()
    }

    private val _uiState = MutableStateFlow<SalesReportUiState>(SalesReportUiState.Loading)
    val uiState: StateFlow<SalesReportUiState> = _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        val today = LocalDate.now().format(formatter)
        loadReport(today, today)
    }

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = SalesReportUiState.Loading
            try {
                val response = repository.getSalesDetailsByDateRange(fromDate, toDate)
                val companyProfile = company.getRestaurantProfile()
                _companyProfile.value = companyProfile
                
                // Note: SalesReportRepository.getSalesDetailsByDateRange returns List<SalesDetailsReportResponse>
                // but the existing UI expects List<SalesMasterResponse>. 
                // However, looking at SalesListScreen.kt, it uses SalesMasterResponse.
                // Let's check if apiService.getAllSalesMasters can be filtered or if there's a date-range master endpoint.
                // Based on ApiService.kt, there is no direct date-range endpoint for SalesMaster.
                // We'll fetch all and filter by date locally to avoid breaking existing code structures if a specific master-date-range API isn't available.
                
                val allMastersResponse = repository.getAllSalesMasters()
                if (allMastersResponse.isSuccessful && allMastersResponse.body() != null) {
                    val filtered = allMastersResponse.body()!!.filter { master ->
                        master.sales_date >= fromDate && master.sales_date <= toDate
                    }
                    _uiState.value = SalesReportUiState.Success(filtered)
                } else {
                    _uiState.value = SalesReportUiState.Error("Failed to load sales report")
                }
            } catch (e: Exception) {
                _uiState.value = SalesReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
