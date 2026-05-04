package com.resb.agencyonline.model

data class Scheme(
    val scheme_id: Long = 0,
    val scheme_name: String,
    val full_name: String,
    val profit: Double,
    val tamil_text: String,
    val display_order: Int,
    val is_active: Boolean = true
)
