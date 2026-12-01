package io.appfactory.loomtag.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createTagOcrEngine(@Suppress("UNUSED_PARAMETER") context: Context): TagOcrEngine = PlatformTagOcrEngine()

    fun createComplexAdvisorClient(): ComplexAdvisorRemoteClient = PlatformComplexAdvisorClient()
}
