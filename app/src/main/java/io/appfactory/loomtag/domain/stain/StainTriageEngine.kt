package io.appfactory.loomtag.domain.stain

import androidx.annotation.StringRes
import io.appfactory.loomtag.R
import io.appfactory.loomtag.ui.components.LocalizedText

/**
 * Offline stain-removal chemistry triage: Stain Type × Fabric Type → safe ordered steps.
 * Base protocols are written per stain; fabric rules then substitute forbidden agents, cap water
 * temperature, and replace rubbing with blotting on delicates.
 */
object StainTriageEngine {
    private val baseProtocols: Map<StainType, List<StainStep>> =
        mapOf(
            StainType.RED_WINE to redWineSteps(),
            StainType.COFFEE_TEA to coffeeTeaSteps(),
            StainType.BLOOD to bloodSteps(),
            StainType.GREASE to greaseSteps(),
            StainType.INK to inkSteps(),
            StainType.GRASS to grassSteps(),
            StainType.CHOCOLATE to chocolateSteps(),
            StainType.MAKEUP to makeupSteps(),
            StainType.SWEAT to sweatSteps(),
            StainType.MUD to mudSteps(),
            StainType.TOMATO to tomatoSteps(),
        )

    private fun base(stain: StainType): List<StainStep> = baseProtocols.getValue(stain)

    private fun substitute(step: StainStep, fabric: FabricType): StainStep {
        val agent = step.agent ?: return step
        return if (fabric.isProtein) {
            substituteProtein(step, agent, fabric)
        } else if (fabric.isDelicate) {
            substituteDelicate(step, agent, fabric)
        } else {
            step
        }
    }

    private fun substituteProtein(step: StainStep, agent: CleaningAgent, fabric: FabricType): StainStep {
        val fabricLower = fabric.label.lowercase()
        val fabricArg = LocalizedText(fabric.labelRes)
        return when (agent) {
            CleaningAgent.ENZYME_DETERGENT -> {
                val origTitle = step.titleText
                val gentleTitle =
                    when (origTitle?.resId) {
                        R.string.stain_step_coffee_detergent_title ->
                            LocalizedText(R.string.stain_sub_gentle_detergent_title)
                        R.string.stain_step_blood_enzyme_title ->
                            LocalizedText(R.string.stain_sub_gentle_presoak_title)
                        R.string.stain_step_grass_enzyme_title ->
                            LocalizedText(R.string.stain_sub_gentle_treat_title)
                        R.string.stain_step_chocolate_enzyme_title,
                        R.string.stain_step_sweat_enzyme_title,
                        -> LocalizedText(R.string.stain_sub_gentle_wash_title)
                        else -> origTitle
                    }
                step.copy(
                    title = step.title.replace("Enzyme", "Gentle").replace("enzyme", "gentle"),
                    detail =
                    "Use a pH-neutral wool/silk wash — enzymes digest protein fibres like $fabricLower.",
                    agent = CleaningAgent.WOOL_SHAMPOO,
                    titleText = gentleTitle,
                    detailText = LocalizedText(R.string.stain_sub_enzyme_detail, listOf(fabricArg)),
                )
            }
            CleaningAgent.OXYGEN_BLEACH ->
                step.copy(
                    title = "Mild acid rinse",
                    detail =
                    "Dab a 1:2 white vinegar solution instead of bleach — oxygen bleach damages protein fibres.",
                    agent = CleaningAgent.WHITE_VINEGAR,
                    waitMinutes = 5,
                    titleText = LocalizedText(R.string.stain_sub_oxygen_title),
                    detailText = LocalizedText(R.string.stain_sub_oxygen_detail),
                )
            CleaningAgent.HYDROGEN_PEROXIDE ->
                step.copy(
                    caution = "Only on white $fabricLower: dilute 1:1 with water, spot-test, rinse within 2 minutes.",
                    cautionText = LocalizedText(R.string.stain_sub_peroxide_caution, listOf(fabricArg)),
                )
            else -> substituteDelicate(step, agent, fabric)
        }
    }

