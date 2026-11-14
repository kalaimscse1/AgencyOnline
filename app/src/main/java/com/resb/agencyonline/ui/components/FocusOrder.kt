package com.resb.agencyonline.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens
import kotlin.math.max
import kotlin.math.min

/**
 * Focus Order Management for AgencyOnline
 * Provides accessible focus management for complex UI components:
 * - Focus trapping for modals/drawers
 * - Arrow key navigation for grids/lists
 * - Roving tabindex pattern
 * - Skip links for accessibility
 * - Focus announcements for screen readers
 */

/**
 * Focus order configuration
 */
data class FocusOrderConfig(
    val trapFocus: Boolean = false,
    val initialFocus: FocusTarget = FocusTarget.First,
    val wrapFocus: Boolean = true,
    val restoreFocus: Boolean = true
) {
    sealed class FocusTarget {
        object First : FocusTarget()
        object Last : FocusTarget()
        object None : FocusTarget()
        data class Custom(val id: String) : FocusTarget()
    }
}

/**
 * Focus order context interface
 */
interface FocusOrderContext {
    val focusOrder: List<String>
    val currentIndex: androidx.compose.runtime.MutableState<Int>
    fun registerFocusable(id: String, requester: FocusRequester)
    fun unregisterFocusable(id: String)
    fun focusNext(): Boolean
    fun focusPrevious(): Boolean
    fun focusFirst(): Boolean
    fun focusLast(): Boolean
    fun focusById(id: String): Boolean
}

/**
 * Implementation of FocusOrderContext
 */
class FocusOrderContextImpl(
    private val focusManager: FocusManager,
    private val config: FocusOrderConfig
) : FocusOrderContext {
    private val _focusables = mutableStateMapOf<String, FocusRequester>()
    private val _focusOrder = mutableStateListOf<String>()

    override val focusOrder: List<String> get() = _focusOrder
    override val currentIndex = mutableStateOf(0)

    override fun registerFocusable(id: String, requester: FocusRequester) {
        if (!_focusables.containsKey(id)) {
            _focusables[id] = requester
            _focusOrder.add(id)
        }
    }

    override fun unregisterFocusable(id: String) {
        _focusables.remove(id)
        _focusOrder.remove(id)
    }

    override fun focusNext(): Boolean {
        if (_focusOrder.isEmpty()) return false

        val nextIndex = if (currentIndex.value < _focusOrder.size - 1) {
            currentIndex.value + 1
        } else if (config.wrapFocus) {
            0
        } else {
            return false
        }

        return focusAtIndex(nextIndex)
    }

    override fun focusPrevious(): Boolean {
        if (_focusOrder.isEmpty()) return false

        val prevIndex = if (currentIndex.value > 0) {
            currentIndex.value - 1
        } else if (config.wrapFocus) {
            _focusOrder.size - 1
        } else {
            return false
        }

        return focusAtIndex(prevIndex)
    }

    override fun focusFirst(): Boolean {
        if (_focusOrder.isEmpty()) return false
        return focusAtIndex(0)
    }

    override fun focusLast(): Boolean {
        if (_focusOrder.isEmpty()) return false
        return focusAtIndex(_focusOrder.size - 1)
    }

    override fun focusById(id: String): Boolean {
        val index = _focusOrder.indexOf(id)
        if (index >= 0) {
            return focusAtIndex(index)
        }
        return false
    }

    private fun focusAtIndex(index: Int): Boolean {
        if (index in _focusOrder.indices) {
            val id = _focusOrder[index]
            val requester = _focusables[id]
            if (requester != null) {
                try {
                    requester.requestFocus()
                    currentIndex.value = index
                    return true
                } catch (e: Exception) {
                    return false
                }
            }
        }
        return false
    }
}

val LocalFocusOrderContext = androidx.compose.runtime.compositionLocalOf<FocusOrderContext> {
    error("No FocusOrderContext provided")
}

/**
 * Focus Order Manager Composable
 * Wraps content and manages focus traversal according to config
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun FocusOrderManager(
    config: FocusOrderConfig = FocusOrderConfig(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val context = remember(config) {
        FocusOrderContextImpl(focusManager, config)
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalFocusOrderContext provides context
    ) {
        Box(modifier = modifier) {
            // Handle initial focus
            LaunchedEffect(Unit) {
                when (config.initialFocus) {
                    is FocusOrderConfig.FocusTarget.First -> context.focusFirst()
                    is FocusOrderConfig.FocusTarget.Last -> context.focusLast()
                    is FocusOrderConfig.FocusTarget.Custom -> context.focusById(config.initialFocus.id)
                    is FocusOrderConfig.FocusTarget.None -> { }
                }
            }

            // Global key handling
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.Tab -> {
                                    if (event.isShiftPressed) {
                                        context.focusPrevious()
                                    } else {
                                        context.focusNext()
                                    }
                                    true
                                }
                                Key.Enter -> {
                                    if (event.isCtrlPressed) {
                                        context.focusNext()
                                        true
                                    } else false
                                }
                                Key.Escape -> {
                                    focusManager.clearFocus()
                                    true
                                }
                                Key.MoveHome -> {
                                    if (event.isCtrlPressed) {
                                        context.focusFirst()
                                        true
                                    } else false
                                }
                                Key.MoveEnd -> {
                                    if (event.isCtrlPressed) {
                                        context.focusLast()
                                        true
                                    } else false
                                }
                                else -> false
                            }
                        } else false
                    }
            ) {
                content()
            }
        }
    }
}

/**
 * Focusable Item Composable
 * Registers item with FocusOrderContext and handles focus state
 */
