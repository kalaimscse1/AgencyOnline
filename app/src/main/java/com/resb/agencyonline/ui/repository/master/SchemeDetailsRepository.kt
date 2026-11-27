package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.SchemeDetailsRequest
import com.resb.agencyonline.model.SchemeDetailsResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SchemeDetailsRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllSchemeDetails(): List<SchemeDetailsResponse> {
        return try {
            apiService.getAllSchemeDetails(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getSchemeDetailsById(id: Long): SchemeDetailsResponse? {
        return try {
            apiService.getSchemeDetailsById(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getSchemeDetailsBySchemeId(schemeId: String): List<SchemeDetailsResponse> {
        return try {
            val allDetails = getAllSchemeDetails()
            allDetails.filter { it.scheme?.scheme_id == schemeId }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun createSchemeDetails(schemeDetails: SchemeDetailsRequest): SchemeDetailsResponse? {
        return try {
            apiService.addSchemeDetails(schemeDetails, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateSchemeDetails(schemeDetails: SchemeDetailsRequest): Boolean? {
        return try {
            apiService.updateSchemeDetails(schemeDetails.id ?: 0L, schemeDetails, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteSchemeDetails(id: Long): Boolean? {
        return try {
            apiService.deleteSchemeDetails(id, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun checkSchemeDetailsExists(schemeId: String, itemId: String): ApiResponse<Boolean> {
        return try {
            apiService.checkSchemeDetailsExists(schemeId, itemId, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}