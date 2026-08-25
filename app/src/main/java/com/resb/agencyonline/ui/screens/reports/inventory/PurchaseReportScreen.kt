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
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseReportScreen(
    viewModel: PurchaseReportViewModel = hiltViewModel(),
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
                            "Purchase Report",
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
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                    windowInsets = WindowInsets(0.dp)
                )
            }
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is PurchaseReportViewModel.UiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PrimaryGreen
                    )
                }
                is PurchaseReportViewModel.UiState.Success -> {
                    if (state.purchases.isEmpty()) {
                        Text(
                            "No purchase data found",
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
                                    Text("DATE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp))
                                    Text("BILL NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(130.dp))
                                    Text("SUPPLIER", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(160.dp))
                                    Text("INVOICE NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(120.dp))
                                    Text("QTY", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text("BOX", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text("AMOUNT", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text("TAX", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text("NET AMOUNT", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(120.dp), textAlign = TextAlign.End)
                                }
                            }

                            items(state.purchases) { purchase ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                        .padding(vertical = 4.dp, horizontal = 8.dp)
                                ) {
                                    Text(purchase.purchase_date, modifier = Modifier.width(110.dp))
                                    Text(purchase.purchase_master_id, modifier = Modifier.width(130.dp))
                                    Text(purchase.ledger.ledger_name, modifier = Modifier.width(160.dp))
                                    Text(purchase.invoice_no, modifier = Modifier.width(120.dp))
                                    Text(purchase.total_qty.toString(), modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text(purchase.total_box.toString(), modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text(CurrencySettings.formatPlain(purchase.total_amount), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text(CurrencySettings.formatPlain(purchase.total_tax), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text(
                                        CurrencySettings.formatPlain(purchase.net_amount),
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
                                    title = "Purchase Report",
                                    columns = listOf( "Date","Bill No", "Supplier", "Invoice No", "Qty", "Box", "Amount", "Tax", "Net Amount"),
                                    rows = state.purchases.map { purchase ->
                                        listOf(purchase.purchase_date,purchase.purchase_master_id, purchase.ledger.ledger_name, purchase.invoice_no,
                                            purchase.total_qty.toString(), purchase.total_box.toString(), purchase.total_amount.toString(),
                                            purchase.total_tax.toString(), purchase.net_amount.toString())
                                    },
                                    restaurantProfile = companyProfile
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
                is PurchaseReportViewModel.UiState.Error -> {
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
