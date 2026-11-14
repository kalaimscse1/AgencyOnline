package com.resb.agencyonline.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * Offline Indicator Components for AgencyOnline
 * Provides network connectivity status indicators with automatic detection,
 * retry mechanisms, and offline-first UX patterns.
 */

/**
 * Network connectivity state
 */
sealed interface NetworkState {
    data class Online(val connectionType: ConnectionType = ConnectionType.UNKNOWN) : NetworkState
    data class Offline(val lastOnline: Long? = null) : NetworkState
    data class Connecting(val attempt: Int = 0) : NetworkState
    data class Limited(val reason: String = "Limited connectivity") : NetworkState

    enum class ConnectionType {
        WIFI,
        MOBILE,
        ETHERNET,
        VPN,
        UNKNOWN
    }
}

/**
 * Offline indicator configuration
 */
data class OfflineIndicatorConfig(
    val showBanner: Boolean = true,
    val showInlineIndicator: Boolean = true,
    val showRetryButton: Boolean = true,
    val autoRetry: Boolean = true,
    val retryInterval: Long = 5000,        // ms
    val maxRetryAttempts: Int = 10,
    val showConnectionType: Boolean = false,
    val bannerPosition: BannerPosition = BannerPosition.Top,
    val dismissible: Boolean = true
) {
    enum class BannerPosition {
        Top,
        Bottom
    }
}

/**
 * Main offline indicator component
 */
@Composable
fun OfflineIndicator(
    config: OfflineIndicatorConfig = OfflineIndicatorConfig(),
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val networkState = rememberNetworkState()
    val (isBannerVisible, setBannerVisible) = remember { mutableStateOf(true) }

    // Auto-hide banner when online
    LaunchedEffect(networkState) {
        if (networkState is NetworkState.Online) {
            setBannerVisible(false)
        }
    }

    // Show banner when offline
    if (config.showBanner && isBannerVisible && networkState !is NetworkState.Online) {
        OfflineBanner(
            networkState = networkState,
            config = config,
            onRetry = onRetry,
            onDismiss = { setBannerVisible(false); onDismiss?.invoke() },
            tokens = tokens
        )
    }

    // Inline indicator (always shown when offline)
    if (config.showInlineIndicator && networkState !is NetworkState.Online) {
        InlineOfflineIndicator(
            networkState = networkState,
            config = config,
            onRetry = onRetry,
            tokens = tokens
        )
    }
}

/**
 * Offline banner - full width banner at top/bottom
 */
@Composable
private fun OfflineBanner(
    networkState: NetworkState,
    config: OfflineIndicatorConfig,
    onRetry: (() -> Unit)?,
    onDismiss: () -> Unit,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val message: String
    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val backgroundColor: androidx.compose.ui.graphics.Color
    val textColor: androidx.compose.ui.graphics.Color
    val actionColor: androidx.compose.ui.graphics.Color

    when (networkState) {
        is NetworkState.Offline -> {
            message = "You're offline. Changes will sync when reconnected."
            icon = Icons.Default.WifiOff
            backgroundColor = SemanticColors.warningContainer()
            textColor = SemanticColors.onWarningContainer()
            actionColor = SemanticColors.warning()
        }
        is NetworkState.Connecting -> {
            message = "Reconnecting... Attempt ${networkState.attempt}/${config.maxRetryAttempts}"
            icon = Icons.Default.Sync
            backgroundColor = SemanticColors.infoContainer()
            textColor = SemanticColors.onInfoContainer()
            actionColor = SemanticColors.info()
        }
        is NetworkState.Limited -> {
            message = networkState.reason
            icon = Icons.Default.CloudQueue
            backgroundColor = SemanticColors.infoContainer()
            textColor = SemanticColors.onInfoContainer()
            actionColor = SemanticColors.info()
        }
        else -> {
            message = ""
            icon = Icons.Default.Wifi
            backgroundColor = Color.Transparent
            textColor = Color.Transparent
            actionColor = Color.Transparent
        }
    }

    val animatedHeight = animateDpAsState(
        targetValue = if (message.isNotEmpty()) tokens.appBarHeight else 0.dp,
        animationSpec = spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium),
        label = "banner_height"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedHeight.value)
            .background(backgroundColor)
            .clip(RoundedCornerShape(0.dp, 0.dp, tokens.radiusM, tokens.radiusM))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(tokens.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = actionColor,
                modifier = Modifier.size(tokens.iconL)
            )

            Text(
                text = message,
                style = TypographyStyles.bodyMedium(),
                color = textColor,
                modifier = Modifier.weight(1f)
            )

            if (config.showRetryButton && (networkState is NetworkState.Offline || networkState is NetworkState.Limited)) {
                Button(
                    onClick = onRetry ?: { },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = actionColor,
                        contentColor = if (actionColor == SemanticColors.warning()) SemanticColors.onWarning() else SemanticColors.onPrimary()
                    ),
                    shape = RoundedCornerShape(tokens.radiusM)
                ) {
                    Text(text = "Retry", style = TypographyStyles.labelMedium(), fontWeight = FontWeight.Medium)
                }
            }

            if (config.dismissible) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = textColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(tokens.iconM)
                    )
                }
            }
        }
    }
}

