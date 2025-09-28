package com.example.orbitops.fragment

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.orbitops.databinding.FragmentProfileBinding
import com.example.orbitops.AnnotationsAdapter
import com.example.orbitops.Badge
import com.example.orbitops.Annotation
import com.example.orbitops.BadgesAdapter

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var badgesAdapter: BadgesAdapter
    private lateinit var annotationsAdapter: AnnotationsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        loadUserData()
        startEntryAnimations()
        startProfileGlowAnimation()
    }

    private fun setupRecyclerViews() {
        // Setup badges RecyclerView
        badgesAdapter = BadgesAdapter { badge ->
            onBadgeClicked(badge)
        }
        binding.badgesRecyclerView.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = badgesAdapter
        }

        // Setup annotations RecyclerView
        annotationsAdapter = AnnotationsAdapter { annotation ->
            onAnnotationClicked(annotation)
        }
        binding.annotationsRecyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = annotationsAdapter
        }
    }

    private fun loadUserData() {
        // Load sample badges data
        val sampleBadges = listOf(
            Badge("stellar_explorer", "Stellar Explorer", "Discovered 10 stars", true),
            Badge("planet_hunter", "Planet Hunter", "Found 5 exoplanets", true),
            Badge("deep_space", "Deep Space", "Explored beyond solar system", false),
            Badge("galaxy_mapper", "Galaxy Mapper", "Mapped 100 celestial objects", true),
            Badge("cosmic_pioneer", "Cosmic Pioneer", "First discovery in sector", false)
        )
        badgesAdapter.submitList(sampleBadges)

        // Load sample annotations data
        val sampleAnnotations = listOf(
            Annotation(
                "1",
                "Andromeda Galaxy Spiral Arms",
                "RA 00h 42m 44s, Dec +41° 16′ 09″",
                "2024-03-15",
                "Beautiful spiral structure with distinct dust lanes visible in infrared spectrum."
            ),
            Annotation(
                "2",
                "Jupiter's Great Red Spot",
                "Jupiter, Southern Hemisphere",
                "2024-03-10",
                "Storm system showing unusual color variations in latest observations."
            ),
            Annotation(
                "3",
                "Orion Nebula Formation",
                "M42, Constellation Orion",
                "2024-03-08",
                "Star formation region with newly identified brown dwarf candidates."
            )
        )
        annotationsAdapter.submitList(sampleAnnotations as List<com.example.orbitops.Annotation?>?)
    }

    private fun startEntryAnimations() {
        // Set initial states for animation
        binding.profileContainer.alpha = 0f
        binding.profileContainer.translationY = 50f

        // Fade in and slide up animation
        val fadeIn = ObjectAnimator.ofFloat(binding.profileContainer, "alpha", 0f, 1f)
        val slideUp = ObjectAnimator.ofFloat(binding.profileContainer, "translationY", 50f, 0f)

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(fadeIn, slideUp)
        animatorSet.duration = 800
        animatorSet.interpolator = AccelerateDecelerateInterpolator()
        animatorSet.start()

        // Animate profile image with overshoot
        binding.profileImageContainer.scaleX = 0f
        binding.profileImageContainer.scaleY = 0f

        val profileScaleX = ObjectAnimator.ofFloat(binding.profileImageContainer, "scaleX", 0f, 1f)
        val profileScaleY = ObjectAnimator.ofFloat(binding.profileImageContainer, "scaleY", 0f, 1f)
        val profileAnimSet = AnimatorSet()
        profileAnimSet.playTogether(profileScaleX, profileScaleY)
        profileAnimSet.duration = 600
        profileAnimSet.startDelay = 300
        profileAnimSet.interpolator = OvershootInterpolator(1.2f)
        profileAnimSet.start()
    }

    private fun startProfileGlowAnimation() {
        // Create pulsing glow effect
        val glowAnimator = ValueAnimator.ofFloat(0.3f, 1f, 0.3f)
        glowAnimator.duration = 2000
        glowAnimator.repeatCount = ValueAnimator.INFINITE
        glowAnimator.interpolator = AccelerateDecelerateInterpolator()

        glowAnimator.addUpdateListener { animator ->
            val alpha = animator.animatedValue as Float
            binding.profileGlowEffect.alpha = alpha
        }

        glowAnimator.start()
    }

    private fun onBadgeClicked(badge: Badge) {
        // Handle badge tap with scale animation
        // You can implement navigation to badge details or show a dialog here
    }

    private fun onAnnotationClicked(annotation: com.example.orbitops.Annotation) {
        // Handle annotation tap - navigate to annotation details
        // You can implement navigation to the annotation detail view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// Data classes for the models
