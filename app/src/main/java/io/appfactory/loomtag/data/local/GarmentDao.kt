package io.appfactory.loomtag.data.local

import androidx.room.Dao
import androidx.room.Query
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

    @Query("DELETE FROM garments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE garments SET isPinnedDelicate = :pinned WHERE id = :id")
    suspend fun updatePinned(id: Long, pinned: Boolean)

    @Query("UPDATE garments SET seasonalCheckedEncoded = :encoded WHERE id = :id")
    suspend fun updateSeasonalChecklist(id: Long, encoded: String)
}
