package io.appfactory.loomtag.data.repository

import io.appfactory.loomtag.data.local.GarmentDao
import io.appfactory.loomtag.data.local.GarmentEntity
import io.appfactory.loomtag.domain.wardrobe.DemoCareBenchCatalog
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WardrobeExportFormatter
import io.appfactory.loomtag.platform.AppTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface SaveGarmentResult {
    data class Saved(val id: Long) : SaveGarmentResult

    data object FreeLimitReached : SaveGarmentResult
}

class WardrobeRepository(private val dao: GarmentDao, private val onChanged: () -> Unit = {}) {
    val garments: Flow<List<GarmentCard>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun save(card: GarmentCard, tier: AppTier): SaveGarmentResult {
        val isNew = card.id <= 0L
        if (isNew && tier == AppTier.FREE && dao.countSync() >= FREE_LIMIT) {
            return SaveGarmentResult.FreeLimitReached
        }
        val timestamp = if (card.updatedAtEpochMs > 0L) card.updatedAtEpochMs else System.currentTimeMillis()
        val rowId = dao.upsert(GarmentEntity.fromDomain(card.copy(updatedAtEpochMs = timestamp)))
        val resolvedId = if (rowId > 0L) rowId else card.id
        onChanged()
        return SaveGarmentResult.Saved(resolvedId)
    }

    suspend fun togglePinned(id: Long, pinned: Boolean) {
        dao.updatePinned(id, pinned)
        onChanged()
    }

    suspend fun toggleSeasonalStep(card: GarmentCard, itemId: String) {
        val next =
            if (itemId in card.seasonalCheckedIds) {
                card.seasonalCheckedIds - itemId
            } else {
                card.seasonalCheckedIds + itemId
            }
        dao.updateSeasonalChecklist(card.id, next.sorted().joinToString(","))
        onChanged()
    }

    suspend fun delete(id: Long) {
        dao.deleteById(id)
        onChanged()
    }

    suspend fun seedStarterPile() {
        if (dao.countSync() > 0) return
        val now = System.currentTimeMillis()
        val entities =
            DemoCareBenchCatalog.starterWardrobeCards.mapIndexed { index, card ->
                GarmentEntity.fromDomain(card.copy(updatedAtEpochMs = now - index))
            }
        dao.upsertAll(entities)
        onChanged()
    }

    suspend fun exportJson(): String {
        val cards = dao.getAllSync().map { it.toDomain() }
        return withContext(Dispatchers.Default) { WardrobeExportFormatter.toJson(cards) }
    }

    suspend fun importJson(raw: String, tier: AppTier): Int {
        val parsed = withContext(Dispatchers.Default) { WardrobeExportFormatter.fromJson(raw) }
        val toInsert =
            if (tier == AppTier.FREE) {
                val remaining = (FREE_LIMIT - dao.countSync()).coerceAtLeast(0)
                parsed.take(remaining)
            } else {
                parsed
            }
        if (toInsert.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val entities =
            toInsert.mapIndexed { index, card ->
                GarmentEntity.fromDomain(card.copy(id = 0L, updatedAtEpochMs = now + index))
            }
        dao.upsertAll(entities)
        onChanged()
        return entities.size
    }

    suspend fun exportMarkdown(): String {
        val cards = dao.getAllSync().map { it.toDomain() }
        return withContext(Dispatchers.Default) { WardrobeExportFormatter.toMarkdown(cards) }
    }

    companion object {
        const val FREE_LIMIT = 15
    }
}
