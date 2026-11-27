package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblInvAreaRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvAreaRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllInvAreas(): List<TblInvAreaResponse> {
        return try {
            apiService.getAllInvArea(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getInvAreaById(id: Long): TblInvAreaResponse? {
        return try {
            apiService.getInvAreaById(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createInvArea(tblInvAreaRequest: TblInvAreaRequest): TblInvAreaResponse? {
        return try {
            apiService.createInvArea(tblInvAreaRequest, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateInvArea(tblInvAreaRequest: TblInvAreaRequest): String? {
        return try {
            apiService.updateInvArea(tblInvAreaRequest.area_id, tblInvAreaRequest, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteInvArea(id: String): String? {
        return try {
            apiService.deleteInvArea(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getNextAreaCode(): String {
        return try {
            val response = apiService.getNextAreaCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkInvAreaExists(areaName: String, areaGroupId: String): ApiResponse<Boolean> {
        return try {
            apiService.checkInvAreaExists(areaName, areaGroupId, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}