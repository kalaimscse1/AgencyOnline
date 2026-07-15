package com.resb.agencyonline.model

data class CountryResponse(
    val error: Boolean,
    val msg: String,
    val data: List<Country>
)

data class Country(
    val name: String,
    val iso2: String,
    val iso3: String,
    val states: List<State>
)

data class State(
    val name: String,
    val state_code: String?
)