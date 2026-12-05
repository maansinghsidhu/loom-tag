package io.appfactory.loomtag.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.FiberShare
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import org.json.JSONArray

@Entity(tableName = "garments")
data class GarmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val brandOrNote: String,
    val categoryLabel: String,
    val cycleTagName: String,
    val symbolsEncoded: String,
    val fibersEncoded: String,
    val warningsEncoded: String,
    val isPinnedDelicate: Boolean,
    val seasonalCheckedEncoded: String,
    val updatedAtEpochMs: Long,
) {
    fun toDomain(): GarmentCard {
        val cycleTag = WashCycleTag.entries.firstOrNull { it.name == cycleTagName } ?: WashCycleTag.EVERYDAY_40
        val symbols = CareTag.decodeSymbols(symbolsEncoded)
        val fibers = decodeFibers(fibersEncoded)
        val warnings = warningsEncoded.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val seasonalIds = decodeSeasonalIds(seasonalCheckedEncoded)
        return GarmentCard(
            id = id,
            name = name,
            brandOrNote = brandOrNote,
            categoryLabel = categoryLabel,
            cycleTag = cycleTag,
            tag = CareTag(symbols = symbols, fibers = fibers, warnings = warnings),
            isPinnedDelicate = isPinnedDelicate,
            seasonalCheckedIds = seasonalIds,
            updatedAtEpochMs = updatedAtEpochMs,
        )
    }

    private fun decodeSeasonalIds(raw: String): Set<String> {
        val trimmed = raw.trim()
        val parsed =
            if (trimmed.startsWith("[")) {
                runCatching { JSONArray(trimmed) }.getOrNull()?.let { arr ->
                    buildSet<String> {
                        for (i in 0 until arr.length()) {
                            arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                        }
                    }
                }
            } else {
                null
            }
        return when {
            trimmed.isEmpty() -> emptySet()
            parsed != null -> parsed
            else -> trimmed.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
    }

    private fun decodeFibers(raw: String): List<FiberShare> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { entry ->
            val parts = entry.split(':')
            val fiber = if (parts.size == 2) Fiber.entries.firstOrNull { it.name == parts[0].trim() } else null
            val pct = if (parts.size == 2) parts[1].trim().toIntOrNull() else null
            if (fiber != null && pct != null && pct in 1..100) FiberShare(fiber, pct) else null
        }
    }

    companion object {
        fun fromDomain(card: GarmentCard): GarmentEntity = GarmentEntity(
            id = card.id,
            name = card.name,
            brandOrNote = card.brandOrNote,
            categoryLabel = card.categoryLabel,
            cycleTagName = card.cycleTag.name,
            symbolsEncoded = card.tag.encodeSymbols(),
            fibersEncoded = card.tag.fibers.joinToString(";") { "${it.fiber.name}:${it.percent}" },
            warningsEncoded =
            card.tag.warnings
                .map { it.replace('\n', ' ').trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n"),
            isPinnedDelicate = card.isPinnedDelicate,
            seasonalCheckedEncoded = JSONArray(card.seasonalCheckedIds.sorted()).toString(),
            updatedAtEpochMs = card.updatedAtEpochMs,
        )
    }
}
