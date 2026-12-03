package com.resb.agencyonline.ui.repository.master


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Menu
import com.resb.agencyonline.model.TblMenuItemRequest
import com.resb.agencyonline.model.TblMenuItemResponse
import com.resb.agencyonline.model.TblItemMasterResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import kotlinx.coroutines.flow.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MenuItemRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getAllMenuItems(): Flow<List<TblMenuItemResponse>> = flow {
        try {
            val response = apiService.getMenuItems(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                emit(response.body() ?: emptyList())
            } else {
                emit(emptyList())
            }
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    suspend fun getMenuItemByIsInventory(): Flow<List<TblMenuItemResponse>> = flow {
        try {
            val response = apiService.getMenuItemByIsInventory(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                emit(response.body() ?: emptyList())
            } else {
                emit(emptyList())
            }
        } catch (e: Exception) {
            emit(emptyList())
        }
    }


    suspend fun getMenuItems(category: String? = null): Flow<Result<List<TblMenuItemResponse>>> = flow {
        try {
            val response = apiService.getMenuItems(sessionManager.getCompanyCode() ?: "")

            if (response.isSuccessful) {
                val menuItems = response.body()
                if (menuItems != null && category != "FAVOURITES") {
                    // If category is provided, filter by category
                    val filteredItems = if (category != null) {
                        menuItems.filter { it.item_cat_name == category }
                    } else {
                        menuItems
                    }
                    emit(Result.success(filteredItems))
                } else if (menuItems != null) {
                    val filteredItems =
                        menuItems.filter { it.is_favourite }
                    emit(Result.success(filteredItems))
                } else {
                    emit(Result.failure(Exception("No menu items data received")))
                }

            } else {
                emit(Result.failure(Exception("Error fetching menu items: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }


    suspend fun getMenus(): List<Menu> {
        val response = apiService.getAllMenus(sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: emptyList()
        } else {
            throw Exception("Failed to fetch menus: ${response.message()}")
        }
    }

    suspend fun getMenuItemById(id: String): TblMenuItemResponse? {
        val response = apiService.getMenuItemById(id, sessionManager.getCompanyCode() ?: "")
        return if (response.isSuccessful) response.body() else null
    }

    suspend fun getItemMasterById(id: String): Response<TblItemMasterResponse> {
        return apiService.getItemMasterById(id, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun insertMenuItem(menuItem: TblMenuItemRequest): TblMenuItemResponse {
        val response = apiService.createMenuItem(menuItem, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to create menu item")
        } else {
            throw Exception("Failed to create menu item: ${response.message()}")
        }
    }

    suspend fun updateMenuItem(menuItem: TblMenuItemRequest): Int {
        val response = apiService.updateMenuItem(menuItem.menu_item_id, menuItem, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: throw Exception("Failed to update menu item")
        } else {
            throw Exception("Failed to update menu item: ${response.message()}")
        }
    }

    suspend fun deleteMenuItem(menuItemId: String): Response<ResponseBody> {
        return apiService.deleteMenuItem(menuItemId, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun deleteMenuItemForBatch(menuItemId: String): Response<Int> {
        return apiService.deleteMenuItemForBatch(menuItemId, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun printMenuItemsReport(menuItems: List<TblMenuItemResponse>, paperWidth: Int): Response<ResponseBody> {
        return apiService.printMenuItems(paperWidth, menuItems, sessionManager.getCompanyCode() ?: "")
    }

    suspend fun getOrderBy(): Map<String, Long> {
        val response = apiService.getMenuItemOrderBy(sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: emptyMap()
        } else {
            throw Exception("Failed to get OrderBy: ${response.message()}")
        }
    }

    suspend fun getNextMenuItemCode(): String {
        return try {
            val response = apiService.getNextMenuItemCode(sessionManager.getCompanyCode() ?: "")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun checkMenuItemExists(menuItemName: String): ApiResponse<Boolean> {
        return try {
            apiService.checkMenuItemExists(menuItemName,  sessionManager.getCompanyCode() ?: "").body()!!
        } catch (e: Exception) {
            ApiResponse(false, e.message.toString(), false)
        }
    }

    suspend fun importMenuItems(file: MultipartBody.Part): String {
        val response = apiService.importMenuItems(file, sessionManager.getCompanyCode() ?: "")
        if (response.isSuccessful) {
            return response.body() ?: "Import completed"
        } else {
            throw Exception("Failed to import  items: ${response.message()}")
        }
    }
}
