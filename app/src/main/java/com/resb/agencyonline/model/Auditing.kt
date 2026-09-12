package com.resb.agencyonline.model

data class TblAuditingRequest(
    var slno: Long=0,
    var id:String,
    var modify_date:String,
    var modify_time:String,
    var groups:String,
    var counter_id:String,
    var user_id:String,
    var created_date:String,
    var member:String,
    var member_id:String,
    var narration:String,
    var credit:Double,
    var debit:Double
)

data class TblAuditingResponse(
    var slno: Long=0,
    var id:String,
    var modify_date:String,
    var modify_time:String,
    var groups:String,
    var counter:TblCounter,
    var user:TblStaff,
    var created_date:String,
    var member:String,
    var member_id:String,
    var narration:String,
    var credit:Double,
    var debit:Double
)