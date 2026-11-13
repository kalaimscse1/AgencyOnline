package com.resb.agencyonline.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Semantic Color Roles for AgencyOnline
 * Maps the brand colors to Material 3 semantic color roles for consistent theming.
 * This provides a single source of truth for all color usage across the app.
 *
 * Light theme uses the brand greens as primary/secondary with clean backgrounds.
 * Dark theme adapts the greens for accessibility on dark surfaces.
 */
@Composable
fun rememberSemanticColorScheme(): ColorScheme {
    val context = LocalContext.current
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()

    return if (isDark) {
        darkSemanticColorScheme()
    } else {
        lightSemanticColorScheme()
    }
}

/**
 * Light theme semantic color scheme
 * Primary: Deep teal green (PrimaryGreen)
 * Secondary: Bright cyan blue (SecondaryGreen)
 * Surface: Clean white with subtle warm tint
 * Error: Standard red
 * Success: Forest green for positive states
 */
private fun lightSemanticColorScheme(): ColorScheme {
    return androidx.compose.material3.lightColorScheme(
        // Primary brand colors - used for key actions, FAB, primary buttons
        primary = PrimaryGreen,                    // #084473 - Deep teal
        onPrimary = Color.White,
        primaryContainer = SecondaryGreen.copy(alpha = 0.12f),  // Light cyan container
        onPrimaryContainer = PrimaryGreen,

        // Secondary brand colors - used for secondary actions, filters, chips
        secondary = SecondaryGreen,                // #1E81CE - Bright cyan
        onSecondary = Color.White,
        secondaryContainer = SecondaryGreen.copy(alpha = 0.12f),
        onSecondaryContainer = SecondaryGreen,

        // Tertiary - accent color for highlights, links, progress
        tertiary = BluePrimary,                    // #2196F3 - Material blue
        onTertiary = Color.White,
        tertiaryContainer = BluePrimary.copy(alpha = 0.12f),
        onTertiaryContainer = BluePrimary,

        // Error - destructive actions, validation errors
        error = ErrorRed,                          // #B00020
        onError = Color.White,
        errorContainer = ErrorRed.copy(alpha = 0.12f),
        onErrorContainer = ErrorRed,

        // Background & Surface
        background = ghostWhite,                   // #F8F8FF - Warm white
        onBackground = Color(0xFF1C1B1F),
        surface = Color.White,
        onSurface = Color(0xFF1C1B1F),
        surfaceVariant = SurfaceLight,             // #E8E8DA - Warm off-white
        onSurfaceVariant = Color(0xFF49454F),

        // Outline colors
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),

        // Inverse colors (for content on top of primary containers)
        inverseSurface = Color(0xFF313033),
        inverseOnSurface = Color(0xFFF4EFF4),
        inversePrimary = SecondaryGreen,

        // Scrim
        scrim = Color.Black,

        // Surface tint (for elevation overlays in M3)
        surfaceTint = PrimaryGreen
    )
}

/**
 * Dark theme semantic color scheme
 * Adapts brand colors for accessibility on dark surfaces
 */
private fun darkSemanticColorScheme(): ColorScheme {
    return androidx.compose.material3.darkColorScheme(
        // Primary - lighter version of brand green for dark backgrounds
        primary = SecondaryGreen.copy(alpha = 0.9f),  // Bright cyan for visibility
        onPrimary = Color(0xFF001F2D),
        primaryContainer = PrimaryGreen.copy(alpha = 0.3f),
        onPrimaryContainer = Color(0xFFD6F6FF),

        // Secondary
        secondary = SecondaryGreen.copy(alpha = 0.8f),
        onSecondary = Color(0xFF001F2D),
        secondaryContainer = PrimaryGreen.copy(alpha = 0.3f),
        onSecondaryContainer = Color(0xFFD6F6FF),

        // Tertiary
        tertiary = BluePrimary.copy(alpha = 0.8f),
        onTertiary = Color(0xFF001D33),
        tertiaryContainer = BluePrimary.copy(alpha = 0.3f),
        onTertiaryContainer = Color(0xFFD6E4F0),

        // Error
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),

        // Background & Surface
        background = Color(0xFF121212),
        onBackground = Color(0xFFE6E1E5),
        surface = Color(0xFF1E1E1E),
        onSurface = Color(0xFFE6E1E5),
        surfaceVariant = Color(0xFF49454F),
        onSurfaceVariant = Color(0xFFCAC4D0),

        // Outline
        outline = Color(0xFF938F99),
        outlineVariant = Color(0xFF49454F),

        // Inverse
        inverseSurface = Color(0xFFE6E1E5),
        inverseOnSurface = Color(0xFF313033),
        inversePrimary = PrimaryGreen,

        // Scrim
        scrim = Color.Black,

        // Surface tint
        surfaceTint = SecondaryGreen
    )
}

/**
 * Semantic color accessors for common use cases.
 * Use these instead of raw color values for consistent theming.
 *
 * Usage:
 *   Card(colors = CardDefaults.cardColors(containerColor = SemanticColors.surfaceContainer))
 *   Text(color = SemanticColors.onSurfaceVariant)
 */
object SemanticColors {
    @Composable
    fun primary() = MaterialTheme.colorScheme.primary
    @Composable
    fun onPrimary() = MaterialTheme.colorScheme.onPrimary
    @Composable
    fun primaryContainer() = MaterialTheme.colorScheme.primaryContainer
    @Composable
    fun onPrimaryContainer() = MaterialTheme.colorScheme.onPrimaryContainer

