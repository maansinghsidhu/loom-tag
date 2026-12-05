package io.appfactory.loomtag.ui.components

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.care.Agitation
import io.appfactory.loomtag.domain.care.CareSymbol
import io.appfactory.loomtag.domain.care.FabricGuideEntry
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.FiberShare

data class LocalizedText(
    @StringRes val resId: Int,
    val formatArgs: List<Any> = emptyList(),
    val fallback: String = "",
) {
    @Composable
    fun resolve(): String {
        val resolvedArgs = formatArgs.map { if (it is LocalizedText) it.resolve() else it }
        return when (resolvedArgs.size) {
            0 -> stringResource(resId)
            1 -> stringResource(resId, resolvedArgs[0])
            2 -> stringResource(resId, resolvedArgs[0], resolvedArgs[1])
            3 -> stringResource(resId, resolvedArgs[0], resolvedArgs[1], resolvedArgs[2])
            else -> stringResource(resId, resolvedArgs[0], resolvedArgs[1], resolvedArgs[2], resolvedArgs[3])
        }
    }

    fun resolve(context: Context): String {
        val resolvedArgs = formatArgs.map { if (it is LocalizedText) it.resolve(context) else it }
        return when (resolvedArgs.size) {
            0 -> context.getString(resId)
            1 -> context.getString(resId, resolvedArgs[0])
            2 -> context.getString(resId, resolvedArgs[0], resolvedArgs[1])
            3 -> context.getString(resId, resolvedArgs[0], resolvedArgs[1], resolvedArgs[2])
            else -> context.getString(resId, resolvedArgs[0], resolvedArgs[1], resolvedArgs[2], resolvedArgs[3])
        }
    }
}

@Composable
fun localizedCareWarning(warning: String): String {
    val resId = CARE_WARNING_RES[warning]
    return if (resId != null) stringResource(resId) else warning
}

private val CARE_WARNING_RES =
    mapOf(
        "Wash separately — dye may bleed" to R.string.care_warn_wash_separately,
        "Wash inside out" to R.string.care_warn_wash_inside_out,
        "Colour may run — wash with darks" to R.string.care_warn_color_may_run,
        "Wash before first wear" to R.string.care_warn_wash_before_wear,
        "Reshape while damp" to R.string.care_warn_reshape_damp,
        "Do not wring" to R.string.care_warn_do_not_wring,
        "Do not soak" to R.string.care_warn_do_not_soak,
        "Remove promptly after cycle" to R.string.care_warn_remove_promptly,
        "Use mild / wool detergent" to R.string.care_warn_mild_detergent,
        "No fabric softener" to R.string.care_warn_no_softener,
        "Keep away from fire" to R.string.care_warn_keep_away_fire,
        "Wash with like colours" to R.string.care_warn_like_colors,
        "Dry clean only" to R.string.care_warn_dry_clean_only,
        "Shrinkage risk — follow temperature exactly" to R.string.care_warn_shrinkage_risk,
    )

@Composable
fun CareSymbol.localizedTitle(): String {
    val temp = maxTempC
    if (id.startsWith("wash_") && temp != null && agitation != Agitation.HAND) {
        val resId =
            when (agitation) {
                Agitation.PERMANENT_PRESS -> R.string.symbol_wash_title_gentle
                Agitation.DELICATE -> R.string.symbol_wash_title_very_gentle
                else -> R.string.symbol_wash_title
            }
        return stringResource(resId, temp)
    }
    val directRes = SYMBOL_TITLE_RES[id]
    return if (directRes != null) stringResource(directRes) else title
}

@Composable
fun CareSymbol.localizedDescription(): String {
    val temp = maxTempC
    val ag = agitation
    if (id.startsWith("wash_") && temp != null && ag != null) {
        if (ag != Agitation.HAND) {
            val agLabel = stringResource(ag.labelRes)
            val resId =
                if (ag != Agitation.NORMAL) {
                    R.string.symbol_wash_desc_reduced_spin
                } else {
                    R.string.symbol_wash_desc
                }
            return stringResource(resId, temp, agLabel)
        }
    }
    val directRes = SYMBOL_DESC_RES[id]
    return if (directRes != null) stringResource(directRes) else description
}

@Composable
fun CareSymbol.localizedAccessibilityLabel(): String = "${stringResource(category.labelRes)}: ${localizedTitle()}"

@Composable
fun FiberShare.localizedDisplay(): String =
    stringResource(R.string.fiber_share_format, percent, stringResource(fiber.labelRes))

@Composable
fun FabricGuideEntry.localizedCycleAdvice(): String = stringResource(
    when (fiber) {
        Fiber.COTTON -> R.string.fabric_guide_cotton_cycle
        Fiber.LINEN -> R.string.fabric_guide_linen_cycle
        Fiber.VISCOSE -> R.string.fabric_guide_viscose_cycle
        Fiber.WOOL -> R.string.fabric_guide_wool_cycle
        Fiber.CASHMERE -> R.string.fabric_guide_cashmere_cycle
        Fiber.SILK -> R.string.fabric_guide_silk_cycle
        Fiber.POLYESTER -> R.string.fabric_guide_polyester_cycle
        Fiber.POLYAMIDE -> R.string.fabric_guide_polyamide_cycle
        Fiber.ELASTANE -> R.string.fabric_guide_elastane_cycle
        Fiber.ACRYLIC -> R.string.fabric_guide_acrylic_cycle
        Fiber.ACETATE -> R.string.fabric_guide_acetate_cycle
    },
)

