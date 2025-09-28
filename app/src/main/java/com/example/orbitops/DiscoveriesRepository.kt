package com.example.orbitops

import android.util.Log
import com.example.orbitops.ImageItem
import com.example.orbitops.ImageSearchResponse
import com.example.orbitops.NASAApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Repository for fetching discoveries from the NASA API and caching them in a local Room database.
 * This class abstracts the data source from the ViewModel.
 */
class DiscoveriesRepository(private val discoveryDao: DiscoveryDao) {

    // Fetches the latest discoveries for a given category and emits them as a flow.
    fun getLatestDiscoveries(category: String, forceRefresh: Boolean = false): Flow<Result<List<DiscoveryEntity>>> = flow {
        // Emit cached data first (using IO dispatcher)
        val cachedDiscoveries = withContext(Dispatchers.IO) {
            discoveryDao.getDiscoveriesByCategory(category)
        }

        if (cachedDiscoveries.isNotEmpty()) {
            emit(Result.success(cachedDiscoveries))
        }

        // Decide whether to fetch fresh data from the network
        val shouldFetch = forceRefresh || cachedDiscoveries.isEmpty()

        if (shouldFetch) {
            try {
                // Network call (already on IO dispatcher)
                val imageService = NASAApiService.createImageService()
                val response: ImageSearchResponse = imageService.searchImages(
                    query = category,
                    page = 1
                )
                val newDiscoveries = response.collection.items.mapNotNull { it.toDiscoveryEntity() }

                // Database operations (using IO dispatcher)
                withContext(Dispatchers.IO) {
                    // Clear old data for this category and insert new data
                    discoveryDao.deleteByCategory(category)
                    discoveryDao.insertAll(newDiscoveries)
                }

                // Emit the fresh data
                emit(Result.success(newDiscoveries))
            } catch (e: Exception) {
                Log.e("DiscoveriesRepository", "Failed to fetch discoveries", e)
                // If the cache was empty and network fails, emit the error
                if (cachedDiscoveries.isEmpty()) {
                    emit(Result.failure(e))
                }
            }
        }
    }.flowOn(Dispatchers.IO) // Ensure the entire flow runs on IO dispatcher

    // Fetches older discoveries for the suggestions carousel.
    fun getPastDiscoveries(page: Int): Flow<List<DiscoveryEntity>> = flow {
        val suggestions = discoveryDao.getSuggestions(limit = 20, offset = (page - 1) * 20)
        emit(suggestions)
    }.flowOn(Dispatchers.IO) // Ensure this runs on IO dispatcher

    // Mapper function to convert API response item to a database entity.
    private fun ImageItem.toDiscoveryEntity(): DiscoveryEntity? {
        val data = this.data.firstOrNull()
        val link = this.links?.firstOrNull { it.rel == "preview" }

        return if (data != null && link != null) {
            DiscoveryEntity(
                id = data.keywords?.firstOrNull() ?: UUID.randomUUID().toString(),
                title = data.title,
                description = data.description,
                date = System.currentTimeMillis(),
                imageUrl = link.href,
                sourceUrl = link.href,
                category = data.keywords?.firstOrNull()?.lowercase() ?: "general"
            )
        } else {
            null
        }
    }
}