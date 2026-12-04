package com.resb.agencyonline.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    nextFocusRequester: FocusRequester? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    errorMessage: String? = null,
    onImeAction: (() -> Unit)? = null,
    scrollState: ScrollState? = null,
    scope: CoroutineScope? = null,
    readOnly: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    var yPosition by remember { mutableFloatStateOf(0f) }

    // Use TextFieldValue internally to control cursor position (keep at end of text)
    val textFieldValue = remember { mutableStateOf(
        TextFieldValue(
            text = value,
            selection = TextRange(value.length)
        )
    ) }

    // Update internal TextFieldValue when external value changes
    if (textFieldValue.value.text != value) {
        textFieldValue.value = TextFieldValue(text = value, selection = androidx.compose.ui.text.TextRange(value.length))
    }

    OutlinedTextField(
        value = textFieldValue.value,
        onValueChange = if (readOnly) { _ -> } else { newValue ->
            // Keep cursor at end of text after each change
            val updatedValue = TextFieldValue(
                text = newValue.text,
                selection = androidx.compose.ui.text.TextRange(newValue.text.length),
                composition = newValue.composition
            )
            textFieldValue.value = updatedValue
            onValueChange(newValue.text)
        },
        label = { Text(label, color = Color.LightGray) },
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onGloballyPositioned { coordinates: LayoutCoordinates ->
                yPosition = coordinates.positionInParent().y
            }
            .onFocusChanged { focusState: FocusState ->
                if (focusState.isFocused && scrollState != null && scope != null) {
                    scope.launch {
                        val target = (yPosition - 40f).coerceAtLeast(0f)
                        scrollState.animateScrollTo(target.roundToInt())
                    }
                }
            },
        singleLine = true,
        isError = isError,
        supportingText = errorMessage?.let {
            {
                Text(
                    it,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.error
                )
            }
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = KeyboardActions(
            onNext = { nextFocusRequester?.requestFocus() },
            onDone = { onImeAction?.invoke() }
        ),
        interactionSource = interactionSource,
        readOnly = readOnly
    )
}