package com.resb.agencyonline.model

/**
 * In-memory cart item used while building a Physical Stock entry in the UI.
 * This is NOT persisted directly; it is converted to InvPhysicalStockRequest
 * (defined in Product.kt) when saving.
 */
data class PhysicalStockCartItem(
    val physicalStockId: Long = 0, // 0 for new items, non-zero for existing
    val item: InvItemMaster,
    val menuItemResponse: TblMenuItemResponse,
    val batchId: String,          // numeric batch PK (0 if no batch)
    val batchNumber: String,    // human-readable batch number for display
    val actualQty: Double,      // physical count entered by user
    val stockQty: Double,       // current book stock (from InvItemMaster.stock)
    val rate: Double,           // purchase / cost rate
    val salesRate: Double,
    val taxAmount: Double,
    val amount: Double,          // actualQty * rate (before tax)
    val productEntries: List<ProductEntry> = emptyList()
)
