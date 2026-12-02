package com.resb.agencyonline.ui.repository.master


import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblGroupDetails
import com.resb.agencyonline.model.TblGroupNature
import com.resb.agencyonline.model.TblGroupRequest
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import javax.inject.Inject

class GroupRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getGroups(): List<TblGroupDetails>? {
        return try {
            apiService.getAllGroups(sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getGroupById(groupId: String): TblGroupDetails? {
        return try {
            apiService.getGroupById(groupId, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createGroup(group: TblGroupRequest): TblGroupDetails? {
        return try {
            apiService.createGroup(group, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateGroup(groupId: String, group: TblGroupRequest): Boolean? {
        return try {
            apiService.updateGroup(groupId, group, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteGroup(groupId: String): Boolean? {
        return try {
            apiService.deleteGroup(groupId, sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getGroupNatures():List<TblGroupNature>?{
        return try {
            apiService.getGroupNatures(sessionManager.getCompanyCode()?:"").body()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getOrderBy(): Map<String, Long>{
        val response = apiService.getMaxOrderBy(sessionManager.getCompanyCode()?:"")
        if (response.isSuccessful) {
            return response.body() ?: emptyMap()
        }
        else{
            throw Exception("Failed to get OrderBy: ${response.message()}")
        }
    }

    suspend fun checkExists(groupName:String): ApiResponse<Boolean> {
        return try {
            apiService.checkExistsOrNotGroup(groupName, sessionManager.getCompanyCode()?:"").body()!!
        }catch (e:Exception){
            ApiResponse(
                false,
                message ="",
                data = false
            )
        }
    }

    suspend fun getNextGroupCode(): String {
        return try {
            val response = apiService.getNextGroupCode(sessionManager.getCompanyCode()?:"")
            if (response.isSuccessful) {
                response.body()?.get("nextCode") ?: ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }
}