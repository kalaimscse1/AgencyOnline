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
class VehicleGroupAddEditViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository
) : ViewModel() {

    private val _loading = MutableStateFlow<Boolean>(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _group = MutableStateFlow<VehicleSettingsGroup?>(null)
    val group: StateFlow<VehicleSettingsGroup?> = _group.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _checkingExists = MutableStateFlow<Boolean>(false)
    val checkingExists: StateFlow<Boolean> = _checkingExists.asStateFlow()

    fun loadGroupForEdit(groupId: String) {
        viewModelScope.launch {
            _loading.value = true
            try {
                val group = vehicleRepository.getVehicleSettingGroupById(groupId)
                _group.value = group
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error loading group"
            } finally {
                _loading.value = false
            }
        }
    }

    suspend fun getNextVehicleGroupCode(): String {
        return vehicleRepository.getNextVehicleGroupCode()
    }

    suspend fun checkVehicleGroupExists(groupName: String): Boolean {
        _checkingExists.value = true
        try {
            val checkResponse: ApiResponse<Boolean> = vehicleRepository.checkVehicleGroupExists(groupName)
            val exists = checkResponse.success && checkResponse.data == true
            _checkingExists.value = false
            return !exists
        } catch (e: Exception) {
            _checkingExists.value = false
            return false
        }
    }

    suspend fun saveGroup(request: VehicleSettingsGroupRequest, isEdit: Boolean): Boolean {
        try {
            val result = if (!isEdit) {
                vehicleRepository.createVehicleSettingGroup(request)
            } else {
                vehicleRepository.updateVehicleSettingGroup(request.vehicle_group_id, request)
            }
            if (result != null) {
                _successMessage.value = "Vehicle group saved successfully"
                return true
            } else {
                _errorMessage.value = "Save failed"
                return false
            }
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "Failed to save vehicle group"
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}