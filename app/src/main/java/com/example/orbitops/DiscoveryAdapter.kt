package com.example.orbitops


import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.recyclerview.widget.RecyclerView
import com.example.orbitops.databinding.ItemDiscoveryCardBinding
import com.example.orbitops.fragment.Discovery

class DiscoveryAdapter(
    private val discoveries: List<Discovery>,
    private val onDiscoveryClick: (Discovery) -> Unit
) : RecyclerView.Adapter<DiscoveryAdapter.DiscoveryViewHolder>() {

    inner class DiscoveryViewHolder(private val binding: ItemDiscoveryCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(discovery: Discovery) {
            binding.apply {
                discoveryTitle.text = discovery.title
                discoveryDescription.text = discovery.description

                // Show "NEW" badge for new discoveries
                newBadge.visibility = if (discovery.isNew)
                    android.view.View.VISIBLE else android.view.View.GONE

                // New item glow animation
                if (discovery.isNew) {
                    startNewItemAnimation()
                }

                // Holographic hover effect
                root.setOnClickListener {
                    startHoverAnimation()
                    onDiscoveryClick(discovery)
                }
            }
        }

        private fun startNewItemAnimation() {
            binding.apply {
                // Pulsing border glow for new items
                val glowAnimation = ObjectAnimator.ofFloat(discoveryCard, "alpha", 0.8f, 1.0f)
                glowAnimation.duration = 2000
                glowAnimation.repeatCount = ValueAnimator.INFINITE
                glowAnimation.repeatMode = ValueAnimator.REVERSE
                glowAnimation.interpolator = AccelerateDecelerateInterpolator()
                glowAnimation.start()

                // Badge pulsing animation
                val badgeGlow = ObjectAnimator.ofFloat(newBadge, "alpha", 0.6f, 1.0f)
                badgeGlow.duration = 1500
                badgeGlow.repeatCount = ValueAnimator.INFINITE
                badgeGlow.repeatMode = ValueAnimator.REVERSE
                badgeGlow.start()
            }
        }

        private fun startHoverAnimation() {
            binding.apply {
                // Scale animation on tap
                val scaleX = ObjectAnimator.ofFloat(root, "scaleX", 1.0f, 0.95f, 1.0f)
                val scaleY = ObjectAnimator.ofFloat(root, "scaleY", 1.0f, 0.95f, 1.0f)
                scaleX.duration = 200
                scaleY.duration = 200
                scaleX.start()
                scaleY.start()

                // Temporary elevation boost
                val elevation = ObjectAnimator.ofFloat(discoveryCard, "cardElevation", 8f, 16f, 8f)
                elevation.duration = 300
                elevation.start()
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiscoveryViewHolder {
        val binding = ItemDiscoveryCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DiscoveryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiscoveryViewHolder, position: Int) {
        holder.bind(discoveries[position])
    }

    override fun getItemCount() = discoveries.size
}