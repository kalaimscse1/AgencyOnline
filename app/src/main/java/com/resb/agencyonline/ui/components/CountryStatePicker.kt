package com.resb.agencyonline.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.util.CustomDialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.Country
import com.resb.agencyonline.model.State
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.settings.common.CountryViewModel

/**
 * Reusable country + state picker.
 *
 * Usage:
 * ```
 * CountryStatePicker(
 *     selectedCountry = country,
 *     selectedState   = stateName,
 *     onCountrySelected = { name -> country = name },
 *     onStateSelected   = { name, code -> stateName = name; stateCode = code }
 * )
 * ```
 *
 * @param selectedCountry  Current country name shown in the field.
 * @param selectedState    Current state name shown in the field.
 * @param onCountrySelected Called with the chosen country name.
 * @param onStateSelected   Called with (stateName, stateCode) of the chosen state.
 * @param modifier          Optional modifier for the outer Column.
 * @param viewModel         Hilt-provided CountryViewModel (shared if same nav scope).
 */
@Composable
fun CountryStatePicker(
    selectedCountry: String,
    selectedState: String,
    onCountrySelected: (name: String) -> Unit,
    onStateSelected: (name: String, code: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CountryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val countries by viewModel.countries.collectAsStateWithLifecycle()
    val states by viewModel.states.collectAsStateWithLifecycle()

    var showCountryDialog by remember { mutableStateOf(false) }
    var showStateDialog by remember { mutableStateOf(false) }

    // Trigger load the first time the picker is composed
    LaunchedEffect(Unit) { viewModel.loadCountries() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {

        // ── Country field ──────────────────────────────────────────────────
        OutlinedTextField(
            value = selectedCountry,
            onValueChange = {},
            readOnly = true,
            label = { Text("Country") },
            trailingIcon = {
                if (uiState is CountryViewModel.UiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = PrimaryGreen
                    )
                } else {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { if (uiState is CountryViewModel.UiState.Success) showCountryDialog = true },
            enabled = false,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedBorderColor = PrimaryGreen,
                focusedLabelColor = PrimaryGreen
            )
        )

        // ── State field ────────────────────────────────────────────────────
        OutlinedTextField(
            value = selectedState,
            onValueChange = {},
            readOnly = true,
            label = { Text("State") },
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { if (states.isNotEmpty()) showStateDialog = true },
            enabled = false,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = if (states.isNotEmpty())
                    MaterialTheme.colorScheme.outline
                else
                    MaterialTheme.colorScheme.outlineVariant,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedBorderColor = PrimaryGreen,
                focusedLabelColor = PrimaryGreen
            )
        )
    }

    // ── Country picker dialog ──────────────────────────────────────────────
    if (showCountryDialog) {
        CountryPickerDialog(
            countries = countries,
            onSelect = { country ->
                onCountrySelected(country.name)
                viewModel.selectCountry(country)
                onStateSelected("", "") // reset state when country changes
                showCountryDialog = false
            },
            onDismiss = { showCountryDialog = false }
        )
    }

    // ── State picker dialog ────────────────────────────────────────────────
    if (showStateDialog) {
        StatePickerDialog(
            states = states,
            onSelect = { state ->
                onStateSelected(state.name, state.state_code ?: "")
                showStateDialog = false
            },
            onDismiss = { showStateDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Internal dialogs
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CountryPickerDialog(
    countries: List<Country>,
    onSelect: (Country) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, countries) {
        if (query.isBlank()) countries
        else countries.filter { it.name.contains(query, ignoreCase = true) }
    }

    CustomDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Select Country",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search country…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(filtered, key = { it.iso2 }) { country ->
                        CountryStateItem(
                            primary = country.name,
                            secondary = country.iso2,
                            onClick = { onSelect(country) }
                        )
                        HorizontalDivider(thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatePickerDialog(
    states: List<State>,
    onSelect: (State) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, states) {
        if (query.isBlank()) states
        else states.filter { it.name.contains(query, ignoreCase = true) }
    }

    CustomDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Select State",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search state…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(filtered, key = { it.name }) { state ->
                        CountryStateItem(
                            primary = state.name,
                            secondary = state.state_code ?: "",
                            onClick = { onSelect(state) }
                        )
                        HorizontalDivider(thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountryStateItem(
    primary: String,
    secondary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(primary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (secondary.isNotBlank()) {
            Text(
                secondary,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
