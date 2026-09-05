package com.resb.agencyonline.util

import com.resb.agencyonline.model.InvTransactionDetailsResponse
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.network.ApiService

data class TransactionEditorData(
    val transactionId: Long,
    val settings: List<InvTransactionSettingsResponse>,
    val values: Map<Long, String>
)

private val calculatedTransactionRows = setOf(
    "PURCHASE",
    "PURCHASE RETURN",
    "SALES",
    "SALES RETURN",
    "TAX",
    "DISCOUNT RECEIVED",
    "DISCOUNT PAID",
    "IGST",
    "CGST",
    "SGST"
)

suspend fun loadTransactionEditorData(
    apiService: ApiService,
    tenant: String,
    transactionName: String,
    fallbackTransactionId: Long,
    billId: String? = null
): TransactionEditorData {
    val transactionId: Long = try {
        val transactions = apiService.getAllInvTransactions(tenant)
        val transaction = transactions.find { it.transactionName?.equals(transactionName, ignoreCase = true) == true }
            ?: transactions.find { it.transactionName?.contains(transactionName, ignoreCase = true) == true }
        
        transaction?.transactionId?.toLongOrNull() ?: fallbackTransactionId
    } catch (_: Exception) {
        fallbackTransactionId
    }

    val allSettings = try {
        apiService.getInvTransactionSettingsByTransactionId(transactionId, tenant)
    } catch (_: Exception) {
        emptyList()
    }

    val editableSettings = allSettings.filter {
        it.isActive == true &&
            it.dataType != "CALCULATION" &&
            it.name?.uppercase() !in calculatedTransactionRows
    }

    val values = if (billId.isNullOrBlank()) {
        emptyMap()
    } else {
        try {
            val details = apiService.getAllInvTransactionDetails(tenant).body().orEmpty()
            editableSettings.mapNotNull { setting ->
                val amount = details.firstOrNull { detail ->
                    detail.memberId == billId &&
                        detail.name?.equals(setting.name, ignoreCase = true) == true
                }?.amount
                val settingId = setting.id
                if (settingId != null && amount != null) settingId to amount else null
            }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    return TransactionEditorData(transactionId, editableSettings, values)
}

fun transactionDetailAmount(
    settingName: String?,
    baseAmount: Double,
    taxAmount: Double,
    extraCharges: Double,
    discount: Double,
    isIgst: Boolean,
    customValue: String
): String {
    return when (settingName?.uppercase()) {
        "PURCHASE", "PURCHASE RETURN", "SALES", "SALES RETURN" ->
            (baseAmount + extraCharges).toString()
        "TAX" -> taxAmount.toString()
        "DISCOUNT RECEIVED", "DISCOUNT PAID" -> discount.toString()
        "IGST" -> if (isIgst) taxAmount.toString() else ""
        "CGST", "SGST" -> if (isIgst) "" else (taxAmount / 2).toString()
        else -> customValue
    }
}

fun InvTransactionSettingsResponse.valueOrDefault(values: Map<Long, String>): String {
    val settingId = id
    return if (settingId != null) values[settingId] ?: defaultValue ?: "0.0"
    else defaultValue ?: "0.0"
}
