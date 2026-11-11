package com.resb.agencyonline.model

import com.google.gson.annotations.SerializedName

data class TblConfiguration(
    @SerializedName("config_id") val config_id: Long = 0,
    @SerializedName("formname") val formname: String,
    @SerializedName("caption") val caption: String,
    @SerializedName("order") val order: Long,
    @SerializedName("ans") val ans: Boolean
)
