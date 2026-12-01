package io.appfactory.loomtag.domain.stain

/**
 * Offline stain-removal chemistry triage: Stain Type × Fabric Type → safe ordered steps.
 * Base protocols are written per stain; fabric rules then substitute forbidden agents, cap water
 * temperature, and replace rubbing with blotting on delicates.
 */
object StainTriageEngine {
    private val baseProtocols: Map<StainType, List<StainStep>> =
        mapOf(
            StainType.RED_WINE to
                listOf(
                    StainStep("Blot immediately", "Blot from the outside in with a clean white cloth. Never rub."),
                    StainStep(
                        "Flush from behind",
                        "Run cold water through the back of the fabric to push wine out.",
                        CleaningAgent.COLD_WATER,
                    ),
                    StainStep(
                        "Lift tannins",
                        "Dab with a few drops of dish soap mixed with cold water.",
                        CleaningAgent.DISH_SOAP,
                        waitMinutes = 5,
                    ),
                    StainStep(
                        "Oxidise remaining dye",
                        "Soak in oxygen bleach solution to break down the anthocyanin dye.",
                        CleaningAgent.OXYGEN_BLEACH,
                        waitMinutes = 30,
                    ),
                ),
            StainType.COFFEE_TEA to
                listOf(
                    StainStep("Blot excess", "Blot with a dry cloth to absorb as much liquid as possible."),
                    StainStep("Rinse cold", "Flush from the back with cold water.", CleaningAgent.COLD_WATER),
                    StainStep(
                        "Vinegar dab",
                        "Dab a 1:2 white vinegar solution to dissolve tannins.",
                        CleaningAgent.WHITE_VINEGAR,
                        waitMinutes = 10,
                    ),
                    StainStep(
                        "Detergent work-in",
                        "Work enzyme detergent in gently, then wash.",
                        CleaningAgent.ENZYME_DETERGENT,
                        waitMinutes = 15,
                    ),
                ),
            StainType.BLOOD to
                listOf(
                    StainStep(
                        "Cold water only",
                        "Rinse from the back with COLD water — heat cooks the protein into the fibre.",
                        CleaningAgent.COLD_WATER,
                    ),
                    StainStep(
                        "Enzyme pre-soak",
                        "Soak in cold water with enzyme detergent to digest the haemoglobin.",
                        CleaningAgent.ENZYME_DETERGENT,
                        waitMinutes = 30,
                    ),
                    StainStep(
                        "Peroxide spot-treat",
                        "Dab 3% hydrogen peroxide on the remaining mark; it will fizz. Rinse.",
                        CleaningAgent.HYDROGEN_PEROXIDE,
                        caution = "Spot-test first on coloured fabrics — peroxide can lighten dyes.",
                    ),
                ),
            StainType.GREASE to
                listOf(
                    StainStep(
                        "Absorb oil",
                        "Cover with cornstarch or baking soda to wick up the oil.",
                        CleaningAgent.CORNSTARCH,
                        waitMinutes = 15,
                    ),
                    StainStep("Brush off", "Brush away the powder gently.", CleaningAgent.SOFT_BRUSH),
                    StainStep(
                        "Degrease",
                        "Work in a drop of clear dish soap to emulsify the grease.",
                        CleaningAgent.DISH_SOAP,
                        waitMinutes = 10,
                    ),
                    StainStep(
                        "Warmest safe wash",
                        "Wash at the warmest temperature allowed by the care label.",
                        CleaningAgent.ENZYME_DETERGENT,
                    ),
                ),
            StainType.INK to
                listOf(
                    StainStep("Protect the back", "Place a folded paper towel under the stain."),
                    StainStep(
                        "Dissolve the ink",
                        "Dab rubbing alcohol with a cotton bud; ink transfers to the towel. Replace towel often.",
                        CleaningAgent.RUBBING_ALCOHOL,
                        caution = "Never use alcohol or acetone on acetate / triacetate — it dissolves the fibre.",
                    ),
                    StainStep("Rinse & wash", "Rinse cold, then wash with detergent.", CleaningAgent.COLD_WATER),
                ),
            StainType.GRASS to
                listOf(
                    StainStep(
                        "Loosen chlorophyll",
                        "Dab rubbing alcohol to dissolve the green pigment.",
                        CleaningAgent.RUBBING_ALCOHOL,
                    ),
                    StainStep(
                        "Enzyme treat",
                        "Work in enzyme detergent for the protein part of the stain.",
                        CleaningAgent.ENZYME_DETERGENT,
                        waitMinutes = 15,
                    ),
                    StainStep(
                        "Oxygen soak",
                        "Soak in oxygen bleach solution if a shadow remains.",
                        CleaningAgent.OXYGEN_BLEACH,
                        waitMinutes = 30,
                    ),
                ),
            StainType.CHOCOLATE to
                listOf(
                    StainStep("Scrape solids", "Lift off solid chocolate with a blunt knife."),
                    StainStep(
                        "Cold rinse",
                        "Flush from the back with cold water (milk protein!).",
                        CleaningAgent.COLD_WATER,
                    ),
                    StainStep(
                        "Degrease",
                        "Work in dish soap to break the cocoa butter.",
                        CleaningAgent.DISH_SOAP,
                        waitMinutes = 10,
                    ),
                    StainStep("Enzyme wash", "Wash with enzyme detergent.", CleaningAgent.ENZYME_DETERGENT),
                ),
            StainType.MAKEUP to
                listOf(
                    StainStep("Lift powder", "Shake or vacuum loose powder off — do not wet first."),
                    StainStep(
                        "Break oils",
                        "Dab dish soap into foundation / lipstick oils.",
                        CleaningAgent.DISH_SOAP,
                        waitMinutes = 10,
                    ),
                    StainStep(
                        "Pigment dab",
                        "Dab rubbing alcohol on lingering pigment.",
                        CleaningAgent.RUBBING_ALCOHOL,
                    ),
                    StainStep("Rinse", "Rinse with cool water and wash.", CleaningAgent.COLD_WATER),
                ),
            StainType.SWEAT to
                listOf(
                    StainStep(
                        "Vinegar soak",
                        "Soak the area in 1:4 white vinegar solution to dissolve deodorant salts.",
                        CleaningAgent.WHITE_VINEGAR,
                        waitMinutes = 30,
                    ),
                    StainStep(
                        "Baking soda paste",
                        "Rub a baking soda paste in gently.",
                        CleaningAgent.CORNSTARCH,
                        waitMinutes = 20,
                    ),
                    StainStep(
                        "Enzyme wash",
                        "Wash with enzyme detergent at a cool temperature.",
                        CleaningAgent.ENZYME_DETERGENT,
                    ),
                ),
            StainType.MUD to
                listOf(
                    StainStep("Let it dry", "Allow mud to dry completely — wet mud spreads.", waitMinutes = 60),
                    StainStep("Brush off", "Brush away dried soil.", CleaningAgent.SOFT_BRUSH),
                    StainStep(
                        "Detergent pre-treat",
                        "Work in liquid detergent and wash.",
                        CleaningAgent.ENZYME_DETERGENT,
                        waitMinutes = 15,
                    ),
                ),
            StainType.TOMATO to
                listOf(
                    StainStep(
                        "Scrape & flush",
                        "Scrape excess and flush from behind with cold water.",
                        CleaningAgent.COLD_WATER,
                    ),
                    StainStep(
                        "Degrease",
                        "Dish soap breaks the oil in the sauce.",
                        CleaningAgent.DISH_SOAP,
                        waitMinutes = 10,
                    ),
                    StainStep("Vinegar dab", "Dab white vinegar for the lycopene tannin.", CleaningAgent.WHITE_VINEGAR),
                    StainStep(
                        "Oxygen soak",
                        "Soak in oxygen bleach if orange remains.",
                        CleaningAgent.OXYGEN_BLEACH,
                        waitMinutes = 30,
                    ),
                ),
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
        return when (agent) {
            CleaningAgent.ENZYME_DETERGENT ->
                step.copy(
                    title = step.title.replace("Enzyme", "Gentle").replace("enzyme", "gentle"),
                    detail =
                    "Use a pH-neutral wool/silk wash — enzymes digest protein fibres like $fabricLower.",
                    agent = CleaningAgent.WOOL_SHAMPOO,
                )
            CleaningAgent.OXYGEN_BLEACH ->
                step.copy(
                    title = "Mild acid rinse",
                    detail =
                    "Dab a 1:2 white vinegar solution instead of bleach — oxygen bleach damages protein fibres.",
                    agent = CleaningAgent.WHITE_VINEGAR,
                    waitMinutes = 5,
                )
            CleaningAgent.HYDROGEN_PEROXIDE ->
                step.copy(
                    caution = "Only on white $fabricLower: dilute 1:1 with water, spot-test, rinse within 2 minutes.",
                )
            else -> substituteDelicate(step, agent, fabric)
        }
    }

