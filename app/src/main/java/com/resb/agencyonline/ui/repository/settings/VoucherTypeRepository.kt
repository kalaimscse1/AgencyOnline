package com.resb.agencyonline.ui.repository.settings


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblVoucherType
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoucherTypeRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllVoucherTypes(): List<TblVoucherType> {
        return try {
            apiService.getVoucherTypes(sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getVoucherType(id: Int): TblVoucherType? {
        return try {
            apiService.getVoucherTypeById(id,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createVoucherType(printer: TblVoucherType): TblVoucherType? {
        return try {
            apiService.createVoucherType(printer,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateVoucherType(printer: TblVoucherType): Int? {
        return try {
            apiService.updateVoucherType(printer.voucher_Type_id.toLongOrNull() ?: 0L, printer,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteVoucherType(id: Long): Boolean {
        return try {
            apiService.deleteVoucherType(id,sessionManager.getCompanyCode()?:"")
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getNextVoucherTypeCode(): String {
        return try {
            val response = apiService.getNextVoucherTypeCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkVoucherTypeExists(voucherTypeName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkVoucherTypeExists(voucherTypeName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}
