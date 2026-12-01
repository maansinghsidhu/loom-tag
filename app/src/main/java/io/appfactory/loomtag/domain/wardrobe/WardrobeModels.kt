package io.appfactory.loomtag.domain.wardrobe

import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.FiberShare
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class WashCycleTag(val label: String) {
    EVERYDAY_40("Everyday 40°C"),
    WHITES_60("Whites 60°C"),
    DARKS_COLD("Darks Cold"),
    DELICATES("Delicates"),
    WOOL_HAND("Wool / Hand"),
    DRY_CLEAN_ONLY("Dry Clean"),
}

data class SeasonalChecklistItem(val id: String, val title: String)

object SeasonalChecklistCatalog {
    val defaults: List<SeasonalChecklistItem> =
        listOf(
            SeasonalChecklistItem("clean_before_store", "Wash or dry-clean before storing"),
            SeasonalChecklistItem("treat_stains", "Check & treat hidden sweat/food stains"),
            SeasonalChecklistItem("dry_completely", "Dry completely (zero dampness)"),
            SeasonalChecklistItem("breathable_storage", "Store in breathable cotton bag / cedar"),
            SeasonalChecklistItem("no_wire_hangers", "Avoid wire hangers on knitwear"),
        )
}

data class GarmentCard(
    val id: Long = 0L,
    val name: String,
    val brandOrNote: String = "",
    val categoryLabel: String = "Top",
    val cycleTag: WashCycleTag = WashCycleTag.EVERYDAY_40,
    val tag: CareTag = CareTag(),
    val isPinnedDelicate: Boolean = false,
    val seasonalCheckedIds: Set<String> = emptySet(),
    val updatedAtEpochMs: Long = 0L,
)

data class DemoCareBenchPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val symbolIds: List<String>,
    val simulatedOcrText: String,
)

object DemoCareBenchCatalog {
    val presets: List<DemoCareBenchPreset> =
        listOf(
            DemoCareBenchPreset(
                id = "merino_knit",
                title = "Merino Wool Sweater",
                subtitle = "100% Wool · Cold hand wash · Dry flat",
                symbolIds = listOf("wash_hand", "bleach_no", "tumble_no", "dry_flat", "iron_low"),
                simulatedOcrText = "100% WOOL\nHAND WASH COLD 30°C\nDO NOT BLEACH\nDO NOT TUMBLE DRY\nDRY FLAT",
            ),
            DemoCareBenchPreset(
                id = "selvedge_denim",
                title = "Raw Selvedge Denim",
                subtitle = "98% Cotton, 2% Elastane · Cold gentle · Line dry",
                symbolIds = listOf("wash_30_gentle", "bleach_no", "tumble_no", "dry_line", "iron_medium"),
                simulatedOcrText =
                "98% COTTON 2% ELASTANE\nMACHINE WASH 30°C GENTLE\nWASH INSIDE OUT\nCOLOUR MAY BLEED",
            ),
            DemoCareBenchPreset(
                id = "linen_shirt",
                title = "Crisp Linen Oxford",
                subtitle = "62% Linen, 38% Viscose · 40 °C gentle · Shade dry",
                symbolIds = listOf("wash_40_gentle", "bleach_oxygen", "tumble_no", "dry_shade", "iron_high"),
                simulatedOcrText =
                "62% LINEN 38% VISCOSE\nMACHINE WASH 40°C GENTLE\nNON-CHLORINE BLEACH\nDRY IN SHADE",
            ),
            DemoCareBenchPreset(
                id = "silk_blazer",
                title = "Structured Silk Blazer",
                subtitle = "70% Silk, 30% Acetate · Dry clean (P)",
                symbolIds = listOf("wash_no", "bleach_no", "tumble_no", "iron_low", "dryclean_p"),
                simulatedOcrText =
                "70% SILK 30% ACETATE\nDO NOT WASH\nDO NOT BLEACH\nDRY CLEAN ONLY",
            ),
        )

