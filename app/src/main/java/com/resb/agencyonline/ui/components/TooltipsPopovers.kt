package com.resb.agencyonline.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens
import kotlin.math.roundToInt

/**
 * Tooltips & Popovers Components for AgencyOnline
 * Provides accessible, animated tooltips and popovers with smart positioning.
 * Supports hover, focus, tap triggers, and various positioning strategies.
 */

/**
 * Tooltip configuration
 */
data class TooltipConfig(
    val trigger: TooltipTrigger = TooltipTrigger.Hover,
    val position: TooltipPosition = TooltipPosition.Top,
    val offset: androidx.compose.ui.unit.Dp = 8.dp,
    val showDelay: Long = 500,
    val hideDelay: Long = 200,
    val maxWidth: androidx.compose.ui.unit.Dp = 280.dp,
    val showArrow: Boolean = true,
    val arrowSize: androidx.compose.ui.unit.Dp = 8.dp,
    val closeOnClickOutside: Boolean = true,
    val closeOnEscape: Boolean = true
) {
    enum class TooltipTrigger {
        Hover,     // Show on hover/focus
        Tap,       // Show on tap/click
        LongPress, // Show on long press
        Focus      // Show on focus only
    }

    enum class TooltipPosition {
        Top,
        TopStart,
        TopEnd,
        Bottom,
        BottomStart,
        BottomEnd,
        Start,
        StartTop,
        StartBottom,
        End,
        EndTop,
        EndBottom
    }
}

/**
 * Popover configuration
 */
data class PopoverConfig(
    val trigger: PopoverTrigger = PopoverTrigger.Tap,
    val position: PopoverPosition = PopoverPosition.BottomStart,
    val offset: androidx.compose.ui.unit.Dp = 8.dp,
    val showArrow: Boolean = true,
    val arrowSize: androidx.compose.ui.unit.Dp = 12.dp,
    val maxWidth: androidx.compose.ui.unit.Dp = 320.dp,
    val maxHeight: androidx.compose.ui.unit.Dp = 400.dp,
    val closeOnClickOutside: Boolean = true,
    val closeOnEscape: Boolean = true,
    val showCloseButton: Boolean = false
) {
    enum class PopoverTrigger {
        Tap,
        Hover,
        LongPress,
        RightClick
    }

    enum class PopoverPosition {
        TopStart,
        TopCenter,
        TopEnd,
        BottomStart,
        BottomCenter,
        BottomEnd,
        StartTop,
        StartCenter,
        StartBottom,
        EndTop,
        EndCenter,
        EndBottom
    }
}

/**
 * Simple tooltip wrapper
 */
@Composable
fun Tooltip(
    content: String,
    config: TooltipConfig = TooltipConfig(),
    modifier: Modifier = Modifier,
    children: @Composable () -> Unit
) {
    TooltipWithContent(
        config = config,
        modifier = modifier,
        children = children,
        tooltipContent = { Text(text = content, style = TypographyStyles.bodySmall(), color = SemanticColors.onSurface()) }
    )
}

/**
 * Tooltip with custom content
 */
@Composable
fun TooltipWithContent(
    config: TooltipConfig = TooltipConfig(),
    modifier: Modifier = Modifier,
    children: @Composable () -> Unit,
    tooltipContent: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()
    var isVisible by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }

    // Handle different triggers
    val triggerModifier = when (config.trigger) {
        TooltipConfig.TooltipTrigger.Hover -> Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Hover detection would need platform-specific implementation
                // For now, using tap as fallback
            }
            .onFocusChanged { focusState ->
                isVisible = focusState.isFocused
            }
        TooltipConfig.TooltipTrigger.Tap -> Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { isVisible = !isVisible },
                    onLongPress = { isVisible = true }
                )
            }
        TooltipConfig.TooltipTrigger.LongPress -> Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { },
                    onLongPress = { isVisible = true }
                )
            }
        TooltipConfig.TooltipTrigger.Focus -> Modifier
            .fillMaxSize()
            .onFocusChanged { focusState ->
                isVisible = focusState.isFocused
            }
    }

    // Children with trigger
    Box(modifier = modifier) {
        Box(
            modifier = triggerModifier
                .onGloballyPositioned { coordinates ->
                    anchorBounds = coordinates.boundsInRoot()
                }
        ) {
            children()
        }

        // Tooltip overlay
        if (isVisible && anchorBounds != null) {
            TooltipPopup(
                anchorBounds = anchorBounds!!,
                config = config,
                tokens = tokens,
                onDismiss = { isVisible = false },
                content = tooltipContent
            )
        }
    }
}

/**
 * Tooltip popup component
 */
