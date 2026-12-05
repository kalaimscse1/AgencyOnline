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

    // Separate state for all items and filtered items
    private val _customers = MutableStateFlow<List<TblCustomer>>(emptyList())
    val customers: StateFlow<List<TblCustomer>> = _customers.asStateFlow()

    private val _filteredCustomers = MutableStateFlow<List<TblCustomer>>(emptyList())
    val filteredCustomers: StateFlow<List<TblCustomer>> = _filteredCustomers.asStateFlow()

    private val _customerGroups = MutableStateFlow<List<CustomerGroup>>(emptyList())
    val customerGroups: StateFlow<List<CustomerGroup>> = _customerGroups.asStateFlow()

    private val _additionalInfos = MutableStateFlow<List<TblCustomerInfoResponse>>(emptyList())
    val additionalInfos: StateFlow<List<TblCustomerInfoResponse>> = _additionalInfos.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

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
                val customers = customerRepository.getAllCustomers().sortedBy { it.customer_name }
                _customers.value = customers
                _filteredCustomers.value = customers
                _uiState.value = UiState.Success(customers)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchCustomers(query: String) {
        val allItems = _customers.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.customer_name.contains(query, ignoreCase = true)
                        || it.customer_id.contains(query, ignoreCase = true)
                        || it.contact_no.contains(query, ignoreCase = true)
            }
        }
        _filteredCustomers.value = filtered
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
                // Check if customer already exists by contact number
                val checkResponse = customerRepository.checkCustomerExists(customer.contact_no ?: "")
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = customerRepository.getNextCustomerCode()
                    customerRepository.insertCustomer(customer.copy(customer_id = nextCode))
                    _successMessage.value = "Customer added successfully"
                    loadCustomers()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Customer already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to save customer"
            }
        }
    }

    fun updateCustomer(customer: TblCustomer) {
        viewModelScope.launch {
            try {
                customerRepository.updateCustomer(customer)
                _successMessage.value = "Customer updated successfully"
                loadCustomers()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update customer"
            }
        }
    }

    fun deleteCustomer(id: String) {
        viewModelScope.launch {
            try {
                customerRepository.deleteCustomer(id)
                _successMessage.value = "Customer deleted successfully"
                loadCustomers()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete customer"
            }
        }
    }

    // Real-time check if customer exists by contact number
    suspend fun checkCustomerExists(contactNo: String): Boolean {
        try {
            val checkResponse = customerRepository.checkCustomerExists(contactNo)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
