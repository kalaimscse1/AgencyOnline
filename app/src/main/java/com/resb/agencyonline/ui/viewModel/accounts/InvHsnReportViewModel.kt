package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvHsnReport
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
class InvHsnReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class InvHsnReportUiState {
        object Loading : InvHsnReportUiState()
        data class Success(val report: List<InvHsnReport>) : InvHsnReportUiState()
        data class Error(val message: String) : InvHsnReportUiState()
    }

    private val _uiState = MutableStateFlow<InvHsnReportUiState>(InvHsnReportUiState.Loading)
    val uiState: StateFlow<InvHsnReportUiState> = _uiState.asStateFlow()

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
            _uiState.value = InvHsnReportUiState.Loading
            try {
                val response = repository.getInvHsnReport(fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = InvHsnReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = InvHsnReportUiState.Error("Failed to load HSN report")
                }
            } catch (e: Exception) {
                _uiState.value = InvHsnReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
