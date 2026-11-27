package com.resb.agencyonline.ui.repository.settings


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Role
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoleRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllRoles(): List<Role> {
        return try {
            apiService.getRoles(sessionManager.getCompanyCode()?:"").body()!!
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getRoleById(id: String): Role? {
        return try {
            apiService.getRoleById(id,sessionManager.getCompanyCode()?:"").body()!!
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createRole(role: Role): Role? {
        return try {
            apiService.createRole(role,sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateRole(role: Role): Int? {
        return try {
            apiService.updateRole(role.role_id, role,sessionManager.getCompanyCode()?:"").body()!!
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteRole(id: String): Boolean {
        return try {
            apiService.deleteRole(id,sessionManager.getCompanyCode()?:"")
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getNextRoleCode(): String {
        return try {
            val response = apiService.getNextRoleCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkRoleExists(role: String): ApiResponse<Boolean> {
        return try {
            apiService.checkRoleExists(role, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}
