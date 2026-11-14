package com.resb.agencyonline.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import com.resb.agencyonline.ui.theme.SemanticColors
import com.resb.agencyonline.ui.theme.TypographyStyles
import com.resb.agencyonline.ui.theme.rememberResponsiveSpacingTokens

/**
 * Search Components for AgencyOnline
 * Provides consistent search UX with suggestions, recent queries, filters, and voice input.
 */

/**
 * Search bar variant
 */
enum class SearchBarVariant {
    DEFAULT,    // Standard search bar
    MINIMAL,    // Compact, icon-only until focused
    EXPANDED    // Full-width with suggestions dropdown
}

/**
 * Search filter item
 */
data class SearchFilter(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    val count: Int? = null,
    val isSelected: Boolean = false
)

/**
 * Search suggestion item
 */
data class SearchSuggestion(
    val text: String,
    val type: SuggestionType = SuggestionType.QUERY,
    val icon: ImageVector? = null,
    val metadata: String? = null
) {
    enum class SuggestionType {
        QUERY,      // Recent search query
        RESULT,     // Direct result (item, product, etc.)
        CATEGORY,   // Category filter
        FILTER      // Applied filter
    }
}

/**
 * Callback for search events
 */
interface SearchCallback {
    fun onQueryChange(query: String)
    fun onSearchSubmit(query: String)
    fun onSuggestionClick(suggestion: SearchSuggestion)
    fun onFilterChange(filters: List<SearchFilter>)
    fun onVoiceInputClick()
    fun onClearClick()
}

/**
 * Default empty callback implementation
 */
object EmptySearchCallback : SearchCallback {
    override fun onQueryChange(query: String) {}
    override fun onSearchSubmit(query: String) {}
    override fun onSuggestionClick(suggestion: SearchSuggestion) {}
    override fun onFilterChange(filters: List<SearchFilter>) {}
    override fun onVoiceInputClick() {}
    override fun onClearClick() {}
}

