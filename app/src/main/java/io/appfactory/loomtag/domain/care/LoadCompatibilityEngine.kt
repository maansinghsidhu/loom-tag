package io.appfactory.loomtag.domain.care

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
)

data class SubLoadGroup(val label: String, val recommendedCycle: String, val garmentNames: List<String>)

data class LoadCompatibilityReport(
    val isCompatible: Boolean,
    val safeMaxTempC: Int?,
    val safestAgitation: Agitation?,
    val allowTumbleDry: Boolean,
    val allowBleach: Boolean,
    val alerts: List<LoadConflictAlert>,
    val recommendedSubLoads: List<SubLoadGroup>,
    val summaryLine: String,
)

private enum class SubLoadBucket(val label: String, val recommendedCycle: String) {
    HAND_OR_DRY("Hand Wash / Dry Clean Only", "Hand wash cold or professional clean"),
    BLEED("Separate Wash (Dye Bleed Risk)", "Cold 30 °C wash alone inside out"),
    COLD_DELICATES("Cold Wool & Delicates", "30 °C very gentle / wool cycle"),
    EVERYDAY("Everyday 30-40°C", "40 °C normal or gentle cycle"),
    HOT_COTTONS("Hot Cottons 60°C+", "60 °C normal cotton cycle"),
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
                listOf(
                    LoadConflictAlert(
                        severity = LoadConflictSeverity.SAFE,
                        title = "Load is compatible",
                        detail = "Wash together at max $tempLabel on $cycleLabel.",
                        affectedGarments = items.map { it.name },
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
                )
            doNotWash.isNotEmpty() ->
                LoadConflictAlert(
                    severity = LoadConflictSeverity.CAUTION,
                    title = "Not water-washable",
                    detail = "All selected items require professional cleaning or spot care only.",
                    affectedGarments = doNotWash.map { it.name },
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
                )
            spread > MAX_SAFE_TEMP_SPREAD_C ->
                LoadConflictAlert(
                    severity = LoadConflictSeverity.CONFLICT,
                    title = "Wide temperature spread ($spread °C)",
                    detail = "Mixing cold delicates with hot cottons risks shrinkage or under-washing.",
                    affectedGarments = washable.map { it.name },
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
        )
    }

    private fun buildSubLoads(items: List<LoadGarmentInput>): List<SubLoadGroup> {
        val grouped = items.groupBy { bucketFor(it, hasMultipleItems = items.size > 1) }
        return SubLoadBucket.entries.mapNotNull { bucket ->
            grouped[bucket]?.let { entries ->
                SubLoadGroup(bucket.label, bucket.recommendedCycle, entries.map { it.name })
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
}
