package com.example.orbitops
import android.view.animation.LinearInterpolator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.orbitops.databinding.ItemPlanetOrbBinding
import com.example.orbitops.fragment.Planet

class PlanetAdapter(
    private val planets: List<Planet>,
    private val onPlanetClick: (Planet) -> Unit
) : RecyclerView.Adapter<PlanetAdapter.PlanetViewHolder>() {

    private var selectedPosition = 0

    inner class PlanetViewHolder(private val binding: ItemPlanetOrbBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(planet: Planet, isSelected: Boolean) {
            binding.apply {
                planetEmoji.text = planet.emoji
                planetName.text = planet.name

                // Set glow color based on planet
                val glowColor = Color.parseColor(planet.color)
                planetContainer.setCardBackgroundColor(
                    if (isSelected) glowColor and 0x33FFFFFF or (glowColor and 0x00FFFFFF)
                    else 0x11FFFFFF
                )

                // Selection animation
                if (isSelected) {
                    startSelectionAnimation()
                } else {
                    stopSelectionAnimation()
                }

                root.setOnClickListener {
                    val oldPosition = selectedPosition
                    selectedPosition = adapterPosition
                    notifyItemChanged(oldPosition)
                    notifyItemChanged(selectedPosition)
                    onPlanetClick(planet)
                }
            }
        }

        private fun startSelectionAnimation() {
            binding.apply {
                // Pulsing glow effect
                val pulseAnimation = ObjectAnimator.ofFloat(planetContainer, "cardElevation", 0f, 16f)
                pulseAnimation.duration = 1500
                pulseAnimation.repeatCount = ValueAnimator.INFINITE
                pulseAnimation.repeatMode = ValueAnimator.REVERSE
                pulseAnimation.interpolator = AccelerateDecelerateInterpolator()
                pulseAnimation.start()

                // Scale animation
                val scaleX = ObjectAnimator.ofFloat(planetOrb, "scaleX", 1.0f, 1.1f)
                val scaleY = ObjectAnimator.ofFloat(planetOrb, "scaleY", 1.0f, 1.1f)
                scaleX.duration = 1500
                scaleY.duration = 1500
                scaleX.repeatCount = ValueAnimator.INFINITE
                scaleY.repeatCount = ValueAnimator.INFINITE
                scaleX.repeatMode = ValueAnimator.REVERSE
                scaleY.repeatMode = ValueAnimator.REVERSE
                scaleX.start()
                scaleY.start()

                // Rotation animation
                val rotation = ObjectAnimator.ofFloat(planetEmoji, "rotation", 0f, 360f)
                rotation.duration = 8000
                rotation.repeatCount = ValueAnimator.INFINITE
                rotation.interpolator = LinearInterpolator()
                rotation.start()
            }
        }

        private fun stopSelectionAnimation() {
            binding.apply {
                planetContainer.clearAnimation()
                planetOrb.clearAnimation()
                planetEmoji.clearAnimation()
                planetOrb.scaleX = 1.0f
                planetOrb.scaleY = 1.0f
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlanetViewHolder {
        val binding = ItemPlanetOrbBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PlanetViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PlanetViewHolder, position: Int) {
        holder.bind(planets[position], position == selectedPosition)
    }

    override fun getItemCount() = planets.size

    fun setSelectedPlanet(planet: Planet) {
        val newPosition = planets.indexOf(planet)
        if (newPosition != -1) {
            val oldPosition = selectedPosition
            selectedPosition = newPosition
            notifyItemChanged(oldPosition)
            notifyItemChanged(selectedPosition)
        }
    }
}