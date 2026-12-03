package io.appfactory.loomtag.domain.care

import androidx.annotation.StringRes
import io.appfactory.loomtag.R

/**
 * ISO 3758 mandates this left-to-right order on every care label:
 * Wash → Bleach → Dry (tumble / natural) → Iron → Professional care.
 */
enum class CareCategory(val label: String, val isoOrder: Int) {
    WASH("Wash", 0),
    BLEACH("Bleach", 1),
    TUMBLE_DRY("Tumble dry", 2),
    NATURAL_DRY("Natural dry", 3),
    IRON("Iron", 4),
    DRY_CLEAN("Professional care", 5),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                WASH -> R.string.care_category_wash
                BLEACH -> R.string.care_category_bleach
                TUMBLE_DRY -> R.string.care_category_tumble_dry
                NATURAL_DRY -> R.string.care_category_natural_dry
                IRON -> R.string.care_category_iron
                DRY_CLEAN -> R.string.care_category_dry_clean
            }
}

/** How the stitched-badge glyph is drawn on Canvas. */
enum class GlyphBase { TUB, HAND_TUB, TRIANGLE, SQUARE_CIRCLE, SQUARE, IRON, CIRCLE }

/** Restriction severity drives the tile tint (mint = relaxed, cobalt = normal, red = prohibition). */
enum class CareSeverity { RELAXED, CAUTION, PROHIBITED }

/**
 * Wash agitation level: 0 = normal, 1 = permanent press (one bar), 2 = delicate/wool (two bars), 3 = hand wash only.
 */
enum class Agitation(val bars: Int, val label: String) {
    NORMAL(0, "Normal cycle"),
    PERMANENT_PRESS(1, "Gentle / synthetics cycle"),
    DELICATE(2, "Very gentle / wool cycle"),
    HAND(3, "Hand wash only"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                NORMAL -> R.string.agitation_normal
                PERMANENT_PRESS -> R.string.agitation_permanent_press
                DELICATE -> R.string.agitation_delicate
                HAND -> R.string.agitation_hand
            }
}

data class CareSymbol(
    val id: String,
    val category: CareCategory,
    val title: String,
    val description: String,
    val glyph: GlyphBase,
    val severity: CareSeverity = CareSeverity.CAUTION,
    /** Max water / heat temperature in °C, if applicable. */
    val maxTempC: Int? = null,
    /** Number of dots on the glyph (tumble & iron heat levels). */
    val dots: Int = 0,
    val bars: Int = 0,
    val crossed: Boolean = false,
    /** Short glyph caption, e.g. "40", "P", "F". */
    val glyphText: String? = null,
    val agitation: Agitation? = null,
    val asciiCode: String,
) {
    val isProhibition: Boolean get() = crossed

    val accessibilityLabel: String get() = "${category.label}: $title"
}

/** Fully offline ISO 3758 / ASTM D5489 symbol catalog. */
@Suppress("LargeClass")
object CareSymbolCatalog {
    private fun dotsForTemperature(temp: Int): Int = when (temp) {
        30 -> 1
        40 -> 2
        50 -> 3
        60 -> 4
        70 -> 5
        else -> 6
    }

    private fun washTitleSuffix(agitation: Agitation): String = when (agitation) {
        Agitation.NORMAL -> ""
        Agitation.PERMANENT_PRESS -> " · gentle"
        Agitation.DELICATE -> " · very gentle"
        Agitation.HAND -> ""
    }

    private fun washIdSuffix(agitation: Agitation): String = when (agitation) {
        Agitation.NORMAL -> ""
        Agitation.PERMANENT_PRESS -> "_gentle"
        Agitation.DELICATE -> "_delicate"
        Agitation.HAND -> "_hand"
    }

    private fun wash(temp: Int, agitation: Agitation): CareSymbol {
        val barCount = agitation.bars.coerceAtMost(2)
        val spinNote = if (agitation != Agitation.NORMAL) " Reduced spin, lower agitation." else ""
        val severity =
            if (temp >= 60 && agitation == Agitation.NORMAL) {
                CareSeverity.RELAXED
            } else {
                CareSeverity.CAUTION
            }
        return CareSymbol(
            id = "wash_$temp${washIdSuffix(agitation)}",
            category = CareCategory.WASH,
            title = "Machine wash $temp °C${washTitleSuffix(agitation)}",
            description = "Machine wash at or below $temp °C. ${agitation.label}.$spinNote",
            glyph = GlyphBase.TUB,
            severity = severity,
            maxTempC = temp,
            dots = dotsForTemperature(temp),
            bars = barCount,
            glyphText = temp.toString(),
            agitation = agitation,
            asciiCode = "W$temp${"-".repeat(barCount)}",
        )
    }

