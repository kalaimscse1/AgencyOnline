package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvGstB2BResponse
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
class InvGstB2BReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class InvGstB2BReportUiState {
        object Loading : InvGstB2BReportUiState()
        data class Success(val report: List<InvGstB2BResponse>) : InvGstB2BReportUiState()
        data class Error(val message: String) : InvGstB2BReportUiState()
    }

    private val _uiState = MutableStateFlow<InvGstB2BReportUiState>(InvGstB2BReportUiState.Loading)
    val uiState: StateFlow<InvGstB2BReportUiState> = _uiState.asStateFlow()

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
            _uiState.value = InvGstB2BReportUiState.Loading
            try {
                // I need to add getInvGstB2BReport to SalesReportRepository first.
                // Wait, I missed adding it to the repository in the previous turn? 
                // Let me check SalesReportRepository.kt content.
                val response = repository.getInvGstB2BReport(fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = InvGstB2BReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = InvGstB2BReportUiState.Error("Failed to load B2B report")
                }
            } catch (e: Exception) {
                _uiState.value = InvGstB2BReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
