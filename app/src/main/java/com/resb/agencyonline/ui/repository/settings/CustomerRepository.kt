package com.resb.agencyonline.ui.repository.settings

import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getAllCustomers(): List<TblCustomer> {
        val response = apiService.getAllCustomers(sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: emptyList()
        } else {
            throw Exception("Failed to fetch customers: ${response.message()}")
        }
    }

    suspend fun getAllCustomerGroups(): List<CustomerGroup> {
        return try {
            val response = apiService.getAllCustomerGroups(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body() ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun insertCustomer(customer: TblCustomer): TblCustomer {
        val response = apiService.createCustomer(customer,sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to create customer")
        } else {
            throw Exception("Failed to create customer: ${response.message()}")
        }
    }

    suspend fun updateCustomer(customer: TblCustomer): TblCustomer {
        // Ensure ID is passed as String as per model definition
        val response = apiService.updateCustomer(customer.customer_id, customer, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to update customer")
        } else {
            throw Exception("Failed to update customer: ${response.message()}")
        }
    }

    suspend fun deleteCustomer(customerId: String) {
        val response = apiService.deleteCustomer(customerId,sessionManager.getCompanyCode()?:"")
        if (!response.isSuccessful) {
            throw Exception("Failed to delete customer: ${response.message()}")
        }
    }

    suspend fun getAllCustomerInfo(): List<TblCustomerInfoResponse> {
        return try {
            val response = apiService.getAllCustomerInfo(sessionManager.getCompanyCode() ?: "")
            response
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getCustomerInfosByCustomerId(customerId: String): List<TblCustomerInfoResponse> {
        return try {
            val allInfo = getAllCustomerInfo()
            allInfo.filter { it.customer.customer_id == customerId }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getActiveCustomerInfoByCustomerId(customerId: String): TblCustomerInfoResponse? {
        val response = apiService.getActiveCustomerInfoByCustomerId(customerId, sessionManager.getCompanyCode() ?: "")
        return if (response.isSuccessful) {
            response.body()
        } else null
    }

    suspend fun createCustomerInfo(request: TblCustomerInfoRequest): TblCustomerInfoResponse {
        val response = apiService.createCustomerInfo(request, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to create customer info")
        } else {
            throw Exception("Failed to create customer info: ${response.message()}")
        }
    }

    suspend fun updateCustomerInfo(request: TblCustomerInfoRequest): Int {
        val response = apiService.updateCustomerInfo(request, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: 0
        } else {
            throw Exception("Failed to update customer info: ${response.message()}")
        }
    }

    suspend fun getNextCustomerCode(): String {
        return try {
            val response = apiService.getNextCustomerCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkCustomerExists(contactNo: String): ApiResponse<Boolean> {
        return try {
            apiService.checkCustomerExists(contactNo, sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }
}
