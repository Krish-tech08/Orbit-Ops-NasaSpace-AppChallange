package com.example.orbitops.fragment

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import androidx.core.animation.doOnEnd
import androidx.fragment.app.Fragment
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.example.orbitops.R
import com.example.orbitops.databinding.FragmentExplorerBinding
import com.example.orbitops.ui.explorer.dialogs.AnnotationDetailsBottomSheet
import com.example.orbitops.ui.explorer.dialogs.SearchDialogFragment
import com.example.orbitops.ui.explorer.models.Annotation

class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    private val annotations = mutableListOf<Annotation>()
    private val annotationViews = mutableListOf<View>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExplorerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupUI()
        setupClickListeners()
        startEntranceAnimations()
        loadSampleAnnotations()
    }

    private fun setupUI() {
        // MilkyWayView is automatically initialized from XML
        // No additional configuration needed as it handles its own gestures and rendering
    }

    private fun setupClickListeners() {
        // Search button
        binding.searchIcon.setOnClickListener {
            showSearchDialog()
        }

        // Overflow menu
        binding.overflowMenu.setOnClickListener {
            showOverflowMenu()
        }

        // Add Label FAB - now shows selected object info
        binding.fabAddLabel.setOnClickListener {
            showSelectedObjectInfo()
        }

        // Compare Mode FAB - now controls zoom levels
        binding.fabCompare.setOnClickListener {
            cycleZoomLevels()
        }

        // Long press to reset view
        binding.milkyWayView.setOnLongClickListener {
            binding.milkyWayView.resetView()
            Toast.makeText(context, "View reset to galaxy overview", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun startEntranceAnimations() {
        // Animate toolbar slide-in from top
        val toolbarAnimator = ObjectAnimator.ofFloat(
            binding.appBarLayout, "translationY", -200f, 0f
        ).apply {
            duration = 600
            interpolator = FastOutSlowInInterpolator()
        }

        // Animate FABs appearance with scale and glow
        val fabScaleX = ObjectAnimator.ofFloat(binding.fabContainer, "scaleX", 0f, 1f)
        val fabScaleY = ObjectAnimator.ofFloat(binding.fabContainer, "scaleY", 0f, 1f)
        val fabAlpha = ObjectAnimator.ofFloat(binding.fabContainer, "alpha", 0f, 1f)

        val fabAnimatorSet = AnimatorSet().apply {
            playTogether(fabScaleX, fabScaleY, fabAlpha)
            duration = 400
            startDelay = 300
            interpolator = OvershootInterpolator(1.2f)
        }

        // Start animations
        toolbarAnimator.start()
        fabAnimatorSet.start()

        // Add glow effect to FABs after they appear
        fabAnimatorSet.doOnEnd {
            startFabGlowAnimation()
        }
    }

    private fun startFabGlowAnimation() {
        // Create pulsing glow effect for FABs
        val fabAddLabelGlow = ObjectAnimator.ofFloat(binding.fabAddLabel, "alpha", 1f, 0.7f, 1f).apply {
            duration = 2000
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }

        val fabCompareGlow = ObjectAnimator.ofFloat(binding.fabCompare, "alpha", 1f, 0.7f, 1f).apply {
            duration = 2000
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            startDelay = 1000 // Offset the animation
        }

        fabAddLabelGlow.start()
        fabCompareGlow.start()
    }

    private fun loadSampleAnnotations() {
        // Add some sample annotations positioned in galaxy coordinates
        val sampleAnnotations = listOf(
            Annotation(
                id = "1",
                title = "Lunar Crater Alpha",
                description = "Large impact crater discovered during orbital survey",
                x = 0.3f, // These will need to be converted to galaxy coordinates
                y = 0.4f,
                timestamp = System.currentTimeMillis()
            ),
            Annotation(
                id = "2",
                title = "Solar Storm Formation",
                description = "Active solar flare region with magnetic field anomalies",
                x = 0.7f,
                y = 0.2f,
                timestamp = System.currentTimeMillis()
            ),
            Annotation(
                id = "3",
                title = "Galaxy Cluster M87",
                description = "Dense stellar formation with suspected black hole at center",
                x = 0.5f,
                y = 0.8f,
                timestamp = System.currentTimeMillis()
            )
        )

        sampleAnnotations.forEach { annotation ->
            addAnnotationPin(annotation)
        }
    }

    private fun addAnnotationPin(annotation: Annotation) {
        annotations.add(annotation)

        val pinView = layoutInflater.inflate(R.layout.annotation_pin, binding.annotationsOverlay, false)

        // Position the pin based on annotation coordinates
        // Convert relative coordinates (0-1) to actual screen coordinates
        pinView.x = annotation.x * binding.annotationsOverlay.width
        pinView.y = annotation.y * binding.annotationsOverlay.height

        // Add click listener to show details
        pinView.setOnClickListener {
            showAnnotationDetails(annotation)
        }

        // Add pulsing animation to pin
        startPinPulseAnimation(pinView)

        binding.annotationsOverlay.addView(pinView)
        annotationViews.add(pinView)
    }

    private fun startPinPulseAnimation(pinView: View) {
        val pulseAnimator = ObjectAnimator.ofFloat(pinView, "alpha", 1f, 0.5f, 1f).apply {
            duration = 1500
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }

        val scaleXAnimator = ObjectAnimator.ofFloat(pinView, "scaleX", 1f, 1.1f, 1f).apply {
            duration = 1500
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }

        val scaleYAnimator = ObjectAnimator.ofFloat(pinView, "scaleY", 1f, 1.1f, 1f).apply {
            duration = 1500
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }

        AnimatorSet().apply {
            playTogether(pulseAnimator, scaleXAnimator, scaleYAnimator)
            start()
        }
    }

    private fun showSearchDialog() {
        val searchDialog = SearchDialogFragment { searchQuery, searchType ->
            performSearch(searchQuery, searchType)
        }
        searchDialog.show(parentFragmentManager, "SearchDialog")
    }

    private fun performSearch(query: String, type: SearchDialogFragment.SearchType) {
        binding.loadingOverlay.visibility = View.VISIBLE

        // Simulate AI/coordinate search
        binding.root.postDelayed({
            binding.loadingOverlay.visibility = View.GONE

            when (type) {
                SearchDialogFragment.SearchType.AI -> {
                    Toast.makeText(context, "AI Search: $query", Toast.LENGTH_SHORT).show()
                    // Enhanced navigation with intelligent search
                    performAISearch(query)
                }
                SearchDialogFragment.SearchType.COORDINATE -> {
                    Toast.makeText(context, "Coordinate Search: $query", Toast.LENGTH_SHORT).show()
                    // Parse coordinates and navigate with smooth animation
                    parseAndNavigateToCoordinates(query)
                }
                SearchDialogFragment.SearchType.TEXT -> {
                    Toast.makeText(context, "Text Search: $query", Toast.LENGTH_SHORT).show()
                    // Enhanced text search through star/planet names
                    performTextSearch(query)
                }
            }
        }, 1500)
    }

    private fun showOverflowMenu() {
        // Enhanced overflow menu with new features
        val options = arrayOf(
            "Reset View",
            "Galaxy Overview",
            "Show Brightest Stars",
            "Filter by Star Class",
            "View Statistics",
            "Settings"
        )

        // Create simple selection dialog (replace with proper PopupMenu in production)
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Galaxy Explorer Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> binding.milkyWayView.resetView()
                    1 -> binding.milkyWayView.zoomTo(0.5f)
                    2 -> showBrightestStars()
                    3 -> showStarClassFilter()
                    4 -> showGalaxyStatistics()
                    5 -> showSettings()
                }
            }
            .show()
    }

    private fun showSelectedObjectInfo() {
        val selectedObject = binding.milkyWayView.getSelectedObject()
        when (selectedObject) {
            // Note: Since the data classes are inner to MilkyWayView, we need to check by type name
            else -> {
                if (selectedObject != null) {
                    when (selectedObject.javaClass.simpleName) {
                        "Star" -> showStarDetails(selectedObject)
                        "Planet" -> showPlanetDetails(selectedObject)
                        else -> Toast.makeText(context, "Selected object: ${selectedObject.javaClass.simpleName}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Select a star or planet to view details", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun cycleZoomLevels() {
        val currentZoom = binding.milkyWayView.getCurrentZoomLevel()
        val nextZoom = when {
            currentZoom < 1f -> 1f      // Galaxy view
            currentZoom < 3f -> 3f      // System view
            currentZoom < 8f -> 8f      // Detailed view
            currentZoom < 15f -> 15f    // Close-up view
            else -> 0.5f                // Reset to overview
        }

        binding.milkyWayView.zoomTo(nextZoom)

        val zoomName = when {
            nextZoom < 1f -> "Galaxy Overview"
            nextZoom < 3f -> "Galaxy View"
            nextZoom < 8f -> "System View"
            nextZoom < 15f -> "Detailed View"
            else -> "Close-up View"
        }

        Toast.makeText(context, "Zoom: $zoomName", Toast.LENGTH_SHORT).show()
    }

    // Enhanced search functions
    private fun performAISearch(query: String) {
        // Simulate intelligent search - in production, integrate with AI service
        val keywords = query.toLowerCase().split(" ")

        when {
            keywords.any { it.contains("bright") || it.contains("giant") } -> {
                // Navigate to brightest stars
                binding.milkyWayView.zoomTo(5f)
                Toast.makeText(context, "Navigating to bright giant stars", Toast.LENGTH_LONG).show()
            }
            keywords.any { it.contains("red") || it.contains("dwarf") } -> {
                // Navigate to red dwarf region
                binding.milkyWayView.zoomTo(3f)
                Toast.makeText(context, "Showing red dwarf star regions", Toast.LENGTH_LONG).show()
            }
            keywords.any { it.contains("planet") || it.contains("exoplanet") } -> {
                // Navigate to planets
                binding.milkyWayView.zoomTo(8f)
                Toast.makeText(context, "Focusing on exoplanet systems", Toast.LENGTH_LONG).show()
            }
            else -> {
                Toast.makeText(context, "Searching galaxy for: $query", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun parseAndNavigateToCoordinates(query: String) {
        try {
            val coords = query.split(",")
            if (coords.size == 2) {
                val x = coords[0].trim().toFloat()
                val y = coords[1].trim().toFloat()

                // Navigate to coordinates with smooth animation
                binding.milkyWayView.panTo(-x + binding.milkyWayView.width / 2f, -y + binding.milkyWayView.height / 2f)
                binding.milkyWayView.zoomTo(5f)

                Toast.makeText(context, "Navigating to coordinates ($x, $y)", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Invalid coordinates. Use format: x,y", Toast.LENGTH_SHORT).show()
        }
    }

    private fun performTextSearch(query: String) {
        // Search through star and planet names
        // Note: This would need access to the MilkyWayView's data
        // For now, simulate the search
        Toast.makeText(context, "Searching for objects matching: $query", Toast.LENGTH_SHORT).show()
        binding.milkyWayView.zoomTo(10f)
    }

    // New feature functions
    private fun showBrightestStars() {
        binding.milkyWayView.zoomTo(4f)
        Toast.makeText(context, "Highlighting brightest stars in the galaxy", Toast.LENGTH_LONG).show()
    }

    private fun showStarClassFilter() {
        val starClasses = arrayOf("O-Type Giants", "B-Type", "A-Type", "F-Type", "G-Type (Sun-like)", "K-Type", "M-Type Red Dwarfs")

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Filter by Star Classification")
            .setItems(starClasses) { _, which ->
                val className = starClasses[which]
                Toast.makeText(context, "Filtering by $className", Toast.LENGTH_SHORT).show()
                binding.milkyWayView.zoomTo(6f)
            }
            .show()
    }

    private fun showGalaxyStatistics() {
        val stats = """
            🌌 Galaxy Statistics
            
            ⭐ Total Stars: ~5,000 visible
            🪐 Exoplanets: 20 systems
            🔥 Zoom Range: 0.05x - 20x
            📏 Galaxy Size: 20,000 x 20,000 units
            
            Current Zoom: ${String.format("%.1f", binding.milkyWayView.getCurrentZoomLevel())}x
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Galaxy Explorer")
            .setMessage(stats)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showStarDetails(star: Any) {
        // Create detailed view for selected star
        // This would show: name, class, temperature, magnitude, distance, etc.
        Toast.makeText(context, "Showing detailed star information", Toast.LENGTH_SHORT).show()
    }

    private fun showPlanetDetails(planet: Any) {
        // Create detailed view for selected planet
        // This would show: name, type, orbital data, composition, etc.
        Toast.makeText(context, "Showing detailed planet information", Toast.LENGTH_SHORT).show()
    }

    private fun showSettings() {
        Toast.makeText(context, "Settings panel - Configure view options", Toast.LENGTH_SHORT).show()
    }

    private fun showAnnotationDetails(annotation: Annotation) {
        val bottomSheet = AnnotationDetailsBottomSheet.newInstance(annotation)
        bottomSheet.show(parentFragmentManager, "AnnotationDetails")
    }

    /**
     * Convert screen coordinates to galaxy coordinates for annotation placement
     */
    private fun screenToGalaxyCoordinates(screenX: Float, screenY: Float): Pair<Float, Float> {
        // This would need to account for current zoom/pan of MilkyWayView
        // For now, return relative coordinates
        val relativeX = screenX / binding.annotationsOverlay.width
        val relativeY = screenY / binding.annotationsOverlay.height
        return Pair(relativeX, relativeY)
    }

    /**
     * Navigate to specific coordinates in the galaxy
     */
    fun navigateToGalaxyCoordinate(x: Float, y: Float, zoom: Float = 2f) {
        binding.milkyWayView.apply {
            panTo(-x + width / 2f, -y + width / 2f)
            zoomTo(zoom, width / 2f, height / 2f)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(): ExplorerFragment {
            return ExplorerFragment()
        }
    }
}