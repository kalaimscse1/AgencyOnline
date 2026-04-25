package com.resb.agencyonline.model

data class Table(
    val table_id: Long,
    val area_id: Long,
    val area_name: String,
    val table_name: String,
    val seating_capacity: Int,
    val is_ac: String,  // e.g., "AC hall", "Non-AC"
    val table_status: String,
    val table_availability: String,
    val is_open : Boolean,
    val is_active: Boolean// e.g., "available", "occupied", "reserved"
)

data class TblTable(
    val table_id: Long,
    val area_id: Long,
    val table_name: String,
    val seating_capacity: Int,
    val is_ac: String,  // e.g., "AC hall", "Non-AC"
    val table_status: String,
    val table_availability: String,
    val is_open : Boolean,
    val is_active: Boolean
)
data class ChangeTable(
    val sourceTableId:Long,
    val targetTableId:Long,
    val orderId:String,
    val reason:String
)

data class MergeTable(
    val sourceOrderId:String,
    val targetOrderId:String,
    val tableId:Long,
    val table:String
)
data class TableStatusResponse(
    var table_id: Long,
    var area_id:Long,
    var area_name:String,
    var table_name:String,
    var seating_capacity:Long,
    var is_ac:String,
    var table_status:String,
    var table_availability:String,
    var is_open: Boolean,
    var is_active:Boolean,
    var grandTotal:Double,
    var staff_name:String,
    var order_time:String,
    var bill_no:String,
    var order_master_id:String,
    var delivery_amt:Double,
    var disc_amt:Double
)