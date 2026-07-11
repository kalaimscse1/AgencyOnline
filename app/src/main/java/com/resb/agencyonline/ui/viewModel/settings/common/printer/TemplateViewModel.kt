package com.resb.agencyonline.ui.viewModel.settings.common.printer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.TemplateType
import com.resb.agencyonline.ui.repository.settings.common.printer.PrintTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TemplateUiState(
    val templates: List<DocumentTemplate> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val selectedType: TemplateType? = null
)

@HiltViewModel
class TemplateViewModel @Inject constructor(
    private val repository: PrintTemplateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TemplateUiState())
    val uiState: StateFlow<TemplateUiState> = _uiState.asStateFlow()

    private val _saveSuccess = MutableSharedFlow<String>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    // Handoff of the in-progress section order between CreateTemplateScreen and
    // SectionOrderEditorScreen (which are separate nav destinations).
    private val _pendingSectionOrder = MutableStateFlow<String?>(null)
    val pendingSectionOrder: StateFlow<String?> = _pendingSectionOrder.asStateFlow()

    init {
        loadTemplates()
    }

    fun loadTemplates() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val templates = repository.getAll(_uiState.value.selectedType)
                _uiState.value = _uiState.value.copy(templates = templates, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun filterByType(type: TemplateType?) {
        _uiState.value = _uiState.value.copy(selectedType = type)
        loadTemplates()
    }

    fun save(template: DocumentTemplate) {
        viewModelScope.launch {
            try {
                if (template.id == 0L) repository.create(template) else repository.update(template)
                _saveSuccess.emit("Template saved successfully")
                loadTemplates()
            } catch (e: Exception) {
                _saveSuccess.emit("Error: ${e.message}")
            }
        }
    }

    fun delete(template: DocumentTemplate) {
        viewModelScope.launch {
            try {
                repository.delete(template.id)
                _saveSuccess.emit("Template deleted")
                loadTemplates()
            } catch (e: Exception) {
                _saveSuccess.emit("Error: ${e.message}")
            }
        }
    }

    fun duplicate(template: DocumentTemplate) {
        viewModelScope.launch {
            try {
                repository.create(
                    template.copy(id = 0L, name = "${template.name} (Copy)", isDefault = false)
                )
                _saveSuccess.emit("Template duplicated")
                loadTemplates()
            } catch (e: Exception) {
                _saveSuccess.emit("Error: ${e.message}")
            }
        }
    }

    fun setDefault(id: Long, type: TemplateType) {
        viewModelScope.launch {
            try {
                val current = _uiState.value.templates
                current.filter { it.templateType == type && it.isDefault && it.id != id }
                    .forEach { repository.update(it.copy(isDefault = false)) }
                val target = current.firstOrNull { it.id == id } ?: repository.getById(id)
                repository.update(target.copy(isDefault = true))
                _saveSuccess.emit("Default template updated")
                loadTemplates()
            } catch (e: Exception) {
                _saveSuccess.emit("Error: ${e.message}")
            }
        }
    }

    suspend fun getById(id: Long): DocumentTemplate? {
        if (id == 0L) return null
        return _uiState.value.templates.firstOrNull { it.id == id }
            ?: runCatching { repository.getById(id) }.getOrNull()
    }

    fun commitSectionOrder(order: String) {
        _pendingSectionOrder.value = order
    }

    fun clearPendingSectionOrder() {
        _pendingSectionOrder.value = null
    }
}
