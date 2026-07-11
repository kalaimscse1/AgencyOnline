package com.resb.agencyonline.model

data class InvoiceData(
    val invoiceNo: String = "",
    val invoiceDate: String = "",
    val dueDate: String = "",

    // Customer
    val customerName: String = "",
    val customerAddress: String = "",
    val customerGstin: String = "",
    val customerPhone: String = "",

    // Line items
    val items: List<LineItem> = emptyList(),

    // Totals
    val subTotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxableAmount: Double = 0.0,
    val gstSummaryList: List<GstSummary> = emptyList(),
    val totalGst: Double = 0.0,
    val roundOff: Double = 0.0,
    val grandTotal: Double = 0.0,
    val amountInWords: String = "",

    // Tax regime
    val isInterState: Boolean = false
)

data class LineItem(
    val name: String,
    val hsnCode: String = "",
    val qty: Double = 1.0,
    val unit: String = "",
    val rate: Double = 0.0,
    val discountPct: Double = 0.0,
    val gstPct: Double = 0.0,
    val amount: Double = 0.0
)

data class GstSummary(
    val rate: Double,
    val taxableAmount: Double,
    val cgst: Double = 0.0,
    val sgst: Double = 0.0,
    val igst: Double = 0.0
)

data class DocumentTemplate(
    var id: Long = 0L,

    var name: String = "",

    var templateType: TemplateType = TemplateType.SALES_INVOICE,

    // ── Layout style ─────────────────────────────────────────────────────────
    var invoiceLayout: InvoiceLayout = InvoiceLayout.STANDARD,

    // ── Business info ────────────────────────────────────────────────────────
    var businessName: String = "",
    var businessAddress: String = "",
    var businessPhone: String = "",
    var businessEmail: String = "",
    var businessGstin: String = "",
    var businessPan: String = "",
    var stateCode: String = "",
    var showGstin: Boolean = true,
    var showPan: Boolean = true,

    // ── Logo ─────────────────────────────────────────────────────────────────
    var logoUri: String = "",
    var logoPosition: LogoPosition = LogoPosition.RIGHT,
    var logoSizeMultiplier: Float = 1.0f,

    // ── Header / Footer ──────────────────────────────────────────────────────
    var headerText: String = "",
    var subHeaderText: String = "",
    var footerText: String = "",
    var headerBandStyle: HeaderBandStyle = HeaderBandStyle.COLORED,

    // ── Content ──────────────────────────────────────────────────────────────
    var termsAndConditions: String = "",

    // ── Bank details ─────────────────────────────────────────────────────────
    var bankName: String = "",
    var bankAccountNo: String = "",
    var bankIfsc: String = "",
    var bankBranch: String = "",
    var showBankDetails: Boolean = true,

    // ── Signature ────────────────────────────────────────────────────────────
    var showSignature: Boolean = true,
    var signatureUri: String = "",
    var signatureLabel: String = "Authorised Signatory",
    var signaturePosition: SignaturePosition = SignaturePosition.RIGHT,

    // ── QR / UPI ─────────────────────────────────────────────────────────────
    var showQrCode: Boolean = false,
    var upiId: String = "",
    var qrPosition: QrPosition = QrPosition.WITH_BANK,

    // ── GST Classic extras ───────────────────────────────────────────────────
    var buyerSectionLabel: String = "Bill To",
    var showTransactionDetails: Boolean = true,
    var modeOfTransport: String = "",
    var showModeOfTransport: Boolean = false,

    // ── Item table column toggles ────────────────────────────────────────────
    var showHsnCode: Boolean = false,
    var showDpRate: Boolean = false,
    var showDiscountPercent: Boolean = false,
    var showGstPercent: Boolean = false,

    // ── Style ────────────────────────────────────────────────────────────────
    var primaryColor: String = "#1E88E5",
    var accentColor: String = "#FF9800",
    var fontFamily: String = "Default",
    var headerFontSizeSp: Float = 13f,
    var titleFontSizeSp: Float = 11f,
    var bodyFontSizeSp: Float = 9f,
    var labelFontSizeSp: Float = 8f,


    var sectionOrder: String = "",

    // ── Meta ─────────────────────────────────────────────────────────────────
    var isDefault: Boolean = false,
    var createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis()
)

data class PrintSettings(

    var id: Long = 0L,

    var profileName: String = "Default",

    // Paper & layout
    var paperSize: PrintPaperSize = PrintPaperSize.A4,
    var orientation: Orientation = Orientation.PORTRAIT,
    var marginTopMm: Float = 10f,
    var marginBottomMm: Float = 10f,
    var marginLeftMm: Float = 10f,
    var marginRightMm: Float = 10f,

    // Header / footer
    var showHeader: Boolean = true,
    var headerHeight: Int = 80,
    var showFooter: Boolean = true,
    var footerHeight: Int = 60,

    // Printer type
    var printerType: PrinterType = PrinterType.STANDARD,
    var thermalPrinterWidthMm: Int = 80,
    var thermalPrinterDpi: Int = 203,

    // Copies & other
    var defaultCopies: Int = 1,
    var showWatermark: Boolean = false,
    var watermarkText: String = "ORIGINAL",
    var printerName: String = "",
    var isDefault: Boolean = false,
    var createdAt: Long = System.currentTimeMillis()
)

enum class PrintPaperSize(val displayName: String, val widthMm: Float, val heightMm: Float) {
    A4("A4 (210×297 mm)", 210f, 297f),
    A5("A5 (148×210 mm)", 148f, 210f),
    LETTER("Letter (216×279 mm)", 216f, 279f),
    LEGAL("Legal (216×356 mm)", 216f, 356f),
    THERMAL_58MM("Thermal 58mm", 58f, 0f),  // continuous
    THERMAL_80MM("Thermal 80mm", 80f, 0f);

    companion object {
        fun fromDisplayName(name: String) = values().find { it.displayName == name } ?: A4
    }
}

enum class Orientation(val displayName: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape");

    companion object {
        fun fromDisplayName(name: String) = values().find { it.displayName == name } ?: PORTRAIT
    }
}