/**
 * Main Search Bar Component
 *
 * @param query Current search query
 * @param onQueryChange Callback when query changes
 * @param onSearchSubmit Callback when search is submitted
 * @param placeholder Placeholder text
 * @param variant Search bar variant
 * @param leadingIcon Leading icon (default: Search)
 * @param showTrailingIcons Trailing icons (filter, voice, clear)
 * @param isLoading Whether search is in progress
 * @param suggestions List of suggestions to show
 * @param onSuggestionClick Callback for suggestion clicks
 * @param filters Active filters
 * @param onFilterClick Callback for filter clicks
 * @param modifier Modifier
 * @param enabled Whether search is enabled
 * @param focusRequester Focus requester for programmatic focus
 * @param keyboardOptions Keyboard options
 * @param keyboardActions Keyboard actions
 */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit = {},
    placeholder: String = "Search...",
    variant: SearchBarVariant = SearchBarVariant.DEFAULT,
    leadingIcon: ImageVector = Icons.Default.Search,
    showTrailingIcons: Boolean = true,
    isLoading: Boolean = false,
    suggestions: List<SearchSuggestion> = emptyList(),
    onSuggestionClick: (SearchSuggestion) -> Unit = {},
    filters: List<SearchFilter> = emptyList(),
    onFilterClick: (SearchFilter) -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default.copy(
        imeAction = ImeAction.Search,
        keyboardType = KeyboardType.Text
    ),
    keyboardActions: KeyboardActions = KeyboardActions(onSearch = { onSearchSubmit(query) })
) {
    val tokens = rememberResponsiveSpacingTokens()
    val isFocused = remember { mutableStateOf(false) }
    val showSuggestions = remember { mutableStateOf(false) }
    val expandedWidth = animateDpAsState(
        targetValue = if (isFocused.value || query.isNotEmpty()) tokens.xxxl * 4 else tokens.xxxl * 2,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 200f)
    )
    val suggestionAlpha = animateFloatAsState(
        targetValue = if (showSuggestions.value && suggestions.isNotEmpty()) 1f else 0f,
        animationSpec = tween(150)
    )

    val showClear = query.isNotEmpty()
    val hasFilters = filters.any { it.isSelected }

    Box(modifier = modifier) {
        // Main search field container
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .width(if (variant == SearchBarVariant.MINIMAL) expandedWidth.value else androidx.compose.ui.unit.Dp.Unspecified)
                .height(tokens.inputHeight),
            colors = CardDefaults.cardColors(
                containerColor = SemanticColors.surface()
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (isFocused.value) tokens.elevation2 else tokens.elevation1
            ),
            shape = RoundedCornerShape(tokens.radiusL)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = tokens.m)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        isFocused.value = focusState.isFocused
                        showSuggestions.value = focusState.isFocused && suggestions.isNotEmpty()
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { _: Offset -> focusRequester.requestFocus() })
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.s)
            ) {
                // Leading icon
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (isFocused.value) SemanticColors.primary() else SemanticColors.onSurfaceVariant(),
                        modifier = Modifier.size(tokens.iconM)
                    )
                }

                // Search text field
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .focusRequester(focusRequester),
                    placeholder = @Composable { Text(text = placeholder, style = TypographyStyles.bodyMedium(), color = SemanticColors.onSurfaceVariant()) },
                    singleLine = true,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    enabled = enabled,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = SemanticColors.primary(),
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        disabledTextColor = SemanticColors.onSurfaceVariant(),
                        focusedPlaceholderColor = SemanticColors.onSurfaceVariant(),
                        unfocusedPlaceholderColor = SemanticColors.onSurfaceVariant(),
                        focusedTextColor = SemanticColors.onSurface(),
                        unfocusedTextColor = SemanticColors.onSurface(),
                        cursorColor = SemanticColors.primary(),
                        unfocusedContainerColor = SemanticColors.surface(),
                        focusedContainerColor = SemanticColors.surface()
                    ),
                    textStyle = TypographyStyles.bodyMedium(),
                    trailingIcon = {
                        if (showClear) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = SemanticColors.onSurfaceVariant()
                                )
                            }
                        }
                    }
                )

                // Loading indicator
                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .width(tokens.iconXL * 2)
                            .height(2.dp)
                            .padding(start = tokens.s),
                        color = SemanticColors.primary(),
                        trackColor = SemanticColors.surfaceVariant()
                    )
                }

                // Trailing icons
                if (showTrailingIcons) {
                    // Filter button
                    if (filters.isNotEmpty()) {
                        val selectedCount = filters.count { it.isSelected }
                        IconButton(
                            onClick = { /* Show filter bottom sheet */ },
                            modifier = Modifier.size(tokens.iconL),
                            colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
                                containerColor = if (hasFilters) SemanticColors.primaryContainer() else Color.Transparent
                            )
                        ) {
                            Box(
                                modifier = Modifier.size(tokens.iconM),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Filters",
                                    tint = if (hasFilters) SemanticColors.primary() else SemanticColors.onSurfaceVariant()
                                )
                                if (selectedCount > 0) {
                                    // Badge for active filters
                                    Box(
                                        modifier = Modifier
                                            .size(tokens.iconXS)
                                            .align(Alignment.TopEnd)
                                            .offset { IntOffset((-tokens.xs.value).roundToInt(), tokens.xs.value.roundToInt()) }
                                            .background(SemanticColors.error(), CircleShape)
                                    ) {
                                        if (selectedCount <= 9) {
                                            Text(
                                                text = "$selectedCount",
                                                style = TypographyStyles.labelSmall(),
                                                color = SemanticColors.onError(),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Voice input button
                    IconButton(
                        onClick = { EmptySearchCallback.onVoiceInputClick() },
                        modifier = Modifier.size(tokens.iconL),
                        enabled = enabled
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice search",
                            tint = SemanticColors.onSurfaceVariant()
                        )
                    }

                    // Clear button
                    if (showClear) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(tokens.iconL)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = SemanticColors.onSurfaceVariant()
                            )
                        }
                    }
                }
            }
        }

        // Suggestions dropdown
        if (showSuggestions.value && suggestions.isNotEmpty() && isFocused.value) {
            SearchSuggestionsDropdown(
                suggestions = suggestions,
                onSuggestionClick = { suggestion ->
                    onSuggestionClick(suggestion)
                    onSearchSubmit(suggestion.text)
                    showSuggestions.value = false
                    focusRequester.requestFocus()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tokens.inputHeight + tokens.xs)
                    .graphicsLayer { alpha = suggestionAlpha.value }
            )
        }
    }
}

/**
 * Search Suggestions Dropdown
 */
@Composable
fun SearchSuggestionsDropdown(
    suggestions: List<SearchSuggestion>,
    onSuggestionClick: (SearchSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = tokens.m * 4, max = tokens.xxxl * 3),
        colors = CardDefaults.cardColors(
            containerColor = SemanticColors.surface()
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation3),
        shape = RoundedCornerShape(tokens.radiusL)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(tokens.xs)
        ) {
            suggestions.forEach { suggestion ->
                SearchSuggestionItem(
                    suggestion = suggestion,
                    onClick = { onSuggestionClick(suggestion) },
                    modifier = Modifier.fillMaxWidth().padding(tokens.s)
                )
            }
        }
    }
}

/**
 * Individual Search Suggestion Item
 */