    @Composable
    fun secondary() = MaterialTheme.colorScheme.secondary
    @Composable
    fun onSecondary() = MaterialTheme.colorScheme.onSecondary
    @Composable
    fun secondaryContainer() = MaterialTheme.colorScheme.secondaryContainer
    @Composable
    fun onSecondaryContainer() = MaterialTheme.colorScheme.onSecondaryContainer

    @Composable
    fun tertiary() = MaterialTheme.colorScheme.tertiary
    @Composable
    fun onTertiary() = MaterialTheme.colorScheme.onTertiary
    @Composable
    fun tertiaryContainer() = MaterialTheme.colorScheme.tertiaryContainer
    @Composable
    fun onTertiaryContainer() = MaterialTheme.colorScheme.onTertiaryContainer

    @Composable
    fun error() = MaterialTheme.colorScheme.error
    @Composable
    fun onError() = MaterialTheme.colorScheme.onError
    @Composable
    fun errorContainer() = MaterialTheme.colorScheme.errorContainer
    @Composable
    fun onErrorContainer() = MaterialTheme.colorScheme.onErrorContainer

    @Composable
    fun background() = MaterialTheme.colorScheme.background
    @Composable
    fun onBackground() = MaterialTheme.colorScheme.onBackground
    @Composable
    fun surface() = MaterialTheme.colorScheme.surface
    @Composable
    fun onSurface() = MaterialTheme.colorScheme.onSurface
    @Composable
    fun surfaceVariant() = MaterialTheme.colorScheme.surfaceVariant
    @Composable
    fun onSurfaceVariant() = MaterialTheme.colorScheme.onSurfaceVariant

    @Composable
    fun outline() = MaterialTheme.colorScheme.outline
    @Composable
    fun outlineVariant() = MaterialTheme.colorScheme.outlineVariant

    @Composable
    fun inverseSurface() = MaterialTheme.colorScheme.inverseSurface
    @Composable
    fun inverseOnSurface() = MaterialTheme.colorScheme.inverseOnSurface
    @Composable
    fun inversePrimary() = MaterialTheme.colorScheme.inversePrimary

    // Custom semantic colors for app-specific states
    @Composable
    fun success() = SuccessGreen
    @Composable
    fun successContainer() = SuccessGreen.copy(alpha = 0.12f)
    @Composable
    fun onSuccess() = Color.White
    @Composable
    fun onSuccessContainer() = SuccessGreen

    @Composable
    fun warning() = Color(0xFFF57F17)  // Amber for warnings
    @Composable
    fun warningContainer() = Color(0xFFF57F17).copy(alpha = 0.12f)
    @Composable
    fun onWarning() = Color.White
    @Composable
    fun onWarningContainer() = Color(0xFFF57F17)

    @Composable
    fun info() = BluePrimary
    @Composable
    fun infoContainer() = BluePrimary.copy(alpha = 0.12f)
    @Composable
    fun onInfo() = Color.White
    @Composable
    fun onInfoContainer() = BluePrimary

    // Surface containers for elevation layering
    @Composable
    fun surfaceContainerLowest() = MaterialTheme.colorScheme.surface
    @Composable
    fun surfaceContainerLow() = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
    @Composable
    fun surfaceContainer() = MaterialTheme.colorScheme.surfaceVariant
    @Composable
    fun surfaceContainerHigh() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 1.05f)
    @Composable
    fun surfaceContainerHighest() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 1.1f)
}

/**
 * Color role documentation for the team:
 *
 * PRIMARY (PrimaryGreen #084473, SecondaryGreen #1E81CE):
 *   - Primary buttons, FAB, key actions
 *   - Active navigation items
 *   - Selected states, progress indicators
 *   - Links (with underline)
 *
 * SECONDARY (SecondaryGreen #1E81CE):
 *   - Secondary buttons, filter chips
 *   - Segmented control selection
 *   - Slider track, switch thumb
 *
 * TERTIARY (BluePrimary #2196F3):
 *   - Text links
 *   - Info states, help icons
 *   - Accent elements
 *
 * ERROR (ErrorRed #B00020):
 *   - Error messages, validation
 *   - Destructive actions (delete)
 *   - Critical alerts
 *
 * SUCCESS (SuccessGreen #006400):
 *   - Success messages, confirmations
 *   - Completed states, checkmarks
 *   - Positive trends
 *
 * WARNING (Amber #F57F17):
 *   - Warning messages
 *   - Pending states
 *   - Attention needed
 *
 * SURFACE (White / Dark Grey):
 *   - Cards, sheets, dialogs
 *   - Bottom navigation
 *   - Input fields background
 *
 * SURFACE_VARIANT (SurfaceLight #E8E8DA):
 *   - Input field borders
 *   - Dividers, outlines
 *   - Chips, badges background
 *   - Hover/pressed states
 *
 * ON_SURFACE (Dark Grey):
 *   - Primary text
 *   - Icons
 *
 * ON_SURFACE_VARIANT (Medium Grey):
 *   - Secondary text
 *   - Disabled text/icons
 *   - Placeholder text
 *
 * OUTLINE (Grey):
 *   - Text field borders
 *   - Dividers
 *   - Card borders
 *
 * BACKGROUND (GhostWhite #F8F8FF):
 *   - Screen background
 *   - Scaffold background
 */