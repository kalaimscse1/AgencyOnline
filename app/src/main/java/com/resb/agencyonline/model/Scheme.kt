package com.resb.agencyonline.model

data class Scheme(
    val scheme_id: String,
    val scheme_name: String,
    val full_name: String,
    val profit: Double,
    val tamil_text: String,
    val display_order: Int,
    val is_active: Boolean = true
)

data class SchemeDetailsRequest(
    val id: Long? = null,
    val schemeId: String,
    val itemId: String,
    val boxRate: Double,
    val itemRate: Double,
    val discount: Double,
    val freeQty: Double,
    val freeId: String,
    val costPercent: Double,
    val mrpPercent: Double,
    val isActive: Boolean = true
)

data class SchemeDetailsResponse(
    val id: Long,
    val scheme: Scheme?,
    val item: MenuItem?,
    val boxRate: Double,
    val itemRate: Double,
    val discount: Double,
    val freeQty: Double,
    val freeId: String,
    val costPercent: Double,
    val mrpPercent: Double,
    val isActive: Boolean
)
