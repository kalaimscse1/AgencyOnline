package com.resb.agencyonline.model

data class TblBillnoid(
    var billnoid: String,
    var billno: String,
    var ledger_id: String,
    var bill_date: String,
    var member: String,
    var member_id: String,
    var due_days: Int,
    var amount: Double,
    var due_amount: Double
)