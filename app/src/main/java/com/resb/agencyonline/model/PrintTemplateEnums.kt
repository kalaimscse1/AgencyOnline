package com.resb.agencyonline.model

/**
 * Domain enums + helpers backing the print-template / print-settings feature
 * (screens under ui/screens/settings/common/printer). These map 1:1 onto the
 * String fields the `/api/printer/templates` and `/api/printer/print-settings`
 * REST endpoints expect (Gson serializes enums using their `name`).
 */

enum class TemplateType(val displayName: String) {
    SALES_INVOICE("Sales Invoice"),
    PURCHASE_INVOICE("Purchase Invoice"),
    QUOTATION("Quotation"),
    DELIVERY_CHALLAN("Delivery Challan"),
    CREDIT_NOTE("Credit Note"),
    DEBIT_NOTE("Debit Note");

    companion object {
        fun fromDisplayName(value: String): TemplateType =
            values().firstOrNull {
                it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
            } ?: SALES_INVOICE
    }
}

enum class InvoiceLayout(val displayName: String) {
    STANDARD("Standard"),
    GST_CLASSIC("GST Classic")
}

enum class LogoPosition(val displayName: String) {
    LEFT("Left"),
    RIGHT("Right"),
    CENTER("Center")
}

enum class HeaderBandStyle(val displayName: String) {
    COLORED("Colored"),
    BORDERED("Bordered"),
    MINIMAL("Minimal"),
    NONE("None")
}

enum class SignaturePosition(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class QrPosition(val displayName: String) {
    WITH_BANK("With Bank Details"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right")
}

enum class PrinterType(val displayName: String) {
    STANDARD("Standard / A4 Printer"),
    THERMAL_BLUETOOTH("Thermal - Bluetooth"),
    THERMAL_USB("Thermal - USB"),
    THERMAL_WIFI("Thermal - Wi-Fi")
}

enum class Orientation(val displayName: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

/**
 * Paper size for the print-settings profile. Named distinctly from the
 * existing `PaperSize` enum in ReceiptTemplate.kt (KOT/receipt printing) to
 * avoid a same-package redeclaration clash.
 */
enum class PrintPaperSize(val displayName: String) {
    A4("A4"),
    A5("A5"),
    LETTER("Letter"),
    THERMAL_58MM("58mm Thermal"),
    THERMAL_80MM("80mm Thermal")
}

enum class PrintSection(val displayName: String) {
    // Standard layout only
    HEADER_BAND("Header Band"),
    BUSINESS_INFO("Business Info & Logo"),
    INVOICE_META("Invoice Number & Date"),
    CUSTOMER_DETAILS("Customer Details"),
    QR_CODE("QR Code"),

    // GST Classic layout only
    GST_COMPANY_HEADER("Company Header"),
    GST_GSTIN_STRIP("GSTIN Strip"),
    GST_BUYER_SECTION("Buyer Section"),
    GST_ORDER_DETAILS("Order Details"),
    GST_TRANSPORT("Mode of Transport"),

    // Shared by both layouts
    ITEM_TABLE("Item Table"),
    TOTALS("Totals"),
    BANK_DETAILS("Bank Details"),
    TERMS("Terms & Conditions"),
    SIGNATURE("Signature"),
    FOOTER("Footer");

    companion object {
        private val standardOrder = listOf(
            HEADER_BAND, BUSINESS_INFO, INVOICE_META, CUSTOMER_DETAILS,
            ITEM_TABLE, TOTALS, BANK_DETAILS, TERMS, QR_CODE, SIGNATURE, FOOTER
        )

        private val gstClassicOrder = listOf(
            GST_COMPANY_HEADER, GST_GSTIN_STRIP, GST_BUYER_SECTION, GST_ORDER_DETAILS,
            GST_TRANSPORT, ITEM_TABLE, TOTALS, BANK_DETAILS, TERMS, SIGNATURE, FOOTER
        )

        fun defaultFor(layout: InvoiceLayout): List<PrintSection> = when (layout) {
            InvoiceLayout.STANDARD -> standardOrder
            InvoiceLayout.GST_CLASSIC -> gstClassicOrder
        }
    }
}

/**
 * Resolves this template's enabled/ordered sections: the saved [DocumentTemplate.sectionOrder]
 * (a comma-separated list of [PrintSection] names) filtered to whatever is valid for the
 * template's current [DocumentTemplate.invoiceLayout], with any newly-available sections
 * (e.g. after switching layout) appended at the end.
 */
fun DocumentTemplate.parsedSections(): List<PrintSection> {
    val allowed = PrintSection.defaultFor(invoiceLayout)
    if (sectionOrder.isBlank()) return allowed
    val ordered = sectionOrder.split(",")
        .mapNotNull { token -> runCatching { PrintSection.valueOf(token.trim()) }.getOrNull() }
        .filter { it in allowed }
    val remaining = allowed.filter { it !in ordered }
    return ordered + remaining
}

fun List<PrintSection>.toSectionOrderString(): String = joinToString(",") { it.name }
