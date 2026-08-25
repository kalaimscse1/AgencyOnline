package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvStaffSalesReportResponse
import com.resb.agencyonline.model.RestaurantProfile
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
class StaffSalesReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class StaffSalesReportUiState {
        object Loading : StaffSalesReportUiState()
        data class Success(val report: List<InvStaffSalesReportResponse>) : StaffSalesReportUiState()
        data class Error(val message: String) : StaffSalesReportUiState()
    }

    private val _uiState = MutableStateFlow<StaffSalesReportUiState>(StaffSalesReportUiState.Loading)
    val uiState: StateFlow<StaffSalesReportUiState> = _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        val today = LocalDate.now().format(formatter)
        loadReport(today, today)
    }

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = StaffSalesReportUiState.Loading
            try {
                val companyProfile = company.getRestaurantProfile()
                _companyProfile.value = companyProfile
                
                val response = repository.getStaffSalesReport(fromDate, toDate)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = StaffSalesReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = StaffSalesReportUiState.Error("Failed to load staff sales report")
                }
            } catch (e: Exception) {
                _uiState.value = StaffSalesReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
