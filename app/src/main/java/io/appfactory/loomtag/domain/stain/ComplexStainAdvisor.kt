package io.appfactory.loomtag.domain.stain

import androidx.annotation.StringRes
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.care.Fiber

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
        val combinedSteps = (trimSteps + rawSteps).distinct()

        val warnings = collectWarnings(query, protocols, effectiveFabric, forbidAlcohol)
        val totalWait = protocols.flatMap { it.steps }.sumOf { it.waitMinutes ?: 0 }.coerceAtLeast(MIN_WAIT_MINUTES)
        val headline = buildHeadline(orderedStains, query.primaryFabric, query.secondaryFiber)

        return ComplexStainAdvice(
            headline = headline,
            orderedSteps = combinedSteps,
            riskWarnings = warnings,
            recommendedWaitMinutes = totalWait,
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

    private fun collectSteps(protocols: List<StainProtocol>, forbidAlcohol: Boolean): List<String> {
        val steps = mutableListOf<String>()
        protocols.forEach { protocol ->
            protocol.steps.forEach { step ->
                val text =
                    if (forbidAlcohol && step.agent == CleaningAgent.RUBBING_ALCOHOL) {
                        "${step.title}: Skip rubbing alcohol (dissolves acetate) — dab cool water + mild dish soap."
                    } else {
                        "${step.title}: ${step.detail}"
                    }
                steps += text
            }
        }
        return steps
    }

    private fun buildTrimPrepSteps(trims: Set<TrimFlag>, effectiveFabric: FabricType): List<String> {
        val prep = mutableListOf<String>()
        if (TrimFlag.VINTAGE in trims) {
            prep += "Patch test inside an inconspicuous seam with cold water before applying any cleaner."
        }
        if (TrimFlag.BEADED_SEQUINED in trims) {
            prep += "Support fabric on a white towel and blot around beads/sequins — do not soak or twist."
        }
        if (TrimFlag.RAW_INDIGO in trims) {
            prep += "Dab gently without scrubbing so indigo dye does not leave a pale halo."
        }
        if (TrimFlag.METALLIC_TRIM in trims) {
            prep += "Shield metallic threads or hardware with a dry cloth; keep acids and oxidisers off metal."
        }
        if (effectiveFabric.isProtein && TrimFlag.ACETATE_LINING in trims) {
            prep += "Keep treatment strictly localized — do not immerse mixed protein/acetate layers."
        }
        return prep
    }

    private fun collectWarnings(
        query: ComplexStainQuery,
        protocols: List<StainProtocol>,
        effectiveFabric: FabricType,
        forbidAlcohol: Boolean,
    ): List<String> {
        val warnings = mutableListOf<String>()
        protocols.flatMap { it.neverDo }.forEach { warnings += it }
        if (forbidAlcohol) {
            warnings +=
                "ACETATE ALERT: Never apply rubbing alcohol, acetone, or nail polish remover — it melts acetate."
        }
        if (query.secondaryFiber?.isProtein == true && !query.primaryFabric.isProtein) {
            warnings +=
                "Protein blend (${query.secondaryFiber.label}): avoid enzyme detergents, chlorine, and hot water."
        }
        if (query.secondaryFiber?.shrinkRisk == true) {
            warnings += "Shrink-sensitive blend (${query.secondaryFiber.label}): keep water <= 30 °C and air dry flat."
        }
        if (TrimFlag.VINTAGE in query.trims) {
            warnings += "Vintage textile: avoid prolonged soaking; consider professional textile conservation."
        }
        if (TrimFlag.METALLIC_TRIM in query.trims) {
            warnings += "Metallic trim: avoid vinegar, lemon, and hydrogen peroxide near metallic threads."
        }
        if (TrimFlag.BEADED_SEQUINED in query.trims) {
            warnings += "Beads/sequins: avoid solvents and heat which dissolve adhesives or warp plastic sequins."
        }
        if (TrimFlag.RAW_INDIGO in query.trims) {
            warnings += "Raw indigo: expect dye bleed; do not spot-bleach or scrub vigorously."
        }
        if (protocols.any { it.seeProfessional } || (effectiveFabric == FabricType.SILK && query.trims.isNotEmpty())) {
            warnings += "High delicate risk — consult a dry cleaner before wet-treating stubborn dye or oil."
        }
        return warnings.distinct()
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
}
