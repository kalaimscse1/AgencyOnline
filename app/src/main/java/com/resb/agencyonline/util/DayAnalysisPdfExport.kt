package com.resb.agencyonline.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.resb.agencyonline.model.DayAnalysisReportResponse
import com.resb.agencyonline.model.RestaurantProfile
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * PDF Export utility for Day Analysis Report.
 * Generates a professional A4 landscape PDF with all report sections.
 */
class DayAnalysisPdfExport private constructor(
    private val context: Context,
    private val report: DayAnalysisReportResponse,
    private val companyProfile: RestaurantProfile?,
    private val fromDate: String,
    private val toDate: String
) {

    private val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    private val currencySymbol = "₹"

    // Page dimensions (A4 Landscape in points)
    private val pageWidth = 842f
    private val pageHeight = 595f
    private val margin = 24f
    private val contentWidth = pageWidth - 2 * margin
    private val lineHeight = 14f
    private val sectionSpacing = 10f

    // Font sizes
    private val headerFontSize = 18f
    private val subHeaderFontSize = 14f
    private val normalFontSize = 10f
    private val smallFontSize = 9f

    // Paint objects
    private val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = normalFontSize
        color = Color.BLACK
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val boldPaint = Paint(normalPaint).apply { isFakeBoldText = true }
    private val headerPaint = Paint(normalPaint).apply { textSize = headerFontSize; isFakeBoldText = true }
    private val subHeaderPaint = Paint(normalPaint).apply { textSize = subHeaderFontSize; isFakeBoldText = true }
    private val smallPaint = Paint(normalPaint).apply { textSize = smallFontSize }
    private val tableHeaderPaint = Paint(normalPaint).apply { isFakeBoldText = true; color = Color.BLACK }
    private val totalPaint = Paint(normalPaint).apply { isFakeBoldText = true; color = Color.BLACK }
    private val greenPaint = Paint(normalPaint).apply { color = Color.rgb(0, 100, 0); isFakeBoldText = true }
    private val redPaint = Paint(normalPaint).apply { color = Color.RED }

    // State
    private val pageNumber = AtomicInteger(1)
    private var y = margin
    private var page: PdfDocument.Page? = null
    private val document = PdfDocument()

    companion object {
        fun createPdf(
            context: Context,
            report: DayAnalysisReportResponse,
            companyProfile: RestaurantProfile?,
            fromDate: String,
            toDate: String
        ): File {
            val exporter = DayAnalysisPdfExport(context, report, companyProfile, fromDate, toDate)
            return exporter.generate()
        }

        fun open(context: Context, file: File) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
            context.startActivity(intent)
        }

        fun share(context: Context, file: File) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = android.content.Intent.createChooser(
                android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "Share Day Analysis Report"
            )
            context.startActivity(intent)
        }
    }

    private fun formatCurrency(value: Double): String {
        return "$currencySymbol${formatter.format(value)}"
    }

    private fun formatCurrencyOrDash(value: Double?): String {
        return value?.let { formatCurrency(it) } ?: "-"
    }

    private fun formatInt(value: Int): String {
        return formatter.format(value.toDouble())
    }

    private fun formatIntOrDash(value: Int?): String {
        return value?.let { formatInt(it) } ?: "-"
    }

    private fun generate(): File {
        val file = File(context.cacheDir, "DayAnalysisReport_${fromDate.replace("-", "")}_${toDate.replace("-", "")}.pdf")

        // Start first page
        startNewPage()

        // Draw all sections
        drawExecutiveSummary()
        drawSalesAnalysis()
        drawGstSummary()
        drawPurchaseAnalysis()
        drawReceiptsAndPayments()
        drawExpenseAnalysis()
        drawCategoryPerformance()
        drawCashReconciliation()
        drawUserCounterAnalysis()
        drawStockMovement()
        drawExceptionsAndAudit()
        drawDayClosingChecklist()
        drawRecommendedKpis()

        // Final page
        finishCurrentPage()

        // Write to file
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    private fun startNewPage() {
        val pageNum = pageNumber.getAndIncrement()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageNum).create()
        page = document.startPage(pageInfo)
        val canvas = page!!.canvas
        canvas.drawColor(Color.WHITE)
        drawHeader(canvas, pageNum)
        y = margin + 60f
    }

    private fun checkPageBreak(requiredHeight: Float) {
        if (y + requiredHeight > pageHeight - margin) {
            finishCurrentPage()
            startNewPage()
        }
    }

    private fun finishCurrentPage() {
        page?.let { p ->
            drawFooter(p.canvas, pageNumber.get())
            document.finishPage(p)
        }
    }

    private fun drawHeader(canvas: Canvas, pageNum: Int) {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f
            isFakeBoldText = true
            color = Color.BLACK
        }
        val subPaint = Paint(headerPaint).apply { textSize = 10f; isFakeBoldText = false }
        val datePaint = Paint(subPaint).apply { textSize = 9f }

        var headerY = margin

        // Company name
        companyProfile?.let {
            canvas.drawText(it.company_name, margin, headerY, headerPaint)
            headerY += 18f

            val addressParts = listOfNotNull(
                it.address1.takeIf { it.isNotBlank() },
                it.address2.takeIf { it.isNotBlank() },
                it.place.takeIf { it.isNotBlank() },
                it.pincode.takeIf { it.isNotBlank() }
            )
            if (addressParts.isNotEmpty()) {
                canvas.drawText(addressParts.joinToString(", "), margin, headerY, subPaint)
                headerY += 12f
            }

            canvas.drawText("Phone: ${it.contact_no} | Email: ${it.mail_id}", margin, headerY, subPaint)
            headerY += 12f
            if (it.tax_no.isNotBlank()) {
                canvas.drawText("GSTIN: ${it.tax_no}", margin, headerY, subPaint)
                headerY += 12f
            }
            headerY += 6f
        }

        // Report title
        canvas.drawText("Day Analysis Report", margin, headerY, headerPaint)
        headerY += 18f

        // Date range
        val periodText = "Period: $fromDate to $toDate"
        canvas.drawText(periodText, margin, headerY, datePaint)
        headerY += 12f

        // Line separator
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawLine(margin, headerY, pageWidth - margin, headerY, linePaint)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int) {
        val text = "Page $pageNum"
        val textWidth = smallPaint.measureText(text)
        canvas.drawText(text, pageWidth - margin - textWidth, pageHeight - margin / 2, smallPaint)

        // Generation timestamp
        val genText = "Generated: ${java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))}"
        canvas.drawText(genText, margin, pageHeight - margin / 2, smallPaint)
    }

    private fun drawSectionTitle(title: String) {
        checkPageBreak(20f)
        page!!.canvas.drawText(title, margin, y, subHeaderPaint)
        y += 16f

        // Underline
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }
        page!!.canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 8f
    }

    private fun drawKeyValue(
        key: String,
        value: String,
        keyPaint: Paint = normalPaint,
        valuePaint: Paint = normalPaint,
        indent: Float = 0f
    ) {
        checkPageBreak(lineHeight + 2f)
        val canvas = page!!.canvas
        canvas.drawText(key, margin + indent, y, keyPaint)
        val valueWidth = valuePaint.measureText(value)
        canvas.drawText(value, margin + contentWidth - valueWidth, y, valuePaint)
        y += lineHeight + 2f
    }

    private fun drawTableHeader(columns: List<String>, colWidths: List<Float>): Float {
        checkPageBreak(lineHeight + 8f)
        val canvas = page!!.canvas

        var x = margin
        val headerPaint = Paint(tableHeaderPaint).apply { isFakeBoldText = true }

        // Background
        val bgPaint = Paint().apply { color = Color.rgb(230, 230, 230) }
        canvas.drawRect(margin, y - 4f, margin + contentWidth, y + lineHeight + 4f, bgPaint)

        columns.forEachIndexed { index, col ->
            canvas.drawText(col, x + 4f, y + lineHeight - 2f, headerPaint)
            x += colWidths[index]
        }

        // Bottom line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawLine(margin, y + lineHeight, margin + contentWidth, y + lineHeight, linePaint)

        y += lineHeight + 4f
        return y
    }

    private fun drawTableRow(
        values: List<String>,
        colWidths: List<Float>,
        isTotal: Boolean = false,
        paint: Paint = normalPaint
    ) {
        checkPageBreak(lineHeight + 4f)
        val canvas = page!!.canvas

        val rowPaint = if (isTotal) totalPaint else paint
        var x = margin

        values.forEachIndexed { index, value ->
            val truncated = if (value.length > 30) value.substring(0, 27) + "..." else value
            canvas.drawText(truncated, x + 4f, y + lineHeight - 2f, rowPaint)
            x += colWidths[index]
        }

        // Light line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 0.3f
        }
        canvas.drawLine(margin, y + lineHeight, margin + contentWidth, y + lineHeight, linePaint)

        y += lineHeight + 2f
    }

    // Section drawing functions
    private fun drawExecutiveSummary() {
        val s = report.executiveSummary
        drawSectionTitle("1. Executive Summary")

        val items = listOf(
            "Total Sales" to formatCurrency(s.totalSales),
            "Sales Bills" to formatInt(s.salesBills),
            "Sales Return" to formatCurrency(s.salesReturn),
            "Return Vouchers" to formatInt(s.returnVouchers),
            "Net Sales" to formatCurrency(s.netSales),
            "Net Bill Count" to formatInt(s.netBillCount),
            "Purchase" to formatCurrency(s.purchase),
            "Purchase Bills" to formatInt(s.purchaseBills),
            "Receipts" to formatCurrency(s.receipts),
            "Payments" to formatCurrency(s.payments),
            "Cash Closing" to formatCurrency(s.cashClosing),
            "UPI Closing" to formatCurrency(s.upiClosing)
        )

        // Draw in 2 columns
        val colWidth = contentWidth / 2
        items.chunked(2).forEach { pair ->
            checkPageBreak(lineHeight + 4f)
            val canvas = page!!.canvas
            pair.forEachIndexed { idx, (label, value) ->
                val x = margin + idx * colWidth
                canvas.drawText(label, x + 4f, y + lineHeight - 2f, normalPaint)
                val valueWidth = boldPaint.measureText(value)
                canvas.drawText(value, x + colWidth - valueWidth - 8f, y + lineHeight - 2f, boldPaint)
            }
            y += lineHeight + 4f
        }
        y += sectionSpacing
    }

    private fun drawSalesAnalysis() {
        val s = report.salesAnalysis
        drawSectionTitle("2. Sales Analysis")

        val items = listOf(
            "Gross Taxable Value" to formatCurrency(s.grossTaxableValue),
            "CGST" to formatCurrency(s.cgst),
            "SGST" to formatCurrency(s.sgst),
            "Gross Invoice Total" to formatCurrency(s.grossInvoiceTotal),
            "Other Charges / Rounding" to formatCurrency(s.otherChargesOrRounding),
            "Total Sales" to formatCurrency(s.totalSales),
            "Sales Return" to formatCurrency(s.salesReturn),
            "Net Sales" to formatCurrency(s.netSales)
        )

        items.forEach { (label, value) ->
            drawKeyValue(label, value, normalPaint, boldPaint)
        }

        y += 4f
        drawKeyValue("Sales by Payment Mode", "", subHeaderPaint, normalPaint)

        val colWidths = listOf(contentWidth * 0.6f, contentWidth * 0.4f)
        drawTableHeader(listOf("Payment Mode", "Amount"), colWidths)

        s.paymentModes.forEach { pm ->
            drawTableRow(listOf("${pm.paymentMode} (${String.format("%.1f", pm.share)}%)", formatCurrency(pm.amount)), colWidths)
        }
        y += sectionSpacing
    }

    private fun drawGstSummary() {
        drawSectionTitle("3. Tax / GST Summary")

        val colWidths = listOf(
            contentWidth * 0.25f, // GST Slab
            contentWidth * 0.1875f, // Taxable Value
            contentWidth * 0.1875f, // CGST
            contentWidth * 0.1875f, // SGST
            contentWidth * 0.1875f  // Total Tax
        )

        drawTableHeader(listOf("GST Slab", "Taxable Value", "CGST", "SGST", "Total Tax"), colWidths)

        report.gstSummary.forEach { gst ->
            drawTableRow(listOf(
                gst.gstSlab,
                formatCurrency(gst.taxableValue),
                formatCurrency(gst.cgst),
                formatCurrency(gst.sgst),
                formatCurrency(gst.totalTax)
            ), colWidths)
        }
        y += sectionSpacing
    }

    private fun drawPurchaseAnalysis() {
        val p = report.purchaseAnalysis
        drawSectionTitle("4. Purchase & Supplier Analysis")

        val items = listOf(
            "Purchase Invoices" to formatInt(p.purchaseInvoices),
            "Purchase Value (Incl. Tax)" to formatCurrency(p.purchaseValueInclTax),
            "Purchase Returns" to formatCurrency(p.purchaseReturns),
            "Net Purchase" to formatCurrency(p.netPurchase),
            "Supplier Payments Made Today" to formatCurrency(p.supplierPaymentsMadeToday),
            "Outstanding Supplier Balance Movement" to formatCurrency(p.outstandingSupplierBalanceMovement)
        )

        items.forEach { (label, value) ->
            val pPaint = if (label == "Net Purchase") boldPaint else normalPaint
            val vPaint = if (label == "Net Purchase") totalPaint else boldPaint
            drawKeyValue(label, value, pPaint, vPaint)
        }
        y += sectionSpacing
    }

    private fun drawReceiptsAndPayments() {
        val p = report.receiptsAndPayments
        drawSectionTitle("5. Receipt & Payment Summary")

        drawKeyValue("Receipts", "", subHeaderPaint, normalPaint)

        val colWidths = listOf(contentWidth * 0.7f, contentWidth * 0.3f)
        drawTableHeader(listOf("Particular", "Amount"), colWidths)

        p.receipts.forEach { r ->
            drawTableRow(listOf(r.particular, formatCurrency(r.amount)), colWidths)
        }

        drawTableRow(listOf("Total Receipts", formatCurrency(p.totalReceipts)), colWidths, true)

        y += 4f
        drawKeyValue("Payments", "", subHeaderPaint, normalPaint)

        drawTableHeader(listOf("Particular", "Amount"), colWidths)

        p.payments.forEach { pmt ->
            drawTableRow(listOf(pmt.particular, formatCurrency(pmt.amount)), colWidths)
        }

        drawTableRow(listOf("Total Payments", formatCurrency(p.totalPayments)), colWidths, true)
        y += sectionSpacing
    }

    private fun drawExpenseAnalysis() {
        drawSectionTitle("6. Expense Analysis")

        val colWidths = listOf(contentWidth * 0.7f, contentWidth * 0.3f)
        drawTableHeader(listOf("Particular", "Amount"), colWidths)

        report.expenseAnalysis.forEach { exp ->
            drawTableRow(listOf(exp.particular, formatCurrency(exp.amount)), colWidths)
        }
        y += sectionSpacing
    }

    private fun drawCategoryPerformance() {
        drawSectionTitle("7. Item / Category Performance")

        val colWidths = listOf(
            contentWidth * 0.4f, // Category
            contentWidth * 0.2f, // Qty Sold
            contentWidth * 0.2f, // Sales Value
            contentWidth * 0.2f  // Gross Margin
        )

        drawTableHeader(listOf("Category", "Qty Sold", "Sales Value", "Gross Margin"), colWidths)

        report.itemCategoryPerformance.forEach { cat ->
            drawTableRow(listOf(
                cat.category,
                formatInt(cat.qtySold.toInt()),
                formatCurrency(cat.salesValue),
                formatCurrency(cat.grossMargin)
            ), colWidths)
        }
        y += sectionSpacing
    }

    private fun drawCashReconciliation() {
        val c = report.cashDrawerReconciliation
        drawSectionTitle("8. Cash Drawer & Bank Reconciliation")

        val items = listOf(
            "Opening Cash" to formatCurrency(c.openingCash),
            "Cash Sales" to formatCurrency(c.cashSales),
            "Cash Received Against Old Dues" to formatCurrency(c.cashReceivedAgainstOldDues),
            "Cash Expenses / Payouts" to formatCurrency(c.cashExpensesOrPayouts),
            "Cash Deposited to Bank" to formatCurrency(c.cashDepositedToBank),
            "Expected Closing Cash" to formatCurrency(c.expectedClosingCash),
            "Counted Closing Cash" to formatCurrency(c.countedClosingCash),
            "Cash Variance" to formatCurrency(c.variance)
        )

        items.forEach { (label, value) ->
            val isHighlight = label == "Expected Closing Cash" || label == "Cash Variance"
            drawKeyValue(label, value,
                if (isHighlight) boldPaint else normalPaint,
                if (isHighlight) totalPaint else boldPaint)
        }
        y += sectionSpacing
    }

    private fun drawUserCounterAnalysis() {
        drawSectionTitle("9. User / Counter Analysis")

        val colWidths = listOf(
            contentWidth * 0.35f, // User/Counter
            contentWidth * 0.1625f, // Bills
            contentWidth * 0.1625f, // Sales
            contentWidth * 0.1625f, // Returns
            contentWidth * 0.1625f  // Voids
        )

        drawTableHeader(listOf("User/Counter", "Bills", "Sales", "Returns", "Voids"), colWidths)

        report.userCounterAnalysis.forEach { u ->
            drawTableRow(listOf(
                u.userOrCounter,
                formatInt(u.bills),
                formatCurrency(u.sales),
                formatCurrency(u.returns),
                formatInt(u.voids)
            ), colWidths)
        }
        y += sectionSpacing
    }

    private fun drawStockMovement() {
        val s = report.stockMovement
        drawSectionTitle("10. Stock Movement & Alerts")

        val items = listOf(
            "Items Sold" to formatInt(s.itemsSold.toInt()),
            "Purchase Inward" to formatInt(s.purchaseInward.toInt()),
            "Sales Return Inward" to formatInt(s.salesReturnInward.toInt()),
            "Low Stock Items" to formatInt(s.lowStockItems),
            "Out of Stock Items" to formatInt(s.outOfStockItems),
            "Near Expiry Batches" to formatInt(s.nearExpiryBatches),
            "Negative Stock Items" to formatInt(s.negativeStockItems)
        )

        items.forEach { (label, value) ->
            drawKeyValue(label, value, normalPaint, boldPaint)
        }
        y += sectionSpacing
    }

    private fun drawExceptionsAndAudit() {
        drawSectionTitle("11. Exceptions & Audit Checks")

        report.exceptionsAndAudit.forEach { exc ->
            checkPageBreak(lineHeight * 3 + 4f)
            val canvas = page!!.canvas

            canvas.drawText(exc.checkName, margin, y + lineHeight - 2f, boldPaint)
            y += lineHeight + 2f

            canvas.drawText("Result: ${exc.result}", margin + 8f, y + lineHeight - 2f, normalPaint)
            y += lineHeight + 2f

            canvas.drawText("Action: ${exc.suggestedAction}", margin + 8f, y + lineHeight - 2f, smallPaint)
            y += lineHeight + 6f
        }
        y += sectionSpacing
    }

    private fun drawDayClosingChecklist() {
        drawSectionTitle("12. Day Closing Checklist")

        report.dayClosingChecklist.forEach { item ->
            checkPageBreak(lineHeight + 4f)
            val canvas = page!!.canvas
            canvas.drawText("✓ ${item.task}", margin, y + lineHeight - 2f, normalPaint)
            y += lineHeight
            canvas.drawText("  Status: ${item.status}", margin + 8f, y + lineHeight - 2f, smallPaint)
            y += lineHeight + 2f
        }
        y += sectionSpacing
    }

    private fun drawRecommendedKpis() {
        val k = report.recommendedKpis
        drawSectionTitle("13. Recommended Day Analysis KPIs")

        val items = listOf(
            "Net Sales" to formatCurrency(k.netSales),
            "Bill Count" to formatInt(k.billCount),
            "Average Bill Value" to formatCurrency(k.averageBillValue),
            "Gross Profit" to formatCurrency(k.grossProfit),
            "Discount %" to String.format("%.2f%%", k.discountPercent),
            "Sales Return %" to String.format("%.2f%%", k.salesReturnPercent),
            "Receivables Collected" to formatCurrency(k.receivablesCollected),
            "Payables Paid" to formatCurrency(k.payablesPaid),
            "Expense %" to String.format("%.2f%%", k.expensePercent),
            "Cash Variance" to formatCurrency(k.cashVariance),
            "Void Count" to formatInt(k.voidCount),
            "Low Stock Items" to formatInt(k.lowStockItemCount),
            "Negative Stock Items" to formatInt(k.negativeStockItemCount)
        )

        val colWidth = contentWidth / 2
        items.chunked(2).forEach { pair ->
            checkPageBreak(lineHeight + 4f)
            val canvas = page!!.canvas
            pair.forEachIndexed { idx, (label, value) ->
                val x = margin + idx * colWidth
                canvas.drawText(label, x + 4f, y + lineHeight - 2f, normalPaint)
                val valueWidth = boldPaint.measureText(value)
                canvas.drawText(value, x + colWidth - valueWidth - 8f, y + lineHeight - 2f, boldPaint)
            }
            y += lineHeight + 4f
        }
    }
}