@Composable
fun FabricGuideEntry.localizedDetergentRule(): String = stringResource(
    when (fiber) {
        Fiber.COTTON -> R.string.fabric_guide_cotton_detergent
        Fiber.LINEN -> R.string.fabric_guide_linen_detergent
        Fiber.VISCOSE -> R.string.fabric_guide_viscose_detergent
        Fiber.WOOL -> R.string.fabric_guide_wool_detergent
        Fiber.CASHMERE -> R.string.fabric_guide_cashmere_detergent
        Fiber.SILK -> R.string.fabric_guide_silk_detergent
        Fiber.POLYESTER -> R.string.fabric_guide_polyester_detergent
        Fiber.POLYAMIDE -> R.string.fabric_guide_polyamide_detergent
        Fiber.ELASTANE -> R.string.fabric_guide_elastane_detergent
        Fiber.ACRYLIC -> R.string.fabric_guide_acrylic_detergent
        Fiber.ACETATE -> R.string.fabric_guide_acetate_detergent
    },
)

@Composable
fun FabricGuideEntry.localizedDryIronAdvice(): String = stringResource(
    when (fiber) {
        Fiber.COTTON -> R.string.fabric_guide_cotton_dry_iron
        Fiber.LINEN -> R.string.fabric_guide_linen_dry_iron
        Fiber.VISCOSE -> R.string.fabric_guide_viscose_dry_iron
        Fiber.WOOL -> R.string.fabric_guide_wool_dry_iron
        Fiber.CASHMERE -> R.string.fabric_guide_cashmere_dry_iron
        Fiber.SILK -> R.string.fabric_guide_silk_dry_iron
        Fiber.POLYESTER -> R.string.fabric_guide_polyester_dry_iron
        Fiber.POLYAMIDE -> R.string.fabric_guide_polyamide_dry_iron
        Fiber.ELASTANE -> R.string.fabric_guide_elastane_dry_iron
        Fiber.ACRYLIC -> R.string.fabric_guide_acrylic_dry_iron
        Fiber.ACETATE -> R.string.fabric_guide_acetate_dry_iron
    },
)

private val SYMBOL_TITLE_RES =
    mapOf(
        "wash_hand" to R.string.symbol_wash_hand_title,
        "wash_no" to R.string.symbol_wash_no_title,
        "bleach_any" to R.string.symbol_bleach_any_title,
        "bleach_oxygen" to R.string.symbol_bleach_oxygen_title,
        "bleach_no" to R.string.symbol_bleach_no_title,
        "tumble_high" to R.string.symbol_tumble_high_title,
        "tumble_low" to R.string.symbol_tumble_low_title,
        "tumble_no" to R.string.symbol_tumble_no_title,
        "dry_line" to R.string.symbol_dry_line_title,
        "dry_drip" to R.string.symbol_dry_drip_title,
        "dry_flat" to R.string.symbol_dry_flat_title,
        "dry_shade" to R.string.symbol_dry_shade_title,
        "iron_high" to R.string.symbol_iron_high_title,
        "iron_medium" to R.string.symbol_iron_medium_title,
        "iron_low" to R.string.symbol_iron_low_title,
        "iron_no" to R.string.symbol_iron_no_title,
        "dryclean_p" to R.string.symbol_dryclean_p_title,
        "dryclean_f" to R.string.symbol_dryclean_f_title,
        "wetclean_w" to R.string.symbol_wetclean_w_title,
        "dryclean_no" to R.string.symbol_dryclean_no_title,
    )

private val SYMBOL_DESC_RES =
    mapOf(
        "wash_hand" to R.string.symbol_wash_hand_desc,
        "wash_no" to R.string.symbol_wash_no_desc,
        "bleach_any" to R.string.symbol_bleach_any_desc,
        "bleach_oxygen" to R.string.symbol_bleach_oxygen_desc,
        "bleach_no" to R.string.symbol_bleach_no_desc,
        "tumble_high" to R.string.symbol_tumble_high_desc,
        "tumble_low" to R.string.symbol_tumble_low_desc,
        "tumble_no" to R.string.symbol_tumble_no_desc,
        "dry_line" to R.string.symbol_dry_line_desc,
        "dry_drip" to R.string.symbol_dry_drip_desc,
        "dry_flat" to R.string.symbol_dry_flat_desc,
        "dry_shade" to R.string.symbol_dry_shade_desc,
        "iron_high" to R.string.symbol_iron_high_desc,
        "iron_medium" to R.string.symbol_iron_medium_desc,
        "iron_low" to R.string.symbol_iron_low_desc,
        "iron_no" to R.string.symbol_iron_no_desc,
        "dryclean_p" to R.string.symbol_dryclean_p_desc,
        "dryclean_f" to R.string.symbol_dryclean_f_desc,
        "wetclean_w" to R.string.symbol_wetclean_w_desc,
        "dryclean_no" to R.string.symbol_dryclean_no_desc,
    )
