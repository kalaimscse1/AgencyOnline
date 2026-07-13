package com.resb.agencyonline.ui.screens.settings.common.printer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.*
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.print.PrintHelper
import com.resb.agencyonline.print.ThermalPrintHelper
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.printer.PrintSettingsViewModel
import com.resb.agencyonline.ui.viewModel.settings.common.printer.TemplateViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
@Composable
fun PrintPreviewScreen(
    templateId: Long,
    onBack: () -> Unit,
    templateViewModel: TemplateViewModel = hiltViewModel(),
    settingsViewModel: PrintSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var template by remember { mutableStateOf<DocumentTemplate?>(null) }
    var settings by remember { mutableStateOf<PrintSettings?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var showZoomBar by remember { mutableStateOf(false) }

    LaunchedEffect(templateId) {
        template = templateViewModel.getById(templateId)
        settings = settingsViewModel.uiState.value.activeProfile
            ?: settingsViewModel.getDefault()
            ?: PrintSettings(profileName = "Default")
        isLoading = false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(template?.name ?: "Print Preview", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = SurfaceLight)
                    }
                },
                actions = {
                    IconButton(onClick = { showZoomBar = !showZoomBar }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom", tint = SurfaceLight)
                    }
                    settings?.let { s ->
                        Text(
                            text = "${s.paperSize.displayName} · ${s.orientation.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SurfaceLight.copy(alpha = 0.8f),
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen,
                    titleContentColor = SurfaceLight,
                    navigationIconContentColor = SurfaceLight
                )
            )
        },
        bottomBar = {
            Column {
                AnimatedVisibility(visible = showZoomBar) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ZoomOut, null, Modifier.size(18.dp))
                        Slider(
                            value = zoom, onValueChange = { zoom = it },
                            valueRange = 0.5f..1.5f, steps = 9,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            colors = SliderDefaults.colors(thumbColor = PrimaryGreen, activeTrackColor = PrimaryGreen)
                        )
                        Icon(Icons.Default.ZoomIn, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(40.dp))
                    }
                }
                Surface(tonalElevation = 8.dp) {
                    Row(modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val isThermal = settings?.printerType == PrinterType.THERMAL_BLUETOOTH ||
                                settings?.printerType == PrinterType.THERMAL_USB ||
                                settings?.printerType == PrinterType.THERMAL_WIFI
                        if (!isThermal) {
                            Button(
                                onClick = {
                                    template?.let { t -> settings?.let { s -> PrintHelper.printDocument(context, t, s) } }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                            ) {
                                Icon(Icons.Default.Print, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text("Print")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch { snackbarHostState.showSnackbar("Select a thermal print profile to print via Bluetooth/USB/Wi-Fi") }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryGreen),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
                            ) {
                                Icon(Icons.Default.Bluetooth, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text("Thermal")
                            }
                        } else {
                            Button(
                                onClick = {
                                    scope.launch {
                                        template?.let { t -> settings?.let { s ->
                                            val btMac = SessionManager(context).getBluetoothPrinter()
                                            val result = ThermalPrintHelper.printByType(
                                                context = context,
                                                template = t,
                                                settings = s,
                                                btMacAddress = btMac,
                                                wifiIpAddress = s.printerName.takeIf { it.isNotBlank() }
                                            )
                                            snackbarHostState.showSnackbar(
                                                if (result.isSuccess) "Sent to thermal printer"
                                                else "Thermal print failed: ${result.exceptionOrNull()?.message}"
                                            )
                                        } }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                            ) {
                                Icon(Icons.Default.Bluetooth, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text("Print Thermal")
                            }
                            OutlinedButton(
                                onClick = {
                                    template?.let { t -> settings?.let { s -> PrintHelper.printDocument(context, t, s) } }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryGreen),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
                            ) {
                                Icon(Icons.Default.Print, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text("Standard")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryGreen)
            }
        } else if (template == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Template not found", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFE8EAF0))) {
                val scrollV = rememberScrollState()
                val scrollH = rememberScrollState()
                Box(modifier = Modifier.fillMaxSize().verticalScroll(scrollV).horizontalScroll(scrollH),
                    contentAlignment = Alignment.TopCenter) {
                    // ── Switch between layout styles ──────────────────────────
                    when (template!!.invoiceLayout) {
                        InvoiceLayout.GST_CLASSIC -> GstClassicPreview(
                            template = template!!, settings = settings!!, zoom = zoom,
                            modifier = Modifier.padding(24.dp)
                        )
                        InvoiceLayout.STANDARD -> DocumentPreviewPaper(
                            template = template!!, settings = settings!!, zoom = zoom,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// GST CLASSIC LAYOUT  (matches the KSB Builders-style tax invoice from image)
// ══════════════════════════════════════════════════════════════════════════════

@Composable
private fun GstClassicPreview(
    template: DocumentTemplate,
    settings: PrintSettings,
    zoom: Float,
    modifier: Modifier = Modifier
) {
    val isThermal = settings.paperSize == PrintPaperSize.THERMAL_58MM ||
            settings.paperSize == PrintPaperSize.THERMAL_80MM

    val basePaperWidth: Dp = if (settings.orientation == Orientation.LANDSCAPE) 320.dp else 260.dp
    val paperWidth  = basePaperWidth * zoom
    val marginH     = (8.dp * zoom).coerceAtLeast(6.dp)

    val primaryColor = parseHexColor(template.primaryColor)
    val black        = Color(0xFF212121)
    val grey         = Color(0xFF616161)
    val lightGrey    = Color(0xFF9E9E9E)
    val borderColor  = Color(0xFF424242)
    val cellBg       = Color(0xFFF5F5F5)

    val headSp  = (template.headerFontSizeSp  * zoom).sp
    val titleSp = (template.titleFontSizeSp   * zoom).sp
    val bodySp  = (template.bodyFontSizeSp    * zoom).sp
    val lblSp   = (template.labelFontSizeSp   * zoom).sp

    val ff = when (template.fontFamily) {
        "Serif"     -> FontFamily.Serif
        "Monospace" -> FontFamily.Monospace
        "SansSerif" -> FontFamily.SansSerif
        else        -> FontFamily.Default
    }

    val logoSize = (44.dp * zoom) * template.logoSizeMultiplier

    Box(
        modifier = modifier
            .width(paperWidth)
            .shadow(8.dp, RoundedCornerShape(2.dp))
            .background(Color.White, RoundedCornerShape(2.dp))
            .clip(RoundedCornerShape(2.dp))
            .border(0.5.dp, borderColor.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
    ) {
        // Resolve the ordered + filtered section list once
        val parsedSections = template.parsedSections()
        val hasFooter = PrintSection.FOOTER in parsedSections
        val sectionsToRender = parsedSections.filter { it != PrintSection.FOOTER }

        Column(modifier = Modifier.width(paperWidth)) {

            for (section in sectionsToRender) {
                when (section) {

                    // ── 1. COMPANY HEADER ────────────────────────────────────
                    PrintSection.GST_COMPANY_HEADER -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = marginH, vertical = (8.dp * zoom)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (template.logoUri.isNotBlank() || template.logoPosition == LogoPosition.LEFT) {
                                    LogoBox(size = logoSize, hasUri = template.logoUri.isNotBlank(),
                                        labelSp = lblSp, ff = ff)
                                    Spacer(Modifier.height(4.dp * zoom))
                                }
                                Text(
                                    text = template.businessName.ifBlank { "YOUR BUSINESS NAME" },
                                    fontWeight = FontWeight.ExtraBold, fontSize = headSp,
                                    fontFamily = ff, color = black, textAlign = TextAlign.Center
                                )
                                if (template.businessAddress.isNotBlank())
                                    Text(template.businessAddress, fontSize = lblSp, fontFamily = ff,
                                        color = grey, textAlign = TextAlign.Center, lineHeight = lblSp * 1.3f)
                                if (template.businessPhone.isNotBlank())
                                    Text("Cell : ${template.businessPhone}", fontSize = lblSp,
                                        fontFamily = ff, color = grey, textAlign = TextAlign.Center)
                                if (template.businessEmail.isNotBlank())
                                    Text(template.businessEmail, fontSize = lblSp, fontFamily = ff,
                                        color = grey, textAlign = TextAlign.Center)
                            }
                            Column(
                                modifier = Modifier.weight(0.75f),
                                horizontalAlignment = Alignment.End
                            ) {
                                if (template.logoPosition == LogoPosition.RIGHT && template.logoUri.isNotBlank()) {
                                    LogoBox(size = logoSize, hasUri = true, labelSp = lblSp, ff = ff)
                                    Spacer(Modifier.height(4.dp * zoom))
                                }
                                Box(modifier = Modifier.border(1.dp, borderColor)
                                    .padding(horizontal = 6.dp * zoom, vertical = 3.dp * zoom)) {
                                    Text(
                                        text = template.headerText.ifBlank {
                                            template.templateType.displayName.uppercase()
                                        },
                                        fontWeight = FontWeight.ExtraBold, fontSize = titleSp,
                                        fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, color = black
                                    )
                                }
                                Spacer(Modifier.height(4.dp * zoom))
                                GstMetaLine("Invoice No.", "BILLNO", lblSp, bodySp, ff)
                                GstMetaLine("Date", "Date", lblSp, bodySp, ff)
                            }
                        }
                    }

                    // ── 2. GSTIN STRIP ───────────────────────────────────────
                    PrintSection.GST_GSTIN_STRIP -> {
                        if (template.showGstin || template.stateCode.isNotBlank()) {
                            HorizontalDivider(color = borderColor, thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth().background(cellBg)
                                    .padding(horizontal = marginH, vertical = (3.dp * zoom)),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (template.showGstin && template.businessGstin.isNotBlank())
                                    Text("GSTIN: ${template.businessGstin}", fontSize = bodySp,
                                        fontFamily = ff, fontWeight = FontWeight.Medium, color = black)
                                if (template.stateCode.isNotBlank())
                                    Text("State Code : ${template.stateCode}", fontSize = bodySp,
                                        fontFamily = ff, fontWeight = FontWeight.Medium, color = black)
                            }
                            HorizontalDivider(color = borderColor, thickness = 0.5.dp)
                        }
                    }

                    // ── 3. BUYER SECTION ─────────────────────────────────────
                    PrintSection.GST_BUYER_SECTION -> {
                        Row(modifier = Modifier.fillMaxWidth()
                            .border(0.5.dp, borderColor.copy(alpha = 0.5f))) {
                            Column(
                                modifier = Modifier.weight(1f)
                                    .padding(horizontal = marginH, vertical = (4.dp * zoom))
                            ) {
                                Text(
                                    text = template.buyerSectionLabel.ifBlank { "Bill To" },
                                    fontSize = bodySp, fontFamily = ff,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline, color = black
                                )
                                Spacer(Modifier.height(3.dp * zoom))
                                Text("Customer Name", fontSize = bodySp, fontFamily = ff,
                                    fontWeight = FontWeight.Bold, color = black)
                                Text("Customer Address", fontSize = lblSp, fontFamily = ff, color = grey)
                                Text("Customer Phone", fontSize = lblSp, fontFamily = ff, color = grey)
                            }
                            Box(modifier = Modifier.width(0.5.dp).fillMaxHeight()
                                .background(borderColor.copy(alpha = 0.5f)))
                            if (template.showTransactionDetails && !isThermal) {
                                Column(
                                    modifier = Modifier.weight(0.8f)
                                        .padding(horizontal = marginH, vertical = (4.dp * zoom))
                                ) {
                                    GstDetailLine("Sales By", ":", "sales", lblSp, bodySp, ff)
                                    GstDetailLine("Do Number", ":", "Do Nu,1", lblSp, bodySp, ff)
                                    GstDetailLine("Finance Bank", ":", "Finance Bank", lblSp, bodySp, ff)
                                    GstDetailLine("Initial Amount", ":", "0.00", lblSp, bodySp, ff)
                                }
                            }
                        }
                    }

                    // ── 4. ORDER DETAILS ─────────────────────────────────────
                    PrintSection.GST_ORDER_DETAILS -> {
                        if (!isThermal) {
                            Row(modifier = Modifier.fillMaxWidth()
                                .border(0.5.dp, borderColor.copy(alpha = 0.5f))) {
                                GstOrderCell("GSTIN", "Cus GSTIN", Modifier.weight(1f), lblSp, ff)
                                Box(modifier = Modifier.width(0.5.dp).height(IntrinsicSize.Min)
                                    .background(borderColor.copy(alpha = 0.5f)))
                                GstOrderCell("STATE CODE", "State", Modifier.weight(1f), lblSp, ff)
                                Box(modifier = Modifier.width(0.5.dp).height(IntrinsicSize.Min)
                                    .background(borderColor.copy(alpha = 0.5f)))
                                GstOrderCell("Order No", "", Modifier.weight(1f), lblSp, ff)
                                Box(modifier = Modifier.width(0.5.dp).height(IntrinsicSize.Min)
                                    .background(borderColor.copy(alpha = 0.5f)))
                                GstOrderCell("Date", "", Modifier.weight(0.7f), lblSp, ff)
                            }
                        }
                    }

                    // ── 5. MODE OF TRANSPORT ─────────────────────────────────
                    PrintSection.GST_TRANSPORT -> {
                        if (template.showModeOfTransport) {
                            Row(modifier = Modifier.fillMaxWidth()
                                .border(0.5.dp, borderColor.copy(alpha = 0.4f))
                                .padding(horizontal = marginH, vertical = (2.dp * zoom))) {
                                Text("MODE OF TRANSPORT : ", fontSize = lblSp, fontFamily = ff,
                                    fontWeight = FontWeight.SemiBold, color = black)
                                Text(template.modeOfTransport.ifBlank { "BY ROAD" },
                                    fontSize = lblSp, fontFamily = ff, color = black)
                            }
                        }
                    }

                    // ── 6. ITEM TABLE ────────────────────────────────────────
                    PrintSection.ITEM_TABLE -> {
                        GstItemTable(template = template, primaryColor = primaryColor,
                            borderColor = borderColor, bodySp = bodySp, lblSp = lblSp,
                            ff = ff, zoom = zoom, isThermal = isThermal)
                        Spacer(Modifier.height(8.dp * zoom))
                    }

                    // ── 7. TOTALS ────────────────────────────────────────────
                    PrintSection.TOTALS -> {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = marginH)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Column(modifier = Modifier.width(140.dp * zoom)) {
                                    GstTotalLine("Sub Total", "₹ 0.00", lblSp, bodySp, ff, zoom)
                                    GstTotalLine("GST Amount", "₹ 0.00", lblSp, bodySp, ff, zoom)
                                    if (template.showDiscountPercent)
                                        GstTotalLine("Discount", "- ₹ 0.00", lblSp, bodySp, ff, zoom)
                                    HorizontalDivider(color = borderColor, thickness = 0.5.dp)
                                    Spacer(Modifier.height(2.dp))
                                    Row(modifier = Modifier.fillMaxWidth()
                                        .background(primaryColor.copy(alpha = 0.08f))
                                        .padding(vertical = 4.dp * zoom, horizontal = 4.dp * zoom),
                                        horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("TOTAL", fontWeight = FontWeight.ExtraBold,
                                            fontSize = bodySp, fontFamily = ff, color = primaryColor)
                                        Text("₹ 0.00", fontWeight = FontWeight.ExtraBold,
                                            fontSize = bodySp, fontFamily = ff, color = primaryColor)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp * zoom))
                    }

                    // ── 8. BANK DETAILS ──────────────────────────────────────
                    PrintSection.BANK_DETAILS -> {
                        if (template.showBankDetails && template.bankName.isNotBlank()) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.4f), thickness = 0.5.dp)
                            Column(modifier = Modifier.padding(horizontal = marginH, vertical = 4.dp * zoom)) {
                                Text("Bank Details", fontSize = lblSp, fontFamily = ff,
                                    fontWeight = FontWeight.SemiBold, color = lightGrey)
                                Text(template.bankName, fontSize = bodySp, fontFamily = ff, color = black)
                                if (template.bankAccountNo.isNotBlank())
                                    Text("A/C: ${template.bankAccountNo}", fontSize = lblSp,
                                        fontFamily = ff, color = grey)
                                if (template.bankIfsc.isNotBlank())
                                    Text("IFSC: ${template.bankIfsc}  Branch: ${template.bankBranch}",
                                        fontSize = lblSp, fontFamily = ff, color = grey)
                                if (template.showQrCode && template.upiId.isNotBlank())
                                    Text("UPI: ${template.upiId}", fontSize = lblSp,
                                        fontFamily = ff, color = grey)
                            }
                        }
                    }

                    // ── 9. TERMS ─────────────────────────────────────────────
                    PrintSection.TERMS -> {
                        if (template.termsAndConditions.isNotBlank() && !isThermal) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.4f), thickness = 0.5.dp)
                            Column(modifier = Modifier.padding(horizontal = marginH, vertical = 4.dp * zoom)) {
                                Text("Terms & Conditions", fontSize = lblSp, fontFamily = ff,
                                    fontWeight = FontWeight.SemiBold, color = lightGrey)
                                Text(template.termsAndConditions, fontSize = lblSp, fontFamily = ff,
                                    color = grey, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    // ── 10. SIGNATURE ─────────────────────────────────────────
                    PrintSection.SIGNATURE -> {
                        if (template.showSignature && !isThermal) {
                            Spacer(Modifier.height(16.dp * zoom))
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = marginH),
                                horizontalArrangement = when (template.signaturePosition) {
                                    SignaturePosition.LEFT   -> Arrangement.Start
                                    SignaturePosition.CENTER -> Arrangement.Center
                                    SignaturePosition.RIGHT  -> Arrangement.End
                                }) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(Modifier.height(24.dp * zoom))
                                    HorizontalDivider(modifier = Modifier.width(80.dp * zoom),
                                        color = borderColor, thickness = 0.5.dp)
                                    Text(template.signatureLabel.ifBlank { "Authorised Signatory" },
                                        fontSize = lblSp, fontFamily = ff, color = grey)
                                }
                            }
                            Spacer(Modifier.height(6.dp * zoom))
                        }
                    }

                    else -> Unit  // Standard-only sections are silently skipped here
                }
            }

            // Footer is always rendered last (pushed to the bottom via Spacer if alone)
            if (hasFooter && settings.showFooter && template.footerText.isNotBlank()) {
                HorizontalDivider(color = borderColor.copy(alpha = 0.4f), thickness = 0.5.dp)
                Box(modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFFFAFAFA))
                    .padding(horizontal = marginH, vertical = 4.dp * zoom)) {
                    Text(template.footerText, fontSize = lblSp, fontFamily = ff,
                        color = lightGrey, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Watermark overlay
        if (settings.showWatermark && settings.watermarkText.isNotBlank()) {
            Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                Text(settings.watermarkText, fontSize = (40.sp.value * zoom).sp,
                    fontWeight = FontWeight.Black, color = Color(0x20CC0000),
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.wrapContentSize(unbounded = true))
            }
        }
    }
}

// ── GST Classic helper composables ────────────────────────────────────────────

/** "Invoice No.  :  BILLNO" right-aligned meta line */
@Composable
private fun GstMetaLine(
    label: String,
    value: String,
    labelSp: androidx.compose.ui.unit.TextUnit,
    valueSp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily
) {
    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
        Text("$label  ", fontSize = labelSp, fontFamily = ff,
            fontWeight = FontWeight.SemiBold, color = Color(0xFF424242))
        Text(": $value", fontSize = valueSp, fontFamily = ff,
            fontWeight = FontWeight.Medium, color = Color(0xFF212121))
    }
}

/** "Sales By : sales" detail line in buyer section right column */
@Composable
private fun GstDetailLine(
    label: String,
    separator: String,
    value: String,
    labelSp: androidx.compose.ui.unit.TextUnit,
    valueSp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = labelSp, fontFamily = ff,
            color = Color(0xFF424242), modifier = Modifier.width(IntrinsicSize.Max))
        Text(" $separator ", fontSize = labelSp, fontFamily = ff, color = Color(0xFF424242))
        Text(value, fontSize = valueSp, fontFamily = ff,
            fontWeight = FontWeight.Medium, color = Color(0xFF212121))
    }
}

