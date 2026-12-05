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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray

sealed interface SaveGarmentResult {
    data class Saved(val id: Long) : SaveGarmentResult

    data object FreeLimitReached : SaveGarmentResult
}

class WardrobeRepository(private val dao: GarmentDao, private val onChanged: () -> Unit = {}) {
    private val checklistMutex = Mutex()
    val garments: Flow<List<GarmentCard>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun save(card: GarmentCard, tier: AppTier): SaveGarmentResult {
        val timestamp = if (card.updatedAtEpochMs > 0L) card.updatedAtEpochMs else System.currentTimeMillis()
        val resolvedId =
            dao.saveWithFreeLimit(
                entity = GarmentEntity.fromDomain(card.copy(updatedAtEpochMs = timestamp)),
                isFreeTier = tier == AppTier.FREE,
                freeLimit = FREE_LIMIT,
            )
        if (resolvedId < 0L) return SaveGarmentResult.FreeLimitReached
        onChanged()
        return SaveGarmentResult.Saved(resolvedId)
    }

    suspend fun togglePinned(id: Long, pinned: Boolean) {
        dao.updatePinned(id, pinned)
        onChanged()
    }

    suspend fun toggleSeasonalStep(card: GarmentCard, itemId: String) {
        checklistMutex.withLock {
            val latest = dao.getAllSync().firstOrNull { it.id == card.id }?.toDomain() ?: card
            val next =
                if (itemId in latest.seasonalCheckedIds) {
                    latest.seasonalCheckedIds - itemId
                } else {
                    latest.seasonalCheckedIds + itemId
                }
            dao.updateSeasonalChecklist(card.id, JSONArray(next.sorted()).toString())
        }
        onChanged()
    }

    suspend fun delete(id: Long) {
        dao.deleteById(id)
        onChanged()
    }

    suspend fun seedStarterPile() {
        val now = System.currentTimeMillis()
        val entities =
            DemoCareBenchCatalog.starterWardrobeCards.mapIndexed { index, card ->
                GarmentEntity.fromDomain(card.copy(updatedAtEpochMs = now - index))
            }
        if (dao.importWithinLimit(entities, isFreeTier = false, freeLimit = Int.MAX_VALUE, onlyIfEmpty = true) > 0) {
            onChanged()
        }
    }

    suspend fun exportJson(): String {
        val cards = dao.getAllSync().map { it.toDomain() }
        return withContext(Dispatchers.Default) { WardrobeExportFormatter.toJson(cards) }
    }

    suspend fun importJson(raw: String, tier: AppTier): Int = importJsonDetailed(raw, tier).second

    suspend fun importJsonDetailed(raw: String, tier: AppTier): Pair<Int, Int> {
        val parsed = withContext(Dispatchers.Default) { WardrobeExportFormatter.fromJson(raw) }
        if (parsed.isEmpty()) return 0 to 0
        val now = System.currentTimeMillis()
        val entities =
            parsed.mapIndexed { index, card ->
                GarmentEntity.fromDomain(card.copy(id = 0L, updatedAtEpochMs = now + index))
            }
        val imported = dao.importWithinLimit(entities, isFreeTier = tier == AppTier.FREE, freeLimit = FREE_LIMIT)
        if (imported > 0) onChanged()
        return parsed.size to imported
    }

    suspend fun exportMarkdown(): String {
        val cards = dao.getAllSync().map { it.toDomain() }
        return withContext(Dispatchers.Default) { WardrobeExportFormatter.toMarkdown(cards) }
    }

    companion object {
        const val FREE_LIMIT = 15
    }
}
