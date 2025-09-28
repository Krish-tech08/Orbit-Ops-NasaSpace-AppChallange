package com.example.orbitops

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.orbitops.databinding.ItemBadgeBinding
import com.example.orbitops.Badge


class BadgesAdapter(
    private val onBadgeClick: (Badge) -> Unit
) : ListAdapter<Badge, BadgesAdapter.BadgeViewHolder>(BadgeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BadgeViewHolder {
        val binding = ItemBadgeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BadgeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BadgeViewHolder, position: Int) {
        holder.bind(getItem(position))

        // Entry animation with delay based on position
        holder.itemView.alpha = 0f
        holder.itemView.scaleX = 0.8f
        holder.itemView.scaleY = 0.8f

        val fadeIn = ObjectAnimator.ofFloat(holder.itemView, "alpha", 0f, 1f)
        val scaleX = ObjectAnimator.ofFloat(holder.itemView, "scaleX", 0.8f, 1f)
        val scaleY = ObjectAnimator.ofFloat(holder.itemView, "scaleY", 0.8f, 1f)

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(fadeIn, scaleX, scaleY)
        animatorSet.duration = 400
        animatorSet.startDelay = (position * 100).toLong()
        animatorSet.interpolator = OvershootInterpolator(1.1f)
        animatorSet.start()
    }

    inner class BadgeViewHolder(
        private val binding: ItemBadgeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(badge: Badge) {
            binding.badgeName.text = badge.name
            binding.badgeDescription.text = badge.description

            // Set badge icon based on type and earned status
            val iconRes = getBadgeIcon(badge.id)
            binding.badgeIcon.setImageResource(iconRes)

            // Apply different styling for earned vs unearned badges
            if (badge.isEarned) {
                binding.badgeCard.alpha = 1f
                binding.badgeIcon.alpha = 1f
            } else {
                binding.badgeCard.alpha = 0.6f
                binding.badgeIcon.alpha = 0.5f
            }

            // Click listener with animation
            binding.badgeCard.setOnClickListener {
                animateBadgeClick(it)
                onBadgeClick(badge)
            }
        }

        private fun getBadgeIcon(badgeId: String): Int {
            return when (badgeId) {
                "stellar_explorer" -> R.drawable.ic_star_badge
                "planet_hunter" -> R.drawable.ic_planet_badge
                "deep_space" -> R.drawable.ic_rocket_badge
                "galaxy_mapper" -> R.drawable.ic_galaxy_badge
                "cosmic_pioneer" -> R.drawable.ic_compass_badge
                else -> R.drawable.ic_default_badge
            }
        }

        private fun animateBadgeClick(view: View) {
            // Scale down animation
            val scaleDownX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.95f)
            val scaleDownY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.95f)
            val scaleDownSet = AnimatorSet()
            scaleDownSet.playTogether(scaleDownX, scaleDownY)
            scaleDownSet.duration = 100

            // Scale up animation
            val scaleUpX = ObjectAnimator.ofFloat(view, "scaleX", 0.95f, 1.05f)
            val scaleUpY = ObjectAnimator.ofFloat(view, "scaleY", 0.95f, 1.05f)
            val scaleUpSet = AnimatorSet()
            scaleUpSet.playTogether(scaleUpX, scaleUpY)
            scaleUpSet.duration = 100

            // Scale back animation
            val scaleBackX = ObjectAnimator.ofFloat(view, "scaleX", 1.05f, 1f)
            val scaleBackY = ObjectAnimator.ofFloat(view, "scaleY", 1.05f, 1f)
            val scaleBackSet = AnimatorSet()
            scaleBackSet.playTogether(scaleBackX, scaleBackY)
            scaleBackSet.duration = 100

            val animatorSet = AnimatorSet()
            animatorSet.playSequentially(scaleDownSet, scaleUpSet, scaleBackSet)
            animatorSet.start()
        }
    }
}

class BadgeDiffCallback : DiffUtil.ItemCallback<Badge>() {
    override fun areItemsTheSame(oldItem: Badge, newItem: Badge): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Badge, newItem: Badge): Boolean {
        return oldItem == newItem
    }
}