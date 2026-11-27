package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.DebtorRequest
import com.resb.agencyonline.model.DebtorResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebtorRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllDebtors(): List<DebtorResponse> {
        return try {
            apiService.getAllDebtors(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getDebtorById(id: Long): DebtorResponse? {
        return try {
            apiService.getDebtorById(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createDebtor(debtorRequest: DebtorRequest): DebtorResponse? {
        return try {
            apiService.createDebtor(debtorRequest, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateDebtor(debtorRequest: DebtorRequest): String? {
        return try {
            apiService.updateDebtor(debtorRequest.debtor_id, debtorRequest, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteDebtor(id: Long): String? {
        return try {
            apiService.deleteDebtor(id, sessionManager.getCompanyCode() ?: "").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun checkDebtorExists(ledgerId: String, areaId: String, schemeId: String): ApiResponse<Boolean> {
        return try {
            apiService.checkDebtorExists(ledgerId, areaId, schemeId, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}