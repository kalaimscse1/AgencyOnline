package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Role
import com.resb.agencyonline.ui.repository.settings.RoleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject



@HiltViewModel
class RoleSettingsViewModel @Inject constructor(
    private val roleRepository: RoleRepository
) : ViewModel() {

    sealed class RoleSettingsUiState {
        object Loading : RoleSettingsUiState()
        data class Success(val roles: List<Role>) : RoleSettingsUiState()
        data class Error(val message: String) : RoleSettingsUiState()
    }
    private val _uiState = MutableStateFlow<RoleSettingsUiState>(RoleSettingsUiState.Loading)
    val uiState: StateFlow<RoleSettingsUiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _roles = MutableStateFlow<List<Role>>(emptyList())
    val roles: StateFlow<List<Role>> = _roles.asStateFlow()

    private val _filteredRoles = MutableStateFlow<List<Role>>(emptyList())
    val filteredRoles: StateFlow<List<Role>> = _filteredRoles.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun loadRoles() {
        viewModelScope.launch {
            _uiState.value = RoleSettingsUiState.Loading
            try {
                val roles = roleRepository.getAllRoles()
                val filtered = roles.filter { it.role != "--" }.sortedBy { it.role }
                _roles.value = filtered
                _filteredRoles.value = filtered
                _uiState.value = RoleSettingsUiState.Success(filtered)
            } catch (e: Exception) {
                _uiState.value = RoleSettingsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchRoles(query: String) {
        val allItems = _roles.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.role.contains(query, ignoreCase = true)
                        || it.role_id.toString().contains(query, ignoreCase = true)
            }
        }
        _filteredRoles.value = filtered
    }

    suspend fun getNextRoleCode(): String {
        return roleRepository.getNextRoleCode()
    }

    fun addRole(role: Role) {
        viewModelScope.launch {
            try {
                // Check if role already exists
                val checkResponse: ApiResponse<Boolean> = roleRepository.checkRoleExists(role.role)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = roleRepository.getNextRoleCode()
                    val newRole = roleRepository.createRole(role.copy(role_id = nextCode))
                    if (newRole != null) {
                        _successMessage.value = "Role added successfully"
                        loadRoles()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Role already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add role"
            }
        }
    }

    fun updateRole(role: Role) {
        viewModelScope.launch {
            try {
                val updatedRole = roleRepository.updateRole(role)
                if (updatedRole != null) {
                    _successMessage.value = "Role updated successfully"
                    loadRoles()
                } else {
                    _errorMessage.value = "Failed to update role"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update role"
            }
        }
    }

    fun deleteRole(id: String) {
        viewModelScope.launch {
            try {
                val success = roleRepository.deleteRole(id)
                if (success) {
                    _successMessage.value = "Role deleted successfully"
                    loadRoles()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete role"
            }
        }
    }

    // Real-time check if role name exists
    suspend fun checkRoleNameExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = roleRepository.checkRoleExists(name)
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
