package io.appfactory.loomtag.domain.care

import androidx.annotation.StringRes
import io.appfactory.loomtag.R
import io.appfactory.loomtag.ui.components.LocalizedText

/** Garment entry fed into the laundry load compatibility analyzer. */
data class LoadGarmentInput(val id: Long, val name: String, val tag: CareTag)

enum class LoadConflictSeverity {
    SAFE,
    CAUTION,
    CONFLICT,
}

data class LoadConflictAlert(
    val severity: LoadConflictSeverity,
    val title: String,
    val detail: String,
    val affectedGarments: List<String>,
    val titleText: LocalizedText? = null,
    val detailText: LocalizedText? = null,
)

data class SubLoadGroup(
    val label: String,
    val recommendedCycle: String,
    val garmentNames: List<String>,
    val labelText: LocalizedText? = null,
    val recommendedCycleText: LocalizedText? = null,
)

data class LoadCompatibilityReport(
    val isCompatible: Boolean,
    val safeMaxTempC: Int?,
    val safestAgitation: Agitation?,
    val allowTumbleDry: Boolean,
    val allowBleach: Boolean,
    val alerts: List<LoadConflictAlert>,
    val recommendedSubLoads: List<SubLoadGroup>,
    val summaryLine: String,
    val summaryText: LocalizedText? = null,
)

private enum class SubLoadBucket(
    val label: String,
    val recommendedCycle: String,
    @StringRes val labelRes: Int,
    @StringRes val cycleRes: Int,
) {
    HAND_OR_DRY(
        "Hand Wash / Dry Clean Only",
        "Hand wash cold or professional clean",
        R.string.load_bucket_hand_dry_label,
        R.string.load_bucket_hand_dry_cycle,
    ),
    BLEED(
        "Separate Wash (Dye Bleed Risk)",
        "Cold 30 °C wash alone inside out",
        R.string.load_bucket_bleed_label,
        R.string.load_bucket_bleed_cycle,
    ),
    COLD_DELICATES(
        "Cold Wool & Delicates",
        "30 °C very gentle / wool cycle",
        R.string.load_bucket_delicates_label,
        R.string.load_bucket_delicates_cycle,
    ),
    EVERYDAY(
        "Everyday 30-40°C",
        "40 °C normal or gentle cycle",
        R.string.load_bucket_everyday_label,
        R.string.load_bucket_everyday_cycle,
    ),
    HOT_COTTONS(
        "Hot Cottons 60°C+",
        "60 °C normal cotton cycle",
        R.string.load_bucket_hot_label,
        R.string.load_bucket_hot_cycle,
    ),
}

private val LoadGarmentInput.isDoNotWash: Boolean
    get() = tag.symbol(CareCategory.WASH)?.id == "wash_no"

private val LoadGarmentInput.forbidsTumbleDry: Boolean
    get() = tag.symbol(CareCategory.TUMBLE_DRY)?.id == "tumble_no"

private val LoadGarmentInput.forbidsBleach: Boolean
    get() = tag.symbol(CareCategory.BLEACH)?.id == "bleach_no"

private val LoadGarmentInput.hasProteinFiber: Boolean
    get() = tag.fibers.any { it.fiber.isProtein }

private val LoadGarmentInput.hasBleedWarning: Boolean
    get() = tag.warnings.any { warning ->
        val lower = warning.lowercase()
        lower.contains("wash separately") || lower.contains("bleed")
    }

private val LoadGarmentInput.effectiveWashTemp: Int?
    get() = tag.symbol(CareCategory.WASH)?.maxTempC ?: if (hasProteinFiber) 30 else null

/**
 * Checks whether a basket of garments can safely share one wash & dry cycle,
 * flags incompatibilities, and groups items into safe plain-English sub-loads.
 */
object LoadCompatibilityEngine {
    private const val MAX_SAFE_TEMP_SPREAD_C = 15
    private const val HOT_COTTON_TEMP_C = 50
    private const val COLD_DELICATE_MAX_C = 30

