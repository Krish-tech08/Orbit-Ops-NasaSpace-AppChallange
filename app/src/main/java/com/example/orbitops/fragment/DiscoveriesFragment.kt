package com.example.orbitops.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.orbitops.DiscoveriesAdapter
import com.example.orbitops.DiscoveriesViewModel
import com.example.orbitops.SuggestionAdapter
import com.example.orbitops.databinding.FragmentDiscoveriesBinding
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class DiscoveriesFragment : Fragment() {

    private var _binding: FragmentDiscoveriesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DiscoveriesViewModel by viewModels()

    private lateinit var discoveriesAdapter: DiscoveriesAdapter
    private lateinit var suggestionAdapter: SuggestionAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDiscoveriesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerViews()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerViews() {
        discoveriesAdapter = DiscoveriesAdapter { discovery ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(discovery.sourceUrl))
            startActivity(intent)
        }
        binding.recyclerViewDiscoveries.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = discoveriesAdapter
        }

        suggestionAdapter = SuggestionAdapter { suggestion ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(suggestion.sourceUrl))
            startActivity(intent)
        }
        binding.recyclerViewSuggestions.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = suggestionAdapter
        }
    }

    private fun setupListeners() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.refresh()
        }

        binding.chipGroupFilters.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val selectedChip = group.findViewById<Chip>(checkedIds.first())
                viewModel.applyFilter(selectedChip.text.toString().lowercase())
            }
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                binding.swipeRefreshLayout.isRefreshing = state.isLoading
                binding.shimmerViewContainer.isVisible = state.isLoading && state.discoveries.isEmpty()
                if (state.isLoading) binding.shimmerViewContainer.startShimmer() else binding.shimmerViewContainer.stopShimmer()

                binding.recyclerViewDiscoveries.isVisible = !state.isLoading || state.discoveries.isNotEmpty()
                discoveriesAdapter.submitList(state.discoveries)
                suggestionAdapter.submitList(state.suggestions)
                binding.recyclerViewSuggestions.isVisible = state.suggestions.isNotEmpty()
                binding.titleSuggestions.isVisible = state.suggestions.isNotEmpty()

                state.error?.let {
                    if (!state.errorShown) {
                        Snackbar.make(binding.root, it, Snackbar.LENGTH_LONG).show()
                        viewModel.errorShown()
                    }
                }

                // Correctly access the selectedFilter property from the UI state
                updateChipSelection(state.selectedFilter)
            }
        }
    }

    private fun updateChipSelection(selectedFilter: String) {
        binding.chipGroupFilters.children.forEach { view ->
            if (view is Chip) {
                view.isChecked = view.text.toString().equals(selectedFilter, ignoreCase = true)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

