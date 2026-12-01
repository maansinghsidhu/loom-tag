package io.appfactory.loomtag.platform

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.loomtag.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

private val Context.entitlementDataStore by preferencesDataStore(
    name = "entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    private val tierKey = stringPreferencesKey("preview_tier")
    private val planKey = stringPreferencesKey("preview_plan")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val _selectedPlan = MutableStateFlow(BillingPlan.YEARLY)
    private val mutex = Mutex()
    private val writeVersion = AtomicLong(0L)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val selectedPlan: StateFlow<BillingPlan> = _selectedPlan.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch { refreshEntitlements() }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        val targetVersion = writeVersion.incrementAndGet()
        mutex.withLock {
            if (writeVersion.get() != targetVersion) return
            applyTier(tier)
            try {
                context.entitlementDataStore.edit { prefs ->
                    prefs[tierKey] = tier.name
                }
            } catch (e: IOException) {
                Log.w(TAG, "Failed to persist entitlement tier", e)
            }
        }
    }

    override suspend fun activatePlanPreview(plan: BillingPlan): String {
        val targetVersion = writeVersion.incrementAndGet()
        mutex.withLock {
            if (writeVersion.get() != targetVersion) return "Plan update superseded."
            _selectedPlan.value = plan
            applyTier(AppTier.PRO)
            try {
                context.entitlementDataStore.edit { prefs ->
                    prefs[tierKey] = AppTier.PRO.name
                    prefs[planKey] = plan.name
                }
            } catch (e: IOException) {
                Log.w(TAG, "Failed to persist selected plan preview", e)
            }
        }
        return if (isBillingLive) {
            "LoomTag Pro (${plan.title}) activated."
        } else {
            "LoomTag Pro (${plan.title}) preview unlocked — all Pro tools are active on this device."
        }
    }

    override suspend fun restorePurchases(): String {
        refreshEntitlements()
        return if (_tier.value == AppTier.PRO) {
            "Restored active LoomTag Pro (${_selectedPlan.value.title}) access on this device."
        } else {
            "No active Pro purchases found yet. Choose a plan above to preview all Pro tools."
        }
    }

    override suspend fun refreshEntitlements() {
        val expectedVersion = writeVersion.get()
        mutex.withLock {
            if (writeVersion.get() != expectedVersion) return
            val prefs =
                try {
                    context.entitlementDataStore.data
                        .catch { error ->
                            if (error is IOException) emit(emptyPreferences()) else throw error
                        }.first()
                } catch (e: IOException) {
                    Log.w(TAG, "Failed to read entitlement tier", e)
                    null
                }
            if (writeVersion.get() != expectedVersion) return
            val savedTier = prefs?.get(tierKey)
            val savedPlan = prefs?.get(planKey)
            val parsedTier = runCatching { AppTier.valueOf(savedTier ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
            val parsedPlan =
                runCatching { BillingPlan.valueOf(savedPlan ?: BillingPlan.YEARLY.name) }
                    .getOrDefault(BillingPlan.YEARLY)
            _selectedPlan.value = parsedPlan
            applyTier(parsedTier)
        }
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }

    private companion object {
        const val TAG = "EntitlementRepo"
    }
}
