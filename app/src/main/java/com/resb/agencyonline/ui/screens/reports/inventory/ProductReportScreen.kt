package com.resb.agencyonline.ui.screens.reports.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.InvProductDetailsResponse
import com.resb.agencyonline.model.InvProductMasterResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SecondaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.accounts.ProductReportViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductReportScreen(
    viewModel: ProductReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Stock", "Inwards", "Outwards", "Details")
    val scope = rememberCoroutineScope()

    val stockState by viewModel.stockState.collectAsStateWithLifecycle()
    val inwardsState by viewModel.inwardsState.collectAsStateWithLifecycle()
    val outwardsState by viewModel.outwardsState.collectAsStateWithLifecycle()
    val detailsState by viewModel.detailsState.collectAsStateWithLifecycle()

    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    var inwardsFromDate by remember { mutableStateOf(LocalDate.now().minusDays(30)) }
    var inwardsToDate by remember { mutableStateOf(LocalDate.now()) }
    var outwardsFromDate by remember { mutableStateOf(LocalDate.now().minusDays(30)) }
    var outwardsToDate by remember { mutableStateOf(LocalDate.now()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var isFromDatePicker by remember { mutableStateOf(true) }
    var activeDatePickerTab by remember { mutableIntStateOf(1) } // 1 = inwards, 2 = outwards

    var productNoInput by remember { mutableStateOf("") }

    // Auto-load when switching tabs
    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            0 -> if (stockState is ProductReportViewModel.StockUiState.Idle) viewModel.loadProductStock()
            1 -> viewModel.loadProductInwards(inwardsFromDate.format(formatter), inwardsToDate.format(formatter))
            2 -> viewModel.loadProductOutwards(outwardsFromDate.format(formatter), outwardsToDate.format(formatter))
        }
    }

    // Reload inwards when its date range changes
    LaunchedEffect(inwardsFromDate, inwardsToDate) {
        if (selectedTab == 1) viewModel.loadProductInwards(inwardsFromDate.format(formatter), inwardsToDate.format(formatter))
    }

    // Reload outwards when its date range changes
    LaunchedEffect(outwardsFromDate, outwardsToDate) {
        if (selectedTab == 2) viewModel.loadProductOutwards(outwardsFromDate.format(formatter), outwardsToDate.format(formatter))
    }

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = { Text("Product Reports", color = SurfaceLight) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SurfaceLight)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen),
                    windowInsets = WindowInsets(0.dp)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Sub-tab row
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = PrimaryGreen.copy(alpha = 0.85f),
                contentColor = SurfaceLight,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = SurfaceLight
                    )
                },
                edgePadding = 8.dp
            ) {
                subTabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                color = if (selectedTab == index) SurfaceLight else SurfaceLight.copy(alpha = 0.7f)
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> ProductStockTab(
                    state = stockState,
                    onRetry = { viewModel.loadProductStock() }
                )
                1 -> ProductDateRangeTab(
                    title = "Inwards",
                    state = inwardsState,
                    fromDate = inwardsFromDate,
                    toDate = inwardsToDate,
                    onFromClick = { activeDatePickerTab = 1; isFromDatePicker = true; showDatePicker = true },
                    onToClick = { activeDatePickerTab = 1; isFromDatePicker = false; showDatePicker = true },
                    onRetry = { viewModel.loadProductInwards(inwardsFromDate.format(formatter), inwardsToDate.format(formatter)) }
                )
                2 -> ProductDateRangeTab(
                    title = "Outwards",
                    state = outwardsState,
                    fromDate = outwardsFromDate,
                    toDate = outwardsToDate,
                    onFromClick = { activeDatePickerTab = 2; isFromDatePicker = true; showDatePicker = true },
                    onToClick = { activeDatePickerTab = 2; isFromDatePicker = false; showDatePicker = true },
                    onRetry = { viewModel.loadProductOutwards(outwardsFromDate.format(formatter), outwardsToDate.format(formatter)) }
                )
                3 -> ProductDetailsTab(
                    state = detailsState,
                    productNoInput = productNoInput,
                    onProductNoChange = { productNoInput = it },
                    onSearch = {
                        if (productNoInput.isNotBlank()) viewModel.loadProductDetails(productNoInput.trim())
                    }
                )
            }
        }
    }

    if (showDatePicker) {
        DatePickerModal(
            onDismiss = { showDatePicker = false },
            onDateSelected = { date ->
                when (activeDatePickerTab) {
                    1 -> if (isFromDatePicker) inwardsFromDate = date else inwardsToDate = date
                    2 -> if (isFromDatePicker) outwardsFromDate = date else outwardsToDate = date
                }
                showDatePicker = false
            }
        )
    }
}

