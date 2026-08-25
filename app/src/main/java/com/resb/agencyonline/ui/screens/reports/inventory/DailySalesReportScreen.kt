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
import com.resb.agencyonline.ui.viewModel.accounts.DailySalesReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySalesReportScreen(
    viewModel: DailySalesReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val horizontalScrollState = rememberScrollState()
    val apiDateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val displayDateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    var fromDate by remember { mutableStateOf(LocalDate.now()) }
    var toDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isFromDatePicker by remember { mutableStateOf(true) }

    LaunchedEffect(fromDate, toDate) {
        if (!fromDate.isAfter(toDate)) {
            viewModel.loadReport(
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
                            "Daily Sales Report",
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
            DateRangeSelector(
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
                    DailySalesReportViewModel.UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = PrimaryGreen
                        )
                    }

                    is DailySalesReportViewModel.UiState.Success -> {
                        if (state.sales.isEmpty()) {
                            Text(
                                "No sales data found",
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            val totalQty = state.sales.sumOf { it.qty }
                            val totalAmount = state.sales.sumOf { it.amount }
                            val totalDiscount = state.sales.sumOf { it.discount }
                            val totalTax = state.sales.sumOf { it.tax }
                            val grandTotal = state.sales.sumOf { it.total }

                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(modifier = Modifier.fillMaxSize().weight(1f).padding(8.dp)) {
                                stickyHeader {
                                    DailySalesHeader(horizontalScrollState)
                                }
                                items(state.sales) { sale ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(horizontalScrollState)
                                            .padding(vertical = 8.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            sale.menu_item_name,
                                            modifier = Modifier.width(190.dp)
                                        )
                                        Text(
                                            sale.qty.toString(),
                                            modifier = Modifier.width(80.dp)
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(sale.amount),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(sale.discount),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(sale.tax),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(sale.total),
                                            modifier = Modifier.width(120.dp),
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
                                            modifier = Modifier.width(190.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            totalQty.toString(),
                                            modifier = Modifier.width(80.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(totalAmount),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(totalDiscount),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(totalTax),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            CurrencySettings.formatPlain(grandTotal),
                                            modifier = Modifier.width(120.dp),
                                            textAlign = TextAlign.End,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "Daily Sales Report",
                                        columns = listOf("Item", "Qty", "Amount", "Discount", "Tax", "Total"),
                                        rows = state.sales.map { sale ->
                                            listOf(sale.menu_item_name, sale.qty.toString(), sale.amount.toString(), sale.discount.toString(), sale.tax.toString(), sale.total.toString())
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }

                    is DailySalesReportViewModel.UiState.Error -> {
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
private fun DateRangeSelector(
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
                DateSelectorCard(
                    label = "From",
                    date = fromDate.format(displayDateFormatter),
                    onClick = onFromClick,
                    modifier = Modifier.weight(1f)
                )
                DateSelectorCard(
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
private fun DateSelectorCard(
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
private fun DailySalesHeader(horizontalScrollState: androidx.compose.foundation.ScrollState) {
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
            modifier = Modifier.width(190.dp)
        )
        Text(
            "QTY",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(80.dp), textAlign = TextAlign.End
        )
        Text(
            "AMOUNT",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(120.dp), textAlign = TextAlign.End
        )
        Text(
            "DISCOUNT",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(120.dp), textAlign = TextAlign.End
        )
        Text(
            "TAX",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(120.dp), textAlign = TextAlign.End
        )
        Text(
            "TOTAL",
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.width(120.dp), textAlign = TextAlign.End
        )
    }
}