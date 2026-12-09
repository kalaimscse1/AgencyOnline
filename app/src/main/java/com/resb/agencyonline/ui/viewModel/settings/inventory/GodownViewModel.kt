package com.resb.agencyonline.ui.viewModel.settings.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.ui.repository.settings.inventory.GodownRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GodownViewModel @Inject constructor(
    private val godownRepository: GodownRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _godowns = MutableStateFlow<List<TblGodown>>(emptyList())
    val godowns: StateFlow<List<TblGodown>> = _godowns.asStateFlow()

    private val _filteredGodowns = MutableStateFlow<List<TblGodown>>(emptyList())
    val filteredGodowns: StateFlow<List<TblGodown>> = _filteredGodowns.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val godowns: List<TblGodown>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadGodowns() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val godowns = godownRepository.getAllGodowns()
                val filtered = godowns.sortedBy { it.godown_name }
                _godowns.value = filtered
                _filteredGodowns.value = filtered
                _uiState.value = UiState.Success(filtered)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchGodowns(query: String) {
        val allItems = _godowns.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.godown_name.contains(query, ignoreCase = true)
                        || it.full_name.contains(query, ignoreCase = true)
                        || it.tamil_text.contains(query, ignoreCase = true)
                        || it.godown_id.contains(query, ignoreCase = true)
            }
        }
        _filteredGodowns.value = filtered
    }

    suspend fun getNextGodownCode(): String {
        return godownRepository.getNextGodownCode()
    }

    suspend fun getMaxOrderByGodown(): Long {
        return godownRepository.getMaxOrderByGodown()
    }

    fun addGodown(godown: TblGodown) {
        viewModelScope.launch {
            try {
                // Check if godown already exists
                val checkResponse: ApiResponse<Boolean> = godownRepository.checkGodownExists(godown.godown_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = godownRepository.getNextGodownCode()
                    val maxOrder = godownRepository.getMaxOrderByGodown()
                    val newGodown = godownRepository.createGodown(godown.copy(godown_id = nextCode, order_by = maxOrder + 1))
                    if (newGodown != null) {
                        _successMessage.value = "Godown added successfully"
                        loadGodowns()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Godown already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add godown"
            }
        }
    }

    fun updateGodown(godown: TblGodown) {
        viewModelScope.launch {
            try {
                val updatedGodown = godownRepository.updateGodown(godown.godown_id, godown)
                if (updatedGodown != null) {
                    _successMessage.value = "Godown updated successfully"
                    loadGodowns()
                } else {
                    _errorMessage.value = "Failed to update godown"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update godown"
            }
        }
    }

    suspend fun deleteGodown(id: String): String {
        val res = godownRepository.deleteGodown(id)
        loadGodowns()
        return if (res.isSuccessful) {
            "Godown deleted successfully"
        } else {
            res.message()
        }
    }

    // Real-time check if godown name exists
    suspend fun checkGodownNameExists(name: String): Boolean {
        try {
            val checkResponse: ApiResponse<Boolean> = godownRepository.checkGodownExists(name)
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