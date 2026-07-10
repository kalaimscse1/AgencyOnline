package com.vyapar.printapp.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.PrintSettings
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PrintSettingsUiState(
    val profiles: List<PrintSettings> = emptyList(),
    val activeProfile: PrintSettings? = null,
    val isLoading: Boolean = true,
    val message: String? = null
)

class PrintSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PrintSettingsRepository(
        AppDatabase.getInstance(application).printSettingsDao()
    )

    val uiState: StateFlow<PrintSettingsUiState> = combine(
        repo.allProfiles,
        repo.defaultSettings
    ) { profiles, default ->
        PrintSettingsUiState(profiles = profiles, activeProfile = default, isLoading = false)
    }
        .catch { emit(PrintSettingsUiState(isLoading = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrintSettingsUiState())

    private val _message = MutableSharedFlow<String>()
    val message = _message.asSharedFlow()

    fun save(settings: PrintSettings) = viewModelScope.launch {
        try {
            if (settings.id == 0L) repo.insert(settings)
            else repo.update(settings)
            _message.emit("Print profile saved")
        } catch (e: Exception) {
            _message.emit("Error: ${e.message}")
        }
    }

    fun delete(settings: PrintSettings) = viewModelScope.launch {
        repo.delete(settings)
        _message.emit("Profile deleted")
    }

    fun setDefault(id: Long) = viewModelScope.launch {
        repo.setDefault(id)
        _message.emit("Default profile updated")
    }

    suspend fun getById(id: Long): PrintSettings? = repo.getDefault()
    suspend fun getDefault(): PrintSettings? = repo.getDefault()
}
