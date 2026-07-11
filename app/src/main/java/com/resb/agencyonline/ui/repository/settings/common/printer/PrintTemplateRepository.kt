package com.resb.agencyonline.ui.repository.settings.common.printer

import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.TemplateType
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Retrofit-backed repository for the `/api/printer/templates` endpoints.
 */
@Singleton
class PrintTemplateRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getAll(type: TemplateType? = null): List<DocumentTemplate> =
        apiService.getDocumentTemplates(type?.name, sessionManager.getCompanyCode() ?: "")

    suspend fun getById(id: Long): DocumentTemplate =
        apiService.getDocumentTemplateById(id, sessionManager.getCompanyCode() ?: "")

    suspend fun create(template: DocumentTemplate): DocumentTemplate =
        apiService.createDocumentTemplate(template, sessionManager.getCompanyCode() ?: "")

    suspend fun update(template: DocumentTemplate): DocumentTemplate =
        apiService.updateDocumentTemplate(template.id, template, sessionManager.getCompanyCode() ?: "")

    suspend fun delete(id: Long) {
        apiService.deleteDocumentTemplate(id, sessionManager.getCompanyCode() ?: "")
    }
}
