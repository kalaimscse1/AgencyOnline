package com.resb.agencyonline.ui.repository.master


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.model.MenuCategoryRequest
import com.resb.agencyonline.model.MenuCategoryResponse
import com.resb.agencyonline.model.TblInvItemCategoryGroup
import com.resb.agencyonline.model.TblUnit
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MenuCategoryRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getAllCategories(): List<MenuCategoryResponse> {
        return try {
            val response = apiService.getAllMenuCategories(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body() ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun insertCategory(category: MenuCategoryRequest): MenuCategoryResponse {
        val response =
            apiService.createMenuCategory(category, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to create category")
        } else {
            throw Exception("Failed to create category: ${response.message()}")
        }
    }

    suspend fun updateCategory(category: MenuCategoryRequest): Int {
        val response = apiService.updateMenuCategory(
            category.item_cat_id,
            category,
            sessionManager.getCompanyCode() ?: ""
        )
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to update category")
        } else {
            throw Exception("Failed to update category: ${response.message()}")
        }
    }

    suspend fun deleteCategory(categoryId: String): Response<ResponseBody> {
        val response =
            apiService.deleteMenuCategory(categoryId, sessionManager.getCompanyCode() ?: "")
        return response
    }

    suspend fun getAllKitchenCategories(): List<KitchenCategory> {
        return try {
            val response = apiService.getAllKitchenCategories(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body() ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getAllUnits(): List<TblUnit> {
        return try {
            val response = apiService.getAllUnits(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body() ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getOrderBy(): Map<String, Long> {
        return try {
            val response = apiService.getMenuCategoryOrderBy(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body() ?: emptyMap()
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    suspend fun getItemCategoryByIsActive(): List<TblInvItemCategoryGroup> {
        return try {
            val response =
                apiService.getItemCategoryByIsActive(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body() ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getNextCategoryCode(): String {
        return try {
            val response = apiService.getNextCategoryCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    // Check if Item Category exists by groupId and name
    suspend fun checkItemCategoryExists(groupId: String, name: String): ApiResponse< Boolean >{
        return try {
            val response = apiService.checkExistsOrNotItemCategory(groupId, name, sessionManager.getCompanyCode() ?: "")
            response.body()!!
        } catch (e: Exception) {
            ApiResponse(success = false, message = "",data = false)
        }
    }
}
