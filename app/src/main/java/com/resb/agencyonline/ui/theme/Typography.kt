package com.resb.agencyonline.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Complete responsive typography system for AgencyOnline.
 * Provides all Material 3 text styles with responsive sizing based on screen breakpoints.
 * Breakpoints: Compact (<600dp), Medium (600-840dp), Expanded (>=840dp)
 */
@Composable
fun rememberResponsiveTypography(): Typography {
    val screenInfo = getScreenSizeInfo()

    // Scale factors for different screen sizes
    val scale = when {
        screenInfo.isCompact -> 1.0f      // Base scale for phones
        screenInfo.isMedium -> 1.05f      // Slightly larger for tablets
        else -> 1.1f                      // Larger for desktop/large tablets
    }

    val scaleLarge = when {
        screenInfo.isCompact -> 1.0f
        screenInfo.isMedium -> 1.1f
        else -> 1.2f
    }

    return Typography(
        // Display styles - largest text, for hero sections
        displayLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (57 * scaleLarge).sp,
            lineHeight = (64 * scaleLarge).sp,
            letterSpacing = (-0.25 * scaleLarge).sp
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (45 * scaleLarge).sp,
            lineHeight = (52 * scaleLarge).sp,
            letterSpacing = 0.sp
        ),
        displaySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (36 * scaleLarge).sp,
            lineHeight = (44 * scaleLarge).sp,
            letterSpacing = 0.sp
        ),

        // Headline styles - for major section headers
        headlineLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (32 * scale).sp,
            lineHeight = (40 * scale).sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (28 * scale).sp,
            lineHeight = (36 * scale).sp,
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (24 * scale).sp,
            lineHeight = (32 * scale).sp,
            letterSpacing = 0.sp
        ),

        // Title styles - for cards, dialogs, components
        titleLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = (22 * scale).sp,
            lineHeight = (28 * scale).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = (16 * scale).sp,
            lineHeight = (24 * scale).sp,
            letterSpacing = (0.15 * scale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = (14 * scale).sp,
            lineHeight = (20 * scale).sp,
            letterSpacing = (0.1 * scale).sp
        ),

        // Body styles - for main content
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = (16 * scale).sp,
            lineHeight = (24 * scale).sp,
            letterSpacing = (0.5 * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = (14 * scale).sp,
            lineHeight = (20 * scale).sp,
            letterSpacing = (0.25 * scale).sp
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = (12 * scale).sp,
            lineHeight = (16 * scale).sp,
            letterSpacing = (0.4 * scale).sp
        ),

        // Label styles - for buttons, chips, form labels
        labelLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = (14 * scale).sp,
            lineHeight = (20 * scale).sp,
            letterSpacing = (0.1 * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = (12 * scale).sp,
            lineHeight = (16 * scale).sp,
            letterSpacing = (0.5 * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = (11 * scale).sp,
            lineHeight = (16 * scale).sp,
            letterSpacing = (0.5 * scale).sp
        )
    )
}

/**
 * Convenience composable to access typography styles with semantic names.
 * Usage: Text(text = "Hello", style = TypographyStyles.headlineMedium)
 */
object TypographyStyles {
    @Composable
    fun displayLarge() = MaterialTheme.typography.displayLarge
    @Composable
    fun displayMedium() = MaterialTheme.typography.displayMedium
    @Composable
    fun displaySmall() = MaterialTheme.typography.displaySmall

    @Composable
    fun headlineLarge() = MaterialTheme.typography.headlineLarge
    @Composable
    fun headlineMedium() = MaterialTheme.typography.headlineMedium
    @Composable
    fun headlineSmall() = MaterialTheme.typography.headlineSmall

    @Composable
    fun titleLarge() = MaterialTheme.typography.titleLarge
    @Composable
    fun titleMedium() = MaterialTheme.typography.titleMedium
    @Composable
    fun titleSmall() = MaterialTheme.typography.titleSmall

    @Composable
    fun bodyLarge() = MaterialTheme.typography.bodyLarge
    @Composable
    fun bodyMedium() = MaterialTheme.typography.bodyMedium
    @Composable
    fun bodySmall() = MaterialTheme.typography.bodySmall

    @Composable
    fun labelLarge() = MaterialTheme.typography.labelLarge
    @Composable
    fun labelMedium() = MaterialTheme.typography.labelMedium
    @Composable
    fun labelSmall() = MaterialTheme.typography.labelSmall
}