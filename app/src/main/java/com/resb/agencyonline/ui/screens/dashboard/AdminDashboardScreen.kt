
package com.resb.agencyonline.ui.screens.dashboard

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.DrawerState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.Card
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.ui.viewModel.dashboard.AdminDashboardViewModel
import com.resb.agencyonline.model.PaymentModeData
import com.resb.agencyonline.model.WeeklySalesData
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max

private val DashboardBlue = Color(0xFF0878E8)
private val DashboardDarkBlue = Color(0xFF0750B8)
private val DashboardGreen = Color(0xFF00A94F)
private val DashboardOrange = Color(0xFFFF8500)
private val DashboardPurple = Color(0xFF9224D6)
private val DashboardBackground = Color(0xFFF1F7FE)
private val DashboardText = Color(0xFF14213D)
private val DashboardSubText = Color(0xFF64748B)

private fun formatDashboardAmount(amount: Double): String {
    return NumberFormat.getCurrencyInstance(
        Locale("en", "IN")
    ).format(amount)
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun AdminDashboardContent(
    paddingValues: PaddingValues,
    drawerState: DrawerState,
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DashboardBackground)
            .padding(paddingValues)
    ) {
        val isTablet = maxWidth >= 600.dp
        val horizontalPadding = if (isTablet) 24.dp else 16.dp
        val spacing = if (isTablet) 20.dp else 12.dp
        val currentDate = remember {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .format(java.util.Date())
        }

        // Dashboard heading
        Column(modifier = Modifier
            .fillMaxWidth()
        ) {
            // Title & Date Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF001F60),
                                Color(0xFF0038A8),
                                Color(0xFF0052CC)
                            )
                        )
                    )
                    .statusBarsPadding(),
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
                        Icon(
                            Icons.Default.BarChart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "Admin Dashboard",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Business Overview at a Glance",
                            fontSize = 8.sp,
                            color = Color(0xFFD0E2FF)
                        )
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
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            currentDate,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = horizontalPadding,
                        vertical = 16.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {


                when {
                    state.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = DashboardBlue
                            )
                        }
                    }

                    state.error != null && state.metrics == null -> {
                        ErrorDashboardCard(
                            message = state.error ?: "Unable to load dashboard",
                            onRetry = { viewModel.load() }
                        )
                    }

                    else -> {
                        val metrics = state.metrics

                        if (metrics != null) {
                            val metricCards = listOf(
                                MetricItem(
                                    "Total Sales",
                                    metrics.total_sales,
                                    Icons.Default.BarChart,
                                    DashboardBlue,
                                    DashboardDarkBlue
                                ),
                                MetricItem(
                                    "Total Purchase",
                                    metrics.total_purchase,
                                    Icons.Default.ShoppingCart,
                                    DashboardGreen,
                                    Color(0xFF008C3D)
                                ),
                                MetricItem(
                                    "Customer Outstanding",
                                    metrics.cust_outstanding,
                                    Icons.Default.Groups,
                                    DashboardOrange,
                                    Color(0xFFE34C00)
                                ),
                                MetricItem(
                                    "Supplier Outstanding",
                                    metrics.supp_outstanding,
                                    Icons.Default.LocalShipping,
                                    DashboardPurple,
                                    Color(0xFF6500A8)
                                )
                            )

                            // 2 columns on mobile, 4 columns on tablet
                            if (isTablet) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    metricCards.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            DashboardMetricCard(item)
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    metricCards.chunked(2).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowItems.forEach { item ->
                                                Box(modifier = Modifier.weight(1f)) {
                                                    DashboardMetricCard(item)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Payment modes and summary section
                        if (isTablet) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    PaymentModesCard(state.payModeData)
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    DashboardSummaryCard(
                                        sales = metrics?.total_sales ?: 0.0,
                                        purchase = metrics?.total_purchase ?: 0.0,
                                        customerOutstanding =
                                            metrics?.cust_outstanding ?: 0.0,
                                        supplierOutstanding =
                                            metrics?.supp_outstanding ?: 0.0
                                    )
                                }
                            }
                        } else {
                            PaymentModesCard(state.payModeData)

                            DashboardSummaryCard(
                                sales = metrics?.total_sales ?: 0.0,
                                purchase = metrics?.total_purchase ?: 0.0,
                                customerOutstanding =
                                    metrics?.cust_outstanding ?: 0.0,
                                supplierOutstanding =
                                    metrics?.supp_outstanding ?: 0.0
                            )
                        }

                        // Weekly sales chart
                        WeeklySalesCard(
                            weeklySales = state.weeklySales
                        )

                        if (state.error != null) {
                            Text(
                                text = "Some dashboard information could not be loaded: ${state.error}",
                                color = DashboardSubText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private data class MetricItem(
    val title: String,
    val amount: Double,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val startColor: Color,
    val endColor: Color
)

@Composable
private fun DashboardMetricCard(item: MetricItem) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            item.startColor,
            item.endColor
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .background(Color.Transparent),
        shape = RoundedCornerShape(22.dp),
        elevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = item.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = formatDashboardAmount(item.amount),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
@Composable
private fun DashboardWhiteCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = DashboardBlue,
                    modifier = Modifier.size(25.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    title,
                    color = DashboardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }

            content()
        }
    }
}

