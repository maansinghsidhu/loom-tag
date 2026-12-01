package io.appfactory.loomtag.domain.care

/**
 * Infers ISO care symbols and special warnings from OCR text printed on care labels
 * (e.g. "MACHINE WASH COLD GENTLE", "DO NOT TUMBLE DRY", "30°", "Dry clean only").
 * Pure Kotlin & offline — shared by FOSS (Tesseract) and Play (ML Kit) OCR engines.
 */
object CareTextDecoder {
    private data class Rule(val pattern: Regex, val category: CareCategory, val symbolId: String)

    private fun rx(vararg alternatives: String) = Regex(alternatives.joinToString("|"), RegexOption.IGNORE_CASE)

    private fun rule(category: CareCategory, symbolId: String, vararg alternatives: String) =
        Rule(rx(*alternatives), category, symbolId)

    // Ordered: prohibitions first so "do not tumble dry" never matches plain "tumble dry".
    private val rules =
        listOf(
            rule(
                CareCategory.WASH,
                "wash_no",
                """do\s*not\s*(?:machine\s*|hand\s*)?wash""",
                """don'?t\s*(?:machine\s*|hand\s*)?wash""",
                """nicht\s*waschen""",
                """ne\s*pas\s*laver""",
                """no\s*lavar""",
            ),
            rule(
                CareCategory.WASH,
                "wash_hand",
                """hand\s*wash""",
                """handw[aä]sche""",
                """lavage\s*[àa]\s*la\s*main""",
                """lavar\s*a\s*mano""",
            ),
            rule(
                CareCategory.BLEACH,
                "bleach_no",
                """do\s*not\s*bleach""",
                """\bno\s*bleach""",
                """nicht\s*bleichen""",
                """no\s*usar\s*lej[ií]a""",
            ),
            rule(CareCategory.BLEACH, "bleach_oxygen", """non[\s-]*chlorine\s*bleach""", """oxygen\s*bleach"""),
            rule(CareCategory.BLEACH, "bleach_any", """bleach\s*when\s*needed""", """any\s*bleach"""),
            rule(
                CareCategory.TUMBLE_DRY,
                "tumble_no",
                """do\s*not\s*tumble""",
                """\bno\s*tumble""",
                """nicht\s*im\s*trockner""",
                """ne\s*pas\s*s[ée]cher\s*en\s*tambour""",
                """no\s*usar\s*secadora""",
            ),
            rule(CareCategory.TUMBLE_DRY, "tumble_low", """tumble\s*dry\s*(low|delicate|gentle|cool)"""),
            rule(CareCategory.TUMBLE_DRY, "tumble_high", """tumble\s*dry"""),
            rule(
                CareCategory.NATURAL_DRY,
                "dry_flat",
                """dry\s*flat""",
                """lay\s*flat""",
                """liegend\s*trocknen""",
                """s[ée]cher\s*[àa]\s*plat""",
            ),
            rule(CareCategory.NATURAL_DRY, "dry_drip", """drip\s*dry"""),
            rule(
                CareCategory.NATURAL_DRY,
                "dry_shade",
                """dry\s*in\s*(the\s*)?shade""",
                """away\s*from\s*(direct\s*)?sun""",
            ),
            rule(CareCategory.NATURAL_DRY, "dry_line", """line\s*dry""", """hang\s*(to\s*)?dry"""),
            rule(
                CareCategory.IRON,
                "iron_no",
                """do\s*not\s*iron""",
                """\bno\s*iron""",
                """nicht\s*b[üu]geln""",
                """ne\s*pas\s*repasser""",
                """no\s*planchar""",
            ),
            rule(CareCategory.IRON, "iron_low", """iron\s*(on\s*)?(low|cool)""", """cool\s*iron"""),
            rule(CareCategory.IRON, "iron_medium", """iron\s*(on\s*)?(medium|warm)""", """warm\s*iron"""),
            rule(CareCategory.IRON, "iron_high", """iron\s*(on\s*)?(high|hot)""", """hot\s*iron"""),
            rule(
                CareCategory.DRY_CLEAN,
                "dryclean_no",
                """do\s*not\s*dry\s*clean""",
                """\bno\s*dry\s*clean""",
                """nicht\s*chemisch\s*reinigen""",
            ),
            rule(CareCategory.DRY_CLEAN, "wetclean_w", """wet\s*clean"""),
            rule(
                CareCategory.DRY_CLEAN,
                "dryclean_p",
                """dry\s*clean""",
                """chemisch\s*reinigen""",
                """nettoyage\s*[àa]\s*sec""",
            ),
        )

