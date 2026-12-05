package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.EmpId
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EmpIdSettingsViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _empIds = MutableStateFlow<List<EmpId>>(emptyList())
    val empIds: StateFlow<List<EmpId>> = _empIds.asStateFlow()

    private val _filteredEmpIds = MutableStateFlow<List<EmpId>>(emptyList())
    val filteredEmpIds: StateFlow<List<EmpId>> = _filteredEmpIds.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val empIds: List<EmpId>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun loadEmpIds() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.getAllEmpIds(tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to load employee IDs")
                }
                val empIds = response.body().orEmpty()
                _empIds.value = empIds.sortedBy { it.emp_name }
                _filteredEmpIds.value = empIds.sortedBy { it.emp_name }
                _uiState.value = UiState.Success(empIds.sortedBy { it.emp_name })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unable to load employee IDs")
            }
        }
    }

    // Search functionality
    fun searchEmpIds(query: String) {
        val allItems = _empIds.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.emp_name.contains(query, ignoreCase = true)
                        || it.emp_id.contains(query, ignoreCase = true)
            }
        }
        _filteredEmpIds.value = filtered
    }

    fun addEmpId(empId: EmpId) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.createEmpId(empId, tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to save employee ID")
                }
                _successMessage.value = "Employee ID added successfully"
                loadEmpIds()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to save employee ID"
            }
        }
    }

    fun updateEmpId(empId: EmpId) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.updateEmpId(empId.emp_id, empId, tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to update employee ID")
                }
                _successMessage.value = "Employee ID updated successfully"
                loadEmpIds()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to update employee ID"
            }
        }
    }

    fun deleteEmpId(id: String) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.deleteEmpId(id, tenantId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("Unable to delete employee ID")
                }
                _successMessage.value = "Employee ID deleted successfully"
                loadEmpIds()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to delete employee ID"
            }
        }
    }

    suspend fun getNextEmpCode(): String {
        val tenantId = sessionManager.getCompanyCode().orEmpty()
        val response = apiService.getNextEmpCode(tenantId)
        if (response.isSuccessful) {
            return response.body()?.get("nextCode") ?: ""
        }
        throw IllegalStateException("Failed to get next employee code")
    }

    // Note: EmpId doesn't have a checkExists API in the repository, so this is a placeholder
    // The API would need to be added to ApiService and the backend
    suspend fun checkEmpIdNameExists(name: String): Boolean {
        // For now, return false (doesn't exist) - backend API would need to be implemented
        return false
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}