    val all: List<CareSymbol> =
        buildList {
            listOf(95, 70, 60, 50, 40, 30).forEach { add(wash(it, Agitation.NORMAL)) }
            listOf(60, 50, 40, 30).forEach { add(wash(it, Agitation.PERMANENT_PRESS)) }
            listOf(40, 30).forEach { add(wash(it, Agitation.DELICATE)) }
            add(
                CareSymbol(
                    id = "wash_hand",
                    category = CareCategory.WASH,
                    title = "Hand wash only",
                    description = "Hand wash in lukewarm water up to 40 °C. Do not wring; squeeze gently.",
                    glyph = GlyphBase.HAND_TUB,
                    maxTempC = 40,
                    agitation = Agitation.HAND,
                    asciiCode = "WH",
                ),
            )
            add(
                CareSymbol(
                    id = "wash_no",
                    category = CareCategory.WASH,
                    title = "Do not wash",
                    description = "Not water washable. Professional cleaning or spot clean only.",
                    glyph = GlyphBase.TUB,
                    severity = CareSeverity.PROHIBITED,
                    crossed = true,
                    asciiCode = "WX",
                ),
            )
            add(
                CareSymbol(
                    id = "bleach_any",
                    category = CareCategory.BLEACH,
                    title = "Any bleach allowed",
                    description = "Chlorine or oxygen bleach may be used when needed.",
                    glyph = GlyphBase.TRIANGLE,
                    severity = CareSeverity.RELAXED,
                    asciiCode = "B",
                ),
            )
            add(
                CareSymbol(
                    id = "bleach_oxygen",
                    category = CareCategory.BLEACH,
                    title = "Oxygen / non-chlorine bleach only",
                    description = "Use only oxygen (peroxide / percarbonate) bleach. No chlorine.",
                    glyph = GlyphBase.TRIANGLE,
                    bars = 2,
                    asciiCode = "BO",
                ),
            )
            add(
                CareSymbol(
                    id = "bleach_no",
                    category = CareCategory.BLEACH,
                    title = "Do not bleach",
                    description = "No chlorine or oxygen bleach, including bleach-containing detergents.",
                    glyph = GlyphBase.TRIANGLE,
                    severity = CareSeverity.PROHIBITED,
                    crossed = true,
                    asciiCode = "BX",
                ),
            )
            add(
                CareSymbol(
                    id = "tumble_high",
                    category = CareCategory.TUMBLE_DRY,
                    title = "Tumble dry, normal heat",
                    description = "Tumble dry at normal temperature (max exhaust 80 °C).",
                    glyph = GlyphBase.SQUARE_CIRCLE,
                    severity = CareSeverity.RELAXED,
                    maxTempC = 80,
                    dots = 2,
                    asciiCode = "T2",
                ),
            )
            add(
                CareSymbol(
                    id = "tumble_low",
                    category = CareCategory.TUMBLE_DRY,
                    title = "Tumble dry, low heat",
                    description = "Tumble dry on low / delicate heat only (max exhaust 60 °C).",
                    glyph = GlyphBase.SQUARE_CIRCLE,
                    maxTempC = 60,
                    dots = 1,
                    asciiCode = "T1",
                ),
            )
            add(
                CareSymbol(
                    id = "tumble_no",
                    category = CareCategory.TUMBLE_DRY,
                    title = "Do not tumble dry",
                    description = "Machine drying will shrink or damage this garment. Air dry instead.",
                    glyph = GlyphBase.SQUARE_CIRCLE,
                    severity = CareSeverity.PROHIBITED,
                    crossed = true,
                    asciiCode = "TX",
                ),
            )
            add(
                CareSymbol(
                    id = "dry_line",
                    category = CareCategory.NATURAL_DRY,
                    title = "Line dry",
                    description = "Hang on a line or rack to dry.",
                    glyph = GlyphBase.SQUARE,
                    severity = CareSeverity.RELAXED,
                    asciiCode = "DL",
                ),
            )
            add(
                CareSymbol(
                    id = "dry_drip",
                    category = CareCategory.NATURAL_DRY,
                    title = "Drip dry",
                    description = "Hang soaking wet without wringing or spinning.",
                    glyph = GlyphBase.SQUARE,
                    asciiCode = "DD",
                ),
            )
            add(
                CareSymbol(
                    id = "dry_flat",
                    category = CareCategory.NATURAL_DRY,
                    title = "Dry flat",
                    description = "Lay flat on a towel to keep shape — typical for knitwear and wool.",
                    glyph = GlyphBase.SQUARE,
                    asciiCode = "DF",
                ),
            )
            add(
                CareSymbol(
                    id = "dry_shade",
                    category = CareCategory.NATURAL_DRY,
                    title = "Dry in shade",
                    description = "Dry away from direct sunlight to prevent fading and yellowing.",
                    glyph = GlyphBase.SQUARE,
                    asciiCode = "DS",
                ),
            )
            add(
                CareSymbol(
                    id = "iron_high",
                    category = CareCategory.IRON,
                    title = "Iron, high heat (200 °C)",
                    description = "Iron at up to 200 °C — cotton and linen setting.",
                    glyph = GlyphBase.IRON,
                    severity = CareSeverity.RELAXED,
                    maxTempC = 200,
                    dots = 3,
                    asciiCode = "I3",
                ),
            )
            add(
                CareSymbol(
                    id = "iron_medium",
                    category = CareCategory.IRON,
                    title = "Iron, medium heat (150 °C)",
                    description = "Iron at up to 150 °C — wool, polyester and silk setting.",
                    glyph = GlyphBase.IRON,
                    maxTempC = 150,
                    dots = 2,
                    asciiCode = "I2",
                ),
            )
            add(
                CareSymbol(
                    id = "iron_low",
                    category = CareCategory.IRON,
                    title = "Iron, low heat (110 °C)",
                    description = "Iron at up to 110 °C without steam — acrylic, nylon, acetate setting.",
                    glyph = GlyphBase.IRON,
                    maxTempC = 110,
                    dots = 1,
                    asciiCode = "I1",
                ),
            )
            add(
                CareSymbol(
                    id = "iron_no",
                    category = CareCategory.IRON,
                    title = "Do not iron",
                    description = "Heat will melt or glaze the fibres. Do not iron or steam.",
                    glyph = GlyphBase.IRON,
                    severity = CareSeverity.PROHIBITED,
                    crossed = true,
                    asciiCode = "IX",
                ),
            )
            add(
                CareSymbol(
                    id = "dryclean_p",
                    category = CareCategory.DRY_CLEAN,
                    title = "Dry clean (P)",
                    description = "Professional dry cleaning in perchloroethylene or hydrocarbon solvents.",
                    glyph = GlyphBase.CIRCLE,
                    glyphText = "P",
                    asciiCode = "PP",
                ),
            )
            add(
                CareSymbol(
                    id = "dryclean_f",
                    category = CareCategory.DRY_CLEAN,
                    title = "Dry clean (F)",
                    description = "Professional dry cleaning in hydrocarbon solvents only — gentle process.",
                    glyph = GlyphBase.CIRCLE,
                    glyphText = "F",
                    asciiCode = "PF",
                ),
            )
            add(
                CareSymbol(
                    id = "wetclean_w",
                    category = CareCategory.DRY_CLEAN,
                    title = "Professional wet clean (W)",
                    description = "Professional wet cleaning with controlled water processes.",
                    glyph = GlyphBase.CIRCLE,
                    glyphText = "W",
                    asciiCode = "PW",
                ),
            )
            add(
                CareSymbol(
                    id = "dryclean_no",
                    category = CareCategory.DRY_CLEAN,
                    title = "Do not dry clean",
                    description = "Solvents will damage this garment — no professional dry cleaning.",
                    glyph = GlyphBase.CIRCLE,
                    severity = CareSeverity.PROHIBITED,
                    crossed = true,
                    asciiCode = "PX",
                ),
            )
        }

