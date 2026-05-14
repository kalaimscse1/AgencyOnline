package com.resb.agencyonline.model

data class DebtorRequest(
    var debtor_id: Long = 0,
    var ledger_id: Long,
    var area_id: Long,
    var scheme_id: Long,
    var is_active: Boolean = true
)

data class DebtorResponse(
    var debtor_id: Long = 0,
    var ledger: TblLedgerDetailsResponse,
    var area: TblInvAreaResponse,
    var scheme: Scheme,
    var is_active: Boolean = true
)

data class TblInvAreaResponse(
    var area_id: Long = 0,
    var area_name: String,
    var fullname: String,
    var order_by: Long,
    var tamil_text: String,
    var area_group: TblInvAreaGroup,
    var is_active: Boolean = true
)

data class TblInvAreaRequest(
    var area_id: Long = 0,
    var area_name: String,
    var fullname: String,
    var order_by: Long,
    var tamil_text: String,
    var area_group_id: Long,
    var is_active: Boolean = true
)

data class TblInvAreaGroup(
    var area_group_id: Long = 0,
    var area_group_name: String,
    var fullname: String,
    var order_by: Long,
    var tamil_text: String,
    var type: String,
    var is_active: Boolean = true
)
