package com.resb.agencyonline.ui.repository.settings


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CounterRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllCounters(): List<TblCounter> {
        return try {
            apiService.getCounters(sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getCounterById(id: Long): TblCounter? {
        return try {
            apiService.getCounterById(id, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }


    suspend fun createCounter(counter: TblCounter): TblCounter? {
        return try {
            apiService.createCounter(counter, sessionManager.getCompanyCode() ?: "")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateCounter(counter: TblCounter): Int {
        return try {
            apiService.updateCounter(
                counter.counter_id.toLongOrNull() ?: 0L,
                counter,
                sessionManager.getCompanyCode() ?: ""
            )
        } catch (e: Exception) {
            0
        }
    }

    suspend fun deleteCounter(id: Long): Response<String> {
        return apiService.deleteCounter(id, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun getNextCounterCode(): String {
        return try {
            val response = apiService.getNextCounterCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkCounterExists(counterName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkCounterExists(counterName, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }

}