    private val byId: Map<String, CareSymbol> = all.associateBy { it.id }

    fun byId(id: String?): CareSymbol? = id?.let { byId[it] }

    fun forCategory(category: CareCategory): List<CareSymbol> = all.filter { it.category == category }

    fun washFor(tempC: Int, agitation: Agitation): CareSymbol? {
        val candidates = forCategory(CareCategory.WASH).filter { it.agitation == agitation && it.maxTempC != null }
        if (candidates.isEmpty()) return null
        return candidates.minByOrNull { kotlin.math.abs((it.maxTempC ?: 0) - tempC) }
    }
}

/** A decoded care label: one optional symbol per ISO slot plus fabric fibres & text warnings. */
data class CareTag(
    val symbols: Map<CareCategory, String> = emptyMap(),
    val fibers: List<FiberShare> = emptyList(),
    val warnings: List<String> = emptyList(),
) {
    fun symbol(category: CareCategory): CareSymbol? = CareSymbolCatalog.byId(symbols[category])

    fun withSymbol(category: CareCategory, symbolId: String?): CareTag = copy(
        symbols =
        if (symbolId == null) {
            symbols - category
        } else {
            symbols + (category to symbolId)
        },
    )

    val decodedCount: Int get() = symbols.size

    val isEmpty: Boolean get() = symbols.isEmpty() && fibers.isEmpty() && warnings.isEmpty()

    /** Compact persistable form: `WASH=wash_40;BLEACH=bleach_no`. */
    fun encodeSymbols(): String = symbols.entries
        .sortedBy { it.key.isoOrder }
        .joinToString(";") { "${it.key.name}=${it.value}" }

    companion object {
        fun decodeSymbols(raw: String?): Map<CareCategory, String> {
            if (raw.isNullOrBlank()) return emptyMap()
            return raw
                .split(';')
                .mapNotNull { part ->
                    val pieces = part.split('=')
                    if (pieces.size != 2) return@mapNotNull null
                    val cat = CareCategory.entries.firstOrNull { it.name == pieces[0].trim() } ?: return@mapNotNull null
                    val symbol = CareSymbolCatalog.byId(pieces[1].trim()) ?: return@mapNotNull null
                    if (symbol.category != cat) null else cat to symbol.id
                }.toMap()
        }
    }
}
