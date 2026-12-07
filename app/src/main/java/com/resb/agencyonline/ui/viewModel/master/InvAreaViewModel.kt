package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblInvAreaGroup
import com.resb.agencyonline.model.TblInvAreaRequest
import com.resb.agencyonline.model.TblInvAreaResponse
import com.resb.agencyonline.ui.repository.master.InvAreaRepository
import com.resb.agencyonline.ui.repository.master.InvAreaGroupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvAreaViewModel @Inject constructor(
    private val invAreaRepository: InvAreaRepository,
    private val invAreaGroupRepository: InvAreaGroupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _areas = MutableStateFlow<List<TblInvAreaResponse>>(emptyList())
    val areas: StateFlow<List<TblInvAreaResponse>> = _areas.asStateFlow()

    private val _areaGroups = MutableStateFlow<List<TblInvAreaGroup>>(emptyList())
    val areaGroups: StateFlow<List<TblInvAreaGroup>> = _areaGroups.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val areas: List<TblInvAreaResponse>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadAreas() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val areas = invAreaRepository.getAllInvAreas().sortedBy { it.area_name }
                _areas.value = areas
                _uiState.value = UiState.Success(areas)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadAreaGroups() {
        viewModelScope.launch {
            try {
                val groups = invAreaGroupRepository.getAllInvAreaGroups()
                _areaGroups.value = groups
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    suspend fun getNextAreaCode(): String {
        return invAreaRepository.getNextAreaCode()
    }

    fun addArea(request: TblInvAreaRequest) {
        viewModelScope.launch {
            try {
                // Check if area already exists for this area group
                val checkResponse: ApiResponse<Boolean> = invAreaRepository.checkInvAreaExists(request.area_name, request.area_group_id)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = invAreaRepository.getNextAreaCode()
                    val areaToInsert = if (request.area_id.isBlank()) {
                        request.copy(area_id = nextCode)
                    } else request

                    invAreaRepository.createInvArea(areaToInsert)
                    _successMessage.value = "Area added successfully"
                    loadAreas()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Area already exists in this group"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add area"
            }
        }
    }

    fun updateArea(request: TblInvAreaRequest) {
        viewModelScope.launch {
            try {
                invAreaRepository.updateInvArea(request)
                _successMessage.value = "Area modified successfully"
                loadAreas()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify area"
            }
        }
    }

    fun deleteArea(id: String) {
        viewModelScope.launch {
            try {
                val response=  invAreaRepository.deleteInvArea(id)
                when(response.code()){
                    in 200..299 ->{
                        loadAreaGroups()
                        _errorMessage.value = "Area deleted successfully"
                    }
                    400 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    401 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    409 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    404 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    500 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    else -> {
                        _errorMessage.value = "${response.code()} : ${response.message()}"
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete area"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // Real-time check if area name exists
    suspend fun checkAreaExists(name: String, areaGroupId: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = invAreaRepository.checkInvAreaExists(name, areaGroupId)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}