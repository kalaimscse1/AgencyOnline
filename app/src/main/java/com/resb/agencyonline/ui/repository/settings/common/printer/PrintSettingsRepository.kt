package com.resb.agencyonline.ui.repository.settings.common.printer

import com.resb.agencyonline.model.PrintSettings
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Retrofit-backed repository for the `/api/printer/print-settings` endpoints.
 */
@Singleton
class PrintSettingsRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAll(): List<PrintSettings> =
        apiService.getPrintSettingsList(sessionManager.getCompanyCode() ?: "")

    suspend fun getById(id: Long): PrintSettings =
        apiService.getPrintSettingsById(id, sessionManager.getCompanyCode() ?: "")

    suspend fun create(settings: PrintSettings): PrintSettings =
        apiService.createPrintSettings(settings, sessionManager.getCompanyCode() ?: "")

    suspend fun update(settings: PrintSettings): PrintSettings =
        apiService.updatePrintSettings(settings.id, settings, sessionManager.getCompanyCode() ?: "")

    suspend fun delete(id: Long) {
        apiService.deletePrintSettings(id, sessionManager.getCompanyCode() ?: "")
    }
}
