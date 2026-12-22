package com.resb.agencyonline.ui.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.DayAnalysisReportResponse
import com.resb.agencyonline.model.RestaurantProfile
import com.resb.agencyonline.ui.repository.DayAnalysisReportRepository
import com.resb.agencyonline.ui.repository.settings.RestaurantProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject



@HiltViewModel
class DayAnalysisReportViewModel @Inject constructor(
    private val repository: DayAnalysisReportRepository,
    private val company: RestaurantProfileRepository
) : ViewModel() {

    data class DayAnalysisUiState(
        val isLoading: Boolean = false,
        val report: DayAnalysisReportResponse? = null,
        val error: String? = null,
        val fromDate: String = "",
        val toDate: String = ""
    )
    private val _uiState = MutableStateFlow(DayAnalysisUiState())
    val uiState: StateFlow<DayAnalysisUiState> =
        _uiState.asStateFlow()

    private val _companyProfile = MutableStateFlow<RestaurantProfile?>(null)
    val companyProfile: StateFlow<RestaurantProfile?> = _companyProfile.asStateFlow()

    fun loadReport(
        fromDate: String,
        toDate: String
    ) {
        if (fromDate.isBlank() || toDate.isBlank()) {
            _uiState.value = _uiState.value.copy(
                error = "Please select both dates."
            )
            return
        }

        if (fromDate > toDate) {
            _uiState.value = _uiState.value.copy(
                error = "From date cannot be after To date."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null,
                fromDate = fromDate,
                toDate = toDate
            )

            try {
                val response = repository.getFullReport(
                    fromDate = fromDate,
                    toDate = toDate
                )
                val companyProfile = company.getRestaurantProfile()
                _companyProfile.value = companyProfile

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    report = response,
                    error = null
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                        ?: "Unable to load Day Analysis report."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(
            error = null
        )
    }
}
