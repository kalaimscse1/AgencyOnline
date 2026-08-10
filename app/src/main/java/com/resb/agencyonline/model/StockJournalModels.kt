package com.resb.agencyonline.model

/**
 * In-memory cart item used while building a Stock Journal entry (godown transfer).
 * Converted to TblItemDetailsRequest / TblVoucherDetailsRequest on save.
 */
data class StockJournalCartItem(
    val item: InvItemMaster,
    val menuItemResponse: TblMenuItemResponse,
    val batchNumber: String,    // display / batch_number string
    val boxQty: Double,         // number of boxes
    val nos: Double,            // number of pieces
    val totalQty: Double,       // effective qty (nos + box conversion)
    val rate: Double,           // cost / purchase rate
    val amount: Double,         // totalQty * rate
    val productEntries: List<ProductEntry> = emptyList()
)