    private fun substituteDelicate(step: StainStep, agent: CleaningAgent, fabric: FabricType): StainStep {
        val fabricLower = fabric.label.lowercase()
        val fabricArg = LocalizedText(fabric.labelRes)
        return when (agent) {
            CleaningAgent.SOFT_BRUSH ->
                if (fabric == FabricType.VISCOSE) {
                    step.copy(
                        title = "Lift gently",
                        detail = "Lift residue with the edge of a card — viscose weakens when wet; do not brush.",
                        titleText = LocalizedText(R.string.stain_sub_brush_viscose_title),
                        detailText = LocalizedText(R.string.stain_sub_brush_viscose_detail),
                    )
                } else {
                    step.copy(
                        detail = "Lift residue with a soft cloth only; brushing can felt or pill delicate fibres.",
                        detailText = LocalizedText(R.string.stain_sub_brush_delicate_detail),
                    )
                }
            CleaningAgent.RUBBING_ALCOHOL ->
                step.copy(
                    caution = "Spot-test inside a seam first — alcohol can shift dyes on $fabricLower.",
                    cautionText = LocalizedText(R.string.stain_sub_alcohol_caution, listOf(fabricArg)),
                )
            else -> step
        }
    }

    private fun capTemperature(step: StainStep, fabric: FabricType): StainStep = if (step.title.startsWith("Warmest")) {
        val fabricLower = fabric.label.lowercase()
        step.copy(
            detail = "Wash at no more than ${fabric.maxWaterC} °C — safe limit for $fabricLower.",
            detailText =
            LocalizedText(
                R.string.stain_cap_temp_detail,
                listOf(fabric.maxWaterC, LocalizedText(fabric.labelRes)),
            ),
        )
    } else {
        step
    }

    fun triage(stain: StainType, fabric: FabricType): StainProtocol {
        val steps = base(stain).map { substitute(it, fabric) }.map { capTemperature(it, fabric) }.toMutableList()
        if (fabric.isDelicate) {
            steps.add(
                0,
                StainStep(
                    title = "Blot, never rub",
                    detail = "Delicate fibres felt, pill or lose sheen when rubbed. Press and lift only.",
                    titleText = LocalizedText(R.string.stain_delicate_blot_title),
                    detailText = LocalizedText(R.string.stain_delicate_blot_detail),
                ),
            )
        }
        if (fabric == FabricType.SILK) {
            steps +=
                StainStep(
                    title = "Air-dry flat",
                    detail = "Roll in a towel to remove water and dry flat out of sunlight. No wringing.",
                    titleText = LocalizedText(R.string.stain_silk_airdry_title),
                    detailText = LocalizedText(R.string.stain_silk_airdry_detail),
                )
        }
        val never = buildNeverDoList(stain, fabric)
        val neverTexts = buildNeverDoTexts(stain, fabric)
        return StainProtocol(
            stain = stain,
            fabric = fabric,
            steps = steps,
            neverDo = never,
            chemistryNote = chemistryNote(stain),
            seeProfessional = fabric == FabricType.SILK && stain.stainClass in setOf(StainClass.OIL, StainClass.DYE),
            titleText =
            LocalizedText(
                R.string.stain_protocol_title_format,
                listOf(LocalizedText(stain.labelRes), LocalizedText(fabric.labelRes)),
            ),
            neverDoTexts = neverTexts,
            chemistryNoteText = LocalizedText(chemistryNoteRes(stain)),
        )
    }

    private fun buildNeverDoList(stain: StainType, fabric: FabricType): List<String> = buildList {
        if (stain.stainClass == StainClass.PROTEIN || stain.secondary == StainClass.PROTEIN) {
            add("Never use hot water first — heat sets protein stains permanently.")
        }
        add("Never put the garment in a dryer until the stain is completely gone — heat sets it.")
        if (fabric.isProtein) {
            add("Never use chlorine bleach, enzyme detergent or ammonia on ${fabric.label.lowercase()}.")
        }
        if (fabric.isDelicate) add("Never wring or scrub — support the wet fabric.")
        if (fabric.isSynthetic) add("Never use acetone — it can melt acetate and some synthetics.")
    }

    private fun buildNeverDoTexts(stain: StainType, fabric: FabricType): List<LocalizedText> = buildList {
        if (stain.stainClass == StainClass.PROTEIN || stain.secondary == StainClass.PROTEIN) {
            add(LocalizedText(R.string.stain_never_hot_protein))
        }
        add(LocalizedText(R.string.stain_never_dryer))
        if (fabric.isProtein) {
            add(LocalizedText(R.string.stain_never_protein_chemicals, listOf(LocalizedText(fabric.labelRes))))
        }
        if (fabric.isDelicate) add(LocalizedText(R.string.stain_never_wring))
        if (fabric.isSynthetic) add(LocalizedText(R.string.stain_never_acetone))
    }

