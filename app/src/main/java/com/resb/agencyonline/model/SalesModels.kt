package com.resb.agencyonline.model

data class SalesMasterRequest(
    val sales_master_id: String,
    val sales_date: String,
    val sales_time: String,
    val ledger_id: String,
    val total_box: Double,
    val total_qty: Double,
    val total_amount: Double,
    val total_tax: Double,
    val discount: Double,
    val net_amount: Double,
    val remarks: String,
    val godown_id: String,
    val is_active: Boolean,
    val transaction_id: String,
    val voucher_id: String,
    val vehicle_id: String,
    val customer_id: Long,
    val sales_man_id: String
)

data class SalesMasterResponse(
    val sales_master_id: String,
    val sales_date: String,
    val sales_time: String,
    val ledger: TblLedgerDetails,
    val total_box: Double,
    val total_qty: Double,
    val total_amount: Double,
    val total_tax: Double,
    val discount: Double,
    val net_amount: Double,
    val remarks: String,
    val godown_id: String,
    val transaction: InvTransactionResponse,
    val is_active: Boolean,
    val voucher: TblVoucherResponse,
    val vehicle: Vehicle,
    val customer: TblCustomer,
    val sales_man: TblStaffResponse
)

data class Vehicle(
    val vehicle_id: String,
    val vehicle_name: String,
    val full_name: String,
    val display_order: Int,
    val vehicle_group: VehicleGroup
)
data class VehicleRequest(
    val vehicle_id: String,
    val vehicle_name: String,
    val full_name: String,
    val display_order: Int,
    val vehicle_group_id: String
)
data class VehicleGroup(
    val vehicle_group_id: String,
    val group_name: String,
    val full_name: String,
    val tamil_text: String,
    val display_order: Int,
    val is_active: Boolean = true
)



data class SalesDetailsRequest(
    val sales_master_id: String,
    val menu_item_id: String,
    val unit_id: String,
    val qty: Double,
    val box: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double,
    val batch_id: String,
    val tax_id: String,
    val tax_amount: Double,
    val cgst_per: Double,
    val cgst_amt: Double,
    val sgst_per: Double,
    val sgst_amt: Double,
    val igst_per: Double,
    val igst_amt: Double,
    val profit_per: Double,
    val profit_amt: Double,
    val total: Double,
    val is_active: Boolean,
    val sales_details_id: Long=0,
    val free_qty: Double
)

data class SalesDetailsResponse(
    val sales_details_id: Long,
    val sales_master: SalesMasterResponse,
    val menu_item: TblMenuItemResponse,
    val unit: TblUnit,
    val qty: Double,
    val box: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double,
    val batch_id: String,
    val tax: Tax,
    val free_qty: Double,
    val tax_amount: Double,
    val cgst_per: Double,
    val cgst_amt: Double,
    val sgst_per: Double,
    val sgst_amt: Double,
    val igst_per: Double,
    val igst_amt: Double,
    val profit_per: Double,
    val profit_amt: Double,
    val total: Double,
    val is_active: Boolean
)


data class SalesReturnMasterResponse(
    val sales_return_master_id: String,
    val sales_return_date: String,
    val sales_return_time: String,
    val ledger: TblLedgerDetails,
    val total_box: Double,
    val total_qty: Double,
    val total_amount: Double,
    val total_tax: Double,
    val discount: Double,
    val net_amount: Double,
    val remarks: String,
    val godown_id: String,
    val transaction: InvTransactionResponse,
    val is_active: Boolean,
    val voucher: TblVoucherResponse,
    val vehicle: Vehicle,
    val customer: TblCustomer,
    val sales_man: TblStaffResponse,
    val sales_master: SalesMasterResponse
)

data class SalesReturnDetailsResponse(
    val sales_return_details_id: Long,
    val sales_return_master: SalesReturnMasterResponse,
    val menu_item: TblMenuItemResponse,
    val unit: TblUnit,
    val qty: Double,
    val box: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double,
    val batch_id: String,
    val tax: TblTax,
    val tax_amount: Double,
    val cgst_per: Double,
    val cgst_amt: Double,
    val sgst_per: Double,
    val sgst_amt: Double,
    val igst_per: Double,
    val igst_amt: Double,
    val profit_per: Double,
    val profit_amt: Double,
    val total: Double,
    val is_active: Boolean,
    val free_qty: Double,
    val sal_qty: Double,
    val sal_box: Double,
    val product_sno :Int
)

data class SalesReturnMasterRequest(
    val sales_return_master_id: String,
    val sales_return_date: String,
    val sales_return_time: String,
    val ledger_id: String,
    val total_box: Double,
    val total_qty: Double,
    val total_amount: Double,
    val total_tax: Double,
    val discount: Double,
    val net_amount: Double,
    val remarks: String,
    val godown_id: String,
    val is_active: Boolean,
    val transaction_id: String,
    val voucher_id: String,
    val vehicle_id: String,
    val customer_id: Long,
    val sales_man_id: String,
    val sales_master_id:String
)

data class SalesReturnDetailsRequest(
    val sales_return_details_id: Long=0,
    val sales_return_master_id: String,
    val menu_item_id: String,
    val unit_id: String,
    val qty: Double,
    val box: Double,
    val rate: Double,
    val amount: Double,
    val discount: Double,
    val batch_id: String,
    val tax_id: String,
    val tax_amount: Double,
    val cgst_per: Double,
    val cgst_amt: Double,
    val sgst_per: Double,
    val sgst_amt: Double,
    val igst_per: Double,
    val igst_amt: Double,
    val profit_per: Double,
    val profit_amt: Double,
    val total: Double,
    val is_active: Boolean,
    val free_qty: Double,
    val sal_qty: Double,
    val sal_box: Double,
    val product_sno: Int = 0
)

data class InvStaffSalesReportResponse(
    val staff_name: String,
    val nos: Int,
    val amount: Double,
    val discount: Double,
    val tax_amount: Double,
    val total: Double,
    val sales_return: Double,
    val net_amount: Double
)