@Composable
fun FocusableItem(
    id: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable (FocusRequester) -> Unit
) {
    val focusOrderContext = LocalFocusOrderContext.current
    val focusRequester = remember { FocusRequester() }

    DisposableEffect(key1 = id) {
        if (enabled) {
            focusOrderContext.registerFocusable(id, focusRequester)
        }
        onDispose {
            focusOrderContext.unregisterFocusable(id)
        }
    }

    val modifiedModifier = modifier
        .focusRequester(focusRequester)
        .focusProperties { canFocus = enabled }
        .onFocusChanged { focusState ->
            if (focusState.isFocused && enabled) {
                val index = focusOrderContext.focusOrder.indexOf(id)
                if (index >= 0) {
                    focusOrderContext.currentIndex.value = index
                }
            }
        }

    Box(modifier = modifiedModifier) {
        content(focusRequester)
    }
}

/**
 * Focusable with custom key handling
 */
@Composable
fun FocusableItemWithKeys(
    id: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onEnter: (() -> Unit)? = null,
    onSpace: (() -> Unit)? = null,
    onArrowUp: (() -> Unit)? = null,
    onArrowDown: (() -> Unit)? = null,
    onArrowLeft: (() -> Unit)? = null,
    onArrowRight: (() -> Unit)? = null,
    onEscape: (() -> Unit)? = null,
    content: @Composable (FocusRequester) -> Unit
) {
    val focusOrderContext = LocalFocusOrderContext.current
    val focusRequester = remember { FocusRequester() }

    DisposableEffect(key1 = id) {
        if (enabled) {
            focusOrderContext.registerFocusable(id, focusRequester)
        }
        onDispose {
            focusOrderContext.unregisterFocusable(id)
        }
    }

    val keyHandler = Modifier.onKeyEvent { event ->
        if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false

        when (event.key) {
            Key.Enter -> onEnter?.let { it(); true } ?: false
            Key.Spacebar -> onSpace?.let { it(); true } ?: false
            Key.DirectionUp -> onArrowUp?.let { it(); true } ?: false
            Key.DirectionDown -> onArrowDown?.let { it(); true } ?: false
            Key.DirectionLeft -> onArrowLeft?.let { it(); true } ?: false
            Key.DirectionRight -> onArrowRight?.let { it(); true } ?: false
            Key.Escape -> onEscape?.let { it(); true } ?: false
            else -> false
        }
    }

    Box(modifier = modifier
        .focusRequester(focusRequester)
        .then(keyHandler)
        .focusProperties { canFocus = enabled }
    ) {
        content(focusRequester)
    }
}

/**
 * Focus group container
 */
@Composable
fun FocusGroup(
    id: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .focusProperties { canFocus = true }
    ) {
        content()
    }
}

/**
 * Skip link for accessibility (jump to main content)
 */
@Composable
fun SkipLink(
    targetId: String,
    text: String = "Skip to main content",
    modifier: Modifier = Modifier
) {
    val focusOrderContext = LocalFocusOrderContext.current
    val tokens = rememberResponsiveSpacingTokens()
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .focusProperties { canFocus = true }
            .onFocusChanged { isFocused = it.isFocused }
            .padding(if (isFocused) tokens.s else 0.dp)
    ) {
        if (isFocused) {
            Card(
                onClick = { focusOrderContext.focusById(targetId) },
                shape = RoundedCornerShape(tokens.radiusM),
                colors = CardDefaults.cardColors(
                    containerColor = SemanticColors.primary(),
                    contentColor = SemanticColors.onPrimary()
                )
            ) {
                Text(
                    text = text,
                    style = TypographyStyles.labelMedium(),
                    modifier = Modifier.padding(tokens.s)
                )
            }
        }
    }
}

/**
 * Visual focus indicator overlay
 */
@Composable
fun FocusIndicator(
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()

    Box(
        modifier = modifier
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) SemanticColors.primary() else Color.Transparent,
                shape = RoundedCornerShape(tokens.radiusM)
            )
    ) {
        content()
    }
}

/**
 * Helper object for constructing focus configurations
 */
object FocusOrderUtils {
    /**
     * Create form focus order configuration
     */
    fun formFocusOrder(fieldIds: List<String>): FocusOrderConfig {
        return FocusOrderConfig(
            trapFocus = false,
            initialFocus = if (fieldIds.isNotEmpty()) {
                FocusOrderConfig.FocusTarget.Custom(fieldIds.first())
            } else {
                FocusOrderConfig.FocusTarget.First
            },
            wrapFocus = false
        )
    }

