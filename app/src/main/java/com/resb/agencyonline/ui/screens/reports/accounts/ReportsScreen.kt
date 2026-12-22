package com.resb.agencyonline.ui.screens.reports.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.screens.reports.inventory.*
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Report category definitions
// ---------------------------------------------------------------------------

private enum class ReportCategory(
    val title: String,
    val icon: ImageVector,
    val tabs: List<String>
) {
    Accounts(
        title = "Accounts",
        icon = Icons.Default.AccountBalance,
        tabs = listOf("Day Book", "Ledger Report")
    ),
    Sales(
        title = "Sales",
        icon = Icons.Default.PointOfSale,
        tabs = listOf("Sales", "Daily Sales", "Itemwise", "Categorywise", "Daily Sales Return", "Daily Profit", "Staff Sales")
    ),
    GST(
        title = "GST",
        icon = Icons.Default.Receipt,
        tabs = listOf("GST", "GST B2C", "GST B2B", "HSN", "GST DOCS")
    ),
    Purchase(
        title = "Purchase",
        icon = Icons.Default.ShoppingCart,
        tabs = listOf("Purchase", "Purchase Return", "Daily Purchase", "Daily Purchase Return")
    ),
    Product(
        title = "Product",
        icon = Icons.Default.Inventory,
        // ProductReportScreen manages its own Stock/Inwards/Outwards/Details tabs
        tabs = emptyList()
    ),
    DayAnalysis(
        title = "Day Analysis",
        icon = Icons.Default.ViewDay,
        tabs = emptyList()
    )

}

// ---------------------------------------------------------------------------
// ReportsScreen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    drawerState: DrawerState,
    sessionManager: SessionManager
) {
    val isProduct = sessionManager.getInventorySetting()?.product ?: false

    val categories = remember(isProduct) {
        ReportCategory.entries.filter { it != ReportCategory.Product || isProduct }
    }

    var selectedCategory by remember { mutableStateOf(ReportCategory.Accounts) }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Reset tab index whenever the category changes
    LaunchedEffect(selectedCategory) { selectedTab = 0 }

    val reportDrawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = reportDrawerState,
        // Disable swipe so the outer app drawer still handles edge swipes
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(260.dp),
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                // Drawer header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryGreen)
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            tint = SurfaceLight,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Reports",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceLight
                        )
                        Text(
                            text = "Select a category",
                            style = MaterialTheme.typography.bodySmall,
                            color = SurfaceLight.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Category items
                categories.forEach { category ->
                    NavigationDrawerItem(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        label = {
                            Text(
                                text = category.title,
                                fontWeight = if (selectedCategory == category) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 15.sp
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = category.title
                            )
                        },
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                            selectedTab = 0
                            scope.launch { reportDrawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = PrimaryGreen.copy(alpha = 0.12f),
                            selectedIconColor = PrimaryGreen,
                            selectedTextColor = PrimaryGreen,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = selectedCategory.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = SurfaceLight
                        )
                    },
                    navigationIcon = {
                        // Opens the report-category drawer
                        IconButton(onClick = { scope.launch { reportDrawerState.open() } }) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Report Categories",
                                tint = SurfaceLight
                            )
                        }
                    },
                    actions = {
                        // Keep access to the app-level navigation drawer
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                Icons.Default.Apps,
                                contentDescription = "App Navigation",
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
                // Tab row — only shown for categories that have tabs
                val currentTabs = selectedCategory.tabs
                if (currentTabs.isNotEmpty()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab.coerceIn(0, currentTabs.size - 1),
                        containerColor = PrimaryGreen,
                        contentColor = SurfaceLight,
                        indicator = { tabPositions ->
                            val safeIndex = selectedTab.coerceIn(0, tabPositions.size - 1)
                            if (tabPositions.isNotEmpty()) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[safeIndex]),
                                    color = SurfaceLight
                                )
                            }
                        },
                        edgePadding = 16.dp
                    ) {
                        currentTabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        color = if (selectedTab == index) SurfaceLight
                                                else SurfaceLight.copy(alpha = 0.7f)
                                    )
                                }
                            )
                        }
                    }
                }

                // Content area
                ReportCategoryContent(
                    category = selectedCategory,
                    tab = selectedTab,
                    drawerState = drawerState
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Content router — maps category + tab to the correct existing composable
// ---------------------------------------------------------------------------

@Composable
private fun ReportCategoryContent(
    category: ReportCategory,
    tab: Int,
    drawerState: DrawerState
) {
    val currentTabs = category.tabs
    val safeTab = if (currentTabs.isEmpty()) 0 else tab.coerceIn(0, currentTabs.size - 1)

    when (category) {
        ReportCategory.Accounts -> when (safeTab) {
            0 -> DayBookReportScreen(drawerState = drawerState, showTopBar = false)
            1 -> DayEntryReportScreen(drawerState = drawerState, showTopBar = false)
        }

        ReportCategory.Sales -> when (safeTab) {
            0 -> SalesReportScreen(drawerState = drawerState, showTopBar = false)
            1 -> DailySalesReportScreen(drawerState = drawerState, showTopBar = false)
            2 -> ItemwiseReportScreen(drawerState = drawerState, showTopBar = false)
            3 -> CategorywiseReportScreen(drawerState = drawerState, showTopBar = false)
            4 -> DailySalesReturnReportScreen(drawerState = drawerState, showTopBar = false)
            5 -> DailyProfitReportScreen(drawerState = drawerState, showTopBar = false)
            6 -> StaffSalesReportScreen(drawerState = drawerState, showTopBar = false)
        }

        ReportCategory.GST -> when (safeTab) {
            0 -> InvGstReportScreen(drawerState = drawerState, showTopBar = false)
            1 -> InvGstB2CReportScreen(drawerState = drawerState, showTopBar = false)
            2 -> InvGstB2BReportScreen(drawerState = drawerState, showTopBar = false)
            3 -> InvHsnReportScreen(drawerState = drawerState, showTopBar = false)
            4 -> GstDocsReportScreen(drawerState = drawerState, showTopBar = false)
        }

        ReportCategory.Purchase -> when (safeTab) {
            0 -> PurchaseReportScreen(drawerState = drawerState, showTopBar = false)
            1 -> PurchaseReturnReportScreen(drawerState = drawerState, showTopBar = false)
            2 -> DailyPurchaseReportScreen(drawerState = drawerState, showTopBar = false)
            3 -> DailyPurchaseReturnReportScreen(drawerState = drawerState, showTopBar = false)
        }

        ReportCategory.Product -> {
            // ProductReportScreen manages its own Stock/Inwards/Outwards/Details tabs
            ProductReportScreen(drawerState = drawerState, showTopBar = false)
        }

        ReportCategory.DayAnalysis ->{
            DayAnalysisReportScreen(drawerState = drawerState, showTopBar = false)
        }
    }
}
