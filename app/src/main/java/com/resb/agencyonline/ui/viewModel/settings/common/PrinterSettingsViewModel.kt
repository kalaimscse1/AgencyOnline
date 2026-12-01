package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.KitchenCategory
import com.resb.agencyonline.model.Printer
import com.resb.agencyonline.model.TblPrinterResponse
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.repository.master.MenuCategoryRepository
import com.resb.agencyonline.ui.repository.settings.PrinterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrinterSettingsViewModel @Inject constructor(
    private val printerRepository: PrinterRepository,
    private val menuCategoryRepository: MenuCategoryRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<PrinterSettingsUiState>(PrinterSettingsUiState.Loading)
    val uiState: StateFlow<PrinterSettingsUiState> = _uiState.asStateFlow()

    private val _kitchenCategories = MutableStateFlow<List<KitchenCategory>>(emptyList())
    val kitchenCategories: StateFlow<List<KitchenCategory>> = _kitchenCategories.asStateFlow()

    private val _printerType = MutableStateFlow(sessionManager.getPrinterType())
    val printerType: StateFlow<String> = _printerType.asStateFlow()

    private val _paperWidth = MutableStateFlow(sessionManager.getPaperWidth())
    val paperWidth: StateFlow<Int> = _paperWidth.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    sealed class PrinterSettingsUiState {
        object Loading : PrinterSettingsUiState()
        data class Success(val printers: List<TblPrinterResponse>) : PrinterSettingsUiState()
        data class Error(val message: String) : PrinterSettingsUiState()
    }

    fun loadPrinters() {
        viewModelScope.launch {
            _uiState.value = PrinterSettingsUiState.Loading
            try {
                val kitchenCategories = menuCategoryRepository.getAllKitchenCategories()
                val printers = printerRepository.getAllPrinters()
                _kitchenCategories.value = kitchenCategories
                _uiState.value = PrinterSettingsUiState.Success(printers)
            } catch (e: Exception) {
                _uiState.value = PrinterSettingsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun addPrinter(printer: Printer) {
        viewModelScope.launch {
            try {
                val newPrinter = printerRepository.createPrinter(printer)
                if (newPrinter != null) {
                    _successMessage.value = "Printer added successfully"
                    loadPrinters()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add printer"
            }
        }
    }

    fun updatePrinter(printer: Printer) {
        viewModelScope.launch {
            try {
                printerRepository.updatePrinter(printer)
                _successMessage.value = "Printer updated successfully"
                loadPrinters()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update printer"
            }
        }
    }

    fun deletePrinter(id: Long) {
        viewModelScope.launch {
            try {
                printerRepository.deletePrinter(id)
                _successMessage.value = "Printer deleted successfully"
                loadPrinters()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete printer"
            }
        }
    }

    fun savePrinterType(type: String) {
        sessionManager.savePrinterType(type)
        _printerType.value = type
    }

    fun savePaperWidth(width: Int) {
        sessionManager.savePaperWidth(width)
        _paperWidth.value = width
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}