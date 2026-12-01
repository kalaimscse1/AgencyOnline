package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.TblSettings
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import retrofit2.Response

@HiltViewModel
class TblSettingsViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _formNames = MutableStateFlow<List<String>>(emptyList())
    val formNames: StateFlow<List<String>> = _formNames.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val settings: List<TblSettings>, val formNames: List<String>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadSettings() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                if (tenantId.isBlank()) {
                    _uiState.value = UiState.Error("No company selected")
                    return@launch
                }
                val response = apiService.getAllTblSettings(tenantId)
                if (response.isSuccessful) {
                    val list = response.body().orEmpty().sortedWith(
                        compareBy<TblSettings> { it.formname }.thenBy { it.field }
                    )
                    val names = list.map { it.formname }.distinct().sorted()
                    _formNames.value = names
                    _uiState.value = UiState.Success(list, names)
                } else {
                    _uiState.value = UiState.Error(response.failureMessage())
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to connect to server")
            }
        }
    }

    fun addSetting(setting: TblSettings) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.createTblSettings(setting, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Setting created successfully"
                    loadSettings()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to create setting"
            }
        }
    }

    fun updateSetting(id: Long, setting: TblSettings) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.updateTblSettings(id, setting, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Setting updated successfully"
                    loadSettings()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update setting"
            }
        }
    }

    fun deleteSetting(id: Long) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.deleteTblSettingsById(id, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Setting deleted successfully"
                    loadSettings()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete setting"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}

private fun <T> Response<T>.failureMessage(): String =
    errorBody()?.string()?.takeIf { it.isNotBlank() } ?: message().ifBlank { "Request failed" }