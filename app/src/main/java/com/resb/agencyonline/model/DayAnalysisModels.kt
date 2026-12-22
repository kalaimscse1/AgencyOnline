package com.resb.agencyonline.model


data class DayAnalysisReportResponse(
    val reportDate: String,
    val period: String,
    val executiveSummary: DayAnalysisExecutiveSummary,
    val salesAnalysis: DayAnalysisSalesAnalysis,
    val gstSummary: List<DayAnalysisGstRow>,
    val purchaseAnalysis: DayAnalysisPurchaseAnalysis,
    val receiptsAndPayments: DayAnalysisReceiptPayment,
    val expenseAnalysis: List<DayAnalysisAmountRow>,
    val itemCategoryPerformance: List<DayAnalysisCategoryRow>,
    val cashDrawerReconciliation: DayAnalysisCashDrawer,
    val userCounterAnalysis: List<DayAnalysisUserCounterRow>,
    val stockMovement: DayAnalysisStockMovement,
    val exceptionsAndAudit: List<DayAnalysisExceptionRow>,
    val dayClosingChecklist: List<DayAnalysisChecklistRow>,
    val recommendedKpis: DayAnalysisKpis
)

data class DayAnalysisExecutiveSummary(
    val totalSales: Double,
    val salesBills: Int,
    val salesReturn: Double,
    val returnVouchers: Int,
    val netSales: Double,
    val netBillCount: Int,
    val purchase: Double,
    val purchaseBills: Int,
    val receipts: Double,
    val payments: Double,
    val cashClosing: Double,
    val upiClosing: Double
)

data class DayAnalysisPaymentModeRow(
    val paymentMode: String,
    val amount: Double,
    val share: Double
)

data class DayAnalysisSalesAnalysis(
    val grossTaxableValue: Double,
    val cgst: Double,
    val sgst: Double,
    val grossInvoiceTotal: Double,
    val otherChargesOrRounding: Double,
    val totalSales: Double,
    val salesReturn: Double,
    val netSales: Double,
    val paymentModes: List<DayAnalysisPaymentModeRow>
)

data class DayAnalysisGstRow(
    val gstSlab: String,
    val taxableValue: Double,
    val cgst: Double,
    val sgst: Double,
    val totalTax: Double
)

data class DayAnalysisPurchaseAnalysis(
    val purchaseInvoices: Int,
    val purchaseValueInclTax: Double,
    val purchaseReturns: Double,
    val netPurchase: Double,
    val supplierPaymentsMadeToday: Double,
    val outstandingSupplierBalanceMovement: Double
)

data class DayAnalysisReceiptPayment(
    val receipts: List<DayAnalysisAmountRow>,
    val payments: List<DayAnalysisAmountRow>,
    val totalReceipts: Double,
    val totalPayments: Double
)

data class DayAnalysisAmountRow(
    val particular: String,
    val amount: Double
)

data class DayAnalysisCategoryRow(
    val category: String,
    val qtySold: Double,
    val salesValue: Double,
    val grossMargin: Double
)

data class DayAnalysisCashDrawer(
    val openingCash: Double,
    val cashSales: Double,
    val cashReceivedAgainstOldDues: Double,
    val cashExpensesOrPayouts: Double,
    val cashDepositedToBank: Double,
    val expectedClosingCash: Double,
    val countedClosingCash: Double,
    val variance: Double
)

data class DayAnalysisUserCounterRow(
    val userOrCounter: String,
    val bills: Int,
    val sales: Double,
    val returns: Double,
    val voids: Int
)

data class DayAnalysisStockMovement(
    val itemsSold: Double,
    val purchaseInward: Double,
    val salesReturnInward: Double,
    val lowStockItems: Int,
    val outOfStockItems: Int,
    val nearExpiryBatches: Int,
    val negativeStockItems: Int
)

data class DayAnalysisExceptionRow(
    val checkName: String,
    val result: String,
    val suggestedAction: String
)

data class DayAnalysisChecklistRow(
    val task: String,
    val status: String
)

data class DayAnalysisKpis(
    val netSales: Double,
    val billCount: Int,
    val averageBillValue: Double,
    val grossProfit: Double,
    val discountPercent: Double,
    val salesReturnPercent: Double,
    val receivablesCollected: Double,
    val payablesPaid: Double,
    val expensePercent: Double,
    val cashVariance: Double,
    val voidCount: Int,
    val lowStockItemCount: Int,
    val negativeStockItemCount: Int
)
