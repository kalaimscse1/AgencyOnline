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

data class OcrUnmatchedItem(
    val itemName: String,
    val quantity: Double = 1.0,
    val rate: Double = 0.0
)

data class OcrInvoiceResult(
    val invoiceNo: String? = null,
    val invoiceDate: String? = null,
    val supplierName: String? = null,
    val matches: List<OcrItemMatch> = emptyList(),
    val unmatchedItems: List<OcrUnmatchedItem> = emptyList(),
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
                    var extractedSupplierName: String? = null

                    // Supplier regex
                    val supplierRegex = Regex("(?i)(?:m/s|supplier|vendor|from)\\s*[:.-]*\\s*([A-Za-z0-9\\s&.-]{3,})")
                    for (line in lines.take(10)) {
                        val match = supplierRegex.find(line)
                        if (match != null) {
                            val name = match.groupValues.getOrNull(1)?.trim()
                            if (!name.isNullOrBlank() && name.length >= 3) {
                                extractedSupplierName = name
                                break
                            }
                        }
                    }

                    // Regex patterns for Invoice Number and Date
                    val invRegexes = listOf(
                        Regex("(?i)(?:tax\\s+)?(?:invoice|bill|doc|voucher|receipt)\\s*(?:no|number|num|code|#)?[.:\\s#-]+([A-Za-z0-9\\-/]{1,})"),
                        Regex("(?i)\\binvoice\\b\\s*(?:no|number|num|code|#)?[.:\\s#-]+([A-Za-z0-9\\-/]{1,})"),
                        Regex("(?i)\\bno[:\\s#]+([A-Za-z0-9\\-/]{2,})")
                    )
                    val dateRegex = Regex("\\b(\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{2,4})\\b")
                    val excludedWords = setOf("no", "num", "number", "date", "inv", "invoice", "bill", "receipt", "tax", "total", "page", "gstin", "gst")

                    for (line in lines) {
                        if (extractedInvoiceNo == null) {
                            for (regex in invRegexes) {
                                val match = regex.find(line)
                                if (match != null) {
                                    var candidate = match.groupValues.getOrNull(1)?.trim()
                                    candidate = candidate?.replace(Regex("(?i)^(?:no|num|number|code)[.:\\s#-]*"), "")?.trim()
                                    if (
                                        !candidate.isNullOrBlank() &&
                                        candidate.lowercase() !in excludedWords &&
                                        !candidate.lowercase().startsWith("oice") &&
                                        !candidate.lowercase().startsWith("voice") &&
                                        candidate.length >= 1
                                    ) {
                                        extractedInvoiceNo = candidate
                                        break
                                    }
                                }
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
                    val matchedLineIndexes = mutableSetOf<Int>()

                    for ((index, line) in lines.withIndex()) {
                        val matchingMenu = availableMenuItems.find { menu ->
                            menu.menu_item_name.isNotBlank() &&
                                (line.contains(menu.menu_item_name, ignoreCase = true) ||
                                 menu.menu_item_code.isNotBlank() && line.contains(menu.menu_item_code, ignoreCase = true))
                        }

                        if (matchingMenu != null) {
                            matchedLineIndexes.add(index)
                            val numbers = Regex("\\d+(?:\\.\\d+)?").findAll(line)
                                .mapNotNull { it.value.toDoubleOrNull() }
                                .toList()

                            var parsedQty = 1.0
                            var parsedRate = matchingMenu.rate

                            if (numbers.isNotEmpty()) {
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

                    // Extract unmatched items
                    val unmatchedItems = mutableListOf<OcrUnmatchedItem>()
                    val headerKeywords = setOf("total", "subtotal", "tax", "cgst", "sgst", "igst", "net amount", "grand total", "invoice", "bill", "date", "qty", "rate", "amount", "sno", "item", "description", "particulars", "price")

                    for ((index, line) in lines.withIndex()) {
                        if (index in matchedLineIndexes) continue
                        val numbers = Regex("\\d+(?:\\.\\d+)?").findAll(line)
                            .mapNotNull { it.value.toDoubleOrNull() }
                            .toList()

                        if (numbers.isNotEmpty() && line.length > 3) {
                            val cleanName = line.replace(Regex("\\d+(?:\\.\\d+)?"), "").replace(Regex("[^A-Za-z0-9\\s]"), "").trim()
                            if (
                                cleanName.length >= 3 &&
                                cleanName.lowercase() !in headerKeywords
                            ) {
                                var parsedQty = 1.0
                                var parsedRate = numbers.lastOrNull() ?: 0.0

                                val integerToken = numbers.find { it > 0 && it == it.toInt().toDouble() && it < 1000 }
                                if (integerToken != null) parsedQty = integerToken

                                val rateToken = numbers.find { it > 0 && it != parsedQty }
                                if (rateToken != null) parsedRate = rateToken

                                unmatchedItems.add(
                                    OcrUnmatchedItem(
                                        itemName = cleanName,
                                        quantity = parsedQty,
                                        rate = parsedRate
                                    )
                                )
                            }
                        }
                    }

                    onSuccess(
                        OcrInvoiceResult(
                            invoiceNo = extractedInvoiceNo,
                            invoiceDate = extractedDate,
                            supplierName = extractedSupplierName,
                            matches = itemMatches.distinctBy { it.menuItem.menu_item_id },
                            unmatchedItems = unmatchedItems.distinctBy { it.itemName.lowercase() },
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
