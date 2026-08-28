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
import com.resb.agencyonline.ui.viewModel.accounts.StaffSalesReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffSalesReportScreen(
    viewModel: StaffSalesReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    var fromDate by remember { mutableStateOf(LocalDate.now()) }
    var toDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isFromDatePicker by remember { mutableStateOf(true) }
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    LaunchedEffect(fromDate, toDate) {
        viewModel.loadReport(fromDate.format(formatter), toDate.format(formatter))
    }

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            "Staff Sales Report",
                            style = MaterialTheme.typography.titleLarge,
                            color = SurfaceLight
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Menu",
                                tint = SurfaceLight
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = PrimaryGreen
                    ),
                    windowInsets = WindowInsets(0.dp)
                )
            }
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            DateRangeHeader(
                fromDate = fromDate,
                toDate = toDate,
                onFromClick = { isFromDatePicker = true; showDatePicker = true },
                onToClick = { isFromDatePicker = false; showDatePicker = true }
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is StaffSalesReportViewModel.StaffSalesReportUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is StaffSalesReportViewModel.StaffSalesReportUiState.Success -> {
                        if (state.report.isEmpty()) {
                            Text(
                                "No staff sales data found",
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f).padding(8.dp)) {
                                    stickyHeader {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(scrollState)
                                                .background(SecondaryGreen)
                                                .padding(8.dp)
                                        ) {
                                            ReportHeaderCell("STAFF NAME", 160.dp)
                                            ReportHeaderCell("NOS", 60.dp)
                                            ReportHeaderCell("AMOUNT", 100.dp)
                                            ReportHeaderCell("DISCOUNT", 100.dp)
                                            ReportHeaderCell("TAX", 100.dp)
                                            ReportHeaderCell("TOTAL", 100.dp)
                                            ReportHeaderCell("RETURN", 100.dp)
                                            ReportHeaderCell("NET AMOUNT", 120.dp)
                                        }
                                    }

                                    items(state.report) { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(scrollState)
                                                .padding(vertical = 4.dp, horizontal = 8.dp)
                                        ) {
                                            ReportTextCell(row.staff_name, 160.dp)
                                            ReportTextCell(row.nos.toString(), 60.dp)
                                            ReportTextCell(CurrencySettings.formatPlain(row.amount), 100.dp)
                                            ReportTextCell(CurrencySettings.formatPlain(row.discount), 100.dp)
                                            ReportTextCell(CurrencySettings.formatPlain(row.tax_amount), 100.dp)
                                            ReportTextCell(CurrencySettings.formatPlain(row.total), 100.dp)
                                            ReportTextCell(CurrencySettings.formatPlain(row.sales_return), 100.dp)
                                            ReportTextCell(CurrencySettings.formatPlain(row.net_amount), 120.dp, FontWeight.Bold)
                                        }
                                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                    }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "Staff Sales Report",
                                        columns = listOf("Staff Name", "Nos", "Amount", "Discount", "Tax", "Return", "Net Amount"),
                                        rows = state.report.map { row ->
                                            listOf(
                                                row.staff_name,
                                                row.nos.toString(),
                                                row.amount.toString(),
                                                row.discount.toString(),
                                                row.tax_amount.toString(),
                                                row.sales_return.toString(),
                                                row.net_amount.toString()
                                            )
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                    is StaffSalesReportViewModel.StaffSalesReportUiState.Error -> {
                        Text(
                            "Error: ${state.message}",
                            color = Color.Red,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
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
