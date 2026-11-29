package com.example.data.local

import com.example.model.VehicleInfoRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VehicleHistoryRepository(private val dao: VehicleHistoryDao) {
    val recentLookups: Flow<List<VehicleInfoRecord>> =
        dao.getRecentHistory().map { list -> list.map { it.toDomain() } }

    suspend fun saveLookup(record: VehicleInfoRecord): Long {
        return dao.insertRecord(VehicleHistoryEntity.fromDomain(record))
    }

    suspend fun deleteLookup(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
