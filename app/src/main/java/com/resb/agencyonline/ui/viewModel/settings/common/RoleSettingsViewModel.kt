package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Role
import com.resb.agencyonline.ui.repository.settings.RoleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoleSettingsUiState(
    val roles: List<Role> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RoleSettingsViewModel @Inject constructor(
    private val roleRepository: RoleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoleSettingsUiState())
    val uiState: StateFlow<RoleSettingsUiState> = _uiState

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage

    fun loadRoles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val roles = roleRepository.getAllRoles()
                _uiState.value = _uiState.value.copy(
                    roles = roles.filter { it.role != "--" },
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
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
                    val newRole = roleRepository.createRole(role)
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
                // Check if role already exists (excluding current)
                val checkResponse: ApiResponse<Boolean> = roleRepository.checkRoleExists(role.role)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with update
                    val updatedRole = roleRepository.updateRole(role)
                    if (updatedRole != null) {
                        _successMessage.value = "Role updated successfully"
                        loadRoles()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Role already exists"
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

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