    fun analyze(items: List<LoadGarmentInput>): LoadCompatibilityReport {
        if (items.isEmpty()) {
            return LoadCompatibilityReport(
                isCompatible = true,
                safeMaxTempC = null,
                safestAgitation = null,
                allowTumbleDry = false,
                allowBleach = false,
                alerts = emptyList(),
                recommendedSubLoads = emptyList(),
                summaryLine = "Select garments to check load compatibility.",
                summaryText = LocalizedText(R.string.load_empty_summary),
            )
        }
        val washable = items.filterNot { it.isDoNotWash }
        val safeMaxTemp = washable.mapNotNull { it.effectiveWashTemp }.minOrNull()
        val safestAgitation = computeSafestAgitation(washable)
        val alerts =
            listOfNotNull(
                checkWashNoConflict(items),
                checkTempAndProteinConflict(washable),
                checkTumbleConflict(items),
                checkBleachConflict(items),
                checkBleedConflict(items),
            ).ifEmpty {
                val tempLabel = safeMaxTemp?.let { "$it °C" } ?: "cold"
                val cycleLabel = safestAgitation?.label ?: "gentle cycle"
                val tempArg: Any =
                    safeMaxTemp?.let { LocalizedText(R.string.stain_glossary_temp_c_format, listOf(it)) }
                        ?: LocalizedText(R.string.load_safe_cold)
                val cycleArg: Any =
                    safestAgitation?.let { LocalizedText(it.labelRes) }
                        ?: LocalizedText(R.string.load_safe_gentle_cycle)
                listOf(
                    LoadConflictAlert(
                        severity = LoadConflictSeverity.SAFE,
                        title = "Load is compatible",
                        detail = "Wash together at max $tempLabel on $cycleLabel.",
                        affectedGarments = items.map { it.name },
                        titleText = LocalizedText(R.string.load_safe_title),
                        detailText = LocalizedText(R.string.load_safe_detail, listOf(tempArg, cycleArg)),
                    ),
                )
            }
        val conflicts = alerts.count { it.severity == LoadConflictSeverity.CONFLICT }
        val subLoads = buildSubLoads(items)
        val isCompatible = conflicts == 0
        return LoadCompatibilityReport(
            isCompatible = isCompatible,
            safeMaxTempC = safeMaxTemp,
            safestAgitation = safestAgitation,
            allowTumbleDry = items.none { it.forbidsTumbleDry || it.isDoNotWash },
            allowBleach = items.none { it.forbidsBleach || it.isDoNotWash },
            alerts = alerts,
            recommendedSubLoads = subLoads,
            summaryLine = buildSummaryLine(isCompatible, conflicts, safeMaxTemp, safestAgitation, subLoads.size),
            summaryText = buildSummaryText(isCompatible, conflicts, safeMaxTemp, safestAgitation, subLoads.size),
        )
    }

    private fun checkWashNoConflict(items: List<LoadGarmentInput>): LoadConflictAlert? {
        val doNotWash = items.filter { it.isDoNotWash }
        val washable = items.filterNot { it.isDoNotWash }
        return when {
            doNotWash.isNotEmpty() && washable.isNotEmpty() ->
                LoadConflictAlert(
                    severity = LoadConflictSeverity.CONFLICT,
                    title = "Dry-clean / Do Not Wash mixed with water wash",
                    detail = "Remove non-washable items before running a water cycle.",
                    affectedGarments = doNotWash.map { it.name },
                    titleText = LocalizedText(R.string.load_conflict_wash_no_title),
                    detailText = LocalizedText(R.string.load_conflict_wash_no_detail),
                )
            doNotWash.isNotEmpty() ->
                LoadConflictAlert(
                    severity = LoadConflictSeverity.CAUTION,
                    title = "Not water-washable",
                    detail = "All selected items require professional cleaning or spot care only.",
                    affectedGarments = doNotWash.map { it.name },
                    titleText = LocalizedText(R.string.load_caution_not_washable_title),
                    detailText = LocalizedText(R.string.load_caution_not_washable_detail),
                )
            else -> null
        }
    }

    private fun checkTempAndProteinConflict(washable: List<LoadGarmentInput>): LoadConflictAlert? {
        val temps = washable.mapNotNull { it.effectiveWashTemp }
        val spread = if (temps.size >= 2) temps.max() - temps.min() else 0
        val proteinItems = washable.filter { it.hasProteinFiber }
        val hotItems = washable.filter { (it.effectiveWashTemp ?: 0) >= HOT_COTTON_TEMP_C }
        return when {
            proteinItems.isNotEmpty() && hotItems.isNotEmpty() ->
                LoadConflictAlert(
                    severity = LoadConflictSeverity.CONFLICT,
                    title = "Wool / silk mixed with hot 50 °C+ wash",
                    detail = "Hot water felts and shrinks protein fibres; split delicates into a cold load.",
                    affectedGarments = (proteinItems + hotItems).map { it.name }.distinct(),
                    titleText = LocalizedText(R.string.load_conflict_protein_hot_title),
                    detailText = LocalizedText(R.string.load_conflict_protein_hot_detail),
                )
            spread > MAX_SAFE_TEMP_SPREAD_C ->
                LoadConflictAlert(
                    severity = LoadConflictSeverity.CONFLICT,
                    title = "Wide temperature spread ($spread °C)",
                    detail = "Mixing cold delicates with hot cottons risks shrinkage or under-washing.",
                    affectedGarments = washable.map { it.name },
                    titleText = LocalizedText(R.string.load_conflict_temp_spread_title, listOf(spread)),
                    detailText = LocalizedText(R.string.load_conflict_temp_spread_detail),
                )
            else -> null
        }
    }

    private fun checkTumbleConflict(items: List<LoadGarmentInput>): LoadConflictAlert? {
        val noTumble = items.filter { it.forbidsTumbleDry }
        val tumbleAllowed =
            items.filter {
                val id = it.tag.symbol(CareCategory.TUMBLE_DRY)?.id
                id == "tumble_high" || id == "tumble_low"
            }
        return if (noTumble.isNotEmpty() && tumbleAllowed.isNotEmpty()) {
            LoadConflictAlert(
                severity = LoadConflictSeverity.CAUTION,
                title = "Mixed tumble-dry rules",
                detail = "Air dry or pull out Do Not Tumble Dry items before machine drying.",
                affectedGarments = noTumble.map { it.name },
                titleText = LocalizedText(R.string.load_caution_tumble_title),
                detailText = LocalizedText(R.string.load_caution_tumble_detail),
            )
        } else {
            null
        }
    }