    fun chemistryNote(stain: StainType): String = when (stain.stainClass) {
        StainClass.PROTEIN -> "Protein stains coagulate with heat. Cold water + enzymes digest them before they bond."
        StainClass.OIL -> "Oils are hydrophobic. Surfactants (dish soap) emulsify them so water can rinse them away."
        StainClass.TANNIN -> "Tannins are plant polyphenols. Mild acids lift them; oxidisers break their colour."
        StainClass.DYE -> "Dyes bond to fibres. Solvents (alcohol) dissolve them; oxidisers decolourise what remains."
        StainClass.PARTICULATE -> "Particles lodge between yarns. Remove them dry first, then wash out the residue."
    }

    @StringRes
    private fun chemistryNoteRes(stain: StainType): Int = when (stain.stainClass) {
        StainClass.PROTEIN -> R.string.stain_chem_protein
        StainClass.OIL -> R.string.stain_chem_oil
        StainClass.TANNIN -> R.string.stain_chem_tannin
        StainClass.DYE -> R.string.stain_chem_dye
        StainClass.PARTICULATE -> R.string.stain_chem_particulate
    }
}

private fun localizedStep(
    title: String,
    detail: String,
    @StringRes titleRes: Int,
    @StringRes detailRes: Int,
    agent: CleaningAgent? = null,
): StainStep = StainStep(
    title = title,
    detail = detail,
    agent = agent,
    titleText = LocalizedText(titleRes),
    detailText = LocalizedText(detailRes),
)

private fun redWineSteps(): List<StainStep> = listOf(
    localizedStep(
        "Blot immediately",
        "Blot from the outside in with a clean white cloth. Never rub.",
        R.string.stain_step_wine_blot_title,
        R.string.stain_step_wine_blot_detail,
    ),
    localizedStep(
        "Flush from behind",
        "Run cold water through the back of the fabric to push wine out.",
        R.string.stain_step_wine_flush_title,
        R.string.stain_step_wine_flush_detail,
        CleaningAgent.COLD_WATER,
    ),
    localizedStep(
        "Lift tannins",
        "Dab with a few drops of dish soap mixed with cold water.",
        R.string.stain_step_wine_tannins_title,
        R.string.stain_step_wine_tannins_detail,
        CleaningAgent.DISH_SOAP,
    ).copy(waitMinutes = 5),
    localizedStep(
        "Oxidise remaining dye",
        "Soak in oxygen bleach solution to break down the anthocyanin dye.",
        R.string.stain_step_wine_oxidise_title,
        R.string.stain_step_wine_oxidise_detail,
        CleaningAgent.OXYGEN_BLEACH,
    ).copy(waitMinutes = 30),
)

private fun coffeeTeaSteps(): List<StainStep> = listOf(
    localizedStep(
        "Blot excess",
        "Blot with a dry cloth to absorb as much liquid as possible.",
        R.string.stain_step_coffee_blot_title,
        R.string.stain_step_coffee_blot_detail,
    ),
    localizedStep(
        "Rinse cold",
        "Flush from the back with cold water.",
        R.string.stain_step_coffee_rinse_title,
        R.string.stain_step_coffee_rinse_detail,
        CleaningAgent.COLD_WATER,
    ),
    localizedStep(
        "Vinegar dab",
        "Dab a 1:2 white vinegar solution to dissolve tannins.",
        R.string.stain_step_coffee_vinegar_title,
        R.string.stain_step_coffee_vinegar_detail,
        CleaningAgent.WHITE_VINEGAR,
    ).copy(waitMinutes = 10),
    localizedStep(
        "Detergent work-in",
        "Work enzyme detergent in gently, then wash.",
        R.string.stain_step_coffee_detergent_title,
        R.string.stain_step_coffee_detergent_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ).copy(waitMinutes = 15),
)

