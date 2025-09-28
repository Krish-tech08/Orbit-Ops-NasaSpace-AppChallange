package com.example.orbitops


import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor

// Import the required data models
import com.example.orbitops.ImageSearchResponse
import com.example.orbitops.PlanetData
import com.example.orbitops.StarCatalogResponse


/**
 * NASA API service interface
 */
interface NASAApiService {

    // NASA APOD (Astronomy Picture of the Day)
    @GET("planetary/apod")
    suspend fun getAPOD(
        @Query("api_key") apiKey: String = BuildConfig.NASA_API_KEY,
        @Query("count") count: Int = 10
    ): List<ApodResponse>

    // NASA Image and Video Library
    @GET("search")
    suspend fun searchImages(
        @Query("q") query: String,
        @Query("media_type") mediaType: String = "image",
        @Query("page") page: Int = 1
    ): ImageSearchResponse

    // Example: NASA Exoplanet Archive API
    @GET("exoplanetarchive/cgi-bin/nstedAPI/nph-nstedAPI")
    suspend fun getExoplanets(
        @Query("table") table: String = "exoplanets",
        @Query("format") format: String = "json",
        @Query("select") select: String = "pl_name,pl_rade,pl_bmasse",
        @Query("api_key") apiKey: String = BuildConfig.NASA_API_KEY
    ): List<PlanetData>

    // Example: Hipparcos Star Catalog
    @GET("vizier/api/vizier")
    suspend fun getStarCatalog(
        @Query("catalog") catalog: String = "I/239/hip_main",
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 1000
    ): StarCatalogResponse

    companion object {
        private const val NASA_BASE_URL = "https://api.nasa.gov/"
        private const val NASA_IMAGES_URL = "https://images-api.nasa.gov/"
        private const val EXOPLANET_URL = "https://exoplanetarchive.ipac.caltech.edu/"
        private const val VIZIER_BASE_URL = "https://vizier.u-strasbg.fr/"

        private fun createRetrofit(baseUrl: String): Retrofit {
            val logger = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
            val client = OkHttpClient.Builder().addInterceptor(logger).build()
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        fun createVizierService(): NASAApiService {
            val logger = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logger)
                .build()
            return Retrofit.Builder()
                .baseUrl(VIZIER_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(NASAApiService::class.java)
        }
        fun createNASAService(): NASAApiService {
            return Retrofit.Builder()
                .baseUrl(NASA_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(NASAApiService::class.java)
        }

        fun createImageService(): NASAApiService {
            return Retrofit.Builder()
                .baseUrl(NASA_IMAGES_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(NASAApiService::class.java)
        }

        fun createExoplanetService(): NASAApiService {
            return Retrofit.Builder()
                .baseUrl(EXOPLANET_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(NASAApiService::class.java)
        }
    }
}
