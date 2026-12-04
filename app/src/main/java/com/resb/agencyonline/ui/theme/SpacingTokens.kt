package com.resb.agencyonline.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit

/**
 * Unified Spacing & Sizing Token System for AgencyOnline
 *
 * Provides consistent spacing, sizing, and typography tokens that adapt to screen size.
 * All tokens are based on a 4dp base unit with responsive scaling.
 *
 * Breakpoints:
 * - Compact: < 600dp (phones)
 * - Medium: 600-840dp (tablets)
 * - Expanded: >= 840dp (desktop/large tablets)
 */
object SpacingTokens {
    // Base unit: 4dp
    private const val BASE_UNIT = 4

    // ==================== SPACING SCALE ====================
    // Multiples of base unit (4dp)
    val space0 = 0.dp
    val space1 = (BASE_UNIT * 1).dp      // 4dp
    val space2 = (BASE_UNIT * 2).dp      // 8dp
    val space3 = (BASE_UNIT * 3).dp      // 12dp
    val space4 = (BASE_UNIT * 4).dp      // 16dp
    val space5 = (BASE_UNIT * 5).dp      // 20dp
    val space6 = (BASE_UNIT * 6).dp      // 24dp
    val space7 = (BASE_UNIT * 7).dp      // 28dp
    val space8 = (BASE_UNIT * 8).dp      // 32dp
    val space10 = (BASE_UNIT * 10).dp    // 40dp
    val space12 = (BASE_UNIT * 12).dp    // 48dp
    val space16 = (BASE_UNIT * 16).dp    // 64dp
    val space20 = (BASE_UNIT * 20).dp    // 80dp
    val space24 = (BASE_UNIT * 24).dp    // 96dp

    // Semantic spacing aliases
    val spacingXS = space1   // 4dp
    val spacingS = space2    // 8dp
    val spacingM = space4    // 16dp
    val spacingL = space6    // 24dp
    val spacingXL = space8   // 32dp
    val spacingXXL = space12 // 48dp
    val spacingXXXL = space16 // 64dp
}

@Composable
fun rememberResponsiveSpacingTokens(): ResponsiveSpacingTokens {
    val screenInfo = getScreenSizeInfo()
    return ResponsiveSpacingTokens(screenInfo)
}

