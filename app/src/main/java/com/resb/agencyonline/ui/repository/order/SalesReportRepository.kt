package com.resb.agencyonline.ui.repository.order

import com.resb.agencyonline.model.*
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

    suspend fun getSalesDetailsByDateRange(
        fromDate: String,
        toDate: String
    ): Response<List<SalesDetailsReportResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getSalesDetailsByDateRange(fromDate, toDate, tenantId)
    }

    suspend fun getPurchaseReport(
        fromDate: String,
        toDate: String
    ): Response<List<PurcahseReportResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getPurchaseReport(fromDate, toDate, tenantId)
    }

    suspend fun getPurchaseReturnReport(
        fromDate: String,
        toDate: String
    ): Response<List<PurcahseReportResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getPurchaseReturnReport(fromDate, toDate, tenantId)
    }

    suspend fun getSalesReturnReport(
        fromDate: String,
        toDate: String
    ): Response<List<PurcahseReportResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getSalesReturnReport(fromDate, toDate, tenantId)
    }

    suspend fun getDailyProfitReport(
        fromDate: String,
        toDate: String
    ): Response<List<DailyProfitResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getDailyProfitReport(fromDate, toDate, tenantId)
    }

    suspend fun getInvCategoryWiseReport(fromDate: String, toDate: String): Response<List<InvCategoryReport>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvCategoryWiseReport(fromDate, toDate, tenantId)
    }

    suspend fun getInvGSTReport(fromDate: String, toDate: String): Response<List<InvReportGSTResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvGSTReport(fromDate, toDate, tenantId)
    }

    suspend fun getInvGstB2CReport(fromDate: String, toDate: String): Response<List<InvReportGstB2CResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvGstB2CReport(fromDate, toDate, tenantId)
    }

    suspend fun getInvHsnReport(fromDate: String, toDate: String): Response<List<InvHsnReport>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvHsnReport(fromDate, toDate, tenantId)
    }

    suspend fun getInvGstB2BReport(fromDate: String, toDate: String): Response<List<InvGstB2BResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getInvGstB2BReport(fromDate, toDate, tenantId)
    }

    suspend fun getStaffSalesReport(fromDate: String, toDate: String): Response<List<InvStaffSalesReportResponse>> {
        val tenantId = sessionManager.getCompanyCode() ?: ""
        return apiService.getStaffSalesReport(fromDate, toDate, tenantId)
    }
}
