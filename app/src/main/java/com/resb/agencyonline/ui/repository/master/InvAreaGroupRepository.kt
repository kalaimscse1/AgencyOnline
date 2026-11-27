package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblInvAreaGroup
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvAreaGroupRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllInvAreaGroups(): List<TblInvAreaGroup> {
        return try {
            apiService.getAllInvAreaGroup(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getInvAreaGroupById(id: Long): TblInvAreaGroup? {
        return try {
            apiService.getInvAreaGroupById(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createInvAreaGroup(tblInvAreaGroup: TblInvAreaGroup): TblInvAreaGroup? {
        return try {
            apiService.createInvAreaGroup(tblInvAreaGroup, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateInvAreaGroup(tblInvAreaGroup: TblInvAreaGroup): Int? {
        return try {
            apiService.updateInvAreaGroup(tblInvAreaGroup.area_group_id, tblInvAreaGroup, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteInvAreaGroup(id: String): Int? {
        return try {
            apiService.deleteInvAreaGroup(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getNextAreaGroupCode(): String {
        return try {
            val response = apiService.getNextAreaGroupCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkInvAreaGroupExists(areaGroupName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkInvAreaGroupExists(areaGroupName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}