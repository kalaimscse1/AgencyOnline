package com.resb.agencyonline.ui.repository.settings


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.ChangePasswordRequest
import com.resb.agencyonline.model.TblStaff
import com.resb.agencyonline.model.TblStaffRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StaffRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getAllStaff(): List<TblStaff> {
        val response = apiService.getAllStaff(sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: emptyList()
        } else {
            throw Exception("Failed to fetch staff: ${response.message()}")
        }
    }

    suspend fun insertStaff(staff: TblStaffRequest): TblStaff {
        val response = apiService.createStaff(staff,sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to create staff")
        } else {
            throw Exception("Failed to create staff: ${response.message()}")
        }
    }

    suspend fun updateStaff(staff: TblStaffRequest): Int {
        val response = apiService.updateStaff(staff.staff_id, staff,sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to update staff")
        } else {
            throw Exception("Failed to update staff: ${response.message()}")
        }
    }

    suspend fun deleteStaff(staffId: String) {
        val response = apiService.deleteStaff(staffId,sessionManager.getCompanyCode()?:"")
        if (!response.isSuccessful) {
            throw Exception("Failed to delete staff: ${response.message()}")
        }
    }


    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        return try {
            val request = ChangePasswordRequest(currentPassword, newPassword)
            val response = apiService.changePassword(sessionManager.getUser()?.staff_id?:"", request,sessionManager.getCompanyCode()?:"")
            if (response.success) {
                Result.success(response.message)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getNextStaffCode(): String {
        return try {
            val response = apiService.getNextStaffCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkStaffExists(staffName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkStaffExists(staffName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}