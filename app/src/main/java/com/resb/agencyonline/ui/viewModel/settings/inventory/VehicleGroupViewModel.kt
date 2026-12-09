package com.resb.agencyonline.ui.viewModel.settings.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsGroupRequest
import com.resb.agencyonline.ui.repository.settings.inventory.VehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VehicleGroupViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _groups = MutableStateFlow<List<VehicleSettingsGroup>>(emptyList())
    val groups: StateFlow<List<VehicleSettingsGroup>> = _groups.asStateFlow()

    private val _filteredGroups = MutableStateFlow<List<VehicleSettingsGroup>>(emptyList())
    val filteredGroups: StateFlow<List<VehicleSettingsGroup>> = _filteredGroups.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val groups: List<VehicleSettingsGroup>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadGroups() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val groups = vehicleRepository.getVehicleSettingGroups()
                val sortedGroups = groups.sortedBy { it.group_name }
                _groups.value = sortedGroups
                _filteredGroups.value = sortedGroups
                _uiState.value = UiState.Success(sortedGroups)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchGroups(query: String) {
        val allItems = _groups.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.group_name.contains(query, ignoreCase = true)
                        || it.full_name.contains(query, ignoreCase = true)
                        || it.tamil_text.contains(query, ignoreCase = true)
                        || it.vehicle_group_id.contains(query, ignoreCase = true)
            }
        }
        _filteredGroups.value = filtered
    }

    suspend fun getNextVehicleGroupCode(): String {
        return vehicleRepository.getNextVehicleGroupCode()
    }

    fun addVehicleGroup(request: VehicleSettingsGroupRequest) {
        viewModelScope.launch {
            try {
                val response = vehicleRepository.createVehicleSettingGroup(request)
                if (response != null) {
                    _successMessage.value = "Vehicle group saved"
                    loadGroups()
                } else {
                    _errorMessage.value = "Save failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error saving vehicle group"
            }
        }
    }

    fun updateVehicleGroup(groupId: String, request: VehicleSettingsGroupRequest) {
        viewModelScope.launch {
            try {
                val response = vehicleRepository.updateVehicleSettingGroup(groupId, request)
                if (response != 0) {
                    _successMessage.value = "Vehicle group saved"
                    loadGroups()
                } else {
                    _errorMessage.value = "Save failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error saving vehicle group"
            }
        }
    }

    suspend fun deleteVehicleGroup(groupId: String): String {
        val res = vehicleRepository.deleteVehicleSettingGroup(groupId)
        loadGroups()
        return if (res.isSuccessful) {
            "Vehicle group deleted successfully"
        } else {
            "Failed to delete vehicle group"
        }
    }

    // Real-time check if vehicle group name exists
    suspend fun checkVehicleGroupExists(groupName: String): Boolean {
        try {
            val checkResponse: ApiResponse<Boolean> = vehicleRepository.checkVehicleGroupExists(groupName)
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