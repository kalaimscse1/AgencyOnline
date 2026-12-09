package com.resb.agencyonline.ui.repository.settings.inventory

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GodownRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllGodowns(): List<TblGodown> {
        return try {
            val response = apiService.getAllGodowns(sessionManager.getCompanyCode() ?: "")
            response.body() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getGodownById(id: String): TblGodown? {
        return try {
            val response = apiService.getGodownById(id, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createGodown(godown: TblGodown): TblGodown? {
        return try {
            val response = apiService.addGodown(godown, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateGodown(id: String, godown: TblGodown): TblGodown? {
        return try {
            val response = apiService.updateGodown(id, godown, sessionManager.getCompanyCode() ?: "")
            response.body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteGodown(id: String): Response<Unit> {
        return apiService.deleteGodown(id, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun getMaxOrderByGodown(): Long {
        return try {
            val response = apiService.getMaxOrderByGodown(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("order_by") ?: 0L
            } else 0L
        } catch (e: Exception) {
            0L
        }
    }

    suspend fun getNextGodownCode(): String {
        return try {
            val response = apiService.getNextGodownCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkGodownExists(godownName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkExistsOrNotGodown(godownName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}