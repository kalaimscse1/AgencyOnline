package com.resb.agencyonline.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.Country
import com.resb.agencyonline.model.State
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.viewModel.settings.common.CountryViewModel
import kotlinx.coroutines.launch

/**
 * Reusable country + state dropdown picker.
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
    onCountrySelected: (name: String,code:String) -> Unit,
    onStateSelected: (name: String, code: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CountryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val countries by viewModel.countries.collectAsStateWithLifecycle()
    val states by viewModel.states.collectAsStateWithLifecycle()
    val countriesCode by viewModel.countriesCode.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var stateDropdownExpanded by remember { mutableStateOf(false) }

    var countryQuery by remember { mutableStateOf("") }
    var stateQuery by remember { mutableStateOf("") }

    val filteredCountries = remember(countryQuery, countries) {
        if (countryQuery.isBlank()) countries
        else countries.filter { it.name.contains(countryQuery, ignoreCase = true) }
    }

    val filteredStates = remember(stateQuery, states) {
        if (stateQuery.isBlank()) states
        else states.filter { it.name.contains(stateQuery, ignoreCase = true) }
    }

    // Trigger load the first time the picker is composed
    LaunchedEffect(Unit) { viewModel.loadCountries() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {

        // ── Country Dropdown Field ──────────────────────────────────────────
        Box(modifier = Modifier.fillMaxWidth()) {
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
                        IconButton(
                            onClick = { if (uiState is CountryViewModel.UiState.Success) countryDropdownExpanded = !countryDropdownExpanded },
                            enabled = uiState is CountryViewModel.UiState.Success
                        ) {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Country")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (uiState is CountryViewModel.UiState.Success) countryDropdownExpanded = true },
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

            DropdownMenu(
                expanded = countryDropdownExpanded,
                onDismissRequest = { countryDropdownExpanded = false; countryQuery = "" },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .heightIn(max = 320.dp)
            ) {
                // Search bar inside dropdown
                OutlinedTextField(
                    value = countryQuery,
                    onValueChange = { countryQuery = it
                                      viewModel.getCountriesCode(it)
                    },
                    placeholder = { Text("Search country…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                HorizontalDivider()

                if (filteredCountries.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("No country found", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        onClick = {}
                    )
                } else {
                    filteredCountries.forEach { country ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(country.name, modifier = Modifier.weight(1f))
                                    if (country.iso2.isNotBlank()) {
                                        Text(
                                            country.iso2,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                // Fetch dial code for the selected country before calling callback
                                scope.launch {
                                    val dialCode = viewModel.fetchDialCodeForCountry(country.name)
                                    onCountrySelected(country.name, dialCode)
                                }
                                viewModel.selectCountry(country)
                                onStateSelected("", "") // reset state when country changes
                                countryDropdownExpanded = false
                                countryQuery = ""
                            }
                        )
                    }
                }
            }
        }

        // ── State Dropdown Field ────────────────────────────────────────────
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedState,
                onValueChange = {},
                readOnly = true,
                label = { Text("State") },
                trailingIcon = {
                    IconButton(
                        onClick = { if (states.isNotEmpty()) stateDropdownExpanded = !stateDropdownExpanded },
                        enabled = states.isNotEmpty()
                    ) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Select State")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (states.isNotEmpty()) stateDropdownExpanded = true },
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

            DropdownMenu(
                expanded = stateDropdownExpanded,
                onDismissRequest = { stateDropdownExpanded = false; stateQuery = "" },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .heightIn(max = 320.dp)
            ) {
                // Search bar inside dropdown
                OutlinedTextField(
                    value = stateQuery,
                    onValueChange = { stateQuery = it },
                    placeholder = { Text("Search state…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        focusedLabelColor = PrimaryGreen
                    )
                )
                HorizontalDivider()

                if (filteredStates.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("No state found", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        onClick = {}
                    )
                } else {
                    filteredStates.forEach { state ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(state.name, modifier = Modifier.weight(1f))
                                    if (!state.state_code.isNullOrBlank()) {
                                        Text(
                                            state.state_code,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onStateSelected(state.name, state.state_code ?: "")
                                stateDropdownExpanded = false
                                stateQuery = ""
                            }
                        )
                    }
                }
            }
        }
    }
}
