package com.resb.agencyonline.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.resb.agencyonline.model.TblMenuItemResponse

data class OcrItemMatch(
    val menuItem: TblMenuItemResponse,
    val quantity: Double,
    val rate: Double
)

data class OcrInvoiceResult(
    val invoiceNo: String? = null,
    val invoiceDate: String? = null,
    val matches: List<OcrItemMatch> = emptyList(),
    val rawText: String = ""
)

object InvoiceOcrParser {

    fun processInvoiceImage(
        context: Context,
        imageUri: Uri,
        availableMenuItems: List<TblMenuItemResponse>,
        onSuccess: (OcrInvoiceResult) -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val fullText = visionText.text
                    val lines = visionText.textBlocks.flatMap { it.lines.map { line -> line.text } }

                    var extractedInvoiceNo: String? = null
                    var extractedDate: String? = null

                    // Regex patterns for Invoice Number and Date
                    val invRegex = Regex("(?i)(?:inv(?:oice no)?|bill|receipt)[\\s#:]*([A-Za-z0-9\\-/]+)")
                    val dateRegex = Regex("\\b(\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{2,4})\\b")

                    for (line in lines) {
                        if (extractedInvoiceNo == null) {
                            val match = invRegex.find(line)
                            if (match != null) {
                                extractedInvoiceNo = match.groupValues.getOrNull(1)
                            }
                        }
                        if (extractedDate == null) {
                            val match = dateRegex.find(line)
                            if (match != null) {
                                extractedDate = match.groupValues.getOrNull(1)
                            }
                        }
                    }

                    // Item matching logic
                    val itemMatches = mutableListOf<OcrItemMatch>()
                    for (line in lines) {
                        val matchingMenu = availableMenuItems.find { menu ->
                            menu.menu_item_name.isNotBlank() &&
                                (line.contains(menu.menu_item_name, ignoreCase = true) ||
                                 menu.menu_item_code.isNotBlank() && line.contains(menu.menu_item_code, ignoreCase = true))
                        }

                        if (matchingMenu != null) {
                            // Extract numeric tokens from the same line
                            val numbers = Regex("\\d+(?:\\.\\d+)?").findAll(line)
                                .mapNotNull { it.value.toDoubleOrNull() }
                                .toList()

                            var parsedQty = 1.0
                            var parsedRate = matchingMenu.rate

                            if (numbers.isNotEmpty()) {
                                // Usually quantity is an integer token, and rate is a decimal/float token
                                val integerToken = numbers.find { it > 0 && it == it.toInt().toDouble() && it < 1000 }
                                if (integerToken != null) parsedQty = integerToken

                                val rateToken = numbers.find { it > 0 && it != parsedQty }
                                if (rateToken != null) parsedRate = rateToken
                            }

                            itemMatches.add(
                                OcrItemMatch(
                                    menuItem = matchingMenu,
                                    quantity = parsedQty,
                                    rate = parsedRate
                                )
                            )
                        }
                    }

                    onSuccess(
                        OcrInvoiceResult(
                            invoiceNo = extractedInvoiceNo,
                            invoiceDate = extractedDate,
                            matches = itemMatches.distinctBy { it.menuItem.menu_item_id },
                            rawText = fullText
                        )
                    )
                }
                .addOnFailureListener { e ->
                    onError(e)
                }
        } catch (e: Exception) {
            onError(e)
        }
    }
}
