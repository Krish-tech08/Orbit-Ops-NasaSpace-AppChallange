package com.example.orbitops.fragment

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import com.example.orbitops.Andromeda
import com.example.orbitops.DiscoveryAdapter
import com.example.orbitops.LiveSkyActivity
import com.example.orbitops.PlanetAdapter
import com.example.orbitops.R
import com.example.orbitops.SimpleLiveSkyCardManager
import com.example.orbitops.StellaActivity
import com.example.orbitops.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var planetAdapter: PlanetAdapter
    private lateinit var discoveryAdapter: DiscoveryAdapter
    private lateinit var liveSkyCardManager: SimpleLiveSkyCardManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSearchBarAnimation()
        setupPlanetCarousel()
        setupDiscoveryGrid()
        startBackgroundAnimations()
        setupLiveSkyCard()
        setupStellaFab()
    }

    private fun setupSearchBarAnimation() {
        val pulseAnimation = ObjectAnimator.ofFloat(binding.searchBar, "alpha", 0.7f, 1.0f)
        pulseAnimation.duration = 2000
        pulseAnimation.repeatCount = ValueAnimator.INFINITE
        pulseAnimation.repeatMode = ValueAnimator.REVERSE
        pulseAnimation.interpolator = AccelerateDecelerateInterpolator()
        pulseAnimation.start()
    }

    private fun setupPlanetCarousel() {
        val planets = listOf(
            Planet("Earth", "🌍", "#00F0FF"),
            Planet("Mars", "🔴", "#FF2ECC"),
            Planet("Moon", "🌖", "#A64DFF"),
            Planet("Andromeda", "🌌", "#00F0FF")
        )

        planetAdapter = PlanetAdapter(planets) { planet -> onPlanetSelected(planet) }

        binding.planetCarousel.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = planetAdapter

            val snapHelper = PagerSnapHelper()
            snapHelper.attachToRecyclerView(this)
        }
    }

    private fun setupDiscoveryGrid() {
        val discoveries = listOf(
            Discovery("Kepler-442b", "Exoplanet in habitable zone", true),
            Discovery("Proxima Centauri b", "Nearest potentially habitable exoplanet", false),
            Discovery("TRAPPIST-1 System", "Seven Earth-sized planets", true),
            Discovery("TOI-715 b", "Super-Earth in habitable zone", false)
        )

        discoveryAdapter = DiscoveryAdapter(discoveries) { discovery -> onDiscoverySelected(discovery) }

        binding.discoveryGrid.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = discoveryAdapter
        }
    }

    private fun startBackgroundAnimations() {
        val starField = binding.starfieldBackground
        val rotateAnimation = ObjectAnimator.ofFloat(starField, "rotation", 0f, 360f)
        rotateAnimation.duration = 120_000L
        rotateAnimation.repeatCount = ValueAnimator.INFINITE
        rotateAnimation.interpolator = LinearInterpolator()
        rotateAnimation.start()

        binding.scrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            binding.starfieldBackground.translationY = scrollY * 0.2f
            binding.searchBarContainer.translationY = scrollY * 0.1f
        }
    }

    private fun setupLiveSkyCard() {
        liveSkyCardManager = SimpleLiveSkyCardManager(requireActivity(), binding.cardLiveSky)
    }




    private fun createCardContent(context: Context): View {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16))
            gravity = Gravity.CENTER_VERTICAL
        }

        val textLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val title = TextView(context).apply {
            id = R.id.tv_live_sky_title      // ✅ This ID must exist for the manager
            text = "🌌 Live Sky Tonight"
            setTextColor(android.graphics.Color.parseColor("#00F0FF"))
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        val subtitle = TextView(context).apply {
            text = "Real-time ISS tracking"
            setTextColor(android.graphics.Color.parseColor("#CCCCCC"))
            textSize = 14f
        }

        val status = TextView(context).apply {
            id = R.id.tv_live_status          // ✅ This ID must exist for the manager
            text = "🛰️ Loading ISS position..."
            setTextColor(android.graphics.Color.parseColor("#A64DFF"))
            textSize = 12f
        }

        val issIcon = TextView(context).apply {
            id = R.id.iv_iss_icon
            text = "🛰️"
            textSize = 36f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)).apply {
                setMargins(dpToPx(16), 0, 0, 0)
            }
        }

        textLayout.addView(title)
        textLayout.addView(subtitle)
        textLayout.addView(status)

        layout.addView(textLayout)
        layout.addView(issIcon)

        return layout
    }


    private fun startISSAnimation(issIcon: TextView?) {
        issIcon?.let { icon ->
            val floatAnim = ObjectAnimator.ofFloat(icon, "translationY", -12f, 12f).apply {
                duration = 3000
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
            }

            val rotateAnim = ObjectAnimator.ofFloat(icon, "rotation", 0f, 360f).apply {
                duration = 20000
                repeatCount = ValueAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }

            AnimatorSet().apply {
                playTogether(floatAnim, rotateAnim)
                start()
            }
        }
    }

    private fun navigateToLiveSky() {
        try {
            val intent = android.content.Intent(requireContext(), LiveSkyActivity::class.java)
            intent.putExtra("feature", "live_sky")
            intent.putExtra("iss_enabled", true)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "🌌 Live Sky feature coming soon!", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupStellaFab() {
        binding.fabStella.setOnClickListener {
            val intent = android.content.Intent(requireContext(), StellaActivity::class.java)
            startActivity(intent)
        }
    }

    private fun onPlanetSelected(planet: Planet) {
        planetAdapter.setSelectedPlanet(planet)
        if (planet.name == "Andromeda") {
            val intent = android.content.Intent(requireContext(), Andromeda::class.java)
            startActivity(intent)
        }
    }

    private fun onDiscoverySelected(discovery: Discovery) {
        // TODO: Navigate to detail view
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// Data classes
data class Planet(val name: String, val emoji: String, val color: String)
data class Discovery(val title: String, val description: String, val isNew: Boolean)
