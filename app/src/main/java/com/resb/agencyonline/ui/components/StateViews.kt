package com.resb.agencyonline.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.Dimensions
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.SpacingTokens
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens

/**
 * Unified State View Components for AgencyOnline
 * Provides consistent Empty, Error, Loading, and Success states across the app.
 * All components use semantic colors and responsive spacing.
 */

// ==================== EMPTY STATE ====================

/**
 * Empty state view with illustration, title, description, and optional action.
 *
 * @param icon Custom icon (defaults to SearchOff)
 * @param title Main message
 * @param description Optional detailed explanation
 * @param actionButton Optional action button (text + onClick)
 * @param modifier Modifier for layout
 */
@Composable
fun EmptyState(
    icon: ImageVector = Icons.Default.SearchOff,
    title: String,
    description: String? = null,
    actionButton: ActionButton? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val spacing = tokens.m

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Icon container with subtle background
        Box(
            modifier = Modifier
                .size(tokens.iconXXL * 2)
                .clip(CircleShape)
                .background(SemanticColors.surfaceContainer()),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SemanticColors.onSurfaceVariant(),
                modifier = Modifier.size(tokens.iconXXL)
            )
        }

        // Title
        Text(
            text = title,
            style = TypographyStyles.titleLarge(),
            fontWeight = FontWeight.Bold,
            color = SemanticColors.onSurface(),
            textAlign = TextAlign.Center
        )

        // Description
        description?.let {
            Text(
                text = it,
                style = TypographyStyles.bodyMedium(),
                color = SemanticColors.onSurfaceVariant(),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Action button
        actionButton?.let { btn ->
            Button(
                onClick = btn.onClick,
                modifier = Modifier.padding(top = spacing),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = SemanticColors.primary()
                )
            ) {
                Text(
                    text = btn.text,
                    style = TypographyStyles.labelLarge(),
                    color = SemanticColors.onPrimary()
                )
            }
        }
    }
}

/**
 * Specialized empty states for common scenarios
 */
@Composable
fun EmptySearchState(
    query: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyState(
        icon = Icons.Default.SearchOff,
        title = "No results for \"$query\"",
        description = "Try adjusting your search or filters",
        actionButton = ActionButton("Clear search", onClear),
        modifier = modifier
    )
}

@Composable
fun EmptyListState(
    title: String = "No items found",
    description: String? = "Pull to refresh or check back later",
    actionButton: ActionButton? = null,
    modifier: Modifier = Modifier
) {
    EmptyState(
        icon = Icons.Default.SearchOff,
        title = title,
        description = description,
        actionButton = actionButton,
        modifier = modifier
    )
}

@Composable
fun EmptyCartState(
    onStartShopping: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyState(
        icon = Icons.Default.ShoppingCart,
        title = "Your cart is empty",
        description = "Add items to get started",
        actionButton = ActionButton("Start shopping", onStartShopping),
        modifier = modifier
    )
}

@Composable
fun EmptyOfflineState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyState(
        icon = Icons.Default.WifiOff,
        title = "You're offline",
        description = "Check your connection and try again",
        actionButton = ActionButton("Try again", onRetry),
        modifier = modifier
    )
}

@Composable
fun EmptyPermissionsState(
    title: String = "Permission required",
    description: String,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyState(
        icon = Icons.Default.Error,
        title = title,
        description = description,
        actionButton = ActionButton("Grant permission", onGrant),
        modifier = modifier
    )
}

data class ActionButton(val text: String, val onClick: () -> Unit)


// ==================== ERROR STATE ====================

/**
 * Error state view with error icon, message, and retry action.
 *
 * @param message Error message to display
 * @param onRetry Optional retry action
 * @param onDismiss Optional dismiss action
 * @param modifier Modifier for layout
 */
