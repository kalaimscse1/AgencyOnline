package com.resb.agencyonline.model

data class FormSettings(
    val form_setting_id: Long? = null,
    val form_name: String,
    val heading: String,
    val order_by: Int,
    val width: Int,
    val alignment: String
)
