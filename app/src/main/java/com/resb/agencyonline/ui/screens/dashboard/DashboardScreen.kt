package com.resb.agencyonline.ui.screens.dashboard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.FocusOrderManager
import com.resb.agencyonline.ui.components.FocusOrderConfig
import com.resb.agencyonline.ui.components.FocusOrderUtils
import com.resb.agencyonline.ui.components.ResponsiveGridPresets
import com.resb.agencyonline.ui.components.rememberResponsiveAspectRatio
import com.resb.agencyonline.ui.components.rememberResponsiveSpacing
import com.resb.agencyonline.ui.components.rememberResponsiveTextSize
import com.resb.agencyonline.ui.theme.ErrorRed
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.theme.ghostWhite
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.widthIn
import com.resb.agencyonline.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    drawerState: DrawerState,
    sessionManager: SessionManager,
    onNavigate: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val isAdmin = sessionManager.getUser()?.role?.equals("Admin", ignoreCase = true) == true

    var showClearConfirmation by remember { mutableStateOf(false) }
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val role = sessionManager.getUser()?.role
        if (role?.equals("Staff", ignoreCase = true) == true) {
            val hasFineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarseLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    // Handle Hardware Back Press
    BackHandler {
        showExitConfirmation = true
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = {
                Text(
                    text = "Exit App",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to exit the app?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmation = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Exit", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitConfirmation = false }
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    if (showLogoutConfirmation) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmation = false },
            title = {
                Text(
                    text = "Logout",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to logout?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmation = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Logout", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutConfirmation = false }
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    // Top Row: Menu | Logo | Notification & Profile
                    if (isAdmin){
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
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

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box {
                                    IconButton(onClick = { }) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Color.White)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF3B30))
                                            .align(Alignment.TopEnd)
                                    )
                                }
                                IconButton(onClick = {
                                    onNavigate("profile")
                                }) {
                                    Icon(Icons.Default.AccountCircle, contentDescription = "Account", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                    else{
                        Text(sessionManager.getUser()?.staff_name ?: "", color = SurfaceLight)
                    }

                },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0052CC)),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->
        // FocusOrderManager for accessibility - handles keyboard navigation and focus trapping
        FocusOrderManager(
            config = FocusOrderUtils.drawerFocusOrder(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isAdmin) {
                AdminDashboardContent(paddingValues = paddingValues, drawerState = drawerState)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ghostWhite)
                        .padding(paddingValues),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val responsiveColumns = ResponsiveGridPresets.DashboardColumns()
                    val responsiveSpacing = rememberResponsiveSpacing(12.dp, 16.dp, 24.dp)

                    LazyVerticalGrid(
                        columns = responsiveColumns,
                        modifier = Modifier
                            .weight(1f)
                            .padding(responsiveSpacing),
                        contentPadding = PaddingValues(responsiveSpacing),
                        horizontalArrangement = Arrangement.spacedBy(responsiveSpacing),
                        verticalArrangement = Arrangement.spacedBy(responsiveSpacing)
                    ) {
                        items(dashboardItems) { item ->
                            DashboardCard(item) {
                                when (item.route) {
                                    "clear_sales_receipt" -> showClearConfirmation = true
                                    "open_drive" -> {
                                        val intent =
                                            context.packageManager.getLaunchIntentForPackage("com.google.android.apps.docs")
                                        if (intent != null) {
                                            context.startActivity(intent)
                                        } else {
                                            val browserIntent = Intent(
                                                Intent.ACTION_VIEW,
                                                "https://drive.google.com".toUri()
                                            )
                                            context.startActivity(browserIntent)
                                        }
                                    }

                                    else -> onNavigate(item.route)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardCard(item: DashboardItem, onClick: () -> Unit) {
    val cardAspectRatio = rememberResponsiveAspectRatio(1.05f, 1.1f, 1.15f)
    val iconSize = rememberResponsiveSpacing(56.dp, 64.dp, 72.dp)
    val innerIconSize = rememberResponsiveSpacing(30.dp, 34.dp, 38.dp)
    val cardPadding = rememberResponsiveSpacing(16.dp, 20.dp, 24.dp)
    val textSize = rememberResponsiveTextSize(14.sp, 15.sp, 16.sp)
    val spacing = rememberResponsiveSpacing(12.dp, 14.dp, 16.dp)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(cardAspectRatio)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(cardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(PrimaryGreen.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = if (item.route == "clear_sales_receipt") ErrorRed else PrimaryGreen,
                    modifier = Modifier.size(innerIconSize)
                )
            }
            Spacer(modifier = Modifier.height(spacing))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                fontSize = textSize
            )
        }
    }
}

data class DashboardItem(val title: String, val icon: ImageVector, val route: String)

val dashboardItems = listOf(
    DashboardItem("Sales Order", Icons.Default.Receipt, "create_receipt"),
    DashboardItem("Payment Receipt", Icons.Default.Payments, "customer_payment")
)