private fun bloodSteps(): List<StainStep> = listOf(
    localizedStep(
        "Cold water only",
        "Rinse from the back with COLD water — heat cooks the protein into the fibre.",
        R.string.stain_step_blood_cold_title,
        R.string.stain_step_blood_cold_detail,
        CleaningAgent.COLD_WATER,
    ),
    localizedStep(
        "Enzyme pre-soak",
        "Soak in cold water with enzyme detergent to digest the haemoglobin.",
        R.string.stain_step_blood_enzyme_title,
        R.string.stain_step_blood_enzyme_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ).copy(waitMinutes = 30),
    localizedStep(
        "Peroxide spot-treat",
        "Dab 3% hydrogen peroxide on the remaining mark; it will fizz. Rinse.",
        R.string.stain_step_blood_peroxide_title,
        R.string.stain_step_blood_peroxide_detail,
        CleaningAgent.HYDROGEN_PEROXIDE,
    ).copy(
        caution = "Spot-test first on coloured fabrics — peroxide can lighten dyes.",
        cautionText = LocalizedText(R.string.stain_step_blood_peroxide_caution),
    ),
)

private fun greaseSteps(): List<StainStep> = listOf(
    localizedStep(
        "Absorb oil",
        "Cover with cornstarch or baking soda to wick up the oil.",
        R.string.stain_step_grease_absorb_title,
        R.string.stain_step_grease_absorb_detail,
        CleaningAgent.CORNSTARCH,
    ).copy(waitMinutes = 15),
    localizedStep(
        "Brush off",
        "Brush away the powder gently.",
        R.string.stain_step_grease_brush_title,
        R.string.stain_step_grease_brush_detail,
        CleaningAgent.SOFT_BRUSH,
    ),
    localizedStep(
        "Degrease",
        "Work in a drop of clear dish soap to emulsify the grease.",
        R.string.stain_step_grease_degrease_title,
        R.string.stain_step_grease_degrease_detail,
        CleaningAgent.DISH_SOAP,
    ).copy(waitMinutes = 10),
    localizedStep(
        "Warmest safe wash",
        "Wash at the warmest temperature allowed by the care label.",
        R.string.stain_step_grease_wash_title,
        R.string.stain_step_grease_wash_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ),
)

private fun inkSteps(): List<StainStep> = listOf(
    localizedStep(
        "Protect the back",
        "Place a folded paper towel under the stain.",
        R.string.stain_step_ink_protect_title,
        R.string.stain_step_ink_protect_detail,
    ),
    localizedStep(
        "Dissolve the ink",
        "Dab rubbing alcohol with a cotton bud; ink transfers to the towel. Replace towel often.",
        R.string.stain_step_ink_dissolve_title,
        R.string.stain_step_ink_dissolve_detail,
        CleaningAgent.RUBBING_ALCOHOL,
    ).copy(
        caution = "Never use alcohol or acetone on acetate / triacetate — it dissolves the fibre.",
        cautionText = LocalizedText(R.string.stain_step_ink_dissolve_caution),
    ),
    localizedStep(
        "Rinse & wash",
        "Rinse cold, then wash with detergent.",
        R.string.stain_step_ink_rinse_title,
        R.string.stain_step_ink_rinse_detail,
        CleaningAgent.COLD_WATER,
    ),
)

private fun grassSteps(): List<StainStep> = listOf(
    localizedStep(
        "Loosen chlorophyll",
        "Dab rubbing alcohol to dissolve the green pigment.",
        R.string.stain_step_grass_loosen_title,
        R.string.stain_step_grass_loosen_detail,
        CleaningAgent.RUBBING_ALCOHOL,
    ),
    localizedStep(
        "Enzyme treat",
        "Work in enzyme detergent for the protein part of the stain.",
        R.string.stain_step_grass_enzyme_title,
        R.string.stain_step_grass_enzyme_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ).copy(waitMinutes = 15),
    localizedStep(
        "Oxygen soak",
        "Soak in oxygen bleach solution if a shadow remains.",
        R.string.stain_step_grass_oxygen_title,
        R.string.stain_step_grass_oxygen_detail,
        CleaningAgent.OXYGEN_BLEACH,
    ).copy(waitMinutes = 30),
)

private fun chocolateSteps(): List<StainStep> = listOf(
    localizedStep(
        "Scrape solids",
        "Lift off solid chocolate with a blunt knife.",
        R.string.stain_step_chocolate_scrape_title,
        R.string.stain_step_chocolate_scrape_detail,
    ),
    localizedStep(
        "Cold rinse",
        "Flush from the back with cold water (milk protein!).",
        R.string.stain_step_chocolate_rinse_title,
        R.string.stain_step_chocolate_rinse_detail,
        CleaningAgent.COLD_WATER,
    ),
    localizedStep(
        "Degrease",
        "Work in dish soap to break the cocoa butter.",
        R.string.stain_step_chocolate_degrease_title,
        R.string.stain_step_chocolate_degrease_detail,
        CleaningAgent.DISH_SOAP,
    ).copy(waitMinutes = 10),
    localizedStep(
        "Enzyme wash",
        "Wash with enzyme detergent.",
        R.string.stain_step_chocolate_enzyme_title,
        R.string.stain_step_chocolate_enzyme_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ),
)

