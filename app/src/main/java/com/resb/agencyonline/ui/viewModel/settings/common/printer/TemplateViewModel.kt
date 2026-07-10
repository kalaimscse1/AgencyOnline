package com.vyapar.printapp.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vyapar.printapp.data.database.AppDatabase
import com.vyapar.printapp.data.entities.DocumentTemplate
import com.vyapar.printapp.data.entities.TemplateType
import com.vyapar.printapp.data.repository.TemplateRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TemplateUiState(
    val templates: List<DocumentTemplate> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val selectedType: TemplateType? = null,
    val saveSuccess: Boolean = false
)

class TemplateViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = TemplateRepository(
        AppDatabase.getInstance(application).templateDao()
    )

    private val _selectedType = MutableStateFlow<TemplateType?>(null)

    val uiState: StateFlow<TemplateUiState> = _selectedType
        .flatMapLatest { type ->
            val flow = if (type == null) repo.allTemplates else repo.getByType(type)
            flow.map { list -> TemplateUiState(templates = list, isLoading = false, selectedType = type) }
        }
        .catch { e -> emit(TemplateUiState(isLoading = false, error = e.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TemplateUiState())

    private val _saveSuccess = MutableSharedFlow<String>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    fun filterByType(type: TemplateType?) {
        _selectedType.value = type
    }

    fun save(template: DocumentTemplate) = viewModelScope.launch {
        try {
            if (template.id == 0L) repo.insert(template)
            else repo.update(template)
            _saveSuccess.emit("Template saved successfully")
        } catch (e: Exception) {
            _saveSuccess.emit("Error: ${e.message}")
        }
    }

    fun delete(template: DocumentTemplate) = viewModelScope.launch {
        repo.delete(template)
    }

    fun duplicate(template: DocumentTemplate) = viewModelScope.launch {
        repo.duplicate(template)
    }

    fun setDefault(id: Long, type: TemplateType) = viewModelScope.launch {
        repo.setDefault(id, type)
    }

    suspend fun getById(id: Long): DocumentTemplate? = repo.getById(id)

    // ── Section-order handoff between CreateTemplateScreen and SectionOrderEditorScreen ──
    // The editor writes here; CreateTemplateScreen observes to pick up the result.
    private val _pendingSectionOrder = MutableStateFlow<String?>(null)
    val pendingSectionOrder: StateFlow<String?> = _pendingSectionOrder.asStateFlow()

    fun commitSectionOrder(order: String) { _pendingSectionOrder.value = order }
    fun clearPendingSectionOrder() { _pendingSectionOrder.value = null }
}
