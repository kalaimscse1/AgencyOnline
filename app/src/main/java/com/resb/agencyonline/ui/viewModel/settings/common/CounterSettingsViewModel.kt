package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.TblCounter
import com.resb.agencyonline.ui.repository.settings.CounterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CounterSettingsViewModel @Inject constructor(
    private val counterRepository: CounterRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Separate state for all items and filtered items
    private val _counters = MutableStateFlow<List<TblCounter>>(emptyList())
    val counters: StateFlow<List<TblCounter>> = _counters.asStateFlow()

    private val _filteredCounters = MutableStateFlow<List<TblCounter>>(emptyList())
    val filteredCounters: StateFlow<List<TblCounter>> = _filteredCounters.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val counters: List<TblCounter>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadCounters() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val counters = counterRepository.getAllCounters()
                val filtered = counters.filter { it.counter_name != "--" }.sortedBy { it.counter_name }
                _counters.value = filtered
                _filteredCounters.value = filtered
                _uiState.value = UiState.Success(filtered)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // Search functionality
    fun searchCounters(query: String) {
        val allItems = _counters.value
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter {
                it.counter_name.contains(query, ignoreCase = true)
                        || it.counter_id.toString().contains(query, ignoreCase = true)
            }
        }
        _filteredCounters.value = filtered
    }

    suspend fun getNextCounterCode(): String {
        return counterRepository.getNextCounterCode()
    }

    fun addCounter(counter: TblCounter) {
        viewModelScope.launch {
            try {
                // Check if counter already exists
                val checkResponse: ApiResponse<Boolean> = counterRepository.checkCounterExists(counter.counter_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with insert
                    val nextCode = counterRepository.getNextCounterCode()
                    val newCounter = counterRepository.createCounter(counter.copy(counter_id = nextCode))
                    if (newCounter != null) {
                        _successMessage.value = "Counter added successfully"
                        loadCounters()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Counter already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add counter"
            }
        }
    }

    fun updateCounter(counter: TblCounter) {
        viewModelScope.launch {
            try {
                val updatedCounter = counterRepository.updateCounter(counter)
                if (updatedCounter != 0) {
                    _successMessage.value = "Counter updated successfully"
                    loadCounters()
                } else {
                    _errorMessage.value = "Failed to update counter"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update counter"
            }
        }
    }

    suspend fun deleteCounter(id: Long): String {
        val res = counterRepository.deleteCounter(id)
        loadCounters()
        return if (res.isSuccessful) {"Counter deleted successfully" } else {
           res.message()
        }
    }

    // Real-time check if counter name exists
    suspend fun checkCounterNameExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = counterRepository.checkCounterExists(name)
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