private fun makeupSteps(): List<StainStep> = listOf(
    localizedStep(
        "Lift powder",
        "Shake or vacuum loose powder off — do not wet first.",
        R.string.stain_step_makeup_powder_title,
        R.string.stain_step_makeup_powder_detail,
    ),
    localizedStep(
        "Break oils",
        "Dab dish soap into foundation / lipstick oils.",
        R.string.stain_step_makeup_oils_title,
        R.string.stain_step_makeup_oils_detail,
        CleaningAgent.DISH_SOAP,
    ).copy(waitMinutes = 10),
    localizedStep(
        "Pigment dab",
        "Dab rubbing alcohol on lingering pigment.",
        R.string.stain_step_makeup_pigment_title,
        R.string.stain_step_makeup_pigment_detail,
        CleaningAgent.RUBBING_ALCOHOL,
    ),
    localizedStep(
        "Rinse",
        "Rinse with cool water and wash.",
        R.string.stain_step_makeup_rinse_title,
        R.string.stain_step_makeup_rinse_detail,
        CleaningAgent.COLD_WATER,
    ),
)

private fun sweatSteps(): List<StainStep> = listOf(
    localizedStep(
        "Vinegar soak",
        "Soak the area in 1:4 white vinegar solution to dissolve deodorant salts.",
        R.string.stain_step_sweat_vinegar_title,
        R.string.stain_step_sweat_vinegar_detail,
        CleaningAgent.WHITE_VINEGAR,
    ).copy(waitMinutes = 30),
    localizedStep(
        "Baking soda paste",
        "Rub a baking soda paste in gently.",
        R.string.stain_step_sweat_soda_title,
        R.string.stain_step_sweat_soda_detail,
        CleaningAgent.CORNSTARCH,
    ).copy(waitMinutes = 20),
    localizedStep(
        "Enzyme wash",
        "Wash with enzyme detergent at a cool temperature.",
        R.string.stain_step_sweat_enzyme_title,
        R.string.stain_step_sweat_enzyme_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ),
)

private fun mudSteps(): List<StainStep> = listOf(
    localizedStep(
        "Let it dry",
        "Allow mud to dry completely — wet mud spreads.",
        R.string.stain_step_mud_dry_title,
        R.string.stain_step_mud_dry_detail,
    ).copy(waitMinutes = 60),
    localizedStep(
        "Brush off",
        "Brush away dried soil.",
        R.string.stain_step_mud_brush_title,
        R.string.stain_step_mud_brush_detail,
        CleaningAgent.SOFT_BRUSH,
    ),
    localizedStep(
        "Detergent pre-treat",
        "Work in liquid detergent and wash.",
        R.string.stain_step_mud_detergent_title,
        R.string.stain_step_mud_detergent_detail,
        CleaningAgent.ENZYME_DETERGENT,
    ).copy(waitMinutes = 15),
)

private fun tomatoSteps(): List<StainStep> = listOf(
    localizedStep(
        "Scrape & flush",
        "Scrape excess and flush from behind with cold water.",
        R.string.stain_step_tomato_scrape_title,
        R.string.stain_step_tomato_scrape_detail,
        CleaningAgent.COLD_WATER,
    ),
    localizedStep(
        "Degrease",
        "Dish soap breaks the oil in the sauce.",
        R.string.stain_step_tomato_degrease_title,
        R.string.stain_step_tomato_degrease_detail,
        CleaningAgent.DISH_SOAP,
    ).copy(waitMinutes = 10),
    localizedStep(
        "Vinegar dab",
        "Dab white vinegar for the lycopene tannin.",
        R.string.stain_step_tomato_vinegar_title,
        R.string.stain_step_tomato_vinegar_detail,
        CleaningAgent.WHITE_VINEGAR,
    ),
    localizedStep(
        "Oxygen soak",
        "Soak in oxygen bleach if orange remains.",
        R.string.stain_step_tomato_oxygen_title,
        R.string.stain_step_tomato_oxygen_detail,
        CleaningAgent.OXYGEN_BLEACH,
    ).copy(waitMinutes = 30),
)
