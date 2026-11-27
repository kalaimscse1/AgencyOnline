package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Tax
import com.resb.agencyonline.ui.repository.settings.TaxRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaxSettingsViewModel @Inject constructor(
    private val taxRepository: TaxRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val taxes: List<Tax>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadTaxes() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val taxes = taxRepository.getAllTaxes()
                _uiState.value = UiState.Success(taxes.filter { it.tax_name != "--" })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun getNextTaxCode(): String {
        return taxRepository.getNextTaxCode()
    }

    fun addTax(tax: Tax) {
        viewModelScope.launch {
            try {
                // Check if tax already exists
                val checkResponse: ApiResponse<Boolean> = taxRepository.checkTaxExists(tax.tax_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val currentTaxes = (_uiState.value as? UiState.Success)?.taxes ?: emptyList()
                    val maxId = currentTaxes.mapNotNull { it.tax_id.toLongOrNull() }.maxOrNull() ?: 0L
                    val nextId = (maxId + 1).toString()

                    val taxToInsert = if (tax.tax_id.isBlank() || tax.tax_id == "0") {
                        tax.copy(tax_id = nextId)
                    } else tax

                    val newTax = taxRepository.createTax(taxToInsert)
                    if (newTax != null) {
                        _successMessage.value = "Tax added successfully"
                        loadTaxes()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Tax already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add tax"
            }
        }
    }

    fun updateTax(tax: Tax) {
        viewModelScope.launch {
            try {
                // Check if tax already exists (excluding current)
                val checkResponse: ApiResponse<Boolean> = taxRepository.checkTaxExists(tax.tax_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with update
                    val updatedTax = taxRepository.updateTax(tax)
                    if (updatedTax != null) {
                        _successMessage.value = "Tax updated successfully"
                        loadTaxes()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Tax already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update tax"
            }
        }
    }

    fun deleteTax(id: String) {
        viewModelScope.launch {
            try {
                val success = taxRepository.deleteTax(id)
                if (success) {
                    _successMessage.value = "Tax deleted successfully"
                    loadTaxes()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete tax"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}