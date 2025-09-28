//package com.example.orbitops
//
//import android.util.Log
//import kotlinx.coroutines.*
//
///**
// * Simple NASA API test to verify connection and API key
// * Call this from AndromedaActivity to test NASA API
// */
//class NASAApiTest {
//
//    private val nasaService = NASAApiService.createNASAService()
//
//    fun testNASAConnection() {
//        Log.d("NASAApiTest", "Testing NASA API connection...")
//        Log.d("NASAApiTest", "API Key: ${BuildConfig.NASA_API_KEY}")
//
//        CoroutineScope(Dispatchers.IO).launch {
//            try {
//                // Test APOD API (most reliable NASA endpoint)
//                Log.d("NASAApiTest", "Calling APOD API...")
//
//
//                withContext(Dispatchers.Main) {
//                    Log.i("NASAApiTest", "✅ NASA API SUCCESS!")
//                    Log.i("NASAApiTest", "Received ${apodResponse.size} APOD items")
//                    if (apodResponse.isNotEmpty()) {
//                        Log.i("NASAApiTest", "First item: ${apodResponse[0].title}")
//                    }
//                }
//
//            } catch (e: Exception) {
//                withContext(Dispatchers.Main) {
//                    Log.e("NASAApiTest", "❌ NASA API FAILED: ${e.message}", e)
//
//                    // Check specific error types
//                    when {
//                        e.message?.contains("401") == true || e.message?.contains("Unauthorized") == true -> {
//                            Log.e("NASAApiTest", "🔑 API KEY ERROR - Check your NASA_API_KEY")
//                        }
//                        e.message?.contains("timeout") == true -> {
//                            Log.e("NASAApiTest", "⏱️ TIMEOUT ERROR - Check internet connection")
//                        }
//                        e.message?.contains("404") == true -> {
//                            Log.e("NASAApiTest", "🌐 URL ERROR - Check API endpoints")
//                        }
//                        else -> {
//                            Log.e("NASAApiTest", "🔧 OTHER ERROR - Check logs above")
//                        }
//                    }
//                }
//            }
//        }
//    }
//}