    /**
     * Create modal/dialog focus order configuration
     */
    fun modalFocusOrder(): FocusOrderConfig {
        return FocusOrderConfig(
            trapFocus = true,
            initialFocus = FocusOrderConfig.FocusTarget.First,
            wrapFocus = true,
            restoreFocus = true
        )
    }

    /**
     * Create navigation drawer focus order configuration
     */
    fun drawerFocusOrder(): FocusOrderConfig {
        return FocusOrderConfig(
            trapFocus = true,
            initialFocus = FocusOrderConfig.FocusTarget.First,
            wrapFocus = true
        )
    }

    /**
     * Create table/grid focus order configuration
     */
    fun tableFocusOrder(): FocusOrderConfig {
        return FocusOrderConfig(
            trapFocus = false,
            initialFocus = FocusOrderConfig.FocusTarget.First,
            wrapFocus = false
        )
    }
}

/**
 * Arrow key navigation modifier for lists/grids
 */
fun Modifier.arrowKeyNavigation(
    rowCount: Int,
    columnCount: Int,
    currentRow: Int,
    currentColumn: Int,
    onNavigate: (Int, Int) -> Unit
): Modifier {
    return this.onKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown) {
            when (event.key) {
                Key.DirectionUp -> {
                    if (currentRow > 0) {
                        onNavigate(currentRow - 1, currentColumn)
                        true
                    } else false
                }
                Key.DirectionDown -> {
                    if (currentRow < rowCount - 1) {
                        onNavigate(currentRow + 1, currentColumn)
                        true
                    } else false
                }
                Key.DirectionLeft -> {
                    if (currentColumn > 0) {
                        onNavigate(currentRow, currentColumn - 1)
                        true
                    } else false
                }
                Key.DirectionRight -> {
                    if (currentColumn < columnCount - 1) {
                        onNavigate(currentRow, currentColumn + 1)
                        true
                    } else false
                }
                Key.MoveHome -> {
                    if (event.isCtrlPressed) {
                        onNavigate(0, 0)
                    } else {
                        onNavigate(currentRow, 0)
                    }
                    true
                }
                Key.MoveEnd -> {
                    if (event.isCtrlPressed) {
                        onNavigate(rowCount - 1, columnCount - 1)
                    } else {
                        onNavigate(currentRow, columnCount - 1)
                    }
                    true
                }
                Key.PageUp -> {
                    val newRow = max(0, currentRow - 10)
                    onNavigate(newRow, currentColumn)
                    true
                }
                Key.PageDown -> {
                    val newRow = min(rowCount - 1, currentRow + 10)
                    onNavigate(newRow, currentColumn)
                    true
                }
                else -> false
            }
        } else false
    }
}

/**
 * Focus announcement for screen readers
 */
@Composable
fun FocusAnnouncer(
    message: String,
    isFocused: Boolean
) {
    val context = LocalContext.current
    LaunchedEffect(isFocused, message) {
        if (isFocused && message.isNotBlank()) {
            val accessibilityManager = context.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
            if (accessibilityManager.isEnabled) {
                @Suppress("DEPRECATION")
                val event = android.view.accessibility.AccessibilityEvent.obtain(
                    android.view.accessibility.AccessibilityEvent.TYPE_ANNOUNCEMENT
                )
                event.text.add(message)
                accessibilityManager.sendAccessibilityEvent(event)
            }
        }
    }
}

/**
 * Roving tabindex pattern for composite widgets
 */
@Composable
fun RovingTabIndex(
    items: List<String>,
    selectedIndex: Int,
    onSelectionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (String, Boolean, FocusRequester) -> Unit
) {
    val focusRequesters = items.map { remember { FocusRequester() } }
    val focusOrderContext = LocalFocusOrderContext.current

    // Register all items
    DisposableEffect(key1 = items) {
        items.forEachIndexed { index, id ->
            focusOrderContext.registerFocusable(id, focusRequesters[index])
        }
        onDispose {
            items.forEach { focusOrderContext.unregisterFocusable(it) }
        }
    }

    Row(modifier = modifier) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val itemModifier = Modifier
                .focusRequester(focusRequesters[index])
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionRight -> {
                                val nextIndex = if (index < items.size - 1) index + 1 else 0
                                focusRequesters[nextIndex].requestFocus()
                                onSelectionChange(nextIndex)
                                true
                            }
                            Key.DirectionLeft -> {
                                val prevIndex = if (index > 0) index - 1 else items.size - 1
                                focusRequesters[prevIndex].requestFocus()
                                onSelectionChange(prevIndex)
                                true
                            }
                            Key.MoveHome -> {
                                focusRequesters[0].requestFocus()
                                onSelectionChange(0)
                                true
                            }
                            Key.MoveEnd -> {
                                focusRequesters[items.size - 1].requestFocus()
                                onSelectionChange(items.size - 1)
                                true
                            }
                            else -> false
                        }
                    } else false
                }

            Box(modifier = itemModifier) {
                itemContent(item, isSelected, focusRequesters[index])
            }
        }
    }
}

/**
 * Utility function to create a focus manager for forms
 */
@Composable
fun rememberFocusManager(): FocusManager {
    return LocalFocusManager.current
}
