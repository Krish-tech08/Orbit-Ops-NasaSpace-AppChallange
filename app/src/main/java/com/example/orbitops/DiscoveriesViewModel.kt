package com.example.orbitops

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Represents the full state of the Discoveries screen
data class DiscoveriesUiState(
    val isLoading: Boolean = true,
    val discoveries: List<DiscoveryEntity> = emptyList(),
    val suggestions: List<DiscoveryEntity> = emptyList(),
    val selectedFilter: String = "Planets", // Default filter
    val error: String? = null,
    val errorShown: Boolean = false // Flag to track if the error has been handled
)

class DiscoveriesViewModel(application: Application) : AndroidViewModel(application) {

    private val discoveriesRepository: DiscoveriesRepository

    // Private mutable state flow
    private val _uiState = MutableStateFlow(DiscoveriesUiState())
    // Public immutable state flow for the UI to observe
    val uiState: StateFlow<DiscoveriesUiState> = _uiState.asStateFlow()

    init {
        // Initialize the repository and load initial data
        val database = DiscoveriesDatabase.getDatabase(application)
        discoveriesRepository = DiscoveriesRepository(database.discoveryDao())
        loadLatestDiscoveries()
    }

    private fun loadLatestDiscoveries(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            // Set loading state and clear previous errors
            _uiState.update { it.copy(isLoading = true, error = null, errorShown = false) }
            discoveriesRepository.getLatestDiscoveries(_uiState.value.selectedFilter, forceRefresh)
                .collect { result ->
                    result.onSuccess { discoveries ->
                        _uiState.update {
                            it.copy(isLoading = false, discoveries = discoveries)
                        }
                    }.onFailure { throwable ->
                        // On failure, update the state with an error message
                        _uiState.update {
                            it.copy(isLoading = false, error = throwable.message)
                        }
                    }
                }
        }
    }

    /**
     * Applies a new category filter and reloads the data.
     */
    fun applyFilter(category: String) {
        if (_uiState.value.selectedFilter != category) {
            _uiState.update { it.copy(selectedFilter = category) }
            loadLatestDiscoveries(forceRefresh = true)
        }
    }

    /**
     * Refreshes the data from the network.
     */
    fun refresh() {
        loadLatestDiscoveries(forceRefresh = true)
    }

    /**
     * Called by the UI after an error message has been shown to the user.
     * This prevents the same error from being shown again on configuration changes.
     */
    fun errorShown() {
        _uiState.update { it.copy(error = null, errorShown = true) }
    }
}