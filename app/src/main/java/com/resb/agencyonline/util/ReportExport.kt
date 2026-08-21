package com.resb.agencyonline.util

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class ReportExportData(
    val title: String,
    val columns: List<String>,
    val rows: List<List<String>>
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
        val width = 842
        val height = 595
        val margin = 28f
        val rowHeight = 22f
        val columnWidth = ((width - margin * 2) / data.columns.size.coerceAtLeast(1)).coerceAtLeast(70f)
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 16f

        fun drawCell(value: String, x: Float, top: Float, paintToUse: Paint) {
            val maxChars = (columnWidth / 5.5f).toInt().coerceAtLeast(8)
            canvas.drawText(value.take(maxChars), x + 4f, top, paintToUse)
        }

        fun finishPage() {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
            canvas = page.canvas
            y = margin + 16f
        }

        canvas.drawText(data.title, margin, y, boldPaint)
        y += rowHeight
        data.columns.forEachIndexed { index, column ->
            drawCell(column, margin + index * columnWidth, y, boldPaint)
        }
        y += rowHeight
        data.rows.forEach { row ->
            if (y > height - margin) finishPage()
            row.forEachIndexed { index, value ->
                drawCell(value, margin + index * columnWidth, y, paint)
            }
            y += rowHeight
        }
        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun createExcel(context: Context, data: ReportExportData): File {
        val file = File(context.cacheDir, "${safeName(data.title)}.xlsx")
        XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet(data.title.take(31))
            val header = sheet.createRow(0)
            data.columns.forEachIndexed { index, value -> header.createCell(index).setCellValue(value) }
            data.rows.forEachIndexed { rowIndex, row ->
                val excelRow = sheet.createRow(rowIndex + 1)
                row.forEachIndexed { columnIndex, value -> excelRow.createCell(columnIndex).setCellValue(value) }
            }
            
            // autoSizeColumn is not supported on Android as it depends on AWT (FontRenderContext)
            // We implement a simple manual column width estimation instead.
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
