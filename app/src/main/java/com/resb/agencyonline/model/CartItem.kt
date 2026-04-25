package com.resb.agencyonline.model

data class CartItem(
    val menuItem: MenuItem,
    var quantity: Int
) {
    val totalPrice: Double
        get() = menuItem.rate * quantity
}