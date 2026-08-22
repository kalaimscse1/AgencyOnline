package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvItemReport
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
class ItemwiseReportViewModel @Inject constructor(
    private val repository: SalesReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class ItemwiseReportUiState {
        object Loading : ItemwiseReportUiState()
        data class Success(val sales: List<InvItemReport>) : ItemwiseReportUiState()
        data class Error(val message: String) : ItemwiseReportUiState()
    }

    private val _uiState = MutableStateFlow<ItemwiseReportUiState>(ItemwiseReportUiState.Loading)
    val uiState: StateFlow<ItemwiseReportUiState> = _uiState.asStateFlow()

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
            _uiState.value = ItemwiseReportUiState.Loading
            try {
                val response = repository.getInvItemWiseReport(fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = ItemwiseReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = ItemwiseReportUiState.Error("Failed to load itemwise report")
                }
            } catch (e: Exception) {
                _uiState.value = ItemwiseReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
