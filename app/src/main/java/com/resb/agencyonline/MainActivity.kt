package com.resb.agencyonline

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.RetrofitClient
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.screens.accounts.DayEntryModifyScreen
import com.resb.agencyonline.ui.screens.accounts.DayEntryScreen
import com.resb.agencyonline.ui.screens.reports.accounts.ReportsScreen
import com.resb.agencyonline.ui.screens.dashboard.DashboardScreen
import com.resb.agencyonline.ui.screens.login.LoginScreen
import com.resb.agencyonline.ui.screens.login.RegistrationScreen
import com.resb.agencyonline.ui.screens.masters.*
import com.resb.agencyonline.ui.screens.order.CreateReceiptScreen
import com.resb.agencyonline.ui.screens.purchase.*
import com.resb.agencyonline.ui.screens.sales.*
import com.resb.agencyonline.ui.screens.payment.CustomerPaymentScreen
import com.resb.agencyonline.ui.screens.physicalStock.PhysicalStockEditScreen
import com.resb.agencyonline.ui.screens.physicalStock.PhysicalStockScreen
import com.resb.agencyonline.ui.screens.profile.ProfileScreen
import com.resb.agencyonline.ui.screens.settings.SettingsScreen
import com.resb.agencyonline.ui.screens.settings.common.*
import com.resb.agencyonline.ui.screens.settings.common.printer.*
import com.resb.agencyonline.ui.screens.settings.inventory.*
import com.resb.agencyonline.ui.screens.splash.SplashScreen
import com.resb.agencyonline.ui.screens.stockJournal.StockJournalEditScreen
import com.resb.agencyonline.ui.screens.stockJournal.StockJournalListScreen
import com.resb.agencyonline.ui.screens.stockJournal.StockJournalScreen
import com.resb.agencyonline.ui.screens.support.SupportScreen
import com.resb.agencyonline.ui.theme.AgencyOnlineTheme
import com.resb.agencyonline.ui.theme.ErrorRed
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.theme.lightGrey
import com.resb.agencyonline.ui.viewModel.login.LoginViewModel
import com.warriortech.resb.screens.settings.ChangeCompanyScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.resb.agencyonline.util.BluetoothPrinterScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var apiService: ApiService

    var onVolumeUpPressed: (() -> Unit)? = null

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            onVolumeUpPressed?.let {
                it()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionManager = SessionManager(this)
        enableEdgeToEdge()
        setContent {
            AgencyOnlineTheme {
                val navController = rememberNavController()
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                // Dynamic login status
                var isLoggedIn by remember { mutableStateOf(sessionManager.getUserLogin()) }

                // Get the current route to conditionally disable drawer gestures and show/hide bottom bar
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                var isCollapsed by remember { mutableStateOf(false) }
                val drawerWidth by animateDpAsState(
                    targetValue = if (isCollapsed) 80.dp else 300.dp,
                    label = "drawer_width"
                )

                // Re-check login status whenever we are on relevant screens or session changes
                LaunchedEffect(currentRoute) {
                    isLoggedIn = sessionManager.getUserLogin()
                }

                val logoutAction = {
                    sessionManager.saveUserLogin(false)
                    isLoggedIn = false
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }

                val showBottomBar =
                    isLoggedIn && currentRoute?.startsWith("splash") != true && currentRoute?.startsWith("login") != true && currentRoute?.startsWith("registration") != true

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = currentRoute != "settings" && currentRoute != "splash" && currentRoute != "login",
                    drawerContent = {
                        DrawerContent(
                            isCollapsed = isCollapsed,
                            drawerWidth = drawerWidth,
                            onCollapseToggle = { isCollapsed = !isCollapsed },
                            onDestinationClicked = { route ->
                                scope.launch { drawerState.close() }
                                if (navController.currentDestination?.route != route) {
                                    if (route == "dashboard") {
                                        navController.navigate("dashboard") {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                inclusive = false
                                            }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            },
                            navController = navController,
                            scope = scope,
                            drawerState = drawerState,
                            isLoggedIn = isLoggedIn,
                            sessionManager = sessionManager,
                            onLogout = logoutAction
                        )
                    }
                ) {
                    Scaffold(
                        bottomBar = {
                            if (showBottomBar) {
                                CustomBottomNavigationBar(navController)
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.padding(paddingValues)) {
                            AppNavigation(
                                drawerState = drawerState,
                                navController = navController,
                                sessionManager = sessionManager,
                                apiService = apiService,
                                startDestination = "splash",
                                onLogout = logoutAction
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomBottomNavigationBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val density = LocalDensity.current
    val barHeight = 62.dp
    val fabSize = 60.dp
    val circleRadiusPx = with(density) { (fabSize / 2 + 6.dp).toPx() }
    val curveShape = remember(circleRadiusPx) { CurvedBottomBarShape(circleRadiusPx) }

    val navigateTo = { route: String ->
        if (navController.currentDestination?.route != route) {
            if (route == "dashboard") {
                navController.navigate("dashboard") {
                    popUpTo(navController.graph.findStartDestination().id) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
            } else {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(barHeight + 30.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(elevation = 12.dp, shape = curveShape),
            color = lightGrey,
            shape = curveShape
        ) {}

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BottomNavItemUI(
                    label = "Reports",
                    icon = Icons.Default.Assessment,
                    selected = currentDestination?.hierarchy?.any { it.route == "reports" } == true,
                    onClick = { navigateTo("reports") }
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BottomNavItemUI(
                    label = "Purchase",
                    icon = Icons.Default.ShoppingBag,
                    selected = currentDestination?.hierarchy?.any { it.route == "purchase" } == true,
                    onClick = { navigateTo("purchase") }
                )
            }

            Spacer(modifier = Modifier.width(fabSize + 16.dp))

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BottomNavItemUI(
                    label = "Settings",
                    icon = Icons.Default.Settings,
                    selected = currentDestination?.hierarchy?.any { it.route == "settings" } == true,
                    onClick = { navigateTo("settings") }
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BottomNavItemUI(
                    label = "Profile",
                    icon = Icons.Default.Person,
                    selected = currentDestination?.hierarchy?.any { it.route == "profile" } == true,
                    onClick = { navigateTo("profile") }
                )
            }
        }

        Box(
            modifier = Modifier
                .size(fabSize)
                .offset(y = (-(barHeight / 2 - 4.dp)))
                .shadow(12.dp, CircleShape)
                .background(lightGrey, CircleShape)
                .clip(CircleShape)
                .clickable { navigateTo("dashboard") },
            contentAlignment = Alignment.Center
        ) {
            BottomNavItemUI(
                label = "Home",
                icon = Icons.Default.Home,
                selected = currentDestination?.hierarchy?.any { it.route == "dashboard" } == true,
                onClick = { navigateTo("dashboard") }
            )
        }
    }
}

@Composable
fun BottomNavItemUI(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) SurfaceLight else PrimaryGreen,
            modifier = Modifier.size(24.dp)
        )
        if (label != "Home") {
            Text(
                text = label,
                color = if (selected) SurfaceLight else PrimaryGreen,
                fontSize = if (selected) 10.sp else 9.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

fun CurvedBottomBarShape(circleRadius: Float): GenericShape {
    return GenericShape { size, _ ->
        val width = size.width
        val height = size.height

        moveTo(0f, 0f)
        lineTo(width / 2 - circleRadius, 0f)

        cubicTo(
            x1 = width / 2 - circleRadius / 1.5f, y1 = 0f,
            x2 = width / 2 - circleRadius / 1.5f, y2 = height / 1.8f,
            x3 = width / 2, y3 = height / 1.8f
        )
        cubicTo(
            x1 = width / 2 + circleRadius / 1.5f, y1 = height / 1.8f,
            x2 = width / 2 + circleRadius / 1.5f, y2 = 0f,
            x3 = width / 2 + circleRadius, y3 = 0f
        )

        lineTo(width, 0f)
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }
}

enum class ExpandedMenu {
    NONE, SETTINGS, INVENTORY, MASTER, ACCOUNTSENTRY, INVENTORY_TRANSACTION
}

@Composable
fun DrawerContent(
    isCollapsed: Boolean,
    drawerWidth: Dp,
    onCollapseToggle: () -> Unit,
    onDestinationClicked: (String) -> Unit,
    navController: NavHostController,
    scope: CoroutineScope,
    drawerState: DrawerState,
    sessionManager: SessionManager,
    isLoggedIn: Boolean,
    onLogout: () -> Unit
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var expandedMenu by remember { mutableStateOf(ExpandedMenu.NONE) }
    val imageUrl = "${RetrofitClient.currentBaseUrl}logo/getLogo/${sessionManager.getCompanyCode()}"
    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = PrimaryGreen.copy(alpha = 0.15f),
        selectedIconColor = PrimaryGreen,
        selectedTextColor = PrimaryGreen,
        unselectedContainerColor = Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    val subMenuColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedContainerColor = Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    ModalDrawerSheet(
        modifier = Modifier.width(drawerWidth),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerTonalElevation = 4.dp
    ) {
        if (isLoggedIn) {
            Column(modifier = Modifier.fillMaxHeight()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = MaterialTheme.shapes.medium,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Company Logo",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentScale = ContentScale.Crop
                            )
                            if (!isCollapsed) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "${sessionManager.getUser()?.staff_name ?: ""}-${sessionManager.getUser()?.role ?: ""}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    ModernDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    NavigationDrawerItem(
                        label = { Text("Dashboard") },
                        icon = { DrawerIcon(Icons.Default.Dashboard, null, isCollapsed) },
                        selected = currentDestination?.route == "dashboard",
                        onClick = { onDestinationClicked("dashboard") },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )

                    NavigationDrawerItem(
                        label = { Text("Masters") },
                        icon = { DrawerIcon(Icons.Filled.Storage, null, isCollapsed) },
                        selected = currentDestination?.route in listOf(
                            "ledger",
                            "group",
                            "menu_settings",
                            "menu_category_settings",
                            "item_category_group_settings",
                            "menu_item_settings"
                        ),
                        onClick = {
                            expandedMenu =
                                if (expandedMenu == ExpandedMenu.MASTER) ExpandedMenu.NONE else ExpandedMenu.MASTER
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )
                    AnimatedVisibility(expandedMenu == ExpandedMenu.MASTER) {
                        Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Item") },
                                icon = { DrawerIcon(Icons.Default.Fastfood, null, isCollapsed) },
                                selected = currentDestination?.route == "menu_item_settings",
                                onClick = { onDestinationClicked("menu_item_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Item Category") },
                                icon = { DrawerIcon(Icons.Default.Category, null, isCollapsed) },
                                selected = currentDestination?.route == "menu_category_settings",
                                onClick = { onDestinationClicked("menu_category_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Item Category Group") },
                                icon = { DrawerIcon(Icons.Default.Folder, null, isCollapsed) },
                                selected = currentDestination?.route == "item_category_group_settings",
                                onClick = { onDestinationClicked("item_category_group_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Item Group") },
                                icon = {
                                    DrawerIcon(
                                        Icons.Default.RestaurantMenu,
                                        null,
                                        isCollapsed
                                    )
                                },
                                selected = currentDestination?.route == "menu_settings",
                                onClick = { onDestinationClicked("menu_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Group") },
                                icon = { DrawerIcon(Icons.Default.GroupWork, null, isCollapsed) },
                                selected = currentDestination?.route == "group",
                                onClick = { onDestinationClicked("group") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Ledger") },
                                icon = {
                                    DrawerIcon(
                                        Icons.Default.AccountBalanceWallet,
                                        null,
                                        isCollapsed
                                    )
                                },
                                selected = currentDestination?.route == "ledger",
                                onClick = { onDestinationClicked("ledger") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )

                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    NavigationDrawerItem(
                        label = { Text("Inventory Settings") },
                        icon = { DrawerIcon(Icons.Filled.Inventory, null, isCollapsed) },
                        selected = currentDestination?.route in listOf(
                            "scheme",
                            "scheme_details",
                            "inventory_setting",
                            "vehicle_setting",
                            "vehicle_group_setting",
                            "godown_setting",
                            "inv_transaction",
                            "inv_transaction_setting",
                            "debtor_setting",
                            "inv_area_group",
                            "inv_area"
                        ),
                        onClick = {
                            expandedMenu =
                                if (expandedMenu == ExpandedMenu.INVENTORY) ExpandedMenu.NONE else ExpandedMenu.INVENTORY
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )
                    AnimatedVisibility(expandedMenu == ExpandedMenu.INVENTORY) {
                        Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Inventory Setting") },
                                icon = { DrawerIcon(Icons.Default.Settings, null, isCollapsed) },
                                selected = currentDestination?.route == "inventory_setting",
                                onClick = { onDestinationClicked("inventory_setting") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Vehicles") },
                                icon = { DrawerIcon(Icons.Default.DirectionsCar, null, isCollapsed) },
                                selected = currentDestination?.route == "vehicle_setting",
                                onClick = { onDestinationClicked("vehicle_setting") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Vehicle Groups") },
                                icon = { DrawerIcon(Icons.Default.Commute, null, isCollapsed) },
                                selected = currentDestination?.route == "vehicle_group_setting",
                                onClick = { onDestinationClicked("vehicle_group_setting") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Godown Setting") },
                                icon = { DrawerIcon(Icons.Default.Store, null, isCollapsed) },
                                selected = currentDestination?.route == "godown_setting",
                                onClick = { onDestinationClicked("godown_setting") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Transactions") },
                                icon = { DrawerIcon(Icons.Default.SwapHoriz, null, isCollapsed) },
                                selected = currentDestination?.route == "inv_transaction",
                                onClick = { onDestinationClicked("inv_transaction") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Transaction Settings") },
                                icon = { DrawerIcon(Icons.Default.Tune, null, isCollapsed) },
                                selected = currentDestination?.route == "inv_transaction_setting",
                                onClick = { onDestinationClicked("inv_transaction_setting") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            if(sessionManager.getInventorySetting()?.scheme==true){
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Scheme") },
                                    icon = { DrawerIcon(Icons.Default.LocalOffer, null, isCollapsed) },
                                    selected = currentDestination?.route == "scheme",
                                    onClick = { onDestinationClicked("scheme") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Scheme Details") },
                                    icon = { DrawerIcon(Icons.AutoMirrored.Filled.List, null, isCollapsed) },
                                    selected = currentDestination?.route == "scheme_details",
                                    onClick = { onDestinationClicked("scheme_details") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Debtor Settings") },
                                    icon = { DrawerIcon(Icons.Default.Person, null, isCollapsed) },
                                    selected = currentDestination?.route == "debtor_setting",
                                    onClick = { onDestinationClicked("debtor_setting") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Area Group") },
                                    icon = { DrawerIcon(Icons.Default.Layers, null, isCollapsed) },
                                    selected = currentDestination?.route == "inv_area_group",
                                    onClick = { onDestinationClicked("inv_area_group") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Area") },
                                    icon = { DrawerIcon(Icons.Default.Place, null, isCollapsed) },
                                    selected = currentDestination?.route == "inv_area",
                                    onClick = { onDestinationClicked("inv_area") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                            }

                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if(sessionManager.getGeneralSetting()?.is_accounts ==true){
                        NavigationDrawerItem(
                            label = { if (!isCollapsed) Text("Accounts Entry") },
                            icon = {
                                DrawerIcon(
                                    Icons.Default.AccountBox,
                                    null,
                                    isCollapsed
                                )
                            },
                            selected = currentDestination?.route == "day_entry",
                            onClick = {
                                expandedMenu =
                                    if (expandedMenu == ExpandedMenu.ACCOUNTSENTRY) ExpandedMenu.NONE else ExpandedMenu.ACCOUNTSENTRY
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                            colors = drawerItemColors
                        )
                        AnimatedVisibility(expandedMenu == ExpandedMenu.ACCOUNTSENTRY) {
                            Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Day Entry") },
                                    icon = {
                                        DrawerIcon(
                                            Icons.Default.AccountCircle,
                                            null,
                                            isCollapsed
                                        )
                                    },
                                    selected = currentDestination?.route == "day_entry",
                                    onClick = { onDestinationClicked("day_entry") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }


                    NavigationDrawerItem(
                        label = { Text("Inventory Transaction") },
                        icon = { DrawerIcon(Icons.Filled.SwapHorizontalCircle, null, isCollapsed) },
                        selected = currentDestination?.route in listOf("purchase", "purchase_list", "purchase_return", "purchase_return_list", "create_receipt", "sales_list", "sales_return", "sales_return_list", "physical_stock", "stock_journal"),
                        onClick = {
                            expandedMenu =
                                if (expandedMenu == ExpandedMenu.INVENTORY_TRANSACTION) ExpandedMenu.NONE else ExpandedMenu.INVENTORY_TRANSACTION
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )
                    AnimatedVisibility(expandedMenu == ExpandedMenu.INVENTORY_TRANSACTION) {
                        Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Purchase Entry") },
                                icon = { DrawerIcon(Icons.Default.ShoppingCart, null, isCollapsed) },
                                selected = currentDestination?.route == "purchase",
                                onClick = { onDestinationClicked("purchase") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
//                            NavigationDrawerItem(
//                                label = { if (!isCollapsed) Text("Edit Purchase") },
//                                icon = { DrawerIcon(Icons.Default.EditNote, null, isCollapsed) },
//                                selected = currentDestination?.route == "purchase_list",
//                                onClick = { onDestinationClicked("purchase_list") },
//                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
//                                colors = subMenuColors
//                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Purchase Return") },
                                icon = { DrawerIcon(Icons.AutoMirrored.Filled.AssignmentReturn, null, isCollapsed) },
                                selected = currentDestination?.route == "purchase_return",
                                onClick = { onDestinationClicked("purchase_return") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
//                            NavigationDrawerItem(
//                                label = { if (!isCollapsed) Text("Edit Pur. Return") },
//                                icon = { DrawerIcon(Icons.Default.EditNote, null, isCollapsed) },
//                                selected = currentDestination?.route == "purchase_return_list",
//                                onClick = { onDestinationClicked("purchase_return_list") },
//                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
//                                colors = subMenuColors
//                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Sales Entry") },
                                icon = { DrawerIcon(Icons.Default.PointOfSale, null, isCollapsed) },
                                selected = currentDestination?.route == "create_receipt",
                                onClick = { onDestinationClicked("create_receipt") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
//                            NavigationDrawerItem(
//                                label = { if (!isCollapsed) Text("Edit Sales") },
//                                icon = { DrawerIcon(Icons.Default.EditNote, null, isCollapsed) },
//                                selected = currentDestination?.route == "sales_list",
//                                onClick = { onDestinationClicked("sales_list") },
//                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
//                                colors = subMenuColors
//                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Sales Return") },
                                icon = { DrawerIcon(Icons.AutoMirrored.Filled.Undo, null, isCollapsed) },
                                selected = currentDestination?.route == "sales_return",
                                onClick = { onDestinationClicked("sales_return") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Physical Stock") },
                                icon = { DrawerIcon(Icons.Default.Inventory, null, isCollapsed) },
                                selected = currentDestination?.route == "physical_stock",
                                onClick = { onDestinationClicked("physical_stock") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Stock Journal") },
                                icon = { DrawerIcon(Icons.Default.SwapVert, null, isCollapsed) },
                                selected = currentDestination?.route == "stock_journal",
                                onClick = { onDestinationClicked("stock_journal") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
//                            NavigationDrawerItem(
//                                label = { if (!isCollapsed) Text("Edit Sales Ret.") },
//                                icon = { DrawerIcon(Icons.Default.EditNote, null, isCollapsed) },
//                                selected = currentDestination?.route == "sales_return_list",
//                                onClick = { onDestinationClicked("sales_return_list") },
//                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
//                                colors = subMenuColors
//                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text("Support") },
                        icon = { DrawerIcon(Icons.AutoMirrored.Filled.Help, null, isCollapsed) },
                        selected = currentDestination?.route == "support",
                        onClick = { onDestinationClicked("support") },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text("Reports") },
                        icon = { DrawerIcon(Icons.Default.Assessment, null, isCollapsed) },
                        selected = currentDestination?.route == "reports",
                        onClick = { onDestinationClicked("reports") },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )

                    NavigationDrawerItem(
                        label = { if (!isCollapsed) Text("Collapse Drawer") },
                        icon = {
                            DrawerIcon(
                                if (isCollapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                "Toggle Collapse",
                                isCollapsed
                            )
                        },
                        selected = false,
                        onClick = onCollapseToggle,
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    NavigationDrawerItem(
                        label = { Text("Logout", color = ErrorRed) },
                        icon = { DrawerIcon(Icons.AutoMirrored.Filled.Logout, null, isCollapsed) },
                        selected = false,
                        onClick = onLogout,
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ModernDivider(modifier = Modifier.padding(bottom = 12.dp))
                    Text(
                        text = "Powered by AllBillGo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Miraking Software Technologies",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "© 2026 All Rights Reserved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ModernDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = thickness,
        color = color
    )
}

@SuppressLint("MissingPermission")
@Composable
fun AppNavigation(
    drawerState: DrawerState,
    navController: NavHostController,
    sessionManager: SessionManager,
    apiService: ApiService,
    startDestination: String = "splash",
    onLogout: () -> Unit
) {
    val loginViewModel: LoginViewModel = hiltViewModel()

    LaunchedEffect(Unit) {
        if (sessionManager.getUserLogin()) {
            loginViewModel.silentLoginUpdate()
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("splash") {
            SplashScreen(
                onSplashFinished = {
                    val nextRoute = if (sessionManager.getUserLogin()) "dashboard" else "login"
                    navController.navigate(nextRoute) {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onRegisterClick = {
                    navController.navigate("registration")
                },
                sessionManager = sessionManager
            )
        }
        composable("registration") {
            RegistrationScreen(
                navController = navController,
                sessionManager = sessionManager
            )
        }
        composable("dashboard") {
            DashboardScreen(
                drawerState = drawerState,
                sessionManager = sessionManager,
            ) { route ->
                navController.navigate(route)
            }
        }
        composable("profile") {
            ProfileScreen(
                sessionManager = sessionManager,
                apiService = apiService,
                onLogout = onLogout
            )
        }
        composable("reports") {
            ReportsScreen(drawerState = drawerState,
                sessionManager = sessionManager)
        }
        composable("settings") {
            SettingsScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController,
                sessionManager = sessionManager
            )
        }

        composable("form_settings") {
            FormSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager
            )
        }

        composable("configuration_setting") {
            ConfigurationSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager
            )
        }

        composable("form_settings_manager") {
            TblSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager
            )
        }

        composable("customer_setting") {
            CustomerSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("customer_group_setting") {
            CustomerGroupSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager
            )
        }
        composable("emp_id_setting") {
            EmpIdSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager
            )
        }
        composable("staff_setting") {
            StaffSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("role_setting") {
            RoleSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("printer_setting") {
            PrinterSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("tax_setting") {
            TaxSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("restaurant_profile_setting") {
            RestaurantProfileScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                apiService = apiService,
                sessionManager = sessionManager
            )
        }

        composable("general_settings") {
            GeneralSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("voucher_setting") {
            VoucherSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("counter_setting") {
            CounterSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("unit_setting") {
            UnitSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("day_entry") {
            DayEntryScreen(
                drawerState = drawerState,
                navController = navController
            )
        }

        composable("modify_day_entry/{entry_no}") { backStackEntry ->
            val entryNo = backStackEntry.arguments?.getString("entry_no") ?: ""
            DayEntryModifyScreen(
                drawerState = drawerState,
                navController = navController,
                entryNo = entryNo.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
            )
        }

        composable("kitchen_category_setting") {
            KitchenCategorySettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("voucher_type_setting") {
            VoucherTypeSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("change_password") {
            ChangePasswordScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("change_company") {
            ChangeCompanyScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                sessionManager = sessionManager
            )
        }

        composable("reset_data") {
            ResetScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                sessionManager = sessionManager
            )
        }
        composable("create_receipt") {
            CreateReceiptScreen(
                drawerState = drawerState,
                onBack = {
                    navController.popBackStack()
                },
                sessionManager = sessionManager,
                navController = navController
            )
        }
        composable("customer_payment") {
            CustomerPaymentScreen(
                drawerState = drawerState,
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("ledger") {
            LedgerScreen(drawerState = drawerState)
        }
        composable("group") {
            GroupScreen(drawerState = drawerState)
        }
        composable("menu_settings") {
            MenuSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("menu_category_settings") {
            MenuCategorySettingsScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("item_category_group_settings") {
            ItemCategoryGroupScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("menu_item_settings") {
            MenuItemSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                sessionManager = sessionManager,
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("inventory_setting") {
            InventorySettingScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("vehicle_setting") {
            VehicleSettingsScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("vehicle_group_setting") {
            VehicleGroupSettingsScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("godown_setting") {
            GodownScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("inv_transaction") {
            InvTransactionScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("inv_transaction_setting") {
            InvTransactionSettingsScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("scheme") {
            SchemeScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("scheme_details") {
            SchemeDetailsScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("debtor_setting") {
            DebtorScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("inv_area_group") {
            InvAreaGroupScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("inv_area") {
            InvAreaScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState
            )
        }
        composable("physical_stock") {
            PhysicalStockScreen(
                drawerState = drawerState,
                navController = navController,
                onBack = { navController.popBackStack() }
            )
        }
        composable("stock_journal") {
            StockJournalScreen(
                drawerState = drawerState,
                navController = navController,
                onBack = { navController.popBackStack() }
            )
        }
        composable("stock_journal_list") {
            StockJournalListScreen(
                drawerState = drawerState,
                onEditClick = { billNo ->
                    navController.navigate("stock_journal_edit/$billNo")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "stock_journal_edit/{billNo}",
            arguments = listOf(navArgument("billNo") { type = NavType.StringType })
        ) { backStackEntry ->
            val billNo = backStackEntry.arguments?.getString("billNo") ?: ""
            StockJournalEditScreen(
                billNo = billNo,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "physical_stock_edit/{billNo}",
            arguments = listOf(navArgument("billNo") { type = NavType.StringType })
        ) { backStackEntry ->
            val billNo = backStackEntry.arguments?.getString("billNo") ?: ""
            PhysicalStockEditScreen(
                billNo = billNo,
                onBack = { navController.popBackStack() }
            )
        }
        composable("support"){
            SupportScreen(
                drawerState = drawerState,
                onBackPressed = { navController.popBackStack() },
            )
        }
        composable("purchase") {
            PurchaseScreen(
                drawerState = drawerState,
                onBack = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("purchase_list") {
            PurchaseListScreen(
                drawerState = drawerState,
                onEditClick = { id -> 
                    val encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8.toString())
                    navController.navigate("purchase_edit/$encodedId") 
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("purchase_return") {
            PurchaseReturnScreen(
                drawerState = drawerState,
                onBack = { navController.popBackStack() },
                navController = navController
            )
        }

        composable("purchase_return_list") {
            PurchaseReturnListScreen(
                drawerState = drawerState,
                onEditClick = { id -> 
                    val encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8.toString())
                    navController.navigate("purchase_return_edit/$encodedId") 
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "purchase_edit/{purchaseMasterId}",
            arguments = listOf(navArgument("purchaseMasterId") { type = NavType.StringType })
        ) { backStackEntry ->
            val purchaseMasterId = URLDecoder.decode(backStackEntry.arguments?.getString("purchaseMasterId") ?: "", StandardCharsets.UTF_8.toString())
            PurchaseEditScreen(
                purchaseMasterId = purchaseMasterId,
                drawerState = drawerState,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "purchase_return_edit/{returnMasterId}",
            arguments = listOf(navArgument("returnMasterId") { type = NavType.StringType })
        ) { backStackEntry ->
            val returnMasterId = URLDecoder.decode(backStackEntry.arguments?.getString("returnMasterId") ?: "", StandardCharsets.UTF_8.toString())
            PurchaseReturnEditScreen(
                returnMasterId = returnMasterId,
                drawerState = drawerState,
                onBack = { navController.popBackStack() }
            )
        }
        composable("sales_list") {
            SalesListScreen(
                drawerState = drawerState,
                onEditClick = { id -> 
                    val encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8.toString())
                    navController.navigate("sales_edit/$encodedId") 
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("sales_return") {
            SalesReturnScreen(
                drawerState = drawerState,
                onBack = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("sales_return_list") {
            SalesReturnListScreen(
                drawerState = drawerState,
                onEditClick = { id -> 
                    val encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8.toString())
                    navController.navigate("sales_return_edit/$encodedId") 
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "sales_edit/{salesMasterId}",
            arguments = listOf(navArgument("salesMasterId") { type = NavType.StringType })
        ) { backStackEntry ->
            val salesMasterId = URLDecoder.decode(backStackEntry.arguments?.getString("salesMasterId") ?: "", StandardCharsets.UTF_8.toString())
            SalesEditScreen(
                salesMasterId = salesMasterId,
                drawerState = drawerState,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "sales_return_edit/{returnMasterId}",
            arguments = listOf(navArgument("returnMasterId") { type = NavType.StringType })
        ) { backStackEntry ->
            val returnMasterId = URLDecoder.decode(backStackEntry.arguments?.getString("returnMasterId") ?: "", StandardCharsets.UTF_8.toString())
            SalesReturnEditScreen(
                returnMasterId = returnMasterId,
                drawerState = drawerState,
                onBack = { navController.popBackStack() }
            )
        }

        composable("print_settings") {
            PrintSettingsScreen(
                onCreateNew = { navController.navigate("edit_print_settings/0") },
                onEdit = { id -> navController.navigate("edit_print_settings/$id") },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "edit_print_settings/{settingsId}",
            arguments = listOf(navArgument("settingsId") { type = NavType.LongType })
        ) { backStackEntry ->
            val settingsId = backStackEntry.arguments?.getLong("settingsId") ?: 0L
            EditPrintSettingsScreen(
                settingsId = settingsId,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable("template_screen") {
            TemplateListScreen(
                onCreateNew = { typeName -> navController.navigate("create_template/0/${typeName.ifBlank { "SALES_INVOICE" }}") },
                onEditTemplate = { id -> navController.navigate("create_template/$id/EDIT") },
                onPreviewTemplate = { id -> navController.navigate("printPreview/$id") },
                onBack = { navController.popBackStack() }
            )
        }
        
        composable("printPreview/{templateId}", arguments = listOf(navArgument("templateId") { type = NavType.LongType })){ backStackEntry ->
            val templateId = backStackEntry.arguments?.getLong("templateId") ?: 0L
            PrintPreviewScreen(
                templateId = templateId,
                onBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = "printPrintPreview/{templateId}/{layoutName}",
            arguments = listOf(
                navArgument("templateId") { type = NavType.LongType },
                navArgument("layoutName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getLong("templateId") ?: 0L
            val layoutName = backStackEntry.arguments?.getString("layoutName") ?: ""
            SectionOrderEditorScreen(
                templateId = templateId,
                onBack = { navController.popBackStack() },
                layoutName = layoutName,
            )
        }

        composable("bluetooth") {

            BluetoothPrinterScreen(
                sessionManager = sessionManager,
                navController = navController
            )
        }


        composable(
            route = "create_template/{templateId}/{templateType}",
            arguments = listOf(
                navArgument("templateId") { type = NavType.LongType },
                navArgument("templateType") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getLong("templateId") ?: 0L
            val templateType = backStackEntry.arguments?.getString("templateType") ?: ""
            CreateTemplateScreen(
                templateId = templateId,
                templateTypeName = templateType,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                onArrangeSections = { id, layout ->
                    navController.navigate("printPrintPreview/$id/$layout")
                }
            )
        }
    }
}

@Composable
fun DrawerIcon(icon: ImageVector, contentDescription: String?, isCollapsed: Boolean) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier.size(if (isCollapsed) 50.dp else 24.dp)
    )
}