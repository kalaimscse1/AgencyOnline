package com.resb.agencyonline.model

data class Tax(
    var tax_id: String,
    var tax_name:String,
    var fullname:String,
    var tax_per:Double,
    var sgst_per:Double,
    var cgst_per:Double,
    var igst_per:Double,
    var order_by:Long,
    var is_active:Boolean=true
)