    private fun checkBleachConflict(items: List<LoadGarmentInput>): LoadConflictAlert? {
        val noBleach = items.filter { it.forbidsBleach }
        val bleachAny = items.filter { it.tag.symbol(CareCategory.BLEACH)?.id == "bleach_any" }
        return if (noBleach.isNotEmpty() && bleachAny.isNotEmpty()) {
            LoadConflictAlert(
                severity = LoadConflictSeverity.CAUTION,
                title = "Bleach rule mismatch",
                detail = "Skip chlorine and oxygen bleach — some garments strictly prohibit bleaching.",
                affectedGarments = noBleach.map { it.name },
                titleText = LocalizedText(R.string.load_caution_bleach_title),
                detailText = LocalizedText(R.string.load_caution_bleach_detail),
            )
        } else {
            null
        }
    }

    private fun checkBleedConflict(items: List<LoadGarmentInput>): LoadConflictAlert? {
        val bleedItems = items.filter { it.hasBleedWarning }
        if (bleedItems.isEmpty() || items.size <= 1) return null
        return LoadConflictAlert(
            severity = LoadConflictSeverity.CONFLICT,
            title = "Colour bleed / wash separately warning",
            detail = "Dyes may transfer onto other garments; wash bleeding items on their own.",
            affectedGarments = bleedItems.map { it.name },
            titleText = LocalizedText(R.string.load_conflict_bleed_title),
            detailText = LocalizedText(R.string.load_conflict_bleed_detail),
        )
    }

    private fun buildSubLoads(items: List<LoadGarmentInput>): List<SubLoadGroup> {
        val grouped = items.groupBy { bucketFor(it, hasMultipleItems = items.size > 1) }
        return SubLoadBucket.entries.mapNotNull { bucket ->
            grouped[bucket]?.let { entries ->
                SubLoadGroup(
                    label = bucket.label,
                    recommendedCycle = bucket.recommendedCycle,
                    garmentNames = entries.map { it.name },
                    labelText = LocalizedText(bucket.labelRes),
                    recommendedCycleText = LocalizedText(bucket.cycleRes),
                )
            }
        }
    }

    private fun bucketFor(item: LoadGarmentInput, hasMultipleItems: Boolean): SubLoadBucket {
        val wash = item.tag.symbol(CareCategory.WASH)
        val temp = item.effectiveWashTemp ?: 40
        val isDelicate = item.hasProteinFiber || wash?.agitation == Agitation.DELICATE
        return when {
            item.isDoNotWash || wash?.id == "wash_hand" -> SubLoadBucket.HAND_OR_DRY
            item.hasBleedWarning && hasMultipleItems -> SubLoadBucket.BLEED
            isDelicate || temp <= COLD_DELICATE_MAX_C -> SubLoadBucket.COLD_DELICATES
            temp >= HOT_COTTON_TEMP_C -> SubLoadBucket.HOT_COTTONS
            else -> SubLoadBucket.EVERYDAY
        }
    }

    private fun computeSafestAgitation(washable: List<LoadGarmentInput>): Agitation? {
        val candidates =
            washable.mapNotNull { item ->
                item.tag.symbol(CareCategory.WASH)?.agitation
                    ?: if (item.hasProteinFiber) Agitation.DELICATE else null
            }
        return candidates.maxByOrNull { it.bars }
    }

    private fun buildSummaryLine(
        isCompatible: Boolean,
        conflicts: Int,
        safeMaxTemp: Int?,
        safestAgitation: Agitation?,
        subLoadCount: Int,
    ): String = if (isCompatible) {
        val tempText = safeMaxTemp?.let { "$it °C" } ?: "careful cold"
        val agitationText = safestAgitation?.label ?: "spot / dry care"
        "Safe together at max $tempText ($agitationText)."
    } else {
        "$conflicts conflict(s) found — split into $subLoadCount sub-load(s)."
    }

    private fun buildSummaryText(
        isCompatible: Boolean,
        conflicts: Int,
        safeMaxTemp: Int?,
        safestAgitation: Agitation?,
        subLoadCount: Int,
    ): LocalizedText = if (isCompatible) {
        val tempArg =
            safeMaxTemp?.let { LocalizedText(R.string.stain_glossary_temp_c_format, listOf(it)) }
                ?: LocalizedText(R.string.load_safe_cold)
        val agitationArg =
            safestAgitation?.let { LocalizedText(it.labelRes) }
                ?: LocalizedText(R.string.load_safe_spot_care)
        LocalizedText(R.string.load_summary_safe, listOf(tempArg, agitationArg))
    } else {
        LocalizedText(R.string.load_summary_conflict, listOf(conflicts, subLoadCount))
    }
}