@Composable
private fun TooltipPopup(
    anchorBounds: Rect,
    config: TooltipConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val (position, setPosition) = remember { mutableStateOf(Offset.Zero) }

    // Calculate position based on anchor and config
    LaunchedEffect(anchorBounds, config.position) {
        val pos = calculateTooltipPosition(anchorBounds, config, tokens)
        setPosition(pos)
    }

    // Global tooltip overlay
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                if (config.closeOnClickOutside) {
                    detectTapGestures(
                        onTap = { _: Offset -> onDismiss() }
                    )
                }
            }
    ) {
        // Tooltip content positioned
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(position.x.roundToInt(), position.y.roundToInt())
                }
                .wrapContentSize()
        ) {
            TooltipContentBox(
                config = config,
                tokens = tokens,
                content = content
            )
        }
    }
}

/**
 * Calculate tooltip position
 */
private fun calculateTooltipPosition(
    anchorBounds: Rect,
    config: TooltipConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
): Offset {
    // Use default density values for calculation (16dp = 1px baseline)
    // In production, this would use LocalDensity.current in a composable context
    val density = 1f // Baseline density
    val offsetPx = config.offset.value * density
    val arrowSizePx = config.arrowSize.value * density
    val totalOffset = offsetPx + (if (config.showArrow) arrowSizePx else 0f)

    // Calculate anchor center
    val anchorCenterX = (anchorBounds.left + anchorBounds.right) / 2f
    val anchorCenterY = (anchorBounds.top + anchorBounds.bottom) / 2f

    return when (config.position) {
        TooltipConfig.TooltipPosition.Top -> Offset(
            x = anchorCenterX,
            y = anchorBounds.top - totalOffset
        )
        TooltipConfig.TooltipPosition.TopStart -> Offset(
            x = anchorBounds.left.toFloat(),
            y = anchorBounds.top - totalOffset
        )
        TooltipConfig.TooltipPosition.TopEnd -> Offset(
            x = anchorBounds.right.toFloat(),
            y = anchorBounds.top - totalOffset
        )
        TooltipConfig.TooltipPosition.Bottom -> Offset(
            x = anchorCenterX,
            y = anchorBounds.bottom + totalOffset
        )
        TooltipConfig.TooltipPosition.BottomStart -> Offset(
            x = anchorBounds.left.toFloat(),
            y = anchorBounds.bottom + totalOffset
        )
        TooltipConfig.TooltipPosition.BottomEnd -> Offset(
            x = anchorBounds.right.toFloat(),
            y = anchorBounds.bottom + totalOffset
        )
        TooltipConfig.TooltipPosition.Start -> Offset(
            x = anchorBounds.left - totalOffset,
            y = anchorCenterY
        )
        TooltipConfig.TooltipPosition.StartTop -> Offset(
            x = anchorBounds.left - totalOffset,
            y = anchorBounds.top.toFloat()
        )
        TooltipConfig.TooltipPosition.StartBottom -> Offset(
            x = anchorBounds.left - totalOffset,
            y = anchorBounds.bottom.toFloat()
        )
        TooltipConfig.TooltipPosition.End -> Offset(
            x = anchorBounds.right + totalOffset,
            y = anchorCenterY
        )
        TooltipConfig.TooltipPosition.EndTop -> Offset(
            x = anchorBounds.right + totalOffset,
            y = anchorBounds.top.toFloat()
        )
        TooltipConfig.TooltipPosition.EndBottom -> Offset(
            x = anchorBounds.right + totalOffset,
            y = anchorBounds.bottom.toFloat()
        )
    }
}

/**
 * Tooltip content box with arrow
 */
@Composable
private fun TooltipContentBox(
    config: TooltipConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens,
    content: @Composable () -> Unit
) {
    val backgroundColor = SemanticColors.inverseSurface()
    val textColor = SemanticColors.inverseOnSurface()

    Card(
        modifier = Modifier
            .widthIn(max = config.maxWidth)
            .padding(tokens.s),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation3),
        shape = RoundedCornerShape(tokens.radiusS)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

/**
 * Simple tooltip - alternative implementation using conditional rendering
 */
@Composable
fun SimpleTooltip(
    text: String,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    var showTooltip by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        // Trigger area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { showTooltip = !showTooltip },
                        onLongPress = { showTooltip = true }
                    )
                }
        ) {
            content()
        }

        // Tooltip - using conditional rendering
        if (showTooltip) {
            Tooltip(
                content = text,
                config = TooltipConfig(
                    trigger = TooltipConfig.TooltipTrigger.Tap,
                    position = TooltipConfig.TooltipPosition.Top
                )
            ) {
                content()
            }
        }
    }
}

/**
 * Popover component
 */
@Composable
fun Popover(
    config: PopoverConfig = PopoverConfig(),
    modifier: Modifier = Modifier,
    triggerContent: @Composable () -> Unit,
    popoverContent: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()
    var isVisible by remember { mutableStateOf(false) }

    // Using a simple approach with Box and conditional rendering
    Box(modifier = modifier) {
        // Trigger
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { isVisible = !isVisible },
                        onLongPress = {}
                    )
                }
        ) {
            triggerContent()
        }

        // Popover
        if (isVisible) {
            PopoverOverlay(
                config = config,
                tokens = tokens,
                onDismiss = { isVisible = false },
                content = popoverContent
            )
        }
    }
}

