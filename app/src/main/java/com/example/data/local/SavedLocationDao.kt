package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<SavedLocationEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM saved_locations")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(location: SavedLocationEntity): Long

    @Update
    suspend fun updateAll(locations: List<SavedLocationEntity>)

    @Query("DELETE FROM saved_locations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        "SELECT EXISTS(SELECT 1 FROM saved_locations " +
            "WHERE ABS(latitude - :lat) < 0.01 AND ABS(longitude - :lon) < 0.01)"
    )
    suspend fun existsByCoordinates(lat: Double, lon: Double): Boolean

    @Transaction
    suspend fun reorder(orderedIds: List<Long>) {
        val current = getAll().associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { index, id ->
            current[id]?.copy(sortOrder = index)
        }
        if (updated.isNotEmpty()) {
            updateAll(updated)
        }
    }
}
