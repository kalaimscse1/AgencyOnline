package com.resb.agencyonline.ui.repository.settings


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblVoucherRequest
import com.resb.agencyonline.model.TblVoucherResponse
import com.resb.agencyonline.model.TblVoucherType
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoucherRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllVouchers(): List<TblVoucherResponse> {
        return try {
            apiService.getVouchers(sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getVoucherById(id: String): TblVoucherResponse? {
        return try {
            apiService.getVoucherById(id,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createVoucher(voucher: TblVoucherRequest): TblVoucherResponse? {
        return try {
            apiService.createVoucher(voucher,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateVoucher(voucher: TblVoucherRequest): Int? {
        return try {
            apiService.updateVoucher(voucher.voucher_id, voucher,sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteVoucher(id: String): Boolean {
        return try {
            apiService.deleteVoucher(id,sessionManager.getCompanyCode()?:"")
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getAllVoucherTypes(): List<TblVoucherType> {
        return try {
            apiService.getVoucherTypes(sessionManager.getCompanyCode()?:"")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getVoucherByCounterId(type: String): TblVoucherResponse?{
        return try {
            apiService.getVoucherByCounterId(sessionManager.getUser()?.counter_id?:"",sessionManager.getCompanyCode()?:"",type).body()
        }catch (e: Exception){
            null
        }
    }

    suspend fun getNextVoucherCode(): String {
        return try {
            val response = apiService.getNextVoucherCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkVoucherExists(voucherName: String, counterId: String, voucherType: String): ApiResponse<Boolean> {
        return try {
            apiService.checkVoucherExists(voucherName, counterId, voucherType, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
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
