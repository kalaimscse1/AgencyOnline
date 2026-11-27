package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.InvTransactionSettingsRequest
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvTransactionSettingsRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllInvTransactionSettings(): List<InvTransactionSettingsResponse> {
        return try {
            apiService.getAllInvTransactionSettings(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun createInvTransactionSetting(request: InvTransactionSettingsRequest): InvTransactionSettingsResponse? {
        return try {
            apiService.addInvTransactionSetting(request, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateInvTransactionSetting(request: InvTransactionSettingsRequest): InvTransactionSettingsResponse? {
        return try {
            apiService.updateInvTransactionSetting(request.transactionId?.toLongOrNull() ?: 0L, request, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteInvTransactionSetting(id: Long): Boolean? {
        return try {
            apiService.deleteInvTransactionSetting(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getInvTransactionSettingsByTransactionId(transactionId: String): List<InvTransactionSettingsResponse> {
        return try {
            apiService.getInvTransactionSettingsByTransactionId(transactionId, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun checkInvTransactionSettingExists(transactionId: String, name: String): ApiResponse<Boolean> {
        return try {
            apiService.checkInvTransactionSettingExists(transactionId, name, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}