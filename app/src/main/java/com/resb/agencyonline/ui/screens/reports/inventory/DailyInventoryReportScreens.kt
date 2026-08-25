package com.resb.agencyonline.ui.screens.reports.inventory

import androidx.compose.foundation.ScrollState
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
import com.resb.agencyonline.ui.viewModel.accounts.DailyInventoryReportType
import com.resb.agencyonline.ui.viewModel.accounts.DailyInventoryReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DailyPurchaseReportScreen(
    viewModel: DailyInventoryReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    DailyInventoryReportContent(
        title = "Daily Purchase Report",
        reportType = DailyInventoryReportType.PURCHASE,
        viewModel = viewModel,
        drawerState = drawerState,
        showTopBar = showTopBar
    )
}

@Composable
fun DailyPurchaseReturnReportScreen(
    viewModel: DailyInventoryReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    DailyInventoryReportContent(
        title = "Daily Purchase Return Report",
        reportType = DailyInventoryReportType.PURCHASE_RETURN,
        viewModel = viewModel,
        drawerState = drawerState,
        showTopBar = showTopBar
    )
}

@Composable
fun DailySalesReturnReportScreen(
    viewModel: DailyInventoryReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    DailyInventoryReportContent(
        title = "Daily Sales Return Report",
        reportType = DailyInventoryReportType.SALES_RETURN,
        viewModel = viewModel,
        drawerState = drawerState,
        showTopBar = showTopBar
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyInventoryReportContent(
    title: String,
    reportType: DailyInventoryReportType,
    viewModel: DailyInventoryReportViewModel,
    drawerState: DrawerState,
    showTopBar: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val horizontalScrollState = rememberScrollState()
    val apiDateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val displayDateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    var fromDate by remember(reportType) { mutableStateOf(LocalDate.now()) }
    var toDate by remember(reportType) { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isFromDatePicker by remember { mutableStateOf(true) }
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    LaunchedEffect(reportType, fromDate, toDate) {
        if (!fromDate.isAfter(toDate)) {
            viewModel.loadReport(
                reportType = reportType,
                fromDate = fromDate.format(apiDateFormatter),
                toDate = toDate.format(apiDateFormatter)
            )
        }
    }

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            title,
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
            DailyReportDateRangeSelector(
                fromDate = fromDate,
                toDate = toDate,
                displayDateFormatter = displayDateFormatter,
                onFromClick = {
                    isFromDatePicker = true
                    showDatePicker = true
                },
                onToClick = {
                    isFromDatePicker = false
                    showDatePicker = true
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (val state = uiState) {
                    DailyInventoryReportViewModel.UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = PrimaryGreen
                        )
                    }

                    is DailyInventoryReportViewModel.UiState.Success -> {
                        if (state.report.isEmpty()) {
                            Text(
                                "No data found",
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            val totalQty = state.report.sumOf { it.qty }
                            val totalAmount = state.report.sumOf { it.amount }

                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f).padding(8.dp)) {
                                stickyHeader {
                                    DailyInventoryReportHeader(horizontalScrollState)
                                }
                                items(state.report) { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(horizontalScrollState)
                                            .padding(vertical = 8.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            row.menu_item_name,
                                            modifier = Modifier.width(220.dp)
                                        )
                                        Text(
                                            row.qty.toString(),
                                            modifier = Modifier.width(90.dp),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(row.amount),
                                            modifier = Modifier.width(140.dp),
                                            textAlign = TextAlign.End,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(horizontalScrollState)
                                            .background(PrimaryGreen.copy(alpha = 0.1f))
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "TOTAL",
                                            modifier = Modifier.width(220.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            totalQty.toString(),
                                            modifier = Modifier.width(90.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(totalAmount),
                                            modifier = Modifier.width(140.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "${reportType.name} Report",
                                        columns = listOf("Item", "Qty", "Amount"),
                                        rows = state.report.map { row ->
                                            listOf(row.menu_item_name, row.qty.toString(), row.amount.toString())
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }

                    is DailyInventoryReportViewModel.UiState.Error -> {
                        Text(
                            "Error: ${state.message}",
                            color = Color.Red,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (if (isFromDatePicker) fromDate else toDate)
                .toEpochDay() * 24 * 60 * 60 * 1000
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val selectedDate = LocalDate.ofEpochDay(millis / (24 * 60 * 60 * 1000))
                            if (isFromDatePicker) {
                                fromDate = selectedDate
                            } else {
                                toDate = selectedDate
                            }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DailyReportDateRangeSelector(
    fromDate: LocalDate,
    toDate: LocalDate,
    displayDateFormatter: DateTimeFormatter,
    onFromClick: () -> Unit,
    onToClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Date Range",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DailyReportDateCard(
                    label = "From",
                    date = fromDate.format(displayDateFormatter),
                    onClick = onFromClick,
                    modifier = Modifier.weight(1f)
                )
                DailyReportDateCard(
                    label = "To",
                    date = toDate.format(displayDateFormatter),
                    onClick = onToClick,
                    modifier = Modifier.weight(1f)
                )
            }
            if (fromDate.isAfter(toDate)) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "From date cannot be after the To date",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun DailyReportDateCard(
    label: String,
    date: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                tint = PrimaryGreen,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Text(
                    date,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun DailyInventoryReportHeader(horizontalScrollState: ScrollState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(horizontalScrollState)
            .background(SecondaryGreen)
            .padding(8.dp)
    ) {
        Text(
            "ITEM NAME",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(220.dp)
        )
        Text(
            "QTY",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(90.dp),
            textAlign = TextAlign.End
        )
        Text(
            "AMOUNT",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(140.dp),
            textAlign = TextAlign.End
        )
    }
}