@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val spacing = tokens.m

    Card(
        modifier = modifier.fillMaxWidth().padding(spacing),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = SemanticColors.errorContainer(),
            contentColor = SemanticColors.onErrorContainer()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1)
    ) {
        Column(
            modifier = Modifier.padding(tokens.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tokens.s)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    tint = SemanticColors.error(),
                    modifier = Modifier.size(tokens.iconL)
                )
            }

            Text(
                text = message,
                style = TypographyStyles.bodyMedium(),
                color = SemanticColors.onErrorContainer(),
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                onRetry?.let {
                    Button(
                        onClick = it,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = SemanticColors.error()
                        )
                    ) {
                        Text(
                            text = "Retry",
                            style = TypographyStyles.labelLarge(),
                            color = SemanticColors.onError()
                        )
                    }
                }

                onDismiss?.let {
                    androidx.compose.material3.TextButton(
                        onClick = it
                    ) {
                        Text(
                            text = "Dismiss",
                            style = TypographyStyles.labelLarge(),
                            color = SemanticColors.onErrorContainer()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Inline error message for forms and inline validation
 */
@Composable
fun InlineError(
    message: String,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.m, vertical = tokens.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Error",
            tint = SemanticColors.error(),
            modifier = Modifier
                .size(tokens.iconS)
                .padding(end = tokens.xs)
        )
        Text(
            text = message,
            style = TypographyStyles.bodySmall(),
            color = SemanticColors.error()
        )
    }
}


// ==================== LOADING STATE ====================

/**
 * Full-screen loading indicator with optional message.
 */
@Composable
fun LoadingState(
    message: String? = null,
    indeterminate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val spacing = tokens.m

    Column(
        modifier = modifier.fillMaxSize().padding(spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        if (indeterminate) {
            CircularProgressIndicator(
                modifier = Modifier.size(tokens.iconXL),
                color = SemanticColors.primary(),
                strokeWidth = 4.dp
            )
        } else {
            LinearProgressIndicator(
                progress = 0.5f,
                modifier = Modifier.fillMaxWidth(),
                color = SemanticColors.primary(),
                trackColor = SemanticColors.surfaceVariant()
            )
        }

        message?.let {
            Text(
                text = it,
                style = TypographyStyles.bodyMedium(),
                color = SemanticColors.onSurfaceVariant(),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Skeleton loader for list items and cards.
 * Shows placeholder shapes while content loads.
 */
@Composable
fun SkeletonLoader(
    itemCount: Int = 5,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(tokens.m),
        verticalArrangement = Arrangement.spacedBy(tokens.s)
    ) {
        items(itemCount) {
            SkeletonCard()
        }
    }
}

@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val shimmerAlpha = rememberShimmerAlpha()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = SemanticColors.surfaceVariant().copy(alpha = shimmerAlpha)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tokens.m)
                .height(tokens.cardMinHeight)
        ) {
            // Title skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .width(120.dp)
                    .background(SemanticColors.surfaceVariant().copy(alpha = shimmerAlpha))
            )

            Spacer(modifier = Modifier.height(tokens.xs))

            // Subtitle skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .width(80.dp)
                    .background(SemanticColors.surfaceVariant().copy(alpha = shimmerAlpha))
            )

            Spacer(modifier = Modifier.height(tokens.s))

            // Content lines skeleton
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .width(if (index == 2) 60.dp else 160.dp)
                        .background(SemanticColors.surfaceVariant().copy(alpha = shimmerAlpha))
                )
                if (index < 2) {
                    Spacer(modifier = Modifier.height(tokens.xs))
                }
            }
        }
    }
}

@Composable
fun rememberShimmerAlpha(): Float {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "")
    val animatedFloat = infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, delayMillis = 0),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "shimmer"
    )
    return animatedFloat.value
}

@Composable
fun SkeletonAvatar(
    size: androidx.compose.ui.unit.Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val shimmerAlpha = rememberShimmerAlpha()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(SemanticColors.surfaceVariant().copy(alpha = shimmerAlpha)),
        contentAlignment = Alignment.Center
    ) {}
}

@Composable
fun SkeletonText(
    lines: Int = 1,
    modifier: Modifier = Modifier
) {
    val shimmerAlpha = rememberShimmerAlpha()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(lines) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .width(if (it == lines - 1) 120.dp else 200.dp)
                    .background(SemanticColors.surfaceVariant().copy(alpha = shimmerAlpha))
            )
        }
    }
}


// ==================== SUCCESS STATE ====================

/**
 * Success state view for completed actions.
 */
@Composable
fun SuccessState(
    title: String,
    description: String? = null,
    onContinue: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val spacing = tokens.m

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        Box(
            modifier = Modifier
                .size(tokens.iconXXL * 2)
                .clip(CircleShape)
                .background(SemanticColors.successContainer()),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = SemanticColors.success(),
                modifier = Modifier.size(tokens.iconXXL)
            )
        }

        Text(
            text = title,
            style = TypographyStyles.titleLarge(),
            fontWeight = FontWeight.Bold,
            color = SemanticColors.onSurface(),
            textAlign = TextAlign.Center
        )

        description?.let {
            Text(
                text = it,
                style = TypographyStyles.bodyMedium(),
                color = SemanticColors.onSurfaceVariant(),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        onContinue?.let {
            Button(
                onClick = it,
                modifier = Modifier.padding(top = spacing),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = SemanticColors.success()
                )
            ) {
                Text(
                    text = "Continue",
                    style = TypographyStyles.labelLarge(),
                    color = SemanticColors.onSuccess()
                )
            }
        }
    }
}


// ==================== INFO STATE ====================

/**
 * Informational state for hints, tips, and non-critical messages.
 */
@Composable
fun InfoState(
    title: String,
    description: String? = null,
    actionButton: ActionButton? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val spacing = tokens.m

    Card(
        modifier = modifier.fillMaxWidth().padding(spacing),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = SemanticColors.infoContainer(),
            contentColor = SemanticColors.onInfoContainer()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1)
    ) {
        Row(
            modifier = Modifier.padding(tokens.m),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = SemanticColors.info(),
                modifier = Modifier
                    .size(tokens.iconL)
                    .padding(top = tokens.xs)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tokens.xs)
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.titleMedium(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onInfoContainer()
                )
                description?.let {
                    Text(
                        text = it,
                        style = TypographyStyles.bodyMedium(),
                        color = SemanticColors.onInfoContainer().copy(alpha = 0.8f)
                    )
                }
                actionButton?.let { btn ->
                    Button(
                        onClick = btn.onClick,
                        modifier = Modifier.padding(top = tokens.xs),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = SemanticColors.info()
                        )
                    ) {
                        Text(
                            text = btn.text,
                            style = TypographyStyles.labelMedium(),
                            color = SemanticColors.onInfo()
                        )
                    }
                }
            }
        }
    }
}