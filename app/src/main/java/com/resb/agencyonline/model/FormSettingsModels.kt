package com.resb.agencyonline.model

import com.google.gson.annotations.SerializedName

data class FormSettings(
    @SerializedName(value = "form_settings_id", alternate = ["id"])
    val form_settings_id: Long? = null,
    val form_name: String,
    val heading: String,
    val order_by: Int,
    val width: Int,
    val alignment: String
)
