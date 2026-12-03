package io.appfactory.loomtag.domain.care

import androidx.annotation.StringRes
import io.appfactory.loomtag.R

/** Fibre families with laundering traits used by the load checker and stain triage. */
enum class Fiber(
    val label: String,
    val synonyms: List<String>,
    /** Protein fibres felt / degrade with enzymes, alkali, chlorine and heat. */
    val isProtein: Boolean = false,
    val isSynthetic: Boolean = false,
    val shrinkRisk: Boolean = false,
    val heatSensitive: Boolean = false,
) {
    COTTON("Cotton", listOf("cotton", "coton", "baumwolle", "algodon", "algodão", "cotone", "katoen")),
    LINEN("Linen", listOf("linen", "lin", "leinen", "lino", "linho", "flax"), shrinkRisk = true),
    VISCOSE(
        "Viscose",
        listOf("viscose", "rayon", "viskose", "viscosa", "modal", "lyocell", "tencel", "cupro"),
        shrinkRisk = true,
    ),
    WOOL(
        "Wool",
        listOf("wool", "laine", "wolle", "lana", "merino", "lambswool", "alpaca", "mohair", "angora"),
        isProtein = true,
        shrinkRisk = true,
        heatSensitive = true,
    ),
    CASHMERE(
        "Cashmere",
        listOf("cashmere", "kaschmir", "cachemire", "cachemira"),
        isProtein = true,
        shrinkRisk = true,
        heatSensitive = true,
    ),
    SILK("Silk", listOf("silk", "soie", "seide", "seda", "seta", "zijde"), isProtein = true, heatSensitive = true),
    POLYESTER("Polyester", listOf("polyester", "poliester", "poliéster", "pes", "pet"), isSynthetic = true),
    POLYAMIDE(
        "Polyamide",
        listOf("polyamide", "nylon", "poliamida", "poliammide", "pa"),
        isSynthetic = true,
        heatSensitive = true,
    ),
    ELASTANE(
        "Elastane",
        listOf("elastane", "spandex", "lycra", "elasthan", "elastan", "elastam", "ea"),
        isSynthetic = true,
        heatSensitive = true,
    ),
    ACRYLIC("Acrylic", listOf("acrylic", "acrylique", "acryl", "acrílico", "acrilico", "pan"), isSynthetic = true),
    ACETATE("Acetate", listOf("acetate", "acetat", "acetato", "triacetate"), isSynthetic = true, heatSensitive = true),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                COTTON -> R.string.fiber_cotton
                LINEN -> R.string.fiber_linen
                VISCOSE -> R.string.fiber_viscose
                WOOL -> R.string.fiber_wool
                CASHMERE -> R.string.fiber_cashmere
                SILK -> R.string.fiber_silk
                POLYESTER -> R.string.fiber_polyester
                POLYAMIDE -> R.string.fiber_polyamide
                ELASTANE -> R.string.fiber_elastane
                ACRYLIC -> R.string.fiber_acrylic
                ACETATE -> R.string.fiber_acetate
            }

    companion object {
        fun fromToken(token: String): Fiber? {
            val clean = token.lowercase().trim().trim('.', ',', ';', ':', '-', '/')
            if (clean.isEmpty()) return null
            return entries.firstOrNull { fiber -> fiber.synonyms.any { it == clean } }
                ?: entries.firstOrNull { fiber ->
                    clean.length >= 4 && fiber.synonyms.any { it.length >= 4 && clean.startsWith(it) }
                }
        }
    }
}

data class FiberShare(val fiber: Fiber, val percent: Int) {
    val display: String get() = "$percent% ${fiber.label}"
}

/**
 * Parses fibre-composition text from OCR, e.g. "62% Viscose, 38% Linen" or "Cotton 95% / Elastane 5%".
 * Tolerant of OCR noise (`62 %`, `62°/o`, `62% viscose38% linen`).
 */
object FiberBlendParser {
    private val percentFirst = Regex("""(\d{1,3})\s*(?:%|°/o|o/o|pct)\s*([\p{L}]+)""", RegexOption.IGNORE_CASE)
    private val percentAfter =
        Regex("""([\p{L}]+)\s*[:\-]?\s*(\d{1,3})\s*(?:%|°/o|o/o|pct)""", RegexOption.IGNORE_CASE)

    fun parse(text: String): List<FiberShare> {
        if (text.isBlank()) return emptyList()
        val normalized = text.replace('\n', ' ')
        val found = collectMatches(normalized, percentFirst, firstGroupIsPercent = true)
        collectMatches(normalized, percentAfter, firstGroupIsPercent = false).forEach { (fiber, pct) ->
            found.putIfAbsent(fiber, pct)
        }
        val sorted = found.map { FiberShare(it.key, it.value) }.sortedByDescending { it.percent }
        return capTo100Percent(sorted)
    }

    private fun collectMatches(
        normalized: String,
        regex: Regex,
        firstGroupIsPercent: Boolean,
    ): LinkedHashMap<Fiber, Int> {
        val found = linkedMapOf<Fiber, Int>()
        val pctGroup = if (firstGroupIsPercent) 1 else 2
        val fiberGroup = if (firstGroupIsPercent) 2 else 1
        regex.findAll(normalized).forEach { match ->
            val pct = match.groupValues[pctGroup].toIntOrNull()
            val fiber = Fiber.fromToken(match.groupValues[fiberGroup])
            if (pct != null && pct in 1..100 && fiber != null) {
                found.putIfAbsent(fiber, pct)
            }
        }
        return found
    }

    private fun capTo100Percent(sorted: List<FiberShare>): List<FiberShare> {
        if (sorted.sumOf { it.percent } <= 100) return sorted
        return sorted.fold(mutableListOf()) { acc, share ->
            if (acc.sumOf { it.percent } + share.percent <= 100) acc += share
            acc
        }
    }

    fun dominant(shares: List<FiberShare>): Fiber? = shares.maxByOrNull { it.percent }?.fiber
}
