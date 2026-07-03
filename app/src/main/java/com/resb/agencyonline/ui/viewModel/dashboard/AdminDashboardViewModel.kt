package com.resb.agencyonline.ui.viewModel.dashboard

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.InvDashboardMetrics
import com.resb.agencyonline.model.PaymentModeData
import com.resb.agencyonline.model.WeeklySalesData
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val pieColors = listOf(
    Color(0xFF4CAF50),
    Color(0xFF2196F3),
    Color(0xFFFF9800),
    Color(0xFF9C27B0),
    Color(0xFFE91E63),
    Color(0xFF00BCD4)
)

data class AdminDashboardState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val metrics: InvDashboardMetrics? = null,
    val payModeData: List<PaymentModeData> = emptyList(),
    val weeklySales: List<WeeklySalesData> = emptyList()
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(AdminDashboardState())
    val state: StateFlow<AdminDashboardState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = AdminDashboardState(isLoading = true)
            try {
                val tenant = sessionManager.getCompanyCode() ?: ""

                val metricsResponse = try {
                    apiService.getDashboardMetrics(tenant).body()
                } catch (_: Exception) { null }

                val payModeResponse = try {
                    apiService.getPayModeAmount(tenant).body() ?: emptyList()
                } catch (_: Exception) { emptyList() }

                val weeklySalesResponse = try {
                    apiService.getWeeklySales(tenant).body() ?: emptyList()
                } catch (_: Exception) { emptyList() }

                val payModeData = payModeResponse.mapIndexed { index, it ->
                    PaymentModeData(
                        paymentMode = it.paymentMode,
                        amount = it.amount,
                        color = if (it.color != 0L) Color(it.color) else pieColors[index % pieColors.size]
                    )
                }

                _state.value = AdminDashboardState(
                    isLoading = false,
                    metrics = metricsResponse,
                    payModeData = payModeData,
                    weeklySales = weeklySalesResponse
                )
            } catch (e: Exception) {
                _state.value = AdminDashboardState(isLoading = false, error = e.message ?: "Failed to load")
            }
        }
    }
}
