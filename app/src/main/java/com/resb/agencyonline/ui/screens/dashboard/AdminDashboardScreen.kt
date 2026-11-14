package com.resb.agencyonline.ui.screens.dashboard

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.resb.agencyonline.ui.components.FocusOrderManager
import com.resb.agencyonline.ui.components.FocusOrderConfig
import com.resb.agencyonline.ui.components.FocusOrderUtils
import com.resb.agencyonline.ui.components.PaymentModePieChart
import com.resb.agencyonline.ui.components.WeeklySalesBarChart
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SecondaryGreen
import com.resb.agencyonline.ui.viewModel.dashboard.AdminDashboardViewModel

@SuppressLint("DefaultLocale")
@Composable
fun AdminDashboardContent(
    paddingValues: PaddingValues,
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    // FocusOrderManager for accessibility - handles keyboard navigation and focus trapping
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
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                .padding(paddingValues)
        ) {
            // Refresh Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dashboard Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = { viewModel.load() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = PrimaryGreen
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val metrics = state.metrics

                // Metric Cards — 2x2 grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Total Sales",
                        value = "₹${String.format("%.0f", metrics?.total_sales ?: 0.0)}",
                        icon = Icons.Default.TrendingUp,
                        gradientStart = Color(0xFF1E81CE),
                        gradientEnd = Color(0xFF084473)
                    )
                    AdminMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Total Purchase",
                        value = "₹${String.format("%.0f", metrics?.total_purchase ?: 0.0)}",
                        icon = Icons.Default.ShoppingCart,
                        gradientStart = Color(0xFF388E3C),
                        gradientEnd = Color(0xFF1B5E20)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Cust. Outstanding",
                        value = "₹${String.format("%.0f", metrics?.cust_outstanding ?: 0.0)}",
                        icon = Icons.Default.Person,
                        gradientStart = Color(0xFFFF9800),
                        gradientEnd = Color(0xFFE65100)
                    )
                    AdminMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Supp. Outstanding",
                        value = "₹${String.format("%.0f", metrics?.supp_outstanding ?: 0.0)}",
                        icon = Icons.Default.LocalShipping,
                        gradientStart = Color(0xFF9C27B0),
                        gradientEnd = Color(0xFF4A148C)
                    )
                }

                // Payment Mode Pie Chart
                if (state.payModeData.isNotEmpty()) {
                    PaymentModePieChart(
                        data = state.payModeData,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AdminEmptyCard(
                        icon = Icons.Default.PieChart,
                        label = "No payment mode data available"
                    )
                }

                // Weekly Sales Bar Chart
                if (state.weeklySales.isNotEmpty()) {
                    WeeklySalesBarChart(
                        data = state.weeklySales,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AdminEmptyCard(
                        icon = Icons.Default.BarChart,
                        label = "No weekly sales data available"
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(listOf(gradientStart, gradientEnd))
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AdminEmptyCard(icon: ImageVector, label: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
