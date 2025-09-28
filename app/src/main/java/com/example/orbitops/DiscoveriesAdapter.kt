package com.example.orbitops


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.orbitops.databinding.ItemDiscoveryBinding
import coil.load
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * RecyclerView Adapter for the main list of discoveries.
 * Uses ListAdapter for efficient diffing and updates.
 */
class DiscoveriesAdapter(
    private val onClickListener: (DiscoveryEntity) -> Unit
) : ListAdapter<DiscoveryEntity, DiscoveriesAdapter.DiscoveryViewHolder>(DiscoveryDiffCallback) {

    /**
     * ViewHolder for a single discovery item.
     */
    class DiscoveryViewHolder(private val binding: ItemDiscoveryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())

        fun bind(discovery: DiscoveryEntity, onClickListener: (DiscoveryEntity) -> Unit) {
            binding.discoveryTitle.text = discovery.title
            binding.discoveryDescription.text = discovery.description
            binding.discoveryDate.text = dateFormat.format(Date(discovery.date))

            // Load image using Coil with a placeholder
            binding.discoveryImage.load(discovery.imageUrl) {
                placeholder(R.drawable.ic_placeholder_holographic)
                error(R.drawable.ic_placeholder_holographic)
                crossfade(true)
            }

            binding.root.setOnClickListener {
                onClickListener(discovery)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiscoveryViewHolder {
        val binding = ItemDiscoveryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DiscoveryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiscoveryViewHolder, position: Int) {
        holder.bind(getItem(position), onClickListener)
    }

    /**
     * DiffUtil callback for calculating the difference between two lists.
     */
    object DiscoveryDiffCallback : DiffUtil.ItemCallback<DiscoveryEntity>() {
        override fun areItemsTheSame(oldItem: DiscoveryEntity, newItem: DiscoveryEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DiscoveryEntity, newItem: DiscoveryEntity): Boolean {
            return oldItem == newItem
        }
    }
}