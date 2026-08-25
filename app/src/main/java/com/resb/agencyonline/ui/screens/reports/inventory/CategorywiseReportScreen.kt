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
import com.resb.agencyonline.ui.viewModel.accounts.CategorywiseReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorywiseReportScreen(
    viewModel: CategorywiseReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var fromDate by remember { mutableStateOf(LocalDate.now()) }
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
                    title = {
                        Text(
                            "Categorywise Report",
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
                    is CategorywiseReportViewModel.CategorywiseReportUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is CategorywiseReportViewModel.CategorywiseReportUiState.Success -> {
                        if (state.categories.isEmpty()) {
                            Text(
                                "No data found",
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
                                        Text("CATEGORY NAME", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(200.dp))
                                        Text("UNIT QTY", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text("BOX QTY", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text("GRAND TOTAL", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(150.dp), textAlign = TextAlign.End)
                                    }
                                }

                                items(state.categories) { category ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(scrollState)
                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                    ) {
                                        Text(category.item_cat_name, modifier = Modifier.width(200.dp))
                                        Text(category.unitQty.toString(), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text(category.boxQty.toString(), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                        Text(CurrencySettings.formatPlain(category.grand_total), modifier = Modifier.width(150.dp), textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "Categorywise Report",
                                        columns = listOf("Category", "Unit Qty", "Box Qty", "Grand Total"),
                                        rows = state.categories.map { category ->
                                            listOf(category.item_cat_name, category.unitQty.toString(), category.boxQty.toString(), category.grand_total.toString())
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                    is CategorywiseReportViewModel.CategorywiseReportUiState.Error -> {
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
        val datePickerState = rememberDatePickerState()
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
