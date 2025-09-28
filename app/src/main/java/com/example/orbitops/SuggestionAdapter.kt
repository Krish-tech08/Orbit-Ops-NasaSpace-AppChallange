package com.example.orbitops

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.orbitops.databinding.ItemSuggestionBinding


/**
 * RecyclerView Adapter for the horizontal suggestions carousel.
 */
class SuggestionAdapter(
    private val onClickListener: (DiscoveryEntity) -> Unit
) : ListAdapter<DiscoveryEntity, SuggestionAdapter.SuggestionViewHolder>(DiscoveriesAdapter.DiscoveryDiffCallback) {

    class SuggestionViewHolder(private val binding: ItemSuggestionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(discovery: DiscoveryEntity, onClickListener: (DiscoveryEntity) -> Unit) {
            binding.suggestionTitle.text = discovery.title
            binding.suggestionImage.load(discovery.imageUrl) {
                placeholder(R.drawable.ic_placeholder_small)
                error(R.drawable.ic_placeholder_small)
                crossfade(true)
            }
            binding.root.setOnClickListener {
                onClickListener(discovery)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SuggestionViewHolder {
        val binding = ItemSuggestionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SuggestionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SuggestionViewHolder, position: Int) {
        holder.bind(getItem(position), onClickListener)
    }
}