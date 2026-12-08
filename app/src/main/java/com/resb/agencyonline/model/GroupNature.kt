package com.resb.agencyonline.model

data class TblGroupNature(
    val g_nature_id: String,
    val g_nature_name: String,
    val is_active: Boolean
)

data class TblBankDetails(
    val ledger_id: String,
    val bank_name: String,
    val account_no: String,
    val ifsc_code: String,
    val upi_id: String
)

data class TblLedgerDetails(
    val ledger_id: String,
    val ledger_name: String,
    val ledger_fullname: String,
    val order_by: Int,
    val group: TblGroupDetails,
    val address: String,
    val address1: String,
    val place: String,
    val pincode: Int,
    val country: String,
    val contact_no: String,
    val email: String,
    val gst_no: String,
    val pan_no: String,
    val state_code: String,
    val state_name: String,
    val sac_code: String,
    val igst_status: String,
    val opening_balance: String,
    val due_date: String,
    val bank_details: String,
    val tamil_text: String,
    val distance: Double,
    val is_default: Boolean,
    val secondary_contact:String,
    val credit_limit: String,
    val credit_days: Long,
    val scheme :String,
    val is_active: Boolean,
    val transaction_type: String
)

data class TblLedgerRequest(
    val ledger_id: String,
    val ledger_name: String,
    val ledger_fullname: String,
    val order_by: Int,
    val group_id: String,
    val address: String,
    val address1: String,
    val place: String,
    val pincode: Int,
    val country: String,
    val contact_no: String,
    val email: String,
    val gst_no: String,
    val pan_no: String,
    val state_code: String,
    val state_name: String,
    val sac_code: String,
    val igst_status: String,
    val opening_balance: String,
    val due_date: String,
    val bank_details: String,
    val tamil_text: String,
    val distance: Double,
    val is_default: Boolean,
    val secondary_contact:String,
    val credit_limit:String,
    val credit_days :Long,
    val scheme: String,
    val is_active: Boolean=true,
    val transaction_type: String
)

data class TblGroupDetails(
    val group_id: String,
    val group_name: String,
    val group_fullname: String,
    val group_order: Int,
    val sub_group: String,
    val group_nature: String,
    val gross_profit: String,
    val tamil_text: String,
    val is_default: Boolean,
    val is_active: Boolean,
    val group_by: String
)

data class TblGroupRequest(
    val group_id: String,
    val group_name: String,
    val group_fullname: String,
    val group_order: Int,
    val sub_group: String,
    val group_nature: String,
    val gross_profit: String,
    val tamil_text: String,
    val is_default: Boolean,
    val is_active: Boolean,
    val group_by: String
)