// ── Product Stock Tab ──────────────────────────────────────────────────────────

@Composable
private fun ProductStockTab(
    state: ProductReportViewModel.StockUiState,
    onRetry: () -> Unit
) {
    val scrollState = rememberScrollState()
    Box(modifier = Modifier.fillMaxSize()) {
        when (state) {
            is ProductReportViewModel.StockUiState.Idle -> Unit
            is ProductReportViewModel.StockUiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
            }
            is ProductReportViewModel.StockUiState.Error -> {
                Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Error: ${state.message}", color = Color.Red)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) {
                        Text("Retry")
                    }
                }
            }
            is ProductReportViewModel.StockUiState.Success -> {
                if (state.data.isEmpty()) {
                    Text("No product stock data found", modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        stickyHeader {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(scrollState)
                                    .background(SecondaryGreen)
                                    .padding(8.dp)
                            ) {
                                ReportHeaderCell("PRODUCT NO", 130.dp)
                                ReportHeaderCell("ITEM NAME", 170.dp)
                                ReportHeaderCell("MODEL", 110.dp)
                                ReportHeaderCell("COLOR", 90.dp)
                                ReportHeaderCell("DESCRIPTION", 160.dp)
                                ReportHeaderCell("STOCK", 90.dp)
                            }
                        }
                        items(state.data) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(scrollState)
                                    .padding(vertical = 6.dp, horizontal = 8.dp)
                            ) {
                                ReportTextCell(item.product_no, 130.dp)
                                ReportTextCell(item.menu_item_name, 170.dp)
                                ReportTextCell(item.model, 110.dp)
                                ReportTextCell(item.color, 90.dp)
                                ReportTextCell(item.description, 160.dp)
                                ReportTextCell(item.stock.toString(), 90.dp, FontWeight.Bold)
                            }
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

// ── Shared Date-Range Tab (Inwards & Outwards) ─────────────────────────────────

@Composable
private fun ProductDateRangeTab(
    title: String,
    state: ProductReportViewModel.DateRangeUiState,
    fromDate: LocalDate,
    toDate: LocalDate,
    onFromClick: () -> Unit,
    onToClick: () -> Unit,
    onRetry: () -> Unit
) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        DateRangeHeader(fromDate = fromDate, toDate = toDate, onFromClick = onFromClick, onToClick = onToClick)
        Box(modifier = Modifier.weight(1f)) {
            when (state) {
                is ProductReportViewModel.DateRangeUiState.Idle,
                is ProductReportViewModel.DateRangeUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is ProductReportViewModel.DateRangeUiState.Error -> {
                    Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Error: ${state.message}", color = Color.Red)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)) {
                            Text("Retry")
                        }
                    }
                }
                is ProductReportViewModel.DateRangeUiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            "No $title data found for the selected range",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            stickyHeader {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                        .background(SecondaryGreen)
                                        .padding(8.dp)
                                ) {
                                    ReportHeaderCell("DATE", 110.dp)
                                    ReportHeaderCell("PRODUCT NO", 130.dp)
                                    ReportHeaderCell("ITEM NAME", 160.dp)
                                    ReportHeaderCell("VOUCHER", 140.dp)
                                    ReportHeaderCell("MODEL", 100.dp)
                                    ReportHeaderCell("COLOR", 90.dp)
                                    ReportHeaderCell("DESCRIPTION", 150.dp)
                                    ReportHeaderCell("STOCK", 90.dp)
                                }
                            }
                            items(state.data) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                        .padding(vertical = 6.dp, horizontal = 8.dp)
                                ) {
                                    ReportTextCell(item.product_date, 110.dp)
                                    ReportTextCell(item.product_no, 130.dp)
                                    ReportTextCell(item.menu_item_name, 160.dp)
                                    ReportTextCell(item.purpose, 160.dp)
                                    ReportTextCell(item.model, 100.dp)
                                    ReportTextCell(item.color, 90.dp)
                                    ReportTextCell(item.description, 150.dp)
                                    ReportTextCell(item.stock.toString(), 90.dp, FontWeight.Bold)
                                }
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Product Details Tab ────────────────────────────────────────────────────────

