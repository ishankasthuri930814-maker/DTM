package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleHistoryDao {
    @Query("SELECT * FROM vehicle_history ORDER BY lookedUpAtMillis DESC LIMIT 30")
    fun getRecentHistory(): Flow<List<VehicleHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(entity: VehicleHistoryEntity): Long

    @Query("DELETE FROM vehicle_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vehicle_history")
    suspend fun clearAll()
}
