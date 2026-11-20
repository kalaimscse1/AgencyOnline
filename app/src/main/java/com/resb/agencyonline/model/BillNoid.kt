package com.resb.agencyonline.model

import com.google.gson.annotations.SerializedName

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

data class TblBillAmount(
    @SerializedName("billnoid") var billnoid: String = "",
    @SerializedName("ledger_id") var ledger_id: Double = 0.0,
    @SerializedName("date") var date: String = "",
    @SerializedName("member") var member: String = "",
    @SerializedName("member_id") var member_id: String = "",
    @SerializedName("bill_no") var bill_no: String = "",
    @SerializedName("amount_in") var amount_in: Double = 0.0,
    @SerializedName("amount_out") var amount_out: Double = 0.0
)
