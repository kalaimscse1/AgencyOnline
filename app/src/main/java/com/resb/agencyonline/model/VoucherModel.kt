package com.resb.agencyonline.model

data class TblVoucherRequest(
    var voucher_id: Long,
    var counter_id: Long,
    var voucher_type: Long,
    var voucher_name: String,
    var voucher_prefix: String,
    var voucher_suffix: String,
    var starting_no: String,
    var barcode_prefix: String,
    var barcode_starting_no: String,
    var barcode_size: Long,
    var is_active: Boolean
)

data class TblVoucherResponse(
    var voucher_id: Long,
    var counter: TblCounter,
    var voucherType: TblVoucherType,
    var voucher_name: String,
    var voucher_prefix: String,
    var voucher_suffix: String,
    var starting_no: String,
    var barcode_prefix: String,
    var barcode_starting_no: String,
    var barcode_size: Long,
    var is_active: Boolean
)

data class TblVoucherType(
    var voucher_Type_id: Long,
    var voucher_type_name: String,
    var is_active: Boolean,
)

data class TblVoucherDetailsRequest(
    var voucher_details_id: Long=0,
    var voucher_primary:Long,
    var voucher_date:String,
    var voucher_time:String,
    var id:Long,
    var godown_id:Long,
    var counter_id:Long,
    var user_id:Long,
    var member:String,
    var member_id:String,
    var narration:String,
    var debit:Double,
    var credit:Double
)

data class TblVoucherDetailsResponse(
    var voucher_details_id: Long = 0,
    var voucher: TblVoucherResponse? = null,
    var voucher_date:String,
    var voucher_time:String,
    var ledger: TblLedgerDetailsResponse? = null,
    var godown: TblGodown? = null,
    var counter: TblCounter? = null,
    var user: TblStaffResponse? = null,
    var member: String = "",
    var member_id: String = "",
    var narration: String = "",
    var debit: Double = 0.0,
    var credit: Double = 0.0
)

data class TblVoucher(
    var voucher_id: Long,
    var counter: TblCounter,
    var voucherType: TblVoucherType,
    var voucher_name: String,
    var voucher_prefix: String,
    var voucher_suffix: String,
    var starting_no: String,
    var barcodePrefix: String,
    var barcode_starting_no: String,
    var barcode_size: Long,
    var is_active: Boolean
)