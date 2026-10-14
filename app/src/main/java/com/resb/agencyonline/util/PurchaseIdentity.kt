package com.resb.agencyonline.util

import com.resb.agencyonline.model.InvTransactionSettingsResponse

fun purchaseBatchId(
    itemId: String,
    memberId: String,
    counterId: String,
    batchNumber: String
): String = listOf(itemId, memberId, counterId, batchNumber).joinToString("-")

fun purchaseProductMasterId(
    voucherId: String,
    memberId: String,
    date: String,
    row: String,
    productNo: String
): String = "$voucherId-$memberId-$date-$row,$productNo"

fun isTransactionSettingAmountField(
    setting: InvTransactionSettingsResponse
): Boolean {
    val tableName = setting.tableName.orEmpty()
        .lowercase()
        .filter(Char::isLetterOrDigit)
    if (
        tableName in setOf(
            "customer", "customerid", "empid", "billnoid", "billnoid1",
            "ledgerid", "vehicleid", "quotationid", "item", "items",
            "itemid", "itemmaster", "itemmasterid", "tblitem", "tblitems",
            "tblitemmaster", "menuitem", "menuitemid", "tblmenuitem"
        ) || (tableName.contains("item") && tableName.endsWith("id"))
    ) {
        return false
    }
    val dataType = setting.dataType.orEmpty().trim().uppercase()
    return dataType in setOf(
        "N", "NUMBER", "NUMERIC", "AMOUNT", "DECIMAL", "DOUBLE", "FLOAT",
        "P", "PCT", "PERCENT", "PERCENTAGE"
    ) || dataType.isBlank()
}
