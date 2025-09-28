package com.example.orbitops

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface NasaApi {


    companion object {
        const val API_KEY = "4whtHQibaq88I4mAxOB1WJMNhBpbLUAWodTrf8uK"
    }

    @GET("planetary/apod")
    suspend fun getAstronomyPictureOfTheDay(
        @Query("api_key") apiKey: String = API_KEY
    ): ApodResponse

    @GET("mars-photos/api/v1/rovers/curiosity/photos")
    suspend fun getMarsRoverPhotos(
        @Query("sol") sol: Int = 1000, // Default to Sol 1000
        @Query("api_key") apiKey: String = API_KEY
    ): MarsRoverResponse

    @GET("EPIC/api/natural/date/{date}")
    suspend fun getEarthImagery(
        @Path("date") date: String, // Format: YYYY-MM-DD
        @Query("api_key") apiKey: String = API_KEY
    ): EarthImageResponse // Corrected from EarthImage to EarthImageResponse
}
