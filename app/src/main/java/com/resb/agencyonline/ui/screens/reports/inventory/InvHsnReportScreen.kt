package com.resb.agencyonline.ui.screens.reports.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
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
import com.resb.agencyonline.ui.viewModel.accounts.InvHsnReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvHsnReportScreen(
    viewModel: InvHsnReportViewModel = hiltViewModel(),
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
                    title = { Text("HSN Report", color = SurfaceLight) },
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
                    is InvHsnReportViewModel.InvHsnReportUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is InvHsnReportViewModel.InvHsnReportUiState.Success -> {
                        if (state.report.isEmpty()) {
                            Text("No data found", modifier = Modifier.align(Alignment.Center))
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f).padding(8.dp)) {
                                stickyHeader {
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).background(SecondaryGreen).padding(8.dp)) {
                                        ReportHeaderCell("HSN CODE", 100.dp)
                                        ReportHeaderCell("CATEGORY", 140.dp)
                                        ReportHeaderCell("UNIT", 80.dp)
                                        ReportHeaderCell("UNIT QTY", 80.dp)
                                        ReportHeaderCell("BOX QTY", 80.dp)
                                        ReportHeaderCell("TAX %", 80.dp)
                                        ReportHeaderCell("TAXABLE VALUE", 120.dp)
                                        ReportHeaderCell("SGST", 100.dp)
                                        ReportHeaderCell("CGST", 100.dp)
                                        ReportHeaderCell("IGST", 100.dp)
                                        ReportHeaderCell("TOTAL", 120.dp)
                                    }
                                }
                                items(state.report) { item ->
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(vertical = 4.dp, horizontal = 8.dp)) {
                                        ReportTextCell(item.hsn_code, 100.dp)
                                        ReportTextCell(item.item_cat_name, 140.dp)
                                        ReportTextCell(item.unit_name, 80.dp)
                                        ReportTextCell(item.unitQty.toString(), 80.dp, textAlign = TextAlign.End)
                                        ReportTextCell(item.boxQty.toString(), 80.dp, textAlign = TextAlign.End)
                                        ReportTextCell("${item.tax_percentage}%", 80.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.taxable_value), 120.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.sgst), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.cgst), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.igst), 100.dp)
                                        ReportTextCell(CurrencySettings.formatPlain(item.total), 120.dp, FontWeight.Bold)
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "HSN Report",
                                        columns = listOf("HSN Code", "Category", "Unit", "Unit Qty", "Box Qty", "Tax %", "Taxable Value", "SGST", "CGST", "IGST", "Total"),
                                        rows = state.report.map { item ->
                                            listOf(item.hsn_code, item.item_cat_name, item.unit_name, item.unitQty.toString(), item.boxQty.toString(),
                                                item.tax_percentage.toString(), item.taxable_value.toString(), item.sgst.toString(), item.cgst.toString(),
                                                item.igst.toString(), item.total.toString())
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                    is InvHsnReportViewModel.InvHsnReportUiState.Error -> Text("Error: ${state.message}", color = Color.Red, modifier = Modifier.align(Alignment.Center))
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
