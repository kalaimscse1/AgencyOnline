package com.resb.agencyonline.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Collapsible Sections Components for AgencyOnline
 * Provides accordion-style collapsible content sections with smooth animations.
 * Supports single/multiple expansion, icons, headers with actions, and nested sections.
 */

/**
 * Collapsible section item data
 */
data class CollapsibleSectionItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val headerAction: (() -> Unit)? = null,
    val content: @Composable () -> Unit,
    val isEnabled: Boolean = true,
    val badge: String? = null
)

/**
 * Collapsible sections configuration
 */
data class CollapsibleSectionsConfig(
    val allowMultipleExpanded: Boolean = false,
    val animateContent: Boolean = true,
    val animationDuration: Int = 300,
    val showDividers: Boolean = true,
    val expandedInitially: Set<String> = emptySet()
)

/**
 * Main CollapsibleSections component
 *
 * @param sections List of collapsible section items
 * @param config Configuration options
 * @param onExpansionChange Callback when section expansion changes
 * @param modifier Modifier for the container
 */
@Composable
fun CollapsibleSections(
    sections: List<CollapsibleSectionItem>,
    config: CollapsibleSectionsConfig = CollapsibleSectionsConfig(),
    onExpansionChange: ((String, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val expandedSections = remember { mutableStateOf<Set<String>>(config.expandedInitially) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (config.showDividers) 0.dp else tokens.s)
    ) {
        sections.forEach { section ->
            CollapsibleSection(
                section = section,
                isExpanded = section.id in expandedSections.value,
                onExpansionChange = { isExpanded ->
                    var newExpanded = expandedSections.value
                    if (isExpanded) {
                        if (!config.allowMultipleExpanded) {
                            newExpanded = setOf(section.id)
                        } else {
                            newExpanded = newExpanded + section.id
                        }
                    } else {
                        newExpanded = newExpanded - section.id
                    }
                    expandedSections.value = newExpanded
                    onExpansionChange?.invoke(section.id, isExpanded)
                },
                config = config,
                tokens = tokens
            )
        }
    }
}

/**
 * Individual collapsible section
 */
@Composable
private fun CollapsibleSection(
    section: CollapsibleSectionItem,
    isExpanded: Boolean,
    onExpansionChange: (Boolean) -> Unit,
    config: CollapsibleSectionsConfig,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val contentHeight = animateDpAsState(
        targetValue = if (isExpanded) tokens.cardMaxHeight else 0.dp,
        animationSpec = if (config.animateContent) {
            spring(dampingRatio = 0.5f, stiffness = 100.0f)
        } else {
            tween(config.animationDuration)
        },
        label = "collapsible_height"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (section.isEnabled) SemanticColors.surface() else SemanticColors.surfaceContainer()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1),
        shape = RoundedCornerShape(tokens.radiusM)
    ) {
        Column {
            // Header
            SectionHeader(
                section = section,
                isExpanded = isExpanded,
                onClick = { onExpansionChange(!isExpanded) },
                tokens = tokens
            )

            // Animated content
            if (config.animateContent) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(contentHeight.value)
                        .clip(RoundedCornerShape(0.dp, 0.dp, tokens.radiusM, tokens.radiusM))
                ) {
                    if (isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(tokens.m),
                            verticalArrangement = Arrangement.spacedBy(tokens.s)
                        ) {
                            section.content()
                        }
                    }
                }
            } else {
                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(tokens.m)
                            .clip(RoundedCornerShape(0.dp, 0.dp, tokens.radiusM, tokens.radiusM)),
                        verticalArrangement = Arrangement.spacedBy(tokens.s)
                    ) {
                        section.content()
                    }
                }
            }
        }
    }
}

/**
 * Section header with title, icons, and expand indicator
 */
@Composable
private fun SectionHeader(
    section: CollapsibleSectionItem,
    isExpanded: Boolean,
    onClick: () -> Unit,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val headerContentColor = if (section.isEnabled) SemanticColors.onSurface() else SemanticColors.onSurfaceVariant()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(tokens.m)
            .height(tokens.listItemHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.s)
    ) {
        // Leading icon
        section.leadingIcon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = headerContentColor.copy(alpha = 0.7f),
                modifier = Modifier.size(tokens.iconL)
            )
        }

        // Title and subtitle
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = tokens.xs),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = section.title,
                style = TypographyStyles.titleMedium(),
                fontWeight = FontWeight.Medium,
                color = headerContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            section.subtitle?.let {
                Text(
                    text = it,
                    style = TypographyStyles.bodySmall(),
                    color = headerContentColor.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Badge
        section.badge?.let {
            Box(
                modifier = Modifier
                    .padding(horizontal = tokens.s)
                    .height(tokens.buttonHeightSmall)
                    .padding(horizontal = tokens.s)
                    .background(SemanticColors.primary(), RoundedCornerShape(tokens.radiusFull)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = it,
                    style = TypographyStyles.labelSmall(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onPrimary()
                )
            }
        }

        // Trailing icon (custom action)
        section.trailingIcon?.let { icon ->
            IconButton(
                onClick = { section.headerAction?.invoke() },
                enabled = section.isEnabled,
                modifier = Modifier.size(tokens.iconL)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Action",
                    tint = headerContentColor.copy(alpha = 0.7f)
                )
            }
        }

        // Expand/collapse indicator
        IconButton(
            onClick = onClick,
            enabled = section.isEnabled,
            modifier = Modifier.size(tokens.iconL)
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = headerContentColor.copy(alpha = 0.5f)
            )
        }
    }
}

