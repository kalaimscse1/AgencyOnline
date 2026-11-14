package com.resb.agencyonline.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens

/**
 * Standard Dialogs Components for AgencyOnline
 * Provides consistent, accessible dialog patterns:
 * - AlertDialog (confirmation, error, warning, info, success)
 * - FullScreenDialog (for complex forms)
 * - BottomSheetDialog (for mobile actions)
 * - LoadingDialog (for async operations)
 * - SelectionDialog (single/multi choice)
 * - InputDialog (text input)
 * - CustomDialog (flexible content)
 */

/**
 * Dialog type for theming
 */
enum class DialogType {
    CONFIRMATION,
    ERROR,
    WARNING,
    INFO,
    SUCCESS
}

/**
 * Dialog action button type
 */
enum class DialogActionType {
    PRIMARY,      // Main action (confirm, save, etc.)
    SECONDARY,    // Alternative action (cancel, maybe later)
    DESTRUCTIVE,  // Dangerous action (delete, remove)
    TERTIARY      // Less prominent (skip, not now)
}

/**
 * Dialog action button
 */
data class DialogAction(
    val label: String,
    val onClick: () -> Unit,
    val type: DialogActionType = DialogActionType.SECONDARY,
    val isEnabled: Boolean = true
)

/**
 * Dialog styling configuration
 */
data class DialogStyleConfig(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val iconTint: Color,
    val titleColor: Color,
    val actionColor: Color
)

/**
 * Standard alert dialog with consistent styling
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun StandardAlertDialog(
    title: String,
    message: String,
    dialogType: DialogType = DialogType.CONFIRMATION,
    actions: List<DialogAction> = listOf(
        DialogAction("Cancel", { }, DialogActionType.SECONDARY),
        DialogAction("Confirm", { }, DialogActionType.PRIMARY)
    ),
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    showIcon: Boolean = true,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val styleConfig = when (dialogType) {
        DialogType.CONFIRMATION -> DialogStyleConfig(
            Icons.Default.Info, SemanticColors.primary(), SemanticColors.onSurface(), SemanticColors.primary()
        )
        DialogType.ERROR -> DialogStyleConfig(
            Icons.Default.Error, SemanticColors.error(), SemanticColors.error(), SemanticColors.error()
        )
        DialogType.WARNING -> DialogStyleConfig(
            Icons.Default.Warning, SemanticColors.warning(), SemanticColors.warning(), SemanticColors.warning()
        )
        DialogType.INFO -> DialogStyleConfig(
            Icons.Default.Info, SemanticColors.info(), SemanticColors.info(), SemanticColors.info()
        )
        DialogType.SUCCESS -> DialogStyleConfig(
            Icons.Default.CheckCircle, SemanticColors.success(), SemanticColors.success(), SemanticColors.success()
        )
    }

    val displayIcon = icon ?: styleConfig.icon

    AlertDialog(
        onDismissRequest = onDismiss ?: { },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        DialogContent(
            title = title,
            message = message,
            dialogType = dialogType,
            actions = actions,
            icon = displayIcon,
            iconTint = styleConfig.iconTint,
            titleColor = styleConfig.titleColor,
            showIcon = showIcon,
            onDismiss = onDismiss,
            tokens = tokens
        )
    }
}

/**
 * Dialog content layout
 */
