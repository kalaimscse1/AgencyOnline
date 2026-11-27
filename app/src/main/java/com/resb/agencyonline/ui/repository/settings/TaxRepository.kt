package com.resb.agencyonline.ui.repository.settings

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Tax
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaxRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllTaxes(): List<Tax> {
        return try {
            apiService.getTaxes(sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getTaxById(id: String): Tax? {
        return try {
            apiService.getTaxById(id,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createTax(tax: Tax): Tax? {
        return try {
            apiService.createTax(tax,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateTax(tax: Tax): Int? {
        return try {
            apiService.updateTax(tax.tax_id, tax,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteTax(id: String): Boolean {
        return try {
            apiService.deleteTax(id,sessionManager.getCompanyCode()?:"")
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getNextTaxCode(): String {
        return try {
            val response = apiService.getNextTaxCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkTaxExists(taxName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkTaxExists(taxName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}
