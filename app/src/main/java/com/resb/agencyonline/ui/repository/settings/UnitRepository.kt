package com.resb.agencyonline.ui.repository.settings


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblUnit
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UnitRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllUnits(): List<TblUnit> {
        return try {
            apiService.getAllUnits(sessionManager.getCompanyCode()?:"").body()!!
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getUnit(id: String): TblUnit? {
        return try {
            apiService.getUnitById(id,sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createUnit(printer: TblUnit): TblUnit? {
        return try {
            apiService.createUnit(printer,sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateUnit(printer: TblUnit): Int? {
        return try {
            apiService.updateUnit(printer.unit_id, printer,sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteUnit(id: String): Boolean {
        return try {
            apiService.deleteUnit(id,sessionManager.getCompanyCode()?:"")
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getNextUnitCode(): String {
        return try {
            val response = apiService.getNextUnitCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkUnitExists(unitName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkUnitExists(unitName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}
