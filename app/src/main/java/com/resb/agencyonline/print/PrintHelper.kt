package com.resb.agencyonline.print

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withRotation
import androidx.core.net.toUri
import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.GstSummary
import com.resb.agencyonline.model.InvoiceData
import com.resb.agencyonline.model.LineItem
import com.resb.agencyonline.model.LogoPosition
import com.resb.agencyonline.model.PrintPaperSize
import com.resb.agencyonline.model.PrintSettings

/**
 * Renders a [DocumentTemplate] as a simple HTML document and hands it to
 * Android's standard print framework, so it works with any printer already
 * registered on the device (Wi-Fi/USB printers, "Save as PDF", etc.).
 */object PrintHelper {

    fun printDocument(
        context: Context,
        template: DocumentTemplate,
        settings: PrintSettings,
        documentTitle: String = "Document",
        /** Pass real invoice data to populate items / totals / GST in the print output. */
        invoiceData: InvoiceData? = null
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val mediaSize = mapPaperSizeToMediaSize(settings.paperSize)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(
                if (settings.orientation.name == "LANDSCAPE") mediaSize.asLandscape()
                else mediaSize
            )
            .setResolution(PrintAttributes.Resolution("default", "Default", 300, 300))
            .setMinMargins(
                PrintAttributes.Margins(
                    mmToMils(settings.marginLeftMm),
                    mmToMils(settings.marginTopMm),
                    mmToMils(settings.marginRightMm),
                    mmToMils(settings.marginBottomMm)
                )
            )
            .build()
        val sampleInvoice = InvoiceData(
            invoiceNo = "INV-2026-000123",
            invoiceDate = "11/07/2026",
            dueDate = "18/07/2026",

            // Customer
            customerName = "ABC Traders",
            customerAddress = "12, Main Road, Madurai, Tamil Nadu - 625001",
            customerGstin = "33ABCDE1234F1Z5",
            customerPhone = "9876543210",

            // Items
            items = listOf(
                LineItem(
                    name = "Basmati Rice 25Kg",
                    hsnCode = "10063020",
                    qty = 2.0,
                    unit = "Bag",
                    rate = 1850.00,
                    discountPct = 5.0,
                    gstPct = 5.0,
                    amount = 3515.00
                ),
                LineItem(
                    name = "Sunflower Oil 1L",
                    hsnCode = "15121910",
                    qty = 12.0,
                    unit = "Bottle",
                    rate = 180.00,
                    discountPct = 0.0,
                    gstPct = 5.0,
                    amount = 2160.00
                ),
                LineItem(
                    name = "A4 Paper Bundle",
                    hsnCode = "48025690",
                    qty = 5.0,
                    unit = "Pack",
                    rate = 320.00,
                    discountPct = 10.0,
                    gstPct = 12.0,
                    amount = 1440.00
                ),
                LineItem(
                    name = "USB Keyboard",
                    hsnCode = "84716040",
                    qty = 3.0,
                    unit = "Nos",
                    rate = 850.00,
                    discountPct = 5.0,
                    gstPct = 18.0,
                    amount = 2422.50
                ),
                LineItem(
                    name = "Wireless Mouse",
                    hsnCode = "84716060",
                    qty = 2.0,
                    unit = "Nos",
                    rate = 950.00,
                    discountPct = 0.0,
                    gstPct = 18.0,
                    amount = 1900.00
                )
            ),

            // Totals
            subTotal = 11310.00,
            discountAmount = 372.50,
            taxableAmount = 10937.50,

            gstSummaryList = listOf(
                GstSummary(
                    rate = 5.0,
                    taxableAmount = 5675.00,
                    cgst = 141.88,
                    sgst = 141.88,
                    igst = 0.0
                ),
                GstSummary(
                    rate = 12.0,
                    taxableAmount = 1440.00,
                    cgst = 86.40,
                    sgst = 86.40,
                    igst = 0.0
                ),
                GstSummary(
                    rate = 18.0,
                    taxableAmount = 3822.50,
                    cgst = 344.03,
                    sgst = 344.03,
                    igst = 0.0
                )
            ),

            totalGst = 1144.62,
            roundOff = -0.12,
            grandTotal = 12082.00,
            amountInWords = "Rupees Twelve Thousand Eighty Two Only",

            // Intra-state (CGST + SGST)
            isInterState = false
        )

        val adapter = DocumentPrintAdapter(
            context,
            template,
            settings,
            documentTitle,
            attributes,
            sampleInvoice
        )
        printManager.print(documentTitle, adapter, attributes)
    }

    private fun mapPaperSizeToMediaSize(paperSize: PrintPaperSize): PrintAttributes.MediaSize {
        return when (paperSize) {
            PrintPaperSize.A4 -> PrintAttributes.MediaSize.ISO_A4
            PrintPaperSize.A5 -> PrintAttributes.MediaSize.ISO_A5
            PrintPaperSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
            PrintPaperSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
            else -> PrintAttributes.MediaSize.ISO_A4
        }
    }

    /** Convert millimetres to thousandths of an inch (mils) */
    private fun mmToMils(mm: Float): Int = (mm * 1000f / 25.4f).toInt()

    /**
     * Generate a single-page PDF with template header/footer and optional invoice data.
     *
     * @param invoiceData When non-null the PDF includes the real item table, totals and GST values.
     *                    When null the output is identical to the previous placeholder layout.
     */
    fun generatePreviewPdf(
        context: Context,
        template: DocumentTemplate,
        settings: PrintSettings,
        invoiceData: InvoiceData? = null
    ): PdfDocument {
        // Thermal paper has 0 heightMm (continuous roll) — use a safe default for PDF preview
        val widthMm = if (settings.paperSize.widthMm > 0f) settings.paperSize.widthMm else 80f
        val heightMm = if (settings.paperSize.heightMm > 0f) settings.paperSize.heightMm else 200f
        val widthPt = mmToPt(widthMm).toInt().coerceAtLeast(100)
        val heightPt = mmToPt(heightMm).toInt().coerceAtLeast(200)

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(widthPt, heightPt, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        drawTemplateContent(context, canvas, template, settings, widthPt, heightPt, invoiceData)

        pdfDocument.finishPage(page)
        return pdfDocument
    }

    private fun drawTemplateContent(
        context: Context,
        canvas: Canvas, template: DocumentTemplate,
        settings: PrintSettings, widthPt: Int, heightPt: Int,
        invoiceData: InvoiceData? = null
    ) {
        val marginLeft = mmToPt(settings.marginLeftMm)
        val marginTop = mmToPt(settings.marginTopMm)
        val marginRight = mmToPt(settings.marginRightMm)
        val marginBottom = mmToPt(settings.marginBottomMm)
        val contentWidth = widthPt - marginLeft - marginRight

        val paint = Paint().apply { isAntiAlias = true }

        // Background
        paint.color = Color.WHITE
        canvas.drawRect(0f, 0f, widthPt.toFloat(), heightPt.toFloat(), paint)

        var y = marginTop

        // ── Logo ──────────────────────────────────────────────────────────────
        if (template.logoUri.isNotBlank()) {
            try {
                val uri = template.logoUri.toUri()
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    if (bitmap != null) {
                        val logoHeight = 45f * template.logoSizeMultiplier
                        val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                        val logoWidth = logoHeight * ratio

                        val x = when (template.logoPosition) {
                            LogoPosition.LEFT -> marginLeft
                            LogoPosition.CENTER -> marginLeft + (contentWidth - logoWidth) / 2f
                            LogoPosition.RIGHT -> marginLeft + contentWidth - logoWidth
                        }

                        val destRect = RectF(x, y, x + logoWidth, y + logoHeight)
                        canvas.drawBitmap(bitmap, null, destRect, paint)
                        y += logoHeight + 10f
                    }
                }
            } catch (e: Exception) {
                // Ignore logo if loading fails
            }
        }

        // Header box
        if (settings.showHeader && template.headerText.isNotBlank()) {
            paint.color = template.primaryColor.toColorInt()
            canvas.drawRect(marginLeft, y, marginLeft + contentWidth, y + 60f, paint)
            paint.color = Color.WHITE
            paint.textSize = 22f
            paint.isFakeBoldText = true
            canvas.drawText(template.headerText, marginLeft + 12f, y + 38f, paint)
            y += 70f
        }

        // Business name
        paint.color = Color.DKGRAY
        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText(
            template.businessName.ifBlank { "Business Name" },
            marginLeft,
            y + 20f,
            paint
        )
        y += 25f

        // Business details
        paint.color = Color.GRAY
        paint.textSize = 10f
        paint.isFakeBoldText = false
        if (template.businessAddress.isNotBlank()) {
            canvas.drawText(template.businessAddress, marginLeft, y + 14f, paint); y += 16f
        }
        if (template.businessPhone.isNotBlank() || template.businessEmail.isNotBlank()) {
            canvas.drawText(
                "${template.businessPhone}  ${template.businessEmail}",
                marginLeft,
                y + 14f,
                paint
            )
            y += 16f
        }
        if (template.businessGstin.isNotBlank()) {
            canvas.drawText(
                "GSTIN: ${template.businessGstin}",
                marginLeft,
                y + 14f,
                paint
            ); y += 16f
        }

        // Separator
        y += 10f
        paint.color = Color.LTGRAY
        canvas.drawLine(marginLeft, y, marginLeft + contentWidth, y, paint)
        y += 20f

        // Template type label
        paint.color = Color.DKGRAY
        paint.textSize = 13f
        paint.isFakeBoldText = true
        canvas.drawText(template.templateType.displayName.uppercase(), marginLeft, y, paint)
        y += 30f

        // ── Invoice meta (No., Date, Customer) ─────────────────────────────────
        if (invoiceData != null) {
            paint.textSize = 10f
            paint.isFakeBoldText = false
            paint.color = Color.DKGRAY
            if (invoiceData.invoiceNo.isNotBlank()) {
                canvas.drawText("Invoice No: ${invoiceData.invoiceNo}", marginLeft, y + 14f, paint)
                y += 16f
            }
            if (invoiceData.invoiceDate.isNotBlank()) {
                canvas.drawText("Date: ${invoiceData.invoiceDate}", marginLeft, y + 14f, paint)
                y += 16f
            }
            if (invoiceData.dueDate.isNotBlank()) {
                canvas.drawText("Due Date: ${invoiceData.dueDate}", marginLeft, y + 14f, paint)
                y += 16f
            }
            if (invoiceData.customerName.isNotBlank()) {
                paint.isFakeBoldText = true
                canvas.drawText("Bill To: ${invoiceData.customerName}", marginLeft, y + 14f, paint)
                y += 16f
                paint.isFakeBoldText = false
                if (invoiceData.customerAddress.isNotBlank()) {
                    canvas.drawText(
                        invoiceData.customerAddress,
                        marginLeft,
                        y + 14f,
                        paint
                    ); y += 16f
                }
                if (invoiceData.customerPhone.isNotBlank()) {
                    canvas.drawText(
                        "Ph: ${invoiceData.customerPhone}",
                        marginLeft,
                        y + 14f,
                        paint
                    ); y += 16f
                }
                if (invoiceData.customerGstin.isNotBlank()) {
                    canvas.drawText(
                        "GSTIN: ${invoiceData.customerGstin}",
                        marginLeft,
                        y + 14f,
                        paint
                    ); y += 16f
                }
            }
            y += 8f
        }

        // ── Item table ─────────────────────────────────────────────────────────
        if (invoiceData != null && invoiceData.items.isNotEmpty()) {
            val colItem = marginLeft
            val colQty = marginLeft + contentWidth * 0.52f
            val colRate = marginLeft + contentWidth * 0.68f
            val colAmt = marginLeft + contentWidth * 0.84f

            // Table header background
            paint.color = template.primaryColor.toColorInt()
            canvas.drawRect(marginLeft, y, marginLeft + contentWidth, y + 18f, paint)
            paint.color = Color.WHITE
            paint.textSize = 9f
            paint.isFakeBoldText = true
            canvas.drawText("Item", colItem + 2f, y + 13f, paint)
            canvas.drawText("Qty", colQty, y + 13f, paint)
            canvas.drawText("Rate", colRate, y + 13f, paint)
            canvas.drawText("Amount", colAmt, y + 13f, paint)
            if (template.showHsnCode)
                canvas.drawText("HSN", marginLeft + contentWidth * 0.38f, y + 13f, paint)
            if (template.showGstPercent)
                canvas.drawText("GST%", marginLeft + contentWidth * 0.76f, y + 13f, paint)
            y += 20f

            // Rows
            paint.color = Color.DKGRAY
            paint.isFakeBoldText = false
            for ((index, item) in invoiceData.items.withIndex()) {
                if (index % 2 == 1) {
                    paint.color = "#F5F5F5".toColorInt()
                    canvas.drawRect(marginLeft, y, marginLeft + contentWidth, y + 16f, paint)
                }
                paint.color = Color.DKGRAY
                canvas.drawText(item.name.take(28), colItem + 2f, y + 12f, paint)
                canvas.drawText("%.2f".format(item.qty), colQty, y + 12f, paint)
                canvas.drawText("%.2f".format(item.rate), colRate, y + 12f, paint)
                canvas.drawText("%.2f".format(item.amount), colAmt, y + 12f, paint)
                if (template.showHsnCode && item.hsnCode.isNotBlank())
                    canvas.drawText(item.hsnCode, marginLeft + contentWidth * 0.38f, y + 12f, paint)
                if (template.showGstPercent)
                    canvas.drawText(
                        "${item.gstPct}%",
                        marginLeft + contentWidth * 0.76f,
                        y + 12f,
                        paint
                    )
                y += 17f
            }

            // Bottom table border
            paint.color = Color.LTGRAY
            canvas.drawLine(marginLeft, y, marginLeft + contentWidth, y, paint)
            y += 12f

            // ── Totals ─────────────────────────────────────────────────────────
            val labelX = marginLeft + contentWidth * 0.54f
            val valueX = marginLeft + contentWidth - 4f
            paint.textSize = 10f

            fun drawTotalRow(label: String, value: String, bold: Boolean = false) {
                paint.isFakeBoldText = bold
                paint.color = if (bold) Color.DKGRAY else Color.GRAY
                canvas.drawText(label, labelX, y + 14f, paint)
                canvas.drawText(value, valueX, y + 14f, paint)
                y += 16f
            }

            drawTotalRow("Sub Total:", "%.2f".format(invoiceData.subTotal))
            if (invoiceData.discountAmount > 0)
                drawTotalRow("Discount:", "-%.2f".format(invoiceData.discountAmount))
            if (invoiceData.discountAmount > 0)
                drawTotalRow("Taxable Amt:", "%.2f".format(invoiceData.taxableAmount))

            // Per-rate GST rows
            for (gst in invoiceData.gstSummaryList) {
                if (invoiceData.isInterState) {
                    drawTotalRow("IGST @${gst.rate}%:", "%.2f".format(gst.igst))
                } else {
                    drawTotalRow("CGST @${gst.rate / 2}%:", "%.2f".format(gst.cgst))
                    drawTotalRow("SGST @${gst.rate / 2}%:", "%.2f".format(gst.sgst))
                }
            }
            drawTotalRow("Total GST:", "%.2f".format(invoiceData.totalGst))
            if (invoiceData.roundOff != 0.0)
                drawTotalRow("Round Off:", "%.2f".format(invoiceData.roundOff))

            // Grand total highlighted row
            paint.color = template.primaryColor.toColorInt()
            canvas.drawRect(
                marginLeft + contentWidth * 0.50f,
                y,
                marginLeft + contentWidth,
                y + 20f,
                paint
            )
            paint.color = Color.WHITE
            paint.isFakeBoldText = true
            paint.textSize = 11f
            canvas.drawText("Grand Total:", labelX, y + 15f, paint)
            canvas.drawText("%.2f".format(invoiceData.grandTotal), valueX, y + 15f, paint)
            y += 26f

            // Amount in words
            if (invoiceData.amountInWords.isNotBlank()) {
                paint.color = Color.GRAY
                paint.textSize = 9f
                paint.isFakeBoldText = false
                canvas.drawText("(${invoiceData.amountInWords})", marginLeft, y + 14f, paint)
                y += 18f
            }
            y += 8f
        }

        // Footer
        if (settings.showFooter && template.footerText.isNotBlank()) {
            val footerY = heightPt - marginBottom - 40f
            paint.color = Color.LTGRAY
            canvas.drawLine(marginLeft, footerY, marginLeft + contentWidth, footerY, paint)
            paint.color = Color.GRAY
            paint.textSize = 10f
            paint.isFakeBoldText = false
            canvas.drawText(template.footerText, marginLeft, footerY + 20f, paint)
        }

        // Watermark
        if (settings.showWatermark && settings.watermarkText.isNotBlank()) {
            paint.color = Color.argb(40, 200, 0, 0)
            paint.textSize = 80f
            paint.isFakeBoldText = true
            canvas.withRotation(-45f, widthPt / 2f, heightPt / 2f) {
                drawText(settings.watermarkText, widthPt / 2f - 120f, heightPt / 2f, paint)
            }
        }
    }

    private fun mmToPt(mm: Float) = mm * 2.8346f
}