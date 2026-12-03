package io.appfactory.loomtag.platform

import androidx.annotation.StringRes
import io.appfactory.loomtag.R
import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class BillingPlan(
    val productId: String,
    val title: String,
    val priceLabel: String,
    val periodLabel: String,
    val badge: String?,
) {
    MONTHLY(
        productId = "loomtag_pro_monthly",
        title = "Monthly",
        priceLabel = "$2.99",
        periodLabel = "per month",
        badge = null,
    ),
    YEARLY(
        productId = "loomtag_pro_yearly",
        title = "Yearly",
        priceLabel = "$19.99",
        periodLabel = "per year",
        badge = "Save 44%",
    ),
    LIFETIME(
        productId = "loomtag_pro_lifetime",
        title = "Lifetime",
        priceLabel = "$39.99",
        periodLabel = "one-time unlock",
        badge = "Best Value",
    ),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_title
                YEARLY -> R.string.plan_yearly_title
                LIFETIME -> R.string.plan_lifetime_title
            }

    @get:StringRes
    val periodLabelRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_period
                YEARLY -> R.string.plan_yearly_period
                LIFETIME -> R.string.plan_lifetime_period
            }

    @get:StringRes
    val badgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.plan_yearly_badge
                LIFETIME -> R.string.plan_lifetime_badge
            }
}

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val selectedPlan: StateFlow<BillingPlan>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun activatePlanPreview(plan: BillingPlan): String

    suspend fun restorePurchases(): String

    suspend fun refreshEntitlements()
}
