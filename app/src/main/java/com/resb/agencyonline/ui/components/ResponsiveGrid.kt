package com.resb.agencyonline.ui.components

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.getScreenSizeInfo

/**
 * Responsive grid column calculator that adapts to screen size.
 * Uses the existing ScreenSizeInfo from Dimensions.kt for consistent breakpoints.
 */
@Composable
fun rememberResponsiveGridColumns(
    compactColumns: Int = 2,
    mediumColumns: Int = 3,
    expandedColumns: Int = 4
): GridCells.Fixed {
    val screenInfo = getScreenSizeInfo()
    val columnCount = when {
        screenInfo.isCompact -> compactColumns
        screenInfo.isMedium -> mediumColumns
        else -> expandedColumns
    }
    return GridCells.Fixed(columnCount)
}

/**
 * Predefined responsive grid configurations for common use cases.
 */
object ResponsiveGridPresets {
    /** Dashboard cards: 2 cols on phone, 3 on tablet, 4 on desktop */
    @Composable
    fun DashboardColumns() = rememberResponsiveGridColumns(2, 3, 4)

    /** Settings modules: 1 col on phone, 2 on tablet, 3 on desktop */
    @Composable
    fun SettingsColumns() = rememberResponsiveGridColumns(1, 2, 3)

    /** List items with detail: 1 col on phone, 2 on tablet, 3 on desktop */
    @Composable
    fun ListDetailColumns() = rememberResponsiveGridColumns(1, 2, 3)

    /** Compact grids (icons, chips): 3 cols on phone, 4 on tablet, 6 on desktop */
    @Composable
    fun CompactColumns() = rememberResponsiveGridColumns(3, 4, 6)

    /** Master-detail: 1 col on phone, 2 on tablet (master+detail side by side) */
    @Composable
    fun MasterDetailColumns() = rememberResponsiveGridColumns(1, 2, 2)
}

/**
 * Responsive spacing that adapts to screen size.
 */
@Composable
fun rememberResponsiveSpacing(
    compact: androidx.compose.ui.unit.Dp = 12.dp,
    medium: androidx.compose.ui.unit.Dp = 16.dp,
    expanded: androidx.compose.ui.unit.Dp = 24.dp
): androidx.compose.ui.unit.Dp {
    val screenInfo = getScreenSizeInfo()
    return when {
        screenInfo.isCompact -> compact
        screenInfo.isMedium -> medium
        else -> expanded
    }
}

/**
 * Responsive card aspect ratio for different screen sizes.
 */
@Composable
fun rememberResponsiveAspectRatio(
    compact: Float = 1.0f,
    medium: Float = 1.1f,
    expanded: Float = 1.2f
): Float {
    val screenInfo = getScreenSizeInfo()
    return when {
        screenInfo.isCompact -> compact
        screenInfo.isMedium -> medium
        else -> expanded
    }
}

/**
 * Responsive text size that adapts to screen size (returns sp for typography).
 */
@Composable
fun rememberResponsiveTextSize(
    compact: androidx.compose.ui.unit.TextUnit = 14.sp,
    medium: androidx.compose.ui.unit.TextUnit = 15.sp,
    expanded: androidx.compose.ui.unit.TextUnit = 16.sp
): androidx.compose.ui.unit.TextUnit {
    val screenInfo = getScreenSizeInfo()
    return when {
        screenInfo.isCompact -> compact
        screenInfo.isMedium -> medium
        else -> expanded
    }
}