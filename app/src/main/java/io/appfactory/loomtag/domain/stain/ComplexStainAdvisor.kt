package io.appfactory.loomtag.domain.stain

import androidx.annotation.StringRes
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.ui.components.LocalizedText

enum class TrimFlag(val label: String) {
    VINTAGE("Vintage / fragile"),
    METALLIC_TRIM("Metallic trim / hardware"),
    ACETATE_LINING("Acetate lining"),
    BEADED_SEQUINED("Beaded / sequined"),
    RAW_INDIGO("Raw indigo denim"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                VINTAGE -> R.string.trim_vintage
                METALLIC_TRIM -> R.string.trim_metallic
                ACETATE_LINING -> R.string.trim_acetate
                BEADED_SEQUINED -> R.string.trim_beaded
                RAW_INDIGO -> R.string.trim_raw_indigo
            }
}

data class ComplexStainQuery(
    val primaryStain: StainType,
    val secondaryStain: StainType?,
    val primaryFabric: FabricType,
    val secondaryFiber: Fiber?,
    val trims: Set<TrimFlag>,
    val notes: String = "",
)

data class ComplexStainAdvice(
    val headline: String,
    val orderedSteps: List<String>,
    val riskWarnings: List<String>,
    val recommendedWaitMinutes: Int,
    val headlineText: LocalizedText? = null,
    val orderedStepTexts: List<LocalizedText> = emptyList(),
    val riskWarningTexts: List<LocalizedText> = emptyList(),
)

/**
 * Pure-Kotlin offline advisor for layered stains, blended fibres, and delicate trims.
 * Orders mixed stains by [StainClass.priority] and shields protein/acetate/vintage textiles.
 */
object ComplexStainAdvisor {
    private const val MIN_WAIT_MINUTES = 5

    fun advise(query: ComplexStainQuery): ComplexStainAdvice {
        val effectiveFabric = resolveEffectiveFabric(query.primaryFabric, query.secondaryFiber)
        val orderedStains = orderStains(query.primaryStain, query.secondaryStain)
        val protocols = orderedStains.map { StainTriageEngine.triage(it, effectiveFabric) }

        val forbidAlcohol = hasAcetateRisk(query)
        val rawSteps = collectSteps(protocols, forbidAlcohol)
        val trimSteps = buildTrimPrepSteps(query.trims, effectiveFabric)
        val combinedPaired = (trimSteps + rawSteps).distinctBy { it.first }

        val warningsPaired = collectWarnings(query, protocols, effectiveFabric, forbidAlcohol).distinctBy { it.first }
        val totalWait = protocols.flatMap { it.steps }.sumOf { it.waitMinutes ?: 0 }.coerceAtLeast(MIN_WAIT_MINUTES)

        return ComplexStainAdvice(
            headline = buildHeadline(orderedStains, query.primaryFabric, query.secondaryFiber),
            orderedSteps = combinedPaired.map { it.first },
            riskWarnings = warningsPaired.map { it.first },
            recommendedWaitMinutes = totalWait,
            headlineText = buildHeadlineText(orderedStains, query.primaryFabric, query.secondaryFiber),
            orderedStepTexts = combinedPaired.map { it.second },
            riskWarningTexts = warningsPaired.map { it.second },
        )
    }

    fun buildByokPrompt(query: ComplexStainQuery): String {
        val secondaryStainText = query.secondaryStain?.label ?: "None"
        val secondaryFiberText = query.secondaryFiber?.label ?: "None"
        val trimText =
            if (query.trims.isEmpty()) {
                "None"
            } else {
                query.trims.joinToString(", ") { it.label }
            }
        val notesText = query.notes.trim().ifEmpty { "None" }
        return buildString {
            appendLine("You are a textile conservation & stain chemistry specialist.")
            appendLine("Provide safe, step-by-step cold/mild stain removal instructions and hard warnings.")
            appendLine("- Primary stain: ${query.primaryStain.label} (${query.primaryStain.stainClass.label})")
            appendLine("- Secondary stain: $secondaryStainText")
            appendLine("- Primary fabric: ${query.primaryFabric.label} (max ${query.primaryFabric.maxWaterC} °C)")
            appendLine("- Secondary fibre: $secondaryFiberText")
            appendLine("- Trims / construction risks: $trimText")
            append("- User notes: $notesText")
        }
    }

