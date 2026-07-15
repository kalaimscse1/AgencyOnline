package com.resb.agencyonline.di

import android.content.Context
import android.content.SharedPreferences
import com.resb.agencyonline.network.ApiService
import com.resb.agencyonline.network.CountryApiService
import com.resb.agencyonline.network.RetrofitClient
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.network.WhatsAppApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideSessionManager(@ApplicationContext context: Context): SessionManager {
        return SessionManager(context)
    }

    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences {
        return context.getSharedPreferences("YourPrefsName", Context.MODE_PRIVATE)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(sessionManager: SessionManager): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val baseUrlInterceptor = Interceptor { chain ->
            val originalRequest = chain.request()
            val originalUrl = originalRequest.url

            // Do not intercept WhatsApp API requests
            if (originalUrl.host == "eco.hashwa.in") {
                return@Interceptor chain.proceed(originalRequest)
            }


            if (originalUrl.host == "https://countriesnow.space/") {
                return@Interceptor chain.proceed(originalRequest)
            }


            val newBaseUrlString = sessionManager.getBaseUrl()
            val newBaseUrl = newBaseUrlString.toHttpUrlOrNull() ?: return@Interceptor chain.proceed(originalRequest)

            val newUrl = originalUrl.newBuilder()
                .scheme(newBaseUrl.scheme)
                .host(newBaseUrl.host)
                .port(newBaseUrl.port)
                .build()

            chain.proceed(originalRequest.newBuilder().url(newUrl).build())
        }

        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor(baseUrlInterceptor)
            .connectTimeout(120, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideApiService(okHttpClient: OkHttpClient, sessionManager: SessionManager): ApiService {
        return Retrofit.Builder()
            .baseUrl(sessionManager.getBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideWhatsAppApiService(okHttpClient: OkHttpClient): WhatsAppApi {
        return Retrofit.Builder()
            .baseUrl("https://eco.hashwa.in/")
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(WhatsAppApi::class.java)
    }

    @Provides
    @Singleton
    fun provideCountryApiService(okHttpClient: OkHttpClient): CountryApiService {
        return Retrofit.Builder()
            .baseUrl("https://countriesnow.space/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CountryApiService::class.java)
    }

}
