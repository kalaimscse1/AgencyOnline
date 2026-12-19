package com.resb.agencyonline.model

data class PurchaseMasterRequest(
    var purchase_master_id: String,
    var purchase_date:String,
    var purchase_time :String,
    var ledger_id:String,
    var invoice_no:String,
    var invoice_date :String,
    var total_qty :Double,
    var total_amount:Double,
    var total_tax:Double,
    var discount:Double,
    var net_amount:Double,
    var remarks:String,
    var godown_id:String,
    var transaction_id:String,
    var total_box:Double,
    val member_id:String,
    val member:String,
    var is_active:Long=1
)

data class PurchaseMasterResponse(
    var purchase_master_id: String,
    var purchase_date:String,
    var purchase_time :String,
    var ledger:TblLedgerDetailsResponse,
    var invoice_no:String,
    var invoice_date :String,
    var total_qty :Double,
    var total_amount:Double,
    var total_tax:Double,
    var discount:Double,
    var net_amount:Double,
    var remarks:String,
    var godown_id:String,
    var transaction:InvTransactionResponse,
    var total_box:Double,
    val member_id:String,
    val member:String,
    var is_active:Long=1
)

data class PurchaseDetailsRequest(
    var purchase_details_id: Long=0,
    var purchase_master_id:String,
    var menu_item_id:String,
    var unit_id:String,
    var qty:Double,
    var box :Double,
    var free_qty:Double,
    var mrp_rate:Double,
    var rate:Double,
    var cost:Double,
    var sales_rate:Double,
    var amount:Double,
    var discount:Double,
    var batch_id:String,
    var tax_id:String,
    var tax_amount:Double,
    var cgst_per:String,
    var cgst_amt:Double,
    var sgst_per:String,
    var sgst_amt:Double,
    var igst_per:String,
    var igst_amt:Double,
    var profit_per:Double,
    var profit_amt:Double,
    var total:Double,
    var is_active:Long=1,
    var conversion:Double=0.0,
    var total_qty:Double=0.0,
    var free_id:String="",
    var discount_per:String="",
    var scheme_per:String="",
    var scheme_amount:Double=0.0,
    var narration:String="",
    var purchase_amount:Double=0.0,
    var sales_amount:Double=0.0,
    var narration1:String="",
    var narration2:String="",
    var weight:Double=0.0
)

data class PurchaseDetailsResponse(
    var purchase_details_id: Long=0,
    var purchase_master:PurchaseMasterResponse,
    var menu_item:TblMenuItemResponse,
    var unit:TblUnit,
    var qty:Double,
    var box :Double,
    var free_qty:Double,
    var mrp_rate:Double,
    var rate:Double,
    var cost:Double,
    var sales_rate:Double,
    var amount:Double,
    var discount:Double,
    var batch_id:String,
    var tax:TblTax,
    var tax_amount:Double,
    var cgst_per:String,
    var cgst_amt:Double,
    var sgst_per:String,
    var sgst_amt:Double,
    var igst_per:String,
    var igst_amt:Double,
    var profit_per:Double,
    var profit_amt:Double,
    var total:Double,
    var is_active:Long=1,
    var conversion:Double=0.0,
    var total_qty:Double=0.0,
    var free_id:String="",
    var discount_per:String="",
    var scheme_per:String="",
    var scheme_amount:Double=0.0,
    var narration:String="",
    var purchase_amount:Double=0.0,
    var sales_amount:Double=0.0,
    var narration1:String="",
    var narration2:String="",
    var weight:Double=0.0
)
data class TblTax(
    var tax_id: String,
    var tax_name:String,
    var tax_percentage:String,
    var cess_percentage:String,
    var is_active:Boolean=true
)
data class PurchaseCartItem(
    val item: InvItemMaster,
    val menuItemResponse: TblMenuItemResponse,
    val batchNumber: String,
    val batchId: String = "",
    val expiryDate: String="1990-01-01",
    val boxQty: Double,
    val unitQty: Double,
    val rate: Double,
    val mrpRate: Double,
    val salesRate: Double,
    val amount: Double,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val total: Double = 0.0,
    val isNewBatch: Boolean = false,
    val productEntries: List<ProductEntry> = emptyList()
)

