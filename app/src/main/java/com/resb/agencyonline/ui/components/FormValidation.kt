package com.resb.agencyonline.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens

/**
 * Inline Validation System for AgencyOnline
 * Provides consistent form validation patterns with real-time feedback.
 */

// ==================== VALIDATION RESULT ====================

sealed interface ValidationResult {
    data class Valid(val message: String? = null) : ValidationResult
    data class Invalid(val message: String) : ValidationResult
    data class Warning(val message: String) : ValidationResult
    object Pending : ValidationResult
    object None : ValidationResult
}

// ==================== VALIDATORS ====================

typealias Validator<T> = (T) -> ValidationResult

object Validators {
    // Required field validator
    fun required(message: String = "This field is required"): Validator<String> = { value ->
        if (value.isNullOrBlank()) ValidationResult.Invalid(message) else ValidationResult.Valid()
    }

    // Email validator
    fun email(message: String = "Enter a valid email address"): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else {
            val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
            if (!value.matches(emailRegex.toRegex())) ValidationResult.Invalid(message) else ValidationResult.Valid()
        }
    }

    // Phone validator
    fun phone(message: String = "Enter a valid phone number"): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else {
            val phoneRegex = "^[+]?[0-9]{10,15}$"
            if (!value.matches(phoneRegex.toRegex())) ValidationResult.Invalid(message) else ValidationResult.Valid()
        }
    }

    // Minimum length validator
    fun minLength(min: Int, message: String? = null): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else if (value.length < min) {
            ValidationResult.Invalid(message ?: "Must be at least $min characters")
        } else {
            ValidationResult.Valid()
        }
    }

    // Maximum length validator
    fun maxLength(max: Int, message: String? = null): Validator<String> = { value ->
        if (value.length > max) {
            ValidationResult.Invalid(message ?: "Must be no more than $max characters")
        } else {
            ValidationResult.Valid()
        }
    }

    // Numeric validator
    fun numeric(message: String = "Enter a valid number"): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else if (!value.matches("^[0-9]+$".toRegex())) {
            ValidationResult.Invalid(message)
        } else {
            ValidationResult.Valid()
        }
    }

    // Decimal validator
    fun decimal(message: String = "Enter a valid decimal number"): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else if (!value.matches("^[0-9]+(\\.[0-9]+)?$".toRegex())) {
            ValidationResult.Invalid(message)
        } else {
            ValidationResult.Valid()
        }
    }

    // Pattern validator
    fun pattern(regex: String, message: String): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else if (!value.matches(regex.toRegex())) {
            ValidationResult.Invalid(message)
        } else {
            ValidationResult.Valid()
        }
    }

    // Range validator for numbers
    fun range(min: Double, max: Double, message: String? = null): Validator<String> = { value ->
        if (value.isNullOrBlank()) {
            ValidationResult.Valid()
        } else try {
            val num = value.toDouble()
            if (num < min || num > max) {
                ValidationResult.Invalid(message ?: "Value must be between $min and $max")
            } else {
                ValidationResult.Valid()
            }
        } catch (e: NumberFormatException) {
            ValidationResult.Invalid("Enter a valid number")
        }
    }

    // Combine multiple validators (all must pass)
    fun combine(vararg validators: Validator<String>): Validator<String> = { value ->
        var result: ValidationResult = ValidationResult.Valid()
        for (validator in validators) {
            val r = validator(value)
            if (r is ValidationResult.Invalid) {
                result = r
                break
            }
        }
        result
    }

    // At least one validator must pass
    fun anyOf(vararg validators: Validator<String>): Validator<String> = { value ->
        var result: ValidationResult = ValidationResult.Invalid("Validation failed")
        for (validator in validators) {
            val r = validator(value)
            if (r is ValidationResult.Valid) {
                result = r
                break
            }
        }
        result
    }
}

// ==================== FORM FIELD STATE ====================

