package com.resb.agencyonline.model

import com.google.gson.annotations.SerializedName

data class InvDashboardMetrics(
    val total_purchase: Double,
    val total_sales: Double,
    val cust_outstanding: Double,
    val supp_outstanding: Double
)

data class InvPayMode(
    val cash : Double,
    val card : Double,
    val upi : Double
)
