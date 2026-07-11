package com.resb.agencyonline.ui.viewModel.settings.common.printer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.PrintSettings
import com.resb.agencyonline.ui.repository.settings.common.printer.PrintSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PrintSettingsUiState(
    val profiles: List<PrintSettings> = emptyList(),
    val activeProfile: PrintSettings? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class PrintSettingsViewModel @Inject constructor(
    private val repository: PrintSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrintSettingsUiState())
    val uiState: StateFlow<PrintSettingsUiState> = _uiState.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message = _message.asSharedFlow()

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val profiles = repository.getAll()
                _uiState.value = _uiState.value.copy(
                    profiles = profiles,
                    activeProfile = profiles.firstOrNull { it.isDefault } ?: profiles.firstOrNull(),
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun save(settings: PrintSettings) {
        viewModelScope.launch {
            try {
                if (settings.id == 0L) repository.create(settings) else repository.update(settings)
                _message.emit("Print profile saved")
                loadProfiles()
            } catch (e: Exception) {
                _message.emit("Error: ${e.message}")
            }
        }
    }

    fun delete(settings: PrintSettings) {
        viewModelScope.launch {
            try {
                repository.delete(settings.id)
                _message.emit("Profile deleted")
                loadProfiles()
            } catch (e: Exception) {
                _message.emit("Error: ${e.message}")
            }
        }
    }

    fun setDefault(id: Long) {
        viewModelScope.launch {
            try {
                val current = _uiState.value.profiles
                current.filter { it.isDefault && it.id != id }
                    .forEach { repository.update(it.copy(isDefault = false)) }
                val target = current.firstOrNull { it.id == id } ?: repository.getById(id)
                repository.update(target.copy(isDefault = true))
                _message.emit("Default profile updated")
                loadProfiles()
            } catch (e: Exception) {
                _message.emit("Error: ${e.message}")
            }
        }
    }

    suspend fun getById(id: Long): PrintSettings? {
        if (id == 0L) return null
        return _uiState.value.profiles.firstOrNull { it.id == id }
            ?: runCatching { repository.getById(id) }.getOrNull()
    }

    suspend fun getDefault(): PrintSettings? =
        _uiState.value.activeProfile
            ?: runCatching { repository.getAll().firstOrNull { it.isDefault } }.getOrNull()
}
