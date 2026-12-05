package io.appfactory.loomtag

import android.content.Context
import io.appfactory.loomtag.data.local.LoomTagDatabase
import io.appfactory.loomtag.data.preferences.LoomTagPreferencesRepository
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.platform.AccountAuthRepository
import io.appfactory.loomtag.platform.CloudSyncRepository
import io.appfactory.loomtag.platform.ComplexAdvisorRemoteClient
import io.appfactory.loomtag.platform.EntitlementRepository
import io.appfactory.loomtag.platform.FlavorPlatformFactory
import io.appfactory.loomtag.platform.InAppReviewHelper
import io.appfactory.loomtag.platform.LocalPreviewEntitlementRepository
import io.appfactory.loomtag.platform.LoomTagWidgetUpdater
import io.appfactory.loomtag.platform.TagOcrEngine
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val backgroundErrorHandler = CoroutineExceptionHandler { _, _ -> }
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + backgroundErrorHandler)

    val database: LoomTagDatabase = LoomTagDatabase.getInstance(appContext)
    val preferencesRepository: LoomTagPreferencesRepository = LoomTagPreferencesRepository(appContext)
    val wardrobeRepository: WardrobeRepository =
        WardrobeRepository(database.garmentDao()) {
            backgroundScope.launch { LoomTagWidgetUpdater.refreshAll(appContext) }
        }
    val entitlementRepository: EntitlementRepository = LocalPreviewEntitlementRepository(appContext)
    val accountAuthRepository: AccountAuthRepository = FlavorPlatformFactory.createAccountAuthRepository(appContext)
    val cloudSyncRepository: CloudSyncRepository =
        FlavorPlatformFactory.createCloudSyncRepository(
            context = appContext,
            wardrobeRepository = wardrobeRepository,
            preferencesRepository = preferencesRepository,
            entitlementRepository = entitlementRepository,
        )
    val ocrEngine: TagOcrEngine = FlavorPlatformFactory.createTagOcrEngine(appContext)
    val complexAdvisorClient: ComplexAdvisorRemoteClient = FlavorPlatformFactory.createComplexAdvisorClient()
    val inAppReviewHelper: InAppReviewHelper = FlavorPlatformFactory.createInAppReviewHelper()

    companion object {
        @Volatile
        private var fallbackRef: WeakReference<AppContainer>? = null

        fun from(context: Context): AppContainer {
            val app = context.applicationContext as? LoomTagApplication
            if (app != null) return app.container
            return synchronized(this) {
                fallbackRef?.get() ?: AppContainer(context).also { fallbackRef = WeakReference(it) }
            }
        }
    }
}
