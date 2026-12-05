package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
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

    // Separate state for all items and filtered items
    private val _units = MutableStateFlow<List<TblUnit>>(emptyList())
    val units: StateFlow<List<TblUnit>> = _units.asStateFlow()

    private val _filteredUnits = MutableStateFlow<List<TblUnit>>(emptyList())
    val filteredUnits: StateFlow<List<TblUnit>> = _filteredUnits.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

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
                val filtered = units.filter { it.unit_name != "--" }.sortedBy { it.unit_name }
                _units.value = filtered
                _filteredUnits.value = filtered
                _uiState.value = UiState.Success(filtered)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchUnits(query: String) {
        val allItems = _units.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.unit_name.contains(query, ignoreCase = true)
                        || it.unit_id.contains(query, ignoreCase = true)
            }
        }
        _filteredUnits.value = filtered
    }

    suspend fun getNextUnitCode(): String {
        return unitRepository.getNextUnitCode()
    }

    fun addUnit(unit: TblUnit) {
        viewModelScope.launch {
            try {
                // Check if unit already exists
                val checkResponse: ApiResponse<Boolean> = unitRepository.checkUnitExists(unit.unit_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val currentUnits = (_uiState.value as? UiState.Success)?.units ?: emptyList()
                    val maxId = currentUnits.mapNotNull { it.unit_id.toLongOrNull() }.maxOrNull() ?: 0L
                    val nextId = (maxId + 1).toString()

                    val unitToInsert = if (unit.unit_id.isBlank() || unit.unit_id == "0") {
                        unit.copy(unit_id = nextId)
                    } else unit

                    val newUnit = unitRepository.createUnit(unitToInsert)
                    if (newUnit != null) {
                        _successMessage.value = "Unit added successfully"
                        loadUnits()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Unit already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add unit"
            }
        }
    }

    fun updateUnit(unit: TblUnit) {
        viewModelScope.launch {
            try {
                val updatedUnit = unitRepository.updateUnit(unit)
                if (updatedUnit != null) {
                    _successMessage.value = "Unit modified successfully"
                    loadUnits()
                } else {
                    _errorMessage.value = "Failed to modify unit"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify unit"
            }
        }
    }

    fun deleteUnit(id: String) {
        viewModelScope.launch {
            try {
                val success = unitRepository.deleteUnit(id)
                if (success) {
                    _successMessage.value = "Unit deleted successfully"
                    loadUnits()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete unit"
            }
        }
    }

    // Real-time check if unit name exists
    suspend fun checkUnitNameExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = unitRepository.checkUnitExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}