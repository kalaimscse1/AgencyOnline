package com.resb.agencyonline.ui.repository.order

import com.resb.agencyonline.model.InvCategoryReport
import com.resb.agencyonline.model.InvItemReport
import com.resb.agencyonline.model.SalesDetailsResponse
import com.resb.agencyonline.model.SalesMasterResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalesReportRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAllSalesDetails(): Response<List<SalesDetailsResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getAllSalesDetails(tenantId)
    }

    suspend fun getAllSalesMasters(): Response<List<SalesMasterResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getAllSalesMasters(tenantId)
    }

    suspend fun getInvItemWiseReport(fromDate: String, toDate: String): Response<List<InvItemReport>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvItemWiseReport(fromDate, toDate, tenantId)
    }

    suspend fun getInvCategoryWiseReport(fromDate: String, toDate: String): Response<List<InvCategoryReport>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvCategoryWiseReport(fromDate, toDate, tenantId)
    }
}
