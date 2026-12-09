package com.resb.agencyonline.ui.viewModel.settings.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsRequest
import com.resb.agencyonline.model.VehicleSettingsResponse
import com.resb.agencyonline.ui.repository.settings.inventory.VehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _vehicles = MutableStateFlow<List<VehicleSettingsResponse>>(emptyList())
    val vehicles: StateFlow<List<VehicleSettingsResponse>> = _vehicles.asStateFlow()

    private val _filteredVehicles = MutableStateFlow<List<VehicleSettingsResponse>>(emptyList())
    val filteredVehicles: StateFlow<List<VehicleSettingsResponse>> = _filteredVehicles.asStateFlow()

    private val _groups = MutableStateFlow<List<VehicleSettingsGroup>>(emptyList())
    val groups: StateFlow<List<VehicleSettingsGroup>> = _groups.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val vehicles: List<VehicleSettingsResponse>, val groups: List<VehicleSettingsGroup>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadData() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val vehicles = vehicleRepository.getVehicleSettings()
                val groups = vehicleRepository.getVehicleSettingGroups()
                val sortedVehicles = vehicles.sortedBy { it.vehicle_name }
                _vehicles.value = sortedVehicles
                _filteredVehicles.value = sortedVehicles
                _groups.value = groups
                _uiState.value = UiState.Success(sortedVehicles, groups)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchVehicles(query: String) {
        val allItems = _vehicles.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.vehicle_name.contains(query, ignoreCase = true)
                        || it.vehicle_id.contains(query, ignoreCase = true)
                        || (it.vehicle_group?.group_name ?: "").contains(query, ignoreCase = true)
            }
        }
        _filteredVehicles.value = filtered
    }

    suspend fun getNextVehicleCode(): String {
        return vehicleRepository.getNextVehicleCode()
    }

    fun addVehicle(request: VehicleSettingsRequest) {
        viewModelScope.launch {
            try {
                val response = vehicleRepository.createVehicleSetting(request)
                if (response != null) {
                    _successMessage.value = "Vehicle saved"
                    loadData()
                } else {
                    _errorMessage.value = "Save failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error saving vehicle"
            }
        }
    }

    fun updateVehicle(vehicleId: String, request: VehicleSettingsRequest) {
        viewModelScope.launch {
            try {
                val response = vehicleRepository.updateVehicleSetting(vehicleId, request)
                if (response != 0) {
                    _successMessage.value = "Vehicle saved"
                    loadData()
                } else {
                    _errorMessage.value = "Save failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error saving vehicle"
            }
        }
    }

    suspend fun deleteVehicle(vehicleId: String): String {
        val res = vehicleRepository.deleteVehicleSetting(vehicleId)
        loadData()
        return if (res.isSuccessful) {
            "Vehicle deleted successfully"
        } else {
            "Failed to delete vehicle"
        }
    }

    // Real-time check if vehicle name exists
    suspend fun checkVehicleExists(vehicleName: String, vehicleGroupId: String): Boolean {
        try {
            val checkResponse: ApiResponse<Boolean> = vehicleRepository.checkVehicleExists(vehicleName, vehicleGroupId)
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