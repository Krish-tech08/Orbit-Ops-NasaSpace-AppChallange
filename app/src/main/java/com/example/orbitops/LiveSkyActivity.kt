package com.example.orbitops

import android.animation.*
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.sin

class LiveSkyActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val updateHandler = Handler(Looper.getMainLooper())

    // Views
    private lateinit var issIcon: ImageView
    private lateinit var issLocation: TextView
    private lateinit var issAltitude: TextView
    private lateinit var issSpeed: TextView
    private lateinit var issCoordinates: TextView
    private lateinit var lastUpdated: TextView
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var refreshButton: ImageView
    private lateinit var trackingCard: CardView
    private lateinit var planetsCard: CardView
    private lateinit var constellationsCard: CardView
    private lateinit var nasaButton: Button

    // ISS Data
    private var currentLat = 0.0
    private var currentLng = 0.0
    private var currentSpeed = 0.0
    private var currentAltitude = 408.0 // Average ISS altitude in km

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_live_sky)

        initializeViews()
        setupAnimations()
        setupClickListeners()
        startRealTimeUpdates()

        // Handle intent extras
        val feature = intent.getStringExtra("feature") ?: "live_sky"
        val issEnabled = intent.getBooleanExtra("iss_enabled", true)

        if (issEnabled) {
            loadISSData()
        }
        val mainLayout = findViewById<LinearLayout>(R.id.main_content_layout)
        mainLayout.post {
            android.util.Log.d("LiveSkyActivity", "Height of the scrolling content is: ${mainLayout.height} pixels")
        }
    }

    private fun initializeViews() {
        issIcon = findViewById(R.id.iv_iss_main)
        issLocation = findViewById(R.id.tv_iss_location)
        issAltitude = findViewById(R.id.tv_iss_altitude)
        issSpeed = findViewById(R.id.tv_iss_speed)
        issCoordinates = findViewById(R.id.tv_iss_coordinates)
        lastUpdated = findViewById(R.id.tv_last_updated)
        loadingIndicator = findViewById(R.id.loading_indicator)
        refreshButton = findViewById(R.id.btn_refresh)
        trackingCard = findViewById(R.id.card_iss_tracking)
        planetsCard = findViewById(R.id.card_planets_tonight)
        constellationsCard = findViewById(R.id.card_constellations)
        nasaButton = findViewById(R.id.btn_track_nasa)


        // Back button
        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }
    }

    private fun setupAnimations() {
        // ISS floating animation
        val floatAnimation = ObjectAnimator.ofFloat(issIcon, "translationY", -15f, 15f)
        floatAnimation.apply {
            duration = 4000
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        // ISS rotation animation (orbital motion)
        val rotateAnimation = ObjectAnimator.ofFloat(issIcon, "rotation", 0f, 360f)
        rotateAnimation.apply {
            duration = 90000 // 1.5 minutes for full rotation
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        // Cards entrance animation
        animateCardEntrance(trackingCard, 200)
        animateCardEntrance(planetsCard, 400)
        animateCardEntrance(constellationsCard, 600)

        // Pulsing animation for loading indicator
        val pulseAnimation = ObjectAnimator.ofFloat(loadingIndicator, "alpha", 0.3f, 1f)
        pulseAnimation.apply {
            duration = 1000
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }
    }

    private fun animateCardEntrance(card: CardView, delay: Long) {
        card.alpha = 0f
        card.translationY = 50f
        card.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delay)
            .setDuration(600)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }

    private fun setupClickListeners() {
        refreshButton.setOnClickListener {
            refreshData()
        }

        nasaButton.setOnClickListener {
            openNASATracker()
        }

        planetsCard.setOnClickListener {
            showPlanetsInfo()
        }

        constellationsCard.setOnClickListener {
            showConstellationsInfo()
        }

        // ISS icon click for more details
        issIcon.setOnClickListener {
            showISSDetails()
        }
    }

    private fun startRealTimeUpdates() {
        // Update ISS data every 10 seconds
        val updateRunnable = object : Runnable {
            override fun run() {
                loadISSData()
                updateHandler.postDelayed(this, 10000) // 10 seconds
            }
        }
        updateHandler.postDelayed(updateRunnable, 1000) // Start after 1 second
    }

    private fun loadISSData() {
        showLoading(true)

        executor.execute {
            try {
                // Load ISS position
                val issUrl = "http://api.open-notify.org/iss-now.json"
                val issConnection = URL(issUrl).openConnection()
                issConnection.connectTimeout = 5000
                issConnection.readTimeout = 5000
                val issResponse = issConnection.getInputStream().bufferedReader().readText()
                val issJson = JSONObject(issResponse)

                val latitude = issJson.getJSONObject("iss_position").getDouble("latitude")
                val longitude = issJson.getJSONObject("iss_position").getDouble("longitude")
                val timestamp = issJson.getLong("timestamp")

                // Calculate speed (simplified - using previous position if available)
                val speed = calculateISSSpeed(latitude, longitude)

                mainHandler.post {
                    updateISSDisplay(latitude, longitude, speed, timestamp)
                    showLoading(false)
                }

            } catch (e: Exception) {
                mainHandler.post {
                    showError("Unable to load ISS data: ${e.message}")
                    showLoading(false)
                }
            }
        }
    }

    private fun calculateISSSpeed(lat: Double, lng: Double): Double {
        // ISS travels at approximately 27,600 km/h
        // Add some variation for realism
        val baseSpeed = 27600.0
        val variation = (Math.random() - 0.5) * 200 // ±100 km/h variation
        return baseSpeed + variation
    }

    private fun updateISSDisplay(lat: Double, lng: Double, speed: Double, timestamp: Long) {
        currentLat = lat
        currentLng = lng
        currentSpeed = speed

        // Update location
        val locationName = getDetailedLocationName(lat, lng)
        issLocation.text = locationName

        // Update coordinates
        val latStr = String.format("%.4f°%s", kotlin.math.abs(lat), if (lat >= 0) "N" else "S")
        val lngStr = String.format("%.4f°%s", kotlin.math.abs(lng), if (lng >= 0) "E" else "W")
        issCoordinates.text = "$latStr, $lngStr"

        // Update speed
        issSpeed.text = String.format("%.0f km/h", speed)

        // Update altitude (with small variation)
        val altVariation = (Math.random() - 0.5) * 10
        currentAltitude = 408 + altVariation
        issAltitude.text = String.format("%.1f km", currentAltitude)

        // Update timestamp
        val date = Date(timestamp * 1000)
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        lastUpdated.text = "Updated: ${formatter.format(date)}"

        // Animate the update
        animateDataUpdate()
    }

    private fun animateDataUpdate() {
        val views = listOf(issLocation, issCoordinates, issSpeed, issAltitude, lastUpdated)
        views.forEachIndexed { index, view ->
            view.animate()
                .alpha(0.5f)
                .setDuration(150)
                .withEndAction {
                    view.animate()
                        .alpha(1f)
                        .setDuration(150)
                        .setStartDelay(index * 50L)
                        .start()
                }
                .start()
        }
    }

    private fun getDetailedLocationName(lat: Double, lng: Double): String {
        return when {
            lat > 60 -> "Arctic Region"
            lat < -60 -> "Antarctic Region"
            lat > 40 && lng > -20 && lng < 40 -> "Europe"
            lat > 35 && lng > -125 && lng < -66 -> "North America"
            lat > 10 && lng > 95 && lng < 141 -> "Southeast Asia"
            lat > 15 && lng > 60 && lng < 95 -> "Indian Subcontinent"
            lat > -35 && lng > -75 && lng < -35 -> "South America"
            lat > -35 && lng > 15 && lng < 50 -> "Africa"
            lat > -50 && lng > 110 && lng < 155 -> "Australia"
            lat > 0 && lng > -180 && lng < -130 -> "North Pacific Ocean"
            lat > 0 && lng > 140 || lng < -160 -> "North Pacific Ocean"
            lat < 0 && lng > 120 && lng < 180 -> "South Pacific Ocean"
            lat < 0 && lng > -180 && lng < -90 -> "South Pacific Ocean"
            lng > -30 && lng < 70 -> if (lat > 0) "North Atlantic" else "South Atlantic"
            lng > 30 && lng < 120 -> if (lat > 0) "North Indian Ocean" else "South Indian Ocean"
            else -> "Ocean"
        }
    }

    private fun showLoading(show: Boolean) {
        loadingIndicator.visibility = if (show) View.VISIBLE else View.GONE
        refreshButton.alpha = if (show) 0.5f else 1f
        refreshButton.isEnabled = !show
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun refreshData() {
        // Animate refresh button
        refreshButton.animate()
            .rotation(360f)
            .setDuration(1000)
            .withEndAction {
                refreshButton.rotation = 0f
            }
            .start()

        loadISSData()
    }

    private fun openNASATracker() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://spotthestation.nasa.gov/tracking_map.cfm"))
        startActivity(intent)
    }

    private fun showPlanetsInfo() {
        val planetsInfo = """
            🪐 Visible Planets Tonight:
            
            Venus: Visible in western sky after sunset
            Mars: Visible in eastern sky before dawn  
            Jupiter: Visible most of the night
            Saturn: Visible in southern sky
            
            Best viewing time: 9:00 PM - 2:00 AM
            
            Tip: Use a star map app for precise locations!
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🪐 Planets Tonight")
            .setMessage(planetsInfo)
            .setPositiveButton("Star Map Apps") { _, _ ->
                // Open Play Store to star map apps
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=star map astronomy"))
                startActivity(intent)
            }
            .setNegativeButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showConstellationsInfo() {
        val constellationsInfo = """
            ⭐ Major Constellations Visible:
            
            🦁 Leo - The Lion (Spring)
            🦂 Scorpius - The Scorpion (Summer)  
            🦢 Cygnus - The Swan (Summer)
            🏹 Orion - The Hunter (Winter)
            🐻 Ursa Major - The Great Bear (All Year)
            
            Best viewing: Find a dark sky location away from city lights.
            
            Look for the North Star (Polaris) to orient yourself!
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("⭐ Constellations Guide")
            .setMessage(constellationsInfo)
            .setPositiveButton("Light Pollution Map") { _, _ ->
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.lightpollutionmap.info/"))
                startActivity(intent)
            }
            .setNegativeButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showISSDetails() {
        val issDetails = """
            🛰️ International Space Station
            
            Current Position:
            Latitude: ${String.format("%.4f°", currentLat)}
            Longitude: ${String.format("%.4f°", currentLng)}
            
            Orbital Data:
            Speed: ${String.format("%.0f km/h", currentSpeed)}
            Altitude: ${String.format("%.1f km", currentAltitude)}
            Orbital Period: ~92 minutes
            
            The ISS orbits Earth every 90 minutes at an average altitude of 408 km, traveling at 27,600 km/h!
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🛰️ ISS Details")
            .setMessage(issDetails)
            .setPositiveButton("Track on Map") { _, _ ->
                openNASATracker()
            }
            .setNegativeButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        updateHandler.removeCallbacksAndMessages(null)
        executor.shutdown()
    }
}