/** A cell in the order-details row: "GSTIN: led gst" */
@Composable
private fun GstOrderCell(
    label: String,
    value: String,
    modifier: Modifier,
    lblSp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily
) {
    Row(modifier = modifier.padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("$label: ", fontSize = lblSp, fontFamily = ff,
            fontWeight = FontWeight.SemiBold, color = Color(0xFF424242))
        Text(value, fontSize = lblSp, fontFamily = ff, color = Color(0xFF212121),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Full item table matching the image: S.N | Item Desc | HSN | Qty | DP Rate | Rate | Dis% | GST% | Amount */
@Composable
private fun GstItemTable(
    template: DocumentTemplate,
    primaryColor: Color,
    borderColor: Color,
    bodySp: androidx.compose.ui.unit.TextUnit,
    lblSp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily,
    zoom: Float,
    isThermal: Boolean
) {
    val headerBg = primaryColor.copy(alpha = 0.08f)
    val altRowBg = Color(0xFFFAFAFA)

    Column(modifier = Modifier.fillMaxWidth()
        .border(0.5.dp, borderColor.copy(alpha = 0.5f))) {

        // Header row
        Row(modifier = Modifier.fillMaxWidth().background(headerBg)
            .padding(vertical = 3.dp * zoom, horizontal = 2.dp * zoom),
            verticalAlignment = Alignment.CenterVertically) {
            GstTableHeaderCell("S.N", Modifier.width(24.dp * zoom), lblSp, ff, TextAlign.Center, primaryColor)
            GstTableHeaderCell("Item Description",
                Modifier.weight(1f), lblSp, ff, TextAlign.Start, primaryColor)
            if (template.showHsnCode && !isThermal)
                GstTableHeaderCell("HSN Code", Modifier.width(52.dp * zoom), lblSp, ff, TextAlign.Center, primaryColor)
            GstTableHeaderCell("Qty", Modifier.width(30.dp * zoom), lblSp, ff, TextAlign.Center, primaryColor)
            if (template.showDpRate && !isThermal)
                GstTableHeaderCell("DP Rate", Modifier.width(44.dp * zoom), lblSp, ff, TextAlign.End, primaryColor)
            if (!isThermal)
                GstTableHeaderCell("Rate", Modifier.width(44.dp * zoom), lblSp, ff, TextAlign.End, primaryColor)
            if (template.showDiscountPercent && !isThermal)
                GstTableHeaderCell("Dis%", Modifier.width(30.dp * zoom), lblSp, ff, TextAlign.End, primaryColor)
            if (template.showGstPercent)
                GstTableHeaderCell("GST%", Modifier.width(30.dp * zoom), lblSp, ff, TextAlign.End, primaryColor)
            GstTableHeaderCell("Amount", Modifier.width(50.dp * zoom), lblSp, ff, TextAlign.End, primaryColor)
        }

        HorizontalDivider(color = primaryColor.copy(alpha = 0.3f), thickness = 0.5.dp)

        // Sample data rows
        repeat(5) { idx ->
            val isAlt = idx % 2 == 1
            Row(modifier = Modifier.fillMaxWidth().background(if (isAlt) altRowBg else Color.White)
                .padding(vertical = 3.dp * zoom, horizontal = 2.dp * zoom),
                verticalAlignment = Alignment.CenterVertically) {
                GstTableDataCell("${idx + 1}", Modifier.width(24.dp * zoom), bodySp, ff, TextAlign.Center)
                GstTableDataCell(if (idx == 0) "Item name" else "", Modifier.weight(1f), bodySp, ff, TextAlign.Start)
                if (template.showHsnCode && !isThermal)
                    GstTableDataCell(if (idx == 0) "14525635" else "", Modifier.width(52.dp * zoom), bodySp, ff, TextAlign.Center)
                GstTableDataCell(if (idx == 0) "1000" else "", Modifier.width(30.dp * zoom), bodySp, ff, TextAlign.Center)
                if (template.showDpRate && !isThermal)
                    GstTableDataCell(if (idx == 0) "100" else "", Modifier.width(44.dp * zoom), bodySp, ff, TextAlign.End)
                if (!isThermal)
                    GstTableDataCell(if (idx == 0) "base rate" else "", Modifier.width(44.dp * zoom), bodySp, ff, TextAlign.End)
                if (template.showDiscountPercent && !isThermal)
                    GstTableDataCell(if (idx == 0) "12%" else "", Modifier.width(30.dp * zoom), bodySp, ff, TextAlign.End)
                if (template.showGstPercent)
                    GstTableDataCell(if (idx == 0) "28%" else "", Modifier.width(30.dp * zoom), bodySp, ff, TextAlign.End)
                GstTableDataCell(if (idx == 0) "t" else "", Modifier.width(50.dp * zoom), bodySp, ff, TextAlign.End)
            }
            HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 0.5.dp)
        }
    }
}

@Composable
private fun GstTableHeaderCell(
    text: String,
    modifier: Modifier,
    sp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily,
    align: TextAlign,
    color: Color
) {
    Text(text, fontSize = sp, fontFamily = ff, fontWeight = FontWeight.SemiBold,
        color = color, textAlign = align, modifier = modifier.padding(horizontal = 2.dp))
}

@Composable
private fun GstTableDataCell(
    text: String,
    modifier: Modifier,
    sp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily,
    align: TextAlign
) {
    Text(text, fontSize = sp, fontFamily = ff, color = Color(0xFF424242),
        textAlign = align, modifier = modifier.padding(horizontal = 2.dp),
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun GstTotalLine(
    label: String,
    value: String,
    labelSp: androidx.compose.ui.unit.TextUnit,
    valueSp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily,
    zoom: Float
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp * zoom),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = labelSp, fontFamily = ff, color = Color(0xFF757575))
        Text(value, fontSize = valueSp, fontFamily = ff, color = Color(0xFF424242))
    }
}

// ── Small logo placeholder box ─────────────────────────────────────────────────

@Composable
private fun LogoBox(
    size: Dp,
    hasUri: Boolean,
    labelSp: androidx.compose.ui.unit.TextUnit,
    ff: FontFamily
) {
    Box(modifier = Modifier.size(size)
        .background(Color(0xFFF5F5F5), RoundedCornerShape(4.dp))
        .border(1.dp, Color(0xFFBDBDBD), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center) {
        if (hasUri) {
            Text("LOGO", fontSize = labelSp, fontFamily = ff, color = Color(0xFF9E9E9E))
        } else {
            Icon(Icons.Default.Image, null, tint = Color(0xFFBDBDBD),
                modifier = Modifier.size(size * 0.5f))
        }
    }
}

// ── QR placeholder ─────────────────────────────────────────────────────────────

@Composable
private fun QrPlaceholderBox(
    size: Dp,
    labelSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily
) {
    Box(modifier = Modifier.size(size)
        .background(Color(0xFFF5F5F5), RoundedCornerShape(4.dp))
        .border(1.dp, Color(0xFFBDBDBD), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center) {
        Text("QR", fontSize = labelSize, fontFamily = fontFamily,
            color = Color(0xFF9E9E9E), fontWeight = FontWeight.Bold)
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// STANDARD / MODERN LAYOUT  (unchanged original)
// ══════════════════════════════════════════════════════════════════════════════

@Composable
private fun DocumentPreviewPaper(
    template: DocumentTemplate,
    settings: PrintSettings,
    zoom: Float,
    modifier: Modifier = Modifier
) {
    val isThermal = settings.paperSize == PrintPaperSize.THERMAL_58MM ||
            settings.paperSize == PrintPaperSize.THERMAL_80MM

    val basePaperWidth: Dp = when {
        isThermal && settings.paperSize == PrintPaperSize.THERMAL_58MM -> 160.dp
        isThermal -> 200.dp
        settings.orientation == Orientation.LANDSCAPE -> 320.dp
        else -> 240.dp
    }
    val basePaperHeight: Dp = when {
        isThermal -> 480.dp
        settings.orientation == Orientation.LANDSCAPE -> 200.dp
        else -> 340.dp
    }

    val paperWidth  = basePaperWidth  * zoom
    val paperHeight = basePaperHeight * zoom
    val marginH = (settings.marginLeftMm.dp * zoom).coerceAtLeast(8.dp)
    val marginV = (settings.marginTopMm.dp * zoom).coerceAtLeast(8.dp)
    val innerWidth = paperWidth - marginH * 2

    val primaryColor = parseHexColor(template.primaryColor)
    val accentColor  = try { parseHexColor(template.accentColor) } catch (_: Exception) { Color(0xFFFF9800) }

    val headingSize  = (template.headerFontSizeSp * zoom).sp
    val titleSize    = (template.titleFontSizeSp  * zoom).sp
    val bodyTextSize = (template.bodyFontSizeSp   * zoom).sp
    val labelSize    = (template.labelFontSizeSp  * zoom).sp

    val fontFamily = when (template.fontFamily) {
        "Serif"     -> FontFamily.Serif
        "Monospace" -> FontFamily.Monospace
        "SansSerif" -> FontFamily.SansSerif
        else        -> FontFamily.Default
    }
    val logoBoxSize = (52.dp * zoom) * template.logoSizeMultiplier

    Box(modifier = modifier.width(paperWidth)
        .shadow(8.dp, RoundedCornerShape(2.dp))
        .background(Color.White, RoundedCornerShape(2.dp))
        .clip(RoundedCornerShape(2.dp))) {

        // Helpers defined once, used inside the section loop below
        val logoBox: @Composable () -> Unit = {
            Box(modifier = Modifier.size(logoBoxSize)
                .background(Color(0xFFF5F5F5), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center) {
                if (template.logoUri.isNotBlank())
                    Text("LOGO", fontSize = labelSize, color = Color(0xFF9E9E9E), fontFamily = fontFamily)
                else
                    Icon(Icons.Default.Image, null, tint = Color(0xFFBDBDBD),
                        modifier = Modifier.size(28.dp * zoom))
            }
        }
        val businessInfoContent: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod) {
                Text(template.businessName.ifBlank { "Your Business Name" },
                    fontWeight = FontWeight.Bold, fontSize = titleSize,
                    fontFamily = fontFamily, color = Color(0xFF212121))
                if (template.businessAddress.isNotBlank())
                    Text(template.businessAddress, fontSize = labelSize, fontFamily = fontFamily,
                        color = Color(0xFF616161), lineHeight = labelSize * 1.4f)
                if (template.businessPhone.isNotBlank())
                    Text("📞 ${template.businessPhone}", fontSize = labelSize,
                        fontFamily = fontFamily, color = Color(0xFF616161))
                if (template.businessEmail.isNotBlank())
                    Text("✉ ${template.businessEmail}", fontSize = labelSize,
                        fontFamily = fontFamily, color = Color(0xFF616161))
                if (template.showGstin && template.businessGstin.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text("GSTIN: ${template.businessGstin}", fontSize = labelSize,
                        fontFamily = fontFamily, fontWeight = FontWeight.Medium, color = Color(0xFF424242))
                }
                if (template.showPan && template.businessPan.isNotBlank())
                    Text("PAN: ${template.businessPan}", fontSize = labelSize,
                        fontFamily = fontFamily, fontWeight = FontWeight.Medium, color = Color(0xFF424242))
            }
        }

        val parsedSections = template.parsedSections()
        val hasFooter = PrintSection.FOOTER in parsedSections
        val sectionsToRender = parsedSections.filter { it != PrintSection.FOOTER }

        Column(modifier = Modifier.width(paperWidth)
            .defaultMinSize(minHeight = paperHeight)
            .padding(vertical = marginV)) {

            for (section in sectionsToRender) {
                when (section) {

                    // ── HEADER BAND ───────────────────────────────────────────
                    PrintSection.HEADER_BAND -> {
                        if (settings.showHeader && template.headerBandStyle != HeaderBandStyle.NONE) {
                            when (template.headerBandStyle) {
                                HeaderBandStyle.COLORED -> Box(modifier = Modifier.fillMaxWidth()
                                    .background(primaryColor)
                                    .padding(horizontal = marginH, vertical = (6.dp * zoom))) {
                                    Column {
                                        Text(template.headerText.ifBlank { template.templateType.displayName.uppercase() },
                                            color = Color.White, fontWeight = FontWeight.Bold,
                                            fontSize = headingSize, fontFamily = fontFamily,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (template.subHeaderText.isNotBlank())
                                            Text(template.subHeaderText, color = Color.White.copy(alpha = 0.85f),
                                                fontSize = labelSize, fontFamily = fontFamily)
                                    }
                                }
                                HeaderBandStyle.BORDERED -> Box(modifier = Modifier.fillMaxWidth()
                                    .border(1.dp, primaryColor)
                                    .padding(horizontal = marginH, vertical = (6.dp * zoom))) {
                                    Column {
                                        Text(template.headerText.ifBlank { template.templateType.displayName.uppercase() },
                                            color = primaryColor, fontWeight = FontWeight.Bold,
                                            fontSize = headingSize, fontFamily = fontFamily,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (template.subHeaderText.isNotBlank())
                                            Text(template.subHeaderText, color = primaryColor.copy(alpha = 0.75f),
                                                fontSize = labelSize, fontFamily = fontFamily)
                                    }
                                }
                                HeaderBandStyle.MINIMAL -> Column(modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = marginH, vertical = (4.dp * zoom))) {
                                    Text(template.headerText.ifBlank { template.templateType.displayName.uppercase() },
                                        color = primaryColor, fontWeight = FontWeight.Bold,
                                        fontSize = headingSize, fontFamily = fontFamily,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (template.subHeaderText.isNotBlank())
                                        Text(template.subHeaderText, color = Color(0xFF757575),
                                            fontSize = labelSize, fontFamily = fontFamily)
                                    HorizontalDivider(color = primaryColor.copy(alpha = 0.5f), thickness = 1.dp,
                                        modifier = Modifier.padding(top = 4.dp))
                                }
                                HeaderBandStyle.NONE -> Unit
                            }
                            Spacer(Modifier.height(8.dp * zoom))
                        }
                    }

                    // ── BUSINESS INFO & LOGO ──────────────────────────────────
                    PrintSection.BUSINESS_INFO -> {
                        Column(modifier = Modifier.padding(horizontal = marginH)) {
                            when (template.logoPosition) {
                                LogoPosition.LEFT -> Row(modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    logoBox(); businessInfoContent(Modifier.weight(1f))
                                }
                                LogoPosition.RIGHT -> Row(modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top) {
                                    businessInfoContent(Modifier.weight(1f)); logoBox()
                                }
                                LogoPosition.CENTER -> Column(modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    logoBox(); Spacer(Modifier.height(4.dp))
                                    businessInfoContent(Modifier.fillMaxWidth())
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp * zoom))
                        HorizontalDivider(color = Color(0xFFBDBDBD), thickness = 0.5.dp)
                        Spacer(Modifier.height(6.dp * zoom))
                    }

                    // ── INVOICE META (type, No., Date) ────────────────────────
                    PrintSection.INVOICE_META -> {
                        Column(modifier = Modifier.padding(horizontal = marginH)) {
                            Row(modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(template.templateType.displayName.uppercase(),
                                    fontWeight = FontWeight.ExtraBold, fontSize = titleSize,
                                    fontFamily = fontFamily, color = primaryColor)
                                Column(horizontalAlignment = Alignment.End) {
                                    MetaRow("No.", "#___________", labelSize, bodyTextSize, zoom, fontFamily)
                                    MetaRow("Date", "__/__/____", labelSize, bodyTextSize, zoom, fontFamily)
                                    if (!isThermal) MetaRow("Due", "__/__/____", labelSize, bodyTextSize, zoom, fontFamily)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp * zoom))
                        HorizontalDivider(color = Color(0xFFBDBDBD), thickness = 0.5.dp)
                        Spacer(Modifier.height(4.dp * zoom))
                    }

                    // ── CUSTOMER DETAILS ──────────────────────────────────────
                    PrintSection.CUSTOMER_DETAILS -> {
                        if (!isThermal) {
                            Column(modifier = Modifier.padding(horizontal = marginH)) {
                                Text("BILL TO", fontSize = labelSize, fontFamily = fontFamily,
                                    fontWeight = FontWeight.SemiBold, color = Color(0xFF9E9E9E))
                                Spacer(Modifier.height(2.dp))
                                Text("Customer Name", fontSize = bodyTextSize, fontFamily = fontFamily,
                                    fontWeight = FontWeight.Medium, color = Color(0xFF212121))
                                Text("Customer Address / City", fontSize = labelSize,
                                    fontFamily = fontFamily, color = Color(0xFF757575))
                            }
                            Spacer(Modifier.height(8.dp * zoom))
                        }
                    }

                    // ── ITEM TABLE ────────────────────────────────────────────
                    PrintSection.ITEM_TABLE -> {
                        Column(modifier = Modifier.padding(horizontal = marginH)) {
                            ItemTablePreview(innerWidth = innerWidth, isThermal = isThermal,
                                primaryColor = primaryColor, bodyTextSize = bodyTextSize,
                                labelTextSize = labelSize, fontFamily = fontFamily, zoom = zoom)
                        }
                        Spacer(Modifier.height(8.dp * zoom))
                    }

                    // ── TOTALS ────────────────────────────────────────────────
                    PrintSection.TOTALS -> {
                        Column(modifier = Modifier.padding(horizontal = marginH)) {
                            TotalsBlockPreview(primaryColor = primaryColor, bodyTextSize = bodyTextSize,
                                labelTextSize = labelSize, fontFamily = fontFamily, zoom = zoom)
                        }
                        Spacer(Modifier.height(8.dp * zoom))
                    }

                    // ── BANK DETAILS ──────────────────────────────────────────
                    PrintSection.BANK_DETAILS -> {
                        if (template.showBankDetails && template.bankName.isNotBlank()) {
                            HorizontalDivider(color = Color(0xFFBDBDBD), thickness = 0.5.dp)
                            Spacer(Modifier.height(4.dp * zoom))
                            val showQrHere = template.showQrCode && template.qrPosition == QrPosition.WITH_BANK
                            Column(modifier = Modifier.padding(horizontal = marginH)) {
                                Row(modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Bank Details", fontSize = labelSize, fontFamily = fontFamily,
                                            fontWeight = FontWeight.SemiBold, color = Color(0xFF9E9E9E))
                                        Text(template.bankName, fontSize = bodyTextSize,
                                            fontFamily = fontFamily, color = Color(0xFF424242))
                                        if (template.bankAccountNo.isNotBlank())
                                            Text("A/C: ${template.bankAccountNo}", fontSize = labelSize,
                                                fontFamily = fontFamily, color = Color(0xFF616161))
                                        if (template.bankIfsc.isNotBlank())
                                            Text("IFSC: ${template.bankIfsc}", fontSize = labelSize,
                                                fontFamily = fontFamily, color = Color(0xFF616161))
                                        if (template.upiId.isNotBlank())
                                            Text("UPI: ${template.upiId}", fontSize = labelSize,
                                                fontFamily = fontFamily, color = Color(0xFF616161))
                                    }
                                    if (showQrHere)
                                        QrPlaceholderBox(48.dp * zoom, labelSize, fontFamily)
                                }
                            }
                            Spacer(Modifier.height(4.dp * zoom))
                        }
                    }

                    // ── TERMS & CONDITIONS ────────────────────────────────────
                    PrintSection.TERMS -> {
                        if (template.termsAndConditions.isNotBlank() && !isThermal) {
                            HorizontalDivider(color = Color(0xFFBDBDBD), thickness = 0.5.dp)
                            Spacer(Modifier.height(4.dp * zoom))
                            Column(modifier = Modifier.padding(horizontal = marginH)) {
                                Text("Terms & Conditions", fontSize = labelSize, fontFamily = fontFamily,
                                    fontWeight = FontWeight.SemiBold, color = Color(0xFF9E9E9E))
                                Text(template.termsAndConditions, fontSize = labelSize,
                                    fontFamily = fontFamily, color = Color(0xFF757575),
                                    maxLines = 4, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.height(4.dp * zoom))
                        }
                    }

                    // ── QR CODE (bottom position) ─────────────────────────────
                    PrintSection.QR_CODE -> {
                        if (template.showQrCode && !isThermal &&
                            (template.qrPosition == QrPosition.BOTTOM_LEFT ||
                             template.qrPosition == QrPosition.BOTTOM_RIGHT)) {
                            Spacer(Modifier.height(8.dp * zoom))
                            Column(modifier = Modifier.padding(horizontal = marginH)) {
                                Row(modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = when (template.qrPosition) {
                                        QrPosition.BOTTOM_LEFT -> Arrangement.Start
                                        else -> Arrangement.End
                                    }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        QrPlaceholderBox(56.dp * zoom, labelSize, fontFamily)
                                        Text("UPI: ${template.upiId}", fontSize = labelSize,
                                            fontFamily = fontFamily, color = Color(0xFF757575))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp * zoom))
                        }
                    }

                    // ── SIGNATURE ─────────────────────────────────────────────
                    PrintSection.SIGNATURE -> {
                        if (template.showSignature && !isThermal) {
                            Spacer(Modifier.height(16.dp * zoom))
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = marginH),
                                horizontalArrangement = when (template.signaturePosition) {
                                    SignaturePosition.LEFT   -> Arrangement.Start
                                    SignaturePosition.CENTER -> Arrangement.Center
                                    SignaturePosition.RIGHT  -> Arrangement.End
                                }) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(Modifier.height(24.dp * zoom))
                                    HorizontalDivider(modifier = Modifier.width(80.dp * zoom),
                                        color = Color(0xFF424242), thickness = 0.5.dp)
                                    Text(template.signatureLabel.ifBlank { "Authorised Signatory" },
                                        fontSize = labelSize, fontFamily = fontFamily, color = Color(0xFF616161))
                                }
                            }
                            Spacer(Modifier.height(4.dp * zoom))
                        }
                    }

                    else -> Unit  // GST Classic-only sections silently skipped
                }
            }

            // Footer is always rendered last (pushed to bottom of the paper)
            if (hasFooter && settings.showFooter && template.footerText.isNotBlank()) {
                Spacer(Modifier.weight(1f))
                HorizontalDivider(color = Color(0xFFBDBDBD), thickness = 0.5.dp)
                Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFFAFAFA))
                    .padding(horizontal = marginH, vertical = 4.dp * zoom)) {
                    Text(template.footerText, fontSize = labelSize, fontFamily = fontFamily,
                        color = Color(0xFF9E9E9E), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (settings.showWatermark && settings.watermarkText.isNotBlank()) {
            Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                Text(settings.watermarkText, fontSize = (40.sp.value * zoom).sp,
                    fontWeight = FontWeight.Black, color = Color(0x20CC0000),
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.wrapContentSize(unbounded = true))
            }
        }
    }
}

// ── Shared item table (Standard layout) ───────────────────────────────────────

@Composable
private fun ItemTablePreview(
    innerWidth: Dp,
    isThermal: Boolean,
    primaryColor: Color,
    bodyTextSize: androidx.compose.ui.unit.TextUnit,
    labelTextSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily,
    zoom: Float
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()
            .background(primaryColor.copy(alpha = 0.1f))
            .padding(vertical = 4.dp * zoom, horizontal = 4.dp * zoom)) {
            Text("Item / Description", fontSize = labelTextSize, fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold, color = primaryColor,
                modifier = Modifier.weight(if (isThermal) 2f else 2.5f))
            if (!isThermal) {
                Text("Qty", fontSize = labelTextSize, fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold, color = primaryColor,
                    modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                Text("Rate", fontSize = labelTextSize, fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold, color = primaryColor,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            } else {
                Text("Qty", fontSize = labelTextSize, fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold, color = primaryColor,
                    modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
            }
            Text("Amount", fontSize = labelTextSize, fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold, color = primaryColor,
                modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
        HorizontalDivider(color = primaryColor.copy(alpha = 0.3f), thickness = 0.5.dp)
        repeat(4) { idx ->
            Row(modifier = Modifier.fillMaxWidth()
                .background(if (idx % 2 == 1) Color(0xFFFAFAFA) else Color.White)
                .padding(vertical = 3.dp * zoom, horizontal = 4.dp * zoom)) {
                Text("Item ${idx + 1}", fontSize = bodyTextSize, fontFamily = fontFamily,
                    color = Color(0xFF424242),
                    modifier = Modifier.weight(if (isThermal) 2f else 2.5f))
                if (!isThermal) {
                    Text("${idx + 1}", fontSize = bodyTextSize, fontFamily = fontFamily,
                        color = Color(0xFF616161),
                        modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                    Text("₹ 0.00", fontSize = bodyTextSize, fontFamily = fontFamily,
                        color = Color(0xFF616161),
                        modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                } else {
                    Text("${idx + 1}", fontSize = bodyTextSize, fontFamily = fontFamily,
                        color = Color(0xFF616161),
                        modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                }
                Text("₹ 0.00", fontSize = bodyTextSize, fontFamily = fontFamily,
                    color = Color(0xFF424242),
                    modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
            HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 0.5.dp)
        }
    }
}

@Composable
private fun TotalsBlockPreview(
    primaryColor: Color,
    bodyTextSize: androidx.compose.ui.unit.TextUnit,
    labelTextSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily,
    zoom: Float
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Column(modifier = Modifier.width(150.dp * zoom)) {
            TotalLine("Sub Total", "₹ 0.00", labelTextSize, bodyTextSize, fontFamily, zoom)
            TotalLine("GST (18%)", "₹ 0.00", labelTextSize, bodyTextSize, fontFamily, zoom)
            TotalLine("Discount", "- ₹ 0.00", labelTextSize, bodyTextSize, fontFamily, zoom)
            HorizontalDivider(color = Color(0xFF424242), thickness = 0.5.dp)
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth()
                .background(primaryColor.copy(alpha = 0.08f))
                .padding(vertical = 4.dp * zoom, horizontal = 4.dp * zoom),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL", fontWeight = FontWeight.ExtraBold,
                    fontSize = bodyTextSize, fontFamily = fontFamily, color = primaryColor)
                Text("₹ 0.00", fontWeight = FontWeight.ExtraBold,
                    fontSize = bodyTextSize, fontFamily = fontFamily, color = primaryColor)
            }
        }
    }
}

@Composable
private fun TotalLine(
    label: String, value: String,
    labelSize: androidx.compose.ui.unit.TextUnit,
    valueSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily, zoom: Float
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp * zoom),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = labelSize, fontFamily = fontFamily, color = Color(0xFF757575))
        Text(value, fontSize = valueSize, fontFamily = fontFamily, color = Color(0xFF424242))
    }
}

@Composable
private fun MetaRow(
    label: String, value: String,
    labelSize: androidx.compose.ui.unit.TextUnit,
    valueSize: androidx.compose.ui.unit.TextUnit,
    zoom: Float, fontFamily: FontFamily
) {
    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.padding(vertical = 1.dp)) {
        Text("$label  ", fontSize = labelSize, fontFamily = fontFamily, color = Color(0xFF9E9E9E))
        Text(value, fontSize = valueSize, fontFamily = fontFamily,
            color = Color(0xFF424242), fontWeight = FontWeight.Medium)
    }
}

/** Parse a hex string like "#1E88E5" into a Compose Color; falls back to blue. */
private fun parseHexColor(hex: String): Color {
    return try {
        val cleaned = hex.trimStart('#')
        val argb = if (cleaned.length == 6) "FF$cleaned" else cleaned
        Color(argb.toLong(16).toInt())
    } catch (_: Exception) {
        Color(0xFF1E88E5.toInt())
    }
}
