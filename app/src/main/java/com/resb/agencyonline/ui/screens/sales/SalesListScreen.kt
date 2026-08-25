package com.resb.agencyonline.ui.screens.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SecondaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.accounts.SalesReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesListScreen(
    viewModel: SalesReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onEditClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var searchQuery by remember { mutableStateOf("") }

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
            TopAppBar(
                title = {
                    Text(
                        "Sales List",
                        style = MaterialTheme.typography.titleLarge,
                        color = SurfaceLight
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = SurfaceLight
                        )
                    }
                },
                actions = {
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

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                placeholder = { Text("Search by Bill No or Customer") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is SalesReportViewModel.SalesReportUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                    }
                    is SalesReportViewModel.SalesReportUiState.Success -> {
                        val filteredSales = state.sales.filter {
                            it.sales_master_id.contains(searchQuery, ignoreCase = true) ||
                                    it.ledger.ledger_name.contains(searchQuery, ignoreCase = true)
                        }

                        if (filteredSales.isEmpty()) {
                            Text(
                                "No sales data found",
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            ) {
                                stickyHeader {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(scrollState)
                                            .background(SecondaryGreen)
                                            .padding(8.dp)
                                    ) {
                                        Text("DATE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp))
                                        Text("BILL NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(120.dp))
                                        Text("LEDGER", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(180.dp))
                                        Text("QTY", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(80.dp))
                                        Text("AMOUNT", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp))
                                        Text("NET", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp))
                                        Text("ACTION", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(60.dp))
                                    }
                                }

                                items(filteredSales) { sale ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(scrollState)
                                            .padding(vertical = 8.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sale.sales_date, modifier = Modifier.width(110.dp), fontSize = 13.sp)
                                        Text(sale.sales_master_id, modifier = Modifier.width(120.dp), fontSize = 13.sp)
                                        Text(sale.ledger.ledger_name, modifier = Modifier.width(180.dp), fontSize = 13.sp)
                                        Text(sale.total_qty.toString(), modifier = Modifier.width(80.dp), fontSize = 13.sp)
                                        Text(CurrencySettings.formatPlain(sale.total_amount), modifier = Modifier.width(100.dp), fontSize = 13.sp)
                                        Text(CurrencySettings.formatPlain(sale.net_amount), modifier = Modifier.width(100.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        IconButton(
                                            onClick = { onEditClick(sale.sales_master_id) },
                                            modifier = Modifier.size(40.dp).width(60.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PrimaryGreen)
                                        }
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                    is SalesReportViewModel.SalesReportUiState.Error -> {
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

@Composable
private fun DateRangeHeader(fromDate: LocalDate, toDate: LocalDate, onFromClick: () -> Unit, onToClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(8.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateCard("From", fromDate, Modifier.weight(1f), onFromClick)
            DateCard("To", toDate, Modifier.weight(1f), onToClick)
        }
    }
}

@Composable
private fun DateCard(label: String, date: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    OutlinedCard(modifier = modifier.clickable { onClick() }, colors = CardDefaults.outlinedCardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.DateRange, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 9.sp, color = Color.Gray)
                Text(date.format(DateTimeFormatter.ofPattern("dd MMM yyyy")), style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerModal(onDismiss: () -> Unit, onDateSelected: (LocalDate) -> Unit) {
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
