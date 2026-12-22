package com.resb.agencyonline.ui.screens.reports.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.DayAnalysisReportResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.DayAnalysisReportViewModel
import com.resb.agencyonline.util.DayAnalysisPdfExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun currency(value: Double): String {
    return NumberFormat.getNumberInstance(
        Locale("en", "IN")
    ).format(value)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayAnalysisReportScreen(
    viewModel: DayAnalysisReportViewModel = hiltViewModel(),
    drawerState: DrawerState,
    showTopBar: Boolean = true
) {
    val state by viewModel.uiState.collectAsState()
    val companyProfile by viewModel.companyProfile.collectAsState()

    var fromDate by remember { mutableStateOf(LocalDate.now()) }
    var toDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isFromDatePicker by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val displayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Day Analysis",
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
            // Screen Header

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    text = "Day Analysis",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Date Selection

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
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
                        OutlinedCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    isFromDatePicker = true
                                    showDatePicker = true
                                },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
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
                                    Text(
                                        text = "From",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = fromDate.format(displayFormatter),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        OutlinedCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    isFromDatePicker = false
                                    showDatePicker = true
                                },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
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
                                    Text(
                                        text = "To",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = toDate.format(displayFormatter),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            viewModel.loadReport(
                                fromDate.format(formatter),
                                toDate.format(formatter)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Report")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Loading

            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Error

            state.error?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = error,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            // Report Content

            state.report?.let { report ->

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    item {
                        Text(
                            text = "Report Period: ${report.period}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 1. Executive Summary

                    item {
                        ReportSection("1. Executive Summary") {
                            val s = report.executiveSummary

                            SummaryGrid(
                                listOf(
                                    "Total Sales" to s.totalSales,
                                    "Sales Bills" to s.salesBills.toDouble(),
                                    "Sales Return" to s.salesReturn,
                                    "Return Vouchers" to s.returnVouchers.toDouble(),
                                    "Net Sales" to s.netSales,
                                    "Net Bill Count" to s.netBillCount.toDouble(),
                                    "Purchase" to s.purchase,
                                    "Purchase Bills" to s.purchaseBills.toDouble(),
                                    "Receipts" to s.receipts,
                                    "Payments" to s.payments,
                                    "Cash Closing" to s.cashClosing,
                                    "UPI Closing" to s.upiClosing
                                )
                            )
                        }
                    }

                    // 2. Sales Analysis

                    item {
                        ReportSection("2. Sales Analysis") {
                            val s = report.salesAnalysis

                            AmountRow("Gross Taxable Value", s.grossTaxableValue)
                            AmountRow("CGST", s.cgst)
                            AmountRow("SGST", s.sgst)
                            AmountRow("Gross Invoice Total", s.grossInvoiceTotal)
                            AmountRow("Other Charges / Rounding", s.otherChargesOrRounding)
                            AmountRow("Total Sales", s.totalSales)
                            AmountRow("Sales Return", s.salesReturn)
                            AmountRow("Net Sales", s.netSales, true)

                            HorizontalDivider()

                            Text(
                                "Sales by Payment Mode",
                                fontWeight = FontWeight.Bold
                            )

                            s.paymentModes.forEach {
                                AmountRow(
                                    "${it.paymentMode} (${it.share}%)",
                                    it.amount
                                )
                            }
                        }
                    }

                    // 3. GST Summary

                    item {
                        ReportSection("3. Tax / GST Summary") {
                            report.gstSummary.forEach {
                                Text(
                                    "GST Slab: ${it.gstSlab}",
                                    fontWeight = FontWeight.Bold
                                )
                                AmountRow("Taxable Value", it.taxableValue)
                                AmountRow("CGST", it.cgst)
                                AmountRow("SGST", it.sgst)
                                AmountRow("Total Tax", it.totalTax)
                                HorizontalDivider()
                            }
                        }
                    }

                    // 4. Purchase Analysis

                    item {
                        ReportSection("4. Purchase & Supplier Analysis") {
                            val p = report.purchaseAnalysis

                            AmountRow("Purchase Invoices", p.purchaseInvoices.toDouble())
                            AmountRow("Purchase Value", p.purchaseValueInclTax)
                            AmountRow("Purchase Returns", p.purchaseReturns)
                            AmountRow("Net Purchase", p.netPurchase, true)
                            AmountRow("Supplier Payments Made Today", p.supplierPaymentsMadeToday)
                            AmountRow(
                                "Outstanding Supplier Balance Movement",
                                p.outstandingSupplierBalanceMovement
                            )
                        }
                    }

                    // 5. Receipts and Payments

                    item {
                        ReportSection("5. Receipt & Payment Summary") {
                            val p = report.receiptsAndPayments

                            Text("Receipts", fontWeight = FontWeight.Bold)

                            p.receipts.forEach {
                                AmountRow(it.particular, it.amount)
                            }

                            AmountRow("Total Receipts", p.totalReceipts, true)

                            HorizontalDivider()

                            Text("Payments", fontWeight = FontWeight.Bold)

                            p.payments.forEach {
                                AmountRow(it.particular, it.amount)
                            }

                            AmountRow("Total Payments", p.totalPayments, true)
                        }
                    }

                    // 6. Expense Analysis

                    item {
                        ReportSection("6. Expense Analysis") {
                            report.expenseAnalysis.forEach {
                                AmountRow(it.particular, it.amount)
                            }
                        }
                    }

                    // 7. Category Performance

                    item {
                        ReportSection("7. Item / Category Performance") {
                            report.itemCategoryPerformance.forEach {
                                Text(
                                    it.category,
                                    fontWeight = FontWeight.Bold
                                )
                                AmountRow("Quantity Sold", it.qtySold)
                                AmountRow("Sales Value", it.salesValue)
                                AmountRow("Gross Margin", it.grossMargin)
                                HorizontalDivider()
                            }
                        }
                    }

                    // 8. Cash Reconciliation

                    item {
                        ReportSection("8. Cash Drawer & Bank Reconciliation") {
                            val c = report.cashDrawerReconciliation

                            AmountRow("Opening Cash", c.openingCash)
                            AmountRow("Cash Sales", c.cashSales)
                            AmountRow(
                                "Cash Received Against Old Dues",
                                c.cashReceivedAgainstOldDues
                            )
                            AmountRow(
                                "Cash Expenses / Payouts",
                                c.cashExpensesOrPayouts
                            )
                            AmountRow(
                                "Cash Deposited to Bank",
                                c.cashDepositedToBank
                            )
                            AmountRow(
                                "Expected Closing Cash",
                                c.expectedClosingCash,
                                true
                            )
                            AmountRow(
                                "Counted Closing Cash",
                                c.countedClosingCash
                            )
                            AmountRow("Cash Variance", c.variance, true)
                        }
                    }

                    // 9. User / Counter Analysis

                    item {
                        ReportSection("9. User / Counter Analysis") {
                            report.userCounterAnalysis.forEach {
                                Text(
                                    it.userOrCounter,
                                    fontWeight = FontWeight.Bold
                                )
                                AmountRow("Bills", it.bills.toDouble())
                                AmountRow("Sales", it.sales)
                                AmountRow("Returns", it.returns)
                                AmountRow("Voids", it.voids.toDouble())
                                HorizontalDivider()
                            }
                        }
                    }

                    // 10. Stock Movement

                    item {
                        ReportSection("10. Stock Movement & Alerts") {
                            val s = report.stockMovement

                            AmountRow("Items Sold", s.itemsSold)
                            AmountRow("Purchase Inward", s.purchaseInward)
                            AmountRow("Sales Return Inward", s.salesReturnInward)
                            AmountRow("Low Stock Items", s.lowStockItems.toDouble())
                            AmountRow("Out of Stock Items", s.outOfStockItems.toDouble())
                            AmountRow("Near Expiry Batches", s.nearExpiryBatches.toDouble())
                            AmountRow("Negative Stock Items", s.negativeStockItems.toDouble())
                        }
                    }

                    // 11. Exceptions and Audit

                    item {
                        ReportSection("11. Exceptions & Audit Checks") {
                            report.exceptionsAndAudit.forEach {
                                Text(
                                    it.checkName,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Result: ${it.result}")
                                Text(
                                    "Suggested Action: ${it.suggestedAction}",
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                HorizontalDivider()
                            }
                        }
                    }

                    // 12. Day Closing Checklist

                    item {
                        ReportSection("12. Day Closing Checklist") {
                            report.dayClosingChecklist.forEach {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )

                                    Column {
                                        Text(
                                            it.task,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            it.status,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // 13. Recommended KPIs

                    item {
                        ReportSection("13. Recommended Day Analysis KPIs") {
                            val k = report.recommendedKpis

                            AmountRow("Net Sales", k.netSales)
                            AmountRow("Bill Count", k.billCount.toDouble())
                            AmountRow("Average Bill Value", k.averageBillValue)
                            AmountRow("Gross Profit", k.grossProfit)
                            AmountRow("Discount %", k.discountPercent)
                            AmountRow("Sales Return %", k.salesReturnPercent)
                            AmountRow("Receivables Collected", k.receivablesCollected)
                            AmountRow("Payables Paid", k.payablesPaid)
                            AmountRow("Expense %", k.expensePercent)
                            AmountRow("Cash Variance", k.cashVariance)
                            AmountRow("Void Count", k.voidCount.toDouble())
                            AmountRow("Low Stock Items", k.lowStockItemCount.toDouble())
                            AmountRow("Negative Stock Items", k.negativeStockItemCount.toDouble())
                        }
                    }

                    // Export Actions
                    item {
                        Spacer(Modifier.height(16.dp))
                        ExportActions(
                            report = report,
                            companyProfile = companyProfile,
                            fromDate = fromDate.format(formatter),
                            toDate = toDate.format(formatter),
                            isExporting = isExporting,
                            exportError = exportError,
                            onExportStateChange = { exporting, error ->
                                isExporting = exporting
                                exportError = error
                            }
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

@Composable
private fun ReportSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = { expanded = !expanded }
                ) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess
                        else Icons.Default.ExpandMore,
                        contentDescription = "Expand or collapse"
                    )
                }
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
private fun AmountRow(
    title: String,
    amount: Double,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold
            else FontWeight.Normal
        )

        Text(
            text = "₹${currency(amount)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold
            else FontWeight.Medium
        )
    }
}

@Composable
private fun SummaryGrid(
    items: List<Pair<String, Double>>
) {
    Column {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (label, value) ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor =
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium
                            )

                            Text(
                                "₹${currency(value)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExportActions(
    report: DayAnalysisReportResponse,
    companyProfile: com.resb.agencyonline.model.RestaurantProfile?,
    fromDate: String,
    toDate: String,
    isExporting: Boolean,
    exportError: String?,
    onExportStateChange: (Boolean, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Export Report",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            if (isExporting) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = PrimaryGreen
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Generating PDF...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                exportError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                onExportStateChange(true, null)
                                try {
                                    withContext(Dispatchers.IO) {
                                        val file = DayAnalysisPdfExport.createPdf(
                                            context = context,
                                            report = report,
                                            companyProfile = companyProfile,
                                            fromDate = fromDate,
                                            toDate = toDate
                                        )
                                        DayAnalysisPdfExport.share(context, file)
                                    }
                                    onExportStateChange(false, null)
                                } catch (e: Exception) {
                                    onExportStateChange(false, e.message ?: "Failed to export PDF")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share PDF")
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                onExportStateChange(true, null)
                                try {
                                    withContext(Dispatchers.IO) {
                                        val file = DayAnalysisPdfExport.createPdf(
                                            context = context,
                                            report = report,
                                            companyProfile = companyProfile,
                                            fromDate = fromDate,
                                            toDate = toDate
                                        )
                                        DayAnalysisPdfExport.open(context, file)
                                    }
                                    onExportStateChange(false, null)
                                } catch (e: Exception) {
                                    onExportStateChange(false, e.message ?: "Failed to open PDF")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open PDF")
                    }
                }
            }
        }
    }
}
