package com.resb.agencyonline.model

import java.math.BigDecimal

data class EmpId(
    var emp_id: String,
    var emp_name: String,
    var fullname: String,
    var order: Int,
    var posting: String
)

data class EmpDetails(
    var emp_id: String,
    var ledger_id: String,
    var date: String,
    var member: String,
    var member_id: String,
    var bill_no: String,
    var purpose: String,
    var amount_in: BigDecimal,
    var amount_out: BigDecimal
)