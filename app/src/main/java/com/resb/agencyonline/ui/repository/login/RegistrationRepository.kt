package com.resb.agencyonline.ui.repository.login

import android.annotation.SuppressLint
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.RetrofitClient
import com.resb.agencyonline.network.WhatsAppApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RegistrationRepository @Inject constructor(
    private val apiService: ApiService,
    private val whatsappApi: WhatsAppApi
) {
    @SuppressLint("SuspiciousIndentation")
    fun registerCompany(registrationRequest: RegistrationRequest): Flow<Result<Registration>> =
        flow {
            try {
                val response = RetrofitClient.masterApiService.registerCompany(
                    registrationRequest,
                    "KTS-COMPANY_MASTER"
                )

                if (response.isSuccessful) {
                    val res = response.body()!!
                    emit(Result.success(res))
                } else {
                    emit(Result.failure(kotlin.Exception("Company registration failed: ${response.message()}")))
                }
            } catch (e: Exception) {
                emit(Result.failure(kotlin.Exception("Error occurred: ${e.localizedMessage}")))
            }
        }

    suspend fun getCompanyCode(): Map<String, String> {
        val response = RetrofitClient.masterApiService.getCompanyCode("KTS-COMPANY_MASTER")
        return if (response.isSuccessful) {
            response.body()!!
        } else {
            mapOf("mas" to "Error fetching company code: ${response.message()}")
        }
    }

    suspend fun addRestaurantProfile(profile: RestaurantProfile) :RestaurantProfile?{
        return apiService.addRestaurantProfile(profile,profile.company_code).body()
    }

    suspend fun sendEmailOtp(mailId:String,otp:String):String{
        return apiService.sendMailOtp(mailId,otp,"KTS-COMPANY_MASTER").body()?.toString() ?:""
    }

    suspend fun sendOtp(phone:String,otp:String): String{
        val response = whatsappApi.sendWhatsApp(
            secret = "66a02ca4cbae00a9b996ba9d1f62a51c56cbccd1".toRequestBody(),
            account = "1783161865a87ff679a2f3e71d9181a67b7542122c6a48e409ad8ed".toRequestBody(),
            recipient = phone.toRequestBody(),           // +919876543210
            type = "text".toRequestBody(),
            message = "Your OTP is $otp".toRequestBody()
        )

        return if (response.isSuccessful) {
            response.body()?.toString()?:""
        } else {
            ""
        }
    }

    /**
     * Checks if an email already exists in the company master table.
     * Returns true if email exists, false if available.
     */
    suspend fun checkEmailExists(mailId: String): Boolean {
        try {
            val response = RetrofitClient.masterApiService.checkIsBlockByMailId(
                mailId = mailId,
                tenantId = "KTS-COMPANY_MASTER"
            )
            return response.success && response.data != null
        } catch (e: Exception) {
            // On error, assume email is available to not block registration
            return false
        }
    }

}
