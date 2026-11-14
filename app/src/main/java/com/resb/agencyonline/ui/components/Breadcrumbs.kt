package com.resb.agencyonline.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens

/**
 * Breadcrumbs Component for AgencyOnline
 * Provides hierarchical navigation with home, separators, and current page indication.
 * Supports truncation, clickable items, icons, and responsive behavior.
 */

/**
 * Breadcrumb item data
 */
data class BreadcrumbItem(
    val label: String,
    val route: String? = null,           // Navigation route (null = current page)
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val contentDescription: String? = null,
    val isEnabled: Boolean = true
)

/**
 * Breadcrumbs configuration
 */
data class BreadcrumbsConfig(
    val maxVisibleItems: Int = 5,        // Max items before truncation
    val showHomeIcon: Boolean = true,    // Show home as first item
    val homeLabel: String = "Home",
    val homeRoute: String = "/",
    val separator: BreadcrumbSeparator = BreadcrumbSeparator.Chevron,
    val truncationMode: TruncationMode = TruncationMode.CollapseMiddle,
    val itemMaxWidth: Int = 150,         // Max width per item in dp
    val showCurrentPageMarker: Boolean = true
)

/**
 * Breadcrumb separator type - sealed class for extensibility
 */
sealed interface BreadcrumbSeparator {
    object Chevron : BreadcrumbSeparator
    object Slash : BreadcrumbSeparator
    object Arrow : BreadcrumbSeparator
    object Dot : BreadcrumbSeparator
    @Suppress("UNUSED_PARAMETER")
    class Custom(val content: @Composable () -> Unit) : BreadcrumbSeparator
}

enum class TruncationMode {
    CollapseMiddle,   // Show first/last, collapse middle
    CollapseStart,    // Show last N items
    CollapseEnd,      // Show first N items
    Dropdown,         // Show dropdown for collapsed items
    None              // No truncation
}

/**
 * Main Breadcrumbs component
 *
 * @param items List of breadcrumb items (current page should be last with route = null)
 * @param config Configuration options
 * @param onItemClick Callback when a breadcrumb item is clicked
 * @param modifier Modifier for the container
 */
@Composable
fun Breadcrumbs(
    items: List<BreadcrumbItem>,
    config: BreadcrumbsConfig = BreadcrumbsConfig(),
    onItemClick: ((BreadcrumbItem, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    // Build full items list with home if enabled
    val allItems = buildFullItems(items, config)

    // Apply truncation
    val displayItems = applyTruncation(allItems, config, tokens)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.xs)
    ) {
        displayItems.forEachIndexed { index, displayItem ->
            when (displayItem) {
                is DisplayItem.Breadcrumb -> {
                    BreadcrumbItemView(
                        item = displayItem.item,
                        index = displayItem.originalIndex,
                        isLast = displayItem.originalIndex == allItems.lastIndex,
                        isFirst = displayItem.originalIndex == 0,
                        config = config,
                        onClick = { onItemClick?.invoke(displayItem.item, displayItem.originalIndex) },
                        tokens = tokens
                    )
                }
                is DisplayItem.Separator -> {
                    BreadcrumbSeparatorView(
                        separator = config.separator,
                        tokens = tokens
                    )
                }
                is DisplayItem.TruncationIndicator -> {
                    TruncationIndicator(
                        hiddenCount = displayItem.hiddenCount,
                        onClick = displayItem.onClick,
                        tokens = tokens
                    )
                }
            }
        }
    }
}

/**
 * Display item types for rendered breadcrumbs
 */
sealed interface DisplayItem {
    data class Breadcrumb(
        val item: BreadcrumbItem,
        val originalIndex: Int
    ) : DisplayItem

    data class Separator(
        val separator: BreadcrumbSeparator
    ) : DisplayItem

    data class TruncationIndicator(
        val hiddenCount: Int,
        val onClick: (() -> Unit)?
    ) : DisplayItem
}

/**
 * Build full items list including home
 */
private fun buildFullItems(
    items: List<BreadcrumbItem>,
    config: BreadcrumbsConfig
): List<BreadcrumbItem> {
    val mutableItems = mutableListOf<BreadcrumbItem>()

    if (config.showHomeIcon) {
        mutableItems.add(
            BreadcrumbItem(
                label = config.homeLabel,
                route = config.homeRoute,
                icon = Icons.Default.Home,
                contentDescription = "Go to home"
            )
        )
    }

    mutableItems.addAll(items)
    return mutableItems
}

/**
 * Apply truncation based on config
 */
