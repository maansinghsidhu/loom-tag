package io.appfactory.loomtag.platform

import android.content.Context
import io.appfactory.loomtag.data.preferences.LoomTagPreferencesRepository
import io.appfactory.loomtag.data.repository.WardrobeRepository

object FlavorPlatformFactory {
    fun createAccountAuthRepository(@Suppress("UNUSED_PARAMETER") context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository()

    fun createCloudSyncRepository(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") wardrobeRepository: WardrobeRepository,
        @Suppress("UNUSED_PARAMETER") preferencesRepository: LoomTagPreferencesRepository,
        @Suppress("UNUSED_PARAMETER") entitlementRepository: EntitlementRepository,
    ): CloudSyncRepository = PlatformCloudSyncRepository()

    fun createTagOcrEngine(context: Context): TagOcrEngine = PlatformTagOcrEngine(context)

    fun createComplexAdvisorClient(): ComplexAdvisorRemoteClient = PlatformComplexAdvisorClient()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
