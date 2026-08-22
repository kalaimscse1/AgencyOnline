package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvReportGSTResponse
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
class InvGstReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class InvGstReportUiState {
        object Loading : InvGstReportUiState()
        data class Success(val report: List<InvReportGSTResponse>) : InvGstReportUiState()
        data class Error(val message: String) : InvGstReportUiState()
    }

    private val _uiState = MutableStateFlow<InvGstReportUiState>(InvGstReportUiState.Loading)
    val uiState: StateFlow<InvGstReportUiState> = _uiState.asStateFlow()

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
            _uiState.value = InvGstReportUiState.Loading
            try {
                val response = repository.getInvGSTReport(fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = InvGstReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = InvGstReportUiState.Error("Failed to load GST report")
                }
            } catch (e: Exception) {
                _uiState.value = InvGstReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
