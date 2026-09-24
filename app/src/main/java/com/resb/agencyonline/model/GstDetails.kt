package com.resb.agencyonline.model

import java.math.BigDecimal

data class GstDetails(
    var gst_id: String,
    var gst_type_id: String,
    var ledger_id: String,
    var date: String,
    var member: String,
    var member_id: String,
    var bill_no: String,
    var amount: BigDecimal,
    var cgst_per: BigDecimal,
    var cgst_amount: BigDecimal,
    var sgst_per: BigDecimal,
    var sgst_amount: BigDecimal,
    var igst_per: BigDecimal,
    var igst_amount: BigDecimal,
    var gst_per: BigDecimal,
    var gst_amount: BigDecimal,
    var narration: String
)