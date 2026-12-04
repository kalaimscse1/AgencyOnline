package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblBankDetails
import com.resb.agencyonline.model.TblInvLedgerBalance
import com.resb.agencyonline.model.TblLedgerDetails
import com.resb.agencyonline.model.TblLedgerRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import okhttp3.ResponseBody
import javax.inject.Inject

class LedgerRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getLedgers(): List<TblLedgerDetails>? {
        return try {
            apiService.getAllLedgers(sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getLedgerById(ledgerId: String): TblLedgerDetails? {
        return try {
            apiService.getLedgerByName(ledgerId, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createLedger(ledger: TblLedgerRequest): TblLedgerDetails? {
        return try {
            apiService.createLedger(ledger, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createLedgerBalance(ledgerBalance: TblInvLedgerBalance) :TblInvLedgerBalance?{
        return try {
            apiService.createLedgerBalance(ledgerBalance, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateLedgerBalance(ledgerBalance: TblInvLedgerBalance) : Int?{
        return try {
            apiService.updateLedgerBalance(ledgerBalance.ledger_id,ledgerBalance, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateLedger(ledgerId: String, ledger: TblLedgerRequest): Boolean? {
        return try {
            apiService.updateLedger(ledgerId, ledger, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteLedger(ledgerId: String): Boolean {
        return try {
            apiService.deleteLedger(ledgerId, sessionManager.getCompanyCode()?:"").body()!!
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getBankDetails():List<TblBankDetails>?{
        return try {
            apiService.getAllBankDetails(sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createBankDetails(bankDetails: TblBankDetails): TblBankDetails? {
        return try {
            apiService.createBankDetails(bankDetails, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateBankDetails(bankId: Long, bankDetails: TblBankDetails): Int? {
        return try {
            apiService.updateBankDetails(bankId, bankDetails, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }
    
    suspend fun deleteBankDetails(bankId: Long): ResponseBody? {
        return try {
            apiService.deleteBankDetails(bankId, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getBankDetailsById(ledgerName: String): TblBankDetails? {
        return try {
            apiService.getBankDetailsByLedgerId(ledgerName, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getOrderBy(): Map<String, Long>{
        val response = apiService.getLedgerMaxOrderBy(sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: emptyMap()
        }
        else{
            throw Exception("Failed to get OrderBy: ${response.message()}")
        }
    }

    suspend fun checkexists(ledgerName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkExistsOrNot(ledgerName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(),false )
        }
    }

    suspend fun getNextLedgerCode(): String {
        return try {
            val response = apiService.getNextLedgerCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }
}
