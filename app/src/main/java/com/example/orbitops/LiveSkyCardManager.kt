package com.example.orbitops

import android.animation.*
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import org.json.JSONObject
import java.net.URL
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

class SimpleLiveSkyCardManager(
    private val context: Context,
    private val cardView: CardView
) {
    private val activity = context as AppCompatActivity

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    // Find views safely - will be null if not found
    private val statusText: TextView? = cardView.findViewById(R.id.tv_live_status)
    private val titleText: TextView? = cardView.findViewById(R.id.tv_live_sky_title)

    init {
        setupCard()
        loadISSLocation()
    }

    private fun setupCard() {
        // Initial fade-in animation for the entire card
        cardView.alpha = 0f
        cardView.animate()
            .alpha(1f)
            .setDuration(800)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        // Add a subtle glow effect to the title if it exists
        titleText?.let { title ->
            val glowAnimation = ObjectAnimator.ofFloat(title, "alpha", 0.8f, 1f)
            glowAnimation.apply {
                duration = 2000
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                start()
            }
        }

        // Card click listener with zoom effect
        cardView.setOnClickListener {
            performZoomAndNavigate()
        }
    }

    private fun performZoomAndNavigate() {
        // Simple zoom effect
        val scaleX = ObjectAnimator.ofFloat(cardView, "scaleX", 1f, 1.05f, 1f)
        val scaleY = ObjectAnimator.ofFloat(cardView, "scaleY", 1f, 1.05f, 1f)

        AnimatorSet().apply {
            playTogether(scaleX, scaleY)
            duration = 200
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    navigateToSkyFeature()
                }
            })
            start()
        }
    }

    private fun navigateToSkyFeature() {
        val intent = Intent(activity, LiveSkyActivity::class.java).apply {
            putExtra("feature", "live_sky")
            putExtra("iss_enabled", true)
            putExtra("animation_entry", "live_sky_card")
        }
        activity.startActivity(intent)
    }

    private fun openNASATracker() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://spotthestation.nasa.gov/tracking_map.cfm"))
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open browser", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadISSLocation() {
        executor.execute {
            try {
                val url = "http://api.open-notify.org/iss-now.json"
                val connection = URL(url).openConnection()
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                val response = connection.getInputStream().bufferedReader().readText()
                val json = JSONObject(response)

                val latitude = json.getJSONObject("iss_position").getDouble("latitude")
                val longitude = json.getJSONObject("iss_position").getDouble("longitude")
                val timestamp = json.getLong("timestamp")

                val locationName = getLocationName(latitude, longitude)

                mainHandler.post {
                    statusText?.text = "ISS Currently Over: $locationName"

                    // Add a subtle animation when data loads
                    statusText?.animate()
                        ?.alpha(0.5f)
                        ?.alpha(1f)
                        ?.setDuration(500)
                        ?.start()
                }

            } catch (e: Exception) {
                mainHandler.post {
                    statusText?.text = "ISS Location: Unable to load"
                }
            }
        }
    }

    private fun getLocationName(lat: Double, lng: Double): String {
        return when {
            lat > 40 && lng > -20 && lng < 40 -> "Europe"
            lat > 20 && lng > 70 && lng < 140 -> "Asia"
            lat > 0 && lng > -160 && lng < -70 -> "North America"
            lat < 0 && lng > -80 && lng < -30 -> "South America"
            lat < -10 && lng > 110 && lng < 180 -> "Australia/Oceania"
            lat > 0 && lng > -180 && lng < -160 -> "Pacific Ocean"
            lat < 0 && lng > 20 && lng < 60 -> "Africa"
            else -> "Ocean"
        }
    }
}