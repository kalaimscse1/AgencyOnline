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
                _uiState.value = UiState.Success(counters.filter { it.counter_name != "--" })
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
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
                    val newCounter = counterRepository.createCounter(counter)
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
                // Check if counter already exists (excluding current)
                val checkResponse: ApiResponse<Boolean> = counterRepository.checkCounterExists(counter.counter_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Does not exist, proceed with update
                    val updatedCounter = counterRepository.updateCounter(counter)
                    if (updatedCounter != 0) {
                        _successMessage.value = "Counter updated successfully"
                        loadCounters()
                    }
                } else {
                    // Already exists
                    _errorMessage.value = checkResponse.message ?: "Counter already exists"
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

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}