package com.resb.agencyonline.network

import com.resb.agencyonline.model.CountryResponse
import com.resb.agencyonline.model.Countries
import com.resb.agencyonline.model.Country
import com.resb.agencyonline.model.CountryRes
import com.resb.agencyonline.model.Dial
import retrofit2.http.Body
import retrofit2.http.GET

interface CountryApiService{

    /**
     * Company and states Management
     */
    @GET("api/v0.1/countries/states")
    suspend fun getCountries(): CountryResponse<Country>

    @GET("api/v0.1/countries/codes")
    suspend fun getCountryCodes(): CountryResponse<Dial>
}