@Composable
private fun DialogContent(
    title: String,
    message: String,
    dialogType: DialogType,
    actions: List<DialogAction>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    titleColor: Color,
    showIcon: Boolean,
    onDismiss: (() -> Unit)?,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(min = 280.dp, max = 560.dp)
            .padding(tokens.m),
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4),
        shape = RoundedCornerShape(tokens.radiusL)
    ) {
        Column(
            modifier = Modifier.padding(tokens.l),
            verticalArrangement = Arrangement.spacedBy(tokens.m),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon
            if (showIcon) {
                Box(
                    modifier = Modifier
                        .size(tokens.iconXXL * 1.5f)
                        .clip(RoundedCornerShape(tokens.radiusFull))
                        .background(iconTint.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(tokens.iconXXL)
                    )
                }
            }

            // Title
            Text(
                text = title,
                style = TypographyStyles.titleLarge(),
                fontWeight = FontWeight.Bold,
                color = titleColor,
                textAlign = TextAlign.Center
            )

            // Message
            Text(
                text = message,
                style = TypographyStyles.bodyMedium(),
                color = SemanticColors.onSurfaceVariant(),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Actions
            if (actions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.s)
                ) {
                    actions.forEach { action ->
                        DialogActionButton(
                            action = action,
                            tokens = tokens
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog action button
 */
@Composable
private fun DialogActionButton(
    action: DialogAction,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val (containerColor, contentColor) = when (action.type) {
        DialogActionType.PRIMARY -> {
            SemanticColors.primary() to SemanticColors.onPrimary()
        }
        DialogActionType.SECONDARY -> {
            SemanticColors.surfaceContainer() to SemanticColors.onSurface()
        }
        DialogActionType.DESTRUCTIVE -> {
            SemanticColors.error() to SemanticColors.onError()
        }
        DialogActionType.TERTIARY -> {
            Color.Transparent to SemanticColors.primary()
        }
    }

    val button = if (action.type == DialogActionType.TERTIARY) {
        TextButton(
            onClick = { action.onClick() },
            enabled = action.isEnabled,
            modifier = Modifier
                .height(tokens.buttonHeight)
                .padding(horizontal = tokens.m)
                .fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor
            )
        ) {
            Text(
                text = action.label,
                style = TypographyStyles.labelLarge(),
                fontWeight = FontWeight.Medium
            )
        }
    } else {
        Button(
            onClick = { action.onClick() },
            enabled = action.isEnabled,
            modifier = Modifier
                .height(tokens.buttonHeight)
                .padding(horizontal = tokens.m)
                .fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor
            ),
            shape = RoundedCornerShape(tokens.radiusM)
        ) {
            Text(
                text = action.label,
                style = TypographyStyles.labelLarge(),
                fontWeight = FontWeight.Medium
            )
        }
    }

    button
}

/**
 * Confirmation dialog - specialized for yes/no questions
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit = {},
    confirmText: String = "Confirm",
    cancelText: String = "Cancel",
    isDestructive: Boolean = false,
    modifier: Modifier = Modifier
) {
    StandardAlertDialog(
        title = title,
        message = message,
        dialogType = if (isDestructive) DialogType.WARNING else DialogType.CONFIRMATION,
        actions = listOf(
            DialogAction(cancelText, onCancel, DialogActionType.SECONDARY),
            DialogAction(
                confirmText,
                onConfirm,
                if (isDestructive) DialogActionType.DESTRUCTIVE else DialogActionType.PRIMARY
            )
        ),
        modifier = modifier
    )
}

/**
 * Error dialog
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ErrorDialog(
    title: String = "Error",
    message: String,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val actions = mutableListOf<DialogAction>()
    onRetry?.let { actions.add(DialogAction("Retry", it, DialogActionType.PRIMARY)) }
    actions.add(DialogAction("Dismiss", onDismiss ?: { }, DialogActionType.SECONDARY))

    StandardAlertDialog(
        title = title,
        message = message,
        dialogType = DialogType.ERROR,
        actions = actions,
        modifier = modifier
    )
}

/**
 * Success dialog
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SuccessDialog(
    title: String = "Success",
    message: String,
    onContinue: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    StandardAlertDialog(
        title = title,
        message = message,
        dialogType = DialogType.SUCCESS,
        actions = listOf(
            DialogAction("Continue", onContinue, DialogActionType.PRIMARY)
        ),
        modifier = modifier
    )
}

/**
 * Info dialog
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun InfoDialog(
    title: String,
    message: String,
    onAction: (() -> Unit)? = null,
    actionText: String = "Got it",
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val actions = mutableListOf<DialogAction>()
    onAction?.let { actions.add(DialogAction(actionText, it, DialogActionType.PRIMARY)) }
    actions.add(DialogAction("Close", onDismiss ?: { }, DialogActionType.SECONDARY))

    StandardAlertDialog(
        title = title,
        message = message,
        dialogType = DialogType.INFO,
        actions = actions,
        modifier = modifier
    )
}

/**
 * Loading dialog for async operations
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LoadingDialog(
    message: String = "Loading...",
    isIndeterminate: Boolean = true,
    progress: Float = 0f,
    onCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    AlertDialog(
        onDismissRequest = onCancel ?: { },
        properties = DialogProperties(
            dismissOnBackPress = onCancel != null,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .width(320.dp)
                .padding(tokens.m),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4),
            shape = RoundedCornerShape(tokens.radiusL)
        ) {
            Column(
                modifier = Modifier.padding(tokens.xl),
                verticalArrangement = Arrangement.spacedBy(tokens.l),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isIndeterminate) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(tokens.iconXL),
                        color = SemanticColors.primary(),
                        strokeWidth = 4.dp
                    )
                } else {
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth(),
                        color = SemanticColors.primary(),
                        trackColor = SemanticColors.surfaceVariant()
                    )
                }

                Text(
                    text = message,
                    style = TypographyStyles.bodyMedium(),
                    color = SemanticColors.onSurface(),
                    textAlign = TextAlign.Center
                )

                onCancel?.let {
                    TextButton(
                        onClick = it,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            contentColor = SemanticColors.onSurfaceVariant()
                        )
                    ) {
                        Text(
                            text = "Cancel",
                            style = TypographyStyles.labelMedium()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Input dialog for text entry
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun InputDialog(
    title: String,
    hint: String = "",
    initialValue: String = "",
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit = {},
    confirmText: String = "Save",
    cancelText: String = "Cancel",
    validator: ((String) -> String?)? = null,
    inputType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
    isPassword: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    var text by remember { mutableStateOf(initialValue) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }

    val isValid = validator?.invoke(text) == null

    AlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp)
                .padding(tokens.m),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4),
            shape = RoundedCornerShape(tokens.radiusL)
        ) {
            Column(
                modifier = Modifier.padding(tokens.l),
                verticalArrangement = Arrangement.spacedBy(tokens.m),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.titleLarge(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onSurface()
                )

                TextField(
                    value = text,
                    onValueChange = {
                        text = it
                        error = validator?.invoke(it)
                    },
                    label = { Text(text = hint, style = TypographyStyles.bodyMedium(), color = SemanticColors.onSurfaceVariant()) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (isPassword && !showPassword) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = inputType),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = SemanticColors.primary(),
                        focusedLabelColor = SemanticColors.primary(),
                        errorIndicatorColor = SemanticColors.error(),
                        errorLabelColor = SemanticColors.error(),
                        errorTextColor = SemanticColors.error(),
                        unfocusedTextColor = SemanticColors.onSurface(),
                        focusedTextColor = SemanticColors.onSurface()
                    ),
                    trailingIcon = {
                        if (isPassword) {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                    tint = SemanticColors.onSurfaceVariant()
                                )
                            }
                        }
                    }
                )

                error?.let { errorText ->
                    Text(
                        text = errorText,
                        style = TypographyStyles.bodySmall(),
                        color = SemanticColors.error()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.s)
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .height(tokens.buttonHeight)
                            .padding(horizontal = tokens.m)
                            .fillMaxWidth(),
                    ) {
                        Text(text = cancelText, style = TypographyStyles.labelLarge())
                    }
                    Button(
                        onClick = { onConfirm(text) },
                        enabled = isValid,
                        modifier = Modifier
                            .height(tokens.buttonHeight)
                            .padding(horizontal = tokens.m)
                            .fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = SemanticColors.primary(),
                            contentColor = SemanticColors.onPrimary()
                        ),
                        shape = RoundedCornerShape(tokens.radiusM)
                    ) {
                        Text(text = confirmText, style = TypographyStyles.labelLarge(), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

/**
 * Selection dialog - single choice
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectionDialog(
    title: String,
    items: List<SelectionItem<T>>,
    selectedItem: SelectionItem<T>?,
    onSelectionChange: (SelectionItem<T>) -> Unit,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    AlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp)
                .padding(tokens.m),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4),
            shape = RoundedCornerShape(tokens.radiusL)
        ) {
            Column(
                modifier = Modifier.padding(tokens.l),
                verticalArrangement = Arrangement.spacedBy(tokens.s)
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.titleLarge(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onSurface()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SemanticColors.outlineVariant())
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    items(items) { item ->
                        SelectionItemView(
                            item = item,
                            isSelected = item == selectedItem,
                            onClick = { onSelectionChange(item) },
                            tokens = tokens
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onCancel,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            contentColor = SemanticColors.onSurfaceVariant()
                        )
                    ) {
                        Text(text = "Cancel", style = TypographyStyles.labelLarge())
                    }
                }
            }
        }
    }
}

data class SelectionItem<T>(
    val id: String,
    val label: String,
    val description: String? = null,
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val value: T
)

@Composable
private fun <T> SelectionItemView(
    item: SelectionItem<T>,
    isSelected: Boolean,
    onClick: () -> Unit,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val containerColor = if (isSelected) SemanticColors.primaryContainer() else Color.Transparent
    val textColor = if (isSelected) SemanticColors.onPrimaryContainer() else SemanticColors.onSurface()

    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = tokens.s, horizontal = tokens.m)
            .background(containerColor, RoundedCornerShape(tokens.radiusM))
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
                    modifier = Modifier.size(tokens.iconL)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.label,
                    style = TypographyStyles.bodyMedium(),
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = textColor
                )
                item.description?.let {
                    Text(
                        text = it,
                        style = TypographyStyles.bodySmall(),
                        color = textColor.copy(alpha = 0.7f)
                    )
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = SemanticColors.primary(),
                    modifier = Modifier.size(tokens.iconL)
                )
            }
        }
    }
}

/**
 * Multi-selection dialog
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun <T> MultiSelectionDialog(
    title: String,
    items: List<SelectionItem<T>>,
    selectedItems: Set<SelectionItem<T>>,
    onSelectionChange: (Set<SelectionItem<T>>) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()
    var currentSelection by remember { mutableStateOf(selectedItems) }

    AlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp)
                .padding(tokens.m),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4),
            shape = RoundedCornerShape(tokens.radiusL)
        ) {
            Column(
                modifier = Modifier.padding(tokens.l),
                verticalArrangement = Arrangement.spacedBy(tokens.s)
            ) {
                Text(
                    text = title,
                    style = TypographyStyles.titleLarge(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onSurface()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SemanticColors.outlineVariant())
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    items(items) { item ->
                        MultiSelectionItemView(
                            item = item,
                            isSelected = item in currentSelection,
                            onClick = {
                                val newSelection = if (item in currentSelection) {
                                    currentSelection - item
                                } else {
                                    currentSelection + item
                                }
                                currentSelection = newSelection
                                onSelectionChange(newSelection)
                            },
                            tokens = tokens
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.s)
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .height(tokens.buttonHeight)
                            .padding(horizontal = tokens.m)
                            .fillMaxWidth()
                    ) {
                        Text(text = "Cancel", style = TypographyStyles.labelLarge())
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .height(tokens.buttonHeight)
                            .padding(horizontal = tokens.m)
                            .fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = SemanticColors.primary(),
                            contentColor = SemanticColors.onPrimary()
                        ),
                        shape = RoundedCornerShape(tokens.radiusM)
                    ) {
                        Text(
                            text = "Apply (${currentSelection.size})",
                            style = TypographyStyles.labelLarge(),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> MultiSelectionItemView(
    item: SelectionItem<T>,
    isSelected: Boolean,
    onClick: () -> Unit,
    tokens: com.resb.agencyonline.ui.theme.ResponsiveSpacingTokens
) {
    val containerColor = if (isSelected) SemanticColors.primaryContainer() else Color.Transparent
    val textColor = if (isSelected) SemanticColors.onPrimaryContainer() else SemanticColors.onSurface()

    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = tokens.s, horizontal = tokens.m)
            .background(containerColor, RoundedCornerShape(tokens.radiusM))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            Box(
                modifier = Modifier.size(tokens.iconL),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = SemanticColors.primary()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(tokens.iconS)
                            .border(1.5.dp, textColor.copy(alpha = 0.5f), RoundedCornerShape(tokens.radiusS))
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.label,
                    style = TypographyStyles.bodyMedium(),
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = textColor
                )
                item.description?.let {
                    Text(
                        text = it,
                        style = TypographyStyles.bodySmall(),
                        color = textColor.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

/**
 * Full screen dialog for complex content
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FullScreenDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)? = null,
    confirmText: String = "Save",
    showCloseButton: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(tokens.m)
                        .height(tokens.appBarHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (showCloseButton) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = SemanticColors.onSurface(),
                                modifier = Modifier.size(tokens.iconL)
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = TypographyStyles.titleLarge(),
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.onSurface()
                    )

                    if (onConfirm != null) {
                        Button(
                            onClick = onConfirm,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = SemanticColors.primary(),
                                contentColor = SemanticColors.onPrimary()
                            ),
                            shape = RoundedCornerShape(tokens.radiusM)
                        ) {
                            Text(text = confirmText, style = TypographyStyles.labelLarge(), fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SemanticColors.outlineVariant())
                )

                // Content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(tokens.m)
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Bottom sheet dialog for mobile actions
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()

    // Note: This requires Material3 BottomSheet implementation
    // Using a simple modal approach for now
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = tokens.m, end = tokens.m, bottom = tokens.m),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation4),
            shape = RoundedCornerShape(topStart = tokens.radiusL, topEnd = tokens.radiusL, bottomStart = 0.dp, bottomEnd = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(tokens.l),
                verticalArrangement = Arrangement.spacedBy(tokens.m)
            ) {
                // Handle bar
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .align(Alignment.CenterHorizontally)
                        .background(SemanticColors.onSurfaceVariant().copy(alpha = 0.3f))
                        .clip(RoundedCornerShape(tokens.radiusFull))
                )

                Text(
                    text = title,
                    style = TypographyStyles.titleLarge(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.onSurface(),
                    textAlign = TextAlign.Center
                )

                content()
            }
        }
    }
}

/**
 * Custom dialog with flexible content
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CustomDialog(
    onDismiss: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = properties
    ) {
        content()
    }
}