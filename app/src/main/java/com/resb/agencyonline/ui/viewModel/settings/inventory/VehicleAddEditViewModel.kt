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
class VehicleAddEditViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository
) : ViewModel() {

    private val _groups = MutableStateFlow<List<VehicleSettingsGroup>>(emptyList())
    val groups: StateFlow<List<VehicleSettingsGroup>> = _groups.asStateFlow()

    private val _loading = MutableStateFlow<Boolean>(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _vehicle = MutableStateFlow<VehicleSettingsResponse?>(null)
    val vehicle: StateFlow<VehicleSettingsResponse?> = _vehicle.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _checkingExists = MutableStateFlow<Boolean>(false)
    val checkingExists: StateFlow<Boolean> = _checkingExists.asStateFlow()

    fun loadGroups() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val groups = vehicleRepository.getVehicleSettingGroups()
                _groups.value = groups
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error loading groups"
            } finally {
                _loading.value = false
            }
        }
    }

    fun loadVehicleForEdit(vehicleId: String) {
        viewModelScope.launch {
            _loading.value = true
            try {
                val vehicle = vehicleRepository.getVehicleSettingById(vehicleId)
                _vehicle.value = vehicle
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error loading vehicle"
            } finally {
                _loading.value = false
            }
        }
    }

    suspend fun getNextVehicleCode(): String {
        return vehicleRepository.getNextVehicleCode()
    }

    suspend fun checkVehicleExists(vehicleName: String, vehicleGroupId: String): Boolean {
        _checkingExists.value = true
        try {
            val checkResponse: ApiResponse<Boolean> = vehicleRepository.checkVehicleExists(vehicleName, vehicleGroupId)
            val exists = checkResponse.success && checkResponse.data == true
            _checkingExists.value = false
            return !exists
        } catch (e: Exception) {
            _checkingExists.value = false
            return false
        }
    }

    suspend fun saveVehicle(request: VehicleSettingsRequest, isEdit: Boolean): Boolean {
        try {
            val result = if (!isEdit) {
                vehicleRepository.createVehicleSetting(request)
            } else {
                vehicleRepository.updateVehicleSetting(request.vehicle_id, request)
            }
            if (result != null) {
                _successMessage.value = "Vehicle saved successfully"
                return true
            } else {
                _errorMessage.value = "Save failed"
                return false
            }
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "Failed to save vehicle"
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}