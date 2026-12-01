package com.resb.agencyonline.ui.repository.master

import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ItemCategoryGroupRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    private fun getTenantId() = sessionManager.getCompanyCode() ?: ""

    suspend fun createItemCategoryGroup(group: TblInvItemCategoryGroup): Response<TblInvItemCategoryGroup> {
        return apiService.createItemCategoryGroup(group, getTenantId())
    }

    suspend fun getItemCategoryByIsActive(): Response<List<TblInvItemCategoryGroup>> {
        return apiService.getItemCategoryByIsActive(getTenantId())
    }

    suspend fun getItemCategories(): Response<List<TblInvItemCategoryGroup>> {
        return apiService.getItemCategories(getTenantId())
    }

    suspend fun getItemCategory(id: String): Response<TblInvItemCategoryGroup> {
        return apiService.getItemCategory(id, getTenantId())
    }

    suspend fun updateItemCategory(id: String, group: TblInvItemCategoryGroup): Response<Int> {
        return apiService.updateItemCategory(id, group, getTenantId())
    }

    suspend fun deleteItemCategory(id: String): Response<ResponseBody> {
        return apiService.deleteItemCategory(id, getTenantId())
    }

    suspend fun checkExists(name: String): Response<ApiResponse<Boolean>> {
        return apiService.checkExistsOrNotItemCategoryGroup(name, getTenantId())
    }

    suspend fun getMaxOrderBy(): Response<Map<String, Long>> {
        return apiService.getMaxOrderByItemCategoryGroup(getTenantId())
    }

    suspend fun getNextCategoryGroupCode(): String {
        return try {
            val response = apiService.getNextCategoryGroupCode(getTenantId())
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }
}