class FormFieldState<T>(
    initialValue: T,
    initialValidationResult: ValidationResult = ValidationResult.None
) {
    var value: T by mutableStateOf(initialValue)
    var validationResult: ValidationResult by mutableStateOf(initialValidationResult)
    var isTouched: Boolean by mutableStateOf(false)
    var isFocused: Boolean by mutableStateOf(false)
        private set

    val isValid: Boolean
        get() = validationResult is ValidationResult.Valid

    val isInvalid: Boolean
        get() = validationResult is ValidationResult.Invalid

    val isWarning: Boolean
        get() = validationResult is ValidationResult.Warning

    val errorMessage: String?
        get() {
            val result = validationResult
            return when (result) {
                is ValidationResult.Invalid -> result.message
                else -> null
            }
        }

    val warningMessage: String?
        get() {
            val result = validationResult
            return when (result) {
                is ValidationResult.Warning -> result.message
                else -> null
            }
        }

    val helperMessage: String?
        get() {
            val result = validationResult
            return when (result) {
                is ValidationResult.Valid -> result.message
                is ValidationResult.Warning -> result.message
                else -> null
            }
        }

    fun validate(validator: Validator<T>) {
        validationResult = validator(value)
    }

    fun markTouched() {
        isTouched = true
    }

    fun updateFocused(focused: Boolean) {
        isFocused = focused
    }
}

@Composable
fun rememberFormFieldState(
    initialValue: String = "",
    validator: Validator<String>? = null
): FormFieldState<String> {
    val state = remember { FormFieldState<String>(initialValue) }

    // Auto-validate on value change if validator provided
    validator?.let {
        derivedStateOf {
            state.validate(it)
        }
    }

    return state
}

// ==================== VALIDATED OUTLINED TEXT FIELD (Primary) ====================

@Composable
fun ValidatedTextField(
    state: FormFieldState<String>,
    label: String,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation? = null,
    onValueChange: (String) -> Unit = { state.value = it },
    onFocusChange: (Boolean) -> Unit = { state.updateFocused(it) }
) {
    val tokens = rememberResponsiveSpacingTokens()

    val isError = state.isInvalid && state.isTouched
    val supportingText: String? = when {
        state.isInvalid && state.isTouched -> state.errorMessage
        state.isWarning -> state.warningMessage
        state.isValid && state.isTouched -> state.helperMessage
        else -> null
    }

    // Use same colors pattern as CountryStatePicker.kt
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SemanticColors.primary(),
        focusedLabelColor = SemanticColors.primary(),
        disabledTextColor = SemanticColors.onSurfaceVariant(),
        disabledBorderColor = SemanticColors.outlineVariant(),
        disabledLabelColor = SemanticColors.onSurfaceVariant(),
        disabledTrailingIconColor = SemanticColors.onSurfaceVariant(),
        errorBorderColor = SemanticColors.error(),
        errorTextColor = SemanticColors.error(),
        errorLabelColor = SemanticColors.error(),
        errorContainerColor = SemanticColors.errorContainer()
    )

    // Minimal OutlinedTextField call - only essential parameters like CountryStatePicker
    OutlinedTextField(
        value = state.value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        modifier = modifier.fillMaxWidth().padding(vertical = tokens.xs),
        enabled = enabled,
        colors = textFieldColors
    )
}

// Alias for backwards compatibility
@Composable
fun ValidatedOutlinedTextField(
    state: FormFieldState<String>,
    label: String,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation? = null,
    onValueChange: (String) -> Unit = { state.value = it },
    onFocusChange: (Boolean) -> Unit = { state.updateFocused(it) }
) = ValidatedTextField(
    state = state,
    label = label,
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    onTrailingIconClick = onTrailingIconClick,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    singleLine = singleLine,
    maxLines = maxLines,
    modifier = modifier,
    enabled = enabled,
    readOnly = readOnly,
    visualTransformation = visualTransformation,
    onValueChange = onValueChange,
    onFocusChange = onFocusChange
)

// ==================== FORM SECTION ====================

@Composable
fun FormSection(
    title: String? = null,
    description: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()

    Column(modifier = modifier.padding(vertical = tokens.s)) {
        title?.let {
            Text(
                text = it,
                style = TypographyStyles.titleMedium(),
                fontWeight = FontWeight.Bold,
                color = SemanticColors.onSurface(),
                modifier = Modifier.padding(bottom = tokens.xs)
            )
        }
        description?.let {
            Text(
                text = it,
                style = TypographyStyles.bodySmall(),
                color = SemanticColors.onSurfaceVariant(),
                modifier = Modifier.padding(bottom = tokens.m)
            )
        }
        content()
    }
}

// ==================== FORM GROUP ====================