    private fun substituteDelicate(step: StainStep, agent: CleaningAgent, fabric: FabricType): StainStep {
        val fabricLower = fabric.label.lowercase()
        return when (agent) {
            CleaningAgent.SOFT_BRUSH ->
                if (fabric == FabricType.VISCOSE) {
                    step.copy(
                        title = "Lift gently",
                        detail = "Lift residue with the edge of a card — viscose weakens when wet; do not brush.",
                    )
                } else {
                    step.copy(
                        detail = "Lift residue with a soft cloth only; brushing can felt or pill delicate fibres.",
                    )
                }
            CleaningAgent.RUBBING_ALCOHOL ->
                step.copy(caution = "Spot-test inside a seam first — alcohol can shift dyes on $fabricLower.")
            else -> step
        }
    }

    private fun capTemperature(step: StainStep, fabric: FabricType): StainStep = if (step.title.startsWith("Warmest")) {
        val fabricLower = fabric.label.lowercase()
        step.copy(detail = "Wash at no more than ${fabric.maxWaterC} °C — safe limit for $fabricLower.")
    } else {
        step
    }

    fun triage(stain: StainType, fabric: FabricType): StainProtocol {
        val steps = base(stain).map { substitute(it, fabric) }.map { capTemperature(it, fabric) }.toMutableList()
        if (fabric.isDelicate) {
            steps.add(
                0,
                StainStep(
                    "Blot, never rub",
                    "Delicate fibres felt, pill or lose sheen when rubbed. Press and lift only.",
                ),
            )
        }
        if (fabric == FabricType.SILK) {
            steps +=
                StainStep(
                    "Air-dry flat",
                    "Roll in a towel to remove water and dry flat out of sunlight. No wringing.",
                )
        }
        val never =
            buildList {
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
        return StainProtocol(
            stain = stain,
            fabric = fabric,
            steps = steps,
            neverDo = never,
            chemistryNote = chemistryNote(stain),
            seeProfessional = fabric == FabricType.SILK && stain.stainClass in setOf(StainClass.OIL, StainClass.DYE),
        )
    }

    fun chemistryNote(stain: StainType): String = when (stain.stainClass) {
        StainClass.PROTEIN -> "Protein stains coagulate with heat. Cold water + enzymes digest them before they bond."
        StainClass.OIL -> "Oils are hydrophobic. Surfactants (dish soap) emulsify them so water can rinse them away."
        StainClass.TANNIN -> "Tannins are plant polyphenols. Mild acids lift them; oxidisers break their colour."
        StainClass.DYE -> "Dyes bond to fibres. Solvents (alcohol) dissolve them; oxidisers decolourise what remains."
        StainClass.PARTICULATE -> "Particles lodge between yarns. Remove them dry first, then wash out the residue."
    }
}
