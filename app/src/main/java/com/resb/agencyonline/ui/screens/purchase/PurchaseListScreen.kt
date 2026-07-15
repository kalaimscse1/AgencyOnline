package com.resb.agencyonline.ui.screens.purchase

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
import com.resb.agencyonline.ui.viewModel.purchase.PurchaseReportViewModel
import com.resb.agencyonline.util.CurrencySettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseListScreen(
    viewModel: PurchaseReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    onEditClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Purchase List",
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                placeholder = { Text("Search by Bill No or Supplier") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is PurchaseReportViewModel.UiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                    }
                    is PurchaseReportViewModel.UiState.Success -> {
                        val filteredPurchases = state.purchases.filter {
                            it.purchase_master_id.contains(searchQuery, ignoreCase = true) ||
                                    it.ledger.ledger_name.contains(searchQuery, ignoreCase = true) ||
                                    it.invoice_no.contains(searchQuery, ignoreCase = true)
                        }

                        if (filteredPurchases.isEmpty()) {
                            Text(
                                "No purchase data found",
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
                                        Text("ACTION", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(60.dp))
                                        Text("BILL NO", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(130.dp))
                                        Text("SUPPLIER", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(160.dp))
                                        Text("INVOICE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(120.dp))
                                        Text("DATE", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(110.dp))
                                        Text("NET AMT", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(120.dp))
                                    }
                                }

                                items(filteredPurchases) { purchase ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(scrollState)
                                            .padding(vertical = 8.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(purchase.purchase_master_id, modifier = Modifier.width(130.dp), fontSize = 13.sp)
                                        Text(purchase.ledger.ledger_name, modifier = Modifier.width(160.dp), fontSize = 13.sp)
                                        Text(purchase.invoice_no, modifier = Modifier.width(120.dp), fontSize = 13.sp)
                                        Text(purchase.purchase_date, modifier = Modifier.width(110.dp), fontSize = 13.sp)
                                        Text(CurrencySettings.formatPlain(purchase.net_amount), modifier = Modifier.width(120.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        IconButton(
                                            onClick = { onEditClick(purchase.purchase_master_id) },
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
}
