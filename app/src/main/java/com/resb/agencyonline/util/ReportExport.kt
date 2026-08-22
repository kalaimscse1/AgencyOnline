package com.resb.agencyonline.util

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.resb.agencyonline.model.RestaurantProfile
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class ReportExportData(
    val title: String,
    val columns: List<String>,
    val rows: List<List<String>>,
    val restaurantProfile: RestaurantProfile? = null
)

object ReportExport {
    fun createPdf(context: Context, data: ReportExportData): File {
        val file = File(context.cacheDir, "${safeName(data.title)}.pdf")
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            color = android.graphics.Color.BLACK
        }
        val boldPaint = Paint(paint).apply { isFakeBoldText = true }
        val headerPaint = Paint(paint).apply { 
            textSize = 12f
            isFakeBoldText = true 
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }

        val width = 842 // A4 Landscape
        val height = 595
        val margin = 28f
        val rowHeight = 22f
        val columnWidth = ((width - margin * 2) / data.columns.size.coerceAtLeast(1)).coerceAtLeast(70f)
        val tableWidth = columnWidth * data.columns.size
        
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 16f

        fun drawCenteredText(text: String, currentY: Float, textPaint: Paint) {
            val textWidth = textPaint.measureText(text)
            canvas.drawText(text, (width - textWidth) / 2, currentY, textPaint)
        }

        fun drawCellText(value: String, x: Float, top: Float, paintToUse: Paint) {
            val maxChars = (columnWidth / 5.5f).toInt().coerceAtLeast(8)
            canvas.drawText(value.take(maxChars), x + 4f, top, paintToUse)
        }

        fun drawHorizontalLine(currentY: Float) {
            canvas.drawLine(margin, currentY, margin + tableWidth, currentY, linePaint)
        }

        var tableTopY = 0f

        fun drawVerticalLines(currentY: Float) {
            for (i in 0..data.columns.size) {
                val x = margin + i * columnWidth
                canvas.drawLine(x, tableTopY, x, currentY, linePaint)
            }
        }

        fun finishPage() {
            drawVerticalLines(y - rowHeight + 6f)
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
            canvas = page.canvas
            y = margin + 16f
            tableTopY = y - rowHeight + 6f
            drawHorizontalLine(tableTopY)
        }

        // Draw Company Details Header (Centered)
        data.restaurantProfile?.let { profile ->
            drawCenteredText(profile.company_name, y, headerPaint)
            y += rowHeight - 4f
            
            val addressLine = listOfNotNull(
                profile.address1.takeIf { it.isNotBlank() },
                profile.address2.takeIf { it.isNotBlank() },
                profile.place.takeIf { it.isNotBlank() },
                profile.pincode.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            
            if (addressLine.isNotBlank()) {
                drawCenteredText(addressLine, y, paint)
                y += rowHeight - 8f
            }
            
            drawCenteredText("Phone: ${profile.contact_no} | Email: ${profile.mail_id}", y, paint)
            y += rowHeight - 8f
            
            if (profile.tax_no.isNotBlank()) {
                drawCenteredText("GSTIN: ${profile.tax_no}", y, paint)
                y += rowHeight - 8f
            }
            y += 8f
        }

        // Draw Report Title (Centered)
        drawCenteredText(data.title, y, boldPaint)
        y += rowHeight

        // Draw Table Header
        tableTopY = y - rowHeight + 6f
        drawHorizontalLine(tableTopY)
        data.columns.forEachIndexed { index, column ->
            drawCellText(column, margin + index * columnWidth, y, boldPaint)
        }
        drawHorizontalLine(y + 6f)
        y += rowHeight

        // Draw Rows
        data.rows.forEach { row ->
            if (y > height - margin) {
                finishPage()
            }
            row.forEachIndexed { index, value ->
                drawCellText(value, margin + index * columnWidth, y, paint)
            }
            drawHorizontalLine(y + 6f)
            y += rowHeight
        }
        // Final vertical lines for the current page
        drawVerticalLines(y - rowHeight + 6f)

        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun createExcel(context: Context, data: ReportExportData): File {
        val file = File(context.cacheDir, "${safeName(data.title)}.xlsx")
        XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet(data.title.take(31))
            val centeredStyle = workbook.createCellStyle().apply {
                alignment = HorizontalAlignment.CENTER
            }
            val numCols = data.columns.size.coerceAtLeast(1)
            var currentRowIndex = 0

            // Company Details Header (Centered using merge)
            data.restaurantProfile?.let { profile ->
                fun createCenteredRow(text: String) {
                    val row = sheet.createRow(currentRowIndex++)
                    val cell = row.createCell(0)
                    cell.setCellValue(text)
                    cell.cellStyle = centeredStyle
                    if (numCols > 1) {
                        sheet.addMergedRegion(CellRangeAddress(currentRowIndex - 1, currentRowIndex - 1, 0, numCols - 1))
                    }
                }

                createCenteredRow(profile.company_name)
                
                val addressLine = listOfNotNull(
                    profile.address1.takeIf { it.isNotBlank() },
                    profile.address2.takeIf { it.isNotBlank() },
                    profile.place.takeIf { it.isNotBlank() },
                    profile.pincode.takeIf { it.isNotBlank() }
                ).joinToString(", ")
                
                if (addressLine.isNotBlank()) {
                    createCenteredRow(addressLine)
                }

                createCenteredRow("Phone: ${profile.contact_no} | Email: ${profile.mail_id}")

                if (profile.tax_no.isNotBlank()) {
                    createCenteredRow("GSTIN: ${profile.tax_no}")
                }
                currentRowIndex++ // Spacing row
            }

            // Draw Headers
            val header = sheet.createRow(currentRowIndex++)
            data.columns.forEachIndexed { index, value -> header.createCell(index).setCellValue(value) }
            
            // Draw Data Rows
            data.rows.forEachIndexed { _, row ->
                val excelRow = sheet.createRow(currentRowIndex++)
                row.forEachIndexed { columnIndex, value -> excelRow.createCell(columnIndex).setCellValue(value) }
            }
            
            // Manual column width estimation (Avoids AWT NoClassDefFoundError on Android)
            data.columns.indices.forEach { index ->
                var maxLength = data.columns[index].length
                for (row in data.rows) {
                    val cellText = row.getOrNull(index) ?: ""
                    if (cellText.length > maxLength) maxLength = cellText.length
                }
                val width = ((maxLength + 2) * 256).coerceAtMost(255 * 256)
                sheet.setColumnWidth(index, width)
            }

            FileOutputStream(file).use { workbook.write(it) }
        }
        return file
    }

    fun open(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun share(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "Share ${file.name}"))
    }

    private fun safeName(value: String): String =
        value.lowercase(Locale.getDefault()).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            .ifBlank { "report" }
}
