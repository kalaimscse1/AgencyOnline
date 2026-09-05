package com.resb.agencyonline.model

data class InvPhysicalStockProductResponse(
    var physical_stock_product_id: Long=0,
    var product:InvProductMasterResponse,
    var ledger:TblLedgerDetailsResponse,
    var godown:TblGodown,
    var product_date:String,
    var member:String,
    var member_id:String,
    var row:String,
    var bill_no:String,
    var purpose:String,
    var bagin:Double,
    var bagout:Double,
    var is_active:Boolean=true
)

data class InvPhysicalStockProductRequest(
    var physical_stock_product_id: Long=0,
    var product_id: String,
    var ledger_id:String,
    var godown_id:String,
    var product_date:String,
    var member:String,
    var member_id:String,
    var row:String,
    var bill_no:String,
    var purpose:String,
    var bagin:Double,
    var bagout:Double,
    var is_active:Boolean=true
)

data class InvPhysicalStockResponse(
    var physical_stock_id: Long=0,
    var item:TblMenuItemResponse,
    var batch:TblBatchResponse,
    var godown:TblGodown,
    var party:TblLedgerDetailsResponse,
    var transaction:InvTransactionResponse,
    var physical_date:String,
    var member:String,
    var member_id:String,
    var bill:String,
    var purpose:String,
    var rate:Double,
    var stock:Double,
    var actual:Double,
    var sales:Double,
    var stock_weight:Double,
    var actual_weight:Double,
    var sales_weight:Double,
    var tax:Double,
    var amount:Double,
    var is_active:Boolean=true
)

data class InvPhysicalStockRequest(
    var physical_stock_id: Long=0,
    var item_id:String,
    var batch_id:String,
    var godown_id:String,
    var party_id:String,
    var transaction_id:String,
    var physical_date:String,
    var member:String,
    var member_id:String,
    var bill:String,
    var purpose:String,
    var rate:Double,
    var stock:Double,
    var actual:Double,
    var sales:Double,
    var stock_weight:Double,
    var actual_weight:Double,
    var sales_weight:Double,
    var tax:Double,
    var amount:Double,
    var is_active:Boolean=true
)