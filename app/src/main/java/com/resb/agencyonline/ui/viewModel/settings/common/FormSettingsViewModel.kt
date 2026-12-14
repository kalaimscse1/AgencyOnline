package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.FormSettings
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
class FormSettingsViewModel @Inject constructor(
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
        data class Success(val settings: List<FormSettings>, val selectedFormName: String?) : UiState()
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
                val response = apiService.getAllFormSettings(tenantId)
                if (response.isSuccessful) {
                    val allSettings = response.body().orEmpty()
                    val names = allSettings.map { it.form_name }.filter { it.isNotBlank() }.distinct().sorted()
                    _formNames.value = names
                    val activeName = names.firstOrNull()
                    val settings = activeName?.let { getSettingsForForm(it) }.orEmpty()
                    _uiState.value = UiState.Success(settings, activeName)
                } else {
                    _uiState.value = UiState.Error(response.failureMessage())
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    private suspend fun getSettingsForForm(formName: String): List<FormSettings> {
        val tenantId = sessionManager.getCompanyCode().orEmpty()
        val response = apiService.getFormSettingsByFormName(formName, tenantId)
        if (response.code() == 404) return emptyList()
        if (!response.isSuccessful) {
            throw IllegalStateException(response.failureMessage())
        }
        return response.body().orEmpty().sortedBy { it.order_by }
    }

    fun loadSettingsForForm(formName: String) {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val settings = getSettingsForForm(formName)
                _uiState.value = UiState.Success(settings, formName)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun addSetting(setting: FormSettings) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.createFormSettings(setting, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Column setting added successfully"
                    loadSettingsForForm(setting.form_name)
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add column setting"
            }
        }
    }

    fun updateSetting(id: Long, setting: FormSettings) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.updateFormSettings(id, setting, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Column setting updated successfully"
                    loadSettingsForForm(setting.form_name)
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update column setting"
            }
        }
    }

    fun deleteSetting(id: Long, formName: String) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.deleteFormSettingsById(id, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Column setting deleted successfully"
                    loadSettingsForForm(formName)
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete column setting"
            }
        }
    }

    fun deleteForm(formName: String) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.deleteFormSettingsByFormName(formName, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Form layout deleted successfully"
                    loadSettings()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete form layout"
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