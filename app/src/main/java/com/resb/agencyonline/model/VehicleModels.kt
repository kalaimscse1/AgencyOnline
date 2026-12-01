package com.resb.agencyonline.model


data class VehicleResponse(
    val vehicle_id: String,
    val vehicle_name: String,
    val vehicle_no: String,
    val vehicle_group: VehicleGroup,
    val is_active: Boolean
)

data class VehicleDetailsRequest(
    val id: Int = 0,
    val vehicle_id: String,
    val ledger_id: String,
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

/**
 * Models for the vehicle settings API:
 * /api/vehicles and /api/vehicle-groups
 *
 * These are intentionally separate from the existing sales vehicle models.
 * The settings API returns vehicle_no and embeds the vehicle group in its
 * response, while the older sales API uses a different shape.
 */
data class VehicleSettingsGroup(
    val vehicle_group_id: String,
    val group_name: String = "",
    val full_name: String = "",
    val tamil_text: String = "",
    val display_order: Int = 0,
    val is_active: Boolean = true
)

data class VehicleSettingsResponse(
    val vehicle_id: String,
    val vehicle_name: String = "",
    val full_name: String = "",
    val vehicle_no: String = "",
    val vehicle_group: VehicleSettingsGroup? = null,
    val is_active: Boolean = true
)

data class VehicleSettingsRequest(
    val vehicle_id: String,
    val vehicle_name: String = "",
    val full_name: String = vehicle_name,
    val vehicle_no: String = "",
    val vehicle_group_id: String ,
    val is_active: Boolean = true
)

data class VehicleSettingsGroupRequest(
    val vehicle_group_id: String,
    val group_name: String = "",
    val full_name: String = "",
    val tamil_text: String = "",
    val display_order: Int = 0,
    val is_active: Boolean = true
)