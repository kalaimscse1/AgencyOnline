// com/warriortech/resb/model/Models.kt
package com.resb.agencyonline.model

import androidx.datastore.preferences.protobuf.Struct

data class TodaySalesMetrics(
    val totalRevenue: Double,
    val totalOrders: Int,
    val averageOrderValue: Double,
    val taxCollected: Double
)

data class GstRateBreakdown(
    val rate: Double,
    val taxableAmount: Double,
    val cgst: Double,
    val sgst: Double,
    val igst: Double
)

data class GSTSummaryReport(
    val totalCGST: Double,
    val totalSGST: Double,
    val totalIGST: Double,
    val totalCess: Double,                          // ⬅ added so your card can show CESS
    val gstByRate: Map<String, GstRateBreakdown>
)

data class GstBreakdown(
    val cgst: Double,
    val sgst: Double,
    val igst: Double
) {
    val totalGst: Double get() = cgst + sgst + igst
}

data class HsnSummary(
    val hsnCode: String,
    val description: String,
    val quantity: Double,
    val taxableValue: Double,
    val cgst: Double,
    val sgst: Double,
    val igst: Double,
    val cess: Double,
    val totalTax: Double
)

/**
 * This matches how your screen is reading it:
 * todaySales.gstBreakdown, todaySales.cessTotal, todaySales.hsnSummary
 */
data class TodaySalesReport(
    val totalSales: Double,
    val totalOrders: Int,
    val totalTax: Double,
    val totalCess: Double,
    val salesByHour: Map<String, Double>,

    // extra fields your screen uses:
    val gstBreakdown: GstBreakdown,
    val cessTotal: Double,
    val hsnSummary: List<HsnSummary>
)

/** Unified payload your screen needs */
data class ReportResponse(
    val todaySalesMetrics: TodaySalesMetrics?,
    val gstSummary: GSTSummaryReport?,
    val todaySales: TodaySalesReport?
)

data class SalesReport(
    val orderNo: String,
    val billNo: String,
    val billDate: String,
    val customerName: String,
    val payMode: String,
    val billAmount: Double,
    val discount: Double,
    val receivedAmount: Double
)

data class ItemReport(
    val menu_item_id: Long,
    val menu_item_name: String,
    val item_cat_name: String,
    val rate: Double,
    val tax_id: String,
    val tax_amount: Double,
    val qty: Int,
    val total: Double,
    val cess: Double,
    val cess_specific: Double,
    val grand_total: Double,
)

data class CategoryReport(
    val item_cat_name: String,
    val qty: Int,
    val grand_total: Double
)

data class ReportGstB2CResponse(
    val tax_percentage: Double,
    val tax_amount: Double,
    val cess: Double,
    var type: String? = "B2C"
)

data class GstB2BResponse(
    val customer_name: String,
    val gst_no: String,
    val invoice_number: String,
    val invoice_date: String,
    val invoice_value: Double,
    val taxable_value: Double,
    val sgst: Double,
    val cgst: Double,
    val igst: Double,
)

data class BillingSummary(
    val month: String?,
    val amount: Double?,
    val discount: Double?,
    val tax: Double?,
    val others: Double?,
    val total: Double?,
    val billCount: Long?
)

data class InvItemReport(
    val menu_item_id: String,
    val menu_item_name: String,
    val item_cat_name: String,
    val rate: Double,
    val tax_id: String,
    val tax_amount: Double,
    val boxQty: Int,
    val unitQty: Int,
    val total: Double,
    val grand_total: Double,
    val is_inventory: Long
)

data class SalesDetailsReportResponse(
    val menu_item_name: String,
    val qty: Int,
    val amount: Double,
    val discount: Double,
    val tax: Double,
    val total: Double
)

data class PurcahseReportResponse(
    val menu_item_name: String,
    val qty: Int,
    val amount: Double
)

data class InvCategoryReport(
    val item_cat_name: String,
    val unitQty: Int,
    val boxQty: Int,
    val grand_total: Double
)

data class InvReportGSTResponse(
    val menu_item_id: String,
    val menu_item_name: String,
    val unitQty: Int,
    val boxQty: Int,
    val total: Double,
    val tax_percentage: Double,
    val tax_amount: Double,
    val sgst: Double,
    val cgst: Double,
    val igst: Double,
    val grand_total: Double,
)

data class InvReportGstB2CResponse(
    val tax_percentage: Double,
    val tax_amount: Double,
    var type: String? = "B2C"
)


data class InvHsnReport(
    val hsn_code: String,
    val item_cat_name: String,
    val unit_name: String,
    val unitQty: Int,
    val boxQty: Int,
    val total: Double,
    val tax_percentage: Double,
    val taxable_value: Double,
    val igst: Double,
    val cgst: Double,
    val sgst: Double
)

data class InvGstB2BResponse(
    val customer_name: String,
    val gst_no: String,
    val invoice_number: String,
    val invoice_date: String,
    val invoice_value: Double,
    val taxable_value: Double,
    val sgst: Double,
    val cgst: Double,
    val igst: Double,
)

data class ProductReportResponse(
    val menu_item_name: String,
    val product_no: String,
    val model: String,
    val color: String,
    val description: String,
    val stock: Double,
)

data class ProductReportResponseWithDate(
    val product_date: String,
    val menu_item_name: String,
    val product_no: String,
    val model: String,
    val color: String,
    val description: String,
    val stock: Double,
    val purpose: String
)

data class InvProductMasterResponse(
    var product_master_id: String,
    var product_no:String,
    var model:String,
    var color:String,
    var description:String,
    var item:TblMenuItemResponse,
    var is_active:Boolean=true
)
data class InvProductDetailsResponse(
    var product_details_id: Long=0,
    var productMaster:InvProductMasterResponse,
    var ledger:TblLedgerDetailsResponse,
    var godown:TblGodown,
    var product_date:String,
    var member:String,
    var member_id:String,
    var row: String,
    var bill_no:String,
    var purpose:String,
    var bagin:Double,
    var bagout:Double,
    var batch: TblBatchResponse,
    var is_active:Boolean=true
)

data class TblGodown(
    var godown_id: String,
    var godown_name:String,
    var full_name:String,
    var order_by:Long,
    var tamil_text:String,
    var under_by:String,
    var is_active: Boolean = true
)

data class DailyProfitResponse(
    val menu_item_name: String,
    val qty: Int,
    val samount: Double,
    val pamount: Double,
    val profit: Double
)
