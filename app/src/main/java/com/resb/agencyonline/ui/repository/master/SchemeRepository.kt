package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SchemeRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllSchemes(): List<Scheme> {
        return try {
            apiService.getAllSchemes(sessionManager.getCompanyCode() ?: "").body() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getSchemeById(id: Long): Scheme? {
        return try {
            apiService.getSchemeById(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createScheme(scheme: Scheme): Scheme? {
        return try {
            apiService.addScheme(scheme, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateScheme(scheme: Scheme): Int? {
        return try {
            apiService.updateScheme(scheme.scheme_id, scheme, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteScheme(id: String): Int? {
        return try {
            apiService.deleteScheme(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getNextSchemeCode(): String {
        return try {
            val response = apiService.getNextSchemeCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkSchemeExists(schemeName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkSchemeExists(schemeName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}