private fun applyTruncation(
    items: List<BreadcrumbItem>,
    config: BreadcrumbsConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
): List<DisplayItem> {
    if (items.size <= config.maxVisibleItems || config.truncationMode == TruncationMode.None) {
        return buildDisplayItems(items, config, 0, items.size)
    }

    return when (config.truncationMode) {
        TruncationMode.CollapseMiddle -> {
            val firstCount = 2
            val lastCount = config.maxVisibleItems - firstCount - 1 // -1 for truncation indicator
            val hiddenCount = items.size - firstCount - lastCount

            val result = mutableListOf<DisplayItem>()
            result.addAll(buildDisplayItems(items, config, 0, firstCount))
            result.add(DisplayItem.TruncationIndicator(hiddenCount, null))
            result.addAll(buildDisplayItems(items, config, items.size - lastCount, items.size))
            result
        }
        TruncationMode.CollapseStart -> {
            val visibleCount = config.maxVisibleItems - 1 // -1 for truncation indicator
            val hiddenCount = items.size - visibleCount

            val result = mutableListOf<DisplayItem>()
            result.add(DisplayItem.TruncationIndicator(hiddenCount, null))
            result.addAll(buildDisplayItems(items, config, items.size - visibleCount, items.size))
            result
        }
        TruncationMode.CollapseEnd -> {
            val visibleCount = config.maxVisibleItems - 1
            val hiddenCount = items.size - visibleCount

            val result = mutableListOf<DisplayItem>()
            result.addAll(buildDisplayItems(items, config, 0, visibleCount))
            result.add(DisplayItem.TruncationIndicator(hiddenCount, null))
            result
        }
        TruncationMode.Dropdown -> {
            // For dropdown mode, show first N-1 items and a dropdown for the rest
            val visibleCount = config.maxVisibleItems - 1
            val hiddenCount = items.size - visibleCount

            val result = mutableListOf<DisplayItem>()
            result.addAll(buildDisplayItems(items, config, 0, visibleCount))
            result.add(DisplayItem.TruncationIndicator(hiddenCount, null)) // Dropdown handled in indicator
            result
        }
        else -> buildDisplayItems(items, config, 0, items.size)
    }
}

/**
 * Build display items with separators
 */
private fun buildDisplayItems(
    items: List<BreadcrumbItem>,
    config: BreadcrumbsConfig,
    startIndex: Int,
    endIndex: Int
): List<DisplayItem> {
    val result = mutableListOf<DisplayItem>()

    for (i in startIndex until endIndex) {
        result.add(DisplayItem.Breadcrumb(items[i], i))

        // Add separator after each item except the last
        if (i < endIndex - 1 && i < items.lastIndex) {
            result.add(DisplayItem.Separator(config.separator))
        }
    }

    return result
}

/**
 * Individual breadcrumb item view
 */
@Composable
private fun BreadcrumbItemView(
    item: BreadcrumbItem,
    index: Int,
    isLast: Boolean,
    isFirst: Boolean,
    config: BreadcrumbsConfig,
    onClick: (() -> Unit)?,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val isCurrentPage = item.route == null
    val isClickable = item.route != null && item.isEnabled

    val textColor = when {
        !item.isEnabled -> SemanticColors.onSurfaceVariant().copy(alpha = 0.4f)
        isCurrentPage -> SemanticColors.onSurface()
        else -> SemanticColors.primary()
    }

    val fontWeight = if (isCurrentPage) FontWeight.Medium else FontWeight.Normal

    val containerColor = when {
        !item.isEnabled -> Color.Transparent
        isCurrentPage -> Color.Transparent
        else -> SemanticColors.primaryContainer()
    }

    // Current page marker
    val showMarker = config.showCurrentPageMarker && isCurrentPage && !isFirst

    val rowModifier = Modifier
        .widthIn(max = config.itemMaxWidth.dp)
        .padding(vertical = tokens.xs, horizontal = tokens.s)
        .let { modifier ->
            if (isClickable) {
                modifier
                    .background(containerColor, RoundedCornerShape(tokens.radiusS))
                    .clickable { onClick?.invoke() }
            } else {
                modifier
            }
        }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.xs)
    ) {
        // Icon
        item.icon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(tokens.iconS)
            )
        }

        // Label
        Text(
            text = item.label,
            style = TypographyStyles.labelMedium(),
            fontWeight = fontWeight,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Current page indicator
        if (showMarker) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(RoundedCornerShape(tokens.radiusFull))
                    .background(SemanticColors.primary())
            )
        }
    }
}

/**
 * Breadcrumb separator view
 */
