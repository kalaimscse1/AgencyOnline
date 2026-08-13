package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.SalesDetailsReportResponse
import com.resb.agencyonline.ui.repository.order.SalesReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DailySalesReportViewModel @Inject constructor(
    private val repository: SalesReportRepository
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(val sales: List<SalesDetailsReportResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val response = repository.getSalesDetailsByDateRange(fromDate, toDate)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = UiState.Success(response.body().orEmpty())
                } else {
                    _uiState.value = UiState.Error("Failed to load daily sales report")
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}