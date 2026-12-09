package com.resb.agencyonline.ui.repository.settings.inventory

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.VehicleSettingsGroup
import com.resb.agencyonline.model.VehicleSettingsRequest
import com.resb.agencyonline.model.VehicleSettingsResponse
import com.resb.agencyonline.model.VehicleSettingsGroupRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VehicleRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    // Vehicle Settings
    suspend fun getVehicleSettings(): List<VehicleSettingsResponse> {
        return try {
            val response = apiService.getVehicleSettings(sessionManager.getCompanyCode() ?: "")
            response.body() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getVehicleSettingById(id: String): VehicleSettingsResponse? {
        return try {
            val response = apiService.getVehicleSettingById(id, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createVehicleSetting(request: VehicleSettingsRequest): VehicleSettingsResponse? {
        return try {
            val response = apiService.createVehicleSetting(request, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateVehicleSetting(id: String, request: VehicleSettingsRequest): Int {
        return try {
            val response = apiService.updateVehicleSetting(id, request, sessionManager.getCompanyCode() ?: "")
            response.body() ?: 0
        } catch (e: Exception) {
            0
        }
    }

    suspend fun deleteVehicleSetting(id: String): Response<Int> {
        return apiService.deleteVehicleSetting(id, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun getNextVehicleCode(): String {
        return try {
            val response = apiService.getNextVehicleCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkVehicleExists(vehicleName: String, vehicleGroupId: String): ApiResponse<Boolean> {
        return try {
            apiService.checkVehicleExists(vehicleName, vehicleGroupId, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }

    // Vehicle Group Settings
    suspend fun getVehicleSettingGroups(): List<VehicleSettingsGroup> {
        return try {
            val response = apiService.getVehicleSettingGroups(sessionManager.getCompanyCode() ?: "")
            response.body() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getVehicleSettingGroupById(id: String): VehicleSettingsGroup? {
        return try {
            val response = apiService.getVehicleSettingGroupById(id, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createVehicleSettingGroup(request: VehicleSettingsGroupRequest): VehicleSettingsGroup? {
        return try {
            val response = apiService.createVehicleSettingGroup(request, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateVehicleSettingGroup(id: String, request: VehicleSettingsGroupRequest): Int {
        return try {
            val response = apiService.updateVehicleSettingGroup(id, request, sessionManager.getCompanyCode() ?: "")
            response.body() ?: 0
        } catch (e: Exception) {
            0
        }
    }

    suspend fun deleteVehicleSettingGroup(id: String): Response<Int> {
        return apiService.deleteVehicleSettingGroup(id, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun getNextVehicleGroupCode(): String {
        return try {
            val response = apiService.getNextVehicleGroupCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkVehicleGroupExists(groupName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkVehicleGroupExists(groupName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}