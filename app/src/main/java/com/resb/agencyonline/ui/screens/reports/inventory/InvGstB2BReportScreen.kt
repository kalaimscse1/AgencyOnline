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
import com.resb.agencyonline.ui.viewModel.accounts.InvGstB2BReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvGstB2BReportScreen(
    viewModel: InvGstB2BReportViewModel = hiltViewModel(),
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
                    title = { Text("GST B2B Report", color = SurfaceLight) },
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
            // Reusing Date Selection UI style
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Date Range", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedCard(
                            modifier = Modifier.weight(1f).clickable { isFromDatePicker = true; showDatePicker = true },
                            colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DateRange, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("From", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    Text(fromDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        OutlinedCard(
                            modifier = Modifier.weight(1f).clickable { isFromDatePicker = false; showDatePicker = true },
                            colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DateRange, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("To", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    Text(toDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is InvGstB2BReportViewModel.InvGstB2BReportUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is InvGstB2BReportViewModel.InvGstB2BReportUiState.Success -> {
                        if (state.report.isEmpty()) {
                            Text("No data found", modifier = Modifier.align(Alignment.Center))
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f).padding(8.dp)) {
                                stickyHeader {
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).background(SecondaryGreen).padding(8.dp)) {
                                        Text("DATE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp))
                                        Text("CUSTOMER", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(180.dp))
                                        Text("GST NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(130.dp))
                                        Text("INV NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp))
                                        Text("INV VALUE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp))
                                        Text("TAXABLE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp), textAlign = TextAlign.End)
                                        Text("SGST", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text("CGST", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text("IGST", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    }
                                }
                                items(state.report) { item ->
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(vertical = 4.dp, horizontal = 8.dp)) {
                                        Text(item.invoice_date, modifier = Modifier.width(100.dp))
                                        Text(item.customer_name, modifier = Modifier.width(180.dp))
                                        Text(item.gst_no, modifier = Modifier.width(130.dp))
                                        Text(item.invoice_number, modifier = Modifier.width(110.dp))
                                        Text(CurrencySettings.formatPlain(item.invoice_value), modifier = Modifier.width(110.dp))
                                        Text(CurrencySettings.formatPlain(item.taxable_value), modifier = Modifier.width(110.dp), textAlign = TextAlign.End)
                                        Text(CurrencySettings.formatPlain(item.sgst), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text(CurrencySettings.formatPlain(item.cgst), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text(CurrencySettings.formatPlain(item.igst), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "GST B2B Report",
                                        columns = listOf("Customer", "GST No", "Invoice No", "Date", "Invoice Value", "Taxable", "SGST", "CGST", "IGST"),
                                        rows = state.report.map { item ->
                                            listOf(item.customer_name, item.gst_no, item.invoice_number, item.invoice_date, item.invoice_value.toString(),
                                                item.taxable_value.toString(), item.sgst.toString(), item.cgst.toString(), item.igst.toString())
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                    is InvGstB2BReportViewModel.InvGstB2BReportUiState.Error -> Text("Error: ${state.message}", color = Color.Red, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val selectedDate = LocalDate.ofEpochDay(millis / (24 * 60 * 60 * 1000))
                        if (isFromDatePicker) fromDate = selectedDate else toDate = selectedDate
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = datePickerState) }
    }
}
