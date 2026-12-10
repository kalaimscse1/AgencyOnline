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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.FactCheck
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
                    isLargeScreen -> if (isCollapsed.value) 72.dp else 300.dp
                    isLandscape -> if (isCollapsed.value) 72.dp else (screenWidth * 0.6f).dp.coerceAtMost(320.dp)
                    else -> if (isCollapsed.value) 72.dp else (screenWidth * 0.82f).dp.coerceAtMost(340.dp)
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
                val onDestinationClickedHandler: (String) -> Unit = { route ->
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
                }

                if (showDrawer) {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = drawerContent,
                        gesturesEnabled = true,
                    ) {
                        Scaffold(
                            bottomBar = {
                                if (showBottomBar) {
                                    CustomBottomNavigationBar(navController, sessionManager)
                                }
                            }
                        ) { paddingValues ->
                            Box(modifier = Modifier.padding(paddingValues)) {
                                AppNavigation(
                                    drawerState,
                                    navController,
                                    sessionManager,
                                    apiService = apiService,
                                    onDestinationClicked = onDestinationClickedHandler
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        bottomBar = {
                            if (showBottomBar) {
                                CustomBottomNavigationBar(navController, sessionManager)
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.padding(paddingValues)) {
                            AppNavigation(
                                drawerState,
                                navController,
                                sessionManager,
                                apiService = apiService,
                                onDestinationClicked = onDestinationClickedHandler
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
    val barHeight = 64.dp
    val fabSize = 58.dp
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
            .height(barHeight + 28.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(elevation = 12.dp, shape = curveShape),
            color = Color(0xFF002776),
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
                    icon = Icons.Default.BarChart,
                    selected = currentDestination?.hierarchy?.any { it.route == "reports" } == true,
                    onClick = { navigateTo("reports") }
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BottomNavItemUI(
                    label = "Sales",
                    icon = Icons.Default.PointOfSale,
                    selected = currentDestination?.hierarchy?.any { it.route == "create_receipt" } == true,
                    onClick = { navigateTo("create_receipt") }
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

        // Center Floating Action Button (Home)
        Surface(
            modifier = Modifier
                .size(fabSize + 8.dp)
                .offset(y = (-(barHeight / 2 - 4.dp)))
                .shadow(12.dp, CircleShape),
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(3.dp, Color(0xFFF10606))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF6F7F8),
                                Color(0xFFF1F2F3)
                            )
                        )
                    )
                    .clickable { navigateTo("dashboard") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Home",
                    tint = Color.Red,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun BottomNavItemUI(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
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
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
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
    val companyName = sessionManager.getRestaurantProfile()?.company_name ?: "KALAI AGENCY"
    var mastersExpanded by remember { mutableStateOf(false) }
    var transactonExpanded by remember { mutableStateOf(false) }
    var inventoryTransExpanded by remember { mutableStateOf(false) }

    // Track which main group was clicked for visual feedback
    var selectedMainGroup by remember { mutableStateOf<String?>(null) }

    // Track which sub-group was clicked under Masters/Transaction
    var selectedMastersSubGroup by remember { mutableStateOf<String?>(null) }
    var selectedTransactionSubGroup by remember { mutableStateOf<String?>(null) }

    // Branch switcher state (Admin only)
    var branches by remember { mutableStateOf<List<TblBranchResponse>>(emptyList()) }
    var branchDropdownExpanded by remember { mutableStateOf(false) }
    var selectedBranchCode by remember { mutableStateOf(sessionManager.getCompanyCode() ?: "") }
    var masterCompanyCode by remember {
        mutableStateOf(sessionManager.getCompanyMasterCode() ?: "")
    }
    var mainCompanyName by remember {
        mutableStateOf(sessionManager.getMainCompanyName() ?: companyName)
    }

    LaunchedEffect(Unit) {
        val user = sessionManager.getUser()
        val role = user?.role ?: ""
        if (role.equals("Admin", ignoreCase = true) || role.equals("RESBADMIN", ignoreCase = true)) {
            if (masterCompanyCode.isEmpty()) {
                val masterCode = sessionManager.getCompanyCode() ?: ""
                masterCompanyCode = masterCode
                sessionManager.saveCompanyMasterCode(masterCode)
            }
            if (mainCompanyName == companyName && sessionManager.getMainCompanyName() == null) {
                mainCompanyName = sessionManager.getRestaurantProfile()?.company_name ?: companyName
                sessionManager.saveMainCompanyName(mainCompanyName)
            }

            try {
                val response = apiService.getBranches(masterCompanyCode, "KTS-COMPANY_MASTER")
                if (response.isSuccessful) {
                    branches = response.body() ?: emptyList()
                }
            } catch (_: Exception) {}
        }
    }

    val userRole = sessionManager.getUser()?.role ?: ""
    val isAdmin = userRole.equals("Admin", ignoreCase = true) || userRole.equals("RESBADMIN", ignoreCase = true)

    ModalDrawerSheet(
        modifier = Modifier.width(drawerWidth),
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        drawerContainerColor = Color.Transparent,
        drawerTonalElevation = 0.dp,
        windowInsets = WindowInsets(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0052CC),
                            Color(0xFF0038A8),
                            Color(0xFF001F60)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Header Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Header Branding

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.allbillgo_logo),
                            contentDescription = "Allbillgo Logo",
                            modifier = Modifier
                                .height(42.dp)
                                .widthIn(max = 160.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    // Profile Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = "Store",
                                    tint = Color(0xFF0052CC),
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = companyName,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    maxLines = 1
                                )
                                val user = sessionManager.getUser()
                                val staffName = user?.staff_name ?: ""
                                val roleName = user?.role ?: ""
                                Text(
                                    text = if (staffName.isNotBlank() && roleName.isNotBlank()) "$staffName - $roleName" else "ADMIN - ADMIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD0E2FF),
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = Color(0xFF22C55E),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (roleName.isNotBlank()) roleName else "Administrator",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Branch switcher dropdown
                    if (isAdmin && !isCollapsed && branches.isNotEmpty()) {
                        val displayBranches = buildList {
                            add(Pair(masterCompanyCode, mainCompanyName))
                            branches.forEach { branch ->
                                if (branch.branch_code != masterCompanyCode) {
                                    add(Pair(branch.branch_code, branch.company_name))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        ExposedDropdownMenuBox(
                            expanded = branchDropdownExpanded,
                            onExpandedChange = { branchDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val displayName = displayBranches.find { it.first == selectedBranchCode }?.second ?: mainCompanyName
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Branch", color = Color(0xFFD0E2FF)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchDropdownExpanded)
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White.copy(alpha = 0.5f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                    focusedTrailingIconColor = Color.White,
                                    unfocusedTrailingIconColor = Color.White
                                ),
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
                    }
                }

                // White Container for Menu List
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // 1. Dashboard
                        DrawerMenuItemRow(
                            title = "Dashboard",
                            icon = Icons.Default.GridView,
                            isSelected = currentDestination?.route == "dashboard",
                            onClick = {
                                selectedMainGroup = null
                                onDestinationClicked("dashboard")
                            }
                        )

                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        // 2. Masters
                        DrawerMenuItemRow(
                            title = "Masters",
                            icon = Icons.Default.Layers,
                            isSelected = (currentDestination?.route in listOf(
                                "ledger", "group",
                                "menu_settings", "menu_category_settings", "item_category_group_settings", "menu_item_settings",
                                "unit_setting", "staff_setting", "godown_setting", "tax_setting", "customer_setting", "customer_group_setting",
                                "scheme", "scheme_details", "debtor_setting", "inv_area_group", "inv_area",
                                "vehicle_setting", "vehicle_group_setting", "inv_transaction", "inv_transaction_setting"
                            )) || selectedMainGroup == "masters",
                            hasSubMenu = true,
                            isExpanded = mastersExpanded,
                            onClick = {
                                mastersExpanded = !mastersExpanded
                                selectedMainGroup = "masters"
                            }
                        )

                        AnimatedVisibility(visible = mastersExpanded) {
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                // Accounts
                                DrawerMenuItemRow(
                                    title = "Accounts",
                                    icon = Icons.Default.AccountBalance,
                                    isSelected = (currentDestination?.route in listOf("ledger", "group")) || selectedMastersSubGroup == "accounts",
                                    hasSubMenu = true,
                                    isExpanded = expandedMenu == ExpandedMenu.ACCOUNTSMASTER,
                                    onClick = {
                                        expandedMenu = if (expandedMenu == ExpandedMenu.ACCOUNTSMASTER) ExpandedMenu.NONE else ExpandedMenu.ACCOUNTSMASTER
                                        selectedMastersSubGroup = "accounts"
                                    },
                                    isSubMenu = true
                                )
                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                AnimatedVisibility(expandedMenu == ExpandedMenu.ACCOUNTSMASTER) {
                                    Column {
                                        DrawerMenuItemRow(
                                            title = "Ledger",
                                            icon = Icons.Default.AccountBalanceWallet,
                                            isSelected = currentDestination?.route == "ledger",
                                            onClick = { onDestinationClicked("ledger") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Group",
                                            icon = Icons.Default.GroupWork,
                                            isSelected = currentDestination?.route == "group",
                                            onClick = { onDestinationClicked("group") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                    }
                                }

                                // Inventory
                                DrawerMenuItemRow(
                                    title = "Inventory",
                                    icon = Icons.Default.Inventory2,
                                    isSelected = (currentDestination?.route in listOf("menu_settings", "menu_category_settings", "item_category_group_settings", "menu_item_settings")) || selectedMastersSubGroup == "inventory",
                                    hasSubMenu = true,
                                    isExpanded = expandedMenu == ExpandedMenu.INVENTORYMASTER,
                                    onClick = {
                                        expandedMenu = if (expandedMenu == ExpandedMenu.INVENTORYMASTER) ExpandedMenu.NONE else ExpandedMenu.INVENTORYMASTER
                                        selectedMastersSubGroup = "inventory"
                                    },
                                    isSubMenu = true
                                )
                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                AnimatedVisibility(expandedMenu == ExpandedMenu.INVENTORYMASTER) {
                                    Column {
                                        DrawerMenuItemRow(
                                            title = "Item",
                                            icon = Icons.Default.Factory,
                                            isSelected = currentDestination?.route == "menu_item_settings",
                                            onClick = { onDestinationClicked("menu_item_settings") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Item Category",
                                            icon = Icons.Default.Category,
                                            isSelected = currentDestination?.route == "menu_category_settings",
                                            onClick = { onDestinationClicked("menu_category_settings") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Item Category Group",
                                            icon = Icons.Default.Folder,
                                            isSelected = currentDestination?.route == "item_category_group_settings",
                                            onClick = { onDestinationClicked("item_category_group_settings") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Item Group",
                                            icon = Icons.Default.GridView,
                                            isSelected = currentDestination?.route == "menu_settings",
                                            onClick = { onDestinationClicked("menu_settings") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                    }
                                }

                                // Other
                                DrawerMenuItemRow(
                                    title = "Other",
                                    icon = Icons.Default.TrackChanges,
                                    isSelected = selectedMastersSubGroup == "other",
                                    hasSubMenu = true,
                                    isExpanded = expandedMenu == ExpandedMenu.OTHERS,
                                    onClick = {
                                        expandedMenu = if (expandedMenu == ExpandedMenu.OTHERS) ExpandedMenu.NONE else ExpandedMenu.OTHERS
                                        selectedMastersSubGroup = "other"
                                    },
                                    isSubMenu = true
                                )
                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                AnimatedVisibility(expandedMenu == ExpandedMenu.OTHERS) {
                                    Column {
                                        DrawerMenuItemRow(
                                            title = "Unit",
                                            icon = Icons.Default.Scale,
                                            isSelected = currentDestination?.route == "unit_setting",
                                            onClick = { onDestinationClicked("unit_setting") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Staff",
                                            icon = Icons.Default.Person,
                                            isSelected = currentDestination?.route == "staff_setting",
                                            onClick = { onDestinationClicked("staff_setting") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Godown Id",
                                            icon = Icons.Default.Store,
                                            isSelected = currentDestination?.route == "godown_setting",
                                            onClick = { onDestinationClicked("godown_setting") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Tax",
                                            icon = Icons.Default.Calculate,
                                            isSelected = currentDestination?.route == "tax_setting",
                                            onClick = { onDestinationClicked("tax_setting") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Customer",
                                            icon = Icons.Default.Person,
                                            isSelected = currentDestination?.route == "customer_setting",
                                            onClick = { onDestinationClicked("customer_setting") },
                                            isSubMenu = true
                                        )
                                        DrawerMenuItemRow(
                                            title = "Customer Group",
                                            icon = Icons.Default.Group,
                                            isSelected = currentDestination?.route == "customer_group_setting",
                                            onClick = { onDestinationClicked("customer_group_setting") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        val inventorySetting = sessionManager.getInventorySetting()
                                        if (inventorySetting?.scheme == true) {
                                            DrawerMenuItemRow(
                                                title = "Scheme",
                                                icon = Icons.Default.LocalOffer,
                                                isSelected = currentDestination?.route == "scheme",
                                                onClick = { onDestinationClicked("scheme") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                            DrawerMenuItemRow(
                                                title = "Scheme Details",
                                                icon = Icons.AutoMirrored.Filled.List,
                                                isSelected = currentDestination?.route == "scheme_details",
                                                onClick = { onDestinationClicked("scheme_details") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                            DrawerMenuItemRow(
                                                title = "Debtor Settings",
                                                icon = Icons.Default.AccountBalance,
                                                isSelected = currentDestination?.route == "debtor_setting",
                                                onClick = { onDestinationClicked("debtor_setting") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                            DrawerMenuItemRow(
                                                title = "Area Group",
                                                icon = Icons.Default.Layers,
                                                isSelected = currentDestination?.route == "inv_area_group",
                                                onClick = { onDestinationClicked("inv_area_group") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                            DrawerMenuItemRow(
                                                title = "Area",
                                                icon = Icons.Default.Place,
                                                isSelected = currentDestination?.route == "inv_area",
                                                onClick = { onDestinationClicked("inv_area") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        }
                                        if (inventorySetting?.vehicle == true) {
                                            DrawerMenuItemRow(
                                                title = "Vehicles",
                                                icon = Icons.Default.DirectionsCar,
                                                isSelected = currentDestination?.route == "vehicle_setting",
                                                onClick = { onDestinationClicked("vehicle_setting") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                            DrawerMenuItemRow(
                                                title = "Vehicle Groups",
                                                icon = Icons.Default.DirectionsBus,
                                                isSelected = currentDestination?.route == "vehicle_group_setting",
                                                onClick = { onDestinationClicked("vehicle_group_setting") },
                                                isSubMenu = true
                                            )
                                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        }
                                        DrawerMenuItemRow(
                                            title = "Transactions",
                                            icon = Icons.Default.SwapHoriz,
                                            isSelected = currentDestination?.route == "inv_transaction",
                                            onClick = { onDestinationClicked("inv_transaction") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Transaction Settings",
                                            icon = Icons.Default.Tune,
                                            isSelected = currentDestination?.route == "inv_transaction_setting",
                                            onClick = { onDestinationClicked("inv_transaction_setting") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        // 3. Transaction
                        DrawerMenuItemRow(
                            title = "Transaction",
                            icon = Icons.Default.SyncAlt,
                            isSelected = (currentDestination?.route in listOf(
                                "day_entry",
                                "purchase", "purchase_return", "create_receipt", "sales_return",
                                "physical_stock", "stock_journal"
                            )) || selectedMainGroup == "transaction",
                            hasSubMenu = true,
                            isExpanded = transactonExpanded,
                            onClick = {
                                transactonExpanded = !transactonExpanded
                                selectedMainGroup = "transaction"
                            }
                        )
                        AnimatedVisibility(transactonExpanded) {
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                // 3.1. Accounts Transaction
                                DrawerMenuItemRow(
                                    title = "Accounts",
                                    icon = Icons.Default.AccountBox,
                                    isSelected = (currentDestination?.route == "day_entry") || selectedTransactionSubGroup == "accounts",
                                    hasSubMenu = true,
                                    isExpanded = expandedMenu == ExpandedMenu.ACCOUNTSENTRY,
                                    onClick = {
                                        expandedMenu = if (expandedMenu == ExpandedMenu.ACCOUNTSENTRY) ExpandedMenu.NONE else ExpandedMenu.ACCOUNTSENTRY
                                        selectedTransactionSubGroup = "accounts"
                                    }
                                )
                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                AnimatedVisibility(visible = expandedMenu == ExpandedMenu.ACCOUNTSENTRY) {
                                    Column {
                                        DrawerMenuItemRow(
                                            title = "Day Entry",
                                            icon = Icons.AutoMirrored.Filled.EventNote,
                                            isSelected = currentDestination?.route == "day_entry",
                                            onClick = { onDestinationClicked("day_entry") }

                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                    }
                                }

                                // 3.2. Inventory Transaction
                                DrawerMenuItemRow(
                                    title = "Inventory",
                                    icon = Icons.Default.SyncAlt,
                                    isSelected = (currentDestination?.route in listOf("purchase", "purchase_return", "create_receipt", "sales_return", "physical_stock", "stock_journal")) || selectedTransactionSubGroup == "inventory",
                                    hasSubMenu = true,
                                    isExpanded = inventoryTransExpanded,
                                    onClick = {
                                        inventoryTransExpanded = !inventoryTransExpanded
                                        selectedTransactionSubGroup = "inventory"
                                    }
                                )
                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                AnimatedVisibility(visible = inventoryTransExpanded) {
                                    Column {
                                        DrawerMenuItemRow(
                                            title = "Purchase Entry",
                                            icon = Icons.Default.ShoppingCart,
                                            isSelected = currentDestination?.route == "purchase",
                                            onClick = { onDestinationClicked("purchase") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Purchase Return",
                                            icon = Icons.AutoMirrored.Filled.AssignmentReturn,
                                            isSelected = currentDestination?.route == "purchase_return",
                                            onClick = { onDestinationClicked("purchase_return") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Sales Entry",
                                            icon = Icons.Default.PointOfSale,
                                            isSelected = currentDestination?.route == "create_receipt",
                                            onClick = { onDestinationClicked("create_receipt") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Sales Return",
                                            icon = Icons.Default.Restore,
                                            isSelected = currentDestination?.route == "sales_return",
                                            onClick = { onDestinationClicked("sales_return") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Physical Stock",
                                            icon = Icons.AutoMirrored.Filled.FactCheck,
                                            isSelected = currentDestination?.route == "physical_stock",
                                            onClick = { onDestinationClicked("physical_stock") },
                                            isSubMenu = true
                                        )
                                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                        DrawerMenuItemRow(
                                            title = "Stock Journal",
                                            icon = Icons.Default.SyncAlt,
                                            isSelected = currentDestination?.route == "stock_journal",
                                            onClick = { onDestinationClicked("stock_journal") },
                                            isSubMenu = true
                                        )
                                    }
                                }

                            }
                        }
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        // 4. Inventory Settings
                        DrawerMenuItemRow(
                            title = "Inventory Settings",
                            icon = Icons.Default.Inbox,
                            isSelected = currentDestination?.route == "inventory_setting",
                            onClick = {
                                selectedMainGroup = null
                                onDestinationClicked("inventory_setting")
                            }
                        )

                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        // 5. Reports
                        DrawerMenuItemRow(
                            title = "Reports",
                            icon = Icons.Default.BarChart,
                            isSelected = currentDestination?.route == "reports",
                            onClick = {
                                selectedMainGroup = null
                                onDestinationClicked("reports")
                            }
                        )

                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        // 6. Support
                        DrawerMenuItemRow(
                            title = "Support",
                            icon = Icons.Default.Headset,
                            isSelected = currentDestination?.route == "support",
                            onClick = {
                                selectedMainGroup = null
                                onDestinationClicked("support")
                            }
                        )

                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        Spacer(modifier = Modifier.height(8.dp))

                        // 7. Logout
                        DrawerMenuItemRow(
                            title = "Logout",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            isSelected = false,
                            onClick = { onDestinationClicked("logout") },
                            isLogout = true
                        )
                    }
                }

                // Footer Branding & Illustration
                DrawerFooter()
            }
        }
    }
}

@Composable
fun DrawerMenuItemRow(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    hasSubMenu: Boolean = false,
    isExpanded: Boolean = false,
    isLogout: Boolean = false,
    isSubMenu: Boolean = false
) {
    val backgroundColor = when {
        isLogout -> Color(0xFFFFF0F0)
        isSelected -> Color(0xFFD8E5FF)
        else -> Color.Transparent
    }

    val iconBoxBg = when {
        isLogout -> Color(0xFFFFCDD2)
        isSelected -> Color(0xFF0052CC)
        else -> Color(0xFFEBF3FF)
    }

    val iconColor = when {
        isLogout -> Color(0xFFDC2626)
        isSelected -> Color.White
        else -> Color(0xFF0052CC)
    }

    val textColor = when {
        isLogout -> Color(0xFFDC2626)
        isSelected -> Color(0xFF001F60)
        else -> Color(0xFF1E293B)
    }

    val chevronColor = when {
        isLogout -> Color(0xFFDC2626)
        isSelected -> Color(0xFF0052CC)
        else -> Color(0xFF0052CC)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isSubMenu) 12.dp else 0.dp,
                top = 2.dp,
                bottom = 2.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBoxBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected || isLogout) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor,
                fontSize = if (isSubMenu) 14.sp else 15.sp,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = if (hasSubMenu) {
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = null,
                tint = chevronColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun DrawerFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0038A8),
                        Color(0xFF001550)
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .width(90.dp)
                    .height(55.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .background(Color(0xFFE2E8F0), RoundedCornerShape(4.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(16.dp)
                                .background(Color(0xFF0052CC), RoundedCornerShape(2.dp))
                        )
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(28.dp)
                                .background(Color(0xFF0052CC), RoundedCornerShape(2.dp))
                        )
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(22.dp)
                                .background(Color(0xFF0052CC), RoundedCornerShape(2.dp))
                        )
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(34.dp)
                                .background(Color(0xFF001F60), RoundedCornerShape(2.dp))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                    modifier = Modifier
                        .width(30.dp)
                        .height(14.dp)
                ) {
                    Column(modifier = Modifier.padding(2.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color.Gray)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(2.dp)
                                .background(Color.Gray)
                        )
                    }
                }
                Surface(
                    color = Color(0xFF0052CC),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .width(42.dp)
                        .height(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Powered by ",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White
            )
            Text(
                text = "Allbillgo",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Text(
            text = "Miraking Software Technologies",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD0E2FF)
        )
        Text(
            text = "© 2026 All Rights Reserved",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB0C4DE),
            fontSize = 10.sp
        )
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
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("vehicle_group_setting") {
            VehicleGroupSettingsScreen(
                onBack = { navController.popBackStack() },
                drawerState = drawerState,
                navController = navController
            )
        }
        composable("godown_setting") {
            GodownScreen(
                onBack = { navController.popBackStack() },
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
            GodownAddEditScreen(navController = navController)
        }
        composable(
            route = "godown_add_edit/{godownId}",
            arguments = listOf(navArgument("godownId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val godownId = backStackEntry.arguments?.getString("godownId") ?: ""
            GodownAddEditScreen(navController = navController, godownId = godownId)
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
            VehicleGroupAddEditScreen(navController = navController)
        }
        composable(
            route = "vehicle_group_add_edit/{groupId}",
            arguments = listOf(navArgument("groupId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            VehicleGroupAddEditScreen(navController = navController, groupId = groupId)
        }
        composable("vehicle_add_edit") {
            VehicleAddEditScreen(navController = navController)
        }
        composable(
            route = "vehicle_add_edit/{vehicleId}",
            arguments = listOf(navArgument("vehicleId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val vehicleId = backStackEntry.arguments?.getString("vehicleId") ?: ""
            VehicleAddEditScreen(navController = navController, vehicleId = vehicleId)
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