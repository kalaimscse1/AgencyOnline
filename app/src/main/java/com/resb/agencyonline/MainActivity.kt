package com.resb.agencyonline

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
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
import com.resb.agencyonline.model.GeneralSettings
import com.resb.agencyonline.model.InventorySettings
import com.resb.agencyonline.model.TblBranchResponse
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.RetrofitClient
import com.resb.agencyonline.network.SessionManager
import retrofit2.Response
import com.resb.agencyonline.ui.screens.accounts.DayEntryModifyScreen
import com.resb.agencyonline.ui.screens.accounts.DayEntryScreen
import com.resb.agencyonline.ui.screens.reports.accounts.ReportsScreen
import com.resb.agencyonline.ui.screens.dashboard.DashboardScreen
import com.resb.agencyonline.ui.screens.login.LoginScreen
import com.resb.agencyonline.ui.screens.login.RegistrationScreen
import com.resb.agencyonline.ui.screens.masters.*
import com.resb.agencyonline.ui.screens.masters.ItemCategoryGroupAddEditScreen
import com.resb.agencyonline.ui.screens.masters.LedgerAddEditScreen
import com.resb.agencyonline.ui.screens.order.CreateReceiptScreen
import com.resb.agencyonline.ui.screens.purchase.*
import com.resb.agencyonline.ui.screens.sales.*
import com.resb.agencyonline.ui.screens.payment.CustomerPaymentScreen
import com.resb.agencyonline.ui.screens.physicalStock.PhysicalStockEditScreen
import com.resb.agencyonline.ui.screens.physicalStock.PhysicalStockScreen
import com.resb.agencyonline.ui.screens.profile.ProfileScreen
import com.resb.agencyonline.ui.screens.settings.SettingsScreen
import com.resb.agencyonline.ui.screens.settings.common.StaffAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.GeneralSettingsAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.VoucherAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.FormSettingsAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.ConfigurationSettingsAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.TblSettingsAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.PrinterAddEditScreen
import com.resb.agencyonline.ui.screens.settings.common.*
import com.resb.agencyonline.ui.screens.settings.common.printer.*
import com.resb.agencyonline.ui.screens.settings.inventory.*
import com.resb.agencyonline.ui.screens.settings.inventory.DebtorAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.GodownAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.InvAreaGroupAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.InvAreaAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.InvTransactionAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.SchemeDetailsAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.SchemeAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.VehicleGroupAddEditScreen
import com.resb.agencyonline.ui.screens.settings.inventory.VehicleAddEditScreen
import com.resb.agencyonline.ui.screens.support.SupportScreen
import com.resb.agencyonline.ui.screens.stockJournal.StockJournalEditScreen
import com.resb.agencyonline.ui.screens.stockJournal.StockJournalListScreen
import com.resb.agencyonline.ui.screens.stockJournal.StockJournalScreen
import com.resb.agencyonline.ui.screens.splash.SplashScreen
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

    @SuppressLint("ConfigurationScreenWidthHeight")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionManager = SessionManager(this)

        enableEdgeToEdge()
        setContent {
            AgencyOnlineTheme {
                val navController = rememberNavController()

                // Dynamic login status - reactive to session changes
                var isLoggedIn by remember { mutableStateOf(sessionManager.getUserLogin()) }

                // Get the current route to conditionally disable drawer gestures and show/hide bottom bar
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val drawerState = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val context = LocalContext.current
                val configuration = LocalConfiguration.current
                val screenWidth = configuration.screenWidthDp
                val screenHeight = configuration.screenHeightDp
                val isLargeScreen = screenWidth >= 600
                val isTablet = screenWidth >= 600 && screenHeight >= 960
                val isLandscape = screenWidth > screenHeight
                val isCollapsed = remember { mutableStateOf(false) }

                val drawerWidth = when {
                    isTablet -> if (isCollapsed.value) 80.dp else 320.dp
                    isLargeScreen -> if (isCollapsed.value) 72.dp else 280.dp
                    isLandscape -> if (isCollapsed.value) 72.dp else (screenWidth * 0.6f).dp.coerceAtMost(
                        300.dp
                    )

                    else -> if (isCollapsed.value) 72.dp else (screenWidth * 0.8f).dp.coerceAtMost(
                        300.dp
                    )
                }
                val animatedDrawerWidth by animateDpAsState(
                    targetValue = drawerWidth,
                    label = "drawerWidth"
                )

                // Reactive login state - observe session changes directly
                // This ensures isLoggedIn updates immediately after login/logout without relying on route changes
                LaunchedEffect(Unit) {
                    val snapshot = snapshotFlow { sessionManager.getUserLogin() }
                    snapshot.collect { loginState ->
                        isLoggedIn = loginState
                    }
                }

                val showBottomBar =
                    isLoggedIn && currentRoute?.startsWith("splash") != true && currentRoute?.startsWith(
                        "login"
                    ) != true && currentRoute?.startsWith("registration") != true

                // Determine if drawer should be shown based on current route
                val showDrawer = currentRoute != null && currentRoute !in listOf(
                    "login",
                    "splash",
                    "registration"
                )

                val drawerContent = @Composable {
                    DrawerContent(
                        isCollapsed = isCollapsed.value,
                        drawerWidth = animatedDrawerWidth,
                        onCollapseToggle = { isCollapsed.value = !isCollapsed.value },
                        onDestinationClicked = { route ->
                            scope.launch { drawerState.close() }
                            if (route == "logout") {
                                scope.launch {
                                    val sharedPref =
                                        context.getSharedPreferences("user_prefs", MODE_PRIVATE)
                                    sessionManager.saveUserLogin(false)
                                    sharedPref.edit { clear() }
                                    Toast.makeText(
                                        context,
                                        "Logged out successfully",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            } else {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        },
                        navController = navController,
                        sessionManager = sessionManager,
                        apiService = apiService
                    )
                }
                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            CustomBottomNavigationBar(navController, sessionManager)
                        }
                    }
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        if (showDrawer) {
                            ModalNavigationDrawer(
                                drawerState = drawerState,
                                drawerContent = drawerContent,
                                gesturesEnabled = true,
                            ) {
                                AppNavigation(
                                    drawerState,
                                    navController,
                                    sessionManager,
                                    apiService = apiService,
                                    onDestinationClicked = { route ->
                                        scope.launch { drawerState.close() }
                                        if (route == "logout") {
                                            scope.launch {
                                                val sharedPref =
                                                    context.getSharedPreferences(
                                                        "user_prefs",
                                                        MODE_PRIVATE
                                                    )
                                                sessionManager.saveUserLogin(false)
                                                sharedPref.edit { clear() }
                                                Toast.makeText(
                                                    context,
                                                    "Logged out successfully",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                navController.navigate("login") {
                                                    popUpTo(0) { inclusive = true }
                                                    launchSingleTop = true
                                                }
                                            }
                                        } else {
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    inclusive = false
                                                }
                                                launchSingleTop = true
                                            }
                                        }

                                    }
                                )
                            }
                        } else {
                            AppNavigation(
                                drawerState,
                                navController,
                                sessionManager,
                                apiService,
                                onDestinationClicked = { route ->
                                    scope.launch { drawerState.close() }
                                    if (route == "logout") {
                                        scope.launch {
                                            val sharedPref =
                                                context.getSharedPreferences(
                                                    "user_prefs",
                                                    MODE_PRIVATE
                                                )
                                            sessionManager.saveUserLogin(false)
                                            sharedPref.edit { clear() }
                                            Toast.makeText(
                                                context,
                                                "Logged out successfully",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            navController.navigate("login") {
                                                popUpTo(0) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    } else {
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                inclusive = false
                                            }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun CustomBottomNavigationBar(navController: NavHostController, sessionManager: SessionManager) {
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
    NONE, ACCOUNTSMASTER,INVENTORYMASTER,OTHERS, INVENTORY, MASTER, ACCOUNTSENTRY, INVENTORY_TRANSACTION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawerContent(
    isCollapsed: Boolean,
    drawerWidth: Dp,
    onCollapseToggle: () -> Unit,
    onDestinationClicked: (String) -> Unit,
    navController: NavHostController,
    sessionManager: SessionManager,
    apiService: ApiService
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var expandedMenu by remember { mutableStateOf(ExpandedMenu.NONE) }
    val imageUrl = "${RetrofitClient.currentBaseUrl}logo/getLogo/${sessionManager.getCompanyCode()}"
    val companyName = sessionManager.getRestaurantProfile()?.company_name ?: "AgencyOnline"
    var mastersExpanded by remember { mutableStateOf(false) }
    var transactonExpanded by remember { mutableStateOf(false) }

    // Branch switcher state (Admin only)
    var branches by remember { mutableStateOf<List<TblBranchResponse>>(emptyList()) }
    var branchDropdownExpanded by remember { mutableStateOf(false) }
    var selectedBranchCode by remember { mutableStateOf(sessionManager.getCompanyCode() ?: "") }
    var masterCompanyCode by remember {
        mutableStateOf(
            sessionManager.getCompanyMasterCode() ?: ""
        )
    }
    var mainCompanyName by remember {
        mutableStateOf(
            sessionManager.getMainCompanyName() ?: companyName
        )
    }

    LaunchedEffect(Unit) {
        val user = sessionManager.getUser()
        val role = user?.role ?: ""
        if (role.equals("Admin", ignoreCase = true) || role.equals(
                "RESBADMIN",
                ignoreCase = true
            )
        ) {
            // Persist the original master code and company name once so branch switches don't lose them
            if (masterCompanyCode.isEmpty()) {
                val masterCode = sessionManager.getCompanyCode() ?: ""
                masterCompanyCode = masterCode
                sessionManager.saveCompanyMasterCode(masterCode)
            }
            if (mainCompanyName == companyName && sessionManager.getMainCompanyName() == null) {
                mainCompanyName = sessionManager.getRestaurantProfile()?.company_name ?: companyName
                sessionManager.saveMainCompanyName(mainCompanyName)
            }

            // Fetch branches
            try {
                val response = apiService.getBranches(masterCompanyCode, "KTS-COMPANY_MASTER")
                if (response.isSuccessful) {
                    branches = response.body() ?: emptyList()
                }
            } catch (_: Exception) {
            }
        }
    }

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
                                Text(companyName, fontWeight = FontWeight.Bold)
                                Text(
                                    "${sessionManager.getUser()?.staff_name ?: ""}-${sessionManager.getUser()?.role ?: ""}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Branch switcher: visible only for Admin/RESBADMIN when drawer is expanded and branches loaded
                val userRole = sessionManager.getUser()?.role ?: ""
                val isAdmin = userRole.equals("Admin", ignoreCase = true) || userRole.equals(
                    "RESBADMIN",
                    ignoreCase = true
                )

                if (isAdmin && !isCollapsed && branches.isNotEmpty()) {
                    val displayBranches = buildList {
                        add(Pair(masterCompanyCode, mainCompanyName))
                        branches.forEach { branch ->
                            if (branch.branch_code != masterCompanyCode) {
                                add(Pair(branch.branch_code, branch.company_name))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    ExposedDropdownMenuBox(
                        expanded = branchDropdownExpanded,
                        onExpandedChange = { branchDropdownExpanded = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        val displayName = displayBranches
                            .find { it.first == selectedBranchCode }?.second ?: mainCompanyName
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Branch") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchDropdownExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = branchDropdownExpanded,
                            onDismissRequest = { branchDropdownExpanded = false }
                        ) {
                            displayBranches.forEach { (code, name) ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        branchDropdownExpanded = false
                                        if (code != selectedBranchCode) {
                                            selectedBranchCode = code
                                            sessionManager.saveCompanyCode(code)
                                            // Navigate to lko to refresh data for new branch
                                            onDestinationClicked("dashboard")
                                        }
                                    },
                                    leadingIcon = if (code == selectedBranchCode) {
                                        {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = PrimaryGreen
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                ModernDivider()
                Spacer(modifier = Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { if (!isCollapsed) Text("Dashboard") },
                    icon = { DrawerIcon(Icons.Default.Dashboard, null, isCollapsed) },
                    selected = currentDestination?.route == "dashboard",
                    onClick = { onDestinationClicked("dashboard") },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = drawerItemColors
                )

                // Masters section
                NavigationDrawerItem(
                    label = {
                        if (!isCollapsed) Text("Masters")
                    },
                    icon = {
                        DrawerIcon(Icons.Default.Storage, null, isCollapsed)
                    },
                    badge = {
                        if (!isCollapsed) {
                            Icon(
                                imageVector = if (mastersExpanded)
                                    Icons.Default.ExpandLess
                                else
                                    Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    },
                    selected = false,
                    onClick = {
                        mastersExpanded = !mastersExpanded
                    },
                    modifier = Modifier.padding(
                        NavigationDrawerItemDefaults.ItemPadding
                    ),
                    colors = drawerItemColors
                )
                AnimatedVisibility(visible = mastersExpanded) {
                    Column(
                        modifier = Modifier.padding(
                            start = if (!isCollapsed) 16.dp else 0.dp
                        )
                    ) {
                        NavigationDrawerItem(
                            label = { if (!isCollapsed) Text("Accounts") },
                            icon = { DrawerIcon(Icons.Filled.AccountBalance, null, isCollapsed) },
                            selected = currentDestination?.route in listOf(
                                "ledger",
                                "group"
                            ),
                            onClick = {
                                expandedMenu =
                                    if (expandedMenu == ExpandedMenu.ACCOUNTSMASTER) ExpandedMenu.NONE else ExpandedMenu.ACCOUNTSMASTER
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                            colors = drawerItemColors
                        )
                        AnimatedVisibility(expandedMenu == ExpandedMenu.ACCOUNTSMASTER) {
                            Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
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
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Group") },
                                    icon = { DrawerIcon(Icons.Default.GroupWork, null, isCollapsed) },
                                    selected = currentDestination?.route == "group",
                                    onClick = { onDestinationClicked("group") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )

                            }
                        }
                        NavigationDrawerItem(
                            label = { if (!isCollapsed) Text("Inventory") },
                            icon = { DrawerIcon(Icons.Filled.Inventory2, null, isCollapsed) },
                            selected = currentDestination?.route in listOf(
                                "menu_settings",
                                "menu_category_settings",
                                "item_category_group_settings",
                                "menu_item_settings"
                            ),
                            onClick = {
                                expandedMenu =
                                    if (expandedMenu == ExpandedMenu.INVENTORYMASTER) ExpandedMenu.NONE else ExpandedMenu.INVENTORYMASTER
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                            colors = drawerItemColors
                        )
                        AnimatedVisibility(expandedMenu == ExpandedMenu.INVENTORYMASTER) {
                            Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Item") },
                                    icon = { DrawerIcon(Icons.Default.Factory, null, isCollapsed) },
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
                                            Icons.Default.GridView,
                                            null,
                                            isCollapsed
                                        )
                                    },
                                    selected = currentDestination?.route == "menu_settings",
                                    onClick = { onDestinationClicked("menu_settings") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                            }
                        }
                        NavigationDrawerItem(
                            label = { if (!isCollapsed) Text("Other") },
                            icon = { DrawerIcon(Icons.Filled.TrackChanges, null, isCollapsed) },
                            selected = currentDestination?.route in listOf(
                                "unit_setting",
                                "staff_setting",
                                "tax_setting",
                                "customer_setting",
                                "customer_group_setting",
                                "scheme",
                                "scheme_details",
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
                                    if (expandedMenu == ExpandedMenu.OTHERS) ExpandedMenu.NONE else ExpandedMenu.OTHERS
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                            colors = drawerItemColors
                        )
                        AnimatedVisibility(expandedMenu == ExpandedMenu.OTHERS) {
                            Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {

                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Unit") },
                                    icon = { DrawerIcon(Icons.Default.Scale, null, isCollapsed) },
                                    selected = currentDestination?.route == "unit_setting",
                                    onClick = { onDestinationClicked("unit_setting") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Staff") },
                                    icon = { DrawerIcon(Icons.Default.Person, null, isCollapsed) },
                                    selected = currentDestination?.route == "staff_setting",
                                    onClick = { onDestinationClicked("staff_setting") },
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
                                    label = { if (!isCollapsed) Text("Tax") },
                                    icon = { DrawerIcon(Icons.Default.Calculate, null, isCollapsed) },
                                    selected = currentDestination?.route == "tax_setting",
                                    onClick = { onDestinationClicked("tax_setting") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Customer") },
                                    icon = { DrawerIcon(Icons.Default.Person, null, isCollapsed) },
                                    selected = currentDestination?.route == "customer_setting",
                                    onClick = { onDestinationClicked("customer_setting") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Customer Group") },
                                    icon = { DrawerIcon(Icons.Default.Group, null, isCollapsed) },
                                    selected = currentDestination?.route == "customer_group_setting",
                                    onClick = { onDestinationClicked("customer_group_setting") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                val inventorySetting = sessionManager.getInventorySetting()
                                if (inventorySetting?.scheme == true) {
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
                                        icon = {
                                            DrawerIcon(
                                                Icons.Default.ListAlt,
                                                null,
                                                isCollapsed
                                            )
                                        },
                                        selected = currentDestination?.route == "scheme_details",
                                        onClick = { onDestinationClicked("scheme_details") },
                                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                        colors = subMenuColors
                                    )
                                    NavigationDrawerItem(
                                        label = { if (!isCollapsed) Text("Debtor Settings") },
                                        icon = {
                                            DrawerIcon(
                                                Icons.Default.AccountBalance,
                                                null,
                                                isCollapsed
                                            )
                                        },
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
                                if (inventorySetting?.vehicle == true) {
                                    NavigationDrawerItem(
                                        label = { if (!isCollapsed) Text("Vehicles") },
                                        icon = {
                                            DrawerIcon(
                                                Icons.Default.DirectionsCar,
                                                null,
                                                isCollapsed
                                            )
                                        },
                                        selected = currentDestination?.route == "vehicle_setting",
                                        onClick = { onDestinationClicked("vehicle_setting") },
                                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                        colors = subMenuColors
                                    )
                                    NavigationDrawerItem(
                                        label = { if (!isCollapsed) Text("Vehicle Groups") },
                                        icon = {
                                            DrawerIcon(
                                                Icons.Default.DirectionsBus,
                                                null,
                                                isCollapsed
                                            )
                                        },
                                        selected = currentDestination?.route == "vehicle_group_setting",
                                        onClick = { onDestinationClicked("vehicle_group_setting") },
                                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                        colors = subMenuColors
                                    )
                                }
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

                            }
                        }
                    }
                }
                // Accounts Entry section (conditional)
                NavigationDrawerItem(
                    label = {
                        if (!isCollapsed) Text("Transaction")
                    },
                    icon = {
                        DrawerIcon(Icons.Default.SwapHorizontalCircle, null, isCollapsed)
                    },
                    badge = {
                        if (!isCollapsed) {
                            Icon(
                                imageVector = if (transactonExpanded)
                                    Icons.Default.ExpandLess
                                else
                                    Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    },
                    selected = false,
                    onClick = {
                        transactonExpanded = !transactonExpanded
                    },
                    modifier = Modifier.padding(
                        NavigationDrawerItemDefaults.ItemPadding
                    ),
                    colors = drawerItemColors
                )
                AnimatedVisibility(visible = transactonExpanded) {
                    Column(
                        modifier = Modifier.padding(
                            start = if (!isCollapsed) 16.dp else 0.dp
                        )
                    ) {
                        val generalSetting = sessionManager.getGeneralSetting()
                        if (generalSetting?.is_accounts == true) {
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Accounts") },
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
                                                Icons.Default.EventNote,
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
                        }

                        // Inventory Transaction section
                        NavigationDrawerItem(
                            label = { if (!isCollapsed) Text("Inventory") },
                            icon = { DrawerIcon(Icons.Filled.SwapHorizontalCircle, null, isCollapsed) },
                            selected = currentDestination?.route in listOf(
                                "purchase",
                                "purchase_list",
                                "purchase_return",
                                "purchase_return_list",
                                "create_receipt",
                                "sales_list",
                                "sales_return",
                                "sales_return_list",
                                "physical_stock",
                                "stock_journal"
                            ),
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
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Purchase Return") },
                                    icon = {
                                        DrawerIcon(
                                            Icons.AutoMirrored.Filled.AssignmentReturn,
                                            null,
                                            isCollapsed
                                        )
                                    },
                                    selected = currentDestination?.route == "purchase_return",
                                    onClick = { onDestinationClicked("purchase_return") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Sales Entry") },
                                    icon = { DrawerIcon(Icons.Default.PointOfSale, null, isCollapsed) },
                                    selected = currentDestination?.route == "create_receipt",
                                    onClick = { onDestinationClicked("create_receipt") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Sales Return") },
                                    icon = {
                                        DrawerIcon(
                                            Icons.Default.Restore,
                                            null,
                                            isCollapsed
                                        )
                                    },
                                    selected = currentDestination?.route == "sales_return",
                                    onClick = { onDestinationClicked("sales_return") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Physical Stock") },
                                    icon = { DrawerIcon(Icons.Default.FactCheck, null, isCollapsed) },
                                    selected = currentDestination?.route == "physical_stock",
                                    onClick = { onDestinationClicked("physical_stock") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                                NavigationDrawerItem(
                                    label = { if (!isCollapsed) Text("Stock Journal") },
                                    icon = { DrawerIcon(Icons.Default.SyncAlt, null, isCollapsed) },
                                    selected = currentDestination?.route == "stock_journal",
                                    onClick = { onDestinationClicked("stock_journal") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = subMenuColors
                                )
                            }
                        }
                    }
                }


                // Inventory Settings section

                NavigationDrawerItem(
                    label = { if (!isCollapsed) Text("Inventory Setting") },
                    icon = { DrawerIcon(Icons.Default.ManageAccounts, null, isCollapsed) },
                    selected = currentDestination?.route == "inventory_setting",
                    onClick = { onDestinationClicked("inventory_setting") },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = drawerItemColors
                )


                Spacer(modifier = Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { if (!isCollapsed) Text("Reports") },
                    icon = { DrawerIcon(Icons.Default.Assessment, null, isCollapsed) },
                    selected = currentDestination?.route == "reports",
                    onClick = { onDestinationClicked("reports") },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = drawerItemColors
                )

                NavigationDrawerItem(
                    label = { if (!isCollapsed) Text("Support") },
                    icon = { DrawerIcon(Icons.AutoMirrored.Filled.Help, null, isCollapsed) },
                    selected = currentDestination?.route == "support",
                    onClick = { onDestinationClicked("support") },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = drawerItemColors
                )

                Spacer(modifier = Modifier.height(8.dp))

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
            }

            ModernDivider()

            // Logout button at bottom
            NavigationDrawerItem(
                label = { if (!isCollapsed) Text("Logout", color = ErrorRed) },
                icon = { DrawerIcon(Icons.AutoMirrored.Filled.Logout, null, isCollapsed) },
                selected = false,
                onClick = { onDestinationClicked("logout") },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
            )

            // Copyright section at the bottom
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

// Branch response model for branch switcher
data class BranchResponse(
    val branch_code: String,
    val company_name: String
)

@SuppressLint("MissingPermission")
@Composable
fun AppNavigation(
    drawerState: DrawerState,
    navController: NavHostController,
    sessionManager: SessionManager,
    apiService: ApiService,
    startDestination: String = "splash",
    onDestinationClicked: (String) -> Unit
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
                    // Role-based routing after splash
                    val nextRoute = if (sessionManager.getUserLogin()) {
                        val role = sessionManager.getUser()?.role ?: ""
                        when (role) {
                            "Admin", "RESBADMIN" -> "dashboard"
                            "Staff" -> "dashboard" // Staff also goes to dashboard
                            else -> "dashboard"
                        }
                    } else {
                        "login"
                    }
                    navController.navigate(nextRoute) {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    // Role-based navigation after successful login
                    val role = sessionManager.getUser()?.role ?: ""
                    val nextRoute = when (role) {
                        "Admin", "RESBADMIN" -> "dashboard"
                        "Staff" -> "dashboard"
                        else -> "dashboard"
                    }
                    navController.navigate(nextRoute) {
                        popUpTo("login") { inclusive = true }
                        popUpTo("splash") { inclusive = true }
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
                onLogout = {
                    onDestinationClicked("logout")
                }
            )
        }
        composable("reports") {
            ReportsScreen(
                drawerState = drawerState,
                sessionManager = sessionManager
            )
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
                navController = navController
            )
        }
        composable("form_settings_add_edit") {
            FormSettingsAddEditScreen(navController = navController)
        }
        composable(
            route = "form_settings_add_edit/{formName}/{settingId}",
            arguments = listOf(
                navArgument("formName") { type = NavType.StringType; defaultValue = "" },
                navArgument("settingId") { type = NavType.LongType; defaultValue = "0" }
            )
        ) { backStackEntry ->
            val formName = backStackEntry.arguments?.getString("formName") ?: ""
            val settingId = backStackEntry.arguments?.getLong("settingId") ?: 0L
            FormSettingsAddEditScreen(navController = navController, formName = formName, settingId = settingId)
        }

        composable("configuration_setting") {
            ConfigurationSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("configuration_add_edit") {
            ConfigurationSettingsAddEditScreen(navController = navController)
        }
        composable(
            route = "configuration_add_edit/{configId}",
            arguments = listOf(navArgument("configId") { type = NavType.LongType; defaultValue = "0" })
        ) { backStackEntry ->
            val configId = backStackEntry.arguments?.getLong("configId") ?: 0L
            ConfigurationSettingsAddEditScreen(navController = navController, configId = configId)
        }

        composable("form_settings_manager") {
            TblSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("tbl_settings_add_edit") {
            TblSettingsAddEditScreen(navController = navController)
        }
        composable(
            route = "tbl_settings_add_edit/{settingsId}",
            arguments = listOf(navArgument("settingsId") { type = NavType.LongType; defaultValue = "0" })
        ) { backStackEntry ->
            val settingsId = backStackEntry.arguments?.getLong("settingsId") ?: 0L
            TblSettingsAddEditScreen(navController = navController, settingsId = settingsId)
        }

        composable("customer_setting") {
            CustomerSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                drawerState = drawerState
            )
        }
        composable("customer_add_edit") {
            CustomerAddEditScreen(navController = navController)
        }
        composable(
            route = "customer_add_edit/{customerId}",
            arguments = listOf(navArgument("customerId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val customerId = backStackEntry.arguments?.getString("customerId") ?: ""
            CustomerAddEditScreen(navController = navController, customerId = customerId)
        }
        composable("customer_group_setting") {
            CustomerGroupSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                drawerState = drawerState
            )
        }
        composable("emp_id_setting") {
            EmpIdSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("staff_setting") {
            StaffSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                drawerState = drawerState
            )
        }
        composable("staff_add_edit") {
            StaffAddEditScreen(navController = navController)
        }
        composable(
            route = "staff_add_edit/{staffId}",
            arguments = listOf(navArgument("staffId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val staffId = backStackEntry.arguments?.getString("staffId") ?: ""
            StaffAddEditScreen(navController = navController, staffId = staffId)
        }
        composable("role_setting") {
            RoleSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("role_add_edit") {
            RoleAddEditScreen(navController = navController)
        }
        composable(
            route = "role_add_edit/{roleId}",
            arguments = listOf(navArgument("roleId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val roleId = backStackEntry.arguments?.getString("roleId") ?: ""
            RoleAddEditScreen(navController = navController, roleId = roleId)
        }

        composable("printer_setting") {
            PrinterSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("printer_add_edit") {
            PrinterAddEditScreen(navController = navController)
        }
        composable(
            route = "printer_add_edit/{printerId}",
            arguments = listOf(navArgument("printerId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val printerId = backStackEntry.arguments?.getString("printerId") ?: ""
            PrinterAddEditScreen(navController = navController, printerId = printerId)
        }

        composable("tax_setting") {
            TaxSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                drawerState = drawerState
            )
        }
        composable("tax_add_edit") {
            TaxAddEditScreen(navController = navController)
        }
        composable(
            route = "tax_add_edit/{taxId}",
            arguments = listOf(navArgument("taxId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val taxId = backStackEntry.arguments?.getString("taxId") ?: ""
            TaxAddEditScreen(navController = navController, taxId = taxId)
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
        composable("general_settings_add_edit") {
            GeneralSettingsAddEditScreen(navController = navController)
        }
        composable(
            route = "general_settings_add_edit/{settingId}",
            arguments = listOf(navArgument("settingId") { type = NavType.IntType; defaultValue = "0" })
        ) { backStackEntry ->
            val settingId = backStackEntry.arguments?.getInt("settingId") ?: 0
            GeneralSettingsAddEditScreen(navController = navController, settingId = settingId)
        }

        composable("voucher_setting") {
            VoucherSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("voucher_add_edit") {
            VoucherAddEditScreen(navController = navController)
        }
        composable(
            route = "voucher_add_edit/{voucherId}",
            arguments = listOf(navArgument("voucherId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val voucherId = backStackEntry.arguments?.getString("voucherId") ?: ""
            VoucherAddEditScreen(navController = navController, voucherId = voucherId)
        }

        composable("counter_setting") {
            CounterSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("counter_add_edit") {
            CounterAddEditScreen(
                navController = navController
            )
        }
        composable(
            route = "counter_add_edit/{counterId}",
            arguments = listOf(navArgument("counterId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val counterId = backStackEntry.arguments?.getString("counterId") ?: ""
            CounterAddEditScreen(
                navController = navController,
                counterId = counterId
            )
        }

        composable("unit_setting") {
            UnitSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController,
                drawerState = drawerState
            )
        }
        composable("unit_add_edit") {
            UnitAddEditScreen(navController = navController)
        }
        composable(
            route = "unit_add_edit/{unitId}",
            arguments = listOf(navArgument("unitId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val unitId = backStackEntry.arguments?.getString("unitId") ?: ""
            UnitAddEditScreen(navController = navController, unitId = unitId)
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
        composable("kitchen_category_add_edit") {
            KitchenCategoryAddEditScreen(navController = navController)
        }
        composable(
            route = "kitchen_category_add_edit/{categoryId}",
            arguments = listOf(navArgument("categoryId") { type = NavType.LongType; defaultValue = "0" })
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: 0L
            KitchenCategoryAddEditScreen(navController = navController, categoryId = categoryId)
        }

        composable("voucher_type_setting") {
            VoucherTypeSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                navController = navController
            )
        }
        composable("voucher_type_add_edit") {
            VoucherTypeAddEditScreen(navController = navController)
        }
        composable(
            route = "voucher_type_add_edit/{voucherTypeId}",
            arguments = listOf(navArgument("voucherTypeId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val voucherTypeId = backStackEntry.arguments?.getString("voucherTypeId") ?: ""
            VoucherTypeAddEditScreen(navController = navController, voucherTypeId = voucherTypeId)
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
            LedgerScreen(drawerState = drawerState, navController = navController)
        }
        composable("ledger_add_edit") {
            LedgerAddEditScreen(navController = navController)
        }
        composable(
            route = "ledger_add_edit/{ledgerId}",
            arguments = listOf(navArgument("ledgerId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val ledgerId = backStackEntry.arguments?.getString("ledgerId") ?: ""
            LedgerAddEditScreen(navController = navController, ledgerId = ledgerId)
        }
        composable("group") {
            GroupScreen(drawerState = drawerState, navController = navController)
        }
        composable("group_add_edit") {
            GroupAddEditScreen(navController = navController)
        }
        composable(
            route = "group_add_edit/{groupId}",
            arguments = listOf(navArgument("groupId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            GroupAddEditScreen(navController = navController, groupId = groupId)
        }
        composable("menu_settings") {
            MenuSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("menu_add_edit") {
            MenuAddEditScreen(navController = navController)
        }
        composable(
            route = "menu_add_edit/{menuId}",
            arguments = listOf(navArgument("menuId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val menuId = backStackEntry.arguments?.getString("menuId") ?: ""
            MenuAddEditScreen(navController = navController, menuId = menuId)
        }
        composable("menu_category_settings") {
            MenuCategorySettingsScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("menu_category_add_edit") {
            MenuCategoryAddEditScreen(navController = navController)
        }
        composable(
            route = "menu_category_add_edit/{categoryId}",
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
            MenuCategoryAddEditScreen(navController = navController, categoryId = categoryId)
        }
        composable("item_category_group_settings") {
            ItemCategoryGroupScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("item_category_group_add_edit") {
            ItemCategoryGroupAddEditScreen(navController = navController)
        }
        composable("item_category_group_add_edit/") {
            ItemCategoryGroupAddEditScreen(navController = navController)
        }
        composable(
            route = "item_category_group_add_edit/{groupId}",
            arguments = listOf(navArgument("groupId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            ItemCategoryGroupAddEditScreen(
                navController = navController,
                groupId = groupId
            )
        }
        composable("menu_item_settings") {
            MenuItemSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("menu_item_add_edit") {
            MenuItemAddEditScreen(navController = navController)
        }
        composable(
            route = "menu_item_add_edit/{menuItemId}",
            arguments = listOf(navArgument("menuItemId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val menuItemId = backStackEntry.arguments?.getString("menuItemId") ?: ""
            MenuItemAddEditScreen(navController = navController, menuItemId = menuItemId)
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
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("vehicle_group_setting") {
            VehicleGroupSettingsScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("godown_setting") {
            GodownScreen(
                onBack = { navController.popBackStack() },
                apiService = apiService,
                sessionManager = sessionManager,
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("inv_transaction") {
            InvTransactionScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("inv_transaction_setting") {
            InvTransactionSettingsScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState
            )
        }
        composable("scheme") {
            SchemeScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("scheme_details") {
            SchemeDetailsScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState
            )
        }
        composable("debtor_setting") {
            DebtorScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("inv_area_group") {
            InvAreaGroupScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("inv_area") {
            InvAreaScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("area_setting") {
            InvAreaScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("table_setting") {
            InvAreaScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("debtor_add_edit") {
            DebtorAddEditScreen(navController = navController)
        }
        composable(
            route = "debtor_add_edit/{debtorId}",
            arguments = listOf(navArgument("debtorId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val debtorId = backStackEntry.arguments?.getString("debtorId") ?: ""
            DebtorAddEditScreen(navController = navController, debtorId = debtorId)
        }
        composable("godown_add_edit") {
            GodownAddEditScreen(navController = navController, apiService = apiService, sessionManager = sessionManager)
        }
        composable(
            route = "godown_add_edit/{godownId}",
            arguments = listOf(navArgument("godownId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val godownId = backStackEntry.arguments?.getString("godownId") ?: ""
            GodownAddEditScreen(navController = navController, apiService = apiService, sessionManager = sessionManager, godownId = godownId)
        }
        composable("inv_area_group_add_edit") {
            InvAreaGroupAddEditScreen(navController = navController)
        }
        composable(
            route = "inv_area_group_add_edit/{groupId}",
            arguments = listOf(navArgument("groupId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            InvAreaGroupAddEditScreen(navController = navController, groupId = groupId)
        }
        composable("inv_area_add_edit") {
            InvAreaAddEditScreen(navController = navController)
        }
        composable(
            route = "inv_area_add_edit/{areaId}",
            arguments = listOf(navArgument("areaId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val areaId = backStackEntry.arguments?.getString("areaId") ?: ""
            InvAreaAddEditScreen(navController = navController, areaId = areaId)
        }
        composable("inv_transaction_add_edit") {
            InvTransactionAddEditScreen(navController = navController)
        }
        composable(
            route = "inv_transaction_add_edit/{transactionId}",
            arguments = listOf(navArgument("transactionId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getString("transactionId") ?: ""
            InvTransactionAddEditScreen(navController = navController, transactionId = transactionId)
        }
        composable("scheme_add_edit") {
            SchemeAddEditScreen(navController = navController)
        }
        composable(
            route = "scheme_add_edit/{schemeId}",
            arguments = listOf(navArgument("schemeId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val schemeId = backStackEntry.arguments?.getString("schemeId") ?: ""
            SchemeAddEditScreen(navController = navController, schemeId = schemeId)
        }
        composable("scheme_details_add_edit") {
            SchemeDetailsAddEditScreen(navController = navController)
        }
        composable(
            route = "scheme_details_add_edit/{detailId}",
            arguments = listOf(navArgument("detailId") { type = NavType.LongType; defaultValue = "0" })
        ) { backStackEntry ->
            val detailId = backStackEntry.arguments?.getLong("detailId") ?: 0L
            SchemeDetailsAddEditScreen(navController = navController, detailId = detailId)
        }
        composable("vehicle_group_add_edit") {
            VehicleGroupAddEditScreen(navController = navController, apiService = apiService, sessionManager = sessionManager)
        }
        composable(
            route = "vehicle_group_add_edit/{groupId}",
            arguments = listOf(navArgument("groupId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            VehicleGroupAddEditScreen(navController = navController, apiService = apiService, sessionManager = sessionManager, groupId = groupId)
        }
        composable("vehicle_add_edit") {
            VehicleAddEditScreen(navController = navController, apiService = apiService, sessionManager = sessionManager)
        }
        composable(
            route = "vehicle_add_edit/{vehicleId}",
            arguments = listOf(navArgument("vehicleId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val vehicleId = backStackEntry.arguments?.getString("vehicleId") ?: ""
            VehicleAddEditScreen(navController = navController, apiService = apiService, sessionManager = sessionManager, vehicleId = vehicleId)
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
        composable("support") {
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
            val purchaseMasterId = URLDecoder.decode(
                backStackEntry.arguments?.getString("purchaseMasterId") ?: "",
                StandardCharsets.UTF_8.toString()
            )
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
            val returnMasterId = URLDecoder.decode(
                backStackEntry.arguments?.getString("returnMasterId") ?: "",
                StandardCharsets.UTF_8.toString()
            )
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
            val salesMasterId = URLDecoder.decode(
                backStackEntry.arguments?.getString("salesMasterId") ?: "",
                StandardCharsets.UTF_8.toString()
            )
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
            val returnMasterId = URLDecoder.decode(
                backStackEntry.arguments?.getString("returnMasterId") ?: "",
                StandardCharsets.UTF_8.toString()
            )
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

        composable(
            "printPreview/{templateId}",
            arguments = listOf(navArgument("templateId") { type = NavType.LongType })
        ) { backStackEntry ->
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