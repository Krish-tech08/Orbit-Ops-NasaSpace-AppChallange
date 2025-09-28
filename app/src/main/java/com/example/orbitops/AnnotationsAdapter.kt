package com.example.orbitops

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.orbitops.databinding.ItemAnnotationBinding



class AnnotationsAdapter(
    private val onAnnotationClick: (Annotation) -> Unit
) : ListAdapter<Annotation, AnnotationsAdapter.AnnotationViewHolder>(AnnotationDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnnotationViewHolder {
        val binding = ItemAnnotationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AnnotationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AnnotationViewHolder, position: Int) {
        holder.bind(getItem(position))

        // Float up animation with slight overshoot
        holder.itemView.alpha = 0f
        holder.itemView.translationY = 60f

        val fadeIn = ObjectAnimator.ofFloat(holder.itemView, "alpha", 0f, 1f)
        val slideUp = ObjectAnimator.ofFloat(holder.itemView, "translationY", 60f, -10f, 0f)

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(fadeIn, slideUp)
        animatorSet.duration = 600
        animatorSet.startDelay = (position * 150).toLong()
        animatorSet.interpolator = AccelerateDecelerateInterpolator()
        animatorSet.start()
    }

    inner class AnnotationViewHolder(
        private val binding: ItemAnnotationBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(annotation: Annotation) {
            binding.annotationTitle.text = annotation.title
            binding.annotationLocation.text = annotation.location
            binding.annotationDate.text = annotation.date
            binding.annotationDescription.text = annotation.description

            // Click listener with holographic glow effect
            binding.annotationCard.setOnClickListener {
                animateHolographicGlow()
                onAnnotationClick(annotation)
            }
        }

        private fun animateHolographicGlow() {
            // Create a glow effect on the card background
            val glowAnimator = ObjectAnimator.ofFloat(binding.annotationCard, "cardElevation", 4f, 12f, 4f)
            glowAnimator.duration = 300
            glowAnimator.start()

            // Scale animation for tactile feedback
            val scaleX = ObjectAnimator.ofFloat(binding.annotationCard, "scaleX", 1f, 1.02f, 1f)
            val scaleY = ObjectAnimator.ofFloat(binding.annotationCard, "scaleY", 1f, 1.02f, 1f)

            val scaleSet = AnimatorSet()
            scaleSet.playTogether(scaleX, scaleY)
            scaleSet.duration = 200
            scaleSet.start()
        }
    }
}

class AnnotationDiffCallback : DiffUtil.ItemCallback<Annotation>() {
    override fun areItemsTheSame(oldItem: Annotation, newItem: Annotation): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Annotation, newItem: Annotation): Boolean {
        return oldItem == newItem
    }
}