@Composable
private fun BreadcrumbSeparatorView(
    separator: BreadcrumbSeparator,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    when (separator) {
        is BreadcrumbSeparator.Chevron -> {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = SemanticColors.onSurfaceVariant().copy(alpha = 0.5f),
                modifier = Modifier
                    .size(tokens.iconS)
                    .padding(horizontal = tokens.xs)
            )
        }
        is BreadcrumbSeparator.Slash -> {
            Text(
                text = "/",
                style = TypographyStyles.labelMedium(),
                color = SemanticColors.onSurfaceVariant().copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = tokens.xs)
            )
        }
        is BreadcrumbSeparator.Arrow -> {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = null,
                tint = SemanticColors.onSurfaceVariant().copy(alpha = 0.5f),
                modifier = Modifier
                    .size(tokens.iconS)
                    .padding(horizontal = tokens.xs)
            )
        }
        is BreadcrumbSeparator.Dot -> {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(RoundedCornerShape(tokens.radiusFull))
                    .background(SemanticColors.onSurfaceVariant().copy(alpha = 0.5f))
                    .padding(horizontal = tokens.s)
            )
        }
        is BreadcrumbSeparator.Custom -> {
            separator.content()
        }
    }
}

/**
 * Truncation indicator (ellipsis or dropdown)
 */
@Composable
private fun TruncationIndicator(
    hiddenCount: Int,
    onClick: (() -> Unit)?,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val clickable = onClick != null

    Box(
        modifier = Modifier
            .padding(horizontal = tokens.xs)
            .height(48.dp), // Use fixed height instead of tokens.listItemHeight
        contentAlignment = Alignment.Center
    ) {
        if (clickable) {
            androidx.compose.material3.TextButton(
                onClick = onClick,
                modifier = Modifier
                    .padding(horizontal = tokens.s)
                    .height(36.dp), // Use fixed height instead of tokens.buttonHeightSmall
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = SemanticColors.surfaceContainer()
                )
            ) {
                Text(
                    text = "··· $hiddenCount",
                    style = TypographyStyles.labelSmall(),
                    color = SemanticColors.onSurfaceVariant()
                )
            }
        } else {
            Text(
                text = "···",
                style = TypographyStyles.labelMedium(),
                color = SemanticColors.onSurfaceVariant().copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = tokens.s)
            )
        }
    }
}

/**
 * Simple breadcrumbs for basic use cases
 */
@Composable
fun SimpleBreadcrumbs(
    items: List<String>,
    currentPage: String,
    separator: Char = '/',
    onItemClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val breadcrumbItems = items.mapIndexed { index, label ->
        BreadcrumbItem(
            label = label,
            route = if (index < items.lastIndex) "/$label" else null
        )
    } + BreadcrumbItem(label = currentPage, route = null)

    Breadcrumbs(
        items = breadcrumbItems,
        config = BreadcrumbsConfig(
            showHomeIcon = false,
            separator = BreadcrumbSeparator.Custom {
                Text(
                    text = separator.toString(),
                    style = TypographyStyles.labelMedium(),
                    color = SemanticColors.onSurfaceVariant().copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = tokens.xs)
                )
            }
        ),
        onItemClick = { _, index -> onItemClick?.invoke(index) },
        modifier = modifier
    )
}

/**
 * Hierarchical breadcrumbs with home and structured paths
 */
@Composable
fun HierarchicalBreadcrumbs(
    path: List<String>,
    currentPage: String,
    onNavigate: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Breadcrumbs(
        items = path.mapIndexed { index, segment ->
            BreadcrumbItem(
                label = segment,
                route = if (index < path.lastIndex) "/${path.take(index + 1).joinToString("/")}" else null
            )
        } + BreadcrumbItem(label = currentPage, route = null),
        config = BreadcrumbsConfig(
            maxVisibleItems = 6,
            truncationMode = TruncationMode.CollapseMiddle
        ),
        onItemClick = { _, index -> onNavigate?.invoke(index) },
        modifier = modifier
    )
}

/**
 * Breadcrumb with dropdown menu for truncated items
 */
@Composable
fun BreadcrumbsWithDropdown(
    items: List<BreadcrumbItem>,
    config: BreadcrumbsConfig = BreadcrumbsConfig(
        truncationMode = TruncationMode.Dropdown
    ),
    onItemClick: ((BreadcrumbItem, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // This would need a dropdown menu implementation
    // For now, use standard breadcrumbs
    Breadcrumbs(
        items = items,
        config = config.copy(truncationMode = TruncationMode.CollapseMiddle),
        onItemClick = onItemClick,
        modifier = modifier
    )
}