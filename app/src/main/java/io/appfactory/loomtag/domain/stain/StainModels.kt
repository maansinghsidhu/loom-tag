package io.appfactory.loomtag.domain.stain

/** Stain chemistry class drives agent choice and treatment order. */
enum class StainClass(val label: String, val priority: Int) {
    PROTEIN("Protein", 0),
    OIL("Oil & grease", 1),
    TANNIN("Tannin", 2),
    DYE("Dye & pigment", 3),
    PARTICULATE("Particulate", 4),
}

enum class StainType(
    val label: String,
    val emoji: String,
    val stainClass: StainClass,
    val secondary: StainClass? = null,
) {
    RED_WINE("Red wine", "🍷", StainClass.TANNIN, StainClass.DYE),
    COFFEE_TEA("Coffee & tea", "☕", StainClass.TANNIN),
    BLOOD("Blood", "🩸", StainClass.PROTEIN),
    GREASE("Grease & oil", "🍳", StainClass.OIL),
    INK("Ink", "🖊️", StainClass.DYE),
    GRASS("Grass", "🌿", StainClass.DYE, StainClass.PROTEIN),
    CHOCOLATE("Chocolate", "🍫", StainClass.OIL, StainClass.PROTEIN),
    MAKEUP("Makeup", "💄", StainClass.OIL, StainClass.DYE),
    SWEAT("Sweat & deodorant", "💧", StainClass.PROTEIN),
    MUD("Mud", "🟤", StainClass.PARTICULATE),
    TOMATO("Tomato sauce", "🍅", StainClass.TANNIN, StainClass.OIL),
}

enum class FabricType(
    val label: String,
    val maxWaterC: Int,
    val isProtein: Boolean = false,
    val isDelicate: Boolean = false,
    val isSynthetic: Boolean = false,
) {
    COTTON("Cotton & denim", 60),
    LINEN("Linen", 60),
    SYNTHETIC("Polyester & nylon", 40, isSynthetic = true),
    VISCOSE("Viscose & rayon", 30, isDelicate = true),
    WOOL("Wool & cashmere", 30, isProtein = true, isDelicate = true),
    SILK("Silk", 30, isProtein = true, isDelicate = true),
}

enum class CleaningAgent(val label: String) {
    COLD_WATER("Cold water"),
    DISH_SOAP("Clear dish soap"),
    ENZYME_DETERGENT("Enzyme (bio) detergent"),
    WOOL_SHAMPOO("pH-neutral wool / silk wash"),
    OXYGEN_BLEACH("Oxygen bleach (percarbonate)"),
    WHITE_VINEGAR("White vinegar solution"),
    RUBBING_ALCOHOL("Rubbing alcohol (70%)"),
    HYDROGEN_PEROXIDE("3% hydrogen peroxide"),
    CORNSTARCH("Cornstarch / baking soda"),
    GLYCERIN("Glycerin"),
    SOFT_BRUSH("Soft brush"),
}

data class StainStep(
    val title: String,
    val detail: String,
    val agent: CleaningAgent? = null,
    val caution: String? = null,
    val waitMinutes: Int? = null,
)

data class StainProtocol(
    val stain: StainType,
    val fabric: FabricType,
    val steps: List<StainStep>,
    val neverDo: List<String>,
    val chemistryNote: String,
    val seeProfessional: Boolean,
) {
    val title: String get() = "${stain.label} on ${fabric.label}"
}
