package com.resb.agencyonline.ui.viewModel.settings.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resb.agencyonline.model.Countries
import com.resb.agencyonline.model.Country
import com.resb.agencyonline.model.State
import com.resb.agencyonline.ui.repository.settings.CountryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CountryViewModel @Inject constructor(
    private val countryRepository: CountryRepository
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val countries: List<Country>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _countries = MutableStateFlow<List<Country>>(emptyList())
    val countries: StateFlow<List<Country>> = _countries.asStateFlow()

    private val _states = MutableStateFlow<List<State>>(emptyList())
    val states: StateFlow<List<State>> = _states.asStateFlow()

    private val _countriesCode = MutableStateFlow("")
    val countriesCode: StateFlow<String> = _countriesCode.asStateFlow()

    private val _dialCodes = MutableStateFlow<List<com.resb.agencyonline.model.Dial>>(emptyList())
    val dialCodes: StateFlow<List<com.resb.agencyonline.model.Dial>> = _dialCodes.asStateFlow()

    /** Call once (lazy) — safe to call multiple times; skips if already loaded. */
    fun loadCountries() {
        if (_uiState.value is UiState.Success) return
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val list = countryRepository.getCountries()
                _countries.value = list
                _uiState.value = UiState.Success(list)
                try {
                    val codes = countryRepository.getDialCode(Countries(country = ""))
                    _dialCodes.value = codes
                } catch (_: Exception) {}
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load countries")
            }
        }
    }

    suspend fun fetchDialCodeForCountry(countryName: String): String {
        val cached = _dialCodes.value.find { it.name.equals(countryName, ignoreCase = true) }?.dial_code
        if (!cached.isNullOrBlank()) {
            _countriesCode.value = cached
            return cached
        }
        return try {
            val response = countryRepository.getDialCode(Countries(country = countryName))
            val res = response.find { it.name.equals(countryName, ignoreCase = true) }
            val code = res?.dial_code.orEmpty()
            if (code.isNotBlank()) _countriesCode.value = code
            code
        } catch (_: Exception) {
            ""
        }
    }

    fun getCountriesCode(country: String) {
        viewModelScope.launch {
            try {
                val code = fetchDialCodeForCountry(country)
                _countriesCode.value = code
            } catch (_: Exception) {}
        }
    }



    /** Call when the user picks a country to populate the states list. */
    fun selectCountry(country: Country) {
        _states.value = country.states
    }

    /** Clear the states list (e.g. when country is cleared). */
    fun clearStates() {
        _states.value = emptyList()
    }

}
