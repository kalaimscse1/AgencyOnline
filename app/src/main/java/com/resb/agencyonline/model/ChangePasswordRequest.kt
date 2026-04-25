package com.resb.agencyonline.model

data class ChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String
)