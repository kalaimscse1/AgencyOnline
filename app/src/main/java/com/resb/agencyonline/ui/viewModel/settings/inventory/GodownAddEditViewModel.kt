package com.resb.agencyonline.ui.viewModel.settings.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblGodown
import com.resb.agencyonline.ui.repository.settings.inventory.GodownRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GodownAddEditViewModel @Inject constructor(
    private val godownRepository: GodownRepository
) : ViewModel() {

    private val _godowns = MutableStateFlow<List<TblGodown>>(emptyList())
    val godowns: StateFlow<List<TblGodown>> = _godowns.asStateFlow()

    private val _loading = MutableStateFlow<Boolean>(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _godown = MutableStateFlow<TblGodown?>(null)
    val godown: StateFlow<TblGodown?> = _godown.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _checkingExists = MutableStateFlow<Boolean>(false)
    val checkingExists: StateFlow<Boolean> = _checkingExists.asStateFlow()

    fun loadGodowns() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val godowns = godownRepository.getAllGodowns()
                _godowns.value = godowns
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error loading godowns"
            } finally {
                _loading.value = false
            }
        }
    }

    fun loadGodownForEdit(godownId: String) {
        viewModelScope.launch {
            _loading.value = true
            try {
                val godown = godownRepository.getGodownById(godownId)
                _godown.value = godown
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error loading godown"
            } finally {
                _loading.value = false
            }
        }
    }

    suspend fun getNextGodownCode(): String {
        return godownRepository.getNextGodownCode()
    }

    suspend fun getMaxOrderByGodown(): Long {
        return godownRepository.getMaxOrderByGodown()
    }

    suspend fun checkGodownExists(godownName: String): Boolean {
        _checkingExists.value = true
        try {
            val checkResponse: ApiResponse<Boolean> = godownRepository.checkGodownExists(godownName)
            val exists = checkResponse.success && checkResponse.data == true
            _checkingExists.value = false
            return !exists
        } catch (e: Exception) {
            _checkingExists.value = false
            return false
        }
    }

    suspend fun saveGodown(godown: TblGodown, isEdit: Boolean): Boolean {
        try {
            val result = if (!isEdit) {
                godownRepository.createGodown(godown)
            } else {
                godownRepository.updateGodown(godown.godown_id, godown)
            }
            if (result != null) {
                _successMessage.value = "Godown saved successfully"
                return true
            } else {
                _errorMessage.value = "Save failed"
                return false
            }
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "Failed to save godown"
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}