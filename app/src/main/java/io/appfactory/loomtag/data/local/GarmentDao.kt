package io.appfactory.loomtag.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GarmentDao {
    @Query("SELECT * FROM garments ORDER BY isPinnedDelicate DESC, updatedAtEpochMs DESC, id DESC")
    fun observeAll(): Flow<List<GarmentEntity>>

    @Query("SELECT * FROM garments ORDER BY isPinnedDelicate DESC, updatedAtEpochMs DESC, id DESC")
    suspend fun getAllSync(): List<GarmentEntity>

    @Query("SELECT COUNT(*) FROM garments")
    suspend fun countSync(): Int

    @Upsert
    suspend fun upsert(entity: GarmentEntity): Long

    @Upsert
    suspend fun upsertAll(entities: List<GarmentEntity>)

    @Transaction
    suspend fun saveWithFreeLimit(entity: GarmentEntity, isFreeTier: Boolean, freeLimit: Int): Long {
        if (entity.id <= 0L && isFreeTier && countSync() >= freeLimit) {
            return -1L
        }
        val rowId = upsert(entity)
        return if (rowId > 0L) rowId else entity.id
    }

    @Transaction
    suspend fun importWithinLimit(
        entities: List<GarmentEntity>,
        isFreeTier: Boolean,
        freeLimit: Int,
        onlyIfEmpty: Boolean = false,
    ): Int {
        val currentCount = countSync()
        val batch =
            when {
                onlyIfEmpty && currentCount > 0 -> emptyList()
                isFreeTier -> entities.take((freeLimit - currentCount).coerceAtLeast(0))
                else -> entities
            }
        if (batch.isEmpty()) return 0
        upsertAll(batch)
        return batch.size
    }

    @Query("DELETE FROM garments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE garments SET isPinnedDelicate = :pinned WHERE id = :id")
    suspend fun updatePinned(id: Long, pinned: Boolean)

    @Query("UPDATE garments SET seasonalCheckedEncoded = :encoded WHERE id = :id")
    suspend fun updateSeasonalChecklist(id: Long, encoded: String)
}