/** In-memory record for one serialised/IMEI product unit entered in the purchase dialog. */
data class ProductEntry(
    val imeiOrSerial: String,
    val model: String,
    val description: String,
    val color: String=""
)

/** Request body for the tmp_product staging table. */
data class TmpProductRequest(
    val purchase_master_id: String,
    val menu_item_id: String,
    val product_no: String,
    val model: String,
    val description: String,
    val is_active: Boolean = true
)

/** Request body for creating a permanent inv_product_master record. */
data class InvProductMasterRequest(
    var product_master_id: String,
    var product_no:String,
    var model:String,
    var color:String,
    var description:String,
    var item_id:String,
    var is_active:Boolean=true
)

/** Request body for creating an inv_product_details record (transaction/movement). */
data class InvProductDetailsRequest(
    var product_details_id: Long=0,
    var product_master_id:String,
    var ledger_id:String,
    var godown_id:String,
    var product_date:String="",
    var member:String="",
    var member_id:String="",
    var row:String="",
    var bill_no:String="",
    var purpose:String="",
    var bagin:Double=0.0,
    var bagout:Double=0.0,
    var batch_id:String="",
    var is_active:Boolean=true
)

data class TblPurchaseReturnMasterResponse(
    var purchase_return_master_id: String,
    var purchase_return_date:String,
    var purchase_return_time :String,
    var ledger:TblLedgerDetailsResponse,
    var invoice_no:String,
    var invoice_date :String,
    var total_qty :Double,
    var total_amount:Double,
    var total_tax:Double,
    var discount:Double,
    var net_amount:Double,
    var remarks:String,
    var godown_id:String,
    var transaction:InvTransactionResponse,
    var total_box:Double,
    var is_active:Long=1,
    var purchase_master:PurchaseMasterResponse,
    val member_id:String,
    val member:String
)

data class TblPurchaseReturnDetailsResponse(
    var purchase_return_details_id: Long=0,
    var purchase_return_master:TblPurchaseReturnMasterResponse,
    var menu_item:TblMenuItemResponse,
    var unit:TblUnit,
    var qty:Double,
    var box :Double,
    var free_qty:Double,
    var mrp_rate:Double,
    var rate:Double,
    var cost:Double,
    var sales_rate:Double,
    var amount:Double,
    var discount:Double,
    var batch_id:String,
    var tax:TblTax,
    var tax_amount:Double,
    var cgst_per:String,
    var cgst_amt:Double,
    var sgst_per:String,
    var sgst_amt:Double,
    var igst_per:String,
    var igst_amt:Double,
    var profit_per:Double,
    var profit_amt:Double,
    var total:Double,
    var is_active:Long=1,
    var pur_qty:Double,
    var pur_box :Double
)

data class TblPurchaseReturnDetailsRequest(
    var purchase_return_details_id: Long=0,
    var purchase_return_master_id:String,
    var menu_item_id:String,
    var unit_id:String,
    var qty:Double,
    var box :Double,
    var free_qty:Double,
    var mrp_rate:Double,
    var rate:Double,
    var cost:Double,
    var sales_rate:Double,
    var amount:Double,
    var discount:Double,
    var batch_id:String,
    var tax_id:String,
    var tax_amount:Double,
    var cgst_per:String,
    var cgst_amt:Double,
    var sgst_per:String,
    var sgst_amt:Double,
    var igst_per:String,
    var igst_amt:Double,
    var profit_per:Double,
    var profit_amt:Double,
    var total:Double,
    var is_active:Long=1,
    var pur_qty:Double,
    var pur_box :Double
)

data class TblPurchaseReturnMasterRequest(
    var purchase_return_master_id: String,
    var purchase_return_date:String,
    var purchase_return_time :String,
    var ledger_id:String,
    var invoice_no:String,
    var invoice_date :String,
    var total_qty :Double,
    var total_amount:Double,
    var total_tax:Double,
    var discount:Double,
    var net_amount:Double,
    var remarks:String,
    var godown_id:String,
    var transaction_id:String,
    var total_box:Double,
    var is_active:Long=1,
    var purchase_master_id:String,
    val member_id:String,
    val member:String
)


data class PurchaseWithDetailsRequest(
    val master: PurchaseMasterRequest,
    val details: List<PurchaseDetailsRequest>,
    val ipAddress: String? = null,
    val voucherType: String? = null,
    val counterId: String? = null
)
