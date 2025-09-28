package com.example.orbitops


import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a discovery item in the local Room database.
 * Serves as the caching entity.
 */
@Entity(tableName = "discoveries")
data class DiscoveryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val date: Long, // Store date as a timestamp for easier sorting
    val description: String,
    val imageUrl: String,
    val category: String,
    val sourceUrl: String,
    val isSuggestion: Boolean = false // Flag to differentiate main discoveries from older suggestions
)