package com.example.orbitops


import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val NASA_BASE_URL = "https://api.nasa.gov/"

    // Increased timeouts to prevent network errors on slow connections
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(NASA_BASE_URL)
        .client(okHttpClient) // Use the custom client
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val nasaApi: NasaApi = retrofit.create(NasaApi::class.java)
}