    val starterWardrobeCards: List<GarmentCard> =
        listOf(
            GarmentCard(
                name = "Merino Crewneck",
                brandOrNote = "Reshape damp, dry flat on towel",
                categoryLabel = "Knitwear",
                cycleTag = WashCycleTag.WOOL_HAND,
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_hand",
                        CareCategory.BLEACH to "bleach_no",
                        CareCategory.TUMBLE_DRY to "tumble_no",
                        CareCategory.NATURAL_DRY to "dry_flat",
                        CareCategory.IRON to "iron_low",
                    ),
                    fibers = listOf(FiberShare(Fiber.WOOL, 100)),
                    warnings = listOf("Use mild / wool detergent", "Reshape while damp"),
                ),
                isPinnedDelicate = true,
            ),
            GarmentCard(
                name = "Selvedge Indigo Jeans",
                brandOrNote = "Wash inside out with darks",
                categoryLabel = "Trousers",
                cycleTag = WashCycleTag.DARKS_COLD,
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_30_gentle",
                        CareCategory.BLEACH to "bleach_no",
                        CareCategory.TUMBLE_DRY to "tumble_no",
                        CareCategory.NATURAL_DRY to "dry_line",
                        CareCategory.IRON to "iron_medium",
                    ),
                    fibers = listOf(FiberShare(Fiber.COTTON, 98), FiberShare(Fiber.ELASTANE, 2)),
                    warnings = listOf("Wash separately — dye may bleed", "Wash inside out"),
                ),
            ),
            GarmentCard(
                name = "Heavy Oxford Shirt",
                brandOrNote = "Everyday crisp cotton weave",
                categoryLabel = "Shirt",
                cycleTag = WashCycleTag.EVERYDAY_40,
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_40",
                        CareCategory.BLEACH to "bleach_oxygen",
                        CareCategory.TUMBLE_DRY to "tumble_low",
                        CareCategory.NATURAL_DRY to "dry_line",
                        CareCategory.IRON to "iron_high",
                    ),
                    fibers = listOf(FiberShare(Fiber.COTTON, 100)),
                ),
            ),
            GarmentCard(
                name = "Tailored Wool Coat",
                brandOrNote = "Acetate lining — keep solvents away",
                categoryLabel = "Outerwear",
                cycleTag = WashCycleTag.DRY_CLEAN_ONLY,
                tag =
                CareTag(
                    symbols =
                    mapOf(
                        CareCategory.WASH to "wash_no",
                        CareCategory.BLEACH to "bleach_no",
                        CareCategory.TUMBLE_DRY to "tumble_no",
                        CareCategory.IRON to "iron_low",
                        CareCategory.DRY_CLEAN to "dryclean_p",
                    ),
                    fibers = listOf(FiberShare(Fiber.WOOL, 80), FiberShare(Fiber.POLYAMIDE, 20)),
                    warnings = listOf("Dry clean only"),
                ),
                isPinnedDelicate = true,
            ),
        )
}

object WardrobeExportFormatter {
    fun toJson(cards: List<GarmentCard>): String {
        val array = JSONArray()
        cards.forEach { card ->
            val obj = JSONObject()
            obj.put("id", card.id)
            obj.put("name", card.name)
            obj.put("brandOrNote", card.brandOrNote)
            obj.put("categoryLabel", card.categoryLabel)
            obj.put("cycleTag", card.cycleTag.name)
            obj.put("symbols", card.tag.encodeSymbols())
            obj.put("fibers", encodeFibersJson(card.tag.fibers))
            obj.put("warnings", JSONArray(card.tag.warnings))
            obj.put("isPinnedDelicate", card.isPinnedDelicate)
            obj.put("seasonalCheckedIds", JSONArray(card.seasonalCheckedIds.sorted()))
            obj.put("updatedAtEpochMs", card.updatedAtEpochMs)
            array.put(obj)
        }
        return array.toString(2)
    }

