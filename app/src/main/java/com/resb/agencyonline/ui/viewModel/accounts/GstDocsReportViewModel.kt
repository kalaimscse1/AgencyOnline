package com.resb.agencyonline.ui.viewModel.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.GSTRDOCS
import com.resb.agencyonline.model.RestaurantProfile
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.settings.RestaurantProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GstDocsReportViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    sealed class GstDocsReportUiState {
        object Loading : GstDocsReportUiState()
        data class Success(val report: List<GSTRDOCS>) : GstDocsReportUiState()
        data class Error(val message: String) : GstDocsReportUiState()
    }

    private val _uiState = MutableStateFlow<GstDocsReportUiState>(GstDocsReportUiState.Loading)
    val uiState: StateFlow<GstDocsReportUiState> = _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()

    fun loadReport(fromDate: String, toDate: String) {
        viewModelScope.launch {
            _uiState.value = GstDocsReportUiState.Loading
            try {
                val tenantId = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getGstDocs(tenantId, fromDate, toDate)
                val company = company.getRestaurantProfile()
                _companyProfile.value = company
                if (response.isSuccessful) {
                    _uiState.value = GstDocsReportUiState.Success(response.body() ?: emptyList())
                } else {
                    _uiState.value = GstDocsReportUiState.Error("Failed to load report: ${response.message()}")
                }
            } catch (e: Exception) {
                _uiState.value = GstDocsReportUiState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
}