    private fun resolveEffectiveFabric(primary: FabricType, secondaryFiber: Fiber?): FabricType = when {
        primary.isProtein -> primary
        secondaryFiber == Fiber.SILK -> FabricType.SILK
        secondaryFiber?.isProtein == true -> FabricType.WOOL
        primary == FabricType.COTTON && secondaryFiber == Fiber.VISCOSE -> FabricType.VISCOSE
        primary == FabricType.COTTON && secondaryFiber?.heatSensitive == true -> FabricType.SYNTHETIC
        else -> primary
    }

    private fun orderStains(primary: StainType, secondary: StainType?): List<StainType> {
        val distinct = listOfNotNull(primary, secondary).distinct()
        return distinct.sortedBy { it.stainClass.priority }
    }

    private fun collectSteps(
        protocols: List<StainProtocol>,
        forbidAlcohol: Boolean,
    ): List<Pair<String, LocalizedText>> {
        val steps = mutableListOf<Pair<String, LocalizedText>>()
        protocols.forEach { protocol ->
            protocol.steps.forEach { step ->
                val titleArg: Any = step.titleText ?: step.title
                val detailArg: Any = step.detailText ?: step.detail
                val pair =
                    if (forbidAlcohol && step.agent == CleaningAgent.RUBBING_ALCOHOL) {
                        "${step.title}: Skip rubbing alcohol (dissolves acetate) — dab cool water + mild dish soap." to
                            LocalizedText(R.string.complex_step_skip_alcohol, listOf(titleArg))
                    } else {
                        "${step.title}: ${step.detail}" to
                            LocalizedText(R.string.complex_step_format, listOf(titleArg, detailArg))
                    }
                steps += pair
            }
        }
        return steps
    }

    private fun buildTrimPrepSteps(
        trims: Set<TrimFlag>,
        effectiveFabric: FabricType,
    ): List<Pair<String, LocalizedText>> {
        val prep = mutableListOf<Pair<String, LocalizedText>>()
        if (TrimFlag.VINTAGE in trims) {
            prep +=
                Pair(
                    "Patch test inside an inconspicuous seam with cold water before applying any cleaner.",
                    LocalizedText(R.string.complex_prep_vintage),
                )
        }
        if (TrimFlag.BEADED_SEQUINED in trims) {
            prep +=
                Pair(
                    "Support fabric on a white towel and blot around beads/sequins — do not soak or twist.",
                    LocalizedText(R.string.complex_prep_beaded),
                )
        }
        if (TrimFlag.RAW_INDIGO in trims) {
            prep +=
                Pair(
                    "Dab gently without scrubbing so indigo dye does not leave a pale halo.",
                    LocalizedText(R.string.complex_prep_indigo),
                )
        }
        if (TrimFlag.METALLIC_TRIM in trims) {
            prep +=
                Pair(
                    "Shield metallic threads or hardware with a dry cloth; keep acids and oxidisers off metal.",
                    LocalizedText(R.string.complex_prep_metallic),
                )
        }
        if (effectiveFabric.isProtein && TrimFlag.ACETATE_LINING in trims) {
            prep +=
                Pair(
                    "Keep treatment strictly localized — do not immerse mixed protein/acetate layers.",
                    LocalizedText(R.string.complex_prep_protein_acetate),
                )
        }
        return prep
    }

    private fun collectWarnings(
        query: ComplexStainQuery,
        protocols: List<StainProtocol>,
        effectiveFabric: FabricType,
        forbidAlcohol: Boolean,
    ): List<Pair<String, LocalizedText>> {
        val warnings = mutableListOf<Pair<String, LocalizedText>>()
        protocols.forEach { protocol ->
            protocol.neverDo.forEachIndexed { idx, plain ->
                val loc =
                    protocol.neverDoTexts.getOrNull(idx)
                        ?: LocalizedText(R.string.complex_raw_fallback, listOf(plain))
                warnings += plain to loc
            }
        }
        if (forbidAlcohol) {
            warnings +=
                Pair(
                    "ACETATE ALERT: Never apply rubbing alcohol, acetone, or nail polish remover — it melts acetate.",
                    LocalizedText(R.string.complex_warn_acetate),
                )
        }
        if (query.secondaryFiber?.isProtein == true && !query.primaryFabric.isProtein) {
            warnings +=
                Pair(
                    "Protein blend (${query.secondaryFiber.label}): avoid enzyme detergents, chlorine, and hot water.",
                    LocalizedText(
                        R.string.complex_warn_protein_blend,
                        listOf(LocalizedText(query.secondaryFiber.labelRes)),
                    ),
                )
        }
        if (query.secondaryFiber?.shrinkRisk == true) {
            warnings +=
                Pair(
                    "Shrink-sensitive blend (${query.secondaryFiber.label}): keep water <= 30 °C and air dry flat.",
                    LocalizedText(
                        R.string.complex_warn_shrink_blend,
                        listOf(LocalizedText(query.secondaryFiber.labelRes)),
                    ),
                )
        }
        addTrimAndProfessionalWarnings(query, protocols, effectiveFabric, warnings)
        return warnings
    }
}

