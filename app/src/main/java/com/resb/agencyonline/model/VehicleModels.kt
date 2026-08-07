package com.resb.agencyonline.model


data class VehicleResponse(
    val vehicle_id: Long,
    val vehicle_name: String,
    val vehicle_no: String,
    val vehicle_group: VehicleGroup,
    val is_active: Boolean
)

data class VehicleDetailsRequest(
    val id: Int = 0,
    val vehicle_id: Long,
    val ledger_id: Long,
    val trans_date: String,
    val member_name: String,
    val member_id: String,
    val bill_no: String,
    val purpose: String,
    val amount_in: Double,
    val amount_out: Double,
    val is_active: Boolean = true
)

data class VehicleDetailsResponse(
    val id: Int = 0,
    val vehicle: Vehicle,
    val ledger: TblLedgerDetails,
    val trans_date: String,
    val member_name: String,
    val member_id: String,
    val bill_no: String,
    val purpose: String,
    val amount_in: Double,
    val amount_out: Double,
    val is_active: Boolean
)