package com.resb.agencyonline.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens
import kotlin.math.max
import kotlin.math.min

/**
 * Responsive Table Components for AgencyOnline
 * Provides tables that adapt to different screen sizes:
 * - Desktop/Tablet: Full horizontal table
 * - Mobile: Card-based list view
 */

/**
 * Table column definition
 */
data class TableColumn<T>(
    val key: String,
    val header: String,
    val width: TableColumnWidth = TableColumnWidth.Auto,
    val alignment: TextAlign = TextAlign.Start,
    val sortable: Boolean = false,
    val cell: (T) -> CharSequence,
    val headerIcon: ImageVector? = null
)

/**
 * Table column width options
 */
sealed interface TableColumnWidth {
    data class Fixed(val dp: androidx.compose.ui.unit.Dp) : TableColumnWidth
    data class Flexible(val weight: Float) : TableColumnWidth
    object Auto : TableColumnWidth
}

/**
 * Table sort state
 */
data class TableSortState(
    val columnKey: String? = null,
    val direction: SortDirection = SortDirection.ASCENDING
) {
    enum class SortDirection {
        ASCENDING, DESCENDING
    }
}

/**
 * Responsive Table - Main component that switches between table and card views
 *
 * @param columns Column definitions
 * @param data Data items to display
 * @param onRowClick Optional row click handler
 * @param sortState Current sort state
 * @param onSortChange Sort state change handler
 * @param emptyState Custom empty state message
 * @param showPagination Whether to show pagination
 * @param currentPage Current page (0-indexed)
 * @param pageSize Items per page
 * @param totalItems Total items (for pagination)
 * @param onPageChange Page change handler
 * @param modifier Modifier
 * @param rowModifier Modifier for each row
 * @param stickyHeader Whether header sticks on scroll
 * @param cardViewThreshold Screen width threshold for card view (dp)
 */
@Composable
fun <T> ResponsiveTable(
    columns: List<TableColumn<T>>,
    data: List<T>,
    onRowClick: ((T) -> Unit)? = null,
    sortState: TableSortState = TableSortState(),
    onSortChange: (TableSortState) -> Unit = {},
    emptyState: String = "No data available",
    showPagination: Boolean = false,
    currentPage: Int = 0,
    pageSize: Int = 20,
    totalItems: Int = data.size,
    onPageChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    rowModifier: Modifier = Modifier,
    stickyHeader: Boolean = true,
    cardViewThreshold: Int = 600
) {
    val tokens = rememberResponsiveSpacingTokens()
    val screenWidth = getScreenWidth() // Would use WindowSizeClass in real implementation
    val isCardView = screenWidth < cardViewThreshold

    if (data.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Search,
            title = emptyState,
            modifier = modifier.fillMaxWidth().padding(tokens.l)
        )
        return
    }

    if (isCardView) {
        // Card-based list view for mobile
        TableCardList(
            columns = columns,
            data = data,
            onRowClick = onRowClick,
            modifier = modifier,
            rowModifier = rowModifier
        )
    } else {
        // Full table view for tablet/desktop
        DataTable(
            columns = columns,
            data = data,
            onRowClick = onRowClick,
            sortState = sortState,
            onSortChange = onSortChange,
            modifier = modifier,
            rowModifier = rowModifier,
            stickyHeader = stickyHeader,
            showPagination = showPagination,
            currentPage = currentPage,
            pageSize = pageSize,
            totalItems = totalItems,
            onPageChange = onPageChange
        )
    }
}

/**
 * Full data table for tablet/desktop
 */
