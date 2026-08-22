package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvCategoryReport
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
class CategorywiseReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class CategorywiseReportUiState {
        object Loading : CategorywiseReportUiState()
        data class Success(val categories: List<InvCategoryReport>) : CategorywiseReportUiState()
        data class Error(val message: String) : CategorywiseReportUiState()
    }

    private val _uiState = MutableStateFlow<CategorywiseReportUiState>(CategorywiseReportUiState.Loading)
    val uiState: StateFlow<CategorywiseReportUiState> = _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        val today = LocalDate.now().format(formatter)
        val monthAgo = LocalDate.now().format(formatter)
        loadReport(monthAgo, today)
    }

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = CategorywiseReportUiState.Loading
            try {
                val response = repository.getInvCategoryWiseReport(fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = CategorywiseReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = CategorywiseReportUiState.Error("Failed to load categorywise report")
                }
            } catch (e: Exception) {
                _uiState.value = CategorywiseReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
