package io.appfactory.loomtag.domain.care

/** Laundering reference entry for one textile fibre family. */
data class FabricGuideEntry(
    val fiber: Fiber,
    val maxTempC: Int,
    val cycleAdvice: String,
    val detergentRule: String,
    val dryIronAdvice: String,
)

/** Offline glossary lookup for ISO 3758 care symbols and fibre care guides. */
object CareGlossaryCatalog {
    val fabricGuides: List<FabricGuideEntry> =
        listOf(
            FabricGuideEntry(
                fiber = Fiber.COTTON,
                maxTempC = 60,
                cycleAdvice = "Normal 40–60 °C wash (95 °C for plain whites; 30 °C for darks or denim).",
                detergentRule = "Standard bio/enzyme detergent; oxygen bleach safe for whites and colourfast items.",
                dryIronAdvice = "Line dry or low-to-normal tumble dry; iron damp on high (up to 200 °C).",
            ),
            FabricGuideEntry(
                fiber = Fiber.LINEN,
                maxTempC = 60,
                cycleAdvice = "Gentle 40 °C wash (up to 60 °C for undyed); avoid overloading to limit creasing.",
                detergentRule = "Mild liquid detergent; avoid chlorine bleach which weakens flax fibres.",
                dryIronAdvice = "Line or flat dry in shade; iron damp at high heat (200 °C) with steam.",
            ),
            FabricGuideEntry(
                fiber = Fiber.VISCOSE,
                maxTempC = 30,
                cycleAdvice = "Gentle 30 °C cycle with low spin; cellulose fibres lose strength when soaked.",
                detergentRule = "Mild liquid detergent; no chlorine bleach and skip heavy agitation.",
                dryIronAdvice =
                "Do not tumble dry; reshape damp and dry flat or on a wide hanger; warm iron inside out.",
            ),
            FabricGuideEntry(
                fiber = Fiber.WOOL,
                maxTempC = 30,
                cycleAdvice = "Cold 30 °C wool/very-gentle cycle or hand wash; rapid temp changes cause felting.",
                detergentRule = "pH-neutral wool detergent only — never enzyme (bio) detergent or bleach.",
                dryIronAdvice = "Roll in a towel to press water out, dry flat; steam lightly or press with damp cloth.",
            ),
            FabricGuideEntry(
                fiber = Fiber.CASHMERE,
                maxTempC = 30,
                cycleAdvice = "Hand wash cool (max 30 °C) or certified wool programme with zero wringing.",
                detergentRule = "pH-neutral cashmere/wool wash only; zero enzymes, brighteners, or fabric softener.",
                dryIronAdvice = "Press gently in a towel and dry flat away from radiators; never hang wet.",
            ),
            FabricGuideEntry(
                fiber = Fiber.SILK,
                maxTempC = 30,
                cycleAdvice = "Cool hand wash (max 30 °C) or mesh-bag delicate cycle; soak no longer than 5 minutes.",
                detergentRule = "pH-neutral silk shampoo; never enzyme detergent, vinegar soaks, or bleach.",
                dryIronAdvice =
                "Dry flat in shade out of direct sun; iron dry or barely damp on low/medium inside out.",
            ),
            FabricGuideEntry(
                fiber = Fiber.POLYESTER,
                maxTempC = 40,
                cycleAdvice = "Permanent press / synthetics 30–40 °C; remove promptly to avoid set-in creases.",
                detergentRule = "Standard liquid detergent; skip fabric softener on technical or athletic knits.",
                dryIronAdvice = "Low-heat tumble or line dry; medium/low iron (max 150 °C) if needed.",
            ),
            FabricGuideEntry(
                fiber = Fiber.POLYAMIDE,
                maxTempC = 40,
                cycleAdvice = "Gentle 30–40 °C wash; wash inside a mesh bag if snagging is a risk.",
                detergentRule = "Mild liquid detergent; avoid chlorine bleach which yellows nylon.",
                dryIronAdvice = "Air dry or low tumble dry only; cool iron (max 110 °C) without steam.",
            ),
            FabricGuideEntry(
                fiber = Fiber.ELASTANE,
                maxTempC = 30,
                cycleAdvice = "Cold 30 °C gentle wash; high heat permanently breaks elastic recovery.",
                detergentRule = "Mild detergent; strictly avoid chlorine bleach and fabric softeners.",
                dryIronAdvice = "Air dry in shade; never tumble dry hot and do not iron stretch zones.",
            ),
            FabricGuideEntry(
                fiber = Fiber.ACRYLIC,
                maxTempC = 40,
                cycleAdvice = "Gentle 30–40 °C wash inside out to reduce pilling; short low-speed spin.",
                detergentRule = "Mild detergent; oxygen bleach only if label permits.",
                dryIronAdvice = "Dry flat or low tumble; never high heat — acrylic softens and glazes easily.",
            ),
            FabricGuideEntry(
                fiber = Fiber.ACETATE,
                maxTempC = 30,
                cycleAdvice = "Dry clean (F/P) preferred, or cool hand wash without twisting when label allows.",
                detergentRule = "Mild neutral wash only; strictly avoid acetone, alcohol, and strong alkalis.",
                dryIronAdvice = "Never tumble dry; dry flat in shade and press on low (110 °C) using a press cloth.",
            ),
        )

    fun searchSymbols(query: String, category: CareCategory?): List<CareSymbol> {
        val cleanQuery = query.trim().lowercase()
        return CareSymbolCatalog.all.filter { symbol ->
            val matchesCategory = category == null || symbol.category == category
            val matchesText =
                cleanQuery.isEmpty() ||
                    symbol.title.lowercase().contains(cleanQuery) ||
                    symbol.description.lowercase().contains(cleanQuery) ||
                    symbol.asciiCode.lowercase().contains(cleanQuery) ||
                    symbol.category.label.lowercase().contains(cleanQuery)
            matchesCategory && matchesText
        }
    }

    fun searchFabrics(query: String): List<FabricGuideEntry> {
        val cleanQuery = query.trim().lowercase()
        if (cleanQuery.isEmpty()) return fabricGuides
        return fabricGuides.filter { entry ->
            entry.fiber.label.lowercase().contains(cleanQuery) ||
                entry.fiber.synonyms.any { it.contains(cleanQuery) } ||
                entry.cycleAdvice.lowercase().contains(cleanQuery) ||
                entry.detergentRule.lowercase().contains(cleanQuery) ||
                entry.dryIronAdvice.lowercase().contains(cleanQuery)
        }
    }
}
