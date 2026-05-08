package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.SalesMasterResponse
import com.resb.agencyonline.ui.repository.order.SalesReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SalesReportViewModel @Inject constructor(
    private val repository: SalesReportRepository
) : ViewModel() {

    sealed class SalesReportUiState {
        object Loading : SalesReportUiState()
        data class Success(val sales: List<SalesMasterResponse>) : SalesReportUiState()
        data class Error(val message: String) : SalesReportUiState()
    }

    private val _uiState = MutableStateFlow<SalesReportUiState>(SalesReportUiState.Loading)
    val uiState: StateFlow<SalesReportUiState> = _uiState.asStateFlow()

    init {
        loadReport()
    }

    fun loadReport() {
        viewModelScope.launch {
            _uiState.value = SalesReportUiState.Loading
            try {
                val response = repository.getAllSalesMasters()
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = SalesReportUiState.Success(response.body()!!)
                } else {
                    _uiState.value = SalesReportUiState.Error("Failed to load sales report")
                }
            } catch (e: Exception) {
                _uiState.value = SalesReportUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
