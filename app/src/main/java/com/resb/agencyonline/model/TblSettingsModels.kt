package com.resb.agencyonline.model

import com.google.gson.annotations.SerializedName

data class TblSettings(
    @SerializedName("settings_id") val settings_id: Long = 0,
    @SerializedName("formname") val formname: String,
    @SerializedName("field") val field: String,
    @SerializedName("data") val data: String
)