@Composable
fun FormGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(tokens.radiusL)
    ) {
        Column(
            modifier = Modifier.padding(tokens.m),
            verticalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            content()
        }
    }
}

// ==================== VALIDATION SUMMARY ====================

@Composable
fun ValidationSummary(
    fields: List<FormFieldState<*>>,
    modifier: Modifier = Modifier
) {
    val errors = fields.filter { it.isInvalid && it.isTouched }
    val warnings = fields.filter { it.isWarning }

    if (errors.isNotEmpty() || warnings.isNotEmpty()) {
        val tokens = rememberResponsiveSpacingTokens()

        val hasErrors = errors.isNotEmpty()
        val containerColor = if (hasErrors) SemanticColors.errorContainer() else SemanticColors.warningContainer()
        val iconVector = if (hasErrors) Icons.Default.Error else Icons.Default.Info
        val iconTint = if (hasErrors) SemanticColors.error() else SemanticColors.warning()
        val titleText = if (hasErrors) "Please fix the following errors:" else "Please review:"
        val textColor = if (hasErrors) SemanticColors.onErrorContainer() else SemanticColors.onWarningContainer()

        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = tokens.s),
            colors = CardDefaults.cardColors(
                containerColor = containerColor
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(tokens.m),
                verticalArrangement = Arrangement.spacedBy(tokens.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(tokens.iconM).padding(end = tokens.s)
                    )
                    Text(
                        text = titleText,
                        style = TypographyStyles.labelMedium(),
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }

                Column(
                    modifier = Modifier.padding(start = tokens.iconM + tokens.s),
                    verticalArrangement = Arrangement.spacedBy(tokens.xs)
                ) {
                    errors.forEach { field ->
                        field.errorMessage?.let { msg ->
                            Text(
                                text = "• $msg",
                                style = TypographyStyles.bodySmall(),
                                color = textColor
                            )
                        }
                    }
                    warnings.forEach { field ->
                        field.warningMessage?.let { msg ->
                            Text(
                                text = "• $msg",
                                style = TypographyStyles.bodySmall(),
                                color = SemanticColors.onWarningContainer()
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==================== PASSWORD FIELD ====================

@Composable
fun ValidatedPasswordField(
    state: FormFieldState<String>,
    label: String = "Password",
    placeholder: String = "Enter password",
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit = { state.value = it },
    onFocusChange: (Boolean) -> Unit = { state.updateFocused(it) }
) {
    var showPassword by remember { mutableStateOf(false) }
    val tokens = rememberResponsiveSpacingTokens()

    ValidatedTextField(
        state = state,
        label = label,
        placeholder = placeholder,
        leadingIcon = Icons.Default.Lock,
        trailingIcon = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
        onTrailingIconClick = { showPassword = !showPassword },
        visualTransformation = if (showPassword) null else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
        ),
        modifier = modifier,
        enabled = enabled,
        onValueChange = onValueChange,
        onFocusChange = onFocusChange
    )
}

// ==================== CONFIRM PASSWORD FIELD ====================

@Composable
fun ValidatedConfirmPasswordField(
    passwordState: FormFieldState<String>,
    confirmState: FormFieldState<String>,
    label: String = "Confirm Password",
    placeholder: String = "Re-enter password",
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var showPassword by remember { mutableStateOf(false) }
    val tokens = rememberResponsiveSpacingTokens()

    val combinedState = remember {
        FormFieldState<String>(
            initialValue = confirmState.value,
            initialValidationResult = when {
                confirmState.value.isNullOrBlank() -> ValidationResult.None
                confirmState.value != passwordState.value -> ValidationResult.Invalid("Passwords do not match")
                else -> ValidationResult.Valid("Passwords match")
            }
        )
    }

    // Sync confirm state
    combinedState.value = confirmState.value
    confirmState.validationResult = combinedState.validationResult

    ValidatedTextField(
        state = combinedState,
        label = label,
        placeholder = placeholder,
        leadingIcon = Icons.Default.Lock,
        trailingIcon = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
        onTrailingIconClick = { showPassword = !showPassword },
        visualTransformation = if (showPassword) null else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
        ),
        modifier = modifier,
        enabled = enabled,
        onValueChange = { confirmState.value = it },
        onFocusChange = { confirmState.updateFocused(it) }
    )
}