    private val warningPatterns =
        listOf(
            rx("""wash\s*(dark\s*colou?rs?\s*)?separately""") to "Wash separately — dye may bleed",
            rx("""wash\s*inside\s*out|turn\s*inside\s*out""") to "Wash inside out",
            rx("""colou?r\s*may\s*(run|bleed|transfer)|may\s*bleed""") to "Colour may run — wash with darks",
            rx("""wash\s*before\s*(first\s*)?wear""") to "Wash before first wear",
            rx("""reshape\s*(while|when)\s*damp""") to "Reshape while damp",
            rx("""do\s*not\s*wring""") to "Do not wring",
            rx("""do\s*not\s*soak""") to "Do not soak",
            rx("""remove\s*promptly""") to "Remove promptly after cycle",
            rx("""use\s*mild\s*detergent|wool\s*detergent""") to "Use mild / wool detergent",
            rx("""no\s*fabric\s*softener|do\s*not\s*use\s*softener""") to "No fabric softener",
            rx("""keep\s*away\s*from\s*fire|flammable""") to "Keep away from fire",
            rx("""wash\s*with\s*like\s*colou?rs""") to "Wash with like colours",
            rx("""dry\s*clean\s*only""") to "Dry clean only",
            rx("""(?<!pre[- ])(?<!not\s)may\s+shrink|shrinkage|\bshrinks?\b""") to
                "Shrinkage risk — follow temperature exactly",
        )

    private val tempRegex =
        Regex(
            """(?<!\d)(30|40|50|60|70|95)\s*(?:°(?!\s*f\b)|º(?!\s*f\b)|o\s*c|deg(?!\s*f\b)|\s*c\b)""",
            RegexOption.IGNORE_CASE,
        )
    private val fahrenheitTempRegex =
        Regex("""(?<!\d)(8[056]|10[045]|120|140|160|200)\s*(?:°|º|deg)?\s*f\b""", RegexOption.IGNORE_CASE)
    private val coldRegex = rx("""wash\s*cold|cold\s*wash|cold\s*water""")
    private val warmRegex = rx("""wash\s*warm|warm\s*water""")
    private val gentleRegex = rx("""gentle|delicate|permanent\s*press|synthetic""")
    private val woolRegex = rx("""wool\s*(cycle|programme|program)|very\s*gentle""")
    private val machineRegex =
        rx("""machine\s*wash""", """maschinenw[aä]sche""", """lavage\s*en\s*machine""", """lavar\s*a\s*m[aá]quina""")

    data class TextDecodeResult(
        val symbols: Map<CareCategory, String>,
        val warnings: List<String>,
        val detectedTempC: Int?,
    )

    fun decode(text: String): TextDecodeResult {
        if (text.isBlank()) return TextDecodeResult(emptyMap(), emptyList(), null)
        val normalized = text.replace(Regex("""\s+"""), " ")
        val symbols = linkedMapOf<CareCategory, String>()
        rules
            .filter { it.category !in symbols && it.pattern.containsMatchIn(normalized) }
            .forEach { symbols.putIfAbsent(it.category, it.symbolId) }
        val temp = detectWashTemp(normalized)
        if (CareCategory.WASH !in symbols) {
            inferWashSymbolIfMissing(normalized, temp)?.let { symbols[CareCategory.WASH] = it }
        }
        val warnings =
            warningPatterns
                .filter { (pattern, _) ->
                    pattern.containsMatchIn(normalized) &&
                        !(pattern.pattern.contains("shrink") && nonShrinkRegex.containsMatchIn(normalized))
                }
                .map { it.second }
                .distinct()
        return TextDecodeResult(symbols, warnings, temp)
    }

    private val nonShrinkRegex = rx("""pre[-\s]*shrunk|does\s*not\s*shrink|won'?t\s*shrink|shrink[-\s]*resistant""")

    private fun inferWashSymbolIfMissing(normalized: String, temp: Int?): String? {
        if (temp == null && !machineRegex.containsMatchIn(normalized)) return null
        val agitation =
            when {
                woolRegex.containsMatchIn(normalized) -> Agitation.DELICATE
                gentleRegex.containsMatchIn(normalized) -> Agitation.PERMANENT_PRESS
                else -> Agitation.NORMAL
            }
        val cappedTemp =
            if (agitation == Agitation.DELICATE) (temp ?: 30).coerceAtMost(40) else temp ?: 40
        return CareSymbolCatalog.washFor(cappedTemp, agitation)?.id
    }

    fun detectWashTemp(text: String): Int? =
        tempRegex.find(text)?.groupValues?.get(1)?.toInt()
            ?: fahrenheitTempRegex.find(text)?.let { match ->
                when (match.groupValues[1].toIntOrNull()) {
                    in 80..90 -> 30
                    in 100..110 -> 40
                    120 -> 50
                    140 -> 60
                    160 -> 70
                    200 -> 95
                    else -> null
                }
            }
            ?: when {
                coldRegex.containsMatchIn(text) -> 30
                warmRegex.containsMatchIn(text) -> 40
                else -> null
            }
}
