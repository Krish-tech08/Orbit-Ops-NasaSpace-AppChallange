package com.example.orbitops

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Data Access Object (DAO) for the discoveries table.
 */
@Dao
interface DiscoveryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(discoveries: List<DiscoveryEntity>)

    @Query("DELETE FROM discoveries WHERE category = :category")
    suspend fun deleteByCategory(category: String)

    /**
     * Retrieves all discoveries for a specific category, ordered by date.
     * This is a synchronous call that should be executed on a background thread.
     */
    @Query("SELECT * FROM discoveries WHERE category = :category ORDER BY date DESC")
    fun getDiscoveriesByCategory(category: String): List<DiscoveryEntity>

    @Query("SELECT * FROM discoveries ORDER BY date DESC LIMIT :limit OFFSET :offset")
    suspend fun getSuggestions(limit: Int, offset: Int): List<DiscoveryEntity>
}