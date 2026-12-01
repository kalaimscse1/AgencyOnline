package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.TblConfiguration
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
class ConfigurationSettingsViewModel @Inject constructor(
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
        data class Success(val configurations: List<TblConfiguration>, val formNames: List<String>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadConfigurations() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                if (tenantId.isBlank()) {
                    _uiState.value = UiState.Error("No company selected")
                    return@launch
                }
                val response = apiService.getAllConfigurations(tenantId)
                if (response.isSuccessful) {
                    val list = response.body().orEmpty().sortedWith(
                        compareBy<TblConfiguration> { it.formname }.thenBy { it.order }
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

    fun addConfiguration(config: TblConfiguration) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.createConfiguration(config, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Configuration created successfully"
                    loadConfigurations()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to create configuration"
            }
        }
    }

    fun updateConfiguration(id: Long, config: TblConfiguration) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.updateConfiguration(id, config, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Configuration updated successfully"
                    loadConfigurations()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update configuration"
            }
        }
    }

    fun deleteConfiguration(id: Long) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val response = apiService.deleteConfigurationById(id, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Configuration deleted successfully"
                    loadConfigurations()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete configuration"
            }
        }
    }

    fun toggleAns(config: TblConfiguration, newAns: Boolean) {
        viewModelScope.launch {
            try {
                val tenantId = sessionManager.getCompanyCode().orEmpty()
                val updated = config.copy(ans = newAns)
                val response = apiService.updateConfiguration(config.config_id, updated, tenantId)
                if (response.isSuccessful) {
                    _successMessage.value = "Configuration updated"
                    loadConfigurations()
                } else {
                    _errorMessage.value = response.failureMessage()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error updating configuration"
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