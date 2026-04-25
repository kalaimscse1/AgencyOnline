package com.resb.agencyonline

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.not
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.AgencyOnlineTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.collections.contains

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgencyOnlineTheme {
                val viewModel: AgencyViewModel = hiltViewModel()
                val isLoggedIn by viewModel.isLoggedIn.collectAsState()
                val isLoading by viewModel.isLoading.collectAsState()
                val navController = rememberNavController()
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                // Get the current route to conditionally disable drawer gestures
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                var isCollapsed by remember { mutableStateOf(false) }
                val drawerWidth by animateDpAsState(
                    targetValue = if (isCollapsed) 80.dp else 300.dp,
                    label = "drawer_width"
                )

                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn) {
                        if (navController.currentDestination?.route == "login") {
                            navController.navigate("dashboard") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    } else {
                        if (navController.currentDestination?.route != "login" && navController.currentDestination?.route != "registration") {
                            navController.navigate("login") { popUpTo(0) }
                        }
                    }
                }

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    // Disable swipe gesture specifically on the GPS Tracking screen to avoid conflict with Map
                    gesturesEnabled = isLoggedIn && currentRoute != "gps_tracking",
                    drawerContent = {
                        DrawerContent(
                            isCollapsed = isCollapsed,
                            drawerWidth = drawerWidth,
                            onCollapseToggle = { isCollapsed = !isCollapsed },
                            onDestinationClicked = { route ->
                                scope.launch { drawerState.close() }
                                // Added check to prevent redundant navigation
                                if (navController.currentDestination?.route != route) {
                                    if (route == "dashboard") {
                                        // Simplified navigation for Dashboard to ensure it clears backstack correctly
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
                            viewModel = viewModel,
                            scope = scope,
                            drawerState = drawerState,
                            isLoggedIn = isLoggedIn,
                            sessionManager = viewModel.sessionManager
                        )
                    }
                ) {
                    Scaffold(
                        bottomBar = {
                            if (isLoggedIn) {
                                CustomBottomNavigationBar(navController)
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.padding(paddingValues)) {
                            AppNavigation(
                                drawerState = drawerState,
                                navController = navController,
                                viewModel = viewModel,
                                startDestination = if (isLoggedIn) "dashboard" else "login"
                            )
                        }
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryGreen)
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

    // Standardized dimensions for all screen sizes
    val barHeight = 62.dp
    val fabSize = 60.dp
    val circleRadiusPx = with(density) { (fabSize / 2 + 6.dp).toPx() }
    val curveShape = remember(circleRadiusPx) { CurvedBottomBarShape(circleRadiusPx) }

    val navigateTo = { route: String ->
        // Added check to prevent redundant navigation
        if (navController.currentDestination?.route != route) {
            if (route == "dashboard") {
                // Simplified navigation for Dashboard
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
            .navigationBarsPadding() // Adapts to gesture/button navigation bar height
            .height(barHeight + 30.dp), // Height to accommodate FAB protrusion
        contentAlignment = Alignment.BottomCenter
    ) {
        // Curved Background Surface
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(elevation = 12.dp, shape = curveShape),
            color = lightGrey,
            shape = curveShape
        ) {}

        // Navigation Items Row with Balanced Distribution
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Side Items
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

            // Central Gap to clear the FAB
            Spacer(modifier = Modifier.width(fabSize + 16.dp))

            // Right Side Items
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BottomNavItemUI(
                    label = "GPS",
                    icon = Icons.Default.LocationOn,
                    selected = currentDestination?.hierarchy?.any { it.route == "gps_tracking" } == true,
                    onClick = { navigateTo("gps_tracking") }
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

        // Floating Action Button (Home)
        Box(
            modifier = Modifier
                .size(fabSize)
                .offset(y = (-(barHeight / 2 - 4.dp))) // Positioned relative to bar center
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
    NONE, SETTINGS
}

@Composable
fun DrawerContent(
    isCollapsed: Boolean,
    drawerWidth: Dp,
    onCollapseToggle: () -> Unit,
    onDestinationClicked: (String) -> Unit,
    navController: NavHostController,
    viewModel: AgencyViewModel,
    scope: CoroutineScope,
    drawerState: DrawerState,
    sessionManager: SessionManager,
    isLoggedIn: Boolean
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var expandedMenu by remember { mutableStateOf(ExpandedMenu.NONE) }
    val profileImageUri by sessionManager.profileImageUri.collectAsState(initial = sessionManager.getProfileImage())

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
                            if (!profileImageUri.isNullOrEmpty()) {
                                Image(
                                    painter = rememberAsyncImagePainter(profileImageUri),
                                    contentDescription = "Profile Logo",
                                    modifier = Modifier
                                        .size(if (isCollapsed) 40.dp else 48.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, PrimaryGreen, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(if (isCollapsed) 40.dp else 48.dp),
                                    tint = PrimaryGreen
                                )
                            }

                            if (!isCollapsed) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = sessionManager.getUser()?.staff_name ?: "Agency",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sessionManager.getUser()?.role ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.Gray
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
                        label = { Text("Settings") },
                        icon = { DrawerIcon(Icons.Filled.Settings, null, isCollapsed) },
                        selected = currentDestination?.route in listOf("printer_settings", "receipt_settings","general_setting", "voucher_settings","staff"),
                        onClick = {
                            expandedMenu = if (expandedMenu == ExpandedMenu.SETTINGS) ExpandedMenu.NONE else ExpandedMenu.SETTINGS
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = drawerItemColors
                    )
                    AnimatedVisibility(expandedMenu == ExpandedMenu.SETTINGS) {
                        Column(modifier = Modifier.padding(start = if (!isCollapsed) 32.dp else 0.dp)) {
                            ifsessionManager.getUser()?.role=="Admin"){
                                NavigationDrawerItem(
                                    label = { Text("Add Staff") },
                                    icon = { DrawerIcon(Icons.Default.PersonAdd, null, isCollapsed) },
                                    selected = currentDestination?.route == "staff",
                                    onClick = { onDestinationClicked("staff") },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                    colors = drawerItemColors
                                )
                            }
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Printer Settings") },
                                icon = { DrawerIcon(Icons.Default.Print, null, isCollapsed) },
                                selected = currentDestination?.route == "printer_settings",
                                onClick = { onDestinationClicked("printer_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Receipt Settings") },
                                icon = { DrawerIcon(Icons.Default.Receipt, null, isCollapsed) },
                                selected = currentDestination?.route == "receipt_settings",
                                onClick = { onDestinationClicked("receipt_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("General Settings") },
                                icon = { DrawerIcon(Icons.Default.Settings, null, isCollapsed) },
                                selected = currentDestination?.route == "general_setting",
                                onClick = { onDestinationClicked("general_setting") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                            NavigationDrawerItem(
                                label = { if (!isCollapsed) Text("Voucher Settings") },
                                icon = { DrawerIcon(Icons.Default.ConfirmationNumber, null, isCollapsed) },
                                selected = currentDestination?.route == "voucher_settings",
                                onClick = { onDestinationClicked("voucher_settings") },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = subMenuColors
                            )
                        }
                    }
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
                    NavigationDrawerItem(
                        label = { Text("Logout", color = ErrorRed) },
                        icon = { DrawerIcon(Icons.AutoMirrored.Filled.Logout, null, isCollapsed) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.logout()
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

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
    viewModel: AgencyViewModel,
    startDestination: String = "dashboard"
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("login") {
            LoginScreen(
                viewModel = viewModel,
                onNavigateToRegister = { navController.navigate("registration") },
                navController = navController
            )
        }
        composable("registration") {
            RegistrationScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                drawerState = drawerState,
                sessionManager = viewModel.sessionManager,
            ) { route ->
                navController.navigate(route)
            }
        }
        composable("profile") { ProfileScreen(drawerState = drawerState) }
        composable("reports") { ReportsScreen(drawerState = drawerState) }
        composable("gps_tracking") { GpsTrackingScreen(drawerState = drawerState) }
        composable("upload_menu") {
            UploadScreen(type = "Menu", drawerState = drawerState) { navController.popBackStack() }
        }
        composable("upload_ledger") {
            UploadScreen(type = "Ledger", drawerState = drawerState) { navController.popBackStack() }
        }
        composable("create_receipt") {
            CreateReceiptScreen(drawerState = drawerState) { navController.popBackStack() }
        }
        composable("customer_payment") {
            CustomerPaymentScreen(drawerState = drawerState) { navController.popBackStack() }
        }
        composable("upload_drive") {
            UploadDriveScreen(drawerState = drawerState) { navController.popBackStack() }
        }
        composable("receipt_settings") { PrintSettingsScreen(drawerState = drawerState) { navController.popBackStack() } }
        composable("printer_settings") { PrinterSettingsScreen(drawerState = drawerState) { navController.popBackStack() } }
        composable("purchase"){
            PurchaseScreen(drawerState = drawerState) { navController.popBackStack() }
        }
        composable("general_setting"){
            GeneralSettingsScreen(drawerState = drawerState)
        }
        composable("voucher_settings") {
            VoucherSettingsScreen(viewModel = viewModel, drawerState = drawerState)
        }
        composable("staff"){
            AddStaffScreen(drawerState = drawerState){
                navController.popBackStack()
            }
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