@Composable
private fun PaymentModesCard(
    paymentModes: List<PaymentModeData>
) {
    DashboardWhiteCard(
        title = "Payment Modes - Today",
        icon = Icons.Default.AccountBalanceWallet
    ) {
        if (paymentModes.isEmpty()) {
            EmptyDashboardText("No payment data available")
        } else {
            paymentModes.forEach { payment ->
                PaymentModeRow(payment)
            }
        }
    }
}

@Composable
private fun PaymentModeRow(payment: PaymentModeData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DashboardBackground)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(payment.color),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Payments,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            payment.paymentMode,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.SemiBold,
            color = DashboardText,
            fontSize = 14.sp
        )

        Text(
            formatDashboardAmount(payment.amount),
            fontWeight = FontWeight.Bold,
            color = DashboardText,
            fontSize = 14.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun DashboardSummaryCard(
    sales: Double,
    purchase: Double,
    customerOutstanding: Double,
    supplierOutstanding: Double
) {
    DashboardWhiteCard(
        title = "Today's Summary",
        icon = Icons.Default.ReceiptLong
    ) {
        SummaryRow(
            "Total Sales",
            sales,
            DashboardGreen,
            Icons.Default.TrendingUp
        )

        SummaryRow(
            "Total Purchase",
            purchase,
            DashboardOrange,
            Icons.Default.TrendingDown
        )

        SummaryRow(
            "Customer Outstanding",
            customerOutstanding,
            DashboardBlue,
            Icons.Default.AccountCircle
        )

        SummaryRow(
            "Supplier Outstanding",
            supplierOutstanding,
            DashboardPurple,
            Icons.Default.LocalShipping
        )
    }
}

@Composable
private fun SummaryRow(
    title: String,
    amount: Double,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DashboardBackground)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(23.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            title,
            modifier = Modifier.weight(1f),
            color = DashboardText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        Text(
            formatDashboardAmount(amount),
            color = DashboardText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WeeklySalesCard(
    weeklySales: List<WeeklySalesData>
) {
    DashboardWhiteCard(
        title = "This Week Sales",
        icon = Icons.Default.BarChart
    ) {
        if (weeklySales.isEmpty()) {
            EmptyDashboardText("No weekly sales data available")
        } else {
            val total = weeklySales.sumOf { it.amount }

            Text(
                text = "Total : ${formatDashboardAmount(total)}",
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(DashboardBackground)
                    .padding(12.dp),
                color = DashboardDarkBlue,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            WeeklySalesChart(weeklySales)
        }
    }
}

@Composable
private fun WeeklySalesChart(
    weeklySales: List<WeeklySalesData>
) {
    val maxAmount = max(
        weeklySales.maxOfOrNull { it.amount } ?: 0.0,
        1.0
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val chartWidth = size.width
            val chartHeight = size.height
            val count = weeklySales.size
            val slotWidth = chartWidth / count
            val barWidth = slotWidth * 0.55f

            // Horizontal guide lines
            repeat(4) { index ->
                val y = chartHeight * index / 3f

                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            weeklySales.forEachIndexed { index, item ->
                val barHeight =
                    (item.amount / maxAmount).toFloat() * chartHeight * 0.85f

                val left =
                    slotWidth * index + (slotWidth - barWidth) / 2f

                val top = chartHeight - barHeight

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            DashboardBlue,
                            Color(0xFF52B5F5)
                        ),
                        startY = top,
                        endY = chartHeight
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(
                        left,
                        top
                    ),
                    size = androidx.compose.ui.geometry.Size(
                        barWidth,
                        barHeight
                    ),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            weeklySales.forEach { item ->
                Text(
                    text = item.date.takeLast(3),
                    modifier = Modifier.weight(1f),
                    color = DashboardSubText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ErrorDashboardCard(
    message: String,
    onRetry: () -> Unit
) {
    DashboardWhiteCard(
        title = "Dashboard Error",
        icon = Icons.Default.ErrorOutline
    ) {
        Text(
            message,
            color = Color.Red,
            fontSize = 14.sp
        )

        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = DashboardBlue
            )
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Retry")
        }
    }
}

@Composable
private fun EmptyDashboardText(message: String) {
    Text(
        message,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        color = DashboardSubText,
        fontSize = 13.sp
    )
}