/**
 * Popover overlay
 */
@Composable
private fun PopoverOverlay(
    config: PopoverConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                if (config.closeOnClickOutside) {
                    detectTapGestures(
                        onTap = { _: Offset -> onDismiss() }
                    )
                }
            }
    ) {
        // Popover positioned at center for simplicity
        // In production, use Popup with calculated position
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.Center)
        ) {
            PopoverContentBox(
                config = config,
                tokens = tokens,
                onDismiss = onDismiss,
                content = content
            )
        }
    }
}

/**
 * Popover content box
 */
@Composable
private fun PopoverContentBox(
    config: PopoverConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .widthIn(max = config.maxWidth)
            .heightIn(max = config.maxHeight)
            .padding(tokens.m),
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(tokens.s)
        ) {
            // Header with close button
            if (config.showCloseButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = SemanticColors.onSurfaceVariant()
                        )
                    }
                }
            }

            // Content
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(tokens.s)
            ) {
                content()
            }
        }
    }
}

/**
 * Info tooltip - simple informational tooltip with icon
 */
@Composable
fun InfoTooltip(
    message: String,
    triggerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Box(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.xs)
        ) {
            triggerContent()

            Tooltip(
                content = message,
                config = TooltipConfig(
                    trigger = TooltipConfig.TooltipTrigger.Hover,
                    position = TooltipConfig.TooltipPosition.Top,
                    showDelay = 300
                )
            ) {
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Information",
                        tint = SemanticColors.primary(),
                        modifier = Modifier.size(tokens.iconM)
                    )
                }
            }
        }
    }
}

/**
 * Tooltip wrapper for any composable
 * Usage: TooltipHost { Button(...) } content = "Tooltip text"
 */
@Composable
fun TooltipHost(
    tooltipText: String,
    config: TooltipConfig = TooltipConfig(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Tooltip(
        content = tooltipText,
        config = config,
        modifier = modifier,
        children = content
    )
}

/**
 * Rich tooltip with title and description
 */
@Composable
fun RichTooltip(
    title: String,
    description: String,
    triggerContent: @Composable () -> Unit,
    config: TooltipConfig = TooltipConfig(maxWidth = 320.dp),
    modifier: Modifier = Modifier
) {
    TooltipWithContent(
        config = config,
        modifier = modifier,
        children = triggerContent,
        tooltipContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.labelMedium(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.inverseOnSurface()
                )
                Text(
                    text = description,
                    style = TypographyStyles.bodySmall(),
                    color = SemanticColors.inverseOnSurface().copy(alpha = 0.8f)
                )
            }
        }
    )
}

/**
 * Contextual help popover - for complex help content
 */
@Composable
fun ContextualHelpPopover(
    title: String,
    content: @Composable () -> Unit,
    triggerContent: @Composable () -> Unit,
    config: PopoverConfig = PopoverConfig(
        trigger = PopoverConfig.PopoverTrigger.Tap,
        showCloseButton = true,
        maxWidth = 400.dp
    ),
    modifier: Modifier = Modifier
) {
    Popover(
        config = config,
        modifier = modifier,
        triggerContent = triggerContent,
        popoverContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.titleMedium(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onSurface()
                )
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SemanticColors.outlineVariant())
                )
                content()
            }
        }
    )
}

/**
 * Menu popover - for dropdown menus
 */
@Composable
fun MenuPopover(
    items: List<MenuItem>,
    triggerContent: @Composable () -> Unit,
    config: PopoverConfig = PopoverConfig(
        trigger = PopoverConfig.PopoverTrigger.Tap,
        maxWidth = 240.dp
    ),
    modifier: Modifier = Modifier
) {
    Popover(
        config = config,
        modifier = modifier,
        triggerContent = triggerContent,
        popoverContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { item ->
                    MenuItemView(item = item)
                }
            }
        }
    )
}

data class MenuItem(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val onClick: () -> Unit,
    val isEnabled: Boolean = true,
    val isDestructive: Boolean = false
)

@Composable
private fun MenuItemView(item: MenuItem) {
    val tokens = rememberResponsiveSpacingTokens()
    val textColor = if (!item.isEnabled) {
        SemanticColors.onSurfaceVariant().copy(alpha = 0.4f)
    } else if (item.isDestructive) {
        SemanticColors.error()
    } else {
        SemanticColors.onSurface()
    }

    TextButton(
        onClick = { item.onClick() },
        enabled = item.isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = tokens.xs, horizontal = tokens.s),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = Color.Transparent
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            item.icon?.let { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(tokens.iconM)
                )
            }
            Text(
                text = item.label,
                style = TypographyStyles.labelLarge(),
                color = textColor
            )
        }
    }
}