@Composable
private fun ProductDetailsTab(
    state: ProductReportViewModel.DetailsUiState,
    productNoInput: String,
    onProductNoChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = productNoInput,
            onValueChange = onProductNoChange,
            label = { Text("Product Number") },
            placeholder = { Text("Enter product number to search") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = onSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryGreen)
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                focusedLabelColor = PrimaryGreen
            )
        )

        Box(modifier = Modifier.weight(1f)) {
            when (state) {
                is ProductReportViewModel.DetailsUiState.Idle -> {
                    Text(
                        "Enter a product number above and tap search",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.Gray
                    )
                }
                is ProductReportViewModel.DetailsUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PrimaryGreen)
                }
                is ProductReportViewModel.DetailsUiState.Error -> {
                    Text(
                        "Error: ${state.message}",
                        color = Color.Red,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is ProductReportViewModel.DetailsUiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            "No product found for this number",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            stickyHeader {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                        .background(SecondaryGreen)
                                        .padding(8.dp)
                                ) {
                                    ReportHeaderCell("DATE", 110.dp)
                                    ReportHeaderCell("LEDGER", 130.dp)
                                    ReportHeaderCell("VOUCHER", 130.dp)
                                    ReportHeaderCell("ITEM NAME", 130.dp)
                                    ReportHeaderCell("IMIE & S.NO", 160.dp)
                                    ReportHeaderCell("MODEL", 100.dp)
                                    ReportHeaderCell("COLOR", 90.dp)
                                    ReportHeaderCell("DESCRIPTION", 150.dp)
                                    ReportHeaderCell("STOCK OUT", 90.dp)
                                    ReportHeaderCell("STOCK IN", 90.dp)
                                }
                            }
                            items(state.data) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                        .padding(vertical = 6.dp, horizontal = 8.dp)
                                ) {
                                    ReportTextCell(item.product_date, 110.dp)
                                    ReportTextCell(item.ledger.ledger_name, 130.dp)
                                    ReportTextCell(item.purpose, 130.dp)
                                    ReportTextCell(item.productMaster.item.menu_item_name, 130.dp)
                                    ReportTextCell(item.productMaster.product_no, 160.dp)
                                    ReportTextCell(item.productMaster.model, 100.dp)
                                    ReportTextCell(item.productMaster.color, 90.dp)
                                    ReportTextCell(item.productMaster.description, 150.dp)
                                    ReportTextCell(item.bagout.toString(), 90.dp, FontWeight.Bold)
                                    ReportTextCell(item.bagin.toString(), 90.dp, FontWeight.Bold)
                                }
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                            }
                        }
//                        LazyColumn(
//                            modifier = Modifier
//                                .fillMaxSize()
//                                .padding(horizontal = 16.dp),
//                            verticalArrangement = Arrangement.spacedBy(10.dp),
//                            contentPadding = PaddingValues(vertical = 8.dp)
//                        ) {
//                            items(state.data) { product ->
//                                ProductDetailCard(product)
//                            }
//                        }
                    }
                }
            }
        }
    }
}

// ── Detail Card ───────────────────────────────────────────────────────────────

@Composable
private fun ProductDetailCard(product: InvProductDetailsResponse) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    product.productMaster.product_no,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = PrimaryGreen
                )
                Text(
                    if (product.is_active) "Active" else "Inactive",
                    fontSize = 12.sp,
                    color = if (product.is_active) PrimaryGreen else Color.Gray
                )
            }
            HorizontalDivider()
            ProductDetailRow("Item", product.productMaster.item.menu_item_name)
            ProductDetailRow("Category", product.productMaster.item.item_cat_name)
            ProductDetailRow("Model", product.productMaster.model)
            ProductDetailRow("Color", product.productMaster.color)
            ProductDetailRow("Description", product.productMaster.description)
        }
    }
}

@Composable
private fun ProductDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            modifier = Modifier.width(110.dp),
            color = Color.Gray,
            fontSize = 13.sp
        )
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}
