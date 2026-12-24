package com.resb.agencyonline.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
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
    private val margin = 36f  // Increased margin for better appearance
    private val contentWidth = pageWidth - 2 * margin
    private val lineHeight = 15f  // Increased line height for readability
    private val sectionSpacing = 14f
    private val tableRowHeight = 18f  // Dedicated table row height
    private val tableHeaderHeight = 22f
    private val cellPadding = 6f

    // Font sizes
    private val companyNameFontSize = 22f
    private val companyInfoFontSize = 10f
    private val headerFontSize = 16f
    private val subHeaderFontSize = 13f
    private val normalFontSize = 10f
    private val smallFontSize = 8.5f
    private val tableHeaderFontSize = 10f
    private val tableCellFontSize = 9.5f

    // Paint objects
    private val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = normalFontSize
        color = Color.BLACK
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val boldPaint = Paint(normalPaint).apply { isFakeBoldText = true }
    private val companyNamePaint = Paint(normalPaint).apply {
        textSize = companyNameFontSize;
        isFakeBoldText = true
    }
    private val companyInfoPaint = Paint(normalPaint).apply {
        textSize = companyInfoFontSize;
        isFakeBoldText = false
    }
    private val headerPaint = Paint(normalPaint).apply { textSize = headerFontSize; isFakeBoldText = true }
    private val subHeaderPaint = Paint(normalPaint).apply { textSize = subHeaderFontSize; isFakeBoldText = true }
    private val smallPaint = Paint(normalPaint).apply { textSize = smallFontSize }
    private val tableHeaderPaint = Paint(normalPaint).apply {
        textSize = tableHeaderFontSize;
        isFakeBoldText = true;
        color = Color.WHITE
    }
    private val tableCellPaint = Paint(normalPaint).apply {
        textSize = tableCellFontSize;
        isFakeBoldText = false
    }
    private val tableCellRightPaint = Paint(tableCellPaint).apply {
        textAlign = Paint.Align.RIGHT
    }
    private val tableCellCenterPaint = Paint(tableCellPaint).apply {
        textAlign = Paint.Align.CENTER
    }
    private val totalPaint = Paint(tableCellPaint).apply {
        isFakeBoldText = true
    }
    private val totalRightPaint = Paint(totalPaint).apply {
        textAlign = Paint.Align.RIGHT
    }
    private val greenPaint = Paint(normalPaint).apply { color = Color.rgb(0, 100, 0); isFakeBoldText = true }
    private val redPaint = Paint(normalPaint).apply { color = Color.RED }

    // Colors for table styling
    private val tableHeaderBgColor = Color.rgb(44, 62, 80)  // Dark blue-gray
    private val tableAltRowColor = Color.rgb(245, 245, 250)  // Light gray-blue
    private val tableBorderColor = Color.rgb(200, 200, 210)
    private val tableHeaderBorderColor = Color.rgb(180, 180, 190)
    private val sectionLineColor = Color.rgb(44, 62, 80)

    // State
    private val pageNumber = AtomicInteger(1)
    private var y = margin
    private var page: PdfDocument.Page? = null
    private val document = PdfDocument()
    private var isFirstPage = true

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

        if (isFirstPage) {
            drawHeader(canvas, pageNum)
            y = margin + 100f  // Space for centered header
            isFirstPage = false
        } else {
            drawContinuationHeader(canvas, pageNum)
            y = margin + 30f  // Minimal header for continuation pages
        }
    }

    private fun checkPageBreak(requiredHeight: Float) {
        if (y + requiredHeight > pageHeight - margin - 20f) {  // Leave space for footer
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
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sectionLineColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        // Draw top decorative line
        canvas.drawLine(margin, margin, pageWidth - margin, margin, linePaint)

        var headerY = margin + 20f

        companyProfile?.let {
            // Company name - centered, large, bold
            val nameWidth = companyNamePaint.measureText(it.company_name)
            canvas.drawText(
                it.company_name,
                (pageWidth - nameWidth) / 2,
                headerY,
                companyNamePaint
            )
            headerY += 30f

            // Address parts - centered
            val addressParts = listOfNotNull(
                it.address1.takeIf { it.isNotBlank() },
                it.address2.takeIf { it.isNotBlank() },
                it.place.takeIf { it.isNotBlank() },
                it.pincode.takeIf { it.isNotBlank() }
            )
            if (addressParts.isNotEmpty()) {
                val addressText = addressParts.joinToString(", ")
                val addrWidth = companyInfoPaint.measureText(addressText)
                canvas.drawText(
                    addressText,
                    (pageWidth - addrWidth) / 2,
                    headerY,
                    companyInfoPaint
                )
                headerY += 16f
            }

            // Contact info - centered
            val contactText = "Phone: ${it.contact_no}  |  Email: ${it.mail_id}"
            val contactWidth = companyInfoPaint.measureText(contactText)
            canvas.drawText(
                contactText,
                (pageWidth - contactWidth) / 2,
                headerY,
                companyInfoPaint
            )
            headerY += 16f

            if (it.tax_no.isNotBlank()) {
                val gstText = "GSTIN: ${it.tax_no}"
                val gstWidth = companyInfoPaint.measureText(gstText)
                canvas.drawText(
                    gstText,
                    (pageWidth - gstWidth) / 2,
                    headerY,
                    companyInfoPaint
                )
                headerY += 16f
            }
        }

        headerY += 10f

        // Report title - centered
        val reportTitle = "Day Analysis Report"
        val titleWidth = headerPaint.measureText(reportTitle)
        canvas.drawText(
            reportTitle,
            (pageWidth - titleWidth) / 2,
            headerY,
            headerPaint
        )
        headerY += 22f

        // Date range - centered
        val periodText = "Period: $fromDate to $toDate"
        val periodWidth = subHeaderPaint.measureText(periodText)
        canvas.drawText(
            periodText,
            (pageWidth - periodWidth) / 2,
            headerY,
            subHeaderPaint
        )
        headerY += 20f

        // Bottom decorative line
        canvas.drawLine(margin, headerY, pageWidth - margin, headerY, linePaint)
    }

    private fun drawContinuationHeader(canvas: Canvas, pageNum: Int) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sectionLineColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var headerY = margin

        // Report title - left aligned on continuation pages
        canvas.drawText("Day Analysis Report (cont.)", margin, headerY, headerPaint)
        headerY += 18f

        // Date range
        val periodText = "Period: $fromDate to $toDate"
        canvas.drawText(periodText, margin, headerY, subHeaderPaint)
        headerY += 16f

        // Line separator
        canvas.drawLine(margin, headerY, pageWidth - margin, headerY, linePaint)
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int) {
        val footerY = pageHeight - margin / 2

        // Page number - centered at bottom
        val pageText = "Page $pageNum"
        val pageWidthText = smallPaint.measureText(pageText)
        canvas.drawText(pageText, (pageWidth - pageWidthText) / 2, footerY, smallPaint)

        // Generation timestamp - left aligned
        val genText = "Generated: ${java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))}"
        canvas.drawText(genText, margin, footerY, smallPaint)

        // Report title - right aligned on footer
        val reportFooterText = "Day Analysis Report"
        val reportFooterWidth = smallPaint.measureText(reportFooterText)
        canvas.drawText(reportFooterText, pageWidth - margin - reportFooterWidth, footerY, smallPaint)

        // Thin line above footer
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tableBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }
        canvas.drawLine(margin, footerY - 10f, pageWidth - margin, footerY - 10f, linePaint)
    }

    private fun drawSectionTitle(title: String) {
        checkPageBreak(28f)
        val canvas = page!!.canvas

        // Section title text
        val titlePaint = Paint(subHeaderPaint).apply { color = tableHeaderBgColor }
        canvas.drawText(title, margin, y + lineHeight + 2f, titlePaint)
        y += 28f

        // Underline
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sectionLineColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 12f
    }

    private fun drawKeyValue(
        key: String,
        value: String,
        keyPaint: Paint = normalPaint,
        valuePaint: Paint = boldPaint,
        indent: Float = 0f
    ) {
        checkPageBreak(lineHeight + 4f)
        val canvas = page!!.canvas
        canvas.drawText(key, margin + indent + cellPadding, y + lineHeight - 3f, keyPaint)
        val valueWidth = valuePaint.measureText(value)
        canvas.drawText(value, margin + contentWidth - valueWidth - cellPadding, y + lineHeight - 3f, valuePaint)
        y += lineHeight + 3f
    }

    private fun drawTableHeader(columns: List<String>, colWidths: List<Float>, alignments: List<Paint.Align> = List(columns.size) { Paint.Align.LEFT }): Float {
        checkPageBreak(tableHeaderHeight + 8f)
        val canvas = page!!.canvas

        var x = margin
        val bgPaint = Paint().apply { color = tableHeaderBgColor }
        canvas.drawRect(margin, y - 4f, margin + contentWidth, y + tableHeaderHeight, bgPaint)

        columns.forEachIndexed { index, col ->
            val align = alignments[index]
            val paint = when (align) {
                Paint.Align.RIGHT -> tableHeaderPaint.apply { textAlign = Paint.Align.RIGHT }
                Paint.Align.CENTER -> tableHeaderPaint.apply { textAlign = Paint.Align.CENTER }
                else -> tableHeaderPaint.apply { textAlign = Paint.Align.LEFT }
            }
            val colWidth = colWidths[index]
            val textX = when (align) {
                Paint.Align.LEFT -> x + cellPadding
                Paint.Align.RIGHT -> x + colWidth - cellPadding
                Paint.Align.CENTER -> x + colWidth / 2
            }
            canvas.drawText(col, textX, y + tableHeaderHeight - 5f, paint)
            x += colWidth
        }

        // Bottom border line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tableHeaderBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawLine(margin, y + tableHeaderHeight, margin + contentWidth, y + tableHeaderHeight, linePaint)

        y += tableHeaderHeight + 2f
        return y
    }

    private fun drawTableRow(
        values: List<String>,
        colWidths: List<Float>,
        alignments: List<Paint.Align> = List(values.size) { Paint.Align.LEFT },
        isTotal: Boolean = false,
        isAlternate: Boolean = false
    ) {
        checkPageBreak(tableRowHeight + 4f)
        val canvas = page!!.canvas

        // Alternate row background
        if (isAlternate && !isTotal) {
            val bgPaint = Paint().apply { color = tableAltRowColor }
            canvas.drawRect(margin, y - 2f, margin + contentWidth, y + tableRowHeight + 2f, bgPaint)
        } else if (isTotal) {
            val bgPaint = Paint().apply { color = Color.rgb(235, 240, 245) }
            canvas.drawRect(margin, y - 2f, margin + contentWidth, y + tableRowHeight + 2f, bgPaint)
        }

        var x = margin
        values.forEachIndexed { index, value ->
            val align = alignments[index]
            val colWidth = colWidths[index]
            val paint = when {
                isTotal && align == Paint.Align.RIGHT -> totalRightPaint
                isTotal -> totalPaint
                align == Paint.Align.RIGHT -> tableCellRightPaint
                align == Paint.Align.CENTER -> tableCellCenterPaint
                else -> tableCellPaint
            }
            val textX = when (align) {
                Paint.Align.LEFT -> x + cellPadding
                Paint.Align.RIGHT -> x + colWidth - cellPadding
                Paint.Align.CENTER -> x + colWidth / 2
            }
            // Truncate if too long for the column
            val maxChars = (colWidth / (tableCellFontSize * 0.55)).toInt()
            val displayValue = if (value.length > maxChars && maxChars > 10) {
                value.substring(0, maxChars - 3) + "..."
            } else value
            canvas.drawText(displayValue, textX, y + tableRowHeight - 4f, paint)
            x += colWidth
        }

        // Row separator line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isTotal) tableHeaderBorderColor else tableBorderColor
            style = Paint.Style.STROKE
            strokeWidth = if (isTotal) 1f else 0.4f
        }
        canvas.drawLine(margin, y + tableRowHeight, margin + contentWidth, y + tableRowHeight, linePaint)

        y += tableRowHeight + 2f
    }

    // Section drawing functions
    private fun drawExecutiveSummary() {
        val s = report.executiveSummary
        drawSectionTitle("1 Executive Summary")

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

        val colWidth = contentWidth / 2
        items.chunked(2).forEachIndexed { rowIndex, pair ->
            checkPageBreak(lineHeight + 4f)
            val canvas = page!!.canvas

            // Alternate row background
            if (rowIndex % 2 == 1) {
                val bgPaint = Paint().apply { color = tableAltRowColor }
                canvas.drawRect(margin, y - 2f, margin + contentWidth, y + lineHeight + 4f, bgPaint)
            }

            pair.forEachIndexed { idx, (label, value) ->
                val x = margin + idx * colWidth
                canvas.drawText(label, x + cellPadding, y + lineHeight - 3f, normalPaint)
                val valueWidth = boldPaint.measureText(value)
                canvas.drawText(value, x + colWidth - valueWidth - cellPadding, y + lineHeight - 3f, boldPaint)
            }

            // Light separator
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tableBorderColor
                style = Paint.Style.STROKE
                strokeWidth = 0.4f
            }
            canvas.drawLine(margin, y + lineHeight + 2f, margin + contentWidth, y + lineHeight + 2f, linePaint)

            y += lineHeight + 6f
        }
        y += sectionSpacing
    }

    @SuppressLint("DefaultLocale")
    private fun drawSalesAnalysis() {
        val s = report.salesAnalysis
        drawSectionTitle("2 Sales Analysis")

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
            val isHighlight = label == "Net Sales" || label == "Total Sales"
            drawKeyValue(label, value,
                if (isHighlight) boldPaint else normalPaint,
                if (isHighlight) totalPaint else boldPaint)
        }

        y += 6f
        drawKeyValue("Sales by Payment Mode", "", subHeaderPaint, normalPaint)

        val colWidths = listOf(contentWidth * 0.6f, contentWidth * 0.4f)
        drawTableHeader(
            listOf("Payment Mode", "Amount"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT)
        )

        s.paymentModes.forEachIndexed { idx, pm ->
            drawTableRow(
                listOf("${pm.paymentMode} (${String.format("%.2f", pm.share)}%)", formatCurrency(pm.amount)),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }
        y += sectionSpacing
    }

    private fun drawGstSummary() {
        drawSectionTitle("3 Tax / GST Summary")

        val colWidths = listOf(
            contentWidth * 0.25f, // GST Slab
            contentWidth * 0.1875f, // Taxable Value
            contentWidth * 0.1875f, // CGST
            contentWidth * 0.1875f, // SGST
            contentWidth * 0.1875f  // Total Tax
        )

        drawTableHeader(
            listOf("GST Slab", "Taxable Value", "CGST", "SGST", "Total Tax"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT)
        )

        report.gstSummary.forEachIndexed { idx, gst ->
            drawTableRow(
                listOf(
                    gst.gstSlab,
                    formatCurrency(gst.taxableValue),
                    formatCurrency(gst.cgst),
                    formatCurrency(gst.sgst),
                    formatCurrency(gst.totalTax)
                ),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }
        y += sectionSpacing
    }

    private fun drawPurchaseAnalysis() {
        val p = report.purchaseAnalysis
        drawSectionTitle("4 Purchase & Supplier Analysis")

        val items = listOf(
            "Purchase Invoices" to formatInt(p.purchaseInvoices),
            "Purchase Value (Incl. Tax)" to formatCurrency(p.purchaseValueInclTax),
            "Purchase Returns" to formatCurrency(p.purchaseReturns),
            "Net Purchase" to formatCurrency(p.netPurchase),
            "Supplier Payments Made Today" to formatCurrency(p.supplierPaymentsMadeToday),
            "Outstanding Supplier Balance Movement" to formatCurrency(p.outstandingSupplierBalanceMovement)
        )

        items.forEach { (label, value) ->
            val isHighlight = label == "Net Purchase"
            drawKeyValue(label, value,
                if (isHighlight) boldPaint else normalPaint,
                if (isHighlight) totalPaint else boldPaint)
        }
        y += sectionSpacing
    }

    private fun drawReceiptsAndPayments() {
        val p = report.receiptsAndPayments
        drawSectionTitle("5 Receipt & Payment Summary")

        drawKeyValue("Receipts", "", subHeaderPaint, normalPaint)

        val colWidths = listOf(contentWidth * 0.7f, contentWidth * 0.3f)
        drawTableHeader(
            listOf("Particular", "Amount"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT)
        )

        p.receipts.forEachIndexed { idx, r ->
            drawTableRow(
                listOf(r.particular, formatCurrency(r.amount)),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }

        drawTableRow(
            listOf("Total Receipts", formatCurrency(p.totalReceipts)),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT),
            isTotal = true
        )

        y += 6f
        drawKeyValue("Payments", "", subHeaderPaint, normalPaint)

        drawTableHeader(
            listOf("Particular", "Amount"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT)
        )

        p.payments.forEachIndexed { idx, pmt ->
            drawTableRow(
                listOf(pmt.particular, formatCurrency(pmt.amount)),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }

        drawTableRow(
            listOf("Total Payments", formatCurrency(p.totalPayments)),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT),
            isTotal = true
        )
        y += sectionSpacing
    }

    private fun drawExpenseAnalysis() {
        drawSectionTitle("6 Expense Analysis")

        val colWidths = listOf(contentWidth * 0.7f, contentWidth * 0.3f)
        drawTableHeader(
            listOf("Particular", "Amount"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT)
        )

        report.expenseAnalysis.forEachIndexed { idx, exp ->
            drawTableRow(
                listOf(exp.particular, formatCurrency(exp.amount)),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }
        y += sectionSpacing
    }

    private fun drawCategoryPerformance() {
        drawSectionTitle("7 Item / Category Performance")

        val colWidths = listOf(
            contentWidth * 0.4f, // Category
            contentWidth * 0.2f, // Qty Sold
            contentWidth * 0.2f, // Sales Value
            contentWidth * 0.2f  // Gross Margin
        )

        drawTableHeader(
            listOf("Category", "Qty Sold", "Sales Value", "Gross Margin"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT)
        )

        report.itemCategoryPerformance.forEachIndexed { idx, cat ->
            drawTableRow(
                listOf(
                    cat.category,
                    formatInt(cat.qtySold.toInt()),
                    formatCurrency(cat.salesValue),
                    formatCurrency(cat.grossMargin)
                ),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }
        y += sectionSpacing
    }

    private fun drawCashReconciliation() {
        val c = report.cashDrawerReconciliation
        drawSectionTitle("8 Cash Drawer & Bank Reconciliation")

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
        drawSectionTitle("9 User / Counter Analysis")

        val colWidths = listOf(
            contentWidth * 0.35f, // User/Counter
            contentWidth * 0.1625f, // Bills
            contentWidth * 0.1625f, // Sales
            contentWidth * 0.1625f, // Returns
            contentWidth * 0.1625f  // Voids
        )

        drawTableHeader(
            listOf("User/Counter", "Bills", "Sales", "Returns", "Voids"),
            colWidths,
            listOf(Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT)
        )

        report.userCounterAnalysis.forEachIndexed { idx, u ->
            drawTableRow(
                listOf(
                    u.userOrCounter,
                    formatInt(u.bills),
                    formatCurrency(u.sales),
                    formatCurrency(u.returns),
                    formatInt(u.voids)
                ),
                colWidths,
                listOf(Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT),
                isAlternate = idx % 2 == 1
            )
        }
        y += sectionSpacing
    }

    private fun drawStockMovement() {
        val s = report.stockMovement
        drawSectionTitle("10 Stock Movement & Alerts")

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
        drawSectionTitle("11 Exceptions & Audit Checks")

        report.exceptionsAndAudit.forEachIndexed { idx, exc ->
            checkPageBreak(tableRowHeight * 3 + 10f)
            val canvas = page!!.canvas

            // Alternate background for each exception block
            if (idx % 2 == 1) {
                val bgPaint = Paint().apply { color = tableAltRowColor }
                canvas.drawRect(margin, y - 2f, margin + contentWidth, y + tableRowHeight * 3 + 6f, bgPaint)
            }

            canvas.drawText(exc.checkName, margin + cellPadding, y + tableRowHeight - 4f, boldPaint)
            y += tableRowHeight + 2f

            canvas.drawText("Result: ${exc.result}", margin + cellPadding * 2, y + tableRowHeight - 4f, normalPaint)
            y += tableRowHeight + 2f

            canvas.drawText("Action: ${exc.suggestedAction}", margin + cellPadding * 2, y + tableRowHeight - 4f, smallPaint)
            y += tableRowHeight + 6f
        }
        y += sectionSpacing
    }

    private fun drawDayClosingChecklist() {
        drawSectionTitle("12 Day Closing Checklist")

        report.dayClosingChecklist.forEachIndexed { idx, item ->
            checkPageBreak(tableRowHeight * 2 + 6f)
            val canvas = page!!.canvas

            // Alternate background
            if (idx % 2 == 1) {
                val bgPaint = Paint().apply { color = tableAltRowColor }
                canvas.drawRect(margin, y - 2f, margin + contentWidth, y + tableRowHeight * 2 + 2f, bgPaint)
            }

            canvas.drawText("✓ ${item.task}", margin + cellPadding, y + tableRowHeight - 4f, normalPaint)
            y += tableRowHeight
            canvas.drawText("  Status: ${item.status}", margin + cellPadding * 2, y + tableRowHeight - 4f, smallPaint)
            y += tableRowHeight + 4f
        }
        y += sectionSpacing
    }

    private fun drawRecommendedKpis() {
        val k = report.recommendedKpis
        drawSectionTitle("13 Recommended Day Analysis KPIs")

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
        items.chunked(2).forEachIndexed { rowIndex, pair ->
            checkPageBreak(lineHeight + 4f)
            val canvas = page!!.canvas

            // Alternate row background
            if (rowIndex % 2 == 1) {
                val bgPaint = Paint().apply { color = tableAltRowColor }
                canvas.drawRect(margin, y - 2f, margin + contentWidth, y + lineHeight + 4f, bgPaint)
            }

            pair.forEachIndexed { idx, (label, value) ->
                val x = margin + idx * colWidth
                canvas.drawText(label, x + cellPadding, y + lineHeight - 3f, normalPaint)
                val valueWidth = boldPaint.measureText(value)
                canvas.drawText(value, x + colWidth - valueWidth - cellPadding, y + lineHeight - 3f, boldPaint)
            }

            // Light separator
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tableBorderColor
                style = Paint.Style.STROKE
                strokeWidth = 0.4f
            }
            canvas.drawLine(margin, y + lineHeight + 2f, margin + contentWidth, y + lineHeight + 2f, linePaint)

            y += lineHeight + 6f
        }
    }
}