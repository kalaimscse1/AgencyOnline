package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvProductDetailsResponse
import com.resb.agencyonline.model.InvProductMasterResponse
import com.resb.agencyonline.model.ProductReportResponse
import com.resb.agencyonline.model.ProductReportResponseWithDate
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductReportViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    // ── Product Stock ──────────────────────────────────────────────────────────
    sealed class StockUiState {
        object Idle : StockUiState()
        object Loading : StockUiState()
        data class Success(val data: List<ProductReportResponse>) : StockUiState()
        data class Error(val message: String) : StockUiState()
    }

    // ── Product Inwards / Outwards (shared structure) ──────────────────────────
    sealed class DateRangeUiState {
        object Idle : DateRangeUiState()
        object Loading : DateRangeUiState()
        data class Success(val data: List<ProductReportResponseWithDate>) : DateRangeUiState()
        data class Error(val message: String) : DateRangeUiState()
    }

    // ── Product Details ────────────────────────────────────────────────────────
    sealed class DetailsUiState {
        object Idle : DetailsUiState()
        object Loading : DetailsUiState()
        data class Success(val data: List<InvProductDetailsResponse>) : DetailsUiState()
        data class Error(val message: String) : DetailsUiState()
    }

    private val _stockState = MutableStateFlow<StockUiState>(StockUiState.Idle)
    val stockState: StateFlow<StockUiState> = _stockState.asStateFlow()

    private val _inwardsState = MutableStateFlow<DateRangeUiState>(DateRangeUiState.Idle)
    val inwardsState: StateFlow<DateRangeUiState> = _inwardsState.asStateFlow()

    private val _outwardsState = MutableStateFlow<DateRangeUiState>(DateRangeUiState.Idle)
    val outwardsState: StateFlow<DateRangeUiState> = _outwardsState.asStateFlow()

    private val _detailsState = MutableStateFlow<DetailsUiState>(DetailsUiState.Idle)
    val detailsState: StateFlow<DetailsUiState> = _detailsState.asStateFlow()

    // ── Loaders ────────────────────────────────────────────────────────────────

    fun loadProductStock() {
        viewModelScope.launch {
            _stockState.value = StockUiState.Loading
            try {
                val response = apiService.getProductReport(sessionManager.getCompanyCode()?:"")
                if (response.isSuccessful && response.body() != null) {
                    _stockState.value = StockUiState.Success(response.body()!!)
                } else {
                    _stockState.value = StockUiState.Error("Failed to load product stock")
                }
            } catch (e: Exception) {
                _stockState.value = StockUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadProductInwards(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _inwardsState.value = DateRangeUiState.Loading
            try {
                val response = apiService.getProductReportByDate(fromDate, toDate,sessionManager.getCompanyCode()?:"")
                if (response.isSuccessful && response.body() != null) {
                    _inwardsState.value = DateRangeUiState.Success(response.body()!!)
                } else {
                    _inwardsState.value = DateRangeUiState.Error("Failed to load product inwards")
                }
            } catch (e: Exception) {
                _inwardsState.value = DateRangeUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadProductOutwards(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _outwardsState.value = DateRangeUiState.Loading
            try {
                val response = apiService.getProductReportByDateRangeSales(fromDate, toDate,sessionManager.getCompanyCode()?:"")
                if (response.isSuccessful && response.body() != null) {
                    _outwardsState.value = DateRangeUiState.Success(response.body()!!)
                } else {
                    _outwardsState.value = DateRangeUiState.Error("Failed to load product outwards")
                }
            } catch (e: Exception) {
                _outwardsState.value = DateRangeUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadProductDetails(productNo: String) {
        viewModelScope.launch {
            _detailsState.value = DetailsUiState.Loading
            try {
                val response = apiService.getInvProductMasterByProductNo(productNo,sessionManager.getCompanyCode()?:"")
                if (response.isSuccessful && response.body() != null) {
                    _detailsState.value = DetailsUiState.Success(response.body()!!)
                } else {
                    _detailsState.value = DetailsUiState.Error("No product found for this number")
                }
            } catch (e: Exception) {
                _detailsState.value = DetailsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