/**
 * Inline offline indicator - smaller, for within content
 */
@Composable
fun InlineOfflineIndicator(
    networkState: NetworkState = rememberNetworkState(),
    config: OfflineIndicatorConfig = OfflineIndicatorConfig(),
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens = rememberResponsiveSpacingTokens()
) {
    val message: String
    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val backgroundColor: androidx.compose.ui.graphics.Color
    val textColor: androidx.compose.ui.graphics.Color

    when (networkState) {
        is NetworkState.Offline -> {
            message = "Offline"
            icon = Icons.Default.WifiOff
            backgroundColor = SemanticColors.warningContainer()
            textColor = SemanticColors.onWarningContainer()
        }
        is NetworkState.Connecting -> {
            message = "Reconnecting..."
            icon = Icons.Default.Sync
            backgroundColor = SemanticColors.infoContainer()
            textColor = SemanticColors.onInfoContainer()
        }
        is NetworkState.Limited -> {
            message = "Limited"
            icon = Icons.Default.CloudQueue
            backgroundColor = SemanticColors.infoContainer()
            textColor = SemanticColors.onInfoContainer()
        }
        is NetworkState.Online -> {
            if (config.showConnectionType) {
                message = "Online (${networkState.connectionType.name})"
                icon = Icons.Default.Wifi
                backgroundColor = SemanticColors.successContainer()
                textColor = SemanticColors.onSuccessContainer()
            } else {
                message = ""
                icon = Icons.Default.Wifi
                backgroundColor = Color.Transparent
                textColor = Color.Transparent
            }
        }
    }

    if (message.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(tokens.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.xs)
    ) {
        Box(
            modifier = Modifier
                .padding(tokens.xs)
                .background(backgroundColor, RoundedCornerShape(tokens.radiusS))
        ) {
            Row(
                modifier = Modifier.padding(tokens.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.xs)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(tokens.iconS)
                )
                Text(
                    text = message,
                    style = TypographyStyles.labelSmall(),
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
            }
        }

        if (config.showRetryButton && (networkState is NetworkState.Offline || networkState is NetworkState.Limited)) {
            androidx.compose.material3.TextButton(
                onClick = onRetry ?: { },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    contentColor = textColor
                )
            ) {
                Text(text = "Retry", style = TypographyStyles.labelSmall())
            }
        }
    }
}

/**
 * Compact offline indicator - just an icon with badge
 */