@Composable
fun SearchSuggestionItem(
    suggestion: SearchSuggestion,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val icon = when (suggestion.type) {
        SearchSuggestion.SuggestionType.QUERY -> Icons.Default.Search
        SearchSuggestion.SuggestionType.RESULT -> suggestion.icon ?: Icons.Default.Search
        SearchSuggestion.SuggestionType.CATEGORY -> Icons.Default.FilterList
        SearchSuggestion.SuggestionType.FILTER -> Icons.Default.FilterList
    }
    val iconTint = when (suggestion.type) {
        SearchSuggestion.SuggestionType.QUERY -> SemanticColors.onSurfaceVariant()
        SearchSuggestion.SuggestionType.RESULT -> SemanticColors.primary()
        SearchSuggestion.SuggestionType.CATEGORY -> SemanticColors.secondary()
        SearchSuggestion.SuggestionType.FILTER -> SemanticColors.tertiary()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(tokens.listItemHeight)
            .padding(horizontal = tokens.m, vertical = tokens.xs)
            .background(Color.Transparent)
            .clip(RoundedCornerShape(tokens.radiusM))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { _: Offset -> onClick() })
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.m)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(tokens.iconM)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tokens.xs / 2)
            ) {
                Text(
                    text = suggestion.text,
                    style = TypographyStyles.bodyMedium(),
                    color = SemanticColors.onSurface(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                suggestion.metadata?.let {
                    Text(
                        text = it,
                        style = TypographyStyles.bodySmall(),
                        color = SemanticColors.onSurfaceVariant(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Chevron or action indicator
            when (suggestion.type) {
                SearchSuggestion.SuggestionType.RESULT -> {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Open result",
                        tint = SemanticColors.onSurfaceVariant(),
                        modifier = Modifier.size(tokens.iconS)
                    )
                }
                SearchSuggestion.SuggestionType.FILTER -> {
                    Text(
                        text = "Active",
                        style = TypographyStyles.labelSmall(),
                        color = SemanticColors.primary(),
                        fontWeight = FontWeight.Bold
                    )
                }
                SearchSuggestion.SuggestionType.QUERY, SearchSuggestion.SuggestionType.CATEGORY -> {
                    // No trailing icon for query and category types
                }
            }
        }
    }
}

/**
 * Search Filter Chips Row
 * Horizontal scrolling chips for active filters
 */
@Composable
fun SearchFilterChips(
    filters: List<SearchFilter>,
    onFilterClick: (SearchFilter) -> Unit,
    onRemoveFilter: (SearchFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val activeFilters = filters.filter { it.isSelected }

    if (activeFilters.isNotEmpty()) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.m, vertical = tokens.xs),
            horizontalArrangement = Arrangement.spacedBy(tokens.s)
        ) {
            // "Filters:" label
            Text(
                text = "Filters:",
                style = TypographyStyles.labelMedium(),
                color = SemanticColors.onSurfaceVariant(),
                modifier = Modifier
                    .widthIn(min = 0.dp)
                    .padding(vertical = tokens.xs)
                    .align(Alignment.CenterVertically)
            )

            // Active filter chips
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                horizontalArrangement = Arrangement.spacedBy(tokens.s)
            ) {
                items(activeFilters) { filter ->
                    FilterChipView(
                        filter = filter,
                        onClick = { onFilterClick(filter) },
                        onRemove = { onRemoveFilter(filter) },
                        isSelected = true
                    )
                }
            }

            // Clear all button
            TextButton(
                onClick = { filters.forEach { onRemoveFilter(it) } },
                modifier = Modifier
                    .widthIn(min = 0.dp)
                    .padding(vertical = tokens.xs)
                    .align(Alignment.CenterVertically)
            ) {
                Text(
                    text = "Clear all",
                    style = TypographyStyles.labelMedium(),
                    color = SemanticColors.primary()
                )
            }
        }
    }
}

