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

    fun load(formName: String) {
        if (requestedFormName == formName) return
        requestedFormName = formName
        _state.value = TableFormSettingsState(formName = formName)

        viewModelScope.launch {
            val settings = try {
                val tenant = sessionManager.getCompanyCode().orEmpty()
                val exactNamedForms = setOf(
                    "ITEMSALES",
                    "ITEMPURCHASE",
                    "PHYSICALSTOCK",
                    "STOCKJOURNAL",
                    "ITEMSALESRETURN",
                    "ITEMPURCHASERETURN"
                )
                if (normalize(formName) in exactNamedForms) {
                    val response = apiService.getFormSettingsByFormName(formName, tenant)
                    if (response.isSuccessful) {
                        response.body().orEmpty().sortedBy { it.order_by }
                    } else {
                        emptyList()
                    }
                } else {
                    val response = apiService.getAllFormSettings(tenant)
                    if (response.isSuccessful) {
                        val allSettings = response.body().orEmpty()
                        val requestedName = normalize(formName)
                        val exactSettings = allSettings.filter {
                            normalize(it.form_name) == requestedName
                        }
                        val fallbackNames = when {
                            requestedName in setOf("SALESRECEIPT", "RECEIPT", "CREATERECEIPT", "SALESRECEIPTITEM", "ITEMSALES", "SALES") ->
                                setOf("SALESRECEIPT", "RECEIPT", "CREATERECEIPT", "SALESRECEIPTITEM", "ITEMSALES", "SALES")
                            requestedName in setOf("ITEMPURCHASE", "PURCHASE", "PURCHASEITEM") ->
                                setOf("ITEMPURCHASE", "PURCHASE", "PURCHASEITEM")
                            requestedName in setOf("SALESRETURN", "SALESRTN", "SALESRETURNITEM") ->
                                setOf("SALESRETURN", "SALESRTN", "SALESRETURNITEM")
                            requestedName in setOf("ITEMPURCHASERETURN", "PURCHASERETURN", "PURCHASERTN", "PURCHASERETURNITEM", "PURCHASERTU") ->
                                setOf("ITEMPURCHASERETURN", "PURCHASERETURN", "PURCHASERTN", "PURCHASERETURNITEM", "PURCHASERTU")
                            requestedName in setOf("PHYSICALSTOCK", "PHYSICALSTOCKEDIT", "STOCKPHYSICAL", "PHYSICAL") ->
                                setOf("PHYSICALSTOCK", "PHYSICALSTOCKEDIT", "STOCKPHYSICAL", "PHYSICAL")
                            requestedName in setOf("STOCKJOURNAL", "STOCKJOURNALEDIT", "JOURNALSTOCK", "JOURNAL") ->
                                setOf("STOCKJOURNAL", "STOCKJOURNALEDIT", "JOURNALSTOCK", "JOURNAL")
                            requestedName == "PURCHASERTUEDIT" ->
                                setOf("PURCHASERETURNEDIT", "PURCHASERTNEDIT")
                            else -> emptySet()
                        }
                        (exactSettings.ifEmpty {
                            allSettings.filter { normalize(it.form_name) in fallbackNames }
                        }).sortedBy { it.order_by }
                    } else {
                        emptyList()
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
            _state.value = TableFormSettingsState(formName, settings)
        }
    }

    private fun normalize(value: String): String =
        value.filter(Char::isLetterOrDigit).uppercase()
}