@Composable
fun CompactOfflineIndicator(
    networkState: NetworkState = rememberNetworkState(),
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val tint: androidx.compose.ui.graphics.Color
    val badge: String

    when (networkState) {
        is NetworkState.Offline -> {
            icon = Icons.Default.WifiOff
            tint = SemanticColors.error()
            badge = "!"
        }
        is NetworkState.Connecting -> {
            icon = Icons.Default.Sync
            tint = SemanticColors.info()
            badge = ""
        }
        is NetworkState.Limited -> {
            icon = Icons.Default.CloudQueue
            tint = SemanticColors.warning()
            badge = "~"
        }
        is NetworkState.Online -> {
            icon = Icons.Default.Wifi
            tint = SemanticColors.success()
            badge = ""
        }
    }

    Box(
        modifier = modifier
            .size(tokens.iconL)
            .padding(tokens.xs)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = networkState.toString(),
            tint = tint,
            modifier = Modifier.size(tokens.iconL)
        )

        if (badge.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .background(SemanticColors.error(), RoundedCornerShape(tokens.radiusFull)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    style = TypographyStyles.labelSmall(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onError(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Network-aware content wrapper - shows offline state for specific content
 */
@Composable
fun NetworkAwareContent(
    networkState: NetworkState = rememberNetworkState(),
    onlineContent: @Composable () -> Unit,
    offlineContent: @Composable () -> Unit = { OfflineContent() },
    loadingContent: @Composable () -> Unit = { LoadingContent() }
) {
    when (networkState) {
        is NetworkState.Online -> onlineContent()
        is NetworkState.Offline -> offlineContent()
        is NetworkState.Connecting -> loadingContent()
        is NetworkState.Limited -> onlineContent() // Show content but with indicator
    }
}

/**
 * Default offline content
 */
@Composable
fun OfflineContent(
    title: String = "You're offline",
    message: String = "Check your connection and try again",
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    androidx.compose.material3.Card(
        modifier = modifier.fillMaxWidth().padding(tokens.m),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1)
    ) {
        com.resb.agencyonline.ui.components.EmptyOfflineState(
            onRetry = onRetry ?: { },
            modifier = Modifier.padding(tokens.l)
        )
    }
}

/**
 * Default loading content
 */
@Composable
fun LoadingContent(
    message: String = "Reconnecting...",
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    androidx.compose.material3.Card(
        modifier = modifier.fillMaxWidth().padding(tokens.m),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1)
    ) {
        com.resb.agencyonline.ui.components.LoadingState(
            message = message,
            modifier = Modifier.padding(tokens.xl)
        )
    }
}

/**
 * Sync status indicator - shows last sync time and pending changes
 */
@Composable
fun SyncStatusIndicator(
    lastSyncTime: Long? = null,
    pendingChanges: Int = 0,
    isSyncing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val text: String
    val tint: androidx.compose.ui.graphics.Color

    when {
        isSyncing -> {
            icon = Icons.Default.Sync
            text = "Syncing..."
            tint = SemanticColors.info()
        }
        pendingChanges > 0 -> {
            icon = Icons.Default.CloudQueue
            text = "$pendingChanges pending"
            tint = SemanticColors.warning()
        }
        lastSyncTime != null -> {
            icon = Icons.Default.CloudOff
            text = "Synced ${formatTimeAgo(lastSyncTime)}"
            tint = SemanticColors.success()
        }
        else -> {
            icon = Icons.Default.CloudOff
            text = "Never synced"
            tint = SemanticColors.onSurfaceVariant()
        }
    }

    Row(
        modifier = modifier.padding(tokens.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.xs)
    ) {
        if (isSyncing) {
            AnimatedVisibility(
                visible = true
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Syncing",
                    tint = tint,
                    modifier = Modifier
                        .size(tokens.iconM)
                        .rotate(animateFloatAsState(
                            targetValue = 360f,
                            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                animation = androidx.compose.animation.core.tween(1000),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                            ),
                            label = "rotate_animation"
                        ).value)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(tokens.iconM)
            )
        }

        Text(
            text = text,
            style = TypographyStyles.bodySmall(),
            color = tint
        )
    }
}

private fun formatTimeAgo(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000 -> "just now"
        diff < 3_600_000 -> "${diff / 60_000} min ago"
        diff < 86_400_000 -> "${diff / 3_600_000} hr ago"
        else -> "${diff / 86_400_000} days ago"
    }
}

/**
 * Network state holder using ConnectivityManager
 * In production, this would use a proper network callback
 */
@Composable
fun rememberNetworkState(): NetworkState {
    val context = LocalContext.current
    val (networkState, setNetworkState) = remember { mutableStateOf<NetworkState>(NetworkState.Online()) }
    val scope = remember { CoroutineScope(Dispatchers.IO) }
    val job = remember { Job() }

    DisposableEffect(key1 = context) {
        // Start network monitoring
        scope.launch(job) {
            while (true) {
                val isOnline = checkConnectivity(context)
                val newState = if (isOnline) {
                    NetworkState.Online(getConnectionType(context))
                } else {
                    NetworkState.Offline(System.currentTimeMillis())
                }

                // Update on main thread
                Snapshot.sendApplyNotifications()
                setNetworkState(newState)

                delay(5000) // Check every 5 seconds
            }
        }

        onDispose {
            job.cancel()
        }
    }

    return networkState
}

/**
 * Check network connectivity
 */
private fun checkConnectivity(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork
    val capabilities = connectivityManager.getNetworkCapabilities(network)
    return capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
           capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true ||
           capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
}

/**
 * Get connection type
 */
private fun getConnectionType(context: Context): NetworkState.ConnectionType {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork
    val capabilities = connectivityManager.getNetworkCapabilities(network)

    return when {
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> NetworkState.ConnectionType.WIFI
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> NetworkState.ConnectionType.MOBILE
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> NetworkState.ConnectionType.ETHERNET
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> NetworkState.ConnectionType.VPN
        else -> NetworkState.ConnectionType.UNKNOWN
    }
}