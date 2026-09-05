package com.resb.agencyonline.model


data class TblBatchResponse(
    var batch_id: String,
    var item:MenuItem,
    var batch_number:String,
    var expiry_date:String,
    var mrp_rate:Double,
    var purchase_rate:Double,
    var cost_rate:Double,
    var sales_rate:Double,
    var purchase_tax:Double,
    var complement:String,
    var design:Double,
    var ledger:TblLedgerDetailsResponse,
    var stock_qty:Double,
    var is_active:Boolean
)

data class TblBatchRequest(
    var batch_id: String,
    var item_id: String,
    var batch_number:String,
    var expiry_date:String,
    var mrp_rate:Double,
    var purchase_rate:Double,
    var cost_rate:Double,
    var sales_rate:Double,
    var purchase_tax:Double,
    var complement:String,
    var design:Double,
    var ledger_id:String,
    var stock_qty:Double,
    var is_active:Boolean=true
)