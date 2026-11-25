package com.resb.agencyonline.model


data class CountryResponse<T>(
    val error: Boolean,
    val msg: String,
    val data: List<T>
)
data class CountryRes(
    val error: Boolean,
    val msg: String,
    val data: Dial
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

data class Dial(
    val name: String,
    val code: String,
    val dial_code: String
)

data class Countries(
    val country : String
)