    fun fromJson(raw: String): List<GarmentCard> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val count = array.length().coerceAtMost(MAX_IMPORT_CARDS)
            (0 until count).mapNotNull { index ->
                parseCardObject(array.optJSONObject(index))
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    fun toMarkdown(cards: List<GarmentCard>): String {
        if (cards.isEmpty()) return "# LoomTag Wardrobe\n\n_No garments saved yet._\n"
        return buildString {
            appendLine("# LoomTag Wardrobe (${cards.size})")
            appendLine()
            cards.forEach { card ->
                val pinPrefix = if (card.isPinnedDelicate) "[Delicate] " else ""
                appendLine("## $pinPrefix${card.name}")
                appendLine("- Category: ${card.categoryLabel} · Cycle: ${card.cycleTag.label}")
                if (card.brandOrNote.isNotBlank()) {
                    appendLine("- Note: ${card.brandOrNote}")
                }
                if (card.tag.fibers.isNotEmpty()) {
                    appendLine("- Fibres: ${card.tag.fibers.joinToString(", ") { it.display }}")
                }
                val careLines =
                    card.tag.symbols.keys
                        .sortedBy { it.isoOrder }
                        .mapNotNull { category -> card.tag.symbol(category)?.title }
                if (careLines.isNotEmpty()) {
                    appendLine("- Care: ${careLines.joinToString(" · ")}")
                }
                if (card.tag.warnings.isNotEmpty()) {
                    appendLine("- Warnings: ${card.tag.warnings.joinToString("; ")}")
                }
                appendLine()
            }
        }
    }

    private fun encodeFibersJson(fibers: List<FiberShare>): JSONArray {
        val array = JSONArray()
        fibers.forEach { share ->
            array.put(
                JSONObject()
                    .put("fiber", share.fiber.name)
                    .put("percent", share.percent),
            )
        }
        return array
    }

    private fun parseCardObject(obj: JSONObject?): GarmentCard? {
        val name = obj?.optCleanString("name", MAX_NAME_LEN)?.trim().orEmpty()
        if (obj == null || name.isEmpty()) return null
        val cycleTagName = obj.optCleanString("cycleTag", MAX_NAME_LEN).ifEmpty { WashCycleTag.EVERYDAY_40.name }
        val cycleTag = WashCycleTag.entries.firstOrNull { it.name == cycleTagName } ?: WashCycleTag.EVERYDAY_40
        val symbols = CareTag.decodeSymbols(obj.optCleanString("symbols", MAX_NOTE_LEN))
        val fibers = parseFibersJson(obj.optJSONArray("fibers"))
        val warnings = parseStringArray(obj.optJSONArray("warnings"), MAX_WARNINGS)
        val seasonal = parseStringArray(obj.optJSONArray("seasonalCheckedIds"), MAX_WARNINGS).toSet()
        return GarmentCard(
            id = obj.optLong("id", 0L),
            name = name,
            brandOrNote = obj.optCleanString("brandOrNote", MAX_NOTE_LEN),
            categoryLabel = obj.optCleanString("categoryLabel", MAX_NAME_LEN).ifBlank { "Top" },
            cycleTag = cycleTag,
            tag = CareTag(symbols = symbols, fibers = fibers, warnings = warnings),
            isPinnedDelicate = obj.optBoolean("isPinnedDelicate", false),
            seasonalCheckedIds = seasonal,
            updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
        )
    }

    private fun parseFibersJson(array: JSONArray?): List<FiberShare> {
        if (array == null) return emptyList()
        val count = array.length().coerceAtMost(MAX_WARNINGS)
        return (0 until count).mapNotNull { index ->
            val item = array.optJSONObject(index)
            val fiberName = item?.optCleanString("fiber", MAX_NAME_LEN).orEmpty()
            val fiber = Fiber.entries.firstOrNull { it.name == fiberName }
            val pct = item?.optInt("percent", 0) ?: 0
            if (fiber != null && pct in 1..100) FiberShare(fiber, pct) else null
        }
    }

    private fun parseStringArray(array: JSONArray?, maxCount: Int): List<String> {
        if (array == null) return emptyList()
        val count = array.length().coerceAtMost(maxCount)
        return (0 until count).mapNotNull { index ->
            if (array.isNull(index)) {
                null
            } else {
                array.optString(index, "").trim().take(MAX_NOTE_LEN).takeIf { it.isNotEmpty() }
            }
        }
    }

    private fun JSONObject.optCleanString(key: String, maxLen: Int): String =
        if (isNull(key)) "" else optString(key, "").take(maxLen)

    private const val MAX_IMPORT_CARDS = 200
    private const val MAX_NAME_LEN = 120
    private const val MAX_NOTE_LEN = 320
    private const val MAX_WARNINGS = 20
}
