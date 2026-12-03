package io.appfactory.loomtag.platform

import android.content.Context
import io.appfactory.loomtag.data.preferences.LoomTagPreferencesRepository
import io.appfactory.loomtag.data.repository.WardrobeRepository

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createCloudSyncRepository(
        context: Context,
        wardrobeRepository: WardrobeRepository,
        preferencesRepository: LoomTagPreferencesRepository,
        entitlementRepository: EntitlementRepository,
    ): CloudSyncRepository = PlatformCloudSyncRepository(
        context = context,
        wardrobeRepository = wardrobeRepository,
        preferencesRepository = preferencesRepository,
        entitlementRepository = entitlementRepository,
    )

    fun createTagOcrEngine(@Suppress("UNUSED_PARAMETER") context: Context): TagOcrEngine = PlatformTagOcrEngine()

    fun createComplexAdvisorClient(): ComplexAdvisorRemoteClient = PlatformComplexAdvisorClient()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
