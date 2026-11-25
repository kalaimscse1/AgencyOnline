package com.resb.agencyonline.ui.repository.settings

import com.resb.agencyonline.model.Countries
import com.resb.agencyonline.model.Country
import com.resb.agencyonline.model.Dial
import com.resb.agencyonline.network.CountryApiService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CountryRepository @Inject constructor(
    private val countryApiService: CountryApiService
) {
    suspend fun getCountries(): List<Country> {
        val response = countryApiService.getCountries()
        if (response.error) throw Exception(response.msg)
        return response.data
    }

    suspend fun getDialCode(countries: Countries) : List<Dial>{
        val response = countryApiService.getCountryCodes()
        if (response.error) throw Exception(response.msg)
        return response.data
    }
}
