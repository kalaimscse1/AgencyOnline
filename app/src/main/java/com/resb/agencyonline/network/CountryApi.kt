package com.resb.agencyonline.network

import com.resb.agencyonline.model.CountryResponse
import retrofit2.http.GET

interface CountryApiService{

    /**
     * Company and states Management
     */
    @GET("api/v0.1/countries/states")
    suspend fun getCountries(): CountryResponse
}