private fun addTrimAndProfessionalWarnings(
    query: ComplexStainQuery,
    protocols: List<StainProtocol>,
    effectiveFabric: FabricType,
    warnings: MutableList<Pair<String, LocalizedText>>,
) {
    if (TrimFlag.VINTAGE in query.trims) {
        warnings +=
            Pair(
                "Vintage textile: avoid prolonged soaking; consider professional textile conservation.",
                LocalizedText(R.string.complex_warn_vintage),
            )
    }
    if (TrimFlag.METALLIC_TRIM in query.trims) {
        warnings +=
            Pair(
                "Metallic trim: avoid vinegar, lemon, and hydrogen peroxide near metallic threads.",
                LocalizedText(R.string.complex_warn_metallic),
            )
    }
    if (TrimFlag.BEADED_SEQUINED in query.trims) {
        warnings +=
            Pair(
                "Beads/sequins: avoid solvents and heat which dissolve adhesives or warp plastic sequins.",
                LocalizedText(R.string.complex_warn_beaded),
            )
    }
    if (TrimFlag.RAW_INDIGO in query.trims) {
        warnings +=
            Pair(
                "Raw indigo: expect dye bleed; do not spot-bleach or scrub vigorously.",
                LocalizedText(R.string.complex_warn_indigo),
            )
    }
    if (protocols.any { it.seeProfessional } || (effectiveFabric == FabricType.SILK && query.trims.isNotEmpty())) {
        warnings +=
            Pair(
                "High delicate risk — consult a dry cleaner before wet-treating stubborn dye or oil.",
                LocalizedText(R.string.complex_warn_high_delicate),
            )
    }
}

private fun hasAcetateRisk(query: ComplexStainQuery): Boolean =
    TrimFlag.ACETATE_LINING in query.trims || query.secondaryFiber == Fiber.ACETATE

private fun buildHeadline(
    orderedStains: List<StainType>,
    primaryFabric: FabricType,
    secondaryFiber: Fiber?,
): String {
    val stainTitle = orderedStains.joinToString(" -> ") { it.label }
    val blendSuffix = secondaryFiber?.let { " + ${it.label}" } ?: ""
    return "$stainTitle on ${primaryFabric.label}$blendSuffix"
}

private fun buildHeadlineText(
    orderedStains: List<StainType>,
    primaryFabric: FabricType,
    secondaryFiber: Fiber?,
): LocalizedText {
    val fabricArg = LocalizedText(primaryFabric.labelRes)
    return when {
        orderedStains.size >= 2 && secondaryFiber != null ->
            LocalizedText(
                R.string.complex_headline_2_stains_blend,
                listOf(
                    LocalizedText(orderedStains[0].labelRes),
                    LocalizedText(orderedStains[1].labelRes),
                    fabricArg,
                    LocalizedText(secondaryFiber.labelRes),
                ),
            )
        orderedStains.size >= 2 ->
            LocalizedText(
                R.string.complex_headline_2_stains,
                listOf(
                    LocalizedText(orderedStains[0].labelRes),
                    LocalizedText(orderedStains[1].labelRes),
                    fabricArg,
                ),
            )
        secondaryFiber != null ->
            LocalizedText(
                R.string.complex_headline_1_stain_blend,
                listOf(
                    LocalizedText(orderedStains[0].labelRes),
                    fabricArg,
                    LocalizedText(secondaryFiber.labelRes),
                ),
            )
        else ->
            LocalizedText(
                R.string.complex_headline_1_stain,
                listOf(LocalizedText(orderedStains[0].labelRes), fabricArg),
            )
    }
}