data class ResponsiveSpacingTokens(
    private val screenInfo: ScreenSizeInfo
) {
    // Scale factors per breakpoint
    private val scale = when {
        screenInfo.isCompact -> 1.0f
        screenInfo.isMedium -> 1.125f   // 12.5% larger on tablets
        else -> 1.25f                   // 25% larger on desktop
    }

    // ==================== RESPONSIVE SPACING ====================
    val xs: Dp = (4 * scale).dp
    val s: Dp = (8 * scale).dp
    val m: Dp = (16 * scale).dp
    val l: Dp = (24 * scale).dp
    val xl: Dp = (32 * scale).dp
    val xxl: Dp = (48 * scale).dp
    val xxxl: Dp = (64 * scale).dp

    // Semantic responsive spacing
    val screenPadding: Dp = m
    val cardPadding: Dp = m
    val sectionSpacing: Dp = l
    val componentGap: Dp = s
    val inlineGap: Dp = xs
    val listItemSpacing: Dp = s

    // ==================== RESPONSIVE CORNER RADIUS ====================
    val radiusXS: Dp = (4 * scale).dp
    val radiusS: Dp = (8 * scale).dp
    val radiusM: Dp = (12 * scale).dp
    val radiusL: Dp = (16 * scale).dp
    val radiusXL: Dp = (24 * scale).dp
    val radiusFull: Dp = 9999.dp

    // ==================== RESPONSIVE ELEVATION ====================
    val elevation0: Dp = 0.dp
    val elevation1: Dp = (1 * scale).dp
    val elevation2: Dp = (3 * scale).dp
    val elevation3: Dp = (6 * scale).dp
    val elevation4: Dp = (10 * scale).dp
    val elevation5: Dp = (16 * scale).dp

    // ==================== RESPONSIVE ICON SIZES ====================
    val iconXS: Dp = (16 * scale).dp
    val iconS: Dp = (20 * scale).dp
    val iconM: Dp = (24 * scale).dp
    val iconL: Dp = (32 * scale).dp
    val iconXL: Dp = (40 * scale).dp
    val iconXXL: Dp = (48 * scale).dp

    // ==================== RESPONSIVE COMPONENT SIZES ====================
    val buttonHeight: Dp = (40 * scale).dp
    val buttonHeightLarge: Dp = (48 * scale).dp
    val buttonHeightSmall: Dp = (32 * scale).dp
    val minButtonWidth: Dp = (88 * scale).dp

    val inputHeight: Dp = (48 * scale).dp
    val inputHeightLarge: Dp = (56 * scale).dp
    val inputHeightSmall: Dp = (40 * scale).dp

    val appBarHeight: Dp = (56 * scale).dp
    val bottomNavHeight: Dp = (72 * scale).dp
    val bottomAppBarHeight: Dp = (56 * scale).dp  // Reduced height for BottomAppBar
    val tabBarHeight: Dp = (48 * scale).dp

    val listItemHeight: Dp = (56 * scale).dp
    val listItemHeightLarge: Dp = (72 * scale).dp

    val cardMinHeight: Dp = (120 * scale).dp
    val cardMaxHeight: Dp = (200 * scale).dp

    // ==================== RESPONSIVE TYPOGRAPHY SCALE ====================
    // Base sizes in sp
    private val typeScale = when {
        screenInfo.isCompact -> 1.0f
        screenInfo.isMedium -> 1.05f
        else -> 1.1f
    }

    val textDisplayLarge: TextUnit = (57 * typeScale).sp
    val textDisplayMedium: TextUnit = (45 * typeScale).sp
    val textDisplaySmall: TextUnit = (36 * typeScale).sp

    val textHeadlineLarge: TextUnit = (32 * typeScale).sp
    val textHeadlineMedium: TextUnit = (28 * typeScale).sp
    val textHeadlineSmall: TextUnit = (24 * typeScale).sp

    val textTitleLarge: TextUnit = (22 * typeScale).sp
    val textTitleMedium: TextUnit = (16 * typeScale).sp
    val textTitleSmall: TextUnit = (14 * typeScale).sp

    val textBodyLarge: TextUnit = (16 * typeScale).sp
    val textBodyMedium: TextUnit = (14 * typeScale).sp
    val textBodySmall: TextUnit = (12 * typeScale).sp

    val textLabelLarge: TextUnit = (14 * typeScale).sp
    val textLabelMedium: TextUnit = (12 * typeScale).sp
    val textLabelSmall: TextUnit = (11 * typeScale).sp

    // ==================== RESPONSIVE LAYOUT ====================
    val maxContentWidth: Dp = when {
        screenInfo.isCompact -> 100.dp    // Full width on mobile
        screenInfo.isMedium -> 720.dp     // Constrained on tablet
        else -> 1200.dp                   // Max width on desktop
    }

    val gridColumns: Int = when {
        screenInfo.isCompact -> 2
        screenInfo.isMedium -> 3
        else -> 4
    }

    val sidebarWidth: Dp = when {
        screenInfo.isCompact -> 0.dp      // No sidebar on mobile
        screenInfo.isMedium -> 280.dp     // Collapsed sidebar on tablet
        else -> 320.dp                    // Full sidebar on desktop
    }
}

/**
 * Convenience extension for easy access to responsive tokens in composables.
 *
 * Usage:
 *   val tokens = ResponsiveSpacingTokens.current()
 *   Box(modifier = Modifier.padding(tokens.m))
 */
@Composable
fun ResponsiveSpacingTokens.current(): ResponsiveSpacingTokens = rememberResponsiveSpacingTokens()