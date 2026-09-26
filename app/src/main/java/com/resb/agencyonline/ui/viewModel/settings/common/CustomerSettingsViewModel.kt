package com.resb.agencyonline.ui.viewModel.settings.common


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.repository.settings.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomerSettingsViewModel @Inject constructor(
    private val customerRepository: CustomerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _customers = MutableStateFlow<List<TblCustomer>>(emptyList())
    val customers: StateFlow<List<TblCustomer>> = _customers.asStateFlow()

    private val _customerGroups = MutableStateFlow<List<CustomerGroup>>(emptyList())
    val customerGroups: StateFlow<List<CustomerGroup>> = _customerGroups.asStateFlow()

    private val _additionalInfos = MutableStateFlow<List<TblCustomerInfoResponse>>(emptyList())
    val additionalInfos: StateFlow<List<TblCustomerInfoResponse>> = _additionalInfos.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val customers: List<TblCustomer>) : UiState()
        data class Error(val message: String) : UiState()
    }

    init {
        loadCustomers()
        loadCustomerGroups()
    }

    fun loadCustomers() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val customers = customerRepository.getAllCustomers()
                _customers.value = customers
                _uiState.value = UiState.Success(customers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadCustomerGroups() {
        viewModelScope.launch {
            try {
                _customerGroups.value = customerRepository.getAllCustomerGroups()
            } catch (_: Exception) {
                // Customer loading should remain usable even if group lookup fails.
                _customerGroups.value = emptyList()
            }
        }
    }

    suspend fun getNextCustomerCode(): String {
        return customerRepository.getNextCustomerCode()
    }

    fun selectCustomer(customer: TblCustomer) {
        viewModelScope.launch {
            try {
                _additionalInfos.value = customerRepository.getCustomerInfosByCustomerId(customer.customer_id)
            } catch (e: Exception) {
                _additionalInfos.value = emptyList()
            }
        }
    }

    fun clearAdditionalInfos() {
        _additionalInfos.value = emptyList()
    }

    fun saveCustomer(customer: TblCustomer, additionalInfos: List<TblCustomerInfoRequest>) {
        viewModelScope.launch {
            try {
                    customerRepository.insertCustomer(customer)
                loadCustomers()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to save customer")
            }
        }
    }

    fun updateCustomer(customer: TblCustomer) {
        viewModelScope.launch {
            try {

                    customerRepository.updateCustomer(customer)

                loadCustomers()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to save customer")
            }
        }
    }

    fun deleteCustomer(id: String) {
        viewModelScope.launch {
            try {
                customerRepository.deleteCustomer(id)
                loadCustomers()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to delete customer")
            }
        }
    }
}
