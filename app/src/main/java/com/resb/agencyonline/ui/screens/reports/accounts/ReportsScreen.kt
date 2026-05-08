package com.resb.agencyonline.ui.screens.reports.accounts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.resb.agencyonline.ui.screens.reports.inventory.CategorywiseReportScreen
import com.resb.agencyonline.ui.screens.reports.inventory.ItemwiseReportScreen
import com.resb.agencyonline.ui.screens.reports.inventory.SalesReportScreen
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    drawerState: DrawerState
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Day Book", "Ledger Report", "Sales Report", "Itemwise Report", "Categorywise Report")
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Reports",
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
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = SurfaceLight
                    )
                },
                edgePadding = 16.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                color = if (selectedTab == index) SurfaceLight else SurfaceLight.copy(alpha = 0.7f)
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> DayBookReportScreen(drawerState = drawerState, showTopBar = false)
                1 -> DayEntryReportScreen(drawerState = drawerState, showTopBar = false)
                2 -> SalesReportScreen(drawerState = drawerState, showTopBar = false)
                3 -> ItemwiseReportScreen(drawerState = drawerState, showTopBar = false)
                4 -> CategorywiseReportScreen(drawerState = drawerState, showTopBar = false)
            }
        }
    }
}
