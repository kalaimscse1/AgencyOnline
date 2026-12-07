package com.resb.agencyonline.ui.viewModel.master

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.ApiResponse
import com.resb.agencyonline.model.Scheme
import com.resb.agencyonline.ui.repository.master.SchemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SchemeViewModel @Inject constructor(
    private val schemeRepository: SchemeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _schemes = MutableStateFlow<List<Scheme>>(emptyList())
    val schemes: StateFlow<List<Scheme>> = _schemes.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class UiState {
        object Loading : UiState()
        data class Success(val schemes: List<Scheme>) : UiState()
        data class Error(val message: String) : UiState()
    }

    fun loadSchemes() {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading
                val schemes = schemeRepository.getAllSchemes()
                _schemes.value = schemes
                _uiState.value = UiState.Success(schemes)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun getNextSchemeCode(): String {
        return schemeRepository.getNextSchemeCode()
    }

    fun addScheme(scheme: Scheme) {
        viewModelScope.launch {
            try {
                // Check if scheme already exists
                val checkResponse: ApiResponse<Boolean> = schemeRepository.checkSchemeExists(scheme.scheme_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Scheme does not exist, proceed with insert
                    val nextCode = schemeRepository.getNextSchemeCode()
                    val schemeToInsert = if (scheme.scheme_id.isBlank()) {
                        scheme.copy(scheme_id = nextCode)
                    } else scheme

                    schemeRepository.createScheme(schemeToInsert)
                    _successMessage.value = "Scheme added successfully"
                    loadSchemes()
                } else {
                    // Scheme already exists
                    _errorMessage.value = checkResponse.message ?: "Scheme already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add scheme"
            }
        }
    }

    fun updateScheme(scheme: Scheme) {
        viewModelScope.launch {
            try {
                // Check if scheme already exists (excluding current scheme)
                val checkResponse: ApiResponse<Boolean> = schemeRepository.checkSchemeExists(scheme.scheme_name)
                if (checkResponse.success && checkResponse.data == true) {
                    // Scheme does not exist, proceed with update
                    schemeRepository.updateScheme(scheme)
                    _successMessage.value = "Scheme modified successfully"
                    loadSchemes()
                } else {
                    // Scheme already exists
                    _errorMessage.value = checkResponse.message ?: "Scheme already exists"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to modify scheme"
            }
        }
    }

    fun deleteScheme(id: String) {
        viewModelScope.launch {
            try {
                val response=  schemeRepository.deleteScheme(id)
                when(response.code()){
                    in 200..299 ->{
                        loadSchemes()
                        _errorMessage.value = "Scheme deleted successfully"
                    }
                    400 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    401 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    409 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    404 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    500 -> {
                        _errorMessage.value = response.errorBody()?.string()
                    }
                    else -> {
                        _errorMessage.value = "${response.code()} : ${response.message()}"
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete scheme"
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // Real-time check if scheme name exists
    suspend fun checkSchemeExists(name: String): Boolean {
        try {
            val checkResponse: com.resb.agencyonline.model.ApiResponse<Boolean> = schemeRepository.checkSchemeExists(name)
            // Returns true if exists, false if not exists
            return checkResponse.success && checkResponse.data == true
        } catch (e: Exception) {
            return false
        }
    }
}