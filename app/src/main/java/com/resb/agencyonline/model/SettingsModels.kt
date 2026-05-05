package com.resb.agencyonline.model

data class Menu(
    val menu_id: Long,
    val menu_name: String,
    val order_by: String,
    val start_time: Float,
    val end_time: Float,
    val is_active: Boolean,
)

data class Printer(
    val printer_id: Long,
    val printer_name: String,
    val kitchen_cat_id: Long,
    val ip_address: String,
    val is_active: Long
)

data class TblPrinterResponse(
    var printer_id: Long,
    var kitchen_cat: TblKitchenCategory,
    var printer_name: String,
    var ip_address: String,
    var is_active: Long
)

data class TblKitchenCategory(
    var kitchen_cat_id: Long,
    var kitchen_cat_name: String,
    var is_active: Long
)

data class InventorySettings(
    val id: Long = 0,
    val batch: Boolean,
    val bill: Boolean,
    val coupon: Boolean,
    val customer: Boolean,
    val finance: Boolean,
    val free: Boolean,
    val godown: Boolean,
    val is_order: Boolean,
    val price_offer: Boolean,
    val product: Boolean,
    val production: Boolean,
    val quotation: Boolean,
    val scheme: Boolean,
    val vehicle: Boolean,
    val weight: Boolean
)

data class InvTransactionRequest(
    val transactionName: String?,
    val fullname: String?,
    val narration1: String?,
    val narration2: String?,
    val narration3: String?,
    val displayOrder: Int?,
    val printType: String?,
    val tax: Boolean?,
    val vatInclude: Boolean?,
    val categoryGroup: String?,
    val status: Boolean?,
    val transactionGroupId: Long?,
    val isActive: Boolean? = true
)

data class InvTransactionResponse(
    val transactionId: Long?,
    val transactionName: String?,
    val fullname: String?,
    val narration1: String?,
    val narration2: String?,
    val narration3: String?,
    val displayOrder: Int?,
    val printType: String?,
    val tax: Boolean?,
    val vatInclude: Boolean?,
    val categoryGroup: String?,
    val status: Boolean?,
    val transactionGroup: TblVoucherType?,
    val isActive: Boolean?
)

data class InvTransactionSettingsRequest(
    val transactionId: Long?,
    val name: String?,
    val tableName: String?,
    val percentage: Double?,
    val dataType: String?,
    val accounts: String?,
    val locked: Boolean?,
    val row: String?,
    val isActive: Boolean? = true
)

data class InvTransactionSettingsResponse(
    val id: Long?,
    val transactionId: InvTransactionResponse,
    val name: String?,
    val tableName: String?,
    val percentage: Double?,
    val dataType: String?,
    val accounts: String?,
    val locked: Boolean?,
    val row: String?,
    val isActive: Boolean?
)
