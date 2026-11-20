package com.resb.agencyonline.util

import android.util.Log
import com.resb.agencyonline.model.CustomerDetails
import com.resb.agencyonline.model.EmpDetails
import com.resb.agencyonline.model.GstDetails
import com.resb.agencyonline.model.InvTransactionDetailsRequest
import com.resb.agencyonline.model.InvTransactionDetailsResponse
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.model.TblBillAmount
import com.resb.agencyonline.network.ApiService
import java.math.BigDecimal

data class TransactionEditorData(
    val transactionId: String,
    val settings: List<InvTransactionSettingsResponse>,
    val values: Map<String, String>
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
    transactionId: String? = "",
    transactionName: String,
    fallbackTransactionId: String,
    billId: String? = null,
    member: String? = ""
): TransactionEditorData {

    val targetTxId = transactionId?.takeIf { it.isNotBlank() } ?: fallbackTransactionId

    val allSettings = try {
        apiService.getInvTransactionSettingsByTransactionId(targetTxId, tenant)
    } catch (_: Exception) {
        emptyList()
    }

    val editableSettings = allSettings.filter {
        it.isActive == true &&
            it.dataType != "CALCULATION" &&
            it.name?.uppercase() !in calculatedTransactionRows
    }

    val values = if (billId.isNullOrBlank() && member.isNullOrBlank()) {
        emptyMap()
    } else {
        try {
            var detail = if (!billId.isNullOrBlank()) {
                apiService.getTranasctionDetailsByTransactionIdAndMemberId(targetTxId, billId, tenant).body().orEmpty()
            } else emptyList()

            if (detail.isEmpty() && !member.isNullOrBlank() && member != billId) {
                detail = apiService.getTranasctionDetailsByTransactionIdAndMemberId(targetTxId, member, tenant).body().orEmpty()
            }

            editableSettings.mapNotNull { setting ->
                val amount = detail.firstOrNull { d ->
                    d.billNo == setting.row ||
                    (d.name != null && setting.name != null && d.name.equals(setting.name, ignoreCase = true))
                }?.amount
                val settingId = setting.row
                if (settingId != null && amount != null) settingId to amount else null
            }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }
    Log.d("TransactionEditorData", "$values")

    return TransactionEditorData(targetTxId, editableSettings, values)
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
            (baseAmount ).toString()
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

/**
 * Persists the additional ledger detail records requested by transaction
 * settings. The existing inv_transaction_details payload is not changed.
 *
 * customerid and empid settings provide the IDs used by customerdetails and
 * empdetails rows. A GST row is always written from the TAX/GST transaction
 * rows, including a zero-valued row when no tax row is configured.
 */
suspend fun persistConfiguredTransactionDetails(
    apiService: ApiService,
    tenant: String,
    settings: List<InvTransactionSettingsResponse>,
    details: List<InvTransactionDetailsRequest>
) {
    if (details.isEmpty()) return

    fun normalize(value: String?): String =
        value.orEmpty().lowercase().replace("_", "").replace("-", "").trim()

    fun amount(request: InvTransactionDetailsRequest?): BigDecimal =
        request?.amount?.toBigDecimalOrNull() ?: BigDecimal.ZERO

    fun amountIn(request: InvTransactionDetailsRequest): BigDecimal =
        if (request.accounts.equals("DEBIT", ignoreCase = true)) BigDecimal.ZERO
        else amount(request)

    fun amountOut(request: InvTransactionDetailsRequest): BigDecimal =
        if (request.accounts.equals("DEBIT", ignoreCase = true)) amount(request)
        else BigDecimal.ZERO

    fun firstByTableName(tableName: String): InvTransactionDetailsRequest? =
        details.firstOrNull { normalize(it.tableName) == tableName }

    val first = details.first()
    val member = first.member.orEmpty()
    val memberId = first.memberId.orEmpty()
    val billNo = first.billNo?.takeIf { it.isNotBlank() } ?: memberId
    val date = first.transactionDate.orEmpty()

    val customerId = firstByTableName("customerid")
        ?.amount
        ?.trim()
        .orEmpty()
        .takeUnless { it == "0" || it == "0.0" }
        .orEmpty()
    val employeeId = firstByTableName("empid")
        ?.amount
        ?.trim()
        .orEmpty()
        .takeUnless { it == "0" || it == "0.0" }
        .orEmpty()

    val customerDetailRows = details.filter {
        normalize(it.tableName) == "customerdetails"
    }
    if (customerDetailRows.isNotEmpty() && customerId.isBlank()) {
        throw IllegalStateException(
            "A customer ID is required when customerdetails is configured"
        )
    }
    customerDetailRows.forEach { row ->
        val response = apiService.createCustomerDetails(
            CustomerDetails(
                customer_id = customerId,
                ledger_id = member,
                date = date,
                member = member,
                member_id = memberId,
                bill_no = billNo,
                purpose = row.name ?: "CUSTOMER DETAILS",
                amount_in = amountIn(row),
                amount_out = amountOut(row)
            ),
            tenant
        )
        check(response.isSuccessful) { "Unable to save customer details" }
    }

    val employeeDetailRows = details.filter {
        normalize(it.tableName) == "empdetails"
    }
    if (employeeDetailRows.isNotEmpty() && employeeId.isBlank()) {
        throw IllegalStateException(
            "An employee ID is required when empdetails is configured"
        )
    }
    employeeDetailRows.forEach { row ->
        val response = apiService.createEmpDetails(
            EmpDetails(
                emp_id = employeeId,
                ledger_id = member,
                date = date,
                member = member,
                member_id = memberId,
                bill_no = billNo,
                purpose = row.name ?: "EMPLOYEE DETAILS",
                amount_in = amountIn(row),
                amount_out = amountOut(row)
            ),
            tenant
        )
        check(response.isSuccessful) { "Unable to save employee details" }
    }

    val taxRows = details.filter {
        when (it.name?.uppercase()) {
            "TAX", "GST", "CGST", "SGST", "IGST" -> true
            else -> normalize(it.tableName).contains("gst")
        }
    }
    val totalTaxRow = taxRows.firstOrNull {
        it.name?.uppercase() == "TAX" || it.name?.uppercase() == "GST"
    }
    val splitTaxAmount = taxRows
        .filter { it.name?.uppercase() in setOf("CGST", "SGST", "IGST") }
        .fold(BigDecimal.ZERO) { total, row -> total + amount(row) }
    val gstAmount = amount(totalTaxRow).takeIf { it != BigDecimal.ZERO }
        ?: splitTaxAmount
    val gstSetting = settings.firstOrNull {
        normalize(it.tableName).contains("gst") ||
            it.name?.uppercase() in setOf("TAX", "GST", "CGST", "SGST", "IGST")
    }
    val gstId = gstSetting?.row?.takeIf { it.isNotBlank() }
        ?: first.transactionId.orEmpty().ifBlank { "GST" }
    val gstTypeId = gstSetting?.name?.takeIf { it.isNotBlank() } ?: "GST"
    val cgstAmount = taxRows
        .filter { it.name?.uppercase() == "CGST" }
        .fold(BigDecimal.ZERO) { total, row -> total + amount(row) }
    val sgstAmount = taxRows
        .filter { it.name?.uppercase() == "SGST" }
        .fold(BigDecimal.ZERO) { total, row -> total + amount(row) }
    val igstAmount = taxRows
        .filter { it.name?.uppercase() == "IGST" }
        .fold(BigDecimal.ZERO) { total, row -> total + amount(row) }
    val gstPercentage = totalTaxRow?.percentage ?: gstSetting?.percentage?.toBigDecimal() ?: BigDecimal.ZERO
    val cgstPercentage = taxRows
        .firstOrNull { it.name?.uppercase() == "CGST" }
        ?.percentage ?: BigDecimal.ZERO
    val sgstPercentage = taxRows
        .firstOrNull { it.name?.uppercase() == "SGST" }
        ?.percentage ?: BigDecimal.ZERO
    val igstPercentage = taxRows
        .firstOrNull { it.name?.uppercase() == "IGST" }
        ?.percentage ?: BigDecimal.ZERO

    val gstResponse = apiService.createGstDetails(
        GstDetails(
            gst_id = gstId,
            gst_type_id = gstTypeId,
            ledger_id = member,
            date = date,
            member = member,
            member_id = memberId,
            bill_no = billNo,
            amount = gstAmount,
            cgst_per = cgstPercentage,
            cgst_amount = cgstAmount,
            sgst_per = sgstPercentage,
            sgst_amount = sgstAmount,
            igst_per = igstPercentage,
            igst_amount = igstAmount,
            gst_per = gstPercentage,
            gst_amount = gstAmount,
            narration = totalTaxRow?.name ?: "GST"
        ),
        tenant
    )
    check(gstResponse.isSuccessful) { "Unable to save GST details" }

    val billnoidDetailRows = details.filter {
        normalize(it.tableName) in setOf("billnoid", "billnoid1", "billamount")
    }
    billnoidDetailRows.forEach { row ->
        val billnoidStr = row.billNo?.takeIf { it.isNotBlank() } ?: "${row.transactionId}-$memberId-$date"
        val amtInDbl = amountIn(row).toDouble()
        val amtOutDbl = amountOut(row).toDouble()

        saveBillAmountForTransaction(
            apiService = apiService,
            tenant = tenant,
            billnoid = billnoidStr,
            ledgerId = member,
            date = date,
            member = member,
            memberId = memberId,
            billNo = billNo,
            amountIn = amtInDbl,
            amountOut = amtOutDbl
        )
    }
}

suspend fun saveBillAmountForTransaction(
    apiService: ApiService,
    tenant: String,
    billnoid: String,
    ledgerId: String,
    date: String,
    member: String,
    memberId: String,
    billNo: String,
    amountIn: Double,
    amountOut: Double
) {
    try {
        val ledgerIdDbl = ledgerId.toDoubleOrNull() ?: 0.0
        val billAmountObj = TblBillAmount(
            billnoid = billnoid,
            ledger_id = ledgerIdDbl,
            date = date,
            member = member,
            member_id = memberId,
            bill_no = billNo,
            amount_in = amountIn,
            amount_out = amountOut
        )
        val response = apiService.createBillAmount(billAmountObj, tenant)
        if (!response.isSuccessful) {
            apiService.updateBillAmount(billnoid, billAmountObj, tenant)
        }
    } catch (_: Exception) {}
}

suspend fun updateBillAmountForTransaction(
    apiService: ApiService,
    tenant: String,
    billnoid: String,
    ledgerId: String,
    date: String,
    member: String,
    memberId: String,
    billNo: String,
    amountIn: Double,
    amountOut: Double
) {
    try {
        val ledgerIdDbl = ledgerId.toDoubleOrNull() ?: 0.0
        val billAmountObj = TblBillAmount(
            billnoid = billnoid,
            ledger_id = ledgerIdDbl,
            date = date,
            member = member,
            member_id = memberId,
            bill_no = billNo,
            amount_in = amountIn,
            amount_out = amountOut
        )
        val response = apiService.updateBillAmount(billnoid, billAmountObj, tenant)
        if (!response.isSuccessful) {
            apiService.createBillAmount(billAmountObj, tenant)
        }
    } catch (_: Exception) {}
}

suspend fun deleteBillAmountForTransaction(
    apiService: ApiService,
    tenant: String,
    billnoid: String
) {
    try {
        apiService.deleteBillAmount(billnoid, tenant)
    } catch (_: Exception) {}
}

fun signedTransactionSettingAmountForPurchase(
    setting: InvTransactionSettingsResponse,
    rawValue: String,
    baseAmount: Double
): Double {
    val value = rawValue.toDoubleOrNull() ?: 0.0
    val dataType = setting.dataType.orEmpty().trim().uppercase()
    val amount = if (dataType in setOf("P", "PCT", "PERCENT", "PERCENTAGE")) {
        baseAmount * value / 100.0
    } else {
        value
    }
    val isCredit = setting.accounts?.trim()?.uppercase() in setOf("C", "CREDIT")
    return if (isCredit) -amount else amount
}

