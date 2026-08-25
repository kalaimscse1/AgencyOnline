package com.resb.agencyonline.ui.screens.reports.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SecondaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.components.ReportExportActions
import com.resb.agencyonline.ui.viewModel.accounts.InvGstReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvGstReportScreen(
    viewModel: InvGstReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var fromDate by remember { mutableStateOf(LocalDate.now().minusDays(30)) }
    var toDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isFromDatePicker by remember { mutableStateOf(true) }
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    LaunchedEffect(fromDate, toDate) {
        viewModel.loadReport(fromDate.format(formatter), toDate.format(formatter))
    }

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = { Text("GST Report", color = SurfaceLight) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                    windowInsets = WindowInsets(0.dp)
                )
            }
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            DateRangeHeader(
                fromDate = fromDate,
                toDate = toDate,
                onFromClick = { isFromDatePicker = true; showDatePicker = true },
                onToClick = { isFromDatePicker = false; showDatePicker = true }
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is InvGstReportViewModel.InvGstReportUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is InvGstReportViewModel.InvGstReportUiState.Success -> {
                        if (state.report.isEmpty()) {
                            Text("No data found", modifier = Modifier.align(Alignment.Center))
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f).padding(8.dp)) {
                                stickyHeader {
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).background(SecondaryGreen).padding(8.dp)) {
                                        ReportHeaderCell("ITEM NAME", 180.dp)
                                        ReportHeaderCell("UNIT QTY", 80.dp)
                                        ReportHeaderCell("BOX QTY", 80.dp)
                                        ReportHeaderCell("TOTAL", 100.dp)
                                        ReportHeaderCell("TAX %", 80.dp)
                                        ReportHeaderCell("TAX AMT", 100.dp)
                                        ReportHeaderCell("SGST", 100.dp)
                                        ReportHeaderCell("CGST", 100.dp)
                                        ReportHeaderCell("IGST", 100.dp)
                                        ReportHeaderCell("GRAND TOTAL", 120.dp)
                                    }
                                }
                                items(state.report) { item ->
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(vertical = 4.dp, horizontal = 8.dp)) {
                                        ReportTextCell(item.menu_item_name, 180.dp)
                                        ReportTextCell(item.unitQty.toString(), 80.dp)
                                        ReportTextCell(item.boxQty.toString(), 80.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.total), 100.dp)
                                        ReportTextCell("${item.tax_percentage}%", 80.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.tax_amount), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.sgst), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.cgst), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.igst), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.grand_total), 120.dp, FontWeight.Bold)
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "GST Report",
                                        columns = listOf("Item", "Unit Qty", "Box Qty", "Total", "Tax %", "Tax Amount", "SGST", "CGST", "IGST", "Grand Total"),
                                        rows = state.report.map { item ->
                                            listOf(item.menu_item_name, item.unitQty.toString(), item.boxQty.toString(), item.total.toString(),
                                                item.tax_percentage.toString(), item.tax_amount.toString(), item.sgst.toString(), item.cgst.toString(),
                                                item.igst.toString(), item.grand_total.toString())
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                    is InvGstReportViewModel.InvGstReportUiState.Error -> Text("Error: ${state.message}", color = Color.Red, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerModal(
            onDismiss = { showDatePicker = false },
            onDateSelected = { date ->
                if (isFromDatePicker) fromDate = date else toDate = date
                showDatePicker = false
            }
        )
    }
}

@Composable
fun DateRangeHeader(fromDate: LocalDate, toDate: LocalDate, onFromClick: () -> Unit, onToClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("Date Range", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateCard("From", fromDate, Modifier.weight(1f), onFromClick)
                DateCard("To", toDate, Modifier.weight(1f), onToClick)
            }
        }
    }
}

@Composable
fun DateCard(label: String, date: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    OutlinedCard(modifier = modifier.clickable { onClick() }, colors = CardDefaults.outlinedCardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.DateRange, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Text(date.format(DateTimeFormatter.ofPattern("dd MMM yyyy")), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ReportHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(text, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(width))
}

@Composable
fun ReportTextCell(
    text: String?,
    width: androidx.compose.ui.unit.Dp,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null
) {
    val value = text ?: ""
    val isNumeric = value.replace(",", "").replace("₹", "").trim().toDoubleOrNull() != null
    Text(
        value,
        modifier = Modifier.width(width),
        textAlign = textAlign ?: if (isNumeric) TextAlign.End else TextAlign.Start,
        fontWeight = fontWeight
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerModal(onDismiss: () -> Unit, onDateSelected: (LocalDate) -> Unit) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    onDateSelected(java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
                }
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = datePickerState)
    }
}
