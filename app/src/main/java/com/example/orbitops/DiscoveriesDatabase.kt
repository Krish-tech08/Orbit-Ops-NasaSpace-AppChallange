package com.example.orbitops

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The Room database that contains the discoveries table.
 */
@Database(entities = [DiscoveryEntity::class], version = 1, exportSchema = false)
abstract class DiscoveriesDatabase : RoomDatabase() {

    abstract fun discoveryDao(): DiscoveryDao

    companion object {
        @Volatile
        private var INSTANCE: DiscoveriesDatabase? = null

        fun getDatabase(context: Context): DiscoveriesDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DiscoveriesDatabase::class.java,
                    "discoveries_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
