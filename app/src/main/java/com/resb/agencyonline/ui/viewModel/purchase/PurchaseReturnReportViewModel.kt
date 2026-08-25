package com.resb.agencyonline.ui.viewModel.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.RestaurantProfile
import com.resb.agencyonline.model.TblPurchaseReturnMasterResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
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
class PurchaseReturnReportViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(val returns: List<TblPurchaseReturnMasterResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        val today = LocalDate.now().format(formatter)
        loadReport(today, today)
    }

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getAllPurchaseReturnMasters(tenant)
                val companyProfile = company.getRestaurantProfile()
                _companyProfile.value = companyProfile
                if (response.isSuccessful && response.body() != null) {
                    val filtered = response.body()!!.filter { it.purchase_return_date >= fromDate && it.purchase_return_date <= toDate }
                    _uiState.value = UiState.Success(filtered)
                } else {
                    _uiState.value = UiState.Error("Failed to load purchase return report")
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
