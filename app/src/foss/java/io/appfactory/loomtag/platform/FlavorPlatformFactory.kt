package io.appfactory.loomtag.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(@Suppress("UNUSED_PARAMETER") context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository()

    fun createTagOcrEngine(context: Context): TagOcrEngine = PlatformTagOcrEngine(context)

    fun createComplexAdvisorClient(): ComplexAdvisorRemoteClient = PlatformComplexAdvisorClient()
}
