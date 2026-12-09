package com.resb.agencyonline.ui.screens.dashboard

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.model.PaymentModeData
import com.resb.agencyonline.model.WeeklySalesData
import com.resb.agencyonline.ui.components.FocusOrderManager
import com.resb.agencyonline.ui.components.FocusOrderUtils
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.dashboard.AdminDashboardViewModel
import kotlinx.coroutines.launch

@SuppressLint("DefaultLocale")
@Composable
fun AdminDashboardContent(
    paddingValues: PaddingValues,
    drawerState: DrawerState? = null,
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.load()
    }
    FocusOrderManager(
        config = FocusOrderUtils.tableFocusOrder(),
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = PrimaryGreen)
                    Text("Loading dashboard...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
            }
            return@FocusOrderManager
        }

        if (state.error != null && state.metrics == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.error)
                    Text(state.error ?: "Failed to load", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                    Button(
                        onClick = { viewModel.load() },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) { Text("Retry") }
                }
            }
            return@FocusOrderManager
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF1F5F9))
        ) {
            // Blue Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0052CC),
                                Color(0xFF0038A8),
                                Color(0xFF001F60)
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(18.dp))
                // Title & Date Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Admin Dashboard", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Business Overview at a Glance", fontSize = 8.sp, color = Color(0xFFD0E2FF))
                        }
                    }

                    // Date Pill
                    Surface(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("2026-12-04", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Scrollable Content Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val metrics = state.metrics

                // 2x2 Metric Cards Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminGradientMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Total Sales",
                        amount = "₹ ${String.format("%,.0f", metrics?.total_sales ?: 200000.0)}",
                        badgeText = "↑ +12.5%",
                        icon = Icons.Default.BarChart,
                        gradientStart = Color(0xFF0066FF),
                        gradientEnd = Color(0xFF0038A8)
                    )
                    AdminGradientMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Total Purchase",
                        amount = "₹ ${String.format("%,.0f", metrics?.total_purchase ?: 100000.0)}",
                        badgeText = "↑ +8.2%",
                        icon = Icons.Default.ShoppingCart,
                        gradientStart = Color(0xFF16A34A),
                        gradientEnd = Color(0xFF15803D)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminGradientMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Customer Outstanding",
                        amount = "₹ ${String.format("%,.0f", metrics?.cust_outstanding ?: 25000.0)}",
                        badgeText = null,
                        icon = Icons.Default.Group,
                        gradientStart = Color(0xFFFF5722),
                        gradientEnd = Color(0xFFE65100),
                        hasArrow = true
                    )
                    AdminGradientMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Supplier Outstanding",
                        amount = "₹ ${String.format("%,.0f", metrics?.supp_outstanding ?: 40000.0)}",
                        badgeText = null,
                        icon = Icons.Default.LocalShipping,
                        gradientStart = Color(0xFF9C27B0),
                        gradientEnd = Color(0xFF4A148C),
                        hasArrow = true
                    )
                }

                val payMode = state.payModeData
                // Middle Row: Payment Modes & Today's Summary
               // Payment Modes Card
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CreditCard, contentDescription = null, tint = Color(0xFF0052CC), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Payment Modes - Today", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LazyColumn {
                                items(payMode){ pay->
                                    PaymentRowItem(pay.paymentMode,pay.amount.toString(),when (pay.paymentMode) {
                                        "Cash" -> Color(0xFF16A34A)
                                        "Card" -> Color(0xFF0066FF)
                                        "UPI"  -> Color(0xFFFF9800)
                                        else -> Color(0xFF16A34A)
                                    },when(pay.paymentMode){
                                        "Cash"-> Icons.Default.Payments
                                        "Card"-> Icons.Default.CreditCard
                                        "UPI" -> Icons.Default.QrCode
                                        else -> Icons.Default.Payments
                                    })
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                            }
                        }
                    }



                    // Today's Summary Card
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = Color(0xFF0052CC), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Today's Summary", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            SummaryRowItem("Total Income", "₹ 2,00,000", Color(0xFF16A34A), Icons.Default.ArrowUpward)
                            Spacer(modifier = Modifier.height(10.dp))
                            SummaryRowItem("Total Expense", "₹ 50,000", Color(0xFFDC2626), Icons.Default.ArrowDownward)
                            Spacer(modifier = Modifier.height(10.dp))
                            SummaryRowItem("Net Profit", "₹ 1,50,000", Color(0xFF0052CC), Icons.Default.AccountBalanceWallet)
                        }
                    }



                // This Week Sales Chart Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.BarChart, contentDescription = null, tint = Color(0xFF0052CC), modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("This Week Sales", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                            }

                            Surface(
                                color = Color(0xFFE8F1FF),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Total : ₹ 12,50,000",
                                    color = Color(0xFF00227B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Custom Styled Weekly Sales Bar Chart
                        AdminWeeklySalesChart()
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AdminGradientMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: String,
    badgeText: String?,
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color,
    hasArrow: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(listOf(gradientStart, gradientEnd))
                )
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    if (hasArrow) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(title, fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(amount, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)

                if (badgeText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = Color(0xFF16A34A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentRowItem(mode: String, amount: String, circleColor: Color, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(circleColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = circleColor, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(mode, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
        }
        Text(amount, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
    }
}

@Composable
private fun SummaryRowItem(title: String, amount: String, circleColor: Color, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(circleColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
        }
        Text(amount, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
    }
}

@Composable
private fun AdminWeeklySalesChart() {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val amounts = listOf("₹1.2L", "₹1.5L", "₹1.8L", "₹1.6L", "₹2.0L", "₹1.7L", "₹1.4L")
    val heights = listOf(0.48f, 0.6f, 0.72f, 0.64f, 0.8f, 0.68f, 0.56f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEachIndexed { index, day ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                // Value Pill
                Surface(
                    color = Color(0xFFE8F1FF),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = amounts[index],
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF001F60),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bar
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .fillMaxHeight(heights[index])
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF3B82F6),
                                    Color(0xFF1D4ED8)
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(day, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
            }
        }
    }
}
