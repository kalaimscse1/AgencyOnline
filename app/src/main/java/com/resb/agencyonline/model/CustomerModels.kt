package com.resb.agencyonline.model

import java.math.BigDecimal

data class Customer(
    val customer_id: Long,
    val customer_name: String,
    val customer_phone: String,
    val customer_email: String? = null,
    val customer_address: String? = null,
    val created_date: String,
    val is_active: Boolean = true
)

data class CustomerSearchResponse(
    val success: Boolean,
    val message: String,
    val data: List<Customer>
)

data class CreateCustomerRequest(
    val customer_name: String,
    val customer_phone: String,
    val customer_email: String? = null,
    val customer_address: String? = null
)

data class CreateCustomerResponse(
    val success: Boolean,
    val message: String,
    val data: Customer?
)


data class TblCustomer(
    var customer_id: String,
    var customer_name: String,
    var contact_no: String,
    var address: String,
    var email_address: String,
    var gst_no: String,
    var igst_status: Boolean,
    var is_active: Boolean,
    var place:String,
    var order:Int,
    var tamiltext: String,
    var customer_group_id: String
)

data class TblCustomerInfoResponse(
    var customer_info_id: Long = 0,
    var customer: TblCustomer,
    var address: String,
    var contact_no: String,
    var is_active: Boolean = true
)

data class TblCustomerInfoRequest(
    var customer_info_id: Long = 0,
    var customer_id: String,
    var address: String,
    var contact_no: String,
    var is_active: Boolean = true
)

data class CustomerGroup(
    var customer_group_id: String = "",
    var group_name: String = "",
    var fullname: String = "",
    var tamiltext: String = "",
    var order: Int = 0
)

data class CustomerDetails(
    var customer_id: String,
    var ledger_id: String,
    var date: String,
    var member: String,
    var member_id: String,
    var bill_no: String,
    var purpose: String,
    var amount_in: BigDecimal,
    var amount_out: BigDecimal
)