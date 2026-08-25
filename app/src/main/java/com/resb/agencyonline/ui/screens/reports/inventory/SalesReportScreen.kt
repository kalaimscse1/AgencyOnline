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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import com.resb.agencyonline.ui.viewModel.accounts.SalesReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesReportScreen(
    viewModel: SalesReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            "Sales Report",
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
            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is SalesReportViewModel.SalesReportUiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = PrimaryGreen
                        )
                    }

                    is SalesReportViewModel.SalesReportUiState.Success -> {
                        if (state.sales.isEmpty()) {
                            Text(
                                "No sales data found",
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {

                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(1f)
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
                                            Text(
                                                "DATE",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(120.dp)
                                            )
                                            Text(
                                                "BILL NO",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(120.dp)
                                            )
                                            Text(
                                                "LEDGER",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(180.dp)
                                            )
                                            Text(
                                                "QTY",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(80.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                "BOX QTY",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(80.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                "AMOUNT",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(100.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                "TAX",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(100.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                "NET AMOUNT",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.width(120.dp),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }

                                    items(state.sales) { sale ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(scrollState)
                                                .padding(vertical = 4.dp, horizontal = 8.dp)
                                        ) {
                                            Text(sale.sales_date, modifier = Modifier.width(120.dp))
                                            Text(
                                                sale.sales_master_id,
                                                modifier = Modifier.width(120.dp)
                                            )
                                            Text(
                                                sale.ledger.ledger_name,
                                                modifier = Modifier.width(180.dp)
                                            )
                                            Text(
                                                sale.total_qty.toString(),
                                                modifier = Modifier.width(80.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                sale.total_box.toString(),
                                                modifier = Modifier.width(80.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                CurrencySettings.formatPlain(sale.total_amount),
                                                modifier = Modifier.width(100.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                CurrencySettings.formatPlain(sale.total_tax),
                                                modifier = Modifier.width(100.dp),
                                                textAlign = TextAlign.End
                                            )
                                            Text(
                                                CurrencySettings.formatPlain(sale.net_amount),
                                                modifier = Modifier.width(120.dp),
                                                textAlign = TextAlign.End,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                    }
                                }
                                ReportExportActions(
                                    ReportExportData(
                                        title = "Sales Report",
                                        columns = listOf(
                                            "Date",
                                            "Bill No",
                                            "Ledger",
                                            "Qty",
                                            "Box Qty",
                                            "Amount",
                                            "Tax",
                                            "Net Amount"
                                        ),
                                        rows = state.sales.map { sale ->
                                            listOf(
                                                sale.sales_date,
                                                sale.sales_master_id,
                                                sale.ledger.ledger_name,
                                                sale.total_qty.toString(),
                                                sale.total_box.toString(),
                                                sale.total_amount.toString(),
                                                sale.total_tax.toString(),
                                                sale.net_amount.toString()
                                            )
                                        },
                                        restaurantProfile = companyProfile
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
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
}
