package com.lsagwityi.kcaa

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    private const val BASE_URL = "https://kcaa-web-2021398892-ddg8e3fsdqcjatbw.southafricanorth-01.azurewebsites.net/api/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    val apiService: KcaaApiService by lazy {
        Retrofit.Builder().baseUrl(BASE_URL)
            .client(httpClient).addConverterFactory(GsonConverterFactory.create())
            .build().create(KcaaApiService::class.java)
    }
}