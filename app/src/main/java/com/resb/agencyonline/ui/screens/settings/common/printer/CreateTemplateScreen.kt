package com.resb.agencyonline.ui.screens.settings.common.printer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.printer.TemplateViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTemplateScreen(
    templateId: Long,
    templateTypeName: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onArrangeSections: (templateId: Long, layoutName: String) -> Unit = { _, _ -> },
    viewModel: TemplateViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    // ── Basic Info ────────────────────────────────────────────────────────────
    var name by remember { mutableStateOf("") }
    var selectedType by remember {
        mutableStateOf(
            if (templateTypeName.isNotEmpty()) TemplateType.fromDisplayName(templateTypeName)
            else TemplateType.SALES_INVOICE
        )
    }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    // ── Layout style ──────────────────────────────────────────────────────────
    var invoiceLayout by remember { mutableStateOf(InvoiceLayout.STANDARD) }
    var layoutMenuExpanded by remember { mutableStateOf(false) }

    // ── Business Details ──────────────────────────────────────────────────────
    var businessName by remember { mutableStateOf("") }
    var businessAddress by remember { mutableStateOf("") }
    var businessPhone by remember { mutableStateOf("") }
    var businessEmail by remember { mutableStateOf("") }
    var businessGstin by remember { mutableStateOf("") }
    var businessPan by remember { mutableStateOf("") }
    var stateCode by remember { mutableStateOf("") }
    var showGstin by remember { mutableStateOf(true) }
    var showPan by remember { mutableStateOf(true) }

    // ── Logo ──────────────────────────────────────────────────────────────────
    var logoUri by remember { mutableStateOf("") }
    var logoPosition by remember { mutableStateOf(LogoPosition.RIGHT) }
    var logoSizeMultiplier by remember { mutableStateOf(1.0f) }

    // ── Signature image ───────────────────────────────────────────────────────
    var signatureUri by remember { mutableStateOf("") }

    // ── Header / Footer ───────────────────────────────────────────────────────
    var headerText by remember { mutableStateOf("") }
    var subHeaderText by remember { mutableStateOf("") }
    var footerText by remember { mutableStateOf("Thank you for your business!") }
    var headerBandStyle by remember { mutableStateOf(HeaderBandStyle.COLORED) }
    var headerStyleMenuExpanded by remember { mutableStateOf(false) }

    // ── Content ───────────────────────────────────────────────────────────────
    var termsAndConditions by remember { mutableStateOf("Goods once sold will not be taken back.") }

    // ── Bank Details ──────────────────────────────────────────────────────────
    var bankName by remember { mutableStateOf("") }
    var bankAccountNo by remember { mutableStateOf("") }
    var bankIfsc by remember { mutableStateOf("") }
    var bankBranch by remember { mutableStateOf("") }
    var showBankDetails by remember { mutableStateOf(true) }

    // ── Signature ─────────────────────────────────────────────────────────────
    var showSignature by remember { mutableStateOf(true) }
    var signatureLabel by remember { mutableStateOf("Authorised Signatory") }
    var signaturePosition by remember { mutableStateOf(SignaturePosition.RIGHT) }

    // ── QR / UPI ──────────────────────────────────────────────────────────────
    var showQrCode by remember { mutableStateOf(false) }
    var upiId by remember { mutableStateOf("") }
    var qrPosition by remember { mutableStateOf(QrPosition.WITH_BANK) }
    var qrPositionMenuExpanded by remember { mutableStateOf(false) }

    // ── GST Classic extras ────────────────────────────────────────────────────
    var buyerSectionLabel by remember { mutableStateOf("Bill To") }
    var showTransactionDetails by remember { mutableStateOf(true) }
    var modeOfTransport by remember { mutableStateOf("BY ROAD") }
    var showModeOfTransport by remember { mutableStateOf(false) }
    var showHsnCode by remember { mutableStateOf(false) }
    var showDpRate by remember { mutableStateOf(false) }
    var showDiscountPercent by remember { mutableStateOf(false) }
    var showGstPercent by remember { mutableStateOf(false) }

    // ── Style ─────────────────────────────────────────────────────────────────
    var primaryColor by remember { mutableStateOf("#1E88E5") }
    var accentColor by remember { mutableStateOf("#FF9800") }
    var fontFamily by remember { mutableStateOf("Default") }
    var fontMenuExpanded by remember { mutableStateOf(false) }
    var headerFontSizeSp by remember { mutableStateOf(13f) }
    var titleFontSizeSp by remember { mutableStateOf(11f) }
    var bodyFontSizeSp by remember { mutableStateOf(9f) }
    var labelFontSizeSp by remember { mutableStateOf(8f) }

    // ── Section order ─────────────────────────────────────────────────────────
    var sectionOrder by remember { mutableStateOf("") }

    // ── Meta ──────────────────────────────────────────────────────────────────
    var isDefault by remember { mutableStateOf(false) }
    var isLoaded by remember { mutableStateOf(false) }

    // Load existing template if editing
    LaunchedEffect(templateId) {
        if (templateId != 0L && !isLoaded) {
            viewModel.getById(templateId)?.let { t ->
                name = t.name
                selectedType = t.templateType ?: TemplateType.SALES_INVOICE
                invoiceLayout = t.invoiceLayout ?: InvoiceLayout.STANDARD
                businessName = t.businessName; businessAddress = t.businessAddress
                businessPhone = t.businessPhone; businessEmail = t.businessEmail
                businessGstin = t.businessGstin; businessPan = t.businessPan
                stateCode = t.stateCode
                showGstin = t.showGstin; showPan = t.showPan
                logoUri = t.logoUri; logoPosition = t.logoPosition
                logoSizeMultiplier = t.logoSizeMultiplier
                headerText = t.headerText; subHeaderText = t.subHeaderText
                footerText = t.footerText; headerBandStyle = t.headerBandStyle
                termsAndConditions = t.termsAndConditions
                bankName = t.bankName; bankAccountNo = t.bankAccountNo
                bankIfsc = t.bankIfsc; bankBranch = t.bankBranch
                showBankDetails = t.showBankDetails
                showSignature = t.showSignature; signatureLabel = t.signatureLabel
                signaturePosition = t.signaturePosition; signatureUri = t.signatureUri
                showQrCode = t.showQrCode; upiId = t.upiId; qrPosition = t.qrPosition
                buyerSectionLabel = t.buyerSectionLabel
                showTransactionDetails = t.showTransactionDetails
                modeOfTransport = t.modeOfTransport
                showModeOfTransport = t.showModeOfTransport
                showHsnCode = t.showHsnCode; showDpRate = t.showDpRate
                showDiscountPercent = t.showDiscountPercent; showGstPercent = t.showGstPercent
                primaryColor = t.primaryColor; accentColor = t.accentColor
                fontFamily = t.fontFamily
                headerFontSizeSp = t.headerFontSizeSp; titleFontSizeSp = t.titleFontSizeSp
                bodyFontSizeSp = t.bodyFontSizeSp; labelFontSizeSp = t.labelFontSizeSp
                sectionOrder = t.sectionOrder
                isDefault = t.isDefault
            }
            isLoaded = true
        }
    }

    // Reset sectionOrder when the user switches layout (so stale ordering from a
    // different layout isn't applied to the new one).
    val prevLayout = remember { mutableStateOf(invoiceLayout) }
    LaunchedEffect(invoiceLayout) {
        if (isLoaded && invoiceLayout != prevLayout.value) {
            sectionOrder = ""
        }
        prevLayout.value = invoiceLayout
    }

    // Pick up the result from SectionOrderEditorScreen via the ViewModel handoff.
    val pendingOrder by viewModel.pendingSectionOrder.collectAsState()
    LaunchedEffect(pendingOrder) {
        pendingOrder?.let {
            sectionOrder = it
            viewModel.clearPendingSectionOrder()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccess.collect { msg ->
            snackbarHostState.showSnackbar(msg)
            onSaved()
        }
    }

    val logoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { logoUri = it.toString() }
    }

    fun buildTemplate() = DocumentTemplate(
        id = templateId,
        name = name.trim(), templateType = selectedType ?: TemplateType.SALES_INVOICE,
        invoiceLayout = invoiceLayout ?: InvoiceLayout.STANDARD,
        businessName = businessName, businessAddress = businessAddress,
        businessPhone = businessPhone, businessEmail = businessEmail,
        businessGstin = businessGstin.uppercase(), businessPan = businessPan.uppercase(),
        stateCode = stateCode,
        showGstin = showGstin, showPan = showPan,
        logoUri = logoUri, logoPosition = logoPosition,
        logoSizeMultiplier = logoSizeMultiplier,
        headerText = headerText, subHeaderText = subHeaderText,
        footerText = footerText, headerBandStyle = headerBandStyle,
        termsAndConditions = termsAndConditions,
        bankName = bankName, bankAccountNo = bankAccountNo,
        bankIfsc = bankIfsc, bankBranch = bankBranch,
        showBankDetails = showBankDetails,
        showSignature = showSignature, signatureUri = signatureUri,
        signatureLabel = signatureLabel, signaturePosition = signaturePosition,
        showQrCode = showQrCode, upiId = upiId, qrPosition = qrPosition,
        buyerSectionLabel = buyerSectionLabel,
        showTransactionDetails = showTransactionDetails,
        modeOfTransport = modeOfTransport,
        showModeOfTransport = showModeOfTransport,
        showHsnCode = showHsnCode, showDpRate = showDpRate,
        showDiscountPercent = showDiscountPercent, showGstPercent = showGstPercent,
        primaryColor = primaryColor, accentColor = accentColor,
        fontFamily = fontFamily,
        headerFontSizeSp = headerFontSizeSp, titleFontSizeSp = titleFontSizeSp,
        bodyFontSizeSp = bodyFontSizeSp, labelFontSizeSp = labelFontSizeSp,
        sectionOrder = sectionOrder,
        isDefault = isDefault
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (templateId == 0L) "Create Template" else "Edit Template", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = SurfaceLight) }
                },
                actions = {
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar("Please enter a template name") }
                                return@Button
                            }
                            viewModel.save(buildTemplate())
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceLight,
                            contentColor = PrimaryGreen
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    ) { Text("Save") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen,
                    titleContentColor = SurfaceLight,
                    navigationIconContentColor = SurfaceLight
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ══════════════════════════════════════════════════════════════════
            // BASIC INFO
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Basic Information")
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Template Name *") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    focusedLabelColor = PrimaryGreen
                )
            )
            ExposedDropdownMenuBox(expanded = typeMenuExpanded,
                onExpandedChange = { typeMenuExpanded = it }) {
                OutlinedTextField(
                    value = selectedType?.displayName ?: "", onValueChange = {},
                    readOnly = true, label = { Text("Template Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                ExposedDropdownMenu(expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false }) {
                    TemplateType.values().forEach { type ->
                        DropdownMenuItem(text = { Text(type.displayName) },
                            onClick = { selectedType = type; typeMenuExpanded = false })
                    }
                }
            }

            // ── Layout Style (top-level choice) ───────────────────────────────
            SectionHeader("Invoice Layout")
            ExposedDropdownMenuBox(expanded = layoutMenuExpanded,
                onExpandedChange = { layoutMenuExpanded = it }) {
                OutlinedTextField(
                    value = invoiceLayout?.displayName ?: "", onValueChange = {},
                    readOnly = true, label = { Text("Layout Style") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(layoutMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                ExposedDropdownMenu(expanded = layoutMenuExpanded,
                    onDismissRequest = { layoutMenuExpanded = false }) {
                    InvoiceLayout.values().forEach { layout ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(layout.displayName, fontWeight = FontWeight.Medium)
                                    Text(
                                        when (layout) {
                                            InvoiceLayout.STANDARD ->
                                                "Colored header band, modern card style"
                                            InvoiceLayout.GST_CLASSIC ->
                                                "Classic GST invoice: GSTIN strip, buyer section, HSN table"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = { invoiceLayout = layout; layoutMenuExpanded = false }
                        )
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════════
            // BUSINESS DETAILS
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Business Details")
            OutlinedTextField(value = businessName, onValueChange = { businessName = it },
                label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
            OutlinedTextField(value = businessAddress, onValueChange = { businessAddress = it },
                label = { Text("Address") }, modifier = Modifier.fillMaxWidth(),
                minLines = 2, maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = businessPhone, onValueChange = { businessPhone = it },
                    label = { Text("Phone") }, modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                OutlinedTextField(value = businessEmail, onValueChange = { businessEmail = it },
                    label = { Text("Email") }, modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = businessGstin, onValueChange = { businessGstin = it },
                    label = { Text("GSTIN") }, modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                Switch(checked = showGstin, onCheckedChange = { showGstin = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                Text("Show", style = MaterialTheme.typography.labelSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = businessPan, onValueChange = { businessPan = it },
                    label = { Text("PAN") }, modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                Switch(checked = showPan, onCheckedChange = { showPan = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                Text("Show", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedTextField(value = stateCode, onValueChange = { stateCode = it },
                label = { Text("State Code (e.g. 33 - Tamil Nadu)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))

            // ══════════════════════════════════════════════════════════════════
            // LOGO
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Logo")
            OutlinedButton(onClick = { logoLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryGreen),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)) {
                Icon(Icons.Default.Image, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (logoUri.isNotBlank()) "✓ Logo Selected  (tap to change)" else "Select Business Logo")
            }
            Text("Logo Position", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            SegmentedButtonRow(
                options = LogoPosition.values().map { it.displayName },
                selected = logoPosition.displayName,
                onSelect = { label -> logoPosition = LogoPosition.values().first { it.displayName == label } }
            )
            SliderField(label = "Logo Size", value = logoSizeMultiplier,
                valueRange = 0.5f..2.0f, steps = 5, display = { "${(it * 100).toInt()}%" },
                onValueChange = { logoSizeMultiplier = it })

            // ══════════════════════════════════════════════════════════════════
            // HEADER & FOOTER
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Header & Footer")
            OutlinedTextField(value = headerText, onValueChange = { headerText = it },
                label = { Text("Header Text (e.g. TAX INVOICE)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
            OutlinedTextField(value = subHeaderText, onValueChange = { subHeaderText = it },
                label = { Text("Sub-Header Text (optional)") }, modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
            OutlinedTextField(value = footerText, onValueChange = { footerText = it },
                label = { Text("Footer Text") }, modifier = Modifier.fillMaxWidth(), maxLines = 2,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))

            // Header band style – only applies to STANDARD layout
            if (invoiceLayout == InvoiceLayout.STANDARD) {
                Text("Header Band Style", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                ExposedDropdownMenuBox(expanded = headerStyleMenuExpanded,
                    onExpandedChange = { headerStyleMenuExpanded = it }) {
                    OutlinedTextField(
                        value = headerBandStyle.displayName, onValueChange = {},
                        readOnly = true, label = { Text("Header Style") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(headerStyleMenuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                    ExposedDropdownMenu(expanded = headerStyleMenuExpanded,
                        onDismissRequest = { headerStyleMenuExpanded = false }) {
                        HeaderBandStyle.values().forEach { style ->
                            DropdownMenuItem(text = { Text(style.displayName) },
                                onClick = { headerBandStyle = style; headerStyleMenuExpanded = false })
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════════
            // GST CLASSIC – BUYER & ITEM TABLE OPTIONS
            // (only shown when GST Classic layout is selected)
            // ══════════════════════════════════════════════════════════════════
            if (invoiceLayout == InvoiceLayout.GST_CLASSIC) {
                SectionHeader("Buyer Section")
                OutlinedTextField(value = buyerSectionLabel, onValueChange = { buyerSectionLabel = it },
                    label = { Text("Buyer Section Heading") },
                    placeholder = { Text("e.g. Buyers Name & address") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = showTransactionDetails,
                        onCheckedChange = { showTransactionDetails = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                    Spacer(Modifier.width(8.dp))
                    Text("Show Transaction Details column (Sales By, Do No., Finance Bank, etc.)")
                }

                SectionHeader("Mode of Transport")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = showModeOfTransport,
                        onCheckedChange = { showModeOfTransport = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                    Spacer(Modifier.width(8.dp))
                    Text("Show Mode of Transport row")
                }
                if (showModeOfTransport) {
                    OutlinedTextField(value = modeOfTransport,
                        onValueChange = { modeOfTransport = it },
                        label = { Text("Mode of Transport") },
                        placeholder = { Text("e.g. BY ROAD") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                }

                SectionHeader("Item Table Columns")
                Text("Choose which columns appear in the item table:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                ToggleRow("HSN Code column", showHsnCode) { showHsnCode = it }
                ToggleRow("DP Rate column", showDpRate) { showDpRate = it }
                ToggleRow("Discount % column", showDiscountPercent) { showDiscountPercent = it }
                ToggleRow("GST % column", showGstPercent) { showGstPercent = it }
            }

            // ══════════════════════════════════════════════════════════════════
            // TERMS & CONDITIONS
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Terms & Conditions")
            OutlinedTextField(value = termsAndConditions, onValueChange = { termsAndConditions = it },
                label = { Text("Terms & Conditions") }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))

            // ══════════════════════════════════════════════════════════════════
            // BANK DETAILS
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Bank Details")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = showBankDetails, onCheckedChange = { showBankDetails = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                Spacer(Modifier.width(8.dp))
                Text("Show Bank Details")
            }
            if (showBankDetails) {
                OutlinedTextField(value = bankName, onValueChange = { bankName = it },
                    label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bankAccountNo, onValueChange = { bankAccountNo = it },
                        label = { Text("Account No.") }, modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                    OutlinedTextField(value = bankIfsc, onValueChange = { bankIfsc = it },
                        label = { Text("IFSC") }, modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                }
                OutlinedTextField(value = bankBranch, onValueChange = { bankBranch = it },
                    label = { Text("Branch") }, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
            }

            // ══════════════════════════════════════════════════════════════════
            // QR CODE & UPI
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("QR Code & UPI")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = showQrCode, onCheckedChange = { showQrCode = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                Spacer(Modifier.width(8.dp))
                Text("Show UPI QR Code")
            }
            if (showQrCode) {
                OutlinedTextField(value = upiId, onValueChange = { upiId = it },
                    label = { Text("UPI ID") }, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                Text("QR Code Position", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                ExposedDropdownMenuBox(expanded = qrPositionMenuExpanded,
                    onExpandedChange = { qrPositionMenuExpanded = it }) {
                    OutlinedTextField(
                        value = qrPosition.displayName, onValueChange = {},
                        readOnly = true, label = { Text("QR Position") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(qrPositionMenuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                    ExposedDropdownMenu(expanded = qrPositionMenuExpanded,
                        onDismissRequest = { qrPositionMenuExpanded = false }) {
                        QrPosition.values().forEach { pos ->
                            DropdownMenuItem(text = { Text(pos.displayName) },
                                onClick = { qrPosition = pos; qrPositionMenuExpanded = false })
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════════
            // SIGNATURE BLOCK
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Signature Block")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = showSignature, onCheckedChange = { showSignature = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                Spacer(Modifier.width(8.dp))
                Text("Show Signature Block")
            }
            if (showSignature) {
                OutlinedTextField(value = signatureLabel, onValueChange = { signatureLabel = it },
                    label = { Text("Signature Label") }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Authorised Signatory") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
                Text("Signature Position", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedButtonRow(
                    options = SignaturePosition.values().map { it.displayName },
                    selected = signaturePosition.displayName,
                    onSelect = { label ->
                        signaturePosition = SignaturePosition.values().first { it.displayName == label }
                    }
                )
            }

            // ══════════════════════════════════════════════════════════════════
            // STYLE & LAYOUT
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Style & Layout")
            ColorField(label = "Primary Color (hex)", value = primaryColor,
                onValueChange = { primaryColor = it })
            ColorField(label = "Accent Color (hex)", value = accentColor,
                onValueChange = { accentColor = it })

            Text("Font Family", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            ExposedDropdownMenuBox(expanded = fontMenuExpanded,
                onExpandedChange = { fontMenuExpanded = it }) {
                OutlinedTextField(
                    value = fontFamily, onValueChange = {},
                    readOnly = true, label = { Text("Font Family") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(fontMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                )
                ExposedDropdownMenu(expanded = fontMenuExpanded,
                    onDismissRequest = { fontMenuExpanded = false }) {
                    listOf("Default", "Serif", "Monospace", "SansSerif").forEach { font ->
                        DropdownMenuItem(text = { Text(font) },
                            onClick = { fontFamily = font; fontMenuExpanded = false })
                    }
                }
            }

            Text("Font Sizes", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp))
            SliderField(label = "Header Font Size", value = headerFontSizeSp,
                valueRange = 9f..22f, steps = 12, display = { "${it.toInt()} sp" },
                onValueChange = { headerFontSizeSp = it })
            SliderField(label = "Title Font Size", value = titleFontSizeSp,
                valueRange = 8f..20f, steps = 11, display = { "${it.toInt()} sp" },
                onValueChange = { titleFontSizeSp = it })
            SliderField(label = "Body Font Size", value = bodyFontSizeSp,
                valueRange = 7f..16f, steps = 8, display = { "${it.toInt()} sp" },
                onValueChange = { bodyFontSizeSp = it })
            SliderField(label = "Label Font Size", value = labelFontSizeSp,
                valueRange = 6f..14f, steps = 7, display = { "${it.toInt()} sp" },
                onValueChange = { labelFontSizeSp = it })

            // ══════════════════════════════════════════════════════════════════
            // PRINT SECTIONS  (drag-to-reorder)
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Print Sections")
            Text(
                "Choose which sections appear in the print and their order.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val enabledCount = remember(sectionOrder, invoiceLayout) {
                val layout = invoiceLayout ?: InvoiceLayout.STANDARD
                if (sectionOrder.isBlank()) PrintSection.defaultFor(layout).size
                else sectionOrder.split(",")
                    .mapNotNull { runCatching { PrintSection.valueOf(it.trim()) }.getOrNull() }
                    .filter { it in PrintSection.defaultFor(layout) }.size
            }
            OutlinedButton(
                onClick = { onArrangeSections(templateId, (invoiceLayout ?: InvoiceLayout.STANDARD).name) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryGreen),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
            ) {
                Icon(Icons.Default.Reorder, null, Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Drag & Drop Section Order")
                Spacer(Modifier.weight(1f))
                Text(
                    "$enabledCount visible",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryGreen
                )
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Default.ChevronRight, null, Modifier.size(16.dp), tint = PrimaryGreen)
            }
            if (sectionOrder.isNotBlank()) {
                Text(
                    "✓ Custom layout saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryGreen,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // ══════════════════════════════════════════════════════════════════
            // OTHER OPTIONS
            // ══════════════════════════════════════════════════════════════════
            SectionHeader("Other Options")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = isDefault, onCheckedChange = { isDefault = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
                Spacer(Modifier.width(8.dp))
                Text("Set as default for this type")
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

// ── Reusable UI helpers ────────────────────────────────────────────────────────

@Composable
fun SectionHeader(title: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, color = PrimaryGreen)
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp), color = PrimaryGreen.copy(alpha = 0.5f))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen))
    }
}

@Composable
private fun SegmentedButtonRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            OutlinedButton(
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isSelected)
                        PrimaryGreen.copy(alpha = 0.12f)
                    else Color.Transparent,
                    contentColor = if (isSelected)
                        PrimaryGreen
                    else MaterialTheme.colorScheme.onSurface
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                Text(option, style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun SliderField(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    display: (Float) -> String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(display(value), style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium, color = PrimaryGreen)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange,
            steps = steps, modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(thumbColor = PrimaryGreen, activeTrackColor = PrimaryGreen))
    }
}

@Composable
private fun ColorField(label: String, value: String, onValueChange: (String) -> Unit) {
    val previewColor = remember(value) {
        try {
            val cleaned = value.trimStart('#')
            val argb = if (cleaned.length == 6) "FF$cleaned" else cleaned
            Color(argb.toLong(16).toInt())
        } catch (_: Exception) { Color.Gray }
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = value, onValueChange = onValueChange,
            label = { Text(label) }, modifier = Modifier.weight(1f),
            singleLine = true, placeholder = { Text("#1E88E5") },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen))
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(previewColor)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
    }
}
