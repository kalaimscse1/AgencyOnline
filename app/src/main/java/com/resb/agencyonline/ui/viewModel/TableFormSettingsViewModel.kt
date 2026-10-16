package com.resb.agencyonline.ui.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.FormSettings
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TableFormSettingsState(
    val formName: String = "",
    val settings: List<FormSettings>? = null
)

@HiltViewModel
class TableFormSettingsViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _state = MutableStateFlow(TableFormSettingsState())
    val state: StateFlow<TableFormSettingsState> = _state.asStateFlow()

    private var requestedFormName: String? = null

    fun load(formName: String, forceRefresh: Boolean = false) {
        if (
            !forceRefresh &&
            requestedFormName == formName &&
            _state.value.settings != null
        ) return
        requestedFormName = formName
        _state.value = TableFormSettingsState(formName = formName)

        viewModelScope.launch {
            val settings = try {
                val tenant = sessionManager.getCompanyCode().orEmpty()
                    val response = apiService.getFormSettingsByFormName(formName, tenant)
                    if (response.isSuccessful) {
                        response.body().orEmpty().sortedBy { it.order_by }
                    } else {
                        emptyList()
                    }
            } catch (_: Exception) {
                emptyList()
            }
            if (requestedFormName == formName) {
                _state.value = TableFormSettingsState(formName, settings)
            }
        }
    }

    private fun normalize(value: String): String =
        value.filter(Char::isLetterOrDigit).uppercase()
}
