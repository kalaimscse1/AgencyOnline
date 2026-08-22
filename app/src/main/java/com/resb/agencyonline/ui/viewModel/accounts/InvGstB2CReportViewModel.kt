package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvReportGstB2CResponse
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
class InvGstB2CReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class InvGstB2CReportUiState {
        object Loading : InvGstB2CReportUiState()
        data class Success(val report: List<InvReportGstB2CResponse>) : InvGstB2CReportUiState()
        data class Error(val message: String) : InvGstB2CReportUiState()
    }

    private val _uiState = MutableStateFlow<InvGstB2CReportUiState>(InvGstB2CReportUiState.Loading)
    val uiState: StateFlow<InvGstB2CReportUiState> = _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        val today = LocalDate.now().format(formatter)
        val monthAgo = LocalDate.now().minusDays(30).format(formatter)
        loadReport(monthAgo, today)
    }

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = InvGstB2CReportUiState.Loading
            try {
                val response = repository.getInvGstB2CReport(fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = InvGstB2CReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = InvGstB2CReportUiState.Error("Failed to load B2C report")
                }
            } catch (e: Exception) {
                _uiState.value = InvGstB2CReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
