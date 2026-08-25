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
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReturnReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseReturnReportScreen(
    viewModel: PurchaseReturnReportViewModel = hiltViewModel(),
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
                            "Purchase Return Report",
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
                is PurchaseReturnReportViewModel.UiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PrimaryGreen
                    )
                }
                is PurchaseReturnReportViewModel.UiState.Success -> {
                    if (state.returns.isEmpty()) {
                        Text(
                            "No purchase return data found",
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
                                    Text("RETURN NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(130.dp))
                                    Text("SUPPLIER", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(160.dp))
                                    Text("ORIG BILL NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(130.dp))
                                    Text("DATE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp))
                                    Text("QTY", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text("BOX", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text("AMOUNT", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text("TAX", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text("NET AMOUNT", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(120.dp), textAlign = TextAlign.End)
                                }
                            }

                            items(state.returns) { ret ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                        .padding(vertical = 4.dp, horizontal = 8.dp)
                                ) {
                                    Text(ret.purchase_return_master_id, modifier = Modifier.width(130.dp))
                                    Text(ret.ledger.ledger_name, modifier = Modifier.width(160.dp))
                                    Text(ret.purchase_master.purchase_master_id, modifier = Modifier.width(130.dp))
                                    Text(ret.purchase_return_date, modifier = Modifier.width(110.dp))
                                    Text(ret.total_qty.toString(), modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text(ret.total_box.toString(), modifier = Modifier.width(70.dp), textAlign = TextAlign.End)
                                    Text(CurrencySettings.formatPlain(ret.total_amount), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text(CurrencySettings.formatPlain(ret.total_tax), modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                                    Text(
                                        CurrencySettings.formatPlain(ret.net_amount),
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
                                    title = "Purchase Return Report",
                                    columns = listOf("Return No", "Supplier", "Orig Bill No", "Date", "Qty", "Box", "Amount", "Tax", "Net Amount"),
                                    rows = state.returns.map { ret ->
                                        listOf(ret.purchase_return_master_id, ret.ledger.ledger_name, ret.purchase_master.purchase_master_id, ret.purchase_return_date,
                                            ret.total_qty.toString(), ret.total_box.toString(), ret.total_amount.toString(),
                                            ret.total_tax.toString(), ret.net_amount.toString())
                                    },
                                    restaurantProfile = companyProfile
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
                is PurchaseReturnReportViewModel.UiState.Error -> {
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