/**
 * Simple collapsible section for basic use cases
 */
@Composable
fun SimpleCollapsibleSection(
    title: String,
    subtitle: String? = null,
    isExpanded: Boolean,
    onExpansionChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    CollapsibleSections(
        sections = listOf(
            CollapsibleSectionItem(
                id = "simple_section",
                title = title,
                subtitle = subtitle,
                leadingIcon = leadingIcon,
                content = content
            )
        ),
        config = CollapsibleSectionsConfig(
            expandedInitially = if (isExpanded) setOf("simple_section") else emptySet()
        ),
        onExpansionChange = { _, expanded -> onExpansionChange(expanded) },
        modifier = modifier
    )
}

/**
 * Nested collapsible section - for hierarchical data
 */
@Composable
fun NestedCollapsibleSection(
    sections: List<CollapsibleSectionItem>,
    level: Int = 0,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val indentation = (level * tokens.l.value).coerceAtMost((tokens.xl * 2).value).dp

    Column(modifier = modifier.padding(start = indentation)) {
        CollapsibleSections(
            sections = sections,
            config = CollapsibleSectionsConfig(
                allowMultipleExpanded = true,
                showDividers = false
            )
        )
    }
}

/**
 * Settings-style collapsible section with common patterns
 */
@Composable
fun SettingsCollapsibleSection(
    title: String,
    isExpanded: Boolean,
    onExpansionChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tokens.m)
                .height(tokens.listItemHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = SemanticColors.onSurfaceVariant(),
                    modifier = Modifier.size(tokens.iconL)
                )
            }

            Text(
                text = title,
                style = TypographyStyles.titleMedium(),
                fontWeight = FontWeight.Medium,
                color = SemanticColors.onSurface()
            )

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = SemanticColors.onSurfaceVariant()
            )
        }

        if (showDivider) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = tokens.m)
                    .background(SemanticColors.outlineVariant())
            )
        }

        androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(tokens.m),
                verticalArrangement = Arrangement.spacedBy(tokens.m)
            ) {
                content()
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = tokens.m)
                    .background(SemanticColors.outlineVariant())
            )
        }
    }
}

/**
 * Accordion group - manages multiple sections with single expansion
 */
@Composable
fun AccordionGroup(
    sections: List<CollapsibleSectionItem>,
    initiallyExpanded: String? = null,
    onExpansionChange: ((String, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    CollapsibleSections(
        sections = sections,
        config = CollapsibleSectionsConfig(
            allowMultipleExpanded = false,
            expandedInitially = initiallyExpanded?.let { setOf(it) } ?: emptySet()
        ),
        onExpansionChange = onExpansionChange,
        modifier = modifier
    )
}

/**
 * Expandable list item - simpler version for lists
 */
@Composable
fun ExpandableListItem(
    title: String,
    subtitle: String? = null,
    isExpanded: Boolean,
    onExpansionChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingAction: (() -> Unit)? = null,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tokens.m)
                .height(tokens.listItemHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.s)
        ) {
            leadingIcon?.let { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SemanticColors.onSurfaceVariant(),
                    modifier = Modifier.size(tokens.iconL)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.titleMedium(),
                    fontWeight = FontWeight.Medium,
                    color = SemanticColors.onSurface()
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = TypographyStyles.bodySmall(),
                        color = SemanticColors.onSurfaceVariant()
                    )
                }
            }

            trailingIcon?.let { icon ->
                IconButton(
                    onClick = { trailingAction?.invoke() },
                    modifier = Modifier.size(tokens.iconL)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Action",
                        tint = SemanticColors.onSurfaceVariant()
                    )
                }
            }

            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = SemanticColors.onSurfaceVariant()
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.m)
                    .padding(bottom = tokens.m),
                verticalArrangement = Arrangement.spacedBy(tokens.s)
            ) {
                content()
            }
        }
    }
}