/**
 * Individual Filter Chip
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterChipView(
    filter: SearchFilter,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = rememberResponsiveSpacingTokens()

    val containerColor = if (isSelected) SemanticColors.primaryContainer() else SemanticColors.surfaceVariant()
    val contentColor = if (isSelected) SemanticColors.onPrimaryContainer() else SemanticColors.onSurfaceVariant()

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier
            .height(tokens.buttonHeightSmall)
            .padding(horizontal = tokens.s),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = containerColor,
            labelColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.38f),
            disabledLabelColor = contentColor.copy(alpha = 0.38f),
            selectedContainerColor = containerColor,
            selectedLabelColor = contentColor
        ),
        shape = RoundedCornerShape(tokens.radiusFull),
        leadingIcon = { filter.icon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(tokens.iconS)
            )
        }},
        label = {
            Text(
                text = filter.label,
                style = TypographyStyles.labelMedium(),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
    // Handle onRemove separately if needed
    if (onRemove != null) {
        // The onRemove callback could be handled by parent
    }
}

/**
 * Search Filter Bottom Sheet
 * Modal bottom sheet for selecting filters
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFilterBottomSheet(
    filters: List<SearchFilter>,
    onFiltersChange: (List<SearchFilter>) -> Unit,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    title: String = "Filters",
    showSearch: Boolean = false,
    searchQuery: String = "",
    onSearchChange: (String) -> Unit = {}
) {
    val tokens = rememberResponsiveSpacingTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // Update sheet state based on isOpen
    LaunchedEffect(isOpen) {
        if (isOpen) {
            scope.launch { sheetState.show() }
        } else {
            scope.launch { sheetState.hide() }
        }
    }

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = tokens.radiusXL, topEnd = tokens.radiusXL),
        containerColor = SemanticColors.surface(),
        contentColor = SemanticColors.onSurface(),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tokens.m),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .background(SemanticColors.outlineVariant(), RoundedCornerShape(tokens.radiusFull))
                )
            }
        }
    ) {
        SearchFilterBottomSheetContent(
            filters = filters,
            onFiltersChange = onFiltersChange,
            onDismiss = onDismiss,
            title = title,
            showSearch = showSearch,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange
        )
    }
}

@Composable
private fun SearchFilterBottomSheetContent(
    filters: List<SearchFilter>,
    onFiltersChange: (List<SearchFilter>) -> Unit,
    onDismiss: () -> Unit,
    title: String,
    showSearch: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit
) {
    val tokens = rememberResponsiveSpacingTokens()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.m)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.m),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = TypographyStyles.titleLarge(),
                fontWeight = FontWeight.Bold,
                color = SemanticColors.onSurface()
            )

            // Search within filters
            if (showSearch) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.width(tokens.xxxl),
                    placeholder = { Text("Search filters...", style = TypographyStyles.bodySmall(), color = SemanticColors.onSurfaceVariant()) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SemanticColors.onSurfaceVariant(), modifier = Modifier.size(tokens.iconS).padding(start = tokens.s)) },
                    colors = TextFieldDefaults.colors(
                        unfocusedIndicatorColor = SemanticColors.outlineVariant(),
                        focusedIndicatorColor = SemanticColors.primary(),
                        unfocusedContainerColor = SemanticColors.surface(),
                        focusedContainerColor = SemanticColors.surface(),
                        cursorColor = SemanticColors.primary()
                    ),
                    textStyle = TypographyStyles.bodySmall()
                )
            }

            // Clear all selected
            val selectedCount = filters.count { it.isSelected }
            if (selectedCount > 0) {
                TextButton(
                    onClick = { filters.forEach { onFiltersChange(filters.map { it.copy(isSelected = false) }) } }
                ) {
                    Text(text = "Clear all", style = TypographyStyles.labelMedium(), color = SemanticColors.primary())
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SemanticColors.outlineVariant())
        )

        // Filter groups
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.m),
            verticalArrangement = Arrangement.spacedBy(tokens.l)
        ) {
            filters.groupBy { it.id.takeWhile { it != '_' }.takeIf { it.isNotBlank() } ?: "General" }
                .forEach { (groupName, groupFilters) ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(tokens.s)
                    ) {
                        Text(
                            text = groupName.replace("_", " ").replaceFirstChar { it.uppercase() },
                            style = TypographyStyles.labelLarge(),
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.onSurfaceVariant()
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(tokens.xs)
                        ) {
                            groupFilters.forEach { filter ->
                                FilterChip(
                                    selected = filter.isSelected,
                                    onClick = { onFiltersChange(filters.map { if (it == filter) it.copy(isSelected = !it.isSelected) else it }) },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = tokens.s),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = if (filter.isSelected) SemanticColors.primaryContainer() else SemanticColors.surfaceVariant(),
                                        labelColor = if (filter.isSelected) SemanticColors.onPrimaryContainer() else SemanticColors.onSurfaceVariant(),
                                        disabledContainerColor = SemanticColors.surfaceVariant().copy(alpha = 0.38f),
                                        disabledLabelColor = SemanticColors.onSurfaceVariant().copy(alpha = 0.38f),
                                        selectedContainerColor = SemanticColors.primaryContainer(),
                                        selectedLabelColor = SemanticColors.onPrimaryContainer()
                                    ),
                                    shape = RoundedCornerShape(tokens.radiusFull),
                                    leadingIcon = { filter.icon?.let {
                                        Icon(imageVector = it, contentDescription = null, tint = if (filter.isSelected) SemanticColors.onPrimaryContainer() else SemanticColors.onSurfaceVariant(), modifier = Modifier.size(tokens.iconS))
                                    }},
                                    label = { Text(text = filter.label, style = TypographyStyles.labelMedium(), color = if (filter.isSelected) SemanticColors.onPrimaryContainer() else SemanticColors.onSurfaceVariant(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
        }
    }
}