@Composable
private fun <T> DataTable(
    columns: List<TableColumn<T>>,
    data: List<T>,
    onRowClick: ((T) -> Unit)?,
    sortState: TableSortState,
    onSortChange: (TableSortState) -> Unit,
    modifier: Modifier,
    rowModifier: Modifier,
    stickyHeader: Boolean,
    showPagination: Boolean,
    currentPage: Int,
    pageSize: Int,
    totalItems: Int,
    onPageChange: (Int) -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()

    Column(modifier = modifier.fillMaxWidth()) {
        // Table header
        if (stickyHeader) {
            TableHeader(
                columns = columns,
                sortState = sortState,
                onSortChange = onSortChange,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Table body
        Box(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(data) { item ->
                    TableRow(
                        columns = columns,
                        item = item,
                        onClick = { onRowClick?.invoke(item) },
                        modifier = rowModifier
                            .fillMaxWidth()
                            .padding(horizontal = tokens.m)
                    )
                }
            }
        }

        // Pagination
        if (showPagination && totalItems > pageSize) {
            TablePagination(
                currentPage = currentPage,
                pageSize = pageSize,
                totalItems = totalItems,
                onPageChange = onPageChange,
                modifier = Modifier.fillMaxWidth().padding(tokens.m)
            )
        }
    }
}

/**
 * Table header row
 */
@Composable
private fun <T> TableHeader(
    columns: List<TableColumn<T>>,
    sortState: TableSortState,
    onSortChange: (TableSortState) -> Unit,
    modifier: Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(tokens.listItemHeight)
            .padding(horizontal = tokens.m),
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surfaceContainer()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.s)
        ) {
            columns.forEachIndexed { index, column ->
                val isSorted = sortState.columnKey == column.key
                val sortDirection = if (isSorted) sortState.direction else null

                Box(
                    modifier = Modifier
                        .weight(if (column.width is TableColumnWidth.Flexible) (column.width as TableColumnWidth.Flexible).weight else 1f)
                        .fillMaxHeight()
                        .padding(vertical = tokens.xs),
                    contentAlignment = if (column.alignment == TextAlign.Center) Alignment.Center else Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (column.alignment == TextAlign.Center) Arrangement.Center else Arrangement.Start
                    ) {
                        Text(
                            text = column.header,
                            style = TypographyStyles.labelMedium(),
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.onSurface(),
                            textAlign = column.alignment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (column.sortable) {
                            IconButton(
                                onClick = {
                                    val newDirection = if (isSorted && sortDirection == TableSortState.SortDirection.ASCENDING)
                                        TableSortState.SortDirection.DESCENDING
                                    else
                                        TableSortState.SortDirection.ASCENDING
                                    onSortChange(TableSortState(column.key, newDirection))
                                },
                                modifier = Modifier
                                    .size(tokens.iconM)
                                    .padding(start = tokens.xs)
                            ) {
                                Icon(
                                    imageVector = if (isSorted) {
                                        if (sortDirection == TableSortState.SortDirection.ASCENDING)
                                            Icons.Default.ArrowUpward
                                        else
                                            Icons.Default.ArrowDownward
                                    } else {
                                        Icons.Default.ArrowDownward
                                    },
                                    contentDescription = "Sort by ${column.header}",
                                    tint = if (isSorted) SemanticColors.primary() else SemanticColors.onSurfaceVariant()
                                )
                            }
                        }

                        column.headerIcon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = SemanticColors.onSurfaceVariant(),
                                modifier = Modifier
                                    .size(tokens.iconS)
                                    .padding(start = tokens.xs)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Table row
 */
@Composable
private fun <T> TableRow(
    columns: List<TableColumn<T>>,
    item: T,
    onClick: (() -> Unit)?,
    modifier: Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val rowModifier = modifier
        .fillMaxWidth()
        .height(tokens.listItemHeight)
        .background(SemanticColors.surface())
        .clip(RoundedCornerShape(tokens.radiusS))

    val clickableModifier = if (onClick != null) {
        rowModifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() }
                )
            }
    } else {
        rowModifier
    }

    Card(
        modifier = clickableModifier,
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(tokens.radiusS)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.s)
        ) {
            columns.forEach { column ->
                Box(
                    modifier = Modifier
                        .weight(if (column.width is TableColumnWidth.Flexible) (column.width as TableColumnWidth.Flexible).weight else 1f)
                        .fillMaxHeight()
                        .padding(vertical = tokens.xs),
                    contentAlignment = if (column.alignment == TextAlign.Center) Alignment.Center else Alignment.CenterStart
                ) {
                    Text(
                        text = column.cell(item).toString(),
                        style = TypographyStyles.bodyMedium(),
                        color = SemanticColors.onSurface(),
                        textAlign = column.alignment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Card-based list view for mobile
 */
@Composable
private fun <T> TableCardList(
    columns: List<TableColumn<T>>,
    data: List<T>,
    onRowClick: ((T) -> Unit)?,
    modifier: Modifier,
    rowModifier: Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(tokens.m),
        verticalArrangement = Arrangement.spacedBy(tokens.s)
    ) {
        items(data) { item ->
            TableCard(
                columns = columns,
                item = item,
                onClick = { onRowClick?.invoke(item) },
                modifier = rowModifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Individual card for mobile view
 */
@Composable
private fun <T> TableCard(
    columns: List<TableColumn<T>>,
    item: T,
    onClick: (() -> Unit)?,
    modifier: Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val clickableModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() }
                )
            }
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        modifier = clickableModifier,
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation1),
        shape = RoundedCornerShape(tokens.radiusM)
    ) {
        Column(
            modifier = Modifier.padding(tokens.m),
            verticalArrangement = Arrangement.spacedBy(tokens.xs)
        ) {
            columns.forEach { column ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = column.header,
                        style = TypographyStyles.labelSmall(),
                        fontWeight = FontWeight.Medium,
                        color = SemanticColors.onSurfaceVariant()
                    )
                    Text(
                        text = column.cell(item).toString(),
                        style = TypographyStyles.bodyMedium(),
                        color = SemanticColors.onSurface(),
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Table pagination component
 */
@Composable
fun TablePagination(
    currentPage: Int,
    pageSize: Int,
    totalItems: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    val totalPages = (totalItems + pageSize - 1) / pageSize

    if (totalPages <= 1) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Previous button
        IconButton(
            onClick = { if (currentPage > 0) onPageChange(currentPage - 1) },
            enabled = currentPage > 0,
            modifier = Modifier.size(tokens.iconL)
        ) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "Previous page",
                tint = if (currentPage > 0) SemanticColors.primary() else SemanticColors.onSurfaceVariant()
            )
        }

        // Page numbers
        val startPage = max(0, currentPage - 2)
        val endPage = min(totalPages - 1, currentPage + 2)

        Row(
            modifier = Modifier.padding(horizontal = tokens.m),
            horizontalArrangement = Arrangement.spacedBy(tokens.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (startPage > 0) {
                PageNumberButton(
                    page = 0,
                    isCurrent = currentPage == 0,
                    onClick = { onPageChange(0) },
                    modifier = Modifier.size(tokens.iconM)
                )
                if (startPage > 1) {
                    Text(
                        text = "...",
                        style = TypographyStyles.bodySmall(),
                        color = SemanticColors.onSurfaceVariant(),
                        modifier = Modifier.padding(horizontal = tokens.xs).align(Alignment.CenterVertically)
                    )
                }
            }

            for (page in startPage..endPage) {
                PageNumberButton(
                    page = page,
                    isCurrent = currentPage == page,
                    onClick = { onPageChange(page) },
                    modifier = Modifier.size(tokens.iconM)
                )
            }

            if (endPage < totalPages - 1) {
                if (endPage < totalPages - 2) {
                    Text(
                        text = "...",
                        style = TypographyStyles.bodySmall(),
                        color = SemanticColors.onSurfaceVariant(),
                        modifier = Modifier.padding(horizontal = tokens.xs).align(Alignment.CenterVertically)
                    )
                }
                PageNumberButton(
                    page = totalPages - 1,
                    isCurrent = currentPage == totalPages - 1,
                    onClick = { onPageChange(totalPages - 1) },
                    modifier = Modifier.size(tokens.iconM)
                )
            }
        }

        // Next button
        IconButton(
            onClick = { if (currentPage < totalPages - 1) onPageChange(currentPage + 1) },
            enabled = currentPage < totalPages - 1,
            modifier = Modifier.size(tokens.iconL)
        ) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Next page",
                tint = if (currentPage < totalPages - 1) SemanticColors.primary() else SemanticColors.onSurfaceVariant()
            )
        }
    }
}

/**
 * Page number button for pagination
 */
@Composable
private fun PageNumberButton(
    page: Int,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val containerColor = if (isCurrent) SemanticColors.primary() else Color.Transparent
    val contentColor = if (isCurrent) SemanticColors.onPrimary() else SemanticColors.onSurface()

    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier
            .width(tokens.iconM)
            .height(tokens.iconM),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        shape = RoundedCornerShape(tokens.radiusM)
    ) {
        Text(
            text = "${page + 1}",
            style = TypographyStyles.labelMedium(),
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/**
 * Helper to get screen width (placeholder - would use WindowSizeClass in real app)
 */
private fun getScreenWidth(): Int {
    // In a real implementation, this would use WindowSizeClass or LocalConfiguration
    return 800 // Default to tablet width for demo
}

/**
 * Empty state component
 */
@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SemanticColors.onSurfaceVariant().copy(alpha = 0.4f),
                modifier = Modifier.size(tokens.iconL * 2)
            )
            Text(
                text = title,
                style = TypographyStyles.titleMedium(),
                color = SemanticColors.onSurfaceVariant(),
                textAlign = TextAlign.Center
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = TypographyStyles.bodyMedium(),
                    color = SemanticColors.onSurfaceVariant().copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}