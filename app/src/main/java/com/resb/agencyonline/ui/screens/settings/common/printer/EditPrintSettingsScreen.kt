package com.resb.agencyonline.ui.screens.settings.common.printer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.*
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.printer.PrintSettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPrintSettingsScreen(
    settingsId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: PrintSettingsViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    // Form fields
    var profileName by remember { mutableStateOf("New Profile") }
    var paperSize by remember { mutableStateOf(PrintPaperSize.A4) }
    var orientation by remember { mutableStateOf(Orientation.PORTRAIT) }
    var marginTop by remember { mutableStateOf("10") }
    var marginBottom by remember { mutableStateOf("10") }
    var marginLeft by remember { mutableStateOf("10") }
    var marginRight by remember { mutableStateOf("10") }
    var showHeader by remember { mutableStateOf(true) }
    var showFooter by remember { mutableStateOf(true) }
    var printerType by remember { mutableStateOf(PrinterType.STANDARD) }
    var thermalWidth by remember { mutableStateOf("80") }
    var thermalDpi by remember { mutableStateOf("203") }
    var copies by remember { mutableStateOf("1") }
    var showWatermark by remember { mutableStateOf(false) }
    var watermarkText by remember { mutableStateOf("ORIGINAL") }
    var printerName by remember { mutableStateOf("") }
    var isDefault by remember { mutableStateOf(false) }

    var paperMenuExpanded by remember { mutableStateOf(false) }
    var printerTypeMenuExpanded by remember { mutableStateOf(false) }
    var isLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(settingsId) {
        if (settingsId != 0L && !isLoaded) {
            viewModel.getById(settingsId)?.let { s ->
                profileName = s.profileName; paperSize = s.paperSize
                orientation = s.orientation; marginTop = s.marginTopMm.toInt().toString()
                marginBottom = s.marginBottomMm.toInt().toString()
                marginLeft = s.marginLeftMm.toInt().toString()
                marginRight = s.marginRightMm.toInt().toString()
                showHeader = s.showHeader; showFooter = s.showFooter
                printerType = s.printerType; thermalWidth = s.thermalPrinterWidthMm.toString()
                thermalDpi = s.thermalPrinterDpi.toString(); copies = s.defaultCopies.toString()
                showWatermark = s.showWatermark; watermarkText = s.watermarkText
                printerName = s.printerName; isDefault = s.isDefault
            }
            isLoaded = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg ->
            snackbarHostState.showSnackbar(msg)
            onSaved()
        }
    }

    val isThermal = printerType.name.contains("THERMAL")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (settingsId == 0L) "New Print Profile" else "Edit Print Profile", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = SurfaceLight) }
                },
                actions = {
                    Button(
                        onClick = {
                            if (profileName.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar("Enter a profile name") }
                                return@Button
                            }
                            viewModel.save(
                                PrintSettings(
                                    id = settingsId,
                                    profileName = profileName.trim(),
                                    paperSize = paperSize, orientation = orientation,
                                    marginTopMm = marginTop.toFloatOrNull() ?: 10f,
                                    marginBottomMm = marginBottom.toFloatOrNull() ?: 10f,
                                    marginLeftMm = marginLeft.toFloatOrNull() ?: 10f,
                                    marginRightMm = marginRight.toFloatOrNull() ?: 10f,
                                    showHeader = showHeader, showFooter = showFooter,
                                    printerType = printerType,
                                    thermalPrinterWidthMm = thermalWidth.toIntOrNull() ?: 80,
                                    thermalPrinterDpi = thermalDpi.toIntOrNull() ?: 203,
                                    defaultCopies = copies.toIntOrNull()?.coerceIn(1, 99) ?: 1,
                                    showWatermark = showWatermark, watermarkText = watermarkText,
                                    printerName = printerName, isDefault = isDefault
                                )
                            )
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
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(scrollState).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = profileName, onValueChange = { profileName = it },
                label = { Text("Profile Name *") }, 
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    focusedLabelColor = PrimaryGreen
                )
            )

            // --- Printer Type ---
            SectionHeader("Printer Type")
            ExposedDropdownMenuBox(expanded = printerTypeMenuExpanded,
                onExpandedChange = { printerTypeMenuExpanded = it }) {
                OutlinedTextField(
                    value = printerType.displayName, onValueChange = {},
                    readOnly = true, label = { Text("Printer Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(printerTypeMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                ExposedDropdownMenu(expanded = printerTypeMenuExpanded,
                    onDismissRequest = { printerTypeMenuExpanded = false }) {
                    PrinterType.values().forEach { pt ->
                        DropdownMenuItem(text = { Text(pt.displayName) },
                            onClick = { printerType = pt; printerTypeMenuExpanded = false })
                    }
                }
            }
            if (!isThermal) {
                OutlinedTextField(
                    value = printerName, onValueChange = { printerName = it },
                    label = { Text("Printer Name (leave blank for system default)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
            }

            // --- Paper & Layout ---
            SectionHeader("Paper & Layout")
            ExposedDropdownMenuBox(expanded = paperMenuExpanded,
                onExpandedChange = { paperMenuExpanded = it }) {
                OutlinedTextField(
                    value = paperSize.displayName, onValueChange = {},
                    readOnly = true, label = { Text("Paper Size") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(paperMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                ExposedDropdownMenu(expanded = paperMenuExpanded,
                    onDismissRequest = { paperMenuExpanded = false }) {
                    PrintPaperSize.values().forEach { ps ->
                        DropdownMenuItem(text = { Text(ps.displayName) },
                            onClick = { paperSize = ps; paperMenuExpanded = false })
                    }
                }
            }
            if (!isThermal) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Orientation.values().forEach { o ->
                        FilterChip(
                            selected = orientation == o, onClick = { orientation = o },
                            label = { Text(o.displayName) },
                            leadingIcon = if (orientation == o) {
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryGreen.copy(alpha = 0.1f),
                                selectedLabelColor = PrimaryGreen,
                                selectedLeadingIconColor = PrimaryGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Margins
                SectionHeader("Margins (mm)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marginTop, onValueChange = { marginTop = it },
                        label = { Text("Top") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                    OutlinedTextField(
                        value = marginBottom, onValueChange = { marginBottom = it },
                        label = { Text("Bottom") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marginLeft, onValueChange = { marginLeft = it },
                        label = { Text("Left") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                    OutlinedTextField(
                        value = marginRight, onValueChange = { marginRight = it },
                        label = { Text("Right") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                }
            }

            // --- Thermal settings ---
            if (isThermal) {
                SectionHeader("Thermal Printer Settings")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = thermalWidth, onValueChange = { thermalWidth = it },
                        label = { Text("Width (mm)") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                    OutlinedTextField(
                        value = thermalDpi, onValueChange = { thermalDpi = it },
                        label = { Text("DPI") }, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                }
                Text("Common: 58mm / 80mm width · 203 or 300 DPI",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // --- Header / Footer ---
            SectionHeader("Header & Footer")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = showHeader, onCheckedChange = { showHeader = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen)
                )
                Spacer(Modifier.width(8.dp)); Text("Show Header")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = showFooter, onCheckedChange = { showFooter = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen)
                )
                Spacer(Modifier.width(8.dp)); Text("Show Footer")
            }

            // --- Print copies / Watermark ---
            SectionHeader("Print Options")
            OutlinedTextField(
                value = copies, onValueChange = { copies = it },
                label = { Text("Default Number of Copies") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = showWatermark, onCheckedChange = { showWatermark = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen)
                )
                Spacer(Modifier.width(8.dp)); Text("Show Watermark")
            }
            if (showWatermark) {
                OutlinedTextField(
                    value = watermarkText, onValueChange = { watermarkText = it },
                    label = { Text("Watermark Text") }, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = isDefault, onCheckedChange = { isDefault = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryGreen)
                )
                Spacer(Modifier.width(8.dp)); Text("Set as default profile")
            }
            Spacer(Modifier.height(80.dp))
        }
    }
}
