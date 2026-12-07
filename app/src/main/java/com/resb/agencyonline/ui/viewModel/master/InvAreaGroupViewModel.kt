package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblInvAreaGroup
import com.resb.agencyonline.ui.repository.master.InvAreaGroupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvAreaGroupViewModel @Inject constructor(
    private val invAreaGroupRepository: InvAreaGroupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _areaGroups = MutableStateFlow<List<TblInvAreaGroup>>(emptyList())
    val areaGroups: StateFlow<List<TblInvAreaGroup>> = _areaGroups.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val areaGroups: List<TblInvAreaGroup>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadAreaGroups() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val groups = invAreaGroupRepository.getAllInvAreaGroups().sortedBy { it.area_group_name }
                _areaGroups.value = groups
                _uiState.value = UiState.Success(groups)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun getNextAreaGroupCode(): String {
        return invAreaGroupRepository.getNextAreaGroupCode()
    }

    fun addAreaGroup(group: TblInvAreaGroup) {
        viewModelScope.launch {
            try {
                // Check if area group already exists
                val checkResponse: ApiResponse<Boolean> = invAreaGroupRepository.checkInvAreaGroupExists(group.area_group_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = invAreaGroupRepository.getNextAreaGroupCode()
                    val groupToInsert = if (group.area_group_id.isBlank()) {
                        group.copy(area_group_id = nextCode)
                    } else group

                    invAreaGroupRepository.createInvAreaGroup(groupToInsert)
                    _successMessage.value = "Area Group added successfully"
                    loadAreaGroups()
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Area Group already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add area group"
            }
        }
    }

    fun updateAreaGroup(group: TblInvAreaGroup) {
        viewModelScope.launch {
            try {
                invAreaGroupRepository.updateInvAreaGroup(group)
                _successMessage.value = "Area Group modified successfully"
                loadAreaGroups()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify area group"
            }
        }
    }

    fun deleteAreaGroup(id: String) {
        viewModelScope.launch {
            try {
                val response=  invAreaGroupRepository.deleteInvAreaGroup(id)
                when(response.code()){
                    in 200..299 ->{
                        loadAreaGroups()
                        _errorMessage.value = "Area Group deleted successfully"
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
                _errorMessage.value = e.message ?: "Failed to delete area group"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // Real-time check if area group name exists
    suspend fun checkAreaGroupExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = invAreaGroupRepository.checkInvAreaGroupExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}