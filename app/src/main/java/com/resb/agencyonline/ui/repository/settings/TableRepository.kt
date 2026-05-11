package com.resb.agencyonline.ui.repository.settings

import com.resb.agencyonline.model.Table
import com.resb.agencyonline.model.TableStatusResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.collections.map
import kotlin.let
import kotlin.text.isBlank
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.model.Area
import com.resb.agencyonline.model.TblTable
import timber.log.Timber

@Singleton
class TableRepository @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun getAllTables(): Flow<List<Table>> = flow {
        try {
            val response = apiService.getAllTables(
                sessionManager.getCompanyCode() ?: ""
            )

            if (response.isSuccessful) {
                emit(response.body() ?: emptyList())
            } else {
                throw Exception("Failed to fetch table: ${response.message()}")
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun getActiveTables(): Flow<List<TableStatusResponse>> = flow {
        try {
            val response = apiService.getActiveTables(
                sessionManager.getCompanyCode() ?: ""
            )

            if (response.isSuccessful) {
                emit(response.body() ?: emptyList())
            } else {
                throw Exception("Failed to fetch table: ${response.message()}")
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun deleteTable(tableId: Int) {
        val response = apiService.deleteTable(
            tableId,
            sessionManager.getCompanyCode() ?: ""
        )

        if (!response.isSuccessful) {
            throw Exception("Failed to delete table: ${response.message()}")
        }
    }

    suspend fun getAllAreas(): List<Area> {
        return try {
            val response = apiService.getAllAreas(
                sessionManager.getCompanyCode() ?: ""
            )

            if (response.isSuccessful) {
                response.body() ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Timber.e(e)
            emptyList()
        }
    }

    fun getTablesBySection(section: Long): Flow<List<TableStatusResponse>> = flow {
        try {
            val response = apiService.getTablesBySection(
                section,
                sessionManager.getCompanyCode() ?: ""
            )

            if (response.isSuccessful) {
                emit(response.body() ?: emptyList())
            } else {
                throw Exception("Failed to fetch tables: ${response.message()}")
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun updateTableStatus(
        tableId: Long,
        status: String
    ): Boolean {
        return try {
            val response = apiService.updateTableStatus(
                tableId,
                status,
                sessionManager.getCompanyCode() ?: ""
            )

            response.isSuccessful
        } catch (e: Exception) {
            Timber.e(e, "Error updating table status")
            false
        }
    }

    suspend fun getstatus(tableId: Long): String {
        val data = apiService.getTablesByStatus(
            tableId,
            sessionManager.getCompanyCode() ?: ""
        )

        return data.is_ac
    }

    suspend fun insertTable(table: TblTable) {
        try {

            if (table.table_name.isBlank()) {
                throw IllegalArgumentException("Table name cannot be empty")
            }

            val response = apiService.createTable(
                table,
                sessionManager.getCompanyCode() ?: ""
            )

            if (!response.isSuccessful) {
                throw Exception("Failed to create table: ${response.message()}")
            }

        } catch (e: Exception) {
            Timber.e(e, "Failed to insert table")
            throw e
        }
    }

    suspend fun updateTable(table: TblTable) {
        try {

            val response = apiService.updateTable(
                table.table_id,
                table,
                sessionManager.getCompanyCode() ?: ""
            )

            if (!response.isSuccessful) {
                throw Exception("Failed to update table: ${response.message()}")
            }

        } catch (e: Exception) {
            Timber.e(e, "Failed to update table")
            throw e
        }
    }

    suspend fun updateTableOpenStatus(
        tableId: Long,
        status: Boolean
    ): Boolean {
        return try {

            val response = apiService.updateTableOpenStatus(
                tableId,
                status,
                sessionManager.getCompanyCode() ?: ""
            )

            response.isSuccessful

        } catch (e: Exception) {
            Timber.e(e, "Failed to update table open status")
            false
        }
    }

    suspend fun deleteTable(lng: Long) {
        try {

            val response = apiService.deleteTable(
                lng,
                sessionManager.getCompanyCode() ?: ""
            )

            if (!response.isSuccessful) {
                throw Exception("Failed to delete table")
            }

        } catch (e: Exception) {
            Timber.e(e, "Failed to delete table")
            throw e
        }
    }


}
