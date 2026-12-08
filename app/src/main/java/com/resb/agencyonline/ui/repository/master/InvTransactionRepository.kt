package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.InvTransactionRequest
import com.resb.agencyonline.model.InvTransactionResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InvTransactionRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllInvTransactions(): List<InvTransactionResponse> {
        return try {
            apiService.getAllInvTransactions(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun createInvTransaction(request: InvTransactionRequest): InvTransactionResponse? {
        return try {
            apiService.addInvTransaction(request, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateInvTransaction(request: InvTransactionRequest): InvTransactionResponse? {
        return try {
            apiService.updateInvTransaction(request.transactionId.toString(), request, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteInvTransaction(id: String): Response<ResponseBody> {
        return  apiService.deleteInvTransaction(id, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun getNextTransactionCode(): String {
        return try {
            val response = apiService.getNextTransactionCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkInvTransactionExists(name: String): ApiResponse<Boolean> {
        return try {
            apiService.checkInvTransactionExists(name, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}