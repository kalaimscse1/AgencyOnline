package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.TblUnit
import com.resb.agencyonline.ui.repository.settings.UnitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UnitSettingsViewModel @Inject constructor(
    private val unitRepository: UnitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val units: List<TblUnit>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadUnits() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val units = unitRepository.getAllUnits()
                _uiState.value = UiState.Success(units.filter { it.unit_name != "--" })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun getNextUnitCode(): String {
        return unitRepository.getNextUnitCode()
    }

    fun addUnit(unit: TblUnit) {
        viewModelScope.launch {
            try {
                val currentUnits = (_uiState.value as? UiState.Success)?.units ?: emptyList()
                val maxId = currentUnits.mapNotNull { it.unit_id.toLongOrNull() }.maxOrNull() ?: 0L
                val nextId = (maxId + 1).toString()

                val unitToInsert = if (unit.unit_id.isBlank() || unit.unit_id == "0") {
                    unit.copy(unit_id = nextId)
                } else unit

                val newUnit = unitRepository.createUnit(unitToInsert)
                if (newUnit != null) {
                    loadUnits()
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to add unit")
            }
        }
    }

    fun updateUnit(unit: TblUnit) {
        viewModelScope.launch {
            try {
                val updatedUnit = unitRepository.updateUnit(unit)
                if (updatedUnit != null) {
                    loadUnits()
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to update unit")
            }
        }
    }

    fun deleteUnit(id: String) {
        viewModelScope.launch {
            try {
                val success = unitRepository.deleteUnit(id)
                if (success) {
                    loadUnits()
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to delete unit")
            }
        }
    }
}