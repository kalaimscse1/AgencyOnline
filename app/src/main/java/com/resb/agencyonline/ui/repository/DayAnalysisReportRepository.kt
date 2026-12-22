package com.resb.agencyonline.ui.repository

import com.resb.agencyonline.model.DayAnalysisReportResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DayAnalysisReportRepository @Inject constructor(
    private val api: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getFullReport(
        fromDate: String,
        toDate: String
    ): DayAnalysisReportResponse {
        return api.getFullReport(
            fromDate = fromDate,
            toDate = toDate,
            tenantId = sessionManager.getCompanyCode()?:""
        )
    }
}
