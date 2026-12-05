package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.CustomerGroup
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomerGroupSettingsViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val customerGroups: List<CustomerGroup>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun loadCustomerGroups() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val tenantId = sessionManager.getCompanyCode() ?: ""
                val response = apiService.getAllCustomerGroups(tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to load customer groups")
                }
                val customerGroup = response.body().orEmpty()
                _uiState.value = UiState.Success(customerGroup.sortedBy { it.group_name })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unable to load customer groups")
            }
        }
    }

    fun addCustomerGroup(group: CustomerGroup) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode() ?: ""
                val nextCode = apiService.getNextCustomerCode(sessionManager.getCompanyCode()?:"").body()?.get("nextCode")
                val response = apiService.createCustomerGroup(group.copy(customer_group_id = nextCode ?:""), tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to save customer group")
                }
                _successMessage.value = "Customer group added successfully"
                loadCustomerGroups()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to save customer group"
            }
        }
    }

    fun updateCustomerGroup(group: CustomerGroup) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode() ?: ""
                val response = apiService.updateCustomerGroup(
                    group.customer_group_id,
                    group,
                    tenantId
                )
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to modify customer group")
                }
                _successMessage.value = "Customer group modified successfully"
                loadCustomerGroups()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to modified customer group"
            }
        }
    }

    fun deleteCustomerGroup(id: String) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode() ?: ""
                val response = apiService.deleteCustomerGroup(id, tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to delete customer group")
                }
                _successMessage.value = "Customer group deleted successfully"
                loadCustomerGroups()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to delete customer group"
            }
        }
    }

    suspend fun getNextCustomerGroupCode(): String {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        val response = apiService.getNextCustomerGroupCode(tenantId)
        if (response.isSuccessful) {
            return response.body()?.get("nextCode") ?: ""
        }
        throw IllegalStateException("Failed to get next customer group code")
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}